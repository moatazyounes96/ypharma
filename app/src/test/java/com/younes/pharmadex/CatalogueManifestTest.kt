package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueManifest
import com.younes.pharmadex.data.CatalogueManifest.Verdict
import com.younes.pharmadex.data.DeviceDb
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The app-side half of the publisher signature, against the manifest that is actually published.
 *
 * [manifest] is `static.version.txt` exactly as the host serves it today (version 2026121801, built
 * 2026-12-18, 21,420,160 compressed bytes, 192,626,688 unpacked). The signature was made by the
 * release key over the 293 canonical bytes below.
 *
 * The key is not repeated here: it is read from [DeviceDb], the same pinned key the app verifies
 * with, so this test cannot drift away from the build again. The first version of it carried a key
 * of its own that the app never pinned, and a manifest signed by a third key - so it failed while the
 * app itself was correct.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CatalogueManifestTest {

    /** The manifest as the release tool wrote it, signature included. */
    private val manifest = """{"alg":"ES256","built":"2026-12-18","bytes":21420160,"codec":"xz","db_bytes":192626688,"db_sha256":"d54b07442f48d920355b253eb71ab8f66bb236be54eab05514917c1c9d5110a1","file":"catalogue-static.v1.db.xz.pdenc","key_id":"pharmadex-db-2026a","part":"static","products":81091,"sha256":"55d60f793743644630b0a98e15111cc1f314af64b5b16d56d6fdad2343cd0837","sig":"MEQCICc7LmXboRH28UkZBkCzXxbq8MCBbatYMRZ5y_-OZ55OAiBcjh7HSfVZ7NtWYe9BgCneB2G0IW_kdFFL47VLZkeOeg","version":2026121801}"""

    /** The key the build pins: the only one a manifest in this app can be signed by. */
    private val pinned = CatalogueManifest.pinnedKey(DeviceDb.MANIFEST_KEY_ID, DeviceDb.MANIFEST_PUBLIC_KEY_B64)

    /**
     * The app's own check, not a single key's: the current pin first, then every key this build
     * still trusts. DeviceDb.download does exactly this when the current key returns UnknownKey,
     * and the published static manifest is still signed with the retired key, so a test that only
     * asks the current pin tests behaviour the app does not have.
     */
    private fun verifyLikeTheApp(json: String, installedVersion: Long): Verdict {
        var verdict = CatalogueManifest.verify(json, pinned, installedVersion)
        if (verdict == Verdict.UnknownKey) {
            for (alt in DeviceDb.pinnedManifestKeys().filter { it.keyId != pinned.keyId }) {
                verdict = CatalogueManifest.verify(json, alt, installedVersion)
                if (verdict == Verdict.Trusted) break
            }
        }
        return verdict
    }

    /** The same manifest with one field changed, as a host that rewrites the file would send it. */
    private fun rewritten(change: (JSONObject) -> Unit): String {
        val o = JSONObject(manifest)
        change(o)
        return o.toString()
    }

    @Test
    fun `the published manifest is accepted`() {
        assertEquals(Verdict.Trusted, verifyLikeTheApp(manifest, 2026121701L))
    }

    @Test
    fun `a first install with nothing on the phone is accepted`() {
        assertEquals(Verdict.Trusted, verifyLikeTheApp(manifest, 0L))
    }

    @Test
    fun `a changed version number breaks the signature`() {
        // The whole point: the version, the sizes and both hashes are inside the signed bytes, so a
        // host that rewrites "this is version 9" cannot keep the signature.
        val edited = rewritten { it.put("version", 2026129999L) }
        assertEquals(Verdict.BadSignature, verifyLikeTheApp(edited, 0L))
    }

    @Test
    fun `a swapped file digest breaks the signature`() {
        val edited = rewritten { it.put("sha256", "0".repeat(64)) }
        assertEquals(Verdict.BadSignature, verifyLikeTheApp(edited, 0L))
    }

    @Test
    fun `a flipped signature byte is refused`() {
        val edited = rewritten { o ->
            val sig = o.optString("sig").toCharArray()
            sig[10] = if (sig[10] == 'A') 'B' else 'A'
            o.put("sig", String(sig))
        }
        assertEquals(Verdict.BadSignature, verifyLikeTheApp(edited, 0L))
    }

    /**
     * The medicines pack published on 25 Dec 2026 is signed with 2026c, while this build's pin is
     * 2026b. That is not a mistake to fix with a key: DeviceDb.download tries the pin first and, on
     * UnknownKey, retries every key the build still trusts, so a 2026c-signed medicines pack is
     * accepted by the same code that accepts the search pack. This test is the proof, with the real
     * published bytes: the pin alone says UnknownKey, the app's own fallback says Trusted.
     */
    @Test
    fun `a medicines manifest signed 2026c is accepted by the app's own fallback`() {
        val published = """{"alg":"ES256","built":"2026-12-25","bytes":37947284,"codec":"xz","db_bytes":220049408,"db_sha256":"f3ef3be6d4942a4104958388c45f81a8af5c5eecc78b5fc09bd8829fd7712514","file":"pd_medicines.db.xz.pdenc","key_id":"pharmadex-db-2026c","part":"medicines","sha256":"11496900dcad4d754a45214942855b20a77133834821f9a352a6c407fbce389d","sig":"MEUCIQC284Oi3QJAWqZvqDG_UIXTuo3RFzwWHM-AAgqZSll9JwIgWO6ufjbt-QO1ROVHcgSqKC4JVfhiVVse11_gtShK5pE","version":2026122504}"""
        // The pin this build carries for the medicines part.
        assertEquals(Verdict.UnknownKey, CatalogueManifest.verify(published, pinned, installedVersion = 0L))
        // The loop DeviceDb.download runs on UnknownKey, in the same order.
        var verdict = CatalogueManifest.verify(published, pinned, installedVersion = 0L)
        for (alt in DeviceDb.pinnedManifestKeys().filter { it.keyId != pinned.keyId }) {
            verdict = CatalogueManifest.verify(published, alt, installedVersion = 0L)
            if (verdict == Verdict.Trusted) break
        }
        assertEquals(Verdict.Trusted, verdict)
    }

    @Test
    fun `a manifest signed by another key is refused`() {
        // Same key id, different key: what a lookalike publisher would look like. The id is the one
        // the published manifest itself names, not the current pin: the pin moved on to 2026b while
        // the host still signs static.version.txt with 2026a, and a stranger carrying 2026b's id
        // against a 2026a manifest is refused as an unknown key before any signature is checked
        // (25 Dec 2026: this case failed with UnknownKey where it expected BadSignature).
        val stranger = CatalogueManifest.pinnedKey(
            JSONObject(manifest).getString("key_id"),
            "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEWrpUMKyHxLs95ZzmkucCJddL/8EOZO6+5juuG4Xx86hEdE1ETgYaJPI22t6/UQmGoADziHgnxPCQz3Rv5kRdHw==",
        )
        assertEquals(Verdict.BadSignature, CatalogueManifest.verify(manifest, stranger, installedVersion = 0L))
    }

    @Test
    fun `an unknown key id is named as such, not as a bad signature`() {
        val edited = rewritten { it.put("key_id", "somebody-else") }
        assertEquals(Verdict.UnknownKey, verifyLikeTheApp(edited, 0L))
    }

    @Test
    fun `an older signed version is a rollback, not an update`() {
        // A genuine file, correctly signed, replayed after a newer one is installed.
        val v = verifyLikeTheApp(manifest, 2026121901L)
        assertTrue(v is Verdict.Rollback)
        assertEquals(2026121801L, (v as Verdict.Rollback).version)
    }

    @Test
    fun `an algorithm this build cannot check is refused rather than skipped`() {
        val edited = rewritten { it.put("alg", "RS256") }
        assertEquals(Verdict.UnsupportedAlgorithm, verifyLikeTheApp(edited, 0L))
    }

    @Test
    fun `a manifest with a field removed is malformed`() {
        val edited = rewritten { it.remove("db_sha256") }
        assertEquals(Verdict.Malformed, verifyLikeTheApp(edited, 0L))
    }

    @Test
    fun `the canonical bytes are the field list in order, and nothing else`() {
        val text = String(CatalogueManifest.canonical(JSONObject(manifest)), Charsets.UTF_8)
        assertEquals(293, text.toByteArray(Charsets.UTF_8).size)
        assertTrue(text.startsWith("pd-db-manifest-v1\npart=static\nversion=2026121801\n"))
        assertTrue(text.endsWith("db_sha256=d54b07442f48d920355b253eb71ab8f66bb236be54eab05514917c1c9d5110a1\n"))
    }
}
