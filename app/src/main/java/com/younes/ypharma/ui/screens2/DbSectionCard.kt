package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.CatalogueAutoUpdate
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.ui.components.YpIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * The database's own card on the updates page, under the app's version card.
 *
 * He settled it on 14 Dec: three files, each with its own version and its own date, and any one of
 * them can update on its own without the other two coming down again. So the card is three rows,
 * not one headline: a single date would be a lie about two of the three the moment one of them is
 * newer.
 *
 * Each row shows the file's name, the version on the phone and the date the data was built, and
 * says "not downloaded" when the phone does not have it. The date is the release date - when the
 * data was built, which is what he means by "تاريخها" - never the day the phone happened to fetch
 * it, which says nothing about the data. Everything on the card comes from the version file the
 * phone already stored, so it reads the same with no network at all.
 */
@Composable
internal fun DbSectionCard(
    arabic: Boolean,
    tokens: DdTokens,
    /**
     * A newer build to draw as offered, for the screenshot test. Null in the app: there the offer
     * comes from the version-file check, which needs a network the frames must not depend on.
     */
    previewNewer: DeviceDb.Meta? = null,
    /** A run's per-file state, for the screenshot test. Null in the app: DbRun owns it there. */
    previewParts: Map<DeviceDb.Part, PartProgress>? = null,
    /** When true (e.g. redirected here on startup because DB is missing), automatically fetch remote version/size info. */
    autoCheck: Boolean = false,
    /** Notifies the host screen when local database files change (e.g. Static finished downloading). */
    onDatabaseChanged: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var metas by remember {
        mutableStateOf(DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) })
    }
    var newer by remember {
        mutableStateOf<Map<DeviceDb.Part, DeviceDb.Meta>>(
            if (previewNewer != null) mapOf(DeviceDb.Part.Static to previewNewer) else emptyMap()
        )
    }
    var checking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var leafletUnavailable by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var liveCounts by remember { mutableStateOf(Triple(0L, 0L, 0L)) }

    // Read real row counts from Static (products) and Changing (interactions, dose_rules) off the main thread
    // when v2 signed manifests omit optional count fields.
    LaunchedEffect(metas, DbRun.staticGeneration) {
        liveCounts = withContext(Dispatchers.IO) {
            val sMeta = metas[DeviceDb.Part.Static]
            val cMeta = metas[DeviceDb.Part.Changing]
            val products = sMeta?.products?.takeIf { it > 0L } ?: DeviceDb.productCount(ctx)
            val pairs = cMeta?.pairs?.takeIf { it > 0L }
                ?: sMeta?.pairs?.takeIf { it > 0L }
                ?: DeviceDb.interactionPairCount(ctx)
            val rules = cMeta?.doseRules?.takeIf { it > 0L }
                ?: sMeta?.doseRules?.takeIf { it > 0L }
                ?: DeviceDb.doseRuleCount(ctx)
            Triple(products, pairs, rules)
        }
    }

    // The download itself belongs to the process (DbRun), not to this card: the search screen's bar
    // watches the same job, and this card is where it is started from now on (14 Dec: the prompt's
    // button navigates here instead of downloading in place).
    val downloading = DbRun.stage == DbStage.Downloading

    fun reload() {
        scope.launch {
            metas = withContext(Dispatchers.IO) {
                DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) }
            }
            onDatabaseChanged()
        }
    }

    // Re-read installed versions whenever any database file finishes or a transfer settles.
    LaunchedEffect(DbRun.stage, DbRun.staticGeneration, DbRun.anyGeneration) {
        if (DbRun.staticGeneration > 0 || DbRun.anyGeneration > 0) {
            reload()
        }
        when (DbRun.stage) {
            DbStage.Ready -> {
                reload()
                newer = newer.filterKeys { p -> DbRun.progressOf(p)?.stage != PartStage.Done }
                message = if (arabic) "تم التحميل والتحقق." else "Downloaded and verified."
            }
            DbStage.Stopped -> {
                reload()
                message = if (arabic) "تم إيقاف التحميل. الملفات التي اكتملت محفوظة."
                    else "Download stopped. Completed files were kept."
            }
            DbStage.NoSpace -> {
                reload()
                message = if (arabic) "المساحة غير كافية." else "Not enough free space."
            }
            DbStage.BadFile -> {
                reload()
                message = if (arabic) "فشل التحقق من الملف. النسخة الحالية لم تتغير."
                    else "File check failed. The current copy is unchanged."
            }
            DbStage.Failed -> {
                reload()
                message = if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
            }
            DbStage.Untrusted -> {
                reload()
                message = if (arabic) "تعذر التأكد أن الملف من عندنا. النسخة الحالية لم تتغير."
                    else "The file could not be verified as ours. The copy on the phone is unchanged."
            }
            else -> Unit
        }
    }

    fun download(parts: List<DeviceDb.Part>) {
        if (downloading || parts.isEmpty()) return
        message = null
        DbRun.start(ctx, parts)
    }

    fun check(thenDownload: Boolean = false) {
        if (checking || downloading) return
        checking = true
        failed = false
        message = null
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                val out = LinkedHashMap<DeviceDb.Part, DeviceDb.Meta>()
                var coreFailed = false
                var optLeafletFailed = false
                for (p in DeviceDb.Part.values()) {
                    when (val r = DeviceDb.check(ctx, p)) {
                        is DeviceDb.Check.Newer -> out[p] = r.meta
                        DeviceDb.Check.UpToDate -> Unit
                        DeviceDb.Check.Failed -> if (p.optional) optLeafletFailed = true else coreFailed = true
                    }
                }
                Triple(out, coreFailed, optLeafletFailed)
            }
            newer = found.first
            failed = found.second
            leafletUnavailable = found.third
            checking = false
            if (found.first.isEmpty() && !found.second) {
                message = if (found.third) {
                    if (arabic) "الملفات الأساسية محدّثة (حزمة النشرات الاختيارية غير منشورة حالياً)."
                    else "Core files are up to date (optional leaflet pack is not published yet)."
                } else {
                    if (arabic) "أنت على أحدث نسخة من الملفات الثلاثة." else "All three files are up to date."
                }
            }
            if (thenDownload) {
                val need = DeviceDb.Part.values().filter {
                    found.first.containsKey(it) || (!it.optional && !DeviceDb.hasDatabase(ctx, it))
                }
                if (need.isNotEmpty()) download(need)
            }
        }
    }

    LaunchedEffect(autoCheck) {
        if (autoCheck && previewNewer == null && previewParts == null && !downloading && !checking) {
            check(thenDownload = false)
        }
    }

    val installed = metas[DeviceDb.Part.Static]
    val staticOnDisk = DeviceDb.hasDatabase(ctx, DeviceDb.Part.Static)
    val installedVersion = installed?.version ?: DeviceDb.storedVersion(ctx, DeviceDb.Part.Static)
    val coreParts = DeviceDb.Part.values().filter { !it.optional }
    val anyMissing = coreParts.any { !DeviceDb.hasDatabase(ctx, it) }
    val nothing = coreParts.none { DeviceDb.hasDatabase(ctx, it) }
    val stateText = when {
        newer.isNotEmpty() -> if (arabic) "تحديث متاح" else "Update available"
        !anyMissing -> if (arabic) "محدّثة" else "Up to date"
        // Nothing on the phone at all is a different state from one file missing, and the pill
        // should say which: "Incomplete" on a fresh install reads as if something went wrong.
        nothing -> if (arabic) "غير محمّلة" else "Not downloaded"
        else -> if (arabic) "غير مكتملة" else "Incomplete"
    }

    DdCard(tokens = tokens, radius = 24.dp, watermark = { DdWatermark(YpIcons.Clipboard, tokens.brand.copy(alpha = 0.12f)) }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "قاعدة البيانات" else "Database",
                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                )
                Spacer(Modifier.height(4.dp))
                val headlineText = when {
                    installedVersion > 0L -> "v$installedVersion"
                    staticOnDisk -> if (arabic) "مثبّتة (الإصدار غير معروف)" else "Installed (version unknown)"
                    else -> if (arabic) "لم يتم تنزيلها" else "Not downloaded yet"
                }
                DdLatin(
                    headlineText,
                    tokens,
                    size = 18f,
                    weight = FontWeight.ExtraBold,
                    color = if (installedVersion > 0L || staticOnDisk) tokens.brandInk else tokens.textSecondary,
                )
                val builtLabel = builtDate(installed?.built, arabic)
                val staticRemote = newer[DeviceDb.Part.Static]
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
            DdPill(
                text = stateText,
                background = when {
                    newer.isNotEmpty() -> tokens.accentLookalike.copy(alpha = 0.14f)
                    !anyMissing -> tokens.emeraldSurface
                    else -> tokens.recessed
                },
                foreground = when {
                    newer.isNotEmpty() -> tokens.accentLookalike
                    !anyMissing -> tokens.emerald
                    else -> tokens.textSecondary
                },
                border = when {
                    newer.isNotEmpty() -> tokens.accentLookalike.copy(alpha = 0.30f)
                    !anyMissing -> tokens.emeraldBorder
                    else -> tokens.recessedBorder
                },
            )
        }

        Spacer(Modifier.height(10.dp))
        DdDivider(tokens)

        for (part in DeviceDb.Part.values()) {
            val onPhone = metas[part]
            val onDisk = DeviceDb.hasDatabase(ctx, part)
            val next = newer[part]
            val own = previewParts?.get(part) ?: DbRun.progressOf(part)
            val active = own?.stage == PartStage.Active
            // What the row costs before it starts: the compressed size its own version file states,
            // which is also the unit its progress counts in.
            val quoted = (next ?: onPhone)?.bytes ?: 0L
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (arabic) part.labelAr else part.labelEn,
                        style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        when {
                            onPhone != null -> {
                                Text(
                                    if (arabic) "الإصدار" else "Version",
                                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                )
                                DdLatin(onPhone.version.toString(), tokens, size = 11f, weight = FontWeight.Bold, color = tokens.textPrimary)
                                builtDate(onPhone.built, arabic)?.let { d ->
                                    Text(
                                        "· $d",
                                        style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                                    )
                                }
                            }
                            // The file is on the phone but its version file is gone: say that, rather
                            // than claim the file is missing, which is what "not downloaded" said.
                            onDisk -> Text(
                                if (arabic) "الملف موجود، الإصدار غير معروف" else "On the phone, version unknown",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                            part.optional && leafletUnavailable -> Text(
                                if (arabic) "اختياري · غير منشور حالياً" else "Optional · not published yet",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                            part.optional -> Text(
                                if (arabic) "اختياري · لم يتم تنزيله" else "Optional · not downloaded",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                            else -> Text(
                                if (arabic) "لم يتم تنزيلها" else "Not downloaded",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                        }
                        if (quoted > 0L) Text(
                            "· " + mb(quoted, arabic),
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                        )
                    }
                    if (active) {
                        val t = own.total.takeIf { it > 0L } ?: quoted
                        val fraction = if (t > 0L) (own.done.toFloat() / t).coerceIn(0f, 1f) else 0f
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = tokens.brand,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            progressLine(fraction, t, arabic),
                            style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                when {
                    // The stop control belongs to the file that is actually transferring; the two
                    // queued behind it have not started and say so.
                    active -> DbRowChip(
                        text = if (arabic) "إيقاف" else "Stop",
                        tokens = tokens,
                        onClick = { DbRun.stop(part) },
                    )
                    own?.stage == PartStage.Stopped -> DbRowChip(
                        text = if (arabic) "تحميل" else "Download",
                        tokens = tokens,
                        onClick = { download(listOf(part)) },
                    )
                    own?.stage == PartStage.Waiting && DbRun.running -> Text(
                        if (arabic) "في الانتظار" else "Waiting",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                    )
                    own?.stage == PartStage.Failed -> Text(
                        if (arabic) "فشل" else "Failed",
                        style = ddSt(10.5f, FontWeight.Bold, tokens.accentLookalike),
                    )
                    // Each file updates on its own: this chip fetches this one file, whatever the
                    // other two are doing (owner's instruction, 15 Dec 2026).
                    next != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "جديد: v${next.version}" else "New: v${next.version}",
                            style = ddSt(10.5f, FontWeight.Bold, tokens.accentLookalike),
                        )
                        Spacer(Modifier.width(6.dp))
                        DbRowChip(
                            text = if (arabic) "تحميل" else "Download",
                            tokens = tokens,
                            onClick = { download(listOf(part)) },
                        )
                    }
                    onPhone != null -> Text(
                        if (arabic) "محدّثة" else "Up to date",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.emerald),
                    )
                    else -> Unit
                }
            }
        }

        // 1.0.1270 could not make the encrypted copy on his phone, and the download failed with no
        // sign of why. It now lands anyway, and this line is where that shows.
        val plainAtRest = DeviceDb.Part.values().any { DeviceDb.plainAtRest(ctx, it) != null }
        if (plainAtRest) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (arabic) "النسخة محفوظة على هذا الهاتف بدون تشفير."
                else "Stored on this phone without encryption.",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            contentsLine(metas[DeviceDb.Part.Static], metas[DeviceDb.Part.Changing], liveCounts, arabic).ifEmpty {
                if (arabic) "لم تُنزَّل قاعدة البيانات بعد. نزّلها من هنا للبحث وحساب الجرعات بدون إنترنت."
                else "Not downloaded yet. Download the database here for offline search and dose calculation."
            },
            style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
        )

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

        // What the app itself updated, and when. The check runs at launch and the download waits for
        // the user's yes, so this is the record he asked for on 16 Dec: which file, which version,
        // what day. Read from the phone alone, so it reads the same with no network.
        val lastAuto = CatalogueAutoUpdate.lastUpdate(ctx)
        if (lastAuto != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                (if (arabic) "تحديث تلقائي: " else "Automatic update: ") +
                    (if (arabic) lastAuto.part.labelAr else lastAuto.part.labelEn) +
                    " · v" + lastAuto.version + " · " +
                    com.younes.ypharma.DateText.format(lastAuto.atMillis, "d MMMM yyyy", arabic),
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

        Spacer(Modifier.height(12.dp))
        DdPrimaryButton(
            label = when {
                // At 100% the work is not done: the sealed file is checked, opened and decompressed,
                // then copied into its encrypted form. Naming the phase is what stops the screen
                // looking frozen (his report, 16 Dec).
                downloading -> when (DbRun.phase) {
                    "unpack" -> if (arabic) "جارٍ التحقق من الملف وفتحه…" else "Checking and opening the file…"
                    "secure" -> if (arabic) "جارٍ تأمين النسخة على الهاتف…" else "Securing the copy on the phone…"
                    else -> if (arabic) "جارٍ التحميل…" else "Downloading…"
                }
                anyMissing -> if (arabic) "تحميل قاعدة البيانات" else "Download the database"
                newer.isNotEmpty() -> if (arabic) "تحميل التحديث" else "Download update"
                else -> if (arabic) "تحقق من تحديث القاعدة" else "Check for database update"
            },
            tokens = tokens,
            onClick = {
                val need = DeviceDb.Part.values().filter {
                    newer.containsKey(it) || (!it.optional && !DeviceDb.hasDatabase(ctx, it))
                }
                if (need.isNotEmpty()) download(need) else check(thenDownload = false)
            },
            icon = YpIcons.Refresh,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** "2026-12-14" as "14 ديسمبر 2026" / "14 Dec 2026". Western digits, month worded by the language. */
internal fun builtDate(iso: String?, arabic: Boolean): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso.take(10))
        if (d == null) iso.take(10) else com.younes.ypharma.DateText.format(d.time, "d MMMM yyyy", arabic)
    } catch (_: Exception) {
        iso.take(10)
    }
}

/**
 * "81,191 دواء · 116,244 تفاعل · 281 قاعدة جرعة", with Western digits and grouped thousands.
 *
 * The counts belong to the static file for products and to the changing file for interactions and
 * dose rules, so this line describes the pair together; it is empty when neither is on the phone,
 * which is when the card shows the sentence about the first download instead.
 */
internal fun contentsLine(meta: DeviceDb.Meta?, changing: DeviceDb.Meta?, live: Triple<Long, Long, Long>?, arabic: Boolean): String {
    // The counts belong to different files: products to the static one, interactions and dose rules
    // to the changing one. Reading a single meta printed "81,191 products · 0 interactions · 0 dose
    // rules" on a phone whose changing file was perfectly good (his report, 15 Dec), because the
    // static version file carries no such fields. When a version file states no count, the numbers
    // come from the databases themselves, so the line describes what the phone actually holds.
    val products = (meta?.products ?: 0L).takeIf { it > 0L } ?: (live?.first ?: 0L)
    val pairs = (changing?.pairs ?: 0L).takeIf { it > 0L } ?: (live?.second ?: 0L)
    val rules = (changing?.doseRules ?: 0L).takeIf { it > 0L } ?: (live?.third ?: 0L)
    if (products == 0L && pairs == 0L && rules == 0L) return ""
    val p = String.format(Locale.US, "%,d", products)
    val i = String.format(Locale.US, "%,d", pairs)
    val r = String.format(Locale.US, "%,d", rules)
    return if (arabic) "\u200F$p دواء · $i تفاعل · $r قاعدة جرعة"
    else "$p products · $i interactions · $r dose rules"
}

/** A small pill inside a row: the stop control, and the download that follows a stop. */
@Composable
private fun DbRowChip(text: String, tokens: DdTokens, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Text(
        text,
        style = ddSt(10.5f, FontWeight.Bold, tokens.brandInk),
        modifier = Modifier
            .clip(shape)
            .background(tokens.brand.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
