package com.younes.pharmadex.data

/** One row of the offline country table: ISO code, names, dial code and the allowed national-number length. */
data class Country(
    val iso: String,
    val nameEn: String,
    val nameAr: String,
    val dial: String,
    val minLen: Int,
    val maxLen: Int
)

/**
 * Small built-in country / dial-code / length table for the sign-up phone field. No library and no
 * network. Lengths are the digits AFTER the country code, without the leading trunk 0, so 01012345678
 * and 1012345678 are both read as 1012345678. The check is a length check, not a carrier lookup.
 */
object Countries {
    val all: List<Country> = listOf(
        Country("EG", "Egypt", "مصر", "20", 9, 10),
        Country("SA", "Saudi Arabia", "السعودية", "966", 8, 9),
        Country("AE", "United Arab Emirates", "الإمارات", "971", 8, 9),
        Country("KW", "Kuwait", "الكويت", "965", 8, 8),
        Country("QA", "Qatar", "قطر", "974", 8, 8),
        Country("BH", "Bahrain", "البحرين", "973", 8, 8),
        Country("OM", "Oman", "عُمان", "968", 8, 8),
        Country("JO", "Jordan", "الأردن", "962", 8, 9),
        Country("LB", "Lebanon", "لبنان", "961", 7, 8),
        Country("SY", "Syria", "سوريا", "963", 8, 9),
        Country("IQ", "Iraq", "العراق", "964", 9, 10),
        Country("PS", "Palestine", "فلسطين", "970", 8, 9),
        Country("YE", "Yemen", "اليمن", "967", 7, 9),
        Country("LY", "Libya", "ليبيا", "218", 9, 10),
        Country("SD", "Sudan", "السودان", "249", 9, 9),
        Country("TN", "Tunisia", "تونس", "216", 8, 8),
        Country("DZ", "Algeria", "الجزائر", "213", 8, 9),
        Country("MA", "Morocco", "المغرب", "212", 9, 9),
        Country("MR", "Mauritania", "موريتانيا", "222", 8, 8),
        Country("TR", "Turkey", "تركيا", "90", 10, 10),
        Country("US", "United States / Canada", "الولايات المتحدة / كندا", "1", 10, 10),
        Country("GB", "United Kingdom", "المملكة المتحدة", "44", 9, 10),
        Country("DE", "Germany", "ألمانيا", "49", 10, 11),
        Country("FR", "France", "فرنسا", "33", 9, 9),
        Country("IT", "Italy", "إيطاليا", "39", 9, 10),
        Country("ES", "Spain", "إسبانيا", "34", 9, 9),
        Country("IN", "India", "الهند", "91", 10, 10),
        Country("PK", "Pakistan", "باكستان", "92", 9, 10)
    )

    val default: Country = all.first()

    /** Digits after the country code, without the leading trunk zero(s). */
    fun national(digits: String): String = com.younes.pharmadex.Digits.digitsOnly(digits).trimStart('0')

    fun isValid(c: Country, digits: String): Boolean = national(digits).length in c.minLen..c.maxLen

    /** +<dial><national>, e.g. +201012345678. */
    fun e164(c: Country, digits: String): String = "+" + c.dial + national(digits)

    fun lengthHint(c: Country): String = if (c.minLen == c.maxLen) "${c.minLen}" else "${c.minLen}-${c.maxLen}"
}

/** The locked title in front of a pharmacist's or doctor's name: "د." in Arabic, "Dr." in English. */
object NameTitle {
    const val AR = "د."
    const val EN = "Dr."

    private val PREFIXES = listOf("د.", "Dr.", "Dr", "د")

    /**
     * The name to show for a member: the Arabic name when the UI is Arabic and the payload carries one,
     * the English name otherwise. Both come from the server (profiles.first_name_ar / first_name).
     */
    fun pick(arabic: Boolean, o: org.json.JSONObject, key: String = "first_name"): String {
        if (arabic) {
            val a = o.optString(key + "_ar")
            if (a.isNotBlank() && a != "null") return a
        }
        val e = o.optString(key)
        return if (e == "null") "" else e
    }

    /** Drops every leading title (any case, repeated like "dr.dr."), so the fixed prefix is never doubled. */
    fun strip(s: String): String {
        var t = s.trimStart()
        var changed = true
        while (changed) {
            changed = false
            for (p in PREFIXES) {
                if (t.startsWith(p, ignoreCase = true)) {
                    val rest = t.substring(p.length)
                    // "Dr" / "د" alone only count as a title when followed by a dot or a space, never inside a name.
                    val ok = p.endsWith(".") || rest.isEmpty() || rest[0] == ' ' || rest[0] == '.'
                    if (ok) { t = rest.trimStart(' ', '.').trimStart(); changed = true; break }
                }
            }
        }
        return t
    }
}
