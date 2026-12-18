package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.InteractionIngredient
import com.younes.pharmadex.data.InteractionPair
import com.younes.pharmadex.data.ProductInteractions
import com.younes.pharmadex.data.SelectionInteractions
import com.younes.pharmadex.data.SelectionLookup
import com.younes.pharmadex.data.SelectionPair
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.InteractionsFrameOverride
import com.younes.pharmadex.ui.screens2.InteractionsFrameSelected
import com.younes.pharmadex.ui.screens2.InteractionsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Frames for the three empty-and-ungraded states of the interactions screen, so the wording can be
 * read by a pharmacist before anything is changed.
 *
 * The three states are staged from the same shapes api.product_interactions_for returns, because
 * the difference between them is the point:
 *  - non-coverage: none of the product's ingredients is in the dataset (in_dataset false, covered 0)
 *    - the state 8,395 of the 8,452 no-interaction products are actually in;
 *  - covered but no pair: every ingredient is covered and the record holds no pair (in_dataset true);
 *  - ungraded row: a real pair whose severity is 'unknown', which is 39,200 of the 116,244 pairs.
 *
 * One class, four frames, no assertion on copy: these are evidence frames, not a behaviour gate.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2000dp-port-mdpi-keyshidden-nonav")
class InteractionsStatesShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        InteractionsFrameOverride = null
        InteractionsFrameSelected = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = com.younes.pharmadex.ui.theme.ThemeMode.LIGHT
    }

    // The real strings api.product_interactions_for builds its footer from: distinct source_name,
    // distinct source_licence, and each row's source_attribution sentence. No invented source.
    private val dataset = "DDInter 2.0 + DailyMed (FDA) via Zenodo DDI 2026"
    private val licence = "CC BY-NC-SA 4.0 + CC BY 4.0"
    private val attribution = "DDInter 2.0, Tian Y et al., Nucleic Acids Research 2025;53(D1):D1356-D1362, ddinter2.scbdd.com, CC BY-NC-SA 4.0. DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0."

    /** None of the product's ingredients is in the dataset: the non-coverage state. */
    private val nonCoverage = ProductInteractions(
        productId = 9001L,
        inDataset = false,
        ingredientCount = 3,
        rolesKnown = true,
        coveredCount = 0,
        ingredients = listOf(
            InteractionIngredient("Benzocaine", "بنزوكايين", covered = false, datasetName = null),
            InteractionIngredient("Chlorphenoxamine", "كلورفينوكسامين", covered = false, datasetName = null),
            InteractionIngredient("Butamben", "بيوتامبين", covered = false, datasetName = null),
        ),
        pairs = emptyList(),
        dataset = dataset, license = licence, attribution = attribution,
    )

    /** Every ingredient is covered and the record holds no pair: the covered-but-no-pair state. */
    private val coveredNoPair = ProductInteractions(
        productId = 9002L,
        inDataset = true,
        ingredientCount = 2,
        rolesKnown = true,
        coveredCount = 2,
        ingredients = listOf(
            InteractionIngredient("Paracetamol", "باراسيتامول", covered = true, datasetName = "Acetaminophen"),
            InteractionIngredient("Pseudoephedrine", "سودوإفدرين", covered = true, datasetName = "Pseudoephedrine"),
        ),
        pairs = emptyList(),
        dataset = dataset, license = licence, attribution = attribution,
    )

    private val warfarin = ProductInteractions(
        productId = 9003L,
        inDataset = true,
        ingredientCount = 1,
        rolesKnown = true,
        coveredCount = 1,
        ingredients = listOf(
            InteractionIngredient("Warfarin", "وارفارين", covered = true, datasetName = "Warfarin"),
        ),
        pairs = emptyList(),
        dataset = dataset, license = licence, attribution = attribution,
    )

    private val aspirin = ProductInteractions(
        productId = 9004L,
        inDataset = true,
        ingredientCount = 1,
        rolesKnown = true,
        coveredCount = 1,
        ingredients = listOf(
            InteractionIngredient("Aspirin", "أسبرين", covered = true, datasetName = "Aspirin"),
        ),
        pairs = emptyList(),
        dataset = dataset, license = licence, attribution = attribution,
    )

    /** A pair the dataset records without grading it: severity 'unknown'. */
    private val ungradedPair = SelectionPair(
        a = "Warfarin", b = "Aspirin",
        aProducts = listOf("9003"), bProducts = listOf("9004"),
        withinProducts = emptyList(),
        scope = "cross_product",
        severity = "unknown",
        mechanism = null,
        management = null,
        citation = null,
        sourceName = "DDInter 2.0",
        sourceVersion = "DDInter 2.0 CSV download 2026-12-12 unknown",
        sourceSetId = null,
        evidenceLevel = null,
        sourceKind = "external_dataset",
        sourceLicence = "CC BY-NC-SA 4.0",
        sourceAttribution = "DDInter 2.0, Tian Y et al., Nucleic Acids Research 2025;53(D1):D1356-D1362, ddinter2.scbdd.com",
        lowEvidence = true,
    )

    private fun frame(name: String, ar: Boolean, products: List<ProductInteractions>, pairs: List<SelectionPair> = emptyList()) {
        InteractionsFrameSelected = products.map { it.productId to (it.ingredients.firstOrNull()?.nameAr ?: "دواء") }
        InteractionsFrameOverride = SelectionLookup.Loaded(
            SelectionInteractions(
                products = products,
                pairs = pairs,
                unresolved = emptyList(),
                dataset = dataset, license = licence, attribution = attribution,
            )
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    InteractionsScreen(arabic = ar)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("ix-$name.png")
    }

    @Test fun nonCoverageArabicLight() = frame("noncoverage-ar-light", true, listOf(nonCoverage))

    @Test fun coveredNoPairArabicLight() = frame("coverednopair-ar-light", true, listOf(coveredNoPair))

    @Test fun ungradedRowArabicLight() = frame("ungraded-ar-light", true, listOf(warfarin, aspirin), listOf(ungradedPair))

    @Test fun nonCoverageEnglishLight() = frame("noncoverage-en-light", false, listOf(nonCoverage))
}
