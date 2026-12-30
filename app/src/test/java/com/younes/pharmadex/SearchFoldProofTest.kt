package com.younes.pharmadex

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.HomeScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What a tap on the search field actually does to the page, measured instead of described.
 *
 * The question this answers is the one three rounds of frames could not: does the hero fold when the
 * field is entered, and does the bar above it move while the hero folds, and by how many pixels. So
 * this renders the real HomeScreen at a phone viewport, reads the hero's and the field's bounds in
 * the layout, taps the field the way a finger would, lets the animation settle, and reads the same
 * two bounds again. Both states are also written out as frames, so the numbers can be checked
 * against what is on screen.
 *
 * It prints one line per measurement. The numbers are the evidence; the assertions only guard the
 * part that is a promise (the hero must fold, the bar must stay inside the screen).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchFoldProofTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun home(ar: Boolean) {
        rule.setContent {
            CompositionLocalProvider(
                PdTestStatusBarInset provides 0.dp,
                LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                Box { HomeScreen(arabic = ar) }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
    }

    private fun heroPresent(): Boolean =
        rule.onAllNodesWithTag("home-hero", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun heroHeightPx(): Float =
        if (!heroPresent()) 0f
        else rule.onNodeWithTag("home-hero", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height

    private fun barTopPx(): Float =
        rule.onNodeWithTag("home-search-field", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun tappingTheSearchFieldFoldsTheHeroAndTheBarIsMeasured() {
        home(ar = true)

        val heroBefore = heroHeightPx()
        val barBefore = barTopPx()
        rule.onRoot().captureRoboImage("vr-fold-1-at-rest.png")
        println("FOLD at-rest    heroHeightPx=${heroBefore} barTopPx=${barBefore} heroPresent=${heroPresent()}")

        rule.onNodeWithTag("home-search-query", useUnmergedTree = true).performClick()
        rule.settleForShot()

        val heroAfter = heroHeightPx()
        val barAfter = barTopPx()
        rule.onRoot().captureRoboImage("vr-fold-2-after-tap.png")
        println("FOLD after-tap  heroHeightPx=${heroAfter} barTopPx=${barAfter} heroPresent=${heroPresent()}")
        println("FOLD delta      hero=${heroAfter - heroBefore}px bar=${barAfter - barBefore}px")

        assertTrue(
            "the hero must fold when the field is entered: was ${heroBefore}px, now ${heroAfter}px",
            heroAfter < heroBefore,
        )
        assertTrue("the bar must stay on the page, not above it: ${barAfter}px", barAfter >= 0f)
    }

    @Test
    fun theModeCircleIsInTheHeroAndThePageFollowsIt() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        home(ar = true)
        rule.onRoot().captureRoboImage("vr-mode-1-light.png")
        println("MODE light heroPresent=${heroPresent()}")

        AppThemeState.mode = ThemeMode.DARK
        AppThemeState.systemDark = true
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-mode-2-dark.png")
        println("MODE dark  heroPresent=${heroPresent()}")

        assertTrue("the hero carries the mode circle, so it must exist in both modes", heroPresent())
    }
}
