package com.younes.pharmadex.ui.screens2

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
import com.younes.pharmadex.AppUpdate
import com.younes.pharmadex.AppUpdater
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.PdShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class UpdStage { Idle, Checking, UpToDate, Failed, Available, Downloading, Ready, HashBad, SigBad, DlFailed }

/**
 * Settings update section: renders the App Version card followed by the exact same unified
 * [DbSectionCard] used on the Updates page, so both screens share one consistent design,
 * icon-only Stop controls, concurrent multi-DB updates, and per-DB verification & encryption badges.
 */
@Composable
internal fun UpdateSectionCard(arabic: Boolean, tokens: DdTokens?, onOpenUpdates: () -> Unit = {}, collapsibleDbPacks: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(UpdStage.Idle) }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var showDialog by remember { mutableStateOf(false) }
    // The installer refused to open, so the button is not dead and the reason is on screen.
    var installRefused by remember { mutableStateOf(false) }
    // When the last check answered, so pressing the button visibly changes something even when the
    // answer is "you are on the latest version".
    var lastCheckedAt by remember { mutableStateOf<Long?>(null) }
    val current = remember { AppUpdater.installedVersionName(ctx) }

    fun doCheck() {
        stage = UpdStage.Checking
        scope.launch {
            val started = System.currentTimeMillis()
            val r = withContext(Dispatchers.IO) { AppUpdater.check(ctx) }
            // A check that answers in 200 ms left the card looking untouched, so the button read as
            // dead (his report, 23 Dec 2026). The spinner stays up long enough to be seen, and the
            // card says when it last looked.
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 900L) delay(900L - elapsed)
            lastCheckedAt = System.currentTimeMillis()
            when (r) {
                is AppUpdater.Check.Available -> {
                    update = r.update
                    AppUpdateCache.latest = r.update
                    AppUpdateCache.checkedUpToDate = false
                    // A verified file kept from an earlier session means this is not a download, it is
                    // an install: the 30 MB is not fetched twice (user crawl, 21 Dec 2026).
                    val kept = withContext(Dispatchers.IO) { AppUpdater.readyFile(ctx, r.update) }
                    if (kept != null) { file = kept; stage = UpdStage.Ready } else stage = UpdStage.Available
                    // The result stays on this card. Navigating away the moment a check found something
                    // made the button look dead: the person pressed it and the screen they were on did
                    // not change (his report, 23 Dec 2026). The button itself becomes Update.
                }
                AppUpdater.Check.UpToDate -> {
                    update = null
                    AppUpdateCache.latest = null
                    AppUpdateCache.checkedUpToDate = true
                    stage = UpdStage.UpToDate
                }
                AppUpdater.Check.Failed -> stage = UpdStage.Failed
            }
        }
    }

    fun doDownload(u: AppUpdate) {
        stage = UpdStage.Downloading
        progress = 0f
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                AppUpdater.download(ctx, u) { d, t -> if (t > 0) progress = (d.toFloat() / t).coerceIn(0f, 1f) }
            }
            when (r) {
                is AppUpdater.Download.Ready -> {
                    // Verified: keep it, so closing the app before installing no longer throws it away.
                    file = withContext(Dispatchers.IO) { AppUpdater.keepReady(ctx, u, r.file) } ?: r.file
                    stage = UpdStage.Ready
                }
                AppUpdater.Download.HashMismatch -> stage = UpdStage.HashBad
                AppUpdater.Download.WrongSignature -> stage = UpdStage.SigBad
                AppUpdater.Download.UnreadableArchive -> stage = UpdStage.DlFailed
                AppUpdater.Download.Failed -> stage = UpdStage.DlFailed
            }
        }
    }

    LaunchedEffect(com.younes.pharmadex.UpdateIntent.pending.value) {
        if (com.younes.pharmadex.UpdateIntent.pending.value) {
            com.younes.pharmadex.UpdateIntent.pending.value = false
            doCheck()
        }
    }

    // The section answers on open (his voice note, 21 Dec 2026): it checks the app version by itself
    // the first time it appears, so "check for update" is a re-check rather than the only way to
    // learn anything. One check per appearance, and none while a download is already running.
    LaunchedEffect(Unit) {
        if (stage == UpdStage.Idle) doCheck()
    }

    // The data packs the same way, through the check the app already runs at start: it is throttled
    // to one real round of requests per interval and it fills the offer this section draws, so the
    // page can say "data update available" without anyone pressing anything.
    LaunchedEffect(Unit) {
        // Asked now, not "if the hourly check allows it": the banner and the card under it must agree
        // with what is published the moment the person opens this section.
        withContext(Dispatchers.IO) { CatalogueAutoUpdate.checkNow(ctx) }
    }

    val status = when (stage) {
        UpdStage.Idle -> null
        UpdStage.Checking -> if (arabic) "جارٍ التحقق..." else "Checking..."
        UpdStage.UpToDate -> if (arabic) "كل شيء محدَّث" else "Everything is up to date"
        UpdStage.Failed -> if (arabic) "تعذر التحقق من التحديث. تأكد من الإنترنت." else "Could not check for updates. Check your connection."
        UpdStage.Available -> (if (arabic) "تحديث متاح: " else "Update available: ") + (update?.versionName ?: "")
        UpdStage.Downloading -> if (arabic) isolateNumbers("جارٍ التحميل ${(progress * 100).toInt()}%") else "Downloading ${(progress * 100).toInt()}%"
        UpdStage.Ready -> if (arabic) "تم التحميل والتحقق. جاهز للتثبيت" else "Downloaded and verified. Ready to install"
        UpdStage.HashBad -> if (arabic) "فشل التحقق من الملف (SHA-256). لم يتم التثبيت." else "File check (SHA-256) failed. Nothing was installed."
        UpdStage.SigBad -> if (arabic) "توقيع الملف لا يطابق التطبيق. لم يتم التثبيت." else "File signature does not match the app. Nothing was installed."
        UpdStage.DlFailed -> if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
    }

    // Recomputed on every stage change: the person may grant the permission in Settings and come back.
    val canInstallNow = remember(stage) { AppUpdater.canInstall(ctx) }
    val busy = stage == UpdStage.Checking || stage == UpdStage.Downloading
    val buttonLabel = when (stage) {
        UpdStage.Ready -> if (arabic) "تثبيت" else "Install"
        UpdStage.Available -> if (arabic) "تحديث" else "Update"
        else -> if (arabic) "تحقق من تحديث التطبيق" else "Check for app update"
    }
    val onButton: () -> Unit = {
        when (stage) {
            UpdStage.Ready -> file?.let { f ->
                // A refused installer is not a dead button: it says what happened and offers the
                // permission screen, which is the only thing that can unblock it (his round of
                // 20 Dec 2026).
                if (!AppUpdater.canInstall(ctx)) {
                    AppUpdater.openInstallPermission(ctx)
                } else if (!AppUpdater.install(ctx, f)) {
                    installRefused = true
                    AppUpdater.openInstallPermission(ctx)
                }
            }
            UpdStage.Available -> onOpenUpdates()
            else -> doCheck()
        }
    }

    if (tokens == null) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(14.dp)
        ) {
            Text(if (arabic) "إصدار التطبيق" else "App version", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PdColor.Navy)
            Text(current, fontSize = 12.sp, color = PdColor.TextMuted)
            if (status != null) Text(status, fontSize = 12.sp, color = PdColor.Navy, modifier = Modifier.padding(top = 6.dp))
            if (stage == UpdStage.Downloading) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onButton,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = PdShape.button,
                colors = ButtonDefaults.buttonColors(containerColor = PdColor.NavyFill),
            ) {
                Text(buttonLabel, fontSize = 13.sp)
            }
            if (installRefused) {
                Text(
                    if (arabic) "فتحنا إعدادات تثبيت التطبيقات: اسمح للتطبيق بالتثبيت ثم اضغط تثبيت مرة أخرى."
                    else "The install settings were opened: allow this app to install, then tap Install again.",
                    fontSize = 11.sp,
                    color = PdColor.TextMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Unified App Version Card (matching UpdatesScreen)
            DdCard(
                tokens = tokens,
                radius = 24.dp,
                padding = 16.dp,
                watermark = { DdWatermark(PdIcons.Refresh, tokens.brand.copy(alpha = 0.10f)) },
            ) {
                val dataOffer = CatalogueAutoUpdate.offer
                // The offer is a snapshot from the last check; what the banner may say is what the
                // phone still lacks right now. It offered the search pack while the card underneath
                // showed the medicines pack as current, and it stayed after the download (his report,
                // 23 Dec 2026). Both go away when each line is read against the phone.
                val packGeneration = DbRun.anyGeneration
                val pendingLive = remember(dataOffer, packGeneration) {
                    packsStillMissing(dataOffer?.pending.orEmpty()) { part ->
                        runCatching { DeviceDb.storedVersion(ctx, part) }.getOrDefault(0L)
                    }
                }
                LaunchedEffect(dataOffer, pendingLive) {
                    if (dataOffer != null && pendingLive.isEmpty()) CatalogueAutoUpdate.clearOffer()
                }
                if (pendingLive.isNotEmpty()) {
                    val offerBytes = pendingLive.sumOf { it.meta.bytes }
                    val names = pendingLive.joinToString(if (arabic) "، " else ", ") {
                        if (arabic) it.part.labelAr else it.part.labelEn
                    }
                    val countPart = if (pendingLive.size > 1) {
                        if (arabic) "${pendingLive.size} حزم: " else "${pendingLive.size} packs: "
                    } else ""
                    val versions = if (pendingLive.size == 1) {
                        val p = pendingLive.first()
                        val installed = runCatching { DeviceDb.storedVersion(ctx, p.part) }.getOrDefault(0L)
                        if (installed > 0L) {
                            if (arabic) " · المثبّت: $installed · المتاح: ${p.meta.version}"
                            else " · installed: $installed · available: ${p.meta.version}"
                        } else if (arabic) " · المتاح: ${p.meta.version}" else " · available: ${p.meta.version}"
                    } else ""
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentLookalike.copy(alpha = 0.12f))
                            .border(1.dp, tokens.accentLookalike.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .clickable {
                                // Name the packs to the page, then open it: the tap leads to the rows
                                // the banner is about, not to a page that shows a different pack.
                                DbFocus.focusOn(pendingLive.map { it.part })
                                onOpenUpdates()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            (if (arabic) "تحديث بيانات متاح · " else "Data update available · ") +
                                mb(offerBytes, arabic) + " · " + countPart + names + versions,
                            style = ddSt(11.5f, FontWeight.Bold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (arabic) "عرض" else "View",
                            style = ddSt(11.5f, FontWeight.ExtraBold, tokens.accentLookalike),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (arabic) "إصدار التطبيق" else "App version",
                            style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                        )
                        Spacer(Modifier.height(3.dp))
                        DdLatin(current, tokens, size = 17f, weight = FontWeight.ExtraBold, color = tokens.brandInk)
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenUpdates)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (arabic) "صفحة التحديثات" else "Updates page",
                            style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                        )
                    }
                }

                if (status != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary))
                }
                val checkedAt = lastCheckedAt
                if (checkedAt != null && stage != UpdStage.Checking) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        (if (arabic) "آخر فحص " else "Last checked ") +
                            java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(checkedAt)),
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                    )
                }
                if (stage == UpdStage.Downloading) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = tokens.brand,
                    )
                }

                Spacer(Modifier.height(12.dp))
                val shape = RoundedCornerShape(12.dp)
                val fill = if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF141926)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(shape)
                        .background(if (busy) fill.copy(alpha = 0.6f) else fill)
                        .border(1.dp, if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color.Transparent, shape)
                        .clickable(enabled = !busy, onClick = onButton),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stage == UpdStage.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        PdIcon(PdIcons.Refresh, null, Color.White, size = 14.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(buttonLabel, style = ddSt(12f, FontWeight.ExtraBold, Color.White))
                }
                // A failed check is not a dead end (owner, 24 Dec 2026): the same tap used to re-run
                // the call that had just failed. The published page on the CDN lists the builds and
                // downloads them, so the person can still update when the check cannot answer.
                if (stage == UpdStage.Failed) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "تعذر الفحص. افتح صفحة التحديث وحمّل أحدث نسخة من هناك."
                        else "Could not check. Open the updates page and download the newest build there.",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "افتح صفحة التحديث" else "Open the updates page",
                        style = ddSt(11f, FontWeight.ExtraBold, tokens.brandInk),
                        modifier = Modifier.clickable { AppUpdater.openUpdatesPage(ctx) },
                    )
                }
                // Said before the 30 MB is fetched, not after: on a fresh phone Android has not granted
                // "install unknown apps" to Pharmadex, and the install screen is a dead end the person
                // only discovers at the end (user crawl, 21 Dec 2026). One line, and the switch itself.
                if (!canInstallNow) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "أندرويد لم يسمح لـ Pharmadex بتثبيت التطبيقات بعد. فعّل «تثبيت تطبيقات غير معروفة» من هذه الشاشة، وإلا سيتوقف التثبيت في آخره."
                        else "Android has not allowed Pharmadex to install apps yet. Turn on \"Install unknown apps\" from here, or the install will stop at the end.",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "فتح الإذن" else "Open the permission",
                        style = ddSt(11f, FontWeight.ExtraBold, tokens.brandInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { AppUpdater.openInstallPermission(ctx) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }

            // 2. Unified Database Update Card (identical to UpdatesScreen)
            DbSectionCard(
                arabic = arabic,
                tokens = tokens,
                collapsiblePacks = collapsibleDbPacks,
                // The card said "up to date" on a phone whose packs were behind, because nothing had
                // asked the version files since the section opened (his screenshot, 23 Dec 2026).
                autoCheck = true,
            )
        }
    }

    val u = update
    if (showDialog && u != null) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text((if (arabic) "إصدار جديد " else "New version ") + u.versionName) },
            text = {
                Column {
                    if (u.sizeBytes > 0) Text(
                        ArNum.measure(String.format(java.util.Locale.US, "%.1f", u.sizeBytes / 1_000_000.0), "MB", arabic),
                        fontSize = 12.sp, color = PdColor.TextMuted,
                    )
                    val notes = if (arabic) (u.notesAr ?: u.notesEn) else (u.notesEn ?: u.notesAr)
                    if (!notes.isNullOrBlank()) Text(notes, modifier = Modifier.padding(top = 8.dp), fontSize = 13.sp)
                    Text(
                        if (arabic) "بعد التحميل سيتحقق التطبيق من الملف ثم يطلب منك أندرويد تأكيد التثبيت."
                        else "After downloading, the app verifies the file, then Android asks you to confirm the install.",
                        modifier = Modifier.padding(top = 8.dp), fontSize = 12.sp, color = PdColor.TextMuted,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false; doDownload(u) }) {
                    Text(if (arabic) "تحميل وتحديث" else "Download & update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(if (arabic) "لاحقًا" else "Later") } },
        )
    }
}
