package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * The millilitres on the dose card, against the number the card itself computed.
 *
 * Three concentrations existed for one product today — 50, 80 and 91.4 — and a frame carrying only
 * the answer could not say which one the app had divided by. A frame that carries its own input can
 * be checked; this test prints the concentration it used and compares the drawn string with the
 * arithmetic rather than with a constant, so a fixture with a hand-set strength cannot satisfy it.
 *
 * The live figure for أوجمنتين ٤٥٧ مجم/٥ مل is 80 mg/ml: the view hands a combination product its
 * component concentration (`clinical.component_concentration_v1`), not the combined 457/5 = 91.4.
 *
 * And a solid never draws a volume. The app computes its own millilitres from whatever concentration
 * it is handed, so a solid product with a non-null concentration would still draw one; that is the
 * case this asserts, because the database guard cannot see what the app computes.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseVolumeTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    /** The rule the live project holds for this product: 25–45 mg/kg/day in two doses. */
    private fun augmentinRule(formFilter: String = "oral_liquid", unitStrengthMg: Double? = null) = DoseRule(
        id = 193, ingredientKey = "amoxicillin_clavulanate", ingredientLabel = "Amoxicillin + Clavulanic acid",
        route = "oral", formFilter = formFilter, doseUnit = "mg", strengthRatio = "457 mg / 5 ml",
        unitStrengthMg = unitStrengthMg,
        indicationKey = "bacterial_infection_7to1",
        indicationEn = "Susceptible bacterial infection, 7:1 formulation",
        indicationAr = "عدوى بكتيرية حساسة، تركيبة 7:1",
        conditionEn = null, conditionAr = null, population = "child", doseBasis = "per_day",
        dosesPerDayMin = 2, dosesPerDayMax = 2, ageMinMonths = 3.0, ageMaxMonths = null,
        ageFloorAssumed = false, weightMinKg = null, weightMaxKg = null, weightFloorKg = null,
        weightFloorNote = null, mgPerKgLow = 25.0, mgPerKgHigh = 45.0, fixedMgLow = null,
        fixedMgHigh = null, intervalHours = 12.0, maxDosesPerDay = null,
        // Rule 193 carries no ceiling; a fixture that prints one is printing a number the database
        // does not have (see the note in SweepMatrixShotTest).
        maxSingleMg = null,
        maxDailyMg = null, maxMgPerKgPerDay = null,
        freqEn = "Every 12 hours", freqAr = "كل 12 ساعة", noteEn = null, noteAr = null,
        sourceTitle = null, sourcePublisher = null, sourceUrl = null, sourceSection = null,
        sourceQuote = "The usual dose is 25 mg/kg/day in two divided doses.",
        sourceQuoteAr = null, reviewStatus = "approved",
    )

    // The parameter is not called `rule`: that name is the JUnit Compose rule, and a parameter of the
    // same name hides it, which is how the first version failed to compile on `rule.setContent`.
    private fun render(
        doseRule: DoseRule,
        concentrationMgPerMl: Double?,
        weight: String = "18",
        // The dose lookup the app builds from api.dose_product_public: a combination carries the
        // component count and the name of the component its concentration belongs to. Without them
        // the card fails closed and draws no volume, which is the rule this test now has to state.
        ingredientCount: Int? = 1,
        component: String? = null,
    ) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            stage = 4,
            lookup = DoseLookup.Rules(
                ingredientKey = doseRule.ingredientKey,
                ingredientLabel = doseRule.ingredientLabel,
                rules = listOf(doseRule),
                approval = null,
                concentrationMgPerMl = concentrationMgPerMl,
                ingredientCount = ingredientCount,
                concentrationComponent = component,
            ),
            weightText = weight,
            ageMonthsText = "36",
            form = if (doseRule.formFilter.contains("solid", true)) "Tablets" else "Oral suspension",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
    }

    private fun textOf(tag: String): String {
        val nodes = rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        if (nodes.isEmpty()) return ""
        val cfg = nodes.first().config
        cfg.getOrNull(SemanticsProperties.EditableText)?.let { return it.text }
        cfg.getOrNull(SemanticsProperties.Text)?.let { return it.joinToString("") { t -> t.text } }
        return ""
    }

    @Test
    fun theLiquidDrawsTheVolumeItsOwnArithmeticProduces() {
        val concentration = 80.0
        val doseRule = augmentinRule()
        // Augmentin is a combination, and the view serves it the amoxicillin component's
        // concentration and names that component - 80 mg/ml of amoxicillin for 457 mg/5 ml.
        render(doseRule, concentration, ingredientCount = 2, component = "amoxicillin")

        // The card's own inputs: 18 kg at the rule's low end, divided by its own dose count.
        val perDose = doseRule.amountPerDose(18.0, 2)?.first ?: error("the rule produced no per-dose amount")
        val expectedMl = BigDecimal(perDose / concentration).setScale(1, RoundingMode.HALF_UP)
        val drawn = textOf("dose-amount")

        println("DOSE-VOLUME concentration=$concentration perDose=$perDose expectedMl=$expectedMl drawn=$drawn")

        assertTrue("the card drew nothing at dose-amount", drawn.isNotBlank())
        assertTrue(
            "the card drew \"$drawn\" but its own arithmetic gives $expectedMl ml " +
                "($perDose mg / $concentration mg per ml)",
            drawn.contains(expectedMl.toPlainString()),
        )
        assertTrue("the card must say the unit: \"$drawn\"", drawn.contains("مل"))
    }

    @Test
    fun aSolidNeverDrawsAMillilitre() {
        // A solid with a concentration handed to it: the shape the app could still get wrong, because
        // it computes its own volume from whatever concentration it is given.
        val doseRule = augmentinRule(formFilter = "oral_solid", unitStrengthMg = 500.0)
        render(doseRule, 80.0)

        val drawn = textOf("dose-amount")
        println("DOSE-SOLID drawn=$drawn")
        assertTrue("the card drew nothing at dose-amount", drawn.isNotBlank())
        assertFalse("a solid form must not draw a volume: \"$drawn\"", drawn.contains("مل"))
        assertTrue("a solid must draw tablets: \"$drawn\"", drawn.contains("قرص") || drawn.contains("أقراص"))
    }

    @Test
    fun noConcentrationLeavesTheCardInMilligrams() {
        render(augmentinRule(), null)
        val drawn = textOf("dose-amount")
        println("DOSE-NOCONC drawn=$drawn")
        assertTrue("the card drew nothing at dose-amount", drawn.isNotBlank())
        assertFalse("with no concentration the card must not invent a volume: \"$drawn\"", drawn.contains("مل"))
        assertTrue("the card must stay in milligrams: \"$drawn\"", drawn.contains("مجم"))
    }
}
