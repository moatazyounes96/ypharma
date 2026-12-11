package com.younes.ypharma.ui.screens2

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.theme.YpColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color

private data class PickedDoc(val uri: Uri, val name: String, val mime: String, val size: Long)

/**
 * Professional verification: the user uploads proof of identity or credentials (up to 5 files, 5 MB each,
 * JPG, PNG, WebP or PDF) to a private bucket, then sends a request. Only an admin can approve it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    /**
     * Test-only: the status a frame should draw, so a screenshot can show a state the server answers
     * with. Null everywhere in the app, which reads the real status from the API; nothing else about
     * the screen changes.
     */
    statusOverride: String? = null,
    reasonOverride: String? = null,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("none") }
    var reason by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(listOf<PickedDoc>()) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        if (statusOverride != null) {
            status = statusOverride
            reason = reasonOverride.orEmpty()
            loading = false
            return@LaunchedEffect
        }
        val r = CommunityApi.myVerification()
        val d = r.data
        status = d?.optString("status")?.takeIf { it.isNotBlank() && it != "null" } ?: "none"
        if (status != "verified" && com.younes.ypharma.data.AuthStore.isVerified()) status = "verified"
        reason = d?.optString("decision_reason")?.takeIf { it != "null" }.orEmpty()
        loading = false
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val out = picked.toMutableList()
        for (u in uris) {
            if (out.size >= CommunityApi.MAX_DOCS) { message = if (arabic) "الحد الأقصى ${CommunityApi.MAX_DOCS} ملفات." else "Up to ${CommunityApi.MAX_DOCS} files."; break }
            val mime = ctx.contentResolver.getType(u).orEmpty()
            var name = "file"; var size = 0L
            ctx.contentResolver.query(u, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) name = c.getString(ni) ?: name
                    if (si >= 0) size = c.getLong(si)
                }
            }
            when {
                mime !in CommunityApi.DOC_TYPES -> message = if (arabic) "نوع الملف غير مدعوم: $name" else "Unsupported file type: $name"
                size <= 0L || size > CommunityApi.MAX_DOC_BYTES -> message = if (arabic) "الملف أكبر من 5 ميجابايت: $name" else "File over 5 MB: $name"
                else -> out.add(PickedDoc(u, name, mime, size))
            }
        }
        picked = out
    }

    fun send() {
        busy = true; message = null
        scope.launch {
            val paths = mutableListOf<String>()
            for (d in picked) {
                val bytes = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(d.uri)?.use { it.readBytes() } }
                val up = if (bytes == null) null else CommunityApi.uploadVerificationDoc(bytes, d.mime)
                if (up == null || !up.ok) {
                    message = if (arabic) "تعذر رفع ${d.name}. حاول مرة أخرى." else "Could not upload ${d.name}. Try again."
                    busy = false; return@launch
                }
                paths.add(up.data!!.getString("path"))
            }
            val r = CommunityApi.requestVerification(paths, note)
            busy = false
            if (r.ok) { picked = emptyList(); note = ""; message = if (arabic) "تم إرسال الطلب للمراجعة." else "Request sent for review."; reload++ }
            else message = if (arabic) "تعذر إرسال الطلب (${r.error})." else "Could not send the request (${r.error})."
        }
    }

    val pendingLike = status == "pending" || status == "under_review"
    Scaffold(containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(if (arabic) "توثيق الحساب" else "Verify your account", fontWeight = FontWeight.Bold, color = YpColor.Navy) },
                navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = YpColor.Navy) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().background(YpColor.Surface, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (arabic) "حالة الطلب" else "Request status", color = YpColor.TextMuted, fontSize = 12.sp)
                Text(
                    if (loading) "…" else when (status) {
                        "verified" -> if (arabic) "تم التوثيق" else "Verified"
                        "pending" -> if (arabic) "قيد المراجعة" else "Pending review"
                        "under_review" -> if (arabic) "قيد المراجعة" else "Under review"
                        "rejected" -> if (arabic) "مرفوض" else "Rejected"
                        else -> if (arabic) "لم يُرسل طلب" else "No request yet"
                    }, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = YpColor.Navy
                )
                if (status == "rejected" && reason.isNotBlank()) Text((if (arabic) "السبب: " else "Reason: ") + reason, color = YpColor.TextMuted, fontSize = 13.sp)
                Text(
                    if (arabic) "ارفع إثبات هويتك أو شهادتك المهنية (بطاقة نقابة، رخصة مزاولة، شهادة). تراجعها الإدارة وحدها، ولا تظهر لأي مستخدم آخر."
                    else "Upload proof of identity or professional credentials (syndicate card, practice licence, certificate). Only the admin team can see them, and only an admin can approve the request.",
                    color = YpColor.TextMuted, fontSize = 13.sp
                )
            }
            if (status != "verified" && !pendingLike) {
                Column(Modifier.fillMaxWidth().background(YpColor.Surface, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (arabic) "الملفات (حتى 5، كل ملف حتى 5 ميجابايت، JPG أو PNG أو WebP أو PDF)" else "Files (up to 5, 5 MB each, JPG, PNG, WebP or PDF)", color = YpColor.Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    picked.forEach { d ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(d.name, color = YpColor.Navy, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            TextButton(onClick = { picked = picked - d }, enabled = !busy) { Text(if (arabic) "إزالة" else "Remove") }
                        }
                    }
                    OutlinedButton(onClick = { picker.launch(CommunityApi.DOC_TYPES.keys.toTypedArray()) }, enabled = !busy && picked.size < CommunityApi.MAX_DOCS, modifier = Modifier.fillMaxWidth()) {
                        Text(if (arabic) "اختيار ملفات" else "Choose files", color = YpColor.Navy)
                    }
                    OutlinedTextField(value = note, onValueChange = { if (it.length <= 2000) note = it }, label = { Text(if (arabic) "ملاحظة (اختياري)" else "Note (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2, enabled = !busy)
                    Button(onClick = { send() }, enabled = picked.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth()) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(if (status == "rejected") (if (arabic) "إعادة إرسال الطلب" else "Send again") else (if (arabic) "إرسال للمراجعة" else "Send for review"))
                    }
                }
            }
            message?.let { Text(it, color = YpColor.Navy, fontSize = 13.sp) }
        }
    }
}
