package com.younes.ypharma.reminders.backup

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object EncryptedBackupManager {

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10000
    private const val KEY_LENGTH = 256
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12
    private const val SALT_LENGTH = 16

    fun createEncryptedBackup(context: Context, passphrase: CharArray, targetFile: File): Boolean {
        return try {
            val dbFile = context.getDatabasePath("reminders.db")
            if (!dbFile.exists()) return false

            val salt = ByteArray(SALT_LENGTH).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }

            val keySpec = PBEKeySpec(passphrase, salt, ITERATIONS, KEY_LENGTH)
            val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
            val secretKeyBytes = factory.generateSecret(keySpec).encoded
            val secretKey = SecretKeySpec(secretKeyBytes, "AES")

            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))

            val fileBytes = FileInputStream(dbFile).use { it.readBytes() }
            val encryptedBytes = cipher.doFinal(fileBytes)

            FileOutputStream(targetFile).use { fos ->
                fos.write(salt)
                fos.write(iv)
                fos.write(encryptedBytes)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun restoreEncryptedBackup(context: Context, passphrase: CharArray, backupFile: File): Boolean {
        return try {
            val fis = FileInputStream(backupFile)
            val salt = ByteArray(SALT_LENGTH).also { fis.read(it) }
            val iv = ByteArray(GCM_IV_LENGTH).also { fis.read(it) }
            val encryptedBytes = fis.readBytes()
            fis.close()

            val keySpec = PBEKeySpec(passphrase, salt, ITERATIONS, KEY_LENGTH)
            val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
            val secretKeyBytes = factory.generateSecret(keySpec).encoded
            val secretKey = SecretKeySpec(secretKeyBytes, "AES")

            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))

            val decryptedBytes = cipher.doFinal(encryptedBytes)

            val dbFile = context.getDatabasePath("reminders.db")
            FileOutputStream(dbFile).use { it.write(decryptedBytes) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
