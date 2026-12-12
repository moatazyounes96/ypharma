package com.younes.ypharma.ui.screens2

/**
 * The one door a number goes through on its way to a screen, and the place units are worded.
 *
 * Moa, 2026-12-11: the Arabic screen mixed Latin digits ("18 kg", "4.9 mL") with Arabic-Indic ones
 * ("٤٥٧ مجم/٥ مل") in the same view. The fix at the time converted every figure to Arabic-Indic. On
 * 2026-12-10 he had already said the opposite ("خلي كله 1235"), and on 2026-12-12 that became the
 * rule app-wide: numerals are Western in both languages. So [digits] keeps the seam and does not
 * convert, [unit] still words the unit for the language, and a screen that formats its own digits is
 * the bug this file exists to prevent.
 */
internal object ArNum {
    /**
     * Numerals are Western in both languages: Moa, 10 Dec 2026, "خلي كله 1235", confirmed app-wide on
     * 12 Dec. This used to convert ASCII digits to Arabic-Indic at every call site, which is why the
     * calculator printed ٤٥٧ مجم. It is kept as the one place a screen may pass a number through, so
     * no screen can introduce a second convention, and it now returns the text unchanged.
     */
    fun digits(text: String, arabic: Boolean): String = text

    /** The same, for a value that may be absent: null stays null, so a card draws no number at all. */
    fun digitsOrNull(text: String?, arabic: Boolean): String? = text?.let { digits(it, arabic) }

    /** A measurement unit as the Arabic screen words it. English keeps the label's own form. */
    fun unit(unit: String, arabic: Boolean): String {
        if (!arabic) return unit
        return when (unit.trim().lowercase()) {
            "kg" -> "كجم"
            "mg" -> "مجم"
            "ml" -> "مل"
            "g" -> "جم"
            "mcg", "µg" -> "ميكروجرام"
            "mg/kg/day" -> "مجم/كجم/يوم"
            "mg/kg" -> "مجم/كجم"
            "l" -> "لتر"
            "iu" -> "وحدة دولية"
            else -> unit
        }
    }
}
