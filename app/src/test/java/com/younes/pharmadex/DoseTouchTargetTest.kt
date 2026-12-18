package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseReminderSheetBody
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The controls the dose screen added must meet the 48dp touch minimum: the stepper's completed
 * stages (the only way back a stage other than the back arrow) and the reminder sheet's meal chips.
 * Measured on the laid-out nodes, not asserted from the source.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseTouchTargetTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    @Test
    fun theStepperStagesAreAtLeast48dpTall() {
        AppSettings.language = AppLanguage.ARABIC
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                // The stepper does not read the rules; the header renders the same either way.
                rules = emptyList(),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
            stage = 3,
            method = "weight",
        )
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        for (stage in 1..3) {
            val b = rule.onNodeWithTag("dose-step-$stage").getUnclippedBoundsInRoot()
            val h = b.bottom - b.top
            assertTrue("stage $stage target is $h, below 48dp", h >= 48.dp)
        }
    }

    @Test
    fun theMealChipsAreAtLeast48dpTall() {
        rule.setContent {
            PharmadexTheme {
                DoseReminderSheetBody(
                    arabic = true,
                    initialName = "Augmentin",
                    initialAmount = "5",
                    initialUnit = "مل",
                    form = DosageForm.SYRUP,
                    dosesPerDay = 2,
                    rangeNote = null,
                )
            }
        }
        listOf("BEFORE_MEAL", "AFTER_MEAL", "WITH_MEAL", "IRRELEVANT").forEach { raw ->
            val b = rule.onNodeWithTag("meal-chip-$raw").getUnclippedBoundsInRoot()
            val h = b.bottom - b.top
            assertTrue("$raw chip target is $h, below 48dp", h >= 48.dp)
        }
    }
}
