package com.younes.pharmadex

import com.younes.pharmadex.data.DosePlanner
import com.younes.pharmadex.data.MatchedEngineRule
import com.younes.pharmadex.data.PlanPatient
import com.younes.pharmadex.data.PlanProduct
import com.younes.pharmadex.data.PlanRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The empty card he hit on the phone at 15 years / 32 kg (26 Dec 2026).
 *
 * Augmentin's label splits by weight and names no age: under 40 kg takes the mg/kg band, 40 kg and
 * over takes the adult dose. Our keys also carry an age cap (144 months) and an adult floor (216),
 * so a 15-year-old at 32 kg matched nothing and the screen said "no documented dose".
 *
 * The engine now lets the weight band decide when the patient is older than that band's age top,
 * and reports the mismatch. It must never do the reverse: a child below a band's age floor is not
 * given that band.
 */
class DosePlannerWeightLedTest {

    private fun rule(
        id: String,
        ageMin: Double,
        ageMax: Double,
        wMin: Double,
        wMax: Double,
        dose: Double,
        indication: String = "عدوى",
    ) = PlanRule(
        rule = MatchedEngineRule(
            ruleId = id, keyCode = "PD-CMB-0232", nameAr = "أموكسيسيلين", nameEn = "Amoxicillin",
            computabilityTier = "Tier 1 - Auto Calc", calcMethodSlot = "weight",
            routeNorm = "oral", formNorm = "other", population = "child",
            indicationGroup = indication, severityTier = "standard", calcBasis = "weight",
            doseMin = dose, doseMax = dose, doseUnitNorm = "mg", dosePeriod = "per_day",
            intervalHoursMin = 12.0, intervalHoursMax = 12.0,
            dosesPerDayMin = 2.0, dosesPerDayMax = 2.0,
            maxSingleVal = null, maxSingleUnit = null, maxDailyVal = null, maxDailyUnit = null,
            renalFlag = false, hepaticFlag = false,
            rewrittenAr = null, rewrittenEn = null,
            sourceDoseText = "45 mg/kg/day divided every 12 hours", sourceFreqText = null,
            sourceNote = null,
        ),
        ageMinM = ageMin, ageMaxM = ageMax, weightMinKg = wMin, weightMaxKg = wMax,
        crclMin = null, crclMax = null,
    )

    // The pack's own Augmentin shape: 3-144 months under 40 kg, 40 kg and over the adult dose,
    // and the adult band from 18 years with no weight stated.
    private val rules = listOf(
        rule("PD-CDOSE-00004", 3.0, 144.0, 0.0, 40.0, 45.0, "شديدة"),
        rule("PD-CDOSE-00006", 24.0, 144.0, 40.0, 300.0, 500.0, "بالغ"),
        rule("PD-CDOSE-00001", 216.0, 1200.0, 0.0, 300.0, 875.0, "بالغ"),
    )

    @Test
    fun fifteenYearsAt32KgGetsTheWeightBand() {
        val plan = DosePlanner.plan(rules, PlanPatient(ageMonths = 180.0, weightKg = 32.0), PlanProduct())
        assertTrue("the label's under-40 kg band answers", plan.groups.isNotEmpty())
        assertTrue("and the card says the age is outside it", plan.weightLed)
        val doses = plan.groups.values.flatten().mapNotNull { it.dose }
        assertTrue("with a figure on it, not just a note", doses.isNotEmpty())
    }

    @Test
    fun aChildBelowTheBandsFloorIsNotGivenIt() {
        // 2 months, 5 kg: the 3-144 month band is above this patient's age, so nothing is offered.
        val plan = DosePlanner.plan(rules, PlanPatient(ageMonths = 2.0, weightKg = 5.0), PlanProduct())
        assertTrue(plan.groups.isEmpty())
        assertFalse(plan.weightLed)
    }

    @Test
    fun aChildDoesNotGetTheRenalNotAppliedLineForAnAdultRenalRule() {
        // An adult renal rule on the key must not put «renal adjustment not applied» on a child's
        // screen (acyclovir, 1 year, 27 Dec 2026).
        val renal = rule("PD-CDOSE-09000", 216.0, 1200.0, 0.0, 300.0, 500.0, "renal")
        val withRenal = rules + renal.copy(rule = renal.rule.copy(calcMethodSlot = "renal"))
        val plan = DosePlanner.plan(withRenal, PlanPatient(ageMonths = 12.0, weightKg = 9.0), PlanProduct())
        assertFalse("a child's screen stays clean", plan.renalUnchecked)
    }

    @Test
    fun anAdultOver40KgStillGetsTheAdultDose() {
        val plan = DosePlanner.plan(rules, PlanPatient(ageMonths = 360.0, weightKg = 70.0), PlanProduct())
        assertTrue(plan.groups.isNotEmpty())
        assertFalse(plan.weightLed)
    }
}
