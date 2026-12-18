package com.younes.pharmadex.reminders.data

/**
 * The local half of the notifications inbox: dose reminders.
 *
 * A reminder exists only on this device, so the inbox reads it straight out of the reminders
 * database instead of asking the server for a row the server never wrote. One dose produces at most
 * one row: it appears when the dose comes due, and its state moves as the dose resolves - due, then
 * missed when the window closes without a Taken, or dismissed if he presses the X. Two rows for one
 * dose would put the same thing in the inbox twice and make the counts in the filter bar lie.
 *
 * This file reads medication state and never writes it. Nothing in here may change a DoseStatus.
 */

/** How long a dose stays due before it counts as missed: the same three hours [DailyDoseWindowWorker]
 *  waits before it marks an overdue dose MISSED, so the inbox and the worker cannot disagree. */
internal const val DOSE_DUE_WINDOW_MS = 3 * 60 * 60 * 1000L

/** How far back the inbox looks. A dose from a fortnight ago is history, not an inbox item. */
internal const val DOSE_INBOX_LOOKBACK_MS = 14L * 24 * 60 * 60 * 1000

internal enum class DoseInboxKind { DUE, MISSED }

/** One dose as the inbox should show it. The screen turns this into a row; nothing here knows about UI. */
internal data class DoseInboxRow(
    val eventId: Long,
    val kind: DoseInboxKind,
    val medicine: String,
    val strength: String?,
    val amount: String,
    val atMillis: Long,
    val unread: Boolean,
)

/**
 * Pure: what the inbox says about one dose, or null when the dose does not belong in the inbox.
 *
 * A dismissed row is gone whatever the dose is doing. A taken or skipped dose is resolved and has
 * nothing to ask of him. A pending or snoozed dose is due inside its window and missed once the
 * window has closed - computed here rather than waiting for the worker, so the inbox does not tell
 * him a dose is still due an hour after it stopped being due.
 */
internal fun doseInboxKind(event: DoseEvent, state: DoseInboxState?, now: Long): DoseInboxKind? {
    if (state?.dismissedAt != null) return null
    return when (event.status) {
        DoseStatus.TAKEN, DoseStatus.SKIPPED -> null
        DoseStatus.MISSED -> DoseInboxKind.MISSED
        DoseStatus.PENDING, DoseStatus.SNOOZED -> {
            val at = event.effectiveAt()
            when {
                now < at -> null
                now - at >= DOSE_DUE_WINDOW_MS -> DoseInboxKind.MISSED
                else -> DoseInboxKind.DUE
            }
        }
    }
}

/** The dose amount as a person reads it: 1 not 1.0, 0.5 kept as 0.5. */
internal fun formatDoseAmount(amount: Double): String =
    if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()

/** Pure: every dose that belongs in the inbox right now, newest first. */
internal fun doseInboxRows(
    doses: List<DoseEventWithPlan>,
    states: Map<Long, DoseInboxState>,
    now: Long,
): List<DoseInboxRow> = doses.mapNotNull { item ->
    val kind = doseInboxKind(item.event, states[item.event.id], now) ?: return@mapNotNull null
    val plan = item.plan
    DoseInboxRow(
        eventId = item.event.id,
        kind = kind,
        medicine = plan.customName,
        strength = plan.strengthText,
        amount = formatDoseAmount(plan.doseAmount) + " " + plan.doseUnit,
        atMillis = item.event.effectiveAt(),
        unread = states[item.event.id]?.seenAt == null,
    )
}.sortedByDescending { it.atMillis }

/** Reads the local half of the inbox. */
internal suspend fun loadDoseInboxRows(
    db: RemindersDatabase,
    now: Long = System.currentTimeMillis(),
): List<DoseInboxRow> {
    val doses = db.doseEventDao()
        .getEventsBetweenDirect(now - DOSE_INBOX_LOOKBACK_MS, now + DOSE_INBOX_LOOKBACK_MS)
    val states = db.doseInboxDao().all().associateBy { it.eventId }
    return doseInboxRows(doses, states, now)
}

/** The inbox showed these rows to him: they stop counting as new. Reads nothing, changes no dose. */
internal suspend fun markDoseRowsSeen(
    db: RemindersDatabase,
    eventIds: List<Long>,
    at: Long = System.currentTimeMillis(),
) {
    if (eventIds.isEmpty()) return
    val existing = db.doseInboxDao().all().associateBy { it.eventId }
    for (id in eventIds) {
        val current = existing[id] ?: DoseInboxState(id)
        if (current.seenAt == null) db.doseInboxDao().upsert(current.copy(seenAt = at))
    }
}

/**
 * He pressed the X on a reminder row. This takes the row out of the inbox and records nothing about
 * the medication: the dose keeps its own status, so a dose dismissed and then left untaken is still
 * missed, and the adherence report still says missed.
 */
internal suspend fun dismissDoseRow(
    db: RemindersDatabase,
    eventId: Long,
    at: Long = System.currentTimeMillis(),
) {
    val current = db.doseInboxDao().all().firstOrNull { it.eventId == eventId } ?: DoseInboxState(eventId)
    db.doseInboxDao().upsert(current.copy(dismissedAt = at))
}
