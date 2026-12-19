package com.younes.pharmadex.reminders.backup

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
 *     "PDBK" | version (1 byte) | iterations (4 bytes) | salt (16) | iv (12) | ciphertext
 *
 * The version and the iteration count travel with the file, so the key derivation can be raised
 * later without breaking files already made. Key derivation is PBKDF2-HMAC-SHA256 over the typed
 * passphrase and the file's own salt; the cipher is AES-256-GCM, so a wrong passphrase fails the
 * tag check instead of yielding garbage.
 *
 * Files made before this format carry no header: they are salt (16) | iv (12) | ciphertext. [decrypt]
 * still opens one with the passphrase the user types, because the header is what says which format a
 * file is and a headerless file is otherwise indistinguishable from a truncated one. Nothing writes
 * that format again.
 */
object EncryptedBackupManager {

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_ITERATIONS = 600_000
    private const val MIN_ITERATIONS = 10_000
    private const val MAX_BACKUP_BYTES = 50 * 1024 * 1024
    private const val KEY_LENGTH = 256
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12
    private const val SALT_LENGTH = 16
    private const val VERSION: Byte = 1
    private val MAGIC = byteArrayOf('P'.code.toByte(), 'D'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    private const val HEADER_LENGTH = 4 + 1 + 4

    /** A file name that cannot collide with an earlier backup. */
    fun fileNameFor(now: Long = System.currentTimeMillis()): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US)
        return "pharmadex-reminders-${fmt.format(java.util.Date(now))}.pdbackup"
    }

    /** The reminders database, the only thing this file carries. Null when there is nothing to back up. */
    fun databaseFile(context: Context): File? =
        context.getDatabasePath("reminders.db").takeIf { it.exists() }

    /** Writes [data] to [out] in the current format. The stream is left open for the caller to close. */
    fun encrypt(out: OutputStream, data: ByteArray, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS) {
        val salt = ByteArray(SALT_LENGTH).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }
        val header = MAGIC + byteArrayOf(VERSION) + intToBytes(iterations)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(GCM_TAG_LENGTH, iv))
        cipher.updateAAD(header)
        val body = cipher.doFinal(data)
        out.write(header)
        out.write(salt)
        out.write(iv)
        out.write(body)
        out.flush()
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) return null
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /**
     * Reads a file written by [encrypt]. Returns null when the passphrase does not open it, when the
     * file is truncated, oversized, or when it is not one of ours.
     *
     * A file with no header predates this format. It is read with the passphrase the user types, and
     * only when [acceptLegacy] is true; there is no compiled-in passphrase to fall back on.
     */
    fun decrypt(input: InputStream, passphrase: CharArray, acceptLegacy: Boolean = true): ByteArray? {
        val all = readBounded(input, MAX_BACKUP_BYTES) ?: return null
        if (all.size < SALT_LENGTH + GCM_IV_LENGTH) return null
        return if (all.size > HEADER_LENGTH && all.copyOfRange(0, 4).contentEquals(MAGIC)) {
            val minLen = HEADER_LENGTH + SALT_LENGTH + GCM_IV_LENGTH + (GCM_TAG_LENGTH / 8)
            if (all.size < minLen) return null
            val version = all[4].toInt()
            if (version != VERSION.toInt()) return null
            val rawIter = bytesToInt(all, 5)
            if (rawIter !in MIN_ITERATIONS..1_000_000) return null
            val iterations = rawIter
            val header = all.copyOfRange(0, HEADER_LENGTH)
            var p = HEADER_LENGTH
            val salt = all.copyOfRange(p, p + SALT_LENGTH); p += SALT_LENGTH
            val iv = all.copyOfRange(p, p + GCM_IV_LENGTH); p += GCM_IV_LENGTH
            val body = all.copyOfRange(p, all.size)
            open(body, salt, iv, passphrase, iterations, aad = header)
                ?: open(body, salt, iv, passphrase, iterations, aad = null)
        } else if (acceptLegacy) {
            val salt = all.copyOfRange(0, SALT_LENGTH)
            val iv = all.copyOfRange(SALT_LENGTH, SALT_LENGTH + GCM_IV_LENGTH)
            val body = all.copyOfRange(SALT_LENGTH + GCM_IV_LENGTH, all.size)
            open(body, salt, iv, passphrase, MIN_ITERATIONS, aad = null)
        } else {
            null
        }
    }

    private fun open(
        body: ByteArray,
        salt: ByteArray,
        iv: ByteArray,
        passphrase: CharArray,
        iterations: Int,
        aad: ByteArray?,
    ): ByteArray? =
        try {
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key(passphrase, salt, iterations), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            if (aad != null) cipher.updateAAD(aad)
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

    /** Writes the reminders database to [targetFile] with the user's passphrase after WAL checkpoint. */
    fun createEncryptedBackup(context: Context, passphrase: CharArray, targetFile: File): Boolean {
        var plainTmp: File? = null
        return try {
            com.younes.pharmadex.reminders.data.RemindersRepository.checkpoint(context)
            val db = databaseFile(context) ?: return false
            val payloadBytes = if (
                com.younes.pharmadex.reminders.data.RemindersDatabase.isSqlCipherAvailable() &&
                !com.younes.pharmadex.reminders.data.RemindersDatabase.isPlainSqliteFile(db)
            ) {
                // Export a portable plaintext SQLite snapshot into cache, encrypt it with the user's passphrase,
                // and immediately remove the temp file so backups can restore on a new phone.
                val tmp = File(context.cacheDir, "reminders-export-${System.currentTimeMillis()}.tmp")
                plainTmp = tmp
                val pass = com.younes.pharmadex.reminders.data.RemindersDatabase.getOrCreatePassphrase(context)
                // Five arguments, like every other SQLCipher open in this app: the fifth is the
                // database hook, and without it the compiler falls back to the (path, factory, flags)
                // overload and refuses the passphrase as a CursorFactory (run 462).
                val cipherDb = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                    db.absolutePath, pass, null,
                    net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
                    null,
                )
                try {
                    val safeTmp = tmp.absolutePath.replace("'", "''")
                    cipherDb.execSQL("ATTACH DATABASE '$safeTmp' AS plaintext KEY ''")
                    cipherDb.rawQuery("SELECT sqlcipher_export('plaintext')", null).use { it.moveToFirst() }
                    cipherDb.execSQL("DETACH DATABASE plaintext")
                } finally {
                    cipherDb.close()
                }
                tmp.readBytes()
            } else {
                db.readBytes()
            }
            FileOutputStream(targetFile).use { encrypt(it, payloadBytes, passphrase) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            plainTmp?.delete()
        }
    }

    /**
     * Replaces the reminders database with the contents of [backupFile] atomically after verifying
     * the SQLite header. Closes the open Room instance first to prevent live-file corruption.
     */
    fun restoreEncryptedBackup(context: Context, passphrase: CharArray, backupFile: File): Boolean {
        // A block body, not `= try {`: this function refuses a bad file with `return false`, and Kotlin
        // forbids a return inside an expression body (run 463).
        return try {
            val bytes = FileInputStream(backupFile).use { decrypt(it, passphrase) } ?: return false
            if (bytes.size < 100 || !bytes.copyOfRange(0, 16).contentEquals(SQLITE_MAGIC)) return false
            com.younes.pharmadex.reminders.data.RemindersDatabase.closeInstance()
            val dbFile = context.getDatabasePath("reminders.db")
            val tmp = File(dbFile.parentFile, "reminders.db.restore.tmp")
            FileOutputStream(tmp).use {
                it.write(bytes)
                it.fd.sync()
            }
            File(dbFile.path + "-wal").delete()
            File(dbFile.path + "-shm").delete()
            File(dbFile.path + "-journal").delete()
            if (!tmp.renameTo(dbFile)) {
                tmp.delete()
                false
            } else {
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
