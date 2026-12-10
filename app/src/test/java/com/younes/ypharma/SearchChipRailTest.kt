package com.younes.ypharma

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
 * The department chip rail, on the real search screen, at a real phone width.
 *
 * Why this exists: run 48547081272 swiped the rail at its own height, in both directions, four times
 * over, and the chip x positions never changed, so Herbal, Biologicals, Biocides and Medical Devices
 * could not be reached on the device. Before blaming the harness again this pins the behaviour down
 * without an emulator: at 390dp the rail is wider than the screen, the last chips start off screen,
 * and a horizontal swipe on the rail has to bring them in. If the swipe assertion fails here, the
 * defect is in the app and it reproduces in four seconds instead of a forty-minute leg.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchChipRailTest {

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

    /** The rail is wider than the screen, so the far departments start outside the viewport. */
    @Test
    fun theFarDepartmentsStartOffScreen() {
        openScreen()
        rule.onNodeWithText("Medical Devices").assertIsNotDisplayed()
    }

    /** A horizontal swipe on the rail brings the far departments in. This is the device gesture. */
    @Test
    fun aHorizontalSwipeBringsTheFarDepartmentsIn() {
        openScreen()
        // The chips row, not the results list: both report ScrollBy, and matching on the action alone
        // picked two nodes and failed the test on the selector rather than on the swipe (run 48551860893).
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Human Medicines")))
            .performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithText("Herbal").assertIsDisplayed()
    }

    /** And the far department is reachable programmatically, which separates a scroll defect from a gesture one. */
    @Test
    fun theFarDepartmentCanBeScrolledTo() {
        openScreen()
        rule.onNodeWithText("Medical Devices").performScrollTo().assertIsDisplayed()
    }

    @After
    fun resetHooks() {
        SearchPreviewOverride = null
    }
}
