package com.younes.pharmadex

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.PdDepartmentRail
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The department chip row in Arabic light, with the seven labels he approved on 9 Dec, drawn from
 * the real rail the home screen uses (HomeRedesign.kt PdDepartmentRail), not a copy of it. This is
 * the frame that closes the seven-department acceptance standard, beside the per-code counts the
 * device proof printed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Wide on purpose: the rail is a LazyRow, so a phone-width frame composes only the chips that fit
// and cannot show the seven labels the acceptance standard asks for. The window itself has to be
// wide (w1200dp): the capture is of onRoot(), which is clipped to the window, so widening only the
// content left a 300px-wide frame with three chips in it.
@Config(qualifiers = "ar-ldrtl-w1200dp-h400dp-port-mdpi-keyshidden-nonav")
class DeptRailShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun frame(name: String, ar: Boolean, dark: Boolean) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    val tokens = ddTokens()
                    // requiredSize, not width: the rail measures its own viewport (BoxWithConstraints)
                    // and a LazyRow composes only what fits, so the frame has to be wide enough to fit
                    // all seven labels or it will silently show three.
                    Box(Modifier.requiredSize(1200.dp, 80.dp)) {
                        PdDepartmentRail(tokens = tokens, ar = ar, selected = null, onSelect = {})
                    }
                }
            }
        }
        rule.settleForShot()
        // The filename carries the limit, because the picture cannot: this capture path tops out at
        // 400px wide, so a LazyRow that measures its own viewport composes four chips with one clipped
        // and never all seven. Whoever opens this PNG should know that before reading it as the
        // acceptance frame (main, 2026-12-13). The seven departments are proven by the device
        // DEPTPROOF counts, not by this image.
        rule.onRoot().captureRoboImage("dept-rail-400px-partial-$name.png")
    }

    @Test fun rail_ar_light() = frame("ar-light", true, false)

    @Test fun rail_ar_dark() = frame("ar-dark", true, true)
}
