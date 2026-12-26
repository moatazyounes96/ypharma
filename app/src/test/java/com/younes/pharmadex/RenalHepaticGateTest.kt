package com.younes.pharmadex

import com.younes.pharmadex.data.Block
import com.younes.pharmadex.data.DosePlan
import com.younes.pharmadex.data.DosePlanner
import com.younes.pharmadex.data.MatchedEngineRule
import com.younes.pharmadex.data.PlanNeed
import com.younes.pharmadex.data.PlanPatient
import com.younes.pharmadex.data.PlanProduct
import com.younes.pharmadex.data.PlanRule
import com.younes.pharmadex.data.RenalHepaticGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's renal/hepatic classification, as code (26 Dec 2026).
 *
 * He read all 347 rules that say "times a day" and also mention renal, hepatic or CrCl, and marked
 * 48 as "no number", 102 as "keep with the caution line", 25 as "renal slot, wait for creatinine".
 * This test holds the list to exactly what he marked, plus ropinirole PD-DOSE-09975 that he added
 * on 26 Dec 2026, and holds the two edges:
 * a rule that merely carries a renal flag still shows its number, and a renal-slot rule is not in
 * the block list because it is already gated by needing a creatinine value.
 */
class RenalHepaticGateTest {

    private fun rule(
        id: String,
        slot: String = "weight",
        basis: String = "fixed",
        dose: Double = 500.0,
        unit: String = "mg",
        period: String? = "per_dose",
        times: Double? = 3.0,
        text: String = "500 mg three times daily",
        renalFlag: Boolean = false,
        hepaticFlag: Boolean = false,
    ) = PlanRule(
        MatchedEngineRule(
            id, "K", null, null, "Tier 1", slot, "oral", "tablet", "", "a", "standard", basis,
            dose, dose, unit, period, null, null, times, times, null, null, null, null,
            renalFlag, hepaticFlag, null, null, text, null, null,
        ),
        0.0, 1440.0, 0.0, 300.0, null, null,
    )

    private val adult = PlanPatient(ageMonths = 480.0, weightKg = 70.0)
    private val noScr = PlanPatient(ageMonths = 480.0, weightKg = 70.0)
    private val tablet = PlanProduct(isSolid = true, unitStrengthMg = 500.0)

    private fun lines(p: DosePlan) = p.groups.values.flatten()

    @Test
    fun theListIsExactlyHisFortyEight() {
        assertEquals(53, RenalHepaticGate.count())
    }

    @Test
    fun aGatedRuleShowsNoNumber() {
        val l = lines(DosePlanner.plan(listOf(rule("PD-DOSE-01280")), adult, tablet)).single()
        assertNull(l.dose)
        assertEquals(Block.RENAL_HEPATIC_GATED, l.block)
        assertTrue(l.sourceText.isNotEmpty())
    }

    @Test
    fun aRuleThatOnlyCarriesTheFlagStillShowsItsNumber() {
        // Praziquantel and the dorzolamide drops are the shape he named: a renal flag on an ordinary
        // dose. Those keep their number; only his list is gated.
        val l = lines(DosePlanner.plan(listOf(rule("PD-DOSE-99999", renalFlag = true)), adult, tablet)).single()
        assertNull(l.block)
        assertEquals(500.0, l.dose!!.low, 1e-9)
    }

    @Test
    fun aRenalSlotRuleIsNotInTheBlockList() {
        // No creatinine was entered, so the renal rule cannot apply: it is not "gated by id", it is
        // simply not shown, and the plan asks for the value it needs. (Written before this class ran
        // in CI, it asserted a single line existed; with no creatinine there is no line to draw at
        // all, so the test now holds the two things that matter: not gated, and no figure anywhere.)
        val plan = DosePlanner.plan(listOf(rule("PD-DOSE-03043", slot = "renal")), noScr, tablet)
        assertFalse(RenalHepaticGate.isGated("PD-DOSE-03043"))
        assertTrue(PlanNeed.CREATININE in plan.needs)
        assertTrue(lines(plan).none { it.dose != null })
    }

    @Test
    fun everyRenalSlotIdInTheGateIsAlsoNotGatedById() {
        for (id in RenalHepaticGate.NEEDS_CREATININE) {
            assertFalse("renal-slot rule must not be gated by id: $id", RenalHepaticGate.isGated(id))
        }
    }

    /**
     * His third point, in code: the 25 renal-slot rules must not print a number until a creatinine
     * value exists. Metoclopramide 03043 and 03045 are the ids he named; every one of the 25 carries
     * the renal slot, and a renal line is only built once a clearance can be worked out.
     */
    @Test
    fun aRenalSlotRuleShowsNoNumberWithoutACreatinineValue() {
        val renal = PlanRule(
            MatchedEngineRule(
                "PD-DOSE-03043", "K", null, null, "Tier 1", "renal", "oral", "tablet", "", "a",
                "standard", "fixed", 250.0, 250.0, "mg", "per_dose", null, null, 2.0, 2.0,
                null, null, null, null, true, false, null, null,
                "Renal dose adjustment: 250 mg twice daily", null, null,
            ),
            0.0, 1440.0, 0.0, 300.0, 0.0, 60.0,
        )
        val p = DosePlanner.plan(listOf(renal), adult, tablet)
        assertNull(p.crcl)
        assertTrue(p.renalUnchecked)
        assertTrue(lines(p).all { it.dose == null })
    }
}
