package com.younes.ypharma.data

import android.content.Context

/**
 * The interaction read for the five-pack build.
 *
 * The five packs split the data differently from the single changing file the app grew up on: the
 * pairs live in the interactions pack keyed by the file's own codes (`interaction_pair.yp_ing_a` /
 * `yp_ing_b`, with a ready-made `v_medicine_interactions` view per product code), the product and
 * ingredient codes live in the medicines pack, and the dose rules live in the doses pack. The older
 * readers open the changing part by name and ask for `ingredient_a_id` and `rule_id`, which the
 * shipped pack does not have, so on a phone that downloaded the five packs every one of them came
 * back empty: the counts line said 0 pairs and 0 dose rules, every search row said "not covered",
 * and the profile never left "reading the interactions file".
 *
 * This reads the shipped schema. The old readers stay for a phone that still holds the old changing
 * file; [ClinicalReference] asks this one first and falls back to them.
 *
 * Nothing here writes, and no schema is touched.
 */
internal object LocalInteractionsFivePack {

    /** True when the pack this reads is on the phone, so the caller may prefer it over the old path. */
    fun available(ctx: Context): Boolean =
        DeviceDb.hasDatabase(ctx, DeviceDb.Part.Interactions) &&
            (DeviceDb.hasDatabase(ctx, DeviceDb.Part.Medicines) || DeviceDb.hasDatabase(ctx, DeviceDb.Part.Static))

    // ---------------------------------------------------------------- catalogue side

    private fun hasColumn(db: DeviceDb.DbHandle, table: String, column: String): Boolean = try {
        db.rawQuery("SELECT $column FROM $table LIMIT 1", null).use { true }
    } catch (_: Exception) {
        false
    }

    private fun rowProductId(catalogue: DeviceDb.DbHandle, rowNo: Long): String? {
        try {
            catalogue.rawQuery(
                "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c ->
                val v = if (c.moveToFirst()) c.getString(0) else null
                if (!v.isNullOrBlank()) return v
            }
        } catch (_: Exception) {
            // A pack without the identifier table still answers from the row id below.
        }
        return try {
            catalogue.rawQuery("SELECT product_id FROM product WHERE rowid = ? LIMIT 1", arrayOf(rowNo.toString()))
                .use { c -> if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null }
        } catch (_: Exception) {
            null
        }
    }

    private class Head(val medCode: String, val name: String, val gapReason: String?)

    private fun head(ctx: Context, rowNo: Long): Head? {
        val catalogue = DeviceDb.catalogueDb(ctx) ?: return null
        val pid = rowProductId(catalogue, rowNo) ?: return null
        var med = pid
        var name = ""
        try {
            catalogue.rawQuery("SELECT yp_med, trade_name_en FROM product WHERE product_id = ? LIMIT 1", arrayOf(pid))
                .use { c ->
                    if (c.moveToFirst()) {
                        val code = if (c.isNull(0)) null else c.getString(0)
                        if (!code.isNullOrBlank()) med = code
                        name = c.getString(1) ?: ""
                    }
                }
        } catch (_: Exception) {
            // No yp_med column: the product id is the key the interactions file uses for it.
        }
        val gap = try {
            catalogue.rawQuery(
                "SELECT reason FROM product_ingredient_gap WHERE product_id = ? LIMIT 1",
                arrayOf(pid),
            ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        return Head(med, name, gap)
    }

    /**
     * The product's own substances, with the code the interactions file keys them by.
     *
     * The medicines pack keys `product_ingredient` by codes (yp_med, yp_ing); the static pack keys it
     * by the legacy ids. Both are read here so the same code works on either catalogue.
     */
    private fun ownIngredients(ctx: Context, medCode: String): List<InteractionSubstance> {
        val catalogue = DeviceDb.catalogueDb(ctx) ?: return emptyList()
        val byCode = hasColumn(catalogue, "product_ingredient", "yp_med")
        val sql = if (byCode) {
            "SELECT i.yp_ing, i.inn_name, i.inn_name_ar FROM product_ingredient pi " +
                "JOIN ingredient i ON i.yp_ing = pi.yp_ing WHERE pi.yp_med = ?"
        } else {
            "SELECT i.yp_ing, i.inn_name, i.inn_name_ar FROM product_ingredient pi " +
                "JOIN ingredient i ON i.ingredient_id = pi.ingredient_id " +
                "JOIN product p ON p.product_id = pi.product_id WHERE p.yp_med = ?"
        }
        val out = ArrayList<InteractionSubstance>()
        try {
            catalogue.rawQuery(sql, arrayOf(medCode)).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                    out.add(
                        InteractionSubstance(
                            ingredientId = code,
                            nameEn = c.getString(1) ?: "",
                            nameAr = if (c.isNull(2)) null else c.getString(2),
                            code = code,
                            covered = false,
                            checkedNone = false,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return out
    }

    // ---------------------------------------------------------------- interactions side

    private fun interactions(ctx: Context): DeviceDb.DbHandle? = DeviceDb.open(ctx, DeviceDb.Part.Interactions)

    /** True when the pair file records anything for this substance, on either side of a pair. */
    private fun covered(db: DeviceDb.DbHandle, code: String): Boolean = try {
        db.rawQuery(
            "SELECT 1 FROM interaction_pair WHERE yp_ing_a = ? OR yp_ing_b = ? LIMIT 1",
            arrayOf(code, code),
        ).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    private fun checkedNone(db: DeviceDb.DbHandle, code: String): String? = try {
        db.rawQuery("SELECT reason FROM interaction_checked_none WHERE yp_ing = ? LIMIT 1", arrayOf(code))
            .use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
    } catch (_: Exception) {
        null
    }

    private class PairRow(
        val code: String,
        val nameAr: String?,
        val severityStd: String?,
        val severityAr: String?,
        val description: String?,
        val recommendation: String?,
        val source: String?,
    )

    private fun pairs(db: DeviceDb.DbHandle, medCode: String): List<PairRow> {
        val out = ArrayList<PairRow>()
        try {
            db.rawQuery(
                "SELECT interacting_code, interacting_name, severity_std, severity_ar, description, " +
                    "recommendation, source FROM v_medicine_interactions WHERE med_code = ?",
                arrayOf(medCode),
            ).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    out.add(
                        PairRow(
                            code = code,
                            nameAr = if (c.isNull(1)) null else c.getString(1),
                            severityStd = if (c.isNull(2)) null else c.getString(2),
                            severityAr = if (c.isNull(3)) null else c.getString(3),
                            description = if (c.isNull(4)) null else c.getString(4),
                            recommendation = if (c.isNull(5)) null else c.getString(5),
                            source = if (c.isNull(6)) null else c.getString(6),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return out
    }

    /** English names for the partner codes, which the view carries only in Arabic. */
    private fun englishNames(db: DeviceDb.DbHandle, codes: List<String>): Map<String, String> {
        if (codes.isEmpty()) return emptyMap()
        val out = HashMap<String, String>()
        val placeholders = codes.joinToString(",") { "?" }
        try {
            db.rawQuery(
                "SELECT code, name_en FROM interaction_substance WHERE code IN ($placeholders)",
                codes.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    out[code] = c.getString(1) ?: ""
                }
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return out
    }

    private fun sourceFacts(db: DeviceDb.DbHandle): Triple<String, String, String> = try {
        db.rawQuery("SELECT source_name, source_licence, source_attribution FROM interaction_source LIMIT 1", null)
            .use { c ->
                if (c.moveToFirst()) {
                    Triple(c.getString(0) ?: "", c.getString(1) ?: "", c.getString(2) ?: "")
                } else {
                    Triple("", "", "")
                }
            }
    } catch (_: Exception) {
        Triple("", "", "")
    }

    // ---------------------------------------------------------------- the two answers the screens ask

    fun profileForRow(ctx: Context, rowNo: Long): ProfileLookup? {
        if (!available(ctx)) return null
        val db = interactions(ctx) ?: return null
        val h = head(ctx, rowNo) ?: return ProfileLookup.Failed("row $rowNo is not a product in the catalogue")

        val own = ownIngredients(ctx, h.medCode)
        val rows = pairs(db, h.medCode)
        val names = englishNames(db, rows.map { it.code }.distinct())
        val (dataset, licence, attribution) = sourceFacts(db)

        var checkedNoneReason: String? = null
        val substances = own.map { s ->
            val reason = checkedNone(db, s.code ?: "")
            if (reason != null && checkedNoneReason == null) checkedNoneReason = reason
            s.copy(covered = covered(db, s.code ?: ""), checkedNone = reason != null)
        }

        val partners = rows.map { p ->
            InteractionPartner(
                ingredientId = p.code,
                nameEn = names[p.code] ?: "",
                nameAr = p.nameAr,
                code = p.code,
                severity = p.severityAr?.takeIf { it.isNotBlank() } ?: p.severityStd ?: "",
                mechanism = p.description,
                management = p.recommendation,
                citation = null,
                sourceName = p.source ?: dataset,
                sourceUrl = null,
                evidenceLevel = null,
                provenance = null,
                lowEvidence = false,
                classWarnings = emptyList(),
                withinProduct = own.any { it.code == p.code },
            )
        }

        return ProfileLookup.Loaded(
            InteractionProfile(
                productId = rowNo,
                productName = h.name,
                productCode = h.medCode,
                ingredients = substances,
                partners = partners,
                gapReason = h.gapReason,
                dataset = dataset,
                licence = licence,
                attribution = attribution,
                checkedNoneReason = checkedNoneReason,
            ),
        )
    }

    fun summaryForRow(ctx: Context, rowNo: Long): RowInteractionSummary? {
        val loaded = profileForRow(ctx, rowNo) as? ProfileLookup.Loaded ?: return null
        val p = loaded.profile
        val counts = HashMap<String, Int>()
        p.partners.forEach { counts[it.severity] = (counts[it.severity] ?: 0) + 1 }
        return RowInteractionSummary(
            linked = p.ingredients.isNotEmpty(),
            covered = p.partners.isNotEmpty() || p.ingredients.any { it.covered },
            partners = p.partners.size,
            severityCounts = counts,
            checkedNone = p.checkedNone.isNotEmpty(),
        )
    }
}
