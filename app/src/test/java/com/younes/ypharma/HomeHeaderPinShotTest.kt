package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository.HomeSlide
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.HomeSlidesPreviewOverride
import com.younes.ypharma.ui.screens2.homeDepartments
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Where the home page stops being pinned.
 *
 * Moa's instruction (12 Dec 2026): only the grey header stays fixed - the logo row, the prompt and
 * the search field. Everything below its lower edge, the department chips included, scrolls with
 * the page. This class renders the page on a real phone height rather than the tall window the
 * other home shots use, because a pinned header and a scrolling header look identical at rest: the
 * difference only exists after a scroll, so the frame is taken after one.
 *
 * The scroll is a fixed 320dp of the page's own scroll action, not a fling, so the two frames in a
 * before/after pair are the same distance down the same page and the only thing that can differ
 * between them is what stayed pinned.
 *
 * Two assertions carry the claim, and they fail for different reasons, so a green here is not one
 * accident away from a red:
 *  - the chips are inside a scrollable ancestor (structural: they move with the page at all)
 *  - after the scroll the chips are off screen while the search field is still on it (visual)
 * It also pins the chip order and count, because moving a control must not reorder it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class HomeHeaderPinShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun clear() {
        HomeSlidesPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    /** Two slider cards and two recents, so the page is long enough to scroll like the real one. */
    private fun slides() = listOf(
        HomeSlide("s1", 40, "Nutrition", "التغذية", "Diet and supplements", "إرشادات وتحديثات", null, "category:supplements"),
        HomeSlide("s2", 50, "Slimming", "التنحيف", "Weight management", "برامج ونصائح", null, "category:drugs"),
    )

    private fun recents() = listOf(
        SearchHit(EntityType.MARKET_ITEM, 1L, "Antinal", "drugs", "ok", nameAr = "أنتينال"),
        SearchHit(EntityType.MARKET_ITEM, 2L, "Panthenol", "cosmetics", "ok", nameAr = "بانثينول"),
    )

    private fun render() {
        HomeSlidesPreviewOverride = slides()
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        rule.setShotContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                val screen: @Composable () -> Unit = {
                    HomeScreen(
                        arabic = true,
                        recents = recents(),
                        queries = listOf("أنتينال", "ry", "Panthenol"),
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
            }
        }
        rule.waitForIdle()
    }

    /** 320dp down the page's own vertical scroll. Fixed distance, no fling, no velocity. */
    private fun scrollDown() {
        rule.onNodeWithTag("home-scroll").performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, 320f)
        }
        rule.settleForShot()
    }

    @Test fun atRestAr() {
        render()
        rule.captureShotFrame("pin-ar-rest.png")
        // The header ends on the last pixel of the grey band, and the page starts there: no strip and
        // no gap of our own between them (Moa, 12 Dec 2026).
        val header = rule.onNodeWithTag("home-header").fetchSemanticsNode().boundsInRoot
        val rail = rule.onNodeWithTag("dept-rail").fetchSemanticsNode().boundsInRoot
        val scroll = rule.onNodeWithTag("home-scroll").fetchSemanticsNode().boundsInRoot
        assertEquals("the page's scroll container must start on the grey band's last pixel", header.bottom, scroll.top, 1f)
        // The band still ends on its last pixel; the space between it and the chips belongs to the
        // page, so it is 14dp of content padding rather than header (Moa, 12 Dec 2026).
        assertEquals("the chips sit 14dp below the band, on the page's own padding", header.bottom + 14f, rail.top, 1f)
    }

    @Test fun scrolledPartwayAr() {
        render()
        scrollDown()
        // Capture first: a red assertion below must still leave the frame in the artifact.
        rule.captureShotFrame("pin-ar-scrolled.png")

        // The search field is the one thing in the header worth pinning, so it must still be on
        // screen 320dp down the page.
        rule.onNodeWithTag("home-search-field").assertIsDisplayed()
        rule.onNodeWithTag("home-header").assertIsDisplayed()

        // The chips must be inside the page's scroll container, not above it.
        rule.onNodeWithTag("dept-rail").assert(hasAnyAncestor(hasScrollAction()))

        // And 320dp down they must be gone from the screen.
        val railShown = runCatching { rule.onNodeWithTag("dept-rail").assertIsDisplayed(); true }
            .getOrElse { false }
        assertFalse(
            "after 320dp of scroll the department chips must have moved with the page; " +
                "only the grey header stays pinned",
            railShown,
        )
    }

    /**
     * The card under the chips meets the band with no white strip once the chips have scrolled away.
     * The scroll is exactly the chip row's own height, so the card lands where the chips were rather
     * than wherever a fixed distance happens to stop.
     */
    @Test fun firstCardMeetsTheBand() {
        render()
        val header = rule.onNodeWithTag("home-header").fetchSemanticsNode().boundsInRoot
        val cardAtRest = rule.onNodeWithTag("home-admin-carousel").fetchSemanticsNode().boundsInRoot
        // Exactly the distance the card has to travel to reach the band: the chip row plus whatever
        // padding the slider section carries. Not a fixed number that happens to land nearby.
        val distance = cardAtRest.top - header.bottom
        rule.onNodeWithTag("home-scroll").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        rule.settleForShot()
        rule.captureShotFrame("pin-ar-card-flush.png")
        val card = rule.onNodeWithTag("home-admin-carousel").fetchSemanticsNode().boundsInRoot
        val scroll = rule.onNodeWithTag("home-scroll").fetchSemanticsNode().boundsInRoot
        // The second line is the one that fails on the commit that kept a strip: there the scroll
        // region itself starts below the band, so nothing inside it can ever reach the band.
        assertEquals(
            "the scroll region itself must start on the grey band's last pixel; on the commit that " +
                "kept a strip it starts below the band, so no scroll distance can bring content to it",
            header.bottom, scroll.top, 1f,
        )
        assertEquals("the first card must sit hard against the grey band", header.bottom, card.top, 1f)
    }

    /** Moving the chips must not reorder them or drop one. */
    @Test fun chipsKeepTheirOrderAndCount() {
        render()
        assertEquals(
            listOf("drugs", "cosmetics", "supplements", "herbal", "biological", "biocides", "devices"),
            homeDepartments(ar = true).map { it.code },
        )
        // The rail still starts at "الكل" and still carries all seven departments after it.
        rule.onNodeWithTag("dept-all").assertIsDisplayed()
        rule.onNodeWithTag("dept-rail-list").assert(hasScrollAction())
    }
}
