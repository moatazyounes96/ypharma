package com.younes.ypharma.data

import com.younes.ypharma.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Sourced clinical reference data: reviewed dose rules and the drug's own label interaction text.
 *
 * Every row here comes from a citable source and carries that source with it. Nothing is computed
 * when no reviewed rule exists: the caller gets a plain "not covered" state and must render it as
 * such, never as "no dose needed" or "no interactions".
 */
data class DoseRule(
    val id: Long,
    val ingredientKey: String,
    val ingredientLabel: String,
    val route: String,
    val indication: String?,
    val population: String,
    val ageMinMonths: Int?,
    val ageMaxMonths: Int?,
    val weightMinKg: Double?,
    val weightMaxKg: Double?,
    val per: String,               // "dose" or "day"
    val mgPerKgLow: Double?,
    val mgPerKgHigh: Double?,
    val fixedMgLow: Double?,
    val fixedMgHigh: Double?,
    val intervalHours: Double?,
    val maxDosesPerDay: Double?,
    val maxSingleMg: Double?,
    val maxDailyMg: Double?,
    val maxMgPerKgPerDay: Double?,
    val freqEn: String?,
    val freqAr: String?,
    val noteEn: String?,
    val noteAr: String?,
    val sourceTitle: String?,
    val sourceUrl: String?,
    val sourceSection: String?,
    val sourceQuote: String?,
    val reviewStatus: String
) {
    val isApproved: Boolean get() = reviewStatus.equals("approved", ignoreCase = true)

    /** True when this row can only be applied to a known body weight. */
    val needsWeight: Boolean get() = mgPerKgLow != null || mgPerKgHigh != null || maxMgPerKgPerDay != null

    fun matches(ageMonths: Int?, weightKg: Double?): Boolean {
        if (ageMonths != null) {
            if (ageMinMonths != null && ageMonths < ageMinMonths) return false
            if (ageMaxMonths != null && ageMonths > ageMaxMonths) return false
        }
        if (weightKg != null) {
            if (weightMinKg != null && weightKg < weightMinKg) return false
            if (weightMaxKg != null && weightKg > weightMaxKg) return false
        }
        return true
    }

    /**
     * The computed amount for one administration, or null when a weight is needed and none was given.
     * Caps are applied as the label states them: a per-dose ceiling and a per-day ceiling.
     */
    fun amountPerDose(weightKg: Double?): Double? {
        val raw: Double = when {
            fixedMgLow != null && fixedMgHigh != null -> (fixedMgLow + fixedMgHigh) / 2.0
            mgPerKgLow != null && mgPerKgHigh != null && weightKg != null -> {
                val low = mgPerKgLow * weightKg
                val high = mgPerKgHigh * weightKg
                val perDose = if (per == "day") (low + high) / 2.0 / dosesPerDay() else (low + high) / 2.0
                perDose
            }
            else -> return null
        }
        val capped = maxSingleMg?.let { minOf(raw, it) } ?: raw
        return capped
    }

    fun dosesPerDay(): Double {
        maxDosesPerDay?.let { if (it > 0) return it }
        intervalHours?.let { if (it > 0) return 24.0 / it }
        return 1.0
    }

    fun dailyTotal(weightKg: Double?): Double? {
        val perDose = amountPerDose(weightKg) ?: return null
        val total = perDose * dosesPerDay()
        val cap = maxDailyMg ?: (maxMgPerKgPerDay?.let { w -> weightKg?.let { it * w } })
        return cap?.let { minOf(total, it) } ?: total
    }
}

sealed class DoseLookup {
    data class Rules(val ingredientKey: String, val rules: List<DoseRule>) : DoseLookup()
    /** The catalog has this product, but no reviewed dose rule exists for its active ingredient. */
    data object NotCovered : DoseLookup()
    /**
     * The product combines this ingredient with others. A rule written for the single-ingredient
     * label does not apply to the combination, so the calculator declines instead of dosing it.
     */
    data class MultiIngredient(val ingredientKey: String, val ingredientCount: Int) : DoseLookup()
    data class Failed(val message: String) : DoseLookup()
}

sealed class LabelInteraction {
    data class Text(val text: String, val language: String) : LabelInteraction()
    /** The product is in the leaflet dataset, but its label carries no interactions section. */
    data object NoSection : LabelInteraction()
    /** The product is not in the leaflet dataset at all. */
    data object NotCovered : LabelInteraction()
    data class Failed(val message: String) : LabelInteraction()
}

object ClinicalReference {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun get(url: String, key: String): String? {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Accept", "application/json")
            .get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun catalogUrl(path: String): String =
        BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/') + "/rest/v1/" + path

    private fun detailsUrl(path: String): String =
        BuildConfig.DETAILS_URL.trimEnd('/') + "/rest/v1/" + path

    /** Dose rules for a catalog product, keyed by the product's mapped active ingredient. */
    suspend fun doseRulesForProduct(productId: Long): DoseLookup = withContext(Dispatchers.IO) {
        try {
            val mapJson = get(catalogUrl("dose_product_public?product_id=eq.$productId&select=rule_key,ingredient_count,is_combo,rule_applies"),
                BuildConfig.SUPABASE_PRIMARY_ANON_KEY)
                ?: return@withContext DoseLookup.Failed("dose map unavailable")
            val mapArr = JSONArray(mapJson)
            if (mapArr.length() == 0) return@withContext DoseLookup.NotCovered
            val mapRow = mapArr.getJSONObject(0)
            val key = mapRow.optString("rule_key")
            if (key.isBlank()) return@withContext DoseLookup.NotCovered
            if (!mapRow.optBoolean("rule_applies", true)) {
                return@withContext DoseLookup.MultiIngredient(key, mapRow.optInt("ingredient_count", 2))
            }
            val rulesJson = get(catalogUrl("dose_rule_public?ingredient_key=eq.$key&order=id"),
                BuildConfig.SUPABASE_PRIMARY_ANON_KEY)
                ?: return@withContext DoseLookup.Failed("dose rules unavailable")
            val arr = JSONArray(rulesJson)
            val rules = (0 until arr.length()).map { parseRule(arr.getJSONObject(it)) }
            if (rules.isEmpty()) DoseLookup.NotCovered else DoseLookup.Rules(key, rules)
        } catch (e: Exception) {
            DoseLookup.Failed(e.localizedMessage ?: "dose lookup failed")
        }
    }

    private fun JSONObject.d(k: String): Double? =
        if (isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }

    private fun JSONObject.i(k: String): Int? = if (isNull(k)) null else optInt(k)

    private fun JSONObject.s(k: String): String? =
        if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }

    private fun parseRule(o: JSONObject) = DoseRule(
        id = o.optLong("id"),
        ingredientKey = o.optString("ingredient_key"),
        ingredientLabel = o.optString("ingredient_label"),
        route = o.optString("route"),
        indication = o.s("indication"),
        population = o.optString("population"),
        ageMinMonths = o.i("age_min_months"),
        ageMaxMonths = o.i("age_max_months"),
        weightMinKg = o.d("weight_min_kg"),
        weightMaxKg = o.d("weight_max_kg"),
        per = o.optString("per"),
        mgPerKgLow = o.d("mg_per_kg_low"),
        mgPerKgHigh = o.d("mg_per_kg_high"),
        fixedMgLow = o.d("fixed_mg_low"),
        fixedMgHigh = o.d("fixed_mg_high"),
        intervalHours = o.d("interval_hours"),
        maxDosesPerDay = o.d("max_doses_per_day"),
        maxSingleMg = o.d("max_single_mg"),
        maxDailyMg = o.d("max_daily_mg"),
        maxMgPerKgPerDay = o.d("max_mg_per_kg_per_day"),
        freqEn = o.s("freq_en"),
        freqAr = o.s("freq_ar"),
        noteEn = o.s("note_en"),
        noteAr = o.s("note_ar"),
        sourceTitle = o.s("source_title"),
        sourceUrl = o.s("source_url"),
        sourceSection = o.s("source_section"),
        sourceQuote = o.s("source_quote"),
        reviewStatus = o.optString("review_status", "pending")
    )

    /**
     * The drug's own interactions text, straight from the official leaflet dataset.
     * Three outcomes are kept apart on purpose: text, "the label has no such section", and
     * "this product is not in the leaflet dataset".
     */
    suspend fun labelInteractions(productId: Long, arabic: Boolean): LabelInteraction = withContext(Dispatchers.IO) {
        try {
            val json = get(detailsUrl("package_details?row_no=eq.$productId&limit=1"),
                BuildConfig.DETAILS_ANON_KEY)
                ?: return@withContext LabelInteraction.Failed("leaflet service unavailable")
            val arr = JSONArray(json)
            if (arr.length() == 0) return@withContext LabelInteraction.NotCovered
            val o = arr.getJSONObject(0)
            val en = if (o.isNull("interactions_en")) null else o.optString("interactions_en").takeIf { it.isNotBlank() }
            val ar = if (o.isNull("interactions_ar")) null else o.optString("interactions_ar").takeIf { it.isNotBlank() }
            when {
                arabic && ar != null -> LabelInteraction.Text(ar, "ar")
                !arabic && en != null -> LabelInteraction.Text(en, "en")
                ar != null -> LabelInteraction.Text(ar, "ar")
                en != null -> LabelInteraction.Text(en, "en")
                else -> LabelInteraction.NoSection
            }
        } catch (e: Exception) {
            LabelInteraction.Failed(e.localizedMessage ?: "leaflet lookup failed")
        }
    }

    /**
     * The single switch the pharmacist flips to enable the calculator. "approved" means the rules
     * have been reviewed; anything else (including a failed read) keeps the review banner up.
     */
    suspend fun reviewStatus(): String? = withContext(Dispatchers.IO) {
        try {
            val json = get(catalogUrl("dose_calc_status?select=status&limit=1"),
                BuildConfig.SUPABASE_PRIMARY_ANON_KEY) ?: return@withContext null
            val arr = JSONArray(json)
            if (arr.length() == 0) null else arr.getJSONObject(0).optString("status").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    /** True when at least one dose rule row is still waiting for clinical review. */
    fun anyPending(rules: List<DoseRule>): Boolean = rules.any { !it.isApproved }
}
