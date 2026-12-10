package com.younes.ypharma

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.AppStyle
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.GlassAppearanceSection
import com.younes.ypharma.ui.screens2.ThemeMode as ScreenThemeMode
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The glass Appearance panel, wired the way SettingsScreen wires it: every callback in the test goes
 * through the same AppThemeState setters the screen uses, and the panel reads the values back from
 * AppThemeState, so a tap that changes a setting has to change what the panel draws. Half of this class
 * asserts that; the other half writes the images.
 *
 * The images: light and dark closed, the dotted background as proof that the pattern draws under the
 * sheet, and the open rows in both modes, which is the state that replaced the segmented buttons.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class GlassPanelShotTest {
    @get:Rule val rule = createComposeRule()

    /** These are global singletons: put them back so one test cannot change the next one. */
    @After fun resetAppearance() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun glassState(dark: Boolean, bg: BgStyle) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.GLASS
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(bg.ordinal)
        AppThemeState.setAccent(0)
    }

    @Composable
    private fun Panel() {
        YpharmaTheme {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    GlassAppearanceSection(
                        arabic = true,
                        appStyle = if (AppThemeState.style == ThemeStyle.GLASS) AppStyle.GLASS else AppStyle.STANDARD,
                        onStyle = { s ->
                            AppThemeState.style = if (s == AppStyle.GLASS) ThemeStyle.GLASS else ThemeStyle.STANDARD
                        },
                        themeMode = when (AppThemeState.mode) {
                            AppThemeMode.DARK -> ScreenThemeMode.DARK
                            AppThemeMode.AUTO -> ScreenThemeMode.AUTO
                            else -> ScreenThemeMode.LIGHT
                        },
                        onMode = { m ->
                            AppThemeState.mode = when (m) {
                                ScreenThemeMode.DARK -> AppThemeMode.DARK
                                ScreenThemeMode.AUTO -> AppThemeMode.AUTO
                                else -> AppThemeMode.LIGHT
                            }
                        },
                        bgStyle = BgStyle.values()[AppThemeState.bgStyle],
                        onBg = { b -> AppThemeState.setBg(b.ordinal) },
                        accentIndex = AppThemeState.accentIndex,
                        onAccent = { i -> AppThemeState.setAccent(i) },
                        accentColors = AppThemeState.accents
                    )
                }
            }
        }
    }

    private fun show(dark: Boolean, bg: BgStyle) {
        glassState(dark, bg)
        rule.setContent { Panel() }
        rule.waitForIdle()
    }

    private fun capture(name: String) = rule.onRoot().captureRoboImage("$name.png")

    // --- the images -------------------------------------------------------------------------

    @Test fun panelLight() { show(false, BgStyle.MESH); capture("glass-panel-light") }

    @Test fun panelDark() { show(true, BgStyle.MESH); capture("glass-panel-dark") }

    @Test fun panelLightDottedBackground() { show(false, BgStyle.DOTS); capture("glass-panel-light-dots") }

    @Test fun panelLightStyleOpen() {
        show(false, BgStyle.MESH)
        rule.onNodeWithText("النمط البصري").performClick()
        rule.waitForIdle()
        capture("glass-panel-light-open-style")
    }

    @Test fun panelDarkStyleOpen() {
        show(true, BgStyle.MESH)
        rule.onNodeWithText("النمط البصري").performClick()
        rule.waitForIdle()
        capture("glass-panel-dark-open-style")
    }

    @Test fun panelLightBackgroundOpen() {
        show(false, BgStyle.MESH)
        rule.onNodeWithText("نمط الخلفية").performClick()
        rule.waitForIdle()
        capture("glass-panel-light-open-bg")
    }

    // --- the assertions: a tap has to change the setting and the panel has to redraw ----------

    @Test fun pickingAnAccentDotSelectsIt() {
        show(false, BgStyle.MESH)
        rule.onNode(hasContentDescription("بنفسجي")).performClick()
        rule.waitForIdle()
        assertEquals(3, AppThemeState.accentIndex)
        rule.onNode(hasContentDescription("بنفسجي")).assertIsSelected()
    }

    @Test fun pickingAStyleChangesTheSettingAndTheRowThatShowsIt() {
        show(false, BgStyle.MESH)
        rule.onNodeWithText("النمط البصري").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("الأساسي").performClick()
        rule.waitForIdle()
        assertEquals(ThemeStyle.STANDARD, AppThemeState.style)
        // the value on the row and the chip that is still open, so the panel redrew with the new value
        rule.onAllNodesWithText("الأساسي").assertCountEquals(2)
    }

    @Test fun pickingAModeChangesTheSetting() {
        show(false, BgStyle.MESH)
        rule.onNodeWithText("الوضع").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("داكن").performClick()
        rule.waitForIdle()
        assertEquals(AppThemeMode.DARK, AppThemeState.mode)
        rule.onAllNodesWithText("داكن").assertCountEquals(2)
    }

    @Test fun pickingABackgroundChangesTheSetting() {
        show(false, BgStyle.MESH)
        rule.onNodeWithText("نمط الخلفية").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("نقاط").performClick()
        rule.waitForIdle()
        assertEquals(BgStyle.DOTS.ordinal, AppThemeState.bgStyle)
        rule.onAllNodesWithText("نقاط").assertCountEquals(2)
    }
}
