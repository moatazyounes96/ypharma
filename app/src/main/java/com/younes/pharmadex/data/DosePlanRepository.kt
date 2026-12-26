package com.younes.pharmadex.data

import android.content.Context
import kotlin.math.abs

/** Reads everything the planner needs for one product. Throws on a broken pack: never "no dose". */
object DosePlanRepository {
    data class Loaded(val rules: List<PlanRule>, val product: PlanProduct)

    fun load(ctx: Context, pdMed: String): Loaded? {
        val cov = DoseEngine.loadCoverage(ctx, pdMed) ?: return null
        val doses = DeviceDb.dosesDb(ctx) ?: return null
        fun hasTable(name: String) = doses.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", arrayOf(name),
        ).use { it.moveToFirst() }

        val hidden = if (hasTable("dose_rule_hidden")) {
            " AND rule_id NOT IN (SELECT rule_id FROM dose_rule_hidden)"
        } else ""
        val textOnly = if (hasTable("dose_rule_text_only")) {
            "rule_id IN (SELECT rule_id FROM dose_rule_text_only)"
        } else "0"
        // A pack built before the labels carried both languages still answers: the columns are read
        // when the pack has them and stand in as empty when it does not, so the screen falls back to
        // the Arabic label instead of failing the whole read.
        fun hasColumn(table: String, column: String) = doses.rawQuery(
            "PRAGMA table_info($table)", null,
        ).use { c ->
            var found = false
            while (c.moveToNext()) {
                if (c.getString(1) == column) { found = true; break }
            }
            found
        }
        val indicationEn = if (hasColumn("dose_rule_engine", "indication_en")) "indication_en" else "''"
        val populationAr = if (hasColumn("dose_rule_engine", "population_ar")) "population_ar" else "''"

        val rules = doses.rawQuery(
            """
            SELECT rule_id, key_code, name_ar, name_en, computability_tier, calc_method_slot,
                   route_norm, form_norm, population, indication_group, severity_tier, calc_basis,
                   dose_min, dose_max, dose_unit_norm, dose_period,
                   interval_hours_min, interval_hours_max, doses_per_day_min, doses_per_day_max,
                   max_single_val, max_single_unit, max_daily_val, max_daily_unit,
                   renal_flag, hepatic_flag, rewritten_ar, rewritten_en,
                   source_dose_text, source_freq_text, source_note,
                   eff_age_min_m, eff_age_max_m, eff_weight_min_kg, eff_weight_max_kg,
                   crcl_min, crcl_max, $textOnly, $indicationEn, $populationAr
            FROM dose_rule_engine
            WHERE key_code = ? AND route_norm = ? AND release_type = ?$hidden
            ORDER BY specificity_score DESC, is_default_rule DESC
            """.trimIndent(),
            arrayOf(cov.keyCode, cov.routeNorm, cov.releaseType),
        ).use { c ->
            fun num(i: Int): Double? = if (c.isNull(i)) null else c.getDouble(i)
            fun str(i: Int): String = c.getString(i) ?: ""
            buildList {
                while (c.moveToNext()) {
                    add(
                        PlanRule(
                            rule = MatchedEngineRule(
                                str(0), str(1), c.getString(2), c.getString(3), str(4), str(5),
                                str(6), str(7), str(8), str(9), c.getString(10) ?: "standard",
                                c.getString(11) ?: "fixed",
                                num(12), num(13), c.getString(14), c.getString(15),
                                num(16), num(17), num(18), num(19),
                                num(20), c.getString(21), num(22), c.getString(23),
                                c.getInt(24) != 0, c.getInt(25) != 0, c.getString(26), c.getString(27),
                                c.getString(28), c.getString(29), c.getString(30),
                                indicationEn = str(38), populationAr = str(39),
                            ),
                            ageMinM = num(31) ?: 0.0,
                            ageMaxM = num(32) ?: 1440.0,
                            weightMinKg = num(33) ?: 0.0,
                            weightMaxKg = num(34) ?: 300.0,
                            crclMin = num(35),
                            crclMax = num(36),
                            textOnly = c.getInt(37) != 0,
                        )
                    )
                }
            }
        }
        return Loaded(rules, product(ctx, pdMed, cov.keyCode, cov.routeNorm))
    }

    private fun numText(x: Double) = if (x % 1.0 == 0.0) x.toLong().toString() else x.toString()

    /**
     * Other products of the same substance whose form can be measured, so a dose the picked product's
     * own strength cannot carry still reaches the patient as millilitres (owner, 27 Dec 2026).
     */
    private fun alternatives(ctx: Context, keyCode: String, current: String, ruleRoute: String): List<PlanProduct> {
        val doses = DeviceDb.dosesDb(ctx) ?: return emptyList()
        val meds = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return emptyList()
        val ids = doses.rawQuery(
            "SELECT pd_med FROM product_calc_profile WHERE key_code = ? LIMIT 60", arrayOf(keyCode),
        ).use { c ->
            buildList { while (c.moveToNext()) c.getString(0)?.takeIf { it != current }?.let { add(it) } }
        }
        val out = mutableListOf<PlanProduct>()
        val statedFirst = mutableListOf<Boolean>()
        for (id in ids) {
            var form = ""
            var value: Double? = null
            var unit: String? = null
            var per: Double? = null
            var perUnit: String? = null
            var route = ""
            meds.rawQuery(
                "SELECT dosage_form_std_en, strength_value, strength_unit, strength_per_amount, " +
                    "strength_per_amount_unit, route_std_en FROM product WHERE pd_med = ?",
                arrayOf(id),
            ).use { c ->
                if (c.moveToFirst()) {
                    form = c.getString(0) ?: ""
                    value = if (c.isNull(1)) null else c.getDouble(1)
                    unit = c.getString(2)
                    per = if (c.isNull(3)) null else c.getDouble(3)
                    perUnit = c.getString(4)
                    route = c.getString(5) ?: ""
                }
            }
            // The stand-in must be a liquid a patient takes the same way the rule was written for, and
            // nothing else: a cream carries a strength too, and pouring 56 ml of one is exactly the
            // failure this path exists to stop (owner, 27 Dec 2026). The check is symmetric - a rule
            // written for a route only ever pours from a product of that route.
            if (DoseEngine.isSolidDoseForm(form)) continue
            val sameRoute = ruleRoute.isNotBlank() && route.contains(ruleRoute, ignoreCase = true)
            val liquidForm = listOf("susp", "syrup", "drop", "solution", "elixir", "emulsion", "liquid")
                .any { form.contains(it, ignoreCase = true) }
            if (!sameRoute || !liquidForm) continue
            val v = value?.takeIf { it > 0 } ?: continue
            // The concentration is read from the strength as the row prints it ("200 mg/5 ml"), because
            // the per-amount columns carry a multiplied figure on some rows: acyclovir reads 400 mg per
            // 80 ml, which is not a product anyone dispenses. Only a row that prints no concentration
            // falls back to the per-amount, and only at a pharmacy measure.
            val stated = Regex("^\\s*mg\\s*/\\s*([0-9.]+)\\s*ml\\s*$", RegexOption.IGNORE_CASE)
                .find(unit?.trim().orEmpty())?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0 }
            val perMl = when (perUnit?.trim()?.lowercase()) {
                "ml" -> per
                "l" -> per?.times(1000.0)
                else -> null
            }?.takeIf { it > 0 }
            // The same rule as the picked product: a row that contradicts itself is left alone.
            val ml = when {
                stated != null && perMl != null && abs(perMl - stated) > 0.01 -> null
                stated != null -> stated
                else -> perMl
            } ?: continue
            val label = buildString {
                if (form.isNotBlank()) append(form.trim())
                append(' ')
                append(numText(v))
                append(' ')
                append(unit?.trim())
                if (stated == null) {
                    append('/')
                    append(numText(per!!))
                    append(perUnit?.trim())
                }
            }.trim()
            out += PlanProduct(isSolid = false, mgPerMl = v / ml, strengthLabel = label)
            statedFirst += stated != null
        }
        // A row that prints its concentration is trusted before one that does not, and among equals the
        // plain strength comes before a double strength, so a child is poured the ordinary bottle.
        return out.withIndex()
            .sortedWith(compareBy({ !statedFirst[it.index] }, { it.value.mgPerMl ?: Double.MAX_VALUE }))
            .map { it.value }
    }

    private fun product(ctx: Context, pdMed: String, keyCode: String, ruleRoute: String): PlanProduct {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return PlanProduct()
        var form = ""
        var combo = false
        var value: Double? = null
        var unit: String? = null
        var per: Double? = null
        var perUnit: String? = null
        db.rawQuery(
            "SELECT dosage_form_std_en, is_combination, strength_value, strength_unit, " +
                "strength_per_amount, strength_per_amount_unit FROM product WHERE pd_med = ?",
            arrayOf(pdMed),
        ).use { c ->
            if (c.moveToFirst()) {
                form = c.getString(0) ?: ""
                combo = c.getInt(1) != 0
                value = if (c.isNull(2)) null else c.getDouble(2)
                unit = c.getString(3)
                per = if (c.isNull(4)) null else c.getDouble(4)
                perUnit = c.getString(5)
            }
        }
        var component: String? = null
        if (combo) {
            // A combination's own strength column is the sum; only the ingredient split is usable.
            value = null
            val catalogue = try { DeviceDb.catalogueDb(ctx) } catch (_: Exception) { null }
            try {
                catalogue?.rawQuery(
                    "SELECT i.inn_name, pi.strength_value, pi.strength_unit, pi.per_amount, pi.per_unit " +
                        "FROM product_ingredient pi JOIN ingredient i ON i.pd_ing = pi.pd_ing " +
                        "WHERE pi.pd_med = ? ORDER BY pi.position LIMIT 1",
                    arrayOf(pdMed),
                )?.use { c ->
                    if (c.moveToFirst() && !c.isNull(1)) {
                        component = c.getString(0)
                        value = c.getDouble(1)
                        unit = c.getString(2)
                        per = if (c.isNull(3)) null else c.getDouble(3)
                        perUnit = c.getString(4)
                    }
                }
            } catch (_: Exception) {
                value = null
            }
        }
        val mg = value?.let { DoseEngine.toBaseMg(it, unit) }?.takeIf { it > 0 }
        val solid = DoseEngine.isSolidDoseForm(form)
        // The concentration the row prints in its strength text wins over the per-amount column, and a
        // per-amount beyond a pharmacy measure is not trusted at all: acyclovir rows carry 400 mg per
        // 80 ml, which is an eighth of the real concentration and would pour 56 ml (owner, 27 Dec 2026).
        val statedMl = Regex("^\\s*mg\\s*/\\s*([0-9.]+)\\s*ml\\s*$", RegexOption.IGNORE_CASE)
            .find(unit?.trim().orEmpty())?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0 }
        val perMl = when (perUnit?.trim()?.lowercase()) {
            "ml" -> per
            "l" -> per?.times(1000.0)
            else -> null
        }?.takeIf { it > 0 }
        // A row that prints its concentration and a per-amount that says something else is not
        // converted at all: it is quarantined until its leaflet settles which is right (owner, 27 Dec 2026).
        val ml = when {
            statedMl != null && perMl != null && abs(perMl - statedMl) > 0.01 -> null
            statedMl != null -> statedMl
            else -> perMl
        }
        // The giveable amount is only honest with the strength it came from, so the card can print
        // "1 tablet" together with "Tablet 200 mg" (owner, 27 Dec 2026).
        val strengthLabel = buildString {
            if (form.isNotBlank()) append(form.trim())
            if (value != null && unit != null) {
                if (isNotEmpty()) append(' ')
                append(numText(value))
                append(' ')
                append(unit.trim())
                if (per != null && perUnit != null && per > 0) {
                    append('/')
                    append(numText(per))
                    append(perUnit.trim())
                }
            }
            component?.let { if (isNotEmpty()) append(' '); append('('); append(it); append(')') }
        }.takeIf { it.isNotBlank() }
        return PlanProduct(
            isSolid = solid,
            unitStrengthMg = if (solid) mg else null,
            mgPerMl = if (!solid && mg != null && ml != null) mg / ml else null,
            component = component,
            strengthLabel = strengthLabel,
            alternatives = alternatives(ctx, keyCode, pdMed, ruleRoute),
        )
    }
}
