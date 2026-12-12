package com.younes.ypharma

import androidx.compose.ui.test.*
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository.HomeSlide
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.HomeSlidesPreviewOverride
import com.younes.ypharma.ui.screens2.HomeSuggestionOverride
import com.younes.ypharma.ui.screens2.SearchPreviewOverride
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h900dp-port-mdpi-keyshidden-nonav")
class HomeInlineSearchShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        HomeSlidesPreviewOverride = null
        HomeSuggestionOverride = null
        SearchPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun capture(ar: Boolean, dark: Boolean, suffix: String, glass: Boolean = false) {
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        HomeSlidesPreviewOverride = listOf(HomeSlide(
            "layout-fixture", 0, "Catalogue banner", "بانر الدليل", null, null, null, "feature:drug_search",
        ))
        val match = if (ar) "تينوتنس" else "Tenotens"
        HomeSuggestionOverride = listOf(match)
        SearchPreviewOverride = listOf(SearchIdxRow(
            category = "drugs", rowNo = 3712L, productId = "3712", tradeNameEn = "Tenotens",
            tradeNameAr = "تينوتنس", sEn = "100 mg", sAr = "100 mg", subtitle = "Film-coated tablet",
            price = "11", ingredientEn = "Atenolol", ingredientAr = "أتينولول",
        ))
        var opened: String? = null
        rule.setShotContent { YpharmaTheme { HomeScreen(arabic = ar, onOpenDetail = { _, _, _, pid -> opened = pid }) } }
        val banner = rule.onNodeWithTag("home-admin-carousel")
        val field = rule.onNodeWithTag("home-search-query")
        val rail = rule.onNodeWithTag("dept-rail")
        assertTrue(field.fetchSemanticsNode().boundsInRoot.bottom <= rail.fetchSemanticsNode().boundsInRoot.top)
        val bounds = banner.fetchSemanticsNode().boundsInRoot
        assertTrue(rail.fetchSemanticsNode().boundsInRoot.bottom <= bounds.top)
        assertEquals(16f, bounds.left, 0.1f)
        assertEquals(374f, bounds.right, 0.1f)
        assertEquals(160f, bounds.height, 0.1f)
        rule.onNodeWithTag("home-hero").assertDoesNotExist()
        rule.captureShotFrame("medicines-$suffix-empty.png")
        field.performClick()
        val input = rule.onNodeWithTag("home-search-input")
        input.assertIsFocused().performTextInput(match)
        val dropdown = rule.onNodeWithTag("home-search-dropdown")
        rule.settleForShot()
        rule.captureShotFrame("medicines-$suffix-suggestions.png")
        try {
            rule.waitUntil(5_000) { dropdown.isDisplayed() }
        } catch (e: Throwable) {
            println(rule.onRoot(useUnmergedTree = true).printToString())
            throw e
        }
        rule.onNodeWithTag("dept-drugs").performClick()
        rule.onNodeWithTag("home-search-dropdown").assertDoesNotExist()
        val result = rule.onNode(hasAnyAncestor(hasTestTag("home-catalog-results")) and hasText(match))
        rule.waitUntil(5_000) { result.isDisplayed() }
        rule.captureShotFrame("medicines-$suffix-results.png")
        result.performClick()
        rule.runOnIdle { assertEquals("3712", opened) }
    }

    @Test fun lightArabic() = capture(true, false, "ar-light")
    @Test fun darkArabic() = capture(true, true, "ar-dark")
    @Test fun lightEnglish() = capture(false, false, "en-light")
    @Test fun darkEnglish() = capture(false, true, "en-dark")
    @Test fun glassLightArabic() = capture(true, false, "ar-glass-light", glass = true)
    @Test fun glassDarkArabic() = capture(true, true, "ar-glass-dark", glass = true)
    @Test fun glassLightEnglish() = capture(false, false, "en-glass-light", glass = true)
    @Test fun glassDarkEnglish() = capture(false, true, "en-glass-dark", glass = true)
}
