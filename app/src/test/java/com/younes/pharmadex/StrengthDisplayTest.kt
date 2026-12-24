package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.sigThree
import com.younes.pharmadex.ui.screens2.totalStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The card's strength, as the owner asked for it on 24 Dec 2026.
 *
 * A percentage prints at most three significant figures and is never rounded away, so the tiny
 * strengths on cosmetic rows stay readable ("0.004%", "0.03%") instead of collapsing to "0%". A
 * dose in mg or ml is left exactly as the pack wrote it: rounding an amount would misstate the
 * product. The owner's own examples are the cases below.
 */
class StrengthDisplayTest {

    @Test
    fun percentagesKeepThreeSignificantFiguresAtMost() {
        assertEquals("0.004", sigThree("0.004"))
        assertEquals("0.03", sigThree("0.03"))
        assertEquals("0.5", sigThree("0.5"))
        assertEquals("5", sigThree("5"))
        assertEquals("12.5", sigThree("12.5"))
        assertEquals("3.33", sigThree("3.3333333"))
    }

    @Test
    fun aPercentageSmallEnoughToVanishKeepsItsDigits() {
        // Three figures of 0.00004 is still 0.00004; nothing is rounded down to zero.
        assertEquals("0.00004", sigThree("0.00004"))
        assertEquals("0.0000009", sigThree("0.0000009"))
    }

    @Test
    fun theCardPrintsTheOwnersExamplesUnchanged() {
        assertEquals("0.004%", totalStrength("0.004%"))
        assertEquals("0.03%", totalStrength("0.03%"))
        assertEquals("0.5%", totalStrength("0.5%"))
        assertEquals("5%", totalStrength("5%"))
        assertEquals("12.5%", totalStrength("12.5%"))
    }

    @Test
    fun aLongPercentageTailIsShortened() {
        assertEquals("3.33%", totalStrength("3.3333333%"))
    }

    @Test
    fun aDoseInMilligramsIsNeverRounded() {
        assertEquals("1255 mg", totalStrength("1255 mg"))
        assertEquals("1000 mg", totalStrength("1000 mg"))
        assertEquals("120 mg / 5 ml", totalStrength("120mg/5ml"))
    }

    @Test
    fun noStrengthAtAllStaysNullSoTheCardCanSayUnspecified() {
        assertNull(totalStrength(null))
        assertNull(totalStrength("  "))
    }
}
