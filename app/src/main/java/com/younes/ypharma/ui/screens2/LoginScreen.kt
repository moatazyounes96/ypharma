package com.younes.ypharma.ui.screens2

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
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.data.Countries
import com.younes.ypharma.data.NameTitle
import com.younes.ypharma.ui.components.YpHeroLogo
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.photoPanelFill
import com.younes.ypharma.ui.theme.GlassDarkPalette
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpFont
import androidx.compose.foundation.layout.BoxWithConstraints

enum class UserPersona(val labelAr: String, val labelEn: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    PATIENT("مستخدم", "User", YpIcons.User),
    PHARMACIST("صيدلي", "Pharmacist", YpIcons.Pharmacist),
    DOCTOR("طبيب", "Doctor", YpIcons.Doctor)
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
                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (arabic) "اسحب الصورة وكبّرها أو صغّرها. المربع الأبيض هو اللي هيتستخدم." else "Drag and pinch the photo. The white square is what gets used.",
                color = Color(0xFFB9C4D6), fontSize = 13.sp,
                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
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
                        fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.younes.ypharma.ui.theme.YpColor.MintSurface)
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
                        fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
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
    var selectedPersona by remember { mutableStateOf(UserPersona.PHARMACIST) }
    // The face the person picks for their avatar; saved to the profile right after the account is created.
    var avatarVariant by remember { mutableStateOf(-1) }
    // A photo picked instead of a drawn avatar. The account does not exist yet at signup, so the
    // cropped bytes are held here and uploaded right after the account is created.
    var avatarPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var avatarPhotoBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // The picked photo being positioned on the interactive crop screen; non-null shows that screen.
    var cropSrc by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(com.younes.ypharma.AppSettings.rememberMe) }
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
                mime !in com.younes.ypharma.data.CommunityApi.AVATAR_TYPES -> { message = if (arabic) "نوع الملف غير مدعوم. استخدم JPG أو PNG أو WebP." else "Unsupported file type. Use JPG, PNG or WebP."; messageIsError = true }
                size > com.younes.ypharma.data.CommunityApi.MAX_AVATAR_BYTES -> { message = if (arabic) "الصورة أكبر من 5 ميجابايت." else "The image is over 5 MB."; messageIsError = true }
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
            try { com.younes.ypharma.data.CommunityApi.uploadAvatar(heldPhoto, "image/webp") } catch (_: Exception) { }
            avatarPhotoBytes = null
        } else if (avatarVariant >= 0) {
            try { com.younes.ypharma.data.CommunityApi.setMyAvatar(avatarVariant) } catch (_: Exception) { }
            avatarVariant = -1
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
        val handleErr = com.younes.ypharma.data.Username.error(handle, arabic)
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
                        val hc = com.younes.ypharma.data.CommunityApi.handleCheck(handle.trim().lowercase())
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
                    com.younes.ypharma.AppSettings.updateRememberMe(rememberMe)
                    val act = ctx as? android.app.Activity
                    val rt = AuthStore.refreshToken
                    // Not remembering the session also means no biometric shortcut back into it.
                    if (!rememberMe && act != null) {
                        try { com.younes.ypharma.data.BiometricVault.disable(act) } catch (_: Exception) {}
                    }
                    if (rememberMe && selectedAuthMode == 0 && act != null && rt != null && com.younes.ypharma.data.BiometricVault.supported &&
                        true) {
                        com.younes.ypharma.data.BiometricVault.enroll(act,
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
    } else
    CompositionLocalProvider(LocalAppTheme provides photoTheme, androidx.compose.material3.LocalContentColor provides Color.White) {
    val formScroll = rememberScrollState()
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF071332))) {
        PlantPhoto(SplashPlants.all[SplashPlants.current.mod(SplashPlants.all.size)])
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
            0.0f to Color(0xFF071332).copy(alpha = 0.78f),
            0.5f to Color(0xFF071332).copy(alpha = 0.58f),
            1.0f to Color(0xFF071332).copy(alpha = 0.90f))))
        // TOP LANGUAGE SWITCHER PILL (hidden once the form scrolls, so it never covers an input)
        if (formScroll.value < 60) Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(top = 40.dp, end = 20.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.bgCard)
                .border(1.dp, theme.borderCard, RoundedCornerShape(20.dp))
                .clickable { onToggleLanguage() }
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (arabic) "EN" else "ع",
                color = theme.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = if (arabic) YpFont.Quicksand else YpFont.Cairo
            )
        }

        cropSrc?.let { srcBmp ->
            Box(modifier = Modifier.zIndex(30f)) {
                SignupCropScreen(
                    arabic = arabic, src = srcBmp,
                    onCancel = { cropSrc = null },
                    onDone = { bytes, bmp -> avatarPhotoBytes = bytes; avatarPhotoBmp = bmp; avatarVariant = -1; cropSrc = null; message = null }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(formScroll)
                .padding(horizontal = 24.dp)
                .padding(top = 56.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // HERO BRAND LOGO (y Logo + ypharma wordmark)
            YpHeroLogo(
                onDark = theme.isDark,
                arabic = arabic
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Role selection only when creating an account; sign-in is unified.
            if (selectedAuthMode == 1) {
            // 1. PERSONA ROLE SELECTOR (Patient / Pharmacist / Doctor)
            Text(
                text = if (arabic) "اختر صفتك للدخول:" else "Select your role:",
                color = theme.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.bgSurface)
                    .border(1.dp, theme.borderCard, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                UserPersona.values().forEach { persona ->
                    val isSelected = selectedPersona == persona
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) theme.accent else Color.Transparent)
                            .clickable { selectedPersona = persona }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(
                                icon = persona.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else theme.textMuted,
                                size = 16.dp
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (arabic) persona.labelAr else persona.labelEn,
                                color = if (isSelected) Color.White else theme.textMain,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            }

            // AUTH CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = theme.bgCard),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(theme.borderCard)),
                elevation = CardDefaults.cardElevation(defaultElevation = if (theme.isGlass) 0.dp else 4.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    // TAB SELECTOR (Sign in / Register)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.bgSurface)
                            .padding(4.dp)
                    ) {
                        listOf(
                            (if (arabic) "تسجيل الدخول" else "Sign In"),
                            (if (arabic) "إنشاء حساب جديد" else "Create Account")
                        ).forEachIndexed { index, title ->
                            val isActive = selectedAuthMode == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isActive) theme.accent else Color.Transparent)
                                    .clickable { selectedAuthMode = index; message = null }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    color = if (isActive) Color.White else theme.textMuted,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // INPUT 1: Dynamic by Persona
                    val idLabel = when (selectedPersona) {
                        UserPersona.PATIENT -> if (arabic) "البريد الإلكتروني" else "Email"
                        UserPersona.PHARMACIST -> if (arabic) "البريد الإلكتروني" else "Email"
                        UserPersona.DOCTOR -> if (arabic) "البريد الإلكتروني" else "Email"
                    }
                    val idPlaceholder = when (selectedPersona) {
                        UserPersona.PATIENT -> "name@example.com"
                        UserPersona.PHARMACIST -> "name@example.com"
                        UserPersona.DOCTOR -> "name@example.com"
                    }

                    Text(
                        text = idLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = theme.textMain,
                        fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        placeholder = {
                            Text(
                                text = idPlaceholder,
                                fontSize = 12.sp,
                                color = theme.textSoft
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.borderCard,
                            focusedTextColor = theme.textMain,
                            unfocusedTextColor = theme.textMain
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = androidx.compose.ui.text.input.ImeAction.Next)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // INPUT 2: Password
                    Text(
                        text = if (arabic) "كلمة المرور" else "Password",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = theme.textMain,
                        fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = {
                            Text(
                                text = if (arabic) "أدخل كلمة المرور" else "Enter your password",
                                fontSize = 12.sp,
                                color = theme.textSoft
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                com.younes.ypharma.ui.components.YpGlyph(if (passwordVisible) com.younes.ypharma.ui.components.YpIcons.EyeOff else com.younes.ypharma.ui.components.YpIcons.Eye, 20.dp, androidx.compose.ui.graphics.Color(0xFF5A6F68))
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.borderCard,
                            focusedTextColor = theme.textMain,
                            unfocusedTextColor = theme.textMain
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (selectedAuthMode == 1) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (arabic) "تأكيد كلمة المرور" else "Confirm password",
                            fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain,
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent, unfocusedBorderColor = theme.borderCard,
                                focusedTextColor = theme.textMain, unfocusedTextColor = theme.textMain
                            ),
                            singleLine = true
                        )
                        if (selectedAuthMode == 1) {
                            val ff0 = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            val fc0 = OutlinedTextFieldDefaults.colors(focusedBorderColor = theme.accent, unfocusedBorderColor = theme.borderCard, focusedTextColor = theme.textMain, unfocusedTextColor = theme.textMain)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "الاسم بالعربي" else "Name in Arabic", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ff0)
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { OutlinedTextField(value = nameAr, onValueChange = { nameAr = NameTitle.strip(it).take(60) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fc0, singleLine = true, leadingIcon = if (selectedPersona != UserPersona.PATIENT) ({ Text("\u2067" + NameTitle.AR + "\u2069", color = theme.accent, fontWeight = FontWeight.Bold, fontFamily = YpFont.Cairo, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 4.dp)) }) else null) }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "الاسم بالإنجليزي" else "Name in English", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ff0)
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) { OutlinedTextField(value = nameEn, onValueChange = { nameEn = NameTitle.strip(it).take(60) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fc0, singleLine = true, leadingIcon = if (selectedPersona != UserPersona.PATIENT) ({ Text("\u2066" + NameTitle.EN + "\u2069", color = theme.accent, fontWeight = FontWeight.Bold, fontFamily = YpFont.Quicksand, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 4.dp)) }) else null) }
                            // Phone: country picker (dial code applies by default, changeable) + number, checked against the country's length.
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "رقم الهاتف" else "Phone number", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ff0)
                            Spacer(modifier = Modifier.height(6.dp))
                            var countryMenu by remember { mutableStateOf(false) }
                            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box {
                                    Box(Modifier.height(56.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, theme.borderCard, RoundedCornerShape(12.dp)).clickable { countryMenu = true }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                        Text("+${country.dial} ▾", color = theme.textMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = YpFont.Quicksand)
                                    }
                                    DropdownMenu(expanded = countryMenu, onDismissRequest = { countryMenu = false }) {
                                        Countries.all.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text((if (arabic) c.nameAr else c.nameEn) + "  +" + c.dial, fontFamily = ff0) },
                                                onClick = { country = c; countryMenu = false }
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(value = phone, onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(15) }, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(12.dp), colors = fc0, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr, fontSize = 15.sp, color = theme.textMain), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                            }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                (if (arabic) country.nameAr else country.nameEn) + (if (arabic) " · " else " · ") + (if (arabic) "${Countries.lengthHint(country)} أرقام بدون رمز الدولة" else "${Countries.lengthHint(country)} digits after +${country.dial}"),
                                color = theme.textSoft, fontSize = 11.sp, fontFamily = ff0,
                                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Start
                            )
                        }
                        if (selectedAuthMode == 1) {
                            val ffh = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            val fch = OutlinedTextFieldDefaults.colors(focusedBorderColor = theme.accent, unfocusedBorderColor = theme.borderCard, focusedTextColor = theme.textMain, unfocusedTextColor = theme.textMain)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "اسم المستخدم" else "Handle", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ffh)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = handle,
                                onValueChange = { v -> handle = v.lowercase().filter { ch -> (ch in 'a'..'z') || ch.isDigit() || ch == '_' || ch == '.' }.take(20) },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fch, singleLine = true,
                                placeholder = { Text(if (arabic) "مثال: ahmed.pharm" else "e.g. ahmed.pharm", fontSize = 13.sp, color = theme.textSoft) }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(if (arabic) "يظهر في بروفايلك ولا يمكن تكراره." else "Shown on your profile and must be unique.", color = theme.textSoft, fontSize = 11.sp, fontFamily = ffh)
                        }
                        if (selectedAuthMode == 1 && selectedPersona != UserPersona.PATIENT) {
                            val ff = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            val fc = OutlinedTextFieldDefaults.colors(focusedBorderColor = theme.accent, unfocusedBorderColor = theme.borderCard, focusedTextColor = theme.textMain, unfocusedTextColor = theme.textMain)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "رقم القيد بالنقابة" else "Syndicate registration number", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ff)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = syndicateNo, onValueChange = { syndicateNo = it.take(30) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fc, singleLine = true)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(if (arabic) "الحالة" else "Status", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = theme.textMain, fontFamily = ff)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(if (arabic) "ممارس" else "Practicing", if (arabic) "طالب" else "Student", if (arabic) "متقاعد" else "Retired").forEachIndexed { i, t ->
                                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (practiceStatus == i) theme.accent else theme.bgCard).border(1.dp, theme.borderCard, RoundedCornerShape(20.dp)).clickable { practiceStatus = i }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Text(t, fontSize = 12.sp, fontFamily = ff, fontWeight = FontWeight.Bold, color = if (practiceStatus == i) Color.White else theme.textMain)
                                    }
                                }
                            }
                        }
                        if (selectedAuthMode == 1 && selectedPersona != UserPersona.PATIENT) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (arabic) "حسابات الأطباء والصيادلة تُفعّل كحساب مستخدم أولًا، ثم تُوثّق صفتك المهنية بعد مراجعة الإدارة لرقم القيد أو الترخيص."
                                else "Doctor and pharmacist accounts start as a standard account. Your professional role is activated after the admin team verifies your license or syndicate ID.",
                                color = theme.textMuted, fontSize = 11.sp,
                                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            )
                        }
                    }

                    // REMEMBER ME & FORGOT PASSWORD ROW
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { rememberMe = !rememberMe }
                        ) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = theme.accent
                                )
                            )
                            Text(
                                text = if (arabic) "تذكر الحساب" else "Remember me",
                                fontSize = 12.sp,
                                color = theme.textMuted,
                                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                            )
                        }

                        if (selectedAuthMode == 0) Text(
                            text = if (arabic) "نسيت كلمة المرور؟" else "Forgot password?",
                            fontSize = 12.sp,
                            color = theme.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { resetPassword() },
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Avatar choice sits last, right above the create-account button: upload a photo
                    // (cropped square automatically) or pick one of the drawn faces for the role.
                    if (selectedAuthMode == 1) {
                        val role = selectedPersona.name.lowercase()
                        val faces = com.younes.ypharma.ui.components.RoleAvatars.variantCount(role)
                        Text(
                            text = if (arabic) "ارفع صورة أو اختر أفاتار:" else "Upload a photo or choose avatar:",
                            color = theme.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            val photoPicked = avatarPhotoBmp != null
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(if (photoPicked) theme.accent.copy(alpha = 0.18f) else theme.bgSurface)
                                    .border(if (photoPicked) 3.dp else 1.dp, if (photoPicked) theme.accent else theme.borderCard, CircleShape)
                                    .clickable { signupAvatarPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val pb = avatarPhotoBmp
                                if (pb != null) Image(pb.asImageBitmap(), null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                                else YpIcon(icon = YpIcons.User, contentDescription = null, tint = theme.textMuted, size = 24.dp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (photoPicked) (if (arabic) "صورتك جاهزة، اضغط الدائرة لتغييرها." else "Your photo is set. Tap the circle to change it.")
                                           else (if (arabic) "ارفع صورة من جهازك وحدّد قصّها بنفسك." else "Upload a photo from your device. You set the square crop."),
                                    color = theme.textMuted,
                                    fontSize = 12.sp,
                                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                                )
                                if (photoPicked) Text(
                                    text = if (arabic) "إزالة الصورة" else "Remove photo",
                                    color = theme.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand,
                                    modifier = Modifier.clickable { avatarPhotoBytes = null; avatarPhotoBmp = null }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val maleIdx = com.younes.ypharma.ui.components.RoleAvatars.maleIndices(role).filter { it < faces }
                        val femaleIdx = (0 until faces).filter { it !in maleIdx }
                        // How many avatars fit across the card, instead of a hardcoded four. Four 60dp
                        // circles with 10dp gaps need 270dp; the card gives 268dp at 360dp, so the last
                        // one overhung by 2dp, and at 320dp it overhung by 42dp.
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val avatarGap = 10.dp
                        val perRow = ((maxWidth + avatarGap) / (60.dp + avatarGap)).toInt().coerceAtLeast(1)
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf((if (arabic) "رجال" else "Men") to maleIdx, (if (arabic) "نساء" else "Women") to femaleIdx).forEach { (groupLabel, idxs) ->
                                if (idxs.isNotEmpty()) {
                                    Text(
                                        text = groupLabel, color = theme.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                        fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                                    )
                                    idxs.chunked(perRow).forEach { rowIdx ->
                                        // Centred, so a short last row (3 then 2 at 320dp) reads as a
                                        // deliberate block rather than a row that ran out of circles.
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                        ) {
                                            rowIdx.forEach { idx ->
                                                val picked = avatarVariant == idx
                                                Box(
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(CircleShape)
                                                        .background(if (picked) theme.accent.copy(alpha = 0.18f) else Color.Transparent)
                                                        .border(if (picked) 3.dp else 1.dp, if (picked) theme.accent else theme.borderCard, CircleShape)
                                                        .clickable { avatarVariant = idx; avatarPhotoBytes = null; avatarPhotoBmp = null }
                                                        .padding(3.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    com.younes.ypharma.ui.components.RoleAvatarAt(role = role, index = idx, size = 50.dp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    // PRIMARY SIGN IN BUTTON
                    if (message != null) {
                        Text(
                            text = message!!,
                            color = if (messageIsError) Color(0xFFFF9B9B) else theme.textMuted,
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Button(
                        onClick = { submit() },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = com.younes.ypharma.ui.theme.YpShape.button,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                    ) {
                        Text(
                            text = if (selectedAuthMode == 0) {
                                if (arabic) "دخول لمنصة ypharma" else "Sign In to ypharma"
                            } else {
                                if (arabic) "إنشاء وتفعيل الحساب" else "Create Account"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedAuthMode == 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (arabic) "لديك حساب بالفعل؟" else "Already have an account?", color = theme.textMuted, fontSize = 12.sp, fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (arabic) "سجّل الدخول" else "Sign in", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand,
                                modifier = Modifier.clickable { selectedAuthMode = 0; message = null })
                        }
                    }

                    // BIOMETRIC QUICK LOGIN BUTTON WITH SVG ICON
                    OutlinedButton(
                        onClick = {
                            messageIsError = true
                            val act = ctx as? android.app.Activity
                            if (act == null || !com.younes.ypharma.data.BiometricVault.supported) {
                                message = if (arabic) "جهازك لا يدعم الدخول بالبصمة." else "This device doesn't support biometric sign-in."
                            } else if (!com.younes.ypharma.data.BiometricVault.isEnabled(act)) {
                                message = if (arabic) "سجّل الدخول بكلمة المرور مرة واحدة وفعّل البصمة، وبعدها تدخل بها." else "Sign in once with your password and enable biometrics. After that you can use your fingerprint."
                            } else {
                                com.younes.ypharma.data.BiometricVault.unlock(act,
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
                                                AuthStore.refreshToken?.let { com.younes.ypharma.data.BiometricVault.update(act, cred.first, it) }
                                                onLoginSuccess()
                                            } else {
                                                com.younes.ypharma.data.BiometricVault.disable(act)
                                                message = if (arabic) "انتهت الجلسة. سجّل الدخول بكلمة المرور مرة أخرى." else "Session expired. Sign in with your password again."
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.textMain)
                    ) {
                        YpIcon(YpIcons.Fingerprint, contentDescription = null, tint = theme.accent, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (arabic) "دخول سريع بالبصمة الحيوية" else "Biometric Quick Sign In",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CONTINUE AS GUEST BUTTON
            TextButton(
                onClick = onContinueAsGuest,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = if (arabic) "تصفح كضيف بدون تسجيل دخول ←" else "Continue as Guest / Offline Browse →",
                    color = theme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // DISCLAIMER & PRIVACY NOTE
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (arabic) "التطبيق للتذكير فقط ولا يغني عن استشارة الطبيب أو الصيدلي"
                    else "For medication reminder only. Consult your physician or pharmacist.",
                    color = theme.textSoft,
                    fontSize = 11.sp,
                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                )
                Text(
                    text = if (arabic) "بياناتك الصحية مشفرة ومحفوظة محلياً 100% على جهازك"
                    else "All clinical records are 100% locally encrypted on your device.",
                    color = theme.textSoft,
                    fontSize = 10.sp,
                    fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand
                )
            }
        }
    }
    }
}