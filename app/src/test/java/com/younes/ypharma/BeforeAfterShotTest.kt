package com.younes.ypharma

// THROWAWAY: the "before" half of the before/after pair for the alignment and dark-mode work.
// It lives only on the render/before-20261210 branch and is never merged into the app.

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertTrue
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

    @After fun reset() {
        DetailPreviewOverride = null
        AppThemeState.mode = ThemeMode.LIGHT
        AppSettings.language = AppLanguage.ENGLISH
    }

    /** Mean relative luminance of the captured frame. The guard below fails a leg that
     *  photographed the wrong theme instead of letting a light frame pass as "dark". */
    private fun meanLuma(name: String): Double {
        // captureRoboImage resolves "build/before/..." against the app module dir, while File()
        // resolves against the Gradle working directory (the repo root), so try both.
        val rel = "build/before/$name.png"
        val f = listOf(java.io.File(rel), java.io.File("app/$rel")).firstOrNull { it.isFile }
            ?: java.io.File(rel)
        assertTrue("shot was not written: ${f.absolutePath}", f.isFile)
        val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
            ?: throw AssertionError("shot could not be decoded: ${f.absolutePath}")
        var sum = 0.0
        var n = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val p = bmp.getPixel(x, y)
                val r = ((p shr 16) and 0xFF) / 255.0
                val g = ((p shr 8) and 0xFF) / 255.0
                val b = (p and 0xFF) / 255.0
                sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                n++
                x += 3
            }
            y += 3
        }
        return sum / n
    }

    private fun shot(name: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        // The frames are the Arabic app, and a few labels (the quick-tool titles) come from
        // AppSettings.language rather than the screen's arabic flag, so set both.
        AppSettings.language = AppLanguage.ARABIC
        // The real tree: every screen draws with LocalAppTheme and MaterialTheme as well as YpColor,
        // so a frame captured without YpharmaTheme shows the light palette under dark text.
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/before/$name.png")
        // Only the roborazzi record pass writes the file; the plain verify pass in the same job
        // compares against stored goldens and writes nothing, so the guard belongs to record mode.
        if (System.getProperty("roborazzi.test.record")?.toBoolean() != true) return
        val luma = meanLuma(name)
        if (dark) {
            assertTrue("$name: expected a dark frame, mean luminance was $luma", luma < 0.40)
        } else {
            assertTrue("$name: expected a light frame, mean luminance was $luma", luma > 0.55)
        }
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
