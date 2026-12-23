package com.younes.pharmadex.data

import android.content.Context

/**
 * The interaction read for the five-pack build.
 *
 * The five packs split the data differently from the single changing file the app grew up on: the
 * pairs live in the interactions pack keyed by the file's own codes (`interaction_pair.pd_ing_a` /
 * `pd_ing_b`, with a ready-made `v_medicine_interactions` view per product code), the product and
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
            DeviceDb.hasDatabase(ctx, DeviceDb.Part.Medicines)

    // ---------------------------------------------------------------- catalogue side

    private fun hasColumn(db: DeviceDb.DbHandle, table: String, column: String): Boolean = try {
        db.rawQuery("SELECT $column FROM $table LIMIT 1", null).use { true }
    } catch (_: Exception) {
        false
    }

    /** The product row this read starts from: its code in the interactions file, its name, and the
     *  file's own reason for leaving it unlinked, when it recorded one. */
    private class Head(val medCode: String, val name: String, val gapReason: String?)

    /**
     * The product's key in the interactions file, from the search row number.
     *
     * Two catalogue shapes exist: the medicines pack keys product_identifier by pd_med (its value is
     * the legacy row id), the static pack keys it by product_id. Both are answered here; the legacy
     * row id is never assumed to equal a rowid.
     */
    private fun medCodeForRow(catalogue: DeviceDb.DbHandle, rowNo: Long): String? {
        val byCode = hasColumn(catalogue, "product_identifier", "pd_med")
        if (byCode) {
            return try {
                catalogue.rawQuery(
                    "SELECT pd_med FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                    arrayOf(rowNo.toString()),
                ).use { c -> if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null }
            } catch (_: Exception) {
                null
            }
        }
        val pid = try {
            catalogue.rawQuery(
                "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null }
        } catch (_: Exception) {
            null
        } ?: return null
        return try {
            catalogue.rawQuery("SELECT pd_med FROM product WHERE pd_med = ? LIMIT 1", arrayOf(pid))
                .use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0)?.takeIf { it.isNotBlank() } else null }
        } catch (_: Exception) {
            null
        } ?: pid
    }

    private fun head(ctx: Context, rowNo: Long): Head? {
        val catalogue = DeviceDb.catalogueDb(ctx) ?: return null
        val med = medCodeForRow(catalogue, rowNo) ?: return null
        return headOf(catalogue, med)
    }

    /**
     * The same head, reached by the product's own code instead of a row number.
     *
     * The search card carries the product's code (`pd_med`) beside the row number, and the code is
     * the identity that survives a renumbered pack: the row number is the search index's own, and a
     * pack that renumbers it made every row-number lookup answer "not a product in the catalogue"
     * (his report of 23 Dec 2026, row 29769). Reading by the code removes that dependency entirely.
     */
    private fun headForProduct(ctx: Context, productId: String?): Head? {
        val catalogue = DeviceDb.catalogueDb(ctx) ?: return null
        val med = productId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return headOf(catalogue, med)
    }

    private fun headOf(catalogue: DeviceDb.DbHandle, med: String): Head? {
        var name = ""
        var found = false
        val byCode = hasColumn(catalogue, "product", "pd_med")
        try {
            val sql = if (byCode) {
                "SELECT trade_name_en FROM product WHERE pd_med = ? LIMIT 1"
            } else {
                "SELECT trade_name_en FROM product WHERE product_id = ? LIMIT 1"
            }
            catalogue.rawQuery(sql, arrayOf(med)).use { c ->
                if (c.moveToFirst()) {
                    found = true
                    name = c.getString(0) ?: ""
                }
            }
        } catch (_: Exception) {
            // The name is cosmetic here; the codes below are what the read needs.
        }
        // A code the catalogue does not carry is the answer "no such product", not a product with
        // an empty name: the caller turns that into the no-data card instead of reading on.
        if (!found) return null
        val gap = try {
            val sql = if (hasColumn(catalogue, "product_ingredient_gap", "pd_med")) {
                "SELECT reason FROM product_ingredient_gap WHERE pd_med = ? LIMIT 1"
            } else {
                "SELECT reason FROM product_ingredient_gap WHERE product_id = ? LIMIT 1"
            }
            catalogue.rawQuery(sql, arrayOf(med)).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
        return Head(med, name, gap)
    }

    /**
     * The product's own substances, with the code the interactions file keys them by.
     *
     * The medicines pack keys `product_ingredient` by codes (pd_med, pd_ing); the static pack keys it
     * by the legacy ids. Both are read here so the same code works on either catalogue.
     */
    private fun ownIngredients(ctx: Context, medCode: String): List<InteractionSubstance> {
        val catalogue = DeviceDb.catalogueDb(ctx) ?: return emptyList()
        val byCode = hasColumn(catalogue, "product_ingredient", "pd_med")
        val sql = if (byCode) {
            "SELECT i.pd_ing, i.inn_name, i.inn_name_ar FROM product_ingredient pi " +
                "JOIN ingredient i ON i.pd_ing = pi.pd_ing WHERE pi.pd_med = ?"
        } else {
            "SELECT i.pd_ing, i.inn_name, i.inn_name_ar FROM product_ingredient pi " +
                "JOIN ingredient i ON i.ingredient_id = pi.ingredient_id " +
                "JOIN product p ON p.product_id = pi.product_id WHERE p.pd_med = ?"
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
            "SELECT 1 FROM interaction_pair WHERE pd_ing_a = ? OR pd_ing_b = ? LIMIT 1",
            arrayOf(code, code),
        ).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    private fun checkedNone(db: DeviceDb.DbHandle, code: String): String? = try {
        db.rawQuery("SELECT reason FROM interaction_checked_none WHERE pd_ing = ? LIMIT 1", arrayOf(code))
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
        /** The row's own language: the pack stores one text row per pair, in one language. */
        val textLang: String? = null,
        /** The Arabic mechanism and management, filled for the rows that carry both languages. */
        val descriptionAr: String? = null,
        val recommendationAr: String? = null,
        /**
         * `interaction_text.provenance`: how the row's text came to exist. The DDInter rows carry a
         * severity-level definition rather than a sentence written for this pair, and the screen
         * says so (pack agent, 19 Dec 2026).
         */
        val provenance: String? = null,
        /**
         * `interaction_text.evidence_level`: where the wording itself comes from. 'label-derived' is
         * the row whose sentence was lifted from one product's leaflet - the aspirin x paracetamol
         * row quotes COMBOGESIC that way. The screen read `provenance` for this and that column is
         * empty on exactly those rows, so the label flag never reached the row and the sentence kept
         * being quoted as if it were the pair's own (his verdicts on 1.0.62, 22 Dec 2026).
         */
        val evidenceLevel: String? = null,
    )

    /**
     * The pairs recorded against a product, one row per partner substance.
     *
     * The pack's own v_medicine_interactions view joins medicine_ingredients to interaction_pair on
     * both sides and multiplies: one product answers 5,047 rows there for a few hundred partners, and
     * the view has no index on med_code, so asking it by product scans 15.6 million rows. This asks
     * the base tables instead, on the two indexes the pack does carry (medicine_ingredients.med_code,
     * interaction_pair.pd_ing_a / pd_ing_b), and collapses the duplicates with DISTINCT.
     */
    private fun pairs(db: DeviceDb.DbHandle, medCode: String): List<PairRow> =
        // The pack grows a column group at a time: provenance came after the language columns, and a
        // pack older than either still has to answer. The widest question is asked first and one
        // group is dropped per refusal, so a device holding an older pack loses the newer column
        // instead of the whole list. The six-column question is what every pack has answered.
        queryPairs(db, medCode, "t.text_lang, t.mechanism_ar, t.management_ar, t.provenance, t.evidence_level")
            ?: queryPairs(db, medCode, "t.text_lang, t.mechanism_ar, t.management_ar, t.provenance")
            ?: queryPairs(db, medCode, "t.text_lang, t.mechanism_ar, t.management_ar")
            ?: legacyPairs(db, medCode)

    /** The pairs recorded against a product, or null when this pack does not carry [columns]. */
    private fun queryPairs(db: DeviceDb.DbHandle, medCode: String, columns: String): List<PairRow>? {
        val sql =
            "SELECT p.pd_ing_b AS code, t.severity_code, t.display_grade, t.mechanism, t.management, s.source_name, " +
                columns + " " +
                "FROM medicine_ingredients mi " +
                "JOIN interaction_pair p ON p.pd_ing_a = mi.ing_code " +
                "LEFT JOIN interaction_text t ON t.text_id = p.text_id " +
                "LEFT JOIN interaction_source s ON s.source_id = t.source_id " +
                "WHERE mi.med_code = ? " +
                "UNION " +
                "SELECT p.pd_ing_a, t.severity_code, t.display_grade, t.mechanism, t.management, s.source_name, " +
                columns + " " +
                "FROM medicine_ingredients mi " +
                "JOIN interaction_pair p ON p.pd_ing_b = mi.ing_code " +
                "LEFT JOIN interaction_text t ON t.text_id = p.text_id " +
                "LEFT JOIN interaction_source s ON s.source_id = t.source_id " +
                "WHERE mi.med_code = ?"
        return try {
            val out = LinkedHashMap<String, PairRow>()
            db.rawQuery(sql, arrayOf(medCode, medCode)).use { c ->
                val cols = c.columnCount
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    if (out.containsKey(code)) continue
                    out[code] = PairRow(
                        code = code,
                        nameAr = null,
                        severityStd = if (c.isNull(1)) null else c.getString(1),
                        severityAr = if (c.isNull(2)) null else c.getString(2),
                        description = if (c.isNull(3)) null else c.getString(3),
                        recommendation = if (c.isNull(4)) null else c.getString(4),
                        source = if (c.isNull(5)) null else c.getString(5),
                        textLang = if (cols > 6 && !c.isNull(6)) c.getString(6) else null,
                        descriptionAr = if (cols > 7 && !c.isNull(7)) c.getString(7) else null,
                        recommendationAr = if (cols > 8 && !c.isNull(8)) c.getString(8) else null,
                        provenance = if (cols > 9 && !c.isNull(9)) c.getString(9) else null,
                        evidenceLevel = if (cols > 10 && !c.isNull(10)) c.getString(10) else null,
                    )
                }
            }
            out.values.toList()
        } catch (_: Exception) {
            null
        }
    }

    /** The same pairs, for a pack that predates the language columns. */
    private fun legacyPairs(db: DeviceDb.DbHandle, medCode: String): List<PairRow> {
        val out = LinkedHashMap<String, PairRow>()
        val sql =
            "SELECT p.pd_ing_b AS code, t.severity_code, t.display_grade, t.mechanism, t.management, s.source_name " +
                "FROM medicine_ingredients mi " +
                "JOIN interaction_pair p ON p.pd_ing_a = mi.ing_code " +
                "LEFT JOIN interaction_text t ON t.text_id = p.text_id " +
                "LEFT JOIN interaction_source s ON s.source_id = t.source_id " +
                "WHERE mi.med_code = ? " +
                "UNION " +
                "SELECT p.pd_ing_a, t.severity_code, t.display_grade, t.mechanism, t.management, s.source_name " +
                "FROM medicine_ingredients mi " +
                "JOIN interaction_pair p ON p.pd_ing_b = mi.ing_code " +
                "LEFT JOIN interaction_text t ON t.text_id = p.text_id " +
                "LEFT JOIN interaction_source s ON s.source_id = t.source_id " +
                "WHERE mi.med_code = ?"
        return try {
            db.rawQuery(sql, arrayOf(medCode, medCode)).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    if (out.containsKey(code)) continue
                    out[code] = PairRow(
                        code = code,
                        nameAr = null,
                        severityStd = if (c.isNull(1)) null else c.getString(1),
                        severityAr = if (c.isNull(2)) null else c.getString(2),
                        description = if (c.isNull(3)) null else c.getString(3),
                        recommendation = if (c.isNull(4)) null else c.getString(4),
                        source = if (c.isNull(5)) null else c.getString(5),
                    )
                }
            }
            out.values.toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** The partner substance's own names, which the pair table does not carry. */
    private fun substanceNames(db: DeviceDb.DbHandle, codes: List<String>): Map<String, Pair<String?, String?>> {
        if (codes.isEmpty()) return emptyMap()
        val out = HashMap<String, Pair<String?, String?>>()
        val placeholders = codes.joinToString(",") { "?" }
        try {
            db.rawQuery(
                "SELECT code, name_en, name_ar FROM interaction_substance WHERE code IN ($placeholders)",
                codes.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    out[code] = (c.getString(1) ?: "") to (if (c.isNull(2)) null else c.getString(2))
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

    fun profileForRow(ctx: Context, rowNo: Long, productId: String? = null): ProfileLookup? {
        if (!available(ctx)) return null
        val db = interactions(ctx) ?: return null
        // The code first: it is the identity the pack is keyed by. The row number stays as the
        // fallback for callers that only carry one.
        val h = headForProduct(ctx, productId) ?: head(ctx, rowNo)
        if (h == null) {
            // Not an error: a cosmetic or a device is simply not in the medicines catalogue, and a
            // row the pack has dropped is the same answer. One line in the log, never a dead tool.
            android.util.Log.w(
                "PdInteractions",
                "no catalogue row for productId=$productId rowNo=$rowNo: no interaction data",
            )
            return ProfileLookup.NoData(rowNo, productId)
        }

        val arabicUi = com.younes.pharmadex.AppSettings.language == com.younes.pharmadex.AppLanguage.ARABIC
        val own = ownIngredients(ctx, h.medCode)
        val allRows = pairs(db, h.medCode)
        val names = substanceNames(db, allRows.map { it.code })
        // A fixed combination's own two substances are a pair in the file. Warning the product
        // against itself is never right, so those rows are dropped here, before the counts the
        // ring, the pill and the risk strip read are built.
        val rows = allRows.filterNot { isOwnIngredientPair(it.code, names[it.code]?.first, own) }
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
                nameEn = names[p.code]?.first ?: "",
                nameAr = p.nameAr ?: names[p.code]?.second,
                code = p.code,
                severity = p.severityAr?.takeIf { it.isNotBlank() } ?: p.severityStd ?: "",
                // The language the reader chose decides which column is read, not which column comes
                // first: an Arabic screen takes the Arabic wording when the row carries it, and an
                // English screen keeps the row's own text. The pack holds one text row per pair -
                // 350,876 of them Arabic and 106,706 English - so a pair with only Arabic text
                // still shows Arabic on an English screen; that is the pack's coverage, not a
                // column-order accident (main, 19 Dec 2026).
                mechanism = if (arabicUi) p.descriptionAr ?: p.description else p.description,
                management = if (arabicUi) p.recommendationAr ?: p.recommendation else p.recommendation,
                citation = null,
                sourceName = p.source ?: dataset,
                sourceUrl = null,
                evidenceLevel = p.evidenceLevel ?: p.provenance,
                lowEvidence = false,
                withinProduct = own.any { it.code == p.code },
                textLang = p.textLang,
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

    fun summaryForRow(ctx: Context, rowNo: Long, productId: String? = null): RowInteractionSummary? {
        val loaded = profileForRow(ctx, rowNo, productId) as? ProfileLookup.Loaded ?: return null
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
