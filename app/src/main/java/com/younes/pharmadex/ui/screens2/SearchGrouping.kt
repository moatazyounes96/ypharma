package com.younes.pharmadex.ui.screens2

import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.DosageForms

/**
 * The search results, folded into the shape the owner approved on 28 Dec 2026: every trade name
 * first, inside it one section per dosage form, and inside each form the strengths from the lowest
 * to the highest.
 *
 * Two rules keep it honest:
 *  - a form that holds a single product gets no header, because a header over one card only repeats
 *    the line the card already carries;
 *  - a name that holds a single product and a single form gets neither header, so the search never
 *    turns into a details page for one medicine.
 */
internal data class StrengthSection(
    val formLabel: String,
    val rows: List<SearchIdxRow>,
)

internal data class NameSection(
    val familyLabel: String,
    val productCount: Int,
    val forms: List<StrengthSection>,
)

/** The descriptive words a brand carries beside its own name, which never start a new family. */
private val familySuffixes = listOf(
    "duo", "infant", "infants", "baby", "junior", "jr", "kid", "kids", "child", "children",
    "adult", "adults", "forte", "plus", "extra", "max", "super", "es", "sr", "xr", "mr", "er",
    "cr", "ds", "la", "od", "hfa", "syrup", "syp", "susp", "suspension", "drops", "drop",
    "caps", "capsule", "capsules", "tab", "tabs", "tablet", "tablets", "injection", "inj",
    "infusion", "cream", "gel", "ointment", "spray", "nasal", "eye", "ear", "mouthwash",
    "sachet", "sachets", "granules", "powder", "pwd", "solution", "sol", "lotion", "shampoo",
    "serum", "patch", "supp", "suppository", "vial", "amp", "ampoule", "syringe", "pen",
    "inhaler", "elixir", "emulsion", "foam", "paste", "stick", "wash", "soap", "mask", "oil",
    "wipes", "ring", "device", "kit",
)

/** The family a trade name belongs to: its own name with the descriptive words taken off the end. */
internal fun familyOf(name: String): String {
    var text = name.substringBefore('/').trim()
    var changed = true
    while (changed) {
        changed = false
        val lower = text.lowercase()
        for (suffix in familySuffixes) {
            if (lower.endsWith(" $suffix") && text.length > suffix.length + 1) {
                text = text.dropLast(suffix.length + 1).trim().trimEnd('-', ',', '/')
                changed = true
                break
            }
        }
        // "Es-600" and "adults 12" carry a number behind the word.
        val trailing = Regex("""\s+\d+$""")
        if (!changed && trailing.containsMatchIn(text)) {
            text = text.replace(trailing, "").trim()
            changed = true
        }
    }
    return text.trim().trimEnd('®', '™', '-', ',', '/').trim().ifEmpty { name.trim() }
}

/**
 * A strength as one number to sort by, in milligrams. It is only ever used for ordering - the card
 * still prints the strength exactly as the pack spells it (owner's rule: the box decides the words).
 * A ratio takes its first component, so "125/31.25 mg/5 ml" sorts by 125 and "1 g" by 1000.
 */
internal fun strengthSortKey(value: String?): Double {
    val text = value?.trim()?.lowercase() ?: return Double.MAX_VALUE
    val match = Regex("""(\d+(?:[.,]\d+)?)\s*(%|mg|mcg|µg|μg|gm|g|ml|l|iu|u|units?)""").find(text)
        ?: return Double.MAX_VALUE
    val number = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return Double.MAX_VALUE
    return when (match.groupValues[2]) {
        "g", "gm" -> number * 1000.0
        "mcg", "µg", "μg" -> number / 1000.0
        else -> number
    }
}

/** The form label a section header prints, in the language the list is drawn in. */
internal fun formLabelOf(row: SearchIdxRow, arabic: Boolean): String {
    val shown = DosageForms.display(row.shortFormEn, row.shortFormAr, arabic)
    if (!shown.isNullOrBlank()) return shown
    val raw = if (arabic) row.shortFormAr?.takeIf { it.isNotBlank() } ?: row.shortFormEn else row.shortFormEn
    return raw.orEmpty()
}

internal fun familyLabelOf(row: SearchIdxRow, arabic: Boolean): String {
    val raw = if (arabic) row.tradeNameAr?.takeIf { it.isNotBlank() } ?: row.tradeNameEn else row.tradeNameEn
    return familyOf(raw ?: "").ifBlank { raw ?: "" }
}

/**
 * Groups the rows the owner's way. The order the search produced is kept inside a form until the
 * strengths are sorted, so a tie in strength keeps the relevance order rather than an arbitrary one.
 */
internal fun groupResults(rows: List<SearchIdxRow>, arabic: Boolean, query: String = ""): List<NameSection> {
    if (rows.isEmpty()) return emptyList()
    val typed = FuzzyNames.fold(query)
    val byFamily = LinkedHashMap<String, MutableList<SearchIdxRow>>()
    for (row in rows) {
        byFamily.getOrPut(familyOf(familyLabelOf(row, arabic)).lowercase()) { mutableListOf() }.add(row)
    }
    val sections = ArrayList<NameSection>(byFamily.size)
    val sectionDistance = HashMap<String, Double>()
    for ((_, familyRows) in byFamily) {
        if (typed.isNotEmpty()) {
            sectionDistance[familyLabelOf(familyRows.first(), arabic)] =
                familyRows.minOf { familyDistance(typed, it, 4.0) }
        }
        val byForm = LinkedHashMap<String, MutableList<SearchIdxRow>>()
        for (row in familyRows) {
            byForm.getOrPut(formLabelOf(row, arabic)) { mutableListOf() }.add(row)
        }
        val forms = byForm.map { (form, formRows) ->
            StrengthSection(
                formLabel = form,
                rows = formRows.sortedWith(
                    compareBy({ strengthSortKey(cardStrength(it, arabic)) }, { it.tradeNameEn }),
                ),
            )
        }
        sections.add(
            NameSection(
                familyLabel = familyLabelOf(familyRows.first(), arabic),
                productCount = familyRows.size,
                forms = forms,
            ),
        )
    }
    // The owner's order, approved 28 Dec 2026: the name closest to what was typed first, then the
    // one with more products, then alphabetical. Never the search's own ranking, which mixes names.
    return if (typed.isEmpty()) {
        sections.sortedWith(compareByDescending<NameSection> { it.productCount }.thenBy { it.familyLabel })
    } else {
        sections.sortedWith(
            compareBy(
                { sectionDistance[it.familyLabel] ?: 0.0 },
                { -it.productCount },
                { it.familyLabel },
            ),
        )
    }
}

/** One suggestion in the strip: the family's name and how many products it stands for. */
internal data class FamilyChip(val label: String, val count: Int)

/**
 * The families to offer under the search box, closest to what was typed first (owner, 28 Dec 2026).
 * Only names - no counts are printed on the chip - and never a bare name that matches nothing: the
 * list is built from the rows the search actually returned, so every chip opens onto real products.
 */
internal fun familyChips(
    rows: List<SearchIdxRow>,
    query: String,
    arabic: Boolean,
    take: Int = 6,
): List<FamilyChip> {
    if (rows.isEmpty()) return emptyList()
    val typed = FuzzyNames.fold(query)
    if (typed.length < 2) return emptyList()
    val counts = LinkedHashMap<String, Int>()
    val closeness = HashMap<String, Double>()
    val limit = FuzzyNames.allowance(typed)
    for (row in rows) {
        val label = familyLabelOf(row, arabic)
        if (label.isBlank()) continue
        counts[label] = (counts[label] ?: 0) + 1
        val d = familyDistance(typed, row, limit + 1)
        val seen = closeness[label]
        if (seen == null || d < seen) closeness[label] = d
    }
    return counts.entries
        .map { (label, count) -> FamilyChip(label, count) to (closeness[label] ?: Double.MAX_VALUE) }
        .filter { it.second <= limit + 1 }
        .sortedWith(compareBy({ it.second }, { -it.first.count }, { it.first.label }))
        .take(take)
        .map { it.first }
}

/** True when the row belongs to the family a chip stands for. */
internal fun rowInFamily(row: SearchIdxRow, familyLabel: String, arabic: Boolean): Boolean =
    familyLabelOf(row, arabic).equals(familyLabel, ignoreCase = true)

/**
 * How far a family name sits from what was typed, whichever script either side is written in.
 *
 * The owner types "augram" on the Arabic screen (device, 29 Dec 2026: the strip never appeared
 * because the Arabic label was compared with Latin letters, which is never close enough). A family
 * is one name in two scripts, so the closer of the two decides - and the chip still prints the
 * name in the language the screen is in.
 */
internal fun familyDistance(typed: String, row: SearchIdxRow, limit: Double = 3.0): Double {
    if (typed.isEmpty()) return 0.0
    var best = Double.MAX_VALUE
    for (arabic in booleanArrayOf(true, false)) {
        val label = familyLabelOf(row, arabic)
        if (label.isBlank()) continue
        val folded = FuzzyNames.fold(label)
        val d = if (folded.startsWith(typed)) 0.0 else FuzzyNames.distance(typed, folded, limit)
        if (d < best) best = d
    }
    return best
}

/**
 * The same fold, keeping the order it is handed: a family and a form appear where their first
 * product appears, and the products inside a form are left exactly as the chosen order produced
 * them. This is the list under every order other than best-match (owner, 29 Dec 2026: grouping has
 * to work with every sort, so the order decides which family and which form comes first, and the
 * headings never disappear).
 */
internal fun groupResultsKeepingOrder(rows: List<SearchIdxRow>, arabic: Boolean): List<NameSection> {
    if (rows.isEmpty()) return emptyList()
    val byFamily = LinkedHashMap<String, MutableList<SearchIdxRow>>()
    for (row in rows) {
        byFamily.getOrPut(familyOf(familyLabelOf(row, arabic)).lowercase()) { mutableListOf() }.add(row)
    }
    val sections = ArrayList<NameSection>(byFamily.size)
    for ((_, familyRows) in byFamily) {
        val byForm = LinkedHashMap<String, MutableList<SearchIdxRow>>()
        for (row in familyRows) {
            byForm.getOrPut(formLabelOf(row, arabic)) { mutableListOf() }.add(row)
        }
        sections.add(
            NameSection(
                familyLabel = familyLabelOf(familyRows.first(), arabic),
                productCount = familyRows.size,
                forms = byForm.map { (form, formRows) -> StrengthSection(formLabel = form, rows = formRows) },
            ),
        )
    }
    return sections
}
