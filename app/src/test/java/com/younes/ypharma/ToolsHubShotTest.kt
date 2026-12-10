package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.Recents
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.ToolsHubScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Tools hub to Moa's mockup, Arabic light and Arabic dark. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class ToolsHubShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { AppThemeState.mode = ThemeMode.LIGHT }

    private fun seedSaved(n: Int) {
        // Seed the app's own saved store the way the app fills it: init reads "yp_recents" and
        // toggleSaved writes both the in-memory list and the preferences, so the frame's chip reads
        // the same list the saved screen draws.
        Recents.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        repeat(n) { i ->
            Recents.toggleSaved(
                SearchHit(
                    entityType = EntityType.MARKET_ITEM,
                    entityId = 9000L + i,
                    name = "Saved medicine ${i + 1}",
                    subtitle = "drugs",
                    status = "",
                )
            )
        }
    }

    private fun shot(name: String, dark: Boolean) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    ToolsHubScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("tools-$name.png")
    }

    @Test fun light() { seedSaved(4); shot("light-ar", dark = false) }
    @Test fun dark() { seedSaved(4); shot("dark-ar", dark = true) }
}
