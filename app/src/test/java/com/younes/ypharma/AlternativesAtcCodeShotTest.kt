package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.AlternativesAtcOverride
import com.younes.ypharma.ui.screens2.AlternativesHitsOverride
import com.younes.ypharma.ui.screens2.AlternativesPeersOverride
import com.younes.ypharma.ui.screens2.AlternativesPickedOverride
import com.younes.ypharma.ui.screens2.AlternativesScreen
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The no-ATC line, from the other side: the screen must draw the code when the lookup returns one,
 * and the no-code card only when it returns none. Moa found the screen saying a substance has no ATC
 * while the catalogue held one (2026-12-12); the cause was 299 rows in the serving copy with an empty
 * atc_code, backfilled from the catalogue, and this is the rendering half of the proof.
 *
 * Golinosab G02CB03 is one of the rows that was saying no-ATC while holding a code. Its active
 * ingredient in the catalogue is cabergoline, which is what G02CB03 is; the first version of this
 * fixture said "Somatostatin", which was an invented ingredient and not the row's own, and main
 * caught it from the frame before it could be read as a data error.
 */
private fun picked(name: String, ingredient: String) = SearchIdxRow(
    category = "drugs", rowNo = 1, tradeNameEn = name, tradeNameAr = null,
    price = "120.00", shortFormEn = "Tablet", ingredientEn = ingredient,
)

private fun onePeer() = CloudCatalogRepository.AltRow(
    rowNo = 2, nameEn = "Peer", nameAr = null, formEn = "Tablet", formAr = null,
    price = 100.0, availability = null, sameForm = true,
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class AlternativesAtcCodeShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AlternativesHitsOverride = null
        AlternativesPickedOverride = null
        AlternativesPeersOverride = null
        AlternativesAtcOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun render(item: SearchIdxRow, atc: CloudCatalogRepository.AtcAlternatives?) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        AlternativesHitsOverride = listOf(item)
        AlternativesPickedOverride = item
        AlternativesPeersOverride = listOf(onePeer())
        AlternativesAtcOverride = atc
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AlternativesScreen(arabic = true)
                }
            }
        }
        rule.settleForShot()
    }

    @Test
    fun theCodeIsDrawnWhenTheLookupHasOne() {
        render(picked("Golinosab", "Cabergoline"), CloudCatalogRepository.AtcAlternatives("G02CB03", "G02C", listOf(onePeer())))
        rule.onAllNodesWithTag("alt-atc-code").assertCountEquals(1)
        rule.onAllNodesWithText("المنتج ده مالوش كود تصنيف علاجي لسه، فمفيش بدائل علاجية نقدر نعرضها.").assertCountEquals(0)
        rule.captureShotFrame("alternatives-atc-code-ar-light.png")
    }

    @Test
    fun theNoCodeCardIsDrawnOnlyWhenTheLookupHasNone() {
        render(picked("Golinosab", "Cabergoline"), CloudCatalogRepository.AtcAlternatives(null, null, emptyList()))
        rule.onAllNodesWithTag("alt-atc-code").assertCountEquals(0)
        rule.onAllNodesWithText("المنتج ده مالوش كود تصنيف علاجي لسه، فمفيش بدائل علاجية نقدر نعرضها.").assertCountEquals(1)
        rule.captureShotFrame("alternatives-atc-none-ar-light.png")
    }
}
