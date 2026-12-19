package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.reminders.backup.EncryptedBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Regression tests for critical & high-severity fixes from the v1.0.1 code audit.
 */
class AuditRegressionFixesTest {

    @Test
    fun `DoseEngine convertUnit normalizes mg, g, and mcg safely`() {
        assertEquals(1000.0, DoseEngine.convertUnit(1.0, "g", "mg")!!, 0.001)
        assertEquals(0.5, DoseEngine.convertUnit(500.0, "mg", "g")!!, 0.0001)
        assertEquals(0.25, DoseEngine.convertUnit(250.0, "mcg", "mg")!!, 0.0001)
        assertEquals(500.0, DoseEngine.convertUnit(500.0, "MG", "mg")!!, 0.001)
        assertNull(DoseEngine.convertUnit(5.0, "IU", "mg"))
    }

    @Test
    fun `AppUpdater isAllowedApkUrl rejects userInfo and non-allowlisted hosts`() {
        assertTrue(AppUpdater.isAllowedApkUrl("https://pharmadex.kineticegypt.com/releases/app.apk"))
        assertTrue(AppUpdater.isAllowedApkUrl("https://cdn.pharmadex.workers.dev/releases/app.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("http://pharmadex.kineticegypt.com/releases/app.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("https://user@pharmadex.kineticegypt.com/app.apk"))
    }

    @Test
    fun `EncryptedBackupManager authenticates header via AAD and rejects tampered iterations`() {
        val payload = "SQLite format 3\u0000dummy-payload".toByteArray(Charsets.US_ASCII)
        val out = ByteArrayOutputStream()
        EncryptedBackupManager.encrypt(out, payload, "strong-passphrase".toCharArray(), iterations = 10_000)
        val bytes = out.toByteArray()

        val decrypted = EncryptedBackupManager.decrypt(ByteArrayInputStream(bytes), "strong-passphrase".toCharArray())
        assertNotNull(decrypted)

        val tampered = bytes.copyOf()
        tampered[8] = (tampered[8].toInt() xor 0x01).toByte()
        assertNull(EncryptedBackupManager.decrypt(ByteArrayInputStream(tampered), "strong-passphrase".toCharArray()))
    }
}
