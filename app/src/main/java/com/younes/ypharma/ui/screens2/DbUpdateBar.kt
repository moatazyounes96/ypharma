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
import kotlinx.coroutines.Dispatchers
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

@Stable
internal class DbUpdateHandle(
    private val ctx: Context,
    private val scope: kotlinx.coroutines.CoroutineScope,
) {
    var stage by mutableStateOf(DbStage.Idle)
        private set
    var meta by mutableStateOf<DeviceDb.Meta?>(null)
        private set
    var done by mutableStateOf(0L)
        private set
    var total by mutableStateOf(0L)
        private set

    /** True once there is a database to read, whether it arrived now or was already on the phone. */
    val ready: Boolean get() = DeviceDb.ready || DeviceDb.hasDatabase(ctx)

    private var running = false

    /** Called once when the screen first composes. Cheap, quiet, and never throws. */
    fun begin() {
        if (running) return
        running = true
        scope.launch {
            val stored = DeviceDb.storedVersion(ctx)
            val known = DeviceDb.storedMeta(ctx)
            if (stored > 0L && known != null) {
                meta = known
                // A copy is already here: only look for a newer one, and never in the way.
                when (val r = DeviceDb.check(ctx)) {
                    is DeviceDb.Check.Newer -> {
                        meta = r.meta
                        offerOrStart(r.meta)
                    }
                    DeviceDb.Check.UpToDate -> stage = DbStage.Idle
                    DeviceDb.Check.Failed -> stage = DbStage.Idle
                }
            } else {
                stage = DbStage.Checking
                when (val r = DeviceDb.check(ctx)) {
                    is DeviceDb.Check.Newer -> {
                        meta = r.meta
                        offerOrStart(r.meta)
                    }
                    DeviceDb.Check.UpToDate -> stage = DbStage.Idle
                    DeviceDb.Check.Failed -> stage = DbStage.Idle
                }
            }
        }
    }

    /** The tap on a metered connection. */
    fun start() {
        val m = meta ?: return
        download(m)
    }

    fun retry() {
        running = false
        begin()
    }

    fun dismiss() {
        stage = DbStage.Idle
    }

    private fun offerOrStart(m: DeviceDb.Meta) {
        if (onWifi(ctx)) download(m) else stage = DbStage.Available
    }

    private fun download(m: DeviceDb.Meta) {
        if (stage == DbStage.Downloading) return
        stage = DbStage.Downloading
        done = 0L
        total = m.bytes
        scope.launch {
            val result = DeviceDb.download(ctx, m, onProgress = { d, t ->
                done = d
                if (t > 0) total = t
            })
            stage = when (result) {
                is DeviceDb.Download.Ready -> DbStage.Ready
                DeviceDb.Download.NoSpace -> DbStage.NoSpace
                DeviceDb.Download.HashMismatch, DeviceDb.Download.NotOurFile -> DbStage.BadFile
                DeviceDb.Download.Failed -> DbStage.Failed
            }
        }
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
    onStart: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val theme = LocalAppTheme.current
    // Ink that survives the accent underneath it: the light palette's accent is a dark red and takes
    // white, the dark palette's is a light pink and takes near-black.
    val onAccent = if (theme.accent.luminance() > 0.55f) androidx.compose.ui.graphics.Color(0xFF1A1A1A)
    else androidx.compose.ui.graphics.Color.White
    val sizeText = mb(meta?.bytes ?: 62_350_602L, arabic)

    // Not String?: the `?: return` below already proves it is not null, and an explicit nullable
    // type on the left of the declaration would keep it nullable and fail to compile at Text().
    val message: String = when (stage) {
        DbStage.Idle, DbStage.Checking -> null
        DbStage.Available -> if (arabic) "تحميل قاعدة البيانات ($sizeText) على بياناتك؟"
        else "Download the database ($sizeText) on mobile data?"
        DbStage.Downloading -> if (arabic) "جارٍ تحميل قاعدة البيانات" else "Downloading the database"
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
                    // The percentage and the size are one Latin run in both languages: a bar that
                    // says ٤٥٪ in Arabic and 45% in English is the convention this app already ended.
                    // "34% من 59.5 ميجابايت" rather than two measures joined by a dot: at the start
                    // of an Arabic line the dot separates two Latin runs and the size lost its space.
                    (if (arabic) "\u200F" else "") +
                        ArNum.measure((fraction * 100).toInt().toString(), "%", arabic) +
                        (if (arabic) " من " else " of ") + sizeText,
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
