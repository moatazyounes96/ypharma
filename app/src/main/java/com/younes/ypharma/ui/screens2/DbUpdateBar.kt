package com.younes.ypharma.ui.screens2

import android.content.Context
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.ar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

internal enum class DbStage { Idle, Checking, Available, Downloading, Ready, Failed, NoSpace, BadFile, Stopped, Untrusted }

/** Where one of the three files stands inside a run: what the updates page draws on its row. */
internal enum class PartStage { Waiting, Active, Done, Failed, Stopped }

/** One file's own progress, in the compressed bytes its version file states. */
internal class PartProgress(
    val stage: PartStage,
    val done: Long = 0L,
    val total: Long = 0L,
)

/**
 * One download for the whole process.
 *
 * He split the two roles on 14 Dec: the button that starts a download lives on the updates page's
 * database card, and the progress bar stays on the search screen, because that is where he will be
 * looking. That only works if the job belongs to the process rather than to a screen, so it lives
 * here, with its own scope: leaving the updates page, or coming back to search, must not cancel a
 * 300 MiB file half way or hide its progress.
 *
 * On 15 Dec he asked each file row for its own progress, its own size, and a control that stops it.
 * Stopping is a cancel, not a pause: the part file is deleted and the next attempt starts from zero.
 * The host answers a byte range, but the download streams compressed bytes straight through the
 * decompressor and the digest, so a resumed body could not be trusted without rebuilding both.
 */
internal object DbRun {
    // Not a composition scope: the download outlives whichever screen started it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var stage by mutableStateOf(DbStage.Idle)
    var done by mutableStateOf(0L)
    var total by mutableStateOf(0L)
    var part by mutableStateOf<DeviceDb.Part?>(null)
    var partIndex by mutableStateOf(0)
    var partCount by mutableStateOf(0)
    var staticGeneration by mutableStateOf(0)
        private set
    var running by mutableStateOf(false)
        private set

    /** Every file in the current run, with its own progress. Empty when nothing is running. */
    var parts by mutableStateOf<Map<DeviceDb.Part, PartProgress>>(emptyMap())
        private set

    /** Read by the download loop; a plain field because the loop runs on another thread. */
    @Volatile private var stopRequested = false

    fun progressOf(p: DeviceDb.Part): PartProgress? = parts[p]

    /** Starts [parts] in the order given, unless a download is already running. */
    fun start(ctx: Context, parts: List<DeviceDb.Part>) {
        if (running || parts.isEmpty()) return
        running = true
        stopRequested = false
        stage = DbStage.Downloading
        done = 0L
        total = 0L
        partIndex = 0
        partCount = parts.size
        part = parts.first()
        this.parts = parts.associateWith { PartProgress(PartStage.Waiting) }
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
                    this@DbRun.parts = this@DbRun.parts + (p to PartProgress(PartStage.Active))
                },
                onProgress = { p, d, t ->
                    if (p == part) {
                        done = d
                        if (t > 0) total = t
                    }
                    this@DbRun.parts = this@DbRun.parts + (p to PartProgress(PartStage.Active, d, t))
                },
                onResult = { result ->
                    if (result.part == DeviceDb.Part.Static && result.download is DeviceDb.Download.Ready) {
                        staticGeneration++
                    }
                    // The download lands either way; this only records that the copy on this phone
                    // is the plain one, so the count of phones that cannot encrypt is visible.
                    if (result.download is DeviceDb.Download.Ready &&
                        DeviceDb.plainAtRest(app, result.part) != null
                    ) {
                        com.younes.ypharma.ErrorReporter.enqueue(
                            app, "updates", "", "at_rest_encryption_failed", "auto-at-rest",
                        )
                    }
                    val own = when (result.download) {
                        is DeviceDb.Download.Ready -> PartProgress(PartStage.Done)
                        DeviceDb.Download.Cancelled -> PartProgress(PartStage.Stopped)
                        null -> if (result.check is DeviceDb.Check.UpToDate) PartProgress(PartStage.Done)
                        else PartProgress(PartStage.Failed)
                        else -> PartProgress(PartStage.Failed)
                    }
                    this@DbRun.parts = this@DbRun.parts + (result.part to own)
                },
                shouldStop = { stopRequested },
            )
            val stopped = results.any { it.download == DeviceDb.Download.Cancelled } || stopRequested
            val failed = results.firstOrNull {
                val d = it.download
                d != null && d !is DeviceDb.Download.Ready && d != DeviceDb.Download.Cancelled
            }
            stage = when {
                stopped -> DbStage.Stopped
                else -> when (failed?.download) {
                    DeviceDb.Download.NoSpace -> DbStage.NoSpace
                    DeviceDb.Download.HashMismatch, DeviceDb.Download.NotOurFile -> DbStage.BadFile
                is DeviceDb.Download.Rejected -> DbStage.Untrusted
                    DeviceDb.Download.Failed -> DbStage.Failed
                    else -> if (results.any { !it.part.optional && it.check is DeviceDb.Check.Failed }) DbStage.Failed else DbStage.Ready
                }
            }
            running = false
        }
    }

    /**
     * The tap on a row's stop control. The file being written is deleted by the download itself, and
     * every file after it in the queue is simply never started; nothing already installed changes.
     */
    fun stop() {
        if (!running) return
        stopRequested = true
    }

    /** Forget a finished or stopped run, so the rows go back to offering a download. */
    fun clear() {
        if (running) return
        stage = DbStage.Idle
        parts = emptyMap()
        done = 0L
        total = 0L
        part = null
    }
}

/** Search observes an explicit transfer started on Updates; it never checks or writes files. */
@Composable
internal fun DbSearchProgress(arabic: Boolean, onOpenUpdates: () -> Unit) {
    DbUpdateBar(
        stage = DbRun.stage,
        meta = null,
        done = DbRun.done,
        total = DbRun.total,
        arabic = arabic,
        part = DbRun.part,
        partIndex = DbRun.partIndex,
        partCount = DbRun.partCount,
        onStart = onOpenUpdates,
        onRetry = onOpenUpdates,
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
        DbStage.Failed -> if (arabic) "تعذر تحميل قاعدة البيانات. يمكنك المحاولة من صفحة التحديثات."
        else "The database download failed. Try again from Updates."
        DbStage.NoSpace -> if (arabic) "المساحة غير كافية لتحميل قاعدة البيانات." else "Not enough space for the database."
        DbStage.Stopped -> if (arabic) "تم إيقاف التحميل. النسخة الحالية كما هي." else "Download stopped. The copy on the phone is unchanged."
        DbStage.BadFile -> if (arabic) "الملف الذي وصل لا يصلح. النسخة الحالية زي ما هي."
        else "The file that arrived was not valid. The current copy is untouched."
        DbStage.Untrusted -> if (arabic) "تعذر التأكد أن الملف من عندنا. لم يتم تحميله، والنسخة الحالية كما هي."
        else "This file could not be verified as ours. Nothing was downloaded and the copy on the phone is unchanged."
    } ?: return

    val action: String? = when (stage) {
        DbStage.Available -> if (arabic) "تحميل" else "Download"
        DbStage.Failed, DbStage.NoSpace, DbStage.BadFile, DbStage.Untrusted -> if (arabic) "إعادة المحاولة" else "Retry"
        DbStage.Stopped -> if (arabic) "تحميل" else "Download"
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
internal fun progressLine(fraction: Float, bytes: Long, arabic: Boolean): String {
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
/**
 * Bytes as the size a row quotes before it starts: the compressed size its own version file states,
 * the same unit the progress under it counts, so the number quoted and the number transferred agree.
 */
internal fun mb(bytes: Long, arabic: Boolean): String =
    ArNum.measure(String.format(Locale.US, "%.1f", bytes / 1048576.0), "MB", arabic)
