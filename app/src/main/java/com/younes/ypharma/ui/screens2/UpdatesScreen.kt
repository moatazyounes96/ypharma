package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppUpdate
import com.younes.ypharma.AppUpdater
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.graphics.Color

/** One released version and what changed in it. Kept in the app so the list works offline. */
private data class ReleaseNote(val version: String, val ar: List<String>, val en: List<String>)

private val RELEASES = listOf(
    ReleaseNote(
        "1.0.86",
        listOf(
            "الرسائل الخاصة: شات كامل مع حالة القراءة و«يكتب الآن» ومن متصل الآن.",
            "صور شخصية قابلة للاختيار لكل دور، وشارة توثيق موحّدة.",
            "شاشة البروفايل الجديدة: الاسم مع اللقب، البريد، وحالة التوثيق في مكان واحد."
        ),
        listOf(
            "Private messages: full chat with read state, typing and who is online.",
            "Pickable profile faces per role and one consistent verified badge.",
            "New profile screen: name with title, email and verification state in one place."
        )
    ),
    ReleaseNote(
        "1.0.79",
        listOf(
            "بطاقة الدواء: إزالة قسم More وتنسيق أفضل للعناوين.",
            "إعدادات المظهر: نمط قياسي وزجاجي، وألوان مميزة.",
            "إصلاحات في البحث والكتالوج."
        ),
        listOf(
            "Drug card: More section removed and cleaner headings.",
            "Appearance: standard and glass styles with accent colours.",
            "Search and catalogue fixes."
        )
    ),
    ReleaseNote(
        "1.0.63",
        listOf(
            "محرر منشورات جديد في Talk مع استطلاع رأي اختياري.",
            "توثيق الحساب للصيادلة برفع كارنيه النقابة.",
            "أداء أسرع في القوائم الطويلة."
        ),
        listOf(
            "New Talk post composer with an optional poll.",
            "Pharmacist verification by uploading the syndicate ID.",
            "Faster long lists."
        )
    )
)

/** Release notes arrive as one paragraph; each sentence becomes one bullet. */
private fun splitNotes(text: String?): List<String> =
    if (text.isNullOrBlank()) emptyList()
    else text.split(Regex("(?<=[.؟!])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }.take(8)

/**
 * The one place an update is offered. Check for update elsewhere only opens this page.
 * Download is verified (SHA-256 + signer) before Android is asked to install.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(arabic: Boolean = false, onBack: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = remember { AppUpdater.installedVersionName(ctx) }
    var checking by remember { mutableStateOf(false) }
    var upToDate by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }
    var remoteReleases by remember { mutableStateOf<List<Pair<String, List<String>>>>(emptyList()) }

    LaunchedEffect(arabic) {
        val rows = withContext(Dispatchers.IO) { AppUpdater.changelog(ctx) }
        if (rows.isNotEmpty()) {
            remoteReleases = rows.map { r ->
                val notes = if (arabic) (r.notesAr ?: r.notesEn) else (r.notesEn ?: r.notesAr)
                var lines = splitNotes(notes)
                if (lines.isEmpty()) {
                    val local = RELEASES.firstOrNull { it.version == r.versionName }
                    if (local != null) lines = if (arabic) local.ar else local.en
                }
                r.versionName to lines
            }.filter { it.second.isNotEmpty() }
        }
    }

    fun check() {
        checking = true; upToDate = false; failed = false; message = null
        scope.launch {
            when (val r = withContext(Dispatchers.IO) { AppUpdater.check(ctx) }) {
                is AppUpdater.Check.Available -> { update = r.update; checking = false }
                AppUpdater.Check.UpToDate -> { upToDate = true; checking = false }
                AppUpdater.Check.Failed -> { failed = true; checking = false }
            }
        }
    }

    fun download(u: AppUpdate) {
        progress = 0f; message = null
        scope.launch {
            when (val r = withContext(Dispatchers.IO) {
                AppUpdater.download(ctx, u) { d, t -> if (t > 0) progress = (d.toFloat() / t).coerceIn(0f, 1f) }
            }) {
                is AppUpdater.Download.Ready -> { file = r.file; message = if (arabic) "تم التحميل والتحقق. اضغط تثبيت." else "Downloaded and verified. Tap install." }
                AppUpdater.Download.HashMismatch -> message = if (arabic) "فشل التحقق من الملف. لم يتم التثبيت." else "File check failed. Nothing was installed."
                AppUpdater.Download.WrongSignature -> message = if (arabic) "توقيع الملف لا يطابق التطبيق. لم يتم التثبيت." else "Signature does not match. Nothing was installed."
                AppUpdater.Download.Failed -> message = if (arabic) "فشل التحميل. حاول مرة أخرى." else "Download failed. Try again."
            }
        }
    }

    Scaffold(containerColor = Color.Transparent, topBar = {
        TopAppBar(
            title = { Text(if (arabic) "التحديثات" else "Updates", fontWeight = FontWeight.Bold, color = YpColor.Navy) },
            navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = YpColor.Navy) } }
        )
    }) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface).padding(14.dp)) {
                Text(if (arabic) "الإصدار المثبّت" else "Installed version", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = YpColor.Navy)
                Text(current, fontSize = 13.sp, color = YpColor.TextMuted)
                Spacer(Modifier.height(8.dp))
                val u = update
                if (checking) {
                    Text(if (arabic) "جارٍ التحقق..." else "Checking...", fontSize = 12.sp, color = YpColor.TextMuted)
                } else if (upToDate) {
                    Text(if (arabic) "أنت على آخر إصدار" else "You are on the latest version", fontSize = 13.sp, color = YpColor.Navy)
                } else if (failed) {
                    Text(if (arabic) "تعذر التحقق. تأكد من الإنترنت." else "Could not check. Check your connection.", fontSize = 12.sp, color = YpColor.TextMuted)
                } else if (u != null) {
                    Text((if (arabic) "إصدار جديد: " else "New version: ") + u.versionName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = YpColor.Navy)
                    val notes = if (arabic) (u.notesAr ?: u.notesEn) else (u.notesEn ?: u.notesAr)
                    if (!notes.isNullOrBlank()) Text(notes, fontSize = 12.sp, color = YpColor.TextMuted, modifier = Modifier.padding(top = 4.dp))
                    if (progress > 0f && progress < 1f) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val f = file
                            if (f != null) { if (AppUpdater.canInstall(ctx)) AppUpdater.install(ctx, f) else AppUpdater.openInstallPermission(ctx) }
                            else download(u)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = YpShape.button,
                        colors = ButtonDefaults.buttonColors(containerColor = YpColor.NavyFill)
                    ) {
                        Text(if (file != null) (if (arabic) "تثبيت" else "Install") else (if (arabic) "تحميل التحديث" else "Download update"), fontSize = 13.sp)
                    }
                }
                message?.let { Text(it, fontSize = 12.sp, color = YpColor.Navy, modifier = Modifier.padding(top = 8.dp)) }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { check() }) {
                    Text(if (arabic) "تحقق من تحديث" else "Check for update", color = YpColor.Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Text(if (arabic) "ما الجديد" else "What's new", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = YpColor.Navy)
            val shown = if (remoteReleases.isNotEmpty()) remoteReleases
                        else RELEASES.map { it.version to (if (arabic) it.ar else it.en) }
            shown.forEach { rel ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface).padding(14.dp)) {
                    Text((if (arabic) "إصدار " else "Version ") + rel.first, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = YpColor.Navy)
                    Spacer(Modifier.height(6.dp))
                    rel.second.forEach { line ->
                        Row(Modifier.fillMaxWidth()) {
                            Text("•", fontSize = 13.sp, color = YpColor.MintDark)
                            Text(line, fontSize = 13.sp, color = YpColor.TextMuted, modifier = Modifier.padding(start = 6.dp))
                        }
                        Spacer(Modifier.height(3.dp))
                    }
                }
            }
        }
    }
}
