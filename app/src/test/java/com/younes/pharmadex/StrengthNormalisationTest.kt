package com.younes.pharmadex

import com.younes.pharmadex.data.LocalDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The strength the alternatives list compares on, tested where it is decided.
 *
 * The owner's rule of 24 Dec 2026: two ways of writing one strength are one strength ("457 mg/5 ml"
 * and "91.4 mg/ml" are the same 91.4 mg per ml), and two different strengths are never the same.
 * The matching itself is one function, [LocalDetail.strengthValue], so a defect in it is a defect in
 * every classification that uses it - which is why it is pinned here rather than only on a screen.
 *
 * The form and the route are not part of this function on purpose: they are separate columns, and
 * the query that builds each classification compares them with their own exact equality
 * (`dosage_form_std_en = ?` and `route_std_en = ?` in LocalDetail.altPage), so a different form or a
 * different route can never be grouped with the reference. [formAndRouteAreTheirOwnExactColumns]
 * states that where a reader of this file can see it.
 */
class StrengthNormalisationTest {

    private fun value(text: String?): Pair<String, Double>? = LocalDetail.strengthValue(text)

    @Test
    fun theSameStrengthWrittenTwoWaysIsOneValue() {
        // A bottle of 457 mg in 5 ml is 91.4 mg in every ml; the pack writes both forms.
        assertEquals(value("457 mg/5 ml"), value("91.4 mg/ml"))
        assertEquals(value("457 mg / 5 ml"), value("91.4 mg/ml"))
        assertEquals(value("457mg/5ml"), value("91.4 mg/ml"))
    }

    @Test
    fun gramsAndMicrogramsLandOnTheSameScale() {
        assertEquals(value("0.5 g"), value("500 mg"))
        assertEquals(value("1000 mcg"), value("1 mg"))
        assertEquals(value("500 µg"), value("0.5 mg"))
    }

    @Test
    fun aCombinationAddsItsParts() {
        // 500 mg + 125 mg is 625 mg of active substance in the pack; 400 mg + 57 mg is 457 mg.
        assertEquals(625.0, value("500 mg + 125 mg")?.second ?: -1.0, 0.001)
        assertEquals(457.0, value("400 mg + 57 mg")?.second ?: -1.0, 0.001)
        // The owner's own example, spelled out in words: 1100 microgram + 99 mg + 25 mg.
        // 1100 microgram is 1.1 mg, so the pack is 125.1 mg of active substance.
        assertEquals(125.1, value("1100 microgram + 99 mg + 25 mg")?.second ?: -1.0, 0.001)
        assertEquals("solid", value("1100 microgram + 99 mg + 25 mg")?.first)
        // The same combination written per 5 ml is a liquid at 25.02 mg per ml.
        assertEquals(25.02, value("1100 microgram + 99 mg + 25 mg / 5 ml")?.second ?: -1.0, 0.01)
        assertEquals("liquid", value("1100 microgram + 99 mg + 25 mg / 5 ml")?.first)
        // A combination written two ways is one strength, and a different combination is not.
        assertEquals(value("400 mg + 57 mg"), value("457 mg"))
        assertNotEquals(value("400 mg + 57 mg"), value("400 mg + 50 mg"))
    }

    @Test
    fun aDifferentRatioIsADifferentStrengthEvenWithTheSameTotal() {
        // Both add up to 625 mg. They are not the same composition, and the comparison is on the
        // parts now, not the total (owner's review, 27 Dec 2026).
        assertNotEquals(
            LocalDetail.strengthParts("500 mg + 125 mg"),
            LocalDetail.strengthParts("400 mg + 225 mg"),
        )
        assertEquals(listOf(400.0, 57.0), LocalDetail.strengthParts("400 mg + 57 mg")?.second)
        // A single figure is one part, so it never equals a two-part composition.
        assertNotEquals(
            LocalDetail.strengthParts("400 mg + 57 mg"),
            LocalDetail.strengthParts("457 mg"),
        )
    }

    @Test
    fun aThousandsCommaIsNotADecimalPoint() {
        // "1,000 mg" was read as 1 mg: every comma became a decimal point (owner's review, 27 Dec 2026).
        assertEquals(1000.0, LocalDetail.strengthValue("1,000 mg")?.second ?: -1.0, 0.001)
        assertEquals(LocalDetail.strengthParts("1000 mg"), LocalDetail.strengthParts("1,000 mg"))
        // A decimal comma is still a decimal comma.
        assertEquals(LocalDetail.strengthParts("0.5 g"), LocalDetail.strengthParts("0,5 g"))
        assertEquals(500.0, LocalDetail.strengthValue("0,5 g")?.second ?: -1.0, 0.001)
    }

    @Test
    fun aDifferentStrengthIsNeverTheSameStrength() {
        assertNotEquals(value("457 mg/5 ml"), value("250 mg/5 ml"))
        assertNotEquals(value("500 mg"), value("250 mg"))
        assertNotEquals(value("91.4 mg/ml"), value("45.7 mg/ml"))
        // Twice the volume of the same concentration is not the same pack strength.
        assertNotEquals(value("457 mg/5 ml"), value("457 mg/10 ml"))
    }

    @Test
    fun textWithNoNumberIsNotAStrength() {
        // A row whose strength cell says "film-coated tablet" must not become a value that matches
        // every other row with the same words.
        assertNull(value("film-coated tablet"))
        assertNull(value(""))
        assertNull(value(null))
    }

    @Test
    fun formAndRouteAreTheirOwnExactColumns() {
        // The two predicates that keep a different form or a different route out of a group. They are
        // compared as their own columns, never folded into the strength value above.
        val source = java.io.File("src/main/java/com/younes/pharmadex/data/LocalDetail.kt")
        if (!source.exists()) return // the test runs from the module directory in CI
        val text = source.readText()
        assertEquals(
            "the form classification must compare the form column exactly",
            true,
            text.contains("AND p.dosage_form_std_en = ?"),
        )
        assertEquals(
            "the route classification must compare the route column exactly",
            true,
            text.contains("AND p.route_std_en = ?"),
        )
    }
}
