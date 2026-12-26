package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueManifest
import com.younes.pharmadex.data.ChunkedFetch
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The block index is the one new document the app trusts, so its checks are tested on their own:
 * it must be signed by a pinned key, and it must describe exactly the part, version and database the
 * signed version file already names. Anything else is "not this build's index" and the download
 * falls back to the whole file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChunkIndexTest {

    private val fields =
        listOf("part", "version", "chunk_size", "chunk_count", "db_bytes", "db_sha256", "encoding", "chunks")
    private val fields2 = fields + listOf("chunk_sizes")

    private fun keyPair() = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()

    private fun pinned(id: String, kp: java.security.KeyPair): CatalogueManifest.Pinned {
        val spki = Base64.getEncoder().encodeToString(kp.public.encoded)
        return CatalogueManifest.pinnedKey(id, spki)
    }

    private fun signedIndex(
        kp: java.security.KeyPair,
        keyId: String,
        part: String = "medicines",
        version: Long = 2026122601L,
        chunkSize: Int = 4 * 1024 * 1024,
        chunks: List<String> = listOf("a".repeat(64), "b".repeat(64)),
        dbBytes: Long = 8_388_608L,
        dbSha256: String = "c".repeat(64),
        scheme: String = ChunkedFetch.SCHEME2,
        sizes: List<Long> = chunks.map { 1_000_000L },
    ): String {
        val doc = JSONObject()
        doc.put("part", part)
        doc.put("version", version)
        doc.put("chunk_size", chunkSize)
        doc.put("chunk_count", chunks.size)
        doc.put("db_bytes", dbBytes)
        doc.put("db_sha256", dbSha256)
        doc.put("encoding", "sealed+gzip")
        doc.put("chunks", chunks.joinToString(","))
        val signedFields = if (scheme == ChunkedFetch.SCHEME2) {
            doc.put("chunk_sizes", sizes.joinToString(","))
            fields2
        } else {
            fields
        }
        val sb = StringBuilder(scheme).append('\n')
        for (f in signedFields) {
            val v = when (f) {
                "version", "chunk_size", "chunk_count", "db_bytes" -> doc.optLong(f, Long.MIN_VALUE).toString()
                else -> doc.optString(f, "")
            }
            sb.append(f).append('=').append(v).append('\n')
        }
        val sig = Signature.getInstance("SHA256withECDSA").run {
            initSign(kp.private)
            update(sb.toString().toByteArray(Charsets.UTF_8))
            sign()
        }
        doc.put("key_id", keyId)
        doc.put("alg", "ES256")
        doc.put("sig", Base64.getUrlEncoder().withoutPadding().encodeToString(sig))
        return doc.toString()
    }

    @Test
    fun aSignedIndexForThisPartAndVersionIsAccepted() {
        val kp = keyPair()
        val json = signedIndex(kp, "pharmadex-db-2026b")
        val index = ChunkedFetch.parseIndex(
            json, listOf(pinned("pharmadex-db-2026b", kp)), "medicines", 2026122601L, "c".repeat(64), 8_388_608L,
        )
        assertNotNull(index)
        assertEquals(2, index!!.chunks.size)
        assertEquals(4 * 1024 * 1024, index.chunkSize)
    }

    @Test
    fun anIndexSignedByAnUnpinnedKeyIsRejected() {
        val kp = keyPair()
        val other = keyPair()
        val json = signedIndex(kp, "pharmadex-db-2026b")
        assertNull(
            ChunkedFetch.parseIndex(json, listOf(pinned("pharmadex-db-2026b", other)), "medicines", 2026122601L, "c".repeat(64), 8_388_608L)
        )
    }

    @Test
    fun anIndexForAnotherVersionOrPartIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b")
        assertNull(ChunkedFetch.parseIndex(json, pinnedList, "medicines", 2026122602L, "c".repeat(64), 8_388_608L))
        assertNull(ChunkedFetch.parseIndex(json, pinnedList, "search", 2026122601L, "c".repeat(64), 8_388_608L))
    }

    @Test
    fun anIndexThatNamesAnotherDatabaseIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b")
        assertNull(ChunkedFetch.parseIndex(json, pinnedList, "medicines", 2026122601L, "d".repeat(64), 8_388_608L))
        assertNull(ChunkedFetch.parseIndex(json, pinnedList, "medicines", 2026122601L, "c".repeat(64), 1L))
    }

    @Test
    fun aTamperedBlockListIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b")
        val doc = JSONObject(json)
        doc.put("chunks", "a".repeat(64) + "," + "e".repeat(64))
        assertNull(ChunkedFetch.parseIndex(doc.toString(), pinnedList, "medicines", 2026122601L, "c".repeat(64), 8_388_608L))
    }

    @Test
    fun theV2IndexCarriesEachBlocksSealedSize() {
        val kp = keyPair()
        val json = signedIndex(kp, "pharmadex-db-2026b", sizes = listOf(1_200_000L, 900_000L))
        val index = ChunkedFetch.parseIndex(
            json, listOf(pinned("pharmadex-db-2026b", kp)), "medicines", 2026122601L, "c".repeat(64), 8_388_608L,
        )
        assertNotNull(index)
        assertEquals(listOf(1_200_000L, 900_000L), index!!.sizes)
    }

    @Test
    fun aV2IndexWhoseSizesDoNotMatchTheBlockCountIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b", sizes = listOf(1_200_000L))
        assertNull(ChunkedFetch.parseIndex(json, pinnedList, "medicines", 2026122601L, "c".repeat(64), 8_388_608L))
    }

    @Test
    fun aTamperedBlockSizeIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b")
        val doc = JSONObject(json)
        doc.put("chunk_sizes", "999,999")
        assertNull(ChunkedFetch.parseIndex(doc.toString(), pinnedList, "medicines", 2026122601L, "c".repeat(64), 8_388_608L))
    }

    @Test
    fun aV1IndexIsStillAcceptedWhenAV1IsAskedFor() {
        val kp = keyPair()
        val json = signedIndex(kp, "pharmadex-db-2026b", scheme = ChunkedFetch.SCHEME)
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val index = ChunkedFetch.parseIndex(
            json, pinnedList, "medicines", 2026122601L, "c".repeat(64), 8_388_608L, ChunkedFetch.SCHEME,
        )
        assertNotNull(index)
        assertNull(index!!.sizes)
    }

    @Test
    fun aBlockCountThatDisagreesWithTheListIsRejected() {
        val kp = keyPair()
        val pinnedList = listOf(pinned("pharmadex-db-2026b", kp))
        val json = signedIndex(kp, "pharmadex-db-2026b")
        val doc = JSONObject(json)
        doc.put("chunk_count", 3)
        assertNull(ChunkedFetch.parseIndex(doc.toString(), pinnedList, "medicines", 2026122601L, "c".repeat(64), 8_388_608L))
    }
}
