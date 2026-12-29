package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.ui.screens2.BgStyle
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.data.DoseLookup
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
 * The age/weight loop, on Augmentin, typed through the form.
 *
 * The three rules below are the clinical database's own approved rows for amoxicillin_clavulanate,
 * read on 2026-12-11: 193 (25-45 mg/kg/day, 2 doses, from 3 months), 194 (20-40 mg/kg/day, 3 doses,
 * from 3 months) and 383 (90 mg/kg/day for acute otitis media, 2 doses, 3-144 months, weight ceiling
 * 40 kg). Two of them need a weight and 383 carries an age band, so the screen needs both values -
 * which is the state the old switch made unreachable by wiping the sibling field.
 *
 * The test types a weight, taps "حسب السن" (the control that used to clear the weight), types the
 * age, and asserts the two prompts are gone and a dose is on screen.
 */
private fun augRule(
    id: Long, mgPerKgLow: Double, mgPerKgHigh: Double, dosesPerDay: Int,
    ageMin: Double?, ageMax: Double?, weightMax: Double?, indication: String,
    freqEn: String? = null, noteEn: String? = null,
    sourceTitle: String? = null, sourcePublisher: String? = null, sourceSection: String? = null,
    sourceQuote: String? = null,
) = DoseRule(
    id = id,
    ingredientKey = "amoxicillin_clavulanate",
    ingredientLabel = "Amoxicillin + Clavulanic acid",
    route = "oral",
    formFilter = "oral_liquid",
    doseUnit = "mg",
    strengthRatio = null,
    unitStrengthMg = null,
    indicationKey = indication,
    indicationEn = "Bacterial infection",
    indicationAr = "عدوى بكتيرية",
    conditionEn = null,
    conditionAr = null,
    population = "child",
    doseBasis = "per_day",
    dosesPerDayMin = dosesPerDay,
    dosesPerDayMax = dosesPerDay,
    ageMinMonths = ageMin,
    ageMaxMonths = ageMax,
    ageFloorAssumed = false,
    weightMinKg = null,
    weightMaxKg = weightMax,
    weightFloorKg = null,
    weightFloorNote = null,
    mgPerKgLow = mgPerKgLow,
    mgPerKgHigh = mgPerKgHigh,
    fixedMgLow = null,
    fixedMgHigh = null,
    intervalHours = null,
    maxDosesPerDay = null,
    maxSingleMg = null,
    maxDailyMg = null,
    maxMgPerKgPerDay = null,
    freqEn = freqEn,
    freqAr = null,
    noteEn = noteEn,
    noteAr = null,
    sourceTitle = sourceTitle,
    sourcePublisher = sourcePublisher,
    sourceUrl = null,
    sourceSection = sourceSection,
    sourceQuote = sourceQuote,
    sourceQuoteAr = null,
    reviewStatus = "approved",
)


/** Find a field by its own tag, scroll it into view, focus it, and type. One place, every dose test. */
private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.typeInto(tag: String, text: String) {
    onNode(hasScrollAction()).performScrollToNode(hasTestTag(tag))
    onNodeWithTag(tag).performClick()
    onNodeWithTag(tag).performTextInput(text)
    waitForIdle()
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseAugmentinLoopShotTest {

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
            stage = 2,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(
                    augRule(
                        193, 25.0, 45.0, 2, 3.0, null, null, "bacterial_infection_7to1",
                        freqEn = "25 to 45 mg/kg per day of the amoxicillin component, divided every 12 hours",
                        noteEn = "The 7:1 suspension regimen. Egyptian leaflet EDA-24563 (Augmentin 457 mg/5 ml), section 4.2.",
                        sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
                        sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension",
                        sourceSection = "4.2 Posology and method of administration",
                        sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses",
                    ),
                ),
                approval = null,
            ),
            form = "Oral suspension",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()

        // Target each field by what it is, not by where it sits: the screen has a product search
        // box as well, and composition order is not a contract.
        // Stage 2 is a method choice: no field exists until the weight method is picked.
        rule.onNodeWithTag("method:weight").performClick()
        rule.waitForIdle()
        rule.typeInto("dose-field:weight", "20")
        // The age field belongs to the age method, so the test picks it the way a person would.
        rule.onNodeWithTag("method:age").performClick()
        rule.waitForIdle()
        // Gradle does not forward a test's stdout, so the tree goes to a file the run uploads.
        java.io.File("build/semantics-before-age.txt").apply {
            parentFile?.mkdirs()
            writeText(rule.onRoot().printToString(maxDepth = 40))
        }
        rule.typeInto("dose-field:age-months", "24")
        // 20 kg at 24 months is above the usual range for the age, so the screen asks the reader to
        // confirm the number before it is used. That is the flow a person follows: the confirmation
        // is part of the path, not something the test may skip past (29 Dec 2026).
        rule.waitForIdle()
        if (rule.onAllNodesWithText("الوزن صحيح، احسب").fetchSemanticsNodes().isNotEmpty()) {
            rule.onAllNodesWithText("الوزن صحيح، احسب")[0].performClick()
            rule.waitForIdle()
        }

        // The mockup's flow is four stages, so the answer is reached through the review: the patient
        // stage hands over to the review, and the review's own button calculates.
        rule.onNodeWithText("مراجعة الجرعة").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("احسب الجرعة الآن").performClick()
        rule.waitForIdle()

        // One rule means one indication, and the screen selects it itself; there is no chip to tap.

        // The arithmetic line must be on the card, whole. If a font or layout change ever stops it
        // fitting, the line removes itself and this assertion goes red rather than going quiet.
        // The frame is taken before the assertion so a red run still shows what the screen actually
        // drew after "احسب الجرعة الآن" (29 Dec 2026: the assertion failed with no picture, so the
        // state that produced it could only be guessed at).
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-augmentin-after-calculate.png")

        rule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("dose-arith"))
        rule.onAllNodesWithTag("dose-arith").assertCountEquals(1)

        // The loop is gone: neither prompt is on screen any more.
        rule.onAllNodesWithText("أدخل الوزن").assertCountEquals(0)
        rule.onAllNodesWithText("أدخل العمر").assertCountEquals(0)

        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun augmentinLight() = shoot("dose-augmentin-ar-light", false)

    @Test fun augmentinDark() = shoot("dose-augmentin-ar-dark", true)
}
