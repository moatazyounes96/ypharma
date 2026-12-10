package com.younes.ypharma

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.kit.KitSheet
import com.younes.ypharma.ui.kit.YpKitCell
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The design sheet: every component in the kit, in every state it can be in, in Arabic and English,
 * in each of the four appearance combinations (standard light, standard dark, glass light, glass
 * dark).
 *
 * This is the artefact a design change is reviewed on, so it is permanent and it renders the real
 * kit rather than a drawing of it. One image per component and state, named
 * `<component>_<state>_<lang>_<appearance>.png`, written under `app/build/design-sheet/`.
 *
 * Run with:
 *   ./gradlew :app:testDebugUnitTest --tests '*DesignSheetShotTest*' -Proborazzi.test.record=true
 * Output:
 *   one PNG per cell under app/build/design-sheet/
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-port-mdpi-keyshidden-nonav")
class DesignSheetShotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val outDir = "build/design-sheet"

    @Test fun sheet_standard_light() = sheet(ThemeStyle.STANDARD, ThemeMode.LIGHT, "light")

    @Test fun sheet_standard_dark() = sheet(ThemeStyle.STANDARD, ThemeMode.DARK, "dark")

    @Test fun sheet_glass_light() = sheet(ThemeStyle.GLASS, ThemeMode.LIGHT, "light")

    @Test fun sheet_glass_dark() = sheet(ThemeStyle.GLASS, ThemeMode.DARK, "dark")

    private fun sheet(style: ThemeStyle, mode: ThemeMode, appearance: String) {
        java.io.File(outDir).mkdirs()
        AppThemeState.style = style
        AppThemeState.mode = mode

        val cellIndex = mutableStateOf(0)
        val rtl = mutableStateOf(false)

        composeRule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Surface(color = YpColor.Bg, modifier = Modifier.fillMaxSize()) {
                        // The cell is captured through this tag, not through the root: a root capture is
                        // a whole device screen with the component somewhere in it, which made every
                        // image read as "the control fills the screen". Each PNG is now the component's
                        // own pixels, with the screen's own background behind it.
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .fillMaxWidth()
                                .testTag("cell")
                        ) {
                            YpKitCell(KitSheet.all[cellIndex.value], arabic = rtl.value)
                        }
                    }
                }
            }
        }

        val styleName = if (style == ThemeStyle.GLASS) "glass" else "standard"
        for (arabic in listOf(false, true)) {
            rtl.value = arabic
            for ((i, cell) in KitSheet.all.withIndex()) {
                cellIndex.value = i
                composeRule.waitForIdle()
                val lang = if (arabic) "ar" else "en"
                composeRule.onNodeWithTag("cell").captureRoboImage("$outDir/${cell.id}_${lang}_${styleName}_$appearance.png")
            }
        }
    }
}
