package com.younes.ypharma.reminders.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.younes.ypharma.reminders.data.DoseEventWithPlan
import com.younes.ypharma.reminders.data.MedicationPlanWithDetails
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MedicationReportPdfGenerator {

    fun generateAndSharePdf(
        context: Context,
        profileName: String,
        adherenceRate: Double,
        activePlans: List<MedicationPlanWithDetails>,
        recentDoses: List<DoseEventWithPlan>
    ): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standard A4 (595 x 842 pt)
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint().apply { isAntiAlias = true }
        var yPos = 40f

        // 1. Header
        paint.color = Color.rgb(31, 154, 102) // Yp Mint
        paint.textSize = 20f
        paint.isFakeBoldText = true
        canvas.drawText("ypharma - Medication & Adherence Report", 40f, yPos, paint)

        yPos += 20f
        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 10f
        paint.isFakeBoldText = false
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        canvas.drawText("Patient: $profileName  ·  Export Date: $dateStr", 40f, yPos, paint)

        // 2. Medical Disclaimer Box
        yPos += 25f
        paint.color = Color.rgb(254, 249, 231) // Gold tint
        canvas.drawRect(40f, yPos, 555f, yPos + 35f, paint)
        paint.color = Color.rgb(148, 108, 0)
        paint.textSize = 9f
        paint.isFakeBoldText = true
        canvas.drawText("Medical Disclaimer / إخلاء مسؤولية طبي:", 50f, yPos + 14f, paint)
        paint.isFakeBoldText = false
        canvas.drawText("This report is for informational reminder records only and is not a substitute for clinical advice.", 50f, yPos + 26f, paint)

        // 3. Overall Adherence Score
        yPos += 55f
        paint.color = Color.rgb(29, 42, 78) // Navy
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("Overall Adherence Rate: ${String.format(Locale.ENGLISH, "%.1f", adherenceRate)}%", 40f, yPos, paint)

        // 4. Active Medication Plans Section
        yPos += 30f
        paint.textSize = 12f
        paint.color = Color.rgb(31, 154, 102)
        canvas.drawText("Active Medication Plans (${activePlans.size})", 40f, yPos, paint)

        yPos += 15f
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawLine(40f, yPos, 555f, yPos, paint)

        paint.textSize = 10f
        paint.color = Color.rgb(15, 23, 42)
        for (item in activePlans) {
            yPos += 18f
            if (yPos > 780f) break
            val plan = item.plan
            val times = item.times.joinToString(", ") { it.timeOfDay }
            val strength = plan.strengthText ?: ""
            canvas.drawText("• ${plan.customName} $strength (${plan.doseAmount} ${plan.doseUnit})", 45f, yPos, paint)
            yPos += 12f
            paint.color = Color.rgb(100, 116, 139)
            canvas.drawText("   Schedule: $times  ·  Instructions: ${plan.instructions.label(context)}", 45f, yPos, paint)
            paint.color = Color.rgb(15, 23, 42)
        }

        // 5. Recent Dose Log (Sample)
        yPos += 30f
        if (yPos <= 760f) {
            paint.textSize = 12f
            paint.color = Color.rgb(31, 154, 102)
            paint.isFakeBoldText = true
            canvas.drawText("Recent Doses Log", 40f, yPos, paint)

            yPos += 15f
            paint.color = Color.rgb(226, 232, 240)
            canvas.drawLine(40f, yPos, 555f, yPos, paint)

            paint.textSize = 9f
            paint.isFakeBoldText = false
            paint.color = Color.rgb(51, 65, 85)
            val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.ENGLISH)
            for (dose in recentDoses.take(8)) {
                yPos += 16f
                if (yPos > 790f) break
                val time = sdf.format(Date(dose.event.effectiveAt()))
                val status = dose.event.status.label(context)
                canvas.drawText("$time  |  ${dose.plan.customName}  |  Status: $status", 45f, yPos, paint)
            }
        }

        // Footer
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 8f
        canvas.drawText("Generated locally by ypharma 2026  ·  100% Offline & Private", 40f, 815f, paint)

        document.finishPage(page)

        // Write to cache file
        return try {
            val file = File(context.cacheDir, "ypharma_adherence_report.pdf")
            val outputStream = FileOutputStream(file)
            document.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            document.close()
            file
        } catch (e: Exception) {
            document.close()
            null
        }
    }

    fun sharePdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "ypharma Medication Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Report PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Throwable) {
            android.widget.Toast.makeText(context, "تعذر تصدير التقرير", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
