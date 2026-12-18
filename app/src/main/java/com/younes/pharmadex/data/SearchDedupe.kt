package com.younes.pharmadex.data

import kotlin.math.abs

/**
 * Display-time grouping of search hits (Moa, msgs 45535903 / 45555170). The catalog merges a registry
 * list and two price lists, so one medicine can come back several times (same name, form and strength,
 * different or equal prices). Rows are never changed or deleted: the search result simply shows one card
 * per (trade name, form family, strength). The card carries the HIGHEST price of the group (Moa's rule),
 * the row that owns that price (ties: lowest row_no, i.e. the registry row) and the cleanest strength text.
 * Different strengths, forms or trade names (Augmentin Duo, ES, 625...) are never merged.
 */
internal object SearchDedupe {

    private data class Tok(val value: Double, val unit: String)

    private val tokRe = Regex("(\\d+(?:\\.\\d+)?)\\s*(mcg|mg|gm|g|ml|%|iu|meq|mmol|unit)?(?:\\s*/\\s*(\\d+(?:\\.\\d+)?)?\\s*(ml|g|mg|l))?", RegexOption.IGNORE_CASE)

    /** Name key: case, spaces and hyphens ignored. */
    internal fun nameKey(n: String) = n.lowercase().filter { it.isLetterOrDigit() }

    /** Coarse form family so "Film-coated tablets, oral" and "Film-coated tablet" match, "Drops" and "Oral suspension" do not. */
    internal fun formFamily(r: SearchIdxRow): String {
        val s = ((r.shortFormEn ?: "") + " " + (r.subtitle ?: "")).lowercase()
        val table = listOf(
            "effervescent" to "effervescent", "chewable" to "chewable", "tablet" to "tablet", "capsule" to "capsule",
            "drop" to "drops", "suspension" to "suspension", "syrup" to "syrup", "solution" to "solution", "inject" to "injection",
            "infusion" to "infusion", "ampoule" to "injection", "vial" to "injection", "cream" to "cream", "ointment" to "ointment",
            "gel" to "gel", "suppositor" to "supp", "sachet" to "sachet", "spray" to "spray", "inhal" to "inhaler",
            "patch" to "patch", "lotion" to "lotion", "powder" to "powder"
        )
        // First word wins by position in the text so "Powder for Oral Suspension" is a suspension, not a powder.
        val hit = table.filter { s.contains(it.first) && it.second != "powder" }.minByOrNull { s.indexOf(it.first) }
        return hit?.second ?: (if (s.contains("powder")) "powder" else s.trim().take(10))
    }

    private fun toBase(v: Double, unit: String): Pair<Double, String> = when (unit.lowercase()) {
        "g", "gm" -> v * 1000 to "mg"
        "mcg" -> v / 1000 to "mg"
        else -> v to unit.lowercase()
    }

    /** Total strength tokens, per-volume strengths normalised to "x per ml". Uses the same total as the card chip. */
    private fun tokens(r: SearchIdxRow): List<Tok> {
        val total = com.younes.pharmadex.ui.screens2.totalStrength(r.sEn) ?: return emptyList()
        return total.split('+').mapNotNull { part ->
            val m = tokRe.find(part.trim()) ?: return@mapNotNull null
            val v = m.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
            val unit = m.groupValues[2].ifEmpty { "" }
            val perV = m.groupValues[3].toDoubleOrNull()
            val perU = m.groupValues[4].lowercase()
            val (bv, bu) = toBase(v, unit.ifEmpty { "x" })
            if (perU.isNotEmpty()) {
                val vol = (perV ?: 1.0).let { if (perU == "l") it * 1000 else it }
                if (vol <= 0.0) return@mapNotNull null
                val normPer = if (perU == "l") "ml" else perU
                Tok(bv / vol, "$bu/$normPer")
            } else Tok(bv, bu)
        }
    }

    private fun close(a: Double, b: Double) = abs(a - b) <= 0.005 * maxOf(abs(a), abs(b), 1e-9)

    /** Same strength: equal token lists (0.5% tolerance, so 312 and 312.5 match), or one total equal to the sum of the other's parts (1 gm = 875 + 125 mg). */
    internal fun sameStrength(a: SearchIdxRow, b: SearchIdxRow): Boolean {
        val ta = tokens(a); val tb = tokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return ta.isEmpty() && tb.isEmpty() && (a.sEn.orEmpty().trim() == b.sEn.orEmpty().trim())
        if (ta.size == tb.size) return ta.indices.all { ta[it].unit == tb[it].unit && close(ta[it].value, tb[it].value) }
        val (one, many) = if (ta.size == 1) ta to tb else if (tb.size == 1) tb to ta else return false
        if (many.any { it.unit != "mg" } || one[0].unit != "mg") return false
        return close(one[0].value, many.sumOf { it.value })
    }

    private fun priceNum(r: SearchIdxRow): Double? =
        r.price?.lineSequence()?.firstOrNull()?.replace(",", "")?.let { Regex("[0-9]+(?:\\.[0-9]+)?").find(it)?.value }?.toDoubleOrNull()

    /** Cleanness: fewer tokens and shorter text win; registry salt-chain blobs lose. */
    private fun cleanRank(r: SearchIdxRow) = (r.sEn?.length ?: 9999)

    fun group(rows: List<SearchIdxRow>): List<SearchIdxRow> {
        if (rows.size < 2) return rows
        val out = ArrayList<MutableList<SearchIdxRow>>()
        val byKey = HashMap<String, MutableList<MutableList<SearchIdxRow>>>()
        for (r in rows) {
            val key = r.category + "|" + nameKey(r.tradeNameEn) + "|" + formFamily(r)
            val clusters = byKey.getOrPut(key) { ArrayList() }
            val hit = clusters.firstOrNull { sameStrength(it[0], r) }
            if (hit != null) hit.add(r) else { val c = mutableListOf(r); clusters.add(c); out.add(c) }
        }
        return out.map { c ->
            if (c.size == 1) c[0] else {
                val top = c.maxWithOrNull(compareBy<SearchIdxRow>({ priceNum(it) ?: -1.0 }).thenByDescending { -it.rowNo })!!
                val clean = c.minByOrNull { cleanRank(it) }!!
                top.copy(sEn = clean.sEn ?: top.sEn, sAr = clean.sAr ?: top.sAr)
            }
        }
    }
}
