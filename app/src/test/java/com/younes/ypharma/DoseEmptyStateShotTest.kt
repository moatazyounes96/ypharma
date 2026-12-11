package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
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

/** PROPOSAL FRAME, not a shipped behaviour: the dose card with nothing typed, so main can show
 *  the cold-open state before and after the thumb rests at the track's minimum. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseEmptyStateShotTest {

    @get:Rule val rule = createComposeRule()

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
                // A real approved rule, so the empty state is the one a parent actually sees:
                // the product is chosen, nothing is typed yet, and the card asks for the weight
                // rather than talking about missing review.
                rules = listOf(
                    DoseRule(
                        id = 193, ingredientKey = "amoxicillin_clavulanate",
                        ingredientLabel = "Amoxicillin + Clavulanic acid",
                        route = "oral", formFilter = "oral_liquid", doseUnit = "mg", strengthRatio = null,
                        unitStrengthMg = null, indicationKey = "bacterial_infection_7to1",
                        indicationEn = "Susceptible bacterial infection, 7:1 formulation",
                        indicationAr = "عدوى بكتيرية حساسة، تركيبة ٧:١",
                        conditionEn = null, conditionAr = null, population = "child", doseBasis = "per_day",
                        dosesPerDayMin = 2, dosesPerDayMax = 2, ageMinMonths = 3.0, ageMaxMonths = null,
                        ageFloorAssumed = false, weightMinKg = null, weightMaxKg = null, weightFloorKg = null,
                        weightFloorNote = null, mgPerKgLow = 25.0, mgPerKgHigh = 45.0, fixedMgLow = null,
                        fixedMgHigh = null, intervalHours = null, maxDosesPerDay = null, maxSingleMg = null,
                        maxDailyMg = null, maxMgPerKgPerDay = null,
                        freqEn = "25 to 45 mg/kg per day, divided every 12 hours", freqAr = null,
                        noteEn = null, noteAr = null,
                        sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
                        sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension",
                        sourceUrl = null, sourceSection = "4.2 Posology and method of administration",
                        sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day",
                        sourceQuoteAr = null, reviewStatus = "approved",
                    ),
                ),
                approval = null,
                concentrationMgPerMl = null,
            ),
            weightText = "",
            ageMonthsText = "",
            form = "Oral suspension",
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        // settleForShot() is the gate; a waitForIdle here sits within three lines of the capture and
        // ShotSettleGuardTest fails the build for it (run 48890542514).
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun emptyStateLight() = shoot("dose-empty-state-ar-light", dark = false)

    @Test fun emptyStateDark() = shoot("dose-empty-state-ar-dark", dark = true)
}
