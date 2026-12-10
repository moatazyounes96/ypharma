package com.younes.ypharma

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.AppStyle
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.GlassAppearanceSection
import com.younes.ypharma.ui.screens2.ThemeMode as ScreenThemeMode
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The glass Appearance panel as the app draws it: the real composable, the real theme, the real
 * palette, Arabic and RTL. Rendered so the panel can be looked at before anything is built.
 *
 * What each image is for:
 * - light and dark: the material and the rows in both modes
 * - light with the dotted background: the background-style setting is drawn *under* the sheet in the
 *   glass style now, which it was not before (the gradient used to be painted over the pattern)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class GlassPanelShotTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String, dark: Boolean, bg: BgStyle) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(bg.ordinal)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        GlassAppearanceSection(
                            arabic = true,
                            appStyle = AppStyle.GLASS,
                            onStyle = {},
                            themeMode = if (dark) ScreenThemeMode.DARK else ScreenThemeMode.LIGHT,
                            onMode = {},
                            bgStyle = bg,
                            onBg = {},
                            accentIndex = 0,
                            onAccent = {},
                            accentColors = AppThemeState.accents
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    /** Opens one row by clicking it, the way a person would, then captures the panel with it open. */
    private fun shotOpen(name: String, dark: Boolean, label: String, bg: BgStyle) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(bg.ordinal)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        GlassAppearanceSection(
                            arabic = true,
                            appStyle = AppStyle.GLASS,
                            onStyle = {},
                            themeMode = if (dark) ScreenThemeMode.DARK else ScreenThemeMode.LIGHT,
                            onMode = {},
                            bgStyle = bg,
                            onBg = {},
                            accentIndex = 0,
                            onAccent = {},
                            accentColors = AppThemeState.accents
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText(label).performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun glassLight() = shot("glass-panel-light", false, BgStyle.MESH)
    @Test fun glassDark() = shot("glass-panel-dark", true, BgStyle.MESH)
    @Test fun glassLightDots() = shot("glass-panel-light-dots", false, BgStyle.DOTS)
    @Test fun glassLightStyleOpen() = shotOpen("glass-panel-light-open-style", false, "النمط البصري", BgStyle.MESH)
    @Test fun glassDarkStyleOpen() = shotOpen("glass-panel-dark-open-style", true, "النمط البصري", BgStyle.MESH)
    @Test fun glassLightBgOpen() = shotOpen("glass-panel-light-open-bg", false, "نمط الخلفية", BgStyle.MESH)
}
