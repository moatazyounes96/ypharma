package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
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
 * The AddEditPlan warning card, on screen, in Arabic.
 *
 * The card is not reachable from the design shots: those render a blank plan, and both warning
 * cards only appear once a plan has DDInter ingredient ids. This test hands the screen two ids, so
 * the interaction check runs, and then scrolls the card into view before capturing.
 *
 * What it can and cannot prove today. The production interaction lookup has no pair source and
 * throws on purpose, so the check comes back Failed and the card that renders is the
 * "check unavailable" one. That is the card this test drives. The other card - the one that lists
 * actual interactions - needs a lookup that returns rows, which the screen cannot be given without
 * a seam; it stays unproven until there is one, and this test does not pretend otherwise.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The language-region qualifier goes FIRST: Android orders qualifiers and Robolectric rejects
// them out of order (Qualifiers.java:35).
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class RemindersWarningCardsShotTest {

    @get:Rule val rule = createComposeRule()

    private val cardTitle = "تعذر فحص التداخلات الدوائية"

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
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AddEditPlanScreen(
                        arabic = true,
                        initialIngredientIds = listOf(1L, 2L),
                        initialDrugName = "أموكسيسيلين",
                    )
                }
            }
        }
        // The check runs in a LaunchedEffect against a repository that throws by design, so the
        // card appears a frame or two after composition: wait for it explicitly rather than
        // assuming an idle moment already contains it.
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(cardTitle, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.settleForShot()
        // The card is below the fold: scroll to it, then prove it is there before capturing, so a
        // frame can never be green because the card quietly failed to render.
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(cardTitle, substring = true))
        rule.settleForShot()
        rule.onNodeWithText(cardTitle, substring = true).assertExists()
        rule.onRoot().captureRoboImage("rem-warn-unavailable-ar-${if (dark) "dark" else "light"}.png")
    }

    @Test fun warningCardLight() = shot(false)

    @Test fun warningCardDark() = shot(true)
}
