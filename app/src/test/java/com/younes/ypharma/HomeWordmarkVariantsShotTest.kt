package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.HomeSuggestionOverride
import com.younes.ypharma.ui.screens2.HomeWordmarkVariant
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The three presentations of his artwork in the real header, one PNG each: his artwork on its plate
 * as sent, the same artwork on transparent at the height its tagline needs, and the mark alone
 * (wordmark, red plus, star) filling the band. Arabic and English, light and dark.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class HomeWordmarkVariantsShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun clear() {
        HomeWordmarkVariant = ""
        HomeSuggestionOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(variant: String, lang: String, theme: String) {
        val ar = lang == "ar"
        HomeWordmarkVariant = variant
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (theme == "dark") ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = theme == "dark"
        HomeSuggestionOverride = null
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                val screen: @Composable () -> Unit = { HomeScreen(arabic = ar, initialQuery = "") }
                if (ar) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
                else screen()
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("hw-$variant-$lang-$theme.png")
    }

    @Test fun plateArLight() = frame("plate", "ar", "light")
    @Test fun plateEnLight() = frame("plate", "en", "light")
    @Test fun plateArDark() = frame("plate", "ar", "dark")
    @Test fun plateEnDark() = frame("plate", "en", "dark")

    @Test fun noPlateArLight() = frame("noplate", "ar", "light")
    @Test fun noPlateEnLight() = frame("noplate", "en", "light")
    @Test fun noPlateArDark() = frame("noplate", "ar", "dark")
    @Test fun noPlateEnDark() = frame("noplate", "en", "dark")

    @Test fun markArLight() = frame("mark", "ar", "light")
    @Test fun markEnLight() = frame("mark", "en", "light")
    @Test fun markArDark() = frame("mark", "ar", "dark")
    @Test fun markEnDark() = frame("mark", "en", "dark")
}
