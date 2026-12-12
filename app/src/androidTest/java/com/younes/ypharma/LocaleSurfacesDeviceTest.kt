package com.younes.ypharma

import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
import org.junit.Test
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

    @Before
    fun appIsArabic() {
        // Both the in-memory setting and the stored one: the helper reads the preference, because it
        // has to be right before AppSettings.init() has run.
        AppSettings.updateLanguage(AppLanguage.ARABIC)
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
        assertTrue("no notification was posted", !title.isNullOrBlank())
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
