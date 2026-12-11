package com.younes.ypharma.reminders.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.younes.ypharma.reminders.data.*
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize

@Composable
fun TodayDosesScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onAddPlan: () -> Unit = {},
    onOpenPlansList: () -> Unit = {},
    onOpenAdherence: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { RemindersRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var selectedDayOffset by remember { mutableStateOf(0) } // 0 = Today, -1 = Yesterday, 1 = Tomorrow
    var selectedProfileId by remember { mutableStateOf(1L) }

    // Calculate day start and day end for selectedDayOffset
    val (startEpoch, endEpoch, dayLabel) = remember(selectedDayOffset, arabic) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, selectedDayOffset)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val s = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val e = cal.timeInMillis

        val sdf = SimpleDateFormat("EEEE, d MMMM", if (arabic) Locale("ar") else Locale.ENGLISH)
        val label = when (selectedDayOffset) {
            0 -> if (arabic) "اليوم · " + sdf.format(Date(s)) else "Today · " + sdf.format(Date(s))
            -1 -> if (arabic) "أمس · " + sdf.format(Date(s)) else "Yesterday · " + sdf.format(Date(s))
            1 -> if (arabic) "غداً · " + sdf.format(Date(s)) else "Tomorrow · " + sdf.format(Date(s))
            else -> sdf.format(Date(s))
        }
        Triple(s, e, label)
    }

    val doseEventsRaw by repository.getEventsBetween(startEpoch, endEpoch).collectAsState(initial = emptyList())
    val doseEvents = remember(doseEventsRaw) { doseEventsRaw.sortedBy { it.event.effectiveAt() } }
    var editing by remember { mutableStateOf<DoseEventWithPlan?>(null) }
    editing?.let { target ->
        SnoozeDialog(
            item = target,
            arabic = arabic,
            onDismiss = { editing = null },
            onApply = { newEpoch, shiftRest ->
                editing = null
                scope.launch {
                    val moved = repository.rescheduleDose(target.event.id, newEpoch, shiftRest)
                    for ((id, t) in moved) {
                        com.younes.ypharma.reminders.alarm.AlarmScheduler.cancelSnoozeAlarm(context, id)
                        com.younes.ypharma.reminders.alarm.AlarmScheduler.scheduleDoseAlarm(context, id, t)
                    }
                }
            }
        )
    }
    val profiles by repository.getAllProfiles().collectAsState(initial = emptyList())
    val theme = LocalAppTheme.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlan,
                containerColor = theme.accent,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Text("+", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        },
        bottomBar = {
            YpBottomNav(
                activeId = "tools",
                arabic = arabic,
                onSelect = onSelectTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // TOP HEADER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.bgSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.title_today_doses),
                            style = if (arabic) YpType.ScreenTitle.ar() else YpType.ScreenTitle,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textMain
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dayLabel,
                            style = if (arabic) YpType.Caption.ar() else YpType.Caption,
                            fontSize = 12.sp,
                            color = theme.textMuted
                        )
                    }

                    // Action Icons: Plans list, Adherence stats, Settings
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(theme.bgPage)
                                .clickable { onOpenAdherence() }
                                .semantics { contentDescription = if (arabic) "الالتزام" else "Adherence" },
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Chart, 20.dp, theme.textMain)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(theme.bgPage)
                                .clickable { onOpenPlansList() }
                                .semantics { contentDescription = if (arabic) "الخطط" else "Plans" },
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Clipboard, 20.dp, theme.textMain)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(theme.bgPage)
                                .clickable { onOpenSettings() }
                                .semantics { contentDescription = if (arabic) "الإعدادات" else "Settings" },
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Gear, 20.dp, theme.textMain)
                        }
                    }
                }
            }

            // DATE STRIP (Yesterday, Today, Tomorrow + days)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.bgSurface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val offsets = listOf(-2, -1, 0, 1, 2, 3, 4)
                items(offsets) { offset ->
                    val isSelected = selectedDayOffset == offset
                    val label = when (offset) {
                        0 -> if (arabic) "اليوم" else "Today"
                        -1 -> if (arabic) "أمس" else "Yesterday"
                        1 -> if (arabic) "غداً" else "Tomorrow"
                        else -> {
                            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
                            SimpleDateFormat("E d", if (arabic) Locale("ar") else Locale.ENGLISH).format(c.time)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) theme.accent else theme.bgPage)
                            .clickable { selectedDayOffset = offset }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMain,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(theme.borderCard))

            // QUICK ACTION: RECORD / ADD NEW DOSE (LINKED TO CORE DATABASE)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.accent.copy(alpha = 0.12f))
                    .clickable { onAddPlan() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(theme.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (arabic) "تسجيل جرعة جديدة" else "Record New Dose",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = theme.textMain
                        )
                        Text(
                            text = if (arabic) "ربط مباشر بقاعدة بيانات الأدوية الرسمية" else "Linked to official medicines database",
                            fontSize = 11.sp,
                            color = theme.textMuted
                        )
                    }
                }
                com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight, 18.dp, theme.accent)
            }

            // DOSES TIMELINE CONTENT
            if (doseEvents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(YpColor.MintTint),
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Pill, 32.dp, androidx.compose.ui.graphics.Color.Unspecified)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (arabic) "لا توجد جرعات مجدولة لهذا اليوم" else "No doses scheduled for this day",
                            fontWeight = FontWeight.SemiBold,
                            color = YpColor.Navy,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (arabic) "اضغط على زر (+) لإضافة دواء وتحديد مواعيد الجرعات"
                            else "Tap the (+) button to add medication and schedule reminders",
                            color = YpColor.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(doseEvents, key = { it.event.id }) { item ->
                        DoseEventCard(
                            item = item,
                            arabic = arabic,
                            onTake = {
                                scope.launch { repository.markDoseTaken(item.event.id) }
                            },
                            onSkip = {
                                scope.launch { repository.markDoseSkipped(item.event.id) }
                            },
                            onSnooze = { editing = item }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoseEventCard(
    item: DoseEventWithPlan,
    arabic: Boolean,
    onTake: () -> Unit,
    onSkip: () -> Unit,
    onSnooze: () -> Unit
) {
    val theme = LocalAppTheme.current
    val event = item.event
    val plan = item.plan
    val timeStr = com.younes.ypharma.AppSettings.time(event.effectiveAt(), arabic)

    val statusColor = when (event.status) {
        DoseStatus.TAKEN -> theme.accent
        DoseStatus.PENDING -> theme.textMain
        DoseStatus.SNOOZED -> YpColor.Gold
        DoseStatus.SKIPPED -> theme.textMuted
        DoseStatus.MISSED -> if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    }

    val statusText = when (event.status) {
        DoseStatus.TAKEN -> stringResource(R.string.status_taken)
        DoseStatus.PENDING -> stringResource(R.string.status_pending)
        DoseStatus.SNOOZED -> stringResource(R.string.status_snoozed)
        DoseStatus.SKIPPED -> stringResource(R.string.status_skipped)
        DoseStatus.MISSED -> stringResource(R.string.status_missed)
    }

    val cardShape = RoundedCornerShape(16.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, cardShape)
                else Modifier
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = theme.bgCard),
        elevation = CardDefaults.cardElevation(defaultElevation = if (theme.isGlass) 0.dp else 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // TOP ROW: Time + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeStr,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = theme.textMain
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                // Dosage Form Pill (form icon + family colour)
                val formStyle = com.younes.ypharma.ui.components.FormStyles.forPlanForm(plan.form.raw)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (theme.isDark) formStyle.color.copy(alpha = 0.22f) else formStyle.tint)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.younes.ypharma.ui.components.YpGlyph(formStyle.icon, 14.dp, formStyle.color)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = plan.form.label(arabic),
                        color = formStyle.color,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // DRUG NAME & STRENGTH (enlarged for instant legibility)
            Text(
                text = plan.customName,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = theme.textMain
            )
            if (!plan.strengthText.isNullOrBlank()) {
                Text(
                    // "457 mg / 5 ml" is a Latin measure: in a right-to-left line bidi reorders it to
                    // "mg / 5 ml 457" unless the run is isolated.
                    text = com.younes.ypharma.ltrRun(plan.strengthText),
                    fontSize = 12.sp,
                    color = theme.textMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // DOSE AMOUNT & INSTRUCTIONS
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    // "5.0 ml" read as "ml 5.0" in the Arabic cell; an Arabic unit ("قرص") keeps its
                    // own order with only the number isolated.
                    text = com.younes.ypharma.ltrAmount(plan.doseAmount.toString(), plan.doseUnit),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = theme.accent
                )
                Text("•", color = theme.textMuted.copy(alpha = 0.4f))
                Text(
                    text = when (plan.instructions) {
                        MealInstruction.BEFORE_MEAL -> stringResource(R.string.instruction_before_meal)
                        MealInstruction.AFTER_MEAL -> stringResource(R.string.instruction_after_meal)
                        MealInstruction.WITH_MEAL -> stringResource(R.string.instruction_with_meal)
                        MealInstruction.IRRELEVANT -> stringResource(R.string.instruction_irrelevant)
                    },
                    fontSize = 12.sp,
                    color = theme.textMuted
                )
            }

            // ACTION BUTTONS (Only if not already taken or skipped)
            if (event.status == DoseStatus.PENDING || event.status == DoseStatus.SNOOZED) {
                Spacer(modifier = Modifier.height(12.dp))
                Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(theme.borderCard))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTake,
                        modifier = Modifier.weight(1.5f),
                        shape = com.younes.ypharma.ui.theme.YpShape.button,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                    ) {
                        Text(stringResource(R.string.action_take), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.weight(1f),
                        shape = com.younes.ypharma.ui.theme.YpShape.button,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(if (arabic) "تأجيل" else "Snooze", fontSize = 13.sp, color = theme.textMain, maxLines = 1, softWrap = false)
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text(stringResource(R.string.action_skip), fontSize = 12.sp, color = theme.textMuted)
                    }
                }
            }
        }
    }
}


/** Snooze or move one dose: quick delays from now, or an exact time. Optionally moves the rest of the day's doses of the same medicine by the same amount. */
@Composable
private fun SnoozeDialog(
    item: DoseEventWithPlan,
    arabic: Boolean,
    onDismiss: () -> Unit,
    onApply: (Long, Boolean) -> Unit
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    var shiftRest by remember { mutableStateOf(true) }
    val fmt: (Long) -> String = { com.younes.ypharma.AppSettings.time(it, arabic) }
    val cur = item.event.effectiveAt()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (arabic) "تأجيل أو تعديل الميعاد" else "Snooze or change time", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text((if (arabic) "الميعاد الحالي: " else "Current time: ") + fmt(cur), fontSize = 13.sp, color = theme.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(10, 30, 60).forEach { m ->
                        OutlinedButton(
                            onClick = { onApply(System.currentTimeMillis() + m * 60_000L, shiftRest) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text(
                                if (arabic) (if (m == 60) "ساعة" else "$m د") else (if (m == 60) "1 h" else "$m min"),
                                fontSize = 13.sp, maxLines = 1, softWrap = false
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = cur }
                        android.app.TimePickerDialog(context, { _, h, mi ->
                            val t = Calendar.getInstance().apply {
                                timeInMillis = item.event.scheduledAt
                                set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                            }
                            onApply(t.timeInMillis, shiftRest)
                        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                ) { Text(if (arabic) "اختيار ميعاد محدد" else "Pick an exact time", color = Color.White, maxLines = 1, softWrap = false) }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { shiftRest = !shiftRest },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = shiftRest, onCheckedChange = { shiftRest = it })
                    Text(
                        if (arabic) "تحريك باقي جرعات اليوم لنفس الدواء بنفس المدة" else "Move the rest of today's doses of this medicine by the same amount",
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (arabic) "إلغاء" else "Cancel") } }
    )
}
