package com.younes.ypharma

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.CatalogResultCard
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The route, the dosage form and the pack on the two surfaces the owner reported as empty: the
 * search result card and the product page.
 *
 * What each frame is for:
 *  - the card's meta line now reads `form · route · pack · company`, with the route right after the
 *    form, so a card that has all four proves the order and a card with no route proves the line
 *    does not leave a gap where the route belongs;
 *  - the product page proves the route tile and the form tile are drawn when the catalogue has them,
 *    and that the pack chip only appears for a description that parses as a size.
 *
 * The route itself comes from the pack's product row (route_std_en / route_std_ar). These frames
 * carry it on the row and on the detail model the way that read hands it over, so what they prove is
 * the drawing, not the query.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h760dp-port-mdpi-keyshidden-nonav")
class RouteFieldsShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DetailPreviewOverride = null
        AppThemeState.mode = ThemeMode.LIGHT
    }

    /** A row shaped like the catalogue's: form, route, pack and company all present. */
    private val withRoute = SearchIdxRow(
        category = "drugs",
        rowNo = 1L,
        productId = "1",
        tradeNameEn = "Tenotens",
        tradeNameAr = "تينوتنس",
        sEn = "50 mg",
        sAr = "50 مجم",
        shortFormEn = "Film Coated Tablets",
        shortFormAr = "أقراص مغلفة",
        packSizeEn = "30 tablets",
        packSizeAr = "30 قرص",
        companyEn = "Example Pharma",
        companyAr = "مثال فارما",
        routeStd = "Oral",
        routeStdAr = "فموي",
    )

    /** The same product with no route: 70% of the catalogue after the data fix. */
    private val noRoute = withRoute.copy(
        rowNo = 2L,
        productId = "2",
        tradeNameEn = "Nebilet Plus",
        tradeNameAr = "نيبليت بلس",
        routeStd = null,
        routeStdAr = null,
    )

    private fun cardShot(name: String, row: SearchIdxRow, arabic: Boolean) {
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CatalogResultCard(
                            item = row,
                            isArabicView = arabic,
                            showCategory = true,
                            first = true,
                            onClick = {},
                        )
                    }
                }
            }
        }
        rule.onRoot().captureRoboImage("route-$name.png")
    }

    private fun detail(row: PackageDetail, arabic: Boolean) {
        DetailPreviewOverride = row
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                DetailScreen(category = row.category, rowNo = row.rowNo, arabic = arabic)
            }
        }
    }

    @Test fun cardWithARouteArabic() = cardShot("card-route-ar", withRoute, arabic = true)

    @Test fun cardWithARouteEnglish() = cardShot("card-route-en", withRoute, arabic = false)

    @Test fun cardWithoutARouteArabic() = cardShot("card-noroute-ar", noRoute, arabic = true)

    @Test fun productPageArabic() {
        detail(
            PackageDetail(
                category = "drugs", rowNo = 1L, productId = "1",
                tradeNameEn = "Tenotens", tradeNameAr = "تينوتنس",
                nameStrengthEn = "50 mg", nameStrengthAr = "50 مجم",
                activeIngredientEn = "Atenolol", activeIngredientAr = "أتينولول",
                dosageFormShortEn = "Film Coated Tablets", dosageFormShortAr = "أقراص مغلفة",
                dosageFormStd = "Film Coated Tablets", dosageFormStdAr = "أقراص مغلفة",
                routeStd = "Oral", routeStdAr = "فموي",
                manufacturerEn = "Example Pharma", manufacturerAr = "مثال فارما",
                priceEgp = 45.0,
                // The row's own size wins; the prices-pack description below is prose and must not
                // reach the chip.
                packSizeEn = "30 tablets", packSizeAr = "30 قرص",
                displayPackDescriptionEn = "carton of 3 strips of 10 tablets",
                displayPackDescriptionAr = "علبة 3 شرائط × 10 أقراص",
            ),
            arabic = true,
        )
        rule.onRoot().captureRoboImage("route-detail-ar.png")
    }

    @Test fun productPageEnglish() {
        detail(
            PackageDetail(
                category = "drugs", rowNo = 1L, productId = "1",
                tradeNameEn = "Tenotens", tradeNameAr = "تينوتنس",
                nameStrengthEn = "50 mg", nameStrengthAr = "50 مجم",
                activeIngredientEn = "Atenolol", activeIngredientAr = "أتينولول",
                dosageFormShortEn = "Film Coated Tablets", dosageFormShortAr = "أقراص مغلفة",
                dosageFormStd = "Film Coated Tablets", dosageFormStdAr = "أقراص مغلفة",
                routeStd = "Oral", routeStdAr = "فموي",
                manufacturerEn = "Example Pharma", manufacturerAr = "مثال فارما",
                priceEgp = 45.0,
                // The row's own size wins; the prices-pack description below is prose and must not
                // reach the chip.
                packSizeEn = "30 tablets", packSizeAr = "30 قرص",
                displayPackDescriptionEn = "carton of 3 strips of 10 tablets",
                displayPackDescriptionAr = "علبة 3 شرائط × 10 أقراص",
            ),
            arabic = false,
        )
        rule.onRoot().captureRoboImage("route-detail-en.png")
    }
}
