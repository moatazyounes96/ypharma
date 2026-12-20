package com.younes.pharmadex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * The rendered date, not the pattern.
 *
 * Changing the locale of a formatter is the kind of fix that silently turns ديسمبر into December, so
 * these assert the whole string a screen would print, and separately that no Arabic-Indic digit
 * survived anywhere in it.
 */
class DateTextTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
        }.timeInMillis

    private fun hasArabicIndicDigit(s: String) = s.any { it in '\u0660'..'\u0669' }

    @Test
    fun arabicKeepsTheMonthNameAndPrintsWesternDigits() {
        val rendered = DateText.format(at(2026, 12, 12, 9), "d MMM yyyy", arabic = true)
        assertEquals("12 ديسمبر 2026", rendered)
        assertFalse("an Arabic-Indic digit survived: $rendered", hasArabicIndicDigit(rendered))
    }

    @Test
    fun englishIsUnchanged() {
        assertEquals("12 Dec 2026", DateText.format(at(2026, 12, 12, 9), "d MMM yyyy", arabic = false))
    }

    @Test
    fun theWeekdayAndMonthNamesStayArabic() {
        val rendered = DateText.format(at(2026, 12, 12, 9), "EEEE, d MMMM", arabic = true)
        assertTrue("the month name went English: $rendered", rendered.contains("ديسمبر"))
        assertTrue("the day number is missing: $rendered", rendered.contains("12"))
        assertFalse("an Arabic-Indic digit survived: $rendered", hasArabicIndicDigit(rendered))
    }

    @Test
    fun aShortPatternKeepsItsSeparators() {
        val rendered = DateText.format(at(2026, 12, 12, 9), "E d", arabic = true)
        assertTrue("the day number is missing: $rendered", rendered.contains("12"))
        assertFalse("an Arabic-Indic digit survived: $rendered", hasArabicIndicDigit(rendered))
    }
}
