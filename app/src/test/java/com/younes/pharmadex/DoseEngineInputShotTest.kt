package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.DoseCoverageProfile
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.ProductDose
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The three states main asked to see with his own eyes (19 Dec 2026), rendered from the real
 * screen on the real engine path: the pack on disk, the picker, the range, the answer.
 *
 * The frames come from the app's own composable, not a mock: the coverage is the pack's row for the
 * medicine, the method counts and the bands are read out of dose_rule_engine by the same calls the
 * phone makes. The only thing a frame supplies is the coverage itself, because a frame has no
 * catalogue to resolve a product id against.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1600dp-port-mdpi-keyshidden-nonav")
class DoseEngineInputShotTest {

    @get:Rule val rule = createComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val augmentin = DoseCoverageProfile(
        keyCode = "PD-CMB-0232", routeNorm = "oral", formNorm = "other", releaseType = "IR",
        availableMethods = listOf("weight", "renal", "fixed"), defaultMethod = "weight",
        coversInfant = true, coversChild = true, coversAdolescent = true, coversAdult = true,
        hasRenalRule = true, hasHepaticRule = false, needsIndicationPick = true, needsSeverityPick = true,
    )

    /** A medicine that really carries a by-age method, so the age mode has something under it. */
    private val ageProduct = DoseCoverageProfile(
        keyCode = "PD-ING-2207", routeNorm = "oral", formNorm = "other", releaseType = "IR",
        availableMethods = listOf("weight", "age", "fixed"), defaultMethod = "weight",
        coversInfant = false, coversChild = true, coversAdolescent = true, coversAdult = true,
        hasRenalRule = false, hasHepaticRule = false, needsIndicationPick = false, needsSeverityPick = false,
    )

    @After
    fun tearDown() {
        DosePreviewOverride = null
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Doses.dbName).delete()
    }

    private fun installPack() {
        val f = File(ctx.filesDir, DeviceDb.Part.Doses.dbName)
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL(
                """
                CREATE TABLE dose_rule_engine (
                    rule_id TEXT, key_code TEXT, name_ar TEXT, name_en TEXT,
                    computability_tier TEXT, calc_method_slot TEXT, route_norm TEXT, form_norm TEXT,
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
                    crcl_min REAL, crcl_max REAL
                )
                """.trimIndent()
            )
            fun rule(
                id: String, key: String, method: String, indication: String, severity: String,
                mg: Double, spec: Int, isDefault: Int,
                ageMin: Double, ageMax: Double, wMin: Double, wMax: Double,
            ) {
                db.execSQL(
                    """
                    INSERT INTO dose_rule_engine VALUES (
                        ?, ?, 'أموكسيسيلين + حمض الكلافولانيك', 'Amoxicillin + Clavulanic acid',
                        'Tier 1 - Auto Calc', ?, 'oral', 'other', 'child', ?, ?, 'per_kg',
                        ?, ?, 'mg', 'per_dose', 12.0, 12.0, 2.0, 2.0,
                        NULL, NULL, NULL, NULL, 0, 0, NULL, NULL, NULL, NULL, NULL,
                        ?, ?, ?, ?, ?, ?, NULL, NULL
                    )
                    """.trimIndent(),
                    arrayOf(id, key, method, indication, severity, mg, mg, spec, isDefault, ageMin, ageMax, wMin, wMax),
                )
            }
            // Augmentin's own weight rules, from the pack.
            rule("PD-CDOSE-00004", "PD-CMB-0232", "weight", "التهاب الأذن الوسطى، التهاب الجيوب الأنفية، عدوى الجهاز التنفسي السفلي، والعدوى الأشد", "severe", 45.0, 104, 1, 3.0, 144.0, 0.0, 40.0)
            rule("PD-CDOSE-00005", "PD-CMB-0232", "weight", "عدوى أقل شدة", "severe", 25.0, 104, 0, 3.0, 144.0, 0.0, 40.0)
            rule("PD-CDOSE-00003", "PD-CMB-0232", "weight", "العدوى البكتيرية", "standard", 30.0, 65, 1, 1.0, 3.0, 0.0, 300.0)
            // The by-age medicine: one weight rule and two age bands.
            rule("PD-AGE-00001", "PD-ING-2207", "weight", "الوقاية اليومية", "standard", 12.0, 80, 1, 12.0, 144.0, 0.0, 45.0)
            rule("PD-AGE-00002", "PD-ING-2207", "age", "الوقاية اليومية", "standard", 250.0, 90, 1, 24.0, 144.0, 0.0, 60.0)
            rule("PD-AGE-00003", "PD-ING-2207", "age", "حالات أقل شدة", "standard", 125.0, 85, 0, 24.0, 144.0, 0.0, 60.0)
        }
        DeviceDb.close()
    }

    private fun open(coverage: DoseCoverageProfile, name: String) {
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Generic(
                ProductDose(
                    pdMed = coverage.keyCode,
                    tradeNameAr = name,
                    tradeNameEn = name,
                    combinationType = "منفرد",
                    ingredientCodes = null,
                    ruleCount = 3,
                    weightRuleCount = 1,
                    ageRuleCount = 2,
                    fixedRuleCount = 0,
                    rules = emptyList(),
                )
            ),
            form = "أقراص",
            stage = 2,
            coverage = coverage,
        )
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = name)
                }
            }
        }
        rule.waitForIdle()
    }

    private fun typeInto(tag: String, text: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
        rule.onNodeWithTag(tag).performClick()
        rule.onNodeWithTag(tag).performTextInput(text)
        rule.waitForIdle()
    }

    @Test
    fun weightModeWith20kgAnd5Years() {
        installPack()
        open(augmentin, "أوجمنتين")
        // Method first, then the inputs (main, 12:05).
        rule.onNodeWithTag("method:weight").performClick()
        rule.waitForIdle()
        // The inputs have their own page now: the method step opens it (owner, 24 Dec 2026).
        rule.onNodeWithTag("open-inputs").performClick()
        rule.waitForIdle()
        // The age opens the weight: its band comes from the age slice (owner, 24 Dec 2026).
        typeInto("engine-input-age-years", "5")
        typeInto("engine-input-weight", "20")
        rule.settleForShot()
        rule.onRoot().captureRoboImage("engine-01-weight-20kg-5y.png")
    }

    @Test
    fun theAnswerAt20kgAnd5Years() {
        installPack()
        open(augmentin, "أوجمنتين")
        rule.onNodeWithTag("method:weight").performClick()
        rule.waitForIdle()
        // The inputs have their own page now: the method step opens it (owner, 24 Dec 2026).
        rule.onNodeWithTag("open-inputs").performClick()
        rule.waitForIdle()
        // The age opens the weight: its band comes from the age slice (owner, 24 Dec 2026).
        typeInto("engine-input-age-years", "5")
        typeInto("engine-input-weight", "20")
        rule.onAllNodes(hasText("مراجعة قبل الحساب", substring = true)).onFirst().performClick()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("engine-02-answer-20kg-5y.png")
    }

    @Test
    fun ageModeWith5Years() {
        installPack()
        open(ageProduct, "فيتامين د")
        rule.onNodeWithTag("method:age").performClick()
        rule.waitForIdle()
        // The inputs have their own page now: the method step opens it (owner, 24 Dec 2026).
        rule.onNodeWithTag("open-inputs").performClick()
        // settleForShot below is the gate; an unbounded waitForIdle this close to the capture is the
        // 60s hang the guard exists to stop.
        typeInto("engine-input-age-years", "5")
        rule.settleForShot()
        rule.onRoot().captureRoboImage("engine-03-age-5y.png")
    }

    @Test
    fun outsideThePacksWeightLimit() {
        installPack()
        open(augmentin, "أوجمنتين")
        rule.onNodeWithTag("method:weight").performClick()
        rule.waitForIdle()
        // The inputs have their own page now: the method step opens it (owner, 24 Dec 2026).
        rule.onNodeWithTag("open-inputs").performClick()
        rule.waitForIdle()
        typeInto("engine-input-age-years", "5")
        typeInto("engine-input-weight", "60")
        rule.settleForShot()
        rule.onRoot().captureRoboImage("engine-04-out-of-range-60kg.png")
    }
}
