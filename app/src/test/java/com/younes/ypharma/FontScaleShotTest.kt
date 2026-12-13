package com.younes.ypharma

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.ToolsHubContent
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.FourTheme
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.fourThemeTokens
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The proof that the font-scale hook works, on a real screen.
 *
 * Three cells of the Tools hub, Arabic, at the system font scales a user can actually set: the
 * default, 1.3 and 2.0. Nothing in the app changed to produce them; each cell wraps the same
 * [ToolsHubContent] in [YpShotSurface] with a different scale.
 *
 * What to look for: the text grows and reflows, the paddings, the icon sizes and the row heights
 * that are written in dp stay where they are, and the last cell shows what actually breaks when
 * the type is twice the size.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h900dp-port-mdpi-keyshidden-nonav")
class FontScaleShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun cell(scale: Float) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            YpShotSurface(inset = 12.dp, fontScale = scale) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ToolsHubContent(
                        tokens = fourThemeTokens(FourTheme.LIGHT),
                        arabic = true,
                        dosesToday = 2,
                        savedCount = 4,
                        newAlerts = 2,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("font-scale-${scale.toString().replace('.', '_')}.png")
    }

    @Test fun defaultScale() = cell(1f)
    @Test fun largeScale() = cell(1.3f)
    @Test fun largestScale() = cell(2f)
}
