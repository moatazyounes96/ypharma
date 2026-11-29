package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.ui.theme.YpFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One page for the emailed code: sign-up confirmation (recovery = false) or password recovery
 * (recovery = true). The user types the code from the email, we verify it with Supabase Auth, and
 * onVerified fires once the session is stored. Resend has a 60 second cooldown.
 */
@Composable
fun OtpCodeScreen(
    arabic: Boolean,
    email: String,
    recovery: Boolean = false,
    onVerified: () -> Unit,
    onBack: () -> Unit
) {
    val navy = Color(0xFF071332)
    val mint = Color(0xFF4FD39C)
    val ff = if (arabic) YpFont.Cairo else YpFont.Quicksand
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var cooldown by remember { mutableStateOf(60) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(cooldown) {
        if (cooldown > 0) { delay(1000); cooldown -= 1 }
    }

    fun verify() {
        if (busy || code.length < 6) return
        busy = true; message = null
        scope.launch {
            val r = AuthStore.verifyOtp(email, code, if (recovery) "recovery" else "signup")
            busy = false
            when (r) {
                AuthStore.Result.OK -> onVerified()
                AuthStore.Result.NETWORK -> { isError = true; message = if (arabic) "تعذر الاتصال بالخادم. حاول مرة أخرى." else "Couldn't reach the server. Try again." }
                AuthStore.Result.RATE_LIMIT -> { isError = true; message = if (arabic) "محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى." else "Too many attempts. Wait a minute and try again." }
                else -> { isError = true; message = if (arabic) "الكود غير صحيح أو انتهت صلاحيته." else "That code is wrong or has expired." }
            }
        }
    }

    fun resend() {
        if (busy || cooldown > 0) return
        busy = true; message = null
        scope.launch {
            val r = if (recovery) AuthStore.recover(email) else AuthStore.resendSignupCode(email)
            busy = false
            if (r == AuthStore.Result.OK || r == AuthStore.Result.RESET_SENT) {
                isError = false; cooldown = 60
                message = if (arabic) "أرسلنا كودًا جديدًا إلى بريدك." else "We sent a new code to your email."
            } else {
                isError = true
                message = if (r == AuthStore.Result.RATE_LIMIT) { if (arabic) "انتظر قليلًا قبل طلب كود جديد." else "Wait a moment before asking for a new code." }
                          else { if (arabic) "تعذر إرسال الكود. حاول مرة أخرى." else "Couldn't send the code. Try again." }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(navy)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 72.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (recovery) (if (arabic) "كود إعادة تعيين كلمة المرور" else "Password reset code")
                else (if (arabic) "أكّد بريدك الإلكتروني" else "Confirm your email"),
                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = ff, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "أرسلنا كودًا من 6 أرقام إلى $email. اكتبه هنا." else "We sent a 6-digit code to $email. Enter it below.",
                color = Color(0xFFCBD5E1), fontSize = 13.sp, fontFamily = ff, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Column(
                Modifier.fillMaxWidth().clip24().background(Color(0xB3081330)).border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(24.dp)).padding(22.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter { c -> c.isDigit() }.take(8) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 26.sp, letterSpacing = 8.sp, textAlign = TextAlign.Center, color = Color.White, fontWeight = FontWeight.Bold),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = mint, unfocusedBorderColor = Color(0x40FFFFFF), focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    placeholder = { Text("······", color = Color(0xFFA9B8D0), fontSize = 26.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                )
                Spacer(Modifier.height(14.dp))
                if (message != null) {
                    Text(message!!, color = if (isError) Color(0xFFFF9B9B) else Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = ff)
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = { verify() },
                    enabled = !busy && code.length >= 6,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mint)
                ) {
                    Text(if (arabic) "تأكيد" else "Verify", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, fontFamily = ff)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { resend() }, enabled = !busy && cooldown == 0, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(
                        if (cooldown > 0) (if (arabic) "إعادة إرسال الكود بعد $cooldown ث" else "Resend code in ${cooldown}s")
                        else (if (arabic) "إعادة إرسال الكود" else "Resend code"),
                        color = mint, fontSize = 12.sp, fontFamily = ff
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) {
                Text(if (arabic) "رجوع" else "Back", color = Color(0xFFCBD5E1), fontFamily = ff)
            }
        }
    }
}

private fun Modifier.clip24(): Modifier = this.then(Modifier.clip(RoundedCornerShape(24.dp)))
