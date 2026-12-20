package com.younes.pharmadex.ui.screens2

import androidx.compose.ui.graphics.Color

/**
 * The grade a recorded interaction carries, reduced to the five the screen draws.
 *
 * Why this file exists: `interaction_text.severity` in the shipped file holds nine different strings
 * in two languages - متوسط · عالي · منخفض · غير محددة · moderate · major · minor · contraindicated ·
 * unknown - because the rows came from two sources with two writing languages. The screen used to
 * match English only, so 400,481 of the 489,569 live pairs (81.8%) fell through to a grey pill that
 * printed the raw Arabic word and never filled. Nothing in the data is wrong; the reading was.
 *
 * One function, both languages, five buckets. A value nobody has seen before is UNKNOWN, never a
 * quieter grade: an unreadable grade is not a mild one.
 */
internal enum class InteractionLevel(val rank: Int) {
    CONTRAINDICATED(4),
    MAJOR(3),
    MODERATE(2),
    MINOR(1),
    UNKNOWN(0),
    ;

    companion object {
        /** The five in the order the grid and the ring draw them. */
        val main: List<InteractionLevel> = listOf(CONTRAINDICATED, MAJOR, MODERATE, MINOR)

        fun of(raw: String?): InteractionLevel = when (raw?.trim()?.lowercase()) {
            "contraindicated", "مضاد استطباب", "مُضاد استطباب", "محظور" -> CONTRAINDICATED
            "major", "عالي", "عالية", "شديد" -> MAJOR
            "moderate", "متوسط", "متوسطة" -> MODERATE
            "minor", "منخفض", "خفيفة", "طفيف" -> MINOR
            else -> UNKNOWN
        }
    }
}

internal fun InteractionLevel.title(ar: Boolean): String = when (this) {
    InteractionLevel.CONTRAINDICATED -> if (ar) "مُضاد استطباب" else "Contraindicated"
    InteractionLevel.MAJOR -> if (ar) "خطورة عالية" else "Major"
    InteractionLevel.MODERATE -> if (ar) "متوسط" else "Moderate"
    InteractionLevel.MINOR -> if (ar) "خفيف" else "Minor"
    InteractionLevel.UNKNOWN -> if (ar) "غير محددة" else "Unknown"
}

/** The short second line under each grade, in the owner's words. */
internal fun InteractionLevel.hint(ar: Boolean): String = when (this) {
    InteractionLevel.CONTRAINDICATED -> if (ar) "لا يُجمعان" else "Do not combine"
    InteractionLevel.MAJOR -> if (ar) "تجنّب أو راقب" else "Avoid or monitor"
    InteractionLevel.MODERATE -> if (ar) "ضبط أو متابعة" else "Adjust or follow up"
    InteractionLevel.MINOR -> if (ar) "تأثير محدود" else "Limited effect"
    InteractionLevel.UNKNOWN -> if (ar) "مسجّل دون تصنيف شدة" else "Recorded, not graded"
}

/** The solid colour of a grade: the pill, the ring segment, the icon. */
internal fun InteractionLevel.tint(): Color = when (this) {
    InteractionLevel.CONTRAINDICATED -> Color(0xFFB91C1C)
    InteractionLevel.MAJOR -> Color(0xFFEA580C)
    InteractionLevel.MODERATE -> Color(0xFFD97706)
    InteractionLevel.MINOR -> Color(0xFF2563EB)
    InteractionLevel.UNKNOWN -> Color(0xFF64748B)
}

/** The two ends of the gradient the spec gives each grade's icon square. */
internal fun InteractionLevel.gradient(): List<Color> = when (this) {
    InteractionLevel.CONTRAINDICATED -> listOf(Color(0xFFDC2626), Color(0xFF991B1B))
    InteractionLevel.MAJOR -> listOf(Color(0xFFF97316), Color(0xFFC2410C))
    InteractionLevel.MODERATE -> listOf(Color(0xFFF59E0B), Color(0xFFB45309))
    InteractionLevel.MINOR -> listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
    InteractionLevel.UNKNOWN -> listOf(Color(0xFF64748B), Color(0xFF475569))
}

/** How many pairs fall in each grade, from the file's own words. */
internal fun countsByLevel(severities: Iterable<String>): Map<InteractionLevel, Int> {
    val out = HashMap<InteractionLevel, Int>()
    for (raw in severities) {
        val level = InteractionLevel.of(raw)
        out[level] = (out[level] ?: 0) + 1
    }
    return out
}

/** The most serious grade present, or null when there is nothing recorded. */
internal fun worstLevel(severities: Iterable<String>): InteractionLevel? =
    severities.map { InteractionLevel.of(it) }.maxByOrNull { it.rank }

/** Percent of a total, rounded down so a slice can never claim a whole it does not have. */
internal fun percentOf(part: Int, total: Int): Int = if (total <= 0) 0 else (part * 100) / total

/**
 * The number of hours a management sentence actually states, or null.
 *
 * The file has no spacing column at all: the interval lives in Arabic prose ("بساعتين على الأقل",
 * "بست ساعات أو بعده بست ساعات"). Of the 44,112 sentences that mention an hour, 32,422 use number
 * words and only 11 carry a digit, and 7,134 state two different intervals or a range ("من تلات
 * لأربع ساعات"). So this returns a number only when the sentence states exactly one interval, and
 * null for a range, for two different intervals, or for anything it does not recognise. The screen
 * shows the sentence itself underneath either way, so a null here costs a button and never a fact.
 */
internal fun statedSpacingHours(text: String?): Int? {
    if (text.isNullOrBlank()) return null
    val t = text.trim()

    // "من تلات لأربع ساعات" and its siblings: a range, so there is no single number to schedule.
    if (Regex("ل(ثلاث|تلات|أربع|اربع|خمس|ست|سبع|ثمان|تسع|عشر)\\s*ساع").containsMatchIn(t)) return null

    val values = LinkedHashSet<Int>()
    Regex("ساعتين|ساعتان").findAll(t).forEach { values.add(2) }
    Regex("ساعة واحدة|ساعه واحدة").findAll(t).forEach { values.add(1) }
    Regex("([0-9]+)\\s*ساع").findAll(t).forEach { m ->
        m.groupValues[1].toIntOrNull()?.let { values.add(it) }
    }
    val words = mapOf(
        "ثلاث" to 3, "تلات" to 3, "أربع" to 4, "اربع" to 4, "خمس" to 5,
        "ست" to 6, "سبع" to 7, "ثمان" to 8, "تسع" to 9, "عشر" to 10,
    )
    for ((word, n) in words) {
        Regex("(^|[^\\u0600-\\u06FF])" + word + "\\s*ساع").findAll(t).forEach { values.add(n) }
        Regex("ب" + word + "\\s*ساع").findAll(t).forEach { values.add(n) }
    }
    return if (values.size == 1) values.first() else null
}

/** The sentence a spacing number came from, cut to one readable line for the sheet. */
internal fun spacingSentence(text: String?): String? =
    text?.trim()?.takeIf { it.isNotEmpty() }?.let { if (it.length > 240) it.take(240) + "…" else it }
