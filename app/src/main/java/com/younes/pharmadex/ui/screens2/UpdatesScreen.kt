package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.AppUpdate
import com.younes.pharmadex.AppUpdater
import com.younes.pharmadex.BuildConfig
import com.younes.pharmadex.DateText
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.PackPrefs
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdWordmark
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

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

/**
 * The live offline packs served by the catalogue backend: the build's own list, not a copy of it.
 *
 * The page used to carry a list of its own, and the settings card carried a different one, so the two
 * screens could show different packs for the same phone (his word through main, 23 Dec 2026: both
 * walk the same list). [DeviceDb.LIVE_PARTS] is that list: Medicines, Search, Images, Interactions,
 * Doses, Leaflets.
 */
private val UPDATES_LIVE_PARTS: List<DeviceDb.Part> = DeviceDb.LIVE_PARTS
// Prices, logos, and legal classification are merged into the medicines pack (22 Dec 2026), so the
// updates screen shows the live packs only.

/** Release notes arrive as one paragraph; each sentence becomes one bullet. */
private fun splitNotes(text: String?): List<String> =
    if (text.isNullOrBlank()) emptyList()
    else text.split(Regex("(?<=[.؟!])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }.take(8)

private fun formatMbShort(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes.coerceAtLeast(0L) / 1_000_000.0)

private fun formatShortDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
        if (parsed != null) SimpleDateFormat("d MMM", Locale.US).format(parsed) else iso.take(10)
    } catch (_: Exception) {
        iso.take(10)
    }
}

/** The table that carries each pack's data, for the row count on the diagnostics block. */
private val PACK_PRIMARY_TABLE = mapOf(
    DeviceDb.Part.Medicines to "product",
    DeviceDb.Part.Interactions to "interaction_pair",
    DeviceDb.Part.Doses to "dose_rule_engine",
    DeviceDb.Part.Leaflets to "leaflet",
    DeviceDb.Part.Leaflet to "leaflet",
)

/**
 * What the app can actually see, pack by pack: the version on disk, whether it opened, and the row
 * count of the table that carries the data. A screenshot of this block is a complete diagnosis of
 * the data layer, which is the difference between "it does not work" and an answer (23 Dec 2026).
 *
 * The handles are the app's own cached ones, so nothing is opened twice and nothing is closed here:
 * a pack that opens for this block is the same handle the search screen reads.
 */
@Composable
private fun PackDiagnostics(arabic: Boolean, tokens: DdTokens) {
    val ctx = LocalContext.current
    var lines by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        val read = withContext(Dispatchers.IO) { UPDATES_LIVE_PARTS.map { describePack(ctx, it) } }
        lines = read
        com.younes.pharmadex.data.PdTrace.note("updates", "pack state: " + read.joinToString(" | "))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.recessed)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = if (arabic) "ما يراه التطبيق الآن" else "What the app can see now",
            style = ddSt(11f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        if (lines.isEmpty()) {
            Text(
                text = if (arabic) "جارٍ القراءة…" else "reading…",
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
            )
        }
        lines.forEach { line ->
            Text(line, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary))
        }
    }
}

/** One pack as the app finds it: version, whether it opens, and how many rows it can read. */
private fun describePack(ctx: android.content.Context, part: DeviceDb.Part): String {
    val label = part.labelEn
    if (!DeviceDb.hasDatabase(ctx, part)) return "$label · not installed"
    val version = DeviceDb.storedMeta(ctx, part)?.version ?: 0L
    val db = DeviceDb.open(ctx, part) ?: return "$label · v$version · will not open"
    val table = PACK_PRIMARY_TABLE[part]
    if (table == null) return "$label · v$version · open"
    return try {
        val rows = db.rawQuery("SELECT count(*) FROM $table", null).use { c ->
            if (c.moveToFirst()) c.getLong(0) else -1L
        }
        "$label · v$version · open · $rows rows"
    } catch (e: Throwable) {
        "$label · v$version · open · no $table: ${e.javaClass.simpleName}"
    }
}

private fun formatCount(n: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(n)

/** A count as the strip shows it: a dash when it could not be read, never a silent zero. */
private fun countText(n: Long): String = if (n < 0L) "—" else formatCount(n)

/** The three numbers on the strip, read from the packs themselves. */
private fun readPackCounts(ctx: android.content.Context): Triple<Long, Long, Long> {
    val states = com.younes.pharmadex.data.PackStates.all(ctx)
    fun rows(part: DeviceDb.Part, table: String): Long =
        states.firstOrNull { it.part == part }?.rowCount(table) ?: -1L
    return Triple(
        rows(DeviceDb.Part.Medicines, "product"),
        rows(DeviceDb.Part.Interactions, "interaction_pair"),
        rows(DeviceDb.Part.Doses, "dose_rule_engine"),
    )
}

private fun packAccent(part: DeviceDb.Part, tokens: DdTokens): Color = when (part) {
    DeviceDb.Part.Medicines -> tokens.emerald
    DeviceDb.Part.Leaflets -> Color(0xFF0284C7)
    DeviceDb.Part.Logos -> Color(0xFF6366F1)
    DeviceDb.Part.Interactions -> Color(0xFFD97706)
    DeviceDb.Part.Doses -> Color(0xFF8B5CF6)
    DeviceDb.Part.Prices -> Color(0xFF0EA5E9)
    else -> tokens.brand
}

private fun packIcon(part: DeviceDb.Part): ImageVector = when (part) {
    DeviceDb.Part.Medicines -> PdIcons.Pill
    DeviceDb.Part.Leaflets -> PdIcons.Clipboard
    DeviceDb.Part.Logos -> PdIcons.Factory
    DeviceDb.Part.Interactions -> PdIcons.Interactions
    DeviceDb.Part.Doses -> PdIcons.Calculator
    DeviceDb.Part.Prices -> PdIcons.PriceTag
    else -> PdIcons.Layers
}

/**
 * Redesigned Updates screen:
 * - Integrated System Health Cockpit embedded inside the Unified Curved Obsidian Header (using the
 *   original PNG pharmadex wordmark), combining App version, DB build, live status pill, and a
 *   single unified Check / Update All action.
 * - 2-Tab Segmented Switcher: (0) Packs & Data (6) | (1) Release Notes.
 * - Tab 0: iOS-style multi-color offline storage breakdown bar, 3-metric live catalogue strip,
 *   2-column Bento grid for the 6 offline packs with tinted icons, toggles, and 1-tap updates, plus
 *   SQLCipher / SHA-256 verification status.
 * - Tab 1: Editorial release history with aligned bullets and upcoming-update highlight.
 * - Preserves `dbSetupMode` (FirstRunSetupScreen), `UpdateFocus`, `AppUpdateCache`, SHA-256/signer
 *   verification, and all `db-part-*` / `db-toggle-*` test tags.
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
    val tokens = ddTokens()
    val current = remember { AppUpdater.installedVersionName(ctx) }

    // App update state
    var checkingApp by remember { mutableStateOf(false) }
    var appUpToDate by remember { mutableStateOf(AppUpdateCache.checkedUpToDate && AppUpdateCache.latest == null) }
    var appFailed by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppUpdate?>(AppUpdateCache.latest) }
    var apkFile by remember { mutableStateOf<File?>(null) }
    var apkProgress by remember { mutableStateOf(0f) }
    var apkDownloading by remember { mutableStateOf(false) }
    var appMessage by remember { mutableStateOf<String?>(null) }
    var remoteReleases by remember { mutableStateOf<List<Pair<String, List<String>>>>(emptyList()) }

    // Offline DB state
    var metas by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) })
    }
    var onDiskMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.hasDatabase(ctx, it) })
    }
    var plainMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.plainAtRest(ctx, it) })
    }
    var newerDb by remember { mutableStateOf<Map<DeviceDb.Part, DeviceDb.Meta>>(emptyMap()) }
    var chosenMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { PackPrefs.isChosen(ctx, it) })
    }
    var checkingDb by remember { mutableStateOf(false) }
    var dbFailed by remember { mutableStateOf(false) }
    var leafletUnavailable by remember { mutableStateOf(false) }
    var dbMessage by remember { mutableStateOf<String?>(null) }
    var liveCounts by remember { mutableStateOf(Triple(0L, 0L, 0L)) }

    // The page is one view now; the release notes open over it from the app block (his approved
    // mock, 30 Dec 2026), so there is no tab switcher to explain.
    var showNotes by remember { mutableStateOf(false) }

    // Notification tap focus (consumed once on entry)
    val focus = remember { com.younes.pharmadex.UpdateFocus.take() }
    val focusPart = focus.first
    val focusVersion = focus.second

    val activeDbPartsCount = DbRun.parts.values.count { it.stage == PartStage.Active }
    val anyDbDownloading = activeDbPartsCount > 0 || DbRun.stage == DbStage.Downloading

    fun reloadDbState() {
        scope.launch {
            val (nextMetas, nextDisk, nextPlain) = withContext(Dispatchers.IO) {
                val m = DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) }
                val d = DeviceDb.Part.values().associateWith { DeviceDb.hasDatabase(ctx, it) }
                val p = DeviceDb.Part.values().associateWith { DeviceDb.plainAtRest(ctx, it) }
                Triple(m, d, p)
            }
            metas = nextMetas
            onDiskMap = nextDisk
            plainMap = nextPlain
        }
    }

    // The counters are read from the packs themselves, not from a job's memory of them: PackStates
    // opens each pack, lists its tables and counts the rows. A count that could not be read is -1 and
    // the strip shows a dash, never a zero that looks like an empty catalogue. If every one of them
    // comes back unreadable the read is retried once, because the first pass can land while a pack is
    // still opening - that is exactly how these three sat at 0 for a whole session (his 1.0.80 trace,
    // 23 Dec 2026: db.open ok=false at launch, ok=true 38 ms later, nothing recomputed).
    // DbRun.running and DbRun.stage are keys as well: a job that ends without installing anything -
    // an encryption-only pass, a stop, a failure - used to leave every card on the stage it last
    // remembered, with nothing to recompute it.
    LaunchedEffect(metas, DbRun.staticGeneration, DbRun.anyGeneration, DbRun.running, DbRun.stage) {
        liveCounts = withContext(Dispatchers.IO) {
            // Bounded backoff rather than one retry: the first reads can land while a pack is still
            // opening, and giving up after one is how three zeroes survived a whole session.
            var counts = readPackCounts(ctx)
            for (wait in longArrayOf(700L, 1_500L, 3_000L)) {
                if (counts.first >= 0L || counts.second >= 0L || counts.third >= 0L) break
                kotlinx.coroutines.delay(wait)
                counts = readPackCounts(ctx)
            }
            counts
        }
    }

    LaunchedEffect(DbRun.stage, DbRun.staticGeneration, DbRun.anyGeneration) {
        if (DbRun.staticGeneration > 0 || DbRun.anyGeneration > 0) {
            reloadDbState()
        }
        when (DbRun.stage) {
            DbStage.Ready -> {
                reloadDbState()
                newerDb = newerDb.filterKeys { p -> DbRun.progressOf(p)?.stage != PartStage.Done }
                dbMessage = if (arabic) "تم التحميل والتوثيق والتشفير بنجاح." else "Downloaded, verified and encrypted."
            }
            DbStage.Stopped -> {
                reloadDbState()
                dbMessage = if (arabic) "تم إيقاف التحميل. الملفات المكتملة محفوظة ويمكنك الاستئناف."
                else "Download paused. Completed files were kept and you can resume anytime."
            }
            DbStage.NoSpace -> {
                reloadDbState()
                dbMessage = if (arabic) "المساحة غير كافية على الهاتف." else "Not enough free space on the device."
            }
            DbStage.BadFile -> {
                reloadDbState()
                dbMessage = if (arabic) "فشل التحقق من سلامة الملف. النسخة الحالية لم تتغير."
                else "File integrity check failed. The current copy is unchanged."
            }
            DbStage.Failed -> {
                reloadDbState()
                dbMessage = if (arabic) "فشل التحميل. تحقق من الإنترنت وحاول مرة أخرى."
                else "Download failed. Check your connection and try again."
            }
            DbStage.Untrusted -> {
                reloadDbState()
                dbMessage = if (arabic) "تعذر توثيق مصدر الملف. النسخة الحالية لم تتغير."
                else "File signature could not be verified. The current copy is unchanged."
            }
            DbStage.UpdateRequired -> {
                reloadDbState()
                dbMessage = if (arabic) "نسخة البيانات المنشورة محتاجة إصدار أحدث من التطبيق. حدّث التطبيق الأول، والنسخة الحالية شغالة."
                else "The published data needs a newer version of the app. Update the app first; the current copy keeps working."
            }
            else -> Unit
        }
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

    fun downloadDb(parts: List<DeviceDb.Part>) {
        val eligible = parts.filter { !DbRun.isRunning(it) }
        if (eligible.isEmpty()) return
        dbMessage = null
        DbRun.start(ctx, eligible)
    }

    fun checkApp() {
        if (checkingApp || apkDownloading) return
        checkingApp = true; appUpToDate = false; appFailed = false; appMessage = null
        scope.launch {
            // A check that never answers leaves the screen spinning for ever, which is what he saw
            // (22 Dec 2026). Every branch now ends the spinner, and a check that runs out of time says
            // so instead of pretending to still be working.
            val r = withTimeoutOrNull(20_000) { withContext(Dispatchers.IO) { AppUpdater.check(ctx) } }
            when (r) {
                is AppUpdater.Check.Available -> {
                    update = r.update
                    AppUpdateCache.latest = r.update
                    AppUpdateCache.checkedUpToDate = false
                    checkingApp = false
                }
                AppUpdater.Check.UpToDate -> {
                    update = null
                    AppUpdateCache.latest = null
                    AppUpdateCache.checkedUpToDate = true
                    appUpToDate = true
                    checkingApp = false
                }
                else -> {
                    appFailed = true
                    checkingApp = false
                    com.younes.pharmadex.data.PdTrace.note("updates", "app check failed or timed out")
                }
            }
        }
    }

    fun checkDb(thenDownload: Boolean = false) {
        if (checkingDb) return
        checkingDb = true; dbFailed = false; dbMessage = null
        scope.launch {
            val found = withTimeoutOrNull(25_000) {
                withContext(Dispatchers.IO) {
                    val out = LinkedHashMap<DeviceDb.Part, DeviceDb.Meta>()
                    var coreFailed = false
                    var optLeafletFailed = false
                    for (p in UPDATES_LIVE_PARTS) {
                        when (val r = DeviceDb.check(ctx, p)) {
                            is DeviceDb.Check.Newer -> out[p] = r.meta
                            DeviceDb.Check.UpToDate -> Unit
                            DeviceDb.Check.Failed -> if (p.optional) optLeafletFailed = true else coreFailed = true
                        }
                    }
                    Triple(out, coreFailed, optLeafletFailed)
                }
            }
            if (found == null) {
                // The manifests did not all answer in time: say so, and let the rows show what is on
                // the phone rather than leaving the header spinning.
                checkingDb = false
                dbFailed = true
                com.younes.pharmadex.data.PdTrace.note("updates", "db check timed out")
                return@launch
            }
            newerDb = found.first
            dbFailed = found.second
            leafletUnavailable = found.third
            checkingDb = false
            if (found.first.isEmpty() && !found.second && found.third) {
                dbMessage = if (arabic) "الملفات الأساسية محدّثة (حزمة النشرات غير منشورة حاليًا)."
                else "Core files are up to date (optional leaflet pack is not published yet)."
            }
            if (thenDownload) {
                val need = UPDATES_LIVE_PARTS.filter {
                    chosenMap[it] != false && (found.first.containsKey(it) || (!it.optional && !DeviceDb.hasDatabase(ctx, it)))
                }
                if (need.isNotEmpty()) downloadDb(need)
            }
        }
    }

    fun checkAll() {
        checkApp()
        checkDb(thenDownload = false)
    }

    fun downloadApk(u: AppUpdate) {
        if (apkDownloading) return
        apkDownloading = true; apkProgress = 0f; appMessage = null
        scope.launch {
            try {
                when (val r = withContext(Dispatchers.IO) {
                    AppUpdater.download(ctx, u) { d, t ->
                        if (t > 0) {
                            val p = (d.toFloat() / t).coerceIn(0f, 1f)
                            android.os.Handler(android.os.Looper.getMainLooper()).post { apkProgress = p }
                        }
                    }
                }) {
                    is AppUpdater.Download.Ready -> {
                        apkFile = r.file
                        appMessage = if (arabic) "تم التحميل والتحقق (SHA-256). اضغط تثبيت."
                        else "Downloaded and verified (SHA-256). Tap install."
                    }
                    AppUpdater.Download.HashMismatch -> appMessage = if (arabic) "فشل التحقق من الملف. لم يتم التثبيت." else "File check failed. Nothing was installed."
                    AppUpdater.Download.WrongSignature -> appMessage = if (arabic) "توقيع الملف لا يطابق التطبيق. لم يتم التثبيت." else "Signature does not match. Nothing was installed."
                    AppUpdater.Download.UnreadableArchive -> appMessage = if (arabic) "الملف نُزِّل لكن التطبيق غير قادر على قراءته. أعد التنزيل." else "The file downloaded but could not be read. Try again."
                    AppUpdater.Download.Failed -> appMessage = if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
                }
            } finally {
                apkDownloading = false
            }
        }
    }

    // The badge is a claim about the phone, so it may not be drawn from an empty check: opening the
    // page used to show "All up to date" until something else ran a check, directly above rows that
    // said otherwise (his screenshot, 23 Dec 2026).
    LaunchedEffect(Unit) {
        if (!dbSetupMode && !checkingDb && !anyDbDownloading) checkAll()
    }

    LaunchedEffect(com.younes.pharmadex.UpdateIntent.pending.value) {
        if (com.younes.pharmadex.UpdateIntent.pending.value) {
            com.younes.pharmadex.UpdateIntent.pending.value = false
            checkAll()
        }
    }

    LaunchedEffect(focusPart) {
        if (focusPart != null && !dbSetupMode && !anyDbDownloading && !checkingDb) {
            checkDb(thenDownload = false)
        }
    }

    // First-run setup mode stays clean and dedicated
    if (dbSetupMode) {
        DdScreenFrame(
            tokens = tokens,
            header = {
                DdCurvedHeader(
                    tokens = tokens,
                    ar = arabic,
                    title = if (arabic) "تحديث قاعدة البيانات" else "Database update",
                    subtitle = if (arabic) "حمّل قاعدة البيانات لتشغيل البحث والأدوات بدون إنترنت"
                    else "Download the database to use search and tools offline",
                    onBack = onContinueToHome ?: onBack,
                )
            },
            bottomBar = null,
        ) {
            FirstRunSetupScreen(
                arabic = arabic,
                tokens = tokens,
                onLater = { onContinueToHome?.invoke() },
                onReady = { onContinueToHome?.invoke() },
            )
        }
        return
    }

    // Derived cockpit & storage metrics
    val installedDbVersion = metas[DeviceDb.Part.Medicines]?.version
        ?: DeviceDb.storedVersion(ctx, DeviceDb.Part.Medicines)
    val dbVersionLabel = if (installedDbVersion > 0L) "v$installedDbVersion" else "—"

    // The same rule the cards draw by: a pack is waiting when the version file offers something newer
    // or when it is required and not on the phone. This deliberately does not ask whether a download
    // is running - a pack mid-download is still a pack that needs updating, and the header said "All
    // up to date" directly above a card that said "Update ready" (his screenshot, 23 Dec 2026).
    val packsNeedingUpdate = packsToOffer(
        live = UPDATES_LIVE_PARTS,
        newer = newerDb,
        installed = { p -> metas[p]?.version ?: DeviceDb.storedVersion(ctx, p) },
        onDisk = onDiskMap,
        chosen = chosenMap,
    )
    val pendingDbParts = packsNeedingUpdate.filter { !DbRun.isRunning(it) }
    val hasUpdates = update != null || packsNeedingUpdate.isNotEmpty()
    val anyChecking = checkingApp || checkingDb
    val anyDownloading = apkDownloading || anyDbDownloading
    val anyFailed = appFailed || dbFailed

    val pendingBytes = packsNeedingUpdate.sumOf { p ->
        newerDb[p]?.bytes ?: metas[p]?.bytes ?: 0L
    }

    // Compute real on-disk/meta storage breakdown across the 6 packs
    fun partBytes(p: DeviceDb.Part): Long {
        if (onDiskMap[p] != true) return 0L
        val m = metas[p]
        val f = File(ctx.filesDir, p.dbName)
        return when {
            m != null && m.bytes > 0L -> m.bytes
            f.exists() -> f.length()
            else -> 0L
        }
    }

    val leafletsBytes = partBytes(DeviceDb.Part.Leaflets)
    val medicinesBytes = partBytes(DeviceDb.Part.Medicines)
    val interactionsBytes = partBytes(DeviceDb.Part.Interactions)
    val otherBytes = partBytes(DeviceDb.Part.Doses)
    // Every live pack counts, not just the four the old card drew: the bar under the pack list
    // divides each pack's bytes by this total, so a pack left out here would push the bar past
    // its own end.
    val totalStorageBytes = UPDATES_LIVE_PARTS.sumOf { partBytes(it) }

    DdScreenFrame(
        tokens = tokens,
        header = {
            UpdatesSimpleHeader(
                tokens = tokens,
                arabic = arabic,
                title = if (showNotes) (if (arabic) "ملاحظات الإصدار" else "Release notes")
                else (if (arabic) "التحديثات" else "Updates"),
                busy = checkingApp || checkingDb,
                onBack = { if (showNotes) showNotes = false else onBack() },
                onRefresh = { checkAll() },
            )
        },
        bottomBar = null,
        spacing = 12.dp,
    ) {
        if (!showNotes) {
            // Focus banner when opened from a pack-update notification
            if (focusPart != null) {
                val targetPart = UPDATES_LIVE_PARTS.firstOrNull { it.key.equals(focusPart, ignoreCase = true) }
                if (targetPart != null) {
                    DdCard(tokens = tokens, radius = 18.dp) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(packAccent(targetPart, tokens).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PdIcon(packIcon(targetPart), null, packAccent(targetPart, tokens), size = 18.dp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (arabic) "تحديث جاهز لحزمة ${targetPart.labelAr}"
                                    else "Update ready for ${targetPart.labelEn}",
                                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                                )
                                if (focusVersion != null) {
                                    Text(
                                        "v$focusVersion",
                                        style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(tokens.brand)
                                    .clickable { downloadDb(listOf(targetPart)) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    if (arabic) "تحديث" else "Update",
                                    style = ddSt(11f, FontWeight.Bold, Color.White),
                                )
                            }
                        }
                    }
                }
            }

            // Two blocks, two actions (his approved mock, 30 Dec 2026): the app updates on its
            // own button and the packs update on theirs, and neither can start the other.
            UpdatesAppBlock(
                tokens = tokens,
                arabic = arabic,
                current = current,
                update = update,
                apkFile = apkFile,
                apkDownloading = apkDownloading,
                apkProgress = apkProgress,
                checking = checkingApp,
                failed = appFailed,
                message = appMessage,
                notesAvailable = update != null || remoteReleases.isNotEmpty(),
                onUpdate = { update?.let { downloadApk(it) } },
                onInstall = {
                    val ready = apkFile
                    if (ready != null) {
                        if (!AppUpdater.canInstall(ctx)) AppUpdater.openInstallPermission(ctx)
                        else if (!AppUpdater.install(ctx, ready)) AppUpdater.openInstallPermission(ctx)
                    }
                },
                onOpenNotes = { showNotes = true },
            )

            UpdatesPacksBlock(
                tokens = tokens,
                arabic = arabic,
                parts = UPDATES_LIVE_PARTS,
                metas = metas,
                newer = newerDb,
                onDisk = onDiskMap,
                requiredOf = { PackPrefs.required(it) },
                progressOf = { DbRun.progressOf(it) },
                runningOf = { DbRun.isRunning(it) },
                bytesOf = { partBytes(it) },
                counts = liveCounts,
                pendingCount = pendingDbParts.size,
                totalBytes = totalStorageBytes,
                anyDownloading = anyDbDownloading,
                onUpdateAll = { downloadDb(pendingDbParts) },
                onStopAll = { DbRun.stop() },
                onUpdatePart = { downloadDb(listOf(it)) },
                onStopPart = { DbRun.stop(it) },
                // The manual repair: forget this one pack - its own files and the blocks cut from it -
                // and take it again whole. The same list the launch self-heal uses, so a phone that
                // reached a bad state can be put right from here without waiting for a launch
                // (main, 31 Dec 2026).
                onRedownloadPart = { part ->
                    DeviceDb.forgetPack(ctx, part)
                    downloadDb(listOf(part))
                },
                // The record the launch self-heal leaves when it had to forget a pack. The row shows it
                // while the pack is being fetched again, so a repair that happened is visible and not a
                // silent 200 MB (design review, 31 Dec 2026).
                healedOf = { part ->
                    java.io.File(ctx.filesDir, part.dbName + ".healed")
                        .takeIf { it.isFile }?.readText()?.trim()
                },
            )

            // Security & Auto-update verification pill
            val anyPlain = UPDATES_LIVE_PARTS.any { onDiskMap[it] == true && !plainMap[it].isNullOrBlank() }
            val lastAuto = CatalogueAutoUpdate.lastUpdate(ctx)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (anyPlain) tokens.accentLookalike.copy(alpha = 0.10f) else tokens.emeraldSurface)
                    .border(
                        1.dp,
                        if (anyPlain) tokens.accentLookalike.copy(alpha = 0.28f) else tokens.emeraldBorder,
                        RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PdIcon(
                    PdIcons.Padlock,
                    null,
                    if (anyPlain) tokens.accentLookalike else tokens.emerald,
                    size = 15.dp,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        if (anyPlain) {
                            if (arabic) "بعض القواعد غير مشفّرة بالكامل حالياً — سيتم تأمينها تلقائياً."
                            else "Some databases are pending SQLCipher encryption."
                        } else {
                            if (arabic) "جميع الحزم موثّقة (SHA-256) ومشفّرة بـ SQLCipher"
                            else "All packs verified (SHA-256) & SQLCipher encrypted"
                        },
                        style = ddSt(11f, FontWeight.Bold, if (anyPlain) tokens.accentLookalike else tokens.emerald),
                    )
                    if (lastAuto != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            (if (arabic) "آخر تحديث تلقائي: " else "Last auto-update: ") +
                                (if (arabic) lastAuto.part.labelAr else lastAuto.part.labelEn) +
                                " · v" + lastAuto.version + " · " +
                                DateText.format(lastAuto.atMillis, "d MMM yyyy", arabic),
                            style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                }
            }
        } else {
            // Tab 1: Editorial Release Notes
            update?.let { u ->
                val notes = if (arabic) (u.notesAr ?: u.notesEn) else (u.notesEn ?: u.notesAr)
                val lines = splitNotes(notes)
                DdCard(tokens = tokens, radius = 20.dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            (if (arabic) "إصدار متاح " else "Available ") + "v${u.versionName}",
                            style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                        )
                        DdPill(
                            text = if (arabic) "جديد" else "New",
                            background = tokens.accentLookalike.copy(alpha = 0.14f),
                            foreground = tokens.accentLookalike,
                            border = tokens.accentLookalike.copy(alpha = 0.30f),
                        )
                    }
                    if (lines.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        lines.forEach { line ->
                            DdBulletLine(line, tokens, dot = tokens.accentLookalike)
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            val handWritten = remoteReleases.isEmpty()
            val shown = if (!handWritten) remoteReleases
            else RELEASES.map { it.version to (if (arabic) it.ar else it.en) }

            if (handWritten) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.recessed)
                        .border(1.dp, tokens.recessedBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PdIcon(PdIcons.Info, null, tokens.textSecondary, size = 14.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            (if (arabic) "إصدار هذا التطبيق: " else "This build: ") + BuildConfig.VERSION_NAME,
                            style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                        )
                        Text(
                            if (arabic) "الملاحظات التالية محفوظة في التطبيق من إصدارات سابقة، وليست وصفًا لهذا الإصدار."
                            else "The notes below are kept in the app from earlier releases and do not describe this build.",
                            style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                }
            }

            shown.forEachIndexed { index, rel ->
                val isCurrent = !handWritten &&
                    (rel.first == current || (index == 0 && shown.none { it.first == current }))
                DdCard(tokens = tokens, radius = 20.dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            (if (arabic) "إصدار " else "Version ") + rel.first,
                            style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                        )
                        if (!handWritten) {
                            Spacer(Modifier.width(8.dp))
                            DdPill(
                                text = if (isCurrent) (if (arabic) "الحالي" else "Current")
                                else (if (arabic) "السابق" else "Previous"),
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
}

/**
 * Unified Curved Obsidian Header with integrated System Health Cockpit:
 * - Row 1: Back button, original PNG pharmadex wordmark centered, Refresh button.
 * - Row 2: Page title + live status pill.
 * - Row 3: Translucent cockpit card with App version + DB build + unified Check/Update CTA.
 */
@Composable
private fun UpdatesCockpitHeader(
    tokens: DdTokens,
    arabic: Boolean,
    appVersion: String,
    dbVersionLabel: String,
    update: AppUpdate?,
    apkFile: File?,
    apkDownloading: Boolean,
    apkProgress: Float,
    anyDbDownloading: Boolean,
    activeDbPartsCount: Int,
    anyChecking: Boolean,
    hasUpdates: Boolean,
    pendingPacks: Int,
    anyFailed: Boolean,
    pendingBytes: Long,
    statusMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPrimaryAction: () -> Unit,
) {
    HeaderStatusBarColor(tokens.header, tokens.headerTop)
    val anyDownloading = apkDownloading || anyDbDownloading

    val statusDotColor = when {
        anyDownloading -> Color(0xFF38BDF8)
        anyChecking -> Color(0xFF94A3B8)
        hasUpdates -> Color(0xFFF59E0B)
        anyFailed -> Color(0xFFFB7185)
        else -> Color(0xFF34D399)
    }
    val statusPillText = when {
        apkDownloading -> if (arabic) "جارٍ تحميل التطبيق…" else "Downloading app…"
        anyDbDownloading -> if (arabic) isolateNumbers("تحديث $activeDbPartsCount حزم…") else "Updating $activeDbPartsCount packs…"
        anyChecking -> if (arabic) "جارٍ الفحص…" else "Checking…"
        apkFile != null -> if (arabic) "جاهز للتثبيت" else "Ready to install"
        hasUpdates -> (if (arabic) "تحديث متاح" else "Update available") +
            if (pendingPacks > 0) " ($pendingPacks)" else ""
        anyFailed -> if (arabic) "تعذر التحقق" else "Check failed"
        else -> if (arabic) "كل شيء محدّث" else "All up to date"
    }

    Box(Modifier.fillMaxWidth().clip(DdHeaderShape).background(tokens.header)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Row 1: Unified brand row with original PNG pharmadex wordmark centered
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(
                        if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft,
                        if (arabic) "رجوع" else "Back",
                        tokens.headerInk,
                        size = 20.dp,
                    )
                }
                PdWordmark(
                    sizeSp = 24f,
                    onDark = true,
                    arabic = arabic,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !anyChecking && !anyDownloading, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (anyChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = tokens.headerInk,
                        )
                    } else {
                        PdIcon(
                            PdIcons.Refresh,
                            if (arabic) "فحص التحديثات" else "Check updates",
                            tokens.headerInk,
                            size = 18.dp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Row 2: Page title + live status pill
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (arabic) "التحديثات" else "Updates",
                    style = ddSt(18f, FontWeight.ExtraBold, tokens.headerInk),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(statusDotColor.copy(alpha = 0.16f))
                        .border(1.dp, statusDotColor.copy(alpha = 0.36f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        statusPillText,
                        style = ddSt(10.5f, FontWeight.Bold, statusDotColor),
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Row 3: Embedded System Health Cockpit Card
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // App Version & DB Build side-by-side
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // App Version Tile
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            if (arabic) "إصدار التطبيق" else "App version",
                            style = ddSt(10.5f, FontWeight.SemiBold, Color.White.copy(alpha = 0.65f)),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (arabic) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (update != null) "$appVersion → ${update.versionName}" else appVersion,
                                    style = ddSt(15f, FontWeight.ExtraBold, if (update != null) Color(0xFFFBBF24) else Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // DB Build Tile
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            if (arabic) "قاعدة البيانات" else "Database",
                            style = ddSt(10.5f, FontWeight.SemiBold, Color.White.copy(alpha = 0.65f)),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (arabic) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dbVersionLabel,
                                    style = ddSt(15f, FontWeight.ExtraBold, Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Live Download Progress Bar (when APK or DB is downloading)
                if (apkDownloading && apkProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { apkProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = Color(0xFF38BDF8),
                        trackColor = Color.White.copy(alpha = 0.14f),
                    )
                } else if (anyDbDownloading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = Color(0xFF38BDF8),
                        trackColor = Color.White.copy(alpha = 0.14f),
                    )
                }

                // Unified Cockpit Action Button
                val ctaBg = when {
                    apkFile != null -> Color(0xFF10B981)
                    anyDownloading -> Color(0xFFEF4444).copy(alpha = 0.85f)
                    hasUpdates -> Color(0xFF0284C7)
                    else -> Color.White.copy(alpha = 0.12f)
                }
                val ctaBorder = when {
                    apkFile != null || hasUpdates || anyDownloading -> Color.Transparent
                    else -> Color.White.copy(alpha = 0.14f)
                }
                val ctaLabel = when {
                    apkFile != null -> if (arabic) "تثبيت التحديث الآن" else "Install update now"
                    anyDownloading -> if (arabic) "إيقاف التحميل" else "Stop download"
                    anyChecking -> if (arabic) "جارٍ فحص التطبيق والقواعد…" else "Checking app & databases…"
                    hasUpdates -> {
                        val sizeSuffix = if (pendingBytes > 0L) " (${formatMbShort(pendingBytes)})" else ""
                        if (arabic) "تحديث الكل الآن$sizeSuffix" else "Update all now$sizeSuffix"
                    }
                    else -> if (arabic) "فحص التطبيق والقواعد الآن" else "Check app & databases now"
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ctaBg)
                        .border(1.dp, ctaBorder, RoundedCornerShape(14.dp))
                        .clickable(enabled = !anyChecking, onClick = onPrimaryAction)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (anyChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        PdIcon(
                            when {
                                apkFile != null -> PdIcons.Check
                                anyDownloading -> PdIcons.Stop
                                hasUpdates -> PdIcons.Download
                                else -> PdIcons.Refresh
                            },
                            null,
                            Color.White,
                            size = 16.dp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        ctaLabel,
                        style = ddSt(12.5f, FontWeight.Bold, Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        statusMessage,
                        style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.80f)),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        tokens.headerHairline?.let { hair ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(hair))
        }
    }
}

@Composable
private fun UpdatesTabSwitcher(
    tokens: DdTokens,
    arabic: Boolean,
    selectedTab: Int,
    packCount: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val tabs = listOf(
            if (arabic) "الحزم والبيانات ($packCount)" else "Packs & data ($packCount)",
            if (arabic) "سجل الإصدارات" else "Release notes",
        )
        tabs.forEachIndexed { idx, label ->
            val active = selectedTab == idx
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (active) Modifier
                            .background(tokens.card)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .clickable { onSelect(idx) }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = ddSt(
                        12f,
                        if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        if (active) tokens.textPrimary else tokens.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpdatesStorageCard(
    tokens: DdTokens,
    arabic: Boolean,
    totalBytes: Long,
    leafletsBytes: Long,
    medicinesBytes: Long,
    interactionsBytes: Long,
    otherBytes: Long,
) {
    val cLeaflets = Color(0xFF0284C7)
    val cMedicines = Color(0xFF059669)
    val cInteractions = Color(0xFFD97706)
    val cOther = Color(0xFF8B5CF6)

    DdCard(tokens = tokens, radius = 20.dp) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                if (arabic) "المساحة المستخدمة بدون إنترنت" else "Offline storage used",
                style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    formatMbShort(totalBytes),
                    style = ddSt(13f, FontWeight.ExtraBold, cLeaflets),
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Multi-segment iOS-style storage bar
        Row(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(tokens.recessed),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (totalBytes > 0L) {
                val segments = listOf(
                    leafletsBytes to cLeaflets,
                    medicinesBytes to cMedicines,
                    interactionsBytes to cInteractions,
                    otherBytes to cOther,
                ).filter { it.first > 0L }
                segments.forEach { (b, color) ->
                    val w = (b.toFloat() / totalBytes.toFloat()).coerceAtLeast(0.04f)
                    Box(
                        Modifier
                            .weight(w)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Compact 4-item legend
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StorageLegendDot(
                color = cLeaflets,
                label = if (arabic) "نشرات" else "Leaflets",
                mb = formatMbShort(leafletsBytes),
                tokens = tokens,
            )
            StorageLegendDot(
                color = cMedicines,
                label = if (arabic) "أدوية" else "Drugs",
                mb = formatMbShort(medicinesBytes),
                tokens = tokens,
            )
            StorageLegendDot(
                color = cInteractions,
                label = if (arabic) "تداخلات" else "Inter.",
                mb = formatMbShort(interactionsBytes),
                tokens = tokens,
            )
            StorageLegendDot(
                color = cOther,
                label = if (arabic) "جرعات" else "Doses",
                mb = formatMbShort(otherBytes),
                tokens = tokens,
            )
        }
    }
}

@Composable
private fun StorageLegendDot(
    color: Color,
    label: String,
    mb: String,
    tokens: DdTokens,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            "$label ${mb.removeSuffix(" MB")}",
            style = ddSt(9.5f, FontWeight.SemiBold, tokens.textSecondary),
            maxLines = 1,
        )
    }
}

@Composable
private fun UpdatesMetricsStrip(
    tokens: DdTokens,
    arabic: Boolean,
    products: Long,
    interactions: Long,
    doseRules: Long,
) {
    val metrics = listOf(
        countText(products) to (if (arabic) "دواء" else "Drugs"),
        countText(interactions) to (if (arabic) "تفاعل" else "Interactions"),
        countText(doseRules) to (if (arabic) "قاعدة جرعة" else "Dose rules"),
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        metrics.forEach { (value, label) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.card)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        value,
                        style = ddSt(14.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    label,
                    style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpdatesPackBentoCard(
    modifier: Modifier,
    part: DeviceDb.Part,
    tokens: DdTokens,
    arabic: Boolean,
    meta: DeviceDb.Meta?,
    newerMeta: DeviceDb.Meta?,
    onDisk: Boolean,
    chosen: Boolean,
    required: Boolean,
    progress: PartProgress?,
    leafletUnavailable: Boolean,
    bytesOnDisk: Long,
    onToggleChosen: (() -> Unit)?,
    onDownload: () -> Unit,
    onStop: () -> Unit,
) {
    val accent = packAccent(part, tokens)
    // A stage is only true while its job exists. This read the remembered stage alone, so a pack
    // that had finished installing and encrypting kept the card on "Encrypting..." - the same stale
    // line he photographed at 09:33 after the trace had it installed and opening in 48 ms (his 1.0.85
    // report, 23 Dec 2026). DbPartTile got this rule already; the settings card gets it here.
    val active = progress?.stage == PartStage.Active && DbRun.isRunning(part)
    val failed = progress?.stage == PartStage.Failed
    val stopped = progress?.stage == PartStage.Stopped
    val hasNewer = newerMeta != null && chosen
    val needsDownload = !onDisk && chosen && !leafletUnavailable

    val displayBytes = newerMeta?.bytes ?: meta?.bytes ?: bytesOnDisk
    val dateShort = formatShortDate(newerMeta?.built ?: meta?.built)
    val metaLine = buildString {
        if (displayBytes > 0L) append(formatMbShort(displayBytes))
        if (dateShort.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(dateShort)
        }
        if (isEmpty()) append(if (arabic) "غير منزّلة" else "Not installed")
    }

    val cardBorderColor = when {
        active -> Color(0xFF0284C7).copy(alpha = 0.55f)
        hasNewer -> Color(0xFFD97706).copy(alpha = 0.45f)
        else -> tokens.cardBorder
    }

    Column(
        modifier
            .testTag("db-part-${part.name.lowercase()}")
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.card)
            .border(1.dp, cardBorderColor, RoundedCornerShape(20.dp))
            .padding(12.dp),
    ) {
        // Top Row: Icon Badge + (100% check / Switch / Stop)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (chosen) 0.14f else 0.07f))
                    .border(1.dp, accent.copy(alpha = if (chosen) 0.24f else 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    packIcon(part),
                    null,
                    if (chosen) accent else tokens.textSecondary,
                    size = 18.dp,
                )
            }

            when {
                active -> {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.30f), CircleShape)
                            .clickable(onClick = onStop)
                            .testTag("db-stop-${part.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(PdIcons.Stop, if (arabic) "إيقاف" else "Stop", Color(0xFFEF4444), size = 13.dp)
                    }
                }
                onToggleChosen != null -> {
                    Switch(
                        checked = chosen,
                        onCheckedChange = { onToggleChosen() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF0284C7),
                            uncheckedTrackColor = tokens.recessedBorder,
                        ),
                        modifier = Modifier
                            .scale(0.76f)
                            .height(28.dp)
                            .testTag("db-toggle-${part.name.lowercase()}"),
                    )
                }
                onDisk -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            PdIcon(PdIcons.Check, null, tokens.emerald, size = 13.dp)
                            Text(
                                "100%",
                                style = ddSt(11.5f, FontWeight.ExtraBold, tokens.emerald),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Pack Title
        Text(
            if (arabic) part.labelAr else part.labelEn,
            style = ddSt(13f, FontWeight.ExtraBold, if (chosen) tokens.textPrimary else tokens.textSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(2.dp))

        // Size · Date (LTR-isolated)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = if (arabic) Arrangement.End else Arrangement.Start,
            ) {
                Text(
                    metaLine,
                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Active download progress bar
        if (active && progress != null) {
            Spacer(Modifier.height(6.dp))
            val frac = if (progress.total > 0L) (progress.done.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f) else 0f
            if (frac > 0f) {
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = Color(0xFF0284C7),
                    trackColor = tokens.recessed,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = Color(0xFF0284C7),
                    trackColor = tokens.recessed,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        DdDivider(tokens)
        Spacer(Modifier.height(7.dp))

        // Footer Status / 1-tap Action
        when {
            active -> {
                val pct = if (progress != null && progress.total > 0L) {
                    ((progress.done * 100L) / progress.total).coerceIn(0L, 100L)
                } else 0L
                val phaseLabel = when (progress?.phase) {
                    "unpack" -> if (arabic) "تحقق SHA-256…" else "Verifying…"
                    "secure" -> if (arabic) "تشفير…" else "Encrypting…"
                    else -> if (arabic) "جارٍ التحميل $pct%" else "Downloading $pct%"
                }
                Text(
                    phaseLabel,
                    style = ddSt(10.5f, FontWeight.Bold, Color(0xFF0284C7)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            stopped -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDownload),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PdIcon(PdIcons.Download, null, Color(0xFF0284C7), size = 12.dp)
                    Text(
                        if (arabic) "استئناف التحميل" else "Resume download",
                        style = ddSt(10.5f, FontWeight.Bold, Color(0xFF0284C7)),
                        maxLines = 1,
                    )
                }
            }
            failed -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDownload),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PdIcon(PdIcons.Refresh, null, tokens.brand, size = 12.dp)
                    Text(
                        if (arabic) "إعادة المحاولة" else "Retry",
                        style = ddSt(10.5f, FontWeight.Bold, tokens.brand),
                        maxLines = 1,
                    )
                }
            }
            !chosen -> {
                Text(
                    if (arabic) "مقفولة باختيارك" else "Turned off",
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    maxLines = 1,
                )
            }
            hasNewer -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFD97706).copy(alpha = 0.14f))
                        .clickable(onClick = onDownload)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    PdIcon(PdIcons.Download, null, Color(0xFFD97706), size = 12.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (arabic) "تحديث متاح" else "Update",
                        style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFFD97706)),
                        maxLines = 1,
                    )
                }
            }
            needsDownload -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0284C7).copy(alpha = 0.12f))
                        .clickable(onClick = onDownload)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    PdIcon(PdIcons.Download, null, Color(0xFF0284C7), size = 12.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (arabic) "تحميل الآن" else "Download",
                        style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFF0284C7)),
                        maxLines = 1,
                    )
                }
            }
            required && onDisk -> {
                Text(
                    if (arabic) "حزمة أساسية" else "Core pack",
                    style = ddSt(10.5f, FontWeight.Bold, tokens.emerald),
                    maxLines = 1,
                )
            }
            onDisk -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        if (arabic) "جاهزة أوفلاين" else "Ready offline",
                        style = ddSt(10.5f, FontWeight.Bold, tokens.emerald),
                        maxLines = 1,
                    )
                    PdIcon(PdIcons.Check, null, tokens.emerald, size = 12.dp)
                }
            }
            else -> {
                Text(
                    if (arabic) "غير منشورة حاليًا" else "Not published yet",
                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The approved page (his mock, 30 Dec 2026): one header, two blocks, two independent actions.
// ---------------------------------------------------------------------------------------------

/** A small state pill: the words, and the tint that belongs to the state. */
@Composable
private fun UpdatesStatePill(text: String, ink: Color, surface: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(surface)
            .border(1.dp, ink.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(text, style = ddSt(10f, FontWeight.ExtraBold, ink), maxLines = 1)
    }
}

/**
 * The header, and nothing else: the title, one back control and one refresh. The cockpit card that
 * held the versions and a single "update everything" button is gone, because that button was the
 * fault he reported: one tap started the app download and every pack at once.
 */
@Composable
private fun UpdatesSimpleHeader(
    tokens: DdTokens,
    arabic: Boolean,
    title: String,
    busy: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(tokens.header)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onBack)
                    .testTag("updates-back"),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft,
                    if (arabic) "رجوع" else "Back",
                    Color.White,
                    size = 17.dp,
                )
            }
            Text(
                title,
                style = ddSt(19f, FontWeight.Black, Color.White),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(enabled = !busy, onClick = onRefresh)
                    .testTag("updates-refresh"),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    PdIcon(PdIcons.Refresh, if (arabic) "فحص التحديثات" else "Check for updates", Color.White, size = 16.dp)
                }
            }
        }
    }
}

/**
 * The app block: its own icon, its own version and state, and its own button. It never downloads a
 * pack. The button is the only thing on the block that acts, and it says what it will do before it
 * is pressed: update, install what was verified, or nothing at all when the app is current.
 */
@Composable
private fun UpdatesAppBlock(
    tokens: DdTokens,
    arabic: Boolean,
    current: String,
    update: AppUpdate?,
    apkFile: File?,
    apkDownloading: Boolean,
    apkProgress: Float,
    checking: Boolean,
    failed: Boolean,
    message: String?,
    notesAvailable: Boolean,
    onUpdate: () -> Unit,
    onInstall: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .ddCardShadow(shape)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.brand.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) { PdIcon(PdIcons.Package, null, tokens.brand, size = 19.dp) }
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "التطبيق" else "The app",
                    style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                )
                Text(
                    (if (arabic) "الإصدار الحالي " else "Current version ") + current,
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    maxLines = 1,
                )
            }
            when {
                apkFile != null -> UpdatesStatePill(
                    if (arabic) "جاهز للتثبيت" else "Ready to install", tokens.emerald, tokens.emeraldSurface,
                )
                update != null -> UpdatesStatePill(
                    if (arabic) "متاح ${update.versionName}" else "${update.versionName} available",
                    Color(0xFFB45309), Color(0xFFF59E0B).copy(alpha = 0.12f),
                )
                failed -> UpdatesStatePill(
                    if (arabic) "تعذر التحقق" else "Check failed", tokens.accentDanger,
                    tokens.accentDanger.copy(alpha = 0.10f),
                )
                else -> UpdatesStatePill(
                    if (arabic) "محدّث" else "Up to date", tokens.emerald, tokens.emeraldSurface,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
        Spacer(Modifier.height(10.dp))

        when {
            apkDownloading -> {
                LinearProgressIndicator(
                    progress = { apkProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = tokens.brand,
                    trackColor = tokens.recessed,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) "جارٍ تحميل التطبيق…" else "Downloading the app…",
                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            apkFile != null -> {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.emerald)
                        .clickable(onClick = onInstall)
                        .padding(vertical = 12.dp)
                        .testTag("app-install"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PdIcon(PdIcons.Check, null, Color.White, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (arabic) "تثبيت التحديث الآن" else "Install the update",
                        style = ddSt(12.5f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                    )
                }
            }
            update != null -> {
                // The one number that matters before a download: how big it is. It comes from the
                // release's own JSON, not from a typed string.
                Text(
                    (if (arabic) "من $current إلى ${update.versionName}" else "from $current to ${update.versionName}") +
                        " · " + formatMbShort(update.sizeBytes),
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(9.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.brand)
                        .clickable(enabled = !checking, onClick = onUpdate)
                        .padding(vertical = 12.dp)
                        .testTag("app-update"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PdIcon(PdIcons.Download, null, Color.White, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (arabic) "تحديث التطبيق" else "Update the app",
                        style = ddSt(12.5f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                    )
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PdIcon(PdIcons.Check, null, tokens.emerald, size = 15.dp)
                    Text(
                        if (arabic) "أنت على آخر إصدار" else "You are on the latest version",
                        style = ddSt(11f, FontWeight.Bold, tokens.emerald),
                        maxLines = 1,
                    )
                }
            }
        }

        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary))
        }

        if (notesAvailable) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenNotes)
                    .padding(vertical = 6.dp)
                    .testTag("app-notes"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (arabic) "ما الجديد في ${update?.versionName ?: current}" else "What's new in ${update?.versionName ?: current}",
                    style = ddSt(11.5f, FontWeight.ExtraBold, tokens.brand),
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                PdIcon(PdIcons.ChevronDown, null, tokens.brand, size = 14.dp)
            }
        }
    }
}

/**
 * The data block: its own icon and its own action in the header, then one row per pack, each with
 * the pack's own icon and its own action. Nothing here installs the app, and nothing here starts a
 * pack the person did not point at.
 *
 * Every figure on a row is read from that pack on the phone: its version from the stored meta, its
 * size from the file on disk, and its row count from the pack itself when the screen has already
 * read it. A figure the screen does not hold is not drawn.
 */
@Composable
private fun UpdatesPacksBlock(
    tokens: DdTokens,
    arabic: Boolean,
    parts: List<DeviceDb.Part>,
    metas: Map<DeviceDb.Part, DeviceDb.Meta?>,
    newer: Map<DeviceDb.Part, DeviceDb.Meta>,
    onDisk: Map<DeviceDb.Part, Boolean>,
    requiredOf: (DeviceDb.Part) -> Boolean,
    progressOf: (DeviceDb.Part) -> PartProgress?,
    runningOf: (DeviceDb.Part) -> Boolean,
    bytesOf: (DeviceDb.Part) -> Long,
    counts: Triple<Long, Long, Long>,
    pendingCount: Int,
    totalBytes: Long,
    anyDownloading: Boolean,
    onUpdateAll: () -> Unit,
    onStopAll: () -> Unit,
    onUpdatePart: (DeviceDb.Part) -> Unit,
    onStopPart: (DeviceDb.Part) -> Unit,
    onRedownloadPart: (DeviceDb.Part) -> Unit,
    healedOf: (DeviceDb.Part) -> String? = { null },
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .ddCardShadow(shape)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF6366F1).copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) { PdIcon(PdIcons.Layers, null, Color(0xFF6366F1), size = 19.dp) }
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "حزم البيانات" else "Data packs",
                    style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                )
                Text(
                    if (arabic) "${isolateNumbers(parts.size.toString())} حزم" else "${parts.size} packs",
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    maxLines = 1,
                )
            }
            // The block's own action: packs only, and it stops what it started.
            when {
                anyDownloading -> Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.accentDanger.copy(alpha = 0.10f))
                        .clickable(onClick = onStopAll)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                        .testTag("packs-stop"),
                ) { Text(if (arabic) "إيقاف" else "Stop", style = ddSt(10f, FontWeight.ExtraBold, tokens.accentDanger), maxLines = 1) }
                pendingCount > 0 -> Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.brand)
                        .clickable(onClick = onUpdateAll)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                        .testTag("packs-update-all"),
                ) {
                    Text(
                        if (arabic) "تحديث ${isolateNumbers(pendingCount.toString())} حزم" else "Update $pendingCount packs",
                        style = ddSt(10f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                    )
                }
                else -> UpdatesStatePill(if (arabic) "محدّثة" else "Up to date", tokens.emerald, tokens.emeraldSurface)
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))

        parts.forEachIndexed { index, part ->
            val meta = metas[part]
            val next = newer[part]
            val has = onDisk[part] == true
            val running = runningOf(part)
            // The downloader reports bytes, not a fraction, and only once it has a total: with no
            // total yet the bar is indeterminate rather than a made-up zero.
            val progress = progressOf(part)
            val fraction = progress?.let {
                if (it.total > 0L) (it.done.toFloat() / it.total.toFloat()).coerceIn(0f, 1f) else null
            }
            val size = bytesOf(part)
            val count = when (part) {
                DeviceDb.Part.Medicines -> counts.first
                DeviceDb.Part.Interactions -> counts.second
                DeviceDb.Part.Doses -> counts.third
                else -> -1L
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(packAccent(part, tokens).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) { PdIcon(packIcon(part), null, packAccent(part, tokens), size = 18.dp) }
                Column(Modifier.weight(1f)) {
                    // A pack the launch self-heal had to forget is being fetched again: say so, with the
                    // version it was healed at, instead of letting a 200 MB repair happen invisibly.
                    val healedAt = healedOf(part)
                    if (!has && healedAt != null) {
                        Text(
                            (if (arabic) "أُعيد تنزيلها بعد تلف عند v" else "Re-downloaded after damage at v") +
                                isolateNumbers(healedAt),
                            style = ddSt(9.5f, FontWeight.Bold, tokens.accentDanger),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            if (arabic) part.labelAr else part.labelEn,
                            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val version = meta?.version
                        if (version != null) {
                            Text(
                                "v" + isolateNumbers(version.toString()),
                                style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        buildString {
                            if (!has) append(if (arabic) "مش منزّلة" else "not downloaded")
                            else {
                                if (count >= 0L) {
                                    append(isolateNumbers(formatCount(count)))
                                    append(if (arabic) " صف" else " rows")
                                    if (size > 0L) append(" · ")
                                }
                                if (size > 0L) append(formatMbShort(size))
                                if (count < 0L && size <= 0L) append(if (arabic) "موجودة" else "installed")
                            }
                        },
                        style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (running) {
                        Spacer(Modifier.height(5.dp))
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = tokens.brand,
                                trackColor = tokens.recessed,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = tokens.brand,
                                trackColor = tokens.recessed,
                            )
                        }
                    }
                }
                // The row's own action: this pack, nothing else.
                when {
                    running -> Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.accentDanger.copy(alpha = 0.10f))
                            .clickable { onStopPart(part) }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) { Text(if (arabic) "إيقاف" else "Stop", style = ddSt(10.5f, FontWeight.ExtraBold, tokens.accentDanger), maxLines = 1) }
                    next != null -> Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.brand)
                            .clickable { onUpdatePart(part) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("db-part-${part.key}"),
                    ) { Text(if (arabic) "تحديث" else "Update", style = ddSt(10.5f, FontWeight.ExtraBold, Color.White), maxLines = 1) }
                    !has -> Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.brand)
                            .clickable { onUpdatePart(part) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("db-part-${part.key}"),
                    ) { Text(if (arabic) "تنزيل" else "Get", style = ddSt(10.5f, FontWeight.ExtraBold, Color.White), maxLines = 1) }
                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UpdatesStatePill(if (arabic) "محدّثة" else "Up to date", tokens.emerald, tokens.emeraldSurface)
                        // A pack can be on the phone and still be unreadable, and nothing else on this
                        // page can put that right: this deletes the copy and fetches it again whole.
                        // It is the only route he has that does not cost him his own data (31 Dec 2026).
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.recessed)
                                .clickable { onRedownloadPart(part) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("db-redownload-${part.key}"),
                        ) { Text(if (arabic) "إعادة تنزيل" else "Re-download", style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary), maxLines = 1) }
                    }
                }
            }
            if (index < parts.lastIndex) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider.copy(alpha = 0.6f)))
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdIcon(PdIcons.Chart, null, tokens.textSecondary, size = 13.dp)
            Text(
                if (arabic) "المساحة المستخدمة" else "Space used",
                style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Text(
                formatMbShort(totalBytes),
                style = ddSt(10f, FontWeight.ExtraBold, tokens.textPrimary),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(tokens.recessed),
        ) {
            // One segment per pack, each as wide as its own bytes: the bar cannot claim a share the
            // files do not have.
            Row(Modifier.fillMaxWidth().height(6.dp)) {
                parts.forEach { part ->
                    val share = if (totalBytes > 0L) bytesOf(part).toFloat() / totalBytes.toFloat() else 0f
                    if (share > 0f) {
                        Box(
                            Modifier
                                .weight(share)
                                .height(6.dp)
                                .background(packAccent(part, tokens)),
                        )
                    }
                }
            }
        }
    }
}
