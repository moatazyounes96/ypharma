package com.younes.pharmadex

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.reminders.data.DoseEvent
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.MealInstruction
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.MedicationPlanWithDetails
import com.younes.pharmadex.reminders.data.PlanTime
import com.younes.pharmadex.reminders.data.ScheduleType
import com.younes.pharmadex.reminders.export.MedicationReportPdfGenerator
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
 * The Arabic report, paginated, as a table.
 *
 * The assertions are the point, not the pictures. The first version of this test rendered two pages
 * and proved nothing about them: the log's times came from the fixture rather than from the plans
 * printed above it, and the rows were in whatever order the fixture produced. So the checks here are
 * about the relationship between the parts of the page, not about the parts in isolation:
 *
 * - every dose in the log falls on a time one of the plans states, and every plan appears in the log;
 * - the log is in time order, oldest first;
 * - every dose is placed exactly once and the report takes more than one page;
 * - the page number is written in the app's numerals, which are Western.
 *
 * What this proves and what it does not: it proves the layout and the drawing, in Cairo, in Arabic.
 * It does NOT prove the PDF file - Robolectric does not implement PdfDocument - so the file, its page
 * count and its byte size are proven on a device.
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

    private fun dayStart(daysAgo: Int): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -daysAgo)
    }.timeInMillis

    private fun at(daysAgo: Int, hour: Int): Long = dayStart(daysAgo) + hour * 60L * 60L * 1000L

    private fun plan(id: Long, name: String) = MedicationPlan(
        id = id,
        customName = name,
        strengthText = "500 mg",
        form = com.younes.pharmadex.reminders.data.DosageForm.TABLET,
        doseAmount = 1.0,
        doseUnit = "قرص",
        instructions = MealInstruction.AFTER_MEAL,
        startDate = dayStart(20),
        scheduleType = ScheduleType.FIXED_TIMES,
    )

    @Test
    fun twelveDosesPaginate() {
        AppSettings.language = AppLanguage.ARABIC
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Two plans, three stated times between them. Every dose below is generated FROM these, so
        // the log cannot disagree with the plans block - which is how the first frames shipped a log
        // at 08:00 and 17:00 under a plan that said 08:00 and 20:00.
        val first = plan(1L, "أموكسيسيلين")
        val second = plan(2L, "باراسيتامول")
        val details = listOf(
            MedicationPlanWithDetails(
                first,
                listOf(
                    PlanTime(id = 1L, planId = 1L, timeOfDay = "08:00"),
                    PlanTime(id = 2L, planId = 1L, timeOfDay = "20:00"),
                ),
                null,
            ),
            MedicationPlanWithDetails(second, listOf(PlanTime(id = 3L, planId = 2L, timeOfDay = "13:00")), null),
        )

        // Fifteen days of that schedule, oldest first: 45 doses, which is more than one page holds.
        val schedule = listOf(
            Triple(first, 8, DoseStatus.TAKEN),
            Triple(second, 13, DoseStatus.SKIPPED),
            Triple(first, 20, DoseStatus.TAKEN),
        )
        val doses = (14 downTo 0).flatMap { daysAgo ->
            schedule.mapIndexed { i, (p, hour, status) ->
                DoseEventWithPlan(
                    event = DoseEvent(
                        id = (daysAgo * 3 + i + 1).toLong(),
                        planId = p.id,
                        scheduledAt = at(daysAgo, hour),
                        status = status,
                    ),
                    plan = p,
                )
            }
        }

        val pages = MedicationReportPdfGenerator.layoutPages(details, doses)
        val placedDoses = pages.flatMap { it.doses }

        // 1. Everything is placed, exactly once, and it takes more than one page.
        assertEquals("every dose must be placed on some page", 45, placedDoses.size)
        assertEquals("no dose may be placed twice", 45, placedDoses.map { it.event.id }.distinct().size)
        assertTrue("forty-five doses must not fit one page", pages.size >= 2)

        // 2. The log agrees with the plans printed above it - compared against the plans block, not
        //    against the fixture that built it.
        val statedTimes = details.flatMap { d -> d.times.map { it.timeOfDay } }.toSet()
        val loggedTimes = placedDoses.map {
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(it.event.effectiveAt()))
        }.toSet()
        assertTrue("every logged time must be a time a plan states", statedTimes.containsAll(loggedTimes))
        // Compare what the page PRINTS with what the page PRINTS. The earlier version compared the
        // plan model to the log model and passed while the plans block printed one time above a log
        // that printed two: the model was right and the rendering was not.
        details.forEach { detail ->
            val printed = MedicationReportPdfGenerator.planTimesLabel(detail, arabic = true)
            val logged = placedDoses
                .filter { it.plan.id == detail.plan.id }
                // The page draws the log through clock24, so the comparison uses the page's own
                // clock rather than AppSettings.time: the card convention and the report convention
                // are deliberately different (main, 12 Dec).
                .map { MedicationReportPdfGenerator.clock24(it.event.effectiveAt()) }
                .toSet()
            logged.forEach { label ->
                assertTrue(
                    "the plan line must print the time the log prints: $label in \"$printed\"",
                    printed.contains(label),
                )
            }
        }
        val loggedPlans = placedDoses.map { it.plan.customName }.toSet()
        assertEquals("every plan must appear in the log", details.map { it.plan.customName }.toSet(), loggedPlans)

        // 3. The log is in time order, oldest first, across the page break.
        val instants = placedDoses.map { it.event.effectiveAt() }
        assertEquals("the log must be sorted by the scheduled instant", instants.sorted(), instants)

        // 4. Page numbers in the app's numerals, which are Western.
        assertEquals("AppSettings.num must be Western", "1", AppSettings.num(1))
        val footer = "صفحة ${AppSettings.num(1)} من ${AppSettings.num(pages.size)}"
        assertTrue("the footer must not carry Arabic-Indic digits", footer.none { it in '٠'..'٩' })

        pages.forEach { page ->
            val bitmap = Bitmap.createBitmap(1190, 1684, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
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
