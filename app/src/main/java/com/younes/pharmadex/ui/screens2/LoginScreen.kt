package com.younes.pharmadex.ui.screens2

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import android.provider.OpenableColumns
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.data.Countries
import com.younes.pharmadex.data.NameTitle
import com.younes.pharmadex.ui.components.PdHeroLogo
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.photoPanelFill
import com.younes.pharmadex.ui.theme.GlassDarkPalette
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.PdFont
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.younes.pharmadex.ui.theme.Apoth
import com.younes.pharmadex.ui.theme.CairoApoth
import com.younes.pharmadex.ui.theme.QuicksandApoth

enum class UserPersona(val labelAr: String, val labelEn: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    PATIENT("مستخدم", "User", PdIcons.User),
    PHARMACIST("صيدلي", "Pharmacist", PdIcons.Pharmacist),
    DOCTOR("طبيب", "Doctor", PdIcons.Doctor)
}

/** Decodes a picked photo, capping the long side at 2048px and applying EXIF rotation, for the crop screen. */
private fun decodePhotoBitmap(bytes: ByteArray): android.graphics.Bitmap? {
    return try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longSide / (sample * 2) >= 2048) sample *= 2
        val dec = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, dec) ?: return null
        val orientation = try {
            android.media.ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Throwable) { android.media.ExifInterface.ORIENTATION_NORMAL }
        val degrees = when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees != 0f) {
            val m = android.graphics.Matrix(); m.postRotate(degrees)
            bmp = android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        bmp
    } catch (_: Throwable) { null }
}

/** Crops the chosen square out of the source photo and encodes it as 512px WebP for the avatar upload. */
private fun cropPhotoSquare(src: android.graphics.Bitmap, x: Int, y: Int, side: Int): Pair<ByteArray, android.graphics.Bitmap>? {
    return try {
        val s = side.coerceIn(1, minOf(src.width, src.height))
        val cx = x.coerceIn(0, src.width - s); val cy = y.coerceIn(0, src.height - s)
        val square = android.graphics.Bitmap.createBitmap(src, cx, cy, s, s)
        val scaled = if (s != 512) android.graphics.Bitmap.createScaledBitmap(square, 512, 512, true) else square
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.WEBP, 90, out)
        out.toByteArray() to scaled
    } catch (_: Throwable) { null }
}

/** Interactive square-crop screen for a picked signup photo: drag to move, pinch to zoom; the white square is what gets used. */
@Composable
fun SignupCropScreen(
    arabic: Boolean,
    src: android.graphics.Bitmap,
    onCancel: () -> Unit,
    onDone: (ByteArray, android.graphics.Bitmap) -> Unit
) {
    androidx.activity.compose.BackHandler { onCancel() }
    val theme = LocalAppTheme.current
    var userScale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var framePx by remember { mutableStateOf(0f) }
    Box(modifier = Modifier.fillMaxSize().background(Color(0xF2071332))) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (arabic) "قص صورتك" else "Crop your photo",
                color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                fontFamily = if (arabic) PdFont.Cairo else PdFont.Quicksand
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (arabic) "اسحب الصورة وكبّرها أو صغّرها. المربع الأبيض هو اللي هيتستخدم." else "Drag and pinch the photo. The white square is what gets used.",
                color = Color(0xFFB9C4D6), fontSize = 13.sp,
                fontFamily = if (arabic) PdFont.Cairo else PdFont.Quicksand
            )
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(300.dp)
                    .onGloballyPositioned { framePx = it.size.width.toFloat() }
                    .clip(androidx.compose.ui.graphics.RectangleShape)
                    .background(Color.Black)
                    .pointerInput(src) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val frame = minOf(size.width, size.height).toFloat()
                            val base = maxOf(frame / src.width, frame / src.height)
                            val ns = (userScale * zoom).coerceIn(1f, 6f)
                            val sc = base * ns
                            val maxX = maxOf(0f, (src.width * sc - frame) / 2f)
                            val maxY = maxOf(0f, (src.height * sc - frame) / 2f)
                            offset = androidx.compose.ui.geometry.Offset(
                                (offset.x + pan.x).coerceIn(-maxX, maxX),
                                (offset.y + pan.y).coerceIn(-maxY, maxY)
                            )
                            userScale = ns
                        }
                    }
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val frame = size.minDimension
                    val base = maxOf(frame / src.width, frame / src.height)
                    val sc = base * userScale
                    val dw = src.width * sc; val dh = src.height * sc
                    val left = (frame - dw) / 2f + offset.x
                    val top = (frame - dh) / 2f + offset.y
                    drawImage(
                        image = src.asImageBitmap(),
                        srcOffset = androidx.compose.ui.unit.IntOffset.Zero,
                        srcSize = androidx.compose.ui.unit.IntSize(src.width, src.height),
                        dstOffset = androidx.compose.ui.unit.IntOffset(Math.round(left), Math.round(top)),
                        dstSize = androidx.compose.ui.unit.IntSize(Math.round(dw), Math.round(dh)),
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                    )
                }
                Box(modifier = Modifier.matchParentSize().border(2.dp, Color.White))
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.bgCard)
                        .border(1.dp, theme.borderCard, RoundedCornerShape(12.dp))
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (arabic) "إلغاء" else "Cancel",
                        color = theme.textMain, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        fontFamily = if (arabic) PdFont.Cairo else PdFont.Quicksand
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.younes.pharmadex.ui.theme.PdColor.MintSurface)
                        .clickable {
                            val frame = framePx
                            if (frame > 0f) {
                                val base = maxOf(frame / src.width, frame / src.height)
                                val sc = base * userScale
                                val side = (frame / sc).toInt()
                                val x = (src.width / 2f - (frame / 2f + offset.x) / sc).toInt()
                                val y = (src.height / 2f - (frame / 2f + offset.y) / sc).toInt()
                                val cropped = cropPhotoSquare(src, x, y, side)
                                if (cropped != null) onDone(cropped.first, cropped.second) else onCancel()
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (arabic) "استخدام الصورة" else "Use photo",
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        fontFamily = if (arabic) PdFont.Cairo else PdFont.Quicksand
                    )
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    arabic: Boolean = true,
    onLoginSuccess: () -> Unit = {},
    onContinueAsGuest: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    initialMode: Int = 0 // 0 = sign in, 1 = register (also used by screenshot tests)
) {
    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(Color(0xFF071332))
    var selectedPersona by remember { mutableStateOf(UserPersona.PHARMACIST) }
    // A photo picked instead of a drawn avatar. The account does not exist yet at signup, so the
    // cropped bytes are held here and uploaded right after the account is created.
    var avatarPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var avatarPhotoBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // The picked photo being positioned on the interactive crop screen; non-null shows that screen.
    var cropSrc by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(com.younes.pharmadex.AppSettings.rememberMe) }
    var selectedAuthMode by remember { mutableStateOf(initialMode) } // 0 = Sign in, 1 = Register
    var confirmPassword by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(Countries.default) }
    var otpEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var otpRecovery by rememberSaveable { mutableStateOf(false) }
    var resetStage by rememberSaveable { mutableStateOf(false) }
    var forgotStage by rememberSaveable { mutableStateOf(false) }
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var syndicateNo by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var practiceStatus by remember { mutableStateOf(0) } // 0 practicing, 1 student, 2 retired
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(true) }

    fun errText(r: AuthStore.Result): String = when (r) {
        AuthStore.Result.EMPTY_ID -> if (arabic) "أدخل بريدك الإلكتروني." else "Enter your email."
        AuthStore.Result.BAD_ID -> if (arabic) "اكتب بريدًا إلكترونيًا صحيحًا مثل name@example.com." else "Enter a valid email like name@example.com."
        AuthStore.Result.SHORT_PASSWORD -> if (selectedAuthMode == 1) { if (arabic) "كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام." else "Password must be at least 8 characters with letters and numbers." } else { if (arabic) "أدخل كلمة المرور." else "Enter your password." }
        AuthStore.Result.MISMATCH -> if (arabic) "كلمتا المرور غير متطابقتين." else "The two passwords don't match."
        AuthStore.Result.EXISTS -> if (arabic) "هذا البريد مسجل بالفعل. سجّل الدخول بدلًا من ذلك." else "An account with this email already exists. Sign in instead."
        AuthStore.Result.NOT_FOUND -> if (arabic) "لا يوجد حساب بهذه البيانات." else "No account found."
        AuthStore.Result.WRONG_PASSWORD -> if (arabic) "البريد أو كلمة المرور غير صحيحة." else "Wrong email or password."
        AuthStore.Result.OK -> ""
        AuthStore.Result.CONFIRM_EMAIL -> if (arabic) "أرسلنا كود التأكيد إلى بريدك. اكتبه لتفعيل حسابك." else "We sent a confirmation code to your email. Enter it to activate your account."
        AuthStore.Result.UNCONFIRMED -> if (arabic) "لم يتم تأكيد البريد بعد. أرسلنا كودًا جديدًا إلى بريدك." else "Email not confirmed yet. We sent a new code to your email."
        AuthStore.Result.NETWORK -> if (arabic) "تعذر الاتصال بالخادم. تأكد من الإنترنت وحاول مرة أخرى." else "Couldn't reach the server. Check your connection and try again."
        AuthStore.Result.RATE_LIMIT -> if (arabic) "محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى." else "Too many attempts. Wait a minute and try again."
        AuthStore.Result.RESET_SENT -> if (arabic) "أرسلنا كود إعادة تعيين كلمة المرور إلى بريدك." else "We sent a password reset code to your email."
        AuthStore.Result.VALIDATION -> if (arabic) "راجع البيانات اللي كتبتها." else "Check the details you entered."
        AuthStore.Result.SESSION_EXPIRED -> if (arabic) "انتهت الجلسة. سجّل الدخول مرة أخرى." else "Your session expired. Sign in again."
        AuthStore.Result.NOT_REGISTERED -> if (arabic) "هذا البريد غير مسجل لدينا." else "This email is not registered with us."
        AuthStore.Result.SAME_PASSWORD -> if (arabic) "كلمة المرور الجديدة يجب أن تختلف عن القديمة." else "The new password must be different from the old one."
    }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var busy by remember { mutableStateOf(false) }
    // Files only: the system document picker, no camera capture. The picked photo opens the
    // interactive crop screen; the cropped bytes are held, since there is no session to upload to
    // before the account exists.
    val signupAvatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = ctx.contentResolver.getType(uri).orEmpty()
            var size = 0L
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) { val si = c.getColumnIndex(OpenableColumns.SIZE); if (si >= 0) size = c.getLong(si) }
            }
            when {
                mime !in com.younes.pharmadex.data.CommunityApi.AVATAR_TYPES -> { message = if (arabic) "نوع الملف غير مدعوم. استخدم JPG أو PNG أو WebP." else "Unsupported file type. Use JPG, PNG or WebP."; messageIsError = true }
                size > com.younes.pharmadex.data.CommunityApi.MAX_AVATAR_BYTES -> { message = if (arabic) "الصورة أكبر من 5 ميجابايت." else "The image is over 5 MB."; messageIsError = true }
                else -> scope.launch {
                    val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { decodePhotoBitmap(it) }
                    }
                    if (bmp != null) { cropSrc = bmp; message = null }
                    else { message = if (arabic) "تعذرت قراءة الصورة. جرّب صورة أخرى." else "Couldn't read the photo. Try another one."; messageIsError = true }
                }
            }
        }
    }
    suspend fun persistPendingAvatar() {
        val heldPhoto = avatarPhotoBytes
        if (heldPhoto != null) {
            try { com.younes.pharmadex.data.CommunityApi.uploadAvatar(heldPhoto, "image/webp") } catch (_: Exception) { }
            avatarPhotoBytes = null
        }
    }
    fun submit() {
        if (busy) return
        message = null; messageIsError = true
        // A password mismatch is the first thing to tell the user about: it is the error they can fix
        // without scrolling back through the form, and it used to be reported only after the name,
        // phone and syndicate checks had all passed.
        if (selectedAuthMode == 1 && password != confirmPassword) {
            message = if (arabic) "كلمتا المرور غير متطابقتين." else "The two passwords don't match."
            messageIsError = true; return
        }
        val role = selectedPersona.name.lowercase()
        if (selectedAuthMode == 1 && (nameAr.trim().isEmpty() || nameEn.trim().isEmpty())) {
            message = if (arabic) "اكتب اسمك بالعربي والإنجليزي." else "Enter your name in both Arabic and English."; messageIsError = true; return
        }
        // One rule set for signup, settings and the first-run prompt (data/Username.kt).
        val handleErr = com.younes.pharmadex.data.Username.error(handle, arabic)
        if (selectedAuthMode == 1 && handleErr != null) {
            message = handleErr
            messageIsError = true; return
        }
        val pro = selectedPersona != UserPersona.PATIENT
        val phoneDigits = phone.filter { it.isDigit() }
        // Phone is required for every account type and must fit the chosen country.
        if (selectedAuthMode == 1 && !Countries.isValid(country, phoneDigits)) {
            val n = Countries.lengthHint(country)
            message = if (arabic) "رقم الهاتف غير صحيح لـ ${country.nameAr}. المطلوب $n أرقام بدون رمز الدولة." else "Invalid phone number for ${country.nameEn}. Expected $n digits after +${country.dial}."; messageIsError = true; return
        }
        if (selectedAuthMode == 1 && pro && syndicateNo.trim().isEmpty()) {
            message = if (arabic) "اكتب رقم القيد." else "Enter your syndicate registration number."; messageIsError = true; return
        }
        busy = true
        scope.launch {
            val r = if (selectedAuthMode == 0) AuthStore.login(identifier, password)
                    else {
                        // Pharmacists and doctors get a fixed title in front of the name (never typed by the user).
                        val extra = mutableMapOf(
                            "name_ar" to NameTitle.strip(nameAr).trim(),
                            "name_en" to NameTitle.strip(nameEn).trim()
                        )
                        extra["phone"] = Countries.e164(country, phoneDigits)
                        if (pro) { extra["syndicate_number"] = syndicateNo.trim(); extra["practice_status"] = listOf("practicing", "student", "retired")[practiceStatus] }
                        extra["handle"] = handle.trim().lowercase()
                        // The handle must be free before the account exists: a taken handle would otherwise be dropped silently.
                        val hc = com.younes.pharmadex.data.CommunityApi.handleCheck(handle.trim().lowercase())
                        if (!hc.ok) {
                            busy = false
                            message = if (arabic) "تعذر التحقق من اسم المستخدم. تأكد من الإنترنت وحاول مرة أخرى." else "Could not verify handle. Check your connection and try again."
                            return@launch
                        }
                        val hErr = hc.data?.optString("error")?.takeIf { it.isNotBlank() }
                        if (hErr != null) {
                            busy = false
                            message = when (hErr) {
                                "HANDLE_TAKEN" -> if (arabic) "اسم المستخدم ده محجوز، اختر غيره." else "That handle is taken. Pick another."
                                "HANDLE_RESERVED" -> if (arabic) "اسم المستخدم ده محجوز للنظام، اختر غيره." else "That handle is reserved. Pick another."
                                else -> if (arabic) "اسم المستخدم لازم يكون من 3 إلى 30 حرفًا إنجليزيًا صغيرة أو أرقام أو _ أو ." else "Use 3-30 lowercase letters, numbers, dot or underscore."
                            }
                            messageIsError = true
                            return@launch
                        }
                        AuthStore.register(identifier, password, confirmPassword, role, extra)
                    }
            when (r) {
                AuthStore.Result.OK -> {
                    if (selectedAuthMode == 1) persistPendingAvatar()
                    busy = false
                    // "Remember me" is recorded here, at the moment the session is created, from the box
                    // as it stands: flipping the box alone must never touch an existing session.
                    com.younes.pharmadex.AppSettings.updateRememberMe(rememberMe)
                    val act = ctx as? android.app.Activity
                    val rt = AuthStore.refreshToken
                    // Not remembering the session also means no biometric shortcut back into it.
                    if (!rememberMe && act != null) {
                        try { com.younes.pharmadex.data.BiometricVault.disable(act) } catch (_: Exception) {}
                    }
                    if (rememberMe && selectedAuthMode == 0 && act != null && rt != null && com.younes.pharmadex.data.BiometricVault.supported &&
                        true) {
                        com.younes.pharmadex.data.BiometricVault.enroll(act,
                            if (arabic) "فعّل الدخول بالبصمة" else "Enable biometric sign-in",
                            if (arabic) "لاحقًا" else "Not now",
                            AuthStore.normalize(identifier), rt) { onLoginSuccess() }
                    } else onLoginSuccess()
                }
                AuthStore.Result.CONFIRM_EMAIL -> { busy = false; message = null; otpRecovery = false; otpEmail = AuthStore.normalize(identifier) }
                AuthStore.Result.UNCONFIRMED -> {
                    // Signed up earlier but never entered the code: send a new one and open the code page.
                    if (selectedAuthMode == 0) {
                        val rs = AuthStore.resendSignupCode(identifier)
                        busy = false
                        if (rs == AuthStore.Result.OK) { message = null; otpRecovery = false; otpEmail = AuthStore.normalize(identifier) } else message = errText(rs)
                    } else { busy = false; message = errText(r) }
                }
                else -> { busy = false; message = errText(r) }
            }
        }
    }
    /** Checks the email is registered, then sends the reset code. Returns an error text, or null when the code page opened. */
    suspend fun sendResetCode(email: String): String? {
        val reg = AuthStore.emailRegistered(email)
        if (reg != AuthStore.Result.OK) return errText(reg)
        val r = AuthStore.recover(email)
        if (r != AuthStore.Result.RESET_SENT) return errText(r)
        forgotStage = false; otpRecovery = true; otpEmail = AuthStore.normalize(email)
        return null
    }
    fun resetPassword() {
        if (busy) return
        // No email typed yet: open the page that asks for it instead of showing an error.
        if (identifier.isBlank()) { message = null; forgotStage = true; return }
        busy = true; message = null
        scope.launch {
            val err = sendResetCode(identifier)
            busy = false
            if (err != null) { messageIsError = true; message = err }
        }
    }

    // Sign-in / register sit on the same plant photo as the splash, so the page is always dark.
    val photoTheme = remember {
        GlassDarkPalette.copy(
            bgPage = Color(0xFF071332),
            bgSurface = if (AppThemeState.style == ThemeStyle.GLASS) Color(0xCC0A1838) else Color(0xF20A1838),
            bgCard = photoPanelFill(),
            borderCard = Color(0x40FFFFFF),
            textMain = Color(0xFFF8FAFC),
            textMuted = Color(0xFFCBD5E1),
            textSoft = Color(0xFFA9B8D0),
            accent = Color(0xFF4FD39C),
            ambientBrush = null
        )
    }
    val theme = photoTheme
    val otp = otpEmail
    if (forgotStage && otp == null) {
        ForgotEmailScreen(
            arabic = arabic, initialEmail = identifier,
            onSubmit = { em -> identifier = em; sendResetCode(em) },
            onBack = { forgotStage = false }
        )
    } else if (otp != null) {
        if (resetStage) {
            ResetPasswordScreen(
                arabic = arabic,
                onDone = {
                    resetStage = false; otpEmail = null; otpRecovery = false
                    selectedAuthMode = 0; password = ""
                    messageIsError = false
                    message = if (arabic) "تم تغيير كلمة المرور. سجّل الدخول بها الآن." else "Password changed. Sign in with it now."
                },
                onCancel = { resetStage = false; otpEmail = null; otpRecovery = false }
            )
        } else OtpCodeScreen(
            arabic = arabic, email = otp, recovery = otpRecovery,
            onVerified = {
                if (otpRecovery) {
                    resetStage = true
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        try {
                            AppSettings.updateRememberMe(rememberMe)
                            if (selectedAuthMode == 1) persistPendingAvatar()
                        } finally {
                            busy = false
                        }
                        onLoginSuccess()
                    }
                }
            },
            // back to the form it came from (sign-up or sign-in), so the email can be corrected
            onBack = { otpEmail = null; otpRecovery = false }
        )
    } else {
        // Editorial Apothecary: a botanical hero banner and a full-width curved sheet. No floating
        // card in the middle of the screen (main, 19 Dec 2026).
        val plant = SplashPlants.all[SplashPlants.current.mod(SplashPlants.all.size)]
        val rtl = arabic
        val formScroll = rememberScrollState()
        val statusInset = com.younes.pharmadex.ui.components.PdTestStatusBarInset.current
        val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

        BoxWithConstraints(Modifier.fillMaxSize().background(Apoth.Bg)) {
            val heroH = maxHeight * 0.34f

            // 1. Botanical hero: the plant photo at 34%, under a forest gradient.
            Box(Modifier.fillMaxWidth().height(heroH)) {
                PlantPhoto(plant, Modifier.fillMaxSize().alpha(0.34f))
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0.0f to Apoth.Bg.copy(alpha = 0.55f),
                            1.0f to Apoth.Bg.copy(alpha = 0.88f),
                        )
                    )
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .height(heroH)
                    .then(statusInset?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
                    .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)
            ) {
                // The wordmark on the start edge and the language switch on the end edge. Two
                // aligned children in a Box, not a weighted Row: the weighted spacer let the button
                // sit past the sheet's 22dp padding in English and clipped it at the screen edge
                // (main, 19 Dec 2026).
                Box(Modifier.fillMaxWidth().height(40.dp)) {
                    com.younes.pharmadex.ui.components.PdWordmark(
                        sizeSp = if (selectedAuthMode == 1) 24f else 26f,
                        onDark = true,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(36.dp)
                            .clip(CircleShape)
                            // A solid forest disc, not a 10% tint: over a bright leaf the tinted
                            // circle vanished and the switch looked half-drawn (Moa, 19 Dec 2026).
                            .background(Apoth.Bg.copy(alpha = 0.72f))
                            .border(1.dp, Apoth.Sand.copy(alpha = 0.45f), CircleShape)
                            .clickable { onToggleLanguage() },
                        contentAlignment = Alignment.Center
                    ) {
                        // "AR" / "EN" in the Latin face, never a lone Arabic letter: the label is
                        // the language you switch to, and two Latin capitals read at 11sp where a
                        // single Arabic glyph was fragile (main, 19 Dec 2026).
                        Text(
                            text = if (arabic) "EN" else "AR",
                            color = Apoth.Sand,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = QuicksandApoth,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        selectedAuthMode == 1 -> if (arabic) "إنشاء حساب جديد" else "Create Account"
                        else -> if (arabic) "أهلاً بيك من جديد" else "Welcome back"
                    },
                    color = Apoth.TextMain,
                    fontSize = if (selectedAuthMode == 1) 19.sp else 22.sp,
                    lineHeight = if (selectedAuthMode == 1) 27.sp else 30.sp,
                    fontWeight = FontWeight.W800,
                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                )
                if (selectedAuthMode == 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (arabic) "أدويتك وتنبيهاتك في مكان واحد" else "Your medicines and reminders in one place",
                        color = Apoth.TextMain.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                    )
                }
            }

            // 2. The curved sheet, full width, lifted 10dp over the hero.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = heroH - 10.dp)
                    .clip(sheetShape)
                    .background(Apoth.Sheet)
                    .border(1.dp, Apoth.Hair18, sheetShape)
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(formScroll)
                        .padding(horizontal = 20.dp)
                        .padding(top = 18.dp, bottom = 26.dp)
                ) {
                    // Pill switcher
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Apoth.Field)
                            .padding(4.dp)
                    ) {
                        listOf(
                            if (arabic) "دخول" else "Sign In",
                            if (arabic) "حساب جديد" else "Sign Up",
                        ).forEachIndexed { i, title ->
                            val active = selectedAuthMode == i
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (active) Apoth.Sand else Color.Transparent)
                                    .clickable { selectedAuthMode = i; message = null }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) Apoth.OnMint else Apoth.TextSub,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.W600,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Persona: only when creating an account.
                    if (selectedAuthMode == 1) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UserPersona.values().forEach { persona ->
                                val on = selectedPersona == persona
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (on) Apoth.Mint13 else Apoth.Field)
                                        .border(1.dp, if (on) Apoth.Mint else Apoth.Hair10, RoundedCornerShape(12.dp))
                                        .clickable { selectedPersona = persona }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (arabic) persona.labelAr else persona.labelEn,
                                        color = if (on) Apoth.Mint else Apoth.TextSub,
                                        fontSize = 12.sp,
                                        fontWeight = if (on) FontWeight.Bold else FontWeight.W600,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        // Optional profile photo: the picked file opens the crop screen.
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Apoth.Field)
                                .clickable { signupAvatarPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Apoth.Bg)
                                    .border(1.dp, if (avatarPhotoBmp != null) Apoth.Mint else Apoth.Hair18, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val pb = avatarPhotoBmp
                                if (pb != null) {
                                    Image(pb.asImageBitmap(), null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                                } else {
                                    PdIcon(icon = PdIcons.User, contentDescription = null, tint = Apoth.TextSub, size = 20.dp)
                                }
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (arabic) "صورتك الشخصية" else "Profile Photo",
                                    color = Apoth.TextMain,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.W600,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                )
                                Text(
                                    text = if (arabic) "اختر صورة واضبط مقاسها" else "Upload and crop your picture",
                                    color = Apoth.TextSub,
                                    fontSize = 11.sp,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                )
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Apoth.Sand10)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (arabic) "اختياري" else "Optional",
                                    color = Apoth.Sand,
                                    fontSize = 10.sp,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                )
                            }
                        }
                        if (avatarPhotoBmp != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (arabic) "إزالة الصورة" else "Remove photo",
                                color = Apoth.Mint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                modifier = Modifier.clickable { avatarPhotoBytes = null; avatarPhotoBmp = null },
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        ApothSection(if (arabic) "الحساب" else "Account", arabic)
                        Spacer(Modifier.height(10.dp))
                    }

                    // Email
                    ApothFieldLabel(if (arabic) "البريد الإلكتروني" else "Email Address", arabic)
                    Spacer(Modifier.height(6.dp))
                    ApothField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        placeholder = "name@example.com",
                        arabic = arabic,
                        ltr = true,
                        keyboardType = KeyboardType.Email,
                    )

                    Spacer(Modifier.height(12.dp))

                    if (selectedAuthMode == 0) {
                        ApothFieldLabel(if (arabic) "كلمة المرور" else "Password", arabic)
                        Spacer(Modifier.height(6.dp))
                        ApothField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = if (arabic) "أدخل كلمة المرور" else "Enter your password",
                            arabic = arabic,
                            ltr = true,
                            password = true,
                            visible = passwordVisible,
                            keyboardType = KeyboardType.Password,
                            trailing = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }, modifier = Modifier.size(34.dp)) {
                                    com.younes.pharmadex.ui.components.PdGlyph(
                                        if (passwordVisible) com.younes.pharmadex.ui.components.PdIcons.EyeOff else com.younes.pharmadex.ui.components.PdIcons.Eye,
                                        18.dp, Apoth.TextSub,
                                    )
                                }
                            },
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Column(Modifier.weight(1f)) {
                                ApothFieldLabel(if (arabic) "كلمة المرور" else "Password", arabic)
                                Spacer(Modifier.height(6.dp))
                                ApothField(
                                    value = password,
                                    onValueChange = { password = it },
                                    placeholder = "••••••••",
                                    arabic = arabic,
                                    ltr = true,
                                    password = true,
                                    visible = passwordVisible,
                                    keyboardType = KeyboardType.Password,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                ApothFieldLabel(if (arabic) "تأكيد كلمة المرور" else "Confirm password", arabic)
                                Spacer(Modifier.height(6.dp))
                                ApothField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it },
                                    placeholder = "••••••••",
                                    arabic = arabic,
                                    ltr = true,
                                    password = true,
                                    visible = passwordVisible,
                                    keyboardType = KeyboardType.Password,
                                )
                            }
                        }
                    }

                    if (selectedAuthMode == 1) {
                        Spacer(Modifier.height(18.dp))
                        ApothSection(if (arabic) "بياناتك" else "Personal Details", arabic)
                        Spacer(Modifier.height(10.dp))

                        ApothFieldLabel(if (arabic) "الاسم بالعربي" else "Name in Arabic", arabic)
                        Spacer(Modifier.height(6.dp))
                        ApothField(
                            value = nameAr,
                            onValueChange = { nameAr = NameTitle.strip(it).take(60) },
                            placeholder = "الاسم بالكامل",
                            arabic = arabic,
                            rtl = true,
                            prefix = if (selectedPersona != UserPersona.PATIENT) {
                                { ApothPrefix(NameTitle.AR, arabic = true) }
                            } else null,
                        )
                        Spacer(Modifier.height(12.dp))

                        ApothFieldLabel(if (arabic) "الاسم بالإنجليزي" else "Name in English", arabic)
                        Spacer(Modifier.height(6.dp))
                        ApothField(
                            value = nameEn,
                            onValueChange = { nameEn = NameTitle.strip(it).take(60) },
                            placeholder = "Full name",
                            arabic = arabic,
                            ltr = true,
                            prefix = if (selectedPersona != UserPersona.PATIENT) {
                                { ApothPrefix(NameTitle.EN, arabic = false) }
                            } else null,
                        )
                        Spacer(Modifier.height(12.dp))

                        ApothFieldLabel(if (arabic) "رقم الهاتف" else "Phone number", arabic)
                        Spacer(Modifier.height(6.dp))
                        var countryMenu by remember { mutableStateOf(false) }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Apoth.Field),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Row(
                                    Modifier
                                        .fillMaxHeight()
                                        .clickable { countryMenu = true }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+${country.dial}",
                                        color = Apoth.TextMain,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.W600,
                                        fontFamily = QuicksandApoth,
                                        style = TextStyle(textDirection = TextDirection.Ltr),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("▾", color = Apoth.TextSub, fontSize = 11.sp)
                                }
                                DropdownMenu(expanded = countryMenu, onDismissRequest = { countryMenu = false }) {
                                    Countries.all.forEach { c ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    (if (arabic) c.nameAr else c.nameEn) + "  +" + c.dial,
                                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                                )
                                            },
                                            onClick = { country = c; countryMenu = false }
                                        )
                                    }
                                }
                            }
                            Box(Modifier.width(1.dp).height(22.dp).background(Apoth.Hair18))
                            CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
                            ) {
                                BasicTextField(
                                    value = phone,
                                    onValueChange = { phone = com.younes.pharmadex.Digits.digitsOnly(it).take(15) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = Apoth.TextMain,
                                        fontSize = 14.sp,
                                        fontFamily = QuicksandApoth,
                                        textDirection = TextDirection.Ltr,
                                    ),
                                    cursorBrush = SolidColor(Apoth.Mint),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (phone.isEmpty()) {
                                                Text(
                                                    text = if (arabic) "بدون كود الدولة" else "without country code",
                                                    color = Apoth.TextFaint,
                                                    fontSize = 13.sp,
                                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = if (arabic) "اكتب الرقم بدون صفر البداية أو كود الدولة"
                            else "Enter the number without the leading zero or country code",
                            color = Apoth.TextFaint,
                            fontSize = 10.5.sp,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
                        Spacer(Modifier.height(12.dp))

                        ApothFieldLabel(if (arabic) "اسم المستخدم" else "Username", arabic)
                        Spacer(Modifier.height(6.dp))
                        ApothField(
                            value = handle,
                            onValueChange = { v ->
                                handle = v.lowercase().filter { ch -> (ch in 'a'..'z') || (ch in '0'..'9') || ch == '_' || ch == '.' }
                                    .take(com.younes.pharmadex.data.Username.MAX)
                            },
                            placeholder = "ahmed.pharm",
                            arabic = arabic,
                            ltr = true,
                        )

                        // Verification: pharmacists and doctors only, sliding in and out.
                        AnimatedVisibility(visible = selectedPersona != UserPersona.PATIENT) {
                            Column {
                                Spacer(Modifier.height(18.dp))
                                ApothSection(if (arabic) "التوثيق" else "Verification", arabic)
                                Spacer(Modifier.height(10.dp))
                                ApothFieldLabel(if (arabic) "رقم القيد بالنقابة" else "Syndicate or License ID", arabic)
                                Spacer(Modifier.height(6.dp))
                                ApothField(
                                    value = syndicateNo,
                                    onValueChange = { syndicateNo = it.take(30) },
                                    placeholder = if (arabic) "رقم القيد" else "License ID",
                                    arabic = arabic,
                                    ltr = true,
                                )
                                Spacer(Modifier.height(12.dp))
                                ApothFieldLabel(if (arabic) "الحالة" else "Status", arabic)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        if (arabic) "ممارس" else "Practicing",
                                        if (arabic) "طالب" else "Student",
                                        if (arabic) "متقاعد" else "Retired",
                                    ).forEachIndexed { i, t ->
                                        val on = practiceStatus == i
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (on) Apoth.Sand else Apoth.Field)
                                                .border(1.dp, if (on) Apoth.Sand else Apoth.Hair10, RoundedCornerShape(12.dp))
                                                .clickable { practiceStatus = i }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = t,
                                                color = if (on) Apoth.OnMint else Apoth.TextSub,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (on) FontWeight.Bold else FontWeight.W600,
                                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Apoth.Sand10)
                                ) {
                                    Box(Modifier.width(2.5.dp).fillMaxHeight().background(Apoth.Sand))
                                    Text(
                                        text = if (arabic) "يبدأ حسابك كمستخدم فورًا، وتتفعّل صفتك المهنية بعد مراجعة رقم القيد."
                                        else "Your account starts as a user right away. Your professional role is activated after the license ID is reviewed.",
                                        color = Apoth.Sand,
                                        fontSize = 11.sp,
                                        lineHeight = 18.sp,
                                        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Remember me, and the way back to the password.
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { rememberMe = !rememberMe }
                        ) {
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (rememberMe) Apoth.Mint else Color.Transparent)
                                    .border(1.5.dp, if (rememberMe) Apoth.Mint else Apoth.Hair18, RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (rememberMe) Text("✓", color = Apoth.OnMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (arabic) "إبقاء تسجيل الدخول" else "Keep me signed in",
                                color = Apoth.TextSub,
                                fontSize = 11.5.sp,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                            )
                        }
                        if (selectedAuthMode == 0) {
                            Text(
                                text = if (arabic) "نسيت كلمة المرور؟" else "Forgot password?",
                                color = Apoth.Mint,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.W600,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                modifier = Modifier.clickable { resetPassword() },
                            )
                        }
                    }

                    if (message != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = message!!,
                            color = if (messageIsError) Color(0xFFFF9B9B) else Apoth.Mint,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.W600,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Main action, with the fingerprint button beside it on sign-in.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(Apoth.Mint)
                                .clickable(enabled = !busy) { submit() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Apoth.OnMint,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = when {
                                        selectedAuthMode == 0 -> if (arabic) "تسجيل الدخول" else "Sign In"
                                        else -> if (arabic) "إنشاء الحساب" else "Create Account"
                                    },
                                    color = Apoth.OnMint,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.W800,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                )
                            }
                        }
                        if (selectedAuthMode == 0) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Apoth.Field)
                                    .border(1.5.dp, Apoth.Hair18, CircleShape)
                                    .clickable(enabled = !busy) {
                                        messageIsError = true
                                        val act = ctx as? android.app.Activity
                                        if (act == null || !com.younes.pharmadex.data.BiometricVault.supported) {
                                            message = if (arabic) "جهازك لا يدعم الدخول بالبصمة." else "This device doesn't support biometric sign-in."
                                        } else if (!com.younes.pharmadex.data.BiometricVault.isEnabled(act)) {
                                            message = if (arabic) "سجّل الدخول بكلمة المرور مرة واحدة وفعّل البصمة، وبعدها تدخل بها." else "Sign in once with your password and enable biometrics. After that you can use your fingerprint."
                                        } else {
                                            com.younes.pharmadex.data.BiometricVault.unlock(act,
                                                if (arabic) "الدخول بالبصمة" else "Biometric sign-in",
                                                if (arabic) "إلغاء" else "Cancel") { cred ->
                                                if (cred == null) {
                                                    message = if (arabic) "تعذر التحقق بالبصمة. استخدم كلمة المرور." else "Biometric check failed. Use your password."
                                                } else {
                                                    busy = true
                                                    scope.launch {
                                                        val r = AuthStore.loginWithRefresh(cred.first, cred.second)
                                                        busy = false
                                                        if (r == AuthStore.Result.OK) {
                                                            AuthStore.refreshToken?.let { com.younes.pharmadex.data.BiometricVault.update(act, cred.first, it) }
                                                            onLoginSuccess()
                                                        } else if (r == AuthStore.Result.NETWORK) {
                                                            message = if (arabic) "تعذر الاتصال بالخادم. تأكد من الإنترنت وحاول مرة أخرى." else "Couldn't reach the server. Check your connection and try again."
                                                        } else {
                                                            com.younes.pharmadex.data.BiometricVault.disable(act)
                                                            message = if (arabic) "انتهت الجلسة. سجّل الدخول بكلمة المرور مرة أخرى." else "Session expired. Sign in with your password again."
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                PdIcon(PdIcons.Fingerprint, contentDescription = if (arabic) "الدخول بالبصمة" else "Biometric sign-in", tint = Apoth.Mint, size = 22.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Guest: the arrow follows the reading direction.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .clickable { onContinueAsGuest() }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (arabic) "الدخول كضيف" else "Continue as Guest",
                            color = Apoth.Mint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
                        Spacer(Modifier.width(6.dp))
                        PdIcon(
                            if (rtl) PdIcons.ChevronLeft else PdIcons.ChevronRight,
                            contentDescription = null, tint = Apoth.Mint, size = 16.dp
                        )
                    }

                    if (selectedAuthMode == 1) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "عندك حساب؟" else "Already have an account?",
                                color = Apoth.TextSub,
                                fontSize = 11.5.sp,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (arabic) "ادخل من هنا" else "Sign in",
                                color = Apoth.Mint,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                modifier = Modifier.clickable { selectedAuthMode = 0; message = null },
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Apoth.Hair10))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (arabic) "للمعرفة والتذكير فقط — لا يغني عن استشارة طبيبك أو الصيدلي."
                        else "For reference and reminders only — not a substitute for medical advice.",
                        color = Apoth.TextFaint,
                        fontSize = 10.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // The crop screen covers everything while a photo is being positioned.
            cropSrc?.let { srcBmp ->
                Box(modifier = Modifier.fillMaxSize().zIndex(30f)) {
                    SignupCropScreen(
                        arabic = arabic, src = srcBmp,
                        onCancel = { cropSrc = null },
                        onDone = { bytes, bmp -> avatarPhotoBytes = bytes; avatarPhotoBmp = bmp; cropSrc = null; message = null }
                    )
                }
            }
        }
    }
}

/** A soft-filled field label. */
@Composable
private fun ApothFieldLabel(text: String, arabic: Boolean) {
    Text(
        text = text,
        color = Apoth.TextSub,
        fontSize = 11.sp,
        fontWeight = FontWeight.W600,
        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
    )
}

/** A section heading: the name, then a hairline running to the edge of the sheet. */
@Composable
private fun ApothSection(text: String, arabic: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            color = Apoth.Sand,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Apoth.Hair10))
    }
}

/** `د.` / `Dr.` in front of a professional's name. */
@Composable
private fun ApothPrefix(text: String, arabic: Boolean) {
    // The Arabic prefix is wrapped in RTL embedding marks, the same way the Arabic screen has
    // always drawn it: a lone Arabic glyph left to bidi inside an LTR field was measured small and
    // clipped on its left (main, 20 Dec 2026).
    Text(
        text = if (arabic) "\u2067" + text + "\u2069" else text,
        color = Apoth.Mint,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = if (arabic) PdFont.Cairo else QuicksandApoth,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(end = 6.dp),
    )
}

/**
 * One soft-filled input: 46dp tall, 14dp corners, no border until it is focused, then a 1.5dp mint
 * edge. Latin-only values (email, phone, handle, IDs) are laid out LTR even inside an Arabic screen.
 */
@Composable
private fun ApothField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    ltr: Boolean = false,
    // The Arabic name field is RTL in both languages: Arabic is written from the right, and the
    // cursor belongs on the right edge even when the rest of the screen is English (Moa, 20 Dec).
    rtl: Boolean = false,
    password: Boolean = false,
    visible: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    val dir = when {
        ltr -> androidx.compose.ui.unit.LayoutDirection.Ltr
        rtl -> androidx.compose.ui.unit.LayoutDirection.Rtl
        else -> androidx.compose.ui.platform.LocalLayoutDirection.current
    }

    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides dir) {
        Row(
            modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Apoth.Field)
                .border(
                    1.5.dp,
                    if (focused) Apoth.Mint else Color.Transparent,
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            prefix?.invoke()
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Apoth.TextMain,
                    fontSize = 14.sp,
                    fontFamily = if (ltr) QuicksandApoth else CairoApoth,
                    textDirection = when {
                        ltr -> TextDirection.Ltr
                        rtl -> TextDirection.Rtl
                        else -> TextDirection.ContentOrRtl
                    },
                    textAlign = when {
                        ltr -> TextAlign.Start
                        rtl -> TextAlign.End
                        else -> TextAlign.Start
                    },
                ),
                cursorBrush = SolidColor(Apoth.Mint),
                visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                interactionSource = focus,
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = Apoth.TextFaint,
                                fontSize = 13.sp,
                                fontFamily = if (ltr) QuicksandApoth else CairoApoth,
                                style = TextStyle(
                                    textDirection = when {
                                        ltr -> TextDirection.Ltr
                                        rtl -> TextDirection.Rtl
                                        else -> TextDirection.ContentOrRtl
                                    }
                                ),
                                maxLines = 1,
                            )
                        }
                        inner()
                    }
                },
            )
            trailing?.invoke()
        }
    }
}
