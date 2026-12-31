package com.younes.pharmadex

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.younes.pharmadex.data.DeviceDb
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Reads the shipped medicines pack on a real phone, for one question: how many products carry an ATC
 * group and how many do not, because the drug page draws its availability band only when the group
 * exists (main, 31 Dec 2026 - a page with no band on a product that may simply have no group).
 *
 * Read-only. It opens the pack the app already installed and prints the numbers with the AtcReport
 * tag so they can be read from logcat.
 */
@RunWith(AndroidJUnit4::class)
class AtcCoverageDeviceTest {
    private val tag = "AtcReport"

    /**
     * The therapeutic directory exactly as the screen draws it: AtcGroups.level2() is the same call
     * the screen makes, so this row list IS the screen's list. One line per row, pipe-separated, so it
     * can be parsed straight out of logcat: prefix | name_en | name_ar | products.
     */
    @Test
    fun therapeuticRows() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
        if (db == null) {
            Log.i(tag, "THER no medicines pack on this phone")
            return
        }
        val rows = com.younes.pharmadex.data.AtcGroups.level2(ctx)
        Log.i(tag, "THER rows=" + rows.size)
        for (r in rows) {
            Log.i(tag, "THER " + r.code + "|" + r.nameEn + "|" + r.nameAr + "|" + r.products)
        }
        // Why the directory came back empty: level2() swallows any exception and returns an empty
        // list, so the pack is asked directly here. GROUPS is the same grouping without the JOIN, so
        // it lists the sections from the product's own group columns even when atc_group_names is
        // absent - and that absence is exactly what the first line proves.
        fun q(sql: String): String = try {
            db.rawQuery(sql).use { c -> if (c.moveToFirst()) (c.getString(0) ?: "null") else "none" }
        } catch (e: Exception) { "error:" + e.message }
        Log.i(tag, "THER has_atc_group_names=" + q("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='atc_group_names'"))
        Log.i(tag, "THER with_atc_code=" + q("SELECT count(*) FROM product WHERE atc_code IS NOT NULL AND atc_code<>''"))
        try {
            db.rawQuery(
                "SELECT substr(atc_code,1,3) AS code, COUNT(*), " +
                    "COALESCE(MAX(atc_group_en),''), COALESCE(MAX(atc_group_ar),'') " +
                    "FROM product WHERE atc_code IS NOT NULL AND atc_code<>'' " +
                    "GROUP BY code ORDER BY COUNT(*) DESC",
                null,
            ).use { c ->
                Log.i(tag, "GROUPS rows=" + c.count)
                while (c.moveToNext()) {
                    Log.i(tag, "GROUP " + c.getString(0) + "|" + c.getInt(1) + "|" + c.getString(2) + "|" + c.getString(3))
                }
            }
        } catch (e: Exception) {
            Log.i(tag, "GROUPS error=" + e.message)
        }
    }

    @Test
    fun atcCoverage() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
        if (db == null) {
            Log.i(tag, "ATC no medicines pack on this phone")
            return
        }
        fun one(sql: String): String = try {
            db.rawQuery(sql).use { c -> if (c.moveToFirst()) (c.getString(0) ?: "null") else "none" }
        } catch (e: Exception) {
            "error:" + e.message
        }
        Log.i(tag, "ATC products=" + one("SELECT count(*) FROM product"))
        Log.i(tag, "ATC with_group=" + one("SELECT count(*) FROM product WHERE atc_group_ar IS NOT NULL AND trim(atc_group_ar) <> ''"))
        Log.i(tag, "ATC without_group=" + one("SELECT count(*) FROM product WHERE atc_group_ar IS NULL OR trim(atc_group_ar) = ''"))
        Log.i(tag, "ATC max_len=" + one("SELECT max(length(atc_group_ar)) FROM product"))
        Log.i(tag, "ATC longest=" + one("SELECT atc_group_ar FROM product ORDER BY length(atc_group_ar) DESC LIMIT 1"))
        Log.i(tag, "ATC onealpha_ar=" + one("SELECT trade_name_ar || ' | ' || coalesce(company_ar,'') || ' | ' || coalesce(atc_group_ar,'(none)') FROM product WHERE trade_name_ar LIKE '%وان%' OR trade_name_ar LIKE '%ألفا%' OR trade_name_en LIKE '%One%Alpha%' LIMIT 5"))
        Log.i(tag, "ATC onealpha_en=" + one("SELECT trade_name_en || ' | ' || coalesce(company_en,'') || ' | ' || coalesce(atc_group_ar,'(none)') FROM product WHERE trade_name_en LIKE '%One-Alpha%' OR trade_name_en LIKE '%One Alpha%' LIMIT 5"))
        Log.i(tag, "ATC onealpha_count=" + one("SELECT count(*) FROM product WHERE trade_name_en LIKE '%One-Alpha%' OR trade_name_en LIKE '%One Alpha%' OR trade_name_ar LIKE '%وان%'"))
    }
}
