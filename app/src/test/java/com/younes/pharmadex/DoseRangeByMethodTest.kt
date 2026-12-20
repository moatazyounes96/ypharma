package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.EngineRange
import com.younes.pharmadex.ui.screens2.engOutOfRange
import com.younes.pharmadex.ui.screens2.engRangeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The allowed range beside a field belongs to the method that was chosen (main, 19 Dec 2026):
 * in "by age" the screen speaks about age only, in "by weight" about weight only, and a number the
 * method does not ask for can never put the screen in the out-of-range state.
 */
class DoseRangeByMethodTest {

    private val range = EngineRange(
        ageMinMonths = 0.0,
        ageMaxMonths = 144.0,
        weightMinKg = 21.8,
        weightMaxKg = 27.2,
    )

    @Test
    fun ageModeShowsAgeOnly() {
        val text = engRangeText(range, arabic = false, showAge = true, showWeight = false)
        assertEquals("age 0 mo to 12 yr", text)
    }

    @Test
    fun weightModeShowsWeightOnly() {
        val text = engRangeText(range, arabic = false, showAge = false, showWeight = true)
        assertEquals("weight 21.8–27.2 kg", text)
    }

    @Test
    fun ageInsideTheBandIsNotOutOfRangeEvenWhenWeightIsOutside() {
        // Parol by age: 7.67 years is inside 0–12 years, and the weight band belongs to another method.
        assertFalse(engOutOfRange(range, ageMonths = 92.0, weightKg = null))
    }

    @Test
    fun ageOutsideTheBandIsOutOfRange() {
        assertTrue(engOutOfRange(range, ageMonths = 200.0, weightKg = null))
    }

    @Test
    fun weightOutsideTheBandIsOutOfRange() {
        assertTrue(engOutOfRange(range, ageMonths = null, weightKg = 40.0))
    }

    @Test
    fun weightInsideTheBandIsFine() {
        assertFalse(engOutOfRange(range, ageMonths = null, weightKg = 25.0))
    }

    @Test
    fun emptyRangeSaysNothing() {
        assertNull(engRangeText(null, arabic = false))
        assertFalse(engOutOfRange(null, ageMonths = 10.0, weightKg = 10.0))
    }
}
