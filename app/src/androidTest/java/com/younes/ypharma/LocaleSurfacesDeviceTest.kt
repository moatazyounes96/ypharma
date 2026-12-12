package com.younes.ypharma

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.younes.ypharma.reminders.data.DoseEvent
import com.younes.ypharma.reminders.data.DoseEventWithPlan
import com.younes.ypharma.reminders.data.DoseStatus
import com.younes.ypharma.reminders.data.MealInstruction
import com.younes.ypharma.reminders.data.MedicationPlan
import com.younes.ypharma.reminders.data.ScheduleType
import com.younes.ypharma.reminders.export.MedicationReportPdfGenerator
import com.younes.ypharma.reminders.notification.NotificationHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import java.util.Calendar

/**
 * The app's language, on a device whose system language is English.
 *
 * This is the one test in the whole thread that cannot be an artefact of a rendering qualifier: it
 * runs on an emulator whose locale is English, sets the app's own language to Arabic, and then reads
 * back what each non-Compose surface actually produced. Before the fix, every one of these came out
 * English while the screens were Arabic.
 */
@RunWith(AndroidJUnit4::class)
class LocaleSurfacesDeviceTest {

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * API 34 drops a notification posted without POST_NOTIFICATIONS, and `notify()` fails silently:
     * the first run of this class failed here with "no notification was posted", which was the
     * harness, not the app. Granting it is the state a user is in after allowing notifications.
     */
    @get:Rule
    val notificationPermission: TestRule =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            TestRule { base, _ -> base }
        }

    @Before
    fun appIsArabic() {
        // AppSettings.init() is called from MainActivity.onCreate, so in this process it has not run
        // and the in-memory store is null: updateLanguage alone then sets the state field and writes
        // nothing, and localized() - which reads the preference - still saw English. The first run
        // failed exactly that way. init() here is what the app does on a cold start.
        AppSettings.init(context)
        AppSettings.updateLanguage(AppLanguage.ARABIC)
        // A harness that silently tests English proves nothing, so the setting is read back.
        val stored = context.getSharedPreferences("yp_settings", Context.MODE_PRIVATE)
            .getString("yp_language", null)
        assertTrue(
            "the stored language is $stored, not arabic: the rest of this class would be testing English",
            AppLanguage.from(stored) == AppLanguage.ARABIC,
        )
    }

    private fun plan() = MedicationPlan(
        id = 1L,
        customName = "أموكسيسيلين",
        strengthText = "500 mg",
        form = com.younes.ypharma.reminders.data.DosageForm.TABLET,
        doseAmount = 1.0,
        doseUnit = "قرص",
        instructions = MealInstruction.AFTER_MEAL,
        startDate = Calendar.getInstance().timeInMillis,
        scheduleType = ScheduleType.FIXED_TIMES,
    )

    private fun hasLatinLetters(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

    @Test
    fun theDeviceSpeaksEnglishSoTheTestIsMeaningful() {
        val systemLocale = context.resources.configuration.locales[0]
        assertTrue(
            "this test only proves anything on an English device; it is ${systemLocale.language}",
            systemLocale.language == "en",
        )
    }

    @Test
    fun notificationIsArabic() {
        val plan = plan()
        val dose = DoseEventWithPlan(
            event = DoseEvent(id = 99L, planId = 1L, scheduledAt = System.currentTimeMillis(), status = DoseStatus.PENDING),
            plan = plan,
        )
        val manager0 = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue(
            "notifications are disabled for this app, so nothing can post (harness, not the app)",
            NotificationManagerCompat.from(context).areNotificationsEnabled(),
        )
        NotificationHelper.createNotificationChannels(context)
        NotificationHelper.showDoseNotification(context, dose)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // The post is asynchronous on the main looper; give it a moment, then read it back.
        val deadline = System.currentTimeMillis() + 5_000
        var title: String? = null
        while (System.currentTimeMillis() < deadline) {
            android.os.SystemClock.sleep(100)
            val posted = manager.activeNotifications.firstOrNull { it.id == NotificationHelper.doseNotificationId(99L) }
            title = posted?.notification?.extras?.getCharSequence("android.title")?.toString()
            if (!title.isNullOrBlank()) break
        }
        assertTrue(
            "no notification was posted although notifications are enabled (active ids: " +
                manager.activeNotifications.map { it.id } + ")",
            !title.isNullOrBlank(),
        )
        assertFalse("the notification title came out in Latin letters: $title", hasLatinLetters(title!!))

        manager.cancel(NotificationHelper.doseNotificationId(99L))
    }

    @Test
    fun reportLabelsAreArabic() {
        val plan = plan()
        val dose = DoseEventWithPlan(
            event = DoseEvent(id = 1L, planId = 1L, scheduledAt = System.currentTimeMillis(), status = DoseStatus.TAKEN),
            plan = plan,
        )
        val cells = MedicationReportPdfGenerator.doseCells(context, dose, arabic = true)
        assertFalse("the status cell came out in Latin letters: ${cells.status}", hasLatinLetters(cells.status))
        assertFalse(
            "the instruction label came out in Latin letters",
            hasLatinLetters(plan.instructions.label(AppSettings.localized(context))),
        )
    }
}
