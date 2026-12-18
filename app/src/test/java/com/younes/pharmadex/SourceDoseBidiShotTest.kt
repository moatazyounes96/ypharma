package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.screens2.DoseHeroCard
import com.younes.pharmadex.ui.screens2.sourceDoseCellDisplay
import com.younes.pharmadex.ui.screens2.sourceDoseRtlLabel
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Typography stress fixture, not a clinical record. It never changes a real row's dosing text. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1100dp-port-mdpi-keyshidden-nonav")
class SourceDoseBidiShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
    }

    @Test fun mixedArabicOptionAndAnswer() {
        val template = SourceDoseMethodFixtures.product(combination = false)
        val base = template.rules.first { it.doseId == "PD-DOSE-02443" }
        val indication = "مكملات الفيتامينات/المعادن (RDA/AI)"
        val frequency = "كل 4 إلى 6 ساعات"
        val record = base.copy(
            doseId = "bidi-preview", indicationAr = indication, frequencyAr = frequency,
            sourceName = "Drugs.com", routeForm = "oral", routeAr = null,
        )
        DosePreviewOverride = DoseFrameOverride(false, false, DoseLookup.Generic(template.copy(rules = listOf(record))),
            stage = 2, form = "شراب")
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SyntheticDoseFrame {
                        DoseScreen(arabic = true, productId = 8677L, productName = "اختبار عرض النص")
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onNodeWithTag("method:fixed").performClick()
        rule.settleForShot()
        rule.onNodeWithText(sourceDoseRtlLabel(indication, true)).assertExists()
        rule.onRoot().captureRoboImage("source-dose-ar-bidi-option.png")
        rule.onNodeWithTag("source-dose-option:bidi-preview").performClick()
        rule.settleForShot()
        rule.onNodeWithText(sourceDoseRtlLabel(frequency, true)).assertExists()
        rule.onNodeWithText("mg/kg/day", substring = true).assertDoesNotExist()
        rule.onNodeWithText(requireNotNull(base.doseText)).assertExists()
        rule.onRoot().captureRoboImage("source-dose-ar-bidi-answer.png")
    }
    @Test fun noDoseAnswerHasTheOriginalSentenceAndNoteButNoCells() {
        val template = SourceDoseMethodFixtures.product(combination = false)
        val source = template.rules.first().copy(
            doseId = "no-dose-preview", calcMethod = "unspecified", usable = false,
            doseShape = "answered_no_dose", doseText = "No dose adjustments recommended", note = "Adults with mild impairment",
        )
        DosePreviewOverride = DoseFrameOverride(false, false, DoseLookup.Generic(template.copy(rules = listOf(source))),
            stage = 2, form = "شراب")
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SyntheticDoseFrame {
                        DoseScreen(arabic = true, productId = 8677L, productName = "اختبار عرض النص")
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onNodeWithTag("source-dose-hero").assertExists()
        rule.onNodeWithText(requireNotNull(source.doseText)).assertExists()
        rule.onNodeWithTag("source-dose-note").assertExists()
        rule.onNodeWithText("الإجمالي").assertDoesNotExist()
        rule.onNodeWithText("الأقصى يوميًا").assertDoesNotExist()
        rule.onNodeWithText("التكرار").assertDoesNotExist()
        rule.onNodeWithTag("method:fixed").assertDoesNotExist()
        rule.onRoot().captureRoboImage("source-dose-ar-answered-no-dose.png")
    }
    @Test fun slashUnitStaysOnOneLineInANarrowHero() {
        val value = "5 mg/kg/day"
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SyntheticDoseFrame {
                        Box(Modifier.width(230.dp)) {
                            DoseHeroCard(
                                arabic = true, label = "اختبار الوحدة", figure = null,
                                figureText = "اختبار عرض الوحدات فقط", sourceCells = true,
                                cells = listOf("التكرار" to "كل 4 إلى 6 ساعات", "اختبار الوحدة" to value, "الإجمالي" to null),
                            )
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        val token = sourceDoseCellDisplay(value, arabic = true)
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(token).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val number = token.indexOf('5')
        val firstUnit = token.indexOf("mg")
        val lastUnit = token.lastIndexOf('y')
        org.junit.Assert.assertEquals(layout.getLineForOffset(number), layout.getLineForOffset(lastUnit))
        org.junit.Assert.assertTrue("the amount must be left of its Latin unit",
            layout.getBoundingBox(number).left < layout.getBoundingBox(firstUnit).left)
        rule.onRoot().captureRoboImage("source-dose-ar-bidi-narrow-unit.png")
    }

    @Composable
    private fun SyntheticDoseFrame(content: @Composable () -> Unit) {
        Column {
            Text(
                "اختبار عرض بنص تجريبي · ليس سجل جرعة حقيقيًا",
                Modifier.fillMaxWidth().background(Color(0xFFFEF3C7)).padding(8.dp),
                color = Color(0xFF78350F),
            )
            content()
        }
    }
}
