package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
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
import com.younes.pharmadex.ui.theme.PdType
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Why `nav-100` and `nav-200` are the same picture.
 *
 * The bottom-nav shot class renders the bar at fontScale 1.0 and 2.0 and gets byte-identical frames.
 * That is not the test failing to apply the scale: `PdBottomNav` re-provides LocalDensity with
 * `fontScale = 1f` around the label only, on purpose (Components.kt, 2026-12-13: five labels across a
 * phone collide at 2.0, so the nav label is the one place the user's font scale is not honoured).
 *
 * This class proves that mechanically, with a control: the same label text drawn outside the bar
 * doubles with the scale, and the same text inside the bar does not. Two frames, one difference, so
 * the pin can be seen rather than argued about. Nothing here is a product judgement; it is the
 * evidence the judgement needs.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h300dp-port-mdpi-keyshidden-nonav")
class FontScaleProbeTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun frame(name: String, fontScale: Float, nav: Boolean) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFF4F6F5))) {
                        if (nav) {
                            PdBottomNav(
                                activeId = "medicines",
                                arabic = true,
                                onSelect = {},
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        } else {
                            // The control: the same label, the same style, outside the bar. If this
                            // grows and the bar's copy does not, the pin is inside the bar.
                            Text(
                                text = "الإشعارات",
                                style = PdType.NavLabel,
                                modifier = Modifier.align(Alignment.TopStart),
                            )
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun controlAt100() = frame("probe-label-100", 1.0f, nav = false)
    @Test fun controlAt200() = frame("probe-label-200", 2.0f, nav = false)
    @Test fun navAt100() = frame("probe-nav-100", 1.0f, nav = true)
    @Test fun navAt200() = frame("probe-nav-200", 2.0f, nav = true)
}
