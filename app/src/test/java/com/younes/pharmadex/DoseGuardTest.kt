package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Guards 4 and 5 and the concentration guard, replayed with the real rows of the doses pack that
 * made them necessary (25 Dec 2026). A guard that fires returns its reason and the card shows the
 * source text; it never falls back to another rule, so the reason is part of the contract.
 */
class DoseGuardTest {

    private fun refusal(
        period: String?, dpd: Double?, interval: Double?, dose: String?, freq: String?, min: Double?,
    ) = DoseEngine.guardRefusal(period, dpd, interval, dose, freq, min)

    @Test
    fun `a rule with no repetition at all is refused`() {
        // PD-DOSE-05625 as the pack stores it: 30 mL, no period, no interval.
        assertEquals(
            "no_frequency",
            refusal(period = null, dpd = null, interval = null, dose = "Not recommended", freq = null, min = 30.0),
        )
    }

    @Test
    fun `a daily total stored as one amount is refused`() {
        // PD-DOSE-33408: "daily dose 33-70 mg" stored as a single dose.
        assertEquals(
            "daily_total_as_single_dose",
            refusal(
                period = "single_dose", dpd = 1.0, interval = null,
                dose = "Dry extract (DER 4-8:1): daily dose 33-70 mg (single dose 11-33 mg, two to three times daily)",
                freq = null, min = 33.0,
            ),
        )
        // PD-DOSE-10863: a per-kg daily total held as a per-dose amount.
        assertEquals(
            "daily_total_as_single_dose",
            refusal(
                period = "per_dose", dpd = 2.0, interval = 6.0,
                dose = "Initial dose: 0.14 to 2 mg/kg/day OR 4 to 60 mg/m2/day", freq = "divided 2 to 4 times a day",
                min = 0.14,
            ),
        )
    }

    @Test
    fun `a concentration is not a dose`() {
        // PD-CDOSE-03367: the 3,300 is units per gram of cream.
        assertEquals(
            "concentration_not_a_dose",
            refusal(
                period = "per_dose", dpd = 4.0, interval = 6.0,
                dose = "apply a thin film of cream (neomycin sulphate 3,300 units/g + bacitracin zinc 250 units/g)",
                freq = "once to four times daily", min = 3300.0,
            ),
        )
    }

    @Test
    fun `a rule the engine can compute is not refused`() {
        // PD-DOSE-18604: 3 mg/kg/day in 3 divided doses. The engine divides by the repetition, so
        // this one keeps its number - the guard must not take it away.
        assertNull(
            refusal(
                period = "per_day", dpd = 3.0, interval = 8.0,
                dose = "AHA suspected Bartonella endocarditis: 3 mg/kg IM or IV per day, given in 3 equally divided doses",
                freq = "3 divided doses/day", min = 3.0,
            ),
        )
        // PD-CDOSE-02138: 5-10 mL per dose after meals, a real per-mL dose the 280 detector must
        // never catch either.
        assertNull(
            refusal(
                period = "per_dose", dpd = 4.0, interval = 6.0,
                dose = "renal insufficiency: caution if a highly restricted salt diet is necessary (5-10 ml after meals and at bedtime)",
                freq = "after meals and at bedtime", min = 5.0,
            ),
        )
    }

    @Test
    fun `flexible timing is never refused`() {
        assertNull(refusal(period = "as_needed", dpd = null, interval = null, dose = "1-2 tablets after symptoms appear", freq = null, min = 1.0))
        assertNull(refusal(period = "continuous", dpd = null, interval = null, dose = "titrate", freq = null, min = 1.0))
    }
}
