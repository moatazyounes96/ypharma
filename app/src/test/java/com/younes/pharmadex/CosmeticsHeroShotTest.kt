package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real DetailScreen rendering for both departments at the same size and in the same theme. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class CosmeticsHeroShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DetailPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private val medicine = PackageDetail(
        category = "drugs", rowNo = 0, productId = "shot-medicine",
        tradeNameEn = "Tenotens", tradeNameAr = "تينوتينس",
        nameStrengthEn = "100 mg", activeIngredientEn = "Atenolol", activeIngredientAr = "أتينولول",
        dosageFormShortEn = "Film-coated tablet", dosageFormShortAr = "قرص مغلف",
        routeStd = "Oral", routeStdAr = "فموي",
        atcGroupEn = "Beta blockers", atcGroupAr = "حاصرات بيتا",
        priceEgp = 11.0,
    )
    private val cosmetic = PackageDetail(
        category = "cosmetics", rowNo = 0, productId = "shot-cosmetic",
        tradeNameEn = "Daily Care Lotion", tradeNameAr = "ديلي كير لوشن",
        nameStrengthEn = "250 g", // deliberately not the priced pack; must never appear as strength
        dosageFormShortEn = "Lotion", dosageFormShortAr = "لوشن",
        priceEgp = 240.5, displayPackDescriptionEn = "150 ml", displayPackDescriptionAr = "150 مل",
    )

    @Test fun medicineEn() = medicineShot(ar = false)
    @Test fun medicineAr() = medicineShot(ar = true)
    @Test fun cosmeticsPricedEn() = cosmeticsShot(ar = false, priced = true)
    @Test fun cosmeticsPricedAr() = cosmeticsShot(ar = true, priced = true)
    @Test fun cosmeticsNoPackEn() = cosmeticsShot(ar = false, priced = false)
    @Test fun cosmeticsNoPackAr() = cosmeticsShot(ar = true, priced = false)

    // His report of 23 Dec 2026: on a cosmetic the Ingredients card drew on top of the hero's
    // Dosage form / Pack strip. This fixture is the same page with a long ingredient list, and the
    // assertion is the geometry rather than a picture: the first ingredient must sit below the pack
    // strip, not over it.
    private val cosmeticRich = cosmetic.copy(
        productId = "shot-cosmetic-rich",
        activeIngredientEn = "Hyaluronic Acid|Panthenol|Shea Butter|Vitamin E|Zinc Oxide",
        activeIngredientAr = null,
    )

    @Test fun cosmeticsManyIngredientsEn() = cosmeticsManyIngredientsShot(ar = false)
    @Test fun cosmeticsManyIngredientsAr() = cosmeticsManyIngredientsShot(ar = true)

    private fun cosmeticsManyIngredientsShot(ar: Boolean) {
        render(cosmeticRich, ar)
        rule.onRoot().captureRoboImage("hero-${language(ar)}-cosmetics-many-ingredients.png")
        val pack = rule.onNodeWithTag("detail-pack-chip").fetchSemanticsNode().boundsInRoot
        val first = rule.onNodeWithText("Hyaluronic Acid").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the Ingredients card (top=${first.top}) must sit below the hero's pack strip " +
                "(bottom=${pack.bottom}), not over it",
            first.top >= pack.bottom,
        )
    }

    private fun medicineShot(ar: Boolean) {
        render(medicine, ar)
        rule.onRoot().captureRoboImage("hero-${language(ar)}-medicine.png")
        rule.onNodeWithTag("detail-price-number").assertTextEquals("11.00").assertIsDisplayed()
        rule.onNodeWithTag("detail-strength-row").assertIsDisplayed()
        rule.onNodeWithTag("detail-pack-chip").assertDoesNotExist()
    }

    private fun cosmeticsShot(ar: Boolean, priced: Boolean) {
        val product = if (priced) cosmetic else cosmetic.copy(
            priceEgp = null, displayPackDescriptionEn = null, displayPackDescriptionAr = null,
        )
        render(product, ar)
        val state = if (priced) "priced" else "no-pack"
        rule.onRoot().captureRoboImage("hero-${language(ar)}-cosmetics-$state.png")
        if (priced) {
            rule.onNodeWithTag("detail-price-number").assertTextEquals("240.5").assertIsDisplayed()
            rule.onNodeWithTag("detail-pack-chip").assertTextEquals(if (ar) "العبوة: 150 مل" else "Pack: 150 ml")
                .assertHasNoClickAction().assertIsDisplayed()
        } else {
            rule.onNodeWithTag("detail-price-number").assertDoesNotExist()
            rule.onNodeWithTag("detail-pack-chip").assertDoesNotExist()
        }
        rule.onNodeWithTag("detail-strength-row").assertDoesNotExist()
        rule.onNodeWithText(if (ar) "التركيب والتركيز" else "Composition & Strength").assertDoesNotExist()
        rule.onNodeWithText(if (ar) "لوشن" else "Lotion").assertIsDisplayed()
        rule.onNodeWithText(if (ar) "نبذة" else "About").assertIsDisplayed()
        rule.onNodeWithText(if (ar) "الملف لا يذكر مكونات لهذا المستحضر." else "The file lists no ingredients for this product.")
            .assertIsDisplayed()
    }

    private fun render(product: PackageDetail, ar: Boolean) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        DetailPreviewOverride = product
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                    DetailScreen(category = product.category, rowNo = product.rowNo, productId = product.productId, arabic = ar)
                }
            }
        }
        rule.settleForShot()
    }

    private fun language(ar: Boolean) = if (ar) "ar" else "en"
}
