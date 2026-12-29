package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailReviewsPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The real drug page, rendered by the real composable, for the material the UI pass needs.
 *
 * No redraw: this sets the page's own preview record and lets `DetailScreen` draw itself, so the
 * frame is the page as it ships. The record is the live pack's own row for Augmentin 1 g
 * (PD-MED-01038): trade name, strength, film-coated tablet, amoxicillin + clavulanic acid, GSK,
 * 210.00 EGP from the 23 Dec 2026 price review. The leaflet sections are left as the pack leaves
 * them, so the page draws its own "not in the file" state there rather than text I typed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class DetailRealRecordShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun reset() {
        DetailPreviewOverride = null
        DetailReviewsPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    /** The pack's own row, field for field. */
    private val augmentin1g = PackageDetail(
        category = "drugs",
        rowNo = 0L,
        productId = "PD-MED-01038",
        tradeNameEn = "Augmentin",
        tradeNameAr = "اوجمينتين",
        nameStrengthEn = "1 g",
        nameStrengthAr = "1 جم",
        activeIngredientEn = "amoxicillin + clavulanic acid",
        activeIngredientAr = "أموكسيسيلين + حمض الكلافولانيك",
        priceEgp = 210.0,
        dosageFormStd = "Film-coated tablet",
        dosageFormStdAr = "أقراص مغلفة",
        manufacturerEn = "GSK",
        manufacturerAr = "جسك",
    )

    private fun shot(name: String, arabic: Boolean) {
        DetailPreviewOverride = augmentin1g
        DetailReviewsPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    DetailScreen(
                        category = "drugs",
                        rowNo = 0L,
                        productId = "PD-MED-01038",
                        arabic = arabic,
                    )
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun arabic() = shot("drug-page-ar", arabic = true)

    @Test fun english() = shot("drug-page-en", arabic = false)
}
