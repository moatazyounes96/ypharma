package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The five defects the owner found reading our engine beside the reference engine (27 Dec 2026),
 * one test each, in his order. Every one of these failed before the fix it covers:
 *
 * 1. a severity with no rule of its own borrowed another tier's dose;
 * 2. the conversion to an alternative pack lost the ceiling, so rounding passed it;
 * 3. a clearance outside every band printed the ordinary dose;
 * 4. a frequency given as a range divided the daily cap by the lowest number of times;
 * 5. a missing weight was read as 70 kg and a missing body surface as 1 m2.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DoseEngineSafetyFixesTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun cov() = DoseCoverageProfile(
        keyCode = "PD-CMB-9101", routeNorm = "oral", formNorm = "other", releaseType = "IR",
        availableMethods = listOf("weight", "age", "fixed", "renal"), defaultMethod = "fixed",
        coversInfant = true, coversChild = true, coversAdolescent = true, coversAdult = true,
        hasRenalRule = true, hasHepaticRule = false, needsIndicationPick = false, needsSeverityPick = false,
    )

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Doses.dbName).delete()
    }

    /** A pack with exactly the rules a test needs; the columns are the ones the engine reads. */
    private fun installPack(vararg rules: String) {
        val f = File(ctx.filesDir, DeviceDb.Part.Doses.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL(
                """
                CREATE TABLE dose_rule_engine (
                    rule_id TEXT, rule_scope TEXT, key_code TEXT, name_ar TEXT, name_en TEXT,
                    computability_tier TEXT, calc_method_slot TEXT, route_norm TEXT, form_norm TEXT,
                    release_type TEXT, population TEXT, population_ar TEXT,
                    eff_age_min_m REAL, eff_age_max_m REAL, eff_weight_min_kg REAL, eff_weight_max_kg REAL,
                    has_explicit_age INTEGER, has_explicit_weight INTEGER,
                    indication_group TEXT, indication_en TEXT, indication_ar TEXT,
                    severity_tier TEXT, calc_basis TEXT, dose_min REAL, dose_max REAL,
                    dose_unit_norm TEXT, dose_period TEXT,
                    interval_hours_min REAL, interval_hours_max REAL,
                    doses_per_day_min REAL, doses_per_day_max REAL,
                    max_single_val REAL, max_single_unit TEXT, max_daily_val REAL, max_daily_unit TEXT,
                    renal_flag INTEGER, hepatic_flag INTEGER, crcl_min REAL, crcl_max REAL,
                    specificity_score INTEGER, is_default_rule INTEGER,
                    rewritten_ar TEXT, rewritten_en TEXT,
                    source_dose_text TEXT, source_freq_text TEXT, source_note TEXT, audit_flags TEXT
                )
                """.trimIndent(),
            )
            rules.forEach { db.execSQL(it) }
        }
        DeviceDb.close()
    }

    private fun ruleSql(
        id: String, slot: String, basis: String, dose: Double, severity: String = "standard",
        times: Double? = 2.0, period: String = "per_dose", unit: String = "mg",
    ) = """
        INSERT INTO dose_rule_engine (
            rule_id, key_code, computability_tier, calc_method_slot, route_norm, form_norm, release_type,
            population, indication_group, severity_tier, calc_basis, dose_min, dose_max, dose_unit_norm,
            dose_period, doses_per_day_min, doses_per_day_max, eff_age_min_m, eff_age_max_m,
            eff_weight_min_kg, eff_weight_max_kg, specificity_score, is_default_rule, renal_flag, hepatic_flag,
            source_dose_text
        ) VALUES (
            '$id', 'PD-CMB-9101', 'Tier 1 - Auto Calc', '$slot', 'oral', 'other', 'IR',
            'adult', 'general', '$severity', '$basis', $dose, $dose, '$unit',
            '$period', ${times ?: "NULL"}, ${times ?: "NULL"}, 0.0, 1200.0,
            0.0, 300.0, 100, 1, 0, 0,
            'test sentence'
        )
    """.trimIndent()

    private fun input(
        method: String, ageMonths: Double = 360.0, weightKg: Double? = 70.0,
        heightCm: Double? = 170.0, scr: Double? = 0.9, severity: String = "",
    ) = PatientCalcInput(
        method = method, ageMonths = ageMonths, weightKg = weightKg, heightCm = heightCm,
        serumCreatinine = scr, isFemale = false, indicationGroup = "general",
        severityTier = severity, hasRenalImpairment = null, hasHepaticImpairment = null,
    )

    // 1. Severity with no rule of its own.
    @Test
    fun aSeverityWithNoRuleRefusesInsteadOfBorrowingAnotherTier() {
        installPack(ruleSql("PD-S1", "fixed", "fixed", 500.0))
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("fixed", severity = "severe"))
        assertTrue(
            "a severe patient with no severe rule must be refused, not given the standard tier: $res",
            res is SingleDoseResult.OutOfCoverage,
        )
    }

    // 2. The cap has to survive the conversion to another pack.
    @Test
    fun anAlternativePackNeverRoundsPastTheCeiling() {
        // The picked tablet cannot carry 100 mg; a suspension of the same substance can, and pouring
        // 14.3 mL of 7 mg/mL is 100.1 mg - over the 100 mg the rule allows. The ceiling has to travel
        // into that conversion, so the pour is 14.2 mL and the printed amount stays at or under 100 mg.
        val picked = PlanProduct(isSolid = true, unitStrengthMg = 500.0, strengthLabel = "Tablet 500 mg")
        val alternative = PlanProduct(isSolid = false, mgPerMl = 7.0, strengthLabel = "Suspension 7 mg/mL")
        val line = DosePlanner.plan(
            listOf(planRule(dose = 100.0, times = 1.0)),
            PlanPatient(ageMonths = 360.0, weightKg = 70.0),
            picked.copy(alternatives = listOf(alternative)),
        ).groups.values.flatten().single()
        val high = line.dose?.highProduct
        if (high is DoseConversion.Result.Amount && high.ml != null) {
            assertTrue(
                "the alternative pack printed ${high.ml} mL x 7 mg/mL = ${high.ml!! * 7.0} mg against a 100 mg ceiling",
                high.ml!! * 7.0 <= 100.0 + 1e-9,
            )
        }
    }

    // 3. A clearance outside every band is a refusal, not the ordinary dose.
    @Test
    fun aClearanceOutsideEveryBandRefusesInsteadOfTheOrdinaryDose() {
        val normal = planRule(id = "PD-N", slot = "fixed", basis = "fixed", dose = 500.0, times = 2.0)
        val renal = planRule(
            id = "PD-R", slot = "renal", basis = "fixed", dose = 250.0, times = 2.0,
            crclMin = 0.0, crclMax = 30.0, text = "CrCl below 30 mL/min: 250 mg twice a day",
        )
        val patient = PlanPatient(ageMonths = 480.0, weightKg = 70.0, serumCreatinine = 0.9)
        val plan = DosePlanner.plan(listOf(normal, renal), patient, PlanProduct(mgPerMl = 50.0))
        assertTrue("the clearance was computed", plan.crcl != null && plan.crcl!! > 30.0)
        val ordinary = plan.groups.values.flatten().firstOrNull { it.ruleId == "PD-N" }!!
        assertNull(
            "a clearance of ${plan.crcl} mL/min is outside every renal band, so the ordinary dose must not print",
            ordinary.dose,
        )
        assertEquals(Block.RENAL_APPLIES, ordinary.block)
    }

    // 4. The daily cap has to hold at the highest frequency the patient may use.
    @Test
    fun aRangeFrequencyCapsAtTheFrequencyActuallyUsed() {
        val r = planRule(dose = 500.0, timesMin = 4.0, timesMax = 6.0, maxDaily = 2000.0)
        val line = DosePlanner.plan(
            listOf(r), PlanPatient(ageMonths = 480.0, weightKg = 70.0), PlanProduct(mgPerMl = 50.0),
        ).groups.values.flatten().single()
        val high = line.dose!!.high
        val times = line.timing!!.timesMax!!
        assertTrue("printed $high mg x $times = ${high * times} against a 2000 mg daily cap", high * times <= 2000.0 + 1e-9)
        line.maxTimesByCap?.let {
            assertTrue("maxTimesByCap $it allows ${it * high} mg", it * high <= 2000.0 + 1e-9)
        }
    }

    // 5a. No weight is ever assumed.
    @Test
    fun aWeightIsNeverAssumed() {
        installPack(ruleSql("PD-W", "age", "per_kg", 10.0))
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("age", weightKg = null))
        assertTrue("a per-kg rule with no weight must refuse, not multiply by 70 kg: $res", res is SingleDoseResult.MissingWeight)
    }

    // 5b. No body surface is ever assumed.
    @Test
    fun aBodySurfaceIsNeverAssumed() {
        installPack(ruleSql("PD-B", "age", "per_m2", 100.0))
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("age", heightCm = null))
        assertTrue("a per-m2 rule with no body surface must refuse, not multiply by 1 m2: $res", res is SingleDoseResult.MissingHeight)
    }

    private fun planRule(
        id: String = "PD-P", slot: String = "weight", basis: String = "fixed", dose: Double = 100.0,
        times: Double? = 2.0, timesMin: Double? = times, timesMax: Double? = times,
        unit: String = "mg", period: String? = "per_dose", maxSingle: Double? = null,
        maxDaily: Double? = null, crclMin: Double? = null, crclMax: Double? = null,
        text: String = "test sentence",
    ) = PlanRule(
        MatchedEngineRule(
            id, "PD-CMB-9101", null, null, "Tier 1", slot, "oral", "other", "", "general", "standard",
            basis, dose, dose, unit, period, null, null, timesMin, timesMax,
            maxSingle, maxSingle?.let { "mg" }, maxDaily, maxDaily?.let { "mg" }, false, false,
            null, null, text, null, null,
        ),
        0.0, 1200.0, 0.0, 300.0, crclMin, crclMax,
    )
}
