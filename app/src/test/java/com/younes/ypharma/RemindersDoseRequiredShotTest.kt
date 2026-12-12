package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.reminders.ui.AddEditPlanScreen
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
 * Saving a plan with no dose: the message, in Arabic, on screen.
 *
 * The dose field used to start at 1.0 and the save path fell back to 1.0 when it was empty, so a
 * plan could be saved with a dose nobody chose. This drives the state that replaced it: type a name
 * so the name guard passes, leave the dose empty, tap save, and require the message before the
 * frame is taken - a frame alone could be green with the message silently missing.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The language-region qualifier goes FIRST: Android orders qualifiers and Robolectric rejects
// them out of order (Qualifiers.java:35).
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class RemindersDoseRequiredShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val message = "اكتب الجرعة بالأرقام"
    private val saveLabel = "حفظ الخطة"

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shot(dark: Boolean) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AddEditPlanScreen(arabic = true)
                }
            }
        }
        rule.settleForShot()
        // The name guard comes before the dose guard, and typing in the search field is what sets
        // the plan's name, so the name has to be there before save can reach the dose check.
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("أموكسيسيلين")
        rule.settleForShot()
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(saveLabel))
        rule.onNodeWithText(saveLabel).performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(message, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.settleForShot()
        rule.onNodeWithText(message, substring = true).assertExists()
        rule.captureShotFrame("rem-dose-required-ar-${if (dark) "dark" else "light"}.png")
    }

    @Test fun doseRequiredLight() = shot(false)

    @Test fun doseRequiredDark() = shot(true)
}
