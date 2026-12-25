package com.younes.pharmadex.ui.screens2

/**
 * The one strength string that is not a strength.
 *
 * «غير محدد» is the owner's own Arabic text for "not specified", and 3,021 human-medicine rows carry
 * it in their strength column. It is true, and it stays in the pack: the screen simply does not draw
 * it, exactly as it does not draw a null. Nothing here blanks or translates the data.
 */
internal const val NOT_SPECIFIED_STRENGTH = "غير محدد"

/** True for a strength value the screen must not draw. Null and blank are handled by the callers. */
internal fun isPlaceholderStrength(value: String?): Boolean =
    value?.trim() == NOT_SPECIFIED_STRENGTH

/**
 * The strength line without the publisher's own label around it.
 *
 * 556 catalogue rows store the strength as a sentence the importer glued together:
 * "PARACETAMOL 500.000 mg ; | Strength المعلن: 500.000 mg". Printed raw it reads twice, with a
 * stray pipe and an English label in the Arabic line (his screenshot, 25 Dec 2026). The segments
 * that are only that label leave here, the surviving figure loses a zero decimal tail, and nothing
 * else about the row changes - this is the written form, never the value.
 */
internal fun cleanStrengthLine(raw: String?): String? {
    val text = raw.orEmpty()
    if (text.isBlank()) return null
    val segments = text.split(';').map { it.trim() }.filter { it.isNotBlank() }
    val labelOnly = Regex("(?i)(strength|المعلن)")
    val kept = segments.filterNot { seg ->
        seg.startsWith("|") || labelOnly.containsMatchIn(seg)
    }
    var out = (if (kept.isNotEmpty()) kept.joinToString(" ; ") else text).trim()
    out = out.replace(Regex("(\\d+)\\.0+(?![0-9])"), "$1")
    return out.takeIf { it.isNotBlank() }
}

/**
 * The same token with the substance name in front of the amount dropped: "500 mg", "156 mg / 5 ml".
 *
 * The ingredient card already prints the name on its own line, and the hero badge sits beside the
 * trade name, so a chip that repeats "PARACETAMOL" beside it says the same thing twice.
 */
internal fun strengthAmount(token: String?): String? {
    val t = token?.trim().orEmpty()
    if (t.isEmpty()) return null
    val lead = Regex("^[^0-9]*?(?=\\d)").find(t) ?: return t
    val rest = t.substring(lead.range.last + 1).trim()
    return rest.ifBlank { t }
}
