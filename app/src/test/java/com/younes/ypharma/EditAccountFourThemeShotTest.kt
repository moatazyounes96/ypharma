package com.younes.ypharma

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.EditAccountActions
import com.younes.ypharma.ui.screens2.EditAccountContent
import com.younes.ypharma.ui.screens2.EditAccountUi
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.FourTheme
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.fourThemeTokens
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Edit account in all four themes Moa specified on 11 Dec 2026, Arabic (RTL) and English (LTR).
 *
 * The account drawn here is the mockup's own state: a verified pharmacist, so the role grid, the
 * syndicate number and the practice row are in their locked form, with a handle that is available
 * and two specialties already added.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2120dp-port-mdpi-keyshidden-nonav")
class EditAccountFourThemeShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun state(
        arabic: Boolean,
        specialties: List<String> = listOf(
            if (arabic) "صيدلة إكلينيكية" else "Clinical Pharmacy",
            if (arabic) "صيدلة مجتمعية" else "Community Pharmacy",
        ),
    ) = EditAccountUi(
        arabic = arabic,
        nameAr = "معتز يونس",
        nameEn = "Moataz Younes",
        phone = "+201010012564",
        displayName = if (arabic) "معتز يونس" else "Moataz Younes",
        handle = "moataz",
        initial = "M",
        verified = true,
        roleKey = "pharmacist",
        roleLabel = if (arabic) "صيدلي" else "Pharmacist",
        locked = true,
        syndicate = "124",
        practice = "practicing",
        email = "moatazjon@gmail.com",
        handleOk = true,
        location = if (arabic) "البحيرة، مصر" else "Beheira, Egypt",
        bio = if (arabic) "صيدلي مهتم بالتداخلات الدوائية." else "Pharmacist, interested in drug interactions.",
        specialties = specialties,
        canSaveDetails = true,
    )

    private fun shot(name: String, theme: FourTheme, arabic: Boolean, ui: EditAccountUi? = null) {
        AppThemeState.style = if (theme == FourTheme.GLASS_DARK || theme == FourTheme.GLASS_LIGHT) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (theme == FourTheme.DARK || theme == FourTheme.GLASS_DARK) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                YpTestStatusBarInset provides 12.dp,
            ) {
                EditAccountContent(
                    ui = ui ?: state(arabic),
                    actions = EditAccountActions(),
                    tokens = fourThemeTokens(theme),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // The wait that gates the capture: settleForShot, not waitForIdle. This class came in with
        // the four-theme patch and was the only one still using the unbounded wait, which is the
        // 60-second AppNotIdleException family (11 Dec 2026).
        rule.settleForShot()
        rule.captureShotFrame("frames-account-$name.png")
    }

    @Test fun lightArabic() = shot("light-ar", FourTheme.LIGHT, arabic = true)
    @Test fun darkArabic() = shot("dark-ar", FourTheme.DARK, arabic = true)
    @Test fun glassDarkArabic() = shot("glass-dark-ar", FourTheme.GLASS_DARK, arabic = true)
    @Test fun glassLightArabic() = shot("glass-light-ar", FourTheme.GLASS_LIGHT, arabic = true)
    /**
     * The same card with four specialties, one of them long enough to need a second line: the chips
     * wrap inside the card and the Add button stays beside the field on the narrow width.
     */
    @Test fun chipsOverflowArabic() = shot(
        "light-ar-chips", FourTheme.LIGHT, arabic = true,
        ui = state(true).copy(
            specialties = listOf("صيدلة إكلينيكية", "صيدلة مجتمعية", "ضغط الدم", "أدوية القلب والأوعية الدموية"),
        ),
    )

    /**
     * The Add button in its live state: the field carries text, so Add is the mockup's navy rather
     * than the dimmed state it shows while the field is empty. Everything else is the same screen.
     */
    @Test fun specTypedArabic() = shot(
        "light-ar-typed", FourTheme.LIGHT, arabic = true,
        ui = state(true).copy(specInput = "صيدلة إكلينيكية"),
    )

    @Test fun lightEnglish() = shot("light-en", FourTheme.LIGHT, arabic = false)
    @Test fun darkEnglish() = shot("dark-en", FourTheme.DARK, arabic = false)
    @Test fun glassDarkEnglish() = shot("glass-dark-en", FourTheme.GLASS_DARK, arabic = false)
    @Test fun glassLightEnglish() = shot("glass-light-en", FourTheme.GLASS_LIGHT, arabic = false)
}
