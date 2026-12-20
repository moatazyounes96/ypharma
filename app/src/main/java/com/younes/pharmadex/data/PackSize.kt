package com.younes.pharmadex.data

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
        // Bare-alef spellings are as common as the hamza ones in this catalogue ("20 اقراص",
        // "5 اكياس"); without them a real count was dropped (1279).
        "أقراص", "اقراص", "قرص", "كبسولات", "كبسولة", "لبوس", "أكياس", "اكياس", "كيس", "قطعة", "قطع",
        "مل", "مجم", "جرام", "جم", "لتر",
        "tablets", "tablet", "capsules", "capsule", "suppositories", "sachets", "sachet",
        "ml", "g", "l",
    )

    private val PATTERN = Regex(
        "(\\d+(?:[.,]\\d+)?)\\s*(" + UNITS.joinToString("|") { Regex.escape(it) } + ")\\b",
        RegexOption.IGNORE_CASE,
    )

    /** Units that say which form a count belongs to. */
    private val FORM_UNITS = mapOf(
        "tablet" to setOf("قرص", "أقراص", "اقراص", "tablet", "tablets"),
        "capsule" to setOf("كبسولة", "كبسولات", "capsule", "capsules"),
        "suppository" to setOf("لبوس", "suppositories", "suppository"),
        "sachet" to setOf("كيس", "أكياس", "اكياس", "sachet", "sachets"),
        "liquid" to setOf("مل", "ml"),
    )

    private fun formFamily(form: String?): String? {
        val f = form?.lowercase().orEmpty()
        return when {
            f.contains("قرص") || f.contains("tablet") -> "tablet"
            f.contains("كبسول") || f.contains("capsul") -> "capsule"
            f.contains("لبوس") || f.contains("suppos") -> "suppository"
            f.contains("كيس") || f.contains("sachet") -> "sachet"
            f.contains("شراب") || f.contains("معلق") || f.contains("محلول") ||
                f.contains("syrup") || f.contains("susp") || f.contains("solution") ||
                f.contains("سائل") || f.contains("liquid") -> "liquid"
            else -> null
        }
    }

    /**
     * The pack size a card may print, or null when the description does not carry one.
     *
     * The description is often the leaflet's "nature and contents" sentence, which can name several
     * pack forms at once, so the size has to agree with the product's own form:
     *  - when the form is known, only a count whose unit belongs to that form is accepted, and the
     *    FIRST such count wins (a syrup row reading "5 لبوس ... 125 مل" prints 125 مل, never 5 لبوس);
     *  - when the form is unknown, the first count that is not a strength unit is accepted;
     *  - when nothing agrees with the form, the answer is null and the card simply omits the pack,
     *    because another form's count is worse than no count (owner, 16 Dec: "5 لبوس" on a syrup).
     */
    fun of(description: String?, form: String? = null): String? {
        val d = description?.trim().orEmpty()
        if (d.isEmpty()) return null
        val matches = PATTERN.findAll(d).toList()
        if (matches.isEmpty()) return null
        val family = formFamily(form)
        val pick = if (family != null) {
            val units = FORM_UNITS.getValue(family)
            matches.firstOrNull { it.groupValues[2].lowercase() in units }
        } else {
            matches.firstOrNull { it.groupValues[2].lowercase() !in setOf("مجم", "جم", "جرام", "g") }
        } ?: return null
        val number = pick.groupValues[1].replace(',', '.')
        val unit = pick.groupValues[2]
        return "$number $unit"
    }
}
