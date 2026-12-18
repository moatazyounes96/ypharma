package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.DbRun
import com.younes.pharmadex.ui.screens2.DbStage
import com.younes.pharmadex.ui.screens2.FirstRunSetupScreen
import com.younes.pharmadex.ui.screens2.ddTokens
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
 * A first-run download that fails before a single byte is written must not redraw as the untouched
 * start screen. It used to: the state fell through to Before, the person tapped Start, nothing
 * changed, and nothing said why - the sweep caught it as two byte-identical screenshots (main,
 * 18 Dec 2026). These two frames are the before-and-after of that fix.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class FirstRunNotStartedShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DbRun.stage = DbStage.Idle
        DbRun.done = 0L
        DbRun.total = 0L
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    private fun frame(stage: DbStage, name: String) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        DbRun.stage = stage
        DbRun.done = 0L
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FirstRunSetupScreen(
                        arabic = true,
                        tokens = ddTokens(),
                        onLater = {},
                        onReady = {},
                    )
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage(name)
    }

    @Test fun beforeTheFirstAttempt() = frame(DbStage.Idle, "firstrun-before.png")

    @Test fun failedWithNoBytesWritten() = frame(DbStage.Failed, "firstrun-not-started.png")
}
