package com.younes.pharmadex.ui.screens2

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PickedDoc(val uri: Uri, val name: String, val mime: String, val size: Long)

/** One chosen document, as the screen draws it. */
data class VerificationFile(val name: String, val sizeLabel: String)

/** Everything the verification screen shows, with no state or coroutine behind it. */
data class VerificationUi(
    val arabic: Boolean = false,
    /** none | pending | under_review | rejected | verified */
    val status: String = "none",
    val reason: String = "",
    val loading: Boolean = false,
    val role: String = "pharmacist",
    val syndicate: String = "",
    val practice: String = "practicing",
    val files: List<VerificationFile> = emptyList(),
    val note: String = "",
    val busy: Boolean = false,
    val message: String? = null,
) {
    val pendingLike: Boolean get() = status == "pending" || status == "under_review"
    val verified: Boolean get() = status == "verified"
    /** The role card is only editable while there is something to submit or correct. */
    val roleEditable: Boolean get() = !pendingLike && !verified
    /** One document at least, and a syndicate number whenever the role needs one. */
    val canSubmit: Boolean
        get() = files.isNotEmpty() && (role == "patient" || role == "user" || syndicate.trim().isNotEmpty()) && !busy
}

/** Every tap the screen can raise. */
class VerificationActions(
    val onBack: () -> Unit = {},
    val onPickFiles: () -> Unit = {},
    val onRemoveFile: (Int) -> Unit = {},
    val onNote: (String) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onRole: (String) -> Unit = {},
    val onSyndicate: (String) -> Unit = {},
    val onPractice: (String) -> Unit = {},
)

/**
 * Professional verification, rebuilt to Moa's four-state mockup and the spec he sent with it
 * (11 Dec 2026). The four states are one screen: no request, under review, rejected, verified.
 *
 * The role, the syndicate number and the practice status now belong to the request: they are edited
 * in the two states that can still submit, and shown locked in the two that cannot. The documents
 * still go through the same upload and the same request call; the three professional fields are
 * written through the RPC that already exists for them, before the request goes out, and a failure
 * there stops the submission rather than filing a verification for details that were not saved.
 */
@Composable
fun VerificationScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    /**
     * Test-only: the status a frame should draw, so a screenshot can show a state the server answers
     * with. Null everywhere in the app, which reads the real status from the API.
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

    var role by remember { mutableStateOf(AuthStore.requestedRole()) }
    var syndicate by remember { mutableStateOf("") }
    var practice by remember { mutableStateOf("practicing") }
    // What the account holds right now, so a submission only writes the fields that actually moved.
    var savedRole by remember { mutableStateOf("") }
    var savedSyndicate by remember { mutableStateOf("") }
    var savedPractice by remember { mutableStateOf("") }

    fun t(ar: String, en: String) = if (arabic) ar else en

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
        if (status != "verified" && AuthStore.isVerified()) status = "verified"
        reason = d?.optString("decision_reason")?.takeIf { it != "null" }.orEmpty()
        loading = false
    }

    // The role, the syndicate number and the practice status come from the account, so the two
    // editable states open on what the person already has instead of on a guess.
    LaunchedEffect(Unit) {
        val r = CommunityApi.myAccount()
        val d = r.data
        if (r.ok && d != null) {
            role = d.optString("role", role).ifBlank { role }
            syndicate = if (d.isNull("syndicate_number")) "" else d.optString("syndicate_number").takeIf { it != "null" }.orEmpty()
            practice = d.optString("practice_status", "practicing").ifBlank { "practicing" }
            savedRole = role; savedSyndicate = syndicate; savedPractice = practice
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val out = picked.toMutableList()
        for (u in uris) {
            if (out.size >= CommunityApi.MAX_DOCS) { message = t("الحد الأقصى ${CommunityApi.MAX_DOCS} ملفات.", "Up to ${CommunityApi.MAX_DOCS} files."); break }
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
                mime !in CommunityApi.DOC_TYPES -> message = t("نوع الملف غير مدعوم: $name", "Unsupported file type: $name")
                size <= 0L || size > CommunityApi.MAX_DOC_BYTES -> message = t("الملف أكبر من 5 ميجابايت: $name", "File over 5 MB: $name")
                else -> out.add(PickedDoc(u, name, mime, size))
            }
        }
        picked = out
    }

    fun send() {
        if (busy) return
        busy = true; message = null
        scope.launch {
            // The three professional fields belong to the request (Moa's spec, 11 Dec): write the ones
            // that moved through the RPC that already owns them, and stop if the server refuses, so a
            // verification is never filed for details that were not saved.
            val moved = role != savedRole || syndicate != savedSyndicate || practice != savedPractice
            if (moved) {
                val p = CommunityApi.updateMyProfessional(role, syndicate.trim(), practice)
                if (!p.ok) {
                    message = if (p.error?.contains("LOCKED_VERIFIED") == true)
                        t("الحساب موثّق، لا يمكن تعديل البيانات.", "The account is verified and cannot be edited.")
                    else t("تعذر حفظ بيانات الدور والنقابة. حاول مرة أخرى.", "Couldn't save the role and syndicate details. Try again.")
                    busy = false
                    return@launch
                }
                savedRole = role; savedSyndicate = syndicate; savedPractice = practice
                AuthStore.saveRole(role)
            }
            val paths = mutableListOf<String>()
            for (d in picked) {
                val bytes = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(d.uri)?.use { it.readBytes() } }.getOrNull() }
                val up = if (bytes == null) null else CommunityApi.uploadVerificationDoc(bytes, d.mime)
                val upPath = up?.data?.takeIf { !it.isNull("path") }?.optString("path").orEmpty()
                if (up == null || !up.ok || upPath.isBlank() || upPath == "null") {
                    message = t("تعذر رفع ${d.name}. حاول مرة أخرى.", "Could not upload ${d.name}. Try again.")
                    busy = false; return@launch
                }
                paths.add(upPath)
            }
            val r = CommunityApi.requestVerification(paths, note)
            busy = false
            if (r.ok) {
                picked = emptyList(); note = ""
                message = t("تم إرسال الطلب للمراجعة.", "Request sent for review.")
                reload++
            } else message = t("تعذر إرسال الطلب. حاول مرة أخرى.", "Could not send the request. Please try again.")
        }
    }

    VerificationContent(
        ui = VerificationUi(
            arabic = arabic,
            status = status,
            reason = reason,
            loading = loading,
            role = role,
            syndicate = syndicate,
            practice = practice,
            files = picked.map { VerificationFile(it.name, sizeLabel(it.size, arabic)) },
            note = note,
            busy = busy,
            message = message,
        ),
        actions = VerificationActions(
            onBack = onBack,
            onPickFiles = { picker.launch(CommunityApi.DOC_TYPES.keys.toTypedArray()) },
            onRemoveFile = { i -> picked = picked.filterIndexed { idx, _ -> idx != i } },
            onNote = { if (it.length <= 2000) note = it },
            onSubmit = { send() },
            onRole = { role = it },
            onSyndicate = { syndicate = it },
            onPractice = { practice = it },
        ),
    )
}

/**
 * The size of the document the user just attached. The format is pinned to Locale.US so the digits
 * are Western on an Arabic-locale phone (a default-locale "%.1f" prints ٢٤٫١ there), and the unit is
 * worded for the language by ArNum like every other measure in the app.
 */
private fun sizeLabel(bytes: Long, arabic: Boolean): String = when {
    bytes >= 1024 * 1024 -> ArNum.measure(String.format(java.util.Locale.US, "%.1f", bytes / 1024.0 / 1024.0), "MB", arabic)
    bytes >= 1024 -> ArNum.measure((bytes / 1024).toString(), "KB", arabic)
    else -> ArNum.measure(bytes.toString(), "B", arabic)
}

/** The screen as it is drawn, in all four states. */
@Composable
fun VerificationContent(
    ui: VerificationUi,
    actions: VerificationActions,
    tokens: FourTokens = rememberFourThemeTokens(),
    modifier: Modifier = Modifier,
) {
    val arabic = ui.arabic
    FourCanvas(tokens, modifier) {
        Column(Modifier.fillMaxSize()) {
            VerificationHeader(tokens, arabic, actions.onBack)
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    when {
                        ui.pendingLike -> PendingStatusCard(ui, tokens)
                        ui.verified -> VerifiedStatusCard(ui, tokens)
                        ui.status == "rejected" -> RejectedStatusCard(ui, tokens)
                        else -> NoRequestStatusCard(ui, tokens)
                    }
                }
                item { RoleSyndicateCard(ui, actions, tokens) }
                if (ui.roleEditable) {
                    item { UploadDocumentsCard(ui, actions, tokens) }
                }
                val msg = ui.message
                if (msg != null) {
                    item {
                        Text(
                            msg,
                            style = fourStyle(arabic, 12f, FontWeight.SemiBold, tokens.textPrimary),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationHeader(tokens: FourTokens, arabic: Boolean, onBack: () -> Unit) {
    FourHeader(tokens) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(PdTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(shape)
                        .background(Color(0x1AFFFFFF))
                        .border(1.dp, Color(0x1AFFFFFF), shape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(
                        if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft,
                        contentDescription = if (arabic) "رجوع" else "Back",
                        tint = Color.White,
                        size = 20.dp,
                    )
                }
                com.younes.pharmadex.ui.components.PdWordmark(
                    sizeSp = 24f,
                    onDark = true,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Text(
                if (arabic) "توثيق الحساب" else "Account Verification",
                style = fourStyle(arabic, 16f, FontWeight.ExtraBold, Color.White, lineHeight = 20f),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** "حالة الطلب" on one side, the state's pill on the other. */
@Composable
private fun StatusHeaderRow(label: String, pill: @Composable () -> Unit, tokens: FourTokens, arabic: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textSecondary, lineHeight = 14f),
            modifier = Modifier.weight(1f),
        )
        pill()
    }
}

@Composable
private fun Pill(
    text: String,
    color: Color,
    fill: Color,
    arabic: Boolean,
    border: Color? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dot: Boolean = false,
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(fill)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (dot) Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        if (icon != null) PdIcon(icon, contentDescription = null, tint = color, size = 11.dp)
        Text(text, style = fourStyle(arabic, 10f, FontWeight.ExtraBold, color, lineHeight = 13f), maxLines = 1)
    }
}

private val Crimson = Color(0xFF0284C7)
private val CrimsonLift = Color(0xFFFB7185)
private val Emerald = Color(0xFF23B3BE)
private val EmeraldLift = Color(0xFF15A1F8)
private val Amber = Color(0xFFF59E0B)
private val AmberLift = Color(0xFFFBBF24)

// ------------------------------------------------------------------------------------------------
// State 1: no request
// ------------------------------------------------------------------------------------------------

@Composable
private fun NoRequestStatusCard(ui: VerificationUi, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Box(Modifier.fillMaxWidth()) {
            Watermark(
                icon = PdIcons.ShieldQuestion,
                tint = Color(0xFF94A3B8).copy(alpha = 0.14f),
                size = 80.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 8.dp,
                offsetY = 12.dp,
            )
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusHeaderRow(
                    if (arabic) "حالة الطلب" else "Request Status",
                    { Pill(if (arabic) "غير موثّق" else "Unverified", tokens.textSecondary, tokens.recessed, arabic, border = tokens.recessedBorder) },
                    tokens, arabic,
                )
                Text(
                    if (arabic) "لم يُرسل طلب" else "No request submitted",
                    style = fourStyle(arabic, 18f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 23f),
                )
                Text(
                    privacyText(arabic),
                    style = fourStyle(arabic, 12f, FontWeight.Normal, tokens.textSecondary, lineHeight = 18f),
                )
            }
        }
    }
}

private fun privacyText(arabic: Boolean) = if (arabic)
    "ارفع إثبات هويتك أو شهادتك المهنية (بطاقة نقابة، رخصة مزاولة، شهادة). تراجعها الإدارة وحدها، ولا تظهر لأي مستخدم آخر."
else
    "Upload your ID or professional credential (syndicate card, practice license, or certificate). Reviewed only by admins and never shown to other users."

// ------------------------------------------------------------------------------------------------
// State 2: under review
// ------------------------------------------------------------------------------------------------

@Composable
private fun PendingStatusCard(ui: VerificationUi, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Box(Modifier.fillMaxWidth()) {
            Watermark(
                icon = PdIcons.Schedule,
                tint = Amber.copy(alpha = 0.13f),
                size = 96.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 10.dp,
                offsetY = 14.dp,
            )
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StatusHeaderRow(
                    if (arabic) "حالة الطلب" else "Request Status",
                    {
                        Pill(
                            if (arabic) "قيد المراجعة" else "Pending Review",
                            if (tokens.isDark) AmberLift else Color(0xFFB45309),
                            Amber.copy(alpha = 0.15f), arabic,
                            border = Amber.copy(alpha = 0.25f), dot = true,
                        )
                    },
                    tokens, arabic,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (arabic) "قيد المراجعة" else "Under Review",
                        style = fourStyle(arabic, 18f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 23f),
                    )
                    Text(
                        if (arabic) "تم استلام طلبك ومستنداتك بنجاح، وتقوم الإدارة حالياً بمراجعتها بسرية تامة ولا تظهر لأي مستخدم آخر."
                        else "Your request and documents have been received and are under private admin review. They are never shown to other users.",
                        style = fourStyle(arabic, 12f, FontWeight.Normal, tokens.textSecondary, lineHeight = 18f),
                    )
                }
                // Three steps: sent, in review, verified. The middle one is the one that is happening.
                RecessedSurface(tokens) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StepCell(
                            label = if (arabic) "تم الإرسال" else "Submitted",
                            tokens = tokens, arabic = arabic,
                            circle = Emerald.copy(alpha = 0.15f),
                            icon = PdIcons.Check,
                            iconTint = if (tokens.isDark) EmeraldLift else Color(0xFF059669),
                            labelColor = tokens.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        StepCell(
                            label = if (arabic) "مراجعة الإدارة" else "Admin Review",
                            tokens = tokens, arabic = arabic,
                            circle = Amber,
                            icon = PdIcons.Schedule,
                            iconTint = Color.White,
                            labelColor = if (tokens.isDark) AmberLift else Color(0xFFB45309),
                            modifier = Modifier.weight(1f),
                        )
                        StepCell(
                            label = if (arabic) "التوثيق" else "Verified",
                            tokens = tokens, arabic = arabic,
                            circle = tokens.recessed,
                            icon = PdIcons.Verified,
                            iconTint = tokens.textSecondary,
                            labelColor = tokens.textSecondary,
                            modifier = Modifier.weight(1f).alpha(0.45f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCell(
    label: String,
    tokens: FourTokens,
    arabic: Boolean,
    circle: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(circle), contentAlignment = Alignment.Center) {
            PdIcon(icon, contentDescription = null, tint = iconTint, size = 14.dp)
        }
        Text(
            label,
            style = fourStyle(arabic, 10f, FontWeight.ExtraBold, labelColor, lineHeight = 13f),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------------------------------
// State 3: rejected
// ------------------------------------------------------------------------------------------------

@Composable
private fun RejectedStatusCard(ui: VerificationUi, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens, borderColor = Crimson.copy(alpha = 0.35f)) {
        Box(Modifier.fillMaxWidth()) {
            Watermark(
                icon = PdIcons.ShieldX,
                tint = Crimson.copy(alpha = 0.14f),
                size = 80.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 8.dp,
                offsetY = 12.dp,
            )
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusHeaderRow(
                    if (arabic) "حالة الطلب" else "Request Status",
                    {
                        Pill(
                            if (arabic) "مرفوض" else "Rejected",
                            if (tokens.isDark) CrimsonLift else Crimson,
                            Crimson.copy(alpha = 0.15f), arabic,
                            border = Crimson.copy(alpha = 0.25f),
                        )
                    },
                    tokens, arabic,
                )
                Text(
                    if (arabic) "مرفوض" else "Request Rejected",
                    style = fourStyle(arabic, 18f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 23f),
                )
                if (ui.reason.isNotBlank()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Crimson.copy(alpha = 0.10f))
                            .border(1.dp, Crimson.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PdIcon(
                            PdIcons.AlertCircle, contentDescription = null,
                            tint = if (tokens.isDark) CrimsonLift else Crimson, size = 16.dp
                        )
                        Text(
                            (if (arabic) "السبب: " else "Reason: ") + ui.reason,
                            style = fourStyle(
                                arabic, 12f, FontWeight.ExtraBold,
                                if (tokens.isDark) Color(0xFFFDA4AF) else Crimson, lineHeight = 17f,
                            ),
                        )
                    }
                }
                Text(
                    privacyText(arabic),
                    style = fourStyle(arabic, 12f, FontWeight.Normal, tokens.textSecondary, lineHeight = 18f),
                )
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------
// State 4: verified
// ------------------------------------------------------------------------------------------------

@Composable
private fun VerifiedStatusCard(ui: VerificationUi, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens, borderColor = Emerald.copy(alpha = 0.35f)) {
        Box(Modifier.fillMaxWidth()) {
            Watermark(
                icon = PdIcons.Verified,
                tint = Emerald.copy(alpha = 0.14f),
                size = 96.dp,
                alignment = Alignment.BottomEnd,
                offsetX = 10.dp,
                offsetY = 14.dp,
            )
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StatusHeaderRow(
                    if (arabic) "حالة الطلب" else "Request Status",
                    {
                        Pill(
                            if (arabic) "حساب موثّق" else "Verified Account",
                            if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
                            Emerald.copy(alpha = 0.15f), arabic,
                            border = Emerald.copy(alpha = 0.25f), icon = PdIcons.ShieldCheck,
                        )
                    },
                    tokens, arabic,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Emerald.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            PdIcons.Verified, contentDescription = null,
                            tint = if (tokens.isDark) EmeraldLift else Color(0xFF059669), size = 24.dp
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (arabic) "تم التوثيق" else "Account Verified",
                            style = fourStyle(arabic, 18f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 23f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            verifiedBadgeSubtitle(ui.role, arabic),
                            style = fourStyle(
                                arabic, 11f, FontWeight.SemiBold,
                                if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669), lineHeight = 15f,
                            ),
                        )
                    }
                }
                // The privacy line, not the upload line: this state has nothing to upload.
                RecessedSurface(tokens) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PdIcon(
                            PdIcons.Padlock, contentDescription = null,
                            tint = if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669), size = 16.dp
                        )
                        Text(
                            if (arabic) "مستنداتك محفوظة بسرية تامة لدى الإدارة فقط ولا تظهر لأي مستخدم آخر."
                            else "Your verification documents are kept strictly private with admins and are never visible to other users.",
                            style = fourStyle(arabic, 11f, FontWeight.Normal, tokens.textSecondary, lineHeight = 17f),
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Role and syndicate: editable before submission, locked after it
// ------------------------------------------------------------------------------------------------

private val Roles = listOf("patient", "pharmacist", "doctor", "dentist")
private val Practices = listOf("practicing", "student", "retired")

private fun roleLabel(key: String, arabic: Boolean) = when (key) {
    "pharmacist" -> if (arabic) "صيدلي" else "Pharmacist"
    "doctor" -> if (arabic) "طبيب" else "Doctor"
    "dentist" -> if (arabic) "طبيب أسنان" else "Dentist"
    else -> if (arabic) "مستخدم" else "User"
}

private fun verifiedBadgeSubtitle(role: String, arabic: Boolean) = when (role) {
    "doctor" -> if (arabic) "شارة الطبيب الموثّق مفعّلة على حسابك" else "Verified doctor badge is active on your profile"
    "dentist" -> if (arabic) "شارة طبيب الأسنان الموثّق مفعّلة على حسابك" else "Verified dentist badge is active on your profile"
    "pharmacist" -> if (arabic) "شارة الصيدلي الموثّق مفعّلة على حسابك" else "Verified pharmacist badge is active on your profile"
    else -> if (arabic) "شارة الحساب الموثّق مفعّلة على حسابك" else "Verified account badge is active on your profile"
}

private fun practiceLabel(key: String, arabic: Boolean) = when (key) {
    "student" -> if (arabic) "طالب" else "Student"
    "retired" -> if (arabic) "متقاعد" else "Retired"
    else -> if (arabic) "ممارس" else "Practicing"
}

@Composable
private fun RoleSyndicateCard(ui: VerificationUi, actions: VerificationActions, tokens: FourTokens) {
    val arabic = ui.arabic
    if (!ui.roleEditable) {
        // Locked: the three values that were submitted, as a read-only summary.
        SurfaceGlass(tokens) {
            Box(Modifier.fillMaxWidth()) {
                Watermark(
                    icon = PdIcons.Padlock,
                    tint = Emerald.copy(alpha = 0.09f),
                    size = 64.dp,
                    alignment = Alignment.BottomEnd,
                    offsetX = 8.dp,
                    offsetY = 12.dp,
                )
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "بيانات التوثيق المرسلة" else "Submitted Verification Details",
                            style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f),
                            modifier = Modifier.weight(1f),
                        )
                        Pill(
                            if (arabic) "مقفول" else "Locked",
                            tokens.textSecondary, tokens.recessed, arabic,
                            border = tokens.recessedBorder, icon = PdIcons.Padlock,
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LockedValue(if (arabic) "الدور" else "Role", roleLabel(ui.role, arabic), tokens, arabic, Modifier.weight(1f))
                        LockedValue(if (arabic) "رقم القيد" else "Syndicate #", ui.syndicate.ifBlank { "—" }, tokens, arabic, Modifier.weight(1f), ltr = true)
                        LockedValue(if (arabic) "الحالة" else "Status", practiceLabel(ui.practice, arabic), tokens, arabic, Modifier.weight(1f))
                    }
                }
            }
        }
        return
    }

    SurfaceGlass(tokens) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (arabic) "بيانات الدور والنقابة" else "Role & Syndicate Details",
                    style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (arabic) "مطلوب للتوثيق" else "Required",
                    style = fourStyle(arabic, 10f, FontWeight.Bold,
                        tokens.accent(Crimson, CrimsonLift), lineHeight = 13f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Roles.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { key ->
                            RolePill(
                                label = roleLabel(key, arabic),
                                selected = ui.role == key,
                                tokens = tokens, arabic = arabic,
                                modifier = Modifier.weight(1f),
                            ) { actions.onRole(key) }
                        }
                    }
                }
            }

            if (ui.role != "patient" && ui.role != "user") {
            Column {
                Text(
                    if (arabic) "رقم القيد بالنقابة" else "Syndicate registration number",
                    style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                )
                Spacer(Modifier.height(6.dp))
                SyndicateField(
                    value = ui.syndicate,
                    onChange = actions.onSyndicate,
                    placeholder = if (arabic) "مثال: 124" else "e.g. 124",
                    tokens = tokens, arabic = arabic,
                )
            }

            Column {
                Text(
                    if (arabic) "حالة المزاولة" else "Practice status",
                    style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Practices.forEach { key ->
                        PracticePill(
                            label = practiceLabel(key, arabic),
                            selected = ui.practice == key,
                            tokens = tokens, arabic = arabic,
                            modifier = Modifier.weight(1f),
                        ) { actions.onPractice(key) }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun LockedValue(
    label: String,
    value: String,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    ltr: Boolean = false,
) {
    RecessedSurface(tokens, modifier = modifier) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                label,
                style = fourStyle(arabic, 10f, FontWeight.SemiBold, tokens.textSecondary.copy(alpha = 0.8f), lineHeight = 13f),
                maxLines = 1,
            )
            val valueText: @Composable () -> Unit = {
                Text(
                    value,
                    style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f,
                        direction = if (ltr) TextDirection.Ltr else if (arabic) TextDirection.Rtl else TextDirection.Ltr),
                    maxLines = 1,
                )
            }
            if (ltr) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { valueText() }
            } else valueText()
        }
    }
}

@Composable
private fun RolePill(
    label: String,
    selected: Boolean,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(40.dp)
            .clip(shape)
            .background(if (selected) Crimson else tokens.recessed)
            .border(1.dp, if (selected) Crimson else tokens.recessedBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            if (selected) PdIcon(PdIcons.Check, contentDescription = null, tint = Color.White, size = 14.dp)
            Text(
                label,
                style = fourStyle(arabic, 12f, FontWeight.ExtraBold,
                    if (selected) Color.White else tokens.textSecondary, lineHeight = 16f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PracticePill(
    label: String,
    selected: Boolean,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) Crimson else tokens.recessed)
            .border(1.dp, if (selected) Crimson else tokens.recessedBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = fourStyle(arabic, 11f, FontWeight.ExtraBold,
                if (selected) Color.White else tokens.textSecondary, lineHeight = 15f),
            maxLines = 1,
        )
    }
}

/** The syndicate number: a Latin value on both screens, so it is drawn left to right in an LTR row. */
@Composable
private fun SyndicateField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    tokens: FourTokens,
    arabic: Boolean,
) {
    val shape = RoundedCornerShape(16.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, shape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { if (it.length <= 20) onChange(it) },
                singleLine = true,
                textStyle = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 17f,
                    direction = TextDirection.Ltr).copy(textAlign = TextAlign.Start),
                cursorBrush = SolidColor(Crimson),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                style = fourStyle(arabic, 12f, FontWeight.Medium,
                                    tokens.textSecondary.copy(alpha = 0.75f), lineHeight = 17f,
                                    direction = TextDirection.Ltr),
                            )
                        }
                        inner()
                    }
                },
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Documents
// ------------------------------------------------------------------------------------------------

@Composable
private fun UploadDocumentsCard(ui: VerificationUi, actions: VerificationActions, tokens: FourTokens) {
    val arabic = ui.arabic
    val resubmit = ui.status == "rejected"
    SurfaceGlass(tokens) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (arabic) "المستندات المطلوبة" else "Required Documents",
                    style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f),
                )
                Text(
                    if (arabic) "الملفات (حتى 5، كل ملف حتى 5 ميجابايت، JPG أو PNG أو WebP أو PDF)"
                    else "Up to 5 files, max 5 MB each (JPG, PNG, WebP, or PDF)",
                    style = fourStyle(arabic, 11f, FontWeight.Normal, tokens.textSecondary, lineHeight = 16f),
                )
            }

            Dropzone(
                tokens = tokens, arabic = arabic,
                enabled = !ui.busy && ui.files.size < 5,
                onClick = actions.onPickFiles,
            )

            ui.files.forEachIndexed { index, file ->
                FileRow(file, tokens, arabic, enabled = !ui.busy) { actions.onRemoveFile(index) }
            }

            Column {
                Text(
                    if (arabic) "ملاحظة (اختياري)" else "Note (optional)",
                    style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                )
                Spacer(Modifier.height(6.dp))
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .clip(shape)
                        .background(tokens.recessed)
                        .border(1.dp, tokens.recessedBorder, shape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = ui.note,
                        onValueChange = actions.onNote,
                        minLines = 3,
                        textStyle = fourStyle(arabic, 12f, FontWeight.SemiBold, tokens.textPrimary, lineHeight = 17f),
                        cursorBrush = SolidColor(Crimson),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (ui.note.isEmpty()) {
                                    Text(
                                        if (arabic) "أضف أي توضيح للإدارة..." else "Add any note for the review team...",
                                        style = fourStyle(arabic, 12f, FontWeight.Medium,
                                            tokens.textSecondary.copy(alpha = 0.75f), lineHeight = 17f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
            }

            SubmitButton(
                label = if (resubmit) (if (arabic) "إعادة إرسال الطلب" else "Resubmit request")
                        else (if (arabic) "إرسال للمراجعة" else "Submit for review"),
                enabled = ui.canSubmit,
                busy = ui.busy,
                tokens = tokens, arabic = arabic,
                onClick = actions.onSubmit,
            )
        }
    }
}

@Composable
private fun Dropzone(tokens: FourTokens, arabic: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val dash = tokens.recessedBorder
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.recessed)
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                    )
                )
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Crimson.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.UploadCloud, contentDescription = null, tint = tokens.accent(Crimson, CrimsonLift), size = 18.dp)
            }
            Text(
                if (arabic) "اختيار ملفات" else "Choose files",
                style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f),
            )
            Text(
                if (arabic) "بطاقة النقابة، رخصة المزاولة، أو الشهادة"
                else "Syndicate ID, practice license, or certificate",
                style = fourStyle(arabic, 10f, FontWeight.Medium, tokens.textSecondary.copy(alpha = 0.85f), lineHeight = 13f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FileRow(
    file: VerificationFile,
    tokens: FourTokens,
    arabic: Boolean,
    enabled: Boolean,
    onRemove: () -> Unit,
) {
    RecessedSurface(tokens, shape = RoundedCornerShape(16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(Emerald.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.FileCheck, contentDescription = null,
                    tint = if (tokens.isDark) EmeraldLift else Color(0xFF059669), size = 16.dp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        file.name,
                        style = fourStyle(arabic, 12f, FontWeight.Bold, tokens.textPrimary,
                            lineHeight = 16f, direction = TextDirection.Ltr),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(
                        file.sizeLabel,
                        style = fourStyle(arabic, 10f, FontWeight.Normal, tokens.textSecondary.copy(alpha = 0.85f),
                            lineHeight = 13f, direction = TextDirection.Ltr),
                    )
                }
            }
            Box(
                Modifier.size(28.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Close, contentDescription = null, tint = tokens.textSecondary, size = 13.dp)
            }
        }
    }
}

@Composable
private fun SubmitButton(
    label: String,
    enabled: Boolean,
    busy: Boolean,
    tokens: FourTokens,
    arabic: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(
                if (enabled) Crimson
                else if (tokens.isDark) Color(0x1FFFFFFF) else Color(0xFFE2E8F0)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PdIcon(
                PdIcons.Send, contentDescription = null,
                tint = if (enabled) Color.White else tokens.textSecondary.copy(alpha = 0.7f), size = 14.dp
            )
            Text(
                label,
                style = fourStyle(
                    arabic, 12f, FontWeight.ExtraBold,
                    if (enabled) Color.White else tokens.textSecondary.copy(alpha = 0.7f), lineHeight = 16f,
                ),
            )
        }
    }
}
