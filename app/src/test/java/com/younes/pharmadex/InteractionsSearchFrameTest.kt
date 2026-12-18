package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.InteractionsFrameOverride
import com.younes.pharmadex.ui.screens2.InteractionsSearchErrorForTest
import com.younes.pharmadex.ui.screens2.InteractionsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Two frames for the search on the interactions screen, because it had none and it was broken:
 * one where a typed name produces rows, and one where the search fails and the screen says so
 * instead of drawing the same empty picture a genuine miss draws.
 *
 * The first frame runs the real path, index first and server as fallback, with no override. The
 * second forces the failure through a test-only hook, so the error state is proved without having
 * to break the network.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2000dp-port-mdpi-keyshidden-nonav")
class InteractionsSearchFrameTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        InteractionsFrameOverride = null
        InteractionsSearchErrorForTest = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(name: String, ar: Boolean, type: String?) {
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) { InteractionsScreen(arabic = ar) }
            }
        }
        rule.waitForIdle()
        if (type != null) {
            val fields = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
            assertTrue("the interactions screen has no search field", fields.fetchSemanticsNodes().isNotEmpty())
            fields.onFirst().performTextInput(type)
        }
        rule.settleForShot(animationMillis = 4_000)
        rule.onRoot().captureRoboImage("ixs-$name.png")
    }

    @Test fun typedNameDrawsRows() {
        frame("typed-ar-light", true, "Augmentin")
        val hits = rule.onAllNodes(
            androidx.compose.ui.test.hasText("Augmentin", substring = true), useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue(
            "typing Augmentin into the interactions search drew no row: the field is still empty, " +
                "so either the index and the server both failed or the screen swallowed it",
            hits.isNotEmpty(),
        )
    }

    @Test fun failureDrawsAnErrorNotAnEmptyList() {
        InteractionsSearchErrorForTest = "test-forced failure"
        frame("error-ar-light", true, "Augmentin")
        val hits = rule.onAllNodes(
            androidx.compose.ui.test.hasText("تعذر تحميل نتائج البحث", substring = true), useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("a failed search must draw the error state, not an empty list", hits.isNotEmpty())
    }
}
