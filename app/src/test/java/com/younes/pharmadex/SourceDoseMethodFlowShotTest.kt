package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1100dp-port-mdpi-keyshidden-nonav")
class SourceDoseMethodFlowShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    @Test fun singleAr() = single(ar = true)
    @Test fun singleEn() = single(ar = false)
    @Test fun combinationAr() = combination(ar = true)
    @Test fun combinationEn() = combination(ar = false)

    private fun single(ar: Boolean) {
        render(ar, combination = false)
        for ((key, count) in mapOf("weight" to 2, "age" to 15, "fixed" to 3)) {
            rule.onNode(hasTestTag("method:$key") and hasText(if (ar) "القواعد: $count" else "$count rules")).assertExists()
        }
        shot(ar, "1-methods")
        rule.onNodeWithTag("method:fixed").performClick()
        rule.settleForShot()
        for (id in listOf("PD-DOSE-02442", "PD-DOSE-02443", "PD-DOSE-02444")) {
            rule.onNodeWithTag("source-dose-option:$id").assertExists()
        }
        shot(ar, "2-indications")
        rule.onNodeWithTag("source-dose-option:PD-DOSE-02443").performClick()
        rule.settleForShot()
        rule.onNodeWithTag("source-dose-hero").assertExists()
        rule.onNodeWithText(if (ar) "600 مجم" else "600 mg").assertExists()
        rule.onNodeWithTag("source-dose-elemental").assertTextEquals(
            if (ar) "يعادل 200 مجم حديد عنصري" else "Equals 200 mg elemental iron",
        )
        rule.onNodeWithText(if (ar) "من المصدر" else "From the source").assertExists()
        rule.onNodeWithText(if (ar) "قاعدة موثّقة" else "Reviewed rule").assertDoesNotExist()
        val source = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "PD-DOSE-02443" }
        rule.onNodeWithText(requireNotNull(source.doseText)).assertTextEquals(requireNotNull(source.doseText))
        shot(ar, "3-answer")
    }

    private fun combination(ar: Boolean) {
        render(ar, combination = true)
        for (key in listOf("weight", "age", "fixed")) rule.onNodeWithTag("method:$key").assertDoesNotExist()
        rule.onNodeWithText(if (ar) "لا توجد قاعدة جرعة مسجلة لهذا المستحضر" else "No dosing rule recorded for this product").assertExists()
        rule.onNodeWithTag("source-dose-hero").assertDoesNotExist()
        shot(ar, "4-combination-no-rule")
    }

    private fun render(ar: Boolean, combination: Boolean) {
        val product = SourceDoseMethodFixtures.product(combination)
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        DosePreviewOverride = DoseFrameOverride(
            pending = false, releaseUnknown = false, lookup = DoseLookup.Generic(product),
            stage = 2, form = if (ar) "شراب" else "Syrup",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    DoseScreen(arabic = ar, productId = if (combination) 8676L else 8677L,
                        productName = if (ar) product.tradeNameAr else product.tradeNameEn)
                }
            }
        }
        rule.settleForShot()
    }

    private fun shot(ar: Boolean, name: String) = rule.onRoot().captureRoboImage("source-dose-${if (ar) "ar" else "en"}-$name.png")
}
