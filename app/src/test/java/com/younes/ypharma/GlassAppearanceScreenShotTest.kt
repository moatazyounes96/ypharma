package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole Appearance screen in the glass style, with the top bar and the navigation bar in frame,
 * because the panel alone does not show how the material sits next to the rest of the screen.
 *
 * What to look for: the cards on this screen that are not the panel are still stock Material cards at
 * 2dp, so they stay flat while the panel is a sheet. That is the migration the review's item 2 is
 * about, and this image is what it looks like today.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class GlassAppearanceScreenShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun resetAppearance() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun shot(name: String, dark: Boolean, style: ThemeStyle = ThemeStyle.GLASS) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = style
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
        rule.onRoot().captureRoboImage("$name.png")
    }

    /**
     * The bottom navigation bar must not be drawn over the scrolling content. The first render of this
     * screen was read as the tier card running under the bar, and because the bar's own background is
     * the same translucent sheet as a card, pixels alone cannot tell the two apart. Layout can: the
     * scrolling viewport has to end above the bar.
     */
    @Test fun theScrollViewportEndsAboveTheNavigationBar() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val scrollables = rule.onAllNodes(hasScrollAction())
            .fetchSemanticsNodes().map { it.boundsInRoot }
        val labels = rule.onAllNodesWithText("الإعدادات", useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.boundsInRoot }
        println("root=" + root)
        scrollables.forEach { println("scrollable bounds=" + it) }
        labels.forEach { println("الإعدادات bounds=" + it) }
        val viewportBottom = scrollables.maxOf { it.bottom }
        // The lowest match is the navigation bar's own label; the screen title sits at the top.
        val navLabelTop = labels.maxOf { it.top }
        assertTrue(
            "the scrolling content ends at " + viewportBottom +
                " and the navigation bar's label starts at " + navLabelTop,
            viewportBottom <= navLabelTop
        )
    }

    @Test fun light() = shot("glass-screen-light", false)

    @Test fun dark() = shot("glass-screen-dark", true)

    // The standard dark theme, not the glass sheet: the accent dots have to sit on a plain dark card too.
    @Test fun standardDark() = shot("settings-dark", true, ThemeStyle.STANDARD)

    private fun shotScrolled(name: String, dark: Boolean, style: ThemeStyle, text: String) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = style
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
        rule.onNodeWithText(text).performScrollTo()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    // The lower cards: notifications button, account actions, sign out. Dark and light.
    @Test fun lowerCardsStandardDark() = shotScrolled("settings-notif-dark", true, ThemeStyle.STANDARD, "تسجيل الخروج")
    @Test fun lowerCardsGlassDark() = shotScrolled("settings-notif-glass-dark", true, ThemeStyle.GLASS, "تسجيل الخروج")
    @Test fun lowerCardsLight() = shotScrolled("settings-notif-light", false, ThemeStyle.STANDARD, "تسجيل الخروج")
    @Test fun midCardsStandardDark() = shotScrolled("settings-mid-dark", true, ThemeStyle.STANDARD, "إشعارات الجهاز")
}
