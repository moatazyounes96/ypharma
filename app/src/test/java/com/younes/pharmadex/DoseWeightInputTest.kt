package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.parseWeightKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The typed weight field must mean exactly what the slider means, or the dose is wrong.
 *
 * The slider is bounded 5..45 kg by construction, so a value outside that range cannot come from it.
 * A text field can produce anything, and this parser is the only place a typed weight becomes a
 * number that reaches the per-kg rules. Each case below is one the parent can actually type: a blank
 * field, both decimal separators, an Arabic keyboard's own digits, and the two ends of the range
 * plus a value far outside it.
 */
class DoseWeightInputTest {

    @Test fun acceptsTheRangeEndsAndBothDecimalSeparators() {
        assertEquals(5.0, parseWeightKg("5")!!, 0.0)
        assertEquals(45.0, parseWeightKg("45")!!, 0.0)
        assertEquals(12.5, parseWeightKg("12.5")!!, 0.0)
        assertEquals(12.5, parseWeightKg("12,5")!!, 0.0)
        assertEquals(18.0, parseWeightKg(" 18 ")!!, 0.0)
    }

    @Test fun readsArabicIndicDigitsAsTheNumberAParentTyped() {
        assertEquals(18.0, parseWeightKg("\u0661\u0668")!!, 0.0)
        assertEquals(12.5, parseWeightKg("\u0661\u0662\u066B\u0665")!!, 0.0)
    }

    @Test fun rejectsWhatTheSliderCannotProduce() {
        assertNull("blank is not a weight", parseWeightKg(""))
        assertNull("whitespace is not a weight", parseWeightKg("   "))
        assertNull("0 kg is below the range", parseWeightKg("0"))
        assertNull("4.9 kg is below the range", parseWeightKg("4.9"))
        assertNull("45.1 kg is above the range", parseWeightKg("45.1"))
        assertNull("700 kg is the value that started this", parseWeightKg("700"))
        assertNull("text is not a weight", parseWeightKg("abc"))
        assertNull("a lone separator is not a weight", parseWeightKg(","))
    }

    @Test fun theSameStringNeverMeansTwoThings() {
        // The one property that matters: whatever the parser returns is a value the slider could
        // have produced, so the two inputs cannot disagree about the number the rules receive.
        listOf("5", "5,0", "17.3", "45", "\u0664\u0665", "700", "0", "", "x").forEach { raw ->
            val v = parseWeightKg(raw)
            if (v != null) {
                assert(v in 5.0..45.0) { "$raw parsed to $v, outside the slider's own range" }
            }
        }
    }
}
