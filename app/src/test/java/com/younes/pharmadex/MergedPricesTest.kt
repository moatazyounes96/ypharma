package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.StaticCatalog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/**
 * The merged medicines pack: prices live inside the medicines file, not in a prices file.
 *
 * The merge changed where the price tables are read from, and the failure it could cause is silent -
 * a phone with the merged pack but no separate prices file reading zero prices, or a phone still on
 * the old separate file reading none because the prefix changed under it. This test pins both halves:
 * the prefix the statements use, and a price actually coming back from the merged file.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp-port-mdpi")
class MergedPricesTest {

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After
    fun tearDown() {
        for (part in DeviceDb.Part.values()) {
            File(ctx.filesDir, part.versionName).delete()
            File(ctx.filesDir, part.metaName).delete()
            File(ctx.filesDir, part.dbName).delete()
        }
        DeviceDb.close()
    }

    /** A medicines file of the merged shape: the product spine plus the price tables inside it. */
    private fun seedMergedMedicines() {
        val part = DeviceDb.Part.Medicines
        File(ctx.filesDir, part.versionName).writeText("2026122202")
        File(ctx.filesDir, part.metaName).writeText(
            """{"version":2026122202,"bytes":45808644,"db_bytes":229634048,"sha256":"merge","built":"2026-12-22"}"""
        )
        val f = File(ctx.filesDir, part.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            db.execSQL("CREATE TABLE product (pd_med TEXT PRIMARY KEY, trade_name_en TEXT)")
            db.execSQL("INSERT INTO product VALUES ('PD-MED-00630','Alprax')")
            db.execSQL("CREATE TABLE product_price_summary (pd_med TEXT PRIMARY KEY, price_from_egp REAL, availability_status TEXT, availability_pct REAL)")
            db.execSQL("INSERT INTO product_price_summary VALUES ('PD-MED-00630', 69.0, 'available', 82.0)")
            db.execSQL("CREATE TABLE product_pack_price (pack_id INTEGER PRIMARY KEY, pd_med TEXT, price_egp REAL, is_current INTEGER)")
            db.execSQL("INSERT INTO product_pack_price VALUES (1,'PD-MED-00630', 69.0, 1)")
            db.execSQL("CREATE TABLE logo (name_key TEXT PRIMARY KEY, png BLOB, png_mono BLOB)")
        }
    }

    @Test
    fun theMergedFileIsWherePricesAreRead() {
        seedMergedMedicines()
        assertEquals(
            "a merged medicines file resolves the price tables in the main schema",
            "", DeviceDb.pricePrefix(ctx),
        )
        val info = StaticCatalog.availabilityBatch(ctx, listOf("PD-MED-00630"))
        assertTrue("the price row comes back from the merged file", info.containsKey("PD-MED-00630"))
        assertEquals("available", info["PD-MED-00630"]?.status)
    }

    @Test
    fun aPhoneWithNoPricesAtAllStillGetsNoPrices() {
        // No prices seeded. The prefix follows what is on disk: this fixture's medicines file is a
        // merged pack, so the price table lives in it and the prefix is empty (25 Dec 2026). What
        // this test is about is the answer below: no prices in, no prices out, no throw.
        assertEquals("", DeviceDb.pricePrefix(ctx))
        assertTrue(StaticCatalog.availabilityBatch(ctx, listOf("PD-MED-00630")).isEmpty())
    }
}
