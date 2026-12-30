package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.ui.components.PdHeroLogo
import com.younes.pharmadex.ui.theme.PdFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val OTP_LENGTH = 6

/**
 * The page for the emailed code, for sign-up confirmation (recovery = false) and password recovery
 * (recovery = true). Same plant photo and logo as the sign-in screen, six digit boxes (typing moves on,
 * backspace goes back, a pasted code fills all six), a Verify button, a 60 second resend countdown
 * and a Back link. The boxes always run left to right, even in the Arabic layout.
 */
@Composable
fun OtpCodeScreen(
    arabic: Boolean,
    email: String,
    recovery: Boolean = false,
    onVerified: () -> Unit,
    onBack: () -> Unit
) {
    val mint = Color(0xFF15A1F8)
    val navy = Color(0xFF0B0D11)
    val ff = if (arabic) PdFont.Cairo else PdFont.Quicksand
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var cooldown by remember { mutableStateOf(60) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    androidx.activity.compose.BackHandler { onBack() }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) { delay(1000); cooldown -= 1 }
    }
    LaunchedEffect(Unit) { try { focus.requestFocus() } catch (e: Exception) { } }

    fun verify() {
        if (busy || code.length < OTP_LENGTH) return
        busy = true; message = null; isError = false
        scope.launch {
            val r = AuthStore.verifyOtp(email, code, if (recovery) "recovery" else "signup")
            busy = false
            when (r) {
                AuthStore.Result.OK -> onVerified()
                AuthStore.Result.NETWORK -> { isError = true; message = if (arabic) "تعذر الاتصال بالخادم. حاول مرة أخرى." else "Couldn't reach the server. Try again." }
                AuthStore.Result.RATE_LIMIT -> { isError = true; message = if (arabic) "محاولات كثيرة. انتظر دقيقة وحاول مرة أخرى." else "Too many attempts. Wait a minute and try again." }
                else -> { isError = true; code = ""; message = if (arabic) "الكود غير صحيح أو انتهت صلاحيته." else "That code is wrong or has expired." }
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
                isError = false; cooldown = 60; code = ""
                message = if (arabic) "أرسلنا كودًا جديدًا إلى بريدك." else "We sent a new code to your email."
            } else {
                isError = true
                message = if (r == AuthStore.Result.RATE_LIMIT) { if (arabic) "انتظر قليلًا قبل طلب كود جديد." else "Wait a moment before asking for a new code." }
                          else { if (arabic) "تعذر إرسال الكود. حاول مرة أخرى." else "Couldn't send the code. Try again." }
            }
        }
    }

    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(Color(0xFF0B0D11))
    Box(Modifier.fillMaxSize().background(navy)) {
        PlantPhoto(SplashPlants.all[SplashPlants.current.mod(SplashPlants.all.size)])
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.0f to navy.copy(alpha = 0.78f), 0.5f to navy.copy(alpha = 0.58f), 1.0f to navy.copy(alpha = 0.90f))))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 56.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PdHeroLogo(onDark = true, arabic = arabic)
            Spacer(Modifier.height(28.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(com.younes.pharmadex.ui.theme.photoPanelFill())
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (recovery) (if (arabic) "كود إعادة تعيين كلمة المرور" else "Password reset code")
                    else (if (arabic) "أكّد بريدك الإلكتروني" else "Confirm your email"),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = ff, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) "أرسلنا كودًا من 6 أرقام إلى" else "We sent a 6-digit code to",
                    color = Color(0xFFCBD5E1), fontSize = 13.sp, fontFamily = ff, textAlign = TextAlign.Center
                )
                // The email is always left to right, whatever the layout.
                Text("\u2066$email\u2069", color = mint, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = PdFont.Quicksand, textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BasicTextField(
                        value = code,
                        onValueChange = { v -> code = com.younes.pharmadex.Digits.digitsOnly(v).take(OTP_LENGTH); if (isError) { isError = false; message = null } },
                        modifier = Modifier.focusRequester(focus),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        cursorBrush = SolidColor(Color.Transparent),
                        textStyle = TextStyle(color = Color.Transparent),
                        decorationBox = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (i in 0 until OTP_LENGTH) {
                                    val active = i == code.length && !busy
                                    val border = when {
                                        isError -> Color(0xFFFF9B9B)
                                        active -> mint
                                        i < code.length -> Color(0x99FFFFFF)
                                        else -> Color(0x40FFFFFF)
                                    }
                                    Box(
                                        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x1AFFFFFF))
                                            .border(if (active || isError) 2.dp else 1.dp, border, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (i < code.length) code[i].toString() else "",
                                            color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                            fontFamily = PdFont.Quicksand, textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                if (message != null) {
                    Text(message!!, color = if (isError) Color(0xFFFF9B9B) else Color(0xFFCBD5E1), fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold, fontFamily = ff, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = { verify() },
                    enabled = !busy && code.length >= OTP_LENGTH,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mint, disabledContainerColor = Color(0x334FD39C))
                ) {
                    Text(if (arabic) "تأكيد" else "Verify", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF06281F), fontFamily = ff)
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { resend() }, enabled = !busy && cooldown == 0) {
                    Text(
                        if (cooldown > 0) (if (arabic) "إعادة إرسال الكود بعد $cooldown ث" else "Resend code in ${cooldown}s")
                        else (if (arabic) "إعادة إرسال الكود" else "Resend code"),
                        color = if (cooldown > 0) Color(0xFFA9B8D0) else mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = ff
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onBack) {
                Text(if (arabic) "→ رجوع" else "← Back", color = mint, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = ff)
            }
        }
    }
}
