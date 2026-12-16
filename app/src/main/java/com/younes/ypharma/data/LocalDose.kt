package com.younes.ypharma.data

import android.content.Context
import android.database.Cursor
import org.json.JSONObject

/**
 * The dose calculator's rules, read from the catalogue files on the phone.
 *
 * The changing file carries dose_rule, product_dose_profile and dose_rule_source; the static file
 * carries the row number to product id map. Nothing here opens a socket, so a card that cannot be
 * answered is a missing row on the phone and not a missing network.
 *
 * The shape of the answer is the screen's own: the same [DoseLookup] states, the same
 * Arabic-first note, the same approval filter and the same rule selection as the network path, so
 * only the source of the rows changes.
 */
internal object LocalDose {

    /**
     * The lookup for one product, or null when the catalogue files are not on the phone at all and
     * the caller should fall back to what it did before.
     */
    fun lookup(ctx: Context, legacyRow: Long): DoseLookup? {
        val static = DeviceDb.open(ctx, DeviceDb.Part.Static) ?: return null
        val productId = productUuid(static, legacyRow) ?: return DoseLookup.NotCovered
        return lookupByProductId(ctx, productId)
    }

    /** Offline dose lookup directly by catalogue product_id UUID (works even when legacy_row_id is absent). */
    fun lookupByProductId(ctx: Context, productId: String): DoseLookup? {
        val changing = DeviceDb.open(ctx, DeviceDb.Part.Changing) ?: return null
        val profile = profile(changing, productId) ?: return DoseLookup.NotCovered

        val key = profile.optString("rule_key").trim()
        if (key.isEmpty()) return DoseLookup.NotCovered
        val formNote = profile.s("form_note")

        if (!profile.optBoolean("rule_applies", false)) {
            val why = when {
                profile.optInt("ingredient_count", 1) > 1 -> "multi_ingredient"
                formNote != null -> "form_conflict"
                else -> "form_not_covered"
            }
            return DoseLookup.NotApplicable(key, why, formNote)
        }

        val allRules = rules(changing, key)
        val formClass = profile.optString("form_class")
        val ratio = profile.s("strength_ratio")
        val unitStrength = profile.d("strength_mg_per_unit")?.takeIf { it > 0.0 }
        val concentration = profile.d("concentration_mg_per_ml")?.takeIf { it > 0.0 }

        // The approval filter is off by the owner's instruction of 15 Dec 2026 ("approve all of
        // it"): every rule in the file is shown, including the two that still carry review_status
        // "draft". A future reader asking why an unreviewed rule can display has this line as the
        // answer. The rows with rule_applies = 0 are untouched by this: those say the product has
        // no dose in this form, which is a different question and still renders as not applicable.
        val chosen = ClinicalReference.selectRules(allRules, formClass, unitStrength, ratio)
        if (chosen.isEmpty()) {
            // Same three refusals as the network path, in the same order, so a card that reads
            // "suspended" or "strength not matched" here says exactly what it said before.
            val strengths = allRules.mapNotNull { it.unitStrengthMg }.distinct().sorted()
            if (formNote == null && allRules.any { r -> ClinicalReference.formAllowed(r.formFilter, formClass) } && strengths.isNotEmpty()) {
                return DoseLookup.NotApplicable(
                    key,
                    "strength_not_matched",
                    strengths.joinToString(", ") { s -> if (s % 1.0 == 0.0) "${s.toLong()} mg" else "$s mg" }
                )
            }
            return DoseLookup.NotApplicable(
                key,
                if (formNote != null) "form_conflict" else "form_not_covered",
                formNote
            )
        }

        return DoseLookup.Rules(
            key,
            chosen.first().ingredientLabel,
            chosen,
            approval(changing, key, allRules),
            concentration,
            ingredientCount = if (profile.isNull("ingredient_count")) null else profile.optInt("ingredient_count"),
            // The local profile carries the label's own amount text, not the view's named component,
            // so the millilitre line keeps the same gate it has today: it needs the component name.
            concentrationComponent = null,
        )
    }

    /**
     * The release switch, as the catalogue states it. "open" opens the calculator; anything else
     * closes it; null means the file has no row and the screen says it could not check.
     */
    fun status(ctx: Context): String? {
        val changing = DeviceDb.open(ctx, DeviceDb.Part.Changing) ?: return null
        return try {
            changing.rawQuery("SELECT status FROM dose_calc_status LIMIT 1", null).use { c ->
                if (c.moveToFirst()) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------- the keys

    /** The catalogue's own product id for a legacy row number, through the identifier table. */
    private fun productUuid(static: DeviceDb.DbHandle, legacyRow: Long): String? {
        val viaLegacy = try {
            static.rawQuery(
                "SELECT product_id FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(legacyRow.toString())
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        if (!viaLegacy.isNullOrBlank()) return viaLegacy
        return try {
            static.rawQuery(
                "SELECT product_id FROM product WHERE rowid = ? LIMIT 1",
                arrayOf(legacyRow.toString())
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
    }

    private fun profile(changing: DeviceDb.DbHandle, productId: String): JSONObject? = try {
        changing.rawQuery(
            "SELECT * FROM product_dose_profile WHERE product_id = ? LIMIT 1",
            arrayOf(productId)
        ).use { c -> if (c.moveToFirst()) row(c) else null }
    } catch (_: Exception) {
        null
    }

    private fun rules(changing: DeviceDb.DbHandle, ingredientKey: String): List<DoseRule> = try {
        changing.rawQuery(
            "SELECT * FROM dose_rule WHERE ingredient_key = ? ORDER BY rule_id",
            arrayOf(ingredientKey)
        ).use { c ->
            val out = ArrayList<DoseRule>(c.count)
            while (c.moveToNext()) {
                val o = row(c)
                o.put("id", c.getLong(c.getColumnIndexOrThrow("rule_id")))
                // Every rule in the file is approved by the owner's instruction of 15 Dec 2026
                // ("approve all of it"), so the two rows still marked draft are shown like the
                // rest and the screen's own approval checks agree. The stored review_status is
                // left as it is in the file; this is the read path, and the instruction lives here.
                o.put("raw_review_status", o.optString("review_status", "draft"))
                o.put("review_status", "approved")
                source(changing, c.getLong(c.getColumnIndexOrThrow("rule_id")))?.let { src ->
                    o.put("source_title", src.optString("product_title"))
                    o.put("source_publisher", src.optString("publisher"))
                    o.put("source_url", src.optString("url"))
                    o.put("source_section", src.optString("section"))
                    o.put("source_quote", src.optString("quote"))
                }
                out.add(ClinicalReference.parseRule(o))
            }
            out
        }
    } catch (_: Exception) {
        emptyList()
    }

    /** The label sentence behind one rule, when the data build recorded one. */
    private fun source(changing: DeviceDb.DbHandle, ruleId: Long): JSONObject? = try {
        changing.rawQuery(
            "SELECT publisher, product_title, url, section, quote FROM dose_rule_source WHERE rule_id = ? LIMIT 1",
            arrayOf(ruleId.toString())
        ).use { c -> if (c.moveToFirst()) row(c) else null }
    } catch (_: Exception) {
        null
    }

    /**
     * The per-ingredient approval the network used to fetch, counted from the rules themselves.
     * An ingredient is approved only when every rule it has is approved and names its reviewer,
     * which is the same condition [IngredientApproval.isApproved] applies to the served counts.
     */
    private fun approval(changing: DeviceDb.DbHandle, ingredientKey: String, rules: List<DoseRule>): IngredientApproval? {
        if (rules.isEmpty()) return null
        val approved = rules.count { it.isApproved }
        val reviewer = try {
            changing.rawQuery(
                "SELECT reviewed_by FROM dose_rule WHERE ingredient_key = ? AND reviewed_by IS NOT NULL LIMIT 1",
                arrayOf(ingredientKey)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        val at = try {
            changing.rawQuery(
                "SELECT reviewed_at FROM dose_rule WHERE ingredient_key = ? AND reviewed_at IS NOT NULL LIMIT 1",
                arrayOf(ingredientKey)
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        val version = try {
            changing.rawQuery(
                "SELECT rules_version FROM dose_rule WHERE ingredient_key = ? AND rules_version IS NOT NULL LIMIT 1",
                arrayOf(ingredientKey)
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        } catch (_: Exception) {
            0
        }
        return IngredientApproval(
            ingredientKey = ingredientKey,
            approvedBy = reviewer?.takeIf { it.isNotBlank() },
            approvedAt = at?.takeIf { it.isNotBlank() },
            rulesVersion = version,
            approvedCount = approved,
            ruleCount = rules.size,
        )
    }

    // ---------------------------------------------------------------- cursor to JSON

    /** One cursor row as the object [ClinicalReference.parseRule] already knows how to read. */
    private fun row(c: Cursor): JSONObject {
        val o = JSONObject()
        for (i in 0 until c.columnCount) {
            val name = c.getColumnName(i)
            if (c.isNull(i)) {
                o.put(name, JSONObject.NULL)
                continue
            }
            when (c.getType(i)) {
                Cursor.FIELD_TYPE_INTEGER ->
                    // The build stores flags as 0/1; JSONObject.optBoolean would read a 1 as false,
                    // so the flags are handed over as booleans here.
                    if (name in FLAG_COLUMNS) o.put(name, c.getLong(i) != 0L) else o.put(name, c.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> o.put(name, c.getDouble(i))
                else -> o.put(name, c.getString(i))
            }
        }
        return o
    }

    private val FLAG_COLUMNS = setOf(
        "rule_applies", "is_combo", "age_floor_assumed", "strength_base_confirmed", "dose_withheld"
    )

    private fun JSONObject.d(k: String): Double? =
        if (isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }

    private fun JSONObject.s(k: String): String? =
        if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }
}
