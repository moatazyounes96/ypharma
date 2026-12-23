package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueSealing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Reads the bytes that are actually published, not a fixture this code made itself.
 *
 * The 1269 reader derived the per-chunk nonce differently from the packer, so chunk 0 decrypted and
 * every chunk after it failed. The old tests missed it because they sealed their own fixture with the
 * same wrong derivation: the test and the reader agreed with each other and disagreed with the release.
 * This test cannot make that mistake, because it never seals anything.
 */
@Category(NetworkTest::class)
class RealPublishedFileTest {

    // The pack that is actually served: the medicines one. The static and changing objects are gone
    // from the bucket (deleted 17 Dec 2026, when both parts became optional and unread), so a test
    // pointed at them 404s before it asserts anything.
    private val url = "https://cdn.pharmadex.workers.dev/pd_medicines.db.xz.pdenc"

    // The file key the build pins, so this reads the release exactly as the app does. Read from
    // DeviceDb instead of repeated here: a copy of the key in the test is exactly how this file ended
    // up sealed with a key the build never carried, and the whole network step went red (InvalidTag
    // on chunk 0) while the app itself read the published file correctly.
    private val key = requireNotNull(com.younes.pharmadex.data.DeviceDb.catalogueFileKey()) {
        "this build carries no file key"
    }

    @Test
    fun readsPastTheFirstChunkOfThePublishedFile() {
        val head = fetchRange(0, 200_000)
        val plain = CatalogueSealing.open(ByteArrayInputStream(head), key)
        // 150000 bytes crosses two chunk boundaries (65536 and 131072). On the 1269 derivation this
        // throws at the second chunk; with the packer's derivation it reads straight through.
        val out = ByteArray(150_000)
        var read = 0
        while (read < out.size) {
            val n = plain.read(out, read, out.size - read)
            if (n < 0) break
            read += n
        }
        assertEquals("the reader stopped inside the sealed file", out.size, read)
        assertTrue("the first chunk is not the xz the version file names",
            out[0] == 0xFD.toByte() && out[1] == '7'.code.toByte() && out[2] == 'z'.code.toByte())
    }

    private fun fetchRange(from: Long, to: Long): ByteArray {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Range", "bytes=$from-$to")
        }
        return c.inputStream.use { it.readBytes() }
    }

    // ---------------------------------------------------------------- the whole chain, step by step
    //
    // 1.0.1270 downloads and then says "Failed" on all three files, with the bytes already on the
    // phone. This runs the same sequence the download does - version file, signature, file, hash,
    // unseal, unpack, db_sha256 - against what is actually published, and names the step that breaks
    // instead of leaving one "Failed" for all of them. It cannot cover the SQLCipher at-rest step,
    // which needs the native library and a real device.

    private val worker = "https://cdn.pharmadex.workers.dev"

    private fun note(line: String) {
        println(line)
        java.io.File("build/chain-steps.log").appendText(line + "\n")
    }

    // The static and changing chains are gone with their files: both parts are optional and unread
    // since the five-pack split, and their objects were deleted from the bucket on 17 Dec 2026, so a
    // chain over them could only prove that a 404 is a 404. The medicines chain is the live one.
    @Test
    fun medicinesChain() = chain("medicines", com.younes.pharmadex.data.DeviceDb.Part.Medicines)

    private fun chain(key: String, part: com.younes.pharmadex.data.DeviceDb.Part) {
        note("== $key ==")
        note("STEP 1 version url: " + part.versionUrl)
        // The cache buster the app itself puts on both URLs. The edge holds a version file it served
        // earlier, and a plain fetch here read a manifest from two days ago against today's object:
        // the chain then failed at STEP 4 for a reason no phone would ever hit, because check() and
        // download() both bust (build 605, 22 Dec 2026). The assertions below are unchanged - this
        // only makes the test read what the app reads.
        val bust = System.currentTimeMillis().toString()
        val manifest = fetch(part.versionUrl + "?v=" + bust).toString(Charsets.UTF_8)
        val meta = com.younes.pharmadex.data.DeviceDb.parseMeta(manifest)
        assertEquals("STEP 1: the version file did not parse", true, meta != null)
        meta!!
        note("STEP 1 ok: version=" + meta.version + " file=" + meta.file + " codec=" + meta.codec +
            " bytes=" + meta.bytes + " sha256=" + meta.sha256 + " db_sha256=" + meta.dbSha256)

        // Every key the build trusts, in the order the app tries them, and the one the manifest names
        // is the one that verifies it. A single-key check here failed the moment the medicines pack
        // was signed with the search key (2026c): the app resolves by key_id, and this test has to ask
        // the same question the app asks, or it fails on a manifest a phone accepts (23 Dec 2026).
        val pinnedAll = com.younes.pharmadex.data.DeviceDb.pinnedManifestKeys()
        assertEquals("STEP 2: this build carries no pinned key", true, pinnedAll.isNotEmpty())
        val named = runCatching { org.json.JSONObject(manifest).optString("key_id") }.getOrDefault("")
        val pinned = pinnedAll.firstOrNull { it.keyId == named }
        // The installed copy this compares against is the served file's own version minus one: the
        // question is "is this manifest trusted as an update over the copy a phone would already
        // hold", and a fixed date-number answered a different question - it read as a rollback
        // against anything newer than the day it was written.
        val installed = meta.version - 1
        assertEquals("STEP 2: no pinned key matches " + named, true, pinned != null)
        val verdict = com.younes.pharmadex.data.CatalogueManifest.verify(manifest, pinned!!, installed)
        note("STEP 2 verdict against installed " + installed + ": " + verdict)
        assertEquals("STEP 2: the manifest is not Trusted",
            com.younes.pharmadex.data.CatalogueManifest.Verdict.Trusted as Any, verdict as Any)

        val file = meta.file
        assertEquals("STEP 3: the version file names no file", true, file != null)
        val urls = listOf(part.urlFor(file!!))
        note("STEP 3 file url: " + urls)

        val bytes = fetch(urls.first() + "?v=" + bust)
        val got = sha256(bytes)
        note("STEP 4 fetched " + bytes.size + " bytes sha256=" + got)
        assertEquals("STEP 4: the file's sha256 is not the one the manifest signs", meta.sha256, got)

        val fileKey = com.younes.pharmadex.data.DeviceDb.catalogueFileKey()
        assertEquals("STEP 5: this build carries no file key", true, fileKey != null)
        val plain = com.younes.pharmadex.data.CatalogueSealing.open(ByteArrayInputStream(bytes), fileKey!!)
        val pb = java.io.PushbackInputStream(plain, 6)
        val head = ByteArray(6)
        val n = pb.read(head, 0, 6)
        if (n > 0) pb.unread(head, 0, n)
        val isXz = n >= 6 && head[0] == 0xFD.toByte() && head[1] == 0x37.toByte() &&
            head[2] == 0x7A.toByte() && head[3] == 0x58.toByte() && head[4] == 0x5A.toByte() &&
            head[5] == 0x00.toByte()
        val body: java.io.InputStream = if (isXz) org.tukaani.xz.XZInputStream(pb)
        else java.util.zip.GZIPInputStream(pb)
        note("STEP 5 unsealed: the plaintext opens as " + (if (isXz) "xz" else "gzip"))

        val md = java.security.MessageDigest.getInstance("SHA-256")
        var total = 0L
        val buf = ByteArray(64 * 1024)
        while (true) {
            val r = body.read(buf)
            if (r < 0) break
            md.update(buf, 0, r)
            total += r
        }
        val dbSha = md.digest().joinToString("") { "%02x".format(it) }
        note("STEP 6 unpacked " + total + " bytes db_sha256=" + dbSha + " declared=" + meta.dbSha256)
        assertEquals("STEP 6: the unpacked database's sha256 is not the one the manifest signs",
            meta.dbSha256, dbSha)
        note("CHAIN OK for " + key)
    }

    private fun sha256(bytes: ByteArray): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    private fun fetch(url: String): ByteArray {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
        }
        return c.inputStream.use { it.readBytes() }
    }

}
