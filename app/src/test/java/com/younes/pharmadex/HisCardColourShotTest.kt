package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
 * His five notes of 22 Dec 2026 that can be framed without a pack on the device:
 *
 * 1. each search card carries its own type's colour, the colour of that type's filter-chip dot;
 * 2. a leaflet's own sub-headings inside a section ("الرضاعة الطبيعية", "الخصوبة") are drawn as heads,
 *    the same way "الحمل" already was;
 * 3. the hero carries no round pill tile, and the product name takes its place at the edge;
 * 4. the price lockup's decimals sit lower with the currency right under them.
 *
 * The multi-company card ("أكتر من شركة", "أعلى سعر", the per-company sheet) reads the merged pack, so
 * it cannot be framed here: the card's own frame shows the tint, and the multi-company state needs a
 * device with the pack.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class HisCardColourShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        DetailPreviewOverride = null
        AppThemeState.mode = ThemeMode.LIGHT
    }

    /** A leaflet section whose own text carries sub-headings between its body lines. */
    private val leaflet = PackageDetail(
        category = "drugs",
        rowNo = 74116L,
        productId = "PD-MED-19473",
        tradeNameEn = "Tramadol",
        tradeNameAr = "ترامادول",
        nameStrengthEn = "50 mg",
        nameStrengthAr = "50 مجم",
        activeIngredientEn = "Tramadol",
        activeIngredientAr = "ترامادول",
        priceEgp = 22.0,
        dosageFormShortEn = "Capsules",
        dosageFormShortAr = "كبسولات",
        dosageFormStd = "Capsule",
        dosageFormStdAr = "كبسولة",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Al Amriya",
        manufacturerAr = "العامرية",
        registrationType = "Local",
        pregnancyLactationAr = "الحمل\nلا توجد بيانات كافية عن استخدام الدواء أثناء الحمل، ولا يُنصح به إلا إذا كانت الفائدة المتوقعة للأم تفوق المخاطر المحتملة على الجنين.\nالرضاعة الطبيعية\nينتقل الدواء بكميات ضئيلة إلى لبن الأم، ولم تُسجل آثار غير مرغوبة على الرضيع.\nالخصوبة\nلم تُظهر الدراسات تأثيراً على الخصوبة في الجرعات العلاجية المعتادة.",
        pregnancyLactationEn = "Pregnancy\nThere is not enough data on use in pregnancy; it is not recommended unless the expected benefit to the mother outweighs the possible risk to the fetus.\nBreast-feeding\nSmall amounts pass into breast milk and no unwanted effects on the infant have been reported.\nFertility\nStudies have shown no effect on fertility at the usual therapeutic doses.",
    )

    private fun searchFrame() {
        AppThemeState.mode = ThemeMode.LIGHT
        val rows = listOf(
            SearchIdxRow(category = "drugs", rowNo = 1, productId = "PD-MED-00001", tradeNameEn = "Tramadol", tradeNameAr = "ترامادول", price = "22", shortFormEn = "Capsules", ingredientEn = "Tramadol"),
            SearchIdxRow(category = "biological", rowNo = 2, productId = "PD-BIO-00002", tradeNameEn = "Tramadol vaccine", tradeNameAr = "لقاح ترامادول", price = "150", shortFormEn = "Injection"),
            SearchIdxRow(category = "cosmetics", rowNo = 3, productId = "PD-COS-00003", tradeNameEn = "Tramadol cream", tradeNameAr = "كريم ترامادول", price = "80", shortFormEn = "Cream"),
            SearchIdxRow(category = "supplements", rowNo = 4, productId = "PD-SUP-00004", tradeNameEn = "Tramadol support", tradeNameAr = "مكمل ترامادول", price = "60", shortFormEn = "Capsules"),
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
        rule.onRoot().captureRoboImage("his-card-tint-ar.png")
    }

    private fun detailFrame(name: String, openLeaflet: Boolean) {
        AppThemeState.mode = ThemeMode.LIGHT
        DetailPreviewOverride = leaflet
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, 1.0f),
                ) {
                    DetailScreen(category = "drugs", rowNo = 74116L, productId = "PD-MED-19473", arabic = true)
                }
            }
        }
        rule.settleForShot()
        if (openLeaflet) {
            runCatching {
                rule.onNodeWithText("النشرة الدوائية", substring = true).performClick()
            }
            rule.settleForShot()
            runCatching {
                rule.onNodeWithText("الحمل والرضاعة").performClick()
            }
            rule.settleForShot()
        }
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun cardTint() = searchFrame()
    @Test fun heroNoPill() = detailFrame("his-hero-nopill-ar", openLeaflet = false)
    @Test fun leafletSubHeads() = detailFrame("his-leaflet-subhead-ar", openLeaflet = true)
}
