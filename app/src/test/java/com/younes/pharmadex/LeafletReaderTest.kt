package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LocalLeaflet
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater

/**
 * The five behaviours the local leaflet reader has to keep, proven against the reader that ships.
 *
 * The point is not that a lookup works. It is that a product page can show its leaflet with no
 * network at all, from the same file the download path publishes, and that every way that file can
 * be missing or wrong falls back to the old behaviour instead of showing an empty leaflet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LeafletReaderTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val dbFile: File get() = File(ctx.filesDir, "leaflet.v1.db")

    @After
    fun tearDown() {
        DeviceDb.close()
        dbFile.delete()
    }

    /** The cells exactly as db/build_leaflet_pack.py writes them: section 0x1f lang 0x1f text, joined 0x1e. */
    private fun cells(vararg cell: String): ByteArray {
        val plain = cell.joinToString("\u001e").toByteArray(Charsets.UTF_8)
        val def = Deflater(9)
        def.setInput(plain)
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!def.finished()) {
            val n = def.deflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        def.end()
        return out.toByteArray()
    }

    private fun writeLeafletFile(rows: Map<String, ByteArray>) {
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        db.execSQL("CREATE TABLE leaflet (product_id TEXT PRIMARY KEY, blob BLOB)")
        db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
        for ((id, blob) in rows) db.execSQL("INSERT INTO leaflet VALUES (?,?)", arrayOf(id, blob))
        db.execSQL("INSERT INTO build_info VALUES ('format','pd-leaflet')")
        db.close()
    }

    /** 1. A product in the file is read for each language, with no network. */
    @Test
    fun `a product in the file is read for each language with no network`() {
        writeLeafletFile(
            mapOf(
                "prod-1" to cells(
                    "indications\u001fen\u001fTake one tablet daily.",
                    "indications\u001far\u001fقرص واحد يوميا.",
                    "dosage\u001fen\u001fOne tablet at night.",
                )
            )
        )
        assertTrue(LocalLeaflet.isInstalled(ctx))

        val en = LocalLeaflet.load(ctx, "prod-1", "en")
        assertNotNull(en)
        assertEquals(listOf("indications", "dosage"), en!!.map { it.code })
        assertEquals("Take one tablet daily.", en[0].blocks.single().text)
        assertEquals("One tablet at night.", en[1].blocks.single().text)

        val ar = LocalLeaflet.load(ctx, "prod-1", "ar")
        assertNotNull(ar)
        assertEquals(listOf("indications"), ar!!.map { it.code })
        assertEquals("قرص واحد يوميا.", ar[0].blocks.single().text)
    }

    /** 2. A product the file does not carry reads as no leaflet, so the caller keeps its old path. */
    @Test
    fun `a product the packer left out reads as no leaflet`() {
        writeLeafletFile(mapOf("prod-1" to cells("indications\u001fen\u001fTake one tablet daily.")))
        assertNull(LocalLeaflet.load(ctx, "prod-2", "en"))
    }

    /** 3. No file on the phone reads as no leaflet: that is the network fallback. */
    @Test
    fun `no file on the phone reads as no leaflet`() {
        assertFalse(LocalLeaflet.isInstalled(ctx))
        assertNull(LocalLeaflet.load(ctx, "prod-1", "en"))
    }

    /** 4. A corrupt blob reads as no leaflet instead of throwing. */
    @Test
    fun `a corrupt blob reads as no leaflet`() {
        assertNull(LocalLeaflet.parseBlob(byteArrayOf(0x78, 0x9C.toByte(), 0x01, 0x02, 0x03), "en"))
        assertNull(LocalLeaflet.parseBlob(ByteArray(0), "en"))
    }

    /** 5. A section the packer never wrote in the asked language is absent, and English still reads. */
    @Test
    fun `a language the packer left out reads as no leaflet while English still reads`() {
        val blob = cells("indications\u001fen\u001fTake one tablet daily.")
        assertNull(LocalLeaflet.parseBlob(blob, "ar"))
        assertNotNull(LocalLeaflet.parseBlob(blob, "en"))
    }
}
