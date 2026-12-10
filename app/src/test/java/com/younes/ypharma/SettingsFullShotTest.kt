package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.AuthStore
import com.younes.ypharma.data.SecureStore
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/**
 * The whole Appearance screen in the glass style, with the top bar and the navigation bar in frame,
 * because the panel alone does not show how the material sits next to the rest of the screen.
 *
 * What to look for: the cards on this screen that are not the panel are still stock Material cards at
 * 2dp, so they stay flat while the panel is a sheet. That is the migration the review's item 2 is
 * about, and this image is what it looks like today.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class SettingsFullShotTest {
    @get:Rule val rule = createComposeRule()

    /**
     * Signs the harness in as a verified pharmacist. AuthStore reads a session from the same
     * preferences the app writes, so seeding them here is what puts the screen in its signed-in
     * state; no network call is made.
     */
    private fun signIn() {
        val ctx = RuntimeEnvironment.getApplication()
        AuthStore.init(ctx)
        SecureStore(ctx, "yp_auth").putString("access", "qa-session")
        ctx.getSharedPreferences("yp_auth", android.content.Context.MODE_PRIVATE).edit()
            .putString("email", "qa.tester@ypharma.test")
            .putString("role", "pharmacist")
            .putString("name_ar", "د. qa.tester")
            .putString("name_en", "qa.tester")
            .putBoolean("verified", true)
            .apply()
    }

    private fun signOut() {
        val ctx = RuntimeEnvironment.getApplication()
        AuthStore.init(ctx)
        SecureStore(ctx, "yp_auth").clear()
        ctx.getSharedPreferences("yp_auth", android.content.Context.MODE_PRIVATE).edit().clear().apply()
    }

    @After fun reset() {
        signOut()
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
        AppThemeState.setAccent(0)
    }

    private fun full(name: String, dark: Boolean, style: ThemeStyle) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = style
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$name.png")
    }

    private fun signedIn(name: String, dark: Boolean) {
        signIn()
        full(name, dark, ThemeStyle.STANDARD)
    }

    @Test fun standardDark() = full("settingsfull-standard-dark", true, ThemeStyle.STANDARD)
    @Test fun glassDark() = full("settingsfull-glass-dark", true, ThemeStyle.GLASS)
    @Test fun standardLight() = full("settingsfull-standard-light", false, ThemeStyle.STANDARD)
    @Test fun signedInDark() = signedIn("settingsfull-signedin-dark", true)
    @Test fun signedInLight() = signedIn("settingsfull-signedin-light", false)
}
