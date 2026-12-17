package com.younes.ypharma.data

import android.content.Context

/**
 * Offline drug-interaction lookup backed by [DeviceDb.Part.Medicines] (products & active ingredients)
 * and the interactions pack (`interaction_pair` + `interaction_text`).
 *
 * Returns null only when the required local databases are not installed on the device, allowing the
 * caller to fall back to the network path if online. When both files are present, answers 100%
 * offline with zero network traffic.
 */
internal object LocalInteractions {

    private data class ProdInfo(
        val rowNo: Long,
        val productId: String,
        val nameEn: String,
        val ingredients: List<IngInfo>,
        val gapReason: String? = null,
    )

    private data class IngInfo(
        val id: String,
        val nameEn: String,
        val nameAr: String?,
        // 'owner_spelling_unverified' when the Arabic name is the owner's own spelling rather than an
        // official Arabic name. Null on packs that predate the column.
        val nameSource: String? = null,
    )

    /** Which local pack an interaction read needs and does not have, or null when both are open. */
    fun missingPart(ctx: Context): DeviceDb.Part? {
        if (DeviceDb.catalogueDb(ctx) == null) return DeviceDb.Part.Medicines
        if (DeviceDb.interactionsDb(ctx) == null) return DeviceDb.Part.Interactions
        return null
    }

    /** The catalogue's own id for a legacy row number, or null when the static pack has no such row. */
    fun productUuidForRow(ctx: Context, rowNo: Long): String? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val viaLegacy = try {
            staticDb.rawQuery(
                "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        if (!viaLegacy.isNullOrBlank()) return viaLegacy
        return try {
            staticDb.rawQuery(
                "SELECT product_id FROM product WHERE rowid = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Resolves active ingredient IDs for a product from local [DeviceDb.Part.Medicines] without
     * making any network request (used by Reminders to avoid leaking user medications).
     */
    fun localIngredientIdsForRow(ctx: Context, rowNo: Long): List<Int>? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            val pid = staticDb.rawQuery(
                "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return null
            val out = ArrayList<Int>()
            staticDb.rawQuery(
                "SELECT ingredient_id FROM product_ingredient WHERE product_id = ?",
                arrayOf(pid),
            ).use { c ->
                while (c.moveToNext()) {
                    c.getString(0)?.toIntOrNull()?.let { out.add(it) }
                }
            }
            out
        } catch (_: Exception) {
            null
        }
    }
}
