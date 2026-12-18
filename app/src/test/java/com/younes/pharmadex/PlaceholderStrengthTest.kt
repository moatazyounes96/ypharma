package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.isPlaceholderStrength
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «غير محدد» is a strength field that says nothing. It stays in the pack and the screen does not
 * draw it, so the check has to be exact: the same words inside a real strength are still a strength.
 */
class PlaceholderStrengthTest {

    @Test
    fun thePlaceholderIsRecognised() {
        assertTrue(isPlaceholderStrength("غير محدد"))
        assertTrue(isPlaceholderStrength("  غير محدد  "))
    }

    @Test
    fun realStrengthsAndEmptyValuesAreNot() {
        assertFalse(isPlaceholderStrength("50 mg"))
        assertFalse(isPlaceholderStrength("50 مجم"))
        assertFalse(isPlaceholderStrength("غير محدد 50 mg"))
        assertFalse(isPlaceholderStrength(""))
        assertFalse(isPlaceholderStrength(null))
    }
}
