package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole Appearance screen in the glass style, with the top bar and the navigation bar in frame,
 * because the panel alone does not show how the material sits next to the rest of the screen.
 *
 * What to look for: the cards on this screen that are not the panel are still stock Material cards at
 * 2dp, so they stay flat while the panel is a sheet. That is the migration the review's item 2 is
 * about, and this image is what it looks like today.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class SettingsFullShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun full(name: String, dark: Boolean, style: ThemeStyle) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = style
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun standardDark() = full("settingsfull-standard-dark", true, ThemeStyle.STANDARD)
    @Test fun glassDark() = full("settingsfull-glass-dark", true, ThemeStyle.GLASS)
    @Test fun standardLight() = full("settingsfull-standard-light", false, ThemeStyle.STANDARD)
}
