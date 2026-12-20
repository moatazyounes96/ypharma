package com.younes.pharmadex

/**
 * One place that turns what an Arabic keyboard produces into what the rest of the app expects.
 *
 * `Char.isDigit()` is true for ٠-٩ (Arabic-Indic) and ۰-۹ (extended Arabic-Indic), so a filter built
 * on it lets those through into places that only accept ASCII: a Supabase OTP verification, an E.164
 * phone number, and every `toIntOrNull()` / `toDoubleOrNull()` in the app. The decimal separators
 * ٫ (U+066B) and ، (U+060C) fail the same way.
 */
object Digits {
    fun ascii(raw: String): String {
        val out = StringBuilder(raw.length)
        for (ch in raw) {
            out.append(
                when (ch) {
                    in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
                    in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
                    '\u066B', '\u060C', ',' -> '.'
                    else -> ch
                }
            )
        }
        return out.toString()
    }

    /** ASCII digits only, for codes and phone numbers. */
    fun digitsOnly(raw: String): String = ascii(raw).filter { it in '0'..'9' }
}
