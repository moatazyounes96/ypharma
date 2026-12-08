package com.younes.ypharma

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DoseExcerptQuoted
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.json.JSONObject
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The source-excerpt frames for review, from the real card.
 *
 * The excerpt text is supplied directly: the rule is built through the parser the app uses on the
 * real table, with source_quote set from a text file, so nothing here reads the live column and
 * nothing writes it. The screen adds the quotation marks itself (DoseScreen, the sourceQuote block),
 * so the only difference between the two frames of one string is DoseExcerptQuoted.
 *
 * Strings come from app/src/test/resources/source-quotes.txt, one block per string, blocks separated
 * by a line of dashes. Line breaks inside a block are kept exactly as given, so a table-shaped
 * excerpt renders as it really would rather than as we wish it did.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class SourceExcerptScreenShotTest {
    @get:Rule val rule = createComposeRule()

    private fun blocks(): List<String> {
        val f = listOf(File("src/test/resources/source-quotes.txt"), File("app/src/test/resources/source-quotes.txt"))
            .firstOrNull { it.exists() } ?: return emptyList()
        return f.readText().split(Regex("(?m)^-{3,}\\s*$"))
            .map { it.trim('\n', '\r') }
            .filter { it.isNotBlank() }
    }

    /** One rule carrying the excerpt; every other field fixed so only the excerpt varies. */
    private fun stub(quote: String): DoseRule = ClinicalReference.parseRule(
        JSONObject().apply {
            put("id", 9101)
            put("ingredient_key", "excerpt_stub")
            put("ingredient_label", "Sample")
            put("dose_basis", "per_dose")
            put("per", "dose")
            put("mg_per_kg_low", 12.5)
            put("dose_unit", "mg")
            put("indication_key", "stub")
            put("indication_en", "Sample indication, for the excerpt frames only")
            put("indication_ar", "دواعي اختبار")
            put("freq_en", "Every 8 hours")
            put("freq_ar", "كل ٨ ساعات")
            put("population", "child")
            put("doses_per_day_max", 3)
            put("source_title", "Sample product, sample strength, film-coated tablets")
            put("source_publisher", "Egyptian leaflet")
            put("source_section", "4.2 Posology and method of administration")
            put("source_quote", quote)
            put("review_status", "approved")
        }
    )

    private fun shot(index: Int, quoted: Boolean, name: String) {
        val b = blocks()
        if (index >= b.size) return
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.style = ThemeStyle.STANDARD
        DoseExcerptQuoted = quoted
        DosePreviewOverride = DoseLookup.Rules(
            ingredientKey = "excerpt_stub",
            ingredientLabel = "Sample",
            rules = listOf(stub(b[index])),
            approval = null
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    Box(Modifier.fillMaxSize()) { DoseScreen(arabic = false, productId = 1L) }
                }
            }
        }
        rule.onNodeWithContentDescription("Weight (kg)").performTextInput("20")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage(name)
    }

    @Test fun excerpt1Quoted() = shot(0, true, "vr-excerpt-1-a-quoted.png")
    @Test fun excerpt1Unquoted() = shot(0, false, "vr-excerpt-1-b-unquoted.png")
    @Test fun excerpt2Quoted() = shot(1, true, "vr-excerpt-2-a-quoted.png")
    @Test fun excerpt2Unquoted() = shot(1, false, "vr-excerpt-2-b-unquoted.png")
    @Test fun excerpt3Quoted() = shot(2, true, "vr-excerpt-3-a-quoted.png")
    @Test fun excerpt3Unquoted() = shot(2, false, "vr-excerpt-3-b-unquoted.png")
    @Test fun excerpt5Quoted() = shot(4, true, "vr-excerpt-5-a-quoted.png")
    @Test fun excerpt5Unquoted() = shot(4, false, "vr-excerpt-5-b-unquoted.png")
    @Test fun excerpt4Quoted() = shot(3, true, "vr-excerpt-4-a-quoted.png")
    @Test fun excerpt4Unquoted() = shot(3, false, "vr-excerpt-4-b-unquoted.png")

    @After fun clearOverride() {
        DosePreviewOverride = null
        DoseExcerptQuoted = true
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.style = ThemeStyle.STANDARD
    }
}
