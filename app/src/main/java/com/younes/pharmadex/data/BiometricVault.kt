package com.younes.pharmadex.data

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Biometric quick sign-in. After a password sign-in the refresh token is encrypted with a
 * Keystore AES key that needs a fresh fingerprint/face unlock; the biometric button decrypts it
 * and exchanges it for a new session. Nothing sensitive is stored in plain text.
 */
object BiometricVault {
    private const val ALIAS = "pd_bio_key"
    private const val PREFS = "pd_bio"
    private const val WINDOW_SEC = 30

    val supported: Boolean get() = Build.VERSION.SDK_INT >= 28

    fun isEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("blob", null) != null

    fun disable(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        try { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) } catch (_: Exception) {}
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationValidityDurationSeconds(WINDOW_SEC)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }

    private fun prompt(act: Activity, title: String, negative: String, onOk: () -> Unit, onFail: (String) -> Unit) {
        if (!supported) { onFail("unsupported"); return }
        val cancel = CancellationSignal()
        val p = BiometricPrompt.Builder(act).setTitle(title)
            .setNegativeButton(negative, act.mainExecutor) { _, _ -> onFail("cancel") }.build()
        p.authenticate(cancel, act.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) { onOk() }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { onFail(errString?.toString() ?: "error") }
        })
    }

    private fun store(ctx: Context, email: String, refresh: String) {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val ct = c.doFinal("$email\n$refresh".toByteArray())
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("blob", Base64.encodeToString(ct, Base64.NO_WRAP))
            .putString("iv", Base64.encodeToString(c.iv, Base64.NO_WRAP)).apply()
    }

    /** Ask for fingerprint, then protect the current session's refresh token with it. */
    fun enroll(act: Activity, title: String, negative: String, email: String, refresh: String, done: (Boolean) -> Unit) {
        prompt(act, title, negative, {
            done(try { store(act, email, refresh); true } catch (e: Exception) { false })
        }, { done(false) })
    }

    /** Unlock with fingerprint and return (email, refresh token), or null. Re-stores nothing here. */
    fun unlock(act: Activity, title: String, negative: String, done: (Pair<String, String>?) -> Unit) {
        val sp = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val blob = sp.getString("blob", null); val iv = sp.getString("iv", null)
        if (blob == null || iv == null) { done(null); return }
        prompt(act, title, negative, {
            done(try {
                val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
                    init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
                }
                val parts = String(c.doFinal(Base64.decode(blob, Base64.NO_WRAP))).split("\n", limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else null
            } catch (_: android.security.keystore.KeyPermanentlyInvalidatedException) { disable(act); null } catch (e: Exception) { null })
        }, { done(null) })
    }

    /** Replace the stored token after a refresh (key is still unlocked inside the validity window). */
    fun update(ctx: Context, email: String, refresh: String) {
        try { store(ctx, email, refresh) } catch (_: Exception) {}
    }
}
