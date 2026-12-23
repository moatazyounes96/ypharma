package com.younes.pharmadex

import android.database.MatrixCursor
import com.younes.pharmadex.data.OfflineBundle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The company and the ingredient are two different columns on the card, and the search projection
 * lists co_en/co_ar before ing_en/ing_ar.
 *
 * Reading them by position put them the other way round: every card printed the company where the
 * ingredient belongs, and the logo lookup was handed "Amoxicillin, Clavulanic Acid" for an Augmentin
 * card, found no key in the logo table, and drew no mark (his card, 23 Dec 2026). This is the test
 * that keeps the two apart.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SearchRowMappingTest {

    /** The columns the fetch query selects, in its own order. */
    private val columns = listOf(
        "pd_med", "row_no", "dept", "name_en", "name_ar", "strength", "form_en", "form_ar",
        "co_en", "co_ar", "ing_en", "ing_ar", "price", "pack_size",
    )

    private fun cursor(values: Map<String, Any?>): MatrixCursor {
        val c = MatrixCursor(columns.toTypedArray())
        c.addRow(columns.map { values[it] }.toTypedArray())
        return c.also { it.moveToFirst() }
    }

    @Test
    fun theCompanyColumnIsTheCompanyAndTheIngredientColumnIsTheIngredient() {
        val row = OfflineBundle.rowFromIndex(
            cursor(
                mapOf(
                    "pd_med" to "PD-MED-01034",
                    "row_no" to 12L,
                    "dept" to "drugs",
                    "name_en" to "Augmentin",
                    "name_ar" to "أوجمنتين",
                    "strength" to "1 g",
                    "form_en" to "Tablet",
                    "form_ar" to "أقراص",
                    "co_en" to "GSK",
                    "co_ar" to "جي إس كيه",
                    "ing_en" to "Amoxicillin, Clavulanic Acid",
                    "ing_ar" to "أموكسيسيلين",
                    "price" to 107.0,
                    "pack_size" to "10 tablets",
                ),
            ),
        )
        assertEquals("GSK", row.companyEn)
        assertEquals("جي إس كيه", row.companyAr)
        assertEquals("Amoxicillin, Clavulanic Acid", row.ingEn)
        assertEquals("أموكسيسيلين", row.ingAr)
        assertEquals("PD-MED-01034", row.productId)
    }

    @Test
    fun anEmptyCompanyStaysEmptyRatherThanTakingTheIngredient() {
        val row = OfflineBundle.rowFromIndex(
            cursor(
                mapOf(
                    "pd_med" to "PD-MED-00001", "row_no" to 1L, "dept" to "drugs",
                    "name_en" to "Something", "co_en" to null, "ing_en" to "Paracetamol",
                ),
            ),
        )
        assertEquals(null, row.companyEn)
        assertEquals("Paracetamol", row.ingEn)
    }
}
