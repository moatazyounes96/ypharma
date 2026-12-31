package com.younes.pharmadex.ui.screens2

/**
 * True when a company name is initials rather than a word: GSK, MSD.
 *
 * The rule lives here, in one place, so the result card, the drug page, the dose cards and the
 * suggestion rows cannot drift apart about it. It is deliberately narrow, because a false positive
 * prints a Latin word on an Arabic screen: two to six characters, at least two letters, every letter
 * upper case, and nothing lower case in the string at all. "GSK Egypt" and "EVA Pharma" therefore
 * fail it and keep their translated name, while "GSK" passes and is printed as GSK in both
 * languages (his rule, 31 Dec 2026).
 *
 * A name that is one letter plus a digit ("3M") does not pass, because the rule asks for two
 * letters; widening it is a decision for him, not a silent change.
 */
internal fun looksLikeCompanyInitials(name: String): Boolean {
    val t = name.trim()
    if (t.length < 2 || t.length > 6) return false
    val letters = t.filter { it.isLetter() }
    if (letters.length < 2) return false
    if (t.any { it.isLowerCase() }) return false
    // A Latin-only rule: an Arabic name is never "initials" for this purpose.
    return letters.all { it in 'A'..'Z' || it in '\u00C0'..'\u024F' }
}

/**
 * The Latin name when it is initials, otherwise null so the caller keeps its own language pick.
 *
 * It takes the English name on purpose: that is the column the rule can be decided from, and the
 * Arabic column of the pack carries a transliteration for some initials companies ("جي إس كيه" for
 * GSK), which is exactly what this overrides.
 */
internal fun companyInitialsOf(companyEn: String?): String? =
    companyEn?.trim()?.takeIf { looksLikeCompanyInitials(it) }
