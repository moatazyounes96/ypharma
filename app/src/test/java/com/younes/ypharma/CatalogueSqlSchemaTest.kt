package com.younes.ypharma

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.ypharma.data.OfflineBundle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * His IMG_2662: the interactions picker answered "No matches for para" while the catalogue held
 * paracetamol. The catalogue projection asked for p.legacy_row_id, a column the current medicines
 * pack does not carry, so every search tier threw and the empty result was drawn as "nothing
 * matched".
 *
 * This runs the real projection against a schema built without that column - the shape the pack
 * actually has - and asserts it returns the product. Against the old SQL this test throws.
 */
@RunWith(AndroidJUnit4::class)
class CatalogueSqlSchemaTest {

    private lateinit var db: SQLiteDatabase

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("ATTACH DATABASE ':memory:' AS prices")
        db.execSQL("CREATE TABLE product (product_id TEXT PRIMARY KEY, yp_med TEXT, trade_name_en TEXT, trade_name_ar TEXT, name_key TEXT, name_key_ar TEXT, strength_display TEXT, dosage_form_std_en TEXT, dosage_form_std_ar TEXT, company_id TEXT, atc_code TEXT, department_id INTEGER, dosage_form_id INTEGER)")
        db.execSQL("CREATE TABLE department (department_id INTEGER PRIMARY KEY, code TEXT)")
        db.execSQL("CREATE TABLE dosage_form (dosage_form_id INTEGER PRIMARY KEY, name_en TEXT, name_ar TEXT, code TEXT)")
        db.execSQL("CREATE TABLE company (company_id TEXT PRIMARY KEY, name_en TEXT, name_ar TEXT)")
        db.execSQL("CREATE TABLE product_ingredient (product_id TEXT, yp_med TEXT, yp_ing TEXT)")
        db.execSQL("CREATE TABLE ingredient (yp_ing TEXT PRIMARY KEY, inn_name TEXT, inn_name_ar TEXT)")
        db.execSQL("CREATE TABLE product_identifier (product_id TEXT, scheme TEXT, value TEXT)")
        db.execSQL("CREATE TABLE prices.product_price_summary (yp_med TEXT, price_from_egp REAL)")
        db.execSQL("CREATE TABLE prices.product_pack_price (yp_med TEXT, is_current INTEGER, price_egp REAL, pack_description_en TEXT, pack_description_ar TEXT)")

        db.execSQL("INSERT INTO department VALUES (1, 'drugs')")
        db.execSQL("INSERT INTO dosage_form VALUES (1, 'Tablet', 'قرص', 'TAB')")
        db.execSQL("INSERT INTO company VALUES ('c1', 'Minapharm', 'مينافارم')")
        db.execSQL("INSERT INTO product VALUES ('p-para', 'YP-BIO-00001', 'Paracetamol 500', 'باراسيتامول 500', 'paracetamol 500', 'باراسيتامول 500', '500 mg', 'Tablet', 'قرص', 'c1', 'N02BE01', 1, 1)")
        db.execSQL("INSERT INTO ingredient VALUES ('YP-ING-1', 'Paracetamol', 'باراسيتامول')")
        db.execSQL("INSERT INTO product_ingredient VALUES ('p-para', 'YP-BIO-00001', 'YP-ING-1')")
        db.execSQL("INSERT INTO product_identifier VALUES ('p-para', 'legacy_row_id', '4242')")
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
            assertEquals("YP-BIO-00001", c.getString(0))
            assertEquals("the legacy row number comes from product_identifier", 4242L, c.getLong(1))
            assertEquals("Paracetamol 500", c.getString(3))
        }
    }
}
