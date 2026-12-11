package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Does the Availability line fit its card?
 *
 * The tile's subtitle is 11sp SemiBold in a card that is (390dp screen - 2x16dp screen padding -
 * 10dp gap) / 2 = 174dp wide, minus the card's own 16dp padding on each side: 142dp of content.
 * The text is allowed two lines with an ellipsis, and main's rule (11 Dec 2026) is a margin of at
 * least 8dp, or a fix - a line that is merely tight is one font-scale step away from an ellipsis.
 *
 * Measured with the real text measurer at font scale 1.0 and 1.3, for every state in both
 * languages, and printed so the numbers can be quoted rather than eyeballed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class AvailabilityFitTest {
    @get:Rule val rule = createComposeRule()

    private val contentDp = 142f

    private val strings = listOf(
        "en-in-stock-both" to "2 pharmacies,\n1 warehouse",
        "en-in-stock-shops" to "In stock at 2 pharmacies",
        "en-in-stock-warehouses" to "In stock at 1 warehouse",
        "en-not-found" to "Not found in checked pharmacies",
        "en-not-in-stock" to "Not in stock at checked pharmacies",
        "en-checking" to "Checking pharmacies…",
        "en-failed" to "Couldn't check now",
        "ar-in-stock-both" to "٢ صيدلية و١ مخزن",
        "ar-in-stock-shops" to "متوفر في ٢ صيدلية",
        "ar-in-stock-warehouses" to "متوفر في ١ مخزن",
        "ar-not-found" to "ملقاهوش في الصيدليات المفحوصة",
        "ar-checking" to "بيفحص الصيدليات…",
        "ar-failed" to "تعذر الفحص دلوقتي",
    )

    @Test fun marginsAtBothFontScales() {
        var measurer: TextMeasurer? = null
        rule.setContent {
            measurer = rememberTextMeasurer()
        }
        rule.waitForIdle()
        val m = requireNotNull(measurer)

        var worst = Float.MAX_VALUE
        for (scale in listOf(1.0f, 1.3f)) {
            val density = Density(density = 1f, fontScale = scale)
            val maxWidthPx = with(density) { contentDp.dp.roundToPx() }
            for ((name, text) in strings) {
                val layout = m.measure(
                    text = AnnotatedString(text),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    constraints = Constraints(maxWidth = maxWidthPx),
                    maxLines = 2,
                    density = density,
                )
                // The widest line actually laid out. maxIntrinsicWidth is the unwrapped width, so it
                // reads as a negative margin on any string that wraps, which says nothing.
                var widestPx = 0f
                for (i in 0 until layout.lineCount) {
                    widestPx = maxOf(widestPx, layout.multiParagraph.getLineWidth(i))
                }
                val marginDp = (maxWidthPx - widestPx) / density.density
                println(
                    "FIT state=$name scale=$scale lines=${layout.lineCount} " +
                        "overflow=${layout.hasVisualOverflow} marginDp=${"%.1f".format(marginDp)}"
                )
                if (marginDp < worst) worst = marginDp
                assertTrue("$name at scale $scale overflows its card", !layout.hasVisualOverflow)
            }
        }
        println("FIT worst margin dp = ${"%.1f".format(worst)}")
        assertTrue("worst margin ${worst}dp is under 8dp", worst >= 8f)
    }
}
