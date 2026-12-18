package com.younes.pharmadex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.InteractionIngredient
import com.younes.pharmadex.data.ProductInteractions
import com.younes.pharmadex.data.SelectionInteractions
import com.younes.pharmadex.data.SelectionLookup
import com.younes.pharmadex.data.SelectionPair
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.InteractionsFrameOverride
import com.younes.pharmadex.ui.screens2.InteractionsFrameSelected
import com.younes.pharmadex.ui.screens2.InteractionsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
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
    private fun ddinterPair(a: String, b: String, severity: String, aProduct: String, bProduct: String) =
        SelectionPair(
            a = a,
            b = b,
            aProducts = listOf(aProduct),
            bProducts = listOf(bProduct),
            withinProducts = emptyList(),
            scope = "cross_product",
            severity = severity,
            mechanism = null,
            management = null,
            citation = "DDInter 2.0 (Tian et al., Nucleic Acids Res 2025;53:D1356-D1362)",
            sourceName = "DDInter 2.0",
            sourceVersion = "DDInter 2.0 CSV download 2026-12-07",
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
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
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
}
