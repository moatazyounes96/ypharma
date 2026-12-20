package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.SettingsScreen
import com.younes.pharmadex.ui.screens2.ToolsHubScreen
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

/**
 * The two dense screens the audit could not vouch for at 200%, in the standard light theme, Arabic,
 * at the default scale and at 2.0: the tools hub and settings.
 *
 * These are frames for a decision, not a test of a behaviour: nothing here asserts a pixel. What they
 * are for is the question the owner asked — does anything clip, collide or disappear when the user
 * turns the font up — on the two screens with the most rows per screen and the most fixed heights in
 * the tree (settings carries 26 fixed-height rows, the hub 6 cards in two grids).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DenseScreensFontScaleTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun frame(name: String, fontScale: Float, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFF4F6F5))) { content() }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun toolsAt100() = frame("dense-tools-100", 1.0f) { ToolsHubScreen(arabic = true) }
    @Test fun toolsAt200() = frame("dense-tools-200", 2.0f) { ToolsHubScreen(arabic = true) }
    @Test fun settingsAt100() = frame("dense-settings-100", 1.0f) { SettingsScreen(arabic = true) }
    @Test fun settingsAt200() = frame("dense-settings-200", 2.0f) { SettingsScreen(arabic = true) }
}
