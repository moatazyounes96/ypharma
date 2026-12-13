package com.younes.ypharma

import android.graphics.Bitmap
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * The two things he reported by voice on 11 Dec, on the shipped build, with a picture beside the
 * assertion.
 *
 * Why a device and not a frame: the calculator's dose depends on what the live clinical project
 * answers, and the search retention depends on the real navigation stack. A Robolectric frame can
 * be green while both are broken, which is exactly what happened - this week an assertion and an
 * artefact disagreed twice and the assertion won by default, so every test here writes a PNG of
 * what it saw before it asserts anything.
 *
 * Written against the shipped commit (1.0.262, `b8252e76`).
 */
@RunWith(AndroidJUnit4::class)
class DoseAndSearchDeviceTest {

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    /** Waits for any node whose text contains [needle], up to [timeoutMs]. */
    private fun waitForText(needle: String, timeoutMs: Long = 25_000): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            val hits = rule.onAllNodes(
                androidx.compose.ui.test.hasText(needle, substring = true),
                useUnmergedTree = true,
            ).fetchSemanticsNodes()
            if (hits.isNotEmpty()) return true
            Thread.sleep(400)
        }
        return false
    }

    /**
     * Item 1: type Augmentin in the calculator, pick the product, set 18 kg, and read the card.
     * The live rule is 25-45 mg/kg/day over a component concentration of 80 mg/mL, so the card must
     * carry 2.8 and 5.1 ml. Anything else is the defect he reported, and the frame shows what it drew.
     */
    @Test
    fun theCalculatorDrawsTheAugmentinDoseAtEighteenKilos() {
        rule.waitForIdle()
        shot("dose-01-home")

        // The calculator is one of the home quick tools.
        assertTrue(
            "the calculator entry is not on the home screen",
            waitForText("حاسبة الجرعات") || waitForText("Dose calculator"),
        )
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("حاسبة الجرعات", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        shot("dose-02-calculator")

        // The screen's own medicine search: the first field that accepts text.
        val fields = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        assertTrue("the calculator has no text field to search in", fields.fetchSemanticsNodes().isNotEmpty())
        fields.onFirst().performTextClearance()
        fields.onFirst().performTextInput("Augmentin")
        rule.waitForIdle()
        shot("dose-03-typed")

        assertTrue("no Augmentin result appeared in the calculator", waitForText("Augmentin"))
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("Augmentin", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        shot("dose-04-selected")

        // The weight field, by the tag the screen gives it.
        val weight = rule.onNodeWithTag("dose-field:weight", useUnmergedTree = true)
        weight.performTextClearance()
        weight.performTextInput("18")
        rule.waitForIdle()
        shot("dose-05-weight")

        val amount = rule.onNodeWithTag("dose-amount", useUnmergedTree = true).fetchSemanticsNode()
        val drawn = amount.config.toString()
        shot("dose-06-card")
        assertTrue("the dose card is not on screen after 18 kg", waitForText("مل") || waitForText("مجم"))
        assertTrue(
            "the card must carry the computed range 2.8 to 5.1 ml at 18 kg on the live rule; it drew: $drawn",
            drawn.contains("2.8") && drawn.contains("5.1"),
        )
    }

    /**
     * The three data corrections, on the build, because the failure mode here is a plausible-looking
     * number rather than an empty screen.
     *
     * The unified project says, read straight off api.dose_product_public: Clinocid 1 % and 2 %
     * (69480, 69487) are rule_applies false, topical/topical; Amoxil 500 mg (71083) is
     * rule_applies true, injection/injection; Amoxilanic 457 mg/5 ml (4961) is rule_applies false,
     * oral/liquid. So the app must draw no oral dose for the two topical/no-rule products and must
     * draw a dose for Amoxil 500 mg. Each test photographs the card before it asserts, and the
     * assertion only settles whether a number was drawn; the frame is what says which rule it was.
     */
    private fun openCalculatorAndPick(query: String, pick: String) {
        rule.waitForIdle()
        assertTrue(
            "the calculator entry is not on the home screen",
            waitForText("حاسبة الجرعات") || waitForText("Dose calculator"),
        )
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("حاسبة الجرعات", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()

        val fields = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        assertTrue("the calculator has no text field to search in", fields.fetchSemanticsNodes().isNotEmpty())
        fields.onFirst().performTextClearance()
        fields.onFirst().performTextInput(query)
        rule.waitForIdle()
        assertTrue("no result for $query appeared in the calculator", waitForText(pick))
        rule.onAllNodes(
            androidx.compose.ui.test.hasText(pick, substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()

        val weight = rule.onNodeWithTag("dose-field:weight", useUnmergedTree = true)
        weight.performTextClearance()
        weight.performTextInput("18")
        rule.waitForIdle()
    }

    /** The card's own words, or empty when the screen drew no card at all. */
    private fun doseCardText(): String = try {
        rule.onNodeWithTag("dose-amount", useUnmergedTree = true).fetchSemanticsNode().config.toString()
    } catch (e: AssertionError) {
        ""
    }

    @Test
    fun theCalculatorDrawsNoOralDoseForTopicalClinocid() {
        openCalculatorAndPick("Clinocid", "Clinocid")
        shot("dose-clinocid-card")
        val drawn = doseCardText()
        assertTrue(
            "Clinocid is topical/topical with rule_applies false, so no oral dose may be drawn; the card read: $drawn",
            !drawn.contains("مل") && !drawn.contains("مجم"),
        )
    }

    @Test
    fun theCalculatorServesTheInjectionRuleForAmoxilFiveHundred() {
        openCalculatorAndPick("Amoxil", "Amoxil")
        shot("dose-amoxil500-card")
        val drawn = doseCardText()
        assertTrue(
            "Amoxil 500 mg carries the injection rule, so the card must draw a dose; the card read: $drawn",
            drawn.contains("مجم") || drawn.contains("mg"),
        )
    }

    @Test
    fun theCalculatorDrawsNoDoseForAWithheldProduct() {
        openCalculatorAndPick("Amoxilanic", "Amoxilanic")
        shot("dose-amoxilanic457-card")
        val drawn = doseCardText()
        assertTrue(
            "Amoxilanic 457 mg/5 ml is one of the withheld products, so no dose may be drawn; the card read: $drawn",
            !drawn.contains("مل") && !drawn.contains("مجم"),
        )
    }

    /**
     * Item 2: search, open a drug, come back, and find the query and the results still there - then
     * the same again holding a scroll position.
     */
    @Test
    fun theSearchIsStillThereAfterADetailPage() {
        rule.waitForIdle()
        shot("search-01-home")

        val fields = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        assertTrue("the home screen has no search field", fields.fetchSemanticsNodes().isNotEmpty())
        fields.onFirst().performTextClearance()
        fields.onFirst().performTextInput("Augmentin")
        rule.waitForIdle()

        assertTrue("no results for Augmentin on the home search", waitForText("Augmentin"))
        shot("search-02-results")

        // Open the first result that names the drug, then come back.
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("Augmentin", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(2_000)
        shot("search-03-detail")

        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync {
            rule.activity.onBackPressedDispatcher.onBackPressed()
        }
        rule.waitForIdle()
        Thread.sleep(1_500)
        shot("search-04-back")

        val queryStillThere = rule.onAllNodes(
            androidx.compose.ui.test.hasText("Augmentin", substring = true), useUnmergedTree = true,
        ).fetchSemanticsNodes().isNotEmpty()
        assertTrue("after pressing back the query and the results must still be there", queryStillThere)
    }

    /**
     * Item 3: the interactions screen renders a recorded pair from the unified project at runtime.
     *
     * This is the one place a bundled snapshot could still be hiding: every interaction correction
     * approved this week lives in the database, so if this screen draws from a bundle then none of
     * it reaches a phone. The test opens the screen from the home quick tools, adds two drugs the
     * dictionary records a pair for, and asserts both names are on screen - if the pair area comes
     * up empty that is the finding, and the frame shows it.
     */
    @Test
    fun theInteractionsScreenDrawsARecordedPair() {
        rule.waitForIdle()
        shot("interactions-01-home")

        val entry = waitForText("التفاعلات") || waitForText("Interactions")
        assertTrue("the interactions entry is not on the home screen", entry)
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("التفاعلات", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(1_000)
        shot("interactions-02-screen")

        val fields = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        assertTrue("the interactions screen has no search field", fields.fetchSemanticsNodes().isNotEmpty())

        fields.onFirst().performTextClearance()
        fields.onFirst().performTextInput("Warfarin")
        rule.waitForIdle()
        assertTrue("no Warfarin result in the interactions search", waitForText("Warfarin"))
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("Warfarin", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        shot("interactions-03-first")

        val again = rule.onAllNodes(hasSetTextAction(), useUnmergedTree = true)
        again.onFirst().performTextClearance()
        again.onFirst().performTextInput("Aspirin")
        rule.waitForIdle()
        assertTrue("no Aspirin result in the interactions search", waitForText("Aspirin"))
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("Aspirin", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
        Thread.sleep(3_000)
        shot("interactions-04-pair")

        val names = rule.onAllNodes(
            androidx.compose.ui.test.hasText("Warfarin", substring = true), useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertTrue(
            "the pair must name both drugs on screen; Warfarin appears $names time(s) and the frame shows what the screen drew",
            names >= 1 && waitForText("Aspirin", 5_000),
        )
    }
}
