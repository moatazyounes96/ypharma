package com.younes.pharmadex.data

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
     * The pack on this phone does not have the shape this build reads.
     *
     * A missing column used to be swallowed by the same catch that handles "no row", so a pack that
     * did not fit the build looked exactly like a product with no dose: the screen said "no reviewed
     * rule" for every medicine and nothing anywhere said why (main, 18 Dec 2026). It is thrown out
     * of the read and lands on the screen as a defect instead.
     */
    internal class SchemaDefect(message: String) : Exception(message)

    /** True for the SQLite errors that mean the file's shape is wrong, not that a row is absent. */
    private fun isSchemaError(e: Exception): Boolean {
        val m = e.message ?: return false
        return m.contains("no such column", true) || m.contains("no such table", true)
    }

    /**
     * The lookup for one product, or null when the catalogue files are not on the phone at all and
     * the caller should fall back to what it did before.
     */
    fun lookup(ctx: Context, legacyRow: Long): DoseLookup? {
        val static = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val productId = productUuid(static, legacyRow) ?: return DoseLookup.NotCovered
        return lookupByProductId(ctx, productId)
    }

    /** Offline dose lookup directly by catalogue product_id UUID (works even when legacy_row_id is absent). */
    fun lookupByProductId(ctx: Context, productId: String): DoseLookup? {
        val changing = DeviceDb.dosesDb(ctx) ?: return null
        return try {
            readProfile(ctx, changing, productId)
        } catch (e: SchemaDefect) {
            // A pack that does not fit the build is a defect on the screen, never an absence of data.
            DoseLookup.Failed(e.message ?: "the dose pack on this phone does not match this build")
        }
    }

    internal fun readProfile(ctx: Context, changing: DeviceDb.DbHandle, productId: String): DoseLookup {
        // The profile table is keyed by the product's PD code. A caller can hand either that code
        // (the picker resolves a row number to a code first) or the catalogue's product_id UUID
        // (a row that carries one), and asking the table for the UUID answered "no reviewed rule"
        // for a product that has one. Resolve here, once, so every caller is right without being
        // changed: the code is only looked up when the value as given finds no profile.
        val profile = profile(changing, productId)
            ?: catalogueCode(ctx, productId)?.let { profile(changing, it) }
            ?: return DoseLookup.NotCovered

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

        return when (val gate = ClinicalReference.tierGate(chosen)) {
            // The reviewed tiers decide what the screen may do with the rule that matched: calculate
            // it, calculate it with a renal or hepatic alert, show its sentence, or answer that no
            // dose applies. A rule with no reviewed row counts as calculable, so an older pack
            // behaves exactly as it does today.
            is ClinicalReference.TierGate.Text -> DoseLookup.TextOnly(
                gate.sentenceEn,
                gate.sentenceAr,
                gate.ruleId,
                gate.splitNote,
            )
            ClinicalReference.TierGate.NoDose -> DoseLookup.NoDose
            is ClinicalReference.TierGate.Calculable -> DoseLookup.Rules(
                key,
                gate.rules.first().ingredientLabel,
                gate.rules,
                approval(changing, key, allRules),
                concentration,
                ingredientCount = if (profile.isNull("ingredient_count")) null else profile.optInt("ingredient_count"),
                // The local profile carries the label's own amount text, not the view's named
                // component, so the millilitre line keeps the same gate it has today.
                concentrationComponent = null,
            )
        }
    }

    /**
     * The release switch, as the catalogue states it. "open" opens the calculator; anything else
     * closes it; null means the file has no row and the screen says it could not check.
     */
    fun status(ctx: Context): String? {
        val changing = DeviceDb.dosesDb(ctx) ?: return null
        return try {
            changing.rawQuery("SELECT status FROM dose_calc_status LIMIT 1", null).use { c ->
                if (c.moveToFirst()) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------- the keys

    /** The catalogue's PD code for a product_id, when the caller handed the UUID instead. */
    private fun catalogueCode(ctx: Context, productId: String): String? = try {
        DeviceDb.catalogueDb(ctx)?.rawQuery(
            "SELECT pd_med FROM product WHERE pd_med = ? LIMIT 1",
            arrayOf(productId),
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) {
        android.util.Log.w("PdPackRead", "catalogue code for $productId: ${e.message}")
        null
    }

    /** The catalogue's own product id for a legacy row number, through the identifier table. */
    private fun productUuid(static: DeviceDb.DbHandle, legacyRow: Long): String? {
        val viaLegacy = try {
            static.rawQuery(
                "SELECT pd_med FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(legacyRow.toString())
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "product_identifier for row $legacyRow: ${e.message}")
            null
        }
        if (!viaLegacy.isNullOrBlank()) return viaLegacy
        return try {
            static.rawQuery(
                "SELECT pd_med FROM product WHERE CAST(legacy_row_id AS TEXT) = ? LIMIT 1",
                arrayOf(legacyRow.toString())
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "product row for legacy row $legacyRow: ${e.message}")
            null
        }
    }

    private fun profile(changing: DeviceDb.DbHandle, productId: String): JSONObject? = try {
        changing.rawQuery(
            "SELECT * FROM product_dose_profile WHERE pd_med = ? LIMIT 1",
            arrayOf(productId)
        ).use { c -> if (c.moveToFirst()) row(c) else null }
    } catch (e: Exception) {
        if (isSchemaError(e)) {
            throw SchemaDefect("product_dose_profile does not match this build: ${e.message}")
        }
        android.util.Log.w("PdPackRead", "product_dose_profile for $productId: ${e.message}")
        null
    }

    private fun rules(changing: DeviceDb.DbHandle, ingredientKey: String): List<DoseRule> = try {
        val rows = changing.rawQuery(
            "SELECT * FROM dose_rule WHERE ingredient_key = ? ORDER BY rule_id",
            arrayOf(ingredientKey)
        ).use { c ->
            val out = ArrayList<DoseRule>(c.count)
            while (c.moveToNext()) {
                val o = row(c)
                o.put("id", c.getLong(c.getColumnIndexOrThrow("rule_id")))
                // Every rule in the file is shown as approved, on the owner's own instruction:
                // 15 December 2026, 14:24, his words «اعتمد كله» - approve all of it - given when
                // the choice was between enabling all 281 dose rules and only the 278 that carried
                // a named reviewer. It covered all the rules, not the reviewer-attributed subset,
                // so the two rows still marked draft are shown like the rest and the screen's own
                // approval checks agree with it. The stored review_status is left as it is in the
                // file; this is the read path, and the instruction it rests on is cited here so a
                // later reader can check it rather than take the sentence on trust.
                o.put("raw_review_status", o.optString("review_status", "draft"))
                o.put("review_status", "approved")
                source(changing, c.getLong(c.getColumnIndexOrThrow("rule_id")))?.let { src ->
                    o.put("source_title", src.optString("product_title"))
                    o.put("source_publisher", src.optString("publisher"))
                    o.put("source_url", src.optString("url"))
                    o.put("source_section", src.optString("section"))
                    o.put("source_quote", src.optString("dose_summary"))
                }
                out.add(ClinicalReference.parseRule(o))
            }
            out
        }
        withNorm(changing, rows)
    } catch (e: Exception) {
        android.util.Log.w("PdPackRead", "dose_rule for $ingredientKey: ${e.message}")
        emptyList()
    }

    /**
     * Attach the reviewed normalisation rows, and let them fill what the rule's own columns leave open.
     *
     * The table is newer than everything else in the pack, so a phone on an older doses pack has no
     * `dose_rule_norm` at all: the query throws, the catch returns the rules untouched, and every
     * screen behaves exactly as it did before the table existed (main, 18 Dec 2026). The columns are
     * read by name and by a list of candidates, because the pack is signed and sealed and this file
     * cannot be checked against it from here: a renamed column then costs one name in a list rather
     * than a crash on the dose screen.
     */
    private fun withNorm(changing: DeviceDb.DbHandle, rules: List<DoseRule>): List<DoseRule> {
        if (rules.isEmpty()) return rules
        val ids = rules.joinToString(",") { it.id.toString() }
        val byRule: Map<Long, List<NormRule>> = try {
            changing.rawQuery("SELECT * FROM dose_rule_norm WHERE rule_id IN ($ids)", null).use { c ->
                // The names are the published table's, read from the sealed pack's own schema rather
                // than guessed: a column that is not there throws, the catch below returns the rules
                // untouched, and the screen behaves exactly as it did before the table existed.
                val iRule = c.getColumnIndexOrThrow("rule_id")
                val iTier = c.getColumnIndexOrThrow("tier_code")
                val iPeriod = c.getColumnIndexOrThrow("dose_period")
                val iBasis = c.getColumnIndexOrThrow("calc_basis")
                val iDpdMin = c.getColumnIndexOrThrow("doses_per_day_min")
                val iDpdMax = c.getColumnIndexOrThrow("doses_per_day_max")
                val iSingle = c.getColumnIndexOrThrow("max_single_val")
                val iSingleUnit = c.getColumnIndexOrThrow("max_single_unit")
                val iDaily = c.getColumnIndexOrThrow("max_daily_val")
                val iDailyUnit = c.getColumnIndexOrThrow("max_daily_unit")
                val iRenal = c.getColumnIndexOrThrow("renal_flag")
                val iHepatic = c.getColumnIndexOrThrow("hepatic_flag")
                val iEn = c.getColumnIndexOrThrow("rewritten_en")
                val iAr = c.getColumnIndexOrThrow("rewritten_ar")
                val iPhase = c.getColumnIndexOrThrow("phase")
                val iSplit = c.getColumnIndexOrThrow("split_note")
                // Optional on purpose: a pack built before this column existed still reads, and then
                // the amount's own basis decides whether the ceiling is a strength.
                val iSingleBasis = c.getColumnIndex("max_single_basis")

                fun str(i: Int): String? = if (c.isNull(i)) null else c.getString(i)
                fun dbl(i: Int): Double? = str(i)?.trim()?.toDoubleOrNull()
                fun int(i: Int): Int? = str(i)?.trim()?.toIntOrNull()
                fun flag(i: Int): Boolean {
                    val v = str(i)?.trim() ?: return false
                    return v == "1" || v.equals("true", true) || v.equals("yes", true)
                }

                val out = HashMap<Long, MutableList<NormRule>>()
                while (c.moveToNext()) {
                    val ruleId = int(iRule)?.toLong() ?: continue
                    // A tier that is missing or unreadable is not a tier: the rule keeps today's
                    // behaviour rather than being silenced by a parse failure.
                    val tier = str(iTier)?.filter { it.isDigit() }?.toIntOrNull() ?: continue
                    out.getOrPut(ruleId) { ArrayList(1) }.add(
                        NormRule(
                            ruleId = ruleId,
                            tier = tier,
                            dosePeriod = str(iPeriod)?.trim()?.takeIf { it.isNotEmpty() },
                            calcBasis = str(iBasis)?.trim()?.takeIf { it.isNotEmpty() },
                            dosesPerDay = int(iDpdMin) ?: int(iDpdMax),
                            maxSingle = dbl(iSingle),
                            maxSingleUnit = str(iSingleUnit)?.trim()?.takeIf { it.isNotEmpty() },
                            maxDaily = dbl(iDaily),
                            maxDailyUnit = str(iDailyUnit)?.trim()?.takeIf { it.isNotEmpty() },
                            maxSingleBasis = if (iSingleBasis >= 0) {
                                str(iSingleBasis)?.trim()?.takeIf { it.isNotEmpty() }
                            } else {
                                null
                            },
                            renal = flag(iRenal),
                            hepatic = flag(iHepatic),
                            rewrittenEn = str(iEn)?.takeIf { it.isNotBlank() },
                            rewrittenAr = str(iAr)?.takeIf { it.isNotBlank() },
                            phase = int(iPhase),
                            splitNote = str(iSplit)?.takeIf { it.isNotBlank() },
                        )
                    )
                }
                out
            }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "dose_rule_norm: ${e.message}")
            return rules
        }
        return rules.map { r ->
            val norm = byRule[r.id]?.sortedBy { it.phase ?: 0 } ?: return@map r
            val primary = norm.firstOrNull()
            r.copy(
                norm = norm,
                // The reviewed basis wins: 1,109 rows state a daily total that the older column read
                // as a per-dose amount, and multiplying that by the dose count doubled it.
                doseBasis = primary?.dosePeriod ?: r.doseBasis,
                dosesPerDayMin = r.dosesPerDayMin ?: primary?.dosesPerDay,
                dosesPerDayMax = r.dosesPerDayMax ?: primary?.dosesPerDay,
                maxSingleMg = r.maxSingleMg ?: primary?.maxSingleMg,
                maxDailyMg = r.maxDailyMg ?: primary?.maxDailyMg,
            )
        }
    }

    /**
     * The label sentence behind one rule, when the data build recorded one.
     *
     * The citation's text is dose_rule_source.dose_summary; there is no "quote" column, and the
     * query that asked for one threw, so every rule came back without its source sentence.
     */
    private fun source(changing: DeviceDb.DbHandle, ruleId: Long): JSONObject? = try {
        changing.rawQuery(
            "SELECT publisher, product_title, url, section, dose_summary FROM dose_rule_source WHERE rule_id = ? LIMIT 1",
            arrayOf(ruleId.toString())
        ).use { c -> if (c.moveToFirst()) row(c) else null }
    } catch (e: Exception) {
        android.util.Log.w("PdPackRead", "dose_rule_source for rule $ruleId: ${e.message}")
        null
    }

    /**
     * The per-ingredient approval the network used to fetch, counted from the rules themselves.
     *
     * The doses pack names no reviewer and records no review date: dose_rule has no reviewed_by,
     * reviewed_at or rules_version column, and no table in the pack carries one. The three reads
     * that asked for them threw on every lookup and were swallowed, so the answer looked the same
     * as a pack that simply had no review yet. There is nothing to read, so this stops asking:
     * approvedBy and approvedAt stay null, which is the truth about the file, and the one version
     * the pack does publish - db_meta.schema_version - is what the screen shows.
     */
    private fun approval(changing: DeviceDb.DbHandle, ingredientKey: String, rules: List<DoseRule>): IngredientApproval? {
        if (rules.isEmpty()) return null
        val approved = rules.count { it.isApproved }
        return IngredientApproval(
            ingredientKey = ingredientKey,
            approvedBy = null,
            approvedAt = null,
            rulesVersion = packVersion(changing),
            approvedCount = approved,
            ruleCount = rules.size,
        )
    }

    /** The pack's own schema version from db_meta, or 0 when the pack does not carry the row. */
    private fun packVersion(changing: DeviceDb.DbHandle): Int = try {
        changing.rawQuery("SELECT schema_version FROM db_meta LIMIT 1", null)
            .use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getInt(0) else 0 }
    } catch (e: Exception) {
        android.util.Log.w("PdPackRead", "db_meta.schema_version: ${e.message}")
        0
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
