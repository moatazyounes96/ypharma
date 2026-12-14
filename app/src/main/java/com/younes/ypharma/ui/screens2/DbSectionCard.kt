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
 * He asked for it in the same message as the download: the updates page should show the database,
 * its version and its date. So this card shows the copy on the phone first (version, release date,
 * how much is in it), and only then offers a newer one, which keeps it useful with no network at
 * all: the date and the counts come from the version file the phone already stored.
 *
 * Two dates exist and only one of them belongs here. The release date is when the data was built,
 * which is what he means by "تاريخها"; the day the phone happened to download it says nothing
 * about the data. The card shows the release date and nothing else.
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
    var meta by remember { mutableStateOf(DeviceDb.storedMeta(ctx)) }
    var newer by remember { mutableStateOf<DeviceDb.Meta?>(previewNewer) }
    var checking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }

    fun download(m: DeviceDb.Meta) {
        if (downloading) return
        downloading = true
        progress = 0f
        message = null
        scope.launch {
            when (val r = withContext(Dispatchers.IO) {
                DeviceDb.download(ctx, m, onProgress = { d, t ->
                    if (t > 0) progress = (d.toFloat() / t).coerceIn(0f, 1f)
                })
            }) {
                is DeviceDb.Download.Ready -> {
                    meta = DeviceDb.storedMeta(ctx)
                    newer = null
                    message = if (arabic) "تم التحميل والتحقق." else "Downloaded and verified."
                }
                DeviceDb.Download.NoSpace -> message = if (arabic) "المساحة غير كافية." else "Not enough free space."
                DeviceDb.Download.HashMismatch -> message = if (arabic) "فشل التحقق من الملف. النسخة الحالية لم تتغير." else "File check failed. The current copy is unchanged."
                DeviceDb.Download.NotOurFile -> message = if (arabic) "الملف ليس قاعدة بيانات صالحة." else "That file is not a valid database."
                DeviceDb.Download.Failed -> message = if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
            }
            downloading = false
        }
    }

    fun check(thenDownload: Boolean = false) {
        if (checking || downloading) return
        checking = true
        failed = false
        message = null
        scope.launch {
            when (val r = withContext(Dispatchers.IO) { DeviceDb.check(ctx) }) {
                is DeviceDb.Check.Newer -> {
                    newer = r.meta
                    if (thenDownload) download(r.meta)
                }
                DeviceDb.Check.UpToDate -> { newer = null; message = if (arabic) "أنت على أحدث قاعدة بيانات." else "You are on the latest database." }
                DeviceDb.Check.Failed -> failed = true
            }
            checking = false
        }
    }

    val installed = meta
    val dateText = builtDate(installed?.built, arabic)
    val stateText = when {
        newer != null -> if (arabic) "تحديث متاح" else "Update available"
        installed != null -> if (arabic) "محدّثة" else "Up to date"
        else -> if (arabic) "غير محمّلة" else "Not downloaded"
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
                    dateText ?: if (arabic) "لم يتم تنزيلها" else "Not downloaded yet",
                    tokens,
                    size = 18f,
                    weight = FontWeight.ExtraBold,
                    color = if (installed != null) tokens.brandInk else tokens.textSecondary,
                )
            }
            DdPill(
                text = stateText,
                background = when {
                    newer != null -> tokens.accentLookalike.copy(alpha = 0.14f)
                    installed != null -> tokens.emeraldSurface
                    else -> tokens.recessed
                },
                foreground = when {
                    newer != null -> tokens.accentLookalike
                    installed != null -> tokens.emerald
                    else -> tokens.textSecondary
                },
                border = when {
                    newer != null -> tokens.accentLookalike.copy(alpha = 0.30f)
                    installed != null -> tokens.emeraldBorder
                    else -> tokens.recessedBorder
                },
            )
        }

        Spacer(Modifier.height(10.dp))
        DdDivider(tokens)
        Spacer(Modifier.height(10.dp))

        if (installed != null) {
            // The version number and the counts are Latin runs in both languages: 2026121401 is a
            // build id, and a pharmacist reading Arabic still matches it against a release note.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (arabic) "الإصدار" else "Version",
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                )
                DdLatin(installed.version.toString(), tokens, size = 12f, weight = FontWeight.Bold, color = tokens.textPrimary)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                contentsLine(installed, arabic),
                style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
            )
        } else {
            Text(
                if (arabic) "تُنزَّل عند أول بحث بعد تسجيل الدخول، ثم تعمل بدون إنترنت."
                else "It downloads the first time you open search after signing in.",
                style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
            )
        }

        val n = newer
        if (n != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                (if (arabic) "إصدار جديد: " else "New release: ") + (builtDate(n.built, arabic) ?: n.version.toString()),
                style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
            )
        }

        if (downloading && progress > 0f && progress < 1f) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                color = tokens.brand,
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

        Spacer(Modifier.height(12.dp))
        DdPrimaryButton(
            label = when {
                downloading -> if (arabic) "جارٍ التحميل…" else "Downloading…"
                n != null -> if (arabic) "تحميل التحديث" else "Download update"
                // Nothing on the phone yet: the useful action is the download, not a check that
                // answers "there is one, tap again".
                installed == null -> if (arabic) "تحميل قاعدة البيانات" else "Download the database"
                else -> if (arabic) "تحقق من تحديث القاعدة" else "Check for database update"
            },
            tokens = tokens,
            onClick = { val m = n; if (m != null) download(m) else check(thenDownload = installed == null) },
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

/** "81,191 دواء · 116,244 تفاعل · 281 قاعدة جرعة", with Western digits and grouped thousands. */
internal fun contentsLine(meta: DeviceDb.Meta, arabic: Boolean): String {
    val products = String.format(Locale.US, "%,d", meta.products)
    val pairs = String.format(Locale.US, "%,d", meta.pairs)
    val rules = String.format(Locale.US, "%,d", meta.doseRules)
    return if (arabic) "\u200F$products دواء · $pairs تفاعل · $rules قاعدة جرعة"
    else "$products products · $pairs interactions · $rules dose rules"
}
