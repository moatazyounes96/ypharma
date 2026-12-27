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
        /** The name starts with the query. */
        PREFIX(1),
        /** The query is inside the name or the active ingredient: the trigram index found it. */
        INGREDIENT(2),
        /** A misspelling, within two edits. */
        NEAR(3),
        /** One typed character: not a match, the first names in index order, for the suggestion list. */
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

        if (ql.length < 2) {
            val where = if (target != null) " WHERE dept = ?" else ""
            exec.run("suggest", "SELECT pd_med FROM search_row$where ORDER BY name_key LIMIT $limit", dept) {
                add(it[0], Stage.SUGGEST)
            }
            return hits
        }

        fun tier(stage: String, kind: Stage, where: String, args: List<String>, cap: Int) {
            if (hits.size >= limit) return
            val sql = "SELECT s.pd_med FROM search_row s WHERE $where$deptClause LIMIT $cap"
            exec.run(stage, sql, args + dept) { add(it[0], kind) }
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
        if (qs.length >= 3) {
            exec.run(
                "fts",
                "SELECT s.pd_med FROM product_fts f JOIN search_row s ON s.rowid = f.rowid " +
                    "WHERE product_fts MATCH ?$deptClause LIMIT ?",
                listOf("\"" + ql.trim().replace("\"", "") + "\"") + dept + (limit * 4).toString(),
            ) { add(it[0], Stage.INGREDIENT) }
        }
        // 3: near matches (the edit distance runs in memory over the candidates)
        if (hits.size < 3 && qs.length >= 4) {
            val first = qs.substring(0, 1)
            val hiFirst = first + "\uFFFF"
            val near = ArrayList<Pair<Int, String>>()
            exec.run(
                "near",
                "SELECT pd_med, name_key, name_key_ar FROM search_row " +
                    "WHERE ((name_key >= ? AND name_key < ?) OR (name_key_ar >= ? AND name_key_ar < ?))" +
                    (if (target != null) " AND dept = ?" else "") + " LIMIT 4000",
                listOf(first, hiFirst, first, hiFirst) + dept,
            ) { row ->
                val pd = row[0] ?: return@run
                var best = 0
                for (w in ((row[1] ?: "") + " " + (row[2] ?: "")).split(' ')) {
                    if (w.length < 4 || kotlin.math.abs(w.length - qs.length) > 2) continue
                    val d = editDistance(qs, w)
                    if (d <= 2 && (best == 0 || d < best)) best = d
                }
                if (best > 0) near.add(best to pd)
            }
            near.sortBy { it.first }
            for ((_, pd) in near) add(pd, Stage.NEAR)
        }
        return hits
    }

    /**
     * The order the owner asked for, and the cut after it (27 Dec 2026): the stage decides the band,
     * and inside a band availability decides, then the recorded percentage, then the shorter name,
     * then the name itself.
     *
     * The cut is applied here, after the ordering, so a wide candidate list can be cut down to what
     * the card draws without an unavailable exact match surviving over an available prefix match.
     * [availability] returns the status rank and the recorded percentage for an id, or null when the
     * pack has no record of it; a product with no record sorts last in its band, exactly as the card
     * already treats it.
     */
    fun order(
        hits: List<Hit>,
        limit: Int,
        availability: (String) -> Pair<Int, Double?>?,
        nameLength: (String) -> Int,
        name: (String) -> String,
    ): List<Hit> {
        if (hits.isEmpty() || limit <= 0) return emptyList()
        val ranked = hits.map { h ->
            val a = availability(h.productId)
            Ranked(h, h.stage.rank, a?.first ?: NO_RECORD_RANK, a?.second ?: -1.0, nameLength(h.productId), name(h.productId))
        }
        // sortedWith is stable, so two products that agree on every key keep the stage order they
        // arrived in, which is the order the statements returned them.
        return ranked.sortedWith(
            compareBy<Ranked> { it.stageRank }
                .thenBy { it.availRank }
                .thenByDescending { it.availPct }
                .thenBy { it.nameLength }
                .thenBy { it.name }
                .thenBy { it.hit.productId },
        ).take(limit).map { it.hit }
    }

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

    /** Bounded edit distance, used by the near-match tier. */
    private fun editDistance(a: String, b: String, cap: Int = 2): Int {
        if (kotlin.math.abs(a.length - b.length) > cap) return cap + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var best = i
            for (j in 1..b.length) {
                val v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                cur[j] = v
                if (v < best) best = v
            }
            if (best > cap) return cap + 1
            prev = cur
        }
        return prev[b.length]
    }
}
