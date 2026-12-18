package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.CatalogueManifest
import com.younes.pharmadex.data.CatalogueSealing
import com.younes.pharmadex.data.DeviceDb
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The download path with the publisher's signature in front of it.
 *
 * The property is the one he cares about: a file that cannot be proven ours never replaces the copy on
 * the phone, and the app keeps working on what it already has. Each case below starts with a working
 * database in place, runs a download, and then proves the copy is still there byte for byte.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SealedCatalogueTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val fileKey = ByteArray(32) { (it * 7 + 1).toByte() }
    private val keys: KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()

    @After
    fun tearDown() {
        DeviceDb.close()
        for (part in DeviceDb.Part.values()) {
            File(ctx.filesDir, part.dbName).delete()
            File(ctx.filesDir, part.partName).delete()
            File(ctx.filesDir, part.versionName).delete()
            File(ctx.filesDir, part.metaName).delete()
        }
    }

    // ---------------------------------------------------------------- fixtures

    /** A database that is ours: build_info says pd-db. */
    private fun ourDatabase(products: Int = 2): ByteArray {
        val f = File(ctx.filesDir, "fixture.db")
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            db.execSQL("CREATE TABLE product (product_id TEXT)")
            repeat(products) { db.execSQL("INSERT INTO product VALUES ('p$it')") }
        }
        return f.readBytes()
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    /** The published shape: compressed, then sealed exactly as pack.py does it. */
    private fun seal(plain: ByteArray): ByteArray {
        val nonce = ByteArray(12) { (it + 3).toByte() }
        val out = ByteArrayOutputStream()
        out.write(CatalogueSealing.MAGIC.toByteArray(Charsets.US_ASCII))
        out.write(1); out.write(1); out.write(nonce)
        var len = plain.size.toLong()
        val lenBytes = ByteArray(8)
        for (i in 7 downTo 0) { lenBytes[i] = (len and 0xFF).toByte(); len = len shr 8 }
        out.write(lenBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        var offset = 0; var counter = 0
        while (offset < plain.size) {
            val n = minOf(CatalogueSealing.CHUNK, plain.size - offset)
            val chunkNonce = nonce.copyOf().also { cn ->
                cn[8] = (cn[8].toInt() xor ((counter ushr 24) and 0xFF)).toByte()
                cn[9] = (cn[9].toInt() xor ((counter ushr 16) and 0xFF)).toByte()
                cn[10] = (cn[10].toInt() xor ((counter ushr 8) and 0xFF)).toByte()
                cn[11] = (cn[11].toInt() xor (counter and 0xFF)).toByte()
            }
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(fileKey, "AES"), GCMParameterSpec(128, chunkNonce))
            out.write(cipher.doFinal(plain, offset, n))
            offset += n; counter++
        }
        return out.toByteArray()
    }

    /** A manifest over these bytes, signed with this test key. */
    private fun manifestFor(body: ByteArray, db: ByteArray, version: Long, keyId: String = "pharmadex-db-2026a"): String {
        val json = JSONObject()
        json.put("part", "static")
        json.put("version", version)
        json.put("built", "2026-12-15")
        json.put("file", "catalogue-static.v2.db.xz.pdenc")
        json.put("codec", "xz")
        json.put("bytes", body.size)
        json.put("db_bytes", db.size)
        json.put("sha256", sha256(body))
        json.put("db_sha256", sha256(db))
        json.put("key_id", keyId)
        json.put("alg", "ES256")
        val sig = Signature.getInstance("SHA256withECDSA").run {
            initSign(keys.private)
            update(CatalogueManifest.canonical(json))
            sign()
        }
        json.put("sig", Base64.getUrlEncoder().withoutPadding().encodeToString(sig))
        return json.toString()
    }

    private fun pinned() = CatalogueManifest.Pinned("pharmadex-db-2026a", keys.public)

    private fun sha256(b: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /** The transport, answering with whatever bytes the case needs. */
    private class Fake(private val body: ByteArray?, val opened: () -> Unit = {}) : DeviceDb.Transport {
        override fun text(url: String): String? = null
        override fun open(url: String): DeviceDb.Stream? {
            opened()
            val b = body ?: return null
            return DeviceDb.Stream(ByteArrayInputStream(b), b.size.toLong())
        }
    }

    private fun seedInstalled(bytes: ByteArray, version: Long = 1L) {
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).writeBytes(bytes)
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).writeText(version.toString())
    }

    private fun installed(): ByteArray = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).readBytes()

    // ---------------------------------------------------------------- the cases

    @Test
    fun `a signed sealed file installs, and the database it leaves is ours`() = runBlocking {
        val db = ourDatabase(products = 3)
        val body = seal(gzip(db))
        val result = DeviceDb.download(
            ctx, DeviceDb.Part.Medicines, DeviceDb.parseMeta(manifestFor(body, db, 7))!!,
            transport = Fake(body),
            freeBytes = { Long.MAX_VALUE },
            manifest = manifestFor(body, db, 7),
            pinned = pinned(),
            fileKey = fileKey,
        )
        assertEquals(DeviceDb.Download.Ready(7), result)
        assertEquals(7L, DeviceDb.storedVersion(ctx))
        assertEquals(3L, DeviceDb.productCount(ctx))
    }

    @Test
    fun `a sealed file with one changed byte is refused and the installed copy survives`() = runBlocking {
        val before = ourDatabase(products = 1)
        seedInstalled(before, version = 5)
        val db = ourDatabase(products = 3)
        val body = seal(gzip(db))
        val tampered = body.copyOf()
        tampered[tampered.size / 2] = (tampered[tampered.size / 2].toInt() xor 0x01).toByte()
        val result = DeviceDb.download(
            ctx, DeviceDb.Part.Medicines, DeviceDb.parseMeta(manifestFor(body, db, 7))!!,
            transport = Fake(tampered),
            freeBytes = { Long.MAX_VALUE },
            manifest = manifestFor(body, db, 7),
            pinned = pinned(),
            fileKey = fileKey,
        )
        // The sha256 the manifest signs is over the ciphertext, so a changed byte is caught before the
        // file is even opened - and either way the installed copy is what survives.
        assertEquals(DeviceDb.Download.HashMismatch, result)
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue("the copy search reads is untouched", installed().contentEquals(before))
        assertFalse(File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists())
    }

    @Test
    fun `a manifest whose signature does not verify is refused before the network is touched`() = runBlocking {
        val before = ourDatabase(products = 1)
        seedInstalled(before, version = 5)
        val db = ourDatabase(products = 3)
        val body = seal(gzip(db))
        val good = manifestFor(body, db, 7)
        val forged = good.replace("\"version\":7", "\"version\":8")
        var opened = false
        val result = DeviceDb.download(
            ctx, DeviceDb.Part.Medicines, DeviceDb.parseMeta(forged)!!,
            transport = Fake(body, opened = { opened = true }),
            freeBytes = { Long.MAX_VALUE },
            manifest = forged,
            pinned = pinned(),
            fileKey = fileKey,
        )
        assertTrue("a refusal, not a silent failure", result is DeviceDb.Download.Rejected)
        assertFalse("not one byte is fetched for a file we cannot prove is ours", opened)
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue(installed().contentEquals(before))
    }

    @Test
    fun `a genuine file older than the installed one is refused as a replay`() = runBlocking {
        val before = ourDatabase(products = 1)
        seedInstalled(before, version = 9)
        val db = ourDatabase(products = 3)
        val body = seal(gzip(db))
        val result = DeviceDb.download(
            ctx, DeviceDb.Part.Medicines, DeviceDb.parseMeta(manifestFor(body, db, 9))!!,
            transport = Fake(body),
            freeBytes = { Long.MAX_VALUE },
            manifest = manifestFor(body, db, 9),
            pinned = pinned(),
            fileKey = fileKey,
        )
        assertTrue(result is DeviceDb.Download.Rejected)
        assertEquals(9L, DeviceDb.storedVersion(ctx))
        assertTrue(installed().contentEquals(before))
    }

    @Test
    fun `sealing round-trips a stream and the published size is the compressed size plus the tags`() {
        val plain = ByteArray(200_000) { (it % 251).toByte() }
        val sealed = seal(plain)
        val expected = plain.size + 16 * ((plain.size + CatalogueSealing.CHUNK - 1) / CatalogueSealing.CHUNK) + CatalogueSealing.HEADER
        assertEquals(expected, sealed.size)
        val back = CatalogueSealing.open(ByteArrayInputStream(sealed), fileKey).readBytes()
        assertTrue(back.contentEquals(plain))
    }

    @Test
    fun `the cipher itself refuses a changed byte and a wrong key`() {
        val plain = ByteArray(100_000) { (it % 97).toByte() }
        val sealed = seal(plain)
        val flipped = sealed.copyOf()
        flipped[sealed.size / 2] = (flipped[sealed.size / 2].toInt() xor 0xFF).toByte()
        var changedRejected = false
        try { CatalogueSealing.open(ByteArrayInputStream(flipped), fileKey).readBytes() }
        catch (_: Exception) { changedRejected = true }
        assertTrue("a changed byte must not decrypt", changedRejected)

        var wrongKeyRejected = false
        try { CatalogueSealing.open(ByteArrayInputStream(sealed), ByteArray(32) { 9 }).readBytes() }
        catch (_: Exception) { wrongKeyRejected = true }
        assertTrue("a wrong key must not decrypt", wrongKeyRejected)
    }
}
