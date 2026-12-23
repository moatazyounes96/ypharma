package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.strengthNeedsOwnLine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * His screenshots on 23 Dec 2026: "156.25 mg / 5 ml" and "457 mg / 5 ml" drew over the name, and a
 * combination strength ("1100 microgram + 99 mg + 25 mg + ...") covered the whole card. The badge
 * takes its own line under the name whenever it is longer than a dozen characters, so the name keeps
 * the full width; anything shorter stays beside the name.
 */
class StrengthBadgeRuleTest {

    @Test
    fun theTwoStrengthsHeSentGoOnTheirOwnLine() {
        assertTrue(strengthNeedsOwnLine("156.25 mg / 5 ml"))
        assertTrue(strengthNeedsOwnLine("457 mg / 5 ml"))
        assertTrue(strengthNeedsOwnLine("228.5 mg / 5 ml"))
        assertTrue(strengthNeedsOwnLine("1100 microgram + 99 mg + 25 mg + ..."))
    }

    @Test
    fun shortStrengthsStayBesideTheName() {
        assertFalse(strengthNeedsOwnLine("375 mg"))
        assertFalse(strengthNeedsOwnLine("1 g / 125 mg"))
        assertFalse(strengthNeedsOwnLine("500 mg"))
        assertFalse(strengthNeedsOwnLine(null))
        assertFalse(strengthNeedsOwnLine("   "))
    }

    @Test
    fun theSameRuleHoldsForArabicStrengths() {
        // The Arabic card shows the same numbers with Arabic separators and units.
        assertTrue(strengthNeedsOwnLine("156.25 مجم / 5 مل"))
        assertFalse(strengthNeedsOwnLine("375 مجم"))
    }
}
