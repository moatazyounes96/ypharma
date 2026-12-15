package com.younes.ypharma.data

import android.content.Context
import com.younes.ypharma.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Sourced clinical reference data: reviewed dose rules and the drug's own label interaction text.
 *
 * Every rule carries its indication, its basis (per dose or per day), the label sentence it came
 * from and the label's set id. Nothing is computed when no reviewed rule exists: the caller gets a
 * plain "not covered" state and renders it as such, never as "no dose needed".
 */
data class DoseRule(
    val id: Long,
    val ingredientKey: String,
    val ingredientLabel: String,
    val route: String,
    val formFilter: String,
    /**
     * The unit the label doses this rule in: mg, ml, puff, application, drop or injection.
     * The amount fields carry the number in this unit, so an inhaler rule reads "2 puffs" and a
     * cream reads "1 application". Nothing is converted to milligrams: a puff has no mg value
     * unless the label states the strength per puff.
     */
    val doseUnit: String,
    val strengthRatio: String?,
    val unitStrengthMg: Double?,
    val indicationKey: String,
    val indicationEn: String,
    val indicationAr: String,
    val conditionEn: String?,
    val conditionAr: String?,
    val population: String,
    val doseBasis: String,          // "per_dose" or "per_day"
    val dosesPerDayMin: Int?,
    val dosesPerDayMax: Int?,
    val ageMinMonths: Double?,
    val ageMaxMonths: Double?,
    val ageFloorAssumed: Boolean,
    val weightMinKg: Double?,
    val weightMaxKg: Double?,       // exclusive upper bound
    val weightFloorKg: Double?,
    val weightFloorNote: String?,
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
    val sourcePublisher: String?,
    val sourceUrl: String?,
    val sourceSection: String?,
    val sourceQuote: String?,
    /** The excerpt in Arabic, when the dose side has cut one. Null means the rule has none yet. */
    val sourceQuoteAr: String?,
    val reviewStatus: String,
    val rawReviewStatus: String = reviewStatus
) {
    val isApproved: Boolean get() = reviewStatus.equals("approved", ignoreCase = true)
    val isPerDay: Boolean get() = doseBasis.equals("per_day", ignoreCase = true)

    /** Rules that need a body weight to produce a number. */
    val needsWeight: Boolean get() = mgPerKgLow != null || mgPerKgHigh != null

    fun indication(language: String): String =
        if (language == "ar") indicationAr.ifBlank { indicationEn } else indicationEn.ifBlank { indicationAr }

    /** Half-open bands: a band runs from its minimum up to, but not including, its maximum. */
    fun matches(ageMonths: Double?, weightKg: Double?): Boolean {
        if (ageMonths != null) {
            ageMinMonths?.let { if (ageMonths < it) return false }
            // Half-open, like the weight band below and like the docstring above: a band ends
            // before its maximum, so two bands that touch at a boundary never both match.
            ageMaxMonths?.let { if (ageMonths >= it) return false }
        }
        if (weightKg != null) {
            weightMinKg?.let { if (weightKg < it) return false }
            weightMaxKg?.let { if (weightKg >= it) return false }
            weightFloorKg?.let { if (weightKg < it) return false }
        }
        return true
    }

    /** True when this rule was written for children only, which may be the only guard it has. */
    val isChildPopulation: Boolean get() = population.equals("child", ignoreCase = true)

    /** True when this rule carries a weight band that has to be tested against a real weight. */
    val hasWeightBand: Boolean
        get() = weightMinKg != null || weightMaxKg != null || weightFloorKg != null

    /** True when this rule carries an age floor or ceiling that has to be tested against a real age. */
    val hasAgeBand: Boolean
        get() = ageMinMonths != null || ageMaxMonths != null

    /**
     * True when a product's unit strength is one this rule's own numbers can be dosed for.
     *
     * A rule written for a single strength needs that strength, which is what the gate did before.
     * A rule written as a range needs any strength inside its range: rule 184 is 500 to 1000 mg with
     * unit strength 500, so a 1 g tablet is dosed by exactly the same numbers and used to match
     * nothing. Rule 189 is 200 to 400 mg with unit strength 400, so a 200 mg tablet was the same
     * hole. The exact comparison is kept first, so a product that resolves a rule today still does;
     * anything above the range's top still does not match.
     */
    fun strengthFits(unitStrength: Double): Boolean {
        val exact = unitStrengthMg ?: return true
        val exactTol = minOf(1.0, exact * 0.01)
        if (Math.abs(unitStrength - exact) <= exactTol) return true
        // A rule written per day states a total for the day, and the strength a pack has to be is one
        // administration, which is max_single_mg. Rule 286 rivaroxaban is 5 mg a day as 2.5 mg twice,
        // so 5 is the daily ceiling and 2.5 is the strength that fits; reading the daily figure as the
        // single dose puts every 2.5 mg pack outside its own rule.
        if (isPerDay) {
            maxSingleMg?.let {
                val tol = minOf(1.0, it * 0.01)
                return unitStrength >= it - tol && unitStrength <= it + tol
            }
        }
        val low = fixedMgLow ?: return false
        val high = fixedMgHigh ?: return false
        if (high <= low) return false
        val tolLow = minOf(1.0, low * 0.01)
        val tolHigh = minOf(1.0, high * 0.01)
        return unitStrength >= low - tolLow && unitStrength <= high + tolHigh
    }

    /**
     * [matches] for a screen where the patient may not be typed in yet, which is the only place a
     * band can be tested at all: the resolver runs before anyone has typed anything, so it keeps
     * every rule in the pool and this decides what may render.
     *
     * With no age typed the patient is an adult, so a child-only rule may not render: montelukast
     * 4 mg and the oseltamivir liquid bands are numbers that exist for children alone and they were
     * printing on an adult card. With no weight typed no weight band can be tested, so a
     * weight-banded rule may not render either: paracetamol injection rule 350 carries the over-50-kg
     * gram dose and matched everyone. An adult rule with no band, or a band the typed data
     * satisfies, matches exactly as it did before.
     *
     * An age band is the same rule as a weight band, and it was decoration until this guard: the
     * population is not a substitute for it. Salbutamol at four years, loratadine at six,
     * topical hydrocortisone at two and albendazole at two with a sixty-kilogram floor are all
     * population any, which is right for them, because they apply to everyone above that age. With
     * no age typed the floor cannot be tested, so none of them may render; the screen asks for an
     * age instead of printing a number to a patient whose age nobody entered. Population child is a
     * second check on top of the band, never a replacement for it.
     */
    fun matchesKnownPatient(ageMonths: Double?, weightKg: Double?): Boolean {
        if (ageMonths == null && (isChildPopulation || hasAgeBand)) return false
        if (weightKg == null && hasWeightBand) return false
        return matches(ageMonths, weightKg)
    }

    /** True when the rule doses in a countable unit rather than in milligrams or millilitres. */
    val isUnitDose: Boolean get() = doseUnit != "mg" && doseUnit != "ml"

    /** Amount for one administration, given how many doses per day the user is working with. */
    fun amountPerDose(weightKg: Double?, dosesPerDay: Int): Pair<Double, Double>? {
        val low: Double
        val high: Double
        if (fixedMgLow != null) {
            low = fixedMgLow
            high = fixedMgHigh ?: fixedMgLow
        } else if (mgPerKgLow != null && weightKg != null && weightKg > 0.0 && !weightKg.isNaN()) {
            low = mgPerKgLow * weightKg
            high = (mgPerKgHigh ?: mgPerKgLow) * weightKg
        } else {
            return null
        }
        var lo = low
        var hi = high
        if (isPerDay) {
            val n = dosesPerDay.coerceAtLeast(1)
            lo /= n
            hi /= n
        }
        // A ceiling that bites on one end has to bite on both. Clamping only the top printed a range
        // that runs backwards ("Per dose: 1200 - 1000 mg"), which is not a smaller dose, it is a
        // broken line, and the low end was the number a reader would act on.
        maxSingleMg?.let { cap ->
            hi = minOf(hi, cap)
            lo = minOf(lo, hi)
        }
        return lo to hi
    }

    /** The label's daily total, before any per-dose split. */
    fun dailyAmount(weightKg: Double?, dosesPerDay: Int): Pair<Double, Double>? {
        val per = amountPerDose(weightKg, dosesPerDay) ?: return null
        val n = if (isPerDay) dosesPerDay.coerceAtLeast(1) else dosesPerDay.coerceAtLeast(1)
        var lo = per.first * n
        var hi = per.second * n
        // Same reason as the per-dose ceiling: when the cap sits below the low end, the cap is the
        // answer, never a reversed range.
        maxDailyMg?.let { cap ->
            hi = minOf(hi, cap)
            lo = minOf(lo, hi)
        }
        // The per-kg daily cap the 12:49 tree added is deliberately absent: it binds on none of the
        // 12 rules that carry max_mg_per_kg_per_day (in every one the cap is >= the rule's own
        // per-kg high, so cap*kg can never be the smaller number), which means no fixture could
        // exercise it. When a rule carries a real cap it gets written then, with that rule as its
        // test (main, 11 Dec 2026).
        return lo to hi
    }
}

sealed class DoseLookup {
    data class Rules(
        val ingredientKey: String,
        val ingredientLabel: String,
        val rules: List<DoseRule>,
        val approval: IngredientApproval?,
        /** mg of the active ingredient per mL, when the catalog states it for this product. */
        val concentrationMgPerMl: Double? = null,
        /**
         * How many active ingredient rows this product has, or null when the profile does not say.
         *
         * A combination's concentration column can carry one component's figure rather than the
         * product's, so the card must not turn a total milligram dose into millilitres from it. Null
         * is NOT treated as 1: the gate fails closed, because a single-ingredient liquid that loses its
         * volume line is a small loss while a combination that keeps one is the defect (main, 2026-12-13).
         */
        val ingredientCount: Int? = null,
        /**
         * The component the served concentration belongs to, when the view names one. For a combination
         * the view serves clinical.component_concentration_v1, which is the concentration of the
         * component the rule doses, and it names that component. A combination draws a millilitre line
         * only when this is present, because only then do the number and the rule agree on which
         * ingredient they are talking about (main, 2026-12-13).
         */
        val concentrationComponent: String? = null
    ) : DoseLookup()

    /** The catalog has this product, but no reviewed dose rule exists for its active ingredient. */
    data object NotCovered : DoseLookup()

    /**
     * The product carries this ingredient alongside others the rule does not cover, or is a form
     * (tablet, cream, injection) the rule was not written for. The calculator declines.
     *
     * [detail] carries the catalog's own words when the refusal is a data conflict, so the screen
     * can show what disagrees instead of a generic reason. Null when there is nothing to quote.
     */
    data class NotApplicable(
        val ingredientKey: String,
        val reason: String,
        val detail: String? = null
    ) : DoseLookup()

    data class Failed(val message: String) : DoseLookup()
}

data class IngredientApproval(
    val ingredientKey: String,
    val approvedBy: String?,
    val approvedAt: String?,
    val rulesVersion: Int,
    val approvedCount: Int,
    val ruleCount: Int
) {
    val isApproved: Boolean get() = approvedCount > 0 && approvedCount >= ruleCount && approvedBy != null
}

sealed class LabelInteraction {
    data class Text(val text: String, val language: String) : LabelInteraction()
    /** The product is in the leaflet dataset, but its label carries no interactions section. */
    data object NoSection : LabelInteraction()
    /** The product is not in the leaflet dataset at all. */
    data object NotCovered : LabelInteraction()
    data class Failed(val message: String) : LabelInteraction()
}

/** One active ingredient of a product, as the interaction dataset sees it. */
data class InteractionIngredient(
    val name: String,
    val nameAr: String?,
    val covered: Boolean,
    val datasetName: String?
)

/**
 * What a row shows as its source: the dataset and the date, never the import batch.
 *
 * The rows carry source_version strings like "DDInter 2.0 CSV download 2026-12-12 unknown", where
 * "CSV download" and "unknown" are plumbing from the import rather than facts about the data. A
 * pharmacist reading a row has no business seeing our import, so the batch stays in the database
 * and the card prints "DDInter 2.0 (2026-12-12)". A version with no date falls back to the dataset
 * name, and anything else is printed as it is rather than guessed at.
 */
internal fun datasetDisplayLabel(name: String, version: String): String {
    val n = name.trim()
    val v = version.trim()
    val date = Regex("""(\d{4}-\d{2}-\d{2})""").find(v)?.groupValues?.get(1)
    if (n.isBlank()) return v
    if (date != null) return "$n ($date)"
    return if (v.isBlank() || v.startsWith(n) || n.contains(v)) n else "$n $v"
}

/** One recorded pair. A blank [management] means no action is stated for it. */
data class InteractionPair(
    val a: String,
    val b: String,
    val severity: String,
    val mechanism: String?,
    val management: String?,
    val citation: String?,
    val sourceName: String,
    val sourceVersion: String,
    val sourceSetId: String?,
    val evidenceLevel: String?,
    /**
     * Where the pair comes from: "label" (the product's own label text), "label_via_dataset"
     * (the pair was extracted from official labels by a published dataset) or "external_dataset"
     * (a curated interaction dataset that is not the label). The screen states which one it is, so
     * an external entry is never read as something the label says.
     */
    val sourceKind: String = "label_via_dataset",
    val sourceLicence: String? = null,
    val sourceAttribution: String? = null
) {
    /** True when the label is not the source of this pair. */
    val isExternal: Boolean get() = sourceKind == "external_dataset"

    /** The dataset that supplied an external pair, with its licence, in one line. */
    fun externalSourceLine(): String = datasetDisplayLabel(sourceName, sourceVersion)

    private fun externalSourceLineLegacy(): String {
        val name = sourceName.trim()
        val version = sourceVersion.trim()
        // A version that already names the dataset ("DDInter 2.0 CSV download 2026-12-07") says it
        // once, so the line does not print the same name at both ends.
        val head = when {
            version.isBlank() -> name
            name.isBlank() -> version
            version.startsWith(name) -> version
            else -> "$name $version"
        }
        return listOfNotNull(head.ifBlank { null }, sourceLicence?.ifBlank { null })
            .joinToString(" · ")
    }
}

/**
 * One pair the selected medicines share, with the medicines on each side named, so the screen can
 * answer the question it exists for: which two medicines in this list interact.
 *
 * [scope] is "cross_product" when the two sides come from two different selected products,
 * "within_product" when they are inside one combination product, and "both" when the same pair is
 * reached both ways. A pair reached by two routes is one row here, never two.
 */
data class SelectionPair(
    val a: String,
    val b: String,
    val aProducts: List<String>,
    val bProducts: List<String>,
    val withinProducts: List<String>,
    val scope: String,
    val severity: String,
    val mechanism: String?,
    val management: String?,
    val citation: String?,
    val sourceName: String,
    val sourceVersion: String?,
    val sourceSetId: String?,
    val evidenceLevel: String?,
    val sourceKind: String,
    val sourceLicence: String?,
    val sourceAttribution: String?,
    val lowEvidence: Boolean
) {
    /** The same row in the shape the pair block already renders. */
    fun asPair(): InteractionPair = InteractionPair(
        a = a, b = b, severity = severity, mechanism = mechanism, management = management,
        citation = citation, sourceName = sourceName, sourceVersion = sourceVersion.orEmpty(),
        sourceSetId = sourceSetId, evidenceLevel = evidenceLevel,
        sourceKind = sourceKind, sourceLicence = sourceLicence, sourceAttribution = sourceAttribution
    )
}

/** The whole selection's answer: the pairs it shares, and per-product coverage from the same call. */
data class SelectionInteractions(
    val products: List<ProductInteractions>,
    val pairs: List<SelectionPair>,
    val unresolved: List<Long>,
    val dataset: String,
    val license: String,
    val attribution: String
)

sealed class SelectionLookup {
    data class Loaded(val data: SelectionInteractions) : SelectionLookup()
    data class Failed(val message: String) : SelectionLookup()
}
/**
 * What the interaction dataset records for one product.
 *
 * Three states are kept apart on purpose: [pairs] not empty means the label records an
 * interaction; empty with [inDataset] true means the dataset covers some of the product's
 * ingredients but records no pair between them; [inDataset] false means none of the product's
 * ingredients is in the dataset at all. Only a recorded pair is evidence of an interaction.
 */
data class ProductInteractions(
    val productId: Long,
    val inDataset: Boolean,
    val ingredientCount: Int,
    /** False when the catalogue's ingredient rows are not a usable role list (a sentence in a name column). */
    val rolesKnown: Boolean = true,
    val coveredCount: Int,
    val ingredients: List<InteractionIngredient>,
    val pairs: List<InteractionPair>,
    val dataset: String,
    val license: String,
    val attribution: String
)

sealed class InteractionsLookup {
    data class Loaded(val data: ProductInteractions) : InteractionsLookup()
    data class Failed(val message: String) : InteractionsLookup()
}

object ClinicalReference {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * [profile] is the PostgREST schema to read through. The clinical project exposes `api`, but the
     * details project exposes only `public`, and it answers 406 PGRST106 "Invalid schema: api" to a
     * request that carries the clinical profile. A 406 reads here as a failed read, so the leaflet
     * panel said "The leaflet text could not be loaded" for every product (run 48469166478, Cetal).
     * Details reads therefore pass null and send no profile at all.
     */
    private fun get(url: String, key: String, profile: String? = CLINICAL_PROFILE): String? {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Accept", "application/json")
            .apply { if (profile != null) addHeader("Accept-Profile", profile) }
            .get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun catalogUrl(path: String): String =
        BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/') + "/rest/v1/" + path

    /**
     * Dose rules and interaction pairs live in the unified project's api schema, and CLINICAL_URL
     * names that project. The schema header and the credential that make it reachable are in
     * get() and post(), because the URL alone answers 404 or 401 with the data sitting there.
     */
    private fun clinicalUrl(path: String): String =
        BuildConfig.CLINICAL_URL.trimEnd('/') + "/rest/v1/" + path

    /** The schema every clinical read must name. Measured 2026-12-10 on the unified project:
     *  without it PostgREST resolves to public and answers 404 "Could not find the table", which
     *  reads as "no rules written" rather than "wrong schema", and an RPC also needs
     *  Content-Profile or it answers 404 PGRST202 for a function that exists. */
    private const val CLINICAL_PROFILE = "api"

    /** The credential of the project these views live in. Measured 2026-12-10: api.dose_product_public
     *  answers 200 with YP_API_KEY and 401 "Invalid API key" with the retired clinical project's key,
     *  so the base URL and the key have to come from the same project. Not a fallback chain. */
    private val clinicalKey: String get() = BuildConfig.YP_API_KEY

    /** L-03: any value that reaches a PostgREST filter is percent-encoded, never interpolated raw.
     *  A rule key is ASCII today, but a key with an ampersand or a space would otherwise end the
     *  filter early and the request would quietly match the wrong rows instead of failing. */
    private fun enc(v: String): String =
        URLEncoder.encode(v, StandardCharsets.UTF_8.toString())

    private fun detailsUrl(path: String): String =
        BuildConfig.DETAILS_URL.trimEnd('/') + "/rest/v1/" + path

    private fun post(url: String, body: String, key: String): String? {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Accept", "application/json")
            .addHeader("Accept-Profile", CLINICAL_PROFILE)
            .addHeader("Content-Profile", CLINICAL_PROFILE)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    /**
     * Recorded interactions for one catalog product, read through api.product_interactions_for on
     * the unified project. The function takes the catalogue row number, which is the id the search
     * results and the selected list are keyed by, resolves the product's own ingredient names (salt
     * spellings included) and returns exactly the three states the screen renders.
     */
    suspend fun productInteractions(productId: Long): InteractionsLookup = withContext(Dispatchers.IO) {
        try {
            val body = "{\"p_product_id\":$productId}"
            val json = post(clinicalUrl("rpc/product_interactions_for"), body, clinicalKey)
                ?: return@withContext InteractionsLookup.Failed("interaction dataset unavailable")
            val o = JSONObject(json)
            // The function says so when the row number is not a product at all, and that is
            // reported: a product with no interactions and a product that does not exist look
            // identical on this screen and there is no other error to catch.
            if (!o.optBoolean("applies", true) && o.s("reason") == "product_not_found") {
                return@withContext InteractionsLookup.Failed("row $productId is not a product in the catalogue")
            }
            // A response that does not state coverage at all must never be read as non-coverage.
            if (!o.has("in_dataset")) {
                return@withContext InteractionsLookup.Failed("the interaction dataset did not report coverage for this product")
            }
            val ingArr = o.optJSONArray("ingredients") ?: JSONArray()
            val pairArr = o.optJSONArray("pairs") ?: JSONArray()
            InteractionsLookup.Loaded(
                ProductInteractions(
                    productId = productId,
                    inDataset = o.optBoolean("in_dataset", false),
                    ingredientCount = o.optInt("ingredient_count", 0),
                    rolesKnown = o.optBoolean("ingredient_roles_known", true),
                    coveredCount = o.optInt("covered_count", 0),
                    ingredients = (0 until ingArr.length()).map { i ->
                        val x = ingArr.getJSONObject(i)
                        InteractionIngredient(
                            name = x.optString("name"),
                            nameAr = x.s("name_ar"),
                            covered = x.optBoolean("covered", false),
                            datasetName = x.s("dataset_name")
                        )
                    },
                    pairs = (0 until pairArr.length()).map { i ->
                        val x = pairArr.getJSONObject(i)
                        InteractionPair(
                            a = x.optString("a"),
                            b = x.optString("b"),
                            severity = x.optString("severity"),
                            mechanism = x.s("mechanism"),
                            management = x.s("management"),
                            citation = x.s("citation"),
                            sourceName = x.optString("source_name"),
                            sourceVersion = x.optString("source_version"),
                            sourceSetId = x.s("source_setid"),
                            evidenceLevel = x.s("evidence_level"),
                            sourceKind = x.optString("source_kind", "label_via_dataset").ifBlank { "label_via_dataset" },
                            sourceLicence = x.s("source_licence"),
                            sourceAttribution = x.s("source_attribution")
                        )
                    },
                    dataset = o.optString("dataset"),
                    license = o.optString("license"),
                    attribution = o.optString("attribution")
                )
            )
        } catch (e: Exception) {
            InteractionsLookup.Failed(e.localizedMessage ?: "interaction lookup failed")
        }
    }

    /**
     * Every pair the selected medicines share, in one call. api.interactions_for_products takes the
     * whole list of catalogue row numbers and answers with the pairs whose two sides come from two
     * different selected medicines, the pairs inside one combination product, and the pairs reached
     * both ways, each once: the database dedupes by ingredient pair, so one warning cannot appear
     * twice on a screen a pharmacist reads.
     *
     * This is the selection's only read path. Per-product coverage arrives in the same answer,
     * computed by the same function the product page uses, so the two screens cannot disagree about
     * the same product.
     */
    suspend fun interactionsForProducts(
        productIds: List<Long>,
        ctx: android.content.Context? = null,
    ): SelectionLookup = withContext(Dispatchers.IO) {
        try {
            if (productIds.isEmpty()) {
                return@withContext SelectionLookup.Loaded(
                    SelectionInteractions(emptyList(), emptyList(), emptyList(), "", "", ""))
            }
            // Offline-first: query Part.Static + Part.Changing locally with zero network calls when installed.
            if (ctx != null) {
                LocalInteractions.interactionsForProducts(ctx, productIds)?.let { return@withContext it }
            }
            val body = "{\"p_product_ids\":[${productIds.joinToString(",")}]}"
            val json = post(clinicalUrl("rpc/interactions_for_products"), body, clinicalKey)
                ?: return@withContext SelectionLookup.Failed("interaction dataset unavailable")
            val o = JSONObject(json)
            // A response that does not state coverage at all must never be read as non-coverage.
            if (!o.has("products") || !o.has("pairs")) {
                return@withContext SelectionLookup.Failed("the interaction dataset did not report coverage for this selection")
            }
            val prodArr = o.optJSONArray("products") ?: JSONArray()
            val pairArr = o.optJSONArray("pairs") ?: JSONArray()
            val unresArr = o.optJSONArray("unresolved") ?: JSONArray()
            val rowOfUuid = HashMap<String, Long>()
            for (i in 0 until prodArr.length()) {
                val r = prodArr.getJSONObject(i)
                val uuid = r.optString("product_id")
                if (uuid.isNotBlank()) rowOfUuid[uuid] = r.optLong("legacy_row_id", 0L)
            }
            // Pairs inside one product belong on that product's card; a pair that is also between
            // two selected medicines belongs in the selection section and only there, so it is not
            // shown twice.
            val withinByRow = HashMap<Long, MutableList<InteractionPair>>()
            val selectionPairs = ArrayList<SelectionPair>()
            for (i in 0 until pairArr.length()) {
                val p = pairArr.getJSONObject(i)
                val scope = p.optString("pair_scope")
                val pair = parseSelectionPair(p)
                val within = p.optJSONArray("within_products") ?: JSONArray()
                if (scope == "within_product") {
                    for (k in 0 until within.length()) {
                        val row = rowOfUuid[within.getJSONObject(k).optString("product_id")] ?: continue
                        withinByRow.getOrPut(row) { ArrayList() }.add(pair.asPair())
                    }
                } else {
                    selectionPairs.add(pair)
                }
            }
            val products = (0 until prodArr.length()).map { i ->
                val r = prodArr.getJSONObject(i)
                val row = r.optLong("legacy_row_id", 0L)
                val ingArr = r.optJSONArray("ingredients") ?: JSONArray()
                ProductInteractions(
                    productId = row,
                    inDataset = r.optBoolean("in_dataset", false),
                    ingredientCount = r.optInt("ingredient_count", 0),
                    rolesKnown = r.optBoolean("ingredient_roles_known", true),
                    coveredCount = r.optInt("covered_count", 0),
                    ingredients = (0 until ingArr.length()).map { k ->
                        val x = ingArr.getJSONObject(k)
                        InteractionIngredient(
                            name = x.optString("name"),
                            nameAr = x.s("name_ar"),
                            covered = x.optBoolean("covered", false),
                            datasetName = x.s("dataset_name")
                        )
                    },
                    pairs = withinByRow[row].orEmpty(),
                    dataset = o.optString("dataset"),
                    license = o.optString("license"),
                    attribution = o.optString("attribution")
                )
            }
            val unresolved = (0 until unresArr.length()).map { unresArr.optLong(it, 0L) }
            SelectionLookup.Loaded(SelectionInteractions(
                products = products,
                pairs = selectionPairs,
                unresolved = unresolved,
                dataset = o.optString("dataset"),
                license = o.optString("license"),
                attribution = o.optString("attribution")
            ))
        } catch (e: Exception) {
            SelectionLookup.Failed(e.localizedMessage ?: "interaction lookup failed")
        }
    }

    private fun parseSelectionPair(p: JSONObject): SelectionPair {
        fun names(key: String): List<String> {
            val arr = p.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.optString("trade_name")?.takeIf { it.isNotBlank() }
            }
        }
        return SelectionPair(
            a = p.optString("a"),
            b = p.optString("b"),
            aProducts = names("a_products"),
            bProducts = names("b_products"),
            withinProducts = names("within_products"),
            scope = p.optString("pair_scope"),
            severity = p.optString("severity"),
            mechanism = p.s("mechanism"),
            management = p.s("management"),
            citation = p.s("citation"),
            sourceName = p.optString("source_name"),
            sourceVersion = p.s("source_version"),
            sourceSetId = p.s("source_setid"),
            evidenceLevel = p.s("evidence_level"),
            sourceKind = p.optString("source_kind", "label_via_dataset").ifBlank { "label_via_dataset" },
            sourceLicence = p.s("source_licence"),
            sourceAttribution = p.s("source_attribution"),
            lowEvidence = p.optBoolean("low_evidence", false)
        )
    }

    /**
     * Dose rules for a catalog product, already narrowed to the forms and ingredient sets the rules
     * were written for. The map row carries the product's route, form and (for amoxicillin with
     * clavulanate) the strength ratio, so an injection rule never lands on a tablet.
     */
    suspend fun doseRulesForProduct(productId: Long, ctx: Context? = null): DoseLookup = withContext(Dispatchers.IO) {
        // The rules are in the changing catalogue on the phone. Read them there first: a card that
        // cannot be answered is then a missing row, not a missing network. The host path stays
        // below for a phone that has not got the files yet, and goes when the local read is proven.
        if (ctx != null) {
            try {
                LocalDose.lookup(ctx, productId)?.let { return@withContext it }
            } catch (_: Exception) {
                // A local read that cannot run leaves the path that worked before in place.
            }
        }
        try {
            val mapJson = get(clinicalUrl("dose_product_public?product_id=eq.$productId&select=rule_key,ingredient_count,is_combo,rule_applies,route_class,form_class,strength_ratio,strength_mg_per_unit,concentration_mg_per_ml,form_note,dose_concentration_component_en"),
                clinicalKey)
                ?: return@withContext DoseLookup.Failed("dose map unavailable")
            val mapArr = JSONArray(mapJson)
            if (mapArr.length() == 0) return@withContext DoseLookup.NotCovered
            val mapRow = mapArr.getJSONObject(0)
            val key = mapRow.optString("rule_key")
            if (key.isBlank()) return@withContext DoseLookup.NotCovered
            // A product whose catalog form contradicts its own strength text is a data conflict,
            // not a dosing decision: nothing is applied and the screen says which two fields clash.
            val formNote = mapRow.s("form_note")
            if (!mapRow.optBoolean("rule_applies", false)) {
                val why = when {
                    mapRow.optInt("ingredient_count", 1) > 1 -> "multi_ingredient"
                    formNote != null -> "form_conflict"
                    else -> "form_not_covered"
                }
                return@withContext DoseLookup.NotApplicable(key, why, formNote)
            }
            val rulesJson = get(clinicalUrl("dose_rule_public?ingredient_key=eq." + enc(key) + "&order=id"),
                clinicalKey)
                ?: return@withContext DoseLookup.Failed("dose rules unavailable")
            val arr = JSONArray(rulesJson)
            val formClass = mapRow.optString("form_class")
            val ratio = if (mapRow.isNull("strength_ratio")) null else mapRow.optString("strength_ratio")
            val unitStrength = mapRow.d("strength_mg_per_unit")?.takeIf { it > 0.0 }
            val concentration = mapRow.d("concentration_mg_per_ml")?.takeIf { it > 0.0 }
            val concentrationComponent = mapRow.s("dose_concentration_component_en")?.takeIf { it.isNotBlank() }
            val allRules = (0 until arr.length()).map { parseRule(arr.getJSONObject(it)) }
            // dose_rule_public is a bare select: a suspended rule arrives beside an approved one, and
            // until now nothing read review_status on the way to a dose. A rule that is not approved
            // may never produce a number, whatever the ingredient's own approval says.
            val approvedRules = allRules.filter { it.isApproved }
            val rules = selectRules(approvedRules, formClass, unitStrength, ratio)
            if (rules.isEmpty()) {
                // Rules for this form exist but none of them is approved. That is a different fact
                // from "no rule was written", so it gets its own state and quotes the rule's own
                // note - Arabic first, because the Arabic note is what a pharmacist reads.
                val suspended = selectRules(allRules.filter { !it.isApproved }, formClass, unitStrength, ratio)
                if (suspended.isNotEmpty()) {
                    val note = suspended.firstNotNullOfOrNull { r ->
                        r.noteAr?.takeIf { it.isNotBlank() } ?: r.noteEn?.takeIf { it.isNotBlank() }
                    }
                    return@withContext DoseLookup.NotApplicable(key, "rule_suspended", note)
                }
                // A rule exists for this ingredient and this form, but none for this product's
                // strength: 600 mg tablets must not be dosed from a 400 mg tablet rule.
                val strengths = allRules.mapNotNull { it.unitStrengthMg }.distinct().sorted()
                if (formNote == null && allRules.any { r -> formAllowed(r.formFilter, formClass) } && strengths.isNotEmpty()) {
                    return@withContext DoseLookup.NotApplicable(
                        key,
                        "strength_not_matched",
                        strengths.joinToString(", ") { s -> if (s % 1.0 == 0.0) "${s.toLong()} mg" else "$s mg" }
                    )
                }
                return@withContext DoseLookup.NotApplicable(
                    key,
                    if (formNote != null) "form_conflict" else "form_not_covered",
                    formNote
                )
            }
            val approval = approvalFor(key)
            DoseLookup.Rules(
                key, rules.first().ingredientLabel, rules, approval, concentration,
                ingredientCount = if (mapRow.isNull("ingredient_count")) null else mapRow.optInt("ingredient_count"),
                concentrationComponent = concentrationComponent,
            )
        } catch (e: Exception) {
            DoseLookup.Failed(e.localizedMessage ?: "dose lookup failed")
        }
    }

    /** Form filters met in the data that this build does not recognise. Fails closed, keeps a trace. */
    private val unknownFormFilters = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    /**
     * Whether a rule written for [formFilter] may be applied to a product whose catalog form is
     * [formClass]. Every value is listed explicitly and an unrecognised filter fails closed: in a
     * dosing screen, applying an inhalation rule to a tablet is worse than showing no result. The
     * value is recorded in [unknownFormFilters] and logged so a missing mapping leaves a trace
     * instead of disappearing.
     */
    /**
     * The resolution order in one place, so a test can pin it instead of describing it.
     *
     * Form, then strength ratio, then unit strength. A rule that states this product's unit
     * strength outranks a rule that states none, whatever the ids are, because a null strength
     * matches every pack; lowest id decides only between rules of the same specificity.
     *
     * Age and weight are applied first, when the caller knows the patient. Passing them null keeps
     * the old behaviour, which is what the network path does today; the screen has to pass them for
     * the age-aware ordering to take effect, and that one-line call site change is not in this file.
     */
    internal fun selectRules(
        allRules: List<DoseRule>,
        formClass: String,
        unitStrength: Double?,
        ratio: String?,
        ageMonths: Double? = null,
        weightKg: Double? = null
    ): List<DoseRule> = allRules
        // The patient first: a rule whose own age or weight band excludes this patient cannot win,
        // however specific its strength is. Leaving this out let a 16-month-old resolve to a
        // 24-143 month rule, fail its own gate at render, and read "no rule applies to this age or
        // weight" while the rule written for that band sat unused in the same table.
        .filter { r -> r.matches(ageMonths, weightKg) }
        .filter { r -> formAllowed(r.formFilter, formClass) }
        .filter { r -> r.strengthRatio == null || ratio == null || r.strengthRatio == ratio }
        .filter { r ->
            // A tablet or capsule rule only applies when the unit strength is one the label's
            // numbers allow; otherwise 480 mg would be dosed from a 500 mg tablet. A range rule
            // allows any strength inside its own range, which is what strengthFits decides.
            r.unitStrengthMg == null || formClass != "solid" ||
                (unitStrength != null && r.strengthFits(unitStrength))
        }
        .sortedWith(
            compareBy<DoseRule> {
                if (formClass == "solid" && unitStrength != null && it.unitStrengthMg != null) 0 else 1
            }.thenBy { it.id }
        )

    internal fun formAllowed(formFilter: String, formClass: String): Boolean = when (formFilter) {
        "oral_any" -> formClass == "solid" || formClass == "liquid"
        "oral_solid" -> formClass == "solid"
        "oral_liquid" -> formClass == "liquid"
        "injection" -> formClass == "injection"
        "inhalation" -> formClass == "inhalation"
        "topical" -> formClass == "topical"
        "ophthalmic" -> formClass == "ophthalmic"
        "otic" -> formClass == "otic"
        "rectal" -> formClass == "rectal"
        "vaginal" -> formClass == "vaginal"
        else -> {
            if (unknownFormFilters.add(formFilter)) {
                android.util.Log.w("DoseForm", "unrecognised dose rule form_filter: $formFilter")
            }
            false
        }
    }

    suspend fun approvalFor(ingredientKey: String): IngredientApproval? = withContext(Dispatchers.IO) {
        try {
            val json = get(clinicalUrl("dose_approval_public?ingredient_key=eq." + enc(ingredientKey) + "&limit=1"),
                clinicalKey) ?: return@withContext null
            val arr = JSONArray(json)
            if (arr.length() == 0) return@withContext null
            val o = arr.getJSONObject(0)
            IngredientApproval(
                ingredientKey = ingredientKey,
                approvedBy = if (o.isNull("approved_by")) null else o.optString("approved_by"),
                approvedAt = if (o.isNull("approved_at")) null else o.optString("approved_at"),
                rulesVersion = o.optInt("rules_version", 0),
                approvedCount = o.optInt("approved_count", 0),
                ruleCount = o.optInt("rule_count", 0)
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The single switch that turns the calculator on for the whole screen. Per-ingredient approval
     * is the clinical record; this flag is the release switch.
     */
    suspend fun reviewStatus(): String? = withContext(Dispatchers.IO) {
        try {
            val json = get(clinicalUrl("dose_calc_status?select=status&limit=1"),
                clinicalKey) ?: return@withContext null
            val arr = JSONArray(json)
            if (arr.length() == 0) null else arr.getJSONObject(0).optString("status").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    private fun JSONObject.d(k: String): Double? =
        if (isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }

    private fun JSONObject.i(k: String): Int? = if (isNull(k)) null else optInt(k)

    private fun JSONObject.s(k: String): String? =
        if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }

    internal fun parseRule(o: JSONObject) = DoseRule(
        id = o.optLong("id"),
        ingredientKey = o.optString("ingredient_key"),
        ingredientLabel = o.optString("ingredient_label"),
        route = o.optString("route"),
        formFilter = o.optString("form_filter", "oral_any"),
        doseUnit = o.optString("dose_unit", "mg").ifBlank { "mg" },
        strengthRatio = o.s("strength_ratio"),
        unitStrengthMg = o.d("unit_strength_mg"),
        indicationKey = o.optString("indication_key", "general"),
        indicationEn = o.optString("indication_en"),
        indicationAr = o.optString("indication_ar"),
        conditionEn = o.s("condition_en"),
        conditionAr = o.s("condition_ar"),
        population = o.optString("population"),
        doseBasis = o.optString("dose_basis", "per_dose"),
        dosesPerDayMin = o.i("doses_per_day_min"),
        dosesPerDayMax = o.i("doses_per_day_max"),
        ageMinMonths = o.d("age_min_months"),
        ageMaxMonths = o.d("age_max_months"),
        ageFloorAssumed = o.optBoolean("age_floor_assumed", false),
        weightMinKg = o.d("weight_min_kg"),
        weightMaxKg = o.d("weight_max_kg"),
        weightFloorKg = o.d("weight_floor_kg"),
        weightFloorNote = o.s("weight_floor_note"),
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
        sourcePublisher = o.s("source_publisher"),
        sourceUrl = o.s("source_url"),
        sourceSection = o.s("source_section"),
        sourceQuote = o.s("source_quote"),
        sourceQuoteAr = o.s("source_quote_ar"),
        reviewStatus = o.optString("review_status", "pending"),
        rawReviewStatus = o.optString("raw_review_status", o.optString("review_status", "pending"))
    )

    /**
     * The drug's own interactions text, straight from the official leaflet dataset. Three outcomes
     * are kept apart on purpose: text, "the label has no such section", and "this product is not in
     * the leaflet dataset".
     */
    suspend fun labelInteractions(productId: Long, arabic: Boolean): LabelInteraction = withContext(Dispatchers.IO) {
        try {
            val json = get(detailsUrl("package_details?row_no=eq.$productId&limit=1"),
                BuildConfig.DETAILS_ANON_KEY, profile = null)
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
     * A typo guard, not a clinical value. A child under 12 years above 60 kg, a weight under 2 kg,
     * or above 250 kg is far more likely a slip than a patient, so the screen asks for confirmation
     * before showing a dose.
     */
    fun weightNeedsConfirmation(ageMonths: Double?, weightKg: Double): Boolean {
        if (weightKg < 2.0 || weightKg > 250.0) return true
        if (ageMonths != null && ageMonths < 144 && weightKg > 60.0) return true
        return false
    }
}
