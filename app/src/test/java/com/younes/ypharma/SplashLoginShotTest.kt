package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.*
import com.younes.ypharma.ui.theme.YpharmaTheme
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
        val mode = System.getProperty("rtlCaptureMode", "baseline")
        val frozen = mode == "frozen"
        fun trace(step: String) { if (mode != "baseline") println("CLOCK_PROBE $name $step") }
        try {
            if (frozen) rule.mainClock.autoAdvance = false
            trace("before setContent")
            rule.setContent { YpharmaTheme { c() } }
            trace("after setContent")
            if (frozen) {
                rule.mainClock.advanceTimeBy(800)
                rule.waitForIdle()
            } else {
                rule.settleForShot()
            }
            trace("before capture")
            rule.onRoot().captureRoboImage("sl-$name.png")
            trace("after capture")
        } finally {
            if (frozen) rule.mainClock.autoAdvance = true
        }
    }
    @Test fun splashChamomile() = shot("en-splash-chamomile", 0) { SplashScreen(arabic = false, plantIndex = 0, progressOverride = 0.72f) }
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
        val mode = System.getProperty("rtlCaptureMode", "baseline")
        val frozen = mode == "frozen"
        fun trace(step: String) { if (mode != "baseline") println("CLOCK_PROBE $name $step") }
        try {
            if (frozen) rule.mainClock.autoAdvance = false
            trace("before setContent")
            rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { c() } } }
            trace("after setContent")
            if (frozen) {
                rule.mainClock.advanceTimeBy(800)
                rule.waitForIdle()
            } else {
                rule.settleForShot()
            }
            trace("before capture")
            rule.onRoot().captureRoboImage("sl-$name.png")
            trace("after capture")
        } finally {
            if (frozen) rule.mainClock.autoAdvance = true
        }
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
