package com.younes.pharmadex

import com.younes.pharmadex.data.DosePlan
import com.younes.pharmadex.data.DosePlanner
import com.younes.pharmadex.data.MatchedEngineRule
import com.younes.pharmadex.data.PlanPatient
import com.younes.pharmadex.data.PlanProduct
import com.younes.pharmadex.data.PlanRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The dabigatran weight bands, and the one thing that must not change with them.
 *
 * Six rules cover the paediatric VTE bands: 11-16 kg, 16-26, 26-41, 41-61, 61-81, 81-300. The source
 * says "11 kg to less than 16 kg", so a child of exactly 16 kg belongs to one band, not two. But a
 * band written "40 kg or less" keeps its 40 kg child - the upper end is only exclusive where the
 * source says less than, or where the next band starts at that same number.
 */
class WeightBandEdgeTest {

    private fun band(
        id: String,
        wMin: Double,
        wMax: Double,
        dose: Double,
        text: String,
    ) = PlanRule(
        MatchedEngineRule(
            id, "K", null, null, "Tier 1", "weight", "oral", "capsule", "", "a", "standard", "fixed",
            dose, dose, "mg", "per_dose", null, null, 2.0, 2.0, null, null, null, null,
            false, false, null, null, text, null, null,
        ),
        96.0, 216.0, wMin, wMax, null, null,
    )

    private val capsule = PlanProduct(isSolid = true, unitStrengthMg = 75.0)

    private fun plan(rules: List<PlanRule>, kg: Double): DosePlan =
        DosePlanner.plan(rules, PlanPatient(ageMonths = 150.0, weightKg = kg), capsule)

    private fun doses(p: DosePlan): List<Double> =
        p.groups.values.flatten().mapNotNull { it.dose?.low }.sorted()

    @Test
    fun theSixDabigatranBandsDoNotDoubleUpAtTheBoundary() {
        val rules = listOf(
            band("PD-DOSE-09117", 11.0, 16.0, 75.0, "11 kg to less than 16 kg: 75 mg twice daily"),
            band("PD-DOSE-09118", 16.0, 26.0, 110.0, "16 kg to less than 26 kg: 110 mg twice daily"),
            band("PD-DOSE-09119", 26.0, 41.0, 150.0, "26 kg to less than 41 kg: 150 mg twice daily"),
            band("PD-DOSE-09120", 41.0, 61.0, 185.0, "41 kg to less than 61 kg: 185 mg twice daily"),
            band("PD-DOSE-09121", 61.0, 81.0, 220.0, "61 kg to less than 81 kg: 220 mg twice daily"),
            band("PD-DOSE-09122", 81.0, 300.0, 260.0, "81 kg and above: 260 mg twice daily"),
        )
        assertEquals(listOf(110.0), doses(plan(rules, 16.0)))
        assertEquals(listOf(150.0), doses(plan(rules, 26.0)))
        assertEquals(listOf(185.0), doses(plan(rules, 41.0)))
        assertEquals(listOf(220.0), doses(plan(rules, 61.0)))
        assertEquals(listOf(260.0), doses(plan(rules, 81.0)))
        assertEquals(listOf(75.0), doses(plan(rules, 11.0)))
        assertEquals(listOf(260.0), doses(plan(rules, 120.0)))
    }

    @Test
    fun aBandThatSaysOrLessKeepsItsBoundary() {
        // The rule the owner warned about: "40 kg or less" must still answer for 40 kg.
        val rules = listOf(
            band("A", 10.0, 40.0, 100.0, "10 kg to 40 kg or less: 100 mg twice daily"),
            band("B", 40.5, 80.0, 200.0, "over 40 kg: 200 mg twice daily"),
        )
        assertEquals(listOf(100.0), doses(plan(rules, 40.0)))
        assertTrue(doses(plan(rules, 41.0)).isEmpty() || doses(plan(rules, 41.0)) == listOf(200.0))
    }
}
