package com.younes.ypharma

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.json.JSONObject
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The body-surface-area frames for review, all from the real screen.
 *
 * The rule is a stub, built through the same parser the app uses on the real table, so each capture
 * exercises the screen's own arithmetic rather than a number written into the test. A weight of
 * 20 kg and a height of 110 cm give a BSA of 0.78 m2; at 500 mg per square metre that is 390.9 mg
 * per dose, and 195.4 mg when the same 500 mg is a daily amount split over two doses.
 *
 * The third frame leaves the height empty and captures the refusal instead of a number.
 *
 * Nothing here touches the network or the database, and DosePreviewOverride is null in the app.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class BsaShotTest {
    @get:Rule val rule = createComposeRule()

    /** A per-square-metre rule. `per` carries per-dose or per-day; dose_basis carries the basis. */
    private fun stub(per: String, mgPerM2: Double): DoseRule = ClinicalReference.parseRule(
        JSONObject(
            """
            {
              "id": 9001,
              "ingredient_key": "bsa_stub",
              "ingredient_label": "Stub per square metre",
              "dose_basis": "per_m2",
              "per": "$per",
              "mg_per_m2_low": $mgPerM2,
              "mg_per_m2_high": $mgPerM2,
              "dose_unit": "mg",
              "indication_key": "stub",
              "indication_en": "Stub indication, per square metre",
              "indication_ar": "دواعي اختبار، لكل متر مربع",
              "freq_en": "Every 12 hours",
              "freq_ar": "كل ١٢ ساعة",
              "population": "adult",
              "doses_per_day_max": 2,
              "review_status": "approved"
            }
            """.trimIndent()
        )
    )

    private fun render(doseRule: DoseRule) {
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.style = ThemeStyle.STANDARD
        DosePreviewOverride = DoseLookup.Rules(
            ingredientKey = "bsa_stub",
            ingredientLabel = "Stub per square metre",
            rules = listOf(doseRule),
            approval = null
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    Box(Modifier.fillMaxSize()) { DoseScreen(arabic = false, productId = 1L) }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test fun doseFromBsa() {
        render(stub(per = "dose", mgPerM2 = 500.0))
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("20")
        rule.onNodeWithContentDescription("Height (cm)").performTextInput("110")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-bsa-dose-en.png")
    }

    @Test fun dailyAmountFromBsa() {
        render(stub(per = "day", mgPerM2 = 500.0))
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("20")
        rule.onNodeWithContentDescription("Height (cm)").performTextInput("110")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-bsa-perday-en.png")
    }

    @Test fun refusalWithoutHeight() {
        render(stub(per = "dose", mgPerM2 = 500.0))
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("20")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-bsa-refusal-en.png")
    }


    /** A per-kilogram rule with the label's ceilings, the shape row 70117 has. */
    private fun stubPerKg(mgPerKg: Double, maxSingle: Double?, maxDaily: Double?): DoseRule =
        ClinicalReference.parseRule(
            JSONObject(
                """
                {
                  "id": 9002,
                  "ingredient_key": "cap_stub",
                  "ingredient_label": "Stub per kilogram",
                  "dose_basis": "per_dose",
                  "per": "dose",
                  "mg_per_kg_low": $mgPerKg,
                  "max_single_mg": ${maxSingle ?: "null"},
                  "max_daily_mg": ${maxDaily ?: "null"},
                  "dose_unit": "mg",
                  "indication_key": "stub",
                  "indication_en": "Stub indication, per kilogram",
                  "indication_ar": "دواعي اختبار، لكل كجم",
                  "freq_en": "Every 8 hours",
                  "freq_ar": "كل ٨ ساعات",
                  "population": "adult",
                  "doses_per_day_max": 3,
                  "review_status": "approved"
                }
                """.trimIndent()
            )
        )

    @Test fun ceilingShownWhenTheCalculationExceedsIt() {
        render(stubPerKg(mgPerKg = 35.0, maxSingle = 750.0, maxDaily = 2250.0))
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("70")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-cap-en.png")
    }

    @Test fun noCeilingMeansTheCalculationIsShown() {
        render(stubPerKg(mgPerKg = 35.0, maxSingle = null, maxDaily = null))
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("70")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-cap-none-en.png")
    }

    @After fun clearOverride() {
        DosePreviewOverride = null
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.style = ThemeStyle.STANDARD
    }
}
