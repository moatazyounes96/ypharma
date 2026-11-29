package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.AuthStore
import kotlinx.coroutines.launch

/**
 * Shown when the password-recovery link opens the app (ypharma://auth/reset). The link carries a
 * short-lived session; this screen sets the new password with it and then clears the pending state.
 */
@Composable
fun ResetPasswordScreen(
    arabic: Boolean = false,
    onDone: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (busy) return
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
                AuthStore.Result.SHORT_PASSWORD ->
                    if (arabic) "كلمة المرور 8 أحرف على الأقل وتحتوي على حروف وأرقام." else "Use at least 8 characters with letters and numbers."
                AuthStore.Result.SESSION_EXPIRED ->
                    if (arabic) "الرابط منتهي أو مستخدم. اطلب رابطًا جديدًا." else "This link expired or was already used. Request a new one."
                else ->
                    if (arabic) "تعذر تغيير كلمة المرور. حاول مرة أخرى." else "Couldn't change the password. Try again."
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                if (arabic) "كلمة مرور جديدة" else "Set a new password",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(if (arabic) "كلمة المرور الجديدة" else "New password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text(if (arabic) "تأكيد كلمة المرور" else "Confirm password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            message?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { submit() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (busy) (if (arabic) "جارٍ الحفظ…" else "Saving…")
                    else (if (arabic) "حفظ" else "Save")
                )
            }
            TextButton(onClick = { AuthStore.cancelRecovery(); onCancel() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (arabic) "إلغاء" else "Cancel")
            }
        }
    }
}
