package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.VerificationScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The verification screen as it stands today, for Moa to look at before deciding what to change.
 *
 * Nothing here is a redesign: it is the real screen, drawn with the state the server would answer
 * with (the screen takes that state from the API in the app; the test hands it in so a frame can
 * show each one without a backend).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h900dp-port-mdpi-keyshidden-nonav")
class VerificationScreenShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun shot(name: String, dark: Boolean, status: String, reason: String = "") {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    VerificationScreen(
                        arabic = true,
                        statusOverride = status,
                        reasonOverride = reason,
                    )
                }
            }
        }
        // The wait that gates the capture: settleForShot, not waitForIdle. This class came in with
        // the four-theme patch and was the only one still using the unbounded wait, which is the
        // 60-second AppNotIdleException family (11 Dec 2026).
        rule.settleForShot()
        rule.captureShotFrame("frames-verification-$name.png")
    }

    /** No request yet: the uploader is open and the button offers to send one. */
    @Test fun noneLight() = shot("none-light", dark = false, status = "none")
    @Test fun noneDark() = shot("none-dark", dark = true, status = "none")

    /** Sent and waiting: the uploader is gone, only the status is left. */
    @Test fun pendingLight() = shot("pending-light", dark = false, status = "pending")
    @Test fun pendingDark() = shot("pending-dark", dark = true, status = "pending")

    /** Turned down with a reason: the uploader is back and the button says send again. */
    @Test fun rejectedLight() = shot("rejected-light", dark = false, status = "rejected", reason = "الصورة غير واضحة")
    @Test fun rejectedDark() = shot("rejected-dark", dark = true, status = "rejected", reason = "الصورة غير واضحة")

    /** Approved: the status only. */
    @Test fun verifiedLight() = shot("verified-light", dark = false, status = "verified")
    @Test fun verifiedDark() = shot("verified-dark", dark = true, status = "verified")
}
