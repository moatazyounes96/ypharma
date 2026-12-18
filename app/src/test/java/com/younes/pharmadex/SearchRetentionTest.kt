package com.younes.pharmadex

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
import com.younes.pharmadex.data.NameIndex
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.SearchFetchCount
import com.younes.pharmadex.ui.screens2.SearchPreviewOverride
import com.younes.pharmadex.ui.screens2.SearchRetention
import com.younes.pharmadex.ui.screens2.SearchScreen
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Assert.assertEquals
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


    private fun resultOnScreen(): Boolean =
        rule.onAllNodesWithText("Ecalta", substring = true).fetchSemanticsNodes().isNotEmpty()

    /**
     * Renders the search screen, and a stand-in for a drug page, behind one flag: flipping the flag
     * disposes the search screen exactly as a navigation to a detail page does.
     */
    private fun host(showSearch: androidx.compose.runtime.MutableState<Boolean>, retention: SearchRetention, query: String) {
        rule.setContent {
            PharmadexTheme {
                if (showSearch.value) SearchScreen(arabic = false, initialQuery = query, retention = retention)
                else Text("drug page")
            }
        }
    }

    @Test
    fun returningFromADrugPageKeepsTheAnswerAndSearchesNothing() {
        SearchPreviewOverride = results
        SearchFetchCount = 0
        val retention = SearchRetention()
        val showSearch = mutableStateOf(true)
        host(showSearch, retention, "gen")

        rule.waitUntil(5_000) { resultOnScreen() }
        assertEquals("the first entry must search exactly once", 1, SearchFetchCount)

        // Leave for the drug page and come back. The search screen has no suggestion panel (the
        // owner's decision on 17 Dec 2026), so the retention claim is the whole claim: the answer,
        // the query and the single fetch all survive the trip.

        showSearch.value = false
        rule.waitForIdle()
        showSearch.value = true
        rule.waitUntil(5_000) { resultOnScreen() }

        assertEquals("the return re-ran the search", 1, SearchFetchCount)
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
