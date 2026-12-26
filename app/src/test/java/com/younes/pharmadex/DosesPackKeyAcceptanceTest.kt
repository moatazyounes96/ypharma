package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueManifest
import com.younes.pharmadex.data.DeviceDb
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A doses pack signed with the current key must be accepted by this build before it is published.
 *
 * The 2026a private key is gone (22 Dec 2026), so the doses pack has to be signed with the key the
 * app already pins. This test holds the real manifest that `ci/build_pack.py doses` produced for
 * 2026122601 and runs it through the app's own verifier, with the key the app reads from its build:
 * the same call the downloader makes before it fetches a byte (DeviceDb.kt:1174 passes
 * pinnedManifestKey(), DeviceDb.kt:632-641 falls back over pinnedManifestKeys()).
 */
class DosesPackKeyAcceptanceTest {

    private fun manifest(): String =
        javaClass.classLoader!!.getResourceAsStream("doses-manifest-2026122601.json")!!
            .bufferedReader().use { it.readText() }

    @Test
    fun `the current key accepts the doses pack built for 2026122601`() {
        val pinned = CatalogueManifest.pinnedKey(
            DeviceDb.MANIFEST_KEY_ID, DeviceDb.MANIFEST_PUBLIC_KEY_B64,
        )
        val verdict = CatalogueManifest.verify(manifest(), pinned, installedVersion = 2026122503L)
        assertEquals(CatalogueManifest.Verdict.Trusted, verdict)
    }

    @Test
    fun `the manifest names the key this build pins`() {
        val named = org.json.JSONObject(manifest()).optString("key_id")
        assertEquals(DeviceDb.MANIFEST_KEY_ID, named)
    }

    @Test
    fun `the retired key is not the one that signed it`() {
        val old = CatalogueManifest.pinnedKey(
            DeviceDb.PREVIOUS_MANIFEST_KEY_ID, DeviceDb.PREVIOUS_MANIFEST_PUBLIC_KEY_B64,
        )
        assertEquals(CatalogueManifest.Verdict.UnknownKey, CatalogueManifest.verify(manifest(), old))
    }
}
