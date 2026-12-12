package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import com.younes.ypharma.ui.screens2.NotificationsDismissOverride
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
 *
 * Do not "fix" this by letting the screen read the reminders database inside the frame render. The
 * earlier version did, and the render deadlocked: the screen waited on a database the test never
 * released, so the frame never came out. The rows go in as values through the override, and the
 * database path is covered where it belongs, by the DAO and adherence tests.
 *
 * The row is rendered in all four themes, standard and glass, light and dark, in Arabic: the tile's
 * tint, the pill and the unread wash all come from the theme tokens, so a row that only looks right
 * in the theme it was built in is a real failure and not a matter of taste.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class NotifReminderShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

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
        NotificationsDismissOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    /** Renders the real screen with the local rows already in hand, then captures the frame. */
    private fun shot(
        name: String,
        dark: Boolean,
        ar: Boolean = true,
        style: ThemeStyle = ThemeStyle.STANDARD,
        expectDoseRow: Boolean = true,
        tap: (() -> Unit)? = null,
    ) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setShotContent {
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
        rule.captureShotFrame("notif-after-$name.png")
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

    /**
     * The reminder row in the themes the first set did not cover. The row is new, so it was built in
     * one theme and the question is whether it is only right there: the tile's tint, the pill and the
     * unread wash all come from the theme tokens, and a light surface is where a 12-16% tint is most
     * likely to disappear. Arabic in all four, because the row's own line carries the medicine.
     */
    @Test
    fun reminderDueLight() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("light-ar-reminder-due", dark = false)
    }

    @Test
    fun reminderDueGlassDark() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("glass-dark-ar-reminder-due", dark = true, style = ThemeStyle.GLASS)
    }

    @Test
    fun reminderDueGlassLight() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("glass-light-ar-reminder-due", dark = false, style = ThemeStyle.GLASS)
    }

    @Test
    fun reminderMissedGlassDark() {
        localRows(minutesAgo = 4 * 60)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("glass-dark-ar-reminder-missed", dark = true, style = ThemeStyle.GLASS)
    }

    @Test
    fun reminderMissedGlassLight() {
        localRows(minutesAgo = 4 * 60)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("glass-light-ar-reminder-missed", dark = false, style = ThemeStyle.GLASS)
    }

    /** Missed in the light theme: the muted state's tint is the one that has to hold on a pale card. */
    @Test
    fun reminderMissedLight() {
        localRows(minutesAgo = 4 * 60)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("light-ar-reminder-missed", dark = false)
    }

    // ---- the same pair with the row read, so the unread wash is not doing the work: what is left
    // is the tile and the pill, which is the whole of the muted treatment.
    @Test
    fun reminderDueReadDark() {
        localRows(minutesAgo = 10, seen = true)
        NotificationsFrameOverride = serverItems(ar = true).map { it.copy(unread = false) }
        shot("dark-ar-reminder-due-read", dark = true)
    }

    @Test
    fun reminderMissedReadDark() {
        localRows(minutesAgo = 4 * 60, seen = true)
        NotificationsFrameOverride = serverItems(ar = true).map { it.copy(unread = false) }
        shot("dark-ar-reminder-missed-read", dark = true)
    }

    @Test
    fun reminderDueReadLight() {
        localRows(minutesAgo = 10, seen = true)
        NotificationsFrameOverride = serverItems(ar = true).map { it.copy(unread = false) }
        shot("light-ar-reminder-due-read", dark = false)
    }

    @Test
    fun reminderMissedReadLight() {
        localRows(minutesAgo = 4 * 60, seen = true)
        NotificationsFrameOverride = serverItems(ar = true).map { it.copy(unread = false) }
        shot("light-ar-reminder-missed-read", dark = false)
    }

    @Test
    fun reminderTabSelected() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-tab", dark = true, tap = {
            rule.onNodeWithText("التذكيرات").performClick()
        })
    }

    /**
     * The same dismissal, but driven the way he drives it: press the row's X, confirm, and capture
     * what is left. The static cell above proves the mapper drops a dismissed row; this one proves
     * the header pill recounts. Two rows are unread when the frame opens, the dose row is dismissed
     * on screen, and the pill has to fall to one at the same moment the list does - it counts unread
     * rows that are still present, not a number frozen when the visit started.
     */
    @Test
    fun reminderDismissedByTapRecountsPill() {
        localRows(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        // A frame render has no device database, so the dismissal write is redirected and counted.
        // That the write records nothing about the dose is the adherence test's job, not the frame's.
        val dismissed = mutableListOf<Long>()
        NotificationsDismissOverride = { dismissed += it }
        shot("dark-ar-reminder-dismissed-live", dark = true, expectDoseRow = true, tap = {
            rule.onAllNodesWithContentDescription("حذف الإشعار")[0].performClick()
            rule.waitForIdle()
            rule.onNodeWithText("حذف").performClick()
            rule.waitForIdle()
            // The row leaves the list and the pill drops with it, in the same frame.
            assertEquals(
                0,
                rule.onAllNodesWithText("أوجمنتين", substring = true).fetchSemanticsNodes().size,
            )
            assertEquals(1, rule.onAllNodesWithText("1 جديد").fetchSemanticsNodes().size)
            assertEquals(listOf(11L), dismissed)
        })
    }
}
