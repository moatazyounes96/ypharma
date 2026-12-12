package com.younes.ypharma

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasSetTextAction
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.DdToolsGrid
import com.younes.ypharma.ui.screens2.SearchPreviewOverride
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.screens2.SuggestionPreviewOverride
import com.younes.ypharma.ui.screens2.ddTokens
import com.younes.ypharma.ui.screens2.homeQuickTools
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The card edge after the change, in all four themes, plus the two suggestion-panel cases the owner
 * asked to see at both sizes.
 *
 * The change: the glass themes now draw one 1dp hairline and nothing else. Their 6dp card shadow and
 * their inner top highlight are gone; the solid themes keep the shadow they always had, because the
 * owner asked for the glass cards and never saw a solid card without one.
 *
 * The four theme frames are the evidence for that: a pixel walk across a card edge should find one
 * stroke pixel and no ring outside it, in every theme.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h560dp-port-mdpi-keyshidden-nonav")
class CardEdgeFourThemesShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        SearchPreviewOverride = null
        SuggestionPreviewOverride = null
    }

    private fun setTheme(glass: Boolean, dark: Boolean, ar: Boolean) {
        AppSettings.language = if (ar) AppLanguage.ARABIC else AppLanguage.ENGLISH
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(if (glass) BgStyle.MESH.ordinal else 0)
    }

    private fun name(glass: Boolean, dark: Boolean): String =
        (if (glass) "glass" else "solid") + "-" + (if (dark) "dark" else "light")

    /** The Home quick-tool grid: the screen the doubled edge was photographed on. */
    private fun gridShot(glass: Boolean, dark: Boolean) {
        setTheme(glass, dark, ar = true)
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val tokens = ddTokens()
                        DdToolsGrid(homeQuickTools(tokens, true, {}, {}), tokens)
                    }
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("edge-grid-${name(glass, dark)}.png")
    }

    @Test fun gridSolidLight() = gridShot(false, false)
    @Test fun gridSolidDark() = gridShot(false, true)
    @Test fun gridGlassLight() = gridShot(true, false)
    @Test fun gridGlassDark() = gridShot(true, true)

    /** A DdCard screen, so the inner top highlight is checked on the surface that draws it. */
    private fun cardShot(glass: Boolean, dark: Boolean) {
        setTheme(glass, dark, ar = true)
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(arabic = true)
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("edge-card-${name(glass, dark)}.png")
    }

    @Test fun cardSolidLight() = cardShot(false, false)
    @Test fun cardSolidDark() = cardShot(false, true)
    @Test fun cardGlassLight() = cardShot(true, false)
    @Test fun cardGlassDark() = cardShot(true, true)

    /** The suggestion panel at the two sizes: three suggestions, and twenty with a scroll inside. */
    private fun panelShot(count: Int, ar: Boolean) {
        setTheme(glass = false, dark = false, ar = ar)
        val hits = (1..count).map { i ->
            NameIndex.Hit(NameIndex.Entry("Genes$i", null, "drugs", 100L + i, "primary"), 1)
        }
        val result = SearchIdxRow(
            category = "drugs", rowNo = 6467L, productId = "30259",
            tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
            subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
            shortFormEn = "Powder for infusion",
        )
        SuggestionPreviewOverride = hits
        SearchPreviewOverride = listOf(result)
        rule.setShotContent {
            YpharmaTheme { SearchScreen(arabic = ar) }
        }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        rule.settleForShot()
        val lang = if (ar) "ar" else "en"
        rule.captureShotFrame("panel-$count-$lang.png")
    }

    @Test fun panelThreeEnglish() = panelShot(3, false)
    @Test fun panelTwentyEnglish() = panelShot(20, false)
    @Test fun panelThreeArabic() = panelShot(3, true)
    @Test fun panelTwentyArabic() = panelShot(20, true)
}
