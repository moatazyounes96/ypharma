package com.younes.pharmadex.data

import android.content.Context

/**
 * The therapeutic directory, measured on the phone from the ATC classification itself.
 *
 * The screen used to draw 48 classes typed into the source, matched by an active-ingredient keyword.
 * The owner replaced it (25 Dec 2026): the list is ATC level 2 - ninety groups, each with the number
 * of products the pack really holds for it - and the names are the WHO's own, fetched from the
 * official ATC/DDD index and carried inside the signed search pack, with the Arabic marked as a
 * translation rather than an official name.
 *
 * Every number here is counted from `product.atc_code` in the medicines pack, and the list a row
 * opens is the same prefix read through the search index ([OfflineBundle.productsByAtc]), so the
 * number and the list cannot disagree.
 */
internal object AtcGroups {

    /** One row of the directory: the code, both names, and how many products carry it. */
    data class Group(
        val code: String,
        val nameEn: String,
        val nameAr: String,
        val products: Int,
        /** False when the WHO index has no entry for the code: the row says so instead of inventing one. */
        val named: Boolean,
    )

    /** A code the WHO index no longer carries: the row still shows its products, with no name. */
    const val UNKNOWN_AR = "غير معروف"
    const val UNKNOWN_EN = "Unknown group"

    /**
     * Level 2, heaviest first. Empty when the pack is not on the phone or carries no ATC code; the
     * screen then says the data is missing instead of drawing zeroes.
     */
    fun level2(ctx: Context): List<Group> {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
        return try {
            db.rawQuery(
                "SELECT substr(p.atc_code,1,3) AS code, COUNT(*) AS n, " +
                    "COALESCE(g.name_en,''), COALESCE(g.name_ar,'') " +
                    "FROM product p LEFT JOIN atc_group_names g ON g.code = substr(p.atc_code,1,3) " +
                    "WHERE p.atc_code IS NOT NULL AND p.atc_code<>'' " +
                    "GROUP BY code ORDER BY n DESC, g.name_en ASC",
                null,
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val code = c.getString(0).orEmpty()
                        val en = c.getString(2).orEmpty()
                        val ar = c.getString(3).orEmpty()
                        add(
                            Group(
                                code = code,
                                nameEn = en.ifBlank { UNKNOWN_EN },
                                nameAr = ar.ifBlank { UNKNOWN_AR },
                                products = c.getInt(1),
                                named = en.isNotBlank(),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
