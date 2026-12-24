package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CompanyDirectory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression for the companies screen that drew "0 شركة" on 1.0.162 while the pack held 12,352
 * companies (25 Dec 2026).
 *
 * The statement bound its threshold as the text `"5"`. SQLite sorts every integer below every text
 * value, so `HAVING COUNT(p.pd_med) >= '5'` was false for every company and the screen fell into its
 * empty state. The fix writes the threshold into the SQL as a number; this test holds that shape, and
 * it also pins the trap itself so the bound-string version can never quietly come back.
 */
@RunWith(AndroidJUnit4::class)
class CompanyDirectorySqlTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE company (company_id INTEGER PRIMARY KEY, name_key TEXT, name_en TEXT, name_ar TEXT)")
        db.execSQL("CREATE TABLE product (pd_med TEXT PRIMARY KEY, company_id INTEGER)")
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun company(id: Long, nameEn: String) {
        db.execSQL("INSERT INTO company (company_id, name_en) VALUES (?, ?)", arrayOf<Any?>(id, nameEn))
    }

    private fun products(companyId: Long, from: Int, count: Int) {
        for (i in from until from + count) {
            db.execSQL(
                "INSERT INTO product (pd_med, company_id) VALUES (?, ?)",
                arrayOf<Any?>("PD-MED-$i", companyId),
            )
        }
    }

    /** The screen's rows: the heavy company, the light one left out, heaviest first. */
    @Test
    fun listsCompaniesAtOrAboveTheThreshold() {
        company(1, "EVA Pharma")
        company(2, "Tiny Company")
        company(3, "Amoun")
        products(1, 1, 6)
        products(2, 100, 4)
        products(3, 200, 9)

        val got = mutableListOf<Pair<Long, Int>>()
        db.rawQuery(CompanyDirectory.listSql(5), null).use { c ->
            while (c.moveToNext()) got.add(c.getLong(0) to c.getInt(3))
        }

        assertEquals(listOf(3L to 9, 1L to 6), got)
    }

    /** The trap itself: the same threshold bound as a string matches nothing, which is the bug. */
    @Test
    fun aTextBoundThresholdMatchesNothing() {
        company(1, "EVA Pharma")
        products(1, 1, 6)

        val sql = "SELECT COUNT(*) FROM (SELECT c.company_id FROM company c " +
            "JOIN product p ON p.company_id = c.company_id " +
            "GROUP BY c.company_id HAVING COUNT(p.pd_med) >= ?)"
        val asText = db.rawQuery(sql, arrayOf("5")).use { c -> c.moveToFirst(); c.getInt(0) }
        val asNumber = db.rawQuery(sql.replace(">= ?", ">= 5"), null).use { c -> c.moveToFirst(); c.getInt(0) }

        assertEquals(0, asText)
        assertTrue(asNumber > 0)
    }
}
