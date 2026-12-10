package com.younes.ypharma

// THROWAWAY: one frame for the price-button variant choice on the detail page in dark mode.
// It lives only on the render/btn-* scratch branches and is never merged into the app.

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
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

private val btnDetail = PackageDetail(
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
class BtnShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }

    @Test fun dark() {
        AppThemeState.mode = ThemeMode.DARK
        AppSettings.language = AppLanguage.ARABIC
        DetailPreviewOverride = btnDetail
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    Box(Modifier.fillMaxSize()) {
                        DetailScreen(category = "drugs", rowNo = btnDetail.rowNo, arabic = true)
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/btn/btn_dark.png")

        // Only the roborazzi record pass writes the file; the plain verify pass writes nothing.
        if (System.getProperty("roborazzi.test.record")?.toBoolean() != true) return
        // A frame that photographed the light theme cannot pass as the dark one.
        val rel = "build/btn/btn_dark.png"
        val f = listOf(java.io.File(rel), java.io.File("app/$rel")).firstOrNull { it.isFile } ?: java.io.File(rel)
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
                sum += 0.2126 * (((p shr 16) and 0xFF) / 255.0) +
                    0.7152 * (((p shr 8) and 0xFF) / 255.0) +
                    0.0722 * ((p and 0xFF) / 255.0)
                n++
                x += 3
            }
            y += 3
        }
        val luma = sum / n
        assertTrue("expected a dark frame, mean luminance was $luma", luma < 0.40)
    }
}
