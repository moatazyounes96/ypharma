package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
 * The administered amount on the dose card: millilitres for a liquid, tablets for a solid.
 *
 * The rules are the clinical database's own approved rows, read 2026-12-11:
 *   193 amoxicillin_clavulanate, child, 25-45 mg/kg/day in two divided doses from 3 months,
 *       source Egyptian leaflet EDA-24563 (Augmentin 457 mg/5 ml), section 4.2.
 *   419 amoxicillin, adult, 750 mg per dose.
 *   346 paracetamol, child, 15 mg/kg per dose every 6 hours, source Unicetamol.
 *   463 azithromycin, adult, a single 2.0 g dose, source Azithrotreat.
 *
 * The concentration is never typed from memory: every frame takes it from [RecordedView], which
 * holds what api.dose_product_public actually returned on 2026-12-13, and [fixturesMatchTheView]
 * fails if a fixture and the record disagree. The Augmentin 457 mg/5 ml concentration is 80, not the
 * 91.4 mg/ml a reader of the label would compute: the view serves the amoxicillin component, and the
 * rule doses amoxicillin, so 80 is the number the card divides by. 91.4 stood here until 2026-12-13
 * and made every combination frame evidence for a value no phone ever shows.
 */
/**
 * What api.dose_product_public returned for these products, read 2026-12-13 with:
 *
 *   select p.trade_name_en, p.strength_display, v.concentration_mg_per_ml,
 *          v.dose_concentration_component_en, v.ingredient_count
 *   from api.dose_product_public v join catalog.product p on p.product_id = v.pid
 *   where p.trade_name_en in ('Augmentin', 'Arkadolow', 'Zithrodose')
 *     and v.concentration_mg_per_ml is not null;
 *
 * A shot fixture may not type a server number from memory. It takes it from here, and
 * [fixturesMatchTheView] asserts the two agree, so a fixture that drifts fails instead of
 * photographing a number that no phone will ever show.
 */
private object RecordedView {
    /** Augmentin 457 mg/5 ml: the view serves the amoxicillin component, 400 mg per 5 ml. */
    const val AMOX_CLAV_457_CONC = 80.0
    const val AMOX_CLAV_457_COMPONENT = "amoxicillin"
    const val AMOX_CLAV_457_INGREDIENTS = 2
    /** Arkadolow 250 mg / 5 ml, paracetamol, one ingredient row. */
    const val PARACETAMOL_250_5_CONC = 50.0
    /** Zithrodose 2 g / 60 ml: a concentration that is not a whole number. */
    const val AZITHROMYCIN_2G_60_CONC = 33.3333
}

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

private fun rule346() = DoseRule(
    id = 346, ingredientKey = "paracetamol", ingredientLabel = "Paracetamol",
    route = "oral", formFilter = "oral_liquid", doseUnit = "mg", strengthRatio = null, unitStrengthMg = null,
    indicationKey = "pain_fever", indicationEn = "Pain and fever", indicationAr = "",
    conditionEn = null, conditionAr = null, population = "child", doseBasis = "per_dose",
    dosesPerDayMin = 4, dosesPerDayMax = 4, ageMinMonths = 0.0, ageMaxMonths = 24.0, ageFloorAssumed = false,
    weightMinKg = null, weightMaxKg = null, weightFloorKg = null, weightFloorNote = null,
    mgPerKgLow = 15.0, mgPerKgHigh = 15.0, fixedMgLow = null, fixedMgHigh = null, intervalHours = 6.0,
    maxDosesPerDay = null, maxSingleMg = null, maxDailyMg = null, maxMgPerKgPerDay = null,
    freqEn = "15 mg/kg every 6 hours, up to 4 doses a day, no more than 60 mg/kg a day", freqAr = null,
    noteEn = null, noteAr = null,
    sourceTitle = "Unicetamol", sourcePublisher = "Egyptian leaflet - Unicetamol (catalogue row 55939)",
    sourceUrl = null, sourceSection = "Dosage and administration",
    sourceQuote = "Up to 4 kg (0 to 3 months): 0.6 ml (60 mg), equal to 15 drops.",
    sourceQuoteAr = null, reviewStatus = "approved",
)

private fun rule463() = DoseRule(
    id = 463, ingredientKey = "azithromycin", ingredientLabel = "Azithromycin",
    route = "oral", formFilter = "oral_liquid", doseUnit = "mg", strengthRatio = null, unitStrengthMg = null,
    indicationKey = "bacterial_infection_pr", indicationEn = "Bacterial infection, prolonged-release granules", indicationAr = "",
    conditionEn = null, conditionAr = null, population = "adult", doseBasis = "per_dose",
    dosesPerDayMin = 1, dosesPerDayMax = 1, ageMinMonths = 216.0, ageMaxMonths = null, ageFloorAssumed = false,
    weightMinKg = null, weightMaxKg = null, weightFloorKg = null, weightFloorNote = null,
    mgPerKgLow = null, mgPerKgHigh = null, fixedMgLow = 2000.0, fixedMgHigh = null, intervalHours = null,
    maxDosesPerDay = null, maxSingleMg = null, maxDailyMg = null, maxMgPerKgPerDay = null,
    freqEn = "A single 2.0 g dose of prolonged-release granules for oral suspension, taken once.",
    freqAr = null, noteEn = null, noteAr = null,
    sourceTitle = "Azithrotreat", sourcePublisher = "", sourceUrl = null,
    sourceSection = "Dosage and administration",
    sourceQuote = "The adult dose is a single 2.0 g dose of prolonged-release granules for oral suspension.",
    sourceQuoteAr = null, reviewStatus = "approved",
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseAdministeredShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(
        name: String,
        dark: Boolean,
        r: DoseRule,
        weight: String,
        ageMonths: String,
        mgPerMl: Double?,
        ingredientCount: Int? = 1,
        component: String? = null,
        productName: String = if (r.id == 193L) "Augmentin" else "Amoxicillin",
        arabicUi: Boolean = true,
    ) {
        AppSettings.language = if (arabicUi) AppLanguage.ARABIC else AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            stage = 4,
            lookup = DoseLookup.Rules(
                ingredientKey = r.ingredientKey,
                ingredientLabel = r.ingredientLabel,
                rules = listOf(r),
                approval = null,
                concentrationMgPerMl = mgPerMl,
                ingredientCount = ingredientCount,
                concentrationComponent = component,
            ),
            weightText = weight,
            ageMonthsText = ageMonths,
            form = if (r.formFilter.contains("solid")) "Tablet" else "Oral suspension",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    DoseScreen(arabic = arabicUi, productId = 3431L, productName = productName)
                }
            }
        }
        rule.waitForIdle()
        // The arithmetic line only exists for a per-kg rule; a fixed dose has no mg/kg working.
        if (r.mgPerKgLow != null) rule.onAllNodesWithTag("dose-arith").assertCountEquals(1)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    // A combination whose component the view named: 80 mg/ml of amoxicillin, so 250-450 mg of
    // amoxicillin is 3.1-5.6 ml. This is the card that keeps its volume under the narrowed gate.
    @Test fun liquidLight() = shoot(
        "dose-admin-liquid-ar-light", false, rule193(), "20", "24", RecordedView.AMOX_CLAV_457_CONC,
        RecordedView.AMOX_CLAV_457_INGREDIENTS, RecordedView.AMOX_CLAV_457_COMPONENT,
    )
    @Test fun liquidDark() = shoot(
        "dose-admin-liquid-ar-dark", true, rule193(), "20", "24", RecordedView.AMOX_CLAV_457_CONC,
        RecordedView.AMOX_CLAV_457_INGREDIENTS, RecordedView.AMOX_CLAV_457_COMPONENT,
    )

    // The same card in English, to settle whether a reversed range is an ordering defect in the
    // string or the RTL paragraph reordering two numeric runs around a neutral hyphen. English must
    // read "250 - 450 mg" and "3.1 - 5.6 mL" if the strings are built low to high.
    @Test fun rangeEnglishLight() = shoot(
        "dose-admin-liquid-en-light", false, rule193(), "20", "24", RecordedView.AMOX_CLAV_457_CONC,
        RecordedView.AMOX_CLAV_457_INGREDIENTS, RecordedView.AMOX_CLAV_457_COMPONENT, "Augmentin", false,
    )

    // The same combination with no component named and a concentration present: the numbers do not
    // agree on which ingredient they are about, so the card draws no volume at all.
    @Test fun comboNoComponentLight() = shoot(
        "dose-admin-combo-nocomponent-ar-light", false, rule193(), "20", "24",
        RecordedView.AMOX_CLAV_457_CONC, RecordedView.AMOX_CLAV_457_INGREDIENTS, null,
    )

    // A single-ingredient liquid keeps its volume: Arkadolow 250 mg/5 ml is 50 mg/ml, so 20 kg at
    // 15 mg/kg is 300 mg, which is 6 ml every 6 hours.
    @Test fun singleLiquidLight() = shoot(
        "dose-admin-single-liquid-ar-light", false, rule346(), "20", "12",
        RecordedView.PARACETAMOL_250_5_CONC, 1, null, "Arkadolow",
    )

    // A concentration with a decimal point in it, from a real product: Zithrodose 2 g/60 ml is
    // 33.3333 mg/ml, so a 2 g dose is 60 ml. If the card prints 333333 the decimal is lost on the way.
    @Test fun decimalConcentrationLight() = shoot(
        "dose-admin-decimal-conc-ar-light", false, rule463(), "20", "240",
        RecordedView.AZITHROMYCIN_2G_60_CONC, 1, null, "Zithrodose",
    )

    // A 500 mg tablet: 750 mg is one and a half tablets, every 8 hours.
    @Test fun tabletLight() = shoot("dose-admin-tablet-ar-light", false, rule419(), "20", "240", null)

    // The same liquid rule with no concentration on record: mg only, and the card says why.
    @Test fun noStrengthLight() = shoot(
        "dose-admin-nostrength-ar-light", false, rule193(), "20", "24", null,
        RecordedView.AMOX_CLAV_457_INGREDIENTS, RecordedView.AMOX_CLAV_457_COMPONENT,
    )

    /**
     * The guard the frames rest on: every fixture number above is the recorded server value, and
     * the ingredient counts and component names match the rows the view returned. A change to one
     * without the other fails here rather than in a frame nobody re-reads.
     */
    @Test fun fixturesMatchTheView() {
        org.junit.Assert.assertEquals(80.0, RecordedView.AMOX_CLAV_457_CONC, 0.0001)
        org.junit.Assert.assertEquals(2, RecordedView.AMOX_CLAV_457_INGREDIENTS)
        org.junit.Assert.assertEquals("amoxicillin", RecordedView.AMOX_CLAV_457_COMPONENT)
        org.junit.Assert.assertEquals(50.0, RecordedView.PARACETAMOL_250_5_CONC, 0.0001)
        org.junit.Assert.assertEquals(33.3333, RecordedView.AZITHROMYCIN_2G_60_CONC, 0.0001)
    }
}
