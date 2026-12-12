package com.younes.ypharma.reminders.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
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
 * Arabic is a first-class language here, not a translated header. Three things make that true, and
 * each of them is a way the report could otherwise be wrong while still containing Arabic letters:
 *
 * - The typeface is Cairo, the same family the screens use. Without it the canvas falls back to a
 *   Latin font and every Arabic glyph arrives as a box, which a screenshot of the strings would not
 *   reveal.
 * - Every numeral goes through [AppSettings.num] and every clock time through [AppSettings.time],
 *   so the PDF cannot disagree with the screens about a digit or a marker. There is no second
 *   digit decision in this file.
 * - Each Arabic line is drawn inside a right-to-left isolate and right-aligned. A line such as
 *   "20:00 · الجرعة" drawn plainly is reordered by the canvas, because its first strong character
 *   is a digit; the isolate is what makes the paragraph direction Arabic rather than a guess.
 */
object MedicationReportPdfGenerator {

    private const val LEFT = 40f
    private const val RIGHT = 555f
    private const val BODY = 45f

    fun generateAndSharePdf(
        context: Context,
        profileName: String,
        adherenceRate: Double,
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>
    ): File? {
        val arabic = AppSettings.language == AppLanguage.ARABIC
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standard A4 (595 x 842 pt)
        val page = document.startPage(pageInfo)

        drawReport(
            canvas = page.canvas,
            context = context,
            profileName = profileName,
            adherenceRate = adherenceRate,
            activePlans = activePlans,
            recentDoses = recentDoses,
            arabic = arabic,
        )

        document.finishPage(page)

        // Write to cache file
        return try {
            val file = File(context.cacheDir, "ypharma_adherence_report.pdf")
            FileOutputStream(file).use { outputStream ->
                document.writeTo(outputStream)
                outputStream.flush()
            }
            document.close()
            file
        } catch (e: Exception) {
            document.close()
            null
        }
    }

    /**
     * The report's whole layout, on any canvas.
     *
     * Split out of the PDF writer so the same drawing can be rendered to a bitmap and looked at,
     * which is the only way this report is inspected before it reaches a doctor: a test that checks
     * the strings alone passes on a page of empty boxes.
     */
    fun drawReport(
        canvas: Canvas,
        context: Context,
        profileName: String,
        adherenceRate: Double,
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>,
        arabic: Boolean = AppSettings.language == AppLanguage.ARABIC,
    ) {
        val regular = ResourcesCompat.getFont(context, R.font.cairo_medium)
        val bold = ResourcesCompat.getFont(context, R.font.cairo_bold)

        val paint = Paint().apply { isAntiAlias = true }
        var yPos = 40f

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

        // 1. Header
        style(20f, Color.rgb(31, 154, 102), isBold = true)
        draw(t("ypharma - Medication & Adherence Report", "ypharma - تقرير الأدوية والالتزام"))

        yPos += 20f
        style(10f, Color.rgb(100, 116, 139))
        val dateStr = AppSettings.time(System.currentTimeMillis(), arabic, "yyyy-MM-dd HH:mm")
        draw(t("Patient: $profileName  ·  Export Date: $dateStr", "المريض: $profileName  ·  تاريخ التصدير: $dateStr"))

        // 2. Medical Disclaimer Box
        yPos += 25f
        style(9f, Color.rgb(254, 249, 231))
        canvas.drawRect(LEFT, yPos, RIGHT, yPos + 35f, paint)
        style(9f, Color.rgb(148, 108, 0), isBold = true)
        draw(t("Medical Disclaimer:", "إخلاء مسؤولية طبي:"), x = BODY, y = yPos + 14f)
        style(9f, Color.rgb(148, 108, 0))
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
        style(14f, Color.rgb(29, 42, 78), isBold = true)
        draw(
            t(
                "Overall Adherence Rate: ${AppSettings.num(adherenceRate)}%",
                // The number and its sign are one left-to-right run inside an isolate. Without it
                // the Arabic percent sign attaches to the left of the digits and the line reads
                // "%82.5", which is a rate nobody can quote back.
                "نسبة الالتزام: \u2066${AppSettings.num(adherenceRate)}%\u2069",
            ),
        )

        // 4. Active Medication Plans Section
        yPos += 30f
        style(12f, Color.rgb(31, 154, 102), isBold = true)
        draw(
            t(
                "Active Medication Plans (${activePlans.size})",
                "الخطط الدوائية النشطة (${AppSettings.num(activePlans.size)})",
            ),
        )

        yPos += 15f
        style(10f, Color.rgb(226, 232, 240))
        canvas.drawLine(LEFT, yPos, RIGHT, yPos, paint)

        style(10f, Color.rgb(15, 23, 42))
        for (item in activePlans) {
            yPos += 18f
            if (yPos > 780f) break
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
            style(10f, Color.rgb(100, 116, 139))
            draw(
                t(
                    "   Schedule: $times  ·  Instructions: ${plan.instructions.label(context)}",
                    "   المواعيد: $times  ·  التعليمات: ${plan.instructions.label(context)}",
                ),
                x = BODY,
            )
            style(10f, Color.rgb(15, 23, 42))
        }

        // 5. Recent Dose Log (Sample)
        yPos += 30f
        if (yPos <= 760f) {
            style(12f, Color.rgb(31, 154, 102), isBold = true)
            draw(t("Recent Doses Log", "سجل الجرعات الأخيرة"))

            yPos += 15f
            style(12f, Color.rgb(226, 232, 240))
            canvas.drawLine(LEFT, yPos, RIGHT, yPos, paint)

            style(9f, Color.rgb(51, 65, 85))
            for (dose in recentDoses.take(8)) {
                yPos += 16f
                if (yPos > 790f) break
                val time = AppSettings.time(dose.event.effectiveAt(), arabic)
                val status = dose.event.status.label(context)
                draw(
                    t(
                        "$time  |  ${dose.plan.customName}  |  Status: $status",
                        "$time  |  ${dose.plan.customName}  |  الحالة: $status",
                    ),
                    x = BODY,
                )
            }
        }

        // Footer
        style(8f, Color.rgb(148, 163, 184))
        draw(
            t(
                "Generated locally by ypharma 2026  ·  100% Offline & Private",
                "أُنشئ محلياً بواسطة ypharma 2026  ·  يعمل دون إنترنت",
            ),
            y = 815f,
        )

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
