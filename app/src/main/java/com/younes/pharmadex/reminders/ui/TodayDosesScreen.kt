package com.younes.pharmadex.reminders.ui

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
import com.younes.pharmadex.R
import com.younes.pharmadex.reminders.data.*
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize
import com.younes.pharmadex.ui.screens2.DdCard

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

        val dayText = com.younes.pharmadex.DateText.format(s, "EEEE, d MMMM", arabic)
        val label = when (selectedDayOffset) {
            0 -> if (arabic) "اليوم · " + dayText else "Today · " + dayText
            -1 -> if (arabic) "أمس · " + dayText else "Yesterday · " + dayText
            1 -> if (arabic) "غداً · " + dayText else "Tomorrow · " + dayText
            else -> dayText
        }
        Triple(s, e, label)
    }

    val doseEventsRaw by repository.getEventsBetween(startEpoch, endEpoch).collectAsState(initial = emptyList())
    val doseEvents = remember(doseEventsRaw) { doseEventsRaw.sortedBy { it.event.effectiveAt() } }
    var editing by remember { mutableStateOf<DoseEventWithPlan?>(null) }
    // An alarm whose notification the system drops is a dose that never reaches him, and until now
    // that happened silently: the permission was only requested from a button inside Settings.
    // The card below says so in one line and asks for it right here (main, 21 Dec 2026).
    var notifGranted by remember {
        mutableStateOf(
            android.os.Build.VERSION.SDK_INT < 33 ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }
    // One clock for the whole list, ticked here and not inside each card: his Pixel kept reading
    // "Upcoming" at 15:02 for a 15:00 dose, so the card's own tick never reached the label. A single
    // source that every card reads cannot be missed by a card that is not recomposed on its own.
    var clockNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(15_000)
            clockNow = System.currentTimeMillis()
        }
    }
    // Exact alarms are a separate permission on Android 12 and up and the app asked for neither it
    // nor the notification permission where a reminder is created, which is why nothing fired on his
    // phone with the notification permission granted (device check, 21 Dec 2026).
    val alarmManager = remember {
        context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
    }
    var exactOk by remember {
        mutableStateOf(android.os.Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms())
    }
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
                        com.younes.pharmadex.reminders.alarm.AlarmScheduler.cancelSnoozeAlarm(context, id)
                        com.younes.pharmadex.reminders.alarm.AlarmScheduler.scheduleDoseAlarm(context, id, t)
                    }
                }
            }
        )
    }
    val profiles by repository.getAllProfiles().collectAsState(initial = emptyList())
    val theme = LocalAppTheme.current
    // The reminders family moves onto the same design language as the seven redesigned screens
    // (DdTokens + ddSt), so a card here is the card on the drug page and the settings screen.

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlan,
                containerColor = theme.accent,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.semantics {
                    contentDescription = if (arabic) "إضافة خطة دواء جديدة" else "Add medication plan"
                }
            ) {
                Text("+", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        },
        bottomBar = {
            PdBottomNavOverlay(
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
            // THE SHARED CURVED HEADER, with the three actions this screen owns in its trailing slot.
            com.younes.pharmadex.ui.screens2.DdCurvedHeader(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                ar = arabic,
                title = stringResource(R.string.title_today_doses),
                subtitle = dayLabel,
                trailing = {
                    ActionDot(com.younes.pharmadex.ui.screens2.ddTokens(), com.younes.pharmadex.ui.components.PdIcons.Chart, if (arabic) "الالتزام" else "Adherence", onOpenAdherence)
                    ActionDot(com.younes.pharmadex.ui.screens2.ddTokens(), com.younes.pharmadex.ui.components.PdIcons.Clipboard, if (arabic) "الخطط" else "Plans", onOpenPlansList)
                    ActionDot(com.younes.pharmadex.ui.screens2.ddTokens(), com.younes.pharmadex.ui.components.PdIcons.Gear, if (arabic) "الإعدادات" else "Settings", onOpenSettings)
                },
            )

            if (!notifGranted || !exactOk) {
                DdCard(
                    tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    radius = 16.dp,
                    padding = 12.dp,
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            when {
                                !notifGranted -> if (arabic) "الإشعارات مقفولة: التذكيرات مش هتوصلك." else "Notifications are off: reminders will not reach you."
                                else -> if (arabic) "التنبيهات الدقيقة مقفولة: التذكير ممكن يتأخر." else "Exact alarms are off: a reminder can arrive late."
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        Text(
                            when {
                                !notifGranted -> if (arabic) "فعّلها من هنا، وإلا الجرعة بتفوت من غير ما تعرف." else "Turn them on here, otherwise a dose passes without you knowing."
                                else -> if (arabic) "اسمح بالتذكيرات الدقيقة من الإعدادات، وإلا أندرويد بيأجل التنبيه." else "Allow exact alarms in settings, otherwise Android delays the alarm."
                            },
                            fontSize = 12.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary,
                        )
                        Button(
                            onClick = {
                                if (!notifGranted) {
                                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                                        notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                android.net.Uri.parse("package:" + context.packageName),
                                            )
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Text(
                                when {
                                    !notifGranted -> if (arabic) "تشغيل الإشعارات" else "Turn on notifications"
                                    else -> if (arabic) "السماح بالتنبيهات الدقيقة" else "Allow exact alarms"
                                }
                            )
                        }
                    }
                }
            }

            // DATE STRIP (Yesterday, Today, Tomorrow + days)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(com.younes.pharmadex.ui.screens2.ddTokens().card)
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
                            com.younes.pharmadex.DateText.format(c.timeInMillis, "E d", arabic)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                            .clickable { selectedDayOffset = offset }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else com.younes.pharmadex.ui.screens2.ddTokens().textPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(com.younes.pharmadex.ui.screens2.ddTokens().cardBorder))

            // QUICK ACTION: RECORD / ADD NEW DOSE (LINKED TO CORE DATABASE)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(com.younes.pharmadex.ui.screens2.ddTokens().brand.copy(alpha = 0.12f))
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
                            .background(com.younes.pharmadex.ui.screens2.ddTokens().brand),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        // The second line used to read "ربط مباشر بقاعدة بيانات الأدوية الرسمية",
                        // which described how the app is wired rather than what the button does.
                        // Nothing true and useful can be said in that space about the tap itself,
                        // so the banner carries the title alone.
                        Text(
                            text = if (arabic) "تسجيل جرعة جديدة" else "Record New Dose",
                            style = com.younes.pharmadex.ui.screens2.ddSt(13f, FontWeight.Bold, com.younes.pharmadex.ui.screens2.ddTokens().textPrimary)
                        )
                    }
                }
                com.younes.pharmadex.ui.components.PdGlyph(if (arabic) com.younes.pharmadex.ui.components.PdIcons.ArrowLeft else com.younes.pharmadex.ui.components.PdIcons.ArrowRight, 18.dp, com.younes.pharmadex.ui.screens2.ddTokens().brand)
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
                                .background(com.younes.pharmadex.ui.screens2.ddTokens().brand.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Pill, 32.dp, androidx.compose.ui.graphics.Color.Unspecified)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (arabic) "لا توجد جرعات مجدولة لهذا اليوم" else "No doses scheduled for this day",
                            style = com.younes.pharmadex.ui.screens2.ddSt(15f, FontWeight.SemiBold, com.younes.pharmadex.ui.screens2.ddTokens().textPrimary)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (arabic) "اضغط على زر (+) لإضافة دواء وتحديد مواعيد الجرعات"
                            else "Tap the (+) button to add medication and schedule reminders",
                            style = com.younes.pharmadex.ui.screens2.ddSt(13f, FontWeight.Medium, com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(doseEvents, key = { it.event.id }) { item ->
                        DoseEventCard(
                            item = item,
                            arabic = arabic,
                            nowMs = clockNow,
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
    onSnooze: () -> Unit,
    nowMs: Long = System.currentTimeMillis(),
) {
    val theme = LocalAppTheme.current
    val event = item.event
    val plan = item.plan
    val timeStr = com.younes.pharmadex.AppSettings.time(event.effectiveAt(), arabic)

    val statusColor = when (event.status) {
        DoseStatus.TAKEN -> com.younes.pharmadex.ui.screens2.ddTokens().brand
        DoseStatus.PENDING -> com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
        DoseStatus.SNOOZED -> com.younes.pharmadex.ui.screens2.ddTokens().accentRemind
        DoseStatus.SKIPPED -> com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
        DoseStatus.MISSED -> if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    }

    // The label follows the clock, not only the stored status: a dose whose time has come is due,
    // and after a two-hour window it is overdue. Status alone kept a 1:05 dose saying "قادمة" at
    // 1:06 and an hour later (main, 21 Dec 2026). Ticked every 30 s so the card changes while the
    // screen is open.
    val dueAtMs = event.effectiveAt()
    val clockDue = (event.status == DoseStatus.PENDING || event.status == DoseStatus.SNOOZED) && dueAtMs <= nowMs
    val clockOverdue = clockDue && nowMs - dueAtMs > 2 * 60 * 60 * 1000L
    val statusText = when {
        clockOverdue -> stringResource(R.string.status_overdue)
        clockDue -> stringResource(R.string.status_due)
        else -> when (event.status) {
            DoseStatus.TAKEN -> stringResource(R.string.status_taken)
            DoseStatus.PENDING -> stringResource(R.string.status_pending)
            DoseStatus.SNOOZED -> stringResource(R.string.status_snoozed)
            DoseStatus.SKIPPED -> stringResource(R.string.status_skipped)
            DoseStatus.MISSED -> stringResource(R.string.status_missed)
        }
    }

    val cardShape = RoundedCornerShape(16.dp)

    DdCard(
        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
        modifier = Modifier.fillMaxWidth(),
        radius = 16.dp,
        padding = 14.dp,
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
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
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
                val formStyle = com.younes.pharmadex.ui.components.FormStyles.forPlanForm(plan.form.raw)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (theme.isDark) formStyle.color.copy(alpha = 0.22f) else formStyle.tint)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.younes.pharmadex.ui.components.PdGlyph(formStyle.icon, 14.dp, formStyle.color)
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
                color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
            )
            if (!plan.strengthText.isNullOrBlank()) {
                Text(
                    // "457 mg / 5 ml" is a Latin measure: in a right-to-left line bidi reorders it to
                    // "mg / 5 ml 457" unless the run is isolated.
                    text = com.younes.pharmadex.ltrRun(plan.strengthText),
                    fontSize = 12.sp,
                    color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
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
                    text = com.younes.pharmadex.ltrAmount(plan.doseAmount.toString(), plan.doseUnit),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = com.younes.pharmadex.ui.screens2.ddTokens().brand
                )
                Text("•", color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary.copy(alpha = 0.4f))
                Text(
                    text = when (plan.instructions) {
                        MealInstruction.BEFORE_MEAL -> stringResource(R.string.instruction_before_meal)
                        MealInstruction.AFTER_MEAL -> stringResource(R.string.instruction_after_meal)
                        MealInstruction.WITH_MEAL -> stringResource(R.string.instruction_with_meal)
                        MealInstruction.IRRELEVANT -> stringResource(R.string.instruction_irrelevant)
                    },
                    fontSize = 12.sp,
                    color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                )
            }

            // ACTION BUTTONS (Only if not already taken or skipped)
            if (event.status == DoseStatus.PENDING || event.status == DoseStatus.SNOOZED) {
                Spacer(modifier = Modifier.height(12.dp))
                Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(com.younes.pharmadex.ui.screens2.ddTokens().cardBorder))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTake,
                        modifier = Modifier.weight(1.5f),
                        shape = com.younes.pharmadex.ui.theme.PdShape.button,
                        colors = ButtonDefaults.buttonColors(containerColor = com.younes.pharmadex.ui.screens2.ddTokens().brand)
                    ) {
                        Text(stringResource(R.string.action_take), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onSnooze,
                        modifier = Modifier.weight(1f),
                        shape = com.younes.pharmadex.ui.theme.PdShape.button,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Text(if (arabic) "تأجيل" else "Snooze", fontSize = 13.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary, maxLines = 1, softWrap = false)
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text(stringResource(R.string.action_skip), fontSize = 12.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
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
    // The switch defaulted to ON and was forgotten every time the dialog opened, so snoozing one
    // dose moved the rest of the day unless he unticked it again on that visit. It now starts from
    // what he chose last time, and the first choice is one dose only (main, 21 Dec 2026).
    val reminderPrefs = remember { context.getSharedPreferences("pd_reminder_prefs", android.content.Context.MODE_PRIVATE) }
    var shiftRest by remember { mutableStateOf(reminderPrefs.getBoolean("snooze_shift_rest", false)) }
    val fmt: (Long) -> String = { com.younes.pharmadex.AppSettings.time(it, arabic) }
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
                            onClick = { onApply(maxOf(System.currentTimeMillis(), cur) + m * 60_000L, shiftRest) },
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
                                timeInMillis = cur
                                set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                            }
                            onApply(t.timeInMillis, shiftRest)
                        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                ) { Text(if (arabic) "اختيار ميعاد محدد" else "Pick an exact time", color = Color.White, maxLines = 1, softWrap = false) }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        shiftRest = !shiftRest
                        reminderPrefs.edit().putBoolean("snooze_shift_rest", shiftRest).apply()
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = shiftRest, onCheckedChange = {
                        shiftRest = it
                        reminderPrefs.edit().putBoolean("snooze_shift_rest", it).apply()
                    })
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

/** One of the header's trailing actions: a 36dp rounded square, the shared header's own shape. */
@Composable
private fun ActionDot(
    tokens: com.younes.pharmadex.ui.screens2.DdTokens,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        com.younes.pharmadex.ui.components.PdGlyph(icon, 20.dp, com.younes.pharmadex.ui.screens2.ddTokens().headerInk)
    }
}
