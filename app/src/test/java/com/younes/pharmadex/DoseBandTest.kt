package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.engWithinBand
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The dose calculator's gate, as the owner asked for it on 24 Dec 2026: an age or a weight outside
 * the band the pack records for the medicine cannot be entered at all, rather than refused after the
 * fact. The bounds are the pack's own (age in months, weight in kg); a bound the pack does not state
 * does not restrict anything, and an empty field is not a wrong value.
 */
class DoseBandTest {

    @Test
    fun aValueInsideTheBandIsAccepted() {
        assertTrue(engWithinBand(70.0, 10.0, 100.0))
    }

    @Test
    fun theBoundsThemselvesAreInside() {
        assertTrue(engWithinBand(10.0, 10.0, 100.0))
        assertTrue(engWithinBand(100.0, 10.0, 100.0))
    }

    @Test
    fun aWeightAboveTheBandIsRefused() {
        assertFalse(engWithinBand(101.0, 10.0, 100.0))
    }

    @Test
    fun aWeightBelowTheBandIsRefused() {
        assertFalse(engWithinBand(9.0, 10.0, 100.0))
    }

    @Test
    fun anAgeUnderTheLowerBoundInMonthsIsRefused() {
        // Six months is the floor for this medicine: a four-month-old is outside it.
        assertFalse(engWithinBand(4.0, 6.0, 144.0))
        assertTrue(engWithinBand(6.0, 6.0, 144.0))
    }

    @Test
    fun anAgeAboveTheBandIsRefused() {
        // Twelve years is the ceiling: a thirteen-year-old (156 months) is outside it.
        assertFalse(engWithinBand(156.0, 6.0, 144.0))
    }

    @Test
    fun aBoundThePackDoesNotStateDoesNotRestrict() {
        assertTrue(engWithinBand(500.0, null, null))
        assertTrue(engWithinBand(500.0, 10.0, null))
        assertTrue(engWithinBand(1.0, null, 100.0))
    }

    @Test
    fun anEmptyFieldIsNotAWrongValue() {
        assertTrue(engWithinBand(null, 10.0, 100.0))
    }
}
