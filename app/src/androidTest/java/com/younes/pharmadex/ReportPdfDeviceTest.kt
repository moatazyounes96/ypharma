package com.younes.pharmadex

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.younes.pharmadex.reminders.data.DoseEvent
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.MealInstruction
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.MedicationPlanWithDetails
import com.younes.pharmadex.reminders.data.PlanTime
import com.younes.pharmadex.reminders.data.ScheduleType
import com.younes.pharmadex.reminders.export.MedicationReportPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

/**
 * The report as a FILE, on a device.
 *
 * This exists because the shot harness cannot produce one: Robolectric does not implement
 * PdfDocument, so every frame so far has been a picture of the drawing rather than of the PDF. Here
 * the app's own generator runs on a device, the resulting file is opened with PdfRenderer - the only
 * thing that can read a real PDF back - its page count is asserted, page one is rendered to a PNG,
 * and both are written where the workflow can pull them.
 *
 * Three things are proven and nothing else is claimed: the file is generated, it has the expected
 * pages, and it renders. The byte size is reported by the workflow from the pulled file.
 */
@RunWith(AndroidJUnit4::class)
class ReportPdfDeviceTest {

    private fun dayStart(daysAgo: Int): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -daysAgo)
    }.timeInMillis

    private fun at(daysAgo: Int, hour: Int): Long = dayStart(daysAgo) + hour * 60L * 60L * 1000L

    @Test
    fun reportIsARealPdf() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AppSettings.language = AppLanguage.ARABIC

        val plan = MedicationPlan(
            id = 1L,
            customName = "أموكسيسيلين",
            strengthText = "500 mg",
            form = com.younes.pharmadex.reminders.data.DosageForm.TABLET,
            doseAmount = 1.0,
            doseUnit = "قرص",
            instructions = MealInstruction.AFTER_MEAL,
            startDate = dayStart(20),
            scheduleType = ScheduleType.FIXED_TIMES,
        )
        val details = listOf(
            MedicationPlanWithDetails(
                plan,
                listOf(
                    PlanTime(id = 1L, planId = 1L, timeOfDay = "08:00"),
                    PlanTime(id = 2L, planId = 2L, timeOfDay = "20:00"),
                ),
                null,
            )
        )
        // Fifteen days of a twice-daily plan: more than one page, so the break is exercised here too.
        val doses = (14 downTo 0).flatMap { daysAgo ->
            listOf(8, 20).mapIndexed { i, hour ->
                DoseEventWithPlan(
                    event = DoseEvent(
                        id = (daysAgo * 2 + i + 1).toLong(),
                        planId = 1L,
                        scheduledAt = at(daysAgo, hour),
                        status = if (i == 0) DoseStatus.TAKEN else DoseStatus.SKIPPED,
                    ),
                    plan = plan,
                )
            }
        }

        // The app's own external files directory: no permission needed, and adb can pull from it.
        val outDir = File(context.getExternalFilesDir(null), "report")
        val pdf = MedicationReportPdfGenerator.generateAndSharePdf(
            context = context,
            profileName = "مواتز",
            adherenceRate = 82.5,
            activePlans = details,
            recentDoses = doses,
            outFile = File(outDir, "pharmadex_adherence_report.pdf"),
        )

        assertTrue("the generator returned no file", pdf != null)
        pdf!!
        assertTrue("the PDF does not exist on disk", pdf.exists())
        assertTrue("the PDF is empty", pdf.length() > 0)

        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                assertEquals("the report must take two pages for fifteen days of doses", 2, renderer.pageCount)
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    var ink = 0
                    var y = 0
                    while (y < bitmap.height) {
                        var x = 0
                        while (x < bitmap.width) {
                            if (bitmap.getPixel(x, y) != Color.WHITE) ink++
                            x += 8
                        }
                        y += 8
                    }
                    assertTrue("the rendered page is blank", ink > 100)

                    FileOutputStream(File(outDir, "pharmadex_adherence_report-page1.png")).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            }
        }
    }

    /**
     * The pages must partition the log: every dose drawn once, in order, nothing repeated at the join.
     *
     * This exists because a reader of the frames believed the boundary row was drawn on both pages.
     * It was the same clock time with a different marker - 08:00 ص on page one, 08:00 م on page two -
     * and nothing in the run could have told either of us which was true. The rows are taken through
     * doseCells, which is what the page actually draws, so the assertion and the artefact are the
     * same thing rather than two opinions about it.
     */
    @Test
    fun thePagesPartitionTheLog() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val plan = MedicationPlan(
            id = 1L,
            customName = "أموكسيسيلين",
            strengthText = "500 mg",
            form = com.younes.pharmadex.reminders.data.DosageForm.TABLET,
            doseAmount = 1.0,
            doseUnit = "قرص",
            instructions = MealInstruction.AFTER_MEAL,
            startDate = dayStart(20),
            scheduleType = ScheduleType.FIXED_TIMES,
        )
        val details = listOf(
            MedicationPlanWithDetails(
                plan,
                listOf(PlanTime(id = 1L, planId = 1L, timeOfDay = "08:00"), PlanTime(id = 2L, planId = 2L, timeOfDay = "20:00")),
                null,
            )
        )
        val doses = (14 downTo 0).flatMap { daysAgo ->
            listOf(8, 20).mapIndexed { i, hour ->
                DoseEventWithPlan(
                    event = DoseEvent(
                        id = (daysAgo * 2 + i + 1).toLong(),
                        planId = 1L,
                        scheduledAt = at(daysAgo, hour),
                        status = if (i == 0) DoseStatus.TAKEN else DoseStatus.SKIPPED,
                    ),
                    plan = plan,
                )
            }
        }

        val pages = MedicationReportPdfGenerator.layoutPages(details, doses)
        val drawn = pages.flatMap { page ->
            page.doses.map { dose -> dose.event.id to MedicationReportPdfGenerator.doseCells(context, dose, arabic = true) }
        }

        assertEquals("the pages must draw every dose exactly once", doses.size, drawn.size)
        assertEquals("a dose appears on more than one page", doses.size, drawn.map { it.first }.distinct().size)
        assertEquals(
            "the log's order changed across the page join",
            doses.sortedBy { it.event.effectiveAt() }.map { it.event.id },
            drawn.map { it.first },
        )
        val firstPage = pages.first().doses
        val secondPage = pages.getOrNull(1)?.doses.orEmpty()
        assertTrue("the first page drew no rows", firstPage.isNotEmpty())
        assertTrue("the second page drew no rows", secondPage.isNotEmpty())
        assertTrue(
            "the boundary row is drawn on both pages",
            firstPage.last().event.id != secondPage.first().event.id,
        )
    }
}
