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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

// TEMP: price font render (real YpType.Price / YpFont.Tajawal in the two price layouts)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w420dp-h330dp-port-xxhdpi-keyshidden-nonav")
class PriceFontShotTest {
    @get:Rule val rule = createComposeRule()
    private fun content(ar: Boolean) = @androidx.compose.runtime.Composable {
        val num = if (ar) "١٬٢٤٥٫٥٠" else "1,245.50"
        val small = if (ar) "١٩٫٤" else "19.4"
        val cur = if (ar) "جنيه" else "EGP"
        androidx.compose.foundation.layout.Column(
            androidx.compose.ui.Modifier.androidx_bg().padding(20.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
        ) {
            androidx.compose.foundation.layout.Row(
                androidx.compose.ui.Modifier.background(androidx.compose.ui.graphics.Color(0xFFE3F4EB), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                androidx.compose.material3.Text(small, style = com.younes.ypharma.ui.theme.YpType.Price.copy(color = androidx.compose.ui.graphics.Color(0xFF0B6F4C), fontSize = 19.sp))
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(6.dp))
                androidx.compose.material3.Text(cur, style = com.younes.ypharma.ui.theme.YpType.Caption.copy(fontFamily = com.younes.ypharma.ui.theme.YpFont.Tajawal, color = androidx.compose.ui.graphics.Color(0xFF0B6F4C), fontSize = 12.sp))
            }
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.White, androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).padding(20.dp)
            ) {
                androidx.compose.material3.Text(if (ar) "السعر الرسمي" else "OFFICIAL PRICE", style = androidx.compose.ui.text.TextStyle(fontFamily = if (ar) com.younes.ypharma.ui.theme.YpFont.Cairo else com.younes.ypharma.ui.theme.YpFont.Quicksand, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFF6B7A99)))
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                    androidx.compose.material3.Text(num, style = androidx.compose.ui.text.TextStyle(fontFamily = com.younes.ypharma.ui.theme.YpFont.Tajawal, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 44.sp, color = androidx.compose.ui.graphics.Color(0xFF071332), textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(8.dp))
                    androidx.compose.material3.Text(cur, style = androidx.compose.ui.text.TextStyle(fontFamily = com.younes.ypharma.ui.theme.YpFont.Tajawal, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 13.sp, color = androidx.compose.ui.graphics.Color(0xFF8F5B00)))
                }
            }
        }
    }
    @Test fun en() { rule.setContent { YpharmaTheme { content(false)() } }; rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-price-en.png") }
    @Test fun ar() { rule.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { YpharmaTheme { content(true)() } } }; rule.waitForIdle(); rule.onRoot().captureRoboImage("sl-price-ar.png") }
}
private fun androidx.compose.ui.Modifier.androidx_bg() = this.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFEEF2F7))
