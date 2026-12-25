package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.OfflineBundle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Regression for medicines pack 2026121811: the shared catalogue SQL must work without UUID columns. */
@RunWith(AndroidJUnit4::class)
class CatalogueSqlSchemaTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("ATTACH DATABASE ':memory:' AS prices")
        db.execSQL("CREATE TABLE product (pd_med TEXT PRIMARY KEY, trade_name_en TEXT, trade_name_ar TEXT, name_key TEXT, name_key_ar TEXT, strength_display TEXT, strength_value REAL, strength_unit TEXT, dosage_form_std_en TEXT, dosage_form_std_ar TEXT, company_id TEXT, atc_code TEXT, department_id INTEGER, dosage_form_id INTEGER)")
        db.execSQL("CREATE TABLE department (department_id INTEGER PRIMARY KEY, code TEXT)")
        db.execSQL("CREATE TABLE dosage_form (dosage_form_id INTEGER PRIMARY KEY, name_en TEXT, name_ar TEXT, code TEXT)")
        db.execSQL("CREATE TABLE company (company_id TEXT PRIMARY KEY, name_en TEXT, name_ar TEXT)")
        db.execSQL("CREATE TABLE product_ingredient (pd_med TEXT, pd_ing TEXT)")
        db.execSQL("CREATE TABLE ingredient (pd_ing TEXT PRIMARY KEY, inn_name TEXT, inn_name_ar TEXT)")
        db.execSQL("CREATE TABLE product_identifier (pd_med TEXT, scheme TEXT, value TEXT)")
        db.execSQL("CREATE TABLE prices.product_price_summary (pd_med TEXT, price_from_egp REAL)")
        db.execSQL("CREATE TABLE prices.product_pack_price (pd_med TEXT, is_current INTEGER, price_egp REAL, pack_description_en TEXT, pack_description_ar TEXT)")

        db.execSQL("INSERT INTO department VALUES (1, 'drugs')")
        db.execSQL("INSERT INTO dosage_form VALUES (1, 'Tablet', 'قرص', 'TAB')")
        db.execSQL("INSERT INTO company VALUES ('c1', 'Minapharm', 'مينافارم')")
        db.execSQL("INSERT INTO product VALUES ('PD-BIO-00001', 'Paracetamol 500', 'باراسيتامول 500', 'paracetamol 500', 'باراسيتامول 500', '500 mg', 500.0, 'mg', 'Tablet', 'قرص', 'c1', 'N02BE01', 1, 1)")
        db.execSQL("INSERT INTO ingredient VALUES ('PD-ING-1', 'Paracetamol', 'باراسيتامول')")
        db.execSQL("INSERT INTO product_ingredient VALUES ('PD-BIO-00001', 'PD-ING-1')")
        db.execSQL("INSERT INTO product_identifier VALUES ('PD-BIO-00001', 'legacy_row_id', '4242')")
        db.execSQL("INSERT INTO prices.product_price_summary VALUES ('PD-BIO-00001', 18.0)")
        db.execSQL("INSERT INTO prices.product_pack_price VALUES ('PD-BIO-00001', 1, 18.0, '10 tablets', '10 أقراص')")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun theProjectionRunsOnTheCurrentSchemaAndFindsTheProduct() {
        val sql = OfflineBundle.catalogueSqlForTest()
            .replace("/*WHERE*/", "WHERE (p.name_key LIKE ? ESCAPE '\\')")
            .replace("/*LIMIT*/", "LIMIT 10")
        db.rawQuery(sql, arrayOf("para%")).use { c ->
            assertEquals("one row for para", 1, c.count)
            c.moveToNext()
            // The projection leads with the product's code, then the legacy row number.
            assertEquals("PD-BIO-00001", c.getString(0))
            assertEquals("the legacy row number comes from product_identifier", 4242L, c.getLong(1))
            assertEquals("Paracetamol 500", c.getString(3))
        }
    }
}
