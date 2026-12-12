package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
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
 * The layout frame: the dose screen with the switch gone, weight and age stacked, and the
 * arithmetic line under the dose.
 *
 * State is seeded through the screen's own test hook rather than typed, so this frame proves the
 * layout and the arithmetic line, not the input path. The typing proof is a separate test.
 *
 * The rule is the clinical database's row 193 for amoxicillin_clavulanate, read 2026-12-11:
 * 25-45 mg/kg/day of the amoxicillin component in two divided doses from 3 months, source Egyptian
 * leaflet EDA-24563 (Augmentin 457 mg/5 ml), section 4.2. At 20 kg: 20 x 25 / 2 = 250 mg and
 * 20 x 45 / 2 = 450 mg per dose.
 */
private fun aug193() = DoseRule(
    id = 193,
    ingredientKey = "amoxicillin_clavulanate",
    ingredientLabel = "Amoxicillin + Clavulanic acid",
    route = "oral",
    formFilter = "oral_liquid",
    doseUnit = "mg",
    strengthRatio = null,
    unitStrengthMg = null,
    indicationKey = "bacterial_infection_7to1",
    indicationEn = "Susceptible bacterial infection, 7:1 formulation",
    indicationAr = "عدوى بكتيرية حساسة، تركيبة ٧:١",
    conditionEn = null,
    conditionAr = null,
    population = "child",
    doseBasis = "per_day",
    dosesPerDayMin = 2,
    dosesPerDayMax = 2,
    ageMinMonths = 3.0,
    ageMaxMonths = null,
    ageFloorAssumed = false,
    weightMinKg = null,
    weightMaxKg = null,
    weightFloorKg = null,
    weightFloorNote = null,
    mgPerKgLow = 25.0,
    mgPerKgHigh = 45.0,
    fixedMgLow = null,
    fixedMgHigh = null,
    intervalHours = null,
    maxDosesPerDay = null,
    maxSingleMg = null,
    maxDailyMg = null,
    maxMgPerKgPerDay = null,
    freqEn = "25 to 45 mg/kg per day of the amoxicillin component, divided every 12 hours",
    freqAr = null,
    noteEn = null,
    noteAr = null,
    sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
    sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension",
    sourceUrl = null,
    sourceSection = "4.2 Posology and method of administration",
    sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses",
    sourceQuoteAr = null,
    reviewStatus = "approved",
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseLayoutShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(name: String, dark: Boolean) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(aug193()),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
        )
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        // The arithmetic line must be on the card, whole, or the fit rule removed it.
        rule.onAllNodesWithTag("dose-arith").assertCountEquals(1)
        rule.settleForShot()
        rule.captureShotFrame("$name.png")
    }

    @Test fun layoutLight() = shoot("dose-layout-ar-light", false)

    @Test fun layoutDark() = shoot("dose-layout-ar-dark", true)
}
