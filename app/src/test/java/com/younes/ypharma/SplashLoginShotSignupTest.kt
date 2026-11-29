package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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

// TEMP render test for the sign-up PR. Remove before merge.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1520dp-port-xxhdpi-keyshidden-nonav")
class SplashLoginShotSignupEnTest {
    @get:Rule val rule = createComposeRule()
    @Test fun pharmacist() {
        SplashPlants.current = 1
        rule.setContent { YpharmaTheme { LoginScreen(arabic = false, initialMode = 1) } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-en-pharmacist.png")
    }
    @Test fun doctor() {
        SplashPlants.current = 1
        rule.setContent { YpharmaTheme { LoginScreen(arabic = false, initialMode = 1) } }
        rule.onNodeWithText("Doctor").performClick()
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-en-doctor.png")
    }
    @Test fun otp() {
        SplashPlants.current = 1
        rule.setContent { YpharmaTheme { OtpCodeScreen(arabic = false, email = "name@example.com", onVerified = {}, onBack = {}) } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-en-otp.png")
    }
    @Test fun reset() {
        SplashPlants.current = 1
        rule.setContent { YpharmaTheme { ResetPasswordScreen(arabic = false) } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-en-reset.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h1520dp-port-xxhdpi-keyshidden-nonav")
class SplashLoginShotSignupArTest {
    @get:Rule val rule = createComposeRule()
    @Test fun pharmacist() {
        SplashPlants.current = 4
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { LoginScreen(arabic = true, initialMode = 1) } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-ar-pharmacist.png")
    }
    @Test fun doctor() {
        SplashPlants.current = 4
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { LoginScreen(arabic = true, initialMode = 1) } } }
        rule.onNodeWithText("طبيب").performClick()
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-ar-doctor.png")
    }
    @Test fun otp() {
        SplashPlants.current = 4
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { OtpCodeScreen(arabic = true, email = "name@example.com", onVerified = {}, onBack = {}) } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-ar-otp.png")
    }
    @Test fun reset() {
        SplashPlants.current = 4
        rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { ResetPasswordScreen(arabic = true) } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-su-ar-reset.png")
    }
}
