package com.younes.ypharma.ui.screens2

/**
 * Moa, 2026-12-11: the Arabic screen mixed Latin digits ("18 kg", "4.9 mL", "4 محفوظة", "108.00 ج.م")
 * with Arabic-Indic digits ("٤٥٧ مجم/٥ مل") in the same view. Every number and unit the Arabic UI draws
 * now goes through here: Arabic-Indic digits, the Arabic percent sign, and the unit as an Arabic word.
 * English is untouched. The decimal point stays a point, which is what the catalogue's own Arabic
 * strength text already prints, so a number never changes shape between two lines of the same card.
 */
internal object ArNum {
    private const val AR = "٠١٢٣٤٥٦٧٨٩"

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
