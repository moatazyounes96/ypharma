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
    Box(modifier = Modifier.fillMaxSize().background(Color(0xF20B0D11))) {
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
                text = if (arabic) "اسحب الصورة وكبّرها أو صغّرها. المربع الأبيض هو المستخدَم." else "Drag and pinch the photo. The white square is what gets used.",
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
    onToggleLanguage: () -> Unit = {},
    initialMode: Int = 0 // 0 = sign in, 1 = register (also used by screenshot tests)
) {
    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(Color(0xFF0B0D11))
    // A new account is a plain user unless the person says otherwise (Moa, 20 Dec 2026).
    var selectedPersona by rememberSaveable { mutableStateOf(UserPersona.PATIENT) }
    // A photo picked instead of a drawn avatar. The account does not exist yet at signup, so the
    // cropped bytes are held here and uploaded right after the account is created.
    var avatarPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var avatarPhotoBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // The picked photo being positioned on the interactive crop screen; non-null shows that screen.
    var cropSrc by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // Saved state, not plain memory: closing and reopening the app used to drop everything typed
    // here and land back on the sign-in tab (Moa, 20 Dec 2026). Passwords are never saved.
    var identifier by rememberSaveable { mutableStateOf("") }
    // One password per tab: they used to share a single field, so what was typed at sign-up
    // showed up in sign-in and typing there appended to it (Moa, 20 Dec 2026).
    var signInPassword by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(com.younes.pharmadex.AppSettings.rememberMe) }
    var selectedAuthMode by rememberSaveable { mutableStateOf(initialMode) } // 0 = Sign in, 1 = Register
    var confirmPassword by remember { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var countryDial by rememberSaveable { mutableStateOf(Countries.default.dial) }
    var country by remember { mutableStateOf(Countries.all.firstOrNull { it.dial == countryDial } ?: Countries.default) }
    var otpEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var otpRecovery by rememberSaveable { mutableStateOf(false) }
    var resetStage by rememberSaveable { mutableStateOf(false) }
    var forgotStage by rememberSaveable { mutableStateOf(false) }
    var nameAr by rememberSaveable { mutableStateOf("") }
    var nameEn by rememberSaveable { mutableStateOf("") }
    var handle by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    // The email error sits under the email field, where it belongs, not at the bottom of the form.
    var emailError by remember { mutableStateOf<String?>(null) }
    // Back asks once before closing the app.
    var exitArmed by remember { mutableStateOf(false) }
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
        AuthStore.Result.VALIDATION -> if (arabic) "راجع البيانات التي كتبتها." else "Check the details you entered."
        AuthStore.Result.SESSION_EXPIRED -> if (arabic) "انتهت الجلسة. سجّل الدخول مرة أخرى." else "Your session expired. Sign in again."
        AuthStore.Result.NOT_REGISTERED -> if (arabic) "هذا البريد غير مسجل لدينا." else "This email is not registered with us."
        AuthStore.Result.SAME_PASSWORD -> if (arabic) "كلمة المرور الجديدة يجب أن تختلف عن القديمة." else "The new password must be different from the old one."
    }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Back used to close the app outright from the sign-in screen, and from the sign-up tab it did
    // not even return to sign-in (Moa, 20 Dec 2026).
    androidx.activity.compose.BackHandler {
        when {
            selectedAuthMode == 1 -> { selectedAuthMode = 0; message = null; exitArmed = false }
            forgotStage || otpEmail != null -> { forgotStage = false; otpEmail = null; exitArmed = false }
            exitArmed -> (ctx as? android.app.Activity)?.finish()
            else -> {
                exitArmed = true
                messageIsError = false
                message = if (arabic) "اضغط رجوع مرة أخرى للخروج." else "Press back again to exit."
            }
        }
    }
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
    /** The handle the server could not confirm before sign-up, applied once the account exists. */
    var pendingHandle by remember { mutableStateOf<String?>(null) }

    suspend fun persistPendingHandle() {
        val wanted = pendingHandle ?: return
        pendingHandle = null
        try {
            com.younes.pharmadex.data.CommunityApi.setMyProfile(wanted, "", "", emptyList())
        } catch (_: Exception) { }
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
        // The email error belongs under the email field, not at the bottom of the form.
        AuthStore.idError(identifier)?.let { err ->
            emailError = errText(err)
            return
        }
        emailError = null
        // A password mismatch is the first thing to tell the user about: it is the error they can fix
        // without scrolling back through the form, and it used to be reported only after the name,
        // phone and syndicate checks had all passed.
        // One comparison for the screen and for AuthStore, and it forgives the characters a keyboard
        // adds that cannot be seen in a masked field. Both boxes looking identical while the check
        // said they differed is what blocked every new account (his report on 1.0.45, 21 Dec 2026).
        if (selectedAuthMode == 1 && !com.younes.pharmadex.data.SignupCheck.matches(signUpPassword, confirmPassword)) {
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
        val phoneDigits = phone.filter { it.isDigit() }
        // Phone is required for every account type and must fit the chosen country.
        if (selectedAuthMode == 1 && !Countries.isValid(country, phoneDigits)) {
            val n = Countries.lengthHint(country)
            message = if (arabic) "رقم الهاتف غير صحيح لـ ${country.nameAr}. المطلوب $n أرقام بدون رمز الدولة." else "Invalid phone number for ${country.nameEn}. Expected $n digits after +${country.dial}."; messageIsError = true; return
        }
        busy = true
        scope.launch {
            val r = if (selectedAuthMode == 0) AuthStore.login(identifier, signInPassword)
                    else {
                        // Pharmacists and doctors get a fixed title in front of the name (never typed by the user).
                        val extra = mutableMapOf(
                            "name_ar" to NameTitle.strip(nameAr).trim(),
                            "name_en" to NameTitle.strip(nameEn).trim()
                        )
                        extra["phone"] = Countries.e164(country, phoneDigits)
                        extra["handle"] = handle.trim().lowercase()
                        // The handle must be free before the account exists. The check runs without a
                        // session (talk_handle_check is granted to anon), and only a definite answer from
                        // the server stops the sign-up: if the check itself cannot run, the account is
                        // still created and the handle is applied straight after, where the database's
                        // unique index has the final word (Moa, 20 Dec 2026).
                        val wantedHandle = handle.trim().lowercase()
                        val hc = com.younes.pharmadex.data.CommunityApi.handleCheck(wantedHandle)
                        val hErr = if (hc.ok) hc.data?.optString("error")?.takeIf { it.isNotBlank() } else null
                        if (hErr != null) {
                            busy = false
                            message = when (hErr) {
                                "HANDLE_TAKEN" -> if (arabic) "اسم المستخدم هذا محجوز، اختر غيره." else "That handle is taken. Pick another."
                                "HANDLE_RESERVED" -> if (arabic) "اسم المستخدم هذا محجوز للنظام، اختر غيره." else "That handle is reserved. Pick another."
                                else -> if (arabic) "اسم المستخدم لازم يكون من 3 إلى 30 حرفًا إنجليزيًا صغيرة أو أرقام أو _ أو ." else "Use 3-30 lowercase letters, numbers, dot or underscore."
                            }
                            messageIsError = true
                            return@launch
                        }
                        // No answer from the check: carry the handle over and set it once the account exists.
                        pendingHandle = if (hc.ok) null else wantedHandle
                        AuthStore.register(
                            identifier,
                            com.younes.pharmadex.data.SignupCheck.passwordToSend(signUpPassword),
                            com.younes.pharmadex.data.SignupCheck.passwordToSend(confirmPassword),
                            role,
                            extra,
                        )
                    }
            when (r) {
                AuthStore.Result.OK -> {
                    if (selectedAuthMode == 1) { persistPendingHandle(); persistPendingAvatar() }
                    busy = false
                    // "Remember me" is recorded here, at the moment the session is created, from the box
                    // as it stands: flipping the box alone must never touch an existing session.
                    com.younes.pharmadex.AppSettings.updateRememberMe(rememberMe)
                    onLoginSuccess()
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
            bgPage = Color(0xFF0B0D11),
            bgSurface = if (AppThemeState.style == ThemeStyle.GLASS) Color(0xCC111318) else Color(0xF2111318),
            bgCard = photoPanelFill(),
            borderCard = Color(0x40FFFFFF),
            textMain = Color(0xFFF8FAFC),
            textMuted = Color(0xFFCBD5E1),
            textSoft = Color(0xFFA9B8D0),
            accent = Color(0xFF15A1F8),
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
                    selectedAuthMode = 0; signInPassword = ""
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
            // On a short screen (a phone held sideways) the hero gives way so the sign-in form and
            // its button stay on screen instead of falling below the fold (Moa, 20 Dec 2026).
            val shortScreen = maxHeight < 480.dp
            val heroH = if (shortScreen) maxHeight * 0.16f else maxHeight * 0.34f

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
                    .padding(
                        start = 22.dp, end = 22.dp,
                        top = if (shortScreen) 6.dp else 14.dp,
                        bottom = if (shortScreen) 6.dp else 16.dp,
                    )
            ) {
                // The wordmark on the start edge and the language switch on the end edge. Two
                // aligned children in a Box, not a weighted Row: the weighted spacer let the button
                // sit past the sheet's 22dp padding in English and clipped it at the screen edge
                // (main, 19 Dec 2026).
                Box(Modifier.fillMaxWidth().height(40.dp)) {
                    com.younes.pharmadex.ui.components.PdWordmark(
                        sizeSp = if (selectedAuthMode == 1) 32f else 36f,
                        onDark = true,
                        arabic = arabic,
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
                        // "Welcome back" is for someone coming back, not for the first screen a new
                        // person ever sees (Moa, 20 Dec 2026).
                        AuthStore.signedInId != null -> if (arabic) "أهلاً بيك من جديد" else "Welcome back"
                        else -> if (arabic) "سجّل الدخول لحسابك" else "Sign in to your account"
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
                    .border(1.dp, Apoth.Hair18, sheetShape),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // A maximum width, so a landscape phone or a tablet does not stretch the form edge to
                // edge and push the button below the fold (Moa, 20 Dec 2026).
                Column(
                    Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(formScroll)
                        .padding(horizontal = 20.dp)
                        .padding(top = if (shortScreen) 8.dp else 18.dp, bottom = if (shortScreen) 12.dp else 26.dp)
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

                    Spacer(Modifier.height(if (shortScreen) 10.dp else 18.dp))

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
                        Spacer(Modifier.height(6.dp))
                        // The chips name a role; the account does not get it at sign-up. The promise
                        // is corrected here, where the choice is made, not only in a note further
                        // down the form (his QA, 21 Dec 2026).
                        Text(
                            text = if (arabic) "الحساب يبدأ كمستخدم، وتُفعّل صفة الصيدلي أو الطبيب بعد إدخال رقم القيد والتحقق منه."
                            else "The account starts as a user. The pharmacist or doctor role is activated once the license ID is entered and verified.",
                            color = Apoth.TextSub,
                            fontSize = 10.5.sp,
                            lineHeight = 16.sp,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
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
                        onValueChange = { identifier = it; emailError = null },
                        placeholder = "name@example.com",
                        arabic = arabic,
                        ltr = true,
                        keyboardType = KeyboardType.Email,
                    )
                    emailError?.let { err ->
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = err,
                            color = Color(0xFFF87171),
                            fontSize = 11.5.sp,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    if (selectedAuthMode == 0) {
                        ApothFieldLabel(if (arabic) "كلمة المرور" else "Password", arabic)
                        Spacer(Modifier.height(6.dp))
                        ApothField(
                            value = signInPassword,
                            onValueChange = { signInPassword = it },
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
                                    value = signUpPassword,
                                    onValueChange = { signUpPassword = it },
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
                                            onClick = { country = c; countryDial = c.dial; countryMenu = false }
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
                        // A live confirmation, so the number is known good before the form is sent
                        // instead of only failing at submit (Moa, 20 Dec 2026).
                        val phoneDigitsNow = phone.filter { it.isDigit() }
                        val phoneOk = Countries.isValid(country, phoneDigitsNow)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (phoneOk) {
                                com.younes.pharmadex.ui.components.PdIcon(com.younes.pharmadex.ui.components.PdIcons.Check, null, tint = Apoth.Mint, size = 12.dp)
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                text = if (phoneOk) {
                                    if (arabic) "رقم صحيح: " + Countries.e164(country, phoneDigitsNow)
                                    else "Valid: " + Countries.e164(country, phoneDigitsNow)
                                } else {
                                    if (arabic) "اكتب الرقم بدون صفر البداية أو كود الدولة"
                                    else "Enter the number without the leading zero or country code"
                                },
                                color = if (phoneOk) Apoth.Mint else Apoth.TextFaint,
                                fontSize = 10.5.sp,
                                fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                            )
                        }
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

                        // Verification is not part of sign-up any more: the syndicate number and
                        // practice status are asked for after the person is in, in the account
                        // screen, so nobody fills a long form before seeing the app (Moa, 20 Dec 2026).
                        if (selectedPersona != UserPersona.PATIENT) {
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
                                    text = if (arabic) "حسابك هيبدأ كمستخدم فورًا. تقدر تضيف رقم القيد وتفعّل صفتك المهنية من حسابك بعد الدخول."
                                    else "Your account starts as a user right away. You can add the license ID and activate your professional role from your account after signing in.",
                                    color = Apoth.Sand,
                                    fontSize = 11.sp,
                                    lineHeight = 18.sp,
                                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                )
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
                                if (rememberMe) com.younes.pharmadex.ui.components.PdIcon(com.younes.pharmadex.ui.components.PdIcons.Check, null, tint = Apoth.OnMint, size = 12.dp)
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
                            color = if (messageIsError) Color(0xFFF87171) else Apoth.Mint,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.W600,
                            fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Main action.
                    Box(
                        Modifier
                            .fillMaxWidth()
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
    // Exactly the field's own placeholder metrics (13sp, normal weight, the same family) so the
    // prefix and the placeholder sit on one baseline; only the colour differs. 9dp separates them
    // (Moa, 20 Dec 2026: the old bold prefix with a fixed 18sp line height read as a subscript).
    Text(
        text = text,
        color = Apoth.Mint,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(end = 9.dp),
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
