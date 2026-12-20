package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.*
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-xxhdpi-keyshidden-nonav")
class SplashLoginShotEnTest {
    @get:Rule val rule = createComposeRule()
    private fun shot(name: String, plant: Int, c: @androidx.compose.runtime.Composable () -> Unit) {
        SplashPlants.current = plant
        rule.setContent { PharmadexTheme { c() } }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("sl-$name.png")
    }
    @Test fun splashChamomile() = shot("en-splash-chamomile", 0) { SplashScreen(arabic = false, plantIndex = 0, progressOverride = 0.72f) }
    // The brand morph from the higher-quality clip: the opening `pd` mark, the middle of the
    // change and the finished wordmark it holds on (Moa, 20 Dec 2026). The animation itself
    // cannot run in a still, so the three moments are pinned.
    @Test fun splashMorphFirst() = shot("en-splash-morph-first", 0) { SplashScreen(arabic = false, plantIndex = 0, progressOverride = 0.72f, morphFrameOverride = 0) }
    @Test fun splashMorphMid() = shot("en-splash-morph-mid", 0) { SplashScreen(arabic = false, plantIndex = 0, progressOverride = 0.72f, morphFrameOverride = 53) }
    @Test fun splashMorphLast() = shot("en-splash-morph-last", 0) { SplashScreen(arabic = false, plantIndex = 0, progressOverride = 0.72f, morphFrameOverride = 106) }
    @Test fun splashLavender() = shot("en-splash-lavender", 2) { SplashScreen(arabic = false, plantIndex = 2, progressOverride = 0.72f) }
    // The two-line plant sentence, which used to be cut after the first break.
    @Test fun splashCumin() = shot("en-splash-cumin", 22) { SplashScreen(arabic = false, plantIndex = 22, progressOverride = 0.72f) }
    @Test fun splashNettle() = shot("en-splash-nettle", 39) { SplashScreen(arabic = false, plantIndex = 39, progressOverride = 0.72f) }
    // The shortest and the longest plant name in the list, at the larger name size (Moa, 10 Dec 2026).
    @Test fun splashMintShortest() = shot("en-splash-mint", 1) { SplashScreen(arabic = false, plantIndex = 1, progressOverride = 0.72f) }
    @Test fun splashOrangeLongest() = shot("en-splash-orange", 41) { SplashScreen(arabic = false, plantIndex = 41, progressOverride = 0.72f) }
    @Test fun loginMint() = shot("en-login-mint", 1) { LoginScreen(arabic = false) }
    @Test fun registerMint() = shot("en-register-mint", 1) { LoginScreen(arabic = false, initialMode = 1) }
    @Test fun loginChamomile() = shot("en-login-chamomile", 0) { LoginScreen(arabic = false) }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-xxhdpi-keyshidden-nonav")
class SplashLoginShotArTest {
    @get:Rule val rule = createComposeRule()
    private fun shot(name: String, plant: Int, c: @androidx.compose.runtime.Composable () -> Unit) {
        SplashPlants.current = plant
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { PharmadexTheme { c() } } }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("sl-$name.png")
    }
    @Test fun splashChamomile() = shot("ar-splash-chamomile", 0) { SplashScreen(arabic = true, plantIndex = 0, progressOverride = 0.72f) }
    @Test fun splashCalendula() = shot("ar-splash-calendula", 9) { SplashScreen(arabic = true, plantIndex = 9, progressOverride = 0.72f) }
    // The shortest and the longest plant name in the list, at the larger name size (Moa, 10 Dec 2026).
    @Test fun splashMintShortest() = shot("ar-splash-mint", 1) { SplashScreen(arabic = true, plantIndex = 1, progressOverride = 0.72f) }
    @Test fun splashOrangeLongest() = shot("ar-splash-orange", 41) { SplashScreen(arabic = true, plantIndex = 41, progressOverride = 0.72f) }
    @Test fun splashCumin() = shot("ar-splash-cumin", 22) { SplashScreen(arabic = true, plantIndex = 22, progressOverride = 0.72f) }
    @Test fun splashNettle() = shot("ar-splash-nettle", 39) { SplashScreen(arabic = true, plantIndex = 39, progressOverride = 0.72f) }
    @Test fun loginRosemary() = shot("ar-login-rosemary", 4) { LoginScreen(arabic = true) }
    @Test fun registerRosemary() = shot("ar-register-rosemary", 4) { LoginScreen(arabic = true, initialMode = 1) }
}
