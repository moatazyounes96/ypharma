package com.younes.pharmadex.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The search index, in memory.
 *
 * The catalogue itself is 229 MB of leaflets, compositions, registration data, logos and prices. A
 * search needs eleven fields per product and nothing else, so it reads `search.v1.db` - one small row
 * per product - once, keeps it in memory, and answers every keystroke from there. No SQLCipher page is
 * decrypted per keystroke, and the heavy pack is only touched when a product page opens.
 *
 * The tiers, best first, and every one of them matched in both scripts and against the company and
 * ingredient keys:
 *   0  the name is the query
 *   1  the name starts with it (also once every alef is dropped: بنادول finds بانادول)
 *   2  a word in the name starts with it
 *   3  the name contains it, spaces ignored (panadolextra)
 *   4  the company or the active ingredient is the query or starts with it
 *   5  near match: a word of similar length and first letter within edit distance 2, closest first
 *
 * Exact and prefix matches always rank above a near match, and a near match is flagged so the screen
 * can label it instead of passing it off as an exact hit.
 */
object SearchIndex {

    class Row(
        val pd: String,
        val en: String?,
        val ar: String?,
        val keyEn: String,
        val keyAr: String,
        val sqEn: String,
        val sqAr: String,
        val coEn: String?,
        val coAr: String?,
        val coKey: String,
        val ingEn: String?,
        val ingAr: String?,
        val ingKey: String,
        val strength: String?,
        val formEn: String?,
        val formAr: String?,
        val pack: String?,
        val price: Double?,
        val dept: String?,
        val adv: Int,
    )

    @Volatile private var rows: Array<Row> = emptyArray()
    @Volatile private var words: Array<Array<String>> = emptyArray()
    @Volatile private var loading = false

    val ready: Boolean get() = rows.isNotEmpty()
    val size: Int get() = rows.size

    /** Reads the index pack once. Safe to call from anywhere; the second caller returns at once. */
    suspend fun ensure(ctx: Context) {
        if (ready || loading) return
        loading = true
        val t0 = System.currentTimeMillis()
        try {
            withContext(Dispatchers.IO) {
                val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return@withContext
                val out = ArrayList<Row>(100_000)
                db.rawQuery(
                    "SELECT pd_med, name_en, name_ar, name_key, name_key_ar, name_squash, name_squash_ar, " +
                        "co_en, co_ar, co_key, ing_en, ing_ar, ing_key, strength, form_en, form_ar, " +
                        "pack_size, price, dept, adv FROM search_row",
                    null,
                ).use { c ->
                    while (c.moveToNext()) {
                        out.add(
                            Row(
                                pd = c.getString(0) ?: continue,
                                en = c.getString(1),
                                ar = c.getString(2),
                                keyEn = c.getString(3) ?: "",
                                keyAr = c.getString(4) ?: "",
                                sqEn = c.getString(5) ?: "",
                                sqAr = c.getString(6) ?: "",
                                coEn = c.getString(7),
                                coAr = c.getString(8),
                                coKey = c.getString(9) ?: "",
                                ingEn = c.getString(10),
                                ingAr = c.getString(11),
                                ingKey = c.getString(12) ?: "",
                                strength = c.getString(13),
                                formEn = c.getString(14),
                                formAr = c.getString(15),
                                pack = c.getString(16),
                                price = if (c.isNull(17)) null else c.getDouble(17),
                                dept = c.getString(18),
                                adv = if (c.isNull(19)) 0 else c.getInt(19),
                            ),
                        )
                    }
                }
                rows = out.toTypedArray()
                words = Array(rows.size) { i ->
                    val r = rows[i]
                    (r.keyEn.split(' ') + r.keyAr.split(' ')).filter { it.isNotEmpty() }.toTypedArray()
                }
                PdTrace.done("searchIndex", t0, "rows=${rows.size}")
            }
        } catch (e: Exception) {
            // A pack that predates the table has no search_row: the index stays unloaded and the
            // search falls back to the bounded pack query, never to a scan.
            PdTrace.note("searchIndex", "failed ${e.message}")
        } finally {
            loading = false
        }
    }

    /** The query normalised the same way the pack was: Arabic folds, Latin lowercased, spaces collapsed. */
    internal fun norm(s: String): String {
        var t = s.lowercase()
        t = t.replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
            .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        t = t.replace(Regex("[^a-z0-9\\u0600-\\u06FF ]"), " ")
        return t.split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun edit(a: String, b: String, cap: Int = 2): Int {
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

    /**
     * Rows for [query], best first. Null when the index has not loaded, so the caller can fall back to
     * the pack statement and a phone that has not received the index pack still searches.
     */
    fun search(query: String, dept: String?, limit: Int = 80): List<SearchIdxRow>? {
        val all = rows
        if (all.isEmpty()) return null
        val q = norm(query)
        if (q.isEmpty()) return null
        val qs = q.replace(" ", "")
        val qa = qs.replace("ا", "")
        val target = dept?.let { com.younes.pharmadex.CategoryLabels.normalizeDepartment(it) }
        val out = ArrayList<Triple<Int, Double, Row>>(limit * 2)
        val seen = HashSet<String>(limit * 4)

        fun add(r: Row, tier: Int, close: Double = 0.0) {
            if (target != null && !r.dept.isNullOrEmpty() && r.dept != target) return
            if (seen.add(r.pd)) out.add(Triple(tier, close, r))
        }

        for (r in all) {
            if (q == r.keyEn || q == r.keyAr) add(r, 0)
        }
        for (r in all) {
            if (r.keyEn.startsWith(q) || r.keyAr.startsWith(q)) add(r, 1)
            else if (qa.isNotEmpty() && (r.sqEn.startsWith(qa) || r.sqAr.startsWith(qa))) add(r, 1, 0.5)
        }
        if (out.size < 3) {
            val ws = words
            for (i in all.indices) {
                if (ws[i].any { it.startsWith(q) }) add(all[i], 2)
            }
        }
        if (out.size < 3) {
            for (r in all) {
                if ((qs.isNotEmpty() && r.sqEn.contains(qs)) || (qs.isNotEmpty() && r.sqAr.contains(qs))) add(r, 3)
            }
        }
        if (out.size < 3) {
            for (r in all) {
                if (r.coKey.startsWith(q) || r.ingKey.startsWith(q) || r.coKey == q || r.ingKey == q) add(r, 4)
            }
        }
        if (out.size < 3 && qs.length >= 4) {
            val first = qs[0]
            val near = ArrayList<Pair<Int, Row>>()
            val ws = words
            for (i in all.indices) {
                var best = 0
                for (w in ws[i]) {
                    if (w.length < 4 || w[0] != first) continue
                    if (kotlin.math.abs(w.length - qs.length) > 2) continue
                    val d = edit(qs, w)
                    if (d <= 2 && (best == 0 || d < best)) best = d
                }
                if (best > 0) near.add(best to all[i])
            }
            near.sortWith(compareBy({ it.first }, { if (it.second.price == null) 1 else 0 }))
            for ((d, r) in near.take(limit)) add(r, 5, d.toDouble())
        }

        return out
            .sortedWith(
                compareBy(
                    { it.first },
                    { it.second },
                    { if (it.third.price == null) 1 else 0 },
                    { (it.third.keyEn.length + it.third.keyAr.length) },
                ),
            )
            .take(limit)
            .map { (tier, _, r) ->
                val row = SearchIdxRow(
                    category = r.dept ?: "drugs",
                    rowNo = 0L,
                    productId = r.pd,
                    tradeNameEn = r.en ?: "",
                    tradeNameAr = r.ar,
                    sEn = r.strength,
                    sAr = r.strength,
                    shortFormEn = r.formEn,
                    shortFormAr = r.formAr,
                    ingredientEn = r.ingEn,
                    ingredientAr = r.ingAr,
                    companyEn = r.coEn,
                    companyAr = r.coAr,
                    packSizeEn = r.pack?.let { PackSize.of(it, r.formEn) },
                    packSizeAr = r.pack?.let { PackSize.of(it, r.formAr ?: r.formEn) },
                    price = r.price?.let { v ->
                        if (v % 1.0 == 0.0) String.format(java.util.Locale.US, "%.0f", v)
                        else String.format(java.util.Locale.US, "%.2f", v)
                    },
                )
                if (tier >= 5) row.nearMatch = true
                row
            }
    }
}
