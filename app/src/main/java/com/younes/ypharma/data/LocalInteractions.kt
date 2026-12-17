package com.younes.ypharma.data

import android.content.Context

/**
 * Offline drug-interaction lookup backed by [DeviceDb.Part.Static] (products & active ingredients)
 * and [DeviceDb.Part.Changing] (`interaction_pair` + `interaction_text`).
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
        if (DeviceDb.open(ctx, DeviceDb.Part.Static) == null) return DeviceDb.Part.Static
        if (DeviceDb.open(ctx, DeviceDb.Part.Changing) == null) return DeviceDb.Part.Changing
        return null
    }

    /** The catalogue's own id for a legacy row number, or null when the static pack has no such row. */
    fun productUuidForRow(ctx: Context, rowNo: Long): String? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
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

    fun interactionsForProducts(ctx: Context, productIds: List<Long>): SelectionLookup? {
        if (productIds.isEmpty()) {
            return SelectionLookup.Loaded(SelectionInteractions(emptyList(), emptyList(), emptyList(), "", "", ""))
        }
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
        val changingDb = DeviceDb.open(ctx, DeviceDb.Part.Changing) ?: return null

        return try {
            val resolved = ArrayList<ProdInfo>()
            val unresolved = ArrayList<Long>()

            for (rowNo in productIds.distinct()) {
                val pid = staticDb.rawQuery(
                    "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                    arrayOf(rowNo.toString()),
                ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    ?: staticDb.rawQuery(
                        "SELECT product_id FROM product WHERE rowid = ? LIMIT 1",
                        arrayOf(rowNo.toString()),
                    ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

                if (pid.isNullOrBlank()) {
                    unresolved.add(rowNo)
                    continue
                }

                val nameEn = staticDb.rawQuery(
                    "SELECT trade_name_en FROM product WHERE product_id = ? LIMIT 1",
                    arrayOf(pid),
                ).use { c -> if (c.moveToFirst()) c.getString(0) ?: "" else "" }

                val ings = ArrayList<IngInfo>()
                // name_source arrives with static 2026121706. A pack that predates it answers the probe
                // with an error, and the name is simply read without the flag rather than failing the screen.
                val hasNameSource = try {
                    staticDb.rawQuery("SELECT name_source FROM ingredient LIMIT 1", null).use { true }
                } catch (e: Exception) {
                    false
                }
                val sourceCol = if (hasNameSource) ", i.name_source" else ""
                staticDb.rawQuery(
                    """
                    SELECT DISTINCT i.ingredient_id, i.inn_name, i.inn_name_ar$sourceCol
                    FROM product_ingredient pi
                    JOIN ingredient i ON i.ingredient_id = pi.ingredient_id
                    WHERE pi.product_id = ?
                    """.trimIndent(),
                    arrayOf(pid),
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        val nEn = c.getString(1) ?: ""
                        val nAr = if (c.isNull(2)) null else c.getString(2)
                        val nSrc = if (hasNameSource && !c.isNull(3)) c.getString(3) else null
                        ings.add(IngInfo(id, nEn, nAr, nSrc))
                    }
                }
                // Why the build left this product unlinked. The table arrives with the same pack as
                // the links themselves, so a pack that predates it simply answers null here.
                val gapReason = try {
                    staticDb.rawQuery(
                        "SELECT reason FROM product_ingredient_gap WHERE product_id = ? LIMIT 1",
                        arrayOf(pid),
                    ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
                } catch (_: Exception) {
                    null
                }
                resolved.add(ProdInfo(rowNo, pid, nameEn, ings, gapReason))
            }

            val allIngIds = resolved.flatMap { it.ingredients.map { ing -> ing.id } }.distinct()
            val ingNameById = HashMap<String, String>()
            val productsByIng = HashMap<String, MutableList<ProdInfo>>()
            for (p in resolved) {
                for (ing in p.ingredients) {
                    // A pair header is a plain string, so a name that is the owner's own spelling rather than
                    // an official one carries the same marker here that the ingredient list carries.
                    val shown = ing.nameEn + if (ing.nameSource == "owner_spelling_unverified") " (unverified spelling)" else ""
                    ingNameById.putIfAbsent(ing.id, shown)
                    productsByIng.getOrPut(ing.id) { ArrayList() }.add(p)
                }
            }

            // Determine which ingredients are covered in interaction_pair at all
            val coveredIngIds = HashSet<String>()
            if (allIngIds.isNotEmpty()) {
                val placeholders = allIngIds.joinToString(",") { "?" }
                val args = (allIngIds + allIngIds).toTypedArray()
                changingDb.rawQuery(
                    "SELECT DISTINCT ingredient_a_id FROM interaction_pair WHERE ingredient_a_id IN ($placeholders) " +
                        "UNION SELECT DISTINCT ingredient_b_id FROM interaction_pair WHERE ingredient_b_id IN ($placeholders)",
                    args,
                ).use { c ->
                    while (c.moveToNext()) {
                        c.getString(0)?.let { coveredIngIds.add(it) }
                    }
                }
            }

            val selectionPairs = ArrayList<SelectionPair>()
            val withinByRow = HashMap<Long, MutableList<InteractionPair>>()
            val seenPairKeys = HashSet<String>()
            var datasetName = ""
            var datasetLicense = ""
            var datasetAttribution = ""

            if (allIngIds.size >= 2) {
                val placeholders = allIngIds.joinToString(",") { "?" }
                val args = (allIngIds + allIngIds).toTypedArray()
                changingDb.rawQuery(
                    """
                    SELECT p.ingredient_a_id, p.ingredient_b_id, p.low_evidence,
                           t.severity, t.mechanism, t.management, t.evidence_level,
                           t.source_name, t.source_licence, t.source_attribution, t.citation,
                           t.provenance
                    FROM interaction_pair p
                    JOIN interaction_text t ON t.id = p.rule_id
                    WHERE p.ingredient_a_id IN ($placeholders)
                      AND p.ingredient_b_id IN ($placeholders)
                      AND (p.status IS NULL OR p.status <> 'suppressed')
                    """.trimIndent(),
                    args,
                ).use { c ->
                    while (c.moveToNext()) {
                        val aId = c.getString(0) ?: continue
                        val bId = c.getString(1) ?: continue
                        if (aId == bId) continue
                        val canonKey = if (aId < bId) "$aId|$bId" else "$bId|$aId"
                        if (!seenPairKeys.add(canonKey)) continue

                        val lowEv = !c.isNull(2) && c.getInt(2) != 0
                        val severity = c.getString(3) ?: "unknown"
                        val mechanism = if (c.isNull(4)) null else c.getString(4)?.takeIf { it.isNotBlank() }
                        val management = if (c.isNull(5)) null else c.getString(5)?.takeIf { it.isNotBlank() }
                        val evidence = if (c.isNull(6)) null else c.getString(6)?.takeIf { it.isNotBlank() }
                        val srcName = c.getString(7) ?: ""
                        val srcLic = if (c.isNull(8)) null else c.getString(8)?.takeIf { it.isNotBlank() }
                        val srcAttr = if (c.isNull(9)) null else c.getString(9)?.takeIf { it.isNotBlank() }
                        val citation = if (c.isNull(10)) null else c.getString(10)?.takeIf { it.isNotBlank() }
                        // 'class_template' marks a row whose severity and text came from a class template in the
                        // owner's review rather than from the drug's own source; the screen labels those rows.
                        val prov = try { if (c.isNull(11)) null else c.getString(11)?.takeIf { it.isNotBlank() } } catch (_: Exception) { null }

                        if (datasetName.isEmpty() && srcName.isNotBlank()) datasetName = srcName
                        if (datasetLicense.isEmpty() && !srcLic.isNullOrBlank()) datasetLicense = srcLic
                        if (datasetAttribution.isEmpty() && !srcAttr.isNullOrBlank()) datasetAttribution = srcAttr

                        val prodsA = productsByIng[aId].orEmpty()
                        val prodsB = productsByIng[bId].orEmpty()
                        val aNames = prodsA.map { it.nameEn }.distinct()
                        val bNames = prodsB.map { it.nameEn }.distinct()
                        val withinProds = prodsA.filter { pa -> prodsB.any { pb -> pb.rowNo == pa.rowNo } }
                        val hasCross = prodsA.any { pa -> prodsB.any { pb -> pb.rowNo != pa.rowNo } }

                        val nameA = ingNameById[aId] ?: aId
                        val nameB = ingNameById[bId] ?: bId

                        if (!hasCross && withinProds.isNotEmpty()) {
                            val ip = InteractionPair(
                                a = nameA,
                                b = nameB,
                                severity = severity,
                                mechanism = mechanism,
                                management = management,
                                citation = citation,
                                sourceName = srcName,
                                sourceVersion = "",
                                sourceSetId = null,
                                evidenceLevel = evidence,
                                sourceKind = "label_via_dataset",
                                sourceLicence = srcLic,
                                sourceAttribution = srcAttr,
                                provenance = prov,
                            )
                            for (wp in withinProds) {
                                withinByRow.getOrPut(wp.rowNo) { ArrayList() }.add(ip)
                            }
                        } else if (hasCross) {
                            selectionPairs.add(
                                SelectionPair(
                                    a = nameA,
                                    b = nameB,
                                    aProducts = aNames,
                                    bProducts = bNames,
                                    withinProducts = withinProds.map { it.nameEn }.distinct(),
                                    scope = if (withinProds.isNotEmpty()) "both" else "between_products",
                                    severity = severity,
                                    mechanism = mechanism,
                                    management = management,
                                    citation = citation,
                                    sourceName = srcName,
                                    sourceVersion = null,
                                    sourceSetId = null,
                                    evidenceLevel = evidence,
                                    sourceKind = "label_via_dataset",
                                    sourceLicence = srcLic,
                                    sourceAttribution = srcAttr,
                                    lowEvidence = lowEv,
                                    provenance = prov,
                                )
                            )
                        }
                    }
                }
            }

            val productResults = resolved.map { p ->
                val mappedIngs = p.ingredients.map { ing ->
                    val cov = coveredIngIds.contains(ing.id)
                    InteractionIngredient(
                        name = ing.nameEn,
                        nameAr = ing.nameAr,
                        covered = cov,
                        datasetName = if (cov) datasetName.ifBlank { null } else null,
                        nameSource = ing.nameSource,
                    )
                }
                val covCount = mappedIngs.count { it.covered }
                ProductInteractions(
                    productId = p.rowNo,
                    inDataset = covCount > 0,
                    ingredientCount = mappedIngs.size,
                    rolesKnown = true,
                    coveredCount = covCount,
                    ingredients = mappedIngs,
                    pairs = withinByRow[p.rowNo].orEmpty(),
                    gapReason = p.gapReason,
                    dataset = datasetName,
                    license = datasetLicense,
                    attribution = datasetAttribution,
                )
            }

            SelectionLookup.Loaded(
                SelectionInteractions(
                    products = productResults,
                    pairs = selectionPairs,
                    unresolved = unresolved,
                    dataset = datasetName,
                    license = datasetLicense,
                    attribution = datasetAttribution,
                )
            )
        } catch (e: Exception) {
            // A read that fails on installed files is not "the files are missing": returning null
            // here made the screen fall through to a host that no longer exists and show its error.
            SelectionLookup.Failed("the interaction read failed on this phone: " + (e.message ?: e.javaClass.simpleName))
        }
    }

    /**
     * Resolves active ingredient IDs for a product from local [DeviceDb.Part.Static] without
     * making any network request (used by Reminders to avoid leaking user medications).
     */
    fun localIngredientIdsForRow(ctx: Context, rowNo: Long): List<Int>? {
        val staticDb = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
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
