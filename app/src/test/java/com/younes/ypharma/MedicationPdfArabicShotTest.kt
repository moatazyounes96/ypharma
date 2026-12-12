package com.younes.ypharma

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.ypharma.reminders.data.DoseEvent
import com.younes.ypharma.reminders.data.DoseEventWithPlan
import com.younes.ypharma.reminders.data.DoseStatus
import com.younes.ypharma.reminders.data.MealInstruction
import com.younes.ypharma.reminders.data.MedicationPlan
import com.younes.ypharma.reminders.data.MedicationPlanWithDetails
import com.younes.ypharma.reminders.data.PlanTime
import com.younes.ypharma.reminders.data.ScheduleType
import com.younes.ypharma.reminders.export.MedicationReportPdfGenerator
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/**
 * The Arabic report's page, drawn and looked at.
 *
 * What this proves and what it does not, stated here because the difference matters:
 *
 * - It proves the layout draws, in Cairo, with Arabic text and the app's numerals, on a canvas at
 *   the PDF's own page size. That is what a person would see.
 * - It does NOT prove the PDF file. Robolectric does not implement PdfDocument (the writer throws
 *   "document is closed" at startPage), so a PDF cannot be produced in this harness at all, let
 *   alone rendered. The file is proven on a device or an emulator, where the report is generated,
 *   pulled and its page imaged; that is a separate job and this test is not a substitute for it.
 *
 * The frame is written next to the test so the frames workflow uploads it with the rest.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The language-region qualifier goes FIRST: Android orders qualifiers and Robolectric rejects
// them out of order (Qualifiers.java:35).
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class MedicationPdfArabicShotTest {

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
    }

    private fun at(hour: Int, minute: Int): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun arabicPageDraws() {
        AppSettings.language = AppLanguage.ARABIC
        val context = ApplicationProvider.getApplicationContext<Context>()

        val plan = MedicationPlan(
            id = 1L,
            customName = "أموكسيسيلين",
            strengthText = "500 mg",
            form = com.younes.ypharma.reminders.data.DosageForm.TABLET,
            doseAmount = 1.0,
            doseUnit = "قرص",
            instructions = MealInstruction.AFTER_MEAL,
            startDate = at(0, 0),
            scheduleType = ScheduleType.FIXED_TIMES,
        )
        val details = MedicationPlanWithDetails(
            plan = plan,
            times = listOf(PlanTime(id = 1L, planId = 1L, timeOfDay = "08:00")),
            stock = null,
        )
        val dose = DoseEventWithPlan(
            event = DoseEvent(id = 1L, planId = 1L, scheduledAt = at(8, 0), status = DoseStatus.TAKEN),
            plan = plan,
        )

        // The PDF's own page size (595 x 842 pt), doubled so the frame is legible.
        val bitmap = Bitmap.createBitmap(1190, 1684, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        MedicationReportPdfGenerator.drawReport(
            canvas = Canvas(bitmap),
            context = context,
            profileName = "مواتز",
            adherenceRate = 82.5,
            activePlans = listOf(details),
            recentDoses = listOf(dose),
            arabic = true,
        )

        // Not blank: at least one pixel differs from the white we erased it to. A page of invisible
        // text - what a missing Arabic typeface produces - fails here.
        var ink = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if (bitmap.getPixel(x, y) != Color.WHITE) ink++
                x += 4
            }
            y += 4
        }
        assertTrue("the drawn page is blank", ink > 100)

        FileOutputStream(File("rem-pdf-ar-page1.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
