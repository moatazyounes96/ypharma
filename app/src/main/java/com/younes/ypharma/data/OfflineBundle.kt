package com.younes.ypharma.data

import android.content.Context
import com.younes.ypharma.CategoryLabels
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * The whole searchable catalogue, on the device.
 *
 * One gzip stream from the site, version-stamped and checksummed exactly like the name index:
 *
 * ```
 * {"format":"yp-bundle","format_version":1,"version":2026121301,"sections":{...}}
 * #products
 * id \t legacy_row \t dept \t name_en \t name_ar \t strength \t form_en \t form_ar \t company_id \t atc \t ing_en \t ing_ar
 * #ingredients
 * #interactions
 * #dose_rules
 * ```
 *
 * Why: search used to be seven server calls per query (one per department). A scan of 83,323 local
 * rows answers in milliseconds and costs no egress, and the database is touched only when the user
 * opens a result for its price, availability and leaflet — which is the rule the owner set on
 * 13 December 2026.
 *
 * The ranking tiers are the name index's, deliberately: exact name, name prefix, word prefix,
 * ingredient, contains. Two search surfaces that rank differently are the bug this avoids.
 */
internal object OfflineBundle {

    class Row(
        val productId: String?,
        val rowNo: Long,
        val dept: String?,
        val nameEn: String,
        val nameAr: String?,
        val strength: String?,
        val formEn: String?,
        val formAr: String?,
        val companyId: String?,
        val atc: String?,
        val ingEn: String?,
        val ingAr: String?,
    )

    private const val FILE = "bundle.v1.gz"
    private const val ASSET = "bundle.v1.dat"

    @Volatile private var rows: List<Row> = emptyList()

    val ready: Boolean get() = rows.isNotEmpty()
    val size: Int get() = rows.size

    fun parse(bytes: ByteArray): List<Row> =
        GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).useLines { parse(it) }

    fun parse(lines: Sequence<String>): List<Row> {
        val out = ArrayList<Row>(90000)
        var section = ""
        var first = true
        for (line in lines) {
            if (first) { first = false; continue }        // the JSON header
            if (line.startsWith("#")) { section = line.substring(1).trim(); continue }
            if (section != "products" || line.isBlank()) continue
            val p = line.split('\t')
            if (p.size < 12) continue
            val rowNo = p[1].trim().toLongOrNull() ?: 0L
            val nameEn = p[3].trim()
            if (nameEn.isBlank()) continue
            out += Row(
                productId = p[0].trim().takeIf { it.isNotEmpty() },
                rowNo = rowNo,
                dept = p[2].trim().takeIf { it.isNotEmpty() }?.let { CategoryLabels.normalizeDepartment(it) },
                nameEn = nameEn,
                nameAr = p[4].trim().takeIf { it.isNotEmpty() },
                strength = p[5].trim().takeIf { it.isNotEmpty() },
                formEn = p[6].trim().takeIf { it.isNotEmpty() },
                formAr = p[7].trim().takeIf { it.isNotEmpty() },
                companyId = p[8].trim().takeIf { it.isNotEmpty() },
                atc = p[9].trim().takeIf { it.isNotEmpty() },
                ingEn = p[10].trim().takeIf { it.isNotEmpty() },
                ingAr = p[11].trim().takeIf { it.isNotEmpty() },
            )
        }
        return out
    }

    /** Load the cached bundle, or the shipped one on a first launch. Never the network. */
    fun load(ctx: Context) {
        if (rows.isNotEmpty()) return
        val f = File(ctx.filesDir, FILE)
        val bytes = try {
            if (f.exists()) f.readBytes() else ctx.assets.open(ASSET).use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
        if (bytes != null) {
            rows = try { parse(bytes) } catch (_: Exception) { emptyList() }
        }
    }

    /**
     * The result list, from the device. Null when the bundle is not loaded, so a caller can fall back
     * to the server rather than show an empty screen as if nothing matched.
     */
    fun search(query: String, dept: String?, limit: Int = 40): List<SearchIdxRow>? {
        if (rows.isEmpty()) return null
        val q = query.trim()
        if (q.length < 2) return null
        val ql = q.lowercase()
        val target = dept?.let { CategoryLabels.normalizeDepartment(it) }
        val scored = ArrayList<Pair<Int, Row>>()
        for (r in rows) {
            if (target != null && r.dept != target) continue
            val tier = tier(ql, r) ?: continue
            scored += tier to r
        }
        scored.sortWith(compareBy({ it.first }, { it.second.nameEn.length }))
        return scored.take(limit).map { (t, r) ->
            SearchIdxRow(
                category = r.dept ?: "drugs",
                rowNo = r.rowNo,
                productId = r.productId,
                tradeNameEn = r.nameEn,
                tradeNameAr = r.nameAr,
                sEn = r.strength,
                sAr = r.strength,
                shortFormEn = r.formEn,
                shortFormAr = r.formAr,
                ingredientEn = r.ingEn,
                ingredientAr = r.ingAr,
            )
        }
    }

    /** The same five literal tiers the name index uses, and nothing else. */
    private fun tier(ql: String, r: Row): Int? {
        val en = r.nameEn.lowercase()
        return when {
            en == ql -> 0
            en.startsWith(ql) -> 1
            en.split(' ', '-', '/', '(').any { it.startsWith(ql) } -> 2
            r.ingEn?.lowercase()?.contains(ql) == true || r.ingAr?.contains(ql) == true -> 3
            en.contains(ql) -> 4
            r.nameAr?.contains(ql) == true -> 4
            else -> null
        }
    }
}
