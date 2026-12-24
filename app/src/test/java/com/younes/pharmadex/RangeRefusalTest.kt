package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.EngineRange
import com.younes.pharmadex.ui.screens2.engRangeText
import com.younes.pharmadex.ui.screens2.engRefusalText
import com.younes.pharmadex.ui.screens2.engSliderValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's rule of 24 Dec 2026: a weight or age outside the range the pack records keeps what the
 * person typed, and the screen says which field is wrong and what the range is - in Arabic and in
 * English. These two cases are the ones he named.
 */
class RangeRefusalTest {

    /** A run the Arabic line must keep left to right (U+2066 ... U+2069). */
    private fun ltr(text: String) = "\u2066" + text + "\u2069"

    private val band = EngineRange(
        ageMinMonths = 1.0,
        ageMaxMonths = 216.0,
        weightMinKg = 0.0,
        weightMaxKg = 300.0,
    )

    @Test
    fun weightAboveTheBandIsRefusedInArabicAndEnglish() {
        val ar = engRefusalText(band, ageMonths = null, weightKg = 400.0, arabic = true)
        // The band is an isolated left-to-right run, so it cannot mirror to "300–0" (owner, 24 Dec 2026).
        assertEquals("الوزن بره المدى المسجّل " + ltr("0–300") + " كجم", ar)

        val en = engRefusalText(band, ageMonths = null, weightKg = 400.0, arabic = false)
        assertEquals("Weight is outside the recorded range 0–300 kg", en)
    }

    @Test
    fun ageAboveTheBandIsRefusedInArabicAndEnglish() {
        val ar = engRefusalText(band, ageMonths = 500.0, weightKg = null, arabic = true)
        assertTrue(ar!!.startsWith("السن بره المدى المسجّل "))
        assertTrue(ar.contains(ltr("1–216")))

        val en = engRefusalText(band, ageMonths = 500.0, weightKg = null, arabic = false)
        assertEquals("Age is outside the recorded range 1–216 months", en)
    }

    @Test
    fun aValueInsideTheBandSaysNothing() {
        assertNull(engRefusalText(band, ageMonths = null, weightKg = 70.0, arabic = true))
        assertNull(engRefusalText(band, ageMonths = 24.0, weightKg = null, arabic = true))
        // The bounds themselves are inside the band.
        assertNull(engRefusalText(band, ageMonths = null, weightKg = 300.0, arabic = true))
        assertNull(engRefusalText(band, ageMonths = 216.0, weightKg = null, arabic = true))
    }

    @Test
    fun theSliderStopsAtTheMaximum() {
        assertEquals(300f, engSliderValue(400f, 0f, 300f), 0.001f)
        assertEquals(0f, engSliderValue(-5f, 0f, 300f), 0.001f)
        assertEquals(72.5f, engSliderValue(72.5f, 0f, 300f), 0.001f)
        // An empty field parks the thumb at the minimum instead of at zero past the track.
        assertEquals(1f, engSliderValue(null, 1f, 216f), 0.001f)
    }

    @Test
    fun theRangeInArabicKeepsItsOwnLeftToRightOrder() {
        val ar = engRangeText(band, arabic = true)!!
        assertTrue(ar, ar.contains(ltr("0–300")))
        assertTrue(ar, ar.contains(ltr("1 شهر")))
        // English is untouched: no invisible characters where the text already reads correctly.
        val en = engRangeText(band, arabic = false)!!
        assertTrue(en, en.contains("0–300"))
        assertTrue(en, !en.contains("\u2066"))
    }

    @Test
    fun theRefusalIsOneLineThatDoesNotRepeatOrStick() {
        val first = engRefusalText(band, ageMonths = null, weightKg = 400.0, arabic = true)!!
        assertTrue(first, !first.contains("\n"))
        // Changing the weight again says the same single line, and going back inside the band clears it.
        assertEquals(first, engRefusalText(band, ageMonths = null, weightKg = 500.0, arabic = true))
        assertNull(engRefusalText(band, ageMonths = null, weightKg = 70.0, arabic = true))
        assertEquals(first, engRefusalText(band, ageMonths = null, weightKg = 400.0, arabic = true))
    }
}
