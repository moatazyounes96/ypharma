package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.NormRule
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The four reviewed tiers, on the Arabic screen, one frame each.
 *
 * Test-only and synthetic: every fixture here is built in this file, and each frame names its own
 * tier in the product line at the top so a picture cannot be mistaken for a real medicine. The
 * assertions matter as much as the pictures - a frame of the wrong wording still looks like a frame,
 * so each test also checks that the words it is supposed to prove are actually on the screen.
 *
 * What each frame has to show:
 * 1 the figure, with the reviewed sentence as one quiet line beneath it;
 * 2 the same, with the renal caution inside the answer card, not behind a tap;
 * 3 the reviewed sentence as the answer, with no figure at all;
 * 4 the affirmative "no dose applies" card, which is an answer and not a refusal.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseTierFramesShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    /** A fixed 500 mg tablet, twice a day: the simplest rule that produces a number without a patient. */
    private fun fixedRule(norm: List<NormRule>) = DoseRule(
        id = 9001,
        ingredientKey = "tier_probe",
        ingredientLabel = "Tier probe",
        route = "oral",
        formFilter = "oral_solid",
        doseUnit = "mg",
        strengthRatio = null,
        unitStrengthMg = 500.0,
        indicationKey = "general",
        indicationEn = "General",
        indicationAr = "عام",
        conditionEn = null,
        conditionAr = null,
        population = "any",
        doseBasis = "per_dose",
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        ageMinMonths = null,
        ageMaxMonths = null,
        ageFloorAssumed = false,
        weightMinKg = null,
        weightMaxKg = null,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = null,
        mgPerKgHigh = null,
        fixedMgLow = 500.0,
        fixedMgHigh = 500.0,
        intervalHours = 12.0,
        maxDosesPerDay = 2.0,
        maxSingleMg = 500.0,
        maxDailyMg = 1000.0,
        maxMgPerKgPerDay = null,
        freqEn = "Every 12 hours",
        freqAr = "كل ١٢ ساعة",
        noteEn = null,
        noteAr = null,
        sourceTitle = null,
        sourcePublisher = null,
        sourceUrl = null,
        sourceSection = null,
        sourceQuote = null,
        sourceQuoteAr = null,
        reviewStatus = "approved",
        norm = norm,
    )

    private fun shoot(name: String, lookup: DoseLookup, productName: String) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            stage = 4,
            lookup = lookup,
            form = "Tablet",
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = productName)
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    private fun onScreen(text: String): Boolean =
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun tierOneShowsTheFigureAndTheSentenceBeneathIt() {
        val probe = fixedRule(
            listOf(NormRule(ruleId = 9001, tier = 1, rewrittenAr = "٥٠٠ مجم كل ١٢ ساعة حسب الحاجة")),
        )
        shoot(
            "dose-tier1",
            DoseLookup.Rules(
                ingredientKey = probe.ingredientKey,
                ingredientLabel = probe.ingredientLabel,
                rules = listOf(probe),
                approval = null,
            ),
            "TIER-1 frame",
        )
        assertTrue("the figure has to be on the card", onScreen("500"))
        assertTrue("the reviewed sentence belongs beneath it", onScreen("حسب الحاجة"))
    }

    @Test
    fun tierTwoCarriesTheRenalCautionInsideTheAnswer() {
        val probe = fixedRule(
            listOf(
                NormRule(
                    ruleId = 9001, tier = 2, renal = true,
                    rewrittenAr = "٤٥٠ مجم كل ١٢ ساعة حسب الحاجة",
                ),
            ),
        )
        shoot(
            "dose-tier2",
            DoseLookup.Rules(
                ingredientKey = probe.ingredientKey,
                ingredientLabel = probe.ingredientLabel,
                rules = listOf(probe),
                approval = null,
            ),
            "TIER-2 frame",
        )
        assertTrue("the caution must be visible without a tap", onScreen("وظائف الكلى"))
        assertTrue("the figure is still the answer", onScreen("500"))
    }

    @Test
    fun tierThreeIsTheSentenceAndNoFigure() {
        shoot(
            "dose-tier3",
            DoseLookup.TextOnly(
                sentenceEn = "Dose is set by kidney function. Review with the prescriber.",
                sentenceAr = "الجرعة تحددها وظائف الكلى، راجع الطبيب قبل الصرف.",
            ),
            "TIER-3 frame",
        )
        assertTrue("the reviewed sentence is the answer", onScreen("تحددها وظائف الكلى"))
    }

    @Test
    fun tierFourIsAnAnswerNotARefusal() {
        shoot("dose-tier4", DoseLookup.NoDose, "TIER-4 frame")
        assertTrue("the affirmative card has to be there", onScreen("لا تُوجد جرعة لهذا المستحضر"))
    }
}
