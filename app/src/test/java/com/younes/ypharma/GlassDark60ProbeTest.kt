package com.younes.ypharma

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpCard
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.screens2.BgStyle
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
 * The dark-60 card edge, rendered rather than computed.
 *
 * The shipped dark sheet is 60% with the backdrop glow halved. This draws one card inset into the page
 * so a single frame carries both surfaces at the same coordinates: the page at the frame's edge and the
 * card inside it. Two frames, identical apart from the glow - the shipped palette, and the same screen
 * with glowScale = 2f, which restores the old full-strength glow. The edge ratio is measured off these
 * two PNGs, not asserted here, because the number belongs in the report next to the frame.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class GlassDark60ProbeTest {
    @get:Rule val rule = createComposeRule()

    @After fun resetAppearance() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun probe(name: String, glowScale: Float) {
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = AppThemeMode.DARK
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme(glowScale = glowScale) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize().padding(28.dp)) {
                        YpCard(modifier = Modifier.fillMaxSize()) {}
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/glass-$name.png")
    }

    @Test fun dark60ShippedGlow() = probe("dark60-shipped", 1f)
    @Test fun dark60FullGlow() = probe("dark60-fullglow", 2f)
}
