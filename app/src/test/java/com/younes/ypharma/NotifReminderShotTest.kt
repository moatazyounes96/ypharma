package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.reminders.data.DoseEvent
import com.younes.ypharma.reminders.data.DoseEventWithPlan
import com.younes.ypharma.reminders.data.DoseInboxState
import com.younes.ypharma.reminders.data.DoseStatus
import com.younes.ypharma.reminders.data.doseInboxRows
import com.younes.ypharma.reminders.data.MedicationPlan
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.NotificationsFrameOverride
import com.younes.ypharma.ui.screens2.NotificationsLocalRowsOverride
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The reminder half of the inbox, rendered from real dose entities.
 *
 * Nothing is hand-written as a row: each cell builds a real MedicationPlan, a real DoseEvent and a
 * real DoseInboxState, runs them through the same pure mapper the app uses, and lets the screen do
 * its own merge, classification, counts and day grouping. The two overrides are the ones the screen
 * already had for frames - the server half (a unit test has no network) and the local half (a test
 * has no device database) - so what these frames show is what the screen draws for real data.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class NotifReminderShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()
    private val hour = 60 * 60 * 1000L

    private fun at(daysAgo: Long, hour: Int): String =
        LocalDate.now(zone).minusDays(daysAgo).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

    /** One Talk row on the server side, so the filter bar shows a Talk count beside the reminders. */
    private fun serverItems(ar: Boolean): List<InboxItem> = listOf(
        InboxItem(
            id = "t1",
            title = "Talk",
            body = if (ar) "moataz عمل لايك على البوست بتاعك" else "moataz liked your post",
            createdAt = at(0, 7),
            unread = true,
            kind = "post",
            target = "p1",
        ),
    )

    /**
     * A real dose, one plan and one dose event, run through the same pure mapper the app uses. The
     * only thing the test supplies is the clock and the inbox state; nothing is hand-written into a
     * row that the app would not produce itself.
     */
    private fun localRows(minutesAgo: Long, dismissed: Boolean = false, seen: Boolean = false) {
        val now = System.currentTimeMillis()
        val scheduledAt = now - minutesAgo * 60 * 1000
        val plan = MedicationPlan(
            id = 7,
            customName = "أوجمنتين",
            strengthText = "1 g",
            doseAmount = 1.0,
            doseUnit = "قرص",
            startDate = now - 3L * 24 * hour,
        )
        val event = DoseEvent(id = 11, planId = 7, scheduledAt = scheduledAt, status = DoseStatus.PENDING)
        val state = DoseInboxState(
            eventId = 11,
            seenAt = if (seen) now - 60_000 else null,
            dismissedAt = if (dismissed) now - 30_000 else null,
        )
        NotificationsLocalRowsOverride = doseInboxRows(
            listOf(DoseEventWithPlan(event, plan)),
            mapOf(11L to state),
            now,
        )
    }

    @After
    fun tearDown() {
        NotificationsFrameOverride = null
        NotificationsLocalRowsOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    /** Renders the real screen with the local rows already in hand, then captures the frame. */
    private fun shot(
        name: String,
        dark: Boolean,
        ar: Boolean = true,
        expectDoseRow: Boolean = true,
        tap: (() -> Unit)? = null,
    ) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    NotificationsScreen(arabic = ar)
                }
            }
        }
        rule.waitForIdle()
        // The medicine is the row's own line, so the node's text is the medicine plus what the row is
        // asking; substring because the whole line is one Text.
        val doseRows = rule.onAllNodesWithText("أوجمنتين", substring = true).fetchSemanticsNodes().size
        if (expectDoseRow) assertEquals(1, doseRows) else assertEquals(0, doseRows)
        tap?.invoke()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("notif-after-$name.png")
    }

    @Test
    fun reminderDue() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-due", dark = true)
    }

    @Test
    fun reminderMissed() {
        localRows(minutesAgo = 4 * 60)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-missed", dark = true)
    }

    @Test
    fun reminderDismissed() {
        // The row is gone because the inbox state says he pressed the X; the mapper is the real one.
        localRows(minutesAgo = 10, dismissed = true)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-dismissed", dark = true, expectDoseRow = false)
    }

    @Test
    fun reminderTabSelected() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-tab", dark = true, tap = {
            rule.onNodeWithText("التذكيرات").performClick()
        })
    }
}
