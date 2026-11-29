package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpMedicineCard
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val prPkg = PackageDetail(
    category = "drugs", rowNo = 6467L, productId = "30259", tradeNameEn = "ECALTA 100 MG",
    nameStrengthEn = "• Ecalta 100 mg powder", nameStrengthAr = "• إيكالتا 100 مجم",
    packsPriceEn = "Price: 1245.50 EGP", packsPriceAr = "السعر: 1245.50 جنيه"
)

abstract class BasePriceReal(private val ar: Boolean) {
    @get:Rule val rule = createComposeRule()
    @After fun reset() { DetailPreviewOverride = null }
    protected fun card(name: String) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                YpharmaTheme {
                    Column(Modifier.background(Color(0xFFF3F6F8)).padding(12.dp)) {
                        YpMedicineCard("Timoptolol", if (ar) "تيموبتولول" else null, "drugs", null, "timolol maleate", null, "1- Carton box with tube", "Ophthalmic gel drops", "Ophthalmic", "1245.50", ar, {})
                    }
                }
            }
        }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-price-card-$name.png")
    }
    protected fun detail(name: String) {
        DetailPreviewOverride = prPkg
        rule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = "drugs", rowNo = prPkg.rowNo, arabic = ar) } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-price-det-$name.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h500dp-port-xxhdpi-keyshidden-nonav")
class PriceRealCardEnTest : BasePriceReal(false) { @Test fun t() = card("en") }

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h500dp-port-xxhdpi-keyshidden-nonav")
class PriceRealCardArTest : BasePriceReal(true) { @Test fun t() = card("ar") }

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h900dp-port-xxhdpi-keyshidden-nonav")
class PriceRealDetEnTest : BasePriceReal(false) { @Test fun t() = detail("en") }

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h900dp-port-xxhdpi-keyshidden-nonav")
class PriceRealDetArTest : BasePriceReal(true) { @Test fun t() = detail("ar") }
