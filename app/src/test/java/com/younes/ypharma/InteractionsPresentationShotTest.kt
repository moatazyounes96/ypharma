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
import com.younes.ypharma.data.InteractionIngredient
import com.younes.ypharma.data.ProductInteractions
import com.younes.ypharma.data.SelectionInteractions
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.data.SelectionPair
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InteractionsFrameOverride
import com.younes.ypharma.ui.screens2.PairBlockCompact
import com.younes.ypharma.ui.screens2.InteractionsFrameSelected
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The interaction checker's three answers, one PNG each, rendered from the real composable.
 *
 * The cases are the ones a pharmacist meets: one medicine selected, which is not a comparison yet;
 * two medicines with a major pair; and two medicines with a moderate pair that the dataset records
 * without any advice text. The pair values are the ones the live database returns today
 * (Ketolac + Coumadin, major; Metronidazol + Mebendazol, moderate), with DDInter 2.0 as the source,
 * which carries a level and nothing else.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2000dp-port-mdpi-keyshidden-nonav")
class InteractionsPresentationShotTest {
    @get:Rule val rule = createComposeRule()

    private fun warfarin() = ProductInteractions(
        productId = 74559L,
        inDataset = true,
        ingredientCount = 1,
        coveredCount = 1,
        ingredients = listOf(InteractionIngredient("Warfarin", null, true, "DDInter 2.0")),
        pairs = emptyList(),
        dataset = "DDInter 2.0",
        license = "CC BY-NC-SA 4.0",
        attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
    )

    private fun ketorolac() = ProductInteractions(
        productId = 157L,
        inDataset = true,
        ingredientCount = 1,
        coveredCount = 1,
        ingredients = listOf(InteractionIngredient("Ketorolac Tromethamine", null, true, "DDInter 2.0")),
        pairs = emptyList(),
        dataset = "DDInter 2.0",
        license = "CC BY-NC-SA 4.0",
        attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
    )

    private fun metronidazole() = ProductInteractions(
        productId = 762L,
        inDataset = true,
        ingredientCount = 1,
        coveredCount = 1,
        ingredients = listOf(InteractionIngredient("Metronidazole", null, true, "DDInter 2.0")),
        pairs = emptyList(),
        dataset = "DDInter 2.0",
        license = "CC BY-NC-SA 4.0",
        attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
    )

    private fun mebendazole() = ProductInteractions(
        productId = 75L,
        inDataset = true,
        ingredientCount = 1,
        coveredCount = 1,
        ingredients = listOf(InteractionIngredient("Mebendazole", null, true, "DDInter 2.0")),
        pairs = emptyList(),
        dataset = "DDInter 2.0",
        license = "CC BY-NC-SA 4.0",
        attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
    )

    /** A pair exactly as DDInter 2.0 answers it: a level, no mechanism, no advice text. */
    private fun ddinterPair(
        a: String,
        b: String,
        severity: String,
        aProduct: String,
        bProduct: String,
        scope: String = "cross_product",
        withinProducts: List<String> = emptyList(),
        sourceVersion: String = "DDInter 2.0 CSV download 2026-12-07",
    ) =
        SelectionPair(
            a = a,
            b = b,
            aProducts = listOf(aProduct),
            bProducts = listOf(bProduct),
            withinProducts = withinProducts,
            scope = scope,
            severity = severity,
            mechanism = null,
            management = null,
            citation = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025;53:D1356-D1362)",
            sourceName = "DDInter 2.0",
            sourceVersion = sourceVersion,
            sourceSetId = null,
            evidenceLevel = "external-dataset",
            sourceKind = "external_dataset",
            sourceLicence = "CC BY-NC-SA 4.0",
            sourceAttribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
            lowEvidence = false,
        )

    private fun selection(products: List<ProductInteractions>, pairs: List<SelectionPair>) =
        SelectionLookup.Loaded(
            SelectionInteractions(
                products = products,
                pairs = pairs,
                unresolved = emptyList(),
                dataset = "DDInter 2.0",
                license = "CC BY-NC-SA 4.0",
                attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
            )
        )

    @After
    fun clearFixtures() {
        InteractionsFrameOverride = null
        PairBlockCompact = false
        InteractionsFrameSelected = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    private fun shot(name: String, dark: Boolean, rtl: Boolean, screen: @Composable () -> Unit) {
        setTheme(ThemeStyle.STANDARD, dark)
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) { screen() }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("interactions-$name.png")
    }

    @Test
    fun oneMedicine() {
        InteractionsFrameSelected = listOf(74559L to "Coumadin 5 mg Tablets")
        InteractionsFrameOverride = selection(listOf(warfarin()), emptyList())
        shot("one-medicine-light", false, false) { InteractionsScreen() }
    }

    @Test
    fun oneMedicineArabic() {
        InteractionsFrameSelected = listOf(74559L to "كومادين ٥ مجم أقراص")
        InteractionsFrameOverride = selection(listOf(warfarin()), emptyList())
        shot("one-medicine-ar", false, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun twoMedicinesMajor() {
        InteractionsFrameSelected = listOf(157L to "Ketolac 30 mg Tablets", 74559L to "Coumadin 5 mg Tablets")
        InteractionsFrameOverride = selection(
            listOf(ketorolac(), warfarin()),
            listOf(ddinterPair("Ketorolac Tromethamine", "Warfarin", "major", "Ketolac", "Coumadin")),
        )
        shot("pair-major-light", false, false) { InteractionsScreen() }
    }

    @Test
    fun twoMedicinesModerateNoAdvice() {
        InteractionsFrameSelected = listOf(762L to "Metronidazol 500 mg Tablets", 75L to "Mebendazol 100 mg Tablets")
        InteractionsFrameOverride = selection(
            listOf(metronidazole(), mebendazole()),
            listOf(ddinterPair("Metronidazole", "Mebendazole", "moderate", "Metronidazol", "Mebendazol")),
        )
        shot("pair-moderate-light", false, false) { InteractionsScreen() }
    }

    /**
     * The comparison frame: one card holding a contraindicated row, the ungraded row and a minor row,
     * so the ungraded row is judged against both ends of the graded scale at once.
     *
     * The ungraded row is CoAprovel's real one, Hydrochlorothiazide + Irbesartan, quoted from the
     * fixture the data agent supplied on 2026-12-12 (DDInter code_C/code_G rows, level Unknown,
     * pair_scope within_product). The two graded levels are fixture values on real ingredient names:
     * the data agent supplied ungraded rows only, so the graded ends of this frame are not live rows.
     */
    private fun comparisonFrame() = selection(
        listOf(ketorolac(), warfarin(), metronidazole()),
        listOf(
            ddinterPair("Ketorolac Tromethamine", "Warfarin", "contraindicated", "Ketolac", "Coumadin"),
            ddinterPair(
                a = "Hydrochlorothiazide",
                b = "Irbesartan",
                severity = "unknown",
                aProduct = "CoAprovel",
                bProduct = "CoAprovel",
                scope = "within_product",
                withinProducts = listOf("CoAprovel 300 mg + 12.5 mg"),
                sourceVersion = "DDInter 2.0 CSV download 2026-12-12",
            ),
            ddinterPair("Metronidazole", "Mebendazole", "minor", "Metronidazol", "Mebendazol"),
        )
    )

    private fun comparisonSelection() {
        InteractionsFrameSelected = listOf(
            157L to "Ketolac 30 mg Tablets",
            74559L to "Coumadin 5 mg Tablets",
            762L to "Metronidazol 500 mg Tablets",
        )
    }

    /** CoAprovel 300 mg + 12.5 mg: a combination product, so its pair scope is within_product. */
    private fun coAprovel() = ProductInteractions(
        productId = 90001L,
        inDataset = true,
        ingredientCount = 2,
        coveredCount = 2,
        ingredients = listOf(
            InteractionIngredient("Hydrochlorothiazide", null, true, "DDInter 2.0"),
            InteractionIngredient("Irbesartan", null, true, "DDInter 2.0"),
        ),
        pairs = emptyList(),
        dataset = "DDInter 2.0",
        license = "CC BY-NC-SA 4.0",
        attribution = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025)",
    )

    /** CoAprovel alone: one ungraded row and nothing else, the case the load will make common. */
    private fun coAprovelOnly() {
        InteractionsFrameSelected = listOf(90001L to "CoAprovel 300 mg + 12.5 mg Tablets")
        InteractionsFrameOverride = selection(
            listOf(coAprovel()),
            listOf(
                ddinterPair(
                    a = "Hydrochlorothiazide",
                    b = "Irbesartan",
                    severity = "unknown",
                    aProduct = "CoAprovel",
                    bProduct = "CoAprovel",
                    scope = "within_product",
                    withinProducts = listOf("CoAprovel 300 mg + 12.5 mg"),
                    sourceVersion = "DDInter 2.0 CSV download 2026-12-12",
                )
            )
        )
    }

    @Test
    fun unknownBetweenGradedArabicLight() {
        comparisonSelection()
        InteractionsFrameOverride = comparisonFrame()
        shot("unknown-between-graded-ar-light", false, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun unknownBetweenGradedArabicLightCompact() {
        comparisonSelection()
        InteractionsFrameOverride = comparisonFrame()
        PairBlockCompact = true
        shot("unknown-between-graded-ar-light-compact", false, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun unknownBetweenGradedArabicDark() {
        comparisonSelection()
        InteractionsFrameOverride = comparisonFrame()
        shot("unknown-between-graded-ar-dark", true, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun unknownBetweenGradedArabicDarkCompact() {
        comparisonSelection()
        InteractionsFrameOverride = comparisonFrame()
        PairBlockCompact = true
        shot("unknown-between-graded-ar-dark-compact", true, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun coAprovelOnlyArabicLight() {
        coAprovelOnly()
        shot("coaprovle-only-ar-light", false, true) { InteractionsScreen(arabic = true) }
    }

    @Test
    fun coAprovelOnlyArabicLightCompact() {
        coAprovelOnly()
        PairBlockCompact = true
        shot("coaprovle-only-ar-light-compact", false, true) { InteractionsScreen(arabic = true) }
    }
}
