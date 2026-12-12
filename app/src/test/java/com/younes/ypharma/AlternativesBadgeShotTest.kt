package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
 * The price badge on a Similar row, which main settled on 2026-12-11: show it only when the peer
 * matches the reference on strength, form and route as well as ingredient, and only when the
 * manufacturer differs. A cheaper product at a different strength is not a discount on this one.
 *
 * Two frames from the same list, so the rule is visible in one picture:
 *   1. an exact match, different maker, cheaper - the badge is drawn;
 *   2. a different strength, cheaper still - no badge.
 * The badge itself is decided in CloudCatalogRepository.fetchSameIngredient, where the peer's
 * strength, form, route and manufacturer are compared with the picked product's own; these frames
 * prove the rendering obeys that flag, and the real-data check is a separate query.
 */
private val etoricoxib = SearchIdxRow(
    category = "drugs", rowNo = 56752, tradeNameEn = "Anselacox", tradeNameAr = "أنسيلاكوكس",
    price = "315.00", shortFormEn = "Film-coated tablet", ingredientEn = "Etoricoxib",
)

private fun alt(rowNo: Long, en: String, ar: String, strengthEn: String, strengthAr: String,
                formEn: String, formAr: String, price: Double, badge: Boolean) =
    CloudCatalogRepository.AltRow(
        rowNo = rowNo, nameEn = en, nameAr = ar, formEn = formEn, formAr = formAr,
        price = price, availability = null, sameForm = badge,
        strengthEn = strengthEn, strengthAr = strengthAr, badge = badge,
    )

/** Same strength, same form, different maker, 90% cheaper: the badge belongs here. */
private val exactMatch = alt(87363, "Winzoxib", "وينزوكسيب", "30 mg", "٣٠ مجم",
    "Film-coated tablets (oral)", "أقراص مغلفة، فموي", 32.50, badge = true)

/** Cheaper again, but 90 mg against the reference's 30 mg: no badge, whatever the price. */
private val otherStrength = alt(87385, "Lexidolor", "ليكسيدولور", "90 mg", "٩٠ مجم",
    "Film-coated tablets (oral)", "أقراص مغلقة، فموي", 12.00, badge = false)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class AlternativesBadgeShotTest {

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

    private fun render(peers: List<CloudCatalogRepository.AltRow>) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        AlternativesHitsOverride = listOf(etoricoxib)
        AlternativesPickedOverride = etoricoxib
        AlternativesPeersOverride = peers
        AlternativesAtcOverride = CloudCatalogRepository.AtcAlternatives(null, null, emptyList())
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
    fun exactMatchDrawsTheBadge() {
        render(listOf(exactMatch))
        rule.onAllNodesWithTag("alt-badge").assertCountEquals(1)
        rule.captureShotFrame("alternatives-badge-match-ar-light.png")
    }

    @Test
    fun differentStrengthDrawsNoBadge() {
        render(listOf(otherStrength))
        rule.onAllNodesWithTag("alt-badge").assertCountEquals(0)
        rule.captureShotFrame("alternatives-badge-diffstrength-ar-light.png")
    }

    /** Both in one list: the rule is per row, not per screen. */
    @Test
    fun oneBadgeInAListOfTwo() {
        render(listOf(exactMatch, otherStrength))
        rule.onAllNodesWithTag("alt-badge").assertCountEquals(1)
        rule.captureShotFrame("alternatives-badge-mixed-ar-light.png")
    }
}
