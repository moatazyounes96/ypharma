package com.younes.ypharma.reminders.backup

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * The reminders backup: one file, encrypted with a passphrase the user types.
 *
 * The passphrase is never compiled in. It is typed at export and typed again at restore, so the file
 * can leave the device, live in Drive, and open on a new phone after an uninstall.
 *
 * File format, all little-endian where it matters:
 *
 *     "YPBK" | version (1 byte) | iterations (4 bytes) | salt (16) | iv (12) | ciphertext
 *
 * The version and the iteration count travel with the file, so the key derivation can be raised
 * later without breaking files already made. Key derivation is PBKDF2-HMAC-SHA256 over the typed
 * passphrase and the file's own salt; the cipher is AES-256-GCM, so a wrong passphrase fails the
 * tag check instead of yielding garbage.
 *
 * Files made before this format carry no header: they are salt (16) | iv (12) | ciphertext, and they
 * were encrypted with a passphrase that was written into the source. [decrypt] still opens one, with
 * that legacy passphrase, and only when the user's own passphrase did not open it. Nothing writes
 * that format again: it exists so a user who already pressed the old button is not left holding a
 * backup he cannot open.
 */
object EncryptedBackupManager {

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val MIN_ITERATIONS = 10_000
    private const val KEY_LENGTH = 256
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12
    private const val SALT_LENGTH = 16
    private const val VERSION: Byte = 1
    private val MAGIC = byteArrayOf('Y'.code.toByte(), 'P'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val HEADER_LENGTH = 4 + 1 + 4

    /** The passphrase the old build wrote into the source. Decryption only, never used to write. */
    private const val LEGACY_PASSPHRASE = "ypharmaSecure2026"

    /** A file name that cannot collide with an earlier backup. */
    fun fileNameFor(now: Long = System.currentTimeMillis()): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US)
        return "ypharma-reminders-${fmt.format(java.util.Date(now))}.ypbackup"
    }

    /** The reminders database, the only thing this file carries. Null when there is nothing to back up. */
    fun databaseFile(context: Context): File? =
        context.getDatabasePath("reminders.db").takeIf { it.exists() }

    /** Writes [data] to [out] in the current format. The stream is left open for the caller to close. */
    fun encrypt(out: OutputStream, data: ByteArray, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS) {
        val salt = ByteArray(SALT_LENGTH).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val body = cipher.doFinal(data)
        out.write(MAGIC)
        out.write(VERSION.toInt())
        out.write(intToBytes(iterations))
        out.write(salt)
        out.write(iv)
        out.write(body)
        out.flush()
    }

    /**
     * Reads a file written by [encrypt]. Returns null when the passphrase does not open it, when the
     * file is truncated, or when it is not one of ours.
     *
     * A file with no header was made by the old build with the passphrase that used to be in the
     * source. It is tried last, only when the user's own passphrase failed, and only when
     * [acceptLegacy] is true, so a modern file can never be opened by the old constant.
     */
    fun decrypt(input: InputStream, passphrase: CharArray, acceptLegacy: Boolean = true): ByteArray? {
        val all = input.readBytes()
        if (all.size < SALT_LENGTH + GCM_IV_LENGTH) return null
        return if (all.size > HEADER_LENGTH && all.copyOfRange(0, 4).contentEquals(MAGIC)) {
            val minLen = HEADER_LENGTH + SALT_LENGTH + GCM_IV_LENGTH + (GCM_TAG_LENGTH / 8)
            if (all.size < minLen) return null
            val version = all[4].toInt()
            if (version != VERSION.toInt()) return null
            val rawIter = bytesToInt(all, 5)
            if (rawIter !in MIN_ITERATIONS..1_000_000) return null
            val iterations = rawIter
            var p = HEADER_LENGTH
            val salt = all.copyOfRange(p, p + SALT_LENGTH); p += SALT_LENGTH
            val iv = all.copyOfRange(p, p + GCM_IV_LENGTH); p += GCM_IV_LENGTH
            open(all.copyOfRange(p, all.size), salt, iv, passphrase, iterations)
        } else if (acceptLegacy) {
            val salt = all.copyOfRange(0, SALT_LENGTH)
            val iv = all.copyOfRange(SALT_LENGTH, SALT_LENGTH + GCM_IV_LENGTH)
            val body = all.copyOfRange(SALT_LENGTH + GCM_IV_LENGTH, all.size)
            open(body, salt, iv, passphrase, MIN_ITERATIONS)
                ?: open(body, salt, iv, LEGACY_PASSPHRASE.toCharArray(), MIN_ITERATIONS)
        } else {
            null
        }
    }

    private fun open(body: ByteArray, salt: ByteArray, iv: ByteArray, passphrase: CharArray, iterations: Int): ByteArray? =
        try {
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            cipher.doFinal(body)
        } catch (_: Exception) {
            null
        }

    private fun key(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_LENGTH)
        val bytes = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM).generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    private fun intToBytes(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())

    private fun bytesToInt(b: ByteArray, at: Int) =
        ((b[at].toInt() and 0xFF) shl 24) or ((b[at + 1].toInt() and 0xFF) shl 16) or
            ((b[at + 2].toInt() and 0xFF) shl 8) or (b[at + 3].toInt() and 0xFF)

    /** Writes the reminders database to [target] with the user's passphrase. */
    fun createEncryptedBackup(context: Context, passphrase: CharArray, targetFile: File): Boolean = try {
        val db = databaseFile(context) ?: return false
        FileOutputStream(targetFile).use { encrypt(it, db.readBytes(), passphrase) }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }

    /**
     * Replaces the reminders database with the contents of [backupFile]. The caller must close the
     * database first: writing over a live Room database corrupts it.
     */
    fun restoreEncryptedBackup(context: Context, passphrase: CharArray, backupFile: File): Boolean = try {
        val bytes = FileInputStream(backupFile).use { decrypt(it, passphrase) } ?: return false
        val dbFile = context.getDatabasePath("reminders.db")
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
        File(dbFile.path + "-journal").delete()
        FileOutputStream(dbFile).use { it.write(bytes) }
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
