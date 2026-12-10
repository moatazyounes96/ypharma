package com.younes.ypharma

import com.younes.ypharma.ui.screens2.ArNum
import com.younes.ypharma.ui.screens2.localizeDose
import com.younes.ypharma.ui.screens2.priceLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Moa, 2026-12-11: the Arabic screen printed Latin digits in one line and Arabic-Indic digits in the
 * next ("18 kg" beside "٤٥٧ مجم/٥ مل", "4 محفوظة", "108.00 ج.م"). One number system now, and this test
 * keeps it that way: the formatters the screens draw through emit no Latin digit in Arabic, and no
 * screen may opt out of the Arabic digits again.
 */
class ArabicNumeralsTest {

    private val latinDigit = Regex("[0-9]")

    @Test
    fun digitsAreArabicIndicOnlyWhenArabic() {
        assertEquals("١٨", ArNum.digits("18", true))
        assertEquals("18", ArNum.digits("18", false))
        assertEquals("٤٥٧", ArNum.digits("457", true))
        assertEquals("-٢٢٪", ArNum.digits("-22%", true))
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
    fun priceHasNoLatinDigitInArabic() {
        val ar = priceLabel(108.0, true)
        assertFalse(ar, latinDigit.containsMatchIn(ar))
        assertTrue(ar, ar.contains("ج.م"))
        assertTrue(ar, ar.contains("١٠٨"))
        assertTrue(latinDigit.containsMatchIn(priceLabel(108.0, false)))
    }

    @Test
    fun strengthTextHasNoLatinDigitInArabic() {
        val ar = localizeDose("1000 mg / 5 ml")
        assertFalse(ar, latinDigit.containsMatchIn(ar))
        assertTrue(ar, ar.contains("مجم"))
    }

    /** The opt-out that kept the Arabic medicine card on Latin digits must not come back. */
    @Test
    fun noScreenOptsOutOfArabicDigits() {
        val root = java.io.File("src/main/java/com/younes/ypharma/ui/screens2")
        assertTrue("source dir not found at ${root.absolutePath}", root.isDirectory)
        val offenders = root.listFiles { f -> f.extension == "kt" }!!
            .filter { it.readText().contains("arabicDigits = false") }
            .map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }
}
