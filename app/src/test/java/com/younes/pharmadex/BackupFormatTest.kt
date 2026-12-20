package com.younes.pharmadex

import com.younes.pharmadex.reminders.backup.EncryptedBackupManager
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
 * his own passphrase opens his own file, a wrong one does not, and a headerless file - the format
 * that shipped before the header existed - still opens with the passphrase that made it.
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
        assertTrue("magic", String(bytes, 0, 4, Charsets.US_ASCII) == "PDBK")
        assertTrue("version", bytes[4].toInt() == 1)
    }

    @Test
    fun `a headerless file opens with the passphrase that made it`() {
        val legacy = legacyFile(payload, "the passphrase he chose")
        // There is no compiled-in passphrase any more: the file opens with his own, or not at all.
        val back = EncryptedBackupManager.decrypt(ByteArrayInputStream(legacy), "the passphrase he chose".toCharArray())
        assertArrayEquals(payload, back)
        assertNull(EncryptedBackupManager.decrypt(ByteArrayInputStream(legacy), "something else".toCharArray()))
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
