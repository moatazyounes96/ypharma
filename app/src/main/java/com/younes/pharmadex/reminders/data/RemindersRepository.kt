package com.younes.pharmadex.reminders.data

import android.content.Context
import androidx.room.withTransaction
import com.younes.pharmadex.InteractionRow
import com.younes.pharmadex.reminders.alarm.AlarmScheduler
import com.younes.pharmadex.reminders.notification.NotificationHelper
import com.younes.pharmadex.reminders.widget.NextDoseWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * F1: the outcome of an interaction check. It used to be a bare `List<InteractionRow>` that
 * swallowed every exception into `emptyList()`, so "no interactions found" and "the check could
 * not run" looked identical on screen. The UI now has to handle all three states.
 */
sealed class InteractionCheck {
    /** The check ran; [rows] may legitimately be empty (no known interaction). */
    data class Ok(val rows: List<InteractionRow>) : InteractionCheck()

    /** The check could not run (no data source, query failed). [reason] is shown to the user. */
    data class Failed(val reason: String) : InteractionCheck()

    /** The candidate drug has no known DDInter ingredient ids, so no check is possible. */
    data object Unavailable : InteractionCheck()
}

class RemindersRepository(
    private val db: RemindersDatabase,
    /**
     * F18: the DDInter lookup is injectable so a test can prove which ids reach it.
     *
     * The bundled offline interaction database was retired when the app moved to an online-only
     * catalog, so the production default has no local source to read. It throws rather than
     * returning an empty list: [checkPotentialInteractions] turns that into
     * [InteractionCheck.Failed], which the UI shows as "the check could not run" - never as
     * "no interactions found". Wire a cloud lookup here when one exists.
     */
    private val interactionLookup: (List<Long>) -> List<InteractionRow> = { _ ->
        // Pair-level interaction data is not licensed for production, so there is no pair source to
        // query. Fail loudly rather than return an empty list: the UI turns this into "the check
        // could not run", and the medicine's own leaflet interactions text stays the reference.
        throw IllegalStateException(
            "Pair interaction checking is not available. Read the medicine's leaflet interactions section instead."
        )
    }
) {
    private val planDao = db.medicationPlanDao()
    private val timeDao = db.planTimeDao()
    private val eventDao = db.doseEventDao()
    private val profileDao = db.profileDao()
    private val stockDao = db.stockDao()
    @Volatile
    private var appContext: Context? = null

    fun getAllPlans(): Flow<List<MedicationPlanWithDetails>> = planDao.getAllPlansWithDetails()

    fun getPlansByProfile(profileId: Long): Flow<List<MedicationPlanWithDetails>> =
        planDao.getPlansByProfile(profileId)

    suspend fun getPlanWithDetails(planId: Long): MedicationPlanWithDetails? =
        planDao.getPlanWithDetails(planId)

    fun getEventsBetween(startEpoch: Long, endEpoch: Long): Flow<List<DoseEventWithPlan>> =
        eventDao.getEventsBetween(startEpoch, endEpoch)

    fun getNextUpcomingEvent(fromEpoch: Long = System.currentTimeMillis()): Flow<DoseEventWithPlan?> =
        eventDao.getNextUpcomingEvent(fromEpoch)

    fun getAllProfiles(): Flow<List<UserProfile>> = profileDao.getAllProfiles()

    suspend fun savePlan(
        plan: MedicationPlan,
        times: List<String>,
        stock: StockTracker? = null
    ): Long = withContext(Dispatchers.IO) {
        // id != 0 means update an existing plan; clear future pending doses so the new
        // schedule can be regenerated cleanly without leaving stale alarms.
        val now = System.currentTimeMillis()
        if (plan.id != 0L) {
            cancelOpenAlarmsForPlan(plan.id, now)
        }
        val planId = db.withTransaction {
            val id = if (plan.id != 0L) {
                planDao.updatePlan(plan)
                eventDao.deleteFuturePendingEvents(plan.id, now)
                plan.id
            } else {
                planDao.insertPlan(plan)
            }
            timeDao.deleteTimesForPlan(id)
            val planTimes = times.map { PlanTime(planId = id, timeOfDay = it) }
            timeDao.insertTimes(planTimes)
            if (stock != null) {
                stockDao.insertOrUpdateStock(stock.copy(planId = id))
            } else {
                stockDao.deleteStockForPlan(id)
            }
            id
        }

        if (plan.isActive) {
            generateWindowForPlan(planId, daysAhead = 7)
            scheduleUpcomingAlarmsForPlan(planId)
        }
        refreshWidget()
        planId
    }

    suspend fun togglePlanActive(planId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        planDao.setPlanActive(planId, isActive)
        if (!isActive) {
            cancelOpenAlarmsForPlan(planId, now)
            eventDao.deleteFuturePendingEvents(planId, now)
        } else {
            generateWindowForPlan(planId, daysAhead = 7)
            scheduleUpcomingAlarmsForPlan(planId)
        }
        refreshWidget()
    }

    suspend fun deletePlan(planId: Long) = withContext(Dispatchers.IO) {
        val plan = planDao.getPlanById(planId)
        if (plan != null) {
            cancelOpenAlarmsForPlan(planId)
            planDao.deletePlan(plan)
            refreshWidget()
        }
    }

    private suspend fun cancelOpenAlarmsForPlan(planId: Long, fromEpoch: Long = 0L) {
        val ctx = appContext ?: return
        val open = eventDao.getOpenEventsForPlan(planId)
        for (ev in open) {
            if (ev.effectiveAt() >= fromEpoch) {
                AlarmScheduler.cancelDoseAlarm(ctx, ev.id)
                AlarmScheduler.cancelSnoozeAlarm(ctx, ev.id)
            }
        }
    }

    private suspend fun scheduleUpcomingAlarmsForPlan(planId: Long) {
        val ctx = appContext ?: return
        val now = System.currentTimeMillis()
        val twoDaysAhead = now + (48 * 3600000L)
        val upcoming = eventDao.getPendingOrSnoozedEventsBetweenDirect(now, twoDaysAhead)
        for (item in upcoming) {
            if (item.event.planId == planId && item.event.effectiveAt() > now) {
                AlarmScheduler.scheduleDoseAlarm(ctx, item.event.id, item.event.effectiveAt())
            }
        }
    }

    private fun refreshWidget() {
        appContext?.let { NextDoseWidgetProvider.refresh(it) }
    }

    /**
     * A dose that is no longer pending must not still be able to ring. The notification path
     * cancelled its alarms and the in-app path did not, so a dose marked taken or skipped inside the
     * app still fired a reminder later, and the widget kept offering it (review H-03).
     */
    private fun cancelAlarms(eventId: Long) {
        val ctx = appContext ?: return
        AlarmScheduler.cancelDoseAlarm(ctx, eventId)
        AlarmScheduler.cancelSnoozeAlarm(ctx, eventId)
    }

    /**
     * The refill warning was only ever raised from the notification action. A user who logged doses
     * from the app never saw it, which is the same defect from the other side (review H-03).
     */
    private suspend fun warnIfLowStock(planId: Long, customName: String) {
        val ctx = appContext ?: return
        val stock = stockDao.getStockForPlan(planId) ?: return
        if (stock.remainingUnits <= stock.refillThreshold) {
            NotificationHelper.showRefillWarning(ctx, customName, stock.remainingUnits, stock.unitName)
        }
    }

    suspend fun markDoseTaken(eventId: Long) = withContext(Dispatchers.IO) {
        val plan = db.withTransaction {
            val eventWithPlan = eventDao.getEventWithPlanById(eventId) ?: return@withTransaction null
            if (eventWithPlan.event.status == DoseStatus.TAKEN) return@withTransaction null
            eventDao.updateStatus(eventId, DoseStatus.TAKEN, System.currentTimeMillis())
            stockDao.decrementStock(eventWithPlan.plan.id, eventWithPlan.plan.doseAmount)
            eventWithPlan.plan
        } ?: return@withContext

        cancelAlarms(eventId)
        refreshWidget()
        warnIfLowStock(plan.id, plan.customName)
    }

    suspend fun markDoseSkipped(eventId: Long) = withContext(Dispatchers.IO) {
        eventDao.updateStatus(eventId, DoseStatus.SKIPPED, System.currentTimeMillis())
        cancelAlarms(eventId)
        refreshWidget()
    }

    suspend fun markDoseSnoozed(eventId: Long, snoozedUntilEpoch: Long? = null) = withContext(Dispatchers.IO) {
        val until = snoozedUntilEpoch ?: (System.currentTimeMillis() + 10 * 60_000L)
        eventDao.snoozeEvent(eventId, until)
        // The caller schedules the snooze alarm; the pending dose alarm must not survive beside it.
        cancelAlarms(eventId)
        refreshWidget()
    }

    /**
     * Moves one dose to [newEpoch]. With [shiftRest] the same plan's later open doses of that day move by the same amount.
     * Returns (eventId, new time) for every dose that moved so the caller can set the alarms.
     */
    suspend fun rescheduleDose(eventId: Long, newEpoch: Long, shiftRest: Boolean): List<Pair<Long, Long>> = withContext(Dispatchers.IO) {
        val ev = eventDao.getEventById(eventId) ?: return@withContext emptyList()
        val oldEffective = ev.effectiveAt()
        val delta = newEpoch - oldEffective
        if (delta == 0L) return@withContext emptyList()
        val moved = ArrayList<Pair<Long, Long>>()
        db.withTransaction {
            val status = if (newEpoch > ev.scheduledAt) DoseStatus.SNOOZED else DoseStatus.PENDING
            eventDao.updateEvent(ev.copy(rescheduledAt = newEpoch, status = status, snoozeCount = if (status == DoseStatus.SNOOZED) ev.snoozeCount + 1 else ev.snoozeCount))
            moved += eventId to newEpoch
            if (shiftRest) {
                val cal = Calendar.getInstance().apply { timeInMillis = ev.scheduledAt; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                val dayStart = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val dayEnd = cal.timeInMillis - 1
                for (o in eventDao.getPlanEventsBetween(ev.planId, dayStart, dayEnd)) {
                    if (o.id == eventId) continue
                    if (o.status != DoseStatus.PENDING && o.status != DoseStatus.SNOOZED) continue
                    if (o.effectiveAt() <= oldEffective) continue
                    val t = o.effectiveAt() + delta
                    eventDao.updateEvent(o.copy(rescheduledAt = t))
                    moved += o.id to t
                }
            }
        }
        refreshWidget()
        moved
    }

    suspend fun markDoseMissed(eventId: Long) = withContext(Dispatchers.IO) {
        eventDao.updateStatus(eventId, DoseStatus.MISSED, null)
        cancelAlarms(eventId)
        refreshWidget()
    }

    /**
     * Generates a rolling 7-day window of DoseEvent records deterministically.
     * Uses INSERT OR IGNORE so rescheduling is 100% idempotent.
     */
    suspend fun handleTimeOrTimezoneChange() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        eventDao.deleteFuturePendingForTimezoneChange(now)
        generateRollingDoses(daysAhead = 7)
    }

    suspend fun generateRollingDoses(daysAhead: Int = 7) = withContext(Dispatchers.IO) {
        val activePlans = planDao.getAllActivePlans()
        for (item in activePlans) {
            generateWindowForPlanInternal(item, daysAhead)
        }
    }

    suspend fun generateWindowForPlan(planId: Long, daysAhead: Int = 7) = withContext(Dispatchers.IO) {
        val item = planDao.getPlanWithDetails(planId) ?: return@withContext
        if (item.plan.isActive) {
            generateWindowForPlanInternal(item, daysAhead)
        }
    }

    private suspend fun generateWindowForPlanInternal(
        item: MedicationPlanWithDetails,
        daysAhead: Int
    ) {
        val plan = item.plan
        if (plan.scheduleType == ScheduleType.AS_NEEDED) return // As-needed doses are not scheduled in advance

        val generatedEvents = mutableListOf<DoseEvent>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        // Iterate through each day in the 7-day window
        for (dayOffset in 0..daysAhead) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayEpoch = dayCal.timeInMillis
            val nextDayEpoch = (dayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis

            // Respect plan start and end boundaries
            if (nextDayEpoch < plan.startDate) continue
            if (plan.endDate != null && dayEpoch > plan.endDate) continue

            when (plan.scheduleType) {
                ScheduleType.FIXED_TIMES -> {
                    for (time in item.times) {
                        val epoch = parseTimeToEpoch(dayEpoch, time.timeOfDay)
                        generatedEvents.add(DoseEvent(planId = plan.id, scheduledAt = epoch))
                    }
                }
                ScheduleType.SPECIFIC_WEEKDAYS -> {
                    val dayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon ... 7=Sat
                    val mask = plan.weekdaysMask ?: 0
                    // Bit 0: Mon, 1: Tue, 2: Wed, 3: Thu, 4: Fri, 5: Sat, 6: Sun
                    val bitIndex = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - 2
                    if ((mask and (1 shl bitIndex)) != 0) {
                        for (time in item.times) {
                            val epoch = parseTimeToEpoch(dayEpoch, time.timeOfDay)
                            generatedEvents.add(DoseEvent(planId = plan.id, scheduledAt = epoch))
                        }
                    }
                }
                ScheduleType.EVERY_N_HOURS -> {
                    // B-05: guarded where it is read, so every caller is safe. An interval of 0 never
                    // advanced the cursor below and the loop grew the list until the process died; a
                    // negative one walked backwards for ever.
                    val interval = (plan.intervalHours ?: 8).coerceAtLeast(1)
                    val baseCal = Calendar.getInstance().apply {
                        timeInMillis = plan.startDate
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val firstTime = item.times.firstOrNull()?.timeOfDay ?: "08:00"
                    val (h, m) = parseHoursMinutes(firstTime)
                    baseCal.set(Calendar.HOUR_OF_DAY, h)
                    baseCal.set(Calendar.MINUTE, m)

                    val stepMs = interval * 3600000L
                    var cursor = baseCal.timeInMillis
                    if (cursor < dayEpoch) {
                        val skip = (dayEpoch - cursor) / stepMs
                        cursor += skip * stepMs
                        while (cursor < dayEpoch) cursor += stepMs
                    }
                    while (cursor < nextDayEpoch) {
                        generatedEvents.add(DoseEvent(planId = plan.id, scheduledAt = cursor))
                        cursor += stepMs
                    }
                }
                ScheduleType.AS_NEEDED -> {}
            }
        }

        if (generatedEvents.isNotEmpty()) {
            eventDao.insertEvents(generatedEvents)
        }
    }

    private fun parseTimeToEpoch(dayEpoch: Long, timeStr: String): Long {
        val (h, m) = parseHoursMinutes(timeStr)
        val cal = Calendar.getInstance().apply {
            timeInMillis = dayEpoch
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun parseHoursMinutes(timeStr: String): Pair<Int, Int> {
        val parts = timeStr.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h to m
    }

    /**
     * Drug-Drug interaction check against the DDInter interaction data.
     * Non-therapeutic informational extraction only.
     *
     * F1: takes the candidate's real DDInter ingredient ids (never a catalog row_no) and reports
     * a failure instead of pretending an empty result means "no interactions".
     */
    suspend fun checkPotentialInteractions(
        newIngredientIds: List<Long>?
    ): InteractionCheck = withContext(Dispatchers.IO) {
        if (newIngredientIds.isNullOrEmpty()) return@withContext InteractionCheck.Unavailable
        val activePlans = planDao.getAllActivePlans()
        val activeIds = activePlans.flatMap { it.plan.ingredientIds ?: emptyList() }
        // Nothing else is being taken: there is nothing to interact with, and that is a real answer.
        if (activeIds.isEmpty()) return@withContext InteractionCheck.Ok(emptyList())

        val allIds = (activeIds + newIngredientIds).distinct()
        // A current medicine with no known ids cannot be checked. If nothing was found, say the
        // check is incomplete rather than reporting "no interactions".
        val unchecked = activePlans.any { it.plan.ingredientIds.isNullOrEmpty() }
        try {
            val rows = interactionLookup(allIds)
            if (rows.isEmpty() && unchecked) {
                InteractionCheck.Failed("Some of your current medicines could not be matched, so they were not checked.")
            } else InteractionCheck.Ok(rows)
        } catch (e: Exception) {
            InteractionCheck.Failed(e.localizedMessage ?: "Interaction data source unavailable.")
        }
    }

    /**
     * Calculates overall adherence percentage for a date range.
     */
    suspend fun calculateAdherence(startEpoch: Long, endEpoch: Long): Double = withContext(Dispatchers.IO) {
        val total = eventDao.countTotalScheduledBetween(startEpoch, endEpoch)
        if (total == 0) return@withContext 100.0
        val taken = eventDao.countTakenBetween(startEpoch, endEpoch)
        (taken.toDouble() / total.toDouble()) * 100.0
    }

    companion object {
        @Volatile
        private var INSTANCE: RemindersRepository? = null

        /**
         * Flushes the write-ahead log into reminders.db. A backup reads that file directly, and with
         * WAL the newest rows may still live only in reminders.db-wal, so without this the file copied
         * for export can be missing the plan the user just added.
         */
        fun checkpoint(context: Context) {
            try {
                RemindersDatabase.getInstance(context).openHelper.writableDatabase
                    .query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            } catch (_: Exception) { }
        }

        /**
         * Replaces the reminders database with [bytes]: close the open database, delete its journals,
         * write the restored file, then open it again so the next read sees the restored rows.
         * The caller has already decrypted the bytes.
         */
        fun replaceDatabase(context: Context, bytes: ByteArray): Boolean {
            // A block body, not `= try`: the checks below have to leave early, and Kotlin forbids a
            // plain return inside an expression body. The outside review wrote exactly that, which is
            // a compile error rather than a runtime one.
            val header = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
            if (bytes.size < header.size || !bytes.copyOfRange(0, header.size).contentEquals(header)) {
                return false
            }
            val replaced = try {
                synchronized(this) {
                    INSTANCE = null
                    RemindersDatabase.closeInstance()
                    val db = context.getDatabasePath("reminders.db")
                    db.parentFile?.mkdirs()
                    // Write beside the real file and swap: a half-written database is worse than an
                    // old one, and the previous copy stays as .bak until the swap has succeeded.
                    val tmp = java.io.File(db.path + ".tmp")
                    val bak = java.io.File(db.path + ".bak")
                    tmp.outputStream().use { it.write(bytes); it.flush() }
                    if (db.exists()) {
                        bak.delete()
                        db.renameTo(bak)
                    }
                    for (suffix in arrayOf("-wal", "-shm", "-journal")) {
                        try { java.io.File(db.path + suffix).delete() } catch (_: Exception) { }
                    }
                    if (!tmp.renameTo(db)) {
                        if (bak.exists()) bak.renameTo(db)
                        tmp.delete()
                        false
                    } else {
                        bak.delete()
                        getInstance(context)
                        true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
            if (replaced) NextDoseWidgetProvider.refresh(context)
            return replaced
        }

        fun getInstance(context: Context): RemindersRepository {
            val appCtx = context.applicationContext
            return INSTANCE?.also { it.appContext = appCtx } ?: synchronized(this) {
                INSTANCE?.also { it.appContext = appCtx } ?: run {
                    val database = RemindersDatabase.getInstance(appCtx)
                    val instance = RemindersRepository(database).apply { appContext = appCtx }
                    INSTANCE = instance
                    instance
                }
            }
        }
    }
}
