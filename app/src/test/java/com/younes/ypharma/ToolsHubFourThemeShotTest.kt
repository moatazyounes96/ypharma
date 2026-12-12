package com.younes.ypharma

import androidx.compose.foundation.layout.fillMaxSize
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
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.ToolsHubContent
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.fourThemeTokens
import com.younes.ypharma.ui.theme.FourTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Tools hub in all four themes Moa specified on 11 Dec 2026: LIGHT, DARK, GLASS_DARK and
 * GLASS_LIGHT, Arabic (RTL) and English (LTR).
 *
 * The counts are the ones the mockup shows (2 today, 4 saved, 2 new) so the number beside each badge
 * is visible in the frame; in the app they come from the reminders database, the saved list and the
 * unread badge.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class ToolsHubFourThemeShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun shot(
        name: String,
        theme: FourTheme,
        arabic: Boolean,
        dosesToday: Int = 2,
        savedCount: Int = 4,
        newAlerts: Int = 2,
    ) {
        AppThemeState.style = if (theme == FourTheme.GLASS_DARK || theme == FourTheme.GLASS_LIGHT) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (theme == FourTheme.DARK || theme == FourTheme.GLASS_DARK) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                YpTestStatusBarInset provides 12.dp,
            ) {
                ToolsHubContent(
                    tokens = fourThemeTokens(theme),
                    arabic = arabic,
                    dosesToday = dosesToday,
                    savedCount = savedCount,
                    newAlerts = newAlerts,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // The wait that gates the capture: settleForShot, not waitForIdle. This class came in with
        // the four-theme patch and was the only one still using the unbounded wait, which is the
        // 60-second AppNotIdleException family (11 Dec 2026).
        rule.settleForShot()
        rule.captureShotFrame("frames-tools-$name.png")
    }

    /**
     * A signed-in user with no reminder plans, nothing saved and nothing unread: all three counts are
     * absent, so each card carries only its two-word badge. This is the state most new installs show.
     */
    @Test fun zeroCountsLightArabic() = shot(
        "light-ar-zero", FourTheme.LIGHT, arabic = true, dosesToday = 0, savedCount = 0, newAlerts = 0,
    )
    @Test fun zeroCountsDarkEnglish() = shot(
        "dark-en-zero", FourTheme.DARK, arabic = false, dosesToday = 0, savedCount = 0, newAlerts = 0,
    )

    @Test fun lightArabic() = shot("light-ar", FourTheme.LIGHT, arabic = true)
    @Test fun darkArabic() = shot("dark-ar", FourTheme.DARK, arabic = true)
    @Test fun glassDarkArabic() = shot("glass-dark-ar", FourTheme.GLASS_DARK, arabic = true)
    @Test fun glassLightArabic() = shot("glass-light-ar", FourTheme.GLASS_LIGHT, arabic = true)
    @Test fun lightEnglish() = shot("light-en", FourTheme.LIGHT, arabic = false)
    @Test fun darkEnglish() = shot("dark-en", FourTheme.DARK, arabic = false)
    @Test fun glassDarkEnglish() = shot("glass-dark-en", FourTheme.GLASS_DARK, arabic = false)
    @Test fun glassLightEnglish() = shot("glass-light-en", FourTheme.GLASS_LIGHT, arabic = false)
}
