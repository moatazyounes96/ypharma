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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/**
 * The Arabic report, paginated, with forty-five doses.
 *
 * The report used to stop at eight doses on a single page and say nothing, which made it a clinical
 * record that was silently short. The defect only shows with more doses than fit, so the fixture
 * holds twelve: the test asserts that every dose lands on some page, that the report needs more than
 * one page, and then renders pages one and two so the break can be looked at.
 *
 * What this proves and what it does not: it proves the layout and the drawing, in Cairo, in Arabic,
 * with the app's numerals. It does NOT prove the PDF file - Robolectric does not implement
 * PdfDocument - so the file, its page count and its byte size are proven on a device.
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

    private fun plan(id: Long, name: String) = MedicationPlan(
        id = id,
        customName = name,
        strengthText = "500 mg",
        form = com.younes.ypharma.reminders.data.DosageForm.TABLET,
        doseAmount = 1.0,
        doseUnit = "قرص",
        instructions = MealInstruction.AFTER_MEAL,
        startDate = at(0, 0),
        scheduleType = ScheduleType.FIXED_TIMES,
    )

    @Test
    fun twelveDosesPaginate() {
        AppSettings.language = AppLanguage.ARABIC
        val context = ApplicationProvider.getApplicationContext<Context>()

        val first = plan(1L, "أموكسيسيلين")
        val second = plan(2L, "باراسيتامول")
        val details = listOf(
            MedicationPlanWithDetails(first, listOf(PlanTime(id = 1L, planId = 1L, timeOfDay = "08:00")), null),
            MedicationPlanWithDetails(second, listOf(PlanTime(id = 2L, planId = 2L, timeOfDay = "20:00")), null),
        )
        // The old report stopped at eight because that was a hard cap, not the geometry: at 16pt a
        // row, one page holds about thirty. So the fixture carries forty-five - three days of
        // twice-daily doses for two plans - which is what actually forces a page break.
        val doses = (0 until 45).map { i ->
            DoseEventWithPlan(
                event = DoseEvent(
                    id = i + 1L,
                    planId = if (i % 2 == 0) 1L else 2L,
                    scheduledAt = at(8, 0) - i * 3L * 60L * 60L * 1000L,
                    status = if (i % 3 == 0) DoseStatus.TAKEN else DoseStatus.SKIPPED,
                ),
                plan = if (i % 2 == 0) first else second,
            )
        }

        // The rows themselves, checked before anything is drawn: a log where every row reads the
        // same is a log that proves nothing, and that is exactly what the first frames showed.
        val cells = doses.map { MedicationReportPdfGenerator.doseCells(context, it, arabic = true) }
        val days = cells.map { it.day }.distinct()
        val clocks = cells.map { it.time }.distinct()
        val lines = cells.map { "${it.day} ${it.time} ${it.medicine} ${it.status}" }
        assertTrue("the fixture must span several days, not one", days.size >= 3)
        assertTrue("the fixture must span several times of day, not one", clocks.size >= 3)
        assertEquals("every row must be distinct", 45, lines.distinct().size)
        assertTrue("every row must carry its day", cells.all { it.day.contains("/") })

        val pages = MedicationReportPdfGenerator.layoutPages(details, doses)

        // Every dose exactly once, and more than one page: the two facts the old report got wrong.
        val placed = pages.sumOf { it.doses.size }
        assertEquals("every dose must be placed on some page", 45, placed)
        assertTrue("forty-five doses must not fit one page", pages.size >= 2)
        assertEquals("pages must be numbered from one", listOf(1, 2), pages.take(2).map { it.number })

        pages.forEach { page ->
            val bitmap = Bitmap.createBitmap(1190, 1684, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            // The page is 595x842 points and the bitmap is twice that, so the canvas is scaled by
            // two: drawing at 1x put the whole report in the top-left quarter of the frame and made
            // an A4 page look almost empty.
            val canvas = Canvas(bitmap)
            canvas.scale(2f, 2f)
            MedicationReportPdfGenerator.drawPage(
                canvas = canvas,
                context = context,
                profileName = "مواتز",
                adherenceRate = 82.5,
                page = page,
                pageCount = pages.size,
                arabic = true,
            )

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
            assertTrue("page ${page.number} is blank", ink > 100)

            FileOutputStream(File("rem-pdf-ar-page${page.number}.png")).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }
}
