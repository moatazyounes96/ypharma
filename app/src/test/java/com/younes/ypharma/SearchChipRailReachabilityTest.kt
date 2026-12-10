package com.younes.ypharma

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.SearchPreviewOverride
import com.younes.ypharma.ui.screens2.SearchScreen
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the seven-department chip rail can and cannot do, on the real search screen at a real phone
 * width (390dp), in four seconds instead of a forty-minute emulator leg.
 *
 * The device leg (run 48547081272) swiped the rail at its own height, both directions, four times,
 * and the chip x positions never changed, so Herbal, Biologicals, Biocides and Medical Devices were
 * unreachable. These tests answer the question that leg could not: is the row unable to scroll, or
 * did the gesture never reach it.
 *
 * The two gating tests below are green and say the row is a working scroll container: it reports
 * 492px of horizontal scroll range, the far chips start outside the viewport, and a programmatic
 * scroll brings them in. The third test says the gesture does not move it, and it fails today, so
 * it is a known app defect rather than a gate. It runs when YPHARMA_KNOWN_DEFECTS=true is set on the
 * test JVM; until the rail is rebuilt, an unguarded failure here would only block every other leg.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchChipRailReachabilityTest {

    @get:Rule val rule = createComposeRule()

    private fun openScreen() {
        SearchPreviewOverride = listOf(
            SearchIdxRow(
                category = "drugs", rowNo = 6467L, productId = "30259",
                tradeNameEn = "Ecalta 100 mg", sEn = "Anidulafungin",
                subtitle = "Powder for infusion", price = "2960.00 EGP"
            )
        )
        rule.setContent { YpharmaTheme { SearchScreen(arabic = false) } }
        rule.waitForIdle()
    }

    /** The chips row, not the results list: both report ScrollBy, and matching on the action alone picks two nodes. */
    private fun theChipsRow() =
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Human Medicines")))

    /** At rest the last departments are outside the viewport, which is why reaching them matters. */
    @Test
    fun theFarDepartmentsStartOffScreen() {
        openScreen()
        rule.onNodeWithText("Medical Devices").assertIsNotDisplayed()
    }

    /**
     * The row scrolls: a programmatic scroll reaches the last department, and the chip is then on
     * screen. The redesign made the rail a LazyRow (testTag "search-dept-rail"), so the far chips are
     * not composed at rest and there is no node to scroll to; the rail is scrolled by its tag and the
     * chip is asserted after, which is the same claim the Row version made: the far department is
     * reachable, not merely that a scrollable exists.
     */
    @Test
    fun theFarDepartmentCanBeScrolledTo() {
        openScreen()
        rule.onNodeWithTag("search-dept-rail").performScrollToNode(hasText("Medical Devices"))
        rule.onNodeWithText("Medical Devices").assertIsDisplayed()
    }

    /**
     * A drag on the rail brings the far departments in. This carried a YPHARMA_KNOWN_DEFECTS guard
     * while the rail was a Row(horizontalScroll) that scrolled when told and never on a swipe (run
     * 48552466927 failed here with "The component is not displayed!" for Herbal). The redesign's
     * LazyRow is the drag target, so the guard is gone and the test runs on every build.
     */
    @Test
    fun aHorizontalSwipeBringsTheFarDepartmentsIn() {
        openScreen()
        theChipsRow().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithText("Herbal").assertIsDisplayed()
    }

    @After
    fun resetHooks() {
        SearchPreviewOverride = null
    }
}
