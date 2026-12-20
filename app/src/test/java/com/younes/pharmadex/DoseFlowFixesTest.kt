package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The three defects he reported from his own phone on 18 Dec 2026, each pinned:
 * a recent medicine does nothing when tapped, a 50 kg weight is refused on Augmentin, and the
 * weight method sends him to another page that then asks for the age.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseFlowFixesTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    internal fun augmentin() = DoseLookup.Rules(
        ingredientKey = "amoxicillin_clavulanate",
        ingredientLabel = "Amoxicillin + Clavulanic acid",
        rules = listOf(
            DoseRule(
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
            ),
        ),
        approval = null,
    )

    private fun screen() {
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
    }

    @Test
    fun aFiftyKiloWeightIsAcceptedAndHeldOnAugmentin() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = augmentin(),
            stage = 2,
            method = "weight",
            form = "Oral suspension",
        )
        screen()
        rule.onNodeWithTag("dose-field:weight").performTextInput("50")
        rule.waitForIdle()
        // The value is held: the read-out beside the field says 50 kg, and nothing calls it out of
        // range. Before the fix the read-out fell back to "—" and the range line appeared.
        rule.onNodeWithText("50 كجم").assertIsDisplayed()
        assertEquals(
            "no out-of-range line",
            0,
            rule.onAllNodesWithText("الوزن المدعوم في الحاسبة بين 5 و 150 كجم").fetchSemanticsNodes().size,
        )
    }

    @Test
    fun theWeightMethodCalculatesWithoutAskingForTheAge() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = augmentin(),
            stage = 4,
            method = "weight",
            weightText = "50",
            form = "Oral suspension",
        )
        screen()
        rule.waitForIdle()
        // The calculation happened on this screen, and the age question did not come back.
        rule.onNodeWithTag("dose-amount").assertIsDisplayed()
        assertEquals(
            "the age is not asked for again",
            0,
            rule.onAllNodesWithText("أدخل العمر").fetchSemanticsNodes().size,
        )
    }

    @Test
    fun tappingARecentMedicineRunsItsSearch() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = augmentin(),
            stage = 1,
            recent = listOf(3431L to "Augmentin"),
        )
        screen()
        assertEquals(
            "one chip before the tap",
            1,
            rule.onAllNodesWithText("Augmentin").fetchSemanticsNodes().size,
        )
        rule.onNodeWithText("Augmentin").performClick()
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        // The tap put the medicine's name into the search field, which is what makes the screen
        // run that search: before the fix the tap set a selection and left the field empty, so no
        // search was ever started. Two nodes now carry the name - the chip and the field.
        val typed = rule.onNode(hasSetTextAction())
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("the name is now in the search field", "Augmentin", typed)
    }
}
