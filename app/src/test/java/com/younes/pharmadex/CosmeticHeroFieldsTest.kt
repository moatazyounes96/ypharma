package com.younes.pharmadex

import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.screens2.cosmeticHeroFields
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmeticHeroFieldsTest {
    private val cosmetic = PackageDetail(
        category = "cosmetics",
        rowNo = 0,
        tradeNameEn = "Daily Care Lotion 500 ml",
        nameStrengthEn = "250 ml",
        compositionTextEn = "This is not an ingredient row",
    )

    @Test fun shownPriceAndDescriptionComeFromSelectedPackNotName() {
        val priced = cosmetic.copy(priceEgp = 240.5, displayPackDescriptionEn = "150 ml", displayPackDescriptionAr = "150 مل")
        val en = cosmeticHeroFields(priced, false)
        assertEquals("240.5", en.priceNumber)
        assertEquals("150 ml", en.packDescription)
        assertEquals("150 مل", cosmeticHeroFields(priced, true).packDescription)
        assertNull(cosmeticHeroFields(priced.copy(displayPackDescriptionAr = " "), true).packDescription)
    }

    @Test fun missingPackIsNotInferredAndUnpricedPackHasNoPriceBadge() {
        assertNull(cosmeticHeroFields(cosmetic, false).packDescription)
        val unpriced = cosmeticHeroFields(cosmetic.copy(displayPackDescriptionEn = "150 ml"), false)
        assertNull(unpriced.priceNumber)
        assertEquals("150 ml", unpriced.packDescription)
    }

    @Test fun onlyRecordedIngredientNamesAreUsed() {
        assertTrue(cosmeticHeroFields(cosmetic, false).ingredients.isEmpty())
        val named = cosmetic.copy(activeIngredientEn = "Glycerin | Panthenol", activeIngredientAr = "جلسرين | بانثينول")
        assertEquals(listOf("Glycerin", "Panthenol"), cosmeticHeroFields(named, false).ingredients)
        assertEquals(listOf("جلسرين", "بانثينول"), cosmeticHeroFields(named, true).ingredients)
    }
}
