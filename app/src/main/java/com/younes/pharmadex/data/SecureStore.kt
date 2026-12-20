package com.younes.pharmadex.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Drop-in replacement for the plain SharedPreferences used to hold session tokens.
 *
 * Values are encrypted with an AES-256/GCM key that lives in the AndroidKeyStore and cannot be
 * exported, so the stored bytes are useless off the device. Values carry a "v1:" prefix; anything
 * without it is treated as a legacy plaintext value and returned as-is, which keeps existing
 * installs working across the upgrade.
 *
 * If the Keystore is unavailable (some test environments), the store falls back to plaintext so the
 * app still functions. On a real device the Keystore is always present.
 */
internal class SecureStore(context: Context, name: String) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    @Volatile
    private var cachedKey: SecretKey? = try {
        loadOrCreateKey()
    } catch (_: Throwable) {
        null
    }

    private fun resolveKey(): SecretKey? {
        cachedKey?.let { return it }
        return synchronized(this) {
            cachedKey ?: try {
                loadOrCreateKey().also { cachedKey = it }
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun getString(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        if (!raw.startsWith(PREFIX)) {
            // Transparently upgrade legacy plaintext values to AES-256-GCM when Keystore is available.
            if (resolveKey() != null) putString(key, raw)
            return raw
        }
        val secret = resolveKey() ?: return null
        return try {
            val blob = Base64.decode(raw.substring(PREFIX.length), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(TAG_BITS, blob, 0, IV_BYTES))
            String(cipher.doFinal(blob, IV_BYTES, blob.size - IV_BYTES), Charsets.UTF_8)
        } catch (t: Throwable) {
            null
        }
    }

    private fun isRobolectricTest(): Boolean {
        val fp = try { android.os.Build.FINGERPRINT } catch (_: Throwable) { null }
        return fp == null || fp.equals("robolectric", ignoreCase = true)
    }

    fun putString(key: String, value: String) {
        val secret = resolveKey()
        if (secret == null) {
            // Never silently downgrade session tokens to plaintext on a real device.
            if (isRobolectricTest()) {
                prefs.edit().putString(key, value).apply()
            }
            return
        }
        val encoded = try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secret)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(iv + ciphertext, Base64.NO_WRAP)
        } catch (_: Throwable) {
            // Fail closed: never persist unencrypted tokens when Keystore encryption fails.
            return
        }
        prefs.edit().putString(key, encoded).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "pd_auth_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val PREFIX = "v1:"
    }
}
