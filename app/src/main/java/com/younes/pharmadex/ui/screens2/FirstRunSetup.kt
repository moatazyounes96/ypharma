package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.PackPrefs
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.PdSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * The first run, in the three states the owner approved on 16 Dec 2026: before the download, while
 * it runs, and with the connection lost. Everything the user reads about size and progress comes
 * from the served manifests and the bytes on disk, never from a number written into the layout.
 *
 * The parts are the required medicine data and the company logos. A part that is not served yet has
 * no size and is left out rather than shown as zero.
 */
private enum class FirstRunState { Before, Downloading, Paused, Lost, NotStarted, Ready }

@Composable
internal fun FirstRunSetupScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onLater: () -> Unit,
    onReady: () -> Unit,
) {
    val ctx = LocalContext.current
    // The packs the first run installs, and only the ones that still exist as files (22 Dec 2026):
    // the medicines pack carries prices, logos, the legal classification and the search index now, so
    // offering Prices and Logos beside it advertised two downloads that no longer exist and inflated
    // the total he saw on the bar (his screenshot, 22 Dec 2026: 104.3 MB for a set that fetches far
    // less). Medicines is required; interactions and doses are on by default; leaflets are off by
    // default because they are the largest file. Each row carries its own switch, and the total is the
    // sum of the rows that are actually fetched.
    val parts = remember {
        listOf(
            DeviceDb.Part.Medicines,
            // The search index is part of the first run because the search reads it and nothing
            // else: a phone without it has no search at all (main, 23 Dec 2026).
            DeviceDb.Part.Search,
            // The product photos: one more file on the first run, and the card draws the box
            // instead of the drawn form once it is there (his ask, 23 Dec 2026).
            DeviceDb.Part.Images,
            DeviceDb.Part.Interactions,
            DeviceDb.Part.Doses,
            DeviceDb.Part.Leaflets,
        )
    }
    var chosen by remember { mutableStateOf(parts.associateWith { PackPrefs.isChosen(ctx, it) }) }
    var sizes by remember { mutableStateOf<Map<DeviceDb.Part, Long>>(emptyMap()) }
    var served by remember { mutableStateOf<List<DeviceDb.Part>>(emptyList()) }

    // The sizes come from the manifests the app would download from: one small request per part,
    // off the main thread, and a part that does not answer is simply not offered.
    LaunchedEffect(Unit) {
        val found = withContext(Dispatchers.IO) {
            val out = LinkedHashMap<DeviceDb.Part, Long>()
            for (p in parts) {
                val check = runCatching { DeviceDb.check(ctx.applicationContext, p) }.getOrNull()
                if (check is DeviceDb.Check.Newer) {
                    // The number on the card is the number that will be downloaded. When the build
                    // published a block index and this phone already holds most of the blocks, that
                    // is the missing blocks' own size, not the whole pack (26 Dec 2026).
                    val planned = runCatching {
                        com.younes.pharmadex.data.ChunkedFetch.plannedBytes(ctx.applicationContext, p, check.meta)
                    }.getOrNull()
                    out[p] = planned ?: check.meta.bytes
                }
            }
            out
        }
        sizes = found
        served = found.keys.toList()
    }

    val running = DbRun.running
    val onDisk = parts.associateWith { p -> File(ctx.filesDir, p.partName).length() }
    // Every file this screen installs is already on the phone. Then this is not a first run: showing
    // "Setting the app up for the first time", 0 MB and a Start button with nothing to start is what
    // he saw after updating to 1.0.21 while Settings said the data was current (Moa, 20 Dec 2026).
    // Only the parts that exist here: served by the Worker, or already partly on the phone.
    val rows = parts.filter { (sizes[it] ?: 0L) > 0L || (onDisk[it] ?: 0L) > 0L }
    // Everything below counts the packs the person kept on, never the ones they switched off: the
    // total, the progress, the completion state and the download itself all speak about the same
    // set of files, so switching a pack off cannot leave the screen claiming the rest is ready.
    val wanted = rows.filter { chosen[it] == true }
    val toInstall = served.ifEmpty { rows }.filter { chosen[it] == true }
    val allOnDisk = remember(DbRun.staticGeneration, DbRun.anyGeneration, chosen) {
        wanted.isNotEmpty() && wanted.all { com.younes.pharmadex.data.DeviceDb.hasDatabase(ctx, it) }
    }
    // Readiness is derived from the packs themselves: a pack that is on disk, opens with this
    // phone's key and answers a row. "Is the job still running" is not the question this screen
    // asks - it kept the screen on "Encrypting the file on this phone" for minutes after the trace
    // had every pack installed, encrypted and opening in 57 ms (his screenshot, 10:10, 23 Dec 2026).
    val packsReady = remember(DbRun.staticGeneration, DbRun.anyGeneration, chosen, DbRun.running) {
        wanted.isNotEmpty() && wanted.all {
            com.younes.pharmadex.data.PackStates.of(ctx, it).usable
        }
    }
    val received = wanted.sumOf { p ->
        val prog = DbRun.progressOf(p)?.done ?: 0L
        maxOf(prog, onDisk[p] ?: 0L)
    }
    val totalBytes = wanted.sumOf { sizes[it] ?: 0L }
    // The banner's flag, consumed here because this page owns the run. It waits until the page knows
    // what is served and what is still to install, and it never starts a second run over a live one.
    LaunchedEffect(rows, toInstall, running) {
        if (DbAutoStart.pending && !running && toInstall.isNotEmpty()) {
            DbAutoStart.pending = false
            DbRun.startSequential(ctx, toInstall)
        }
    }
    // Back on an unfinished first run used to drop straight to the launcher with nothing said (user
    // crawl, 21 Dec 2026); the fix then was to swallow it, which left a back button that looks dead
    // when pressed (his verdicts on 1.0.61, 22 Dec 2026). It now leaves this screen the same way the
    // "later" control does, so the app opens and the home banner offers the download again.
    androidx.activity.compose.BackHandler(enabled = !allOnDisk) { onLater() }
    val state = when {
        // Done is done: every pack this screen installs is installed and opens, whatever the job
        // object still thinks it is doing.
        packsReady -> FirstRunState.Ready
        running -> FirstRunState.Downloading
        // A failure before a single byte was written is its own state. It used to fall through to
        // Before, so the screen redrew exactly as it was: the person tapped Start, nothing changed,
        // and nothing said why (main, 18 Dec 2026). It does not claim a cause - no network, a 4xx
        // and a bad host look the same from here - it says the download did not start.
        DbRun.stage == DbStage.Failed && received <= 0L -> FirstRunState.NotStarted
        DbRun.stage == DbStage.Failed && received > 0L -> FirstRunState.Lost
        received > 0L && totalBytes > 0L && received < totalBytes -> FirstRunState.Paused
        allOnDisk -> FirstRunState.Ready
        else -> FirstRunState.Before
    }

    LaunchedEffect(DbRun.stage, DbRun.anyGeneration, packsReady) {
        if (packsReady || (!DbRun.running && DbRun.stage == DbStage.Ready)) onReady()
    }

    // The first-run card scrolls: at the largest system font its «بدء التنزيل» button fell below the
    // fold and a fresh install could not be set up at all (device frame, 26 Dec 2026).
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = PdSpace.ScreenPadding, vertical = 16.dp),
    ) {
        DdCard(
            tokens = tokens,
            radius = 24.dp,
            watermark = { DdWatermark(PdIcons.Download, tokens.brand.copy(alpha = 0.10f)) },
        ) {
            when (state) {
                FirstRunState.Before -> BeforeBody(
                    arabic = arabic,
                    tokens = tokens,
                    sizes = sizes,
                    served = rows,
                    totalBytes = totalBytes,
                    chosen = chosen,
                    onToggle = { p ->
                        val next = !(chosen[p] ?: false)
                        PackPrefs.setChosen(ctx, p, next)
                        chosen = chosen + (p to next)
                    },
                ) {
                    // 18 Dec: on the device sweep this button was tapped, the node was enabled and
                    // the tap landed inside its bounds, and DbRun.start never ran - with no line in
                    // the app's log saying whether the tap had arrived at all. This is that line, and
                    // it is the first thing in the handler on purpose: no state read, no early
                    // return, nothing that could swallow the handler before it is written.
                    //
                    // If it appears, the tap reached the composable and the defect is between here
                    // and DbRun.start. If it does not, the tap never reached the clickable, and the
                    // hunt belongs in the pointer path and in whatever sits above the card.
                    android.util.Log.i(
                        "PdDbRun",
                        "first-run start tapped: served=${served.size} rows=${rows.size} toStart=${toInstall.size}",
                    )
                    DbRun.startSequential(ctx, toInstall)
                }
                FirstRunState.Downloading -> DownloadingBody(arabic, tokens, rows, sizes, received, totalBytes) {
                    DbRun.stop()
                }
                FirstRunState.Paused -> PausedBody(arabic, tokens, rows, sizes, received, totalBytes) {
                    DbRun.startSequential(ctx, toInstall)
                }
                FirstRunState.Lost -> LostBody(arabic, tokens, rows, sizes, received, totalBytes) {
                    DbRun.startSequential(ctx, toInstall)
                }
                FirstRunState.NotStarted -> NotStartedBody(arabic, tokens) {
                    DbRun.startSequential(ctx, toInstall)
                }
                FirstRunState.Ready -> ReadyBody(arabic, tokens) { onReady() }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLater),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (arabic) "التنزيل لاحقًا" else "Download later",
                    style = ddSt(12f, FontWeight.Bold, tokens.textSecondary),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReadyBody(arabic: Boolean, tokens: DdTokens, onContinue: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.recessed),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(PdIcons.Download, null, tint = tokens.textPrimary, size = 22.dp)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (arabic) "قاعدة البيانات موجودة على الهاتف" else "The database is already on the phone",
                style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "كل الملفات محمَّلة ومتحقَّقة. لا يوجد ما يُنزَّل مرة أخرى."
                else "Every file is downloaded and verified. There is nothing left to download.",
                style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    DdPrimaryButton(
        label = if (arabic) "متابعة" else "Continue",
        tokens = tokens,
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BeforeBody(
    arabic: Boolean,
    tokens: DdTokens,
    sizes: Map<DeviceDb.Part, Long>,
    served: List<DeviceDb.Part>,
    totalBytes: Long,
    chosen: Map<DeviceDb.Part, Boolean>,
    onToggle: (DeviceDb.Part) -> Unit,
    onStart: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.recessed),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(PdIcons.Download, null, tint = tokens.textPrimary, size = 22.dp)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (arabic) "تجهيز التطبيق لأول مرة" else "Setting the app up for the first time",
                style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "ستنزّل بيانات الأدوية على هاتفك، وبعدها يمكنك البحث في أي وقت دون اتصال بالإنترنت."
                else "The medicine data is downloaded to your phone once. After that you can search at any time, offline.",
                style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    PartRows(arabic, tokens, served, sizes, emptyMap(), chosen, onToggle)
    Spacer(Modifier.height(8.dp))
    TotalRow(arabic, tokens, totalBytes)
    Spacer(Modifier.height(14.dp))
    DdPrimaryButton(
        label = if (arabic) "بدء التنزيل" else "Start the download",
        tokens = tokens,
        onClick = onStart,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        if (arabic) "يُفضّل استخدام شبكة Wi-Fi" else "A Wi-Fi connection is preferred",
        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun DownloadingBody(
    arabic: Boolean,
    tokens: DdTokens,
    parts: List<DeviceDb.Part>,
    sizes: Map<DeviceDb.Part, Long>,
    received: Long,
    totalBytes: Long,
    onPause: () -> Unit,
) {
    val pct = if (totalBytes > 0L) (received * 100 / totalBytes).toInt() else 0
    // The bytes are all here, and the file is now being verified, unsealed and encrypted. That step
    // took more than twenty seconds on his phone and the screen still said "Downloading the data"
    // with a Pause button, so it read as stuck at 100% (Moa, 20 Dec 2026). It says what it is doing.
    val finishing = totalBytes > 0L && received >= totalBytes
    // A stage is only shown while its job is alive. The screen kept the last phase it saw, so the
    // frame he photographed said "Encrypting the file on this phone" with "57.4 of 57.4 MB" while
    // the trace had the pack installed, proved, swapped and opening in 48 ms (his 1.0.85 report,
    // 23 Dec 2026). With the job gone the line reports the result instead of the work.
    val live = DbRun.running
    // The stage after the last byte, named and measured. The bar used to stay pinned at 100% for
    // over a hundred seconds with no stage, no error and no button at all, so the screen read as
    // hung (his QA, 21 Dec 2026). DbRun already publishes which stage is running and how far it is.
    val phase = if (finishing && live) DbRun.phase else null
    val phaseDone = DbRun.phaseDone
    val phaseTotal = DbRun.phaseTotal
    val phasePct = if (phaseTotal > 0L) ((phaseDone * 100) / phaseTotal).toInt().coerceIn(0, 100) else -1
    Text(
        if (finishing && phasePct >= 0) "$phasePct%" else "$pct%",
        style = ddSt(34f, FontWeight.ExtraBold, tokens.brand),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text(
        if (finishing && !live) {
            if (arabic) "تم التثبيت على هذا الجهاز" else "Installed on this phone"
        } else if (finishing) {
            when (phase) {
                "unpack" -> if (arabic) "جارٍ فك الضغط والتحقق من الملف..." else "Unpacking and verifying the file..."
                "secure" -> if (arabic) "جارٍ تشفير الملف على الجهاز..." else "Encrypting the file on this phone..."
                else -> if (arabic) "اكتمل التنزيل، جارٍ التحقق والتشفير..." else "Downloaded. Verifying and encrypting..."
            }
        } else {
            if (arabic) "جارٍ تنزيل البيانات" else "Downloading the data"
        },
        style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        if (arabic) "تم تنزيل ${mb(received)} من ${mb(totalBytes)} م.ب"
        else "${mb(received)} of ${mb(totalBytes)} MB downloaded",
        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
        progress = {
            when {
                finishing && phaseTotal > 0L -> (phaseDone.toFloat() / phaseTotal).coerceIn(0f, 1f)
                totalBytes > 0L -> (received.toFloat() / totalBytes).coerceIn(0f, 1f)
                else -> 0f
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = tokens.brand,
        trackColor = tokens.recessed,
    )
    Spacer(Modifier.height(14.dp))
    PartRows(arabic, tokens, parts, sizes, DbRun.parts.mapValues { it.value.done })
    Spacer(Modifier.height(12.dp))
    // Pause and stop mean different things here. While the bytes are moving it is a pause, and the
    // download resumes where it stopped. Once they have all arrived the work is local and cannot be
    // resumed by itself, so the button says stop, and the note says what a stop leaves behind.
    DdSecondaryButton(
        if (finishing) (if (arabic) "إيقاف" else "Stop") else (if (arabic) "إيقاف مؤقت" else "Pause"),
        tokens,
        onPause,
    )
    Spacer(Modifier.height(8.dp))
    Note(
        arabic,
        tokens,
        if (finishing) {
            if (arabic) "الإيقاف يترك الملف الذي نُزّل وتحقّق على الهاتف، ويُستكمل التحقق والتشفير في المحاولة التالية."
            else "Stopping keeps the file that has already downloaded and verified; the check and the encryption finish on the next attempt."
        } else {
            if (arabic) "إذا انقطع التنزيل، سيُستكمل من حيث توقف." else "If the download is interrupted, it continues from where it stopped."
        },
    )
}

@Composable
private fun PausedBody(
    arabic: Boolean,
    tokens: DdTokens,
    parts: List<DeviceDb.Part>,
    sizes: Map<DeviceDb.Part, Long>,
    received: Long,
    totalBytes: Long,
    onResume: () -> Unit,
) {
    val pct = if (totalBytes > 0L) (received * 100 / totalBytes).toInt() else 0
    Text(
        "$pct%",
        style = ddSt(34f, FontWeight.ExtraBold, tokens.textPrimary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text(
        if (arabic) "التنزيل متوقف مؤقتًا" else "Download paused",
        style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        if (arabic) "تم تنزيل ${mb(received)} من ${mb(totalBytes)} م.ب"
        else "${mb(received)} of ${mb(totalBytes)} MB downloaded",
        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    LinearProgressIndicator(
        progress = { if (totalBytes > 0L) (received.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = tokens.brand,
        trackColor = tokens.recessed,
    )
    Spacer(Modifier.height(14.dp))
    PartRows(arabic, tokens, parts, sizes, emptyMap())
    Spacer(Modifier.height(12.dp))
    DdPrimaryButton(
        label = if (arabic) "استئناف التنزيل" else "Resume the download",
        tokens = tokens,
        onClick = onResume,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The download never started: the attempt failed before a single byte was written.
 *
 * The screen used to redraw as the untouched "Start the download" card in this case, so a tap did
 * nothing visible and said nothing. It cannot tell a dead connection from a server that refused the
 * request, so it does not claim one; it says the download did not start and offers the retry.
 */
@Composable
private fun NotStartedBody(arabic: Boolean, tokens: DdTokens, onRetry: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(amber(tokens).copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(PdIcons.Info, null, tint = amber(tokens), size = 22.dp)
    }
    Spacer(Modifier.height(10.dp))
    Text(
        if (arabic) "لم يبدأ التنزيل" else "The download did not start",
        style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
    )
    Spacer(Modifier.height(4.dp))
    Text(
        if (arabic) {
            "لم يُكتب أي جزء من الملف. قد يكون السبب الاتصال أو الخادم، ولا يمكن تحديده من هنا. أعد المحاولة، وإن تكرر فتحقّق من اتصالك."
        } else {
            "No part of the file was written. The cause could be the connection or the server, and it cannot be told apart from here. Try again, and if it happens twice check your connection."
        },
        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.brand)
            .clickable(onClick = onRetry),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (arabic) "إعادة المحاولة" else "Try again",
            style = ddSt(13f, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color.White),
        )
    }
}

@Composable
private fun LostBody(
    arabic: Boolean,
    tokens: DdTokens,
    parts: List<DeviceDb.Part>,
    sizes: Map<DeviceDb.Part, Long>,
    received: Long,
    totalBytes: Long,
    onResume: () -> Unit,
) {
    val pct = if (totalBytes > 0L) (received * 100 / totalBytes).toInt() else 0
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(amber(tokens).copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(PdIcons.WifiOff, null, tint = amber(tokens), size = 22.dp)
    }
    Spacer(Modifier.height(10.dp))
    // Which file stopped and at which stage. "The connection dropped" was shown for every failure,
    // so a failed unpack or a rejected file read as a network fault and nobody could tell them apart
    // (his QA addendum, 21 Dec 2026). The stage comes from the part that actually failed.
    val stuck = parts.firstOrNull { DbRun.progressOf(it)?.stage == PartStage.Failed }
    val stuckProgress = stuck?.let { DbRun.progressOf(it) }
    Text(
        if (arabic) "توقّف التنزيل" else "The download stopped",
        style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
    )
    if (stuck != null) {
        Spacer(Modifier.height(2.dp))
        Text(
            (if (arabic) stuck.labelAr else stuck.labelEn) + " · " +
                when (stuckProgress?.error) {
                    PartError.NoSpace -> if (arabic) "لا توجد مساحة كافية" else "not enough space"
                    PartError.Untrusted -> if (arabic) "الملف غير موثوق" else "the file is not trusted"
                    PartError.BadFile -> if (arabic) "الملف غير سليم" else "the file is not intact"
                    else -> when (stuckProgress?.phase) {
                        "unpack" -> if (arabic) "أثناء فك الضغط" else "while unpacking"
                        "secure" -> if (arabic) "أثناء التشفير" else "while encrypting"
                        else -> if (arabic) "أثناء التنزيل" else "while downloading"
                    }
                },
            style = ddSt(12f, FontWeight.Bold, tokens.textSecondary),
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        if (arabic) "تحقّق من اتصالك ثم أعد المحاولة. لن تفقد ما تم تنزيله."
        else "Check your connection and try again. Nothing already downloaded is lost.",
        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
    )
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (arabic) com.younes.pharmadex.isolateNumbers("توقّف التنزيل عند $pct%") else "Stopped at $pct%",
            style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
            modifier = Modifier.weight(1f),
        )
        Text(
            if (arabic) com.younes.pharmadex.rtlRun("${mb(received)} م.ب") else "${mb(received)} MB",
            style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
        )
    }
    Spacer(Modifier.height(6.dp))
    LinearProgressIndicator(
        progress = { if (totalBytes > 0L) (received.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = amber(tokens),
        trackColor = tokens.recessed,
    )
    Spacer(Modifier.height(14.dp))
    PartRows(arabic, tokens, parts, sizes, emptyMap())
    Spacer(Modifier.height(12.dp))
    DdPrimaryButton(
        label = if (arabic) "استئناف التنزيل" else "Resume the download",
        tokens = tokens,
        onClick = onResume,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The three files, each with its own size or its own percentage, as the owner asked on 15 Dec. */
@Composable
private fun PartRows(
    arabic: Boolean,
    tokens: DdTokens,
    parts: List<DeviceDb.Part>,
    sizes: Map<DeviceDb.Part, Long>,
    done: Map<DeviceDb.Part, Long>,
    chosen: Map<DeviceDb.Part, Boolean> = emptyMap(),
    onToggle: ((DeviceDb.Part) -> Unit)? = null,
) {
    parts.forEach { p ->
        val total = sizes[p] ?: 0L
        val got = done[p] ?: 0L
        val pct = if (total > 0L && got > 0L) (got * 100 / total).toInt() else null
        val required = PackPrefs.required(p)
        val on = chosen[p] ?: false
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (arabic) p.labelAr else p.labelEn,
                    style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    when {
                        pct != null && pct > 0 -> "$pct%"
                        total > 0L -> "${mb(total)} م.ب".let { if (arabic) it else "${mb(total)} MB" }
                        else -> if (arabic) "في الانتظار" else "Waiting"
                    },
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                )
                // The switch the owner asked for: every pack can be kept or dropped before the download
                // starts, and the answer is kept on the phone. Medicines and the logos are required, so
                // they say so instead of offering a switch that would break search.
                if (onToggle != null) {
                    Spacer(Modifier.size(10.dp))
                    if (required) {
                        Text(
                            if (arabic) "مطلوب" else "Required",
                            style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                        )
                    } else {
                        // An optional pack that is off is not a broken switch: the row says so, and
                        // the switch keeps a visible off state instead of the pale track that read as
                        // disabled (QA round on 1.0.119, 24 Dec 2026).
                        Text(
                            if (arabic) "اختياري" else "Optional",
                            style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Switch(
                            checked = on,
                            onCheckedChange = { onToggle(p) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                                checkedTrackColor = tokens.brand,
                                uncheckedThumbColor = tokens.textSecondary.copy(alpha = 0.85f),
                                uncheckedTrackColor = tokens.textSecondary.copy(alpha = 0.30f),
                                uncheckedBorderColor = tokens.textSecondary.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("firstrun-toggle-${p.name.lowercase()}"),
                        )
                    }
                }
            }
            if (onToggle != null && !required && !on) {
                Text(
                    if (arabic) "اختياري: غير محسوب في الحجم الإجمالي، وتقدر تشغّله في أي وقت."
                    else "Optional: not counted in the total, and you can turn it on any time.",
                    style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                )
            }
        }
    }
}

@Composable
private fun TotalRow(arabic: Boolean, tokens: DdTokens, totalBytes: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (arabic) "الحجم الإجمالي" else "Total size",
            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.weight(1f),
        )
        Text(
            if (arabic) "${mb(totalBytes)} م.ب" else "${mb(totalBytes)} MB",
            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
        )
    }
}

@Composable
private fun Note(arabic: Boolean, tokens: DdTokens, text: String) {
    Text(
        text,
        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun DdSecondaryButton(label: String, tokens: DdTokens, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.recessed)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary))
    }
}

/**
 * Megabytes with one decimal, western digits in both languages, as the owner asked.
 *
 * Decimal megabytes (1,000,000 bytes), because that is what the label says and what the file
 * actually is: dividing by 1024 twice prints mebibytes under an "MB" label, which is why the page
 * said 31.0 MB for a 32,485,532-byte pack and 75.8 MB for a set that is really 79.5 MB (his voice
 * note, 21 Dec 2026: the numbers have to be the real ones for the file being fetched).
 */
private fun mb(bytes: Long): String =
    if (bytes <= 0L) "0" else String.format(Locale.US, "%.1f", bytes / 1_000_000.0)

/** The amber the board uses for the lost-connection state. */
private fun amber(tokens: DdTokens) = tokens.accentLookalike
