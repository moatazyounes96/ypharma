package com.younes.pharmadex.data

import android.content.Context
import com.younes.pharmadex.data.v3.LeafletBlock
import com.younes.pharmadex.data.v3.LeafletSection
import com.younes.pharmadex.data.v3.PdLeaflet

/**
 * Reads product leaflet sections directly from the local leaflets pack ([DeviceDb.Part.Leaflets]),
 * with the old single leaflet file as the fallback. The five-pack build downloads leaflets.v1.db, so
 * asking for the old part by name made a phone holding 301 MB of leaflets read as "not installed".
 * (`leaflet.v1.db`), avoiding network requests whenever the leaflet pack is installed on the device.
 *
 * Schema (from `db/build_leaflet_pack.py`):
 *   leaflet(product_id TEXT PRIMARY KEY, blob BLOB)
 *   blob = zlib("section\x1f lang \x1f text" joined by "\x1e")
 */
internal object LocalLeaflet {

    private val SECTION_TITLES: Map<String, Pair<String, String>> = mapOf(
        "indications" to ("Indications" to "دواعي الاستعمال"),
        "contraindications" to ("Contraindications" to "موانع الاستعمال"),
        "dosage" to ("Dosage & Administration" to "الجرعة وطريقة الاستعمال"),
        "warnings" to ("Warnings & Precautions" to "تحذيرات واحتياطات"),
        "driving_machines" to ("Driving & Machines" to "القيادة وتشغيل الآلات"),
        "pregnancy" to ("Pregnancy & Lactation" to "الحمل والرضاعة"),
        "side_effects" to ("Side Effects" to "الأعراض الجانبية"),
        "interactions" to ("Drug Interactions" to "التداخلات الدوائية"),
        "overdose" to ("Overdose" to "الجرعة الزائدة"),
        "storage" to ("Storage" to "التخزين"),
        "claims" to ("Claims" to "الاستخدامات"),
        "description" to ("Description" to "الوصف"),
        "pharmacology" to ("Pharmacology" to "علم الأدوية"),
    )

    /** True when the local leaflet database is installed and readable. */
    fun isInstalled(ctx: Context): Boolean = DeviceDb.leafletsDb(ctx) != null

    /**
     * Loads sections for [productId] and [lang] ("ar" or "en") from the local leaflet pack.
     * Returns null when the leaflet pack is not installed or has no row for this product/language.
     */
    fun load(ctx: Context, productId: String, lang: String): List<LeafletSection>? {
        if (productId.isBlank()) return null
        val db = DeviceDb.leafletsDb(ctx) ?: return null
        val key = productId.trim()
        // Two pack shapes carry the same rows under different column names: the five-pack leaflets
        // file keys them by pd_med (schema 2, the file shipped since 17 Dec 2026), the older single
        // leaflet file by product_id. Asking the old name against the new pack throws "no such
        // column", and the catch below turned that into null - which the page reads as "no leaflet
        // text", so a verified 227 MB pack drew nothing at all. Ask the current shape first, then
        // the older one; the key value is the same product UUID in both.
        // Three shapes, in the order they cost: the key as given (a code-keyed pack, or a caller
        // that already resolved the code), the older single-file pack keyed by product_id, and the
        // case this was missing - a caller holding the product UUID while the pack is keyed by the
        // PD code. The third step reads the code off the catalogue's product row, which is the same
        // dual read the ingredient queries use.
        val blob = readBlob(db, "SELECT blob FROM leaflet WHERE pd_med = ? LIMIT 1", key)
            ?: readBlob(db, "SELECT blob FROM leaflet WHERE product_id = ? LIMIT 1", key)
            ?: catalogueCode(ctx, key)?.let { readBlob(db, "SELECT blob FROM leaflet WHERE pd_med = ? LIMIT 1", it) }
        if (blob == null) {
            // Three shapes asked and none answered. Say so with the key in hand: a pack whose key
            // column moves again should show up in a log sweep, not as an empty leaflet page.
            android.util.Log.i("PdPackRead", "leaflet: no row for key $key in any of the three shapes")
            return null
        }
        return parseBlob(blob, lang)
    }

    /** The product's own PD code, from the catalogue row the caller's product id points at. */
    private fun catalogueCode(ctx: Context, productId: String): String? = try {
        DeviceDb.catalogueDb(ctx)?.rawQuery(
            "SELECT pd_med FROM product WHERE pd_med = ? LIMIT 1",
            arrayOf(productId),
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) {
        null
    }

    /** One keyed blob read; null when the pack has no such column or no such row. */
    private fun readBlob(db: DeviceDb.DbHandle, sql: String, key: String): ByteArray? = try {
        db.rawQuery(sql, arrayOf(key)).use { c -> if (c.moveToFirst()) c.getBlob(0) else null }
    } catch (e: Exception) {
        // Usually the older shape's column on a newer pack, which is why this is debug and not a
        // warning; the miss above is what a sweep should count.
        android.util.Log.d("PdPackRead", "leaflet read: ${e.message}")
        null
    }

    /** Pure decoder for unit testing without SQLite. */
    internal fun parseBlob(blob: ByteArray, lang: String): List<LeafletSection>? {
        if (blob.isEmpty()) return null
        val wantLang = lang.trim().lowercase()
        val decoded = try {
            String(PdLeaflet.inflateZlib(blob), Charsets.UTF_8)
        } catch (_: Exception) {
            return null
        }
        val sections = ArrayList<LeafletSection>()
        for (entry in decoded.split('\u001E')) {
            if (entry.isEmpty()) continue
            val parts = entry.split('\u001F', limit = 3)
            if (parts.size < 3) continue
            val code = parts[0].trim()
            val entryLang = parts[1].trim().lowercase()
            val text = parts[2].trim()
            if (code.isEmpty() || entryLang != wantLang || text.isEmpty()) continue
            val (nameEn, nameAr) = SECTION_TITLES[code] ?: (code to code)
            val blocks = text.split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { LeafletBlock("p", it) }
            if (blocks.isNotEmpty()) {
                sections.add(LeafletSection(code = code, nameEn = nameEn, nameAr = nameAr, blocks = blocks))
            }
        }
        return sections.takeIf { it.isNotEmpty() }
    }
}
