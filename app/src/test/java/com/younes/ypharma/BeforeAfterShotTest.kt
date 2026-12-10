package com.younes.ypharma

// THROWAWAY: the "before" half of the before/after pair for the alignment and dark-mode work.
// It lives only on the render/before-20261210 branch and is never merged into the app.

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val beforeDetail = PackageDetail(
    category = "drugs", rowNo = 2974L, productId = "2974",
    tradeNameEn = "Yasmin", tradeNameAr = "ياسمين",
    nameStrengthEn = "0.030 mg + 3 mg", nameStrengthAr = "٠٫٠٣٠ مجم + ٣ مجم",
    formManufacturerEn = "Dosage form: Film Coated Tablets, oral\nRoute: Oral\nApplicant: Bayer",
    formManufacturerAr = "الشكل الصيدلاني: أقراص مغلفة\nطريقة الاستخدام: بالفم\nمقدم الطلب: باير",
    dosageFormShortEn = "Film-coated tablet", dosageFormShortAr = "قرص مغلف",
    manufacturerEn = "Bayer", manufacturerAr = "باير",
    packsPriceEn = "Price: 78.00 EGP", packsPriceAr = "السعر: ٧٨٫٠٠ جنيه",
    indicationsAr = "١- منع الحمل الفموي.\n٢- علاج حب الشباب عند النساء.",
    dosageAr = "قرص واحد يومياً في نفس الموعد.",
    warningsAr = "لا يستخدم مع التدخين في النساء فوق ٣٥ سنة."
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w411dp-h891dp-port-mdpi-keyshidden-nonav")
class BeforeAfterShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }

    private fun shot(name: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { content() } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/before/$name.png")
    }

    @Test fun home_light() = shot("before_home_ar_light", false) { HomeScreen(arabic = true) }
    @Test fun home_dark() = shot("before_home_ar_dark", true) { HomeScreen(arabic = true) }

    @Test fun search_light() = shot("before_search_ar_light", false) { SearchScreen(arabic = true) }
    @Test fun search_dark() = shot("before_search_ar_dark", true) { SearchScreen(arabic = true) }

    @Test fun settings_light() = shot("before_settings_ar_light", false) { SettingsScreen(arabic = true) }
    @Test fun settings_dark() = shot("before_settings_ar_dark", true) { SettingsScreen(arabic = true) }

    @Test fun detail_light() {
        DetailPreviewOverride = beforeDetail
        shot("before_detail_ar_light", false) { DetailScreen(category = "drugs", rowNo = beforeDetail.rowNo, arabic = true) }
    }

    @Test fun detail_dark() {
        DetailPreviewOverride = beforeDetail
        shot("before_detail_ar_dark", true) { DetailScreen(category = "drugs", rowNo = beforeDetail.rowNo, arabic = true) }
    }
}
