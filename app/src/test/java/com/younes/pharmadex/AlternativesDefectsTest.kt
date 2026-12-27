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
 * The alternatives defects the owner found reading the code and running the query himself
 * (27 Dec 2026), one test each.
 *
 * The ones proved through altPage are proved against code that exists at 8e182b1, so this file fails
 * on the old code for the reason he described and passes on the new one. The basis-flag test is the
 * exception and says so where it stands: that inversion lived inside the screen's own state
 * assignment, and before the fix there was no function a test could call.
 *
 * The fixture declares company_id TEXT, as the pack does. [theReferencesOwnPackIsExcludedEvenWhenCompanyIdIsAnInteger]
 * then declares it INTEGER and asserts the same answer, because the self clause must not depend on a
 * declaration it does not control.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AlternativesDefectsTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).delete()
    }

    /**
     * A small but complete catalogue: department, dosage_form and the product columns
     * StaticCatalog.rowFor reads, plus the ingredient table the substance key needs.
     */
    private fun installCatalogue(companyColumn: String = "TEXT") {
        val f = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE department (department_id INTEGER PRIMARY KEY, code TEXT, is_drug INTEGER)")
            db.execSQL("INSERT INTO department VALUES (1, 'drugs', 1)")
            db.execSQL("CREATE TABLE dosage_form (dosage_form_id INTEGER PRIMARY KEY, name_en TEXT, name_ar TEXT)")
            db.execSQL("INSERT INTO dosage_form VALUES (1, 'Tablet', 'أقراص')")
            db.execSQL(
                """CREATE TABLE product (
                    pd_med TEXT PRIMARY KEY, trade_name_en TEXT, trade_name_ar TEXT, name_key TEXT,
                    name_key_ar TEXT, company_id $companyColumn, atc_code TEXT, strength_display TEXT,
                    dosage_form_std_en TEXT, dosage_form_std_ar TEXT, dosage_form_id INTEGER,
                    route_std_en TEXT, department_id INTEGER, atc_group_en TEXT, atc_group_ar TEXT,
                    legacy_row_id INTEGER
                )""",
            )
            db.execSQL("CREATE TABLE product_ingredient (pd_med TEXT, pd_ing TEXT)")
            db.execSQL("CREATE TABLE ingredient (pd_ing TEXT, inn_name TEXT)")
            fun ingredientName(code: String, inn: String) {
                db.execSQL("INSERT INTO ingredient VALUES (?, ?)", arrayOf(code, inn))
            }
            ingredientName("PARA", "Paracetamol")
            ingredientName("PARA_HCL", "Paracetamol hydrochloride")
            ingredientName("CODEINE", "Codeine phosphate")
            ingredientName("PSEUDO", "Pseudoephedrine hydrochloride")
            ingredientName("IBU", "Ibuprofen")
            fun product(id: String, name: String, company: String, atc: String?, strength: String?, route: String = "oral") {
                db.execSQL(
                    "INSERT INTO product (pd_med, trade_name_en, name_key, company_id, atc_code, " +
                        "strength_display, dosage_form_std_en, dosage_form_id, route_std_en, department_id) " +
                        "VALUES (?, ?, ?, ?, ?, ?, 'Tablet', 1, ?, 1)",
                    arrayOf(id, name, name.lowercase(), company, atc, strength, route),
                )
            }
            fun ingredient(product: String, ing: String) {
                db.execSQL("INSERT INTO product_ingredient VALUES (?, ?)", arrayOf(product, ing))
            }
            product("P1", "Panadol", "7", "N02BE01", "500 mg")
            product("P2", "Panadol Extra", "7", "N02BE51", "500 mg + 8 mg")
            product("P3", "Panadol Cold", "9", "N02BE51", "500 mg + 30 mg")
            product("P4", "Adol", "12", "N02BE01", "500 mg")
            // The reference's own pack: same trade name at the same company. Never an alternative.
            product("P5", "Panadol", "7", "N02BE01", "500 mg")
            // The same substance under its salt, with a different pack code: still the same medicine.
            product("P6", "Panadol Salt", "14", "N02BE01", "500 mg")
            // Another substance in the same ATC 3 group, same form, same route, same strength.
            product("P7", "Brufen", "20", "N02BE01", "500 mg")
            // Neither an ingredient nor a code: the other sentence the screen prints.
            product("P9", "Blank", "3", null, null)
            ingredient("P1", "PARA")
            ingredient("P2", "PARA"); ingredient("P2", "CODEINE")
            ingredient("P3", "PARA"); ingredient("P3", "PSEUDO")
            ingredient("P4", "PARA")
            ingredient("P5", "PARA")
            ingredient("P6", "PARA_HCL")
            ingredient("P7", "IBU")
        }
        DeviceDb.close()
    }

    private fun page(cls: LocalDetail.AltClass, id: String = "P1", limit: Int = 60, sort: LocalDetail.AltSort = LocalDetail.AltSort.CLOSEST) =
        LocalDetail.altPage(ctx, id, "drugs", cls, sort, limit)!!

    // 1. The composition bucket holds the same set of ingredients, never a superset of them.
    @Test
    fun theSameCompositionIsNeverASupersetOfIt() {
        installCatalogue()
        assertEquals(
            "Adol and the salt variant share paracetamol's own single ingredient; the codeine and " +
                "pseudoephedrine combinations and the reference's own pack must not be here",
            listOf("P4", "P6"),
            page(LocalDetail.AltClass.COMBINATION).rows.map { it.productId },
        )
    }

    // The same substance under a different salt is the same medicine, not a different one.
    @Test
    fun aDifferentSaltOfTheSameSubstanceIsTheSameComposition() {
        installCatalogue()
        assertTrue(
            "P6 is paracetamol hydrochloride: the same substance under another pack code",
            page(LocalDetail.AltClass.COMBINATION).rows.any { it.productId == "P6" },
        )
        assertTrue(
            "and it is a substance match too",
            page(LocalDetail.AltClass.SUBSTANCE).rows.any { it.productId == "P6" },
        )
    }

    // 2. "No basis" is the negation of having one.
    @Test
    fun aProductWithABasisIsNotToldItHasNone() {
        installCatalogue()
        val withBasis = LocalDetail.altOutcome(
            ctx, "P1", "drugs", LocalDetail.AltClass.COMBINATION, LocalDetail.AltSort.CLOSEST,
        )
        assertNotNull("the page is read, not failed", withBasis.page)
        assertFalse("the read did not fail", withBasis.failed)
        assertFalse("P1 has an ingredient and a code, so it has a basis", withBasis.noBasis)
    }

    @Test
    fun aProductWithNoIngredientAndNoCodeHasNoBasis() {
        installCatalogue()
        val none = LocalDetail.altOutcome(
            ctx, "P9", "drugs", LocalDetail.AltClass.COMBINATION, LocalDetail.AltSort.CLOSEST,
        )
        assertTrue("P9 has neither an ingredient nor a code", none.noBasis)
    }

    // 3. The list is ordered before it is cut, so "first" is the first of the whole set.
    @Test
    fun theListIsOrderedBeforeItIsCut() {
        installCatalogue()
        // Peers in one ATC5 group, inserted in reverse alphabetical order: a statement that takes two
        // rows and sorts them afterwards returns the two that were read first, not the first names.
        val db = SQLiteDatabase.openOrCreateDatabase(File(ctx.filesDir, DeviceDb.Part.Medicines.dbName), null)
        listOf("E", "D", "C", "B", "A").forEach { letter ->
            db.execSQL(
                "INSERT INTO product (pd_med, trade_name_en, name_key, company_id, atc_code, " +
                    "strength_display, dosage_form_std_en, dosage_form_id, route_std_en, department_id) " +
                    "VALUES (?, ?, ?, '20', 'N02BE01', '500 mg', 'Tablet', 1, 'oral', 1)",
                arrayOf("Q$letter", "Peer $letter", "peer $letter"),
            )
        }
        db.close()
        DeviceDb.close()
        assertEquals(
            "the two alphabetically first peers of the whole group, not the two that were read first",
            listOf("Adol", "Brufen"),
            page(LocalDetail.AltClass.ATC5, limit = 2, sort = LocalDetail.AltSort.ALPHA).rows.map { it.nameEn },
        )
    }

    // 4. The self clause must not depend on how the pack declared the company column.
    @Test
    fun theReferencesOwnPackIsExcludedEvenWhenCompanyIdIsAnInteger() {
        installCatalogue(companyColumn = "INTEGER")
        assertEquals(
            "the reference's own pack must never be its own alternative, whatever type the company " +
                "column is declared with",
            listOf("P4", "P6"),
            page(LocalDetail.AltClass.COMBINATION).rows.map { it.productId },
        )
    }

    // 5. The strength, form and route classes are this medicine in another pack, not the group.
    @Test
    fun theFormClassDoesNotReachAnotherSubstance() {
        installCatalogue()
        val forms = page(LocalDetail.AltClass.FORM).rows.map { it.productId }
        assertFalse("P7 is ibuprofen: a different substance at the same form is not this medicine", "P7" in forms)
        assertTrue("P6 is the same substance in the same form", "P6" in forms)
        // The therapeutic group keeps its own classification, and there P7 is expected.
        assertTrue("the ATC 3 class still reaches the whole group", "P7" in page(LocalDetail.AltClass.ATC3).rows.map { it.productId })
    }

    // 6. The badge can appear, and only on the peer it is a claim about.
    @Test
    fun theBadgeAppearsOnlyOnTheSameMedicineFromAnotherMaker() {
        installCatalogue()
        val rows = page(LocalDetail.AltClass.COMBINATION).rows.associateBy { it.productId }
        assertEquals("P4 is the same strength, form and route from another maker", true, rows["P4"]?.badge)
        assertEquals("P6 is the same medicine under its salt, another maker", true, rows["P6"]?.badge)
        // A peer from the reference's own company is not a saving on it.
        assertFalse("the reference's own pack is never listed", rows.containsKey("P5"))
    }
}
