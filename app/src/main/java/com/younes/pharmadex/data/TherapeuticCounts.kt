package com.younes.pharmadex.data

import android.content.Context

/**
 * One therapeutic class, measured on the phone: how many products the catalogue holds for it, and
 * the list behind that number.
 *
 * The directory used to print numbers typed into the source - "1,240 antibacterial", "890
 * analgesics" - none of which came from anywhere, and the owner's rule is that no screen shows a
 * figure it did not read (his word through main, 23 Dec 2026). These counts are measured against
 * the catalogue the app actually searches.
 *
 * The card's number and the list a tap opens are one query, in one file: [MATCH] against the search
 * index's own `ing_key`. That is the fix for the defect he reported on 24 Dec 2026 - the card said
 * 449 for paracetamol and the list opened with 40, because the card counted the active ingredient
 * while the tap ran a name search. A class is its active ingredient, so both sides read the
 * ingredient and both sides are the same rows.
 *
 * What is counted: products in the departments the directory covers - drugs, herbal, biological.
 * The cosmetics department is 65,074 products and is deliberately outside this screen ("فكك من
 * الكوزمو", 23 Dec 2026), so a class count is a count of medicines, not of everything with a price.
 *
 * One pass, not one query per class: forty-eight `LIKE '%x%'` statements each scan the whole table,
 * which is seconds of a phone's time for a screen that opens from the home tab. The rows are read
 * once and matched in memory instead, and the counts come out of that single read.
 */
internal object TherapeuticCounts {

    /** drugs, herbal, biological - the departments this directory is about. */
    internal const val DEPTS = "('drugs','herbal','biological')"

    /**
     * The one predicate that defines a class, shared by the card's number and the list behind it.
     * The seed is squashed the way the index squashes it, so "vitamin d" finds the cholecalciferol
     * rows and "methyl salicylate" finds the rubs.
     */
    internal const val MATCH =
        "dept IN $DEPTS AND replace(lower(ing_key), ' ', '') LIKE ?"

    internal fun likeArg(seed: String): String =
        "%" + seed.trim().lowercase().replace(" ", "") + "%"

    /**
     * The SQL prefilter for a company: a substring of the company's canonical key.
     *
     * It is only a prefilter - it narrows the scan to a superset - because the decision itself is
     * [CompanyKey], applied to the rows it returns. The old predicate used this LIKE as the answer,
     * which is what put a company's products on another company's page (his defect, 24 Dec 2026).
     * No department filter: a company page lists everything the company makes.
     */
    internal const val COMPANY_MATCH =
        "replace(lower(co_key), ' ', '') LIKE ?"

    /**
     * How many products each company holds, by the same rule the company page lists them with.
     * One pass, like [counts]: the home section asks for six companies at once and must not run six
     * scans of the index to draw six tiles.
     */
    /**
     * How many products each company holds, by the same rule the company page lists them with.
     *
     * [aliases] is one entry per company, holding the spellings that company is written under; the
     * answer is keyed by [CompanyKey.routeKey] of those spellings, which is also the key the page is
     * opened with. One pass over the index, because the home rail asks for six companies at once.
     */
    fun companyCounts(ctx: Context, aliases: List<List<String>>): Map<String, Int> {
        if (aliases.isEmpty()) return emptyMap()
        val db = DeviceDb.openSearchIndex(ctx) ?: return emptyMap()
        val hits = Array(aliases.size) { HashSet<String>() }
        return try {
            db.rawQuery("SELECT pd_med, co_key, co_en, co_ar FROM search_row", null).use { c ->
                while (c.moveToNext()) {
                    val product = c.getString(0) ?: continue
                    // The name as the catalogue spells it, not the squashed key: the key is only the
                    // fallback for a row whose name columns are empty.
                    val raw = (if (c.isNull(2)) null else c.getString(2))?.takeIf { it.isNotBlank() }
                        ?: (if (c.isNull(3)) null else c.getString(3))?.takeIf { it.isNotBlank() }
                        ?: (if (c.isNull(1)) null else c.getString(1))
                    for (i in aliases.indices) {
                        if (CompanyKey.matches(raw, aliases[i])) hits[i].add(product)
                    }
                }
            }
            aliases.mapIndexed { i, a -> CompanyKey.routeKey(a) to hits[i].size }.toMap()
        } catch (_: Exception) {
            aliases.associate { CompanyKey.routeKey(it) to -1 }
        }
    }

    /**
     * One count per seed. A seed the pack cannot answer comes back as -1, which the card draws as
     * "no data" rather than as a zero: "we could not read it" and "there are none" are different
     * statements, and the directory must not make the second one on the first one's behalf.
     */
    fun counts(ctx: Context, seeds: List<String>): Map<String, Int> {
        if (seeds.isEmpty()) return emptyMap()
        val db = DeviceDb.openSearchIndex(ctx) ?: return emptyMap()
        val needles = seeds.map { it.trim().lowercase().replace(" ", "") }
        val hits = Array(needles.size) { HashSet<String>() }
        return try {
            db.rawQuery(
                "SELECT pd_med, replace(lower(ing_key), ' ', '') FROM search_row WHERE dept IN $DEPTS",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    val product = c.getString(0) ?: continue
                    val key = c.getString(1) ?: continue
                    if (key.isEmpty()) continue
                    for (i in needles.indices) {
                        if (needles[i].isNotEmpty() && key.contains(needles[i])) hits[i].add(product)
                    }
                }
            }
            seeds.mapIndexed { i, seed -> seed to hits[i].size }.toMap()
        } catch (_: Exception) {
            seeds.associateWith { -1 }
        }
    }
}
