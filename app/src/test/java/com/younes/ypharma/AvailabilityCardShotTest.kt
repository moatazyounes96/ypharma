package com.younes.ypharma

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.screens2.AvailabilityCheckingPreviewOverride
import com.younes.ypharma.ui.screens2.AvailabilityFailedPreviewOverride
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.LivePricesPreviewOverride
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The availability tile in its four states (Moa, 11 Dec 2026). The old tile read a stored row that
 * covered 0.6% of the catalogue, so it said "Not checked yet" for almost every product forever. It
 * now reads the check's own answer, and these four frames are what that looks like: in stock, not
 * found, checking, and could not check - the last one never being shown as "not found".
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class AvailabilityCardShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        DetailPreviewOverride = null
        LivePricesPreviewOverride = null
        AvailabilityCheckingPreviewOverride = false
        AvailabilityFailedPreviewOverride = false
    }

    private val pkg = PackageDetail(
        category = "drugs",
        rowNo = 6467L,
        productId = "PRD-6467",
        tradeNameEn = "Ecalta 100 mg",
        tradeNameAr = "إكالتا ١٠٠ مجم",
        nameStrengthEn = "100 mg",
        nameStrengthAr = "١٠٠ مجم",
        activeIngredientEn = "Anidulafungin",
        activeIngredientAr = "أنيدولافونجين",
        dosageFormShortEn = "Powder for infusion",
        dosageFormShortAr = "مسحوق للتسريب",
        manufacturerEn = "Pfizer",
        manufacturerAr = "فايزر",
        finalPrice = 2960.0
    )

    private fun live(
        shops: List<CloudCatalogRepository.ShopOffer>,
        warehouse: List<CloudCatalogRepository.WarehouseOffer>
    ) = CloudCatalogRepository.LivePrices(
        state = "ok",
        fetchedAt = "2026-12-11T07:00:00Z",
        warehouse = warehouse,
        chefaa = emptyList(),
        warehouseOk = warehouse.isNotEmpty(),
        chefaaOk = false,
        shops = shops,
        shopsSearched = listOf("19199", "19354", "seif", "roshdy", "elezaby")
    )

    private fun render(name: String, arabic: Boolean) {
        DetailPreviewOverride = pkg
        rule.setShotContent { YpharmaTheme { DetailScreen(category = "drugs", rowNo = 6467L, productId = "PRD-6467", arabic = arabic) } }
        rule.waitForIdle()
        rule.captureShotFrame("availability-$name.png")
    }

    @Test fun inStock() {
        LivePricesPreviewOverride = live(
            listOf(
                CloudCatalogRepository.ShopOffer("19199", 2960.0, true, null),
                CloudCatalogRepository.ShopOffer("19354", 2980.0, true, null)
            ),
            listOf(CloudCatalogRepository.WarehouseOffer("Drug Eye", "Cairo", "Main", 2900.0, "", "2026-12-11"))
        )
        render("in-stock-en", false)
    }

    @Test fun notFound() {
        LivePricesPreviewOverride = live(
            listOf(
                CloudCatalogRepository.ShopOffer("19199", 0.0, false, null),
                CloudCatalogRepository.ShopOffer("19354", 0.0, false, null)
            ),
            emptyList()
        )
        render("not-found-en", false)
    }

    @Test fun checking() {
        AvailabilityCheckingPreviewOverride = true
        render("checking-en", false)
    }

    @Test fun couldNotCheck() {
        AvailabilityFailedPreviewOverride = true
        render("could-not-check-en", false)
    }

    // Arabic, with the longest line the tile can carry (a pharmacy count and a warehouse count),
    // so the equal-height row is proven at its worst case and in RTL.
    @Test fun inStockArabic() {
        LivePricesPreviewOverride = live(
            listOf(
                CloudCatalogRepository.ShopOffer("19199", 2960.0, true, null),
                CloudCatalogRepository.ShopOffer("19354", 2980.0, true, null)
            ),
            listOf(CloudCatalogRepository.WarehouseOffer("Drug Eye", "Cairo", "Main", 2900.0, "", "2026-12-11"))
        )
        render("in-stock-ar", true)
    }

    @Test fun notFoundArabic() {
        LivePricesPreviewOverride = live(
            listOf(CloudCatalogRepository.ShopOffer("19199", 0.0, false, null)),
            emptyList()
        )
        render("not-found-ar", true)
    }
}
