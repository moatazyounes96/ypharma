package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.PdTrace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The one blocking step after a pack installs: the pack on disk is encrypted before the app is used.
 *
 * His decision, 23 Dec 2026: "في الخلفيه ليه خليها قدامه عشان ميستخدمش التطبيق وقت التشفير". A copy
 * that runs behind the app is a copy competing with the search that is running in front of it, which
 * is exactly how a 5.5-second job became a 29-second one. So it is shown, with the real byte count,
 * and the app is not usable until it finishes.
 *
 * Drawn over the whole app, so nothing underneath is reachable. Resumable: an interrupted copy is
 * put back and started again on the next open, and a pack that is already encrypted costs nothing
 * here - the list is empty and this composable draws nothing at all.
 */
@Composable
fun DataSecuringScreen(arabic: Boolean) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<List<DeviceDb.Part>>(emptyList()) }
    var current by remember { mutableStateOf<DeviceDb.Part?>(null) }
    var done by remember { mutableLongStateOf(0L) }
    var total by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(DbRun.staticGeneration, DbRun.anyGeneration) {
        finished = false
        val list = withContext(Dispatchers.IO) { DeviceDb.partsAwaitingEncryption(ctx) }
        pending = list
        if (list.isEmpty()) {
            finished = true
            return@LaunchedEffect
        }
        for (part in list) {
            current = part
            done = 0L
            total = 0L
            val ok = DeviceDb.secureInForeground(ctx, part) { d, t ->
                done = d
                total = t
            }
            PdTrace.note("db.secure", "${part.key}: foreground securing ${if (ok) "done" else "failed"}")
        }
        current = null
        finished = true
    }

    if (finished || pending.isEmpty()) return
    val part = current ?: pending.firstOrNull() ?: return
    val fraction = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (arabic) "جارٍ تأمين البيانات" else "Securing your data",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = if (arabic) {
                    "سيب التطبيق مفتوح. لو قفلته، الخطوة هتبدأ تاني لما تفتحه."
                } else {
                    "Keep the app open. If you close it, this starts again when you reopen."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun megabytes(bytes: Long): String =
    String.format(Locale.US, "%.0f MB", bytes / 1048576.0)
