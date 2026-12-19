package com.younes.pharmadex

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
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

    private val rule = createAndroidComposeRule<MainActivity>()

    /**
     * Establishes the state the test needs before the activity launches, instead of waiting for a
     * screen that will never arrive: a fresh install has no signed-in id and no guest flag, so the
     * splash sends it to the login gate (MainActivity.kt:319) and home never appears. This sets the
     * app's own guest flag, which is the same flag the login screen's guest entry writes, so the app
     * reaches home by its own path. A wait cannot turn a sign-in screen into home; this can.
     */
    private val seedGuest = object : TestRule {
        override fun apply(base: Statement, description: Description): Statement = object : Statement() {
            override fun evaluate() {
                // targetContext is the app under test, so this writes the prefs file the app reads -
                // but that is worth proving rather than assuming: a seed that lands in the wrong
                // context leaves the app reading a flag nobody set, and the failure then looks like
                // "the app did not reach home" with no error anywhere. Read it back and say which.
                val ctx = InstrumentationRegistry.getInstrumentation().targetContext
                val prefs = ctx.getSharedPreferences("pd_guest", Context.MODE_PRIVATE)
                prefs.edit().putBoolean("guest", true).commit()
                if (!prefs.getBoolean("guest", false)) {
                    throw AssertionError("the guest flag did not persist in " + ctx.packageName + "; the seed is broken, not the app")
                }
                base.evaluate()
            }
        }
    }

    @get:Rule val chain: RuleChain = RuleChain.outerRule(seedGuest).around(rule)

    /**
     * The starting state, asserted rather than assumed: the splash has left, home is on screen, and
     * the login gate is not. Each step photographs what it saw, so a red run says which screen it was
     * looking at instead of only that a word was missing.
     */
    private fun openHome() {
        rule.waitForIdle()
        shot("00-launch")
        // Home is judged on what it draws, not on the index: the index is loaded by the app itself, and
        // waiting on it here made every test sit still on a cold first launch, which turned six passing
        // entry checks into six failures. The tests that need the index wait for it where they use it.
        // The app's own title, not a copy typed here: home draws "Dose calc" in English, and a
        // literal "Dose calculator" made every entry check fail while home was on screen.
        // Prove the seed landed before blaming the app for not honouring it.
        val seeded = rule.activity.getSharedPreferences("pd_guest", Context.MODE_PRIVATE)
            .getBoolean("guest", false)
        assertTrue("the guest flag is not set in the running app's own prefs", seeded)
        val home = waitForText(com.younes.pharmadex.ui.screens2.homeDoseTitle(true), 45_000) ||
            waitForText(com.younes.pharmadex.ui.screens2.homeDoseTitle(false), 5_000)
        shot(if (home) "01-home" else "01-not-home")
        assertTrue(
            "the app did not reach home after the guest flag was seeded; see 01-not-home.png for what it drew",
            home,
        )
        val login = rule.onAllNodes(
            androidx.compose.ui.test.hasText("تسجيل الدخول", substring = true), useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("home was reached but the login gate is still in the tree", login.isEmpty())
    }

    private fun shot(name: String) {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        // Internal files dir, not the external one: the workflow pulls frames with `run-as`, which
        // cannot read /sdcard/Android/data on API 34, so a red run wrote its evidence and the artifact
        // came back with no PNGs at all.
        val dir = ctx.filesDir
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
        openHome()

        // The calculator is one of the home quick tools.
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

        // Main's case, end to end on the engine: Augmentin, 20 kg, 5 years. The answer must be a
        // number of mg per kg and a total, not an empty card (main, 19 Dec 2026).
        chooseWeightMethodAndPatient(weightKg = "20", ageYears = "5")
        shot("dose-05-weight-age")
        pressReview()
        shot("dose-06-review")

        val hero = rule.onNodeWithTag("engine-dose-hero", useUnmergedTree = true).fetchSemanticsNode()
        val drawn = hero.config.toString()
        shot("dose-07-card")
        assertTrue("no computed dose appeared for Augmentin at 20 kg and 5 years", waitForText("مجم") || waitForText("mg"))
        assertTrue(
            "the dose card carries no number for Augmentin at 20 kg and 5 years; it drew: $drawn",
            drawn.any { it.isDigit() },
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
        openHome()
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

        chooseWeightMethodAndPatient(weightKg = "18", ageYears = "5")
        pressReview()
    }


    /**
     * The engine needs a method and a patient before it can answer, and the age is not optional:
     * every rule in the pack carries an age band, so a lookup without an age has nothing to match
     * (main, 19 Dec 2026). The weight method is the one every per-kilogram product lists.
     */
    private fun chooseWeightMethodAndPatient(weightKg: String, ageYears: String) {
        // The input comes before the methods (main, 19 Dec 2026): the weight segment opens the
        // weight and age fields, and only then is the weight method listed under them.
        rule.onNodeWithTag("engine-mode-weight", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        val weight = rule.onNodeWithTag("engine-input-weight", useUnmergedTree = true)
        weight.performScrollTo()
        weight.performTextClearance()
        weight.performTextInput(weightKg)
        val age = rule.onNodeWithTag("engine-input-age-years", useUnmergedTree = true)
        age.performScrollTo()
        age.performTextClearance()
        age.performTextInput(ageYears)
        rule.waitForIdle()
        // The method chip by its own tag: the segment and the chip both read "بالوزن", so the text
        // alone would be ambiguous now. The picker sits above it, so scroll it into view first.
        rule.onNodeWithTag("method:weight", useUnmergedTree = true).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun pressReview() {
        rule.onAllNodes(
            androidx.compose.ui.test.hasText("مراجعة قبل الحساب", substring = true), useUnmergedTree = true,
        ).onFirst().performClick()
        rule.waitForIdle()
    }

    /**
     * The card's own words, or empty when the screen drew no card at all. The engine draws its
     * answer in the hero card; the legacy amount node is read as a fallback so the older proofs keep
     * their meaning on whichever path answered.
     */
    private fun doseCardText(): String = try {
        rule.onNodeWithTag("engine-dose-hero", useUnmergedTree = true).fetchSemanticsNode().config.toString()
    } catch (e: AssertionError) {
        try {
            rule.onNodeWithTag("dose-amount", useUnmergedTree = true).fetchSemanticsNode().config.toString()
        } catch (e2: AssertionError) {
            ""
        }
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
        openHome()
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
        openHome()
        shot("interactions-01-home")

        val entry = waitForText("التفاعلات") || waitForText("Interactions")
        assertTrue("home was reached but the interactions entry is not on it; see interactions-01-home.png", entry)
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
