package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.*
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

abstract class BaseShots(private val tag: String, private val rtl: Boolean) {
    @get:Rule val composeRule = createComposeRule()
    protected fun shot(name: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                if (rtl) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { content() }
                else content()
            }
        }
        composeRule.onRoot().captureRoboImage("$name-$tag.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-port-mdpi-keyshidden-nonav")
class ScreenShotMatrix360Test : BaseShots("360x800-ltr", rtl = false) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun search() = shot("search") { SearchScreen() }
    @Test fun detail() = shot("detail") { DetailScreen(category = "drugs", rowNo = 1L) }
    @Test fun safety() = shot("safety") { SafetyScreen() }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen() }
    @Test fun dose() = shot("dose") { DoseScreen() }
    @Test fun interactions() = shot("interactions") { InteractionsScreen() }
    @Test fun lasa() = shot("lasa") { LasaSheet() }
    @Test fun offers() = shot("offers") { OffersScreen() }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun splash() = shot("splash") { SplashScreen() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-port-mdpi-keyshidden-nonav")
class ScreenShotMatrix412Test : BaseShots("412x915-ltr", rtl = false) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun search() = shot("search") { SearchScreen() }
    @Test fun detail() = shot("detail") { DetailScreen(category = "drugs", rowNo = 1L) }
    @Test fun safety() = shot("safety") { SafetyScreen() }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen() }
    @Test fun dose() = shot("dose") { DoseScreen() }
    @Test fun interactions() = shot("interactions") { InteractionsScreen() }
    @Test fun lasa() = shot("lasa") { LasaSheet() }
    @Test fun offers() = shot("offers") { OffersScreen() }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun splash() = shot("splash") { SplashScreen() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class ScreenShotRtl390Test : BaseShots("390x844-rtl", rtl = true) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun search() = shot("search") { SearchScreen() }
    @Test fun detail() = shot("detail") { DetailScreen(category = "drugs", rowNo = 1L) }
    @Test fun safety() = shot("safety") { SafetyScreen() }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen() }
    @Test fun dose() = shot("dose") { DoseScreen() }
    @Test fun interactions() = shot("interactions") { InteractionsScreen() }
    @Test fun lasa() = shot("lasa") { LasaSheet() }
    @Test fun offers() = shot("offers") { OffersScreen() }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun splash() = shot("splash") { SplashScreen() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-port-mdpi-keyshidden-nonav")
class ScreenShotRtl360Test : BaseShots("360x800-rtl", rtl = true) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun search() = shot("search") { SearchScreen() }
    @Test fun detail() = shot("detail") { DetailScreen(category = "drugs", rowNo = 1L) }
    @Test fun safety() = shot("safety") { SafetyScreen() }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen() }
    @Test fun dose() = shot("dose") { DoseScreen() }
    @Test fun interactions() = shot("interactions") { InteractionsScreen() }
    @Test fun lasa() = shot("lasa") { LasaSheet() }
    @Test fun offers() = shot("offers") { OffersScreen() }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun splash() = shot("splash") { SplashScreen() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-port-mdpi-keyshidden-nonav")
class ScreenShotRtl412Test : BaseShots("412x915-rtl", rtl = true) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun search() = shot("search") { SearchScreen() }
    @Test fun detail() = shot("detail") { DetailScreen(category = "drugs", rowNo = 1L) }
    @Test fun safety() = shot("safety") { SafetyScreen() }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen() }
    @Test fun dose() = shot("dose") { DoseScreen() }
    @Test fun interactions() = shot("interactions") { InteractionsScreen() }
    @Test fun lasa() = shot("lasa") { LasaSheet() }
    @Test fun offers() = shot("offers") { OffersScreen() }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun splash() = shot("splash") { SplashScreen() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class AuthScreensShotTest : BaseShots("390x844-auth", rtl = false) {
    @Test fun login() = shot("login") { LoginScreen(arabic = false) }
    @Test fun profile() = shot("profile") { ProfileScreen(arabic = false) }
    @Test fun community() = shot("community") { CommunityScreen(arabic = false) }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class AuthScreensShotArTest : BaseShots("390x844-auth-ar", rtl = true) {
    @Test fun login() = shot("login") { LoginScreen(arabic = true) }
    @Test fun profile() = shot("profile") { ProfileScreen(arabic = true) }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class IconCheckShotTest : BaseShots("390x844-icons", rtl = false) {
    @Test fun login() = shot("login") { LoginScreen(arabic = false) }
    @Test fun profile() = shot("profile") { ProfileScreen(arabic = false) }
    @Test fun settings() = shot("settings") { SettingsScreen() }
    @Test fun community() = shot("community") { CommunityScreen(arabic = false) }
}
