package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.PackStates
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The pack chain, on a device, with the real SQLCipher library.
 *
 * Written because every failure in this area so far has been diagnosed from a screenshot: the screen
 * said "the encrypted copy did not prove itself" and nothing said which of the six steps actually
 * failed. This takes a small plaintext fixture through the same code the install uses -
 * install -> encrypt -> prove -> swap -> open -> read - and logs the class and message of whatever
 * throws at each step.
 *
 * It never logs a key: the candidates are logged by index only.
 */
@RunWith(AndroidJUnit4::class)
class PackChainDeviceTest {

    private lateinit var ctx: Context
    private val tag = "PackChainTest"

    @Before
    fun setup() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // Start from nothing: a pack left by another test would decide this one's answer.
        DeviceDb.LIVE_PARTS.forEach { runCatching { DeviceDb.close(it) } }
        ctx.filesDir.listFiles()?.forEach { it.delete() }
    }

    /** A plaintext pack shaped like the real one: products, the merged price and logo rows, the
     *  android_metadata table SQLite itself writes, and an FTS table with its shadow tables. */
    private fun writeFixture(name: String) {
        val db = SQLiteDatabase.openOrCreateDatabase(File(ctx.filesDir, name), null)
        db.execSQL("CREATE TABLE IF NOT EXISTS android_metadata (locale TEXT)")
        db.execSQL("INSERT INTO android_metadata (locale) VALUES ('ar_EG')")
        db.execSQL("CREATE TABLE IF NOT EXISTS product (id INTEGER PRIMARY KEY, name_ar TEXT)")
        db.execSQL("INSERT INTO product (name_ar) VALUES ('بنادول')")
        db.execSQL("CREATE TABLE IF NOT EXISTS product_pack_price (id INTEGER PRIMARY KEY, price REAL)")
        db.execSQL("INSERT INTO product_pack_price (price) VALUES (25.0)")
        db.execSQL("CREATE TABLE IF NOT EXISTS logo (id INTEGER PRIMARY KEY, png BLOB)")
        db.execSQL("INSERT INTO logo (png) VALUES (x'00')")
        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS product_fts USING fts5(name_ar, content='product', content_rowid='id')")
        db.execSQL("INSERT INTO product_fts (rowid, name_ar) VALUES (1, 'بنادول')")
        db.close()
        File(ctx.filesDir, "medicines.v1.version").writeText("2099123199")
    }

    private fun step(name: String, body: () -> Unit) {
        val t = System.currentTimeMillis()
        try {
            body()
            Log.i(tag, "$name ok ${System.currentTimeMillis() - t}ms")
        } catch (e: Throwable) {
            Log.e(tag, "$name FAILED ${e.javaClass.name}: ${e.message}")
            throw e
        }
    }

    @Test
    fun aPlaintextPackIsEncryptedProvedSwappedAndOpened() = runBlocking {
        writeFixture("medicines.v1.db")

        val before = PackStates.of(ctx, DeviceDb.Part.Medicines)
        Log.i(
            tag,
            "fixture installed=${before.installed} encrypted=${before.encrypted} opened=${before.opened} " +
                "tables=${before.tables.size} rows=${before.rows}",
        )
        assertTrue("the fixture must start as plaintext", before.installed && !before.encrypted)

        val queued = DeviceDb.partsAwaitingEncryption(ctx)
        Log.i(tag, "queued=${queued.map { it.key }}")
        assertEquals("a plaintext medicines pack must be queued for securing", listOf(DeviceDb.Part.Medicines), queued)

        var lastDone = 0L
        var lastTotal = 0L
        val reason = DeviceDb.secureInForeground(ctx, DeviceDb.Part.Medicines) { d, t ->
            lastDone = d
            lastTotal = t
        }
        Log.i(tag, "secure reason=${reason ?: "none"} progress=$lastDone/$lastTotal")
        assertEquals("securing must report success, and its reason when it does not", null, reason)

        val after = PackStates.of(ctx, DeviceDb.Part.Medicines)
        Log.i(
            tag,
            "after encrypted=${after.encrypted} opened=${after.opened} rows=${after.rows} " +
                "tables=${after.tables.size} problem=${after.problem}",
        )
        assertTrue("the pack must be encrypted after securing", after.encrypted)
        assertTrue("the encrypted pack must still open", after.opened)
        assertNotNull("it must still answer a row count", after.rows["product"])
        assertTrue("and the count must be the fixture's", (after.rows["product"] ?: 0L) > 0L)
        assertTrue("no plaintext may be left behind", !File(ctx.filesDir, "medicines.v1.db.plain.bak").exists())
        assertTrue("no half-written copy may be left behind", !File(ctx.filesDir, "medicines.v1.db.migrating").exists())
    }

    @Test
    fun aPackThatSurvivesOnlyAsItsBackupIsStillQueued() = runBlocking {
        writeFixture("medicines.v1.db")
        val live = File(ctx.filesDir, "medicines.v1.db")
        val backup = File(ctx.filesDir, "medicines.v1.db.plain.bak")
        assertTrue("fixture must move aside", live.renameTo(backup))

        val queued = DeviceDb.partsAwaitingEncryption(ctx)
        Log.i(tag, "backup-only queued=${queued.map { it.key }}")
        assertEquals(
            "a pack that exists only as its backup must still be queued for securing",
            listOf(DeviceDb.Part.Medicines),
            queued,
        )
    }
}
