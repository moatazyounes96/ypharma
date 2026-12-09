package com.younes.ypharma

import com.younes.ypharma.reminders.backup.EncryptedBackupManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The reminders backup file, as bytes.
 *
 * These are the properties that decide whether a user can get his reminders back on a new phone:
 * his own passphrase opens his own file, a wrong one does not, a file made by the old build still
 * opens (so nobody is left with a backup he cannot use), and a file made now can never be opened by
 * the passphrase that used to sit in the source.
 */
class BackupFormatTest {

    private val payload = "reminders database bytes".toByteArray()

    @Test
    fun `round trip with the user's own passphrase`() {
        val out = ByteArrayOutputStream()
        EncryptedBackupManager.encrypt(out, payload, "correct horse battery".toCharArray())
        val back = EncryptedBackupManager.decrypt(ByteArrayInputStream(out.toByteArray()), "correct horse battery".toCharArray())
        assertArrayEquals(payload, back)
    }

    @Test
    fun `wrong passphrase does not open the file`() {
        val out = ByteArrayOutputStream()
        EncryptedBackupManager.encrypt(out, payload, "correct horse battery".toCharArray())
        assertNull(EncryptedBackupManager.decrypt(ByteArrayInputStream(out.toByteArray()), "wrong".toCharArray()))
    }

    @Test
    fun `the header travels with the file`() {
        val out = ByteArrayOutputStream()
        EncryptedBackupManager.encrypt(out, payload, "pw".toCharArray())
        val bytes = out.toByteArray()
        assertTrue("magic", String(bytes, 0, 4, Charsets.US_ASCII) == "YPBK")
        assertTrue("version", bytes[4].toInt() == 1)
    }

    @Test
    fun `a file made by the old build still opens`() {
        val legacy = legacyFile(payload, "ypharmaSecure2026")
        // The user's own passphrase does not open it; the legacy path is what saves him.
        val back = EncryptedBackupManager.decrypt(ByteArrayInputStream(legacy), "anything he types".toCharArray())
        assertArrayEquals(payload, back)
    }

    @Test
    fun `the old constant cannot open a file made now`() {
        val out = ByteArrayOutputStream()
        EncryptedBackupManager.encrypt(out, payload, "his own passphrase".toCharArray())
        assertNull(EncryptedBackupManager.decrypt(ByteArrayInputStream(out.toByteArray()), "ypharmaSecure2026".toCharArray()))
    }

    @Test
    fun `a truncated file is refused instead of throwing`() {
        assertNull(EncryptedBackupManager.decrypt(ByteArrayInputStream(ByteArray(10)), "pw".toCharArray()))
    }

    /** The old writer: salt | iv | ciphertext, 10000 iterations, no header. */
    private fun legacyFile(data: ByteArray, passphrase: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 10000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val body = cipher.doFinal(data)
        return salt + iv + body
    }
}
