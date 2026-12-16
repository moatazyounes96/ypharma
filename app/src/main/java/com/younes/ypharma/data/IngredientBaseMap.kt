package com.younes.ypharma.data

import android.database.sqlite.SQLiteDatabase

/**
 * The ingredient base map, read from the static pack.
 *
 * The interaction tables record a pair against one ingredient row. The catalogue links a product to
 * whichever row the leaflet named, which is often a salt, a hydrate or a misspelt variant of that same
 * substance (calcium carbonate, chromium picolinate, alendronate sodium trihydrate). This map answers
 * which id the interaction tables should be asked about, so a pair recorded on the base substance
 * reaches the products linked to its salts, while the product keeps its own row for display.
 *
 * A row with no mapping answers with the id it was given, and a pack that predates the map (or a read
 * that fails) leaves every id as its own base, so nothing is ever dropped by this step.
 */
internal object IngredientBaseMap {

    /** Every id mapped to the id to query: its base when the pack records one, itself otherwise. */
    fun resolve(staticDb: SQLiteDatabase, ids: Collection<String>): Map<String, String> {
        if (ids.isEmpty()) return emptyMap()
        val out = HashMap<String, String>(ids.size)
        for (id in ids) out[id] = id
        val marks = ids.joinToString(",") { "?" }
        try {
            staticDb.rawQuery(
                "SELECT variant_ingredient_id, base_ingredient_id FROM ingredient_base_map " +
                    "WHERE variant_ingredient_id IN ($marks)",
                ids.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val variant = c.getString(0) ?: continue
                    val base = c.getString(1) ?: continue
                    if (base.isNotBlank()) out[variant] = base
                }
            }
        } catch (_: Exception) {
            // No map in this pack: every ingredient stays its own base.
        }
        return out
    }
}
