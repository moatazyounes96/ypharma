package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shipped glass, both modes, on a real screen: the Appearance screen with the palette the app
 * resolves for itself - light card sheet 52%, dark 60% with the halved backdrop glow. No palette
 * override, no probe rectangle, so what the frame shows is what ships.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class ShippedGlassScreenTest {
    @get:Rule val rule = createComposeRule()

    @After fun resetAppearance() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun screen(name: String, dark: Boolean) {
        AppThemeState.style = ThemeStyle.GLASS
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
        rule.onRoot().captureRoboImage("build/glass-shipped-$name.png")
    }

    @Test fun shippedLight() = screen("light-52", false)
    @Test fun shippedDark() = screen("dark-60", true)
}
