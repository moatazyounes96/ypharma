package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Frames for the three states he reported, after the fix. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseFlowFramesShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    private fun augmentinRow() = SearchIdxRow(
        category = "drugs",
        rowNo = 13L,
        productId = "p-augmentin",
        tradeNameEn = "Augmentin 457",
        tradeNameAr = "أوجمنتين 457 شراب",
        shortFormEn = "Oral suspension",
        shortFormAr = "شراب فموي",
        companyEn = "GSK",
        companyAr = "جلاكسو",
        ingredientEn = "Amoxicillin + Clavulanic acid",
        ingredientAr = "أموكسيسيلين + كلافولانيك",
    )

    private fun screen() {
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
    }

    @Test
    fun recentChipTappedShowsItsResults() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseFlowFixesTest().augmentin(),
            stage = 1,
            recent = listOf(13L to "أوجمنتين 457 شراب"),
            searchResults = listOf(augmentinRow()),
            methodKeys = mapOf(13L to listOf("weight", "age")),
        )
        screen()
        // The chip comes first in the tree; the results row below carries the same name.
        rule.onAllNodesWithText("أوجمنتين 457 شراب")[0].performClick()
        rule.mainClock.advanceTimeBy(800)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-fix-1-recent-results.png")
    }

    @Test
    fun fiftyKilosHeldOnAugmentin() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseFlowFixesTest().augmentin(),
            stage = 2,
            method = "weight",
            form = "Oral suspension",
        )
        screen()
        rule.onNodeWithTag("dose-field:weight").performTextInput("50")
        rule.mainClock.advanceTimeBy(500)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-fix-2-weight-held.png")
    }

    @Test
    fun theCalculationFinishesOnTheSameScreen() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseFlowFixesTest().augmentin(),
            stage = 4,
            method = "weight",
            weightText = "50",
            form = "Oral suspension",
        )
        screen()
        rule.mainClock.advanceTimeBy(800)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-fix-3-calculated.png")
    }
}
