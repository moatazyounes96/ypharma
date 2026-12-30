package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.PdTrace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The one blocking step after a pack installs: the pack on disk is encrypted before the app is used.
 *
 * His decision, 23 Dec 2026: "في الخلفيه ليه خليها قدامه عشان ميستخدمش التطبيق وقت التشفير". A copy
 * that runs behind the app is a copy competing with the search in front of it, which is how a 5.5
 * second job became a 29 second one. So it is shown, with the real byte count, and the app is not
 * usable until it finishes.
 *
 * Two things this screen must never do, both learned from his screenshot on 23 Dec (logos at
 * 16 MB of 16 MB, 100%, frozen): it must not be restarted underneath a running copy - the effect is
 * keyed once for the life of the app and waits for pack changes only while it is idle - and a step
 * that fails or runs past its bound must say so with the reason and let him through, never sit on a
 * full bar. One job at a time is enforced in [DeviceDb.secureInForeground] as well, so nothing else
 * can start a second copy of the same file.
 */
@Composable
fun DataSecuringScreen(arabic: Boolean) {
    val ctx = LocalContext.current
    var active by remember { mutableStateOf<DeviceDb.Part?>(null) }
    var done by remember { mutableLongStateOf(0L) }
    var total by remember { mutableLongStateOf(0L) }
    var remaining by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<String?>(null) }
    var failedPart by remember { mutableStateOf<DeviceDb.Part?>(null) }
    var finished by remember { mutableStateOf(true) }
    var dismissed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        if (dismissed) return@LaunchedEffect
        var seen = DbRun.staticGeneration to DbRun.anyGeneration
        while (true) {
            val list = withContext(Dispatchers.IO) {
                // First: drop the packs this build no longer has (prices and logos were merged into
                // the medicines pack), so the step below can only ever see the four real ones.
                DeviceDb.retireUnusedPacks(ctx)
                DeviceDb.partsAwaitingEncryption(ctx)
            }
            PdTrace.note(
                "db.secure",
                "queue: " + (if (list.isEmpty()) "nothing to secure" else list.joinToString(",") { it.key }),
            )
            if (list.isEmpty()) {
                finished = true
                active = null
                failure = null
                failedPart = null
            } else {
                finished = false
                for ((index, part) in list.withIndex()) {
                    if (dismissed) break
                    active = part
                    failedPart = null
                    failure = null
                    done = 0L
                    total = 0L
                    remaining = list.size - index
                    val reason = DeviceDb.secureInForeground(ctx, part) { d, t ->
                        done = d
                        total = t
                    }
                    if (reason != null) {
                        // One pack that will not secure is that pack's problem, not the screen's: the
                        // loop used to stop here, so three packs updating together ended on a red
                        // screen with the other two never secured (his report, 23 Dec 2026). The
                        // failure is remembered and shown, and the rest carry on.
                        failure = reason
                        failedPart = part
                        PdTrace.note("db.secure", "${part.key} left unsecured: $reason")
                        continue
                    }
                    // Advance the moment a pack is done, so 100% is never where it stops.
                    active = null
                    done = 0L
                    total = 0L
                }
                if (failure == null && !dismissed) finished = true
            }
            if (failure != null || dismissed) break
            // Idle: wait for a pack to land before looking again. Never while a copy is running,
            // which is what restarting this effect on every DbRun change used to do.
            while (true) {
                delay(1500)
                val now = DbRun.staticGeneration to DbRun.anyGeneration
                if (now != seen) {
                    seen = now
                    break
                }
            }
        }
    }

    if (finished || dismissed) return

    val part = active ?: failedPart ?: return
    val fraction = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        Modifier
            .fillMaxSize()
            .background(ddTokens().canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (arabic) "جارٍ تأمين البيانات" else "Securing your data",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ddTokens().textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (arabic) {
                    "بنجهّز ${part.labelAr}. الخطوة دي لازم تخلص قبل ما تستخدم التطبيق."
                } else {
                    "Preparing ${part.labelEn}. This has to finish before you use the app."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ddTokens().textSecondary,
                textAlign = TextAlign.Center,
            )
            if (remaining > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (arabic) "فاضل $remaining" else "$remaining left",
                    style = MaterialTheme.typography.bodySmall,
                    color = ddTokens().textSecondary,
                )
            }
            Spacer(Modifier.height(20.dp))
            if (failure == null) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = ddTokens().brand,
                    trackColor = ddTokens().recessed,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (total > 0L) {
                        "${megabytes(done)} / ${megabytes(total)} · ${(fraction * 100).toInt()}%"
                    } else if (arabic) {
                        "بنجهّز…"
                    } else {
                        "preparing…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ddTokens().textSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (arabic) {
                        "سيب التطبيق مفتوح. لو قفلته، الخطوة هتبدأ تاني لما تفتحه."
                    } else {
                        "Keep the app open. If you close it, this starts again when you reopen."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ddTokens().textSecondary,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = if (arabic) "الخطوة دي ما كملتش" else "This step did not finish",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = ddTokens().accentDanger,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = failure ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = ddTokens().textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { attempt++ }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (arabic) "حاول تاني" else "Try again",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { dismissed = true }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (arabic) "متابعة" else "Continue",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ddTokens().textPrimary,
                        )
                    }
                }
            }
        }
    }
}

private fun megabytes(bytes: Long): String =
    String.format(Locale.US, "%.0f MB", bytes / 1048576.0)
