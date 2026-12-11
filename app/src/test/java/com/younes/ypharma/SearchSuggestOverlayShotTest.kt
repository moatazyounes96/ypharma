package com.younes.ypharma

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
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
 * The search screen while the suggestion panel is open (Moa, 11 Dec 2026): the third suggestion row
 * sat on the Cosmetics chip and the result card under it was clipped, so the panel was not its own
 * surface. This renders that state in both languages so the fix can be seen, not just asserted.
 */
private val suggestResults = listOf(
    SearchIdxRow(
        category = "drugs", rowNo = 6467L, productId = "30259",
        tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin",
        subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
        shortFormEn = "Powder for infusion"
    )
)

private val suggestRows = listOf(
    NameIndex.Hit(NameIndex.Entry("GeneLeukim", null, "drugs", 11L, "primary"), 1),
    NameIndex.Hit(NameIndex.Entry("Genesa", null, "drugs", 12L, "primary"), 1),
    NameIndex.Hit(NameIndex.Entry("Genexol", null, "drugs", 13L, "primary"), 1),
    NameIndex.Hit(NameIndex.Entry("Genital Care", null, "cosmetics", 14L, "primary"), 1),
    NameIndex.Hit(NameIndex.Entry("Gentamicin", null, "drugs", 15L, "primary"), 1),
    NameIndex.Hit(NameIndex.Entry("Genta Eye Drops", null, "drugs", 16L, "primary"), 1)
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchSuggestOverlayEnShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null; SuggestionPreviewOverride = null }

    @Test fun panelOpen() {
        SearchPreviewOverride = suggestResults
        SuggestionPreviewOverride = suggestRows
        rule.setContent { YpharmaTheme { SearchScreen(arabic = false) } }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("suggest-overlay-en.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchSuggestOverlayArShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null; SuggestionPreviewOverride = null }

    @Test fun panelOpen() {
        SearchPreviewOverride = suggestResults
        SuggestionPreviewOverride = suggestRows
        rule.setContent { YpharmaTheme { SearchScreen(arabic = true) } }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("suggest-overlay-ar.png")
    }
}

/**
 * The same panel with the keyboard up. On a phone the suggestions are only ever on screen while the
 * IME is open, which cuts the visible height from 844dp to roughly 500dp; Robolectric renders no IME,
 * so the two frames above are a state the user never actually sees. This class renders the panel in a
 * 500dp-tall box rather than through a device qualifier: the constraint is the thing under test, and a
 * qualifier also drags in every resource bucket that keys off screen height (main, 11 Dec 2026).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class SearchSuggestOverlayKeyboardEnShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { SearchPreviewOverride = null; SuggestionPreviewOverride = null }

    @Test fun panelOpenWithKeyboard() {
        SearchPreviewOverride = suggestResults
        SuggestionPreviewOverride = suggestRows
        rule.setContent {
            YpharmaTheme {
                Box(Modifier.width(390.dp).height(500.dp)) { SearchScreen(arabic = false) }
            }
        }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("gen")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("suggest-overlay-keyboard-en.png")
    }
}
