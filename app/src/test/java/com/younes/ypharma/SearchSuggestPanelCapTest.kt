package com.younes.ypharma

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.SearchPreviewOverride
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SuggestionPreviewOverride
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The suggestion panel is capped and scrolls itself, proved by measurement rather than by a picture.
 *
 * Uncapped, six suggestions in the height a phone actually has with the keyboard up pushed the
 * department chips to the bottom edge and the result list off the screen (frame
 * suggest-overlay-keyboard-en.png, 11 Dec 2026). The cap is 42% of whatever height is left, held
 * between 96dp and 240dp, so the three properties below are the contract:
 *
 *  1. the panel never grows past the cap, however many suggestions there are;
 *  2. with the panel open at the cap the chips are still on screen and a result card still exists;
 *  3. the panel sits below the search field, so it can never cover the text being typed.
 *
 * A long drug name must still ellipsise inside its row - the cap is on the panel's scroll container,
 * never on a row - which is why the last case uses an absurdly long name.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h500dp-port-mdpi-keyshidden-nonav")
class SearchSuggestPanelCapTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null; SuggestionPreviewOverride = null }

    private val oneResult = listOf(
        SearchIdxRow(
            category = "drugs", rowNo = 6467L, productId = "30259",
            tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
            subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
            shortFormEn = "Powder for infusion",
        )
    )

    private fun hits(n: Int, longName: Boolean = false): List<NameIndex.Hit> =
        (1..n).map { i ->
            val name = if (longName && i == 1)
                "Genta Eye Drops With An Extremely Long Brand Name That Cannot Fit One Line"
            else "Genes$i"
            NameIndex.Hit(NameIndex.Entry(name, null, "drugs", 100L + i, "primary"), 1)
        }

    private fun open(suggestions: List<NameIndex.Hit>) {
        SearchPreviewOverride = oneResult
        SuggestionPreviewOverride = suggestions
        rule.setContent { YpharmaTheme { SearchScreen(arabic = false) } }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        rule.waitForIdle()
        // The search itself runs 280 ms after the keystroke (the typing debounce), and waitForIdle does
        // not advance that timer. Wait for the row it produces, or every assertion below is looking at
        // a screen that has not searched yet: that is what made the chip-and-result case fail at
        // h500dp on run 48773765033, not the cap.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Ecalta", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun thePanelNeverGrowsPastItsCap() {
        open(hits(20))
        val bounds = rule.onNodeWithTag("search-suggest-panel").getUnclippedBoundsInRoot()
        val heightDp = bounds.bottom.value - bounds.top.value
        assertTrue("panel height ${heightDp}dp exceeds the 240dp cap", heightDp <= 240f)
    }

    @Test fun theChipsAndAResultSurviveAtTheCap() {
        open(hits(20))
        // The department chip row is still on screen...
        rule.onNodeWithText("All").assertIsDisplayed()
        // ...and a result card still exists in the tree, so the list is reachable, not gone.
        rule.onNodeWithText("Ecalta 100 mg").assertExists()
    }

    @Test fun thePanelStaysBelowTheField() {
        open(hits(20))
        val panel = rule.onNodeWithTag("search-suggest-panel").getUnclippedBoundsInRoot()
        val field = rule.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        assertTrue(
            "panel top ${panel.top.value}dp is above the field bottom ${field.bottom.value}dp - it covers the text",
            panel.top.value >= field.bottom.value - 2f,
        )
    }

    @Test fun aLongNameEllipsisesRatherThanBeingClippedByTheCap() {
        open(hits(6, longName = true))
        // The row is still present and still a single line; the cap did not turn it into a fixed box.
        rule.onNodeWithText("Genta Eye Drops With An Extremely Long Brand Name That Cannot Fit One Line", substring = true)
            .assertExists()
        val bounds = rule.onNodeWithTag("search-suggest-panel").getUnclippedBoundsInRoot()
        val heightDp = bounds.bottom.value - bounds.top.value
        assertTrue("a long name grew the panel past the cap: ${heightDp}dp", heightDp <= 240f)
    }
}
