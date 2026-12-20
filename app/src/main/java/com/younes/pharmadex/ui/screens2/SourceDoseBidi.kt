package com.younes.pharmadex.ui.screens2

// A Latin phrase may contain a comparison sign, a number, parentheses, a URL, or slash units.
// Exclude the middle dot used to separate fields, and any existing Unicode direction controls.
private val sourceDoseLatinRun = Regex("[\u2066-\u2068][^\u2066-\u2069]*\u2069|[\\x20-\\x7E\\u00A0µμ×÷≤≥±–−]+")
private val sourceDoseLatinLetter = Regex("[A-Za-zµμ]")

/** Display-only isolation in RTL labels. Whitespace, punctuation and original field data are kept. */
internal fun sourceDoseRtlLabel(text: String, arabic: Boolean): String {
    if (!arabic || text.isEmpty()) return text
    val whole = text.trim()
    if (whole.isEmpty()) return text
    return sourceDoseLatinRun.replace(text) { match ->
        val value = match.value
        if (value.first() in '⁦'..'⁨') return@replace value
        var start = value.indexOfFirst { !it.isWhitespace() }
        if (start < 0) return@replace value
        var end = value.indexOfLast { !it.isWhitespace() } + 1
        val latinOnly = value.trim() == whole
        if (!latinOnly) {
            while (start < end && value[start] in ",;:!?") start++
            while (start < end && value[end - 1] in ",;:!? .") end--
            // A matching ASCII pair belongs inside the isolate. A bracket spanning Arabic and
            // Latin belongs to the surrounding paragraph, not to one side of the switch.
            val part = value.substring(start, end)
            if (part.startsWith('(') && part.count { it == '(' } > part.count { it == ')' }) start++
            if (start < end && part.endsWith(')') && part.count { it == ')' } > part.count { it == '(' }) end--
        }
        val run = value.substring(start, end)
        if (!sourceDoseLatinLetter.containsMatchIn(run)) value
        else value.substring(0, start) + "\u2066" + run + "\u2069" + value.substring(end)
    }
}

/** Keep each field independent so two Latin labels cannot reorder as one run across the separator. */
internal fun sourceDoseMetadata(fields: List<String>, arabic: Boolean): String =
    fields.filter { it.isNotBlank() }.joinToString(" · ") { sourceDoseRtlLabel(it, arabic) }

// A quantity and its Latin slash unit are one visual token, not two tokens.
private const val sourceDoseNumber = "[0-9]+(?:[.,][0-9]+)?"
private val slashDoseUnit = Regex(
    "(?i)(?<![A-Za-z0-9])(?:($sourceDoseNumber(?:[–−-]$sourceDoseNumber)?)([ \u00A0]+))?" +
        "((?:mcg|µg|μg|mg|kg|g|ml|l|mmol|meq|iu|units?)(?:/[A-Za-zµμ0-9²]+)+)(?![A-Za-z])",
)
internal fun sourceDoseUnbrokenUnits(text: String): String = slashDoseUnit.replace(text) { match ->
    val (amount, separator, unit) = match.destructured
    val unbrokenUnit = unit.replace("/", "\u2060/\u2060")
    amount + separator.replace(' ', '\u00A0') + unbrokenUnit
}

/** Apply the isolate before adding no-wrap characters so the quantity stays in the same run. */
internal fun sourceDoseCellDisplay(text: String, arabic: Boolean): String =
    sourceDoseUnbrokenUnits(sourceDoseRtlLabel(text, arabic))
