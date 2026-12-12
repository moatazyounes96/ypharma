package com.younes.ypharma.reminders.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.R
import com.younes.ypharma.reminders.data.DoseEventWithPlan
import com.younes.ypharma.reminders.data.MedicationPlanWithDetails
import java.io.File
import java.io.FileOutputStream
import java.util.Date

/**
 * The shareable adherence report.
 *
 * Arabic is a first-class language here, not a translated header. Four things make that true, and
 * each of them is a way the report could otherwise be wrong while still containing Arabic letters:
 *
 * - The typeface is Cairo, the same family the screens use. Without it the canvas falls back to a
 *   Latin font and every Arabic glyph arrives as a box, which a screenshot of the strings would not
 *   reveal.
 * - Every numeral goes through [AppSettings.num] and every clock time through [AppSettings.time],
 *   so the PDF cannot disagree with the screens about a digit or a marker.
 * - Each Arabic line is drawn inside a right-to-left isolate and right-aligned. A line such as
 *   "20:00 · الجرعة" drawn plainly is reordered by the canvas, because its first strong character
 *   is a digit; the isolate is what makes the paragraph direction Arabic rather than a guess.
 * - It paginates. The report used to be one page that stopped at eight doses and said nothing, so a
 *   patient with twelve doses was handed a clinical record that was silently four doses short. The
 *   layout is now computed before anything is drawn, every row lands on a page, and every page
 *   carries its number and the total.
 */
object MedicationReportPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val TOP = 40f
    private const val LEFT = 40f
    private const val RIGHT = 555f
    private const val BODY = 45f
    private const val FOOTER_Y = 815f

    /** Where the first page's flowing content starts: below the header, disclaimer and score. */
    private const val PAGE1_CONTENT_START = 195f
    /** Where a continuation page's content starts: below its one-line header. */
    private const val CONTENT_START = 60f
    /** Nothing is drawn below this; the footer sits under it. */
    private const val BOTTOM = 780f

    private const val PLAN_H = 30f
    private const val DOSE_H = 16f
    private const val HEADING_H = 30f
    private const val RULE_H = 15f

    /** One page's worth of rows, decided before a single pixel is drawn. */
    internal data class ReportPage(
        val number: Int,
        val first: Boolean,
        val plans: List<MedicationPlanWithDetails>,
        val doses: List<DoseEventWithPlan>,
    )

    /**
     * Splits the report into pages.
     *
     * Pure arithmetic on fixed row heights, so the same input always produces the same pages and a
     * page can be drawn on its own - which is what lets a test render page two without a device.
     * Every plan and every dose is placed exactly once; nothing is dropped.
     */
    internal fun layoutPages(
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>,
    ): List<ReportPage> {
        val pages = mutableListOf<ReportPage>()
        var planIdx = 0
        var doseIdx = 0

        // Page 1: the header block is fixed, then plans, then as many doses as fit.
        run {
            var y = PAGE1_CONTENT_START
            val plans = mutableListOf<MedicationPlanWithDetails>()
            while (planIdx < activePlans.size && y + PLAN_H <= BOTTOM) {
                plans += activePlans[planIdx++]
                y += PLAN_H
            }
            val doses = mutableListOf<DoseEventWithPlan>()
            if (doseIdx < recentDoses.size) {
                if (y + HEADING_H + RULE_H + DOSE_H <= BOTTOM) y += HEADING_H + RULE_H
                while (doseIdx < recentDoses.size && y + DOSE_H <= BOTTOM) {
                    doses += recentDoses[doseIdx++]
                    y += DOSE_H
                }
            }
            pages += ReportPage(number = 1, first = true, plans = plans, doses = doses)
        }

        // Continuation pages: a one-line header, then whatever still needs a place.
        while (planIdx < activePlans.size || doseIdx < recentDoses.size) {
            var y = CONTENT_START
            val plans = mutableListOf<MedicationPlanWithDetails>()
            while (planIdx < activePlans.size && y + PLAN_H <= BOTTOM) {
                plans += activePlans[planIdx++]
                y += PLAN_H
            }
            val doses = mutableListOf<DoseEventWithPlan>()
            if (doseIdx < recentDoses.size) {
                if (plans.isNotEmpty() || pages.size == 1) {
                    if (y + HEADING_H + RULE_H + DOSE_H <= BOTTOM) y += HEADING_H + RULE_H
                }
                while (doseIdx < recentDoses.size && y + DOSE_H <= BOTTOM) {
                    doses += recentDoses[doseIdx++]
                    y += DOSE_H
                }
            }
            pages += ReportPage(number = pages.size + 1, first = false, plans = plans, doses = doses)
            // A guard against a page that can hold nothing: without it this loop would spin.
            if (plans.isEmpty() && doses.isEmpty()) break
        }
        return pages
    }

    fun generateAndSharePdf(
        context: Context,
        profileName: String,
        adherenceRate: Double,
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>
    ): File? {
        val arabic = AppSettings.language == AppLanguage.ARABIC
        val pages = layoutPages(activePlans, recentDoses)
        val document = PdfDocument()
        try {
            for (page in pages) {
                val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, page.number).create()
                val pdfPage = document.startPage(info)
                drawPage(
                    canvas = pdfPage.canvas,
                    context = context,
                    profileName = profileName,
                    adherenceRate = adherenceRate,
                    page = page,
                    pageCount = pages.size,
                    arabic = arabic,
                )
                document.finishPage(pdfPage)
            }
            val file = File(context.cacheDir, "ypharma_adherence_report.pdf")
            FileOutputStream(file).use { outputStream ->
                document.writeTo(outputStream)
                outputStream.flush()
            }
            return file
        } catch (e: Exception) {
            return null
        } finally {
            document.close()
        }
    }

    /**
     * Draws one page.
     *
     * Kept separate from the writer so the same drawing can be rendered to a bitmap and looked at,
     * which is the only way this report is inspected before it reaches a doctor: a test that checks
     * the strings alone passes on a page of empty boxes.
     */
    internal fun drawPage(
        canvas: Canvas,
        context: Context,
        profileName: String,
        adherenceRate: Double,
        page: ReportPage,
        pageCount: Int,
        arabic: Boolean = AppSettings.language == AppLanguage.ARABIC,
    ) {
        val regular = ResourcesCompat.getFont(context, R.font.cairo_medium)
        val bold = ResourcesCompat.getFont(context, R.font.cairo_bold)
        // The light token set, not the current theme's: a PDF is paper, and dark-theme tokens would
        // print white text on a white sheet. Same colours the screens use, on the surface they end up on.
        val tokens = com.younes.ypharma.ui.screens2.StandardLight

        val paint = Paint().apply { isAntiAlias = true }
        var yPos = if (page.first) TOP else CONTENT_START

        fun style(size: Float, color: Int, isBold: Boolean = false) {
            paint.textSize = size
            paint.color = color
            paint.typeface = if (arabic) (if (isBold) bold else regular) else null
            paint.isFakeBoldText = isBold && !arabic
        }

        fun draw(text: String, x: Float = LEFT, y: Float = yPos) {
            if (arabic) {
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("\u2067$text\u2069", RIGHT, y, paint)
                paint.textAlign = Paint.Align.LEFT
            } else {
                canvas.drawText(text, x, y, paint)
            }
        }

        fun t(english: String, arabicText: String) = if (arabic) arabicText else english

        fun rule() {
            style(1f, tokens.divider)
            canvas.drawLine(LEFT, yPos, RIGHT, yPos, paint)
        }

        if (page.first) {
            // 1. Header
            style(20f, tokens.emerald, isBold = true)
            draw(t("ypharma - Medication & Adherence Report", "ypharma - تقرير الأدوية والالتزام"))

            yPos += 20f
            style(10f, tokens.textSecondary)
            val dateStr = AppSettings.time(System.currentTimeMillis(), arabic, "yyyy-MM-dd HH:mm")
            draw(t("Patient: $profileName  ·  Export Date: $dateStr", "المريض: $profileName  ·  تاريخ التصدير: $dateStr"))

            // 2. Medical Disclaimer Box
            yPos += 25f
            style(9f, tokens.accentRemind.copy(alpha = 0.12f))
            canvas.drawRect(LEFT, yPos, RIGHT, yPos + 35f, paint)
            style(9f, tokens.accentRemind, isBold = true)
            draw(t("Medical Disclaimer:", "إخلاء مسؤولية طبي:"), x = BODY, y = yPos + 14f)
            style(9f, tokens.accentRemind)
            draw(
                t(
                    "This report is for informational reminder records only and is not a substitute for clinical advice.",
                    "هذا التقرير سجل تذكير للعلم فقط، وليس بديلاً عن الاستشارة الطبية.",
                ),
                x = BODY,
                y = yPos + 26f,
            )

            // 3. Overall Adherence Score
            yPos += 55f
            style(14f, tokens.textPrimary, isBold = true)
            draw(
                t(
                    "Overall Adherence Rate: ${AppSettings.num(adherenceRate)}%",
                    // The number and its sign are one left-to-right run inside an isolate. Without
                    // it the Arabic percent sign attaches to the left of the digits and the line
                    // reads "%82.5", which is a rate nobody can quote back.
                    "نسبة الالتزام: \u2066${AppSettings.num(adherenceRate)}%\u2069",
                ),
            )
        } else {
            // A continuation page repeats the title so a loose sheet is still identifiable.
            style(12f, tokens.emerald, isBold = true)
            draw(t("ypharma - Medication & Adherence Report (continued)", "ypharma - تقرير الأدوية والالتزام (تابع)"))
        }

        // 4. Active Medication Plans Section
        if (page.plans.isNotEmpty()) {
            yPos += HEADING_H
            style(12f, tokens.emerald, isBold = true)
            draw(
                t(
                    "Active Medication Plans (${page.plans.size})",
                    "الخطط الدوائية النشطة (${AppSettings.num(page.plans.size)})",
                ),
            )
            yPos += RULE_H
            rule()

            style(10f, tokens.textPrimary)
            for (item in page.plans) {
                yPos += 18f
                val plan = item.plan
                val times = item.times.joinToString(", ") { it.timeOfDay }
                val strength = plan.strengthText ?: ""
                draw(
                    t(
                        "• ${plan.customName} $strength (${plan.doseAmount} ${plan.doseUnit})",
                        "• ${plan.customName} $strength (${AppSettings.num(plan.doseAmount)} ${plan.doseUnit})",
                    ),
                    x = BODY,
                )
                yPos += 12f
                style(10f, tokens.textSecondary)
                draw(
                    t(
                        "   Schedule: $times  ·  Instructions: ${plan.instructions.label(context)}",
                        "   المواعيد: $times  ·  التعليمات: ${plan.instructions.label(context)}",
                    ),
                    x = BODY,
                )
                style(10f, tokens.textPrimary)
            }
        }

        // 5. Recent Dose Log
        if (page.doses.isNotEmpty()) {
            yPos += HEADING_H
            style(12f, tokens.emerald, isBold = true)
            draw(t("Recent Doses Log", "سجل الجرعات الأخيرة"))
            yPos += RULE_H
            rule()

            style(9f, tokens.textSecondary)
            for (dose in page.doses) {
                yPos += 16f
                draw(doseLine(context, dose, arabic), x = BODY)
            }
        }

        // Footer, on every page, with the page's own number and the total.
        style(8f, tokens.textSecondary)
        val footer = t(
            "Generated locally by ypharma 2026  ·  100% Offline & Private  ·  Page ${page.number} of $pageCount",
            "أُنشئ محلياً بواسطة ypharma 2026  ·  يعمل دون إنترنت  ·  صفحة ${AppSettings.num(page.number)} من ${AppSettings.num(pageCount)}",
        )
        draw(footer, y = FOOTER_Y)
    }


    /**
     * One dose log row: the day, then the time, then what was taken and what happened.
     *
     * The day is not optional. A log that carries only a clock time reads "08:00" on every row of a
     * three-day report, and a doctor cannot tell one day from another. The date uses the same
     * Locale.US digit policy [AppSettings.time] uses, because the app has exactly one decision about
     * numerals and this file must not invent a second one.
     */
    internal fun doseLine(
        context: Context,
        dose: DoseEventWithPlan,
        arabic: Boolean,
    ): String {
        val at = dose.event.effectiveAt()
        val day = java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(Date(at))
        val time = AppSettings.time(at, arabic)
        val status = dose.event.status.label(context)
        return if (arabic) {
            "$day · $time  |  ${dose.plan.customName}  |  الحالة: $status"
        } else {
            "$day · $time  |  ${dose.plan.customName}  |  Status: $status"
        }
    }

    fun sharePdf(context: Context, file: File) {
        val arabic = AppSettings.language == AppLanguage.ARABIC
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    if (arabic) "تقرير الأدوية من ypharma" else "ypharma Medication Report",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                if (arabic) "مشاركة التقرير" else "Share Report PDF",
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Throwable) {
            android.widget.Toast.makeText(context, "تعذر تصدير التقرير", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
