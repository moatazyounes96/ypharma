package com.younes.ypharma

import com.younes.ypharma.data.DoseRule

/**
 * A fixture's dose basis has to agree with the wording of its own source quote.
 *
 * The dose-screen cell in the 144-frame sweep declared `doseBasis = "per_dose"` while its
 * `sourceQuote` read "The usual dose is 25 mg/kg/day in two divided doses". The app divides by the
 * dose count only when the basis is `per_day`, so that fixture drew 18 x 25 = 450 mg as a single
 * dose, and the frame looked exactly like a calculator that had forgotten to divide. A reader and I
 * both took it for a doubled dose in the app; only reading the fixture showed otherwise.
 *
 * A fixture that contradicts its own citation is worse than no fixture: it renders a plausible screen
 * that proves the opposite of the rule it claims to test.
 */
object DoseFixtureCheck {

    /** "per day", "mg/kg/day", "daily" describe a per-day quantity. "Divided doses" alone does not. */
    fun quoteStatesPerDay(quote: String?): Boolean {
        val q = quote?.lowercase() ?: return false
        return q.contains("/day") || q.contains("per day") || q.contains("daily")
    }

    fun check(rule: DoseRule, name: String) {
        if (quoteStatesPerDay(rule.sourceQuote) && !rule.isPerDay) {
            throw AssertionError(
                "$name declares doseBasis=\"${rule.doseBasis}\" but its source quote states a per-day " +
                    "quantity: \"${rule.sourceQuote}\". The app does not divide a per-dose rule, so this " +
                    "fixture draws the daily total as a single dose.",
            )
        }
        if (rule.isPerDay && rule.sourceQuote?.lowercase()?.contains("per dose") == true) {
            throw AssertionError(
                "$name declares doseBasis=\"per_day\" but its source quote states a per-dose quantity: " +
                    "\"${rule.sourceQuote}\".",
            )
        }
    }
}
