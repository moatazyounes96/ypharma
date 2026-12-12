package com.younes.ypharma

import android.content.Context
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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.reminders.data.DoseEvent
import com.younes.ypharma.reminders.data.MedicationPlan
import com.younes.ypharma.reminders.data.RemindersDatabase
import com.younes.ypharma.reminders.data.dismissDoseRow
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.NotificationsFrameOverride
import com.younes.ypharma.ui.screens2.NotificationsLocalDbOverride
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The reminder half of the inbox, rendered from a real database.
 *
 * The rows are not seeded into the screen: they are written into an in-memory reminders database
 * through the same DAOs the app uses, and the screen reads them through the real merge, the real
 * classifier and the real counts. Only the server half is replaced, by the test-only frame override
 * the screen already had, because a unit test has no network.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class NotifReminderShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()
    private var db: RemindersDatabase? = null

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

    /** A dose that came due [minutesAgo] minutes ago, in a real in-memory reminders database. */
    private fun seedDose(minutesAgo: Long): RemindersDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, RemindersDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        runBlocking {
            val now = System.currentTimeMillis()
            val planId = database.medicationPlanDao().insertPlan(
                MedicationPlan(
                    customName = "أوجمنتين",
                    strengthText = "1 g",
                    doseAmount = 1.0,
                    doseUnit = "قرص",
                    startDate = now - 3L * 24 * 60 * 60 * 1000,
                )
            )
            database.doseEventDao().insertEvents(
                listOf(
                    DoseEvent(
                        planId = planId,
                        scheduledAt = now - minutesAgo * 60 * 1000,
                    )
                )
            )
        }
        NotificationsLocalDbOverride = database
        return database
    }

    @After
    fun tearDown() {
        NotificationsFrameOverride = null
        NotificationsLocalDbOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        db?.close()
        db = null
    }

    /** Renders the real screen, waits for the local rows to arrive, then captures the frame. */
    private fun shot(name: String, dark: Boolean, ar: Boolean = true, tap: (() -> Unit)? = null) {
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
        // The local half arrives from Room on a background thread, so wait for a row to exist rather
        // than capturing an empty list.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText(if (ar) "أوجمنتين" else "Augmentin").fetchSemanticsNodes().isNotEmpty() ||
                name.endsWith("dismissed")
        }
        tap?.invoke()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("notif-after-$name.png")
    }

    @Test
    fun reminderDue() {
        seedDose(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-due", dark = true)
    }

    @Test
    fun reminderMissed() {
        seedDose(minutesAgo = 4 * 60)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-missed", dark = true)
    }

    @Test
    fun reminderDismissed() {
        val database = seedDose(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        // The same write the confirm dialog performs when he presses the X on the row.
        runBlocking {
            val eventId = database.doseEventDao().getEventsBetweenDirect(0, Long.MAX_VALUE).first().event.id
            dismissDoseRow(database, eventId)
        }
        shot("dark-ar-reminder-dismissed", dark = true, tap = null)
    }

    @Test
    fun reminderTabSelected() {
        seedDose(minutesAgo = 10)
        NotificationsFrameOverride = serverItems(ar = true)
        shot("dark-ar-reminder-tab", dark = true, tap = {
            rule.onNodeWithText("التذكيرات").performClick()
        })
    }
}
