package com.younes.pharmadex

import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.CatalogFilterState
import com.younes.pharmadex.ui.screens2.applyCatalogFilters
import com.younes.pharmadex.ui.screens2.hiddenMakeupCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's makeup rule (28 Dec 2026): makeup is hidden unless the switch is on, the switch says
 * how many products it is holding back, and a search that names a makeup product still finds it.
 * The bucket comes from the pack, so a medicine can never be hidden by this filter.
 */
class MakeupFilterTest {

    private fun row(name: String, bucket: String?, rowNo: Long) = SearchIdxRow(
        category = if (bucket == null) "drugs" else "cosmetics",
        rowNo = rowNo,
        productId = "p$rowNo",
        tradeNameEn = name,
        bucket = bucket,
    )

    private val rows = listOf(
        row("Augmentin", null, 1),
        row("Cerave Moisturizing Cream", "care", 2),
        row("Maybelline Mascara", "makeup", 3),
        row("Essence Lip Gloss", "makeup", 4),
    )

    @Test
    fun `makeup is hidden by default and the count says how many`() {
        val state = CatalogFilterState()
        val shown = applyCatalogFilters(rows, state, arabic = false, query = "")
        assertEquals(listOf("Augmentin", "Cerave Moisturizing Cream"), shown.map { it.tradeNameEn })
        assertEquals(2, hiddenMakeupCount(rows, state, ""))
    }

    @Test
    fun `the switch shows the makeup`() {
        val state = CatalogFilterState(showMakeup = true)
        val shown = applyCatalogFilters(rows, state, arabic = false, query = "")
        assertEquals(4, shown.size)
        assertEquals(0, hiddenMakeupCount(rows, state, ""))
    }

    @Test
    fun `a search that names a makeup product still finds it`() {
        val state = CatalogFilterState()
        val shown = applyCatalogFilters(rows, state, arabic = false, query = "maybelline")
        assertTrue(shown.any { it.tradeNameEn == "Maybelline Mascara" })
        assertTrue(shown.none { it.tradeNameEn == "Essence Lip Gloss" })
        assertEquals(1, hiddenMakeupCount(rows, state, "maybelline"))
    }

    @Test
    fun `a medicine is never hidden by the makeup rule`() {
        val state = CatalogFilterState()
        val shown = applyCatalogFilters(listOf(row("Augmentin", null, 1)), state, arabic = false, query = "")
        assertEquals(1, shown.size)
    }

    @Test
    fun `clear all goes back to the default and hides the makeup again`() {
        val state = CatalogFilterState(showMakeup = true, sort = com.younes.pharmadex.ui.screens2.CatalogSortMode.PRICE_ASC)
        val cleared = state.cleared()
        assertEquals(false, cleared.showMakeup)
        assertEquals(com.younes.pharmadex.ui.screens2.CatalogSortMode.PRICE_ASC, cleared.sort)
    }
}
