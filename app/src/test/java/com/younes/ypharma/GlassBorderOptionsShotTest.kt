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
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DdTokensOverride
import com.younes.ypharma.ui.screens2.DdToolsGrid
import com.younes.ypharma.ui.screens2.ddTokens
import com.younes.ypharma.ui.screens2.homeQuickTools
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Three card-edge treatments on the Home quick-tool grid, in both glass themes, for the owner to
 * choose from.
 *
 * The defect he photographed ("في وضع الجلاس الحدود بتاعة الكروت واخده شكل ولون غريب"): each card read
 * as two rectangles, a thick white stroke outside and a thin grey line inside. Neither token is wrong
 * on its own - the glass border is white at 85% and the card asks for a 6dp shadow drawn outside the
 * clip - but together, on a light glass canvas, they draw the doubled edge.
 *
 *   A  one 1dp stroke in the glass stroke colour, no shadow
 *   B  no stroke, the fill alone, no shadow
 *   B2 no stroke, the shadow softened from 6dp to 2dp
 *
 * Nothing here changes what ships: the tokens are replaced for the capture only, and the app's own
 * table is untouched.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h560dp-port-mdpi-keyshidden-nonav")
class GlassBorderOptionsShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DdTokensOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun setTheme(dark: Boolean) {
        // Both halves matter: AppThemeState drives ddTokens(), and YpharmaTheme (below) is what
        // publishes LocalAppTheme for every text and icon. Setting only the state left the text
        // white on a light canvas - a dark frame that was not dark.
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
    }

    private fun shot(option: String, dark: Boolean) {
        setTheme(dark)
        val base = ddTokens()   // the shipped glass table, before the option is applied
        DdTokensOverride = when (option) {
            "A" -> base.copy(cardBorder = base.cardBorder, cardShadow = 0.dp, cardTopHighlight = null)
            "B" -> base.copy(cardBorder = androidx.compose.ui.graphics.Color.Transparent, cardShadow = 0.dp, cardTopHighlight = null)
            else -> base.copy(cardBorder = androidx.compose.ui.graphics.Color.Transparent, cardShadow = 2.dp, cardTopHighlight = null)
        }
        rule.setContent {
            YpharmaTheme {
            CompositionLocalProvider(
                YpTestStatusBarInset provides 0.dp,
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // The Home grid's own list, built inside the composition because it reads the
                    // token table for each tool's accent.
                    val tokens = ddTokens()
                    DdToolsGrid(homeQuickTools(tokens, true, {}, {}), tokens)
                }
            }
            }
        }
        rule.settleForShot()
        val lang = "ar"
        val theme = if (dark) "dark" else "light"
        rule.onRoot().captureRoboImage("glass-border-$option-$lang-$theme.png")
    }

    @Test fun optionALight() = shot("A", false)
    @Test fun optionADark() = shot("A", true)
    @Test fun optionBLight() = shot("B", false)
    @Test fun optionBDark() = shot("B", true)
    @Test fun optionB2Light() = shot("B2", false)
    @Test fun optionB2Dark() = shot("B2", true)
}
