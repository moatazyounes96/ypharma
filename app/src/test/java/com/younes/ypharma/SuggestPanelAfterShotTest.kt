package com.younes.ypharma

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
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
 * The suggestion panel as the shipped build draws it, in the same condition that showed the defect:
 * 390 x 500 dp - the height a phone has left with the keyboard up - six suggestions, and a real
 * result row underneath.
 *
 * The "before" frame is the one taken from 1.0.255 at 13:02 (suggest-overlay-keyboard-en.png), where
 * six suggestions pushed the department chips to the bottom edge and the result list off the screen.
 * This is the same size and the same fixture, so the two can be put side by side.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h500dp-port-mdpi-keyshidden-nonav")
class SuggestPanelAfterShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null; SuggestionPreviewOverride = null }

    private val result = SearchIdxRow(
        category = "drugs", rowNo = 6467L, productId = "30259",
        tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
        subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
        shortFormEn = "Powder for infusion",
    )

    private val six = listOf("Genes1", "Genes2", "Genes3", "Genes4", "Genes5", "Genes6").mapIndexed { i, n ->
        NameIndex.Hit(NameIndex.Entry(n, null, "drugs", 100L + i, "primary"), 1)
    }

    @Test fun theShippedPanelWithSixSuggestionsAndAResultRow() {
        SearchPreviewOverride = listOf(result)
        SuggestionPreviewOverride = six
        rule.setContent { YpharmaTheme { SearchScreen(arabic = false) } }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        // Wait for the debounced search, so the result row under the panel exists in the frame.
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Ecalta", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("suggest-after-500dp-six.png")
    }
}
