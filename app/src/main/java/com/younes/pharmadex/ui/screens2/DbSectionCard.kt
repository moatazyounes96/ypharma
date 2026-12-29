package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.DateText
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.PackPrefs
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.rtlRun
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Unified database management & update card used identically in both the Updates page and Settings.
 *
 * - Supports concurrent independent downloads of multiple database parts simultaneously.
 * - Uses an icon-only Stop control on each active database row (and Stop-All icon when running).
 * - Displays under every database part: update status, progress percentage + bar, and live
 *   verification (SHA-256 / signature) and encryption (SQLCipher at-rest) status badges.
 */
/**
 * The parts this card draws and checks: exactly the packs the build reads, in the build's own order.
 *
 * The card used to carry a list of its own - four packs, without the search index or the product
 * photos - so the settings screen showed fewer packs than the phone holds and the updates page drew
 * rows this card had no tile for (his word through main, 23 Dec 2026: the cards must walk the same
 * list the app does). There is one list now: [DeviceDb.LIVE_PARTS], six packs, and it cannot drift
 * from the build again.
 */
private val LIVE_PARTS: List<DeviceDb.Part> = DeviceDb.LIVE_PARTS
// The legal classification is not a download of its own any more: it travels inside the merged
// medicines pack, the way the price and logo tables do (his ask, 22 Dec 2026). The part stays in the
// enum so a phone still holding the old file can read it and clear it.
// Prices and logos are not separate downloads any more: they were merged into the medicines pack on
// 22 Dec 2026, so the page must not offer a file that no longer exists.

@Composable
internal fun DbSectionCard(
    arabic: Boolean,
    tokens: DdTokens,
    previewNewer: DeviceDb.Meta? = null,
    previewParts: Map<DeviceDb.Part, PartProgress>? = null,
    autoCheck: Boolean = false,
    onDatabaseChanged: () -> Unit = {},
    /** The part a tapped notification named, and the build it announced. */
    focusPartKey: String? = null,
    focusVersion: Long? = null,
    /** When true (Settings screen), folds the live pack tiles behind a compact 1-tap toggle bar. */
    collapsiblePacks: Boolean = false,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var metas by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) })
    }
    var onDiskMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.hasDatabase(ctx, it) })
    }
    var plainMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.plainAtRest(ctx, it) })
    }
    var newer by remember {
        mutableStateOf<Map<DeviceDb.Part, DeviceDb.Meta>>(
            if (previewNewer != null) mapOf(DeviceDb.Part.Medicines to previewNewer) else emptyMap()
        )
    }

    // One offer for the whole screen. The banner above reads CatalogueAutoUpdate.offer and the tiles
    // read this map, so the two used to be able to disagree - a banner offering a pack over a tile
    // that called the same pack current (his report, 23 Dec 2026). The offer is Compose state, so a
    // check that finishes after the card is drawn reaches the tiles too, without anyone pressing
    // anything. A version the phone already holds is dropped by the tile itself, which compares
    // against the copy on disk.
    LaunchedEffect(CatalogueAutoUpdate.offer) {
        val pending = CatalogueAutoUpdate.offer?.pending.orEmpty()
        if (pending.isNotEmpty()) newer = newer + pending.associate { it.part to it.meta }
    }
    // Which packs the person kept on. The same store the first run writes, so a pack switched off
    // here is not offered again and does not read as a missing file anywhere in the app.
    var chosenMap by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { PackPrefs.isChosen(ctx, it) })
    }
    var checking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // Which optional packs could not be read. It used to be one flag named after the leaflet pack, so
    // any optional pack failing a check made the leaflets tile say "not published yet" - a claim
    // about a pack the app never asked about (24 Dec 2026). One entry per pack, and each tile reads
    // its own.
    var failedOptional by remember { mutableStateOf<Set<DeviceDb.Part>>(emptySet()) }
    var message by remember { mutableStateOf<String?>(null) }
    var liveCounts by remember { mutableStateOf(Triple(0L, 0L, 0L)) }

    LaunchedEffect(metas, DbRun.staticGeneration, DbRun.anyGeneration) {
        // The numbers come from the tables, never from the version file's meta: the five-pack build
        // signs version files that carry no pairs or dose_rules field at all, so a meta-first read
        // showed "0 تفاعل · 0 قاعدة جرعة" on a phone holding 426,931 pairs and 3,103 rules.
        liveCounts = withContext(Dispatchers.IO) {
            Triple(
                DeviceDb.productCount(ctx),
                DeviceDb.interactionPairCount(ctx),
                DeviceDb.doseRuleCount(ctx),
            )
        }
    }

    val effectiveParts = previewParts ?: DbRun.parts
    val activePartsCount = effectiveParts.values.count { it.stage == PartStage.Active }
    val anyDownloading = activePartsCount > 0 || DbRun.stage == DbStage.Downloading

    fun reload() {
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
            onDatabaseChanged()
        }
    }

    LaunchedEffect(DbRun.stage, DbRun.staticGeneration, DbRun.anyGeneration) {
        if (DbRun.staticGeneration > 0 || DbRun.anyGeneration > 0) {
            reload()
        }
        when (DbRun.stage) {
            DbStage.Ready -> {
                reload()
                newer = newer.filterKeys { p -> DbRun.progressOf(p)?.stage != PartStage.Done }
                message = if (arabic) "تم التحميل والتوثيق والتشفير بنجاح." else "Downloaded, verified and encrypted."
            }
            DbStage.Stopped -> {
                reload()
                message = if (arabic) "تم إيقاف التحميل. الملفات المكتملة محفوظة ويمكنك الاستئناف في أي وقت."
                else "Download paused. Completed files were kept and you can resume anytime."
            }
            DbStage.NoSpace -> {
                reload()
                message = if (arabic) "المساحة غير كافية على الهاتف." else "Not enough free space on the device."
            }
            DbStage.BadFile -> {
                reload()
                message = if (arabic) "فشل التحقق من سلامة الملف. النسخة الحالية لم تتغير."
                else "File integrity check failed. The current copy is unchanged."
            }
            DbStage.Failed -> {
                reload()
                message = if (arabic) "فشل التحميل. تحقق من الإنترنت وحاول مرة أخرى."
                else "Download failed. Check your connection and try again."
            }
            DbStage.Untrusted -> {
                reload()
                message = if (arabic) "تعذر توثيق مصدر الملف. النسخة الحالية لم تتغير."
                else "File signature could not be verified. The current copy is unchanged."
            }
            DbStage.UpdateRequired -> {
                reload()
                message = if (arabic) "نسخة البيانات المنشورة محتاجة إصدار أحدث من التطبيق. حدّث التطبيق الأول."
                else "The published data needs a newer version of the app. Update the app first."
            }
            else -> Unit
        }
    }

    /**
     * Starts downloading [parts] concurrently without blocking on other databases already running.
     */
    fun download(parts: List<DeviceDb.Part>) {
        val eligible = parts.filter { !DbRun.isRunning(it) }
        if (eligible.isEmpty()) return
        message = null
        DbRun.start(ctx, eligible)
    }

    fun check(thenDownload: Boolean = false) {
        if (checking) return
        checking = true
        failed = false
        message = null
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                val out = LinkedHashMap<DeviceDb.Part, DeviceDb.Meta>()
                var coreFailed = false
                val optFailed = LinkedHashSet<DeviceDb.Part>()
                for (p in LIVE_PARTS) {
                    when (val r = DeviceDb.check(ctx, p)) {
                        is DeviceDb.Check.Newer -> out[p] = r.meta
                        DeviceDb.Check.UpToDate -> Unit
                        DeviceDb.Check.Failed -> if (p.optional) optFailed.add(p) else coreFailed = true
                    }
                }
                Triple(out, coreFailed, optFailed)
            }
            newer = found.first
            failed = found.second
            failedOptional = found.third
            checking = false
            if (found.first.isEmpty() && !found.second) {
                message = if (found.third.isNotEmpty()) {
                    // Named, not guessed: the sentence says which optional packs could not be read
                    // instead of blaming the leaflets for every failure.
                    val names = found.third.joinToString(if (arabic) "، " else ", ") {
                        if (arabic) it.labelAr else it.labelEn
                    }
                    if (arabic) "الملفات الأساسية محدّثة (تعذّر قراءة: $names)."
                    else "Core files are up to date (could not read: $names)."
                } else {
                    if (arabic) "كل شيء محدَّث." else "Everything is up to date."
                }
            }
            if (thenDownload) {
                val need = LIVE_PARTS.filter {
                    found.first.containsKey(it) || (!it.optional && !DeviceDb.hasDatabase(ctx, it))
                }
                if (need.isNotEmpty()) download(need)
            }
        }
    }

    LaunchedEffect(autoCheck) {
        if (autoCheck && previewNewer == null && previewParts == null && !anyDownloading && !checking) {
            check(thenDownload = false)
        }
    }

    val installed = metas[DeviceDb.Part.Medicines]
    val staticOnDisk = onDiskMap[DeviceDb.Part.Medicines] == true
    val installedVersion = installed?.version ?: DeviceDb.storedVersion(ctx, DeviceDb.Part.Medicines)
    val coreParts = DeviceDb.Part.values().filter { !it.optional }
    val anyMissing = coreParts.any { onDiskMap[it] != true }
    val nothing = coreParts.none { onDiskMap[it] == true }

    // The chip reads the same rule the updates page does, from the same helper, so the two cannot
    // say different things: a pack turned off is not an update, and a pack already installed at the
    // offered version is not one either. It said "Update available" beside v2026122309 while the page
    // said everything was up to date (his report, 23 Dec 2026).
    val installedNow = remember(metas, onDiskMap) {
        DeviceDb.Part.values().associateWith { p -> metas[p]?.version ?: DeviceDb.storedVersion(ctx, p) }
    }
    val chosenNow = remember(metas, onDiskMap) {
        DeviceDb.Part.values().associateWith { PackPrefs.isChosen(ctx, it) }
    }
    val pendingNow = packsToOffer(
        live = DeviceDb.Part.values().toList(),
        newer = newer,
        installed = { p -> installedNow[p] ?: 0L },
        onDisk = onDiskMap,
        chosen = chosenNow,
    )

    val stateText = when {
        checking -> if (arabic) "بيفحص التحديثات" else "Checking for updates"
        activePartsCount > 1 -> if (arabic) isolateNumbers("تحديث $activePartsCount قواعد") else "Updating $activePartsCount DBs"
        activePartsCount == 1 -> if (arabic) "جارٍ التحديث" else "Updating"
        pendingNow.isNotEmpty() -> if (arabic) "تحديث متاح" else "Update available"
        !anyMissing -> if (arabic) "محدّثة" else "Up to date"
        nothing -> if (arabic) "غير محمّلة" else "Not downloaded"
        else -> if (arabic) "غير مكتملة" else "Incomplete"
    }

    DdCard(
        tokens = tokens,
        radius = 24.dp,
        watermark = { DdWatermark(PdIcons.Clipboard, tokens.brand.copy(alpha = 0.10f)) },
    ) {
        // Card Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "قاعدة البيانات" else "Database",
                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                )
                Spacer(Modifier.height(3.dp))
                val headlineText = when {
                    installedVersion > 0L -> "v$installedVersion"
                    staticOnDisk -> if (arabic) "مثبّتة" else "Installed"
                    else -> if (arabic) "لم يتم تنزيلها" else "Not downloaded yet"
                }
                if (installedVersion > 0L) {
                    DdLatin(headlineText, tokens, size = 18f, weight = FontWeight.ExtraBold, color = tokens.brandInk)
                } else {
                    Text(
                        headlineText,
                        style = ddSt(16f, FontWeight.ExtraBold, if (staticOnDisk) tokens.brandInk else tokens.textSecondary),
                    )
                }
                val builtLabel = builtDate(installed?.built, arabic)
                val staticRemote = newer[DeviceDb.Part.Medicines]
                if (builtLabel != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        (if (arabic) "تاريخ النسخة: " else "Built: ") + builtLabel,
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                    )
                } else if (!staticOnDisk && staticRemote != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "النسخة المتاحة:" else "Available:",
                            style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                        )
                        DdLatin("v${staticRemote.version}", tokens, size = 11f, weight = FontWeight.Bold, color = tokens.accentLookalike)
                    }
                }
            }
            if (checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = tokens.brand,
                )
                Spacer(Modifier.width(6.dp))
            }
            DdPill(
                text = stateText,
                background = when {
                    anyDownloading -> tokens.brand.copy(alpha = 0.14f)
                    newer.isNotEmpty() -> tokens.accentLookalike.copy(alpha = 0.14f)
                    !anyMissing -> tokens.emeraldSurface
                    else -> tokens.recessed
                },
                foreground = when {
                    anyDownloading -> tokens.brandInk
                    newer.isNotEmpty() -> tokens.accentLookalike
                    !anyMissing -> tokens.emerald
                    else -> tokens.textSecondary
                },
                border = when {
                    anyDownloading -> tokens.brand.copy(alpha = 0.30f)
                    newer.isNotEmpty() -> tokens.accentLookalike.copy(alpha = 0.30f)
                    !anyMissing -> tokens.emeraldBorder
                    else -> tokens.recessedBorder
                },
            )
        }

        Spacer(Modifier.height(12.dp))
        DdDivider(tokens)
        Spacer(Modifier.height(10.dp))

        // The part the tapped notification named, stated before the tiles: which pack, what the phone
        // holds, what is offered, how big it is and what it changes. A tap used to land on the page
        // with no sign of the pack it was about (main, 19 Dec 2026).
        val focusPart = focusPartKey?.let { key ->
            LIVE_PARTS.firstOrNull { it.key == key || it.partName == key || it.dbName == key }
        }
        if (focusPart != null) {
            val held = metas[focusPart]?.version ?: DeviceDb.storedVersion(ctx, focusPart)
            val offered = newer[focusPart]?.version ?: focusVersion
            val size = newer[focusPart]?.bytes ?: 0L
            val counts = newer[focusPart]
            val stillOffered = offered != null && (held <= 0L || offered > held)
            run {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.accentLookalike.copy(alpha = 0.08f))
                        .padding(12.dp),
                ) {
                    Text(
                        (if (arabic) "الإشعار الذي فتحته: " else "The notification you opened: ") +
                            (if (arabic) focusPart.labelAr else focusPart.labelEn),
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        (if (arabic) "المثبّت: " else "On the phone: ") +
                            (if (held > 0L) "v" + held else (if (arabic) "غير منزَّل" else "not installed")) +
                            (if (offered != null) (if (arabic) " · الجديد: v" else " · new: v") + offered else ""),
                        style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                    )
                    if (size > 0L) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            (if (arabic) "الحجم: " else "Size: ") + focusSizeText(size),
                            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                    if (counts != null && (counts.products > 0L || counts.pairs > 0L || counts.doseRules > 0L)) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            (if (arabic) "ما يتغير: " else "What changes: ") + focusChangeText(counts, arabic),
                            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                    if (!stillOffered) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (arabic) "هذه النسخة على الهاتف بالفعل." else "This build is already on the phone.",
                            style = ddSt(11f, FontWeight.Bold, tokens.emerald),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // One sentence for the whole list instead of the same badge on every card - and now a count
        // of the packs it is about, not a claim about "every file". He read the sentence as an
        // assertion that stayed broken after it was narrowed (his verdicts on 1.0.61, 22 Dec 2026),
        // because it still spoke in absolutes: it said the downloaded files are verified and
        // encrypted whatever the state of each one. This counts the packs that are here and says how
        // many of them carry a recorded build and how many are stored encrypted, which is true by
        // construction and can be checked against the rows directly under it.
        val onPhoneParts = LIVE_PARTS.filter { onDiskMap[it] == true }
        if (onPhoneParts.isNotEmpty()) {
            val verifiedParts = onPhoneParts.count { metas[it] != null }
            val encryptedParts = onPhoneParts.count { plainMap[it] == null }
            val allOk = verifiedParts == onPhoneParts.size && encryptedParts == onPhoneParts.size
            val sentence = if (allOk) {
                if (arabic) "الحزم المنزّلة على هذا الهاتف (${onPhoneParts.size}) موثّقة ومشفّرة كلها."
                else "All ${onPhoneParts.size} packs on this phone are verified and encrypted."
            } else {
                if (arabic) "على هذا الهاتف ${onPhoneParts.size} حزمة: ${verifiedParts} موثّقة، و${encryptedParts} مشفّرة."
                else "On this phone: ${onPhoneParts.size} packs, ${verifiedParts} verified, ${encryptedParts} encrypted."
            }
            Text(
                sentence,
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        // A banner's View leaves the packs it named here: the card opens folded tiles for them and
        // says which pack and which version the person came for.
        val focusSet = DbFocus.parts
        if (focusSet.isNotEmpty()) {
            val missing = focusSet.filter { p ->
                val held = metas[p]?.version ?: DeviceDb.storedVersion(ctx, p)
                val offered = newer[p]?.version ?: 0L
                offered > held
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.accentLookalike.copy(alpha = 0.10f))
                    .border(1.dp, tokens.accentLookalike.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .testTag("db-focus-panel"),
            ) {
                Text(
                    if (missing.size > 1) {
                        if (arabic) "الحزم التي تحتاج تحديثاً (${missing.size})" else "Packs that need an update (${missing.size})"
                    } else {
                        if (arabic) "الحزمة التي تحتاج تحديثاً" else "The pack that needs an update"
                    },
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                for (p in focusSet) {
                    val held = metas[p]?.version ?: DeviceDb.storedVersion(ctx, p)
                    val offered = newer[p]?.version ?: 0L
                    Spacer(Modifier.height(4.dp))
                    Text(
                        (if (arabic) p.labelAr else p.labelEn) +
                            (if (held > 0L) (if (arabic) " · المثبّت: v" else " · on the phone: v") + held else (if (arabic) " · غير منزَّلة" else " · not installed")) +
                            (if (offered > 0L) (if (arabic) " · الجديد: v" else " · new: v") + offered else ""),
                        style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                    )
                }
                if (missing.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.accentLookalike)
                            .clickable { download(missing) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PdIcon(PdIcons.Download, null, Color.White, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (missing.size > 1) {
                                if (arabic) "نزّل الحزم (${missing.size})" else "Download all (${missing.size})"
                            } else {
                                if (arabic) "نزّل الحزمة" else "Download the pack"
                            },
                            style = ddSt(11.5f, FontWeight.ExtraBold, Color.White),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        var packsExpanded by remember(collapsiblePacks, focusSet) {
            mutableStateOf(!collapsiblePacks || focusSet.isNotEmpty())
        }
        val hasActiveWork = effectiveParts.values.any { it.stage == PartStage.Active } || newer.isNotEmpty()
        val showPacks = !collapsiblePacks || packsExpanded || hasActiveWork

        if (collapsiblePacks) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.recessed)
                    .border(1.dp, tokens.recessedBorder, RoundedCornerShape(14.dp))
                    .clickable { packsExpanded = !packsExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (arabic) "إدارة الحزم المنزّلة (${onPhoneParts.size})"
                    else "Manage downloaded packs (${onPhoneParts.size})",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                PdIcon(
                    PdIcons.ChevronDown,
                    null,
                    tokens.textSecondary,
                    size = 16.dp,
                    modifier = Modifier.graphicsLayer(rotationZ = if (showPacks) 180f else 0f),
                )
            }
            if (showPacks) Spacer(Modifier.height(8.dp))
        }

        // Unified Per-Database Sub-Cards
        if (showPacks) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (part in LIVE_PARTS) {
                    DbPartTile(
                        part = part,
                        onPhone = metas[part],
                        onDisk = onDiskMap[part] == true,
                        plainAtRest = plainMap[part] != null,
                        plainReason = plainMap[part],
                        next = newer[part],
                        progress = effectiveParts[part],
                        leafletUnavailable = failedOptional.contains(part),
                        arabic = arabic,
                        tokens = tokens,
                        chosen = chosenMap[part] != false,
                        highlighted = focusSet.contains(part),
                        onToggleChosen = if (PackPrefs.required(part)) null else {
                            {
                                val next = chosenMap[part] != true
                                PackPrefs.setChosen(ctx, part, next)
                                chosenMap = chosenMap + (part to next)
                            }
                        },
                        onDownload = { download(listOf(part)) },
                        onStop = { DbRun.stop(part) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        // The "not downloaded yet" line is a claim about the phone, so it is only allowed when nothing
        // is on the phone. It used to be the fallback whenever the live counts read empty, which put
        // "Not downloaded yet" directly above "Downloaded, verified and encrypted" (Moa on 1.0.21,
        // 20 Dec 2026).
        val anythingOnPhone = onDiskMap.values.any { it } || metas.values.any { it != null }
        val contentsText = contentsLine(
            null, null, liveCounts, arabic,
            interactionsPresent = metas[DeviceDb.Part.Interactions] != null || onDiskMap[DeviceDb.Part.Interactions] == true,
            dosesPresent = metas[DeviceDb.Part.Doses] != null || onDiskMap[DeviceDb.Part.Doses] == true,
            interactionsChosen = com.younes.pharmadex.data.PackPrefs.isChosen(ctx, DeviceDb.Part.Interactions),
            dosesChosen = com.younes.pharmadex.data.PackPrefs.isChosen(ctx, DeviceDb.Part.Doses),
        ).ifEmpty {
            when {
                anythingOnPhone -> ""
                arabic -> "لم تُنزَّل قاعدة البيانات بعد. نزّلها من هنا للبحث وحساب الجرعات بدون إنترنت."
                else -> "Not downloaded yet. Download the database here for offline search and dose calculation."
            }
        }
        if (contentsText.isNotEmpty()) {
            Text(
                contentsText,
                style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
            )
        }

        if (failed) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (arabic) "تعذر التحقق. تأكد من الإنترنت." else "Could not check. Check your connection.",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
            )
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = ddSt(11.5f, FontWeight.Bold, tokens.textPrimary))
        }

        val lastAuto = CatalogueAutoUpdate.lastUpdate(ctx)
        if (lastAuto != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                (if (arabic) "تحديث تلقائي: " else "Automatic update: ") +
                    (if (arabic) lastAuto.part.labelAr else lastAuto.part.labelEn) +
                    " · v" + lastAuto.version + " · " +
                    DateText.format(lastAuto.atMillis, "d MMMM yyyy", arabic),
                style = ddSt(11f, FontWeight.Medium, tokens.emerald),
            )
        }
        if (CatalogueAutoUpdate.lastFailureAt(ctx) > (lastAuto?.atMillis ?: 0L)) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "آخر محاولة تحديث فشلت. النسخة الحالية لم تتغير."
                else "The last update attempt failed. The copy on the phone is unchanged.",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
            )
        }

        // Bottom Action Row: Download All / Check Updates + Icon Stop-All when downloading
        Spacer(Modifier.height(12.dp))
        val idleNeeded = DeviceDb.Part.values().filter { p ->
            chosenMap[p] != false &&
                !DbRun.isRunning(p) && (newer.containsKey(p) || (!p.optional && onDiskMap[p] != true))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val primaryLabel = when {
                idleNeeded.isNotEmpty() && activePartsCount > 0 ->
                    if (arabic) isolateNumbers("تحميل الباقي (${idleNeeded.size})")
                    else "Download remaining (${idleNeeded.size})"
                idleNeeded.size > 1 ->
                    if (arabic) isolateNumbers("تحميل الكل (${idleNeeded.size})")
                    else "Download all (${idleNeeded.size})"
                idleNeeded.size == 1 && newer.containsKey(idleNeeded.first()) ->
                    if (arabic) "تحميل التحديث" else "Download update"
                idleNeeded.size == 1 ->
                    if (arabic) "تحميل قاعدة البيانات" else "Download the database"
                activePartsCount > 1 ->
                    if (arabic) isolateNumbers("جارٍ تحديث $activePartsCount قواعد…")
                    else "Updating $activePartsCount databases…"
                activePartsCount == 1 ->
                    if (arabic) "جارٍ التحديث…" else "Updating…"
                checking ->
                    if (arabic) "جارٍ التحقق…" else "Checking…"
                else ->
                    if (arabic) "تحقق من تحديث القواعد" else "Check for database updates"
            }

            DdPrimaryButton(
                label = primaryLabel,
                tokens = tokens,
                onClick = {
                    if (idleNeeded.isNotEmpty()) download(idleNeeded) else check(thenDownload = false)
                },
                icon = if (idleNeeded.isNotEmpty()) PdIcons.Download else PdIcons.Refresh,
                modifier = Modifier.weight(1f),
            )

            if (activePartsCount > 0) {
                DbStopIconButton(
                    arabic = arabic,
                    tokens = tokens,
                    size = 44.dp,
                    iconSize = 18.dp,
                    tag = "db-stop-all",
                    onClick = { DbRun.stop() },
                )
            }
        }
    }
}

/**
 * Single database part block inside [DbSectionCard]:
 * - Top row: name + version/date/size on start, icon-only Stop or Download/Status on end.
 * - Middle row: update status label + percentage badge + progress bar.
 * - Bottom row: Verification (SHA-256 / signature) & Encryption (SQLCipher) status pills.
 */
@Composable
private fun DbPartTile(
    part: DeviceDb.Part,
    onPhone: DeviceDb.Meta?,
    onDisk: Boolean,
    plainAtRest: Boolean,
    /** Why this copy is stored without encryption, when it is: read from the note beside it. */
    plainReason: String? = null,
    next: DeviceDb.Meta?,
    progress: PartProgress?,
    leafletUnavailable: Boolean,
    arabic: Boolean,
    tokens: DdTokens,
    chosen: Boolean = true,
    /** A banner sent the person here for this pack: its tile carries the accent edge. */
    highlighted: Boolean = false,
    onToggleChosen: (() -> Unit)? = null,
    onDownload: () -> Unit,
    onStop: () -> Unit,
) {
    val stage = progress?.stage
    // The card may only say "in progress" while the part is actually in flight. PartProgress is a
    // snapshot that survives the job that wrote it, and a stale Active entry is what left every pack
    // on his settings screen at "Verifying & unpacking 100% / Verify: checking" while the trace
    // showed all three installed and opening in 38 ms (23 Dec 2026). DbRun.isRunning is the set the
    // runner removes from in its own finally, so it cannot outlive the job.
    val active = stage == PartStage.Active && DbRun.isRunning(part)
    val stopped = stage == PartStage.Stopped
    val failed = stage == PartStage.Failed
    val doneNow = stage == PartStage.Done
    val phase = progress?.phase
    // A pack the phone already holds at the same version is up to date: an offered version that is
    // not strictly newer is not an update. The tile said "Update available: v2026121790" directly
    // under "v2026121790 - Verified SHA-256" (his photograph, 1291), because the comparison upstream
    // had concluded Newer while the version file beside the database said the same number.
    val next = next?.takeIf { (onPhone?.version ?: 0L) < it.version }
    val quotedBytes = (next ?: onPhone)?.bytes ?: 0L
    val totalBytes = (progress?.total ?: 0L).takeIf { it > 0L } ?: quotedBytes
    val doneBytes = progress?.done ?: 0L

    val fraction = when {
        active && (phase == "unpack" || phase == "secure") -> 1f
        active && totalBytes > 0L -> (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
        stopped && totalBytes > 0L && doneBytes > 0L -> (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
        doneNow || (onDisk && next == null) -> 1f
        else -> 0f
    }
    val pct = (fraction * 100).toInt().coerceIn(0, 100)

    // A pack that is not on the phone and is not doing anything has nothing to report. The tile
    // used to give it three rows: the name, "not downloaded", then a status row that said "Not
    // downloaded" again with a 0% beside it, then two pills reading "verify: pending" and
    // "encrypt: after verification". Six of those made the block twice the height it needed to be,
    // which is what he asked to fix (his note on the updates section, 21 Dec 2026). An idle absent
    // pack now shows the row that matters - name, size, keep switch, Download - and the tile grows
    // back to the full state the moment there is something to say: progress, an error, an installed
    // copy, or an update on offer.
    val idleAbsent = !onDisk && !doneNow && !active && !stopped && !failed && stage == null && next == null

    // At 200% text the name was cut to "التداخلات ال..." and the meta line to "اختياري · غير":
    // the switch and the Download button keep their size, so the words have to wrap instead
    // (user crawl, 21 Dec 2026). Two lines each, still ellipsised at the second.
    val tileTight = LocalDensity.current.fontScale > 1.3f
    val tileNameLines = if (tileTight) 2 else 1
    val tileMetaLines = if (tileTight) 2 else 1

    val tileShape = RoundedCornerShape(16.dp)
    val tileBorder = when {
        active -> tokens.brand.copy(alpha = 0.40f)
        failed -> tokens.brand.copy(alpha = 0.35f)
        next != null -> tokens.accentLookalike.copy(alpha = 0.35f)
        highlighted -> tokens.accentLookalike
        else -> tokens.recessedBorder
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(tileShape)
            .background(tokens.recessed)
            .border(1.dp, tileBorder, tileShape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("db-part-${part.name.lowercase()}"),
    ) {
        // Row 1: Title + Meta on Start, Icon Stop / Download Action on End
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (arabic) part.labelAr else part.labelEn,
                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = tileNameLines,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        onPhone != null -> {
                            // The build date, not the pack's internal version number: "v2026122014"
                            // is a technical id he asked not to see (his twelve design notes,
                            // 20 Dec 2026). The date says the same thing in words a person reads.
                            builtDate(onPhone.built, arabic)?.let { d ->
                                Text(d, style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary), maxLines = tileMetaLines)
                            }
                        }
                        onDisk -> Text(
                            if (arabic) "موجودة · الإصدار غير معروف" else "Installed · version unknown",
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            maxLines = tileMetaLines,
                        )
                        // "Not published yet" and "Update available: v..." cannot both be true: a
                        // version is only offered for a pack that is published. So this line is for a
                        // part with no version at all, and a pack that has one says what it is.
                        part.optional && leafletUnavailable && next == null && !active && progress == null -> Text(
                            if (arabic) "اختياري · غير منشور حاليًا" else "Optional · not published yet",
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            maxLines = tileMetaLines,
                        )
                        part.optional -> Text(
                            if (arabic) "اختياري · غير محمّلة" else "Optional · not downloaded",
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            maxLines = tileMetaLines,
                        )
                        else -> Text(
                            if (arabic) "غير محمّلة" else "Not downloaded",
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            maxLines = tileMetaLines,
                        )
                    }
                    if (quotedBytes > 0L) {
                        Text(
                            "· " + mb(quotedBytes, arabic),
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            maxLines = tileMetaLines,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // The switch the owner asked for: each pack can be kept or dropped from here too, and the
            // answer is the same one the first run wrote. Required packs show no switch - search needs
            // them - and an active download is left alone until it finishes.
            if (onToggleChosen != null && !active) {
                Switch(
                    checked = chosen,
                    onCheckedChange = { onToggleChosen() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = tokens.brand,
                        uncheckedTrackColor = tokens.recessedBorder,
                    ),
                    modifier = Modifier.testTag("db-toggle-${part.name.lowercase()}"),
                )
                Spacer(Modifier.width(6.dp))
            }

            when {
                active -> DbStopIconButton(
                    arabic = arabic,
                    tokens = tokens,
                    size = 34.dp,
                    iconSize = 15.dp,
                    tag = "db-stop-${part.name.lowercase()}",
                    onClick = onStop,
                )
                stopped -> DbActionPill(
                    label = if (arabic) "استئناف" else "Resume",
                    icon = PdIcons.Download,
                    tokens = tokens,
                    onClick = onDownload,
                )
                failed -> DbActionPill(
                    label = if (arabic) "إعادة" else "Retry",
                    icon = PdIcons.Refresh,
                    tokens = tokens,
                    onClick = onDownload,
                )
                !chosen -> Unit
                next != null -> DbActionPill(
                    label = if (arabic) "تحديث" else "Update",
                    icon = PdIcons.Download,
                    tokens = tokens,
                    onClick = onDownload,
                )
                !onDisk && !(part.optional && leafletUnavailable) -> DbActionPill(
                    label = if (arabic) "تحميل" else "Download",
                    icon = PdIcons.Download,
                    tokens = tokens,
                    onClick = onDownload,
                )
                onDisk -> Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.emeraldSurface)
                        .border(1.dp, tokens.emeraldBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PdIcon(PdIcons.Check, null, tint = tokens.emerald, size = 12.dp)
                    Text(
                        if (arabic) "محدّثة" else "Up to date",
                        style = ddSt(10f, FontWeight.Bold, tokens.emerald),
                        maxLines = 1,
                    )
                }
            }
        }

        // Row 2: Update Status + Progress Percentage + Progress Bar
        if (!idleAbsent) {
        Spacer(Modifier.height(8.dp))
        val statusText = when {
            !chosen -> if (arabic) "مقفول باختيارك" else "Off by your choice"
            active && phase == "unpack" -> if (arabic) "جارٍ التحقق وفك الضغط…" else "Verifying & unpacking…"
            active && phase == "secure" -> if (arabic) "جارٍ التشفير والتأمين…" else "Encrypting & securing…"
            active -> if (arabic) "جارٍ التحميل…" else "Downloading…"
            stopped -> if (arabic) "متوقّف مؤقتًا" else "Paused"
            failed -> when (progress?.error) {
                PartError.NoSpace -> if (arabic) "فشل: المساحة غير كافية" else "Failed: not enough space"
                PartError.BadFile -> if (arabic) "فشل التحقق من سلامة الملف" else "File integrity check failed"
                PartError.Untrusted -> if (arabic) "فشل التحقق من التوقيع" else "Signature verification failed"
                else -> if (arabic) "فشل التحديث" else "Update failed"
            }
            stage == PartStage.Waiting -> if (arabic) "في الانتظار" else "Waiting"
            next != null -> if (arabic) "فيه تحديث: v${next.version}" else "Update available: v${next.version}"
            onDisk -> if (arabic) "محدَّث · يعمل بدون إنترنت" else "Up to date · works offline"
            else -> if (arabic) "مش متنزّل" else "Not downloaded"
        }
        val statusColor = when {
            !chosen -> tokens.textSecondary
            active && phase == "secure" -> tokens.emerald
            active && phase == "unpack" -> tokens.accentLookalike
            active -> tokens.brandInk
            failed -> tokens.brandInk
            next != null -> tokens.accentLookalike
            onDisk -> tokens.emerald
            else -> tokens.textSecondary
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = statusText,
                style = ddSt(11f, FontWeight.Bold, statusColor),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            DdLtr {
                Text(
                    text = "$pct%",
                    style = ddSt(11f, FontWeight.ExtraBold, statusColor),
                    maxLines = 1,
                )
            }
        }

        // A pack the first-run choice left off said "Off by your choice" and offered nothing: the
        // switch above is the only way back, and it reads as a setting rather than as a download.
        // The owner asked for a download beside every locked pack (through main, 29 Dec 2026), so the
        // button turns the pack on and starts it in one tap instead of sending him to another page.
        if (!chosen) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.brand)
                    .clickable {
                        onToggleChosen?.invoke()
                        onDownload()
                    }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (arabic) "تنزيل" else "Download",
                    style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                    maxLines = 1,
                )
            }
        }

        // The two numbers he asked to see beside every pack (through main, 23 Dec 2026): what the
        // phone holds and what is published. The row above says the state in words - up to date, an
        // update is available, not downloaded - and this line says which versions that state is
        // about, so "up to date" can be read against a number instead of taken on trust.
        val localVersion = onPhone?.version ?: 0L
        if (localVersion > 0L || next != null) {
            Spacer(Modifier.height(3.dp))
            val versionLine = buildString {
                append(if (arabic) "المثبّت: " else "On phone: ")
                append(
                    if (localVersion > 0L) "v$localVersion"
                    else if (arabic) "غير منزَّل" else "not installed"
                )
                if (next != null) {
                    append(if (arabic) " · المنشور: " else " · published: ")
                    append("v${next.version}")
                }
            }
            Text(
                text = if (arabic) isolateNumbers(versionLine) else versionLine,
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val showProgressBar = active || (stopped && doneBytes > 0L) || (onDisk && doneNow)
        if (showProgressBar) {
            Spacer(Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = when {
                    active && phase == "secure" -> tokens.emerald
                    active && phase == "unpack" -> tokens.accentLookalike
                    stopped -> tokens.textSecondary.copy(alpha = 0.65f)
                    doneNow -> tokens.emerald
                    else -> tokens.brand
                },
                trackColor = tokens.cardBorder.copy(alpha = 0.65f),
            )
            if ((active || stopped) && totalBytes > 0L) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = progressLine(fraction, totalBytes, arabic),
                    style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                )
            }
        }

        }

        // Row 3: Verification (التوثيق) & Encryption (التشفير) Status Chips
        if (!idleAbsent) {
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val verifyIcon: ImageVector
            val verifyLabel: String
            val verifyColor: Color
            val verifyBg: Brush
            val verifyBorder: Color
            when {
                active && phase == "unpack" -> {
                    verifyIcon = PdIcons.Shield
                    verifyLabel = if (arabic) "التوثيق: جارٍ التحقق" else "Verify: checking"
                    verifyColor = tokens.accentLookalike
                    verifyBg = SolidColor(tokens.accentLookalike.copy(alpha = 0.12f))
                    verifyBorder = tokens.accentLookalike.copy(alpha = 0.30f)
                }
                failed && (progress?.error == PartError.BadFile || progress?.error == PartError.Untrusted) -> {
                    verifyIcon = PdIcons.ShieldX
                    verifyLabel = if (arabic) "التوثيق: فشل" else "Verify: failed"
                    verifyColor = tokens.brandInk
                    verifyBg = SolidColor(tokens.brand.copy(alpha = 0.12f))
                    verifyBorder = tokens.brand.copy(alpha = 0.30f)
                }
                onDisk || doneNow || (active && phase == "secure") -> {
                    verifyIcon = PdIcons.ShieldCheck
                    verifyLabel = if (arabic) "موثّقة · SHA-256" else "Verified · SHA-256"
                    verifyColor = tokens.emerald
                    verifyBg = SolidColor(tokens.emeraldSurface)
                    verifyBorder = tokens.emeraldBorder
                }
                else -> {
                    verifyIcon = PdIcons.Shield
                    verifyLabel = if (arabic) "التوثيق: بانتظار التحميل" else "Verify: pending"
                    verifyColor = tokens.textSecondary
                    verifyBg = tokens.card
                    verifyBorder = tokens.cardBorder
                }
            }

            val encIcon: ImageVector
            val encLabel: String
            val encColor: Color
            val encBg: Brush
            val encBorder: Color
            when {
                active && phase == "secure" -> {
                    encIcon = PdIcons.Padlock
                    encLabel = if (arabic) "التشفير: جارٍ التأمين" else "Encrypt: securing"
                    encColor = tokens.accentLookalike
                    encBg = SolidColor(tokens.accentLookalike.copy(alpha = 0.12f))
                    encBorder = tokens.accentLookalike.copy(alpha = 0.30f)
                }
                (onDisk || doneNow) && !plainAtRest -> {
                    encIcon = PdIcons.Padlock
                    encLabel = if (arabic) "مشفّرة محليًا" else "Encrypted"
                    encColor = tokens.emerald
                    encBg = SolidColor(tokens.emeraldSurface)
                    encBorder = tokens.emeraldBorder
                }
                (onDisk || doneNow) && plainAtRest -> {
                    encIcon = PdIcons.AlertCircle
                    encLabel = if (arabic) "بدون تشفير" else "Unencrypted"
                    encColor = tokens.accentLookalike
                    encBg = SolidColor(tokens.accentLookalike.copy(alpha = 0.12f))
                    encBorder = tokens.accentLookalike.copy(alpha = 0.30f)
                }
                else -> {
                    encIcon = PdIcons.Padlock
                    encLabel = if (arabic) "التشفير: بعد التوثيق" else "Encrypt: pending"
                    encColor = tokens.textSecondary
                    encBg = tokens.card
                    encBorder = tokens.cardBorder
                }
            }

            // One pill when the file is both verified and encrypted: two badges saying the same
            // thing twice, one of them with a hash name in it, is what he read as clutter (his
            // twelve design notes, 20 Dec 2026). The SHA-256 word is gone either way: it is the
            // method, not the state.
            val verifiedNow = onDisk || doneNow || (active && phase == "secure")
            val encryptedNow = (onDisk || doneNow) && !plainAtRest
            // The healthy case draws nothing at all. He read the same "verified and encrypted" line
            // on every one of the six cards as clutter (his twelve design notes, 20 Dec 2026), so the
            // section states it once above the list and a card only speaks up when it has something
            // to say: a failure, an unencrypted copy, or a download still in progress.
            if (verifiedNow && encryptedNow && !active) {
                Unit
            } else {
                DbSecurityPill(
                    icon = verifyIcon,
                    label = if (verifyLabel.contains("SHA-256")) {
                        if (arabic) "موثّقة" else "Verified"
                    } else verifyLabel,
                    tint = verifyColor,
                    background = verifyBg,
                    border = verifyBorder,
                    modifier = Modifier.weight(1f),
                )
                DbSecurityPill(
                    icon = encIcon,
                    label = encLabel,
                    tint = encColor,
                    background = encBg,
                    border = encBorder,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        }
        // A copy that is stored without encryption says why, in one line, with the numbers when the
        // reason is space: "Unencrypted" alone left the owner with no way to act on it (main, 19 Dec).
        if ((onDisk || doneNow) && plainAtRest) {
            val why = plainReasonText(plainReason, arabic)
            if (why != null) {
                Spacer(Modifier.height(6.dp))
                Text(why, style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 14f))
            }
        }
    }
}

/**
 * What the note beside a database means for the person reading it.
 *
 * The note is written by the download path and by the in-place migration, and its first word is the
 * reason; a space refusal also carries the bytes it wanted and the bytes it had.
 */
internal fun plainReasonText(reason: String?, arabic: Boolean): String? {
    val r = reason?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
    val head = r.substringBefore(':')
    val parts = r.split(':')
    // Decimal megabytes, like every other size on the page (see FirstRunSetup.mb).
    fun mb(bytes: Long): String = String.format(Locale.US, "%.0f", bytes / 1_000_000.0)
    return when (head) {
        "no_space_for_cipher" -> {
            val free = parts.getOrNull(1)?.toLongOrNull()
            val need = parts.getOrNull(2)?.toLongOrNull()
            if (free != null && need != null) {
                (if (arabic) "محتاجة " else "Needs ") + mb(need) +
                    (if (arabic) " ميجا فارغة للتشفير، والمتاح " else " MB free to encrypt, ") + mb(free) +
                    (if (arabic) " ميجا." else " MB available.")
            } else {
                if (arabic) "المساحة غير كافية للتشفير." else "Not enough space to encrypt."
            }
        }
        "no_space" -> if (arabic) "المساحة غير كافية للتشفير." else "Not enough space to encrypt."
        "no_passphrase" -> if (arabic) "مفتاح التشفير غير متاح على الجهاز." else "The device's encryption key is unavailable."
        "cipher_export_failed" ->
            if (arabic) "فشل التشفير — ستتم المحاولة تلقائيًا في المرة القادمة."
            else "Encryption failed; it will be tried again automatically."
        "cipher_proof_failed" ->
            if (arabic) "لم يتم فتح النسخة المشفَّرة — ستتم المحاولة تلقائيًا في المرة القادمة."
            else "The encrypted copy could not be opened; it will be tried again automatically."
        // The two notes the database itself writes when the swap breaks. Without them the card fell
        // through to the vague line below and said nothing the owner could act on (main, 20 Dec).
        "migration_interrupted" ->
            if (arabic) "انقطع التشفير في المنتصف — ستتم إعادته في التشغيل القادم."
            else "Encryption was interrupted; it will be retried on the next launch."
        "migration_failed" ->
            if (arabic) "فشل التشفير — ستتم إعادته في التشغيل القادم."
            else "Encryption failed; it will be retried on the next launch."
        else -> if (arabic) "ستتم إعادة التشفير تلقائيًا." else "Encryption will be retried automatically."
    }
}

@Composable
private fun DbStopIconButton(
    arabic: Boolean,
    tokens: DdTokens,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    tag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(tokens.brand.copy(alpha = if (tokens.isDark) 0.20f else 0.12f))
            .border(1.dp, tokens.brand.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(
            icon = PdIcons.Stop,
            contentDescription = if (arabic) "إيقاف" else "Stop",
            tint = tokens.brandInk,
            size = iconSize,
        )
    }
}

@Composable
private fun DbActionPill(
    label: String,
    icon: ImageVector,
    tokens: DdTokens,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .clip(shape)
            .background(tokens.brand.copy(alpha = if (tokens.isDark) 0.20f else 0.12f))
            .border(1.dp, tokens.brand.copy(alpha = 0.28f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PdIcon(icon, null, tint = tokens.brandInk, size = 12.dp)
        Text(
            text = label,
            style = ddSt(10.5f, FontWeight.Bold, tokens.brandInk),
            maxLines = 1,
        )
    }
}

@Composable
private fun DbSecurityPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    background: Brush,
    border: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        PdIcon(icon, null, tint = tint, size = 12.dp)
        Text(
            text = label,
            style = ddSt(10f, FontWeight.Bold, tint),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "2026-12-14" as "14 ديسمبر 2026" / "14 Dec 2026". Western digits, month worded by the language. */
internal fun builtDate(iso: String?, arabic: Boolean): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
        if (d == null) iso.take(10) else DateText.format(d.time, "d MMMM yyyy", arabic)
    } catch (_: Exception) {
        iso.take(10)
    }
}

/** "81,191 دواء · 116,244 تفاعل · 281 قاعدة جرعة", with Western digits and proper BiDi isolation. */
internal fun contentsLine(
    meta: DeviceDb.Meta?,
    changing: DeviceDb.Meta?,
    live: Triple<Long, Long, Long>?,
    arabic: Boolean,
    interactionsPresent: Boolean = true,
    dosesPresent: Boolean = true,
    interactionsChosen: Boolean = true,
    dosesChosen: Boolean = true,
): String {
    val products = (meta?.products ?: 0L).takeIf { it > 0L } ?: (live?.first ?: 0L)
    val pairs = (changing?.pairs ?: 0L).takeIf { it > 0L } ?: (live?.second ?: 0L)
    val rules = (changing?.doseRules ?: 0L).takeIf { it > 0L } ?: (live?.third ?: 0L)
    if (products == 0L && pairs == 0L && rules == 0L) return ""
    val p = String.format(Locale.US, "%,d", products)
    val i = String.format(Locale.US, "%,d", pairs)
    val r = String.format(Locale.US, "%,d", rules)
    // A part that is not on the phone is not a zero: "0 interactions" on a phone that never
    // downloaded the pack reads as a fault in the data rather than as a pack that is absent.
    // A pack the person switched off is not a failure and must not read as one: it says it is off by
    // their choice, and the switch that turns it back on sits on the same row in the database list.
    val interactionsText = if (interactionsPresent) {
        if (arabic) rtlRun("$i تفاعل") else "$i interactions"
    } else if (!interactionsChosen) {
        if (arabic) "التداخلات مقفولة باختيارك" else "interactions off by your choice"
    } else {
        if (arabic) "التداخلات غير محمّلة" else "interactions not downloaded"
    }
    val dosesText = if (dosesPresent) {
        if (arabic) rtlRun("$r قاعدة جرعة") else "$r dose rules"
    } else if (!dosesChosen) {
        if (arabic) "الجرعات مقفولة باختيارك" else "dose rules off by your choice"
    } else {
        if (arabic) "الجرعات غير محمّلة" else "dose rules not downloaded"
    }
    return if (arabic) {
        "${rtlRun("$p دواء")} · $interactionsText · $dosesText"
    } else {
        "$p products · $interactionsText · $dosesText"
    }
}

/** A pack size as a person reads it, in decimal units like the store page. */
private fun focusSizeText(bytes: Long): String =
    if (bytes >= 1_000_000L) String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
    else String.format(Locale.US, "%.0f KB", bytes / 1_000.0)

/** What a pack brings, in the terms its version file states. */
private fun focusChangeText(meta: DeviceDb.Meta, arabic: Boolean): String {
    val parts = ArrayList<String>()
    if (meta.products > 0L) parts += (if (arabic) "أدوية " else "products ") + meta.products
    if (meta.pairs > 0L) parts += (if (arabic) "تفاعلات " else "interactions ") + meta.pairs
    if (meta.doseRules > 0L) parts += (if (arabic) "قواعد جرعة " else "dose rules ") + meta.doseRules
    return parts.joinToString(" · ")
}
