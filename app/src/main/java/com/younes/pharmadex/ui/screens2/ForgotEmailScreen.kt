package com.younes.pharmadex.ui.screens2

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.components.PdHeroLogo
import com.younes.pharmadex.ui.theme.PdFont
import kotlinx.coroutines.launch

/**
 * Forgot-password page that asks for the email. Opened when "Forgot password?" is tapped with no email typed.
 * onSubmit checks the email is registered and sends the code; it returns an error text, or null when the
 * code page took over (so this page is dismissed by the caller).
 */
@Composable
fun ForgotEmailScreen(
    arabic: Boolean = false,
    initialEmail: String = "",
    onSubmit: suspend (String) -> String?,
    onBack: () -> Unit = {}
) {
    val mint = Color(0xFF15A1F8)
    val navy = Color(0xFF0B0D11)
    val ff = if (arabic) PdFont.Cairo else PdFont.Quicksand
    var email by remember { mutableStateOf(initialEmail) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    androidx.activity.compose.BackHandler { onBack() }

    fun submit() {
        if (busy) return
        val trimmed = email.trim()
        if (trimmed.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            message = if (arabic) "أدخل بريدًا إلكترونيًا صحيحًا." else "Enter a valid email address."
            return
        }
        busy = true; message = null
        scope.launch {
            val err = onSubmit(email.trim())
            busy = false
            if (err != null) message = err
        }
    }

    val fc = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = mint, unfocusedBorderColor = Color(0x40FFFFFF),
        focusedTextColor = Color.White, unfocusedTextColor = Color.White
    )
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
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp)).padding(22.dp)
            ) {
                Text(
                    if (arabic) "نسيت كلمة المرور؟" else "Forgot your password?",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = ff,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "اكتب بريدك الإلكتروني وسنرسل لك كود إعادة تعيين كلمة المرور." else "Enter your email and we'll send you a password reset code.",
                    color = Color(0xFFCBD5E1), fontSize = 13.sp, fontFamily = ff, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Text(if (arabic) "البريد الإلكتروني" else "Email", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = ff)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = email, onValueChange = { email = it; message = null },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = fc, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                if (message != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(message!!, color = Color(0xFFFF9B9B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = ff)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { submit() }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mint, disabledContainerColor = Color(0x334FD39C))
                ) {
                    Text(
                        if (busy) (if (arabic) "جارٍ الإرسال…" else "Sending…") else (if (arabic) "إرسال الكود" else "Send code"),
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF06281F), fontFamily = ff
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onBack) {
                Text(if (arabic) "رجوع" else "Back", color = mint, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = ff)
            }
        }
    }
}
