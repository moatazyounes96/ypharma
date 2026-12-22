package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.CatalogResultsList
import com.younes.pharmadex.ui.screens2.CatalogSortMode
import com.younes.pharmadex.ui.screens2.DdPriceLockup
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
 * The price lockup on its own, large, so the alignment of the decimals and the currency is visible
 * rather than inferred: the currency's edge must be flush under the 00, in Arabic and in English.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h800dp-port-mdpi-keyshidden-nonav")
class PriceLockupShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { AppThemeState.mode = ThemeMode.LIGHT }

    @Test
    fun lockupAlone() {
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, 1.0f)) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        Column(
                            Modifier.padding(28.dp),
                            verticalArrangement = Arrangement.spacedBy(36.dp),
                        ) {
                            DdPriceLockup(
                                number = "22.00",
                                currency = "ج.م",
                                priceColor = Color(0xFF0F172A),
                                currencyColor = Color(0xFF64748B),
                                intSize = 72f,
                            )
                            DdPriceLockup(
                                number = "1250.50",
                                currency = "ج.م",
                                priceColor = Color(0xFF0F172A),
                                currencyColor = Color(0xFF64748B),
                                intSize = 72f,
                            )
                            DdPriceLockup(
                                number = "22.00",
                                currency = "EGP",
                                priceColor = Color(0xFF0F172A),
                                currencyColor = Color(0xFF64748B),
                                intSize = 72f,
                            )
                            DdPriceLockup(
                                number = "1250.50",
                                currency = "EGP",
                                priceColor = Color(0xFF0F172A),
                                currencyColor = Color(0xFF64748B),
                                intSize = 72f,
                            )
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("price-lockup-large-ar-en.png")
    }

    /** The card's own lockup, drawn at double density so its block is large enough to judge. */
    @Test
    fun cardLockupLarge() {
        AppThemeState.mode = ThemeMode.LIGHT
        val rows = listOf(
            SearchIdxRow(category = "drugs", rowNo = 1, productId = "PD-MED-00001", tradeNameEn = "Tramadol", tradeNameAr = "ترامادول", price = "22", shortFormEn = "Capsules", ingredientEn = "Tramadol"),
            SearchIdxRow(category = "drugs", rowNo = 2, productId = "PD-MED-00002", tradeNameEn = "Tramadol SR", tradeNameAr = "ترامادول ممتد", price = "1250.50", shortFormEn = "Tablets", ingredientEn = "Tramadol"),
        )
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, 1.0f),
                ) {
                    val tokens = ddTokens()
                    Box(Modifier.fillMaxSize().background(tokens.recessed)) {
                        CatalogResultsList(
                            rows = rows,
                            sortMode = CatalogSortMode.MATCH,
                            selectedCategory = "drugs",
                            arabic = true,
                            tokens = tokens,
                            onItemClick = {},
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("price-lockup-card-ar.png")
    }
}
