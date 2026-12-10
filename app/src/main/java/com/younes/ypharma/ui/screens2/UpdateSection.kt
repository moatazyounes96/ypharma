package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppUpdate
import com.younes.ypharma.AppUpdater
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class UpdStage { Idle, Checking, UpToDate, Failed, Available, Downloading, Ready, HashBad, SigBad, DlFailed }

/**
 * Settings row: app version, check for update, download with SHA-256 + signer check, one-tap install.
 *
 * Two entry points, one updater: [UpdateSection] is the shipped card and is what every call site and the
 * screen-shot test use, unchanged. [UpdateSectionCard] is the redesigned Settings screen's version card,
 * which draws the same state and makes the same calls in the detail-screen material. DdTokens is internal
 * to this module, so only the token-taking one is internal.
 */
@Composable
fun UpdateSection(arabic: Boolean, onOpenUpdates: () -> Unit = {}) {
    UpdateSectionCard(arabic = arabic, tokens = null, onOpenUpdates = onOpenUpdates)
}

@Composable
internal fun UpdateSectionCard(arabic: Boolean, tokens: DdTokens?, onOpenUpdates: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(UpdStage.Idle) }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var showDialog by remember { mutableStateOf(false) }
    val current = remember { AppUpdater.installedVersionName(ctx) }

    fun doCheck() {
        stage = UpdStage.Checking
        scope.launch {
            val r = withContext(Dispatchers.IO) { AppUpdater.check(ctx) }
            when (r) {
                is AppUpdater.Check.Available -> { update = r.update; stage = UpdStage.Available; onOpenUpdates() }
                AppUpdater.Check.UpToDate -> stage = UpdStage.UpToDate
                AppUpdater.Check.Failed -> stage = UpdStage.Failed
            }
        }
    }

    fun doDownload(u: AppUpdate) {
        stage = UpdStage.Downloading; progress = 0f
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                AppUpdater.download(ctx, u) { d, t -> if (t > 0) progress = (d.toFloat() / t).coerceIn(0f, 1f) }
            }
            when (r) {
                is AppUpdater.Download.Ready -> { file = r.file; stage = UpdStage.Ready }
                AppUpdater.Download.HashMismatch -> stage = UpdStage.HashBad
                AppUpdater.Download.WrongSignature -> stage = UpdStage.SigBad
                AppUpdater.Download.Failed -> stage = UpdStage.DlFailed
            }
        }
    }

    LaunchedEffect(com.younes.ypharma.UpdateIntent.pending.value) {
        if (com.younes.ypharma.UpdateIntent.pending.value) {
            com.younes.ypharma.UpdateIntent.pending.value = false
            doCheck()
        }
    }

    val status = when (stage) {
        UpdStage.Idle -> null
        UpdStage.Checking -> if (arabic) "جارٍ التحقق..." else "Checking..."
        UpdStage.UpToDate -> if (arabic) "أنت على آخر إصدار" else "You are on the latest version"
        UpdStage.Failed -> if (arabic) "تعذر التحقق من التحديث. تأكد من الإنترنت." else "Could not check for updates. Check your connection."
        UpdStage.Available -> (if (arabic) "تحديث متاح: " else "Update available: ") + (update?.versionName ?: "")
        UpdStage.Downloading -> (if (arabic) "جارٍ التحميل " else "Downloading ") + (progress * 100).toInt() + "%"
        UpdStage.Ready -> if (arabic) "تم التحميل والتحقق. جاهز للتثبيت" else "Downloaded and verified. Ready to install"
        UpdStage.HashBad -> if (arabic) "فشل التحقق من الملف (SHA-256). لم يتم التثبيت." else "File check (SHA-256) failed. Nothing was installed."
        UpdStage.SigBad -> if (arabic) "توقيع الملف لا يطابق التطبيق. لم يتم التثبيت." else "File signature does not match the app. Nothing was installed."
        UpdStage.DlFailed -> if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
    }

    val busy = stage == UpdStage.Checking || stage == UpdStage.Downloading
    val buttonLabel = when (stage) {
        UpdStage.Ready -> if (arabic) "تثبيت" else "Install"
        UpdStage.Available -> if (arabic) "تحديث" else "Update"
        else -> if (arabic) "تحقق من تحديث" else "Check for update"
    }
    val onButton: () -> Unit = {
        when (stage) {
            UpdStage.Ready -> file?.let { f ->
                if (AppUpdater.canInstall(ctx)) AppUpdater.install(ctx, f) else AppUpdater.openInstallPermission(ctx)
            }
            UpdStage.Available -> onOpenUpdates()
            else -> doCheck()
        }
    }

    if (tokens == null) {
        Column(
            Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface).padding(14.dp)
        ) {
            Text(if (arabic) "إصدار التطبيق" else "App version", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = YpColor.Navy)
            Text(current, fontSize = 12.sp, color = YpColor.TextMuted)
            if (status != null) Text(status, fontSize = 12.sp, color = YpColor.Navy, modifier = Modifier.padding(top = 6.dp))
            if (stage == UpdStage.Downloading) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onButton,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = YpShape.button,
                colors = ButtonDefaults.buttonColors(containerColor = YpColor.NavyFill)
            ) {
                Text(buttonLabel, fontSize = 13.sp)
            }
        }
    } else {
        val shape = RoundedCornerShape(12.dp)
        DdCard(tokens, radius = 24.dp, padding = 16.dp) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (arabic) "إصدار التطبيق" else "App version",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
                )
                // The version string keeps its Latin order on both pages.
                DdLtr {
                    Text(
                        text = current,
                        style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (status != null) {
                Spacer(Modifier.height(6.dp))
                Text(status, style = ddSt(11f, FontWeight.Normal, tokens.textSecondary))
            }
            if (stage == UpdStage.Downloading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.brand
                )
            }
            Spacer(Modifier.height(12.dp))
            // The mockup's neutral raised surface in dark; #141926 is its own yp-navy in light.
            val fill = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF141926)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(shape)
                    .background(if (busy) fill.copy(alpha = 0.6f) else fill)
                    .border(1.dp, if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color.Transparent, shape)
                    .clickable(enabled = !busy, onClick = onButton),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                YpIcon(YpIcons.RefreshCw, null, Color.White, size = 14.dp)
                Spacer(Modifier.width(8.dp))
                Text(buttonLabel, style = ddSt(12f, FontWeight.ExtraBold, Color.White))
            }
        }
    }

    val u = update
    if (showDialog && u != null) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text((if (arabic) "إصدار جديد " else "New version ") + u.versionName) },
            text = {
                Column {
                    if (u.sizeBytes > 0) Text("%.1f MB".format(u.sizeBytes / 1048576.0), fontSize = 12.sp, color = YpColor.TextMuted)
                    val notes = if (arabic) (u.notesAr ?: u.notesEn) else (u.notesEn ?: u.notesAr)
                    if (!notes.isNullOrBlank()) Text(notes, modifier = Modifier.padding(top = 8.dp), fontSize = 13.sp)
                    Text(
                        if (arabic) "بعد التحميل سيتحقق التطبيق من الملف ثم يطلب منك أندرويد تأكيد التثبيت."
                        else "After downloading, the app verifies the file, then Android asks you to confirm the install.",
                        modifier = Modifier.padding(top = 8.dp), fontSize = 12.sp, color = YpColor.TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false; doDownload(u) }) {
                    Text(if (arabic) "تحميل وتحديث" else "Download & update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(if (arabic) "لاحقًا" else "Later") } }
        )
    }
}
