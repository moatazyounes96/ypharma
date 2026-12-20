package com.younes.pharmadex

import com.younes.pharmadex.data.ClinicalReference
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.data.NormRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reviewed tiers, and what each one is allowed to put on the dose screen.
 *
 * The tier is not a display preference: it is the review's judgement about whether a rule may be
 * turned into a number at all. So these tests are about what the gate refuses as much as what it
 * allows - a Tier 3 rule that could still reach a figure would be the defect, not a styling issue.
 *
 * The last test pins the arithmetic the `per_day` basis exists for: the same rule read as a per-dose
 * amount doubles the daily total, which is the mistake 1,109 of the reviewed rows were carrying.
 */
class DoseTierTest {

    private fun rule(
        id: Long = 1,
        doseBasis: String = "per_dose",
        unitStrength: Double? = null,
        mgPerKg: Double? = null,
        fixedMg: Double = 500.0,
        dosesPerDayMin: Int? = 2,
        dosesPerDayMax: Int? = 2,
        maxSingleMg: Double? = null,
        maxDailyMg: Double? = null,
        norm: List<NormRule> = emptyList(),
    ) = DoseRule(
        id = id,
        ingredientKey = "probe",
        ingredientLabel = "Probe",
        route = "oral",
        formFilter = "oral_solid",
        doseUnit = "mg",
        strengthRatio = null,
        unitStrengthMg = unitStrength,
        indicationKey = "general",
        indicationEn = "General",
        indicationAr = "عام",
        conditionEn = null,
        conditionAr = null,
        population = "any",
        doseBasis = doseBasis,
        dosesPerDayMin = dosesPerDayMin,
        dosesPerDayMax = dosesPerDayMax,
        ageMinMonths = null,
        ageMaxMonths = null,
        ageFloorAssumed = false,
        weightMinKg = null,
        weightMaxKg = null,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = mgPerKg,
        mgPerKgHigh = mgPerKg,
        fixedMgLow = if (mgPerKg == null) fixedMg else null,
        fixedMgHigh = if (mgPerKg == null) fixedMg else null,
        intervalHours = null,
        maxDosesPerDay = null,
        maxSingleMg = maxSingleMg,
        maxDailyMg = maxDailyMg,
        maxMgPerKgPerDay = null,
        freqEn = null,
        freqAr = null,
        noteEn = null,
        noteAr = null,
        sourceTitle = null,
        sourcePublisher = null,
        sourceUrl = null,
        sourceSection = null,
        sourceQuote = null,
        sourceQuoteAr = null,
        reviewStatus = "approved",
        norm = norm,
    )

    /** A pack without the reviewed table, or a rule added after it, must behave as it did before. */
    @Test
    fun aRuleWithNoReviewedRowIsCalculable() {
        val gate = ClinicalReference.tierGate(listOf(rule()))
        assertTrue(gate is ClinicalReference.TierGate.Calculable)
        assertEquals(1, (gate as ClinicalReference.TierGate.Calculable).rules.size)
    }

    @Test
    fun tierOneIsCalculable() {
        val r = rule(norm = listOf(NormRule(ruleId = 1, tier = 1, rewrittenAr = "٥٠٠ مجم كل ١٢ ساعة")))
        assertTrue(ClinicalReference.tierGate(listOf(r)) is ClinicalReference.TierGate.Calculable)
    }

    /** Tier 2 is the same number with the warning attached to it, not a different answer. */
    @Test
    fun tierTwoCarriesTheRenalAlert() {
        val r = rule(norm = listOf(NormRule(ruleId = 1, tier = 2, renal = true)))
        val gate = ClinicalReference.tierGate(listOf(r)) as ClinicalReference.TierGate.Calculable
        val alert = gate.rules.first().alert
        assertTrue(alert?.renal == true)
        assertFalse(alert?.hepatic == true)
    }

    @Test
    fun tierThreeNeverCarriesANumber() {
        val r = rule(norm = listOf(NormRule(ruleId = 1, tier = 3, rewrittenAr = "٥٠٠ مجم كل ١٢ ساعة")))
        val gate = ClinicalReference.tierGate(listOf(r))
        assertTrue(gate is ClinicalReference.TierGate.Text)
        assertEquals("٥٠٠ مجم كل ١٢ ساعة", (gate as ClinicalReference.TierGate.Text).sentenceAr)
    }

    /** An empty Arabic card reads as a refusal, so the English sentence is shown and marked. */
    @Test
    fun tierThreeFallsBackToEnglishAndSaysSo() {
        val r = rule(norm = listOf(NormRule(ruleId = 1, tier = 3, rewrittenEn = "500 mg every 12 hours")))
        val gate = ClinicalReference.tierGate(listOf(r)) as ClinicalReference.TierGate.Text
        val reviewed = DoseLookup.TextOnly(gate.sentenceEn, gate.sentenceAr).sentence(arabic = true)
        assertEquals("500 mg every 12 hours", reviewed?.first)
        assertTrue(reviewed?.second == true)
    }

    @Test
    fun tierFourIsTheAnswerThatNoDoseApplies() {
        val r = rule(norm = listOf(NormRule(ruleId = 1, tier = 4)))
        assertTrue(ClinicalReference.tierGate(listOf(r)) is ClinicalReference.TierGate.NoDose)
    }

    /** A rule the review can calculate outranks a text-only rule that also matches this product. */
    @Test
    fun aCalculableRuleOutranksATextOnlyOne() {
        val text = rule(id = 1, norm = listOf(NormRule(ruleId = 1, tier = 3, rewrittenAr = "نص")))
        val number = rule(id = 2, norm = listOf(NormRule(ruleId = 2, tier = 1)))
        val gate = ClinicalReference.tierGate(listOf(text, number)) as ClinicalReference.TierGate.Calculable
        assertEquals(listOf(2L), gate.rules.map { it.id })
    }

    /** A split rule is shown as every phase, in order, and never as one phase's number. */
    @Test
    fun aSplitRuleShowsEachPhase() {
        val r = rule(
            norm = listOf(
                NormRule(ruleId = 1, tier = 1, rewrittenAr = "اليوم الأول: قرصان", phase = 1),
                NormRule(ruleId = 1, tier = 1, rewrittenAr = "ثم قرص واحد يومياً", phase = 2),
            ),
        )
        val gate = ClinicalReference.tierGate(listOf(r)) as ClinicalReference.TierGate.Text
        assertEquals("اليوم الأول: قرصان\nثم قرص واحد يومياً", gate.sentenceAr)
    }

    /**
     * A row whose own ceilings contradict each other is text, not a number.
     *
     * The published table carries an Ibuprofen/Caldolor family at 400 mg per dose against a 40 mg a
     * day figure. Nothing can be calculated from a row that says that, so the tier it claims is
     * overridden until the data side corrects it.
     */
    @Test
    fun aSingleDoseAboveTheDailyCeilingIsText() {
        val r = rule(
            norm = listOf(
                NormRule(
                    ruleId = 1, tier = 1,
                    maxSingle = 400.0, maxSingleUnit = "mg",
                    maxDaily = 40.0, maxDailyUnit = "mg",
                ),
            ),
        )
        assertEquals(3, r.tier)
        assertTrue(ClinicalReference.tierGate(listOf(r)) is ClinicalReference.TierGate.Text)
    }

    /** Two ceilings in different units say nothing about each other, so that pair is not a conflict. */
    @Test
    fun ceilingsInDifferentUnitsAreNotAConflict() {
        val r = rule(
            norm = listOf(
                NormRule(
                    ruleId = 1, tier = 1,
                    maxSingle = 400.0, maxSingleUnit = "mg",
                    maxDaily = 4.0, maxDailyUnit = "g",
                ),
            ),
        )
        assertEquals(1, r.tier)
    }

    /**
     * On a per-kilogram rule the per-dose ceiling is an absolute cap, not a strength.
     *
     * 12.5 mg/kg with a 1,000 mg per-dose cap says nothing about which tablet strength fits, so the
     * rule must not match a pack by comparing the two. A fixed-amount rule keeps the comparison,
     * because there the ceiling really is the administration.
     */
    @Test
    fun anAbsoluteCapIsNotAStrengthOnAPerKilogramRule() {
        // The rule declares 2.5 mg, so the product's 1,000 mg is not its exact strength and the
        // comparison falls through to the ceiling. Reading the absolute cap as a strength is what
        // made a 1,000 mg tablet match a 12.5 mg/kg rule.
        val perKg = rule(
            doseBasis = "per_day",
            unitStrength = 2.5,
            mgPerKg = 12.5,
            maxSingleMg = 1000.0,
            norm = listOf(NormRule(ruleId = 1, tier = 1, calcBasis = "per_kg")),
        )
        assertFalse(perKg.strengthFits(1000.0))

        val fixed = rule(
            doseBasis = "per_day",
            unitStrength = 2.5,
            fixedMg = 500.0,
            maxSingleMg = 500.0,
            norm = listOf(NormRule(ruleId = 1, tier = 1, calcBasis = "fixed")),
        )
        assertTrue(fixed.strengthFits(500.0))
    }

    /**
     * The pack's own word beats the inference: max_single_basis says whether the ceiling is one
     * administration or an absolute cap, and the fallback only speaks when the column is absent.
     */
    @Test
    fun thePackSaysWhetherACeilingIsAStrength() {
        // No fixed range on this row, so the only thing left to match on is the ceiling. The pack
        // says that ceiling is an absolute cap, so it is not a strength and the rule matches nothing
        // by strength - which is the honest outcome, not a fallback to the rule's own numbers.
        val absolute = rule(
            doseBasis = "per_day",
            unitStrength = 2.5,
            mgPerKg = 8.0,
            maxSingleMg = 500.0,
            norm = listOf(NormRule(ruleId = 1, tier = 1, calcBasis = "fixed", maxSingleBasis = "absolute")),
        )
        assertFalse(absolute.strengthFits(500.0))

        // calc_basis says per_kg, which would have refused the comparison; the pack says fixed, and
        // the pack is the one that knows.
        val stated = rule(
            doseBasis = "per_day",
            unitStrength = 2.5,
            mgPerKg = 8.0,
            maxSingleMg = 500.0,
            norm = listOf(NormRule(ruleId = 1, tier = 1, calcBasis = "per_kg", maxSingleBasis = "fixed")),
        )
        assertTrue(stated.strengthFits(500.0))
    }

    /**
     * The basis is the whole difference between 45 mg/kg twice a day and 90 mg/kg twice a day.
     *
     * Read as a per-dose amount, the same 90 mg/kg row computes 900 mg a dose and 1800 mg a day for a
     * 10 kg child; read as the daily total it is 450 mg a dose and 900 mg a day. The second pair is
     * the label's, and the first is what the older column produced on 1,109 rows.
     */
    @Test
    fun perDayTotalDividesAndPerDoseDoubles() {
        val perDay = rule(doseBasis = "per_day", mgPerKg = 90.0)
        assertEquals(450.0, perDay.amountPerDose(10.0, 2)!!.first, 0.001)
        assertEquals(900.0, perDay.dailyAmount(10.0, 2)!!.second, 0.001)

        val perDose = rule(doseBasis = "per_dose", mgPerKg = 90.0)
        assertEquals(900.0, perDose.amountPerDose(10.0, 2)!!.first, 0.001)
        assertEquals(1800.0, perDose.dailyAmount(10.0, 2)!!.second, 0.001)
    }
}
