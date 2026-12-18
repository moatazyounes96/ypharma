package com.younes.pharmadex.data

/**
 * The one written form a strength is allowed to take, applied in the order below.
 *
 * GENERATED from /workspace/pharmadex-state/strength-standard/rules.py by emit_kotlin.py, the same
 * ordered table the review workbook is built from, so the form the owner approves in the sheet is
 * the form this file applies. Do not hand-edit: change the table and regenerate.
 *
 * Numerals stay Western (the owner's rule of 10 Dec 2026). Units are Arabic, the slash is tight,
 * the percent sign is attached, a full stop never ends a strength, and a token that is only a
 * volume is the pack size, not a strength.
 */
object StrengthStandard {

    private data class Rule(val pattern: Regex, val replacement: String)

    private val rules: List<Rule> = listOf(
        // no full stop at the end
        Rule(Regex("\\s*\\.\\s*$", RegexOption.IGNORE_CASE), ""),
        // middle dot is a separator: +
        Rule(Regex("\\s*·\\s*", RegexOption.IGNORE_CASE), " + "),
        // semicolon is a separator: +
        Rule(Regex("\\s*;\\s*", RegexOption.IGNORE_CASE), " + "),
        // per litre -> لكل لتر
        Rule(Regex("(?i)\\s*per\\s+lit(?:re|er)\\b", RegexOption.IGNORE_CASE), " لكل لتر"),
        // per ml -> لكل مل
        Rule(Regex("(?i)\\s*per\\s+ml\\b", RegexOption.IGNORE_CASE), " لكل مل"),
        // per dose -> لكل جرعة
        Rule(Regex("(?i)\\s*per\\s+dose\\b", RegexOption.IGNORE_CASE), " لكل جرعة"),
        // IU -> وحدة دولية
        Rule(Regex("(?i)(?<![a-z])(international\\s+units?|i\\.?u\\.?)(?![a-z])", RegexOption.IGNORE_CASE), "وحدة دولية"),
        // mcg
        Rule(Regex("(?i)(?<![a-z])mcg(?![a-z])", RegexOption.IGNORE_CASE), "ميكروجرام"),
        // µg
        Rule(Regex("(?i)(?<![a-z])µg(?![a-z])", RegexOption.IGNORE_CASE), "ميكروجرام"),
        // mg
        Rule(Regex("(?i)(?<![a-z])mg(?![a-z])", RegexOption.IGNORE_CASE), "مجم"),
        // gm
        Rule(Regex("(?i)(?<![a-z])gm(?![a-z])", RegexOption.IGNORE_CASE), "جم"),
        // kg
        Rule(Regex("(?i)(?<![a-z])kg(?![a-z])", RegexOption.IGNORE_CASE), "كجم"),
        // ml
        Rule(Regex("(?i)(?<![a-z])ml(?![a-z])", RegexOption.IGNORE_CASE), "مل"),
        // l
        Rule(Regex("(?i)(?<![a-z])l(?![a-z])", RegexOption.IGNORE_CASE), "لتر"),
        // g
        Rule(Regex("(?i)(?<![a-z])g(?![a-z])", RegexOption.IGNORE_CASE), "جم"),
        // slash tight
        Rule(Regex("\\s*/\\s*", RegexOption.IGNORE_CASE), "/"),
        // percent sign attached
        Rule(Regex("(\\d)\\s*%", RegexOption.IGNORE_CASE), "\\1٪"),
        // one space between number and unit
        Rule(Regex("(\\d)\\s*(مجم|جم|كجم|مل|لتر|ميكروجرام|وحدة دولية|مكافئ|مليمول)", RegexOption.IGNORE_CASE), "\\1 \\2"),
        // collapse spaces
        Rule(Regex("\\s+", RegexOption.IGNORE_CASE), " "),
    )

    private val bareVolume = Regex("^\\d+(?:[.,]\\d+)?\\s*(?:مل|لتر)$")

    /** The canonical written form of one strength string. */
    fun canonical(raw: String?): String? {
        val input = raw?.trim().orEmpty()
        if (input.isEmpty()) return null
        var t = input
        for (r in rules) t = r.pattern.replace(t, r.replacement)
        val parts = t.split('+').map { it.trim() }.filter { it.isNotEmpty() && !bareVolume.matches(it) }
        return parts.joinToString(" + ").takeIf { it.isNotEmpty() } ?: t.trim()
    }
}
