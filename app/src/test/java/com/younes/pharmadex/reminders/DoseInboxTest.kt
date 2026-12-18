package com.younes.pharmadex.reminders

import com.younes.pharmadex.reminders.data.DOSE_DUE_WINDOW_MS
import com.younes.pharmadex.reminders.data.DoseEvent
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.DoseInboxKind
import com.younes.pharmadex.reminders.data.DoseInboxState
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.doseInboxKind
import com.younes.pharmadex.reminders.data.doseInboxRows
import com.younes.pharmadex.reminders.data.formatDoseAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rule for what a dose looks like in the inbox, and when it stops being an inbox item.
 *
 * One dose is at most one row: it appears when the dose comes due, and moves to missed once the
 * window closes without a Taken. The window is the same three hours the worker waits before it
 * marks an overdue dose MISSED, so the inbox and the worker cannot disagree about the same dose.
 */
class DoseInboxTest {

    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1000L

    private fun event(
        id: Long = 1,
        status: DoseStatus = DoseStatus.PENDING,
        scheduledAt: Long = now,
        rescheduledAt: Long? = null,
    ) = DoseEvent(
        id = id,
        planId = 7,
        scheduledAt = scheduledAt,
        status = status,
        rescheduledAt = rescheduledAt,
    )

    private fun plan(name: String = "أوجمنتين", amount: Double = 1.0, unit: String = "قرص") = MedicationPlan(
        id = 7,
        customName = name,
        strengthText = "1 g",
        doseAmount = amount,
        doseUnit = unit,
        startDate = now - 30L * 24 * hour,
    )

    @Test
    fun aDoseStillInTheFutureIsNotInTheInbox() {
        assertNull(doseInboxKind(event(scheduledAt = now + hour), null, now))
    }

    @Test
    fun aDoseInsideItsWindowIsDue() {
        assertEquals(DoseInboxKind.DUE, doseInboxKind(event(scheduledAt = now - hour), null, now))
    }

    @Test
    fun aDoseExactlyAtTheWindowEdgeIsAlreadyMissed() {
        assertEquals(
            DoseInboxKind.MISSED,
            doseInboxKind(event(scheduledAt = now - DOSE_DUE_WINDOW_MS), null, now),
        )
    }

    @Test
    fun aSnoozedDoseFollowsItsSnoozedTime() {
        val snoozed = event(
            status = DoseStatus.SNOOZED,
            scheduledAt = now - 6 * hour,
            rescheduledAt = now - 10 * 60 * 1000L,
        )
        assertEquals(DoseInboxKind.DUE, doseInboxKind(snoozed, null, now))
    }

    @Test
    fun aDoseTheWorkerAlreadyMissedStaysMissed() {
        assertEquals(
            DoseInboxKind.MISSED,
            doseInboxKind(event(status = DoseStatus.MISSED, scheduledAt = now - 5 * hour), null, now),
        )
    }

    @Test
    fun takenAndSkippedDosesAreNotInTheInbox() {
        assertNull(doseInboxKind(event(status = DoseStatus.TAKEN), null, now))
        assertNull(doseInboxKind(event(status = DoseStatus.SKIPPED), null, now))
    }

    @Test
    fun aDismissedRowIsGoneWhateverTheDoseIsDoing() {
        val dismissed = DoseInboxState(eventId = 1, seenAt = now - hour, dismissedAt = now - 30 * 60 * 1000L)
        assertNull(doseInboxKind(event(scheduledAt = now - hour), dismissed, now))
        assertNull(doseInboxKind(event(status = DoseStatus.MISSED), dismissed, now))
    }

    @Test
    fun aRowIsNewUntilTheInboxShowsIt() {
        val fresh = doseInboxRows(
            listOf(DoseEventWithPlan(event(scheduledAt = now - hour), plan())),
            emptyMap(),
            now,
        )
        assertTrue(fresh.single().unread)
        val seen = doseInboxRows(
            listOf(DoseEventWithPlan(event(scheduledAt = now - hour), plan())),
            mapOf(1L to DoseInboxState(eventId = 1, seenAt = now - 60_000L)),
            now,
        )
        assertEquals(false, seen.single().unread)
    }

    @Test
    fun theRowsAreNewestFirstAndCarryTheMedicine() {
        val rows = doseInboxRows(
            listOf(
                DoseEventWithPlan(event(id = 1, scheduledAt = now - 2 * hour), plan(name = "أول")),
                DoseEventWithPlan(event(id = 2, scheduledAt = now - 10 * 60 * 1000L), plan(name = "تاني")),
            ),
            emptyMap(),
            now,
        )
        assertEquals(listOf("تاني", "أول"), rows.map { it.medicine })
        assertEquals("1 قرص", rows.first().amount)
    }

    @Test
    fun theAmountReadsLikeAPersonWroteIt() {
        assertEquals("1", formatDoseAmount(1.0))
        assertEquals("0.5", formatDoseAmount(0.5))
        assertEquals("2", formatDoseAmount(2.0))
    }
}
