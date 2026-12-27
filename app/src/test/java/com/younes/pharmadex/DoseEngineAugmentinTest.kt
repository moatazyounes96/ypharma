package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.DoseCoverageProfile
import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.data.PatientCalcInput
import com.younes.pharmadex.data.SingleDoseResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The dose the phone reported as missing, proved on the engine itself.
 *
 * He reported, from the phone on 19 Dec 2026, that Augmentin showed "no verified dose for this age
 * group" above a card listing every age group as covered. The cause was in the app, not the pack:
 * a missing age was replaced with 300 months, so every rule's own age band refused it. The emulator
 * proof cannot run on this repository (44 runs, none green), so the proof lives here, against the
 * pack's own numbers for Augmentin read straight out of dose_rule_engine:
 *
 *   PD-CDOSE-00004  weight  age 3-144 months  weight 0-40 kg  45 mg/kg per dose, every 12 h
 *   PD-CDOSE-00005  weight  age 3-144 months  weight 0-40 kg  25 mg/kg per dose, every 12 h
 *   PD-CDOSE-00003  weight  age 1-3 months    weight 0-300 kg 30 mg/kg per dose, every 12 h
 *
 * A 5-year-old (60 months) weighing 20 kg falls in the 3-144 month band, so the top rule is the
 * 45 mg/kg one: 45 x 20 = 900 mg per dose, twice a day. The test asserts that number, the missing
 * age, and the pack's own weight limit (60 kg is outside 0-40, and the engine must say so).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DoseEngineAugmentinTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val cov = DoseCoverageProfile(
        keyCode = "PD-CMB-0232",
        routeNorm = "oral",
        formNorm = "other",
        releaseType = "IR",
        availableMethods = listOf("weight", "renal", "fixed"),
        defaultMethod = "weight",
        coversInfant = true,
        coversChild = true,
        coversAdolescent = true,
        coversAdult = true,
        hasRenalRule = true,
        hasHepaticRule = false,
        needsIndicationPick = true,
        needsSeverityPick = true,
    )

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Doses.dbName).delete()
    }

    /**
     * The indication PD-CDOSE-00004 itself carries. Since the 25 Dec guard, an input with no
     * indication is refused with indication_required before any rule is compared, so every case
     * that is about a dose, an age or a weight limit has to pass the indication its rule carries.
     * The guard keeps its own case below, which passes none on purpose.
     */
    private val AUGMENTIN_MIDDLE_EAR = "التهاب الأذن الوسطى، التهاب الجيوب الأنفية، عدوى الجهاز التنفسي السفلي، والعدوى الأشد"

    /** The three weight rules the pack carries for Augmentin, with the pack's own values. */
    private fun installPack() {
        val f = File(ctx.filesDir, DeviceDb.Part.Doses.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL(
                """
                CREATE TABLE dose_rule_engine (
                    rule_id TEXT, key_code TEXT, name_ar TEXT, name_en TEXT,
                    computability_tier TEXT, calc_method_slot TEXT, route_norm TEXT, form_norm TEXT,
                    release_type TEXT,
                    population TEXT, indication_group TEXT, severity_tier TEXT, calc_basis TEXT,
                    dose_min REAL, dose_max REAL, dose_unit_norm TEXT, dose_period TEXT,
                    interval_hours_min REAL, interval_hours_max REAL,
                    doses_per_day_min REAL, doses_per_day_max REAL,
                    max_single_val REAL, max_single_unit TEXT, max_daily_val REAL, max_daily_unit TEXT,
                    renal_flag INTEGER, hepatic_flag INTEGER, rewritten_ar TEXT, rewritten_en TEXT,
                    source_dose_text TEXT, source_freq_text TEXT, source_note TEXT,
                    specificity_score INTEGER, is_default_rule INTEGER,
                    eff_age_min_m REAL, eff_age_max_m REAL,
                    eff_weight_min_kg REAL, eff_weight_max_kg REAL,
                    crcl_min REAL, crcl_max REAL,
                    -- Added 25 Dec 2026: methodBands reads these, and without them the whole query
                    -- throws and the screen gets no band at all (the -1.0 and the NPE the tests hit).
                    population_ar TEXT,
                    has_explicit_weight INTEGER
                )
                """.trimIndent()
            )
            fun rule(
                id: String, indication: String, severity: String,
                mgPerKg: Double, spec: Int, isDefault: Int,
                ageMin: Double, ageMax: Double, wMin: Double, wMax: Double,
                form: String,
            ) {
                db.execSQL(
                    """
                    INSERT INTO dose_rule_engine VALUES (
                        ?, 'PD-CMB-0232', 'أموكسيسيلين + حمض الكلافولانيك', 'Amoxicillin + Clavulanic acid',
                        'Tier 1 - Auto Calc', 'weight', 'oral', ?, 'IR', 'child', ?, ?, 'per_kg',
                        ?, ?, 'mg', 'per_dose', 12.0, 12.0, 2.0, 2.0,
                        NULL, NULL, NULL, NULL, 0, 0, NULL, NULL, NULL, NULL, NULL,
                        ?, ?, ?, ?, ?, ?, NULL, NULL, NULL, 1
                    )
                    """.trimIndent(),
                    arrayOf(
                        id, form, indication, severity, mgPerKg, mgPerKg, spec, isDefault,
                        ageMin, ageMax, wMin, wMax,
                    ),
                )
            }
            rule(
                "PD-CDOSE-00004", "التهاب الأذن الوسطى، التهاب الجيوب الأنفية، عدوى الجهاز التنفسي السفلي، والعدوى الأشد",
                "severe", 45.0, 104, 1, 3.0, 144.0, 0.0, 40.0, "other",
            )
            rule(
                "PD-CDOSE-00005", "عدوى أقل شدة", "severe", 25.0, 104, 0, 3.0, 144.0, 0.0, 40.0, "other",
            )
            rule(
                "PD-CDOSE-00003", "العدوى البكتيرية", "standard", 30.0, 65, 1, 1.0, 3.0, 0.0, 300.0, "syrup",
            )
        }
        DeviceDb.close()
    }

    private fun input(
        ageMonths: Double?,
        weightKg: Double?,
        indication: String? = AUGMENTIN_MIDDLE_EAR,
    ) = PatientCalcInput(
        method = "weight",
        ageMonths = ageMonths,
        weightKg = weightKg,
        heightCm = null,
        serumCreatinine = null,
        isFemale = false,
        indicationGroup = indication,
        severityTier = "standard",
        hasRenalImpairment = false,
        hasHepaticImpairment = false,
    )

    @Test
    fun aFiveYearOldAt20kgGetsANumber() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 20.0))
        assertTrue("the engine did not compute for Augmentin at 20 kg and 5 years: $res", res is SingleDoseResult.Computed)
        val computed = res as SingleDoseResult.Computed
        assertEquals("PD-CDOSE-00004", computed.rule.ruleId)
        assertEquals("the single dose for 45 mg/kg at 20 kg", 900.0, computed.singleDoseLow, 0.001)
        assertEquals(900.0, computed.singleDoseHigh, 0.001)
        assertEquals("mg", computed.unit)
        assertEquals("two doses a day of 900 mg", 1800.0, computed.dailyTotalLow, 0.001)
    }

    @Test
    fun withoutAnAgeThereIsNoInventedPatient() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = null, weightKg = 20.0))
        assertEquals(
            "a missing age must be reported as missing, not answered with a dose",
            SingleDoseResult.MissingAge,
            res,
        )
    }

    /**
     * The 25 Dec guard, kept as its own case: with no indication chosen the engine refuses and says
     * why, instead of comparing the patient against a rule that belongs to another indication.
     */
    @Test
    fun withoutAnIndicationTheEngineRefusesAndSaysWhy() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 20.0, indication = null))
        assertTrue("an input with no indication must be refused: $res", res is SingleDoseResult.OutOfCoverage)
        assertEquals(
            "the refusal must name the indication guard, not hide behind 'sources do not cover this age'",
            "indication_required",
            (res as SingleDoseResult.OutOfCoverage).reason,
        )
    }

    @Test
    fun thePacksOwnWeightLimitRefuses60kg() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 60.0))
        assertTrue(
            "60 kg is outside the pack's 0-40 kg band for this method, so the engine must not answer: $res",
            res is SingleDoseResult.OutOfCoverage,
        )
    }

    /**
     * The typed number is the patient's, so the screen never rewrites it (main, 19 Dec 2026): 67 kg
     * against a 40 kg limit stays 67 on screen and the answer is withheld. Rounding it down to 40
     * would have answered a dose for a patient who does not exist.
     */
    @Test
    fun sixtySevenKilosIsRefusedNotQuietlyRoundedToForty() {
        installPack()
        val res = DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 67.0))
        assertTrue(
            "67 kg is outside the pack's 0-40 kg band; the engine must withhold the dose, not compute one for 40 kg: $res",
            res is SingleDoseResult.OutOfCoverage,
        )
    }

    /** The edges of the band are inside it, and one step past each edge is outside. */
    @Test
    fun theBandEdgesAreInsideAndOneStepPastIsOutside() {
        installPack()
        val bands = DoseEngine.methodBands(ctx, cov)
        val range = com.younes.pharmadex.ui.screens2.engineRangeFor(bands, "weight", 60.0)!!
        assertEquals(0.0, range.weightMinKg ?: -1.0, 0.001)
        assertEquals(40.0, range.weightMaxKg ?: -1.0, 0.001)
        assertEquals(1.0, range.ageMinMonths ?: -1.0, 0.001)
        assertEquals(144.0, range.ageMaxMonths ?: -1.0, 0.001)

        assertTrue(
            "40 kg is the top of the band and must answer",
            DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 40.0))
                !is SingleDoseResult.OutOfCoverage,
        )
        assertTrue(
            "40.1 kg is past the band and must be refused",
            DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 60.0, weightKg = 40.1))
                is SingleDoseResult.OutOfCoverage,
        )
        assertTrue(
            "144 months is the top of the age band and must answer",
            DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 144.0, weightKg = 30.0))
                !is SingleDoseResult.OutOfCoverage,
        )
        assertTrue(
            "145 months is past the age band and must be refused",
            DoseEngine.matchAndCalculate(ctx, cov, input(ageMonths = 145.0, weightKg = 30.0))
                is SingleDoseResult.OutOfCoverage,
        )
    }

    /**
     * A typed number reaches the engine whole: every digit of a multi-digit entry survives, in the
     * digits the reader typed. The field parses with the same function, so this is the parse the
     * screen uses.
     */
    @Test
    fun aTypedMultiDigitNumberKeepsEveryDigit() {
        val parse: (String) -> Double? = { text ->
            com.younes.pharmadex.ui.screens2.normalizeDigits(text.trim())
                .replace('\u066B', '.').replace('\u060C', '.').replace(',', '.')
                .toDoubleOrNull()
        }
        assertEquals(67.0, parse("67") ?: -1.0, 0.001)
        assertEquals(67.0, parse("\u0666\u0667") ?: -1.0, 0.001)
        assertEquals(144.0, parse("144") ?: -1.0, 0.001)
        assertEquals(40.0, parse("40") ?: -1.0, 0.001)
    }

    /**
     * The range the screen shows beside the field comes from these bands, so this is the same fact
     * the UI reads: at 5 years the weight limit is the pack's 0-40 kg, not the 0-300 kg that the
     * infant rule carries.
     */
    @Test
    fun theWeightLimitFollowsTheAgeBand() {
        installPack()
        val bands = DoseEngine.methodBands(ctx, cov)
        val atFiveYears = com.younes.pharmadex.ui.screens2.engineRangeFor(bands, "weight", 60.0)
        assertEquals(0.0, atFiveYears?.weightMinKg ?: -1.0, 0.001)
        assertEquals(40.0, atFiveYears?.weightMaxKg ?: -1.0, 0.001)
        // The age band is the union of the method's own bands, which is what the field shows before
        // an age is typed: the infant rule starts at one month, the other two at three.
        assertEquals(1.0, atFiveYears?.ageMinMonths ?: -1.0, 0.001)
        assertEquals(144.0, atFiveYears?.ageMaxMonths ?: -1.0, 0.001)
    }
}
