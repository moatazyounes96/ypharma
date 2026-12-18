package com.younes.pharmadex.ui.screens2

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The leaflet-directions block may only appear under a product when the dosage section's own source
 * text names that product. These cases are the real source strings from the details project, plus
 * the failure the guard exists for: another brand's leaflet sitting on this medicine's row.
 */
class DoseLabelGuardTest {

    @Test fun namesTheProductInAFreeTextSource() {
        assertTrue(
            sourceNamesProduct(
                "DailyMed Benadryl Extra Strength Itch Stopping Cream label",
                "Benadryl Extra Strength Itch Stopping Cream",
                null
            )
        )
    }

    @Test fun hidesWhenTheSourceNamesAnotherBrand() {
        assertFalse(
            sourceNamesProduct(
                "DailyMed Benadryl Extra Strength Itch Stopping Cream label",
                "Keppra",
                null
            )
        )
    }

    @Test fun hidesWhenTheSourceNamesNoBrandAtAll() {
        assertFalse(
            sourceNamesProduct(
                "Dapagliflozin and Metformin HCl Extended-Release Tablets DailyMed label",
                "Xigduo XR",
                null
            )
        )
    }

    @Test fun toleratesATruncatedTradeName() {
        assertTrue(sourceNamesProduct("EDA leaflet: Declophen Plu 75 mg/3 ml ampoule", "Declophen Plus", null))
    }

    @Test fun ignoresCasePunctuationAndSpacing() {
        assertTrue(sourceNamesProduct("MERCK  NEUROBION, SmPC 2017", "Neurobion", null))
        assertTrue(sourceNamesProduct("merck neurobion smpc 2017", "Neurobion", null))
    }

    @Test fun matchesTheArabicTradeNameToo() {
        assertTrue(sourceNamesProduct("نشرة دواء نيوروبيون", "Neurobion", "نيوروبيون"))
    }

    @Test fun emptySourceNeverMatches() {
        assertFalse(sourceNamesProduct("", "Keppra", null))
        assertFalse(sourceNamesProduct("   ", "Keppra", null))
    }

    @Test fun aVeryShortSingleWordNameProvesNothing() {
        assertFalse(sourceNamesProduct("Some leaflet text", "AB", null))
    }
}
