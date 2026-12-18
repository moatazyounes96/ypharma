package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueManifest
import com.younes.pharmadex.data.CatalogueManifest.Verdict
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The app-side half of the publisher signature, against a manifest that was really signed.
 *
 * The constants below were produced by `catalogue-signing/sign-manifest.py` from the published static
 * file (2026121401, 21,359,584 compressed bytes, 191,680,512 unpacked). They are not invented: the
 * sha256 values are that file's, and the signature verifies over the 287 canonical bytes the tool
 * signed. So this test is the app refusing or accepting exactly what the release tool emitted.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CatalogueManifestTest {

    /** The manifest as the release tool wrote it, signature included. */
    private val manifest = """{"part":"static","version":2026121401,"built":"2026-12-14","file":"catalogue-static.v1.db.xz","codec":"xz","bytes":21359584,"db_bytes":191680512,"sha256":"d39468324cb1304bd4b4446a6d4db3a68ab894ad1c0cb1559d4611dd9ac91f25","db_sha256":"e52ab56c2c41ccb3b03c06419ef49123414f99780edcf9d7b943413b6a685cbe","key_id":"pharmadex-db-2026a","alg":"ES256","sig":"MEQCIDMEAfVvagDVjiYkU575GywKPkTzrTiaYrEEmkg9U3TzAiBjBYL3IiI4uLS6qG9NT3wsL8oAurC4mJma1HRYfJOpqg"}"""

    private val pinned = CatalogueManifest.pinnedKey(
        "pharmadex-db-2026a",
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEK+25WiFw00o6Y7d+9a+iw/YebbYWZ4ks8ytps4f3gvS2M2cnkRSSOlmQQkrBp6xBQDgSMH1DEnX0ec7h61TvxA==",
    )

    @Test
    fun `the published manifest is accepted`() {
        assertEquals(Verdict.Trusted, CatalogueManifest.verify(manifest, pinned, installedVersion = 2026121301L))
    }

    @Test
    fun `a first install with nothing on the phone is accepted`() {
        assertEquals(Verdict.Trusted, CatalogueManifest.verify(manifest, pinned, installedVersion = 0L))
    }

    @Test
    fun `a changed version number breaks the signature`() {
        // The whole point: the version, the sizes and both hashes are inside the signed bytes, so a
        // host that rewrites "this is version 9" cannot keep the signature.
        val edited = manifest.replace("\"version\":2026121401", "\"version\":2026129999")
        assertEquals(Verdict.BadSignature, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `a swapped file digest breaks the signature`() {
        val edited = manifest.replace("d39468324cb1304b", "0000000000000000")
        assertEquals(Verdict.BadSignature, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `a flipped signature byte is refused`() {
        val sig = JSONObject(manifest).optString("sig").toCharArray()
        sig[10] = if (sig[10] == 'A') 'B' else 'A'
        val edited = manifest.replace(JSONObject(manifest).optString("sig"), String(sig))
        assertEquals(Verdict.BadSignature, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `a manifest signed by another key is refused`() {
        // Same key id, different key: what a lookalike publisher would look like.
        val stranger = CatalogueManifest.pinnedKey(
            "pharmadex-db-2026a",
            "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEWrpUMKyHxLs95ZzmkucCJddL/8EOZO6+5juuG4Xx86hEdE1ETgYaJPI22t6/UQmGoADziHgnxPCQz3Rv5kRdHw==",
        )
        assertEquals(Verdict.BadSignature, CatalogueManifest.verify(manifest, stranger, installedVersion = 0L))
    }

    @Test
    fun `an unknown key id is named as such, not as a bad signature`() {
        val edited = manifest.replace("pharmadex-db-2026a", "somebody-else")
        assertEquals(Verdict.UnknownKey, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `an older signed version is a rollback, not an update`() {
        // A genuine file, correctly signed, replayed after a newer one is installed.
        val v = CatalogueManifest.verify(manifest, pinned, installedVersion = 2026121401L)
        assertTrue(v is Verdict.Rollback)
        assertEquals(2026121401L, (v as Verdict.Rollback).version)
    }

    @Test
    fun `an algorithm this build cannot check is refused rather than skipped`() {
        val edited = manifest.replace("\"alg\":\"ES256\"", "\"alg\":\"RS256\"")
        assertEquals(Verdict.UnsupportedAlgorithm, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `a manifest with a field removed is malformed`() {
        val edited = manifest.replace("\"db_sha256\":\"e52ab56c2c41ccb3b03c06419ef49123414f99780edcf9d7b943413b6a685cbe\",", "")
        assertEquals(Verdict.Malformed, CatalogueManifest.verify(edited, pinned, installedVersion = 0L))
    }

    @Test
    fun `the canonical bytes are the field list in order, and nothing else`() {
        val text = String(CatalogueManifest.canonical(JSONObject(manifest)), Charsets.UTF_8)
        assertEquals(287, text.toByteArray(Charsets.UTF_8).size)
        assertTrue(text.startsWith("pd-db-manifest-v1\npart=static\nversion=2026121401\n"))
        assertTrue(text.endsWith("db_sha256=e52ab56c2c41ccb3b03c06419ef49123414f99780edcf9d7b943413b6a685cbe\n"))
    }
}
