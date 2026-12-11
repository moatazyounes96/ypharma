package com.younes.ypharma

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.SearchFetchCount
import com.younes.ypharma.ui.screens2.SearchPreviewOverride
import com.younes.ypharma.ui.screens2.SearchRetention
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.screens2.SuggestionPreviewOverride
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Coming back from a drug page must show the list the user was reading, not a spinner over a fresh
 * query (main, S-04).
 *
 * The assertion is on the number of searches that reached the fetch path, not on the picture: a
 * screen that repainted the same rows after a second call would look identical and still be wrong,
 * because the second call is what made the return feel slow and what a metered connection pays for.
 *
 * The last test is the other direction: a query the route asks for is a new question, so the
 * retained answer must not be used to answer it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchRetentionTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        SearchPreviewOverride = null
        SuggestionPreviewOverride = null
        SearchFetchCount = 0
    }

    private val results = listOf(
        SearchIdxRow(
            category = "drugs", rowNo = 6467L, productId = "30259",
            tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
            subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
            shortFormEn = "Powder for infusion"
        )
    )

    private val panelRows = listOf(
        NameIndex.Hit(NameIndex.Entry("Augmentin 625", null, "drugs", 1L, "primary"), 1)
    )

    private fun resultOnScreen(): Boolean =
        rule.onAllNodesWithText("Ecalta", substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun panelOnScreen(): Boolean =
        rule.onAllNodesWithTag("search-suggest-panel").fetchSemanticsNodes().isNotEmpty()

    /**
     * Renders the search screen, and a stand-in for a drug page, behind one flag: flipping the flag
     * disposes the search screen exactly as a navigation to a detail page does.
     */
    private fun host(showSearch: androidx.compose.runtime.MutableState<Boolean>, retention: SearchRetention, query: String) {
        rule.setContent {
            YpharmaTheme {
                if (showSearch.value) SearchScreen(arabic = false, initialQuery = query, retention = retention)
                else Text("drug page")
            }
        }
    }

    @Test
    fun returningFromADrugPageKeepsTheAnswerAndSearchesNothing() {
        SearchPreviewOverride = results
        SuggestionPreviewOverride = panelRows
        SearchFetchCount = 0
        val retention = SearchRetention()
        val showSearch = mutableStateOf(true)
        host(showSearch, retention, "gen")

        rule.waitUntil(5_000) { resultOnScreen() }
        assertEquals("the first entry must search exactly once", 1, SearchFetchCount)

        // Open the suggestion panel, so its closure on return is a real observation and not a panel
        // that was never there.
        rule.onNode(hasSetTextAction()).performClick()
        rule.waitUntil(5_000) { panelOnScreen() }

        // Leave for the drug page and come back.
        showSearch.value = false
        rule.waitForIdle()
        showSearch.value = true
        rule.waitUntil(5_000) { resultOnScreen() }

        assertEquals("the return re-ran the search", 1, SearchFetchCount)
        assertTrue("the suggestion panel was still open after coming back", !panelOnScreen())
        rule.onNode(hasSetTextAction()).assert(hasText("gen"))
    }

    @Test
    fun aNewQueryFromTheRouteIsNotAnsweredFromTheRetainedList() {
        SearchPreviewOverride = results
        SearchFetchCount = 0
        val retention = SearchRetention()
        retention.key = Triple("gen", null, "All")
        retention.rows = results
        val showSearch = mutableStateOf(true)
        host(showSearch, retention, "amox")

        rule.waitUntil(5_000) { resultOnScreen() }
        assertEquals("a query the route asked for must be searched, not restored", 1, SearchFetchCount)
    }

    @Test
    fun anEmptyRetentionSearchesOnce() {
        SearchPreviewOverride = results
        SearchFetchCount = 0
        val showSearch = mutableStateOf(true)
        host(showSearch, SearchRetention(), "gen")

        rule.waitUntil(5_000) { resultOnScreen() }
        assertEquals(1, SearchFetchCount)
    }
}
