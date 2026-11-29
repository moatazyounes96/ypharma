package com.younes.ypharma

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import com.younes.ypharma.ui.screens2.AlternativesScreen
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.screens2.LasaSheet
import com.younes.ypharma.ui.screens2.OffersScreen
import com.younes.ypharma.ui.screens2.SettingsScreen
import com.younes.ypharma.ui.screens2.SplashScreen
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.HomeScreen
import androidx.compose.ui.unit.dp
import com.younes.ypharma.ui.screens2.SafetyScreen
import com.younes.ypharma.ui.screens2.SearchScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class ScreenShotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test fun home_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { HomeScreen(arabic = false) } }
        composeRule.onRoot().captureRoboImage("home-390x844-ltr.png")
    }
    @Test fun search_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { SearchScreen() } }
        composeRule.onRoot().captureRoboImage("search-390x844-ltr.png")
    }
    @Test fun detail_390x844_rtl() {
        composeRule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { DetailScreen(category = "drugs", rowNo = 1L) }
            }
        }
        composeRule.onRoot().captureRoboImage("detail-390x844-rtl.png")
    }
    @Test fun safety_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { SafetyScreen() } }
        composeRule.onRoot().captureRoboImage("safety-390x844-ltr.png")
    }
    @Test fun alternatives_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { AlternativesScreen() } }
        composeRule.onRoot().captureRoboImage("alternatives-390x844-ltr.png")
    }
    @Test fun dose_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DoseScreen() } }
        composeRule.onRoot().captureRoboImage("dose-390x844-ltr.png")
    }
    @Test fun interactions_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { InteractionsScreen() } }
        composeRule.onRoot().captureRoboImage("interactions-390x844-ltr.png")
    }
    @Test fun lasa_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { LasaSheet() } }
        composeRule.onRoot().captureRoboImage("lasa-390x844-ltr.png")
    }
    @Test fun offers_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { OffersScreen() } }
        composeRule.onRoot().captureRoboImage("offers-390x844-ltr.png")
    }
    @Test fun settings_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { SettingsScreen() } }
        composeRule.onRoot().captureRoboImage("settings-390x844-ltr.png")
    }
    @Test fun splash_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { SplashScreen() } }
        composeRule.onRoot().captureRoboImage("splash-390x844-ltr.png")
    }
    @Test fun detail_390x844_ltr() {
        composeRule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = "drugs", rowNo = 1L) } }
        composeRule.onRoot().captureRoboImage("detail-390x844-ltr.png")
    }
}
