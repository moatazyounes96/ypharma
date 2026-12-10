package com.younes.ypharma

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.ProfileScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The settings page and the profile hub as they are today, signed in, in both languages.
 *
 * These are not a redesign and nothing here changes the UI: the point is a full-page still of each
 * screen, one per file, for Moa to look at. The window is deliberately tall so the whole scrollable
 * page lands in one image and nothing has to be scrolled to be seen.
 *
 * Signed-in is a fixture, not a network call: the token and the account row are written into the
 * app's own store before AuthStore is initialised, which is the same seam AuthFlowTest uses. The
 * screens' own reads then behave as they do for a signed-in account, and whatever they cannot reach
 * without a server renders as the empty state rather than failing the frame.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class SettingsProfileShotTest {

    @get:Rule val rule = createComposeRule()

    @Before
    fun signedIn() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("yp_auth", Context.MODE_PRIVATE).edit()
            .putString("access", "qa-fixture-token")
            .putString("refresh", "qa-fixture-refresh")
            .putString("email", "qa.tester@ypharma.test")
            .putString("role", "pharmacist")
            .putBoolean("verified", true)
            .commit()
        AuthStore.init(ctx)
        runCatching { com.younes.ypharma.data.UserTierManager.init(ctx) }
        // If the fixture did not take, say so instead of photographing a signed-out screen.
        check(AuthStore.signedInId == "qa.tester@ypharma.test") {
            "the signed-in fixture did not take: AuthStore.signedInId is ${AuthStore.signedInId}"
        }
    }

    private fun frame(name: String, arabic: Boolean, screen: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                if (arabic) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
                else screen()
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("vr-$name.png")
    }

    @Test fun settingsArabic() = frame("settings-ar", arabic = true) { SettingsScreen(arabic = true) }

    @Test fun settingsEnglish() = frame("settings-en", arabic = false) { SettingsScreen(arabic = false) }

    @Test fun profileArabic() = frame("profile-ar", arabic = true) { ProfileScreen(arabic = true) }

    @Test fun profileEnglish() = frame("profile-en", arabic = false) { ProfileScreen(arabic = false) }
}
