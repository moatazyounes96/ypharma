package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.BgStyle
import com.younes.pharmadex.ui.screens2.LoginScreen
import com.younes.pharmadex.ui.screens2.SettingsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One avatar everywhere: the owner's own drawable, and no face picker at sign-up.
 *
 * The frames prove two things he asked for: the sign-up form no longer offers 24 faces (only the
 * upload-a-photo control is left), and the profile card shows his drawable as the avatar.
 */
private fun avatarShot(
    rule: androidx.compose.ui.test.junit4.ComposeContentTestRule,
    name: String,
    dark: Boolean,
    ar: Boolean,
    scrollTo: String? = null,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    AppSettings.language = if (ar) AppLanguage.ARABIC else AppLanguage.ENGLISH
    AppThemeState.style = ThemeStyle.STANDARD
    AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
    AppThemeState.setBg(BgStyle.MESH.ordinal)
    rule.setContent {
        PharmadexTheme {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) { content() }
        }
    }
    rule.waitForIdle()
    // The upload control sits at the bottom of the form, under the submit button.
    if (scrollTo != null) runCatching { rule.onNodeWithText(scrollTo).performScrollTo() }
    // settleForShot() is the gate; an idle wait here would sit inside the guard's three lines.
    rule.settleForShot()
    rule.onRoot().captureRoboImage("$name.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DefaultAvatarArabicShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    // Sign-up: the whole form at a tall viewport, because the avatar area is at the bottom.
    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun signupLight() = avatarShot(rule, "one-avatar-signup-ar-light", false, true, scrollTo = "إنشاء وتفعيل الحساب") {
        LoginScreen(arabic = true, initialMode = 1)
    }

    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun signupDark() = avatarShot(rule, "one-avatar-signup-ar-dark", true, true, scrollTo = "إنشاء وتفعيل الحساب") {
        LoginScreen(arabic = true, initialMode = 1)
    }

    @Test fun profileLight() = avatarShot(rule, "one-avatar-profile-ar-light", false, true) {
        SettingsScreen(arabic = true)
    }

    @Test fun profileDark() = avatarShot(rule, "one-avatar-profile-ar-dark", true, true) {
        SettingsScreen(arabic = true)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DefaultAvatarEnglishShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    @Test fun signupEnglish() = avatarShot(rule, "one-avatar-signup-en-light", false, false, scrollTo = "Create Account") {
        LoginScreen(arabic = false, initialMode = 1)
    }

    @Test fun profileEnglish() = avatarShot(rule, "one-avatar-profile-en-light", false, false) {
        SettingsScreen(arabic = false)
    }
}
