package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.displayNameWithoutStrength
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * His rule, 23 Dec 2026: "I do not want the name to carry the strength at all". The card prints the
 * name without the dose and the strength badge beside it, so the same numbers are never read twice.
 * The stored name is untouched; this is what the card draws.
 */
class DisplayNameStrengthTest {

    @Test
    fun theFourProductsFromHisScreenshotLoseTheirStrength() {
        // The cards he sent at 21:37, one after another.
        assertEquals("اوجماسيلين", displayNameWithoutStrength("اوجماسيلين 642.9 مجم / 5 مل"))
        assertEquals("اوجماسيلين", displayNameWithoutStrength("اوجماسيلين 400 مجم / 5 مل"))
        assertEquals("اوجماسيلين معلق", displayNameWithoutStrength("اوجماسيلين 75/400 مجم/5 مل معلق"))
        assertEquals("اوجمنتين", displayNameWithoutStrength("اوجمنتين 312.5 مجم / 5 مل"))
    }

    @Test
    fun theStrengthIsGoneEvenWhenTheNameCarriesTwoOfThem() {
        // His own example: the dose in the name and the bottle size in brackets, plus the strength
        // again at the end.
        assertEquals(
            "Zithromax suspension",
            displayNameWithoutStrength("Zithromax 600 mg (15 ml) suspension 200 mg/5 ml"),
        )
        assertEquals("Augmentin", displayNameWithoutStrength("Augmentin 1 g / 125 mg"))
        assertEquals("Panadol", displayNameWithoutStrength("Panadol 500 mg"))
        assertEquals("Insulin", displayNameWithoutStrength("Insulin 100 IU/ml"))
        assertEquals("NEUPOGEN", displayNameWithoutStrength("NEUPOGEN 30 MIU (0.6mg/ml)"))
        assertEquals("Iva Fos EC", displayNameWithoutStrength("Iva Fos 24% EC"))
    }

    @Test
    fun numbersThatAreNotADoseStay() {
        // B12 is the vitamin, not 12 of anything; Q10 is the brand's own number; 56/514 is a
        // catalogue number with no unit beside it.
        assertEquals("Vitamin B12", displayNameWithoutStrength("Vitamin B12 1000 mcg"))
        assertEquals("Co Q10", displayNameWithoutStrength("Co Q10 100 mg"))
        assertEquals("Vitamin D3", displayNameWithoutStrength("Vitamin D3 50000 IU"))
        assertEquals(
            "Canpol Babies baby cup 56/514, training cup",
            displayNameWithoutStrength("Canpol Babies baby cup 56/514 (320 ml, training cup)"),
        )
        // A name with no dose at all comes back exactly as it was.
        assertEquals("هيكار جل ( ليمون )", displayNameWithoutStrength("هيكار جل ( ليمون )"))
        assertEquals("Dimicap Sunscreen Cream SPF 50+", displayNameWithoutStrength("Dimicap Sunscreen Cream SPF 50+"))
    }

    @Test
    fun aNameThatWouldEmptyOutIsKeptWhole() {
        assertEquals("500 mg", displayNameWithoutStrength("500 mg"))
        assertEquals("", displayNameWithoutStrength(""))
        assertEquals("", displayNameWithoutStrength(null))
    }
}
