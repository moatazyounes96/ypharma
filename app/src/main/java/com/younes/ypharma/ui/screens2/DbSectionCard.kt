package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var onFile by remember { mutableStateOf<DeviceDb.Part?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun reload() {
        metas = DeviceDb.Part.values().associateWith { DeviceDb.storedMeta(ctx, it) }
    }

    fun missing(): List<DeviceDb.Part> = DeviceDb.Part.values().filter { metas[it] == null }

    fun download(parts: List<DeviceDb.Part>) {
        if (downloading || parts.isEmpty()) return
        downloading = true
        progress = 0f
        message = null
        scope.launch {
            val results = withContext(Dispatchers.IO) {
                DeviceDb.syncAll(
                    ctx = ctx,
                    parts = parts,
                    onPart = { _, _, p -> onFile = p; progress = 0f },
                    onProgress = { _, d, t -> if (t > 0) progress = (d.toFloat() / t).coerceIn(0f, 1f) },
                )
            }
            val bad = results.firstOrNull { it.download != null && it.download !is DeviceDb.Download.Ready }
            message = when (bad?.download) {
                DeviceDb.Download.NoSpace -> if (arabic) "المساحة غير كافية." else "Not enough free space."
                DeviceDb.Download.HashMismatch -> if (arabic) "فشل التحقق من الملف. النسخة الحالية لم تتغير." else "File check failed. The current copy is unchanged."
                DeviceDb.Download.NotOurFile -> if (arabic) "أحد الملفات ليس قاعدة بيانات صالحة." else "One of the files is not a valid database."
                DeviceDb.Download.Failed -> if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
                else -> if (arabic) "تم التحميل والتحقق." else "Downloaded and verified."
            }
            reload()
            newer = emptyMap()
            downloading = false
            onFile = null
        }
    }

    fun check(thenDownload: Boolean = false) {
        if (checking || downloading) return
        checking = true
        failed = false
        message = null
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                val out = LinkedHashMap<DeviceDb.Part, DeviceDb.Meta>()
                var anyFailed = false
                for (p in DeviceDb.Part.values()) {
                    when (val r = DeviceDb.check(ctx, p)) {
                        is DeviceDb.Check.Newer -> out[p] = r.meta
                        DeviceDb.Check.UpToDate -> Unit
                        DeviceDb.Check.Failed -> anyFailed = true
                    }
                }
                out to anyFailed
            }
            newer = found.first
            failed = found.second
            checking = false
            if (found.first.isEmpty() && !found.second) {
                message = if (arabic) "أنت على أحدث نسخة من الملفات الثلاثة." else "All three files are up to date."
            }
            if (thenDownload) {
                val need = DeviceDb.Part.values().filter { found.first.containsKey(it) || metas[it] == null }
                if (need.isNotEmpty()) download(need)
            }
        }
    }

    val installed = metas[DeviceDb.Part.Static]
    val anyMissing = DeviceDb.Part.values().any { metas[it] == null }
    val nothing = DeviceDb.Part.values().all { metas[it] == null }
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
                DdLatin(
                    // The headline is the date of the file search reads, because that is the one
                    // whose freshness a pharmacist is judging; the other two have their own rows.
                    builtDate(installed?.built, arabic) ?: if (arabic) "لم يتم تنزيلها" else "Not downloaded yet",
                    tokens,
                    size = 18f,
                    weight = FontWeight.ExtraBold,
                    color = if (installed != null) tokens.brandInk else tokens.textSecondary,
                )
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
            val next = newer[part]
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (arabic) part.labelAr else part.labelEn,
                        style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (onPhone != null) {
                            Text(
                                if (arabic) "الإصدار" else "Version",
                                style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                            )
                            DdLatin(onPhone.version.toString(), tokens, size = 11f, weight = FontWeight.Bold, color = tokens.textPrimary)
                            Text(
                                "· " + (builtDate(onPhone.built, arabic) ?: ""),
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                        } else {
                            Text(
                                if (arabic) "لم يتم تنزيلها" else "Not downloaded",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                            )
                        }
                    }
                }
                when {
                    next != null -> Text(
                        if (arabic) "جديد: " + (builtDate(next.built, arabic) ?: next.version.toString())
                        else "New: " + (builtDate(next.built, arabic) ?: next.version.toString()),
                        style = ddSt(10.5f, FontWeight.Bold, tokens.accentLookalike),
                    )
                    onPhone != null -> Text(
                        if (arabic) "محدّثة" else "Up to date",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.emerald),
                    )
                    else -> Unit
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            contentsLine(installed, arabic).ifEmpty {
                if (arabic) "تُنزَّل عند أول بحث بعد تسجيل الدخول، ثم تعمل بدون إنترنت."
                else "It downloads the first time you open search after signing in, then works without internet."
            },
            style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
        )

        if (downloading) {
            Spacer(Modifier.height(8.dp))
            Text(
                onFile?.let {
                    (if (arabic) "جارٍ تحميل " else "Downloading ") + (if (arabic) it.labelAr else it.labelEn)
                } ?: if (arabic) "جارٍ التحميل…" else "Downloading…",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
            )
            if (progress > 0f && progress < 1f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    color = tokens.brand,
                )
            }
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

        Spacer(Modifier.height(12.dp))
        DdPrimaryButton(
            label = when {
                downloading -> if (arabic) "جارٍ التحميل…" else "Downloading…"
                anyMissing -> if (arabic) "تحميل قاعدة البيانات" else "Download the database"
                newer.isNotEmpty() -> if (arabic) "تحميل التحديث" else "Download update"
                else -> if (arabic) "تحقق من تحديث القاعدة" else "Check for database update"
            },
            tokens = tokens,
            onClick = {
                val need = DeviceDb.Part.values().filter { newer.containsKey(it) || metas[it] == null }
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
internal fun contentsLine(meta: DeviceDb.Meta?, arabic: Boolean): String {
    if (meta == null) return ""
    val products = String.format(Locale.US, "%,d", meta.products)
    val pairs = String.format(Locale.US, "%,d", meta.pairs)
    val rules = String.format(Locale.US, "%,d", meta.doseRules)
    return if (arabic) "\u200F$products دواء · $pairs تفاعل · $rules قاعدة جرعة"
    else "$products products · $pairs interactions · $rules dose rules"
}
