package com.younes.ypharma.data

import android.content.Context

/**
 * The product-level interaction read the redesigned screen needs.
 *
 * [LocalInteractions.interactionsForProducts] answers "what do these medicines record between each
 * other", which is the question the old screen asked. The screen the owner specified on 17 Dec asks
 * a different one: for one medicine, every substance the file records an interaction with. That is
 * the same two files and the same tables, read once for one product, so it is an addition beside the
 * existing read rather than a change to it. Nothing here writes, and no schema is touched.
 */
internal fun LocalInteractions.profileForRow(ctx: Context, rowNo: Long): ProfileLookup? {
    val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
    val changingDb = DeviceDb.open(ctx, DeviceDb.Part.Changing) ?: return null
    val pid = LocalInteractions.productUuidForRow(ctx, rowNo)
        ?: return ProfileLookup.Failed("row $rowNo is not a product in the catalogue")

    return try {
        // The two code columns arrived after the first packs, so a pack that predates them answers
        // the probe with an error and the profile simply carries no codes instead of failing.
        val hasYpIng = try {
            staticDb.rawQuery("SELECT yp_ing FROM ingredient LIMIT 1", null).use { true }
        } catch (_: Exception) {
            false
        }
        val hasYpMed = try {
            staticDb.rawQuery("SELECT yp_med FROM product LIMIT 1", null).use { true }
        } catch (_: Exception) {
            false
        }

        var productName = ""
        var productCode: String? = null
        staticDb.rawQuery(
            "SELECT trade_name_en" + (if (hasYpMed) ", yp_med" else "") +
                " FROM product WHERE product_id = ? LIMIT 1",
            arrayOf(pid),
        ).use { c ->
            if (c.moveToFirst()) {
                productName = c.getString(0) ?: ""
                if (hasYpMed && !c.isNull(1)) productCode = c.getString(1)?.takeIf { it.isNotBlank() }
            }
        }

        val gapReason = try {
            staticDb.rawQuery(
                "SELECT reason FROM product_ingredient_gap WHERE product_id = ? LIMIT 1",
                arrayOf(pid),
            ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }

        // The product's own ingredients, with the code each one carries in the file.
        val ingredients = ArrayList<InteractionSubstance>()
        staticDb.rawQuery(
            "SELECT i.ingredient_id, i.inn_name, i.inn_name_ar" + (if (hasYpIng) ", i.yp_ing" else "") +
                " FROM product_ingredient pi JOIN ingredient i ON i.ingredient_id = pi.ingredient_id" +
                " WHERE pi.product_id = ?",
            arrayOf(pid),
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                ingredients.add(
                    InteractionSubstance(
                        ingredientId = id,
                        nameEn = c.getString(1) ?: "",
                        nameAr = if (c.isNull(2)) null else c.getString(2),
                        code = if (hasYpIng && !c.isNull(3)) c.getString(3)?.takeIf { it.isNotBlank() } else null,
                        covered = false,
                        checkedNone = false,
                    ),
                )
            }
        }

        if (ingredients.isEmpty()) {
            return ProfileLookup.Loaded(
                InteractionProfile(
                    productId = rowNo,
                    productName = productName,
                    productCode = productCode,
                    ingredients = emptyList(),
                    partners = emptyList(),
                    gapReason = gapReason,
                    dataset = "",
                    licence = "",
                    attribution = "",
                    checkedNoneReason = null,
                ),
            )
        }

        val ids = ingredients.map { it.ingredientId }
        val placeholders = ids.joinToString(",") { "?" }
        val pairArgs = (ids + ids).toTypedArray()

        // Which of the product's ingredients the pair file covers at all, and which it records as
        // checked with nothing found. Two different answers, and the screen prints them differently.
        val covered = HashSet<String>()
        changingDb.rawQuery(
            "SELECT DISTINCT ingredient_a_id FROM interaction_pair WHERE ingredient_a_id IN ($placeholders) " +
                "UNION SELECT DISTINCT ingredient_b_id FROM interaction_pair WHERE ingredient_b_id IN ($placeholders)",
            pairArgs,
        ).use { c ->
            while (c.moveToNext()) c.getString(0)?.let { covered.add(it) }
        }

        val checkedNone = HashMap<String, String>()
        try {
            changingDb.rawQuery(
                "SELECT ingredient_id, reason FROM interaction_checked_none WHERE ingredient_id IN ($placeholders)",
                ids.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    checkedNone[id] = if (c.isNull(1)) "" else c.getString(1) ?: ""
                }
            }
        } catch (_: Exception) {
            // A pack that predates the table simply has nothing recorded as checked.
        }

        val mine = ids.toHashSet()
        val raws = ArrayList<RawPartnerRow>()
        val partnerIds = LinkedHashSet<String>()
        changingDb.rawQuery(
            """
            SELECT p.ingredient_a_id, p.ingredient_b_id, p.low_evidence,
                   t.severity, t.mechanism, t.management, t.citation, t.source_url,
                   t.evidence_level, t.source_name, t.source_licence, t.source_attribution,
                   t.provenance, t.id
            FROM interaction_pair p
            JOIN interaction_text t ON t.id = p.rule_id
            WHERE (p.status IS NULL OR p.status <> 'suppressed')
              AND (p.ingredient_a_id IN ($placeholders) OR p.ingredient_b_id IN ($placeholders))
            """.trimIndent(),
            pairArgs,
        ).use { c ->
            while (c.moveToNext()) {
                val a = c.getString(0) ?: continue
                val b = c.getString(1) ?: continue
                val aMine = mine.contains(a)
                val bMine = mine.contains(b)
                if (!aMine && !bMine) continue
                // A pair inside one product (a fixed combination) is a real interaction and is kept,
                // flagged, so the screen can say it is the product's own two substances.
                val within = aMine && bMine
                val partner = if (aMine) b else a
                val ownId = if (aMine) a else b
                partnerIds.add(partner)
                raws.add(
                    RawPartnerRow(
                        partnerId = partner,
                        ownIngredientId = ownId,
                        severity = c.getString(3) ?: "unknown",
                        mechanism = c.getString(4)?.takeIf { it.isNotBlank() },
                        management = c.getString(5)?.takeIf { it.isNotBlank() },
                        citation = c.getString(6)?.takeIf { it.isNotBlank() },
                        sourceUrl = c.getString(7)?.takeIf { it.isNotBlank() },
                        evidenceLevel = c.getString(8)?.takeIf { it.isNotBlank() },
                        sourceName = c.getString(9) ?: "",
                        licence = c.getString(10)?.takeIf { it.isNotBlank() },
                        attribution = c.getString(11)?.takeIf { it.isNotBlank() },
                        provenance = c.getString(12)?.takeIf { it.isNotBlank() },
                        textId = if (c.isNull(13)) null else c.getString(13),
                        lowEvidence = !c.isNull(2) && c.getInt(2) != 0,
                        withinProduct = within,
                    ),
                )
            }
        }

        // Partner names and codes, from the catalogue's own ingredient rows.
        val partnerInfo = HashMap<String, Triple<String, String?, String?>>()
        if (partnerIds.isNotEmpty()) {
            val list = partnerIds.toList()
            val ph = list.joinToString(",") { "?" }
            staticDb.rawQuery(
                "SELECT ingredient_id, inn_name, inn_name_ar" + (if (hasYpIng) ", yp_ing" else "") +
                    " FROM ingredient WHERE ingredient_id IN ($ph)",
                list.toTypedArray(),
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    partnerInfo[id] = Triple(
                        c.getString(1) ?: "",
                        if (c.isNull(2)) null else c.getString(2),
                        if (hasYpIng && !c.isNull(3)) c.getString(3)?.takeIf { it.isNotBlank() } else null,
                    )
                }
            }
        }

        // Class warnings hang off the interaction text row itself, and only 47 rows carry one.
        val classByText = HashMap<String, MutableList<String>>()
        val textIds = raws.mapNotNull { it.textId }.distinct()
        if (textIds.isNotEmpty()) {
            val ph = textIds.joinToString(",") { "?" }
            try {
                changingDb.rawQuery(
                    "SELECT CAST(text_id AS TEXT), class_text FROM interaction_class_warning" +
                        " WHERE CAST(text_id AS TEXT) IN ($ph)",
                    textIds.toTypedArray(),
                ).use { c ->
                    while (c.moveToNext()) {
                        val tid = c.getString(0) ?: continue
                        val text = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                        classByText.getOrPut(tid) { ArrayList() }.add(text)
                    }
                }
            } catch (_: Exception) {
                // No class-warning table in this pack: the rows simply carry none.
            }
        }

        var dataset = ""
        var licence = ""
        var attribution = ""
        val nameOf = ingredients.associate { it.ingredientId to it.nameEn }
        val codeOf = ingredients.associate { it.ingredientId to it.code }
        val partners = raws.map { r ->
            val info = partnerInfo[r.partnerId]
            if (dataset.isEmpty() && r.sourceName.isNotBlank()) dataset = r.sourceName
            if (licence.isEmpty() && !r.licence.isNullOrBlank()) licence = r.licence
            if (attribution.isEmpty() && !r.attribution.isNullOrBlank()) attribution = r.attribution
            InteractionPartner(
                ingredientId = r.partnerId,
                nameEn = info?.first ?: r.partnerId,
                nameAr = info?.second,
                code = info?.third,
                ownIngredientName = nameOf[r.ownIngredientId],
                ownCode = codeOf[r.ownIngredientId],
                severity = r.severity,
                mechanism = r.mechanism,
                management = r.management,
                citation = r.citation,
                sourceName = r.sourceName,
                sourceUrl = r.sourceUrl,
                evidenceLevel = r.evidenceLevel,
                provenance = r.provenance,
                lowEvidence = r.lowEvidence,
                classWarnings = r.textId?.let { classByText[it]?.toList() }.orEmpty(),
                withinProduct = r.withinProduct,
            )
        }

        val marked = ingredients.map { ing ->
            ing.copy(covered = covered.contains(ing.ingredientId), checkedNone = checkedNone.containsKey(ing.ingredientId))
        }

        ProfileLookup.Loaded(
            InteractionProfile(
                productId = rowNo,
                productName = productName,
                productCode = productCode,
                ingredients = marked,
                partners = partners,
                gapReason = gapReason,
                dataset = dataset,
                licence = licence,
                attribution = attribution,
                checkedNoneReason = checkedNone.values.firstOrNull { it.isNotBlank() },
            ),
        )
    } catch (e: Exception) {
        // A failed read on installed files is not the same fact as the files being absent.
        ProfileLookup.Failed("the interaction read failed on this phone: " + (e.message ?: e.javaClass.simpleName))
    }
}

/**
 * The one number a search row needs: does this product reach the pair file at all, and through how
 * many partner substances. It reads no text and returns no wording, so a picker can carry a real
 * count on every row without paying for a full profile per row.
 */
internal fun LocalInteractions.summaryForRow(ctx: Context, rowNo: Long): RowInteractionSummary? {
    val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
    val changingDb = DeviceDb.open(ctx, DeviceDb.Part.Changing) ?: return null
    val pid = LocalInteractions.productUuidForRow(ctx, rowNo) ?: return null
    return try {
        val ids = ArrayList<String>()
        staticDb.rawQuery(
            "SELECT ingredient_id FROM product_ingredient WHERE product_id = ?",
            arrayOf(pid),
        ).use { c -> while (c.moveToNext()) c.getString(0)?.let { ids.add(it) } }
        if (ids.isEmpty()) {
            return RowInteractionSummary(false, false, 0, emptyMap(), false)
        }
        val ph = ids.joinToString(",") { "?" }
        val args = (ids + ids).toTypedArray()
        val partners = HashSet<String>()
        val counts = HashMap<String, Int>()
        val mine = ids.toHashSet()
        changingDb.rawQuery(
            "SELECT p.ingredient_a_id, p.ingredient_b_id, t.severity FROM interaction_pair p" +
                " JOIN interaction_text t ON t.id = p.rule_id" +
                " WHERE (p.status IS NULL OR p.status <> 'suppressed')" +
                " AND (p.ingredient_a_id IN ($ph) OR p.ingredient_b_id IN ($ph))",
            args,
        ).use { c ->
            while (c.moveToNext()) {
                val a = c.getString(0) ?: continue
                val b = c.getString(1) ?: continue
                val partner = when {
                    mine.contains(a) && mine.contains(b) -> b
                    mine.contains(a) -> b
                    mine.contains(b) -> a
                    else -> continue
                }
                partners.add(partner)
                val sev = c.getString(2) ?: "unknown"
                counts[sev] = (counts[sev] ?: 0) + 1
            }
        }
        var checked = false
        try {
            changingDb.rawQuery(
                "SELECT 1 FROM interaction_checked_none WHERE ingredient_id IN ($ph) LIMIT 1",
                ids.toTypedArray(),
            ).use { c -> checked = c.moveToFirst() }
        } catch (_: Exception) {
            checked = false
        }
        RowInteractionSummary(
            linked = true,
            covered = partners.isNotEmpty(),
            partners = partners.size,
            severityCounts = counts,
            checkedNone = checked && partners.isEmpty(),
        )
    } catch (_: Exception) {
        null
    }
}

/** One pair as the file stores it, before the partner's name and code are attached. */
private class RawPartnerRow(
    val partnerId: String,
    val ownIngredientId: String,
    val severity: String,
    val mechanism: String?,
    val management: String?,
    val citation: String?,
    val sourceUrl: String?,
    val evidenceLevel: String?,
    val sourceName: String,
    val licence: String?,
    val attribution: String?,
    val provenance: String?,
    val textId: String?,
    val lowEvidence: Boolean,
    val withinProduct: Boolean,
)
