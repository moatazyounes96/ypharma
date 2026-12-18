package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.LocalDose
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A pack that does not fit the build must be a defect, not an absence of data.
 *
 * The live 1795 pack keys `product_dose_profile` by `pd_med` and carries no `product_id` column,
 * while this build asked for `product_id`. SQLite answered "no such column", the same catch that
 * handles "no row" swallowed it, and every medicine on the phone read as "no reviewed rule" with
 * nothing anywhere saying why (main, 18 Dec 2026). These fixtures reproduce that shape.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class LocalDoseSchemaDefectTest {

    private val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "dose-schema-test")
    private var doses: SQLiteDatabase? = null

    @After fun close() {
        doses?.close()
        dir.deleteRecursively()
    }

    private fun db(profileDdl: String): DeviceDb.DbHandle {
        dir.mkdirs()
        val f = File(dir, "doses.db")
        f.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(f, null)
        db.execSQL(profileDdl)
        doses = db
        return DeviceDb.DbHandle.wrap(db)
    }

    @Test
    fun aPackWithoutProductIdIsADefectWithThePacksOwnWords() {
        // The build reads the profile by pd_med; a pack that keys it by product_id only is a shape
        // this build cannot read, and it must say so instead of reading as "no rule".
        val d = db("CREATE TABLE product_dose_profile (product_id TEXT PRIMARY KEY, rule_key TEXT)")
        try {
            LocalDose.readProfile(ApplicationProvider.getApplicationContext(), d, "uuid-1")
            fail("a pack whose profile table has no product_id column must not read as 'no rule'")
        } catch (e: LocalDose.SchemaDefect) {
            assertTrue("the defect names the table: ${e.message}", e.message!!.contains("product_dose_profile"))
            assertTrue("the defect keeps SQLite's own words: ${e.message}", e.message!!.contains("no such column"))
        }
    }

    @Test
    fun aProductWithNoProfileRowIsStillJustNotCovered() {
        val d = db("CREATE TABLE product_dose_profile (pd_med TEXT PRIMARY KEY, rule_key TEXT)")
        assertEquals(DoseLookup.NotCovered, LocalDose.readProfile(ApplicationProvider.getApplicationContext(), d, "uuid-absent"))
    }
}
