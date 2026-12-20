package com.younes.pharmadex

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fixture check itself, tested against a rule that is deliberately wrong.
 *
 * A guard that cannot fail proves nothing, so the shape it exists for has to trip it here. The
 * fixtures are checked in `SweepMatrixShotTest.theFixturesAgreeWithTheirOwnCitations`, where the
 * Robolectric context they are built with is available.
 */
class DoseFixtureConsistencyTest {

    @Test
    fun aPerDayQuoteOnAPerDoseFixtureIsCaught() {
        val bad = SweepMatrixShotTest().amoxRule.copy(
            doseBasis = "per_dose",
            sourceQuote = "The usual dose is 25 mg/kg/day in two divided doses.",
        )
        var tripped = false
        try {
            DoseFixtureCheck.check(bad, "deliberately wrong fixture")
        } catch (e: AssertionError) {
            tripped = true
        }
        assertTrue("the check did not catch a per-day quote on a per-dose fixture", tripped)
    }

    @Test
    fun aPerDoseQuoteOnAPerDayFixtureIsCaught() {
        val bad = SweepMatrixShotTest().amoxRule.copy(
            doseBasis = "per_day",
            sourceQuote = "One 500 mg tablet per dose, every 12 hours.",
        )
        var tripped = false
        try {
            DoseFixtureCheck.check(bad, "deliberately wrong fixture")
        } catch (e: AssertionError) {
            tripped = true
        }
        assertTrue("the check did not catch a per-dose quote on a per-day fixture", tripped)
    }
}
