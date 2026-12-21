package com.younes.pharmadex.ui.screens2

import com.younes.pharmadex.BuildConfig
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import com.younes.pharmadex.data.DeviceDb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.AppUpdate
import com.younes.pharmadex.AppUpdater
import com.younes.pharmadex.ui.components.PdIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Process-level cache so Settings (UpdateSectionCard) and UpdatesScreen share the latest APK check state. */
internal object AppUpdateCache {
    var latest by mutableStateOf<AppUpdate?>(null)
    var checkedUpToDate by mutableStateOf(false)
}

/** One released version and what changed in it. Kept in the app so the list works offline. */
private data class ReleaseNote(val version: String, val ar: List<String>, val en: List<String>)

private val RELEASES = listOf(
    ReleaseNote(
        "1.0.86",
        listOf(
            "الرسائل الخاصة: شات كامل مع حالة القراءة و«يكتب الآن» ومن متصل الآن.",
            "صور شخصية قابلة للاختيار لكل دور، وشارة توثيق موحّدة.",
            "شاشة البروفايل الجديدة: الاسم مع اللقب، البريد، وحالة التوثيق في مكان واحد."
        ),
        listOf(
            "Private messages: full chat with read state, typing and who is online.",
            "Pickable profile faces per role and one consistent verified badge.",
            "New profile screen: name with title, email and verification state in one place."
        )
    ),
    ReleaseNote(
        "1.0.79",
        listOf(
            "بطاقة الدواء: إزالة قسم More وتنسيق أفضل للعناوين.",
            "إعدادات المظهر: نمط قياسي وزجاجي، وألوان مميزة.",
            "إصلاحات في البحث والكتالوج."
        ),
        listOf(
            "Drug card: More section removed and cleaner headings.",
            "Appearance: standard and glass styles with accent colours.",
            "Search and catalogue fixes."
        )
    ),
    ReleaseNote(
        "1.0.63",
        listOf(
            "محرر منشورات جديد في Talk مع استطلاع رأي اختياري.",
            "توثيق الحساب للصيادلة برفع كارنيه النقابة.",
            "أداء أسرع في القوائم الطويلة."
        ),
        listOf(
            "New Talk post composer with an optional poll.",
            "Pharmacist verification by uploading the syndicate ID.",
            "Faster long lists."
        )
    )
)

/** Release notes arrive as one paragraph; each sentence becomes one bullet. */
private fun splitNotes(text: String?): List<String> =
    if (text.isNullOrBlank()) emptyList()
    else text.split(Regex("(?<=[.؟!])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }.take(8)

/**
 * The one place an update is offered. Check for update elsewhere only opens this page.
 * Download is verified (SHA-256 + signer) before Android is asked to install.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec: the unified curved header, no bottom bar on this screen, the
 * installed-version card with its -12 degree refresh watermark and the brand-red version number, the
 * check button as a filled control instead of a text link, and the changelog bullets aligned by a Row
 * with a 6dp dot so the second line of a wrapped bullet lines up under the first in both languages.
 * The check, the download, the hash and signature checks and the install path are unchanged.
 */
@Composable
fun UpdatesScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    dbSetupMode: Boolean = false,
    onContinueToHome: (() -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = remember { AppUpdater.installedVersionName(ctx) }
    var checking by remember { mutableStateOf(false) }
    var upToDate by remember { mutableStateOf(AppUpdateCache.checkedUpToDate && AppUpdateCache.latest == null) }
    var failed by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppUpdate?>(AppUpdateCache.latest) }
    var file by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }
    var remoteReleases by remember { mutableStateOf<List<Pair<String, List<String>>>>(emptyList()) }
    var coreDbReady by remember { mutableStateOf(false) }
    var missingParts by remember { mutableStateOf<List<DeviceDb.Part>>(emptyList()) }

    LaunchedEffect(DbRun.staticGeneration, DbRun.anyGeneration, DbRun.stage) {
        val missing = withContext(Dispatchers.IO) { DeviceDb.missingCoreParts(ctx) }
        missingParts = missing
        coreDbReady = missing.isEmpty()
    }

    LaunchedEffect(arabic) {
        val rows = withContext(Dispatchers.IO) { AppUpdater.changelog(ctx) }
        if (rows.isNotEmpty()) {
            remoteReleases = rows.map { r ->
                val notes = if (arabic) (r.notesAr ?: r.notesEn) else (r.notesEn ?: r.notesAr)
                var lines = splitNotes(notes)
                if (lines.isEmpty()) {
                    val local = RELEASES.firstOrNull { it.version == r.versionName }
                    if (local != null) lines = if (arabic) local.ar else local.en
                }
                r.versionName to lines
            }.filter { it.second.isNotEmpty() }
        }
    }

    // Declared before check(): a local is not visible above its own declaration, and the review's
    // guard on the top of check() read it two lines too early.
    var downloading by remember { mutableStateOf(false) }

    fun check() {
        if (checking || downloading) return
        checking = true; upToDate = false; failed = false; message = null
        scope.launch {
            when (val r = withContext(Dispatchers.IO) { AppUpdater.check(ctx) }) {
                is AppUpdater.Check.Available -> {
                    update = r.update
                    AppUpdateCache.latest = r.update
                    AppUpdateCache.checkedUpToDate = false
                    checking = false
                }
                AppUpdater.Check.UpToDate -> {
                    update = null
                    AppUpdateCache.latest = null
                    AppUpdateCache.checkedUpToDate = true
                    upToDate = true
                    checking = false
                }
                AppUpdater.Check.Failed -> { failed = true; checking = false }
            }
        }
    }

    LaunchedEffect(com.younes.pharmadex.UpdateIntent.pending.value) {
        if (com.younes.pharmadex.UpdateIntent.pending.value) {
            com.younes.pharmadex.UpdateIntent.pending.value = false
            check()
        }
    }


    fun download(u: AppUpdate) {
        if (downloading) return
        downloading = true; progress = 0f; message = null
        scope.launch {
            try {
                when (val r = withContext(Dispatchers.IO) {
                    AppUpdater.download(ctx, u) { d, t ->
                        if (t > 0) {
                            val p = (d.toFloat() / t).coerceIn(0f, 1f)
                            android.os.Handler(android.os.Looper.getMainLooper()).post { progress = p }
                        }
                    }
                }) {
                    is AppUpdater.Download.Ready -> { file = r.file; message = if (arabic) "تم التحميل والتحقق. اضغط تثبيت." else "Downloaded and verified. Tap install." }
                    AppUpdater.Download.HashMismatch -> message = if (arabic) "فشل التحقق من الملف. لم يتم التثبيت." else "File check failed. Nothing was installed."
                    AppUpdater.Download.WrongSignature -> message = if (arabic) "توقيع الملف لا يطابق التطبيق. لم يتم التثبيت." else "Signature does not match. Nothing was installed."
                    AppUpdater.Download.UnreadableArchive -> message = if (arabic) "الملف نُزِّل لكن التطبيق غير قادر على قراءته. أعد التنزيل، أو نزّله من الرابط في المتصفح." else "The file downloaded but this app could not read it. Try the download again, or open the link in the browser."
                    AppUpdater.Download.Failed -> message = if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
                }
            } finally {
                downloading = false
            }
        }
    }

    val tokens = ddTokens()
    // A tapped pack notification lands here on that pack's own card (main, 19 Dec 2026). Read once on
    // entry and cleared, so the banner belongs to the tap that opened the page and not to every visit.
    val focus = remember { com.younes.pharmadex.UpdateFocus.take() }
    val focusPart = focus.first
    val focusVersion = focus.second

    DdScreenFrame(
        tokens = tokens,
        header = {
            DdCurvedHeader(
                tokens = tokens,
                ar = arabic,
                title = if (dbSetupMode) {
                    if (arabic) "تحديث قاعدة البيانات" else "Database update"
                } else {
                    if (arabic) "التحديثات" else "Updates"
                },
                subtitle = if (dbSetupMode) {
                    if (arabic) "حمّل قاعدة البيانات لتشغيل البحث والأدوات بدون إنترنت"
                    else "Download the database to use search and tools offline"
                } else {
                    if (arabic) "إصدار التطبيق وسجل التحسينات" else "The app's version and what changed"
                },
                onBack = if (dbSetupMode && onContinueToHome != null) onContinueToHome else onBack,
            )
        },
        bottomBar = null,
    ) {
        if (dbSetupMode) {
            // The approved board (16 Dec): before the download, while it runs, paused, and with the
            // connection lost. It reads its own sizes from the served manifests and its progress
            // from DbRun, so nothing on it is a number written into the layout.
            FirstRunSetupScreen(
                arabic = arabic,
                tokens = tokens,
                onLater = { onContinueToHome?.invoke() },
                onReady = { onContinueToHome?.invoke() },
            )
        }
        // On a first run with no data this screen is the only thing shown: no app-update card.
        if (!dbSetupMode)         DdCard(
            tokens = tokens,
            radius = 24.dp,
            watermark = { DdWatermark(PdIcons.Refresh, tokens.brand.copy(alpha = 0.12f)) }
,
        ) {
            val u = update
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (arabic) "الإصدار المثبّت" else "Installed version",
                        style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                    )
                    Spacer(Modifier.height(4.dp))
                    DdLatin(current, tokens, size = 18f, weight = FontWeight.ExtraBold, color = tokens.brandInk)
                }
                when {
                    u != null -> DdPill(
                        text = if (arabic) "تحديث متاح" else "Update available",
                        background = tokens.accentLookalike.copy(alpha = 0.14f),
                        foreground = tokens.accentLookalike,
                        border = tokens.accentLookalike.copy(alpha = 0.30f),
                    )
                    checking -> DdPill(
                        text = if (arabic) "جارٍ التحقق" else "Checking",
                        background = tokens.recessed,
                        foreground = tokens.textSecondary,
                        border = tokens.recessedBorder,
                    )
                    failed -> DdPill(
                        text = if (arabic) "تعذر التحقق" else "Check failed",
                        background = tokens.brand.copy(alpha = 0.12f),
                        foreground = tokens.brandInk,
                        border = tokens.brand.copy(alpha = 0.28f),
                    )
                    upToDate -> DdPill(
                        text = if (arabic) "محدّث" else "Up to date",
                        background = tokens.emeraldSurface,
                        foreground = tokens.emerald,
                        border = tokens.emeraldBorder,
                    )
                    else -> DdPill(
                        text = if (arabic) "التحقق متاح" else "Ready to check",
                        background = tokens.recessed,
                        foreground = tokens.textSecondary,
                        border = tokens.recessedBorder,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            DdDivider(tokens)
            Spacer(Modifier.height(10.dp))
            when {
                checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.width(14.dp).height(14.dp),
                        strokeWidth = 2.dp,
                        color = tokens.brand,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (arabic) "بيفحص التحديثات…" else "Checking for updates…",
                        style = ddSt(12f, FontWeight.Bold, tokens.textSecondary),
                    )
                }
                failed -> Text(
                    if (arabic) "تعذر التحقق. تأكد من الإنترنت." else "Could not check. Check your connection.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                )
                upToDate -> Text(
                    if (arabic) "كل شيء محدَّث." else "Everything is up to date.",
                    style = ddSt(12f, FontWeight.Bold, tokens.emerald),
                )
                u != null -> {
                    Text(
                        (if (arabic) "إصدار جديد: " else "New version: ") + u.versionName,
                        style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                    )
                    val notes = if (arabic) (u.notesAr ?: u.notesEn) else (u.notesEn ?: u.notesAr)
                    if (!notes.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        DdBody(notes, tokens, size = 11.5f)
                    }
                    if (progress > 0f && progress < 1f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            color = tokens.brand,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    DdPrimaryButton(
                        label = if (file != null) (if (arabic) "تثبيت" else "Install") else (if (arabic) "تحميل التحديث" else "Download update"),
                        tokens = tokens,
                        onClick = {
                            val f = file
                            if (f != null) {
                                if (!AppUpdater.canInstall(ctx)) {
                                    AppUpdater.openInstallPermission(ctx)
                                } else if (!AppUpdater.install(ctx, f)) {
                                    AppUpdater.openInstallPermission(ctx)
                                }
                            } else download(u)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> Text(
                    if (arabic) "تحقق من وجود إصدار أحدث." else "Check whether a newer build exists.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                )
            }
            message?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = ddSt(11.5f, FontWeight.Bold, tokens.textPrimary))
            }
            if (u == null) {
                Spacer(Modifier.height(12.dp))
                DdPrimaryButton(
                    label = if (arabic) "تحقق من تحديث" else "Check for update",
                    tokens = tokens,
                    onClick = { check() },
                    icon = PdIcons.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // The database's own card, directly under the app's when opened normally (in dbSetupMode it is shown first above).
        if (!dbSetupMode) {
            DbSectionCard(
                arabic = arabic,
                tokens = tokens,
                autoCheck = focusPart != null,
                focusPartKey = focusPart,
                focusVersion = focusVersion,
            )
        }

        Text(
            if (arabic) "ما الجديد" else "What's new",
            style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.fillMaxWidth(),
        )

        // The hand-written list is notes from older releases, kept in the app so the card works with
        // no connection. It is not this build's changelog, so it may not carry a Current pill: the
        // pill claimed "Current" beside "Version 1.0.86" on a 1.0.1294 build for a hundred-odd
        // releases (main, 18 Dec 2026). The build's own version is stated above the list, from the
        // same value the header uses, so it cannot drift again.
        val handWritten = remoteReleases.isEmpty()
        val shown = if (!handWritten) remoteReleases
                    else RELEASES.map { it.version to (if (arabic) it.ar else it.en) }
        if (handWritten) {
            Text(
                (if (arabic) "إصدار هذا التطبيق: " else "This build: ") + BuildConfig.VERSION_NAME,
                style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (arabic) "الملاحظات التالية محفوظة في التطبيق من إصدارات سابقة، وليست وصفًا لهذا الإصدار."
                else "The notes below are kept in the app from earlier releases and do not describe this build.",
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }
        shown.forEachIndexed { index, rel ->
            val isCurrent = !handWritten &&
                (rel.first == current || (index == 0 && shown.none { it.first == current }))
            DdCard(tokens = tokens, radius = 24.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (arabic) "إصدار " else "Version ") + rel.first,
                        style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    // No pill on a hand-written note: neither "Current" nor "Previous" is true of a
                    // list that is not a release history.
                    if (!handWritten) {
                        Spacer(Modifier.width(8.dp))
                        DdPill(
                            text = if (isCurrent) (if (arabic) "الحالي" else "Current") else (if (arabic) "السابق" else "Previous"),
                            background = if (isCurrent) tokens.emeraldSurface else tokens.recessed,
                            foreground = if (isCurrent) tokens.emerald else tokens.textSecondary,
                            border = if (isCurrent) tokens.emeraldBorder else tokens.recessedBorder,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                rel.second.forEach { line ->
                    DdBulletLine(line, tokens, dot = tokens.emerald)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}
