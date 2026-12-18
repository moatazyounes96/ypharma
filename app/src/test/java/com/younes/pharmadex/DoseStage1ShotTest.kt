package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.ui.screens2.BgStyle
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Stage 1 of the dose calculator redesign: the header, the page background and the four progress
 * dashes, rendered once per theme so all four can be looked at rather than described.
 *
 * The state is seeded through the screen's own preview hook, exactly as DoseLayoutShotTest does, so
 * these frames prove the chrome and the theming, not the input path.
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
class DoseStage1ShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(name: String, glass: Boolean, dark: Boolean, weight: String?) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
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
            weightText = weight,
            ageMonthsText = "24",
            form = "Oral suspension",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        // settleForShot() advances the clock and then waits; a waitForIdle here would sit inside
        // the three lines ShotSettleGuardTest forbids before a capture.
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun stage1Light() = shoot("dose-stage1-light", glass = false, dark = false, weight = "20")

    @Test fun stage1Dark() = shoot("dose-stage1-dark", glass = false, dark = true, weight = "20")

    @Test fun stage1GlassDark() = shoot("dose-stage1-glass-dark", glass = true, dark = true, weight = "20")

    @Test fun stage1GlassLight() = shoot("dose-stage1-glass-light", glass = true, dark = false, weight = "20")

    /** The empty-weight state: the stepper must show stage 2, not 4. */
    @Test fun stage1AwaitingWeight() = shoot("dose-stage1-awaiting-weight", glass = false, dark = false, weight = null)
}
