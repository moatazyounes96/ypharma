package com.younes.ypharma

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.data.LocalLeaflet
import org.junit.After
import org.junit.Assert.assertEquals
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
 * The leaflet text read from the file on the phone.
 *
 * The point is not that a lookup works. It is that a product page can show its leaflet with no
 * network at all, from the same file the download path publishes, and that every way that file can
 * be missing or wrong falls back to the old behaviour instead of showing an empty leaflet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LocalLeafletTest {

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
        db.execSQL("INSERT INTO build_info VALUES ('format','yp-leaflet')")
        db.close()
    }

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
        LocalLeaflet.init(ctx)

        val en = LocalLeaflet.read("prod-1", "en")
        assertNotNull(en)
        assertEquals(listOf("indications", "dosage"), en!!.map { it.code })
        assertEquals("Take one tablet daily.", en[0].blocks.single().text)
        assertEquals("One tablet at night.", en[1].blocks.single().text)

        val ar = LocalLeaflet.read("prod-1", "ar")
        assertNotNull(ar)
        assertEquals(listOf("indications"), ar!!.map { it.code })
        assertEquals("قرص واحد يوميا.", ar[0].blocks.single().text)
    }

    @Test
    fun `a product the packer left out reads as no leaflet, not as a failure`() {
        writeLeafletFile(mapOf("prod-1" to cells("indications\u001fen\u001fText.")))
        LocalLeaflet.init(ctx)
        assertNull(LocalLeaflet.read("prod-2", "en"))
    }

    @Test
    fun `no file on the phone reads as null so the caller falls back to the network`() {
        dbFile.delete()
        LocalLeaflet.init(ctx)
        assertNull(LocalLeaflet.read("prod-1", "en"))
    }

    @Test
    fun `a corrupt blob reads as null instead of throwing`() {
        writeLeafletFile(mapOf("prod-1" to byteArrayOf(1, 2, 3, 4, 5)))
        LocalLeaflet.init(ctx)
        assertNull(LocalLeaflet.read("prod-1", "en"))
    }

    @Test
    fun `a product whose text has no cell in the asked language reads as null`() {
        writeLeafletFile(mapOf("prod-1" to cells("indications\u001fen\u001fEnglish only.")))
        LocalLeaflet.init(ctx)
        assertNull(LocalLeaflet.read("prod-1", "ar"))
        assertTrue(LocalLeaflet.read("prod-1", "en")!!.isNotEmpty())
    }
}
