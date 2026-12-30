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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.ui.components.PdHeroLogo
import com.younes.pharmadex.ui.theme.PdFont
import kotlinx.coroutines.launch

/**
 * Set-a-new-password page. Reached after the recovery code is verified (or from the legacy recovery link,
 * pharmadex://auth/reset). The recovery session kept by AuthStore authorises the change; on success the
 * pending state is cleared and the user signs in with the new password. Same look as the sign-in screen.
 */
@Composable
fun ResetPasswordScreen(
    arabic: Boolean = false,
    onDone: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val mint = Color(0xFF15A1F8)
    val navy = Color(0xFF0B0D11)
    val ff = if (arabic) PdFont.Cairo else PdFont.Quicksand
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    androidx.activity.compose.BackHandler { AuthStore.cancelRecovery(); onCancel() }

    fun submit() {
        if (busy) return
        if (!AuthStore.passwordOk(password)) {
            message = if (arabic) "كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام." else "Use at least 8 characters with letters and numbers."
            return
        }
        if (password != confirm) {
            message = if (arabic) "كلمتا المرور غير متطابقتين." else "The two passwords don't match."
            return
        }
        busy = true
        message = null
        scope.launch {
            val r = AuthStore.completeRecovery(password)
            busy = false
            if (r == AuthStore.Result.OK) onDone() else message = when (r) {
                AuthStore.Result.SAME_PASSWORD ->
                    if (arabic) "كلمة المرور الجديدة يجب أن تختلف عن القديمة." else "The new password must be different from the old one."
                AuthStore.Result.SHORT_PASSWORD ->
                    if (arabic) "كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام." else "Use at least 8 characters with letters and numbers."
                AuthStore.Result.SESSION_EXPIRED, AuthStore.Result.VALIDATION ->
                    if (arabic) "انتهت صلاحية الكود. ارجع واطلب كودًا جديدًا." else "The code session expired. Go back and request a new code."
                AuthStore.Result.NETWORK ->
                    if (arabic) "تعذر الاتصال بالخادم. حاول مرة أخرى." else "Couldn't reach the server. Try again."
                else ->
                    if (arabic) "تعذر تغيير كلمة المرور. حاول مرة أخرى." else "Couldn't change the password. Try again."
            }
        }
    }

    val fc = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = mint, unfocusedBorderColor = Color(0x40FFFFFF),
        focusedTextColor = Color.White, unfocusedTextColor = Color.White
    )
    val eye: @Composable () -> Unit = {
        TextButton(onClick = { show = !show }) {
            Text(if (show) (if (arabic) "إخفاء" else "Hide") else (if (arabic) "إظهار" else "Show"), color = mint, fontSize = 12.sp, fontFamily = ff)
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
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp)).padding(22.dp)
            ) {
                Text(
                    if (arabic) "كلمة مرور جديدة" else "Set a new password",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = ff,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "اختر كلمة مرور جديدة لحسابك." else "Choose a new password for your account.",
                    color = Color(0xFFCBD5E1), fontSize = 13.sp, fontFamily = ff, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Text(if (arabic) "كلمة المرور الجديدة" else "New password", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = ff)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = password, onValueChange = { password = it; message = null },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = fc, singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = eye
                )
                Spacer(Modifier.height(14.dp))
                Text(if (arabic) "تأكيد كلمة المرور" else "Confirm password", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = ff)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = confirm, onValueChange = { confirm = it; message = null },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = fc, singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "8 أحرف على الأقل، حروف وأرقام." else "At least 8 characters, letters and numbers.",
                    color = Color(0xFFA9B8D0), fontSize = 11.sp, fontFamily = ff
                )
                if (message != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(message!!, color = Color(0xFFFF9B9B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = ff)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { submit() }, enabled = !busy && password.isNotEmpty() && confirm.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mint, disabledContainerColor = Color(0x334FD39C))
                ) {
                    Text(
                        if (busy) (if (arabic) "جارٍ الحفظ…" else "Saving…") else (if (arabic) "حفظ كلمة المرور" else "Save password"),
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF06281F), fontFamily = ff
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = { AuthStore.cancelRecovery(); onCancel() }) {
                Text(if (arabic) "إلغاء" else "Cancel", color = mint, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = ff)
            }
        }
    }
}
