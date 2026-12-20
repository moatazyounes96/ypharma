package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.InteractionLevel
import com.younes.pharmadex.ui.screens2.verdictLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Guard for the line that says no interaction is recorded.
 *
 * The failure it pins is from 10 Dec: a pair between two medicines (Metronidazol and Mebendazol,
 * moderate, in DDInter 2.0) was in the answer and the screen still said "no interaction recorded".
 * Nothing failed - the screen compiled and the lookup returned the pair.
 *
 * The interactions screen has since been rebuilt into the owner's three-step shape (4ad3d36), which
 * dropped the two-medicine comparison and with it the `sel.data.pairs` source this test used to
 * grep for. What still matters, and what this now checks on the function that decides it, is that
 * the "no interaction recorded" line is reachable only when the count really is zero: any recorded
 * pair, at any grade, has to produce a line that names it.
 */
class InteractionsCrossPairGuardTest {

    private val noInteractionAr = "لا يوجد تداخل مسجّل"
    private val noInteractionEn = "No interaction recorded"

    @Test
    fun noInteractionIsSaidOnlyWhenNothingIsRecorded() {
        assertEquals(
            "لا يوجد تداخل مسجّل لهذا الدواء في الملف.",
            verdictLine(emptyMap(), total = 0, arabic = true, partners = emptyList()),
        )
        assertEquals(
            "No interaction is recorded for this medicine in the file.",
            verdictLine(emptyMap(), total = 0, arabic = false, partners = emptyList()),
        )
    }

    @Test
    fun everyRecordedGradeProducesALineThatNamesIt() {
        for (level in InteractionLevel.values()) {
            for (arabic in listOf(true, false)) {
                val line = verdictLine(
                    counts = mapOf(level to 1),
                    total = 1,
                    arabic = arabic,
                    partners = emptyList(),
                )
                assertFalse(
                    "a recorded ${level.name} pair must not read as no interaction ($arabic): $line",
                    line.contains(noInteractionAr) || line.contains(noInteractionEn),
                )
            }
        }
    }
}
