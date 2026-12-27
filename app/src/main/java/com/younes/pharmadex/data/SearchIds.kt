package com.younes.pharmadex.data

/**
 * Which product ids a typed query finds, and in what order. No Android in here, so a JVM test can
 * run the same statements against a real SQLite. OfflineBundle runs them on the pack.
 */
internal object SearchIds {

    /**
     * Runs one statement and hands every row to [onRow]. A statement that is cancelled, skipped or
     * fails just stops delivering; the rows already delivered are kept.
     */
    fun interface Exec {
        fun run(stage: String, sql: String, args: List<String>, onRow: (List<String?>) -> Unit)
    }

    fun collect(ql: String, target: String?, limit: Int, exec: Exec): List<String> {
        val deptClause = if (target != null) " AND s.dept = ?" else ""
        val dept = listOfNotNull(target)
        val hi = ql + "\uFFFF"
        val qs = ql.replace(" ", "")
        val ids = ArrayList<String>(limit * 2)
        val seen = HashSet<String>(limit * 4)

        fun add(pd: String?) {
            if (pd != null && seen.add(pd)) ids.add(pd)
        }

        if (ql.length < 2) {
            val where = if (target != null) " WHERE dept = ?" else ""
            exec.run("suggest", "SELECT pd_med FROM search_row$where ORDER BY name_key LIMIT $limit", dept) {
                add(it[0])
            }
            return ids
        }

        fun tier(stage: String, where: String, args: List<String>, cap: Int) {
            if (ids.size >= limit) return
            val sql = "SELECT s.pd_med FROM search_row s WHERE $where$deptClause LIMIT $cap"
            exec.run(stage, sql, args + dept) { add(it[0]) }
        }

        // 0: the name is the query
        tier("exact", "(s.name_key = ? OR s.name_key_ar = ?)", listOf(ql, ql), limit)
        // 1: the name starts with it - a range on the indexed key, never a LIKE
        tier(
            "prefix",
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
            ) { add(it[0]) }
        }
        // 3: near matches (the edit distance runs in memory over the candidates)
        if (ids.size < 3 && qs.length >= 4) {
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
            for ((_, pd) in near.take(limit)) add(pd)
        }
        return ids
    }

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
