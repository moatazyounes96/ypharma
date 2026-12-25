package com.younes.pharmadex

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.ui.screens2.HomeScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class HomeSearchFocusTest {
    @get:Rule val rule = createComposeRule()

    @Test fun tapFocusesFieldAndKeepsQueryAfterBlur() {
        lateinit var focusManager: FocusManager
        rule.setContent {
            focusManager = LocalFocusManager.current
            Box { HomeScreen() }
        }
        rule.onNodeWithTag("home-search-query", useUnmergedTree = true).performClick()
        rule.onNodeWithTag("home-search-input").assertIsFocused().performTextInput("Tenotens")
        rule.runOnIdle { focusManager.clearFocus(force = true) }
        rule.onNodeWithTag("home-search-query", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("home-search-query", useUnmergedTree = true).performClick()
        rule.onNodeWithTag("home-search-input").assertIsFocused()
    }
}
