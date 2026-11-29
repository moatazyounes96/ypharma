package com.younes.ypharma.reminders.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.younes.ypharma.reminders.backup.EncryptedBackupManager
import com.younes.ypharma.reminders.data.RemindersRepository
import com.younes.ypharma.reminders.data.UserProfile
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReminderSettingsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onOpenBatteryGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { RemindersRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var defaultSnoozeMinutes by remember { mutableStateOf(10) }

    // Meal times default
    var breakfastTime by remember { mutableStateOf("08:00") }
    var lunchTime by remember { mutableStateOf("14:00") }
    var dinnerTime by remember { mutableStateOf("20:00") }
    var bedtimeTime by remember { mutableStateOf("23:00") }

    // Profiles
    val profiles by repository.getAllProfiles().collectAsState(initial = emptyList())
    var showAddProfileDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }

    // Backup
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YpColor.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(YpColor.Surface)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowRight else com.younes.ypharma.ui.components.YpIcons.ArrowLeft, 20.dp, YpColor.Navy)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.title_reminder_settings),
                        style = if (arabic) YpType.ScreenTitle.ar() else YpType.ScreenTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = YpColor.Navy
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(YpColor.Bg)
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. SNOOZE DURATION CONFIGURATION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.setting_snooze_duration),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = YpColor.Navy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            val active = defaultSnoozeMinutes == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) YpColor.Mint else YpColor.Surface)
                                    .clickable { defaultSnoozeMinutes = mins }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (arabic) "$mins د" else "$mins m",
                                    color = if (active) Color.White else YpColor.Navy,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 2. MEAL TIMES MAPPING (Translates "بعد الفطار" to concrete clock time)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.setting_meal_times),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = YpColor.Navy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (arabic) "تُستخدم لتحديد المواعيد بدقة عند اختيار تعليمات (بعد الفطور أو العشاء)."
                        else "Used to map relative meal times into concrete clock reminder times.",
                        fontSize = 11.sp,
                        color = YpColor.TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    listOf(
                        stringResource(R.string.setting_breakfast) to breakfastTime,
                        stringResource(R.string.setting_lunch) to lunchTime,
                        stringResource(R.string.setting_dinner) to dinnerTime,
                        stringResource(R.string.setting_bedtime) to bedtimeTime
                    ).forEach { (mealName, time) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(mealName, fontSize = 13.sp, color = YpColor.Navy)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(YpColor.MintTint)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(time, color = YpColor.MintDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // 3. MULTI-PROFILE SUPPORT (أنا / أمي / طفل)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (arabic) "الملفات الشخصية (أفراد الأسرة)" else "Family Profiles",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        TextButton(onClick = { showAddProfileDialog = true }) {
                            Text(stringResource(R.string.action_add_profile), fontSize = 12.sp, color = YpColor.MintDark)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profiles.forEach { p ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (p.isDefault) YpColor.MintTint else YpColor.Surface)
                                    .border(
                                        if (p.isDefault) 1.5.dp else 0.dp,
                                        if (p.isDefault) YpColor.Mint else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = p.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p.isDefault) YpColor.MintDark else YpColor.Navy
                                )
                            }
                        }
                    }
                }
            }

            // 4. BATTERY OPTIMIZATION LINK
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBatteryGuide() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.setting_battery_exempt),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.setting_battery_desc),
                            fontSize = 11.sp,
                            color = YpColor.TextMuted
                        )
                    }
                    com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight, 18.dp, YpColor.MintDark)
                }
            }

            // 5. LOCAL ENCRYPTED BACKUP & RESTORE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.setting_backup_restore),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = YpColor.Navy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.setting_backup_desc),
                        fontSize = 11.sp,
                        color = YpColor.TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val backupFile = File(context.filesDir, "ypharma_backup.ypbackup")
                                val success = EncryptedBackupManager.createEncryptedBackup(
                                    context,
                                    "ypharmaSecure2026".toCharArray(),
                                    backupFile
                                )
                                backupStatusMessage = if (success) {
                                    if (arabic) "تم إنشاء نسخة احتياطية مشفرة محلياً بنجاح." else "Local encrypted backup created."
                                } else {
                                    if (arabic) "فشل إنشاء النسخة الاحتياطية." else "Backup failed."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (arabic) "نسخ احتياطي" else "Backup", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val backupFile = File(context.filesDir, "ypharma_backup.ypbackup")
                                if (backupFile.exists()) {
                                    val success = EncryptedBackupManager.restoreEncryptedBackup(
                                        context,
                                        "ypharmaSecure2026".toCharArray(),
                                        backupFile
                                    )
                                    backupStatusMessage = if (success) {
                                        if (arabic) "تم استرجاع البيانات بنجاح." else "Database restored."
                                    } else {
                                        if (arabic) "فشل استرجاع البيانات." else "Restore failed."
                                    }
                                } else {
                                    backupStatusMessage = if (arabic) "لا يوجد ملف نسخ احتياطي سابق." else "No backup file found."
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (arabic) "استرجاع" else "Restore", fontSize = 12.sp)
                        }
                    }

                    if (backupStatusMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = backupStatusMessage!!,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = YpColor.MintDark
                        )
                    }
                }
            }
        }
    }

    if (showAddProfileDialog) {
        AlertDialog(
            onDismissRequest = { showAddProfileDialog = false },
            title = { Text(stringResource(R.string.action_add_profile), fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    placeholder = { Text(if (arabic) "اسم الملف (مثال: أمي)" else "Profile name (e.g. Mother)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProfileName.isNotBlank()) {
                            scope.launch {
                                val db = com.younes.ypharma.reminders.data.RemindersDatabase.getInstance(context)
                                db.profileDao().insertProfile(
                                    UserProfile(name = newProfileName.trim(), isDefault = false)
                                )
                                newProfileName = ""
                                showAddProfileDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = YpColor.Mint)
                ) {
                    Text(if (arabic) "إضافة" else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProfileDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}
