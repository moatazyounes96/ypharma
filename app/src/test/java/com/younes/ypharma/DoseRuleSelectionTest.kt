package com.younes.ypharma

import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.DoseRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the dose-rule resolution order. These are the three cases that decided the change:
 * a rule that states the product's unit strength must outrank a rule that states none, and a
 * product whose rules all leave the strength null must resolve exactly as it did before.
 */
class DoseRuleSelectionTest {

    private fun rule(
        id: Long,
        strength: Double?,
        formFilter: String = "oral_solid",
        ratio: String? = null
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
        ageMinMonths = null,
        ageMaxMonths = null,
        ageFloorAssumed = false,
        weightMinKg = null,
        weightMaxKg = null,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = null,
        mgPerKgHigh = null,
        fixedMgLow = 500.0,
        fixedMgHigh = 500.0,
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
     * they are - the resolver is not the fix for them.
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
}
