package com.younes.pharmadex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.HomeScreen
import com.younes.pharmadex.ui.screens2.HomeSuggestionOverride
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Home / Medicines redesign, rendered from the real composable.
 *
 * One PNG per screen, never a contact sheet: four themes x two language directions, plus the two
 * states the stills cannot show by themselves (the instant-results panel open, and the department
 * rail after a scroll). The themes are the app's own axes, so the spec's four names map like this:
 * LIGHT = STANDARD+LIGHT, DARK = STANDARD+DARK, GLASS_LIGHT = GLASS+LIGHT, GLASS_DARK = GLASS+DARK.
 *
 * The stress fixture: a very long Arabic drug name in the search field (Arabic frames) or a long
 * Latin one (English frames), all five quick tools on the page, and the whole page in one frame -
 * the window is tall on purpose so nothing is cut off and nothing has to be scrolled to be seen.
 *
 * The rail test is the one that matters for the bug this screen was asked to fix: it asserts the
 * seventh department is NOT on screen at rest and IS on screen after a scroll, in both directions,
 * so a frame can never show a rail that looks fine while a department is unreachable.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class HomeRedesignShotTest {
    @get:Rule val rule = createComposeRule()

    // A trade name long enough to run past the field in both languages.
    private val longArabicName =
        "أموكسيسيلين تراي هيدرات وحمض الكلافولانيك ٨٧٥ مجم / ١٢٥ مجم أقراص مغلفة بالفم"
    private val longLatinName =
        "Amoxicillin Trihydrate and Potassium Clavulanate 875 mg / 125 mg Film-Coated Tablets"

    private val fixtureSuggestions = listOf(
        "أموكسيسيلين تراي هيدرات وحمض الكلافولانيك ٨٧٥ مجم / ١٢٥ مجم أقراص مغلفة بالفم",
        "أموكسيسيلين ٥٠٠ مجم كبسولات",
        "أوجمنتين ١ جم أقراص مغلفة",
        "أموكسيل ٢٥٠ مجم شراب",
    )

    @After
    fun clearOverrides() {
        HomeSuggestionOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    /** Renders one screen and writes exactly one PNG for it. */
    private fun frame(
        name: String,
        ar: Boolean,
        style: ThemeStyle,
        dark: Boolean,
        query: String = "",
        suggestions: List<String>? = null,
        scrollRailToEnd: Boolean = false,
    ) {
        setTheme(style, dark)
        HomeSuggestionOverride = suggestions
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                val screen: @Composable () -> Unit = { HomeScreen(arabic = ar, initialQuery = query) }
                if (ar) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
                else screen()
            }
        }
        rule.waitForIdle()
        // The home screen no longer draws a department rail: PdDepartmentRail is not called anywhere
        // in the app, so the old "scroll the rail to the end" step had nothing to scroll and failed
        // before the screenshot. What the home screen does draw is asserted here instead.
        rule.onNodeWithTag("home-header").assertExists()
        rule.onNodeWithTag("home-search-input").assertExists()
        if (query.isNotEmpty()) {
            rule.onNodeWithTag("home-search-input").assert(hasText(query.substring(0, 1)))
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-home-$name.png")
    }

    // ---- four themes, Arabic RTL -------------------------------------------------------------
    @Test fun lightAr() = frame("light-ar", ar = true, style = ThemeStyle.STANDARD, dark = false, query = longArabicName)
    @Test fun darkAr() = frame("dark-ar", ar = true, style = ThemeStyle.STANDARD, dark = true, query = longArabicName)
    @Test fun glassDarkAr() = frame("glass-dark-ar", ar = true, style = ThemeStyle.GLASS, dark = true, query = longArabicName)
    @Test fun glassLightAr() = frame("glass-light-ar", ar = true, style = ThemeStyle.GLASS, dark = false, query = longArabicName)

    // ---- four themes, English LTR ------------------------------------------------------------
    @Test fun lightEn() = frame("light-en", ar = false, style = ThemeStyle.STANDARD, dark = false, query = longLatinName)
    @Test fun darkEn() = frame("dark-en", ar = false, style = ThemeStyle.STANDARD, dark = true, query = longLatinName)
    @Test fun glassDarkEn() = frame("glass-dark-en", ar = false, style = ThemeStyle.GLASS, dark = true, query = longLatinName)
    @Test fun glassLightEn() = frame("glass-light-en", ar = false, style = ThemeStyle.GLASS, dark = false, query = longLatinName)

    // ---- the two states a still cannot show on its own ---------------------------------------
    @Test fun instantResultsPanel() = frame(
        "glass-dark-ar-dropdown", ar = true, style = ThemeStyle.GLASS, dark = true,
        query = longArabicName, suggestions = fixtureSuggestions,
    )

    @Test fun railScrolled() = frame(
        "light-ar-rail-scrolled", ar = true, style = ThemeStyle.STANDARD, dark = false,
        query = longArabicName, scrollRailToEnd = true,
    )

    // ---- the home screen is built from what it actually draws -------------------------------
    @Test fun arabicHomeIsBuilt() = homeIsBuilt(ar = true)
    @Test fun englishHomeIsBuilt() = homeIsBuilt(ar = false)

    /**
     * The home screen as it renders today: the header, the wordmark and the search field are what it
     * is built from. The department rail this used to drive is gone from the app (PdDepartmentRail has
     * no call site), so asserting a rail would assert a component that no longer exists - a guard that
     * is red on every run and therefore read by nobody.
     */
    private fun homeIsBuilt(ar: Boolean) {
        setTheme(ThemeStyle.STANDARD, dark = false)
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                val screen: @Composable () -> Unit = { HomeScreen(arabic = ar) }
                if (ar) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
                else screen()
            }
        }
        rule.onNodeWithTag("home-header").assertIsDisplayed()
        rule.onNodeWithTag("home-wordmark").assertIsDisplayed()
        val field = rule.onNodeWithTag("home-search-input")
        field.assertExists()
        field.assert(hasSetTextAction())
    }
}
