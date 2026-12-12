package com.younes.ypharma

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/**
 * The Arabic PDF, as a picture of the actual page.
 *
 * "The strings are Arabic" is exactly the claim that can be green by construction: a string
 * assertion passes on a page where the canvas drew boxes because no typeface carried the glyphs, and
 * it passes on a page where every line is reordered. So this test renders the generated PDF with
 * PdfRenderer and writes page one as a PNG, which is what a person looks at. The assertions are
 * deliberately weak and physical: the file exists, it has a page, and the page is not blank.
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
    fun arabicPageRenders() {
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

        val pdf = MedicationReportPdfGenerator.generateAndSharePdf(
            context = context,
            profileName = "مواتز",
            adherenceRate = 82.5,
            activePlans = listOf(details),
            recentDoses = listOf(dose),
        )
        assertNotNull("the PDF was not written", pdf)
        pdf!!

        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                assertTrue("the PDF has no pages", renderer.pageCount >= 1)
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    // Not blank: at least one pixel differs from the white we erased it to. A page of
                    // invisible text - the failure mode a font fallback produces - fails here.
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
                    assertTrue("the rendered page is blank", ink > 100)

                    FileOutputStream(File("rem-pdf-ar-page1.png")).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            }
        }
    }
}
