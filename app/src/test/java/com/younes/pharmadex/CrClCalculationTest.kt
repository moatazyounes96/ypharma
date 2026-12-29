package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The clearance the renal method compares a rule's own CrCl band against.
 *
 * The bands themselves are data (crcl_min / crcl_max on the pack's rule rows), so what can be
 * proven without a phone is the number they are compared with: Cockcroft-Gault, the female factor,
 * and the clamp that keeps a nonsense input from printing a clearance nobody has.
 */
class CrClCalculationTest {

    private fun close(expected: Double, actual: Double?) =
        assertEquals(expected, actual ?: Double.NaN, 0.01)

    @Test
    fun adultMaleAtSeventyKilos() {
        // (140 - 40) * 70 / (72 * 1.0) = 97.22
        close(97.22, DoseEngine.cockcroftGaultCrCl(ageYears = 40.0, weightKg = 70.0, scrMgDl = 1.0, isFemale = false))
    }

    @Test
    fun theFemaleFactorIsApplied() {
        close(97.22 * 0.85, DoseEngine.cockcroftGaultCrCl(40.0, 70.0, 1.0, isFemale = true))
    }

    @Test
    fun anImpairedClearanceFallsWhereTheBandsExpectIt() {
        // 80 years, 60 kg, creatinine 2.0: 60 * 60 / 144 = 25 mL/min, below the 30-49 band's top.
        close(25.0, DoseEngine.cockcroftGaultCrCl(80.0, 60.0, 2.0, isFemale = false))
    }

    @Test
    fun theClampHoldsAtBothEnds() {
        close(180.0, DoseEngine.cockcroftGaultCrCl(20.0, 300.0, 0.1, isFemale = false))
        close(5.0, DoseEngine.cockcroftGaultCrCl(120.0, 20.0, 8.0, isFemale = false))
    }

    @Test
    fun noClearanceFromAnImpossiblePatient() {
        assertNull(DoseEngine.cockcroftGaultCrCl(0.0, 70.0, 1.0, isFemale = false))
        assertNull(DoseEngine.cockcroftGaultCrCl(40.0, 0.0, 1.0, isFemale = false))
        assertNull(DoseEngine.cockcroftGaultCrCl(40.0, 70.0, 0.0, isFemale = false))
    }
}
