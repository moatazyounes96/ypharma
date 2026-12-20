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
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return text
    val cut = text.indexOf("(print:", ignoreCase = true)
    if (cut <= 0) return text
    val head = text.substring(0, cut).trim().trimEnd('(', '-', '–', ':', ',', ' ').trim()
    return head.ifEmpty { text }
}
