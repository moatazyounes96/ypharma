package com.younes.pharmadex

import com.younes.pharmadex.data.DeviceDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A pack signed with a key newer than this build pins is a rotation, not a bad file (main's
 * decision, 25 Dec 2026). Before this, such a pack reached the user as "this file could not be
 * verified as ours" and the only offered action was Retry, which could never work.
 *
 * These assert the decision rule only; DeviceDb.download turns a true into UpdateRequired.
 */
class PackKeyRotationTest {

    @Test
    fun `generations order by year then letter`() {
        val b = DeviceDb.keyGeneration("pharmadex-db-2026b")!!
        val c = DeviceDb.keyGeneration("pharmadex-db-2026c")!!
        val d = DeviceDb.keyGeneration("pharmadex-db-2026d")!!
        val olderYear = DeviceDb.keyGeneration("pharmadex-db-2025z")!!
        assertTrue("2026c must sort after 2026b", c > b)
        assertTrue("2026d must sort after 2026c", d > c)
        assertTrue("a later letter of an older year must not outrank a newer year", b > olderYear)
        // Every key the build pins right now parses, or the rule silently stops working.
        DeviceDb.pinnedManifestKeys().forEach { pinned ->
            assertTrue(
                "pinned key ${pinned.keyId} has no generation",
                DeviceDb.keyGeneration(pinned.keyId) != null
            )
        }
    }

    @Test
    fun `a key newer than every pinned key is a rotation`() {
        assertTrue(DeviceDb.isNewerKeyId("pharmadex-db-2026d"))
        assertTrue(DeviceDb.isNewerKeyId("pharmadex-db-2027a"))
    }

    @Test
    fun `a pinned or older or unreadable key is not a rotation`() {
        DeviceDb.pinnedManifestKeys().forEach { pinned ->
            assertFalse("${pinned.keyId} is pinned, so it is not a rotation", DeviceDb.isNewerKeyId(pinned.keyId))
        }
        assertFalse(DeviceDb.isNewerKeyId("pharmadex-db-2025z"))
        // Someone else's file: no generation to compare, so it stays a plain "not ours".
        assertFalse(DeviceDb.isNewerKeyId("somebody-else"))
        assertEquals(null, DeviceDb.keyGeneration("somebody-else"))
    }
}
