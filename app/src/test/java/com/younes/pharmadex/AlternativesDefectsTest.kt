package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LocalDetail
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The two alternatives defects the owner found by reading the code and running the query himself
 * (27 Dec 2026). Both failed before their fix:
 *
 * 1. "Same composition" counted only the ingredient rows that matched the reference, so a product
 *    that contained the reference's ingredient and more - paracetamol + codeine for paracetamol -
 *    counted as the same composition, and it led the list.
 * 2. "No basis to compare" was the negation of what it should be: the screen was told a product had
 *    a basis when it had none, and told it had none when it had one.
 *
 * The third defect of the three (the list was cut before it was ordered) is proved by its own test
 * once the catalogue fixture exists; it needs the full product join, not this small table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AlternativesDefectsTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    /** The exclusion clause altPage passes in: the reference's own packs, and non-drug departments. */
    private val self =
        " AND NOT (COALESCE(p.trade_name_en,'') = ? AND COALESCE(p.company_id,-1) = ?) " +
            " AND p.department_id IN (SELECT department_id FROM department WHERE is_drug = 1) "

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).delete()
    }

    private fun installCatalogue() {
        val f = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL(
                "CREATE TABLE department (department_id INTEGER PRIMARY KEY, code TEXT, is_drug INTEGER)",
            )
            db.execSQL("CREATE TABLE dosage_form (dosage_form_id INTEGER PRIMARY KEY, name_en TEXT, name_ar TEXT)")
            db.execSQL("INSERT INTO dosage_form VALUES (1, 'Tablet', 'أقراص')")
            db.execSQL(
                """CREATE TABLE product (
                    pd_med TEXT PRIMARY KEY, trade_name_en TEXT, trade_name_ar TEXT, name_key TEXT,
                    name_key_ar TEXT, company_id INTEGER, atc_code TEXT, strength_display TEXT,
                    dosage_form_std_en TEXT, dosage_form_std_ar TEXT, dosage_form_id INTEGER,
                    route_std_en TEXT, department_id INTEGER, atc_group_en TEXT, atc_group_ar TEXT,
                    legacy_row_id INTEGER
                )""",
            )
            db.execSQL("CREATE TABLE product_ingredient (pd_med TEXT, pd_ing TEXT)")
            db.execSQL("INSERT INTO department VALUES (1, 'drugs', 1)")
            fun product(id: String, name: String, company: Int, atc: String?, strength: String?) {
                db.execSQL(
                    "INSERT INTO product (pd_med, trade_name_en, name_key, company_id, atc_code, " +
                        "strength_display, dosage_form_std_en, dosage_form_id, route_std_en, department_id) " +
                        "VALUES (?, ?, ?, ?, ?, ?, 'Tablet', 1, 'oral', 1)",
                    arrayOf(id, name, name.lowercase(), company, atc, strength),
                )
            }
            product("P1", "Panadol", 7, "N02BE01", "500 mg")
            product("P2", "Panadol Extra", 7, "N02BE51", "500 mg + 8 mg")
            product("P3", "Panadol Cold", 9, "N02BE51", "500 mg + 30 mg")
            product("P4", "Adol", 12, "N02BE01", "500 mg")
            product("P5", "Panadol", 7, "N02BE01", "500 mg")
            // A product with neither an ingredient nor a code: the other sentence the screen prints.
            product("P9", "Blank", 3, null, null)
            fun ingredient(product: String, ing: String) {
                db.execSQL("INSERT INTO product_ingredient VALUES (?, ?)", arrayOf(product, ing))
            }
            ingredient("P1", "PARACETAMOL")
            ingredient("P2", "PARACETAMOL")
            ingredient("P2", "CODEINE")
            ingredient("P3", "PARACETAMOL")
            ingredient("P3", "PSEUDOEPHEDRINE")
            ingredient("P4", "PARACETAMOL")
            ingredient("P5", "PARACETAMOL")
        }
        DeviceDb.close()
    }

    // 1. The composition bucket holds the same set of ingredients, never a superset of them.
    @Test
    fun theSameCompositionIsNeverASupersetOfIt() {
        installCatalogue()
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)!!
        val q = LocalDetail.sameCompositionQuery("P1", "Panadol", 7, self)
        val ids = db.rawQuery(q.sql + " ORDER BY p.pd_med", q.args).use { c ->
            buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } }
        }
        assertEquals(
            "only Adol shares paracetamol's own single ingredient; the codeine and pseudoephedrine " +
                "combinations and the reference's own pack must not be here",
            listOf("P4"),
            ids,
        )
    }

    // 2. "No basis" is the negation of having one.
    @Test
    fun aProductWithABasisIsNotToldItHasNone() {
        installCatalogue()
        val withBasis = LocalDetail.altOutcome(ctx, "P1", "drugs", LocalDetail.AltClass.COMBINATION, LocalDetail.AltSort.CLOSEST)
        assertNotNull("the page is read, not failed", withBasis.page)
        assertFalse("the read did not fail", withBasis.failed)
        assertFalse("P1 has an ingredient and a code, so it has a basis", withBasis.noBasis)
    }

    // 3. The list is ordered before it is cut, so "first" is the first of the whole set.
    @Test
    fun theListIsOrderedBeforeItIsCut() {
        installCatalogue()
        // Five peers in one ATC5 group, inserted in reverse alphabetical order: a query that takes
        // two rows and sorts them afterwards returns the two that were read first, not the first two
        // names.
        val db = SQLiteDatabase.openOrCreateDatabase(File(ctx.filesDir, DeviceDb.Part.Medicines.dbName), null)
        listOf("E", "D", "C", "B", "A").forEach { letter ->
            db.execSQL(
                "INSERT INTO product (pd_med, trade_name_en, name_key, company_id, atc_code, " +
                    "strength_display, dosage_form_std_en, dosage_form_id, route_std_en, department_id) " +
                    "VALUES (?, ?, ?, 20, 'N02BE01', '500 mg', 'Tablet', 1, 'oral', 1)",
                arrayOf("Q$letter", "Peer $letter", "peer $letter"),
            )
        }
        db.close()
        DeviceDb.close()
        val page = LocalDetail.altPage(
            ctx, "P1", "drugs", LocalDetail.AltClass.ATC5, LocalDetail.AltSort.ALPHA, limit = 2,
        )!!
        assertEquals(
            "the two alphabetically first peers of the whole group, not the two that were read first",
            listOf("Adol", "Peer A"),
            page.rows.map { it.nameEn },
        )
    }

    @Test
    fun aProductWithNoIngredientAndNoCodeHasNoBasis() {
        installCatalogue()
        val none = LocalDetail.altOutcome(ctx, "P9", "drugs", LocalDetail.AltClass.COMBINATION, LocalDetail.AltSort.CLOSEST)
        assertTrue("P9 has neither an ingredient nor a code", none.noBasis)
    }
}
