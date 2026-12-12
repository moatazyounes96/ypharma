package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.reminders.ui.AddEditPlanScreen
import com.younes.ypharma.reminders.ui.AdherenceHistoryScreen
import com.younes.ypharma.reminders.ui.BatteryOptimizationGuideScreen
import com.younes.ypharma.reminders.ui.PlansListScreen
import com.younes.ypharma.reminders.ui.ReminderSettingsScreen
import com.younes.ypharma.reminders.ui.TodayDosesScreen
import com.younes.ypharma.ui.screens2.BgStyle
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
 * The six reminder screens on the shared design language, Arabic, light and dark.
 *
 * Every frame is wrapped in YpharmaTheme: setting the token state alone leaves LocalAppTheme at the
 * light palette, which is how an earlier set of "dark" frames came out white-on-white.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The language-region qualifier goes FIRST: Android orders qualifiers, and Robolectric
// rejects them out of order (Qualifiers.java:35).: the app resolves its strings through the locale
// MainActivity builds from AppSettings, and without it every title renders in English.
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class RemindersDesignShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shot(screen: String, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    content()
                }
            }
        }
        rule.settleForShot()
        val theme = if (dark) "dark" else "light"
        rule.captureShotFrame("rem-$screen-ar-$theme.png")
    }

    @Test fun todayLight() = shot("today", false) { TodayDosesScreen(arabic = true) }
    @Test fun todayDark() = shot("today", true) { TodayDosesScreen(arabic = true) }
    @Test fun plansLight() = shot("plans", false) { PlansListScreen(arabic = true) }
    @Test fun plansDark() = shot("plans", true) { PlansListScreen(arabic = true) }
    @Test fun addEditLight() = shot("addedit", false) { AddEditPlanScreen(arabic = true) }
    @Test fun addEditDark() = shot("addedit", true) { AddEditPlanScreen(arabic = true) }
    @Test fun adherenceLight() = shot("adherence", false) { AdherenceHistoryScreen(arabic = true) }
    @Test fun adherenceDark() = shot("adherence", true) { AdherenceHistoryScreen(arabic = true) }
    @Test fun settingsLight() = shot("settings", false) { ReminderSettingsScreen(arabic = true) }
    @Test fun settingsDark() = shot("settings", true) { ReminderSettingsScreen(arabic = true) }
    @Test fun batteryLight() = shot("battery", false) { BatteryOptimizationGuideScreen(arabic = true) }
    @Test fun batteryDark() = shot("battery", true) { BatteryOptimizationGuideScreen(arabic = true) }
}
