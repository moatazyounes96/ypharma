package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.EditAccountActions
import com.younes.pharmadex.ui.screens2.EditAccountContent
import com.younes.pharmadex.ui.screens2.EditAccountUi
import com.younes.pharmadex.ui.screens2.LoginScreen
import com.younes.pharmadex.ui.screens2.SplashPlants
import com.younes.pharmadex.ui.theme.BgStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.AppThemeState
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The sign-in and sign-up screen after Moa's review (20 Dec 2026): one password per tab, the account
 * type defaulting to a plain user, the form keeping a readable width, and the professional details
 * no longer asked for before the app opens.
 */
private fun authShot(
    rule: ComposeContentTestRule,
    name: String,
    ar: Boolean,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    AppSettings.language = if (ar) AppLanguage.ARABIC else AppLanguage.ENGLISH
    AppThemeState.style = ThemeStyle.STANDARD
    rule.setContent {
        PharmadexTheme {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) { content() }
        }
    }
    rule.waitForIdle()
    rule.settleForShot()
    rule.onRoot().captureRoboImage("$name.png")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class AuthFixesPortraitShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
    }

    @Test fun signIn() = authShot(rule, "auth-signin-ar", true) {
        SplashPlants.current = 1
        LoginScreen(arabic = true, initialMode = 0)
    }

    // The sign-up form, top of it: the account type starts on User, and the professional details
    // (license ID, practice status) are gone from here.
    @Config(qualifiers = "ar-rEG-w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    @Test fun signUp() = authShot(rule, "auth-signup-ar", true) {
        SplashPlants.current = 1
        LoginScreen(arabic = true, initialMode = 1)
    }

    // Where the license ID and practice status went: the account screen, after signing in.
    @Config(qualifiers = "ar-rEG-w390dp-h1500dp-port-mdpi-keyshidden-nonav")
    @Test fun roleAndSyndicate() = authShot(rule, "auth-role-ar", true) {
        EditAccountContent(
            ui = EditAccountUi(
                arabic = true,
                nameAr = "معتز يونس",
                nameEn = "Moataz Younes",
                phone = "+201557160073",
                displayName = "Moataz Younes",
                handle = "moataz.younes",
                roleKey = "pharmacist",
                roleLabel = "صيدلي",
                syndicate = "",
                practice = "practicing",
                email = "moataz@pharmadex.app",
            ),
            actions = EditAccountActions(),
        )
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w844dp-h390dp-land-mdpi-keyshidden-nonav")
class AuthFixesLandscapeShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
    }

    // A wide, short screen: the form keeps a readable width instead of stretching edge to edge.
    @Test fun signIn() = authShot(rule, "auth-signin-land-ar", true) {
        SplashPlants.current = 1
        LoginScreen(arabic = true, initialMode = 0)
    }

    @Test fun signUp() = authShot(rule, "auth-signup-land-ar", true) {
        SplashPlants.current = 1
        LoginScreen(arabic = true, initialMode = 1)
    }
}
