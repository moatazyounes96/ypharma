package com.younes.ypharma

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.reminders.data.MedicationPlan
import com.younes.ypharma.reminders.data.RemindersRepository
import com.younes.ypharma.reminders.data.ScheduleType
import com.younes.ypharma.reminders.ui.AddEditPlanScreen
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/**
 * The AddEditPlan warning card, on screen, in Arabic.
 *
 * Neither design shot reaches it: those render a blank plan, and the card only appears once the
 * plan carries DDInter ingredient ids. Passing initialIngredientIds is not enough either - the
 * screen's check reads selectedIngredientIds, which is only set by a drug picked in search or by a
 * loaded plan - so this test saves a real plan with ingredient ids and opens it for editing.
 *
 * What it can and cannot prove. The production interaction lookup has no pair source and throws on
 * purpose, so the check comes back Failed and the card that renders is the "check unavailable" one.
 * That is the card this test drives. The other card - the one that lists actual interactions - needs
 * a lookup that returns rows, which the screen cannot be given without a seam; it stays unproven,
 * and this test does not pretend otherwise.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The language-region qualifier goes FIRST: Android orders qualifiers and Robolectric rejects
// them out of order (Qualifiers.java:35).
@Config(qualifiers = "ar-rEG-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class RemindersWarningCardsShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val cardTitle = "تعذر فحص التداخلات الدوائية"

    private val todayStart: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @After fun reset() {
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    /** Saves a plan that carries ingredient ids, so opening it runs the interaction check. */
    private fun seedPlan(): Long = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        RemindersRepository.getInstance(context).savePlan(
            MedicationPlan(
                customName = "أموكسيسيلين",
                strengthText = "500 mg",
                startDate = todayStart,
                scheduleType = ScheduleType.FIXED_TIMES,
                ingredientIds = listOf(1L, 2L),
            ),
            listOf("08:00", "20:00"),
        )
    }

    private fun shot(dark: Boolean) {
        val planId = seedPlan()
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AddEditPlanScreen(arabic = true, editingPlanId = planId)
                }
            }
        }
        // The plan loads on Dispatchers.IO and the check runs after it, so the card lands a few
        // frames in: wait for it rather than assuming an idle moment already contains it.
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText(cardTitle, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.settleForShot()
        // The card is below the fold: scroll to it, then prove it is there before capturing, so a
        // frame can never be green because the card quietly failed to render.
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(cardTitle, substring = true))
        rule.settleForShot()
        rule.onNodeWithText(cardTitle, substring = true).assertExists()
        rule.captureShotFrame("rem-warn-unavailable-ar-${if (dark) "dark" else "light"}.png")
    }

    @Test fun warningCardLight() = shot(false)

    @Test fun warningCardDark() = shot(true)
}
