package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.ui.screens2.DoseReminderSheetBody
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

/** The dose screen's reminder sheet, drawn as the sheet draws it (the body, without the scrim). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseReminderSheetShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    @Test
    fun theSheetOpensWithTheCardsOwnNumbers() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    androidx.compose.foundation.layout.Column(
                        Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(top = 24.dp),
                    ) {
                        DoseReminderSheetBody(
                            arabic = true,
                            initialName = "Augmentin",
                            initialAmount = "5",
                            initialUnit = "مل",
                            form = DosageForm.SYRUP,
                            dosesPerDay = 2,
                            rangeNote = "المصدر يعطي مدى للجرعة، والتذكير يبدأ بالحد الأدنى - تقدر تعدّله.",
                        )
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(800)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-reminder-sheet.png")
    }
}
