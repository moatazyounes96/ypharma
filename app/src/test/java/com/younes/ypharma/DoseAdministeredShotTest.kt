package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The administered amount on the dose card: millilitres for a liquid, tablets for a solid.
 *
 * Both rules are the clinical database's own approved rows, read 2026-12-11:
 *   193 amoxicillin_clavulanate, child, 25-45 mg/kg/day in two divided doses from 3 months,
 *       source Egyptian leaflet EDA-24563 (Augmentin 457 mg/5 ml), section 4.2.
 *   419 amoxicillin, adult, 750 mg per dose.
 * The Augmentin concentration is the product's own: 457 mg per 5 ml = 91.4 mg/ml, so 250 mg is
 * 2.7 ml and 450 mg is 4.9 ml. The tablet frame uses a 500 mg tablet, so 750 mg is one and a half.
 */
private fun rule193() = DoseRule(
    id = 193, ingredientKey = "amoxicillin_clavulanate", ingredientLabel = "Amoxicillin + Clavulanic acid",
    route = "oral", formFilter = "oral_liquid", doseUnit = "mg", strengthRatio = null, unitStrengthMg = null,
    indicationKey = "bacterial_infection_7to1",
    indicationEn = "Susceptible bacterial infection, 7:1 formulation",
    indicationAr = "عدوى بكتيرية حساسة، تركيبة ٧:١",
    conditionEn = null, conditionAr = null, population = "child", doseBasis = "per_day",
    dosesPerDayMin = 2, dosesPerDayMax = 2, ageMinMonths = 3.0, ageMaxMonths = null, ageFloorAssumed = false,
    weightMinKg = null, weightMaxKg = null, weightFloorKg = null, weightFloorNote = null,
    mgPerKgLow = 25.0, mgPerKgHigh = 45.0, fixedMgLow = null, fixedMgHigh = null, intervalHours = null,
    maxDosesPerDay = null, maxSingleMg = null, maxDailyMg = null, maxMgPerKgPerDay = null,
    freqEn = "25 to 45 mg/kg per day of the amoxicillin component, divided every 12 hours", freqAr = null,
    noteEn = null, noteAr = null,
    sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
    sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension", sourceUrl = null,
    sourceSection = "4.2 Posology and method of administration",
    sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses",
    sourceQuoteAr = null, reviewStatus = "approved",
)

private fun rule419() = DoseRule(
    id = 419, ingredientKey = "amoxicillin", ingredientLabel = "Amoxicillin",
    route = "oral", formFilter = "oral_solid", doseUnit = "mg", strengthRatio = null, unitStrengthMg = 500.0,
    indicationKey = "bacterial_infection", indicationEn = "Bacterial infection", indicationAr = "عدوى بكتيرية",
    conditionEn = null, conditionAr = null, population = "adult", doseBasis = "per_dose",
    dosesPerDayMin = 3, dosesPerDayMax = 3, ageMinMonths = 144.0, ageMaxMonths = null, ageFloorAssumed = false,
    weightMinKg = null, weightMaxKg = null, weightFloorKg = null, weightFloorNote = null,
    mgPerKgLow = null, mgPerKgHigh = null, fixedMgLow = 750.0, fixedMgHigh = 750.0, intervalHours = null,
    maxDosesPerDay = null, maxSingleMg = null, maxDailyMg = null, maxMgPerKgPerDay = null,
    freqEn = "750 mg three times a day", freqAr = null, noteEn = null, noteAr = null,
    sourceTitle = "Egyptian leaflet - Amoxicillin 500 mg capsules", sourcePublisher = "Amoxicillin 500 mg capsules",
    sourceUrl = null, sourceSection = "4.2 Posology and method of administration", sourceQuote = "750 mg every 8 hours",
    sourceQuoteAr = null, reviewStatus = "approved",
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseAdministeredShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(name: String, dark: Boolean, r: DoseRule, weight: String, ageMonths: String, mgPerMl: Double?) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = r.ingredientKey,
                ingredientLabel = r.ingredientLabel,
                rules = listOf(r),
                approval = null,
                concentrationMgPerMl = mgPerMl,
            ),
            weightText = weight,
            ageMonthsText = ageMonths,
            form = if (r.formFilter.contains("solid")) "Tablet" else "Oral suspension",
        )
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = if (r.id == 193L) "Augmentin" else "Amoxicillin")
                }
            }
        }
        rule.waitForIdle()
        // The arithmetic line only exists for a per-kg rule; a fixed dose has no mg/kg working.
        if (r.mgPerKgLow != null) rule.onAllNodesWithTag("dose-arith").assertCountEquals(1)
        rule.settleForShot()
        rule.captureShotFrame("$name.png")
    }

    // Augmentin 457 mg/5 ml = 91.4 mg/ml: 250-450 mg is 2.7-4.9 ml, every 12 hours.
    @Test fun liquidLight() = shoot("dose-admin-liquid-ar-light", false, rule193(), "20", "24", 91.4)
    @Test fun liquidDark() = shoot("dose-admin-liquid-ar-dark", true, rule193(), "20", "24", 91.4)

    // A 500 mg tablet: 750 mg is one and a half tablets, every 8 hours.
    @Test fun tabletLight() = shoot("dose-admin-tablet-ar-light", false, rule419(), "20", "240", null)

    // The same liquid rule with no concentration on record: mg only, and the card says why.
    @Test fun noStrengthLight() = shoot("dose-admin-nostrength-ar-light", false, rule193(), "20", "24", null)
}
