package com.younes.ypharma.ui.screens2

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.ar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The catalogue database, arriving while the user searches.
 *
 * He asked for it on 14 Dec: the database downloads the first time the search screen opens after
 * login, and is treated like an app update. Two rules follow from the screen it lives on:
 *
 * 1. **It never blocks a search.** The shipped bundle answers every keystroke until the database is
 *    ready, so the bar is an offer, not a gate. Nothing here puts the field behind a spinner.
 * 2. **On mobile data it asks.** Wi-Fi starts on its own; on a metered connection the bar shows the
 *    59.5 MiB and waits for a tap. A download nobody agreed to is the fastest way to lose a user on
 *    a prepaid plan.
 *
 * A failed check is silent (the user is mid-search and did not ask for anything), while a failed
 * download says so once and offers a retry, because by then they have tapped.
 */
internal enum class DbStage { Idle, Checking, Available, Downloading, Ready, Failed, NoSpace, BadFile }

/**
 * One download for the whole process.
 *
 * He split the two roles on 14 Dec: the button that starts a download lives on the updates page's
 * database card, and the progress bar stays on the search screen, because that is where he will be
 * looking. That only works if the job belongs to the process rather than to a screen, so it lives
 * here, with its own scope: leaving the updates page, or coming back to search, must not cancel a
 * 300 MiB file half way or hide its progress.
 */
internal object DbRun {
    // Not a composition scope: the download outlives whichever screen started it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var stage by mutableStateOf(DbStage.Idle)
    var meta by mutableStateOf<DeviceDb.Meta?>(null)
    var done by mutableStateOf(0L)
    var total by mutableStateOf(0L)
    var part by mutableStateOf<DeviceDb.Part?>(null)
    var partIndex by mutableStateOf(0)
    var partCount by mutableStateOf(0)
    var running by mutableStateOf(false)

    /** Starts [parts] in the order given, unless a download is already running. */
    fun start(ctx: Context, parts: List<DeviceDb.Part>) {
        if (running || parts.isEmpty()) return
        running = true
        stage = DbStage.Downloading
        done = 0L
        total = 0L
        partIndex = 0
        partCount = parts.size
        part = parts.first()
        val app = ctx.applicationContext
        scope.launch {
            val results = DeviceDb.syncAll(
                ctx = app,
                parts = parts,
                onPart = { i, n, p ->
                    part = p
                    partIndex = i
                    partCount = n
                    done = 0L
                    total = 0L
                },
                onProgress = { _, d, t ->
                    done = d
                    if (t > 0) total = t
                },
            )
            val failed = results.firstOrNull {
                val d = it.download
                d != null && d !is DeviceDb.Download.Ready
            }
            stage = when (failed?.download) {
                DeviceDb.Download.NoSpace -> DbStage.NoSpace
                DeviceDb.Download.HashMismatch, DeviceDb.Download.NotOurFile -> DbStage.BadFile
                DeviceDb.Download.Failed -> DbStage.Failed
                else -> DbStage.Ready
            }
            running = false
        }
    }
}

@Stable
internal class DbUpdateHandle(
    private val ctx: Context,
    private val scope: kotlinx.coroutines.CoroutineScope,
) {
    // Reads, not copies: the job runs in DbRun, so a download started on the updates page shows on
    // this screen's bar the moment the user comes back to it.
    val stage: DbStage get() = DbRun.stage
    val meta: DeviceDb.Meta? get() = DbRun.meta
    val done: Long get() = DbRun.done
    val total: Long get() = DbRun.total
    val part: DeviceDb.Part? get() = DbRun.part
    val partIndex: Int get() = DbRun.partIndex
    val partCount: Int get() = DbRun.partCount

    /**
     * True once the static file is on the phone. That is the one search cannot work without: the
     * other two make it richer, this one makes it exist.
     */
    val ready: Boolean get() = DeviceDb.hasDatabase(ctx, DeviceDb.Part.Static)

    /** The files this run still has to fetch, in the order it will take them. */
    private var pending: List<DeviceDb.Part> = emptyList()
    private var running = false

    /** Called once when the screen first composes. Cheap, quiet, and never throws. */
    fun begin() {
        if (running || DbRun.stage == DbStage.Downloading) return
        running = true
        scope.launch {
            // Three small requests, one per file, each independent: one file failing its check says
            // nothing about the other two, and never touches what is already on the phone.
            val needed = ArrayList<DeviceDb.Part>(3)
            var bytes = 0L
            for (p in DeviceDb.Part.values()) {
                when (val r = DeviceDb.check(ctx, p)) {
                    is DeviceDb.Check.Newer -> {
                        needed.add(p)
                        bytes += r.meta.bytes
                    }
                    DeviceDb.Check.UpToDate -> Unit
                    DeviceDb.Check.Failed -> Unit
                }
            }
            pending = needed
            if (needed.isEmpty()) {
                DbRun.stage = DbStage.Idle
                return@launch
            }
            DbRun.meta = DeviceDb.storedMeta(ctx, needed.first())
            DbRun.total = bytes
            // A copy is already here for some of them: never in the way of the screen.
            if (onWifi(ctx)) start() else DbRun.stage = DbStage.Available
        }
    }

    /** The tap on a metered connection, and the same entry the updates page uses. */
    fun start() {
        if (DbRun.stage == DbStage.Downloading) return
        val parts = if (pending.isEmpty()) listOf(DeviceDb.Part.Static) else pending
        DbRun.start(ctx, parts)
    }

    fun retry() {
        running = false
        DbRun.stage = DbStage.Idle
        begin()
    }

    fun dismiss() {
        DbRun.stage = DbStage.Idle
    }
}

/** One check per app run: leaving search and coming back must not re-ask the server. */
private object DbUpdateSession {
    @Volatile
    var checked: Boolean = false
}

@Composable
internal fun rememberDbUpdate(arabic: Boolean): DbUpdateHandle {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val handle = remember { DbUpdateHandle(ctx.applicationContext, scope) }
    LaunchedEffect(Unit) {
        // He asked for this after login. A guest keeps the shipped bundle and is never asked.
        if (AuthStore.signedInId == null) return@LaunchedEffect
        if (DbUpdateSession.checked) {
            // Still show a copy that landed earlier in this run.
            if (handle.ready) handle.begin()
            return@LaunchedEffect
        }
        DbUpdateSession.checked = true
        handle.begin()
    }
    return handle
}

/**
 * The bar under the search field. Hidden unless there is something to say.
 *
 * It sits below the field and above the suggestions so it never covers a result, and it is the same
 * rounded shape as the field so it reads as part of the search area rather than as a banner.
 */
@Composable
internal fun DbUpdateBar(handle: DbUpdateHandle, arabic: Boolean) {
    DbUpdateBar(
        stage = handle.stage,
        meta = handle.meta,
        done = handle.done,
        total = handle.total,
        arabic = arabic,
        part = handle.part,
        partIndex = handle.partIndex,
        partCount = handle.partCount,
        onStart = { handle.start() },
        onRetry = { handle.retry() },
    )
}

/**
 * The bar itself, as plain state.
 *
 * It takes values rather than the handle so a screenshot test can draw every state it has without a
 * network, a database or a signed-in account: the states are what he reviews, and a state that can
 * only be reached by downloading 59.5 MiB is a state nobody looks at.
 */
@Composable
internal fun DbUpdateBar(
    stage: DbStage,
    meta: DeviceDb.Meta?,
    done: Long,
    total: Long,
    arabic: Boolean,
    part: DeviceDb.Part? = null,
    partIndex: Int = 0,
    partCount: Int = 0,
    onStart: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val theme = LocalAppTheme.current
    // Ink that survives the accent underneath it: the light palette's accent is a dark red and takes
    // white, the dark palette's is a light pink and takes near-black.
    val onAccent = if (theme.accent.luminance() > 0.55f) androidx.compose.ui.graphics.Color(0xFF1A1A1A)
    else androidx.compose.ui.graphics.Color.White
    // The size quoted is the file being fetched, or the whole set while nothing is running yet.
    val sizeText = mb(if (total > 0L) total else (meta?.bytes ?: 0L), arabic)
    val partName = part?.let { if (arabic) it.labelAr else it.labelEn }
    val partOf = if (partCount > 1 && partName != null) {
        if (arabic) " ($partIndex من $partCount)" else " ($partIndex of $partCount)"
    } else ""

    // Not String?: the `?: return` below already proves it is not null, and an explicit nullable
    // type on the left of the declaration would keep it nullable and fail to compile at Text().
    val message: String = when (stage) {
        DbStage.Idle, DbStage.Checking -> null
        DbStage.Available -> if (arabic) "تحميل قاعدة البيانات ($sizeText) على بياناتك؟"
        else "Download the database ($sizeText) on mobile data?"
        // The bar names the file it is on: three files, taken one at a time, and the first is the one
        // that makes search work at all.
        DbStage.Downloading -> (if (arabic) "جارٍ تحميل " else "Downloading ") +
            (partName ?: (if (arabic) "قاعدة البيانات" else "the database")) + partOf
        DbStage.Ready -> if (arabic) "قاعدة البيانات جاهزة، البحث أسرع وأكمل" else "Database ready, search is complete offline"
        DbStage.Failed -> if (arabic) "تعذر تحميل قاعدة البيانات. البحث شغال بالنسخة الحالية."
        else "The database did not download. Search still works on the copy in the app."
        DbStage.NoSpace -> if (arabic) "المساحة غير كافية لتحميل قاعدة البيانات." else "Not enough space for the database."
        DbStage.BadFile -> if (arabic) "الملف الذي وصل لا يصلح. النسخة الحالية زي ما هي."
        else "The file that arrived was not valid. The current copy is untouched."
    } ?: return

    val action: String? = when (stage) {
        DbStage.Available -> if (arabic) "تحميل" else "Download"
        DbStage.Failed, DbStage.NoSpace, DbStage.BadFile -> if (arabic) "إعادة المحاولة" else "Retry"
        else -> null
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(com.younes.ypharma.ui.theme.YpRadius.Input))
            .background(if (theme.isDark) theme.bgCard else androidx.compose.ui.graphics.Color.White)
            .padding(horizontal = YpSpace.S14, vertical = 10.dp)
            .testTag("db-update-bar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(
                message,
                style = if (arabic) YpType.Body.ar().copy(color = theme.textMain)
                else YpType.Body.copy(color = theme.textMain),
                fontWeight = FontWeight.Medium,
            )
            if (stage == DbStage.Downloading) {
                val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = theme.accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    // One convention for the percent in both languages: attached to the number, as
                    // the app already writes it everywhere else. The whole line is one isolated run
                    // and the number and its unit are joined by a non-breaking space, because two
                    // isolates on one line - the line's and the measure's - is what lost the space
                    // between 59.5 and ميجابايت: the boundary between them swallowed it.
                    progressLine(fraction, if (total > 0L) total else (meta?.bytes ?: 0L), arabic),
                    style = if (arabic) YpType.Caption.ar().copy(color = theme.textMuted)
                    else YpType.Caption.copy(color = theme.textMuted),
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(YpSpace.S8))
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(theme.accent)
                    .clickable { if (stage == DbStage.Available) onStart() else onRetry() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    action,
                    // White on the brand red reads; white on the dark palette's light pink does not.
                    style = if (arabic) YpType.Caption.ar().copy(color = onAccent)
                    else YpType.Caption.copy(color = onAccent),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * The progress line as one run: "34% من 59.5 ميجابايت" in Arabic, "34% of 59.5 MB" in English.
 *
 * The percent is attached in both languages, the number and its unit are joined by a non-breaking
 * space, and the whole line is isolated once. Isolating the measure inside an already-isolated line
 * put a second boundary in the middle of it, and that boundary is where the space went.
 */
private fun progressLine(fraction: Float, bytes: Long, arabic: Boolean): String {
    val pct = (fraction * 100).toInt().toString() + "%"
    val size = String.format(Locale.US, "%.1f", bytes / 1048576.0) + "\u00A0" + ArNum.unit("MB", arabic)
    // The line stays in the paragraph's own direction, with a right-to-left mark in front so the
    // percent stays on the right of its number in Arabic. Isolating the whole line left-to-right
    // fixed the space and reversed the reading order - an Arabic reader then reads "20.4 ميجابايت
    // من 33%". Only the number-and-unit pair is joined by a non-breaking space, and nothing is
    // isolated twice on the same line.
    return (if (arabic) "\u200F" else "") + pct + (if (arabic) " من " else " of ") + size
}

/** Bytes as the size a user is quoted: Western digits, one decimal, the unit worded by [ArNum]. */
private fun mb(bytes: Long, arabic: Boolean): String =
    ArNum.measure(String.format(Locale.US, "%.1f", bytes / 1048576.0), "MB", arabic)

/** Wi-Fi or ethernet: the two connections where a 59.5 MiB download needs no permission. */
private fun onWifi(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    caps != null && (
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        )
} catch (_: Exception) {
    // When the answer is unknown, treat it as metered: asking is the safe side.
    false
}
