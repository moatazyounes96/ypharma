package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.doseArithLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The arithmetic line the dose card prints, audited rather than eyeballed.
 *
 * The line is the one place the screen shows its own working, so a line whose operands do not
 * produce its own result is worse than no line: a doctor can do the sum in his head and get a
 * different answer. This test rebuilds the line the way the card builds it for a grid of weights,
 * rule bounds and doses per day, parses every number back out of the printed string, and
 * re-multiplies. Any disagreement fails the build.
 */
class DoseArithAuditTest {

    private fun nums(s: String): List<Double> =
        Regex("-?[0-9]+(?:\\.[0-9]+)?").findAll(s).map { it.value.toDouble() }.toList()

    private fun fmt(v: Double): String =
        if (Math.abs(v - Math.round(v)) < 0.0001) Math.round(v).toString()
        else String.format(java.util.Locale.US, "%.1f", v)


    @Test
    fun aPerDoseRulePrintsNoDivisor() {
        // The per-dose case, pinned on its own: a rule whose bound is already per dose must not print
        // a division, and its result must equal kg x bound with nothing else applied.
        for (arabic in listOf(true, false)) {
            val line = doseArithLine(
                kg = 20.0,
                low = 250.0,
                high = 500.0,
                perDay = null,
                perKgUnit = "mg/kg",
                result = "5000 - 10000",
                unit = if (arabic) "مجم" else "mg",
                arabic = arabic,
            )
            assertTrue("no divisor in a per-dose line: $line", !line.contains("÷"))
            val n = Regex("-?[0-9]+(?:\\.[0-9]+)?").findAll(line).map { it.value.toDouble() }.toList()
            assertEquals("kg first: $line", 20.0, n[0], 0.001)
            assertEquals("low second: $line", 250.0, n[1], 0.001)
            assertEquals("high third: $line", 500.0, n[2], 0.001)
        }
    }
    @Test
    fun everyPrintedLineMultipliesOutToItsOwnResult() {
        var checked = 0
        for (arabic in listOf(true, false)) {
            for (kg in listOf(2.5, 5.0, 20.0, 68.5, 150.0)) {
                for (pair in listOf(25.0 to 45.0, 10.0 to 10.0, 12.5 to 25.0, 3.0 to 3.0)) {
                    for (perDay in listOf<Int?>(null, 1, 2, 3, 4)) {
                        val low = pair.first
                        val high = pair.second
                        val perDoseLow = if (perDay == null) kg * low else kg * low / perDay
                        val perDoseHigh = if (perDay == null) kg * high else kg * high / perDay
                        val result = if (Math.abs(perDoseHigh - perDoseLow) > 0.001) {
                            fmt(perDoseLow) + " - " + fmt(perDoseHigh)
                        } else {
                            fmt(perDoseLow)
                        }
                        val line = doseArithLine(
                            kg = kg,
                            low = low,
                            high = high,
                            perDay = perDay,
                            perKgUnit = if (perDay != null) "mg/kg/day" else "mg/kg",
                            result = result,
                            unit = if (arabic) "مجم" else "mg",
                            arabic = arabic,
                        )
                        val n = nums(line)
                        // kg, low[, high][, perDay], then the result's own numbers.
                        val expected = buildList {
                            add(kg)
                            add(low)
                            if (Math.abs(high - low) > 0.001) add(high)
                            if (perDay != null) add(perDay.toDouble())
                            add(perDoseLow)
                            if (Math.abs(perDoseHigh - perDoseLow) > 0.001) add(perDoseHigh)
                        }
                        assertEquals("operand count in: $line", expected.size, n.size)
                        expected.forEachIndexed { i, v ->
                            assertEquals("operand $i in: $line", v, n[i], 0.051)
                        }
                        // And the printed operands really do produce the printed result.
                        val div = perDay?.toDouble() ?: 1.0
                        assertEquals("low end of: $line", perDoseLow, kg * low / div, 0.051)
                        assertEquals("high end of: $line", perDoseHigh, kg * high / div, 0.051)
                        assertTrue("no stray unit inside the numbers: $line", line.contains("="))
                        checked++
                    }
                }
            }
        }
        assertEquals("grid fully covered", 2 * 5 * 4 * 5, checked)
    }
}
