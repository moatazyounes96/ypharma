package com.younes.pharmadex

import com.younes.pharmadex.data.DoseValue
import com.younes.pharmadex.data.GenericDoseRule
import com.younes.pharmadex.data.ProductDose
import org.json.JSONArray

/** From the release pack worker's exports of the deduped ANSCHLARIN rows. */
internal object SourceDoseMethodFixtures {
    fun product(combination: Boolean): ProductDose {
        val path = if (combination) "combination" else "single"
        val json = requireNotNull(javaClass.getResourceAsStream("/dose-methods/$path.json"))
            .bufferedReader().use { it.readText() }
        val items = JSONArray(json)
        val rules = (0 until items.length()).map { index ->
            val row = items.getJSONObject(index)
            fun s(key: String) = row.optString(key).takeIf { it.isNotBlank() }
            fun n(key: String) = s(key)?.toDoubleOrNull()
            val value = when (s("dose_value_kind")) {
                "single", "fixed", "value" -> s("dose_amount")?.let { x -> s("dose_unit")?.let { DoseValue.Single(x, it) } }
                "range" -> s("dose_low")?.let { low -> s("dose_high")?.let { high -> s("dose_unit")?.let { DoseValue.Range(low, high, it) } } }
                "weight" -> s("dose_value_per_kg")?.let { x -> s("dose_per_kg_unit")?.let { DoseValue.Weight(x, it, s("dose_basis")) } }
                else -> null
            }
            GenericDoseRule(
                doseId = row.getString("dose_id"), ingredientCode = row.getString("ingredient_code"),
                ingredientNameAr = s("ingredient_name_ar"), ingredientNameEn = s("ingredient_name_en"),
                population = s("population"), populationAr = s("population_ar"), indication = s("indication"),
                calcMethod = s("calc_method"), calcMethodAr = s("calc_method_ar"), ageMin = n("age_min"), ageMax = n("age_max"),
                ageUnit = s("age_unit"), weightMinKg = n("weight_min_kg"), weightMaxKg = n("weight_max_kg"),
                doseText = s("dose_text"), dosePerKg = s("dose_per_kg"), frequencyText = s("frequency_text"),
                maxSingleText = s("max_single_text"), maxDailyText = s("max_daily_text"), routeForm = s("route_form"),
                sourceName = s("source_name"), sourceUrl = s("source_url"), note = null, usable = s("is_dose_text_usable") == "1",
                status = s("status"), doseValue = value ?: DoseValue.None, fromCombination = row.getBoolean("from_combination"),
                indicationAr = s("indication_ar"), totalDailyLow = s("total_daily_low"), totalDailyHigh = s("total_daily_high"),
                totalDailyUnit = s("total_daily_unit"), elementalAmount = s("elemental_amount"), elementalUnit = s("elemental_unit"),
            )
        }
        return ProductDose(
            pdMed = if (combination) "PD-MED-08676" else "PD-MED-08677",
            tradeNameAr = "أنشلارين شراب", tradeNameEn = if (combination) "Anschlarin" else "ANSCHLARIN syrup",
            combinationType = null, ingredientCodes = rules.first().ingredientCode,
            // Deliberately use the stale cached counts in this fixture. The UI must count the loaded records instead.
            ruleCount = if (combination) 1 else 46, weightRuleCount = 4, ageRuleCount = 30, fixedRuleCount = 12,
            rules = rules,
        )
    }
}
