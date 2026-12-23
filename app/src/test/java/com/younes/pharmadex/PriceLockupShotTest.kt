package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.CatalogResultsList
import com.younes.pharmadex.ui.screens2.CatalogSortMode
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * His own price block, drawn through the two places that use it - the search card and the drug hero -
 * at 100% and 200% text, Arabic and English. The block is his; these frames show it in place, not in
 * isolation.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h900dp-port-mdpi-keyshidden-nonav")
class PriceLockupShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun reset() {
        DetailPreviewOverride = null
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private val product = PackageDetail(
        category = "drugs",
        rowNo = 74116L,
        productId = "PD-MED-19473",
        tradeNameEn = "Tramadol",
        tradeNameAr = "ترامادول",
        nameStrengthEn = "50 mg",
        nameStrengthAr = "50 مجم",
        activeIngredientEn = "Tramadol",
        activeIngredientAr = "ترامادول",
        priceEgp = 1250.5,
        dosageFormShortEn = "Capsules",
        dosageFormShortAr = "كبسولات",
        dosageFormStd = "Capsule",
        dosageFormStdAr = "كبسولة",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Al Amriya",
        manufacturerAr = "العامرية",
        registrationType = "Local",
    )

    /**
     * A stand-in company mark, so the card's background watermark is actually drawn in these frames.
     *
     * The real logo comes from the pack's logo table, and a test run has no pack on disk. The store
     * has a seam for exactly this; without it the frames show a card with no watermark and the one
     * thing he asked to see would be missing from the picture.
     */
    private fun testLogo(): android.graphics.Bitmap {
        val bmp = android.graphics.Bitmap.createBitmap(160, 160, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = android.graphics.Paint.Style.FILL
        }
        c.drawCircle(80f, 80f, 70f, paint)
        c.drawRect(20f, 60f, 140f, 100f, paint)
        return bmp
    }

    private fun card(ar: Boolean, scale: Float, dark: Boolean = false) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        com.younes.pharmadex.data.CompanyLogoStore.testPackLogo = testLogo()
        // The key set the store matches the company name against: without it the lookup answers null
        // before it ever reaches the stand-in bitmap.
        com.younes.pharmadex.data.CompanyLogoStore.testPackKeys = setOf("al amriya")
        val rows = listOf(
            SearchIdxRow(category = "drugs", rowNo = 1, productId = "PD-MED-00001", tradeNameEn = "Tramadol", tradeNameAr = "ترامادول", price = "22", shortFormEn = "Capsules", ingredientEn = "Tramadol", companyEn = "Al Amriya", companyAr = "العامرية"),
            SearchIdxRow(category = "drugs", rowNo = 2, productId = "PD-MED-00002", tradeNameEn = "Tramadol SR", tradeNameAr = "ترامادول ممتد", price = "1250.50", shortFormEn = "Tablets", ingredientEn = "Tramadol", companyEn = "Al Amriya", companyAr = "العامرية"),
        )
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    val tokens = ddTokens()
                    Box(Modifier.fillMaxSize().background(tokens.recessed)) {
                        CatalogResultsList(
                            rows = rows,
                            sortMode = CatalogSortMode.MATCH,
                            selectedCategory = "drugs",
                            arabic = ar,
                            tokens = tokens,
                            onItemClick = {},
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage(
            "pricebox-card-${if (ar) "ar" else "en"}-${(scale * 100).toInt()}${if (dark) "-dark" else ""}.png",
        )
        com.younes.pharmadex.data.CompanyLogoStore.testPackLogo = null
        com.younes.pharmadex.data.CompanyLogoStore.testPackKeys = null
    }

    private fun hero(ar: Boolean, scale: Float) {
        AppThemeState.mode = ThemeMode.LIGHT
        DetailPreviewOverride = product
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    DetailScreen(category = "drugs", rowNo = 74116L, productId = "PD-MED-19473", arabic = ar)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("pricebox-hero-${if (ar) "ar" else "en"}-${(scale * 100).toInt()}.png")
    }

    // The card in the dark theme too: the background and the ingredient strip changed, and a frame
    // from only one theme answers half the question (his request, 23 Dec 2026).
    @Test fun cardDarkAr100() = card(ar = true, scale = 1.0f, dark = true)
    @Test fun cardDarkEn100() = card(ar = false, scale = 1.0f, dark = true)
    @Test fun cardDarkAr200() = card(ar = true, scale = 2.0f, dark = true)
    @Test fun cardDarkEn200() = card(ar = false, scale = 2.0f, dark = true)
    @Test fun cardAr100() = card(ar = true, scale = 1.0f)
    @Test fun cardAr200() = card(ar = true, scale = 2.0f)
    @Test fun cardEn100() = card(ar = false, scale = 1.0f)
    @Test fun cardEn200() = card(ar = false, scale = 2.0f)
    @Test fun heroAr100() = hero(ar = true, scale = 1.0f)
    @Test fun heroAr200() = hero(ar = true, scale = 2.0f)
    @Test fun heroEn100() = hero(ar = false, scale = 1.0f)
    @Test fun heroEn200() = hero(ar = false, scale = 2.0f)
}
