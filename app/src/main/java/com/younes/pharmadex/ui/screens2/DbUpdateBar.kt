package com.younes.pharmadex.ui.screens2

import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb
import kotlinx.coroutines.delay
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.rtlRun
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdRadius
import com.younes.pharmadex.ui.theme.PdSpace
import com.younes.pharmadex.ui.theme.PdType
import com.younes.pharmadex.ui.theme.ar
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

internal enum class DbStage { Idle, Checking, Available, Downloading, Ready, Failed, NoSpace, BadFile, Stopped, Untrusted, UpdateRequired }

/** Where one of the database files stands inside a run: what the updates & settings cards draw on its row. */
internal enum class PartStage { Waiting, Active, Done, Failed, Stopped }

/** Specific failure reason for a single database part so each row reports its exact verification/download error. */
internal enum class PartError { NoSpace, BadFile, Untrusted, Failed, UpdateRequired }

/**
 * One database file's own independent progress, live phase ("unpack" = verifying/unpacking, "secure" = encrypting),
 * and outcome error if failed. Default arguments preserve full compatibility with existing tests.
 */
internal data class PartProgress(
    val stage: PartStage,
    val done: Long = 0L,
    val total: Long = 0L,
    val phase: String? = null,
    val phaseDone: Long = 0L,
    val phaseTotal: Long = 0L,
    val error: PartError? = null,
)

/**
 * Process-scoped concurrent database downloader.
 *
 * Each [DeviceDb.Part] runs in its own independent coroutine job and maintains its own [PartProgress]
 * (bytes, percentage, live verification/encryption phase, stop flag, and outcome). Starting a new
 * part never blocks or cancels other parts already transferring, and stopping one part leaves the
 * others running untouched.
 */
/**
 * A download the person asked for from somewhere other than the database page.
 *
 * The home banner's "Download" names a download, so it starts one: it sets this flag and opens the
 * database page, which owns the run and consumes the flag once it knows what there is to fetch. The
 * banner used to open a page that sat idle until the button was pressed a second time (user crawl,
 * 21 Dec 2026).
 */
internal object DbAutoStart {
    var pending by mutableStateOf(false)
}

/**
 * The packs a banner's View asked the database card to open on.
 *
 * The settings banner said "13.0 MB, installed 2026122304, available 2026122306" with a View that led
 * nowhere useful, because the page it opened had no idea which pack the banner was about and the card
 * under the banner kept showing the medicines pack (his report, 23 Dec 2026). The banner now names the
 * packs and leaves them here; every database card that draws next opens on them, whether the tap
 * navigated or not.
 */
internal object DbFocus {
    var parts by mutableStateOf<Set<DeviceDb.Part>>(emptySet())
        private set

    fun focusOn(list: Collection<DeviceDb.Part>) {
        parts = list.toSet()
    }

    fun clear() {
        parts = emptySet()
    }
}

internal object DbRun {
    // Anything that escapes a download job is logged with its class and message before it is lost.
    // The first-run download failed with no line anywhere, which is the one place in this app that
    // said nothing at all (main, 18 Dec 2026). Same tag family as the pack readers, so a logcat
    // filter on PdPackRead finds it without knowing the code.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, t ->
            android.util.Log.e("PdPackRead", "DbRun job failed: ${t.javaClass.name}: ${t.message}", t)
        },
    )
    private val stateLock = Any()

    /** How long a part may go with no progress at all before it is settled as failed. */
    private const val STALL_MS = 240_000L

    var stage by mutableStateOf(DbStage.Idle)
    var done by mutableStateOf(0L)
    var total by mutableStateOf(0L)
    var part by mutableStateOf<DeviceDb.Part?>(null)
    var partIndex by mutableStateOf(0)
    var partCount by mutableStateOf(0)
    var staticGeneration by mutableStateOf(0)
        private set
    var anyGeneration by mutableStateOf(0)
        private set

    /** The context the current run was started with, for the notification clear after a pack lands. */
    private var runCtx: Context? = null

    /** Every file transferring right now. Each one is its own job: one file never waits for another. */
    private val activeParts = java.util.concurrent.ConcurrentHashMap.newKeySet<DeviceDb.Part>()
    val running: Boolean get() = activeParts.isNotEmpty()
    val activeCount: Int get() = activeParts.size

    /** True while this specific file is transferring. */
    fun isRunning(p: DeviceDb.Part): Boolean = activeParts.contains(p)

    /** Global latest phase mirror (kept for legacy callers; per-part phase lives in [PartProgress.phase]). */
    var phase by mutableStateOf<String?>(null)
        private set
    var phaseDone by mutableStateOf(0L)
        private set
    var phaseTotal by mutableStateOf(0L)
        private set

    /** Every file touched in the current session, with its own independent progress & phase. */
    var parts by mutableStateOf<Map<DeviceDb.Part, PartProgress>>(emptyMap())
        private set

    /** Per file stop flag, so stopping one leaves the others running. */
    private val stopRequested = java.util.concurrent.ConcurrentHashMap.newKeySet<DeviceDb.Part>()

    fun progressOf(p: DeviceDb.Part): PartProgress? = parts[p]

    /**
     * When each part last moved a byte, so a job that is genuinely silent can be settled instead of
     * spinning for ever.
     *
     * This used to be stamped on every update, so a job that kept re-reporting the same number -
     * the encryption step repainting "Encrypt: 100%" with nothing moving - reset the watchdog every
     * time and the four-minute rule never fired (work order item 8, 23 Dec 2026). Only a byte that
     * actually advances counts now.
     */
    private val lastByte = java.util.concurrent.ConcurrentHashMap<DeviceDb.Part, Long>()

    /**
     * Parts whose job has been launched and has not returned yet.
     *
     * The watchdog can settle a part as failed while its coroutine is still inside the database, and
     * pressing Try again used to launch a second job for the same file on top of it. One job per part
     * at a time: the retry is refused with a trace line and the live job settles the row itself when
     * it returns.
     */
    private val liveJobs = java.util.concurrent.ConcurrentHashMap.newKeySet<DeviceDb.Part>()

    private fun updatePart(p: DeviceDb.Part, transform: (PartProgress?) -> PartProgress) {
        synchronized(stateLock) {
            val nextMap = parts.toMutableMap()
            val before = nextMap[p]
            nextMap[p] = transform(before)
            val after = nextMap[p]
            if (before == null || after == null ||
                after.done > before.done || after.phaseDone > before.phaseDone
            ) {
                lastByte[p] = System.currentTimeMillis()
            }
            parts = nextMap

            // Aggregate progress across all currently active parts for the compact search progress bar.
            var aggDone = 0L
            var aggTotal = 0L
            for (ap in activeParts) {
                val prog = nextMap[ap]
                if (prog != null) {
                    aggDone += prog.done
                    aggTotal += prog.total
                }
            }
            done = aggDone
            total = aggTotal
            partCount = activeParts.size
            if (part == null || !activeParts.contains(part)) {
                part = activeParts.firstOrNull()
            }
        }
    }

    /**
     * Starts each of [parts] as its own concurrent job, skipping any file already transferring.
     * Safe to invoke while one or more other database files are already downloading.
     */
    fun start(ctx: Context, parts: List<DeviceDb.Part>) {
        val todo = synchronized(stateLock) {
            parts.distinct().filter { p ->
                if (!liveJobs.add(p)) {
                    com.younes.pharmadex.data.PdTrace.note(
                        "db.verify",
                        "${p.key} retry refused: the previous job for it is still inside the database",
                    )
                    false
                } else {
                    activeParts.add(p)
                }
            }
        }
        if (todo.isEmpty()) {
            android.util.Log.w(
                "PdPackRead",
                "DbRun.start: nothing to start - asked for " + parts.joinToString(",") { it.partName } +
                    "; already transferring " + activeParts.joinToString(",") { it.partName },
            )
            return
        }
        android.util.Log.i(
            "PdPackRead",
            "DbRun.start: asked for " + parts.joinToString(",") { it.partName } +
                "; starting " + todo.joinToString(",") { it.partName },
        )
        val app = ctx.applicationContext
        runCtx = app
        todo.forEach { p ->
            stopRequested.remove(p)
            lastByte[p] = System.currentTimeMillis()
            updatePart(p) { prev ->
                PartProgress(
                    stage = PartStage.Active,
                    done = if (prev?.stage == PartStage.Stopped) prev.done else 0L,
                    total = if (prev?.stage == PartStage.Stopped) prev.total else 0L,
                    phase = null,
                    error = null,
                )
            }
        }
        synchronized(stateLock) {
            partCount = activeParts.size
            if (part == null) part = todo.first()
            stage = DbStage.Downloading
        }

        // The card must never rest at "Verify: checking". A job that makes no progress at all for
        // four minutes - no byte, no phase, no callback - is settled as failed with a trace line, so
        // the screen says something true instead of a full bar and a spinner (his screenshot,
        // 23 Dec 2026: every pack at "Verifying & unpacking 100%", Verify: checking).
        scope.launch {
            while (activeParts.isNotEmpty()) {
                delay(10_000)
                val now = System.currentTimeMillis()
                for (p in activeParts.toList()) {
                    val seen = lastByte[p] ?: now
                    if (now - seen > STALL_MS) {
                        com.younes.pharmadex.data.PdTrace.note(
                            "db.verify",
                            "${p.key} no progress for ${STALL_MS / 1000}s: settled as failed",
                        )
                        stopRequested.add(p)
                        activeParts.remove(p)
                        updatePart(p) { prev ->
                            PartProgress(
                                stage = PartStage.Failed,
                                done = prev?.done ?: 0L,
                                total = prev?.total ?: 0L,
                                phase = null,
                                error = PartError.Failed,
                            )
                        }
                    }
                }
            }
        }
        todo.forEach { p ->
            scope.launch {
                // A part whose job throws must still settle. This call used to sit bare inside the
                // launch: anything it let escape skipped the bookkeeping below, so the part stayed
                // "Active" for good - the card read "Verify: checking / Encrypt: pending" - and the
                // whole run stayed in Downloading, which is what he saw on Dose rules and Company
                // logos while Medicines and Interactions finished (his QA, 21 Dec 2026).
                var results: List<DeviceDb.PartResult> = emptyList()
                // Two attempts at most: a temp file that came down corrupt or partial is deleted and
                // fetched once more before the card is told anything (his requirement, 23 Dec 2026).
                for (attemptIndex in 0..1) {
                results = try {
                DeviceDb.syncAll(
                    ctx = app,
                    parts = listOf(p),
                    onPart = { _, _, started ->
                        updatePart(started) { prev ->
                            PartProgress(
                                stage = PartStage.Active,
                                done = prev?.done ?: 0L,
                                total = prev?.total ?: 0L,
                                phase = null,
                                error = null,
                            )
                        }
                    },
                    onProgress = { partItem, d, t ->
                        updatePart(partItem) { prev ->
                            PartProgress(
                                stage = PartStage.Active,
                                done = d,
                                total = if (t > 0L) t else (prev?.total ?: 0L),
                                phase = null,
                                error = null,
                            )
                        }
                    },
                    onPhase = { partItem, ph, d, t ->
                        this@DbRun.phase = ph
                        this@DbRun.phaseDone = d
                        this@DbRun.phaseTotal = t
                        updatePart(partItem) { prev ->
                            val finalTotal = prev?.total ?: 0L
                            PartProgress(
                                stage = PartStage.Active,
                                done = if (finalTotal > 0L) finalTotal else (prev?.done ?: 0L),
                                total = finalTotal,
                                phase = ph,
                                phaseDone = d,
                                phaseTotal = t,
                                error = null,
                            )
                        }
                    },
                    onResult = { result ->
                        if (result.download is DeviceDb.Download.Ready) {
                            if (result.part == DeviceDb.Part.Medicines) {
                                // The in-memory index is not built here any more. It is a full read of
                                // 97,638 rows with a correlated subquery per row, and on the encrypted
                                // pack it took minutes inside the download job: the card kept the last
                                // phase it saw ("Encrypting") long after the trace had the pack
                                // installed and opening in 57 ms, and every search queued behind the
                                // read on the same connection (his 1.0.85 and 1.0.86 traces,
                                // 23 Dec 2026). The search answers from the pack; the in-memory copy is
                                // the fallback and it loads itself when it is actually asked for.
                                staticGeneration++
                            }
                            anyGeneration++
                            // The encrypted copy is made here, after the pack is installed and usable,
                            // not inside the install: that is what hung the card at the encryption step
                            // on the 286 MB pack (22 Dec 2026). Fire and forget, with the trace keeping
                            // the timing.
                            scope.launch {
                                runCatching { DeviceDb.retryEncryption(app) }
                            }
                        }
                        (result.download as? DeviceDb.Download.Ready)?.let {
                            CatalogueAutoUpdate.recordInstalled(app, result.part, it.version)
                        }
                        if (result.download is DeviceDb.Download.Ready) {
                            // The reason travels with the report: the part, and what the note beside the
                            // database says (space with both numbers, a missing key, a failed export).
                            // "at_rest_encryption_failed" alone named nothing the next build could act
                            // on, which is how every release since 1.0.0 carried the same line.
                            val why = DeviceDb.plainAtRest(app, result.part)
                            if (why != null) {
                                com.younes.pharmadex.ErrorReporter.enqueue(
                                    app, "updates", result.part.key, "at_rest_encryption_failed:" + why, "auto-error",
                                )
                            }
                        }
                        updatePart(result.part) { prev ->
                            val prevDone = prev?.done ?: 0L
                            val prevTotal = prev?.total ?: 0L
                            when (result.download) {
                                is DeviceDb.Download.Ready -> PartProgress(
                                    stage = PartStage.Done,
                                    done = prevTotal,
                                    total = prevTotal,
                                    phase = null,
                                    error = null,
                                )
                                DeviceDb.Download.Cancelled -> PartProgress(
                                    stage = PartStage.Stopped,
                                    // A stop throws the part away, so there is nothing to resume and
                                    // the bar must not keep showing the percentage it reached.
                                    done = 0L,
                                    total = prevTotal,
                                    phase = null,
                                    error = null,
                                )
                                DeviceDb.Download.NoSpace -> PartProgress(
                                    stage = PartStage.Failed,
                                    done = prevDone,
                                    total = prevTotal,
                                    error = PartError.NoSpace,
                                )
                                DeviceDb.Download.HashMismatch, DeviceDb.Download.NotOurFile -> PartProgress(
                                    stage = PartStage.Failed,
                                    done = prevDone,
                                    total = prevTotal,
                                    error = PartError.BadFile,
                                )
                                is DeviceDb.Download.Rejected -> PartProgress(
                                    stage = PartStage.Failed,
                                    done = prevDone,
                                    total = prevTotal,
                                    error = PartError.Untrusted,
                                )
                                DeviceDb.Download.UpdateRequired -> PartProgress(
                                    stage = PartStage.Failed,
                                    done = prevDone,
                                    total = prevTotal,
                                    error = PartError.UpdateRequired,
                                )
                                DeviceDb.Download.Failed -> PartProgress(
                                    stage = PartStage.Failed,
                                    done = prevDone,
                                    total = prevTotal,
                                    error = PartError.Failed,
                                )
                                null -> if (result.check is DeviceDb.Check.UpToDate) {
                                    PartProgress(stage = PartStage.Done, done = prevTotal, total = prevTotal)
                                } else {
                                    PartProgress(stage = PartStage.Failed, error = PartError.Failed)
                                }
                            }
                        }
                    },
                    shouldStop = { stopRequested.contains(p) },
                )
                } catch (t: Throwable) {
                    android.util.Log.e(
                        "PdPackRead",
                        "DbRun part ${p.partName} threw: ${t.javaClass.name}: ${t.message}",
                        t,
                    )
                    emptyList()
                }
                val bad = results.firstOrNull()?.download
                val corrupt = bad is DeviceDb.Download.HashMismatch || bad is DeviceDb.Download.NotOurFile
                if (!corrupt || attemptIndex == 1) break
                // Whatever reached the phone is not the file the manifest describes. Drop it and ask
                // for it once more, so a flaky transfer does not surface as an error the person has
                // to read and act on.
                java.io.File(app.filesDir, p.partName).delete()
                android.util.Log.i("PdPackRead", "DbRun part ${p.partName}: bad temp deleted, retrying once")
                }

                val one = results.firstOrNull()
                liveJobs.remove(p)
                synchronized(stateLock) {
                    // Whatever the job did, the part leaves this block with an outcome. A part still
                    // Active here means the call above died before reporting, and "failed" is the
                    // truth the card can act on - retry - instead of an indefinite pending.
                    if (this@DbRun.parts[p]?.stage == PartStage.Active) {
                        updatePart(p) { prev ->
                            PartProgress(
                                stage = PartStage.Failed,
                                done = prev?.done ?: 0L,
                                total = prev?.total ?: 0L,
                                error = PartError.Failed,
                            )
                        }
                    }
                    activeParts.remove(p)
                    partCount = activeParts.size
                    if (activeParts.isNotEmpty()) {
                        // Other databases are still transferring concurrently: keep global stage Downloading.
                        stage = DbStage.Downloading
                        part = activeParts.firstOrNull()
                    } else {
                        // All concurrent transfers have settled: determine final summary stage.
                        phase = null
                        phaseDone = 0L
                        phaseTotal = 0L
                        val allProgress = this@DbRun.parts.values
                        stage = when {
                            allProgress.any { it.error == PartError.NoSpace } -> DbStage.NoSpace
                            allProgress.any { it.error == PartError.UpdateRequired } -> DbStage.UpdateRequired
                            allProgress.any { it.error == PartError.Untrusted } -> DbStage.Untrusted
                            allProgress.any { it.error == PartError.BadFile } -> DbStage.BadFile
                            allProgress.any { it.error == PartError.Failed } -> DbStage.Failed
                            allProgress.any { it.stage == PartStage.Stopped } -> DbStage.Stopped
                            one?.check is DeviceDb.Check.Newer && one.download == null -> DbStage.Available
                            else -> DbStage.Ready
                        }
                        android.util.Log.i(
                            "PdPackRead",
                            "DbRun settled: stage=" + stage.name + " parts=" +
                                this@DbRun.parts.entries.joinToString(",") { (k, v) ->
                                    k.partName + ":" + v.stage.name + (v.error?.let { e -> "/" + e.name } ?: "")
                                },
                        )
                        runningDoneLocked()
                    }
                }
            }
        }
    }

    /**
     * The first run: one file after another, never at the same time.
     *
     * The screen used to start all three files as separate jobs. Three downloads, three unpacks and
     * three SQLCipher copies on one phone, with a single shared phase field, is what made a clean
     * install fail three times out of four and read as "the connection dropped" while another file
     * was still encrypting (his QA addendum, 21 Dec 2026). DeviceDb.syncAll already walks a list of
     * parts in order, so the first run hands it the whole list in one job and the phase always
     * belongs to the file the screen names.
     */
    fun startSequential(ctx: Context, parts: List<DeviceDb.Part>) {
        val todo = synchronized(stateLock) {
            parts.distinct().filter { p ->
                if (!liveJobs.add(p)) {
                    com.younes.pharmadex.data.PdTrace.note(
                        "db.verify",
                        "${p.key} retry refused: the previous job for it is still inside the database",
                    )
                    false
                } else {
                    activeParts.add(p)
                }
            }
        }
        if (todo.isEmpty()) return
        val app = ctx.applicationContext
        runCtx = app
        todo.forEach { p ->
            stopRequested.remove(p)
            lastByte[p] = System.currentTimeMillis()
            updatePart(p) { prev ->
                PartProgress(
                    stage = PartStage.Active,
                    done = if (prev?.stage == PartStage.Stopped) prev.done else 0L,
                    total = if (prev?.stage == PartStage.Stopped) prev.total else 0L,
                    phase = null,
                    error = null,
                )
            }
        }
        synchronized(stateLock) {
            partCount = activeParts.size
            part = todo.first()
            stage = DbStage.Downloading
        }
        scope.launch {
            var results: List<DeviceDb.PartResult> = emptyList()
            try {
                results = DeviceDb.syncAll(
                    ctx = app,
                    parts = todo,
                    onPart = { _, _, started ->
                        synchronized(stateLock) { part = started }
                    },
                    onProgress = { item, d, t ->
                        updatePart(item) { prev ->
                            PartProgress(
                                stage = PartStage.Active,
                                done = d,
                                total = if (t > 0L) t else (prev?.total ?: 0L),
                                phase = null,
                                error = null,
                            )
                        }
                    },
                    onPhase = { item, ph, d, t ->
                        this@DbRun.phase = ph
                        this@DbRun.phaseDone = d
                        this@DbRun.phaseTotal = t
                        updatePart(item) { prev ->
                            val finalTotal = prev?.total ?: 0L
                            PartProgress(
                                stage = PartStage.Active,
                                done = if (finalTotal > 0L) finalTotal else (prev?.done ?: 0L),
                                total = finalTotal,
                                phase = ph,
                                phaseDone = d,
                                phaseTotal = t,
                                error = null,
                            )
                        }
                    },
                    shouldStop = { stopRequested.isNotEmpty() },
                )
            } catch (t: Throwable) {
                android.util.Log.e(
                    "PdPackRead",
                    "DbRun sequential run threw: ${t.javaClass.name}: ${t.message}",
                    t,
                )
                com.younes.pharmadex.ErrorReporter.enqueue(
                    app, "updates", "first-run",
                    "run threw " + t.javaClass.name + ": " + (t.message ?: ""),
                    "auto-error",
                )
            }

            for (p in todo) {
                val d = results.firstOrNull { it.part == p }?.download
                val ready = d as? DeviceDb.Download.Ready
                if (ready != null) {
                    if (p == DeviceDb.Part.Medicines) {
                        // Same reason as the concurrent path: a full-table read on the encrypted pack
                        // inside the install job is what kept this screen on "Encrypting" for minutes
                        // after the work was done.
                        staticGeneration++
                    }
                    anyGeneration++
                    CatalogueAutoUpdate.recordInstalled(app, p, ready.version)
                }
                val err = when (d) {
                    null -> null
                    is DeviceDb.Download.Ready -> null
                    is DeviceDb.Download.Cancelled -> null
                    is DeviceDb.Download.NoSpace -> PartError.NoSpace
                    is DeviceDb.Download.HashMismatch -> PartError.BadFile
                    is DeviceDb.Download.NotOurFile -> PartError.BadFile
                    is DeviceDb.Download.Rejected -> PartError.Untrusted
                    is DeviceDb.Download.UpdateRequired -> PartError.UpdateRequired
                    else -> PartError.Failed
                }
                val before = progressOf(p)
                synchronized(stateLock) {
                    updatePart(p) {
                        PartProgress(
                            stage = if (ready != null) PartStage.Done else PartStage.Failed,
                            done = before?.done ?: 0L,
                            total = before?.total ?: 0L,
                            phase = before?.phase,
                            phaseDone = before?.phaseDone ?: 0L,
                            phaseTotal = before?.phaseTotal ?: 0L,
                            error = err,
                        )
                    }
                    activeParts.remove(p)
                    liveJobs.remove(p)
                }
                if (d != null && ready == null && d !is DeviceDb.Download.Cancelled) {
                    // Every failed file leaves a line the server can read: which file, which stage,
                    // which answer and how many bytes arrived. The three failed clean installs on
                    // 1.0.46 left nothing at all, so every investigation started from a guess.
                    com.younes.pharmadex.ErrorReporter.enqueue(
                        app,
                        "updates",
                        "first-run-failed",
                        p.key + " stage=" + (before?.phase ?: "download") +
                            " error=" + (err?.name ?: "Failed") +
                            " answer=" + d.javaClass.simpleName +
                            " done=" + (before?.done ?: 0L) + " total=" + (before?.total ?: 0L),
                        "auto-error",
                    )
                }
            }

            synchronized(stateLock) {
                partCount = activeParts.size
                part = null
                phase = null
                phaseDone = 0L
                phaseTotal = 0L
                // this@DbRun.parts: the parameter of startSequential is also called parts.
                val allProgress = this@DbRun.parts.values
                stage = when {
                    allProgress.any { it.error == PartError.NoSpace } -> DbStage.NoSpace
                    allProgress.any { it.error == PartError.UpdateRequired } -> DbStage.UpdateRequired
                    allProgress.any { it.error == PartError.Untrusted } -> DbStage.Untrusted
                    allProgress.any { it.error == PartError.BadFile } -> DbStage.BadFile
                    allProgress.any { it.error == PartError.Failed } -> DbStage.Failed
                    allProgress.any { it.stage == PartStage.Stopped } -> DbStage.Stopped
                    else -> DbStage.Ready
                }
                runningDoneLocked()
            }
        }
    }

    private fun runningDoneLocked() {
        part = null
        done = 0L
        total = 0L
        val ctx = runCtx ?: return
        if (stage != DbStage.Ready) return
        // The notification for a pack goes away as soon as the pack is on the phone, not at the next
        // launch (main, 19 Dec 2026). Read back from disk, so only a version that really landed is used.
        val landed = parts.filterValues { it.stage == PartStage.Done }
            .mapNotNull { (p, _) -> DeviceDb.storedVersion(ctx, p).takeIf { it > 0L } }
        if (landed.isEmpty()) return
        scope.launch {
            for (v in landed) {
                try {
                    com.younes.pharmadex.data.clearPackNotificationsAfterApply(ctx, v)
                } catch (t: Throwable) {
                    android.util.Log.w("PdPackRead", "notification clear after apply failed: " + t.javaClass.name)
                }
            }
        }
    }

    /** Stops only [p]; any other databases transferring concurrently keep going. */
    fun stop(p: DeviceDb.Part) {
        if (!activeParts.contains(p)) return
        stopRequested.add(p)
    }

    /** Stops every database file currently transferring. */
    fun stop() {
        activeParts.forEach { stopRequested.add(it) }
    }

    /** Clears finished or stopped state when no transfers are running. */
    fun clear() {
        synchronized(stateLock) {
            if (running) return
            stage = DbStage.Idle
            parts = emptyMap()
            done = 0L
            total = 0L
            part = null
            phase = null
            phaseDone = 0L
            phaseTotal = 0L
        }
    }
}

/** Search observes active transfers started on Updates or Settings; it never writes files directly. */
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
    val onAccent = if (theme.accent.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White
    val sizeText = mb(if (total > 0L) total else (meta?.bytes ?: 0L), arabic)
    val partName = part?.let { if (arabic) it.labelAr else it.labelEn }

    val message: String = when (stage) {
        DbStage.Idle, DbStage.Checking -> null
        DbStage.Available -> if (arabic) "تحميل قاعدة البيانات ($sizeText) على بياناتك؟"
        else "Download the database ($sizeText) on mobile data?"
        DbStage.Downloading -> when {
            partCount > 1 -> if (arabic) isolateNumbers("جارٍ تحديث $partCount قواعد بيانات في نفس الوقت...")
            else "Updating $partCount databases simultaneously..."
            partName != null -> (if (arabic) "جارٍ تحميل " else "Downloading ") + partName
            else -> if (arabic) "جارٍ تحميل قاعدة البيانات..." else "Downloading the database..."
        }
        DbStage.Ready -> if (arabic) "قاعدة البيانات جاهزة، البحث أسرع وأكمل" else "Database ready, search is complete offline"
        DbStage.Failed -> if (arabic) "تعذر تحميل قاعدة البيانات. يمكنك المحاولة من صفحة التحديثات."
        else "The database download failed. Try again from Updates."
        DbStage.NoSpace -> if (arabic) "المساحة غير كافية لتحميل قاعدة البيانات." else "Not enough space for the database."
        DbStage.Stopped -> if (arabic) "تم إيقاف التحميل. النسخة الحالية كما هي." else "Download stopped. The copy on the phone is unchanged."
        DbStage.BadFile -> if (arabic) "الملف الذي وصل لا يصلح. النسخة الحالية كما هي."
        else "The file that arrived was not valid. The current copy is untouched."
        DbStage.Untrusted -> if (arabic) "تعذر التأكد أن الملف من عندنا. لم يتم تحميله، والنسخة الحالية كما هي."
        else "This file could not be verified as ours. Nothing was downloaded and the copy on the phone is unchanged."
        DbStage.UpdateRequired -> if (arabic) "نسخة البيانات المنشورة محتاجة إصدار أحدث من التطبيق. حدّث التطبيق الأول، والنسخة الحالية شغالة زي ما هي."
        else "The published data needs a newer version of the app. Update the app first; the copy on the phone keeps working as it is."
    } ?: return

    val action: String? = when (stage) {
        DbStage.Available -> if (arabic) "تحميل" else "Download"
        DbStage.Failed, DbStage.NoSpace, DbStage.BadFile, DbStage.Untrusted -> if (arabic) "إعادة المحاولة" else "Retry"
        DbStage.Stopped -> if (arabic) "استئناف" else "Resume"
        else -> null
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PdRadius.Input))
            .background(if (theme.isDark) theme.bgCard else Color.White)
            .padding(horizontal = PdSpace.S14, vertical = 10.dp)
            .testTag("db-update-bar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                message,
                style = if (arabic) PdType.Body.ar().copy(color = theme.textMain)
                else PdType.Body.copy(color = theme.textMain),
                fontWeight = FontWeight.Medium,
            )
            if (stage == DbStage.Downloading) {
                val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = theme.accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    progressLine(fraction, if (total > 0L) total else (meta?.bytes ?: 0L), arabic),
                    style = if (arabic) PdType.Caption.ar().copy(color = theme.textMuted)
                    else PdType.Caption.copy(color = theme.textMuted),
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(PdSpace.S8))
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
                    style = if (arabic) PdType.Caption.ar().copy(color = onAccent)
                    else PdType.Caption.copy(color = onAccent),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * Progress summary line: "34% من 59.5 ميجابايت" in Arabic, "34% of 59.5 MB" in English.
 * Uses clean BiDi isolation so Western digits, `%`, and Arabic units always read in natural order.
 */
internal fun progressLine(fraction: Float, bytes: Long, arabic: Boolean): String {
    val pct = "${(fraction * 100).toInt().coerceIn(0, 100)}%"
    // The same decimal megabyte as every other figure here: the progress line and the pack rows
    // must not disagree about how big the file is (his voice note, 21 Dec 2026).
    val sizeNum = String.format(Locale.US, "%.1f", bytes / 1_000_000.0)
    return if (arabic) {
        val unit = ArNum.unit("MB", true)
        "${rtlRun(pct)} من ${rtlRun("$sizeNum\u00A0$unit")}"
    } else {
        "$pct of $sizeNum MB"
    }
}

/**
 * Bytes formatted with Western digits and localized unit.
 *
 * Decimal megabytes, the same unit as the database page and the file itself. The old divisor was
 * 1048576, so every figure this app printed was a mebibyte wearing an "MB" label and understated
 * the file by about 5% (his voice note, 21 Dec 2026).
 */
internal fun mb(bytes: Long, arabic: Boolean): String =
    ArNum.measure(String.format(Locale.US, "%.1f", bytes / 1_000_000.0), "MB", arabic)

/**
 * The offer bar: a newer data file exists and waits for explicit user confirmation.
 */
@Composable
internal fun DbOfferBar(
    offer: CatalogueAutoUpdate.Offer,
    arabic: Boolean,
    onDownload: () -> Unit,
    onLater: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val onAccent = if (theme.accent.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White
    val names = offer.pending.joinToString(if (arabic) " و" else " and ") {
        if (arabic) it.part.labelAr else it.part.labelEn
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PdRadius.Input))
            .background(if (theme.isDark) theme.bgCard else Color.White)
            .padding(horizontal = PdSpace.S14, vertical = 10.dp)
            .testTag("db-offer-bar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                (if (arabic) "تحديث بيانات متاح: " else "Data update available: ") + names,
                style = if (arabic) PdType.Body.ar().copy(color = theme.textMain)
                else PdType.Body.copy(color = theme.textMain),
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                (if (arabic) "الحجم " else "Size ") + mb(offer.bytes, arabic) +
                    (if (arabic) " · لا شيء يُنزَّل قبل موافقتك" else " · nothing downloads until you agree"),
                style = if (arabic) PdType.Caption.ar().copy(color = theme.textMuted)
                else PdType.Caption.copy(color = theme.textMuted),
            )
        }
        Spacer(Modifier.width(PdSpace.S8))
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onLater() }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (arabic) "لاحقاً" else "Later",
                style = if (arabic) PdType.Caption.ar().copy(color = theme.textMuted)
                else PdType.Caption.copy(color = theme.textMuted),
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.width(6.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.accent)
                .clickable { onDownload() }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (arabic) "تنزيل" else "Download",
                style = if (arabic) PdType.Caption.ar().copy(color = onAccent)
                else PdType.Caption.copy(color = onAccent),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
