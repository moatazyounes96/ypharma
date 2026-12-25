package com.younes.pharmadex

import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.ui.screens2.plainReasonText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Encryption at rest, as the phone decides it: whether the encrypted copy fits beside the plaintext
 * one, and what the person is told when it does not.
 *
 * His reports carried the same `at_rest_encryption_failed` line on every build from 1.0.0 to 1.0.9,
 * with no reason in it, so nothing said whether the phone was short of space, short of a key, or
 * hitting a broken export. These tests pin the two decisions that make the next report answerable.
 */
class EncryptionAtRestTest {

    private val mb = 1024L * 1024L

    @Test
    fun aPhoneWithRoomForTheCopyIsNotRefused() {
        // 464 MB database, 1.2 GB free: the copy fits with room to spare.
        assertNull(DeviceDb.cipherSpaceShortfall(freeBytes = 1200L * mb, plainBytes = 464L * mb))
    }

    @Test
    fun aPhoneShortOfTheCopyIsRefusedWithTheShortfall() {
        // 464 MB database, 300 MB free: short by about 172 MB (the copy plus 8 MB headroom).
        val short = DeviceDb.cipherSpaceShortfall(freeBytes = 300L * mb, plainBytes = 464L * mb)
        assertNotNull(short)
        assertEquals(172L * mb, short!!)
    }

    @Test
    fun exactlyEnoughIsEnough() {
        // The plaintext copy plus headroom, and not one byte less.
        val need = 464L * mb + 8L * mb
        assertNull(DeviceDb.cipherSpaceShortfall(freeBytes = need, plainBytes = 464L * mb))
        assertEquals(1L, DeviceDb.cipherSpaceShortfall(freeBytes = need - 1L, plainBytes = 464L * mb))
    }

    @Test
    fun theSpaceNoteCarriesBothNumbers() {
        // The card prints decimal megabytes (DbSectionCard.plainReasonText), so the bytes handed
        // in are decimal ones: 300 MB free, 472 MB needed, printed as those numbers.
        val note = "no_space_for_cipher:" + 300_000_000L + ":" + 472_000_000L
        val en = plainReasonText(note, arabic = false)
        assertNotNull(en)
        assertTrue("said how much it needs: $en", en!!.contains("472"))
        assertTrue("said how much is there: $en", en.contains("300"))
        val ar = plainReasonText(note, arabic = true)
        assertNotNull(ar)
        assertTrue("arabic line carries the numbers too: $ar", ar!!.contains("472") && ar.contains("300"))
    }

    @Test
    fun aMissingKeyIsNotReportedAsSpace() {
        val en = plainReasonText("no_passphrase", arabic = false)
        assertNotNull(en)
        assertTrue("names the key, not the disk: $en", en!!.lowercase().contains("key"))
    }

    @Test
    fun aFailedExportSaysItWillBeRetried() {
        val en = plainReasonText("cipher_export_failed:SQLiteFullException: disk full", arabic = false)
        assertNotNull(en)
        assertTrue("promises the retry: $en", en!!.lowercase().contains("again"))
    }

    // The lesson of 1.0.11: there is no in-place route. SQLCipher refuses PRAGMA rekey on a plaintext
    // database ("no codec attached to db"), so a phone without room keeps its plaintext copy as it is.
    @Test
    fun aPhoneWithRoomTakesTheCopy() {
        assertEquals("copy", DeviceDb.secureRouteFor(freeBytes = 1200L * mb, plainBytes = 464L * mb))
    }

    @Test
    fun aPhoneWithoutRoomKeepsThePlaintext() {
        assertEquals("plaintext", DeviceDb.secureRouteFor(freeBytes = 300L * mb, plainBytes = 464L * mb))
        assertEquals("plaintext", DeviceDb.secureRouteFor(freeBytes = 0L, plainBytes = 464L * mb))
    }

    @Test
    fun noNoteMeansNoLine() {
        assertNull(plainReasonText(null, arabic = false))
        assertNull(plainReasonText("   ", arabic = true))
    }
}
