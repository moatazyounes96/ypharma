package com.younes.pharmadex.reminders

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.reminders.data.ScheduleType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.TimeZone

/**
 * F18: this file used to assert its own arithmetic - e.g. `assertEquals(16, (7 + 1) * 2)` - which
 * could never fail no matter what generateRollingDoses() did. Every case below now runs the real
 * generator against a real in-memory Room database and counts the rows it actually wrote.
 *
 * The DDInter lookup is stubbed out: the bundled core.db is not available in a unit test.
 */
@RunWith(AndroidJUnit4::class)
class ScheduleGenerationTest {

    private lateinit var db: RemindersDatabase
    private lateinit var repository: RemindersRepository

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
        repository = RemindersRepository(db) { emptyList() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    /** Saves inactive, then activates in the DAO, so only generateRollingDoses() creates events. */
    private suspend fun saveInactivePlan(plan: MedicationPlan, times: List<String>): Long {
        val id = repository.savePlan(plan.copy(isActive = false), times)
        db.medicationPlanDao().setPlanActive(id, true)
        return id
    }

    private suspend fun countEvents(): Int =
        db.doseEventDao().countTotalScheduledBetween(0L, Long.MAX_VALUE)

    private suspend fun allEvents(): List<DoseEventWithPlan> =
        db.doseEventDao().getEventsBetweenDirect(0L, Long.MAX_VALUE)

    @Test
    fun testFixedTimesScheduleGeneration() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Fixed", startDate = todayStart, scheduleType = ScheduleType.FIXED_TIMES),
            listOf("08:00", "20:00")
        )

        repository.generateRollingDoses(daysAhead = 7)

        // 8 days (day 0 through 7) * 2 times = 16 rows actually written.
        assertEquals(16, countEvents())
    }

    @Test
    fun testEveryNHoursInterval() = runBlocking {
        saveInactivePlan(
            MedicationPlan(
                customName = "Interval",
                startDate = todayStart,
                scheduleType = ScheduleType.EVERY_N_HOURS,
                intervalHours = 8
            ),
            listOf("08:00")
        )

        repository.generateRollingDoses(daysAhead = 1)

        // 3 doses per 24 h (08:00, 16:00, 00:00); the two-day window holds 5 of them.
        assertEquals(5, countEvents())
    }

    @Test
    fun testWeekdaysBitmask() = runBlocking {
        // Mon = bit 0, Wed = bit 2, Fri = bit 4 -> mask 21
        val mask = (1 shl 0) or (1 shl 2) or (1 shl 4)
        saveInactivePlan(
            MedicationPlan(
                customName = "Weekdays",
                startDate = todayStart,
                scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
                weekdaysMask = mask
            ),
            listOf("09:00")
        )

        repository.generateRollingDoses(daysAhead = 6)

        // One 7-day window contains exactly one Monday, one Wednesday and one Friday.
        assertEquals(3, countEvents())
        val allowed = setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)
        val cal = Calendar.getInstance()
        for (item in allEvents()) {
            cal.timeInMillis = item.event.scheduledAt
            assertTrue(
                "unexpected weekday ${cal.get(Calendar.DAY_OF_WEEK)}",
                cal.get(Calendar.DAY_OF_WEEK) in allowed
            )
        }
    }

    @Test
    fun testPlanEndDateLimitation() = runBlocking {
        val endOfDayTwo = todayStart + 2 * 86400000L
        saveInactivePlan(
            MedicationPlan(
                customName = "Bounded",
                startDate = todayStart,
                endDate = endOfDayTwo,
                scheduleType = ScheduleType.FIXED_TIMES
            ),
            listOf("08:00", "20:00")
        )

        repository.generateRollingDoses(daysAhead = 7)

        // Days 0, 1 and 2 are inside the plan; day 3 onwards is not.
        assertEquals(6, countEvents())
        for (item in allEvents()) {
            assertTrue(item.event.scheduledAt <= endOfDayTwo + 86400000L - 1)
        }
    }

    @Test
    fun testMidnightCrossingEpochCalculation() = runBlocking {
        saveInactivePlan(
            MedicationPlan(
                customName = "Crossing",
                startDate = todayStart,
                scheduleType = ScheduleType.EVERY_N_HOURS,
                intervalHours = 2
            ),
            listOf("23:30")
        )

        repository.generateRollingDoses(daysAhead = 1)

        // 23:30 + 2 h lands on 01:30 the next day, and the generator must have written it.
        val cal = Calendar.getInstance()
        val crossed = allEvents().any { item ->
            cal.timeInMillis = item.event.scheduledAt
            cal.get(Calendar.HOUR_OF_DAY) == 1 && cal.get(Calendar.MINUTE) == 30
        }
        assertTrue("no 01:30 dose was generated after the 23:30 one", crossed)
    }

    @Test
    fun testAdherenceCalculation() = runBlocking {
        saveInactivePlan(
            MedicationPlan(customName = "Adherence", startDate = todayStart, scheduleType = ScheduleType.FIXED_TIMES),
            listOf("08:00", "20:00")
        )
        repository.generateRollingDoses(daysAhead = 0)
        val events = allEvents()
        assertEquals(2, events.size)

        repository.markDoseTaken(events.first().event.id)

        // 1 of 2 doses taken -> 50 %, computed by the repository from the stored rows.
        assertEquals(50.0, repository.calculateAdherence(0L, Long.MAX_VALUE), 0.001)
    }
}
