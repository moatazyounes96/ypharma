package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DeviceDb
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The cleanup of the retired packs must never leave a phone without its data.
 *
 * Prices and logos were merged into the medicines pack, so a phone that still holds the separate
 * files should delete them - but only once the medicines pack is installed and actually answers a
 * read of the tables it absorbed. A phone with no working medicines pack and no prices or logos
 * either is worse than one carrying leftovers (main, 23 Dec 2026).
 */
@RunWith(AndroidJUnit4::class)
class RetireUnusedPacksTest {

    private lateinit var ctx: Context

    @Before
    fun setup() {
        ctx = ApplicationProvider.getApplicationContext()
        // The handles are cached per process; a file deleted under a cached handle would make the
        // next test answer for the previous one.
        DeviceDb.LIVE_PARTS.forEach { runCatching { DeviceDb.close(it) } }
        ctx.filesDir.listFiles()?.forEach { it.delete() }
    }

    private fun makeDatabase(name: String, tables: List<String>, rowsIn: List<String> = emptyList()) {
        val db = SQLiteDatabase.openOrCreateDatabase(File(ctx.filesDir, name), null)
        tables.forEach { db.execSQL("CREATE TABLE IF NOT EXISTS $it (id INTEGER PRIMARY KEY, v TEXT)") }
        rowsIn.forEach { db.execSQL("INSERT INTO $it (v) VALUES ('x')") }
        db.close()
    }

    private fun file(name: String) = File(ctx.filesDir, name)

    @Test
    fun retiredPacksStayWhenTheMedicinesPackCannotAnswerForThem() {
        // The medicines pack opens and carries products, but the price and logo rows it absorbed are
        // not there yet, so it cannot answer for the packs about to be deleted.
        makeDatabase("medicines.v1.db", listOf("product"), rowsIn = listOf("product"))
        makeDatabase("logos.v1.db", listOf("logo"), rowsIn = listOf("logo"))
        makeDatabase("prices.v1.db", listOf("product_pack_price"), rowsIn = listOf("product_pack_price"))

        DeviceDb.retireUnusedPacks(ctx)

        assertTrue("logos must survive while medicines cannot answer for it", file("logos.v1.db").isFile)
        assertTrue("prices must survive while medicines cannot answer for it", file("prices.v1.db").isFile)
        assertTrue(file("medicines.v1.db").isFile)
    }

    @Test
    fun nothingIsDeletedWhenTheMedicinesPackIsMissing() {
        makeDatabase("logos.v1.db", listOf("logo"), rowsIn = listOf("logo"))
        makeDatabase("prices.v1.db", listOf("product_pack_price"), rowsIn = listOf("product_pack_price"))

        DeviceDb.retireUnusedPacks(ctx)

        assertTrue(file("logos.v1.db").isFile)
        assertTrue(file("prices.v1.db").isFile)
    }

    @Test
    fun retiredPacksGoOnceTheMedicinesPackCarriesTheirRows() {
        makeDatabase(
            "medicines.v1.db",
            listOf("product", "product_pack_price", "logo"),
            rowsIn = listOf("product", "product_pack_price", "logo"),
        )
        makeDatabase("logos.v1.db", listOf("logo"), rowsIn = listOf("logo"))
        makeDatabase("prices.v1.db", listOf("product_pack_price"), rowsIn = listOf("product_pack_price"))
        makeDatabase("leaflets.v1.db", listOf("leaflet"), rowsIn = listOf("leaflet"))

        DeviceDb.retireUnusedPacks(ctx)

        assertFalse("logos is retired", file("logos.v1.db").exists())
        assertFalse("prices is retired", file("prices.v1.db").exists())
        assertTrue("medicines is live", file("medicines.v1.db").isFile)
        assertTrue("leaflets is live and must not be touched", file("leaflets.v1.db").isFile)
    }
}
