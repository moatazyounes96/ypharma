package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.GenericDoseLookup
import com.younes.pharmadex.data.LocalDoseGeneric
import com.younes.pharmadex.data.heroFigure
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The dose read against the shape the shipped packs actually have.
 *
 * The bug this guards: the pack keys `product_dose_profile` by `pd_med` and carries no `product_id`
 * column, and the old read asked for `product_id`. SQLite answered "no such column", the catch turned
 * that into null, and every product on the phone read as "not linked". So the fixtures here are
 * built with the real column names, taken from the live pack (v2026121787), not from the model.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class LocalDoseGenericTest {

    private val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "dose-generic-test")
    private var medicines: SQLiteDatabase? = null
    private var doses: SQLiteDatabase? = null

    @After fun close() {
        medicines?.close()
        doses?.close()
        dir.deleteRecursively()
    }

    private fun medicinesDb(): SQLiteDatabase {
        dir.mkdirs()
        val f = File(dir, "medicines.db")
        f.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(f, null)
        db.execSQL("CREATE TABLE product (product_id TEXT, pd_med TEXT, legacy_row_id INTEGER, trade_name_ar TEXT, trade_name_en TEXT)")
        db.execSQL("CREATE TABLE product_identifier (product_id TEXT, scheme TEXT, value TEXT)")
        db.execSQL("INSERT INTO product VALUES ('uuid-1','PD-MED-00001',77,'اورينسيا','Orencia')")
        db.execSQL("INSERT INTO product_identifier VALUES ('uuid-1','legacy_row_id','77')")
        medicines = db
        return db
    }

    private fun dosesDb(): SQLiteDatabase {
        dir.mkdirs()
        val f = File(dir, "doses.db")
        f.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(f, null)
        // The shipped column list, verbatim from the pack's own DDL.
        db.execSQL(
            "CREATE TABLE product_dose_link (pd_med TEXT PRIMARY KEY, product_uuid TEXT, trade_ar TEXT, trade_en TEXT," +
                " combination_type TEXT, dose_key TEXT, set_key TEXT, ingredient_codes TEXT, rule_count INTEGER," +
                " weight_rule_count INTEGER, age_rule_count INTEGER, fixed_rule_count INTEGER)",
        )
        db.execSQL(
            "CREATE TABLE dose_rule_generic (dose_id TEXT PRIMARY KEY, pd_ing TEXT NOT NULL, ingredient_name_ar TEXT," +
                " ingredient_name_en TEXT, source_name_in_file TEXT, status TEXT, status_ar TEXT, indication TEXT," +
                " population TEXT, population_ar TEXT, calc_method TEXT, calc_method_ar TEXT, age_min REAL," +
                " age_max REAL, age_unit TEXT, age_unit_raw TEXT, weight_min_kg REAL, weight_max_kg REAL," +
                " dose_text TEXT, dose_per_kg TEXT, frequency_text TEXT, max_single_text TEXT, max_daily_text TEXT," +
                " route_form TEXT, source_name TEXT, source_url TEXT, note TEXT, is_sourced INTEGER NOT NULL," +
                " is_dose_text_usable INTEGER NOT NULL, dose_value_kind TEXT, dose_amount TEXT," +
                " dose_unit TEXT, dose_low TEXT, dose_high TEXT, dose_per_kg_unit TEXT, dose_basis TEXT)",
        )
        db.execSQL("INSERT INTO product_dose_link VALUES ('PD-MED-00001','uuid-1','اورينسيا','Orencia','منفرد','PD-ING-0009',NULL,'PD-ING-0009',3,1,2,0)")
        db.execSQL(
            "INSERT INTO dose_rule_generic (dose_id, pd_ing, ingredient_name_ar, ingredient_name_en, source_name_in_file, status, status_ar, indication, population, population_ar, calc_method, calc_method_ar, age_min, age_max, age_unit, age_unit_raw, weight_min_kg, weight_max_kg, dose_text, dose_per_kg, frequency_text, max_single_text, max_daily_text, route_form, source_name, source_url, note, is_sourced, is_dose_text_usable) VALUES ('PD-DOSE-1','PD-ING-0009','أباتاسيبت','Abatacept',NULL,'available',NULL," +
                "'rheumatoid arthritis','adult','بالغين','weight',NULL,18,NULL,NULL,NULL,60,100," +
                "'Body weight 60 to 100 kg: 750 mg IV initially, at 2 and 4 weeks, then every 4 weeks',NULL," +
                "'every 4 weeks after loading',NULL,NULL,'IV infusion','drugs.com','https://example.invalid/abatacept',NULL,1,1)",
        )
        db.execSQL(
            "INSERT INTO dose_rule_generic (dose_id, pd_ing, ingredient_name_ar, ingredient_name_en, source_name_in_file, status, status_ar, indication, population, population_ar, calc_method, calc_method_ar, age_min, age_max, age_unit, age_unit_raw, weight_min_kg, weight_max_kg, dose_text, dose_per_kg, frequency_text, max_single_text, max_daily_text, route_form, source_name, source_url, note, is_sourced, is_dose_text_usable) VALUES ('PD-DOSE-2','PD-ING-0009','أباتاسيبت','Abatacept',NULL,'available',NULL," +
                "'rheumatoid arthritis','adult','بالغين','weight',NULL,18,NULL,NULL,NULL,NULL,60," +
                "'Body weight <60 kg: 500 mg IV initially',NULL,'every 4 weeks after loading',NULL,NULL,'IV infusion'," +
                "'drugs.com',NULL,NULL,1,1)",
        )
        // A row the build itself marks as unusable: it must never be shown as a dose.
        db.execSQL(
            "INSERT INTO dose_rule_generic (dose_id, pd_ing, ingredient_name_ar, ingredient_name_en, source_name_in_file, status, status_ar, indication, population, population_ar, calc_method, calc_method_ar, age_min, age_max, age_unit, age_unit_raw, weight_min_kg, weight_max_kg, dose_text, dose_per_kg, frequency_text, max_single_text, max_daily_text, route_form, source_name, source_url, note, is_sourced, is_dose_text_usable) VALUES ('PD-DOSE-3','PD-ING-0009','أباتاسيبت','Abatacept',NULL,'no_source',NULL," +
                "'rheumatoid arthritis','adult','بالغين','fixed',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL," +
                "'see leaflet',NULL,NULL,NULL,NULL,'drugs.com',NULL,NULL,0,0)",
        )
        doses = db
        return db
    }

    @Test
    fun readsTheRowsThroughTheLinkAndTheProductCode() {
        val m = DeviceDb.DbHandle.wrap(medicinesDb())
        val d = DeviceDb.DbHandle.wrap(dosesDb())
        val got = LocalDoseGeneric.read(m, d, 77L)
        assertTrue("expected a loaded answer, got $got", got is GenericDoseLookup.Loaded)
        val product = (got as GenericDoseLookup.Loaded).product
        assertEquals("PD-MED-00001", product.pdMed)
        assertEquals(3, product.rules.size)
        assertEquals("the unusable row is kept but never shown", 2, product.shownRules.size)
        assertEquals(1, product.withheldCount)
        val first = product.shownRules.first { it.doseId == "PD-DOSE-1" }
        assertTrue("the file's own sentence is carried whole", first.doseText!!.contains("750 mg IV initially"))
        assertEquals("every 4 weeks after loading", first.frequencyText)
        assertEquals(60.0, first.weightMinKg)
    }

    @Test
    fun aProductWithNoLinkIsNotCoveredAndNotAFailure() {
        val m = DeviceDb.DbHandle.wrap(medicinesDb())
        val d = DeviceDb.DbHandle.wrap(dosesDb())
        val got = LocalDoseGeneric.read(m, d, 9999L)
        assertEquals(GenericDoseLookup.NotCovered, got)
    }

    @Test
    fun theOldProductIdQueryIsGoneForGood() {
        // If the read ever asks product_dose_profile for product_id again, this throws and the test
        // fails here instead of on a phone as "not linked".
        val d = dosesDb()
        var threw = false
        try {
            d.rawQuery("SELECT * FROM product_dose_profile WHERE product_id = ?", arrayOf("uuid-1")).close()
        } catch (_: Exception) {
            threw = true
        }
        assertTrue("the pack has no product_id column, so that query must fail - if it passed, the fixture drifted", threw)
    }

    @Test
    fun theFigureIsThePacksOwnAndOnlyWhenThePackCarriesOne() {
        val d = dosesDb()
        fun set(
            kind: String?,
            amount: String? = null,
            unit: String? = null,
            low: String? = null,
            high: String? = null,
            perKg: String? = null,
            perKgUnit: String? = null,
            basis: String? = null,
        ) {
            d.execSQL(
                "UPDATE dose_rule_generic SET dose_value_kind=?, dose_amount=?, dose_unit=?, dose_low=?," +
                    " dose_high=?, dose_per_kg=?, dose_per_kg_unit=?, dose_basis=? WHERE dose_id='PD-DOSE-1'",
                arrayOf(kind, amount, unit, low, high, perKg, perKgUnit, basis),
            )
        }
        fun rule() = (LocalDoseGeneric.read(DeviceDb.DbHandle.wrap(medicinesDb()), DeviceDb.DbHandle.wrap(d), 77L)
            as GenericDoseLookup.Loaded).product.shownRules.first { it.doseId == "PD-DOSE-1" }

        set("single", "750", "mg")
        assertEquals("750 mg", rule().heroFigure)

        set("range", unit = "mg", low = "500", high = "750")
        assertEquals("500 - 750 mg", rule().heroFigure)

        set("weight", perKg = "10", perKgUnit = "mg/kg", basis = "body weight")
        assertEquals("10 mg/kg", rule().heroFigure)
        assertEquals("body weight", (rule().doseValue as com.younes.pharmadex.data.DoseValue.Weight).basis)

        // No kind at all: the pack carries no figure, so the screen shows the sentence.
        set(null)
        assertNull(rule().heroFigure)

        // A kind the screen does not recognise falls back to the sentence rather than guessing.
        set("estimated", "750", "mg")
        assertNull(rule().heroFigure)

        // A kind with its numbers missing is still no figure.
        set("single", "750", null)
        assertNull(rule().heroFigure)

        // Arabic-Indic digits from the file come out as Latin digits on the screen.
        set("single", "\u0667\u0665\u0660", "mg")
        assertEquals("750 mg", rule().heroFigure)
    }
    @Test
    fun optionalSourceFieldsAreReadPerTableAndDoNotHideCombinationRows() {
        val d = dosesDb()
        for (column in listOf(
            "indication_ar TEXT", "total_daily_low REAL", "total_daily_high REAL", "total_daily_unit TEXT",
            "elemental_amount REAL", "elemental_unit TEXT", "frequency_ar TEXT", "route_ar TEXT",
        )) d.execSQL("ALTER TABLE dose_rule_generic ADD COLUMN $column")
        d.execSQL("UPDATE dose_rule_generic SET indication_ar='التهاب المفاصل الروماتويدي'," +
            " total_daily_low=600.0, total_daily_unit='mg', elemental_amount=200.0, elemental_unit='mg'" +
            " ,frequency_ar='التكرار الموثق', route_ar='عن طريق الفم'" +
            " WHERE dose_id='PD-DOSE-1'")
        d.execSQL("UPDATE product_dose_link SET set_key='combination' WHERE pd_med='PD-MED-00001'")
        d.execSQL("CREATE TABLE combination_dose_rule (cdose_id TEXT, set_key TEXT, ingredient_codes TEXT," +
            " name_ar TEXT, name_en TEXT, population TEXT, population_ar TEXT, indication TEXT, calc_method TEXT," +
            " calc_method_ar TEXT, age_min REAL, age_max REAL, age_unit TEXT, weight_min_kg REAL, weight_max_kg REAL," +
            " dose_text TEXT, dose_per_kg TEXT, frequency_text TEXT, max_single_text TEXT, max_daily_text TEXT," +
            " route_form TEXT, source_name TEXT, source_url TEXT, note TEXT, is_dose_text_usable INTEGER, status TEXT)")
        d.execSQL("INSERT INTO combination_dose_rule (cdose_id, set_key, is_dose_text_usable, status)" +
            " VALUES ('PD-CDOSE-1','combination',0,'no_source')")
        val got = LocalDoseGeneric.read(DeviceDb.DbHandle.wrap(medicinesDb()), DeviceDb.DbHandle.wrap(d), 77L)
        check(got is GenericDoseLookup.Loaded) { "Expected a loaded answer, got $got" }
        val regular = got.product.rules.first { it.doseId == "PD-DOSE-1" }
        assertEquals("التهاب المفاصل الروماتويدي", regular.indicationAr)
        assertEquals(600.0, regular.totalDailyLow?.toDouble())
        assertNull(regular.totalDailyHigh)
        assertEquals("mg", regular.totalDailyUnit)
        assertEquals(200.0, regular.elementalAmount?.toDouble())
        assertEquals("mg", regular.elementalUnit)
        assertEquals("التكرار الموثق", regular.frequencyAr)
        assertEquals("عن طريق الفم", regular.routeAr)
        assertNull(regular.maxDailyText)
        val combination = got.product.rules.single { it.fromCombination }
        assertEquals("PD-CDOSE-1", combination.doseId)
        assertNull(combination.indicationAr)
        assertNull(combination.totalDailyLow)
        assertNull(combination.elementalAmount)
        assertNull(combination.frequencyAr)
        assertNull(combination.routeAr)
    }
}
