package com.younes.ypharma.data

/**
 * The size of a pack, out of the pack description the catalogue prints.
 *
 * The descriptions read like "بارامول 500 مجم 20 قرص" or "بارامول شراب 125 مل": the name and the
 * strength come first and the size is the last number with a unit after it. This takes that last
 * number and unit and leaves the rest, which is what the search card shows beside the dosage form.
 *
 * It never invents one: a description with no number and unit returns null, and the card says the
 * size is not recorded instead of showing a zero (owner, 16 Dec 2026).
 */
object PackSize {

    private val UNITS = listOf(
        "أقراص", "قرص", "كبسولات", "كبسولة", "لبوس", "أكياس", "كيس", "قطعة", "قطع",
        "مل", "مجم", "جرام", "جم", "لتر",
        "tablets", "tablet", "capsules", "capsule", "suppositories", "sachets", "sachet",
        "ml", "g", "l",
    )

    private val PATTERN = Regex(
        "(\\d+(?:[.,]\\d+)?)\\s*(" + UNITS.joinToString("|") { Regex.escape(it) } + ")\\b",
        RegexOption.IGNORE_CASE,
    )

    /** "بارامول 500 مجم 20 قرص" -> "20 قرص". Null when the description carries no size. */
    fun of(description: String?): String? {
        val d = description?.trim().orEmpty()
        if (d.isEmpty()) return null
        val last = PATTERN.findAll(d).lastOrNull() ?: return null
        val number = last.groupValues[1].replace(',', '.')
        val unit = last.groupValues[2]
        // A strength like "500 مجم" is not a pack size: drop anything under one unit of measure only
        // when the unit is a strength unit, because "500 mg" is what the strength pill already says.
        if (unit in setOf("مجم", "جم", "جرام", "g")) return null
        return "$number $unit"
    }
}
