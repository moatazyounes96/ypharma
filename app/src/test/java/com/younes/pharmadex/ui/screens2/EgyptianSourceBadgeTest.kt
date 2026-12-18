package com.younes.pharmadex.ui.screens2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The publisher line decides the source badge. The catalogue now carries its own dosage text, whose
 * publisher reads "Package leaflet dosage text carried in the Egyptian catalogue, row N" — an Egyptian
 * source. The badge test only knew the leaflet shape, so 44 rules whose text comes from the Egyptian
 * catalogue advertised themselves as a non-Egyptian source, in both languages (main, 18:57).
 */
class EgyptianSourceBadgeTest {

    private val catalogueLine = "Package leaflet dosage text carried in the Egyptian catalogue, row 1594"

    @Test
    fun catalogueDosageTextIsAnEgyptianSource() {
        assertTrue(isEgyptianSource(catalogueLine))
    }

    /** The regression: this is the test that fails if the badge goes back to a prefix-only test. */
    @Test
    fun catalogueDosageTextNeverRendersTheNonEgyptianBadge() {
        assertEquals("Egyptian leaflet", sourceBadge(catalogueLine, arabic = false))
        assertEquals("نشرة مصرية", sourceBadge(catalogueLine, arabic = true))
        assertFalse(sourceBadge(catalogueLine, arabic = false).contains("Non-Egyptian"))
    }

    @Test
    fun leafletPublisherStaysEgyptian() {
        assertTrue(isEgyptianSource("Egyptian leaflet - Ketofan (catalogue row 1594)"))
        assertEquals("Egyptian leaflet", sourceBadge("Egyptian leaflet - Ketofan", arabic = false))
    }

    @Test
    fun foreignPublisherKeepsTheNonEgyptianBadge() {
        val fda = "FDA prescribing information (US)"
        assertFalse(isEgyptianSource(fda))
        assertEquals("Non-Egyptian source", sourceBadge(fda, arabic = false))
        assertEquals("مصدر غير مصري", sourceBadge(fda, arabic = true))
    }

    @Test
    fun aBlankPublisherIsNotEgyptianAndRendersNothing() {
        assertFalse(isEgyptianSource(null))
        assertFalse(isEgyptianSource("   "))
        // The card only calls sourceBadge when the publisher is non-empty, but the function is total.
        assertEquals("Non-Egyptian source", sourceBadge(null, arabic = false))
    }
}
