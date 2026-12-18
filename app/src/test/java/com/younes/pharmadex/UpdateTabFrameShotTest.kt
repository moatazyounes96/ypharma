package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.LocalPushInbox
import com.younes.pharmadex.ui.screens2.NotificationsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * His IMG_2656: the Updates tab read 0 because nothing wrote a row into it. This is the same screen
 * after the pack offer records one - the tab's count and the row under it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class UpdateTabFrameShotTest {

    @get:Rule val rule = createComposeRule()

    @Before
    fun seed() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        LocalPushInbox.deleteAll(ctx)
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.2 ميجابايت", arabic = true)
    }

    @After
    fun clear() {
        LocalPushInbox.deleteAll(ApplicationProvider.getApplicationContext())
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    @Test
    fun theUpdatesTabWithARealRow() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NotificationsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("التحديثات").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("notifications-updates-tab.png")
    }
}
