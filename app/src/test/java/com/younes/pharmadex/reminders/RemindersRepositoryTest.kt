package com.younes.pharmadex.reminders

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.InteractionRow
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.InteractionCheck
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.reminders.data.ScheduleType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.TimeZone

/**
 * F18: the schedule generator and the interaction check were only ever "tested" by re-doing their
 * arithmetic inside the test (see the old ScheduleGenerationTest). This drives the real
 * [RemindersRepository] against a real in-memory Room database, so a regression in
 * generateRollingDoses() or in checkPotentialInteractions() actually fails a test.
 *
 * The interaction lookup is injected (RemindersRepository's `interactionLookup` seam) because no
 * interaction data source is reachable from a unit test; the seam also lets us assert exactly which
 * ids reach the query - which is the whole point of F1.
 */
@RunWith(AndroidJUnit4::class)
class RemindersRepositoryTest {

    private lateinit var db: RemindersDatabase
    private lateinit var repository: RemindersRepository

    /** Every id list that reached the (injected) interaction lookup, in call order. */
    private val lookupCalls = mutableListOf<List<Long>>()
    private var lookup: (List<Long>) -> List<InteractionRow> = { emptyList() }

    /** Local midnight today, computed the same way the generator does. */
    private val todayStart: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Before
    fun setUp() {
        // Fixed zone: the generator steps in raw milliseconds, so a DST jump would change counts.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RemindersDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RemindersRepository(db) { ids ->
            lookupCalls += ids
            lookup(ids)
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Saves the plan inactive (so savePlan does not generate a window itself) and then flips the
     * flag straight in the DAO, so the only thing that can create events is generateRollingDoses().
     */
    private suspend fun saveInactivePlan(plan: MedicationPlan, times: List<String>): Long {
        val id = repository.savePlan(plan.copy(isActive = false), times)
        db.medicationPlanDao().setPlanActive(id, true)
        return id
    }

    private suspend fun countEvents(): Int =
        db.doseEventDao().countTotalScheduledBetween(0L, Long.MAX_VALUE)

    private suspend fun allEvents(): List<DoseEventWithPlan> =
        db.doseEventDao().getEventsBetweenDirect(0L, Long.MAX_VALUE)

    // ------------------------------------------------------- schedule generation

    @Test
    fun fixedTimesGeneratesOneEventPerTimePerDay() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Metformin", startDate = todayStart, scheduleType = ScheduleType.FIXED_TIMES),
            listOf("08:00", "20:00")
        )

        repository.generateRollingDoses(daysAhead = 1)

        // day 0 and day 1, two times each
        assertEquals(4, countEvents())
    }

    @Test
    fun generateRollingDosesIsIdempotent() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Metformin", startDate = todayStart, scheduleType = ScheduleType.FIXED_TIMES),
            listOf("08:00", "20:00")
        )

        repository.generateRollingDoses(daysAhead = 1)
        repository.generateRollingDoses(daysAhead = 1)

        // INSERT OR IGNORE on the unique (planId, scheduledAt) index: no duplicates.
        assertEquals(4, countEvents())
    }

    @Test
    fun everyNHoursGeneratesIntervalDoses() = runBlocking {
        saveInactivePlan(
            MedicationPlan(
                customName = "Amoxicillin",
                startDate = todayStart,
                scheduleType = ScheduleType.EVERY_N_HOURS,
                intervalHours = 8
            ),
            listOf("08:00")
        )

        repository.generateRollingDoses(daysAhead = 1)

        // 08:00, 16:00, 00:00, 08:00, 16:00 inside the two-day window
        assertEquals(5, countEvents())
    }

    @Test
    fun specificWeekdaysOnlyGeneratesOnSelectedDays() = runBlocking {
        // Bit 0 = Monday (see generateWindowForPlanInternal).
        saveInactivePlan(
            MedicationPlan(
                customName = "Weekly",
                startDate = todayStart,
                scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
                weekdaysMask = 1 shl 0
            ),
            listOf("09:00", "21:00")
        )

        repository.generateRollingDoses(daysAhead = 6)

        // A 7-day window contains exactly one Monday, with two times.
        assertEquals(2, countEvents())
        val cal = Calendar.getInstance()
        for (item in allEvents()) {
            cal.timeInMillis = item.event.scheduledAt
            assertEquals(Calendar.MONDAY, cal.get(Calendar.DAY_OF_WEEK))
        }
    }

    @Test
    fun asNeededPlansAreNotScheduledInAdvance() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Paracetamol", startDate = todayStart, scheduleType = ScheduleType.AS_NEEDED),
            listOf("08:00")
        )

        repository.generateRollingDoses(daysAhead = 7)

        assertEquals(0, countEvents())
    }

    @Test
    fun planEndDateStopsGeneration() = runBlocking {
        saveInactivePlan(
            MedicationPlan(
                customName = "Short course",
                startDate = todayStart,
                endDate = todayStart, // ends at midnight today: only day 0 is inside the plan
                scheduleType = ScheduleType.FIXED_TIMES
            ),
            listOf("08:00", "20:00")
        )

        repository.generateRollingDoses(daysAhead = 3)

        assertEquals(2, countEvents())
    }

    @Test
    fun adherenceIsComputedFromStoredDoses() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Adherence", startDate = todayStart, scheduleType = ScheduleType.FIXED_TIMES),
            listOf("08:00", "20:00")
        )
        repository.generateRollingDoses(daysAhead = 0)
        val events = allEvents()
        assertEquals(2, events.size)

        repository.markDoseTaken(events.first().event.id)

        assertEquals(50.0, repository.calculateAdherence(0L, Long.MAX_VALUE), 0.001)
    }

    // ------------------------------------------------------- F1: ingredient ids

    @Test
    fun ingredientIdsRoundTripThroughRoom() = runBlocking {
        val id = repository.savePlan(
            MedicationPlan(
                customName = "Warfarin",
                ingredientIds = listOf(7L, 8L),
                startDate = todayStart,
                isActive = false
            ),
            listOf("08:00")
        )

        val stored = db.medicationPlanDao().getPlanById(id)
        assertNotNull(stored)
        assertEquals(listOf(7L, 8L), stored!!.ingredientIds)
    }

    @Test
    fun interactionCheckIsCalledWithIngredientIds() = runBlocking {
        saveInactivePlan(
            MedicationPlan(
                customName = "Warfarin",
                ingredientIds = listOf(11L, 12L),
                startDate = todayStart
            ),
            listOf("08:00")
        )

        val result = repository.checkPotentialInteractions(listOf(13L))

        assertTrue(result is InteractionCheck.Ok)
        // The candidate's ids and the active plan's ids, never a catalog row_no.
        assertEquals(listOf(listOf(11L, 12L, 13L)), lookupCalls)
    }

    @Test
    fun interactionCheckReturnsTheRowsTheLookupFound() = runBlocking {
        lookup = { ids ->
            listOf(
                InteractionRow(
                    id = 1L,
                    ingredientAId = ids.first(),
                    ingredientBId = ids.last(),
                    ingredientA = "warfarin",
                    ingredientB = "aspirin",
                    severity = "major",
                    status = "matched",
                    sourceRef = "ddinter",
                    sourceVersion = "test-fixture",
                    notice = ""
                )
            )
        }
        saveInactivePlan(
            MedicationPlan(customName = "Warfarin", ingredientIds = listOf(11L), startDate = todayStart),
            listOf("08:00")
        )

        val result = repository.checkPotentialInteractions(listOf(13L))

        assertTrue(result is InteractionCheck.Ok)
        val rows = (result as InteractionCheck.Ok).rows
        assertEquals(1, rows.size)
        assertEquals("major", rows.first().severity)
    }

    @Test
    fun interactionCheckIsUnavailableWithoutCandidateIds() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Warfarin", ingredientIds = listOf(11L), startDate = todayStart),
            listOf("08:00")
        )

        assertEquals(InteractionCheck.Unavailable, repository.checkPotentialInteractions(null))
        assertEquals(InteractionCheck.Unavailable, repository.checkPotentialInteractions(emptyList()))
        assertTrue(lookupCalls.isEmpty())
    }

    @Test
    fun interactionCheckIsOkAndEmptyWhenNothingElseIsTaken() = runBlocking {
        // No active plan carries ingredient ids, so there is nothing to interact with - a real answer.
        val result = repository.checkPotentialInteractions(listOf(13L))

        assertTrue(result is InteractionCheck.Ok)
        assertTrue((result as InteractionCheck.Ok).rows.isEmpty())
        assertTrue(lookupCalls.isEmpty())
    }

    @Test
    fun interactionCheckReportsFailureInsteadOfAnEmptyList() = runBlocking {
        lookup = { throw IllegalStateException("interaction source unavailable") }
        saveInactivePlan(
            MedicationPlan(customName = "Warfarin", ingredientIds = listOf(11L), startDate = todayStart),
            listOf("08:00")
        )

        val result = repository.checkPotentialInteractions(listOf(13L))

        assertTrue(result is InteractionCheck.Failed)
        assertFalse((result as InteractionCheck.Failed).reason.isBlank())
    }
}
