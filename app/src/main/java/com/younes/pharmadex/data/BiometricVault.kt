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
        val builder = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(builder.build()) }.generateKey()
    }

    private fun promptCrypto(
        act: Activity,
        title: String,
        negative: String,
        cipher: Cipher,
        onOk: (Cipher) -> Unit,
        onFail: (String) -> Unit,
    ) {
        if (!supported) { onFail("unsupported"); return }
        val cancel = CancellationSignal()
        val p = BiometricPrompt.Builder(act).setTitle(title)
            .setNegativeButton(negative, act.mainExecutor) { _, _ -> onFail("cancel") }.build()
        val crypto = BiometricPrompt.CryptoObject(cipher)
        p.authenticate(crypto, cancel, act.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                val authed = result?.cryptoObject?.cipher
                if (authed != null) onOk(authed) else onFail("missing_crypto")
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onFail(errString?.toString() ?: "error")
            }
        })
    }

    private fun saveEncrypted(ctx: Context, cipher: Cipher, email: String, refresh: String) {
        val plain = "$email\n$refresh".toByteArray(Charsets.UTF_8)
        val ct = cipher.doFinal(plain)
        plain.fill(0)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("blob", Base64.encodeToString(ct, Base64.NO_WRAP))
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP)).apply()
    }

    /** Ask for biometric CryptoObject proof, then protect the current session's refresh token. */
    fun enroll(act: Activity, title: String, negative: String, email: String, refresh: String, done: (Boolean) -> Unit) {
        val cipher = try {
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        } catch (_: android.security.keystore.KeyPermanentlyInvalidatedException) {
            disable(act)
            try { Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) } }
            catch (_: Exception) { done(false); return }
        } catch (_: Exception) {
            done(false); return
        }
        promptCrypto(act, title, negative, cipher, { authed ->
            done(try { saveEncrypted(act, authed, email, refresh); true } catch (_: Exception) { false })
        }, { done(false) })
    }

    /** Unlock with biometric CryptoObject proof and return (email, refresh token), or null. */
    fun unlock(act: Activity, title: String, negative: String, done: (Pair<String, String>?) -> Unit) {
        val sp = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val blob = sp.getString("blob", null); val iv = sp.getString("iv", null)
        if (blob == null || iv == null) { done(null); return }
        val cipher = try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            }
        } catch (_: android.security.keystore.KeyPermanentlyInvalidatedException) {
            disable(act); done(null); return
        } catch (_: Exception) {
            done(null); return
        }
        promptCrypto(act, title, negative, cipher, { authed ->
            done(try {
                val raw = authed.doFinal(Base64.decode(blob, Base64.NO_WRAP))
                val parts = String(raw, Charsets.UTF_8).split("\n", limit = 2)
                raw.fill(0)
                if (parts.size == 2) parts[0] to parts[1] else null
            } catch (_: Exception) { null })
        }, { done(null) })
    }

    /**
     * Per-operation biometric keys require fresh user authentication to encrypt.
     * Kept as a no-op hook for callers after background token refresh so we never weaken the key.
     */
    fun update(ctx: Context, email: String, refresh: String) {
        // Re-enrollment requires an interactive biometric prompt (CryptoObject).
    }
}
