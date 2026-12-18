package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.ArNum
import com.younes.pharmadex.ui.screens2.localizeDose
import com.younes.pharmadex.ui.screens2.priceLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One number system, and it is Western.
 *
 * Moa, 2026-12-11: the Arabic screen printed Latin digits in one line and Arabic-Indic in the next
 * ("18 kg" beside "٤٥٧ مجم/٥ مل"). The fix at the time made every formatter emit Arabic-Indic in
 * Arabic. On 2026-12-10 he had already said the opposite in his own words, "خلي كله 1235", and on
 * 2026-12-12 that was confirmed as the rule app-wide: numerals are Western in both languages.
 *
 * This test used to assert the Arabic-Indic rule, which is the strongest evidence that the rule was
 * deliberate and the reason it has to be told when the convention changes. It now asserts the
 * opposite, so a screen that starts converting digits again is caught here.
 */
class ArabicNumeralsTest {

    private val latinDigit = Regex("[0-9]")

    private val arabicIndicDigit = Regex("[\u0660-\u0669]")

    @Test
    fun digitsStayWesternInBothLanguages() {
        assertEquals("18", ArNum.digits("18", true))
        assertEquals("18", ArNum.digits("18", false))
        assertEquals("457", ArNum.digits("457", true))
        assertEquals("-22%", ArNum.digits("-22%", true))
        assertEquals("-22%", ArNum.digits("-22%", false))
    }

    @Test
    fun measurementUnitsAreArabicWords() {
        assertEquals("كجم", ArNum.unit("kg", true))
        assertEquals("مل", ArNum.unit("mL", true))
        assertEquals("مجم", ArNum.unit("mg", true))
        assertEquals("جم", ArNum.unit("g", true))
        assertEquals("kg", ArNum.unit("kg", false))
        assertEquals("mL", ArNum.unit("mL", false))
    }

    @Test
    fun aPriceInArabicKeepsWesternDigits() {
        val ar = priceLabel(108.0, true)
        assertTrue(ar, latinDigit.containsMatchIn(ar))
        assertTrue(ar, ar.contains("108"))
        assertTrue(ar, ar.contains("ج.م"))
        assertFalse("an Arabic-Indic digit survived: $ar", arabicIndicDigit.containsMatchIn(ar))
    }

    @Test
    fun strengthTextKeepsItsUnitWordsAndWesternDigits() {
        val ar = localizeDose("1000 mg / 5 ml")
        assertTrue(ar, ar.contains("مجم"))
        assertTrue(ar, ar.contains("1000"))
        assertFalse("an Arabic-Indic digit survived: $ar", arabicIndicDigit.containsMatchIn(ar))
        assertTrue("Arabic strength must use RLI, not LRI: $ar", ar.contains("\u2067"))
        assertFalse("Arabic strength must not wrap Arabic units in LRI: $ar", ar.contains("\u2066"))
    }

    @Test
    fun arabicMeasuresUseRightToLeftIsolateAndEnglishUsesLeftToRight() {
        val arMeasure = ArNum.measure("500", "mg", true)
        assertTrue(arMeasure, arMeasure.startsWith("\u2067") && arMeasure.endsWith("\u2069"))
        val enMeasure = ArNum.measure("500", "mg", false)
        assertTrue(enMeasure, enMeasure.startsWith("\u2066") && enMeasure.endsWith("\u2069"))
    }

    /** The opt-out that kept the Arabic medicine card on Latin digits must not come back. */
    @Test
    fun noScreenOptsOutOfArabicDigits() {
        val root = java.io.File("src/main/java/com/younes/pharmadex/ui/screens2")
        assertTrue("source dir not found at ${root.absolutePath}", root.isDirectory)
        val offenders = root.listFiles { f -> f.extension == "kt" }!!
            .filter { it.readText().contains("arabicDigits = false") }
            .map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }
}
