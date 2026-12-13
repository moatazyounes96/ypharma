package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.InteractionIngredient
import com.younes.ypharma.data.InteractionPair
import com.younes.ypharma.data.ProductInteractions
import com.younes.ypharma.data.SelectionInteractions
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.data.SelectionPair
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InteractionsFrameOverride
import com.younes.ypharma.ui.screens2.InteractionsFrameSelected
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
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
        AppThemeState.mode = com.younes.ypharma.ui.theme.ThemeMode.LIGHT
    }

    private val dataset = "RxNorm + curated interaction dataset"
    private val licence = "CC0"
    private val attribution = "Interaction data: RxNorm and curated dataset"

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
        sourceName = "RxNorm interaction dataset",
        sourceVersion = "2026-11",
        sourceSetId = null,
        evidenceLevel = null,
        sourceKind = "external_dataset",
        sourceLicence = "CC0",
        sourceAttribution = null,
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
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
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
