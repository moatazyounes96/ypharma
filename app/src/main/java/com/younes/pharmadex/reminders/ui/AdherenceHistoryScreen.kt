package com.younes.pharmadex.reminders.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.R
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.ui.screens2.DdCard
import com.younes.pharmadex.reminders.export.MedicationReportPdfGenerator
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun AdherenceHistoryScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { RemindersRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var showExportConfirmDialog by remember { mutableStateOf(false) }

    // Last 30 days time range
    val (start30DaysEpoch, nowEpoch) = remember {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -30)
        }
        cal.timeInMillis to (now + 24L * 3600_000L)
    }

    val dosesLast30Days by repository.getEventsBetween(start30DaysEpoch, nowEpoch).collectAsState(initial = emptyList())
    val activePlans by repository.getAllPlans().collectAsState(initial = emptyList())

    // Calculations
    // Only doses with an outcome count; pending future doses are not part of adherence.
    val totalDoses = dosesLast30Days.count { it.event.status == DoseStatus.TAKEN || it.event.status == DoseStatus.MISSED || it.event.status == DoseStatus.SKIPPED }
    val takenDoses = dosesLast30Days.count { it.event.status == DoseStatus.TAKEN }
    val missedDoses = dosesLast30Days.count { it.event.status == DoseStatus.MISSED }
    val skippedDoses = dosesLast30Days.count { it.event.status == DoseStatus.SKIPPED }
    val adherencePercent = if (totalDoses > 0) (takenDoses.toDouble() / totalDoses.toDouble()) * 100.0 else 0.0

    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            com.younes.pharmadex.ui.screens2.DdCurvedHeader(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                ar = arabic,
                title = (if (arabic) "سجل الالتزام" else stringResource(R.string.title_adherence_history)),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. OVERALL ADHERENCE HERO CARD
            DdCard(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                modifier = Modifier.fillMaxWidth(),
                radius = 16.dp,
                padding = 16.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = (if (arabic) "نسبة الالتزام الكلية" else stringResource(R.string.label_overall_adherence)),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = if (totalDoses == 0) "—" else "${adherencePercent.toInt()}%",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 38.sp,
                            color = if (totalDoses == 0) com.younes.pharmadex.ui.screens2.ddTokens().textSecondary else if (adherencePercent >= 80) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().accentRemind
                        )
                        Text(
                            text = if (arabic) "خلال آخر 30 يوماً" else "Last 30 days",
                            fontSize = 12.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                        )
                    }

                    if (totalDoses == 0) {
                        Text(if (arabic) "لا توجد بيانات بعد. سجّل جرعاتك لتظهر نسبة الالتزام." else "No data yet. Log your doses to see adherence.", fontSize = 12.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Progress bar (hidden when there is no data: a 0% bar renders as a stray sliver)
                    if (adherencePercent > 0) {
                    LinearProgressIndicator(
                        progress = { (adherencePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (adherencePercent >= 80) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().accentRemind,
                        trackColor = com.younes.pharmadex.ui.screens2.ddTokens().recessed
                    )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // STATS CHIPS ROW (Taken, Missed, Skipped)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.younes.pharmadex.ui.screens2.ddTokens().emeraldSurface)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(com.younes.pharmadex.ui.screens2.ArNum.digits("$takenDoses", arabic), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().emerald)
                                Text((if (arabic) "تم أخذها" else stringResource(R.string.label_doses_taken)), fontSize = 11.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().emerald)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.younes.pharmadex.ui.screens2.ddTokens().brand.copy(alpha = 0.12f))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val missedInk = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                Text(com.younes.pharmadex.ui.screens2.ArNum.digits("$missedDoses", arabic), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = missedInk)
                                Text((if (arabic) "فائتة" else stringResource(R.string.label_doses_missed)), fontSize = 11.sp, color = missedInk)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(com.younes.pharmadex.ui.screens2.ArNum.digits("$skippedDoses", arabic), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                                Text((if (arabic) "تم تخطيها" else stringResource(R.string.label_doses_skipped)), fontSize = 11.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                            }
                        }
                    }
                }
            }

            // 2. EXPORT PDF BUTTON
            Button(
                onClick = { showExportConfirmDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = com.younes.pharmadex.ui.theme.PdShape.button,
                colors = ButtonDefaults.buttonColors(containerColor = com.younes.pharmadex.ui.screens2.ddTokens().recessed)
            ) {
                com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.PdfDoc, 19.dp, androidx.compose.ui.graphics.Color.Unspecified)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (arabic) "تصدير تقرير الطبيب (PDF)" else stringResource(R.string.action_export_pdf),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            // 3. PER-MEDICATION BREAKDOWN (hidden when there are no plans)
            if (activePlans.isNotEmpty()) {
            Text(
                text = if (arabic) "الالتزام لكل دواء" else "Adherence by Medication",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activePlans) { item ->
                    val planDoses = dosesLast30Days.filter { it.event.planId == item.plan.id }
                    val planTotal = planDoses.count { it.event.status == DoseStatus.TAKEN || it.event.status == DoseStatus.MISSED || it.event.status == DoseStatus.SKIPPED }
                    val planTaken = planDoses.count { it.event.status == DoseStatus.TAKEN }
                    val planAdherence = if (planTotal > 0) (planTaken.toDouble() / planTotal.toDouble()) * 100.0 else 0.0

                    DdCard(
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        modifier = Modifier.fillMaxWidth(),
                        radius = 12.dp,
                        padding = 16.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.plan.customName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary)
                                Text(
                                    text = if (arabic) "أُخذت $planTaken من $planTotal" else "$planTaken / $planTotal doses taken",
                                    fontSize = 11.sp,
                                    color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                                )
                            }
                            Text(
                                text = if (planTotal == 0) "—" else "${planAdherence.toInt()}%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (planAdherence >= 80) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().accentRemind
                            )
                        }
                    }
                }
            }
            }
        }
    }

    // 4. EXPORT CONFIRMATION DIALOG (Mandated by Privacy Rule 6)
    if (showExportConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExportConfirmDialog = false },
            title = {
                Text((if (arabic) "تصدير التقرير" else stringResource(R.string.confirm_export_title)), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text((if (arabic) "سيُنشأ ملف PDF يحتوي على بيانات أدويتك وجرعاتك. شاركه فقط مع من تثق به." else stringResource(R.string.confirm_export_message)), fontSize = 13.sp, lineHeight = 18.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportConfirmDialog = false
                        // The PDF is built off the main thread: a 30-day history is enough drawing
                        // to drop frames while the dialog closes. Sharing starts an activity, so it
                        // stays on the scope's main dispatcher once the file exists.
                        scope.launch {
                            val pdfFile = withContext(Dispatchers.IO) {
                                MedicationReportPdfGenerator.generateAndSharePdf(
                                    context = context,
                                    profileName = if (arabic) "المستخدم (أنا)" else "Patient",
                                    adherenceRate = adherencePercent,
                                    activePlans = activePlans.filter { it.plan.isActive },
                                    recentDoses = dosesLast30Days
                                        .filter { it.event.effectiveAt() <= System.currentTimeMillis() || it.event.status != DoseStatus.PENDING }
                                        .sortedByDescending { it.event.effectiveAt() }
                                )
                            }
                            if (pdfFile != null) {
                                MedicationReportPdfGenerator.sharePdf(context, pdfFile)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = com.younes.pharmadex.ui.screens2.ddTokens().brand,
                        contentColor = com.younes.pharmadex.ui.screens2.ddTokens().brand.let { b ->
                            if (0.2126f * b.red + 0.7152f * b.green + 0.0722f * b.blue > 0.48f) Color(0xFF06281F) else Color.White
                        }
                    )
                ) {
                    Text((if (arabic) "تصدير" else stringResource(R.string.btn_export)), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportConfirmDialog = false }) {
                    Text((if (arabic) "إلغاء" else stringResource(R.string.btn_cancel)), color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                }
            }
        )
    }
}
