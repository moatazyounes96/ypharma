package com.younes.pharmadex.reminders

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.reminders.data.DoseEvent
import com.younes.pharmadex.reminders.data.DoseInboxKind
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.dismissDoseRow
import com.younes.pharmadex.reminders.data.loadDoseInboxRows
import com.younes.pharmadex.reminders.data.markDoseRowsSeen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The line this whole feature must not cross: dismissing a reminder row is an inbox action and
 * records nothing about the medication.
 *
 * An inbox X that marked a dose as handled would make an adherence report claim he took something
 * he only swiped away. These tests drive the real database and the real inbox functions and then
 * read the dose back, so the guarantee is checked where it could actually break.
 */
@RunWith(AndroidJUnit4::class)
class DoseInboxAdherenceTest {

    private lateinit var db: RemindersDatabase
    private val hour = 60 * 60 * 1000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RemindersDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seedDose(scheduledAt: Long, status: DoseStatus = DoseStatus.PENDING): Long {
        val planId = db.medicationPlanDao().insertPlan(
            MedicationPlan(
                customName = "أوجمنتين",
                strengthText = "1 g",
                doseAmount = 1.0,
                doseUnit = "قرص",
                startDate = scheduledAt - 24 * hour,
            )
        )
        return db.doseEventDao()
            .insertEvents(listOf(DoseEvent(planId = planId, scheduledAt = scheduledAt, status = status)))
            .first()
    }

    @Test
    fun dismissingARowLeavesTheDoseExactlyWhereItWas() = runBlocking {
        val now = System.currentTimeMillis()
        val id = seedDose(now - 10 * 60 * 1000L)

        val before = loadDoseInboxRows(db, now)
        assertEquals(1, before.size)
        assertEquals(DoseInboxKind.DUE, before.single().kind)
        assertTrue(before.single().unread)

        // The inbox shows it, then he presses the X.
        markDoseRowsSeen(db, listOf(id), now)
        dismissDoseRow(db, id, now)

        assertTrue(loadDoseInboxRows(db, now).isEmpty())
        val event = db.doseEventDao().getEventById(id)!!
        assertEquals(DoseStatus.PENDING, event.status)
        assertNull(event.actedAt)
        assertEquals(0, event.snoozeCount)
    }

    @Test
    fun dismissingARowDoesNotMoveTheAdherenceNumbers() = runBlocking {
        val now = System.currentTimeMillis()
        val dayStart = now - 24 * hour
        val dayEnd = now + 24 * hour
        val id = seedDose(now - 10 * 60 * 1000L)

        val takenBefore = db.doseEventDao().countTakenBetween(dayStart, dayEnd)
        val totalBefore = db.doseEventDao().countTotalScheduledBetween(dayStart, dayEnd)

        dismissDoseRow(db, id, now)

        assertEquals(takenBefore, db.doseEventDao().countTakenBetween(dayStart, dayEnd))
        assertEquals(totalBefore, db.doseEventDao().countTotalScheduledBetween(dayStart, dayEnd))
        assertEquals(0, db.doseEventDao().countTakenBetween(dayStart, dayEnd))
    }

    @Test
    fun aDoseDismissedAndNeverTakenIsStillMissed() = runBlocking {
        val now = System.currentTimeMillis()
        val dayStart = now - 24 * hour
        val dayEnd = now + 24 * hour
        val id = seedDose(now - 10 * 60 * 1000L)

        dismissDoseRow(db, id, now)

        // The window closes and the worker does what it always does; the inbox had no part in it.
        db.doseEventDao().updateStatus(id, DoseStatus.MISSED, null)

        assertEquals(DoseStatus.MISSED, db.doseEventDao().getEventById(id)!!.status)
        // The report's own rule (AdherenceHistoryScreen): missed over resolved.
        val resolved = listOf(DoseStatus.TAKEN, DoseStatus.MISSED, DoseStatus.SKIPPED)
        val doses = db.doseEventDao().getEventsBetweenDirect(dayStart, dayEnd).map { it.event }
        assertEquals(1, doses.count { it.status == DoseStatus.MISSED })
        assertEquals(1, doses.count { it.status in resolved })
        // And the row stays out of the inbox, because he already dismissed it.
        assertTrue(loadDoseInboxRows(db, now + 4 * hour).isEmpty())
    }

    @Test
    fun aDoseWhoseWindowClosedReadsAsMissedWithoutTheInboxWritingAnything() = runBlocking {
        val now = System.currentTimeMillis()
        val id = seedDose(now - 4 * hour)

        val rows = loadDoseInboxRows(db, now)
        assertEquals(DoseInboxKind.MISSED, rows.single().kind)
        // Reading is not writing: the worker owns the status, the inbox only reports it.
        assertEquals(DoseStatus.PENDING, db.doseEventDao().getEventById(id)!!.status)
    }
}
