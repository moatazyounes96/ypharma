package com.younes.ypharma

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpCard
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.GlassDarkPalette
import com.younes.ypharma.ui.theme.GlassLightPalette
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaPalette
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/**
 * The sheet-alpha sweep for the glass style. The card sheet is the one number that decides how much of
 * the backdrop shows through, and the person choosing it wants to see it and read the ink contrast next
 * to it. Two renders per level:
 *
 *  - `glass-sweep-<mode>-<percent>` is the whole Appearance screen, for the eye.
 *  - `glass-probe-<mode>-<percent>` is one card filling the frame over the same backdrop, with no text
 *    on it. That is what the contrast numbers are measured from: the card as it is actually drawn, at
 *    the brightest and the darkest point of the backdrop, without guessing where a text-free patch of a
 *    real card is.
 *
 * The shipped levels are light 52% and dark 60%, and they differ on purpose (see GlassDarkPalette).
 * Only the card sheet moves. The bars keep their own alpha (65% light, 88% dark), because they are a
 * separate constant; if the chosen level should move them too, that is a second decision.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class GlassSheetSweepTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun resetAppearance() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    /** The shipped palette with only the card sheet's alpha replaced. */
    private fun palette(dark: Boolean, percent: Int): YpharmaPalette {
        val base = if (dark) GlassDarkPalette else GlassLightPalette
        val alpha = (percent * 255 / 100.0).roundToInt() / 255f
        return base.copy(bgCard = base.bgCard.copy(alpha = alpha))
    }

    private fun screen(name: String, dark: Boolean, percent: Int) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        val p = palette(dark, percent)
        rule.setShotContent {
            YpharmaTheme(paletteOverride = p) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(arabic = true)
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("$name.png")
    }

    private fun probe(name: String, dark: Boolean, percent: Int) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        val p = palette(dark, percent)
        rule.setShotContent {
            YpharmaTheme(paletteOverride = p) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize()) {
                        YpCard(modifier = Modifier.fillMaxSize()) { Spacer(Modifier.height(1.dp)) }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("$name.png")
    }

    @Test fun screen_light_72() = screen("glass-sweep-light-72", false, 72)
    @Test fun screen_light_62() = screen("glass-sweep-light-62", false, 62)
    @Test fun screen_light_52() = screen("glass-sweep-light-52", false, 52)
    @Test fun screen_dark_90() = screen("glass-sweep-dark-90", true, 90)
    @Test fun screen_dark_80() = screen("glass-sweep-dark-80", true, 80)
    @Test fun screen_dark_70() = screen("glass-sweep-dark-70", true, 70)
    @Test fun probe_light_72() = probe("glass-probe-light-72", false, 72)
    @Test fun probe_light_62() = probe("glass-probe-light-62", false, 62)
    @Test fun probe_light_52() = probe("glass-probe-light-52", false, 52)
    @Test fun probe_dark_90() = probe("glass-probe-dark-90", true, 90)
    @Test fun probe_dark_80() = probe("glass-probe-dark-80", true, 80)
    @Test fun probe_dark_70() = probe("glass-probe-dark-70", true, 70)
}
