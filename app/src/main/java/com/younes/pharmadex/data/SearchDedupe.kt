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

    /**
     * The strength parts worth comparing, as the card would read them.
     *
     * Two things are dropped before comparing, because the registry rows and the price-list rows
     * write the same product in different shapes:
     *  - a bare volume ("5 ml" beside "312.5 mg/5 ml") is the pack size, not a strength;
     *  - a salt equivalent ("1004.43 mg" right after "875 mg", "286.97 mg" after "250 mg") is the
     *    same active amount written twice. The card's own helper needs the leaflet sentence to prove
     *    that, and a search row carries no sentence; the ratio rule is the same one it uses
     *    (1.03 to 1.25 of the token before it, same unit), applied here without the wording.
     * 25 Dec 2026: without this the merge stopped matching, so the same Augmentin came back twice
     * (the duplicated results he reported).
     */
    private fun parts(r: SearchIdxRow): List<String> {
        val bare = Regex("^\\s*\\d+(?:[.,]\\d+)?\\s*(?:ml|l|مل|لتر)\\s*$", RegexOption.IGNORE_CASE)
        val numRe = Regex("(\\d+(?:[.,]\\d+)?)")
        val unitRe = Regex("(?i)(mcg|mg|gm|g|ml|l|iu|%)")
        val raw = r.sEn.orEmpty().lines().flatMap { it.split('+') }
            .map { it.trim().trimStart('•', '-', '–', ' ').trim() }
            .filter { it.isNotBlank() && it.any { c -> c.isDigit() || c == '%' } }
            .filterNot { bare.matches(it) }
        val out = ArrayList<String>(raw.size)
        for (part in raw) {
            val n = numRe.find(part)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            val u = unitRe.findAll(part).lastOrNull()?.groupValues?.get(1)?.lowercase()
            val salt = out.asReversed().any { prev ->
                val pn = numRe.find(prev)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
                val pu = unitRe.findAll(prev).lastOrNull()?.groupValues?.get(1)?.lowercase()
                pn != null && pn > 0 && n != null && u != null && u == pu && n / pn in 1.03..1.25
            }
            if (!salt) out.add(part)
        }
        return out
    }

    /** Total strength tokens, per-volume strengths normalised to "x per ml". Uses the same total as the card chip. */
    private fun tokens(r: SearchIdxRow): List<Tok> {
        val kept = parts(r)
        if (kept.isEmpty()) return emptyList()
        val total = kept.joinToString(" + ")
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
        // A suspension's strength is its amount per ml: "312.5 mg/5 ml" and "312 mg/5ml" are one
        // product even though the registry row also lists the ingredients that make it up.
        val pa = ta.filter { it.unit.endsWith("/ml") }
        val pb = tb.filter { it.unit.endsWith("/ml") }
        if (pa.isNotEmpty() && pb.isNotEmpty()) {
            return pa.size == pb.size && pa.indices.all { pa[it].unit == pb[it].unit && close(pa[it].value, pb[it].value) }
        }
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
