package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.ui.screens2.enginePopulationLabel
import com.younes.pharmadex.ui.screens2.enginePopulations
import com.younes.pharmadex.ui.screens2.engineRangeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's rule of 24 Dec 2026: the screen says which group the rules are written for, and the
 * weight band comes from that group's age slice - never from the pack's placeholder 0-300, which
 * 38,670 of the 41,417 rules carry because they state no weight at all.
 *
 * The rows here are the real Amoxicillin + Clavulanic acid ones (PD-CMB-0232): a child weight rule
 * at 3-144 months with a 0-40 kg band, and an adult fixed rule at 216+ months with no weight band.
 */
class DosePopulationBandTest {

    private val bands = listOf(
        DoseEngine.MethodBand(
            method = "weight",
            ageMinMonths = 3.0,
            ageMaxMonths = 144.0,
            weightMinKg = 0.0,
            weightMaxKg = 40.0,
            population = "child",
            populationAr = "أطفال",
            hasExplicitWeight = true,
        ),
        DoseEngine.MethodBand(
            method = "fixed",
            ageMinMonths = 216.0,
            ageMaxMonths = 1200.0,
            weightMinKg = 0.0,
            weightMaxKg = 300.0,
            population = "adult",
            populationAr = "بالغين",
            hasExplicitWeight = false,
        ),
    )

    @Test
    fun theGroupIsNamedFromTheRules() {
        val groups = enginePopulations(bands, "weight")
        assertEquals(listOf("child"), groups.map { it.key })
        assertEquals("أطفال", groups.first().arabicLabel)
        assertEquals("Children", groups.first().englishLabel)
    }

    @Test
    fun aRuleWithNoStatedWeightNeverShowsThePlaceholder() {
        // The adult row carries 0-300 with has_explicit_weight = 0: it must not become a limit.
        val adult = engineRangeFor(bands, "fixed", 300.0, "adult")
        assertFalse(adult!!.weightStated)
        assertNull(adult.weightMinKg)
        assertNull(adult.weightMaxKg)
    }

    @Test
    fun theChildBandComesFromTheChildRules() {
        val child = engineRangeFor(bands, "weight", 48.0, "child")!!
        assertTrue(child.weightStated)
        assertEquals(0.0, child.weightMinKg!!, 0.001)
        assertEquals(40.0, child.weightMaxKg!!, 0.001)
        // The age band is the pack's own slice, not a fixed 0-300 or 0-18 years.
        assertEquals(3.0, child.ageMinMonths!!, 0.001)
        assertEquals(144.0, child.ageMaxMonths!!, 0.001)
    }

    @Test
    fun aGroupWithNoNameSaysSoInsteadOfGuessing() {
        val unnamed = listOf(
            bands.first().copy(population = "unspecified", populationAr = "", hasExplicitWeight = false),
        )
        assertEquals("unspecified", enginePopulations(unnamed, "weight").first().key)
        assertEquals("غير محددة في البيانات", enginePopulationLabel("unspecified", true))
        assertEquals("Not stated in the data", enginePopulationLabel(null, false))
        assertFalse(engineRangeFor(unnamed, "weight", 48.0, null)!!.weightStated)
    }
}
