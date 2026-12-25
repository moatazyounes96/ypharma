package com.younes.pharmadex

import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.cardStrengthPairs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * His screenshot, 25 Dec 2026: the Tussilar Compound card printed every concentration in one chip.
 * A combination now prints one line per ingredient, in the pack's own order.
 */
class CardStrengthPairsTest {

    private fun row(strength: String?, ingredients: String?) = SearchIdxRow(
        category = "medicine",
        rowNo = 1,
        productId = "PD-MED-04588",
        tradeNameEn = "Tussilar Compound",
        tradeNameAr = "توسيلار",
        sAr = strength,
        ingredientAr = ingredients,
    )

    @Test
    fun `a combination pairs each ingredient with its own strength`() {
        val pairs = cardStrengthPairs(
            row(
                "80 mg/100 ml + 125 mg/100 ml + 150 mg/100 ml + 1000 mg/100 ml",
                "كلورفينيرامين، ديكستروميثورفان، إيفيدرين، جوايفينيسين",
            ),
            arabic = true,
        )
        assertEquals(4, pairs?.size)
        assertEquals("كلورفينيرامين" to "80 mg/100 ml", pairs?.get(0))
        assertEquals("جوايفينيسين" to "1000 mg/100 ml", pairs?.get(3))
    }

    @Test
    fun `a single strength is left to the badge it already had`() {
        assertNull(cardStrengthPairs(row("10 mg/ml", "ديكستروميثورفان"), arabic = true))
    }

    @Test
    fun `counts that do not line up keep the single string`() {
        assertNull(
            cardStrengthPairs(
                row("80 mg/100 ml + 125 mg/100 ml", "كلورفينيرامين، ديكستروميثورفان، إيفيدرين"),
                arabic = true,
            )
        )
    }
}
