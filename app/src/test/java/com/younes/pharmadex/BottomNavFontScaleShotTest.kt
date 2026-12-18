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
import com.younes.pharmadex.ui.components.PdBottomNav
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
 * The bottom navigation at the default font scale and at 2.0, in both languages.
 *
 * The frame that matters most is the 1.0 one: the bar he approved is 68dp, and the fix for the 2.0
 * clipping must not move it. At 2.0 the bar grows with the labels rather than the labels shrinking
 * or disappearing, because the five labels are the navigation.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h300dp-port-mdpi-keyshidden-nonav")
class BottomNavFontScaleShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun frame(name: String, ar: Boolean, fontScale: Float) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, fontScale),
                ) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFF4F6F5))) {
                        Box(Modifier.fillMaxSize()) {}
                        PdBottomNav(
                            activeId = "medicines",
                            arabic = ar,
                            onSelect = {},
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("nav-$name.png")
    }

    @Test fun arDefault() = frame("ar-100", ar = true, fontScale = 1.0f)
    @Test fun arDouble() = frame("ar-200", ar = true, fontScale = 2.0f)
    @Test fun enDefault() = frame("en-100", ar = false, fontScale = 1.0f)
    @Test fun enDouble() = frame("en-200", ar = false, fontScale = 2.0f)
}
