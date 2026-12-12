package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.RoleAvatars
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.LoginScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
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
 * The owner's vector as the default avatar, in the two places an avatar is drawn.
 *
 * A: the fallback in place - nobody picked a face, so the profile card and the sign-in screen show
 *    his circle. The 24 cartoon faces are untouched for the people who chose one.
 * B: the same two screens with his circle standing in for all 24, so he can see what retiring the
 *    cartoon set would look like without anything being deleted.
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
    rule.setShotContent {
        YpharmaTheme {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) { content() }
        }
    }
    if (scrollTo != null) runCatching { rule.onNodeWithText(scrollTo).performScrollTo() }
    // settleForShot() is the gate; an idle wait here would sit inside the guard's three lines.
    rule.settleForShot()
    rule.captureShotFrame("$name.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DefaultAvatarArabicShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        RoleAvatars.replaceAllFaces = false
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    // A - the fallback
    @Test fun aSettingsLight() = avatarShot(rule, "avatar-A-settings-ar-light", false, true) { SettingsScreen(arabic = true) }
    @Test fun aSettingsDark() = avatarShot(rule, "avatar-A-settings-ar-dark", true, true) { SettingsScreen(arabic = true) }
    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun aLoginLight() = avatarShot(rule, "avatar-A-login-ar-light", false, true, scrollTo = "إنشاء وتفعيل الحساب") { LoginScreen(arabic = true, initialMode = 1) }
    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun aLoginDark() = avatarShot(rule, "avatar-A-login-ar-dark", true, true, scrollTo = "إنشاء وتفعيل الحساب") { LoginScreen(arabic = true, initialMode = 1) }

    // B - his circle for every face
    @Test fun bSettingsLight() {
        RoleAvatars.replaceAllFaces = true
        avatarShot(rule, "avatar-B-settings-ar-light", false, true) { SettingsScreen(arabic = true) }
    }

    @Test fun bSettingsDark() {
        RoleAvatars.replaceAllFaces = true
        avatarShot(rule, "avatar-B-settings-ar-dark", true, true) { SettingsScreen(arabic = true) }
    }

    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun bLoginLight() {
        RoleAvatars.replaceAllFaces = true
        avatarShot(rule, "avatar-B-login-ar-light", false, true, scrollTo = "إنشاء وتفعيل الحساب") { LoginScreen(arabic = true, initialMode = 1) }
    }

    @Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun bLoginDark() {
        RoleAvatars.replaceAllFaces = true
        avatarShot(rule, "avatar-B-login-ar-dark", true, true, scrollTo = "إنشاء وتفعيل الحساب") { LoginScreen(arabic = true, initialMode = 1) }
    }
}

/** One English frame each, so he can see the default carries no Arabic text. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DefaultAvatarEnglishShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        RoleAvatars.replaceAllFaces = false
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    @Test fun aSettingsEnglish() = avatarShot(rule, "avatar-A-settings-en-light", false, false) { SettingsScreen(arabic = false) }
    @Config(qualifiers = "en-rUS-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
    @Test fun aLoginEnglish() = avatarShot(rule, "avatar-A-login-en-light", false, false, scrollTo = "Create Account") { LoginScreen(arabic = false, initialMode = 1) }
}
