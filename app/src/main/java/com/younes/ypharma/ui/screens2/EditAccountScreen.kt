package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.OpenableColumns
import org.json.JSONObject
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.theme.YpColor
import kotlinx.coroutines.launch

/**
 * Edit account, laid out like the profile page: one card per subject, a section label above each.
 * Everything here is saved on its own, and the two sensitive changes (email, password) go through
 * their own flows instead of an inline field.
 */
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
    var needsVerify by remember { mutableStateOf(false) }
    var pHandle by remember { mutableStateOf("") }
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
            pHandle = if (pd.isNull("handle")) "" else pd.optString("handle")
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
    val locked = vstatus == "approved"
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
            syndicate = d.optString("syndicate_number")
            practice = d.optString("practice_status", "practicing").ifBlank { "practicing" }
            vstatus = d.optString("verification_status", "none")
            loadAvatar(d.optString("avatar_path").takeIf { it != "null" })
        }
    }
    // The server owns the username rules, so ask it while the person types and show the answer under the field.
    LaunchedEffect(pHandle) {
        val d = pHandle.trim()
        if (d.isEmpty()) { pHandleMsg = null; pHandleOk = null; return@LaunchedEffect }
        val shape = com.younes.ypharma.data.Username.error(d, arabic)
        if (shape != null) { pHandleMsg = shape; pHandleOk = false; return@LaunchedEffect }
        pHandleMsg = null; pHandleOk = null
        kotlinx.coroutines.delay(450)
        val r = try { CommunityApi.handleCheck(d) } catch (_: Exception) { null }
        if (pHandle.trim() != d) return@LaunchedEffect
        val code = r?.data?.optString("error")?.takeIf { it.isNotBlank() }
        pHandleMsg = when (code) {
            null -> null
            "HANDLE_TAKEN" -> t("الاسم ده محجوز، جرّب غيره.", "That name is taken.")
            "HANDLE_RESERVED" -> t("الاسم ده محجوز للنظام، جرّب غيره.", "That name is reserved.")
            else -> t("من ٣ إلى ٣٠ حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية.", "3-30 characters: lowercase letters, digits, dot or underscore.")
        }
        pHandleOk = (r != null && r.ok && code == null)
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
                else -> if (!busy) {
                    busy = true; msg = null
                    scope.launch {
                        val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                        val up = if (bytes == null) null else CommunityApi.uploadAvatar(bytes, mime)
                        busy = false
                        if (up != null && up.ok) {
                            avatar = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes!!.size)
                            ok = true; msg = t("تم تحديث الصورة الشخصية.", "Profile photo updated.")
                        } else { ok = false; msg = t("تعذر رفع الصورة. حاول مرة أخرى.", "Couldn't upload the photo. Try again.") }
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
            AuthStore.Result.VALIDATION -> t("راجع البيانات اللي كتبتها.", "Check the details you entered.")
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

    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        // Top bar
        Row(
            Modifier.fillMaxWidth().background(YpColor.Surface).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(YpColor.SurfaceSubtle).clickable { onBack() }, contentAlignment = Alignment.Center) {
                com.younes.ypharma.ui.components.YpGlyph(
                    if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowRight else com.younes.ypharma.ui.components.YpIcons.ArrowLeft, 20.dp, YpColor.Navy)
            }
            Text(t("تعديل الحساب", "Edit account"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = YpColor.Navy)
            Spacer(Modifier.size(36.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))

            // Photo
            YpSectionCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(YpColor.MintTint), contentAlignment = Alignment.Center) {
                        val bmp = avatar
                        if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text((nameEn.ifBlank { nameAr }).take(1).uppercase(), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = YpColor.MintDark)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { avatarPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, YpColor.BorderOutline)
                    ) { Text(t("ارفع صورة من الملفات", "Upload a photo from files"), color = YpColor.MintDark, fontWeight = FontWeight.SemiBold) }
                    Spacer(Modifier.height(6.dp))
                    Text(t("JPG أو PNG أو WebP، حتى 5 ميجابايت.", "JPG, PNG or WebP, up to 5 MB."), color = YpColor.TextMuted, fontSize = 11.sp)
                }
            }

            YpSectionLabel(t("البيانات الشخصية", "Personal details"))
            YpSectionCard {
                YpField(t("الاسم بالعربي", "Name (Arabic)"), nameAr, { nameAr = it })
                Spacer(Modifier.height(12.dp))
                YpField(t("الاسم بالإنجليزي", "Name (English)"), nameEn, { nameEn = it })
                Spacer(Modifier.height(12.dp))
                YpField(t("رقم الهاتف", "Phone"), phone, { phone = it }, KeyboardType.Phone)
                Spacer(Modifier.height(14.dp))
                YpPrimaryButton(
                    text = t("حفظ البيانات", "Save details"),
                    enabled = !busy && (nameAr.isNotBlank() || nameEn.isNotBlank())
                ) { run(t("تم حفظ البيانات.", "Details saved.")) { AuthStore.updateAccount(nameAr, nameEn, phone) } }
            }

            YpSectionLabel(t("الملف العام", "Public profile"))
            YpSectionCard {
                Text(t("ده اللي بيظهر لباقي الأعضاء في التوك.", "This is what other members see in Talk."), color = YpColor.TextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                YpField(t("اسم المستخدم", "Username"), pHandle, { pHandle = com.younes.ypharma.data.Username.normalize(it) })
                when {
                    pHandleMsg != null -> { Spacer(Modifier.height(6.dp)); Text(pHandleMsg!!, color = YpColor.Danger, fontSize = 12.sp) }
                    pHandleOk == true -> { Spacer(Modifier.height(6.dp)); Text(t("الاسم متاح.", "Available."), color = YpColor.MintDark, fontSize = 12.sp) }
                }
                Spacer(Modifier.height(4.dp))
                Text(t("${pHandle.length}/30 حرف، ويتغير مرة كل ٤٠ يوم.", "${pHandle.length}/30 characters. It can be changed once every 40 days."), color = if (pHandle.length > 30) YpColor.Danger else YpColor.TextMuted, fontSize = 11.sp)
                if (false) Text("", color = YpColor.TextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                YpField(t("المدينة أو المكان", "Location"), pLocation, { if (it.length <= 80) pLocation = it })
                Spacer(Modifier.height(12.dp))
                Text(t("نبذة قصيرة", "Short bio"), color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = pBio, onValueChange = { if (it.length <= 400) pBio = it },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 5, shape = RoundedCornerShape(14.dp),
                    supportingText = { Text(pBio.length.toString() + " / 400", fontSize = 11.sp, color = YpColor.TextMuted) }
                )
                Spacer(Modifier.height(10.dp))
                Text(t("التخصصات", "Specialties"), color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pSpecInput, onValueChange = { if (it.length <= 40) pSpecInput = it }, singleLine = true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(t("مثال: أدوية قلب", "e.g. Cardiology"), fontSize = 13.sp) }
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val s = pSpecInput.trim()
                            if (s.isNotEmpty() && pSpec.size < 6 && pSpec.none { it.equals(s, true) }) { pSpec = pSpec + s; pSpecInput = "" }
                        },
                        enabled = pSpecInput.isNotBlank() && pSpec.size < 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = YpColor.MintDark, contentColor = Color.White)
                    ) { Text(t("إضافة", "Add")) }
                }
                if (pSpec.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pSpec.forEach { s ->
                            InputChip(selected = false, onClick = { pSpec = pSpec - s }, label = { Text(s) }, trailingIcon = { Text("x") })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                YpPrimaryButton(text = t("حفظ الملف العام", "Save public profile"), enabled = !busy) {
                    if (busy) return@YpPrimaryButton
                    val nameErr = com.younes.ypharma.data.Username.error(pHandle, arabic)
                    if (nameErr != null) { pOk = false; pMsg = nameErr; return@YpPrimaryButton }
                    busy = true; pMsg = null
                    scope.launch {
                        val r = CommunityApi.setMyProfile(pHandle.trim().lowercase(), pLocation.trim(), pBio.trim(), pSpec)
                        busy = false
                        val err = r.error ?: ""
                        pOk = r.ok
                        pMsg = if (r.ok) t("تم حفظ الملف العام.", "Public profile saved.")
                        else if (err.contains("HANDLE_TAKEN")) t("اسم المستخدم محجوز، جرّب غيره.", "That username is taken. Try another.")
                        else if (err.contains("HANDLE_RESERVED")) t("اسم المستخدم ده محجوز للنظام.", "That username is reserved.")
                        else if (err.contains("HANDLE_INVALID")) t("اسم المستخدم من ٣ إلى ٣٠ حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية.", "Handle must be 3-30 characters: lowercase letters, digits, dot or underscore.")
                        else if (err.contains("HANDLE_COOLDOWN")) {
                            val d = com.younes.ypharma.data.Username.cooldownDays(err) ?: com.younes.ypharma.data.Username.COOLDOWN_DAYS
                            t("تقدر تغيّر اسم المستخدم بعد $d يوم.", "You can change your username in $d days.")
                        }
                        else if (err.contains("BIO_TOO_LONG")) t("النبذة أطول من ٤٠٠ حرف.", "Bio is over 400 characters.")
                        else if (err.contains("LOCATION_TOO_LONG")) t("المكان أطول من ٨٠ حرف.", "Location is over 80 characters.")
                        else if (err.contains("TOO_MANY_SPECIALTIES")) t("٦ تخصصات كحد أقصى.", "Six specialties at most.")
                        else t("تعذر الحفظ. حاول مرة أخرى.", "Couldn't save. Try again.")
                    }
                }
                if (pMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(pMsg!!, color = if (pOk) YpColor.MintDark else YpColor.Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            YpSectionLabel(t("أمان الحساب", "Account security"))
            YpSectionCard {
                // Email: the change only lands after the new address is confirmed.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(t("البريد الإلكتروني", "Email"), color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(AuthStore.signedInId.orEmpty(), color = YpColor.Text, fontSize = 14.sp)
                    }
                    TextButton(onClick = { emailOpen = !emailOpen }) {
                        Text(if (emailOpen) t("إلغاء", "Cancel") else t("تغيير", "Change"), color = YpColor.MintDark, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (emailOpen) {
                    Spacer(Modifier.height(10.dp))
                    YpField(t("البريد الجديد", "New email"), newEmail, { newEmail = it }, KeyboardType.Email)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        t("هنبعت رابط تأكيد للبريد الجديد. البريد الحالي هو اللي بتدخل بيه لحد ما تأكد الجديد.",
                          "We send a confirmation link to the new address. Your current email stays your login until you confirm the new one."),
                        color = YpColor.TextMuted, fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    YpPrimaryButton(
                        text = t("ابعت رابط التأكيد", "Send the confirmation link"),
                        enabled = !busy && newEmail.isNotBlank() && AuthStore.normalize(newEmail) != AuthStore.signedInId
                    ) {
                        run(t("أرسلنا رابط التأكيد. البريد بيتغير بعد ما تأكده.", "Confirmation link sent. The email changes once you confirm it.")) { AuthStore.changeEmail(newEmail) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = YpColor.Divider)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(t("كلمة المرور", "Password"), color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(t("غيّرها بعد التأكد من هويتك.", "Change it after confirming it is you."), color = YpColor.Text, fontSize = 13.sp)
                    }
                    TextButton(onClick = { showPwScreen = true }) {
                        Text(t("تغيير", "Change"), color = YpColor.MintDark, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            YpSectionLabel(t("الدور والنقابة", "Role and syndicate"))
            YpSectionCard {
                if (locked) {
                    Text(t("حسابك موثّق، فالدور ورقم النقابة مقفولين. للتغيير تواصل مع الإدارة.",
                        "Your account is verified, so role and syndicate number are locked. Contact the admin team to change them."),
                        color = YpColor.TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                }
                val roles = listOf("patient" to t("مستخدم", "User"), "pharmacist" to t("صيدلي", "Pharmacist"), "doctor" to t("طبيب", "Doctor"), "dentist" to t("طبيب أسنان", "Dentist"))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    roles.forEach { (k, label) -> FilterChip(selected = role == k, onClick = { if (!locked) { role = k; needsVerify = false } }, enabled = !locked, label = { Text(label) }) }
                }
                Spacer(Modifier.height(10.dp))
                if (role != "patient") {
                    YpField(t("رقم القيد بالنقابة", "Syndicate registration number"), syndicate, { if (!locked) syndicate = it })
                    Spacer(Modifier.height(10.dp))
                    val prs = listOf("practicing" to t("ممارس", "Practicing"), "student" to t("طالب", "Student"), "retired" to t("متقاعد", "Retired"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        prs.forEach { (k, label) -> FilterChip(selected = practice == k, onClick = { if (!locked) practice = k }, enabled = !locked, label = { Text(label) }) }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (!locked) {
                    YpPrimaryButton(text = t("حفظ الدور والنقابة", "Save role and syndicate"), enabled = !busy) {
                        if (busy) return@YpPrimaryButton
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
                    if (needsVerify) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenVerification, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, YpColor.BorderOutline)) {
                            Text(t("تقديم طلب توثيق جديد", "Submit a new verification request"), color = YpColor.MintDark)
                        }
                    }
                }
            }

            if (msg != null) {
                Spacer(Modifier.height(14.dp))
                Text(msg!!, color = if (ok) YpColor.MintDark else YpColor.Danger, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

/** One card: solid surface, soft border, the same radius and padding everywhere on this screen. */
@Composable
fun YpSectionCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = YpColor.Surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, YpColor.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun YpSectionLabel(text: String) {
    Spacer(Modifier.height(18.dp))
    Text(text, color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}

@Composable
fun YpField(label: String, value: String, onChange: (String) -> Unit, kb: KeyboardType = KeyboardType.Text, secret: Boolean = false) {
    Text(label, color = YpColor.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = kb),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None
    )
}

@Composable
fun YpPrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = YpColor.MintDark, contentColor = Color.White)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}
