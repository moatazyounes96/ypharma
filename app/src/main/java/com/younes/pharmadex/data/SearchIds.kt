package com.younes.pharmadex.data

/**
 * Which product ids a typed query finds, in what order, and which stage found each one. No Android
 * in here, so a JVM test can run the same statements against a real SQLite. OfflineBundle runs them
 * on the pack.
 *
 * The order is the owner's (27 Dec 2026): an exact name first, then a name that starts with the
 * query, then a product the query reaches through its name or its active ingredient, then a
 * misspelling. Inside each of those, the caller orders by availability. One implementation, so the
 * two entry points cannot drift apart again.
 */
internal object SearchIds {

    /** Which stage found an id. [rank] is the owner's order, and the only thing that decides it. */
    enum class Stage(val rank: Int) {
        /** The name is the query. */
        EXACT(0),
        /** The name starts with the query, or with it after one extra letter inside it. */
        PREFIX(1),
        /**
         * The name contains the query without starting with it. A name match outranks an ingredient
         * match, which is the order the owner wrote; the trigram index cannot tell the two apart, so
         * this band is decided by reading the name (27 Dec 2026).
         */
        NAME_SUBSTRING(2),
        /** The query is only in the active ingredient: "long" finding "longum" in a composition. */
        INGREDIENT(3),
        /** A misspelling, within one or two edits depending on the word. */
        NEAR(4),
        /** One typed character: the names that start with it, in both scripts, for the suggestion list. */
        SUGGEST(0),
    }

    /** One product the query found, and the stage that found it. */
    data class Hit(val productId: String, val stage: Stage)

    /**
     * Runs one statement and hands every row to [onRow]. A statement that is cancelled, skipped or
     * fails just stops delivering; the rows already delivered are kept.
     */
    fun interface Exec {
        fun run(stage: String, sql: String, args: List<String>, onRow: (List<String?>) -> Unit)
    }

    fun collect(ql: String, target: String?, limit: Int, exec: Exec): List<Hit> {
        val deptClause = if (target != null) " AND s.dept = ?" else ""
        val dept = listOfNotNull(target)
        val hi = ql + "\uFFFF"
        val qs = ql.replace(" ", "")
        val hits = ArrayList<Hit>(limit * 2)
        val seen = HashSet<String>(limit * 4)

        fun add(pd: String?, stage: Stage) {
            if (pd != null && seen.add(pd)) hits.add(Hit(pd, stage))
        }

        // One typed character is a search (owner, 16 Dec 2026: «متربطش البحث باول حرفين خليها من اول
        // حرف عادى»), so it filters like one: the names that start with that character, in both
        // scripts, through the same indexed range the prefix tier uses. It used to answer with the
        // first rows of the pack in name_key order and no filter at all, so every letter came back
        // with the same list - a "k" headed by One-Alpha, Recocibright and Abimol, none of them a k
        // (owner's device, 1 Jan 2027).
        if (ql.length < 2) {
            if (ql.isEmpty()) return hits
            val oneHi = ql + "\uFFFF"
            val where = if (target != null) " AND dept = ?" else ""
            runCatching {
                exec.run(
                    "suggest",
                    "SELECT pd_med FROM search_row WHERE " +
                        "((name_key >= ? AND name_key < ?) OR (name_key_ar >= ? AND name_key_ar < ?))" +
                        "$where ORDER BY name_key LIMIT $limit",
                    listOf(ql, oneHi, ql, oneHi) + dept,
                ) { add(it[0], Stage.SUGGEST) }
            }
            return hits
        }

        fun tier(stage: String, kind: Stage, where: String, args: List<String>, cap: Int) {
            if (hits.size >= limit) return
            val sql = "SELECT s.pd_med FROM search_row s WHERE $where$deptClause LIMIT $cap"
            runCatching { exec.run(stage, sql, args + dept) { add(it[0], kind) } }
        }

        // 0: the name is the query
        tier("exact", Stage.EXACT, "(s.name_key = ? OR s.name_key_ar = ?)", listOf(ql, ql), limit)
        // 1: the name starts with it - a range on the indexed key, never a LIKE
        tier(
            "prefix", Stage.PREFIX,
            "((s.name_key >= ? AND s.name_key < ?) OR (s.name_key_ar >= ? AND s.name_key_ar < ?))",
            listOf(ql, hi, ql, hi),
            limit * 2,
        )
        // 2: the trigram index, when the pack carries it (trigrams need three characters). Always: names
        // that merely start with the query must not hide the products that contain it as an ingredient.
        //
        // The words are ANDed, not phrased. A phrase ("clavulanic acid") only matches when the two
        // words sit next to each other in that order, so an ingredient list written with a comma, a
        // plus or the other order answered nothing while the card showed the ingredient. Every word
        // that can be indexed on its own is required, and none of them has to be adjacent (27 Dec 2026).
        val words = ql.trim().split(' ', '\t', '\n').map { it.trim().replace("\"", "") }.filter { it.length >= 3 }
        if (qs.length >= 3 && words.isNotEmpty()) {
            // A pack without the trigram table throws here; that is an empty ingredient stage, not a
            // failed search, so nothing it does is allowed to leave this function.
            runCatching {
                exec.run(
                    "fts",
                    "SELECT s.pd_med FROM product_fts f JOIN search_row s ON s.rowid = f.rowid " +
                        "WHERE product_fts MATCH ?$deptClause LIMIT ?",
                    listOf(words.joinToString(" AND ") { "\"" + it + "\"" }) + dept + (limit * 4).toString(),
                ) { add(it[0], Stage.INGREDIENT) }
            }
        }
        // 3: near matches (the edit distance runs in memory over the candidates)
        //
        // The candidates come from the trigram index, one three-character run of the query at a time.
        // They used to come from the range of names sharing the query's FIRST letter, so a mistake in
        // that letter could never match, and the range was capped at 4,000 rows, so a name that fell
        // past the cap never matched either however close it was (27 Dec 2026). A single edit breaks
        // at most three of the runs, so a query of six characters or more always leaves one intact.
        if (hits.size < 3 && qs.length >= 4) {
            val near = ArrayList<Pair<Int, String>>()
            val scored = HashSet<String>()
            fun consider(row: List<String?>) {
                val pd = row[0] ?: return
                if (!scored.add(pd)) return
                // A name that is the query with one extra letter inside it is the name he typed, so
                // it is a prefix match and it is not offered as "did you mean".
                for (w in ((row[1] ?: "") + " " + (row[2] ?: "")).split(' ')) {
                    if (prefixWithOneGap(qs, w)) {
                        add(pd, Stage.PREFIX)
                        return
                    }
                }
                var best = 0
                for (w in ((row[1] ?: "") + " " + (row[2] ?: "")).split(' ')) {
                    if (w.length < 4 || kotlin.math.abs(w.length - qs.length) > 2) continue
                    // Two edits on a six-letter word is a different word, not a misspelling of it:
                    // "اوجمنت" and "ارجنت" are two edits apart and have nothing to do with each
                    // other, which is how Argent creams came back for an Augmentin query. The budget
                    // is one edit until the word is long enough for two to be a typo (owner's device,
                    // 27 Dec 2026).
                    val budget = editBudget(w.length)
                    val d = editDistance(qs, w, budget)
                    if (d <= budget && (best == 0 || d < best)) best = d
                }
                if (best > 0) near.add(best to pd)
            }
            // A run is handed to FTS5 inside double quotes, so a quote of its own would end the
            // phrase and the MATCH would throw. Nothing here may throw: an empty near set is not an
            // error, and a malformed one must not reach the person as a database failure.
            val runs = (0..qs.length - 3)
                .map { qs.substring(it, it + 3) }
                .map { it.replace("\"", "").trim() }
                .filter { it.length >= 3 }
                .distinct()
                .take(6)
            for (run in runs) {
                runCatching {
                    exec.run(
                        "near",
                        "SELECT s.pd_med, s.name_key, s.name_key_ar FROM product_fts f " +
                            "JOIN search_row s ON s.rowid = f.rowid " +
                            "WHERE product_fts MATCH ?$deptClause LIMIT 4000",
                        listOf("\"" + run + "\"") + dept,
                        ::consider,
                    )
                }
            }
            if (near.isEmpty()) {
                // A pack without the trigram index still answers a misspelling, exactly as before: the
                // range of names sharing the first letter, capped.
                val first = qs.substring(0, 1)
                val hiFirst = first + "\uFFFF"
                runCatching {
                    exec.run(
                        "near",
                        "SELECT pd_med, name_key, name_key_ar FROM search_row " +
                            "WHERE ((name_key >= ? AND name_key < ?) OR (name_key_ar >= ? AND name_key_ar < ?))" +
                            (if (target != null) " AND dept = ?" else "") + " LIMIT 4000",
                        listOf(first, hiFirst, first, hiFirst) + dept,
                        ::consider,
                    )
                }
            }
            near.sortBy { it.first }
            for ((_, pd) in near) add(pd, Stage.NEAR)
        }
        return hits
    }

    /**
     * The order the owner asked for (27 Dec 2026): the band decides, and inside a band availability
     * decides, then the recorded percentage, then the price, then the shorter name, then the name.
     *
     * One function, called twice: by the search before it cuts the list, and by the screen after the
     * filters have been applied. Two sorts of one list is how an exact name came to sit below three
     * prefix matches on his phone: the search ordered by band, and the screen then re-sorted the
     * whole list by availability, lifting a lower band above a higher one.
     */
    fun sortForDisplay(rows: List<SearchIdxRow>): List<SearchIdxRow> {
        if (rows.size < 2) return rows
        return rows.sortedWith(
            compareBy<SearchIdxRow> { it.matchBand }
                .thenBy { StaticCatalog.availabilityRank(it.availStatus) }
                .thenByDescending { it.availPct ?: -1.0 }
                .thenBy { priceOf(it) ?: Double.MAX_VALUE }
                .thenBy { it.tradeNameEn.length }
                .thenBy { it.tradeNameEn }
                .thenBy { it.productId ?: "" },
        )
    }

    /**
     * The list as the screen draws it: the literal matches, then the near ones. One function so the
     * header and the rows under it cannot come apart, and so a product that is already drawn above is
     * not drawn again as a "similar name".
     *
     * A near row is dropped when the same medicine - same trade name, same strength, same company -
     * is already in the literal part. That is the duplication he saw on his phone: a pack carries one
     * row per pack size, so a medicine can reach the near band through a second row while its first
     * row is a literal match (owner's device, 27 Dec 2026). A genuinely different strength or maker
     * stays, because that is a different card to him.
     */
    fun splitForDisplay(rows: List<SearchIdxRow>): Pair<List<SearchIdxRow>, List<SearchIdxRow>> {
        val literal = rows.filter { !it.nearMatch }
        val seen = HashSet<String>(literal.size * 2)
        for (r in literal) seen.add(sameMedicineKey(r))
        val near = rows.filter { it.nearMatch }.filter { seen.add(sameMedicineKey(it)) }
        return literal to near
    }

    /** The medicine a card shows, without the pack row it came from. */
    private fun sameMedicineKey(r: SearchIdxRow): String =
        listOf(
            r.tradeNameEn.trim().lowercase(),
            (r.sEn ?: "").trim().lowercase(),
            (r.companyEn ?: "").trim().lowercase(),
        ).joinToString("|")

    /** The card's price as a number, or null when it has none: null sorts last, as the card does. */
    private fun priceOf(r: SearchIdxRow): Double? =
        r.finalPrice?.let { p -> Regex("""[0-9]+(?:[.,][0-9]+)?""").find(p)?.value?.replace(',', '.')?.toDoubleOrNull() }

    /** A product the pack has no availability record for sorts after one it records as unavailable. */
    const val NO_RECORD_RANK = 3

    private class Ranked(
        val hit: Hit,
        val stageRank: Int,
        val availRank: Int,
        val availPct: Double,
        val nameLength: Int,
        val name: String,
    )

    /**
     * True when [word] starts with [query] once one extra letter is ignored inside it.
     *
     * A pharmacist typing six correct letters of a name should not get nothing because the catalogue
     * spells it with one more letter in the middle: the Arabic index carries "اوجمينتين" with a ي
     * after the م, so "اوجمنت" is not a prefix of it at all and landed nowhere on his phone (owner's
     * device, 27 Dec 2026). One ignored letter is the tolerance; two would start matching different
     * names.
     */
    fun prefixWithOneGap(query: String, word: String): Boolean {
        if (query.isEmpty()) return false
        if (word.startsWith(query)) return true
        if (word.length <= query.length) return false
        val limit = minOf(word.length, query.length + 1)
        for (i in 0 until limit) {
            val without = word.removeRange(i, i + 1)
            if (without.startsWith(query)) return true
        }
        return false
    }

    /**
     * Which band a trigram hit belongs in. The index matches a name and an ingredient the same way,
     * so the name is read here: a row whose name carries every word of the query is a name match and
     * belongs above the ones that only carry it in the composition (owner's device, 27 Dec 2026:
     * "acc long" put a probiotic and a cream above the name it was typed for).
     */
    fun refine(stage: Stage, nameEn: String?, nameAr: String?, ql: String): Stage {
        if (stage != Stage.INGREDIENT) return stage
        val words = ql.lowercase().split(' ', '\t', '\n').filter { it.isNotBlank() }
        if (words.isEmpty()) return stage
        val name = ((nameEn ?: "") + " " + (nameAr ?: "")).lowercase()
        return if (words.all { name.contains(it) }) Stage.NAME_SUBSTRING else stage
    }

    /**
     * How many edits a word of [length] may differ by and still be the same name misspelled. One
     * until the word is eight characters, two from there: a single mistake is what a finger does,
     * and two mistakes inside a short Arabic word usually describe a different word.
     */
    internal fun editBudget(length: Int): Int = if (length >= 8) 2 else 1

    /**
     * Bounded edit distance, used by the near-match tier.
     *
     * A transposition counts as one edit, like a deletion, an insertion or a substitution: with plain
     * Levenshtein, "paracetmol" for "paracetamol" is two edits and "augmentn" for "augmentin" is one,
     * so the same kind of mistake behaved differently depending on where the finger landed (owner's
     * device, 27 Dec 2026). The transposition test is the one line that makes them equal.
     */
    private fun editDistance(a: String, b: String, cap: Int = 2): Int {
        if (kotlin.math.abs(a.length - b.length) > cap) return cap + 1
        var prevPrev: IntArray? = null
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var best = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = minOf(v, (prevPrev?.get(j - 2) ?: cap) + 1)
                }
                cur[j] = v
                if (v < best) best = v
            }
            if (best > cap) return cap + 1
            prevPrev = prev
            prev = cur
        }
        return prev[b.length]
    }
}
