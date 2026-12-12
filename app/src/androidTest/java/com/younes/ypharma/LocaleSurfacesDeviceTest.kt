package com.younes.ypharma

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ActivityScenario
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
    fun initLikeAColdStart() {
        // AppSettings.init() is called from MainActivity.onCreate, so in this process it has not run
        // and the in-memory store is null: updateLanguage alone then sets the state field and writes
        // nothing, and localized() - which reads the preference - still saw English. The first run
        // failed exactly that way. init() here is what the app does on a cold start.
        AppSettings.init(context)
    }

    /** Writes the setting the way the Settings screen does, and reads it back. */
    private fun storedLanguage(language: AppLanguage) {
        AppSettings.updateLanguage(language)
        val stored = context.getSharedPreferences("yp_settings", Context.MODE_PRIVATE)
            .getString("yp_language", null)
        assertTrue(
            "the stored language is $stored, not ${language.raw}: a harness that silently tests the wrong language proves nothing",
            AppLanguage.from(stored) == language,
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
    private fun hasArabicLetters(s: String) = s.any { it in '\u0600'..'\u06FF' }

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
        storedLanguage(AppLanguage.ARABIC)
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

    /**
     * The report's labels follow the document's own language flag, not the stored setting.
     *
     * The preference is set to ENGLISH here on purpose, the opposite of what the assertions expect.
     * The run before this one set the in-memory state to Arabic and left the preference English, and
     * the page came out with an Arabic header above a status column reading "Taken": the copy followed
     * the flag, the labels followed the preference, and an assertion that used the preference passed
     * while the page was wrong. Opposite input is what makes this one able to fail.
     */
    @Test
    fun reportLabelsFollowTheDocumentFlagNotTheStoredSetting() {
        storedLanguage(AppLanguage.ENGLISH)
        val plan = plan()
        val dose = DoseEventWithPlan(
            event = DoseEvent(id = 1L, planId = 1L, scheduledAt = System.currentTimeMillis(), status = DoseStatus.TAKEN),
            plan = plan,
        )

        val arabicCells = MedicationReportPdfGenerator.doseCells(context, dose, arabic = true)
        assertFalse(
            "the status cell came out in Latin letters on an Arabic report: ${arabicCells.status}",
            hasLatinLetters(arabicCells.status),
        )
        assertFalse(
            "the instruction label came out in Latin letters on an Arabic report",
            hasLatinLetters(plan.instructions.label(AppSettings.localizedFor(context, true))),
        )

        // And the other direction, so a fix that hard-codes Arabic cannot pass either.
        val englishCells = MedicationReportPdfGenerator.doseCells(context, dose, arabic = false)
        assertTrue(
            "the status cell came out in Arabic letters on an English report: ${englishCells.status}",
            hasLatinLetters(englishCells.status),
        )
        assertTrue(
            "the instruction label came out in Arabic letters on an English report",
            hasLatinLetters(plan.instructions.label(AppSettings.localizedFor(context, false))),
        )
    }

    /**
     * Switching the app language at runtime must reach the Activity that is recreated afterwards.
     *
     * This is the one way the early-return in AppSettings.localized could bite: it hands the base
     * context back untouched when it already speaks the wanted language, and if the wanted language
     * were read once and remembered, a user who switched to Arabic would keep an English Activity
     * until the next cold start. The title is read from the Activity's own resources, which is the
     * same context the screens draw from.
     */
    @Test
    fun switchingLanguageAtRuntimeChangesWhatTheRecreatedActivityResolves() {
        storedLanguage(AppLanguage.ENGLISH)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var english = ""
            scenario.onActivity { english = it.getString(R.string.title_medication_plans) }
            assertFalse(
                "the Activity resolved Arabic before any switch: $english",
                hasArabicLetters(english),
            )

            storedLanguage(AppLanguage.ARABIC)
            scenario.recreate()

            var arabic = ""
            scenario.onActivity { arabic = it.getString(R.string.title_medication_plans) }
            assertTrue(
                "after switching the app to Arabic and recreating the Activity, the title still " +
                    "came out without Arabic letters: $arabic",
                hasArabicLetters(arabic),
            )
        }
    }
}
