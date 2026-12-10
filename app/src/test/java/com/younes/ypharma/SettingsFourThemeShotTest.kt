package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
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
 * THROWAWAY review capture, not a permanent test: the redesigned Settings screen in the four
 * theme combinations the owner asked to see, plus light English. The viewport is tall on purpose so
 * the whole page is in one image instead of a scrolled slice.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1800dp-port-mdpi-keyshidden-nonav")
class SettingsFourThemeShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun resetAppearance() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun shot(name: String, arabic: Boolean, glass: Boolean, dark: Boolean) {
        AppSettings.language = if (arabic) AppLanguage.ARABIC else AppLanguage.ENGLISH
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        AppThemeState.setAccent(0)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    SettingsScreen(arabic = arabic)
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun lightArabic() = shot("set4-light-ar", true, false, false)
    @Test fun darkArabic() = shot("set4-dark-ar", true, false, true)
    @Test fun glassDarkArabic() = shot("set4-glassdark-ar", true, true, true)
    @Test fun glassLightArabic() = shot("set4-glasslight-ar", true, true, false)
    @Test fun lightEnglish() = shot("set4-light-en", false, false, false)
}
