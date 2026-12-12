package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
 * The two lists on one real product, and the no-code case.
 *
 * Rows are the catalogue's own, read from the database when these frames were written:
 *   Anselacox 90 mg, drugs row 56752, atc M01AH05, price 315.00, manufacturer Eva.
 *   Its same-ingredient peers from other companies: Winzoxib 30 mg (Al Esraa, 32.50),
 *   Etoricox-Hexal 30 mg (Sandoz, 32.50), Lexidolor 90 mg (Epsilon, 52.00).
 *   Its M01A peers (level 3, the same therapeutic group): Ibuprofen oral suspension (M01AE01),
 *   Potaflam injection (M01AB05), Acetaprofen N (M01AE01), Mobitil injection (M01AC06).
 *   Well Femme cosmetics row 69368 has no atc_code, and its same-ingredient peers are 69364,
 *   69366 and 69367.
 * The overrides keep the frames offline and repeatable; the live path is exercised by the app.
 */
private fun pickedRow(
    category: String, rowNo: Long, en: String, ar: String?,
    ingredientEn: String?, price: String?, formEn: String? = null,
) = SearchIdxRow(
    category = category, rowNo = rowNo, tradeNameEn = en, tradeNameAr = ar,
    price = price, shortFormEn = formEn, ingredientEn = ingredientEn,
)

private fun peer(rowNo: Long, en: String?, ar: String?, strengthEn: String?, strengthAr: String?,
                 formEn: String?, formAr: String?, price: Double?) = CloudCatalogRepository.AltRow(
    rowNo = rowNo, nameEn = en, nameAr = ar, formEn = formEn, formAr = formAr,
    price = price, availability = null, sameForm = false, strengthEn = strengthEn, strengthAr = strengthAr,
)

private val anselacox = pickedRow("drugs", 56752, "Anselacox", "أنسيلاكوكس", "Etoricoxib", "315.00", "Film-coated tablet")

private val similarPeers = listOf(
    peer(87363, "Winzoxib", "وينزوكسيب", "30 mg", "30 مجم", "Film-coated tablets (oral)", "أقراص مغلفة", 32.50),
    peer(58413, "Etoricox - Hexal", "إتوريكوكس - هيكسال", "30 mg", "30 مجم", "Film-coated tablets (oral)", "أقراص مغلفة", 32.50),
    peer(87385, "Lexidolor", "ليكسيدولور", "90 mg", "90 مجم", "Film-coated tablets (oral)", "أقراص مغلفة، فموي", 52.00),
)

private val atcPeers = listOf(
    peer(12, "Ibuprofen oral suspension B.P 2013", "إبوبروفين معلق الفم بي. بي 2013.", "100 mg", "100 مجم", "Oral Suspension, oral", "معلق", 16.50),
    peer(19, "Potaflam", "بوتافلام", "75 mg", "75 مجم", "Solution for IM injection (ampoules)", "محلول للحقن العضلي", 18.00),
    peer(48, "Acetaprofen N", "أسيتابروفين إن", "100 mg", "100 مجم", "Oral Suspension", "معلق", 5.00),
)

private val wellFemme = pickedRow("cosmetics", 69368, "Well Femme", "ويل فيم", "Allantoin + Aloe Vera Extract", "40.00", "Liquid")

private val cosmeticPeers = listOf(
    peer(69364, "Well Femme", "ويل فيم", null, null, "Liquid", null, 40.00),
    peer(69367, "Well Femme Care", "ويل فيم العناية", null, null, "Cream", "كريم", 120.00),
)

private fun shoot(
    rule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
    name: String, dark: Boolean, picked: SearchIdxRow, peers: List<CloudCatalogRepository.AltRow>,
                  atc: CloudCatalogRepository.AtcAlternatives?,
) {
    AppSettings.language = AppLanguage.ARABIC
    AppThemeState.style = ThemeStyle.STANDARD
    AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
    AppThemeState.setBg(BgStyle.MESH.ordinal)
    AlternativesHitsOverride = listOf(picked)
    AlternativesPickedOverride = picked
    AlternativesPeersOverride = peers
    AlternativesAtcOverride = atc
    try {
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AlternativesScreen(arabic = true)
                }
            }
        }
        // settleForShot() is the gate. A waitForIdle within three lines of the capture fails
        // ShotSettleGuardTest, and the frame is what matters, not an idle looper.
        rule.settleForShot()
        rule.captureShotFrame("$name.png")
    } finally {
        AlternativesHitsOverride = null
        AlternativesPickedOverride = null
        AlternativesPeersOverride = null
        AlternativesAtcOverride = null
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class AlternativesShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    @Test fun bothListsLight() = shoot(
        rule, "alternatives-both-lists-ar-light", false, anselacox, similarPeers,
        CloudCatalogRepository.AtcAlternatives("M01AH05", "M01A", atcPeers),
    )

    @Test fun bothListsDark() = shoot(
        rule, "alternatives-both-lists-ar-dark", true, anselacox, similarPeers,
        CloudCatalogRepository.AtcAlternatives("M01AH05", "M01A", atcPeers),
    )

    @Test fun noCodeLight() = shoot(
        rule, "alternatives-no-code-ar-light", false, wellFemme, cosmeticPeers,
        CloudCatalogRepository.AtcAlternatives(null, null, emptyList()),
    )

    @Test fun noCodeDark() = shoot(
        rule, "alternatives-no-code-ar-dark", true, wellFemme, cosmeticPeers,
        CloudCatalogRepository.AtcAlternatives(null, null, emptyList()),
    )
}
