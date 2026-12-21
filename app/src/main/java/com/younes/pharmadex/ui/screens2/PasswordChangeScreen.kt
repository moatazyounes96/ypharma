package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.ui.theme.PdColor
import kotlinx.coroutines.launch

/**
 * Changing the password needs proof it is the account holder: either the current password, or a
 * one-time code sent to the account email. An active session alone is not enough.
 */
@Composable
fun PasswordChangeScreen(arabic: Boolean = false, email: String = "", onBack: () -> Unit = {}) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val scope = rememberCoroutineScope()
    androidx.activity.compose.BackHandler { onBack() }
    var mode by remember { mutableStateOf(0) } // 0 = current password, 1 = code by email
    var current by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var np by remember { mutableStateOf("") }
    var np2 by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }

    fun fail(text: String) { ok = false; msg = text }

    fun finishChange() {
        if (np != np2) { fail(t("كلمتا المرور غير متطابقتين.", "The two passwords don't match.")); return }
        if (!AuthStore.passwordOk(np)) { fail(t("كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام.", "Use at least 8 characters with letters and numbers.")); return }
        busy = true; msg = null
        scope.launch {
            val r = AuthStore.changePassword(np)
            busy = false
            if (r == AuthStore.Result.OK) {
                ok = true; msg = t("تم تغيير كلمة المرور.", "Password changed.")
                current = ""; code = ""; codeSent = false; np = ""; np2 = ""
            } else fail(
                when (r) {
                    AuthStore.Result.SHORT_PASSWORD -> t("كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام.", "Use at least 8 characters with letters and numbers.")
                    AuthStore.Result.SAME_PASSWORD -> t("كلمة المرور الجديدة يجب أن تختلف عن القديمة.", "The new password must be different from the old one.")
                    AuthStore.Result.SESSION_EXPIRED -> t("انتهت الجلسة. سجّل الدخول مرة أخرى.", "Your session expired. Sign in again.")
                    AuthStore.Result.RATE_LIMIT -> t("محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى.", "Too many attempts. Wait a minute and try again.")
                    AuthStore.Result.NETWORK -> t("تعذر الاتصال بالخادم. تأكد من الإنترنت وحاول مرة أخرى.", "Couldn't reach the server. Check your connection and try again.")
                    else -> t("تعذر تغيير كلمة المرور. حاول مرة أخرى.", "Couldn't change the password. Try again.")
                }
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        com.younes.pharmadex.ui.theme.HeaderStatusBarColor(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgSurface)
        Row(
            Modifier.fillMaxWidth().background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgSurface).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(PdColor.SurfaceSubtle).clickable { onBack() }, contentAlignment = Alignment.Center) {
                com.younes.pharmadex.ui.components.PdGlyph(
                    if (arabic) com.younes.pharmadex.ui.components.PdIcons.ArrowRight else com.younes.pharmadex.ui.components.PdIcons.ArrowLeft, 20.dp, PdColor.Navy)
            }
            Text(t("تغيير كلمة المرور", "Change password"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PdColor.Navy)
            Spacer(Modifier.size(36.dp))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            PdSectionCard {
                Text(
                    t("قبل تغيير كلمة المرور، يجب التأكد من أن هذا حسابك.",
                      "Before the password changes, we need to confirm this is your account."),
                    color = PdColor.TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0; msg = null },
                        label = { Text(t("كلمة المرور الحالية", "Current password")) })
                    FilterChip(selected = mode == 1, onClick = { mode = 1; msg = null },
                        label = { Text(t("كود على الإيميل", "Code by email")) })
                }
                Spacer(Modifier.height(14.dp))
                if (mode == 0) {
                    PdField(t("كلمة المرور الحالية", "Current password"), current, { current = it }, KeyboardType.Password, secret = !show)
                } else {
                    Text("\u2066$email\u2069", color = PdColor.Text, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    if (!codeSent) {
                        PdPrimaryButton(text = t("ابعت الكود", "Send the code"), enabled = !busy) {
                            busy = true; msg = null
                            scope.launch {
                                val r = AuthStore.sendEmailCode(email)
                                busy = false
                                if (r == AuthStore.Result.OK) { codeSent = true; ok = true; msg = t("بعتنالك كود على إيميلك.", "We sent a code to your email.") }
                                else fail(t("تعذر إرسال الكود. حاول مرة أخرى.", "Couldn't send the code. Try again."))
                            }
                        }
                    } else {
                        PdField(t("الكود", "Code"), code, { code = com.younes.pharmadex.Digits.digitsOnly(it).take(8) }, KeyboardType.Number)
                    }
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = PdColor.Divider)
                Spacer(Modifier.height(16.dp))
                PdField(t("كلمة المرور الجديدة", "New password"), np, { np = it }, KeyboardType.Password, secret = !show)
                Spacer(Modifier.height(12.dp))
                PdField(t("تأكيد كلمة المرور", "Confirm password"), np2, { np2 = it }, KeyboardType.Password, secret = !show)
                TextButton(onClick = { show = !show }) {
                    Text(if (show) t("إخفاء كلمة المرور", "Hide password") else t("إظهار كلمة المرور", "Show password"), color = PdColor.MintText)
                }
                Spacer(Modifier.height(16.dp))
                PdPrimaryButton(
                    text = t("حفظ كلمة المرور", "Save the password"),
                    enabled = !busy && np.isNotEmpty() && np2.isNotEmpty() && (if (mode == 0) current.isNotEmpty() else code.length >= 6)
                ) {
                    if (busy) return@PdPrimaryButton
                    if (np != np2) { fail(t("كلمتا المرور غير متطابقتين.", "The two passwords don't match.")); return@PdPrimaryButton }
                    if (!AuthStore.passwordOk(np)) { fail(t("كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام.", "Use at least 8 characters with letters and numbers.")); return@PdPrimaryButton }
                    if (mode == 0) {
                        busy = true; msg = null
                        scope.launch {
                            // Proving the current password: a real sign-in with it, then the change.
                            val v = AuthStore.login(email, current)
                            busy = false
                            if (v == AuthStore.Result.OK) finishChange()
                            else if (v == AuthStore.Result.NETWORK) fail(t("تعذر الاتصال بالخادم. تأكد من الإنترنت وحاول مرة أخرى.", "Couldn't reach the server. Check your connection and try again."))
                            else if (v == AuthStore.Result.RATE_LIMIT) fail(t("محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى.", "Too many attempts. Wait a minute and try again."))
                            else fail(t("كلمة المرور الحالية غير صحيحة.", "The current password is wrong."))
                        }
                    } else {
                        busy = true; msg = null
                        scope.launch {
                            val v = AuthStore.verifyOtp(email, code, "email")
                            busy = false
                            if (v == AuthStore.Result.OK) finishChange()
                            else if (v == AuthStore.Result.NETWORK) fail(t("تعذر الاتصال بالخادم. تأكد من الإنترنت وحاول مرة أخرى.", "Couldn't reach the server. Check your connection and try again."))
                            else if (v == AuthStore.Result.RATE_LIMIT) fail(t("محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى.", "Too many attempts. Wait a minute and try again."))
                            else fail(t("الكود غير صحيح أو انتهت صلاحيته.", "The code is wrong or expired."))
                        }
                    }
                }
                if (msg != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(msg!!, color = if (ok) PdColor.MintText else (if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else PdColor.Danger), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
