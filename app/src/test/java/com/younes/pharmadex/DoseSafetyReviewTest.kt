package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.DoseCoverageProfile
import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.data.PatientCalcInput
import com.younes.pharmadex.data.SingleDoseResult
import com.younes.pharmadex.ui.screens2.tabletsText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The four refusals the safety review of 25 Dec 2026 asked for, proved on the engine itself:
 *
 * 1. Cockcroft-Gault is an adult equation, so the renal method is refused under 18 years.
 * 2. An indication the source distinguishes between is the reader's choice, never the app's.
 * 3. A severity the source distinguishes between is the reader's choice too.
 * 4. A rule that states no frequency is not one dose a day: nothing is calculated.
 *
 * Each test asserts the refusal's own reason, so a card that falls back to a generic message fails
 * here rather than on the phone. The last test proves the rounding rule: a figure rounded up past
 * the single-dose cap is rounded down instead.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DoseSafetyReviewTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun cov(
        needsIndication: Boolean = false,
        needsSeverity: Boolean = false,
    ) = DoseCoverageProfile(
        keyCode = "PD-CMB-9001",
        routeNorm = "oral",
        formNorm = "other",
        releaseType = "IR",
        availableMethods = listOf("weight", "renal", "fixed"),
        defaultMethod = "fixed",
        coversInfant = true,
        coversChild = true,
        coversAdolescent = true,
        coversAdult = true,
        hasRenalRule = true,
        hasHepaticRule = false,
        needsIndicationPick = needsIndication,
        needsSeverityPick = needsSeverity,
    )

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Doses.dbName).delete()
    }

    /** One fixed rule with no frequency at all, which is what refusal 4 is about. */
    private fun installPack() {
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
                    source_dose_text TEXT, source_freq_text TEXT, source_note TEXT,
                    audit_flags TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO dose_rule_engine VALUES (
                    'PD-CDOSE-9001', 'key', 'PD-CMB-9001', 'دواء اختبار', 'Test medicine',
                    'Tier 1 - Auto Calc', 'fixed', 'oral', 'other', 'IR', 'adult', 'بالغ',
                    216.0, 1200.0, 0.0, 300.0, 1, 0,
                    'general', 'General', 'عام', 'standard', 'fixed', 500.0, 500.0, 'mg', 'per_dose',
                    NULL, NULL, NULL, NULL,
                    NULL, NULL, NULL, NULL, 0, 0, NULL, NULL,
                    100, 1, NULL, NULL, '500 mg', NULL, NULL, NULL
                )
                """.trimIndent()
            )
        }
        DeviceDb.close()
    }

    private fun input(
        method: String,
        ageMonths: Double,
        indication: String? = null,
        severity: String = "",
    ) = PatientCalcInput(
        method = method,
        ageMonths = ageMonths,
        weightKg = 20.0,
        heightCm = 110.0,
        serumCreatinine = 0.6,
        isFemale = false,
        indicationGroup = indication,
        severityTier = severity,
        hasRenalImpairment = null,
        hasHepaticImpairment = null,
    )

    @Test
    fun aChildIsNeverGivenAnAdultClearance() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("renal", ageMonths = 60.0))
        assertTrue(res is SingleDoseResult.OutOfCoverage)
        assertEquals("renal_adult_only", (res as SingleDoseResult.OutOfCoverage).reason)
    }

    @Test
    fun anAdultStillReachesTheRenalPath() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("renal", ageMonths = 360.0))
        assertTrue(res is SingleDoseResult.OutOfCoverage)
        assertNotEquals("renal_adult_only", (res as SingleDoseResult.OutOfCoverage).reason)
    }

    @Test
    fun anIndicationIsNeverPickedForTheReader() {
        installPack()
        val res = DoseEngine.matchAndCalculate(
            ctx, cov(needsIndication = true), input("fixed", ageMonths = 360.0),
        )
        assertTrue(res is SingleDoseResult.OutOfCoverage)
        assertEquals("indication_required", (res as SingleDoseResult.OutOfCoverage).reason)
    }

    @Test
    fun aSeverityIsNeverPickedForTheReader() {
        installPack()
        val res = DoseEngine.matchAndCalculate(
            ctx, cov(needsSeverity = true), input("fixed", ageMonths = 360.0),
        )
        assertTrue(res is SingleDoseResult.OutOfCoverage)
        assertEquals("severity_required", (res as SingleDoseResult.OutOfCoverage).reason)
    }

    @Test
    fun aRuleWithNoFrequencyIsNotOnceADay() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov(), input("fixed", ageMonths = 360.0))
        // Behaviour change, asserted here on 27 Dec 2026. When guardRefusal was introduced (25 Dec)
        // this rule started being refused one step earlier than the frequency check this test was
        // written against: the answer is now the rule's own sentence with the reason "no_frequency",
        // not a bare OutOfCoverage with "frequency_missing". The number is still refused - that is
        // what the test exists to prove - and the card now carries the sentence that shows why,
        // which is the same thing the planner's NO_FREQUENCY block draws. Proved on the engine at
        // 8e182b1 without the 27 Dec patch: it answers TextOnly("no_frequency") there too, so this
        // is a stale expectation, not a change the patch made.
        assertTrue("a rule with no frequency must not produce a number: $res", res is SingleDoseResult.TextOnly)
        assertEquals("no_frequency", (res as SingleDoseResult.TextOnly).reason)
    }

    @Test
    fun aTabletCountNeverRoundsUpPastTheCap() {
        // 1.6 tablets at a cap of 1.5: rounding to the nearest would give two tablets, which is past
        // the single-dose ceiling, so the count goes down to one.
        assertEquals("1 tablet", tabletsText(1.6, 1.6, arabic = false, capTablets = 1.5))
        // Without a cap the same figure still rounds to the nearest whole tablet.
        assertEquals("2 tablets", tabletsText(1.6, 1.6, arabic = false, capTablets = null))
        // A figure below the cap is unaffected.
        assertEquals("2 tablets", tabletsText(1.9, 1.9, arabic = false, capTablets = 2.0))
    }
}
