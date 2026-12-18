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

    /** Which local pack an interaction read needs and does not have, or null when both are open. */
    fun missingPart(ctx: Context): DeviceDb.Part? {
        if (DeviceDb.catalogueDb(ctx) == null) return DeviceDb.Part.Medicines
        if (DeviceDb.interactionsDb(ctx) == null) return DeviceDb.Part.Interactions
        return null
    }

    /** The catalogue's own id for a legacy row number, or null when the pack has no such row. */
    fun productUuidForRow(ctx: Context, rowNo: Long): String? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        // product_identifier keys by yp_med and has no product_id column, and product is WITHOUT
        // ROWID, so the two reads this replaces threw and every lookup answered null - which the
        // leaflet's interactions section read as "this product has no label".
        val viaLegacy = try {
            staticDb.rawQuery(
                "SELECT p.product_id FROM product_identifier pi JOIN product p ON p.yp_med = pi.yp_med " +
                    "WHERE pi.scheme = 'legacy_row_id' AND pi.value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("YpPackRead", "product id for row $rowNo: ${e.message}")
            null
        }
        if (!viaLegacy.isNullOrBlank()) return viaLegacy
        return try {
            staticDb.rawQuery(
                "SELECT product_id FROM product WHERE CAST(legacy_row_id AS TEXT) = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("YpPackRead", "product row for row $rowNo: ${e.message}")
            null
        }
    }

    /**
     * The product's own active ingredients as the pack keys them, or null when the row is unknown.
     *
     * The caller wants numeric DDInter ingredient ids and no pack carries one any more:
     * product_ingredient keys its ingredients by yp_ing (a YP-ING code, or a uuid for an ingredient
     * that has no code yet), and the read this replaces asked for a column that no longer exists.
     * Codes are what a local read can honestly produce, so that is what this returns.
     */
    fun localIngredientCodesForRow(ctx: Context, rowNo: Long): List<String>? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            staticDb.rawQuery(
                "SELECT DISTINCT pi2.yp_ing FROM product_identifier pi " +
                    "JOIN product_ingredient pi2 ON pi2.yp_med = pi.yp_med " +
                    "WHERE pi.scheme = 'legacy_row_id' AND pi.value = ?",
                arrayOf(rowNo.toString()),
            ).use { c -> buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } } }
        } catch (e: Exception) {
            android.util.Log.w("YpPackRead", "ingredient codes for row $rowNo: ${e.message}")
            null
        }
    }

    /**
     * The same read in the shape the reminder screen still asks for. It answers null now: the pack
     * has no numeric ingredient id, and inventing one would put a wrong substance in a user's plan.
     */
    fun localIngredientIdsForRow(ctx: Context, rowNo: Long): List<Int>? {
        val codes = localIngredientCodesForRow(ctx, rowNo)
        if (codes != null) {
            android.util.Log.i("YpPackRead", "row $rowNo: ${codes.size} ingredient codes, no numeric ids in the pack")
        }
        return null
    }
}
