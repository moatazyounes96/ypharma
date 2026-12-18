package com.younes.pharmadex

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.screens2.SearchPreviewOverride
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The dose calculator's search returns rows for a drug the catalogue has.
 *
 * This is the regression test for the defect reported from the shipped 1.0.256: "حاسبة الجرعات مش
 * شغالة - بجرب في أوجمنتين ما بيطلعش أي نتائج". The calculator was calling
 * CloudCatalogRepository.search, which selects s_en, s_ar, subtitle and price from the packages
 * view. That view no longer has those four columns, so PostgREST answered 400, the repository
 * turned it into Resource.Error and the screen drew an empty list for every query.
 *
 * The assertion is deliberately on the catalogue path the app actually uses, not on a fixture that
 * happens to carry the old column names: the dose screen must read its results through the same
 * loader as the search screen and home (loadCatalogResults, which honours SearchPreviewOverride and
 * otherwise calls PdCatalog.search). If it goes back to a private REST call, this test cannot see a
 * row and fails, offline, without a network.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DoseSearchPathTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null }

    private val augmentin = SearchIdxRow(
        category = "drugs", rowNo = 1719L, productId = "30259",
        tradeNameEn = "Augmentin 1 g Film-Coated Tablets", tradeNameAr = "أوجمنتين ١ جم أقراص مغلفة",
        sEn = "875 mg / 125 mg", subtitle = "Film-coated tablets", price = "139.00",
    )

    @Test
    fun typingADrugTheCatalogueHasDrawsAResultRow() {
        SearchPreviewOverride = listOf(augmentin)
        rule.setContent { DoseScreen(arabic = false) }
        rule.settleForShot()

        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("augm")
        rule.waitForIdle()

        // The screen debounces the query by 300 ms before it searches; wait for the row it draws.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Augmentin", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "the dose calculator drew no row for a drug the catalogue has - its search is not on the " +
                "catalogue path the rest of the app uses",
            rule.onAllNodesWithText("Augmentin", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
