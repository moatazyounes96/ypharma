package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The dose card for a product whose own strength is a concentration.
 *
 * Four frames, each from the real screen and the real RuleCard:
 *  - gains: DEPAPALIN oral solution, 20 mg/ml, against the approved 150 mg/day pregabalin liquid
 *    rule, so the card prints "150 mg = 8 ml of 20 mg/ml" (rule 445, leaflet-sourced).
 *  - gains, Arabic: the same card in an RTL layout, which is where the Arabic sentence and the
 *    unit letters reorder if the string is wrong. The string is the proof, the frame is the check.
 *  - loses: Schizoswab, aripiprazole oral solution 1 mg/ml, which draws 10/15 mg on the app's card
 *    today from a rule the resolver refuses; this is the state after rule_applies follows the
 *    resolver, and the card is gone.
 *  - unchanged: an amoxicillin suspension that answers today with the volume line it always had,
 *    so the rest of the cards can be seen not to have moved.
 *
 * The values are the live rows' own: 20 mg/ml and 150 mg from rule 445, 91.4 mg/ml from the
 * Augmentin suspension. Nothing here writes to the app's data.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class DoseConcentrationShotTest {
    @get:Rule val rule = createComposeRule()

    private fun pregabalinRule() = DoseRule(
        id = 445L,
        ingredientKey = "pregabalin",
        ingredientLabel = "Pregabalin",
        route = "oral",
        formFilter = "oral_liquid",
        doseUnit = "mg",
        strengthRatio = null,
        unitStrengthMg = 20.0,
        indicationKey = "neuropathic_pain",
        indicationEn = "Neuropathic pain",
        indicationAr = "ألم الأعصاب",
        conditionEn = null,
        conditionAr = null,
        population = "adult",
        doseBasis = "per_day",
        dosesPerDayMin = null,
        dosesPerDayMax = null,
        ageMinMonths = 216.0,
        ageMaxMonths = null,
        ageFloorAssumed = false,
        weightMinKg = null,
        weightMaxKg = null,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = null,
        mgPerKgHigh = null,
        fixedMgLow = 150.0,
        fixedMgHigh = 150.0,
        intervalHours = 8.0,
        maxDosesPerDay = null,
        maxSingleMg = null,
        maxDailyMg = 300.0,
        maxMgPerKgPerDay = null,
        freqEn = "Begin at 50 mg three times a day, which is 150 mg a day.",
        freqAr = "ابدأ بـ ٥٠ مجم ثلاث مرات يومياً، أي ١٥٠ مجم يومياً.",
        noteEn = null,
        noteAr = null,
        sourceTitle = "Lyrica oral solution SmPC",
        sourcePublisher = "Egyptian leaflet - Lyrica 20 mg/ml oral solution",
        sourceUrl = null,
        sourceSection = "4.2 Posology",
        sourceQuote = "150 mg a day given as two or three divided doses.",
        sourceQuoteAr = null,
        reviewStatus = "approved",
    )

    private fun amoxRule() = pregabalinRule().copy(
        id = 350L,
        ingredientKey = "amoxicillin",
        ingredientLabel = "Amoxicillin",
        formFilter = "oral_liquid",
        unitStrengthMg = 91.4,
        indicationKey = "standard",
        indicationEn = "Standard paediatric dose",
        indicationAr = "الجرعة القياسية للأطفال",
        population = "child",
        doseBasis = "per_dose",
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        ageMinMonths = 3.0,
        ageMaxMonths = 144.0,
        mgPerKgLow = 25.0,
        mgPerKgHigh = 25.0,
        fixedMgLow = null,
        fixedMgHigh = null,
        intervalHours = 12.0,
        maxDosesPerDay = 2.0,
        maxDailyMg = null,
        // The rule is dosed per administration, so the frequency text says per dose. The first
        // version said "per day in two divided doses" while the value was per dose, which made the
        // control card look like it disagreed with itself: 450 mg a dose at 18 kg is 25 mg/kg a dose.
        freqEn = "25 mg/kg per dose, twice daily.",
        freqAr = "٢٥ مجم/كجم لكل جرعة، مرتين يومياً.",
        sourceTitle = "Augmentin SmPC",
        sourcePublisher = "Egyptian leaflet - Augmentin 457 mg/5 ml powder for oral suspension",
    )

    @Before
    fun install() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    @After
    fun clear() {
        DosePreviewOverride = null
    }

    private fun setLookup(lookup: DoseLookup, form: String, weight: String? = null, age: String? = null) {
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = lookup,
            weightText = weight,
            ageMonthsText = age,
            form = form,
            recent = emptyList(),
        )
    }

    private fun shot(name: String, arabic: Boolean, screen: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) { screen() }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-conc-$name.png")
    }

    /** Gains a card: 20 mg/ml solution, 150 mg a day, so the card carries the conversion. */
    @Test
    fun gainsEnglish() {
        setLookup(
            DoseLookup.Rules("pregabalin", "Pregabalin", listOf(pregabalinRule()), null, 20.0, true),
            form = "Oral Solution",
            // The rule's own floor is 216 months; without an age the screen stops at "Enter the age"
            // and the card is never drawn, which is what the first attempt rendered.
            age = "240",
        )
        shot("gains-en", arabic = false) { DoseScreen(arabic = false, productId = 6674L, productName = "DEPAPALIN oral solution") }
    }

    /** The same card in Arabic: the bidi check. */
    @Test
    fun gainsArabic() {
        setLookup(
            DoseLookup.Rules("pregabalin", "Pregabalin", listOf(pregabalinRule()), null, 20.0, true),
            form = "محلول فموي",
            age = "240",
        )
        shot("gains-ar", arabic = true) { DoseScreen(arabic = true, productId = 6674L, productName = "ديبابالين محلول فموي") }
    }

    private fun amoxClavRule() = amoxRule().copy(
        id = 193L,
        ingredientKey = "amoxicillin_clavulanate",
        ingredientLabel = "Amoxicillin + clavulanic acid",
        doseBasis = "per_day",
        mgPerKgLow = 25.0,
        mgPerKgHigh = 45.0,
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        freqEn = "25 to 45 mg/kg/day every 12 hours",
        freqAr = "٢٥ إلى ٤٥ مجم/كجم/يوم كل ١٢ ساعة",
        sourceTitle = "Augmentin SmPC",
        sourcePublisher = "Egyptian leaflet - Augmentin 457 mg/5 ml",
    )

    /**
     * The combination case: the rule doses amoxicillin per kg, and the concentration on the card is
     * the amoxicillin component (80 mg/ml for a 457/5 pack), not the 91.4 total. A 25 to 45 mg/kg/day
     * regimen at 18 kg in two doses is 225 to 405 mg a dose, which is 2.81 to 5.06 ml at 80 mg/ml.
     */
    @Test
    fun combinationEnglish() {
        setLookup(
            DoseLookup.Rules("amoxicillin_clavulanate", "Amoxicillin + clavulanic acid",
                listOf(amoxClavRule()), null, 80.0, true, "amoxicillin", "أموكسيسيلين"),
            form = "Powder for oral suspension",
            weight = "18",
            age = "36",
        )
        shot("combo-en", arabic = false) { DoseScreen(arabic = false, productId = 4012L, productName = "Augmentin 457 mg/5 ml") }
    }

    @Test
    fun combinationArabic() {
        setLookup(
            DoseLookup.Rules("amoxicillin_clavulanate", "Amoxicillin + clavulanic acid",
                listOf(amoxClavRule()), null, 80.0, true, "amoxicillin", "أموكسيسيلين"),
            form = "مسحوق لمعلق فموي",
            weight = "18",
            age = "36",
        )
        shot("combo-ar", arabic = true) { DoseScreen(arabic = true, productId = 4012L, productName = "أوجمنتين ٤٥٧ مجم/٥ مل") }
    }

    /** Loses a card: the combination/scoped refusal the resolver gives, so no dose is drawn. */
    @Test
    fun losesArabic() {
        setLookup(
            DoseLookup.NotApplicable("aripiprazole", "form_not_covered", null),
            form = "محلول فموي",
        )
        shot("loses-ar", arabic = true) { DoseScreen(arabic = true, productId = 54572L, productName = "شيزوسواب محلول فموي") }
    }

    /** Unchanged: a suspension that answers today keeps the volume line it always had. */
    @Test
    fun unchangedArabic() {
        setLookup(
            DoseLookup.Rules("amoxicillin", "Amoxicillin", listOf(amoxRule()), null, 91.4, false),
            form = "معلق",
            weight = "18",
            age = "36",
        )
        shot("unchanged-ar", arabic = true) { DoseScreen(arabic = true, productId = 30259L, productName = "أوجمنتين ٤٥٧ مجم/٥ مل معلق") }
    }
}
