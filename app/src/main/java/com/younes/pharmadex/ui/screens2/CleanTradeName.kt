package com.younes.pharmadex.ui.screens2

/**
 * A trade name as it should read on a screen.
 *
 * The catalogue's name column carries extractor debris: two products end in an instruction to a
 * typesetter rather than in a name - `Melanoxidil 2% (print: "Melanoxidil 2% W/V Topical solution"` -
 * and the app printed it verbatim in the suggestion list (frame 19-state-print-junk, 14 Dec 2026).
 *
 * This drops a trailing "(print: ..." note at the last point before the name is drawn. It changes
 * nothing in the catalogue: repairing the data is a separate job with its own backup, and a screen is
 * not the place to guess what the missing rest of a name was. A name that is nothing but the note is
 * returned unchanged, because an empty title is worse than a strange one.
 */
internal fun cleanTradeName(raw: String?): String {
    // Entities first: a name is cleaned for display, and `&amp;Honey` is not a name (21 Dec 2026).
    val text = decodeEntities(raw).trim()
    if (text.isEmpty()) return text
    val cut = text.indexOf("(print:", ignoreCase = true)
    if (cut <= 0) return text
    val head = text.substring(0, cut).trim().trimEnd('(', '-', '–', ':', ',', ' ').trim()
    return head.ifEmpty { text }
}

/**
 * The name with any HTML entity decoded, because the catalogue stores a few of them raw.
 *
 * The Storage list printed `&amp;Honey Melty Moist Repair Oil 3.0` and its siblings, and the same
 * names travel through search and the drug page (user crawl, 21 Dec 2026). The column holds some of
 * them double-encoded, so one pass is not enough: this repeats until the text stops changing, up to
 * four passes, and never touches a name without an `&`.
 *
 * Only the entities that appear in product names are handled, plus numeric ones; anything else is
 * left exactly as it is, because a name this app does not understand is better printed than eaten.
 */
internal fun decodeEntities(raw: String?): String {
    val text = raw ?: return ""
    if (text.indexOf('&') < 0) return text
    var current = text
    repeat(4) {
        val next = decodeEntitiesOnce(current)
        if (next == current) return current
        current = next
    }
    return current
}

private fun decodeEntitiesOnce(text: String): String {
    if (text.indexOf('&') < 0) return text
    val out = StringBuilder(text.length)
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c != '&') { out.append(c); i++; continue }
        val end = text.indexOf(';', i + 1)
        if (end < 0 || end - i > 10) { out.append(c); i++; continue }
        val body = text.substring(i + 1, end)
        val decoded = when {
            body.equals("amp", true) -> "&"
            body.equals("lt", true) -> "<"
            body.equals("gt", true) -> ">"
            body.equals("quot", true) -> "\""
            body.equals("apos", true) -> "'"
            body.equals("nbsp", true) -> "\u00A0"
            body.startsWith("#x", true) -> body.drop(2).toIntOrNull(16)?.let { codePoint(it) }
            body.startsWith("#") -> body.drop(1).toIntOrNull()?.let { codePoint(it) }
            else -> null
        }
        if (decoded == null) { out.append(c); i++; continue }
        out.append(decoded)
        i = end + 1
    }
    return out.toString()
}

private fun codePoint(value: Int): String? = try {
    if (value in 1..0x10FFFF) String(Character.toChars(value)) else null
} catch (_: IllegalArgumentException) {
    null
}
