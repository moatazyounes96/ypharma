package com.younes.pharmadex.data

import android.content.Context

/**
 * The dose rows the shipped packs actually carry, read through the keys they are stored under.
 *
 * The packs moved: `product_dose_profile` is now keyed by `pd_med` and has no `product_id` column,
 * so the older read (`WHERE product_id = ?`) throws "no such column" and the screen said "not
 * linked" for every product. The rows themselves live in `dose_rule_generic` (34,956 of them) and a
 * product reaches them through `product_dose_link`, which carries the product's own `pd_med`, the
 * ingredient code its rules hang on, and - for a fixed combination - the `set_key` that names the
 * combination's own rules.
 *
 * Everything here is read-only and offline. Nothing computes a dose: the file's own sentence is the
 * dose, and this layer only carries it, with its population, its limits and its source.
 */
data class GenericDoseRule(
    val doseId: String,
    /** The substance this rule is written for, as the file codes it (PD-ING-…). */
    val ingredientCode: String,
    val ingredientNameAr: String?,
    val ingredientNameEn: String?,
    /** The file's own word for who the rule is for: adult, child, elderly… */
    val population: String?,
    val populationAr: String?,
    val indication: String?,
    /** How the file says the dose is worked out: fixed, per kg, per square metre… */
    val calcMethod: String?,
    val calcMethodAr: String?,
    val ageMin: Double?,
    val ageMax: Double?,
    val ageUnit: String?,
    val weightMinKg: Double?,
    val weightMaxKg: Double?,
    /** The dose as the source words it. Null when the file has no usable text for this row. */
    val doseText: String?,
    val dosePerKg: String?,
    val frequencyText: String?,
    val maxSingleText: String?,
    val maxDailyText: String?,
    val routeForm: String?,
    val sourceName: String?,
    val sourceUrl: String?,
    val note: String?,
    /** `is_dose_text_usable`: false on the rows the build knows cannot be shown as a dose. */
    val usable: Boolean,
    val status: String?,
    /** The figure the pack itself carries, when it carries one it is confident in. */
    val doseValue: DoseValue = DoseValue.None,
    /** True when the row came from the combination table rather than the per-substance one. */
    val fromCombination: Boolean = false,
    val indicationAr: String? = null,
    val totalDailyLow: String? = null,
    val totalDailyHigh: String? = null,
    val totalDailyUnit: String? = null,
    val elementalAmount: String? = null,
    val elementalUnit: String? = null,
    val frequencyAr: String? = null,
    val routeAr: String? = null,
    val doseShape: String? = null,
)

/**
 * The dose figure the pack carries as its own column, when it carries one.
 *
 * The screen never works a number out of the sentence: it shows what the file holds here, and when
 * the file holds nothing it shows the file's sentence instead. A range is shown as the range,
 * because one end of it is not the dose.
 */
sealed class DoseValue {
    /** No figure the pack stands behind: the screen shows the sentence. */
    data object None : DoseValue()
    /** One amount and its unit, as the pack words it: "750" + "mg". */
    data class Single(val amount: String, val unit: String) : DoseValue()
    /** Two ends and the unit, as the pack words them. */
    data class Range(val low: String, val high: String, val unit: String) : DoseValue()
    /** A per-weight figure: the amount per kg, the unit the pack uses for it, and the pack's basis. */
    data class Weight(val amount: String, val unit: String, val basis: String?) : DoseValue()
}

/** The words a hero may show for this row: the pack's figure, or nothing when it carries none. */
val GenericDoseRule.heroFigure: String?
    get() = when (val v = doseValue) {
        is DoseValue.None -> null
        is DoseValue.Single -> latinDigits(v.amount) + " " + latinDigits(v.unit)
        is DoseValue.Range -> latinDigits(v.low) + " - " + latinDigits(v.high) + " " + latinDigits(v.unit)
        is DoseValue.Weight -> latinDigits(v.amount) + " " + latinDigits(v.unit)
    }

/** Latin digits everywhere on the screen, whatever the file used. */
internal fun latinDigits(s: String): String {
    val out = StringBuilder(s.length)
    for (ch in s) {
        out.append(
            when (ch) {
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                else -> ch
            },
        )
    }
    return out.toString()
}

/** One product's dose answer: who it is, what it links to, and the rows in the file's own order. */
data class ProductDose(
    val pdMed: String,
    val tradeNameAr: String?,
    val tradeNameEn: String?,
    /** 'منفرد' or the combination kind the build recorded. */
    val combinationType: String?,
    val ingredientCodes: String?,
    val ruleCount: Int,
    val weightRuleCount: Int,
    val ageRuleCount: Int,
    val fixedRuleCount: Int,
    val rules: List<GenericDoseRule>,
) {
    /** Usable doses and explicit text-only answers; no other unusable rows are exposed. */
    val shownRules: List<GenericDoseRule> get() = rules.filter { it.canShowSourceAnswer }
    /** Rows the file keeps but cannot show as a dose, counted so the screen can say so honestly. */
    val withheldCount: Int get() = rules.size - shownRules.size
}

sealed class GenericDoseLookup {
    data class Loaded(val product: ProductDose) : GenericDoseLookup()
    /** The product is in the catalogue but the dose file has no link for it. */
    data object NotCovered : GenericDoseLookup()
    /** The doses or medicines pack is not on this phone yet. */
    data object NotInstalled : GenericDoseLookup()
    data class Failed(val message: String) : GenericDoseLookup()
}

internal object LocalDoseGeneric {

    fun lookup(ctx: Context, legacyRow: Long): GenericDoseLookup {
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return GenericDoseLookup.NotInstalled
        val doses = DeviceDb.dosesDb(ctx) ?: return GenericDoseLookup.NotInstalled
        return read(medicines, doses, legacyRow)
    }

    /** The product's own id, as the product page carries it, resolved to the row the pack links by. */
    fun lookupByProductUuid(ctx: Context, productId: String): GenericDoseLookup {
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return GenericDoseLookup.NotInstalled
        val doses = DeviceDb.dosesDb(ctx) ?: return GenericDoseLookup.NotInstalled
        val pdMed = try {
            medicines.rawQuery("SELECT pd_med FROM product WHERE pd_med = ? LIMIT 1", arrayOf(productId))
                .use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0)?.takeIf { it.isNotBlank() } else null }
        } catch (_: Exception) {
            null
        } ?: return GenericDoseLookup.NotCovered
        return readMed(medicines, doses, pdMed)
    }

    fun lookupByMed(ctx: Context, pdMed: String): GenericDoseLookup {
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return GenericDoseLookup.NotInstalled
        val doses = DeviceDb.dosesDb(ctx) ?: return GenericDoseLookup.NotInstalled
        return readMed(medicines, doses, pdMed)
    }

    /** The row number the search and the product page use, resolved to the product's own code. */
    internal fun pdMedForRow(medicines: DeviceDb.DbHandle, legacyRow: Long): String? {
        try {
            medicines.rawQuery("SELECT pd_med FROM product WHERE legacy_row_id = ? LIMIT 1", arrayOf(legacyRow.toString()))
                .use { c -> if (c.moveToFirst() && !c.isNull(0)) return c.getString(0)?.takeIf { it.isNotBlank() } }
        } catch (_: Exception) {
            // A pack that predates the column answers with an error; the identifier table is next.
        }
        val uuid = try {
            medicines.rawQuery(
                "SELECT pd_med FROM product_identifier WHERE scheme = 'legacy_row_id' AND value = ? LIMIT 1",
                arrayOf(legacyRow.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        if (uuid != null) {
            try {
                medicines.rawQuery("SELECT pd_med FROM product WHERE pd_med = ? LIMIT 1", arrayOf(uuid))
                    .use { c -> if (c.moveToFirst() && !c.isNull(0)) return c.getString(0)?.takeIf { it.isNotBlank() } }
            } catch (_: Exception) {
                return null
            }
        }
        return null
    }

    internal fun read(medicines: DeviceDb.DbHandle, doses: DeviceDb.DbHandle, legacyRow: Long): GenericDoseLookup {
        val pdMed = pdMedForRow(medicines, legacyRow) ?: return GenericDoseLookup.NotCovered
        return readMed(medicines, doses, pdMed)
    }

    /** True when this pack carries [table]. The engine pack carries none of the legacy tables. */
    private fun hasTable(doses: DeviceDb.DbHandle, table: String): Boolean = try {
        doses.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
            arrayOf(table),
        ).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    internal fun readMed(medicines: DeviceDb.DbHandle, doses: DeviceDb.DbHandle, pdMed: String): GenericDoseLookup {
        // A pack without the link table is the engine pack: it covers doses through
        // product_calc_profile and dose_rule_engine, so this reader has nothing to answer with and
        // must not report a failure (main, 19 Dec 2026).
        if (!hasTable(doses, "product_dose_link")) return GenericDoseLookup.NotCovered
        return try {
            var tradeAr: String? = null
            var tradeEn: String? = null
            var combinationType: String? = null
            var doseKey: String? = null
            var setKey: String? = null
            var ingredientCodes: String? = null
            var ruleCount = 0
            var weightRules = 0
            var ageRules = 0
            var fixedRules = 0
            val linked = doses.rawQuery(
                "SELECT trade_ar, trade_en, combination_type, dose_key, set_key, ingredient_codes," +
                    " rule_count, weight_rule_count, age_rule_count, fixed_rule_count" +
                    " FROM product_dose_link WHERE pd_med = ? LIMIT 1",
                arrayOf(pdMed),
            ).use { c ->
                if (!c.moveToFirst()) return@use false
                tradeAr = if (c.isNull(0)) null else c.getString(0)
                tradeEn = if (c.isNull(1)) null else c.getString(1)
                combinationType = if (c.isNull(2)) null else c.getString(2)
                doseKey = if (c.isNull(3)) null else c.getString(3)?.takeIf { it.isNotBlank() }
                setKey = if (c.isNull(4)) null else c.getString(4)?.takeIf { it.isNotBlank() }
                ingredientCodes = if (c.isNull(5)) null else c.getString(5)
                ruleCount = if (c.isNull(6)) 0 else c.getInt(6)
                weightRules = if (c.isNull(7)) 0 else c.getInt(7)
                ageRules = if (c.isNull(8)) 0 else c.getInt(8)
                fixedRules = if (c.isNull(9)) 0 else c.getInt(9)
                true
            }
            if (!linked) return GenericDoseLookup.NotCovered

            // The catalogue's own names are the fallback when the link row carries none.
            if (tradeAr.isNullOrBlank() || tradeEn.isNullOrBlank()) {
                try {
                    medicines.rawQuery(
                        "SELECT trade_name_ar, trade_name_en FROM product WHERE pd_med = ? LIMIT 1",
                        arrayOf(pdMed),
                    ).use { c ->
                        if (c.moveToFirst()) {
                            if (tradeAr.isNullOrBlank() && !c.isNull(0)) tradeAr = c.getString(0)
                            if (tradeEn.isNullOrBlank() && !c.isNull(1)) tradeEn = c.getString(1)
                        }
                    }
                } catch (_: Exception) {
                    // Names are decoration here; the codes and the rules are the answer.
                }
            }

            val rules = ArrayList<GenericDoseRule>()
            if (doseKey != null) {
                doses.rawQuery(
                    "SELECT dose_id, pd_ing, ingredient_name_ar, ingredient_name_en, population, population_ar," +
                        " indication, calc_method, calc_method_ar, age_min, age_max, age_unit, weight_min_kg," +
                        " weight_max_kg, dose_text, dose_per_kg, frequency_text, max_single_text, max_daily_text," +
                        " route_form, source_name, source_url, note, is_dose_text_usable, status" +
                        valueSelect(doses, "dose_rule_generic") +
                        " FROM dose_rule_generic WHERE pd_ing = ?" +
                        " ORDER BY population, indication, age_min, weight_min_kg",
                    arrayOf(doseKey),
                ).use { c ->
                    while (c.moveToNext()) rules.add(genericRow(c))
                }
            }
            if (setKey != null) {
                try {
                    doses.rawQuery(
                        "SELECT cdose_id, ingredient_codes, name_ar, name_en, population, population_ar," +
                            " indication, calc_method, calc_method_ar, age_min, age_max, age_unit, weight_min_kg," +
                            " weight_max_kg, dose_text, dose_per_kg, frequency_text, max_single_text, max_daily_text," +
                            " route_form, source_name, source_url, note, is_dose_text_usable, status" +
                            valueSelect(doses, "combination_dose_rule") +
                            " FROM combination_dose_rule WHERE set_key = ?" +
                            " ORDER BY population, indication, age_min, weight_min_kg",
                        arrayOf(setKey),
                    ).use { c ->
                        while (c.moveToNext()) rules.add(combinationRow(c))
                    }
                } catch (_: Exception) {
                    // A pack without the combination table simply has no combination rows.
                }
            }

            GenericDoseLookup.Loaded(
                ProductDose(
                    pdMed = pdMed,
                    tradeNameAr = tradeAr,
                    tradeNameEn = tradeEn,
                    combinationType = combinationType,
                    ingredientCodes = ingredientCodes,
                    ruleCount = ruleCount,
                    weightRuleCount = weightRules,
                    ageRuleCount = ageRules,
                    fixedRuleCount = fixedRules,
                    rules = rules,
                ),
            )
        } catch (e: Exception) {
            // A failed read on installed files is not the same fact as the files being absent.
            GenericDoseLookup.Failed("the dose read failed on this phone: " + (e.message ?: e.javaClass.simpleName))
        }
    }

    private fun genericRow(c: android.database.Cursor): GenericDoseRule = GenericDoseRule(
        doseId = c.getString(0) ?: "",
        ingredientCode = c.getString(1) ?: "",
        ingredientNameAr = str(c, 2),
        ingredientNameEn = str(c, 3),
        population = str(c, 4),
        populationAr = str(c, 5),
        indication = str(c, 6),
        calcMethod = str(c, 7),
        calcMethodAr = str(c, 8),
        ageMin = num(c, 9),
        ageMax = num(c, 10),
        ageUnit = str(c, 11),
        weightMinKg = num(c, 12),
        weightMaxKg = num(c, 13),
        doseText = str(c, 14),
        dosePerKg = str(c, 15),
        frequencyText = str(c, 16),
        maxSingleText = str(c, 17),
        maxDailyText = str(c, 18),
        routeForm = str(c, 19),
        sourceName = str(c, 20),
        sourceUrl = str(c, 21),
        note = str(c, 22),
        usable = !c.isNull(23) && c.getInt(23) != 0,
        status = str(c, 24),
        doseValue = doseValueFrom(c),
        fromCombination = false,
        indicationAr = str(c, 33),
        totalDailyLow = str(c, 34),
        totalDailyHigh = str(c, 35),
        totalDailyUnit = str(c, 36),
        elementalAmount = str(c, 37),
        elementalUnit = str(c, 38),
        frequencyAr = str(c, 39),
        routeAr = str(c, 40),
        doseShape = str(c, 41),
    )

    private fun combinationRow(c: android.database.Cursor): GenericDoseRule = GenericDoseRule(
        doseId = c.getString(0) ?: "",
        ingredientCode = c.getString(1) ?: "",
        ingredientNameAr = str(c, 2),
        ingredientNameEn = str(c, 3),
        population = str(c, 4),
        populationAr = str(c, 5),
        indication = str(c, 6),
        calcMethod = str(c, 7),
        calcMethodAr = str(c, 8),
        ageMin = num(c, 9),
        ageMax = num(c, 10),
        ageUnit = str(c, 11),
        weightMinKg = num(c, 12),
        weightMaxKg = num(c, 13),
        doseText = str(c, 14),
        dosePerKg = str(c, 15),
        frequencyText = str(c, 16),
        maxSingleText = str(c, 17),
        maxDailyText = str(c, 18),
        routeForm = str(c, 19),
        sourceName = str(c, 20),
        sourceUrl = str(c, 21),
        note = str(c, 22),
        usable = !c.isNull(23) && c.getInt(23) != 0,
        status = str(c, 24),
        doseValue = doseValueFrom(c),
        fromCombination = true,
        indicationAr = str(c, 33),
        totalDailyLow = str(c, 34),
        totalDailyHigh = str(c, 35),
        totalDailyUnit = str(c, 36),
        elementalAmount = str(c, 37),
        elementalUnit = str(c, 38),
        frequencyAr = str(c, 39),
        routeAr = str(c, 40),
        doseShape = str(c, 41),
    )

    /**
     * Which calculation methods each listed medicine actually has, from the pack's own link table.
     *
     * `product_dose_link` carries the counts the build recorded per medicine: how many of its rules
     * are per weight, per age and fixed. A medicine with a zero count for a method does not offer
     * it, so the list a person reads is the pack's statement, not a guess from the name. Read-only,
     * one open of the two files for the whole list, and a row that is not in the link table simply
     * has no methods to show.
     */
    internal fun methodKeysByRow(ctx: Context, legacyRows: List<Long>): Map<Long, List<String>> {
        if (legacyRows.isEmpty()) return emptyMap()
        DoseEngine.methodKeysByRow(ctx, legacyRows)?.takeIf { it.isNotEmpty() }?.let { return it }
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return emptyMap()
        val doses = DeviceDb.dosesDb(ctx) ?: return emptyMap()
        val out = HashMap<Long, List<String>>()
        for (row in legacyRows.distinct()) {
            val pdMed = pdMedForRow(medicines, row) ?: continue
            try {
                doses.rawQuery(
                    "SELECT weight_rule_count, age_rule_count, fixed_rule_count" +
                        " FROM product_dose_link WHERE pd_med = ? LIMIT 1",
                    arrayOf(pdMed),
                ).use { c ->
                    if (c.moveToFirst()) {
                        val keys = ArrayList<String>(3)
                        if (!c.isNull(0) && c.getInt(0) > 0) keys.add("weight")
                        if (!c.isNull(1) && c.getInt(1) > 0) keys.add("age")
                        if (!c.isNull(2) && c.getInt(2) > 0) keys.add("fixed")
                        out[row] = keys
                    }
                }
            } catch (_: Exception) {
                // A pack without the link table has no methods to state; the card shows none.
            }
        }
        return out
    }

    /**
     * The pack's own value columns, in whatever names it ships them: the six that were agreed, or
     * the older pack that has none. Each column is chosen by name, so an installed pack that
     * predates them reads as "no figure" instead of failing the whole query.
     */
    private fun valueSelect(doses: DeviceDb.DbHandle, table: String): String {
        val cols = columnsOf(doses, table)
        fun pick(vararg names: String): String? = names.firstOrNull { cols.contains(it) }
        val kind = pick("dose_value_kind", "value_kind")
        // The pinned names first, then the shapes an older or half-written pack may carry.
        val fields = listOf("amount", "unit", "low", "high", "per_kg", "per_kg_unit", "basis").map { f ->
            pick("dose_value_$f", "dose_$f", f)
        }
        val sourceFields = listOf(
            "indication_ar", "total_daily_low", "total_daily_high", "total_daily_unit", "elemental_amount", "elemental_unit",
            "frequency_ar", "route_ar", "dose_shape",
        ).map { pick(it) }
        val parts = listOf(kind) + fields + sourceFields
        return parts.joinToString("") { if (it == null) ", NULL" else ", $it" }
    }

    private fun columnsOf(doses: DeviceDb.DbHandle, table: String): Set<String> = try {
        doses.rawQuery("PRAGMA table_info($table)", null).use { c ->
            buildSet { while (c.moveToNext()) c.getString(1)?.let { add(it) } }
        }
    } catch (_: Exception) {
        emptySet()
    }

    /**
     * Column order set by [valueSelect]: kind, amount, unit, low, high, per_kg, per_kg_unit, basis.
     *
     * The kind is the whole judgement: the pack writes a figure only on the rows it stands behind,
     * so single, range and weight are confident and anything else is the sentence case.
     */
    private fun doseValueFrom(c: android.database.Cursor): DoseValue {
        if (c.columnCount < 33) return DoseValue.None
        val kind = str(c, 25)?.lowercase() ?: return DoseValue.None
        val amount = str(c, 26)
        val unit = str(c, 27)
        val low = str(c, 28)
        val high = str(c, 29)
        val perKg = str(c, 30)
        val perKgUnit = str(c, 31)
        val basis = str(c, 32)
        return when (kind) {
            "single", "fixed", "value" ->
                if (amount != null && unit != null) DoseValue.Single(amount, unit) else DoseValue.None
            "range" -> {
                // The pack is built with low below high, and this keeps that true for any pack that is
                // not: the low end is always the smaller number, whatever order the row holds them in.
                val a = low?.toDoubleOrNull()
                val b = high?.toDoubleOrNull()
                when {
                    low == null || high == null || unit == null -> DoseValue.None
                    a != null && b != null && a > b -> DoseValue.Range(high, low, unit)
                    else -> DoseValue.Range(low, high, unit)
                }
            }
            "weight", "per_kg", "perkg", "mg_kg" -> {
                val a = perKg ?: amount
                val u = perKgUnit ?: unit
                if (a != null && u != null) DoseValue.Weight(a, u, basis) else DoseValue.None
            }
            else -> DoseValue.None
        }
    }

    private fun str(c: android.database.Cursor, i: Int): String? =
        if (c.isNull(i)) null else c.getString(i)?.takeIf { it.isNotBlank() }

    private fun num(c: android.database.Cursor, i: Int): Double? =
        if (c.isNull(i)) null else c.getDouble(i)
}
