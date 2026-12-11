package com.younes.ypharma.reminders.ui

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
import com.younes.ypharma.R
import com.younes.ypharma.reminders.data.MedicationPlanWithDetails
import com.younes.ypharma.reminders.data.RemindersRepository
import com.younes.ypharma.reminders.data.ScheduleType
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun PlansListScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onAddPlan: () -> Unit = {},
    onEditPlan: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { RemindersRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val plans by repository.getAllPlans().collectAsState(initial = emptyList())
    var pendingDelete by remember { mutableStateOf<MedicationPlanWithDetails?>(null) }

    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            com.younes.ypharma.ui.screens2.DdCurvedHeader(
                tokens = com.younes.ypharma.ui.screens2.ddTokens(),
                ar = arabic,
                title = stringResource(R.string.title_medication_plans),
                onBack = onBack,
                trailing = { Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.younes.ypharma.ui.screens2.ddTokens().brand)
                        .clickable { onAddPlan() },
                    contentAlignment = Alignment.Center,
                ) { Text("+", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Bold) } },
            )
        },
    ) { padding ->
        if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Clipboard, 40.dp, androidx.compose.ui.graphics.Color.Unspecified)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (arabic) "لا توجد خطط أدوية مضافة حالياً" else "No medication plans added yet",
                        fontWeight = FontWeight.Bold,
                        color = com.younes.ypharma.ui.screens2.ddTokens().textPrimary,
                        fontSize = 16.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(plans, key = { it.plan.id }) { item ->
                    PlanCardItem(
                        item = item,
                        arabic = arabic,
                        onToggleActive = { active ->
                            scope.launch { repository.togglePlanActive(item.plan.id, active) }
                        },
                        onEdit = { onEditPlan(item.plan.id) },
                        onDelete = { pendingDelete = item },
                        onDuplicate = {
                            scope.launch {
                                val suffix = if (arabic) "(نسخة)" else "(Copy)"
                                val dup = item.plan.copy(id = 0L, customName = "${item.plan.customName} $suffix")
                                val times = item.times.map { it.timeOfDay }
                                repository.savePlan(dup, times, item.stock?.copy(planId = 0L))
                            }
                        }
                    )
                }
            }
        }
    }

    pendingDelete?.let { delItem ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(if (arabic) "حذف الخطة الدوائية؟" else "Delete medication plan?") },
            text = {
                Text(
                    if (arabic) "سيتم حذف خطة \"${delItem.plan.customName}\" وإيقاف تنبيهاتها القادمة."
                    else "This will delete \"${delItem.plan.customName}\" and cancel its upcoming reminders."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = delItem.plan.id
                        pendingDelete = null
                        scope.launch { repository.deletePlan(id) }
                    }
                ) {
                    Text(stringResource(R.string.btn_delete), color = if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(if (arabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
fun PlanCardItem(
    item: MedicationPlanWithDetails,
    arabic: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    val plan = item.plan
    val scheduleSummary = when (plan.scheduleType) {
        ScheduleType.FIXED_TIMES -> item.times.joinToString(", ") { it.timeOfDay }
        ScheduleType.EVERY_N_HOURS -> if (arabic) "كل ${plan.intervalHours ?: 8} ساعات" else "Every ${plan.intervalHours ?: 8} hours"
        ScheduleType.SPECIFIC_WEEKDAYS -> if (arabic) "أيام محددة أسبوعياً" else "Specific weekdays"
        ScheduleType.AS_NEEDED -> stringResource(R.string.schedule_as_needed)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val formStyle = com.younes.ypharma.ui.components.FormStyles.forPlanForm(plan.form.raw)
                Box(
                    modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(formStyle.tint),
                    contentAlignment = Alignment.Center
                ) { com.younes.ypharma.ui.components.YpGlyph(formStyle.icon, 24.dp, formStyle.color) }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.customName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (plan.isActive) com.younes.ypharma.ui.screens2.ddTokens().textPrimary else com.younes.ypharma.ui.screens2.ddTokens().textSecondary
                    )
                    if (!plan.strengthText.isNullOrBlank()) {
                        Text(
                            text = plan.strengthText,
                            fontSize = 12.sp,
                            color = com.younes.ypharma.ui.screens2.ddTokens().textSecondary
                        )
                    }
                }

                Switch(
                    checked = plan.isActive,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = com.younes.ypharma.ui.screens2.ddTokens().brand
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dose details & schedule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${plan.doseAmount} ${plan.doseUnit} · $scheduleSummary",
                    fontSize = 12.sp,
                    color = com.younes.ypharma.ui.screens2.ddTokens().brand,
                    fontWeight = FontWeight.SemiBold
                )

                if (item.stock != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(com.younes.ypharma.ui.screens2.ddTokens().emeraldSurface)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (arabic) "متبقي: ${item.stock.remainingUnits.toInt()}" else "Stock: ${item.stock.remainingUnits.toInt()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.younes.ypharma.ui.screens2.ddTokens().brand
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(com.younes.ypharma.ui.screens2.ddTokens().cardBorder))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.btn_edit), fontSize = 12.sp, color = com.younes.ypharma.ui.screens2.ddTokens().brand)
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onDuplicate) {
                    Text(stringResource(R.string.btn_duplicate), fontSize = 12.sp, color = com.younes.ypharma.ui.screens2.ddTokens().textPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.btn_delete), fontSize = 12.sp, color = if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626))
                }
            }
        }
    }
}
