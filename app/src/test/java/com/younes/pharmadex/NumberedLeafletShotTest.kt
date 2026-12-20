package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The numbered case at its worst: fourteen numbered indications arriving as one run with the record's
 * separator dashes still in it, which is the shape that used to draw as a single wrapped paragraph.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class NumberedLeafletShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }

    private val ar = (1..14).joinToString(" - ") {
        "$it. علاج رقم $it مع وصف طويل نسبياً يلتف على أكثر من سطر داخل القسم المفتوح"
    }
    private val en = (1..14).joinToString(" - ") {
        "$it. Indication line $it with a reasonably long description that wraps onto more than one line"
    }

    private val pkg = PackageDetail(
        category = "drugs",
        rowNo = 4242L,
        tradeNameEn = "NUMBERED TEST 500 MG",
        tradeNameAr = "اختبار مرقم 500 مجم",
        indicationsAr = ar,
        indicationsEn = en,
    )

    private fun shot(name: String, arabic: Boolean) {
        DetailPreviewOverride = pkg
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                DetailScreen(category = "drugs", rowNo = pkg.rowNo, arabic = arabic)
            }
        }
        rule.onNodeWithText(if (arabic) "دواعي الاستعمال" else "Indications").performClick()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("num-$name.png")
    }

    @Test fun numberedAr() = shot("ar", arabic = true)
    @Test fun numberedEn() = shot("en", arabic = false)
}
