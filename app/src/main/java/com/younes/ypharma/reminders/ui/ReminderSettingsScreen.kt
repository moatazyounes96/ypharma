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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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

    var backupStatusMessage by remember { mutableStateOf<String?>(null) }

    // A real export (main, 2026-12-09 20:13). The file leaves app storage through the system save
    // sheet so it can land in Drive or be sent anywhere, and the passphrase is typed here, at export
    // and again at restore, so nothing is compiled in and a backup survives an uninstall. Scope is
    // the reminders database, which is all this screen ever covered.
    var exportPass by remember { mutableStateOf("") }
    var exportPass2 by remember { mutableStateOf("") }
    var restorePass by remember { mutableStateOf("") }
    var showExport by remember { mutableStateOf(false) }
    var showRestore by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            val ok = try {
                // Flush the write-ahead log first, or the file read here can be missing the plan the
                // user added a minute ago.
                RemindersRepository.checkpoint(context)
                val db = EncryptedBackupManager.databaseFile(context)
                if (db == null) false else context.contentResolver.openOutputStream(uri)?.use { out ->
                    EncryptedBackupManager.encrypt(out, db.readBytes(), exportPass.toCharArray())
                } != null
            } catch (e: Exception) { false }
            backupStatusMessage = when {
                ok && arabic -> "تم حفظ النسخة الاحتياطية في الملف الذي اخترته."
                ok -> "Backup saved to the file you chose."
                arabic -> "فشل إنشاء النسخة الاحتياطية."
                else -> "Backup failed."
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use {
                    EncryptedBackupManager.decrypt(it, restorePass.toCharArray())
                }
            } catch (e: Exception) { null }
            // Not a plain file write: the open Room database and its journals are closed first, or the
            // restore races the handle the app is still using (H-09).
            val ok = if (bytes == null) false else RemindersRepository.replaceDatabase(context, bytes)
            backupStatusMessage = when {
                ok && arabic -> "تم استرجاع البيانات."
                ok -> "Reminders restored."
                bytes == null && arabic -> "الملف أو كلمة المرور غير صحيحة."
                bytes == null -> "That file or passphrase is not right."
                arabic -> "فشل استرجاع البيانات."
                else -> "Restore failed."
            }
        }
    }

    // The chosen snooze is a preference, not screen state: it used to reset to 10 every time the
    // screen closed, so a user who picked 20 got 10 back on the next alarm.
    val reminderPrefs = remember { context.getSharedPreferences("yp_reminder_prefs", android.content.Context.MODE_PRIVATE) }
    var defaultSnoozeMinutes by remember { mutableStateOf(reminderPrefs.getInt("default_snooze_min", 10)) }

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

    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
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
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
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
                
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. SNOOZE DURATION CONFIGURATION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                                    .clickable {
                                        defaultSnoozeMinutes = mins
                                        reminderPrefs.edit().putInt("default_snooze_min", mins).apply()
                                    }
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
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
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
                            onClick = { exportPass = ""; exportPass2 = ""; showExport = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (arabic) "نسخ احتياطي" else "Backup", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { restorePass = ""; showRestore = true },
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

                    if (showExport) {
                        val tooShort = exportPass.length < 8
                        val mismatch = exportPass != exportPass2
                        AlertDialog(
                            onDismissRequest = { showExport = false },
                            title = { Text(if (arabic) "\u0643\u0644\u0645\u0629 \u0645\u0631\u0648\u0631 \u0627\u0644\u0646\u0633\u062e\u0629" else "Backup passphrase") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (arabic) "\u0627\u0643\u062a\u0628 \u0643\u0644\u0645\u0629 \u0645\u0631\u0648\u0631 \u062a\u062d\u0641\u0638\u0647\u0627. \u0628\u062f\u0648\u0646\u0647\u0627 \u0644\u0627 \u064a\u0645\u0643\u0646 \u0641\u062a\u062d \u0627\u0644\u0645\u0644\u0641."
                                         else "Type a passphrase you will remember. Without it the file cannot be opened.",
                                        fontSize = 12.sp)
                                    OutlinedTextField(value = exportPass, onValueChange = { exportPass = it },
                                        label = { Text(if (arabic) "\u0643\u0644\u0645\u0629 \u0627\u0644\u0645\u0631\u0648\u0631" else "Passphrase") },
                                        singleLine = true, visualTransformation = PasswordVisualTransformation())
                                    OutlinedTextField(value = exportPass2, onValueChange = { exportPass2 = it },
                                        label = { Text(if (arabic) "\u062a\u0623\u0643\u064a\u062f \u0643\u0644\u0645\u0629 \u0627\u0644\u0645\u0631\u0648\u0631" else "Confirm passphrase") },
                                        singleLine = true, visualTransformation = PasswordVisualTransformation())
                                    if (tooShort) Text(if (arabic) "\u0668 \u0623\u062d\u0631\u0641 \u0639\u0644\u0649 \u0627\u0644\u0623\u0642\u0644." else "At least 8 characters.", fontSize = 11.sp, color = YpColor.MintDark)
                                    if (mismatch) Text(if (arabic) "\u0627\u0644\u0643\u0644\u0645\u062a\u0627\u0646 \u063a\u064a\u0631 \u0645\u062a\u0637\u0627\u0628\u0642\u062a\u064a\u0646." else "The two do not match.", fontSize = 11.sp, color = YpColor.MintDark)
                                }
                            },
                            confirmButton = {
                                TextButton(enabled = !tooShort && !mismatch, onClick = {
                                    showExport = false
                                    exportLauncher.launch(EncryptedBackupManager.fileNameFor())
                                }) { Text(if (arabic) "\u062d\u0641\u0638" else "Save") }
                            },
                            dismissButton = { TextButton(onClick = { showExport = false }) { Text(if (arabic) "\u0625\u0644\u063a\u0627\u0621" else "Cancel") } }
                        )
                    }

                    if (showRestore) {
                        AlertDialog(
                            onDismissRequest = { showRestore = false },
                            title = { Text(if (arabic) "\u0627\u0633\u062a\u0631\u062c\u0627\u0639 \u0646\u0633\u062e\u0629" else "Restore a backup") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (arabic) "\u0627\u062e\u062a\u0631 \u0627\u0644\u0645\u0644\u0641 \u062b\u0645 \u0627\u0643\u062a\u0628 \u0643\u0644\u0645\u0629 \u0627\u0644\u0645\u0631\u0648\u0631 \u0627\u0644\u062a\u064a \u0627\u0633\u062a\u062e\u062f\u0645\u062a\u0647\u0627 \u0639\u0646\u062f \u0627\u0644\u062d\u0641\u0638."
                                         else "Pick the file, then type the passphrase you used when you saved it.",
                                        fontSize = 12.sp)
                                    OutlinedTextField(value = restorePass, onValueChange = { restorePass = it },
                                        label = { Text(if (arabic) "\u0643\u0644\u0645\u0629 \u0627\u0644\u0645\u0631\u0648\u0631" else "Passphrase") },
                                        singleLine = true, visualTransformation = PasswordVisualTransformation())
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showRestore = false
                                    restoreLauncher.launch(arrayOf("*/*"))
                                }) { Text(if (arabic) "\u0627\u062e\u062a\u0631 \u0627\u0644\u0645\u0644\u0641" else "Choose file") }
                            },
                            dismissButton = { TextButton(onClick = { showRestore = false }) { Text(if (arabic) "\u0625\u0644\u063a\u0627\u0621" else "Cancel") } }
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
