package com.younes.pharmadex

import com.younes.pharmadex.data.ClinicalReference
import com.younes.pharmadex.data.DoseRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the dose-rule resolution order.
 *
 * Three things are pinned here, because each of them was a live defect or a near miss:
 * a rule that states the product's unit strength must outrank a rule that states none;
 * a rule whose own age or weight band excludes the patient must not win, however specific it is;
 * and a product whose rules all leave the strength null must resolve exactly as it did before,
 * which is why the famotidine rows are unchanged by this and stay dark until their data is fixed.
 */
class DoseRuleSelectionTest {

    private fun rule(
        id: Long,
        strength: Double?,
        formFilter: String = "oral_solid",
        ratio: String? = null,
        ageMin: Double? = null,
        ageMax: Double? = null,
        weightMin: Double? = null,
        weightMax: Double? = null,
        fixedMg: Double = 500.0,
        fixedHigh: Double? = null
    ) = DoseRule(
        id = id,
        ingredientKey = "probe",
        ingredientLabel = "Probe",
        route = "oral",
        formFilter = formFilter,
        doseUnit = "mg",
        strengthRatio = ratio,
        unitStrengthMg = strength,
        indicationKey = "pain_fever",
        indicationEn = "Pain and fever",
        indicationAr = "ألم وحمى",
        conditionEn = null,
        conditionAr = null,
        population = "adult",
        doseBasis = "per_dose",
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        ageMinMonths = ageMin,
        ageMaxMonths = ageMax,
        ageFloorAssumed = false,
        weightMinKg = weightMin,
        weightMaxKg = weightMax,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = null,
        mgPerKgHigh = null,
        fixedMgLow = fixedMg,
        fixedMgHigh = fixedHigh ?: fixedMg,
        intervalHours = null,
        maxDosesPerDay = null,
        maxSingleMg = null,
        maxDailyMg = null,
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
        reviewStatus = "approved"
    )

    /** 75438, levetiracetam 750 mg extended release: 251 states no strength, 395 states 750 mg. */
    @Test
    fun exactStrengthBeatsLowerIdNullStrength() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(251, null), rule(395, 750.0)),
            formClass = "solid",
            unitStrength = 750.0,
            ratio = null
        )
        assertEquals(395L, picked.first().id)
    }

    /** 82624 at 40 mg: rule 365 states no strength, rule 366 states 40 mg. */
    @Test
    fun exactStrengthBeatsLowerIdNullStrengthAtForty() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(365, null), rule(366, 40.0)),
            formClass = "solid",
            unitStrength = 40.0,
            ratio = null
        )
        assertEquals(366L, picked.first().id)
    }

    /**
     * The famotidine shape: every rule for the ingredient leaves the strength null, so nothing is
     * more specific than anything else and lowest id still wins. These products stay exactly as
     * they are - the resolver is not the fix for them, their data is.
     */
    @Test
    fun allNullStrengthsStillResolveByLowestId() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(400, null), rule(401, null)),
            formClass = "solid",
            unitStrength = 20.0,
            ratio = null
        )
        assertEquals(400L, picked.first().id)
        assertTrue("a null-strength rule still matches every strength", picked.size == 2)
    }

    // --- the age-aware half, on the paracetamol oral liquid shape -----------------------------

    private val paracetamolLiquid = listOf(
        rule(329, null, formFilter = "oral_liquid", ageMin = 24.0, ageMax = 143.0),
        rule(346, null, formFilter = "oral_liquid", ageMin = 0.0, ageMax = 24.0)
    )

    private fun resolveLiquid(ageMonths: Double, weightKg: Double) = ClinicalReference.selectRules(
        paracetamolLiquid,
        formClass = "liquid",
        unitStrength = null,
        ratio = null,
        ageMonths = ageMonths,
        weightKg = weightKg
    )

    @Test
    fun eightMonthOldGetsTheInfantRule() {
        val picked = resolveLiquid(8.0, 8.0)
        assertEquals(346L, picked.first().id)
    }

    @Test
    fun sixteenMonthOldGetsTheInfantRuleNotTheNoRuleCard() {
        val picked = resolveLiquid(16.0, 10.0)
        assertEquals(346L, picked.first().id)
    }

    @Test
    fun fourYearOldGetsTheChildRule() {
        val picked = resolveLiquid(48.0, 16.0)
        assertEquals(329L, picked.first().id)
    }

    /**
     * The genuine gap must stay a gap: an adult has no rule in this pool, so resolution returns
     * nothing and the screen keeps showing "No rule applies to this age or weight". The change must
     * never fall back to the nearest rule.
     */
    @Test
    fun adultWithNoMatchingBandResolvesToNothing() {
        val picked = resolveLiquid(360.0, 70.0)
        assertTrue("an empty pool must stay empty, not fall back", picked.isEmpty())
    }

    /**
     * An age floor is not decoration. Loratadine is population any with a six-year floor, and any is
     * the right population for it: it applies to everyone above that age. But the floor can only be
     * tested against a typed age, so with no age typed the rule may not render and the screen asks
     * for an age rather than printing a dose to a patient whose age nobody entered.
     */
    @Test
    fun ageFloorWithoutATypedAgeDoesNotRender() {
        val withFloor = rule(900, null, ageMin = 72.0)
        assertTrue(
            "no age typed must not satisfy an age floor",
            !withFloor.matchesKnownPatient(null, 70.0)
        )
        assertTrue(
            "a typed age above the floor must render",
            withFloor.matchesKnownPatient(96.0, 70.0)
        )
        assertTrue(
            "a typed age below the floor must not render",
            !withFloor.matchesKnownPatient(24.0, 70.0)
        )
    }

    /** The guard must not swallow the ordinary adult rule that carries no band at all. */
    @Test
    fun ruleWithNoBandsStillRendersWithNothingTyped() {
        val plain = rule(901, null)
        assertTrue("an adult rule with no band is unchanged", plain.matchesKnownPatient(null, null))
    }

    /**
     * The pool is what decides whether the age is asked for. A pool holding a child rule and an adult
     * rule needs the age, because the age is what chooses between them, and neither rule renders
     * until it is typed. The adult-only pool with no bands above is the other side of the same rule.
     */
    @Test
    fun aMixedPoolNeedsTheAgeAndChoosesByIt() {
        val child = rule(910, null).copy(population = "child", ageMinMonths = 24.0, ageMaxMonths = 144.0)
        val adult = rule(911, null).copy(ageMinMonths = 144.0)
        assertTrue(
            "a child rule must not render with no age typed",
            !child.matchesKnownPatient(null, 30.0)
        )
        assertTrue(
            "an adult rule with a floor must not render with no age typed",
            !adult.matchesKnownPatient(null, 30.0)
        )
        assertTrue("a typed age picks the child rule", child.matchesKnownPatient(48.0, 30.0))
        assertTrue("a typed age excludes the adult rule", !adult.matchesKnownPatient(48.0, 30.0))
    }

    /**
     * Rule 184 is paracetamol 500 to 1000 mg with unit strength 500. A 1 g tablet is dosed by
     * exactly those numbers and matched nothing, because the gate demanded the rule's single unit
     * strength. Anything above the top of the range must still not match.
     */
    @Test
    fun aRangeRuleAcceptsTheTopOfItsOwnRange() {
        val paracetamol = rule(184, 500.0, fixedMg = 500.0, fixedHigh = 1000.0)
        assertTrue("1 g must match the 500 to 1000 mg rule", paracetamol.strengthFits(1000.0))
        assertTrue("500 mg still matches", paracetamol.strengthFits(500.0))
        assertTrue("2 g is above the range", !paracetamol.strengthFits(2000.0))
    }

    /** Rule 189 is ibuprofen 200 to 400 mg with unit strength 400: a 200 mg tablet was the same hole. */
    @Test
    fun aRangeRuleAcceptsTheBottomOfItsOwnRange() {
        val ibuprofen = rule(189, 400.0, fixedMg = 200.0, fixedHigh = 400.0)
        assertTrue("200 mg must match the 200 to 400 mg rule", ibuprofen.strengthFits(200.0))
        assertTrue("600 mg is above the range", !ibuprofen.strengthFits(600.0))
        assertTrue("800 mg is above the range", !ibuprofen.strengthFits(800.0))
    }

    /** Rules 295 and 297 are empagliflozin 10 to 25 mg with unit strength 10. */
    @Test
    fun aRangeRuleAcceptsTheTwentyFiveMilligramTablet() {
        val empagliflozin = rule(295, 10.0, fixedMg = 10.0, fixedHigh = 25.0)
        assertTrue("25 mg must match the 10 to 25 mg rule", empagliflozin.strengthFits(25.0))
        assertTrue("10 mg still matches", empagliflozin.strengthFits(10.0))
    }

    /** A rule written for one strength keeps demanding that strength, which is today's behaviour. */
    @Test
    fun anExactRuleStillNeedsItsOwnStrength() {
        val exact = rule(300, 500.0, fixedMg = 500.0)
        assertTrue(exact.strengthFits(500.0))
        assertTrue("250 mg is a different tablet", !exact.strengthFits(250.0))
        assertTrue("1 g is a different tablet", !exact.strengthFits(1000.0))
    }

    /** The range rule has to reach the screen, not only the predicate. */
    @Test
    fun aOneGramTabletResolvesTheRangeRule() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(184, 500.0, fixedMg = 500.0, fixedHigh = 1000.0)),
            formClass = "solid",
            unitStrength = 1000.0,
            ratio = null
        )
        assertEquals(1, picked.size)
        assertEquals(184L, picked.first().id)
    }

    /** With no patient supplied the old lowest-id behaviour is unchanged. */
    @Test
    fun noPatientSuppliedKeepsLowestId() {
        val picked = ClinicalReference.selectRules(
            paracetamolLiquid,
            formClass = "liquid",
            unitStrength = null,
            ratio = null
        )
        assertEquals(329L, picked.first().id)
    }

    // --- the two traps that would have broken the age-aware change -----------------------------

    /**
     * Montelukast rule 257 states no unit strength, so it matches every pack: a 10 mg chewable
     * resolves to a rule written for 4 mg and would print 4 mg. This test records the danger, and
     * it is why the age-aware change lands only with unit strengths filled on 255-258.
     */
    @Test
    fun nullStrengthRuleStillMatchesAWrongPack() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(257, null, formFilter = "oral_any")),
            formClass = "solid",
            unitStrength = 10.0,
            ratio = null,
            ageMonths = 60.0,
            weightKg = 18.0
        )
        assertEquals(257L, picked.first().id)
    }

    /**
     * Oseltamivir, same shape: a null-strength rule matches a 75 mg pack and would print the
     * 30-45 mg figures it was written for. Recorded for the same reason as the montelukast case.
     */
    @Test
    fun nullStrengthOseltamivirRuleMatchesASeventyFivePack() {
        val picked = ClinicalReference.selectRules(
            listOf(rule(218, null, formFilter = "oral_solid")),
            formClass = "solid",
            unitStrength = 75.0,
            ratio = null,
            ageMonths = 60.0,
            weightKg = 18.0
        )
        assertEquals(218L, picked.first().id)
    }
}
