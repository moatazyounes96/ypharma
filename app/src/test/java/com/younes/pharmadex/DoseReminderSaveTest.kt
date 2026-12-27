package com.younes.pharmadex

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.ui.screens2.DoseReminderSheetBody
import com.younes.pharmadex.ui.theme.PharmadexTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The reminder sheet is the only path by which a dose becomes a reminder, so this drives the real
 * sheet, taps its save button, and reads the row back out of a temporary reminders database.
 *
 * The value it asserts on is the one the sheet says it will use: when the rule gives a range the
 * sheet starts at the low end, so the stored amount has to be that single number - never the range,
 * and never a middle nobody stated.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseReminderSaveTest {

    @get:Rule val rule = createComposeRule()

    private lateinit var db: RemindersDatabase
    private lateinit var repository: RemindersRepository
    private var savedCallback = false

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RemindersDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RemindersRepository(db) { emptyList() }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun plansNow(): List<MedicationPlan> = runBlocking {
        repository.getAllPlans().first().map { it.plan }
    }

    private fun timesNow(planId: Long): List<String> = runBlocking {
        repository.getPlanWithDetails(planId)?.times?.map { it.timeOfDay }.orEmpty()
    }

    @Test
    fun savingWritesTheNumberTheSheetShows() {
        rule.setContent {
            PharmadexTheme {
                DoseReminderSheetBody(
                    arabic = true,
                    initialName = "Augmentin",
                    // The low end of the rule's range, which is what the sheet's own line promises.
                    initialAmount = "5",
                    initialUnit = "مل",
                    form = com.younes.pharmadex.reminders.data.DosageForm.SYRUP,
                    dosesPerDay = 2,
                    rangeNote = "المصدر يعطي مدى للجرعة، والتذكير يبدأ بالحد الأدنى - تقدر تعدّله.",
                    onSaved = { savedCallback = true },
                    save = { plan, times -> repository.savePlan(plan, times) },
                )
            }
        }

        rule.onNodeWithText("احفظ التذكير").performClick()
        rule.waitUntil(timeoutMillis = 10_000) { plansNow().isNotEmpty() }

        val plans = plansNow()
        assertEquals("exactly one plan is written", 1, plans.size)
        val plan = plans.single()
        assertEquals("Augmentin", plan.customName)
        assertEquals("the saved amount is the low end the sheet promised", 5.0, plan.doseAmount, 0.0001)
        assertEquals("مل", plan.doseUnit)
        assertEquals(com.younes.pharmadex.reminders.data.DosageForm.SYRUP, plan.form)
        assertEquals(
            "two times, spaced by the doses the rule states",
            listOf("08:00", "20:00"),
            timesNow(plan.id),
        )
        assertTrue("the sheet reported the save", savedCallback)
    }

    @Test
    fun theEstimatedWeightFlagTravelsOntoTheSavedReminder() {
        rule.setContent {
            PharmadexTheme {
                DoseReminderSheetBody(
                    arabic = true,
                    initialName = "Augmentin",
                    initialAmount = "5",
                    initialUnit = "مل",
                    form = com.younes.pharmadex.reminders.data.DosageForm.SYRUP,
                    dosesPerDay = 2,
                    rangeNote = null,
                    // The dose was computed on a weight the app estimated from the age.
                    weightEstimated = true,
                    onSaved = { savedCallback = true },
                    save = { plan, times -> repository.savePlan(plan, times) },
                )
            }
        }

        rule.onNodeWithText("احفظ التذكير").performClick()
        rule.waitUntil(timeoutMillis = 10_000) { plansNow().isNotEmpty() }

        assertTrue(
            "the reminder keeps the flag it was created with",
            plansNow().single().weightEstimated,
        )
    }

    @Test
    fun aMeasuredWeightSavesWithoutTheFlag() {
        rule.setContent {
            PharmadexTheme {
                DoseReminderSheetBody(
                    arabic = true,
                    initialName = "Augmentin",
                    initialAmount = "5",
                    initialUnit = "مل",
                    form = com.younes.pharmadex.reminders.data.DosageForm.SYRUP,
                    dosesPerDay = 2,
                    rangeNote = null,
                    weightEstimated = false,
                    onSaved = { savedCallback = true },
                    save = { plan, times -> repository.savePlan(plan, times) },
                )
            }
        }

        rule.onNodeWithText("احفظ التذكير").performClick()
        rule.waitUntil(timeoutMillis = 10_000) { plansNow().isNotEmpty() }

        assertEquals(
            "a measured weight leaves the flag off",
            false,
            plansNow().single().weightEstimated,
        )
    }

    @Test
    fun anEmptyNameSavesNothing() {
        rule.setContent {
            PharmadexTheme {
                DoseReminderSheetBody(
                    arabic = true,
                    initialName = "   ",
                    initialAmount = "5",
                    initialUnit = "مل",
                    form = com.younes.pharmadex.reminders.data.DosageForm.SYRUP,
                    dosesPerDay = 2,
                    rangeNote = null,
                    onSaved = { savedCallback = true },
                    save = { plan, times -> repository.savePlan(plan, times) },
                )
            }
        }
        rule.onNodeWithText("احفظ التذكير").performClick()
        // The blank-name branch runs inside the click handler itself: it sets the message and returns
        // without starting the save coroutine, so there is no race in the sheet to fix here. What was
        // flaky was this test: it advanced a frame clock and then asserted, which only holds if the
        // recomposition that shows the message has already run. On a loaded runner it has not, and the
        // last line failed on a tree it had passed earlier the same evening (27 Dec 2026).
        // Waiting for the message is the signal that the click was handled at all, and it cannot pass
        // by accident: that text is only set on this branch.
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("اكتب اسم الدواء").fetchSemanticsNodes().isNotEmpty()
        }
        // Then let the frame settle before reading the database, so a save that somehow started has had
        // its chance to land: an assertion that passes because nothing has run yet proves nothing.
        rule.waitForIdle()
        assertTrue("the sheet did not claim a save", !savedCallback)
        assertTrue("nothing was written", plansNow().isEmpty())
        rule.onNodeWithText("اكتب اسم الدواء").assertExists()
    }
}
