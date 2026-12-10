package com.younes.ypharma

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Finding S-04 (frame 18): the suggestion panel used to stay open after a department chip was
 * tapped, so a filtered result list and an unfiltered suggestion list sat on screen at once.
 *
 * The rule the user decided (main, 2026-12-10 14:30): the panel follows the query input, not the
 * chip selection. It shows while the query is being edited, a chip tap ends that editing without
 * touching the text, and the next keystroke brings it back.
 *
 * Two tests, and both are needed: one that the panel is gone after the chip tap with the query and
 * the filtered results intact, one that typing again reopens it on the same text. A fix that cleared
 * the query would pass the first and fail the second, and clearing the query is exactly what the
 * user ruled out.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Wide enough that every department chip is on screen, so the tap is a real tap and not a scroll.
@Config(qualifiers = "w1400dp-h900dp-port-mdpi-keyshidden-nonav")
class SearchPanelDismissTest {

    @get:Rule val rule = createComposeRule()

    private val results = listOf(
        SearchIdxRow(
            category = "drugs", rowNo = 6467L, productId = "30259",
            tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
            subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
            shortFormEn = "Powder for infusion"
        )
    )

    // A name that is not in the results, so its presence on screen can only be the panel.
    private val panelRows = listOf(
        NameIndex.Hit(NameIndex.Entry("Augmentin 625", null, "drugs", 1L, "primary"), 1)
    )

    private fun openScreen() {
        SearchPreviewOverride = results
        SuggestionPreviewOverride = panelRows
        rule.setContent { YpharmaTheme { SearchScreen(arabic = false) } }
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput(text)
        rule.waitForIdle()
    }

    private fun panelShowing(): Boolean =
        rule.onAllNodesWithText("Augmentin 625").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun chipTapClosesThePanelAndKeepsTheQueryAndTheResults() {
        openScreen()
        type("aug")
        rule.waitUntil(5_000) { panelShowing() }

        rule.onNodeWithText("Herbal").performClick()
        rule.waitForIdle()

        assert(!panelShowing()) {
            "the suggestion panel was still on screen after the Herbal chip was tapped"
        }
        // The typed text is what the filtered search is for: it must survive the tap.
        rule.onNode(hasSetTextAction()).assert(hasText("aug"))
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Ecalta", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theNextKeystrokeBringsThePanelBackOnTheSameText() {
        openScreen()
        type("aug")
        rule.waitUntil(5_000) { panelShowing() }

        rule.onNodeWithText("Herbal").performClick()
        rule.waitForIdle()
        assert(!panelShowing())

        type("m")
        rule.waitUntil(5_000) { panelShowing() }
        rule.onNode(hasSetTextAction()).assert(hasText("augm"))
    }

    @After
    fun resetHooks() {
        SearchPreviewOverride = null
        SuggestionPreviewOverride = null
    }
}
