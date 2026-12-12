package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository.HomeSlide
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.HomeScreen
import com.younes.ypharma.ui.screens2.HomeSlideImageOverride
import com.younes.ypharma.ui.screens2.HomeSlidesOverride
import com.younes.ypharma.ui.screens2.HomeSuggestionOverride
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The home slider in the three states the platform can put it in, one PNG each, from the real screen:
 *
 * - seeded: the platform's own first-party rows (the four that live in home_slides today), which is
 *   also what a failed read draws once they are the last known good list
 * - all-hidden: the admin hid every slide, so the section is gone and the page closes the gap
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class HomeSlidesCasesShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun clear() {
        HomeSlideImageOverride = null
        HomeSlidesOverride = null
        HomeSuggestionOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun seededSlides() = listOf(
        HomeSlide("s1", 40, "Dose calculator", "حاسبة الجرعات", "Weight-based dosing in seconds", "حساب الجرعة حسب الوزن", null, "feature:dose_calculator"),
        HomeSlide("s2", 50, "Medication reminders", "تذكير الأدوية", "Never miss a dose again", "متنساش جرعتك تاني", null, "feature:reminders"),
        HomeSlide("s3", 60, "Drug search", "بحث عن دواء", "Search 13,000 products", "ابحث في ١٣ ألف منتج", null, "feature:drug_search"),
        HomeSlide("s4", 70, "Drug interactions", "التفاعلات الدوائية", "Check two drugs against each other", "اختبر تفاعل دوائين", null, "feature:interactions"),
    )

    /** The live artwork the platform serves for one of its own promos, 1536x1024. */
    private fun liveArtwork(): android.graphics.Bitmap =
        javaClass.classLoader!!.getResourceAsStream("slide-live-1.jpg").use {
            android.graphics.BitmapFactory.decodeStream(it)
        }

    private fun frame(name: String, slides: List<HomeSlide>, ar: Boolean, artwork: Boolean = false) {
        HomeSlideImageOverride = if (artwork) liveArtwork() else null
        HomeSlidesOverride = slides
        HomeSuggestionOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
        rule.setShotContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                val screen: @Composable () -> Unit = { HomeScreen(arabic = ar, initialQuery = "") }
                if (ar) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
                else screen()
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("slides-$name.png")
    }

    @Test fun seededAr() = frame("seeded-ar", seededSlides(), ar = true)
    @Test fun seededEn() = frame("seeded-en", seededSlides(), ar = false)
    // The same rows with the picture the platform actually serves, which is what the card looks like
    // on a phone: the photo fills the card and the copy sits on its scrim.
    @Test fun liveArtworkAr() = frame("live-ar", seededSlides(), ar = true, artwork = true)
    @Test fun liveArtworkEn() = frame("live-en", seededSlides(), ar = false, artwork = true)
    @Test fun allHiddenAr() = frame("all-hidden-ar", emptyList(), ar = true)
    @Test fun allHiddenEn() = frame("all-hidden-en", emptyList(), ar = false)
}
