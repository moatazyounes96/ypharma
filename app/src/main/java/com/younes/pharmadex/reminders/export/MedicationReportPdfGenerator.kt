package com.younes.pharmadex.reminders.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.younes.pharmadex.AppLanguage
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.R
import com.younes.pharmadex.reminders.data.DoseEventWithPlan
import com.younes.pharmadex.reminders.data.MedicationPlanWithDetails
import com.younes.pharmadex.ui.screens2.StandardLight
import com.younes.pharmadex.ui.screens2.DdTokens
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The shareable adherence report.
 *
 * It is a document a patient hands to a doctor, so it is held to three standards at once:
 *
 * - Arabic is first class. Cairo carries the glyphs, every numeral comes from [AppSettings.num] and
 *   every clock time from [AppSettings.time], and each Arabic line is drawn inside a right-to-left
 *   isolate so a line beginning with a digit is not reordered by the canvas.
 * - Nothing is dropped. The layout is computed before a pixel is drawn, so every plan and every dose
 *   lands on a page, continuation pages repeat both the title and the table's header row, and every
 *   page carries its own number and the total.
 * - It is a table, not a list of lines with separators. The dose log has four aligned columns, a
 *   header row with weight and a rule under it, so the eye can run down a column and a doctor can
 *   read a day's doses as a row rather than parsing a sentence.
 *
 * The colours come from the design tokens, and deliberately from the light set: a PDF is paper, and
 * dark-theme tokens would print white text on a white sheet.
 */
object MedicationReportPdfGenerator {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val LEFT = 40f
    private const val RIGHT = 555f
    private const val FOOTER_Y = 815f
    private const val BOTTOM = 780f

    private const val LOGO_W = 118f
    private const val LOGO_H = 28f
    private const val HEADER_RULE_Y = 78f

    /** Where the first page's flowing content starts: below the header, disclaimer and score. */
    private const val PAGE1_CONTENT_START = 208f
    /** Where a continuation page's content starts: below its one-line header. */
    /** Where the body starts on a continuation page: below the band, not inside it. */
    private const val CONTENT_START = 104f

    private const val PLAN_H = 41f
    private const val DOSE_H = 16f
    private const val HEADING_H = 30f
    private const val RULE_H = 15f
    private const val TABLE_HEAD_H = 16f

    // Table columns, measured from the page margins. In Arabic the rightmost column is the day and
    // the leftmost is the status; in English the same order reads left to right.
    private const val COL_STATUS_W = 118f
    private const val COL_DAY_W = 62f
    private const val COL_TIME_W = 70f

    internal data class ReportPage(
        val number: Int,
        val first: Boolean,
        val plans: List<MedicationPlanWithDetails>,
        val doses: List<DoseEventWithPlan>,
    )

    /**
     * Splits the report into pages.
     *
     * Pure arithmetic on fixed row heights, so the same input always produces the same pages and any
     * page can be drawn on its own - which is what lets a test render page two without a device.
     */
    internal fun layoutPages(
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>,
    ): List<ReportPage> {
        // A log is read in time order. Sorting here rather than trusting the caller means every
        // caller gets an ordered log: the first frames showed 08:00, 17:00, 02:00, 23:00 on one day
        // because the rows arrived in whatever order they were produced.
        val ordered = recentDoses.sortedBy { it.event.effectiveAt() }
        val pages = mutableListOf<ReportPage>()
        var planIdx = 0
        var doseIdx = 0

        run {
            var y = PAGE1_CONTENT_START
            val plans = mutableListOf<MedicationPlanWithDetails>()
            if (planIdx < activePlans.size) y += RULE_H + 6f
            while (planIdx < activePlans.size && y + PLAN_H <= BOTTOM) {
                plans += activePlans[planIdx++]
                y += PLAN_H
            }
            val doses = mutableListOf<DoseEventWithPlan>()
            if (doseIdx < ordered.size && y + HEADING_H + RULE_H + TABLE_HEAD_H + DOSE_H <= BOTTOM) {
                y += HEADING_H + RULE_H + TABLE_HEAD_H
                while (doseIdx < ordered.size && y + DOSE_H <= BOTTOM) {
                    doses += ordered[doseIdx++]
                    y += DOSE_H
                }
            }
            pages += ReportPage(number = 1, first = true, plans = plans, doses = doses)
        }

        while (planIdx < activePlans.size || doseIdx < ordered.size) {
            var y = CONTENT_START
            val plans = mutableListOf<MedicationPlanWithDetails>()
            if (planIdx < activePlans.size) y += RULE_H + 6f
            while (planIdx < activePlans.size && y + PLAN_H <= BOTTOM) {
                plans += activePlans[planIdx++]
                y += PLAN_H
            }
            val doses = mutableListOf<DoseEventWithPlan>()
            if (doseIdx < ordered.size && y + HEADING_H + RULE_H + TABLE_HEAD_H + DOSE_H <= BOTTOM) {
                y += HEADING_H + RULE_H + TABLE_HEAD_H
                while (doseIdx < ordered.size && y + DOSE_H <= BOTTOM) {
                    doses += ordered[doseIdx++]
                    y += DOSE_H
                }
            }
            pages += ReportPage(number = pages.size + 1, first = false, plans = plans, doses = doses)
            if (plans.isEmpty() && doses.isEmpty()) break
        }
        return balanceTail(pages, ordered)
    }

    /** How many dose rows fit on a page that already carries [planCount] plans. */
    private fun doseCapacity(first: Boolean, planCount: Int): Int {
        val top = (if (first) PAGE1_CONTENT_START else CONTENT_START) + planCount * PLAN_H +
            HEADING_H + RULE_H + TABLE_HEAD_H
        var y = top
        var rows = 0
        while (y + DOSE_H <= BOTTOM) {
            rows++
            y += DOSE_H
        }
        return rows
    }

    /**
     * Orphan control.
     *
     * The greedy fill above leaves whatever is over on the last page, and a continuation page holding
     * one row under a repeated header reads as a rendering failure even when every number on it is
     * right: the first two-page frame had 30 rows and then a page of white space. When the tail is
     * one or two rows, the rows are spread evenly over the same pages instead, so a two-page log is
     * about half and half. Only applied when the even split still fits every page's capacity; a log
     * that genuinely needs the greedy fill is left alone.
     */
    private fun balanceTail(pages: List<ReportPage>, ordered: List<DoseEventWithPlan>): List<ReportPage> {
        if (pages.size < 2) return pages
        if (pages.last().doses.size !in 1..2) return pages
        val total = pages.sumOf { it.doses.size }
        val n = pages.size
        val base = total / n
        val extra = total % n
        val wanted = pages.indices.map { base + if (it < extra) 1 else 0 }
        if (pages.indices.any { wanted[it] > doseCapacity(pages[it].first, pages[it].plans.size) }) return pages
        var idx = 0
        return pages.mapIndexed { i, page ->
            val take = wanted[i]
            val slice = ordered.subList(idx, idx + take)
            idx += take
            page.copy(doses = slice)
        }
    }

    fun generateAndSharePdf(
        context: Context,
        profileName: String,
        adherenceRate: Double,
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>,
        /**
         * Where the file goes. The default is the app's private cache, which is where a share needs
         * it; an instrumented test can point it at a directory the device lets it pull from, so the
         * test proves the real file rather than a copy of one.
         */
        outFile: File = File(context.cacheDir, "pharmadex_adherence_report.pdf"),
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
                    totalPlansCount = activePlans.size,
                )
                document.finishPage(pdfPage)
            }
            val file = outFile
            outFile.parentFile?.mkdirs()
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
        totalPlansCount: Int = page.plans.size,
    ) {
        val tokens: DdTokens = StandardLight
        // The labels below (status, instruction) come from string resources, so they follow the
        // context they are resolved through. A raw context carries the phone's locale: the device run
        // drew "Taken" and "After meals" on an otherwise Arabic page because of exactly this.
        val labelContext = AppSettings.localizedFor(context, arabic)
        val regular = ResourcesCompat.getFont(context, R.font.cairo_medium)
        val bold = ResourcesCompat.getFont(context, R.font.cairo_bold)

        val paint = Paint().apply { isAntiAlias = true }
        var yPos = if (page.first) LEFT else CONTENT_START

        fun style(size: Float, color: Int, isBold: Boolean = false) {
            paint.textSize = size
            paint.color = color
            paint.typeface = if (arabic) (if (isBold) bold else regular) else null
            paint.isFakeBoldText = isBold && !arabic
        }

        fun t(english: String, arabicText: String) = if (arabic) arabicText else english

        /** One line of text at the page's leading edge, isolated when the page is Arabic. */
        fun draw(text: String, x: Float = LEFT, y: Float = yPos) {
            if (arabic) {
                paint.textAlign = Paint.Align.RIGHT
                val inset = (x - LEFT).coerceAtLeast(0f)
                canvas.drawText("\u2067$text\u2069", RIGHT - inset, y, paint)
                paint.textAlign = Paint.Align.LEFT
            } else {
                canvas.drawText(text, x, y, paint)
            }
        }

        /** One table cell, aligned inside its own column. */
        fun cell(text: String, colLeft: Float, colRight: Float, y: Float) {
            if (arabic) {
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("\u2067$text\u2069", colRight, y, paint)
                paint.textAlign = Paint.Align.LEFT
            } else {
                canvas.drawText(text, colLeft, y, paint)
            }
        }

        fun rule(y: Float) {
            style(1f, tokens.divider.toArgb())
            canvas.drawLine(LEFT, y, RIGHT, y, paint)
        }

        fun ellipsize(text: String, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            var cut = text
            while (cut.isNotEmpty() && paint.measureText("$cut…") > maxWidth) cut = cut.dropLast(1)
            return "$cut…"
        }

        // Column edges, laid out from the trailing edge in Arabic and the leading edge in English.
        val dayLeft = if (arabic) RIGHT - COL_DAY_W else LEFT
        val dayRight = if (arabic) RIGHT else LEFT + COL_DAY_W
        val timeLeft = if (arabic) dayLeft - COL_TIME_W else dayRight
        val timeRight = timeLeft + COL_TIME_W
        val statusLeft = if (arabic) LEFT else RIGHT - COL_STATUS_W
        val statusRight = statusLeft + COL_STATUS_W
        val medLeft = if (arabic) statusRight else timeRight
        val medRight = if (arabic) timeLeft else statusLeft

        // ---- Header band, on every page ------------------------------------------------------
        // The band, and the wordmark drawn on it as text: "pharma" white and "dex" in the brand's
        // light blue, the same two colours the app draws on screen (PdWordmark). Drawn rather than
        // shipped as artwork so the paper header cannot carry a mark the screens no longer use.
        val bandPaint = Paint().apply { isAntiAlias = true; color = BAND_NAVY }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), BAND_H, bandPaint)

        val poppinsTf = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.younes.pharmadex.R.font.poppins_bold)
        } catch (_: Throwable) { null }
        val markPaint = Paint().apply {
            isAntiAlias = true
            textSize = BAND_LOGO_H * 0.78f
            letterSpacing = -0.04f
            typeface = poppinsTf ?: android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        }
        val markPharma = "pharma"
        val markDex = "dex"
        val pharmaW = markPaint.measureText(markPharma)
        val dexW = markPaint.measureText(markDex)
        val dotR = (markPaint.textSize * 0.11f).coerceAtLeast(2.2f)
        val dotGap = markPaint.textSize * 0.07f
        val markW = pharmaW + dexW + dotGap + dotR * 2f
        val markLeft = if (arabic) LEFT else RIGHT - markW
        val markBase = BAND_LOGO_TOP + BAND_LOGO_H * 0.80f
        markPaint.color = android.graphics.Color.WHITE
        canvas.drawText(markPharma, markLeft, markBase, markPaint)
        markPaint.color = 0xFF6A92FD.toInt()
        canvas.drawText(markDex, markLeft + pharmaW, markBase, markPaint)
        canvas.drawCircle(markLeft + pharmaW + dexW + dotGap + dotR, markBase - dotR, dotR, markPaint)

        style(13f, android.graphics.Color.WHITE, isBold = true)
        draw(
            if (page.first) t("Medication & Adherence Report", "تقرير الأدوية والالتزام")
            else t("Medication & Adherence Report (continued)", "تقرير الأدوية والالتزام (تابع)"),
            y = 44f,
        )

        if (page.first) {
            style(9f, BAND_TEXT_SOFT)
            val dateStr = AppSettings.time(System.currentTimeMillis(), arabic, "yyyy-MM-dd HH:mm")
            draw(
                t("Patient: $profileName  ·  Export Date: $dateStr", "المريض: $profileName  ·  تاريخ التصدير: $dateStr"),
                y = 64f,
            )
            // The tagline is his line, kept in his words in both languages because it belongs to the
            // mark rather than to the report. Page one only: repeated on every page it is decoration.
            paint.textSize = 8f
            paint.color = BAND_TEXT_SOFT
            paint.isFakeBoldText = false
            paint.textAlign = if (arabic) Paint.Align.LEFT else Paint.Align.RIGHT
            canvas.drawText(TAGLINE, if (arabic) LEFT else RIGHT, BAND_LOGO_TOP + BAND_LOGO_H + 12f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        yPos = if (page.first) PAGE1_CONTENT_START else CONTENT_START

        if (page.first) {
            // ---- Disclaimer band ---------------------------------------------------------------
            yPos = 96f
            style(9f, tokens.brand.copy(alpha = 0.12f).toArgb())
            canvas.drawRect(LEFT, yPos, RIGHT, yPos + 34f, paint)
            style(9f, tokens.brand.toArgb(), isBold = true)
            draw(t("Medical Disclaimer:", "إخلاء مسؤولية طبي:"), x = LEFT + 10f, y = yPos + 14f)
            style(9f, tokens.brand.toArgb())
            draw(
                t(
                    "This report is for informational reminder records only and is not a substitute for clinical advice.",
                    "هذا التقرير سجل تذكير للعلم فقط، وليس بديلاً عن الاستشارة الطبية.",
                ),
                x = LEFT + 10f,
                y = yPos + 26f,
            )

            // ---- Adherence score ---------------------------------------------------------------
            yPos = 156f
            style(14f, tokens.textPrimary.toArgb(), isBold = true)
            draw(
                t(
                    "Overall Adherence Rate: ${AppSettings.num(adherenceRate)}%",
                    "نسبة الالتزام: \u2066${AppSettings.num(adherenceRate)}%\u2069",
                ),
                y = yPos,
            )
            yPos = PAGE1_CONTENT_START
        }

        // ---- Plans ---------------------------------------------------------------------------
        if (page.plans.isNotEmpty()) {
            style(12f, tokens.emerald.toArgb(), isBold = true)
            draw(
                t(
                    "Active Medication Plans ($totalPlansCount)",
                    "الخطط الدوائية النشطة (${AppSettings.num(totalPlansCount)})",
                ),
                y = yPos,
            )
            yPos += RULE_H
            rule(yPos)
            style(10f, tokens.textPrimary.toArgb())
            for (item in page.plans) {
                yPos += 18f
                val plan = item.plan
                // The plans block and the log must show the same clock the same way: "13:00" above
                // and "01:00 م" below is the same time written twice, which reads as a contradiction.
                val times = planTimesLabel(item, arabic)
                val strength = plan.strengthText ?: ""
                draw(
                    t(
                        "• ${plan.customName} $strength (${plan.doseAmount} ${plan.doseUnit})",
                        "• ${plan.customName} $strength (${AppSettings.num(plan.doseAmount)} ${plan.doseUnit})",
                    ),
                    x = LEFT + 5f,
                    y = yPos,
                )
                // Two lines, not one: the times and the instruction were a single long mixed run,
                // and the second time in it landed on the far side of the instruction where a reader
                // scanning the block would not see it. The block now states every time on its own
                // line, so "one time above a log that prints two" cannot happen visually either.
                yPos += 12f
                style(10f, tokens.textSecondary.toArgb())
                draw(t("Schedule: $times", "المواعيد: $times"), x = LEFT + 5f, y = yPos)
                yPos += 11f
                draw(
                    t(
                        "Instructions: ${plan.instructions.label(labelContext)}",
                        "التعليمات: ${plan.instructions.label(labelContext)}",
                    ),
                    x = LEFT + 5f,
                    y = yPos,
                )
                style(10f, tokens.textPrimary.toArgb())
            }
            yPos += 6f
        }

        // ---- Dose table ----------------------------------------------------------------------
        if (page.doses.isNotEmpty()) {
            yPos += HEADING_H
            style(12f, tokens.emerald.toArgb(), isBold = true)
            draw(t("Dose Log", "سجل الجرعات"), y = yPos)
            yPos += RULE_H
            rule(yPos)

            // The header row repeats on every page: a table whose second page has no header is a
            // list again.
            yPos += TABLE_HEAD_H - 3f
            style(9f, tokens.textPrimary.toArgb(), isBold = true)
            cell(t("Day", "اليوم"), dayLeft, dayRight, yPos)
            cell(t("Time", "الوقت"), timeLeft, timeRight, yPos)
            cell(t("Medicine", "الدواء"), medLeft, medRight, yPos)
            cell(t("Status", "الحالة"), statusLeft, statusRight, yPos)
            yPos += 3f
            rule(yPos)

            style(9f, tokens.textSecondary.toArgb())
            for (dose in page.doses) {
                yPos += DOSE_H
                val cells = doseCells(context, dose, arabic)
                cell(cells.day, dayLeft, dayRight, yPos)
                cell(cells.time, timeLeft, timeRight, yPos)
                cell(ellipsize(cells.medicine, medRight - medLeft), medLeft, medRight, yPos)
                cell(cells.status, statusLeft, statusRight, yPos)
            }
        }

        // ---- Footer, at the foot of every page -----------------------------------------------
        rule(FOOTER_Y - 12f)
        style(8f, tokens.textSecondary.toArgb())
        draw(
            t(
                "Generated locally by pharmadex  ·  100% Offline & Private  ·  Page ${page.number} of $pageCount",
                "أُنشئ محلياً بواسطة pharmadex  ·  يعمل دون إنترنت  ·  صفحة ${AppSettings.num(page.number)} من ${AppSettings.num(pageCount)}",
            ),
            y = FOOTER_Y,
        )
    }

    private const val TOP_BOUNDS = 34f

    /** The band across the top of every page: the navy sampled from Moataz's own logo artwork. */
    private const val BAND_NAVY = 0xFF1A1033.toInt()   // Deep Plum: the brand's primary surface
    private const val BAND_H = 84f
    private const val BAND_LOGO_H = 24f
    private const val BAND_LOGO_TOP = 20f
    private const val BAND_TEXT_SOFT = 0xCCFFFFFF.toInt()
    private const val TAGLINE = "Know the Medicine. Join the Conversation"

    /**
     * A clock time in the report, in 24 hours and without a marker.
     *
     * A table of thirty rows that prints 08:00 twice a day, with only a small ص or م between the two,
     * is a reading hazard: at frame size the rows look identical, which is exactly how a reader came
     * to believe the page join had duplicated one. 08:00 and 20:00 never look alike. This is the
     * report's convention only - the reminder cards show one dose at a time, where 12-hour with the
     * Arabic marker is how he reads a time on his phone (main, 12 Dec).
     */
    internal fun clock24(epochMillis: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMillis))

    internal data class DoseCells(val day: String, val time: String, val medicine: String, val status: String)

    /**
     * The four cells of one dose row.
     *
     * The day is not optional. A log carrying only a clock time reads "08:00" on every row of a
     * three-day report, and a doctor cannot tell one day from another. The date uses the same
     * Locale.US digit policy [AppSettings.time] uses, because the app has exactly one decision about
     * numerals and this file must not invent a second one.
     */
    internal fun doseCells(context: Context, dose: DoseEventWithPlan, arabic: Boolean): DoseCells {
        val at = dose.event.effectiveAt()
        return DoseCells(
            day = SimpleDateFormat("dd/MM", Locale.US).format(Date(at)),
            time = clock24(at),
            medicine = dose.plan.customName,
            // Same reason as the plans block, and the flag rather than the stored setting: the
            // document's own language decides every word on it.
            status = dose.event.status.label(AppSettings.localizedFor(context, arabic)),
        )
    }


    /**
     * The plan's stated times, as the plans block prints them.
     *
     * A function rather than an inline join so the test can compare what the block prints with what
     * the log prints. Comparing the model to the model is how a plan that states one time came to sit
     * above a log that printed two.
     */
    internal fun planTimesLabel(item: MedicationPlanWithDetails, arabic: Boolean): String =
        item.times.joinToString(", ") { planTimeLabel(it.timeOfDay, arabic) }

    /** A stored "HH:mm" written the way the report writes every other clock time. */
    internal fun planTimeLabel(hhmm: String, arabic: Boolean): String {
        val parts = hhmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        if (hour == null || minute == null) return hhmm
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        // The plans block and the log sit on the same page and must read as one clock.
        return clock24(cal.timeInMillis)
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
                    if (arabic) "تقرير الأدوية من pharmadex" else "pharmadex Medication Report",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                if (arabic) "مشاركة التقرير" else "Share Report PDF",
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Throwable) {
            val errMsg = if (AppSettings.language == AppLanguage.ARABIC) "تعذّر تصدير التقرير" else "Could not export report"
            android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
