package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import android.provider.OpenableColumns
import org.json.JSONObject
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Edit account, rebuilt to the mockup Moa sent on 11 Dec 2026.
 *
 * Only the drawing changed. Every flow behind the screen is the one that was there: the same
 * AuthStore writes, the same CommunityApi profile calls, the same photo picker and crop, the same
 * verification lock that stops a verified account from editing its role or syndicate number, and the
 * same change-email and change-password screens.
 *
 * The screen is split in two so a frame can render it: [EditAccountScreen] owns the state and the
 * calls, [EditAccountContent] draws what it is handed and reports taps back.
 */

/** Everything the screen shows, with no state or coroutine behind it. */
data class EditAccountUi(
    val arabic: Boolean = false,
    val nameAr: String = "",
    val nameEn: String = "",
    val phone: String = "",
    val displayName: String = "",
    val handle: String = "",
    val initial: String = "Y",
    val avatar: android.graphics.Bitmap? = null,
    val verified: Boolean = false,
    val roleKey: String = "patient",
    val roleLabel: String = "",
    val locked: Boolean = false,
    val syndicate: String = "",
    val practice: String = "practicing",
    val email: String = "",
    val emailOpen: Boolean = false,
    val newEmail: String = "",
    val handleMsg: String? = null,
    val handleOk: Boolean? = null,
    val location: String = "",
    val bio: String = "",
    val specialties: List<String> = emptyList(),
    val specInput: String = "",
    val busy: Boolean = false,
    val needsVerify: Boolean = false,
    val msg: String? = null,
    val ok: Boolean = true,
    val pMsg: String? = null,
    val pOk: Boolean = true,
    val canSaveDetails: Boolean = false,
)

/** Every tap the screen can raise. Nothing here is decided in the UI. */
class EditAccountActions(
    val onBack: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onNameAr: (String) -> Unit = {},
    val onNameEn: (String) -> Unit = {},
    val onPhone: (String) -> Unit = {},
    val onSaveDetails: () -> Unit = {},
    val onRole: (String) -> Unit = {},
    val onSyndicate: (String) -> Unit = {},
    val onPractice: (String) -> Unit = {},
    val onSaveRole: () -> Unit = {},
    val onOpenVerification: () -> Unit = {},
    val onHandle: (String) -> Unit = {},
    val onLocation: (String) -> Unit = {},
    val onBio: (String) -> Unit = {},
    val onSpecInput: (String) -> Unit = {},
    val onAddSpec: () -> Unit = {},
    val onRemoveSpec: (String) -> Unit = {},
    val onSavePublic: () -> Unit = {},
    val onToggleEmail: () -> Unit = {},
    val onNewEmail: (String) -> Unit = {},
    val onSendEmailLink: () -> Unit = {},
    val onOpenPassword: () -> Unit = {},
)

@Composable
fun EditAccountScreen(arabic: Boolean = false, onBack: () -> Unit = {}, onOpenVerification: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var nameAr by remember { mutableStateOf(AuthStore.savedNameAr()) }
    var nameEn by remember { mutableStateOf(AuthStore.savedNameEn()) }
    var phone by remember { mutableStateOf(AuthStore.savedPhone()) }
    var email by remember { mutableStateOf(AuthStore.signedInId.orEmpty()) }
    var newEmail by remember { mutableStateOf("") }
    var emailOpen by remember { mutableStateOf(false) }
    var showPwScreen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }
    var pMsg by remember { mutableStateOf<String?>(null) }
    var pOk by remember { mutableStateOf(true) }
    val ctx = LocalContext.current
    var role by remember { mutableStateOf(AuthStore.requestedRole()) }
    var syndicate by remember { mutableStateOf("") }
    var practice by remember { mutableStateOf("practicing") }
    var vstatus by remember { mutableStateOf("none") }
    var avatar by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var cropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var needsVerify by remember { mutableStateOf(false) }
    var pHandle by remember { mutableStateOf("") }
    // The profile read lands after the screen is on the page, and it used to write the stored handle
    // over whatever the person had already typed - the QA saw a typed username replaced by the
    // generated one. Once the field has been touched, the network answer never overwrites it.
    var pHandleTouched by remember { mutableStateOf(false) }
    var pHandleMsg by remember { mutableStateOf<String?>(null) }
    var pHandleOk by remember { mutableStateOf<Boolean?>(null) }
    var pLocation by remember { mutableStateOf("") }
    var pBio by remember { mutableStateOf("") }
    var pSpec by remember { mutableStateOf<List<String>>(emptyList()) }
    var pSpecInput by remember { mutableStateOf("") }

    fun t(ar: String, en: String) = if (arabic) ar else en

    LaunchedEffect(Unit) {
        val pr = CommunityApi.myProfile()
        val pd = pr.data
        if (pr.ok && pd != null) {
            if (!pHandleTouched) pHandle = if (pd.isNull("handle")) "" else pd.optString("handle")
            pLocation = if (pd.isNull("location")) "" else pd.optString("location")
            pBio = if (pd.isNull("bio")) "" else pd.optString("bio")
            val arr = pd.optJSONArray("specialties")
            if (arr != null) {
                val l = ArrayList<String>()
                for (i in 0 until arr.length()) { val s = arr.optString(i); if (s.isNotBlank()) l.add(s) }
                pSpec = l
            }
        }
    }
    val locked = vstatus == "approved" || vstatus == "verified"
    suspend fun loadAvatar(path: String?) {
        if (path.isNullOrBlank()) return
        val b = CommunityApi.avatarBytes(path) ?: return
        avatar = android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)
    }
    LaunchedEffect(Unit) {
        val r = CommunityApi.myAccount()
        val d: JSONObject? = r.data
        if (r.ok && d != null) {
            role = d.optString("role", role).ifBlank { role }
            syndicate = if (d.isNull("syndicate_number")) "" else d.optString("syndicate_number").takeIf { it != "null" }.orEmpty()
            practice = d.optString("practice_status", "practicing").ifBlank { "practicing" }
            vstatus = d.optString("verification_status", "none")
            loadAvatar(d.optString("avatar_path").takeIf { it != "null" })
        }
    }
    // The server owns the username rules, so ask it while the person types and show the answer under the field.
    LaunchedEffect(pHandle) {
        val d = pHandle.trim()
        if (d.isEmpty()) { pHandleMsg = null; pHandleOk = null; return@LaunchedEffect }
        val shape = com.younes.pharmadex.data.Username.error(d, arabic)
        if (shape != null) { pHandleMsg = shape; pHandleOk = false; return@LaunchedEffect }
        pHandleMsg = null; pHandleOk = null
        kotlinx.coroutines.delay(450)
        val r = try { CommunityApi.handleCheck(d) } catch (_: Exception) { null }
        if (pHandle.trim() != d) return@LaunchedEffect
        val code = r?.data?.optString("error")?.takeIf { it.isNotBlank() }
        pHandleMsg = when (code) {
            null -> null
            "HANDLE_TAKEN" -> t("هذا الاسم محجوز، اختر غيره.", "That name is taken.")
            "HANDLE_RESERVED" -> t("هذا الاسم محجوز للنظام، اختر غيره.", "That name is reserved.")
            else -> t("من 3 إلى 30 حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية.", "3-30 characters: lowercase letters, digits, dot or underscore.")
        }
        pHandleOk = (r != null && r.ok && code == null)
    }
    // Picking a photo only opens the crop window; the upload and save happen by themselves once the crop is used.
    fun uploadAvatarBitmap(bmp: android.graphics.Bitmap) {
        if (busy) return
        busy = true; msg = null
        scope.launch {
            val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                java.io.ByteArrayOutputStream().use { out ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                    out.toByteArray()
                }
            }
            val up = CommunityApi.uploadAvatar(bytes, "image/jpeg")
            busy = false
            if (up.ok) {
                avatar = bmp; ok = true; msg = t("تم تحديث الصورة الشخصية.", "Profile photo updated.")
                com.younes.pharmadex.ui.components.MyAvatarState.invalidate()
                com.younes.pharmadex.ui.components.MyAvatarState.ensureLoaded()
                com.younes.pharmadex.ui.components.AuthorAvatarCache.invalidate()
            }
            else { ok = false; msg = t("تعذر رفع الصورة. حاول مرة أخرى.", "Couldn't upload the photo. Try again.") }
        }
    }

    // Files only: the system document picker, no camera capture.
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = ctx.contentResolver.getType(uri).orEmpty()
            var size = 0L
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) { val si = c.getColumnIndex(OpenableColumns.SIZE); if (si >= 0) size = c.getLong(si) }
            }
            when {
                mime !in CommunityApi.AVATAR_TYPES -> { ok = false; msg = t("نوع الملف غير مدعوم. استخدم JPG أو PNG أو WebP.", "Unsupported file type. Use JPG, PNG or WebP.") }
                size <= 0L || size > CommunityApi.MAX_AVATAR_BYTES -> { ok = false; msg = t("الصورة أكبر من 5 ميجابايت.", "The image is over 5 MB.") }
                else -> {
                    scope.launch {
                        val picked = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                val probe = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, probe) }
                                var sample = 1
                                while (probe.outWidth / sample > 2048 || probe.outHeight / sample > 2048) sample *= 2
                                val real = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                                val raw = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, real) } ?: return@runCatching null
                                val orient = ctx.contentResolver.openInputStream(uri)?.use {
                                    android.media.ExifInterface(it).getAttributeInt(
                                        android.media.ExifInterface.TAG_ORIENTATION,
                                        android.media.ExifInterface.ORIENTATION_NORMAL
                                    )
                                } ?: android.media.ExifInterface.ORIENTATION_NORMAL
                                val deg = when (orient) {
                                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                                    else -> 0f
                                }
                                if (deg == 0f) raw else {
                                    val m = android.graphics.Matrix().apply { postRotate(deg) }
                                    val rot = android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                    if (rot !== raw) raw.recycle()
                                    rot
                                }
                            }.getOrNull()
                        }
                        if (picked == null) { ok = false; msg = t("تعذر فتح الصورة.", "Couldn't open that image.") }
                        else cropSource = picked
                    }
                }
            }
        }
    }

    fun report(r: AuthStore.Result, success: String) {
        ok = r == AuthStore.Result.OK
        msg = when (r) {
            AuthStore.Result.OK -> success
            AuthStore.Result.BAD_ID, AuthStore.Result.EMPTY_ID -> t("اكتب بريدًا إلكترونيًا صحيحًا.", "Enter a valid email.")
            AuthStore.Result.SHORT_PASSWORD -> t("كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام.", "Use at least 8 characters with letters and numbers.")
            AuthStore.Result.SAME_PASSWORD -> t("كلمة المرور الجديدة يجب أن تختلف عن القديمة.", "The new password must be different from the old one.")
            AuthStore.Result.EXISTS -> t("هذا البريد مستخدم بالفعل.", "This email is already in use.")
            AuthStore.Result.SESSION_EXPIRED -> t("انتهت الجلسة. سجّل الدخول مرة أخرى.", "Your session expired. Sign in again.")
            AuthStore.Result.VALIDATION -> t("راجع البيانات التي كتبتها.", "Check the details you entered.")
            AuthStore.Result.RATE_LIMIT -> t("محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى.", "Too many attempts. Wait a minute and try again.")
            else -> t("تعذر الاتصال بالخادم. حاول مرة أخرى.", "Couldn't reach the server. Try again.")
        }
    }
    fun run(success: String, block: suspend () -> AuthStore.Result) {
        if (busy) return
        busy = true; msg = null
        scope.launch { val r = block(); busy = false; report(r, success) }
    }

    if (showPwScreen) {
        PasswordChangeScreen(arabic = arabic, email = AuthStore.signedInId.orEmpty(), onBack = { showPwScreen = false })
        return
    }

    val toCrop = cropSource
    if (toCrop != null) {
        AvatarCropDialog(
            source = toCrop,
            arabic = arabic,
            onCancel = { cropSource = null },
            onCropped = { cut -> cropSource = null; uploadAvatarBitmap(cut) }
        )
    }

    val summaryName = nameAr.ifBlank { nameEn }.ifBlank { pHandle }.ifBlank { t("حسابي", "My account") }
    val initial = (nameEn.ifBlank { nameAr }).ifBlank { pHandle }
        .ifBlank { AuthStore.signedInId.orEmpty() }.take(1).uppercase().ifBlank { "Y" }
    val roleLabel = when (role) {
        "doctor" -> t("طبيب", "Doctor")
        "pharmacist" -> t("صيدلي", "Pharmacist")
        "dentist" -> t("طبيب أسنان", "Dentist")
        else -> t("مستخدم", "User")
    }

    EditAccountContent(
        ui = EditAccountUi(
            arabic = arabic,
            nameAr = nameAr, nameEn = nameEn, phone = phone,
            displayName = summaryName, handle = pHandle, initial = initial, avatar = avatar,
            verified = locked, roleKey = role, roleLabel = roleLabel,
            locked = locked, syndicate = syndicate, practice = practice,
            email = AuthStore.signedInId.orEmpty(), emailOpen = emailOpen, newEmail = newEmail,
            handleMsg = pHandleMsg, handleOk = pHandleOk,
            location = pLocation, bio = pBio, specialties = pSpec, specInput = pSpecInput,
            busy = busy, needsVerify = needsVerify,
            msg = msg, ok = ok, pMsg = pMsg, pOk = pOk,
            canSaveDetails = nameAr.isNotBlank() || nameEn.isNotBlank(),
        ),
        actions = EditAccountActions(
            onBack = onBack,
            onPickPhoto = { avatarPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
            onNameAr = { nameAr = it },
            onNameEn = { nameEn = it },
            onPhone = { phone = it },
            onSaveDetails = {
                run(t("تم حفظ البيانات.", "Details saved.")) { AuthStore.updateAccount(nameAr, nameEn, phone) }
            },
            onRole = { if (!locked) { role = it; needsVerify = false } },
            onSyndicate = { if (!locked) syndicate = it },
            onPractice = { if (!locked) practice = it },
            onSaveRole = {
                // Verified accounts never reach the request: the button is not drawn, and the action
                // refuses even if it is somehow invoked.
                if (!busy && !locked) {
                    busy = true; msg = null
                    scope.launch {
                        val r = CommunityApi.updateMyProfessional(role, syndicate, practice)
                        busy = false
                        if (r.ok) {
                            AuthStore.saveRole(role); ok = true; needsVerify = role != "patient"
                            msg = if (needsVerify) t("تم الحفظ. قدّم طلب توثيق جديد لتفعيل الدور.", "Saved. Submit a new verification request to confirm the role.") else t("تم الحفظ.", "Saved.")
                        } else {
                            ok = false
                            msg = when {
                                r.error?.contains("LOCKED_VERIFIED") == true -> t("الحساب موثّق، لا يمكن التعديل.", "The account is verified and cannot be edited.")
                                r.error?.contains("INVALID_INPUT") == true -> t("راجع البيانات. رقم القيد مطلوب للأدوار المهنية.", "Check the details. A syndicate number is required for professional roles.")
                                else -> t("تعذر الحفظ. حاول مرة أخرى.", "Couldn't save. Try again.")
                            }
                        }
                    }
                }
            },
            onOpenVerification = onOpenVerification,
            onHandle = {
                pHandleTouched = true
                pHandle = com.younes.pharmadex.data.Username.typing(it)
            },
            onLocation = { if (it.length <= 80) pLocation = it },
            onBio = { if (it.length <= 400) pBio = it },
            onSpecInput = { if (it.length <= 40) pSpecInput = it },
            onAddSpec = {
                val s = pSpecInput.trim()
                if (s.isNotEmpty() && pSpec.size < 6 && pSpec.none { it.equals(s, true) }) { pSpec = pSpec + s; pSpecInput = "" }
            },
            onRemoveSpec = { pSpec = pSpec - it },
            onSavePublic = {
                if (!busy) {
                    val nameErr = com.younes.pharmadex.data.Username.error(pHandle, arabic)
                    if (nameErr != null) { pOk = false; pMsg = nameErr }
                    else {
                        busy = true; pMsg = null
                        scope.launch {
                            val r = CommunityApi.setMyProfile(pHandle.trim().lowercase(), pLocation.trim(), pBio.trim(), pSpec)
                            busy = false
                            val err = r.error ?: ""
                            pOk = r.ok
                            pMsg = if (r.ok) t("تم حفظ الملف العام.", "Public profile saved.")
                            else if (err.contains("HANDLE_TAKEN")) t("اسم المستخدم محجوز، جرّب غيره.", "That username is taken. Try another.")
                            else if (err.contains("HANDLE_RESERVED")) t("اسم المستخدم هذا محجوز للنظام.", "That username is reserved.")
                            else if (err.contains("HANDLE_INVALID")) t("اسم المستخدم من 3 إلى 30 حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية.", "Handle must be 3-30 characters: lowercase letters, digits, dot or underscore.")
                            else if (err.contains("HANDLE_COOLDOWN")) {
                                val d = com.younes.pharmadex.data.Username.cooldownDays(err) ?: com.younes.pharmadex.data.Username.COOLDOWN_DAYS
                                t("تقدر تغيّر اسم المستخدم بعد $d يوم.", "You can change your username in $d days.")
                            }
                            else if (err.contains("BIO_TOO_LONG")) t("النبذة أطول من 400 حرف.", "Bio is over 400 characters.")
                            else if (err.contains("LOCATION_TOO_LONG")) t("المكان أطول من 80 حرف.", "Location is over 80 characters.")
                            else if (err.contains("TOO_MANY_SPECIALTIES")) t("6 تخصصات كحد أقصى.", "Six specialties at most.")
                            else t("تعذر الحفظ. حاول مرة أخرى.", "Couldn't save. Try again.")
                        }
                    }
                }
            },
            onToggleEmail = { emailOpen = !emailOpen },
            onNewEmail = { newEmail = it },
            onSendEmailLink = {
                run(t("أرسلنا رابط التأكيد. يتغير البريد بعد تأكيده.", "Confirmation link sent. The email changes once you confirm it.")) { AuthStore.changeEmail(newEmail) }
            },
            onOpenPassword = { showPwScreen = true },
        ),
    )
}

/** The screen as it is drawn: header, five cards, no bottom bar. */
@Composable
fun EditAccountContent(
    ui: EditAccountUi,
    actions: EditAccountActions,
    tokens: FourTokens = rememberFourThemeTokens(),
    modifier: Modifier = Modifier,
) {
    val arabic = ui.arabic
    FourCanvas(tokens, modifier) {
        Column(Modifier.fillMaxSize()) {
            EditHeader(tokens, arabic, actions.onBack)
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                val stateMsg = ui.msg
                if (stateMsg != null) {
                    item { StatusBanner(stateMsg, ui.ok, tokens, arabic) }
                }
                item { IdentityCard(ui, actions, tokens) }
                item {
                    Section(if (arabic) "الدور والنقابة" else "ROLE AND SYNDICATE", tokens, arabic) {
                        RoleCard(ui, actions, tokens)
                    }
                }
                item {
                    Section(if (arabic) "البيانات الشخصية" else "PERSONAL DETAILS", tokens, arabic) {
                        PersonalCard(ui, actions, tokens)
                    }
                }
                item {
                    Section(if (arabic) "الملف العام" else "PUBLIC PROFILE", tokens, arabic) {
                        PublicProfileCard(ui, actions, tokens)
                    }
                }
                item {
                    Section(if (arabic) "أمان الحساب" else "ACCOUNT SECURITY", tokens, arabic) {
                        SecurityCard(ui, actions, tokens)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditHeader(tokens: FourTokens, arabic: Boolean, onBack: () -> Unit) {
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
                if (arabic) "تعديل الحساب" else "Edit account",
                style = fourStyle(arabic, 16f, FontWeight.ExtraBold, Color.White, lineHeight = 20f),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Section(
    label: String,
    tokens: FourTokens,
    arabic: Boolean,
    content: @Composable () -> Unit,
) {
    Column {
        FourSectionLabel(label, tokens, arabic)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun StatusBanner(text: String, ok: Boolean, tokens: FourTokens, arabic: Boolean) {
    val tint = if (ok) Color(0xFF23B3BE) else Color(0xFFE11D48)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val bannerInk = if (ok) {
            if (tokens.isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
        } else {
            if (tokens.isDark) Color(0xFFFDA4AF) else Color(0xFF9F1239)
        }
        Text(
            text,
            style = fourStyle(arabic, 12f, FontWeight.SemiBold, bannerInk),
        )
    }
}

// ------------------------------------------------------------------------------------------------
// 1. Photo and identity
// ------------------------------------------------------------------------------------------------

@Composable
private fun IdentityCard(ui: EditAccountUi, actions: EditAccountActions, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        // The card clips its own content, so a tilted watermark can never leave the rounded corner.
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
            Watermark(
                icon = PdIcons.Verified,
                tint = Color(0xFF23B3BE).copy(alpha = if (tokens.isDark) 0.11f else 0.09f),
                size = 80.dp,
                alignment = Alignment.TopEnd,
            )
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(80.dp)) {
                    // 4dp ring around the photo: white at 80% on the light themes, 10% on the dark ones.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(if (tokens.isDark) Color(0x1AFFFFFF) else Color(0xCCFFFFFF))
                            .padding(4.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFFBE123C)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = ui.avatar
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Text(
                                    ui.initial,
                                    style = fourStyle(arabic, 24f, FontWeight.ExtraBold, Color.White, lineHeight = 26f),
                                )
                            }
                        }
                    }
                    // Camera button: the only way to the picker, and it opens the same picker as before.
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (tokens.isDark) Color.White else Color(0xFF141926))
                            .border(2.dp, if (tokens.isDark) Color(0xFF18181B) else Color.White, CircleShape)
                            .clickable(onClick = actions.onPickPhoto),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            PdIcons.Camera, contentDescription = null,
                            tint = if (tokens.isDark) Color(0xFF141926) else Color.White, size = 14.dp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    ui.displayName,
                    style = fourStyle(arabic, 18f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 23f),
                )
                if (ui.handle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "@${ui.handle}",
                        style = fourStyle(arabic, 12f, FontWeight.SemiBold, tokens.textSecondary,
                            lineHeight = 16f, direction = TextDirection.Ltr),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (ui.verified) VerifiedChip(tokens, arabic)
                    RoleChip(ui.roleLabel, tokens, arabic)
                }
                Spacer(Modifier.height(14.dp))
                UploadButton(!ui.busy, tokens, arabic, actions.onPickPhoto)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "JPG أو PNG أو WebP، بحد أقصى 5 ميجابايت."
                    else "JPG, PNG or WebP, up to 5 MB.",
                    style = fourStyle(arabic, 10f, FontWeight.Medium, tokens.textSecondary.copy(alpha = 0.85f), lineHeight = 13f),
                )
            }
        }
    }
}

@Composable
private fun VerifiedChip(tokens: FourTokens, arabic: Boolean) {
    val green = Color(0xFF23B3BE)
    val text = if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669)
    Row(
        Modifier
            .clip(CircleShape)
            .background(green.copy(alpha = 0.12f))
            .border(1.dp, green.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PdIcon(PdIcons.ShieldCheck, contentDescription = null, tint = text, size = 12.dp)
        Text(
            if (arabic) "موثّق" else "Verified",
            style = fourStyle(arabic, 11f, FontWeight.ExtraBold, text, lineHeight = 14f),
        )
    }
}

@Composable
private fun RoleChip(label: String, tokens: FourTokens, arabic: Boolean) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        Text(label, style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textSecondary, lineHeight = 14f))
    }
}

@Composable
private fun UploadButton(enabled: Boolean, tokens: FourTokens, arabic: Boolean, onClick: () -> Unit) {
    val accent = tokens.accent(Color(0xFF0284C7), Color(0xFFFB7185))
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PdIcon(PdIcons.Upload, contentDescription = null, tint = accent, size = 14.dp)
            Text(
                if (arabic) "رفع صورة من الملفات" else "Upload a photo from files",
                style = fourStyle(arabic, 12f, FontWeight.ExtraBold, accent, lineHeight = 16f),
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// 2. Role and syndicate
// ------------------------------------------------------------------------------------------------

@Composable
private fun RoleCard(ui: EditAccountUi, actions: EditAccountActions, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
            Watermark(
                icon = PdIcons.Padlock,
                tint = Color(0xFF23B3BE).copy(alpha = if (tokens.isDark) 0.09f else 0.08f),
                size = 80.dp,
                alignment = Alignment.BottomEnd,
            )
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (ui.locked) LockedBanner(tokens, arabic)

                val roles = listOf(
                    "patient" to (if (arabic) "مستخدم" else "User"),
                    "pharmacist" to (if (arabic) "صيدلي" else "Pharmacist"),
                    "doctor" to (if (arabic) "طبيب" else "Doctor"),
                    "dentist" to (if (arabic) "طبيب أسنان" else "Dentist"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    roles.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (key, label) ->
                                OptionCell(
                                    label = label,
                                    selected = ui.roleKey == key,
                                    enabled = !ui.locked,
                                    height = 40.dp,
                                    tokens = tokens,
                                    arabic = arabic,
                                    modifier = Modifier.weight(1f),
                                    onClick = { actions.onRole(key) },
                                )
                            }
                        }
                    }
                }

                if (ui.roleKey != "patient") {
                    Column {
                        Text(
                            if (arabic) "رقم القيد بالنقابة" else "Syndicate registration number",
                            style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                        )
                        Spacer(Modifier.height(6.dp))
                        FourField(
                            value = ui.syndicate,
                            onChange = actions.onSyndicate,
                            tokens = tokens,
                            arabic = arabic,
                            ltr = true,
                            kb = KeyboardType.Number,
                            maxLength = 20,
                            enabled = !ui.locked,
                            // A verified account does not get an editable field here: no keyboard, no
                            // caret, no paste. It is drawn as a value that reads as locked, which is
                            // also what a screen reader is told.
                            readOnly = ui.locked,
                            lockedLabel = if (arabic) "مقفول بعد التوثيق" else "Locked after verification",
                            height = 44.dp,
                            alpha = if (ui.locked) 0.8f else 1f,
                            trailing = {
                                if (ui.locked) {
                                    PdIcon(PdIcons.Padlock, contentDescription = null, tint = tokens.textSecondary, size = 14.dp)
                                }
                            },
                        )
                    }
                    val practices = listOf(
                        "practicing" to (if (arabic) "ممارس" else "Practicing"),
                        "student" to (if (arabic) "طالب" else "Student"),
                        "retired" to (if (arabic) "متقاعد" else "Retired"),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        practices.forEach { (key, label) ->
                            OptionCell(
                                label = label,
                                selected = ui.practice == key,
                                enabled = !ui.locked,
                                height = 36.dp,
                                tokens = tokens,
                                arabic = arabic,
                                modifier = Modifier.weight(1f),
                                onClick = { actions.onPractice(key) },
                            )
                        }
                    }
                }

                if (!ui.locked) {
                    PrimaryButton(if (arabic) "حفظ الدور والنقابة" else "Save role and syndicate", !ui.busy, tokens, arabic, actions.onSaveRole)
                }
                if (ui.needsVerify) {
                    SecondaryButton(if (arabic) "تقديم طلب توثيق جديد" else "Submit a new verification request", tokens, arabic, actions.onOpenVerification)
                }
            }
        }
    }
}

@Composable
private fun LockedBanner(tokens: FourTokens, arabic: Boolean) {
    val green = Color(0xFF23B3BE)
    val text = if (tokens.isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(green.copy(alpha = 0.10f))
            .border(1.dp, green.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PdIcon(PdIcons.Padlock, contentDescription = null, tint = if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669), size = 16.dp)
        Text(
            if (arabic) "حسابك موثّق، لذلك تم قفل الدور ورقم القيد بالنقابة. تواصل مع فريق الإدارة لتعديلهما."
            else "Your account is verified, so role and syndicate number are locked. Contact the admin team to change them.",
            style = fourStyle(arabic, 11f, FontWeight.Medium, text, lineHeight = 17f),
        )
    }
}

/** One cell of the role or practice grid: picked carries the check and the fill, the rest fade back. */
@Composable
private fun OptionCell(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    height: Dp,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val alpha = if (enabled) 1f else if (selected) 1f else 0.55f
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(if (selected) tokens.selectedFill else tokens.recessed)
            .border(1.dp, if (selected) tokens.selectedBorder else tokens.recessedBorder, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { if (!enabled) disabled() },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            if (selected) {
                PdIcon(
                    PdIcons.Check, contentDescription = null,
                    tint = if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669), size = 14.dp
                )
            }
            Text(
                label,
                style = fourStyle(
                    arabic, 12f,
                    if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                    if (selected) tokens.selectedText else tokens.textSecondary.copy(alpha = alpha),
                    lineHeight = 16f,
                ),
                maxLines = 1,
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// 3. Personal details
// ------------------------------------------------------------------------------------------------

@Composable
private fun PersonalCard(ui: EditAccountUi, actions: EditAccountActions, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FourField(
                value = ui.nameAr, onChange = actions.onNameAr, tokens = tokens, arabic = arabic,
                label = if (arabic) "الاسم (بالعربية)" else "Name (Arabic)",
            )
            FourField(
                value = ui.nameEn, onChange = actions.onNameEn, tokens = tokens, arabic = arabic,
                label = if (arabic) "الاسم (بالإنجليزية)" else "Name (English)", ltr = true,
            )
            FourField(
                value = ui.phone, onChange = actions.onPhone, tokens = tokens, arabic = arabic,
                label = if (arabic) "رقم الهاتف" else "Phone", ltr = true, kb = KeyboardType.Phone,
            )
            PrimaryButton(
                if (arabic) "حفظ البيانات" else "Save details",
                !ui.busy && ui.canSaveDetails, tokens, arabic, actions.onSaveDetails,
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// 4. Public profile
// ------------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicProfileCard(ui: EditAccountUi, actions: EditAccountActions, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (arabic) "هذه البيانات تظهر للأعضاء الآخرين في talk." else "This is what other members see in Talk.",
                style = fourStyle(arabic, 11f, FontWeight.Medium, tokens.textSecondary, lineHeight = 16f),
            )

            // Username: fixed @, the value itself is Latin and reads left to right, availability on the end.
            Column {
                FourField(
                    value = ui.handle,
                    onChange = actions.onHandle,
                    tokens = tokens,
                    arabic = arabic,
                    ltr = true,
                    label = if (arabic) "اسم المستخدم" else "Username",
                    maxLength = 30,
                    leading = {
                        Text("@", style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textSecondary, lineHeight = 16f, direction = TextDirection.Ltr))
                    },
                    trailing = {
                        if (ui.handleOk == true) {
                            Text(
                                if (arabic) "متاح" else "Available",
                                style = fourStyle(arabic, 10f, FontWeight.ExtraBold, if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669), lineHeight = 13f),
                            )
                        }
                    },
                )
                val handleMsg = ui.handleMsg
                if (handleMsg != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        handleMsg,
                        style = fourStyle(arabic, 11f, FontWeight.Medium, Color(0xFFE11D48), lineHeight = 15f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Two runs, not one string. "6 / 30" inside an Arabic sentence is a number, a slash and
                // another number; bidi gives the slash the paragraph's direction, so the pair came out
                // as "30 / 6". The counter is its own LTR run, the sentence keeps the page's direction,
                // and the row places them in the page's order: counter first in both languages.
                val counterColor =
                    if (ui.handle.length > 30) Color(0xFFE11D48) else tokens.textSecondary.copy(alpha = 0.85f)
                Row {
                    Text(
                        "${ui.handle.length} / 30",
                        style = fourStyle(arabic, 10f, FontWeight.Medium, counterColor,
                            lineHeight = 13f, direction = TextDirection.Ltr),
                    )
                    // 2dp, not 4: the mockup has one word space between the pair and the sentence, and
                    // at 10sp a 4dp gap reads as two.
                    Spacer(Modifier.width(2.dp))
                    Text(
                        if (arabic) "حرفاً. يمكن تغييره مرة كل 40 يوماً."
                        else "characters. It can be changed once every 40 days.",
                        style = fourStyle(arabic, 10f, FontWeight.Medium, counterColor, lineHeight = 13f),
                    )
                }
            }

            FourField(
                value = ui.location, onChange = actions.onLocation, tokens = tokens, arabic = arabic,
                label = if (arabic) "المكان" else "Location",
                placeholder = if (arabic) "مثال: البحيرة، مصر" else "e.g. Beheira, Egypt",
            )

            // Short bio, with its counter in the label row.
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (arabic) "نبذة قصيرة" else "Short bio",
                        style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                        modifier = Modifier.weight(1f),
                    )
                    // The same rule as the username counter: the pair is one LTR run so the two numbers
                    // cannot swap places in an Arabic row.
                    Text(
                        "${ui.bio.length} / 400",
                        style = fourStyle(arabic, 10f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.85f),
                            lineHeight = 13f, direction = TextDirection.Ltr),
                    )
                }
                Spacer(Modifier.height(6.dp))
                FourField(
                    value = ui.bio, onChange = actions.onBio, tokens = tokens, arabic = arabic,
                    singleLine = false, minLines = 3, height = null, maxLength = 400,
                )
            }

            // Specialties: type one, add it, and it becomes a chip with its own remove control.
            Column {
                Text(
                    if (arabic) "التخصصات" else "Specialties",
                    style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FourField(
                        value = ui.specInput, onChange = actions.onSpecInput, tokens = tokens, arabic = arabic,
                        placeholder = if (arabic) "مثال: صيدلة إكلينيكية" else "e.g. Cardiology",
                        height = 40.dp, maxLength = 40,
                        modifier = Modifier.weight(1f),
                    )
                    AddButton(
                        enabled = ui.specInput.isNotBlank() && ui.specialties.size < 6,
                        tokens = tokens, arabic = arabic, onClick = actions.onAddSpec,
                    )
                }
                if (ui.specialties.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ui.specialties.forEach { spec ->
                            SpecialtyChip(spec, tokens, arabic) { actions.onRemoveSpec(spec) }
                        }
                    }
                }
            }

            PrimaryButton(
                if (arabic) "حفظ الملف العام" else "Save public profile",
                !ui.busy, tokens, arabic, actions.onSavePublic,
            )
            val publicMsg = ui.pMsg
            if (publicMsg != null) {
                Text(
                    publicMsg,
                    style = fourStyle(
                        arabic, 12f, FontWeight.SemiBold,
                        if (ui.pOk) (if (tokens.isDark) Color(0xFF6EE7B7) else Color(0xFF059669)) else Color(0xFFE11D48),
                        lineHeight = 16f,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AddButton(enabled: Boolean, tokens: FourTokens, arabic: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .height(40.dp)
            .clip(shape)
            .background(
                if (tokens.isDark) Color(0x1FFFFFFF) else Color(0xFF141926).copy(alpha = if (enabled) 1f else 0.4f)
            )
            .border(1.dp, if (tokens.isDark) Color(0x1AFFFFFF) else Color.Transparent, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (arabic) "إضافة" else "Add",
            style = fourStyle(arabic, 12f, FontWeight.ExtraBold, if (enabled) Color.White else Color.White.copy(alpha = 0.6f), lineHeight = 16f),
        )
    }
}

@Composable
private fun SpecialtyChip(text: String, tokens: FourTokens, arabic: Boolean, onRemove: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, CircleShape)
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, style = fourStyle(arabic, 11f, FontWeight.SemiBold, tokens.textPrimary, lineHeight = 15f))
        Box(
            Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onRemove)
                .semantics {
                    contentDescription = if (arabic) "إزالة $text" else "Remove $text"
                },
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(PdIcons.Close, contentDescription = null, tint = tokens.textSecondary, size = 12.dp)
        }
    }
}

// ------------------------------------------------------------------------------------------------
// 5. Account security
// ------------------------------------------------------------------------------------------------

@Composable
private fun SecurityCard(ui: EditAccountUi, actions: EditAccountActions, tokens: FourTokens) {
    val arabic = ui.arabic
    SurfaceGlass(tokens) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
            // On the start side, behind the labels: both rows put their Change button at the end, and
            // a 12%-alpha watermark under a 12%-alpha button reads as a smudge, not as decoration.
            Watermark(
                icon = PdIcons.Shield,
                tint = Color(0xFF0284C7).copy(alpha = if (tokens.isDark) 0.10f else 0.08f),
                size = 80.dp,
                alignment = Alignment.BottomStart,
            )
            Column(Modifier.fillMaxWidth()) {
                // Email: the change only lands after the new address is confirmed.
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (arabic) "البريد الإلكتروني" else "Email",
                                style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textSecondary, lineHeight = 14f),
                            )
                            Spacer(Modifier.height(2.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    ui.email,
                                    style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary,
                                        lineHeight = 16f, direction = TextDirection.Ltr),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        ChangeButton(if (ui.emailOpen) (if (arabic) "إلغاء" else "Cancel") else (if (arabic) "تغيير" else "Change"), tokens, arabic, actions.onToggleEmail)
                    }
                    if (ui.emailOpen) {
                        Spacer(Modifier.height(12.dp))
                        FourField(
                            value = ui.newEmail, onChange = actions.onNewEmail, tokens = tokens, arabic = arabic,
                            label = if (arabic) "البريد الجديد" else "New email", ltr = true, kb = KeyboardType.Email,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (arabic) "سنرسل رابط تأكيد إلى البريد الجديد. ويبقى البريد الحالي هو المستخدم للدخول حتى تأكيد الجديد."
                            else "We send a confirmation link to the new address. Your current email stays your login until you confirm the new one.",
                            style = fourStyle(arabic, 11f, FontWeight.Normal, tokens.textSecondary, lineHeight = 16f),
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton(
                            if (arabic) "ابعت رابط التأكيد" else "Send the confirmation link",
                            !ui.busy && ui.newEmail.isNotBlank(), tokens, arabic, actions.onSendEmailLink,
                        )
                    }
                }
                HorizontalDivider(color = tokens.cardBorder)
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (arabic) "كلمة المرور" else "Password",
                            style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textSecondary, lineHeight = 14f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (arabic) "يمكنك تغييرها بعد تأكيد هويتك." else "Change it after confirming it is you.",
                            style = fourStyle(arabic, 12f, FontWeight.Medium, tokens.textPrimary, lineHeight = 16f),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    ChangeButton(if (arabic) "تغيير" else "Change", tokens, arabic, actions.onOpenPassword)
                }
            }
        }
    }
}

@Composable
private fun ChangeButton(label: String, tokens: FourTokens, arabic: Boolean, onClick: () -> Unit) {
    val accent = tokens.accent(Color(0xFF0284C7), Color(0xFFFB7185))
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0284C7).copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, style = fourStyle(arabic, 12f, FontWeight.ExtraBold, accent, lineHeight = 16f))
    }
}

// ------------------------------------------------------------------------------------------------
// Shared controls
// ------------------------------------------------------------------------------------------------

@Composable
private fun PrimaryButton(text: String, enabled: Boolean, tokens: FourTokens, arabic: Boolean, onClick: () -> Unit) {
    val crimson = Color(0xFF0284C7)
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) crimson else crimson.copy(alpha = 0.40f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = fourStyle(arabic, 12f, FontWeight.ExtraBold, Color.White, lineHeight = 16f))
    }
}

@Composable
private fun SecondaryButton(text: String, tokens: FourTokens, arabic: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = fourStyle(arabic, 12f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 16f))
    }
}

/**
 * The screen's one field: label above, recessed surface holding the value, optional leading and
 * trailing slots inside it. Latin values are drawn left to right and start-aligned even on the Arabic
 * screen, which is what keeps a phone number and an email address reading the way they are written.
 */
@Composable
fun FourField(
    value: String,
    onChange: (String) -> Unit,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    ltr: Boolean = false,
    height: Dp? = 44.dp,
    kb: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    /** Draws the value as a locked, non-editable line: no field, no caret, and it says it is locked. */
    readOnly: Boolean = false,
    lockedLabel: String = "",
    alpha: Float = 1f,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLength: Int = Int.MAX_VALUE,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Column(modifier) {
        if (label != null) {
            Text(
                label,
                style = fourStyle(arabic, 11f, FontWeight.Bold, tokens.textPrimary.copy(alpha = 0.8f), lineHeight = 14f),
            )
            Spacer(Modifier.height(6.dp))
        }
        val shape = RoundedCornerShape(16.dp)
        // A Latin value is wrapped in an LTR layout: that is what keeps a phone number, an email and
        // a handle starting from the left and reading in their own direction on the Arabic screen.
        // TextAlign.Start alone does not do it, because Start follows the layout, not the text.
        val field: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (height != null) Modifier.height(height) else Modifier.heightIn(min = 84.dp))
                .clip(shape)
                .background(tokens.recessed.copy(alpha = tokens.recessed.alpha * alpha))
                .border(1.dp, tokens.recessedBorder.copy(alpha = tokens.recessedBorder.alpha * alpha), shape)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 10.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leading != null) leading()
            if (readOnly) {
                Text(
                    value,
                    style = fourStyle(
                        arabic, 12f, FontWeight.Bold, tokens.textPrimary, lineHeight = 17f,
                        direction = if (ltr) TextDirection.Ltr else if (arabic) TextDirection.Rtl else TextDirection.Ltr,
                    ).copy(textAlign = TextAlign.Start),
                    modifier = Modifier.weight(1f).semantics { stateDescription = lockedLabel },
                    maxLines = 1,
                )
            } else {
            BasicTextField(
                value = value,
                onValueChange = { if (it.length <= maxLength) onChange(it) },
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                textStyle = fourStyle(
                    arabic, 12f, FontWeight.Bold, tokens.textPrimary, lineHeight = 17f,
                    direction = if (ltr) TextDirection.Ltr else if (arabic) TextDirection.Rtl else TextDirection.Ltr,
                ).copy(textAlign = TextAlign.Start),
                cursorBrush = SolidColor(Color(0xFF0284C7)),
                keyboardOptions = KeyboardOptions(keyboardType = kb),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                placeholder,
                                style = fourStyle(
                                    arabic, 12f, FontWeight.Medium, tokens.textSecondary.copy(alpha = 0.75f),
                                    lineHeight = 17f,
                                    direction = if (ltr) TextDirection.Ltr else if (arabic) TextDirection.Rtl else TextDirection.Ltr,
                                ),
                            )
                        }
                        inner()
                    }
                },
            )
            }
            if (trailing != null) trailing()
        }
        }
        if (ltr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { field() }
        } else {
            field()
        }
    }
}

/** One card: solid surface, soft border, the same radius and padding everywhere on this screen. */
@Composable
fun PdSectionCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = PdColor.Surface,
        shape = RoundedCornerShape(PdDs.CardRadius),
        border = BorderStroke(1.dp, PdColor.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(PdDs.Inset), content = content)
    }
}

@Composable
fun PdSectionLabel(text: String) {
    Spacer(Modifier.height(18.dp))
    Text(text, color = PdColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}
