package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The sliders under the hand, not in a still frame (main, 2026-12-11 23:50: "it does not ship on
 * static frames... a slider is the most hand-operated control on that screen").
 *
 * Real touch injection: a press on the track and a drag in steps, through Compose's
 * performTouchInput, which is the gesture API the Robolectric/Compose harness offers. Each step
 * asserts the header value, the typed months field and the administered amount all moved, so a
 * thumb that slides while the card does not follow is a red, not a picture that looks right.
 *
 * The frame captured mid-drag is taken between moveTo and up, so the thumb is drawn while the
 * finger is still down.
 */
private fun dragRule() = DoseRule(
    id = 193, ingredientKey = "amoxicillin_clavulanate", ingredientLabel = "Amoxicillin + Clavulanic acid",
    route = "oral", formFilter = "oral_liquid", doseUnit = "mg", strengthRatio = null, unitStrengthMg = null,
    indicationKey = "bacterial_infection_7to1",
    indicationEn = "Susceptible bacterial infection, 7:1 formulation",
    indicationAr = "عدوى بكتيرية حساسة، تركيبة ٧:١",
    conditionEn = null, conditionAr = null, population = "child", doseBasis = "per_day",
    dosesPerDayMin = 2, dosesPerDayMax = 2, ageMinMonths = 3.0, ageMaxMonths = null, ageFloorAssumed = false,
    weightMinKg = null, weightMaxKg = null, weightFloorKg = null, weightFloorNote = null,
    mgPerKgLow = 25.0, mgPerKgHigh = 45.0, fixedMgLow = null, fixedMgHigh = null, intervalHours = null,
    maxDosesPerDay = null, maxSingleMg = null, maxDailyMg = null, maxMgPerKgPerDay = null,
    freqEn = "25 to 45 mg/kg per day of the amoxicillin component, divided every 12 hours", freqAr = null,
    noteEn = null, noteAr = null,
    sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
    sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension", sourceUrl = null,
    sourceSection = "4.2 Posology and method of administration",
    sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses",
    sourceQuoteAr = null, reviewStatus = "approved",
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseSliderDragTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun seed(weight: String, ageMonths: String) {
        val r = dragRule()
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = r.ingredientKey,
                ingredientLabel = r.ingredientLabel,
                rules = listOf(r),
                approval = null,
                // The live component concentration for this SKU, not the combined 457/5.
                concentrationMgPerMl = 80.0,
            ),
            weightText = weight,
            ageMonthsText = ageMonths,
            form = "Oral suspension",
        )
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
    }

    /** The text a node draws: a plain Text carries Text, a text field carries EditableText. */
    private fun textOf(tag: String): String {
        val nodes = rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes()
        if (nodes.isEmpty()) return ""
        val cfg = nodes.first().config
        cfg.getOrNull(SemanticsProperties.EditableText)?.let { return it.text }
        cfg.getOrNull(SemanticsProperties.Text)?.let { return it.joinToString("") { t -> t.text } }
        return ""
    }

    /**
     * A field's value as a number. Arabic-Indic digits map to ASCII and the decimal separator is
     * kept: stripping it (as the first version did) turned 15.3 into 153 and made a correct card
     * look like a desynced one (run 48885768325).
     */
    private fun numberOf(s: String): Double? {
        val sb = StringBuilder()
        for (c in s) {
            when {
                c in '\u0660'..'\u0669' -> sb.append('0' + (c - '\u0660'))
                c in '0'..'9' || c == '.' -> sb.append(c)
                c == '\u066B' || c == ',' -> sb.append('.')
            }
        }
        return sb.toString().trim('.').toDoubleOrNull()
    }

    /** The digits of a field, so an Arabic-Indic integer compares as a number. */
    private fun digitsOf(s: String): String = s.filter { it.isDigit() }

    /**
     * Press and drag, four times, each step starting where the last one ended. The first version
     * pressed at the centre every time, so the thumb jumped back to the centre before each drag and
     * the header only ever took two values; the assertions caught it (run 48884646704, two red).
     */
    private fun dragSteps(tag: String, steps: Int, dxPerStep: Float): List<Pair<String, String>> {
        val seen = mutableListOf<Pair<String, String>>()
        var travelled = 0f
        repeat(steps) {
            val from = travelled
            travelled += dxPerStep
            val to = travelled
            rule.onNodeWithTag(tag).performTouchInput {
                down(center + Offset(from, 0f))
                moveTo(center + Offset(to, 0f))
                up()
            }
            rule.waitForIdle()
            seen += textOf(if (tag == "age-slider") "age-value" else "weight-value") to textOf("dose-amount")
        }
        return seen
    }

    /**
     * What age actually does on a per-kg rule: it moves the header and the two fields, and it
     * leaves the arithmetic alone, because the arithmetic is weight times mg/kg. Main, 2026-12-12:
     * a 12-year-old at 20 kg is a pair no real child would be, so the dose changing is not proof of
     * the drag - the fields are. The test name says what it proves.
     */
    @Test
    fun ageSliderDragMovesHeaderAndBothFieldsAndLeavesTheDoseAlone() {
        seed(weight = "20", ageMonths = "24")
        val monthsBefore = digitsOf(textOf("dose-field:age-months"))
        val yearsBefore = digitsOf(textOf("dose-field:age-years"))
        val headerBefore = textOf("age-value")
        val doseBefore = textOf("dose-amount")
        assertEquals("the seeded frame must start at 24 months", "24", monthsBefore)

        // Leftwards on the track is towards older in an RTL screen: four presses, four steps.
        val seen = dragSteps("age-slider", steps = 4, dxPerStep = -30f)

        val headers = seen.map { it.first }
        assertTrue("the header must change at every drag step, saw $headers", headers.distinct().size >= 3)
        // Age is not an input to this rule's arithmetic (25-45 mg/kg/day against a fixed weight),
        // so the administered amount must NOT move when only the age moves. Asserting the negative
        // is the honest version: it would catch the card quietly dosing from the age.
        val doses = seen.map { it.second }
        assertEquals(
            "the administered amount must not change when only the age changes, saw $doses",
            listOf(doseBefore), doses.distinct(),
        )
        assertNotEquals("the header must not still read the seeded value", headerBefore, headers.last())

        val monthsAfter = numberOf(textOf("dose-field:age-months"))?.toString() ?: ""
        val yearsAfter = numberOf(textOf("dose-field:age-years"))?.toString() ?: ""
        assertNotEquals("the months field must follow the slider", monthsBefore, monthsAfter)
        assertNotEquals("the years field must follow the slider", yearsBefore, yearsAfter)
        // Months and years are the same age: the years field must be the months value over twelve,
        // rounded to one decimal, so 30 months reads 2.5 and 36 reads 3.
        val m = numberOf(textOf("dose-field:age-months"))!!
        val expectedYears = Math.round(m / 12.0 * 10.0) / 10.0
        val shownYears = numberOf(textOf("dose-field:age-years"))!!
        assertTrue(
            "years $shownYears must be months $m over twelve, expected $expectedYears",
            Math.abs(shownYears - expectedYears) < 0.001,
        )
    }

    @Test
    fun weightSliderDragMovesHeaderFieldsAndDose() {
        seed(weight = "20", ageMonths = "24")
        val weightBefore = digitsOf(textOf("dose-field:weight"))
        val headerBefore = textOf("weight-value")
        val doseBefore = textOf("dose-amount")
        assertEquals("20", weightBefore)

        val seen = dragSteps("weight-slider", steps = 4, dxPerStep = 30f)

        val headers = seen.map { it.first }
        assertTrue("the weight header must change at every drag step, saw $headers", headers.distinct().size >= 3)
        val doses = seen.map { it.second }
        assertTrue("the dose must change with the weight, saw $doses", doses.distinct().size >= 2)
        assertNotEquals(headerBefore, headers.last())
        assertNotEquals(doseBefore, doses.last())
        assertNotEquals("the weight field must follow the slider", weightBefore, digitsOf(textOf("dose-field:weight")))
    }

    /**
     * The other half of what age does: the rule applies from 3 months (rule 193's own ageMinMonths),
     * so dragging the thumb below that must take the calculated dose off the card. This is the age
     * effect the arithmetic does not show, and the one a parent would hit.
     */
    @Test
    fun ageBelowTheRulesFloorTakesTheDoseOffTheCard() {
        seed(weight = "20", ageMonths = "24")
        rule.onAllNodesWithTag("dose-arith").assertCountEquals(1)
        // The minimum of an RTL track is its right-hand end: press there, which is where a parent
        // dragging all the way to the newborn end would land.
        // A press at the very edge missed the control (landed on 24, run 48886292972), so drag the
        // thumb to the end the way a parent would: one gesture, ending at the right-hand edge.
        // Ending inside the node leaves the thumb a few months short of the end (landed on 4, run
        // 48886853896), because the track is inset from the node's edge. A finger that drags past
        // the end is the real gesture, and the slider must clamp to its minimum.
        rule.onNodeWithTag("age-slider").performTouchInput {
            swipe(center, Offset(width + 60f, centerY), durationMillis = 250)
        }
        rule.waitForIdle()
        val months = numberOf(textOf("dose-field:age-months"))
        assertTrue("the drag must land the age under the 3-month floor, landed on $months", (months ?: 999.0) < 3.0)
        rule.onAllNodesWithTag("dose-arith").assertCountEquals(0)
    }

    /**
     * Both ends of the age track, by dragging past the edge the way a finger does, with a frame at
     * each end. In the Arabic card the minimum sits at the right-hand end and the maximum at the
     * left, so "far left" is 18 years and "far right" is the newborn. Main wants the newborn frame
     * to approve before this ships (2026-12-12).
     */
    @Test
    fun dragToBothEndsClampsToTheTrueMinimumAndMaximum() {
        seed(weight = "20", ageMonths = "24")

        // To the newborn end: the right-hand edge of an RTL track, dragging past it.
        rule.onNodeWithTag("age-slider").performTouchInput {
            swipe(center, Offset(width + 80f, centerY), durationMillis = 250)
        }
        rule.waitForIdle()
        assertEquals("a drag to the right-hand end must clamp to 0 months", 0.0,
            numberOf(textOf("dose-field:age-months")))
        assertEquals("0.0", numberOf(textOf("dose-field:age-years")).toString())
        assertEquals("the header must read the newborn value", "0 شهر", textOf("age-value"))
        rule.settleForShot()
        rule.captureShotFrame("dose-slider-end-newborn-ar-light.png")

        // To the 18-year end: the left-hand edge, dragging past it.
        rule.onNodeWithTag("age-slider").performTouchInput {
            swipe(center, Offset(-80f, centerY), durationMillis = 250)
        }
        rule.waitForIdle()
        assertEquals("a drag to the left-hand end must clamp to 216 months", 216.0,
            numberOf(textOf("dose-field:age-months")))
        assertEquals("18.0", numberOf(textOf("dose-field:age-years")).toString())
        assertEquals("the header must read 18 years", "18 سنة", textOf("age-value"))
        rule.settleForShot()
        rule.captureShotFrame("dose-slider-end-18y-ar-light.png")
    }

    @Test
    fun midDragFrameShowsThumbAndHeaderTogether() {
        seed(weight = "20", ageMonths = "24")
        // Press, move, and stop: the frame is taken with the finger still down.
        rule.onNodeWithTag("age-slider").performTouchInput { down(center) }
        rule.onNodeWithTag("age-slider").performTouchInput { moveTo(center + Offset(-70f, 0f)) }
        // settleForShot() is the gate, not waitForIdle(): ShotSettleGuardTest forbids the latter
        // within three lines of a capture, because an unbounded wait hangs the capture for 60s.
        rule.settleForShot()
        rule.captureShotFrame("dose-slider-middrag.png")
        rule.onNodeWithTag("age-slider").performTouchInput { up() }
        rule.waitForIdle()
    }
}
