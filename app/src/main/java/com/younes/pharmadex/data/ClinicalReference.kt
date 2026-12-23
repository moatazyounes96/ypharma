package com.younes.pharmadex.data

import android.content.Context
import com.younes.pharmadex.BuildConfig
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

/**
 * The reviewed normalisation of one dose rule, read from the doses pack's `dose_rule_norm`.
 *
 * The tier decides what the screen may do with the rule: 1 calculate, 2 calculate and show a renal or
 * hepatic alert with the answer, 3 show the reviewed sentence and never a number, 4 answer that no
 * dose applies. A rule with no row here keeps exactly the behaviour it had before the table existed,
 * which is why the tier a rule reports defaults to 1 rather than to something that silences it.
 *
 * One rule can arrive as several rows: 31 rules were split into 65 by phase. [phase] orders them and
 * [splitNote] is the reviewer's own sentence about the split.
 */
data class NormRule(
    val ruleId: Long,
    val tier: Int,
    /** "per_dose" or "per_day": what the rule's amount columns mean. Null keeps the rule's own basis. */
    val dosePeriod: String? = null,
    /** "fixed", "per_kg" or "per_m2": what the rule's amount is multiplied by. */
    val calcBasis: String? = null,
    val dosesPerDay: Int? = null,
    val maxSingle: Double? = null,
    val maxSingleUnit: String? = null,
    val maxDaily: Double? = null,
    val maxDailyUnit: String? = null,
    /**
     * "fixed" or "absolute": whether the per-dose ceiling is one administration or an absolute cap.
     *
     * 2,901 rows state it. The 903 absolute rows are the per-kilogram and per-square-metre ones, whose
     * ceiling is a cap on the computed dose and never a strength, and 37 of them are in a different
     * unit from the dose. Null on the 38,550 rows with no per-dose ceiling at all.
     */
    val maxSingleBasis: String? = null,
    val renal: Boolean = false,
    val hepatic: Boolean = false,
    val rewrittenEn: String? = null,
    val rewrittenAr: String? = null,
    val phase: Int? = null,
    val splitNote: String? = null,
) {
    /** True when the rule states its amount as a total for the day rather than for one administration. */
    val isPerDayTotal: Boolean get() = dosePeriod.equals("per_day", ignoreCase = true)

    /** True when the amount is a fixed figure rather than a per-kilogram or per-square-metre one. */
    val isFixedAmount: Boolean get() = calcBasis == null ||
        (!calcBasis.equals("per_kg", ignoreCase = true) && !calcBasis.equals("per_m2", ignoreCase = true))

    /**
     * True when the per-dose ceiling may be read as the strength one administration needs.
     *
     * The pack states this itself in max_single_basis, and that answer wins. The fallback below is for
     * a pack built before the column existed, where the amount's own basis is the next best evidence:
     * a per-kilogram ceiling is an absolute cap, a fixed one is an administration.
     */
    val ceilingIsStrength: Boolean
        get() = when {
            maxSingleBasis.equals("fixed", ignoreCase = true) -> true
            maxSingleBasis.equals("absolute", ignoreCase = true) -> false
            else -> isFixedAmount
        }

    /** The per-administration ceiling in milligrams, when the row states it in milligrams. */
    val maxSingleMg: Double?
        get() = maxSingle?.takeIf { maxSingleUnit == null || maxSingleUnit.equals("mg", ignoreCase = true) }

    /** The daily ceiling in milligrams, when the row states it in milligrams. */
    val maxDailyMg: Double?
        get() = maxDaily?.takeIf { maxDailyUnit == null || maxDailyUnit.equals("mg", ignoreCase = true) }

    /**
     * True when the row's own ceilings contradict each other: a single dose above the whole day.
     *
     * The published table carries a family of Ibuprofen/Caldolor rows in this state (400 mg against a
     * 40 mg/day figure). A row like that cannot be calculated from, so it is treated as text until the
     * data side corrects it (main, 18 Dec 2026).
     */
    val capsContradict: Boolean
        get() {
            val single = maxSingle ?: return false
            val daily = maxDaily ?: return false
            if (maxSingleUnit != null && maxDailyUnit != null &&
                !maxSingleUnit.equals(maxDailyUnit, ignoreCase = true)
            ) return false
            return single > daily + 1e-9
        }

    /** The tier the screen acts on: a row whose ceilings contradict each other is text, not a number. */
    val effectiveTier: Int get() = if (capsContradict) 3 else tier
}

/** The renal or hepatic warning a Tier 2 rule carries with its answer. */
data class DoseAlert(val renal: Boolean, val hepatic: Boolean)

/**
 * The reviewed sentence in one language, with the other language as its fallback.
 *
 * The Arabic screen shows the English sentence rather than an empty card when the row carries no
 * Arabic: a blank answer reads as a refusal, and an English one with its marker is honest (main, 18
 * Dec 2026). The boolean says which language the caller ended up with.
 */
internal fun reviewedSentence(en: String?, ar: String?, arabic: Boolean): Pair<String, Boolean>? {
    val own = if (arabic) ar else en
    if (!own.isNullOrBlank()) return own to false
    val other = if (arabic) en else ar
    return if (!other.isNullOrBlank()) other to true else null
}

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
    val rawReviewStatus: String = reviewStatus,
    /** The reviewed normalisation rows for this rule, from the doses pack's dose_rule_norm. */
    val norm: List<NormRule> = emptyList()
) {
    val isApproved: Boolean get() = reviewStatus.equals("approved", ignoreCase = true)

    /** The row the screen speaks from: the first phase when a rule was split, else the only one. */
    val normPrimary: NormRule? get() = norm.minByOrNull { it.phase ?: 0 }

    /** 1 calculable, 2 calculable with an alert, 3 text only, 4 no dose. 1 when nothing reviewed it. */
    val tier: Int get() = normPrimary?.effectiveTier ?: 1

    /** "fixed", "per_kg" or "per_m2", as the review states it. Null when nothing reviewed the rule. */
    val calcBasis: String? get() = normPrimary?.calcBasis

    /**
     * True when this rule's per-dose ceiling may be read as the strength one administration needs.
     *
     * On a per-kilogram rule the ceiling is an absolute cap (12.5 mg/kg against a 1,000 mg per-dose
     * cap), so comparing it to a pack's strength would pick a product by a number that has nothing to
     * do with its strength. A rule with no reviewed row keeps today's behaviour, which compares them.
     */
    val ceilingIsStrength: Boolean get() = normPrimary?.ceilingIsStrength ?: true

    /** True when the reviewed rows split this rule into more than one phase. */
    val isMultiPhase: Boolean get() = norm.mapNotNull { it.phase }.distinct().size > 1

    /** The warning this rule's answer carries, when its reviewed row states one. */
    val alert: DoseAlert?
        get() = normPrimary?.let { n ->
            if (n.renal || n.hepatic) DoseAlert(n.renal, n.hepatic) else null
        }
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
        //
        // Only for a fixed amount. On the 866 reviewed rows whose dose is per kilogram or per square
        // metre the ceiling is an absolute cap, not one administration: 12.5 mg/kg with a 1,000 mg
        // per-dose cap says nothing about which tablet strength fits, and comparing the two is how a
        // product gets picked by a number that is not its strength (main, 18 Dec 2026).
        if (isPerDay && ceilingIsStrength) {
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
        // Whatever the row says, a range leaves here low end first: a descending range is never a
        // smaller dose, it is a broken line, and every reader of this pair prints it in this order.
        if (lo > hi) { val t = lo; lo = hi; hi = t }
        return lo to hi
    }

    /** The label's daily total, before any per-dose split. */
    fun dailyAmount(weightKg: Double?, dosesPerDay: Int): Pair<Double, Double>? {
        val per = amountPerDose(weightKg, dosesPerDay) ?: return null
        val n = dosesPerDay.coerceAtLeast(1)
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

    /**
     * The dose rows the shipped pack actually carries, read through `product_dose_link` and
     * `dose_rule_generic` or `combination_dose_rule`.
     *
     * This is the fall-through, not the first answer: a reviewed profile outranks a quoted row
     * every time (main, 18 Dec 2026).
     */
    data class Generic(val product: ProductDose) : DoseLookup()

    /** The catalogue packs the dose read needs are not on this phone yet. */
    data object NotInstalled : DoseLookup()
    data class Failed(val message: String) : DoseLookup()

    /**
     * The reviewed answer is a sentence, not a number: Tier 3.
     *
     * The screen shows it as the answer and never falls back to the rule's own columns, because the
     * review looked at those columns and decided no number may be computed from them.
     */
    data class TextOnly(
        val sentenceEn: String?,
        val sentenceAr: String?,
        val ruleId: Long? = null,
        /** The reviewer's own note about a split or a phase, shown under the sentence when present. */
        val splitNote: String? = null,
    ) : DoseLookup() {
        fun sentence(arabic: Boolean): Pair<String, Boolean>? =
            reviewedSentence(sentenceEn, sentenceAr, arabic)
    }

    /**
     * The reviewed answer is that no dose applies to this product: Tier 4.
     *
     * This is an answer, not a refusal. [NotApplicable] means the app could not apply a rule to this
     * product; this means the rule was applied and says there is no dose. The screen draws them
     * differently on purpose (main, 18 Dec 2026).
     */
    data object NoDose : DoseLookup()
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
    /** The leaflet file is not on this phone yet. */
    data object NotDownloaded : LabelInteraction()
}

/** One active ingredient of a product, as the interaction dataset sees it. */
data class InteractionIngredient(
    val name: String,
    val nameAr: String?,
    val covered: Boolean,
    val datasetName: String?,
    // 'owner_spelling_unverified' when the Arabic name is the owner's own spelling from his interaction
    // sheets and no official Arabic name could be sourced. The screen marks those names; null means the
    // name comes from the catalogue and is shown as-is.
    val nameSource: String? = null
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
    /**
     * 'class_template' when the row's severity, text and recommendation come from a class template in the
     * owner's review rather than from the drug's own source text. The screen marks those rows; null means
     * the row is the source's own wording.
     */
    val provenance: String? = null,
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
    val lowEvidence: Boolean,
    val provenance: String? = null
) {
    /** The same row in the shape the pair block already renders. */
    fun asPair(): InteractionPair = InteractionPair(
        a = a, b = b, severity = severity, mechanism = mechanism, management = management,
        citation = citation, sourceName = sourceName, sourceVersion = sourceVersion.orEmpty(),
        sourceSetId = sourceSetId, evidenceLevel = evidenceLevel,
        sourceKind = sourceKind, sourceLicence = sourceLicence, sourceAttribution = sourceAttribution,
        provenance = provenance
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
    /** The catalogue packs this read needs are not on this phone yet. */
    data object NotInstalled : SelectionLookup()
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
    /**
     * Why the catalogue has no ingredient link for this product, as recorded by the data build
     * (`product_ingredient_gap.reason`): leaflet_names_several, no_leaflet or
     * leaflet_names_nothing_known. Null when the product is linked, and null on a pack that predates
     * the gap table. It explains a gap; it is never a statement about the medicine.
     */
    val gapReason: String? = null,
    val dataset: String,
    val license: String,
    val attribution: String
)

sealed class InteractionsLookup {
    data class Loaded(val data: ProductInteractions) : InteractionsLookup()
    data class Failed(val message: String) : InteractionsLookup()
    /** The catalogue packs this read needs are not on this phone yet. */
    data object NotInstalled : InteractionsLookup()
}

object ClinicalReference {

    /**
     * Dose rules for a catalog product, already narrowed to the forms and ingredient sets the rules
     * were written for. The map row carries the product's route, form and (for amoxicillin with
     * clavulanate) the strength ratio, so an injection rule never lands on a tablet.
     */
    suspend fun doseRulesForProduct(productId: Long, ctx: Context? = null): DoseLookup =
        withContext(Dispatchers.IO) {
            // The rules are in the changing catalogue on the phone, and there is no host path left
            // to fall back to: a read that cannot be answered says which file is missing.
            if (ctx == null) return@withContext DoseLookup.NotInstalled
            // 1. The reviewed profile answers first, and any answer it gives other than "no row"
            //    stands: a reviewed rule outranks a quoted one every time (main, 18 Dec 2026).
            val reviewed = try {
                LocalDose.lookup(ctx, productId)
            } catch (_: Exception) {
                null
            }
            if (reviewed != null && reviewed !is DoseLookup.NotCovered) return@withContext reviewed
            // 2. No reviewed row: the rows the pack carries, through the link table, reading both
            //    the dose_key (dose_rule_generic) and the set_key (combination_dose_rule) paths.
            val generic = try {
                LocalDoseGeneric.lookup(ctx, productId)
            } catch (_: Exception) {
                GenericDoseLookup.NotInstalled
            }
            if (generic is GenericDoseLookup.Loaded && generic.product.rules.isNotEmpty()) {
                return@withContext DoseLookup.Generic(generic.product)
            }
            // 3. Nothing anywhere: the honest empty answer, and a pack that does not fit the build
            //    stays a defect rather than becoming an absence of data.
            when {
                reviewed != null -> reviewed
                generic is GenericDoseLookup.NotInstalled -> DoseLookup.NotInstalled
                generic is GenericDoseLookup.Failed -> DoseLookup.Failed(generic.message)
                else -> DoseLookup.NotCovered
            }
        }

    /** Offline dose rules lookup directly by catalogue product_id UUID. */
    suspend fun doseRulesForProductId(productId: String, ctx: Context? = null): DoseLookup =
        withContext(Dispatchers.IO) {
            if (ctx == null) return@withContext DoseLookup.NotInstalled
            // Same order as the row lookup: the reviewed profile first, the pack's own rows second.
            val reviewed = try {
                LocalDose.lookupByProductId(ctx, productId)
            } catch (_: Exception) {
                null
            }
            if (reviewed != null && reviewed !is DoseLookup.NotCovered) return@withContext reviewed
            val generic = try {
                LocalDoseGeneric.lookupByProductUuid(ctx, productId)
            } catch (_: Exception) {
                GenericDoseLookup.NotInstalled
            }
            if (generic is GenericDoseLookup.Loaded && generic.product.rules.isNotEmpty()) {
                return@withContext DoseLookup.Generic(generic.product)
            }
            when {
                reviewed != null -> reviewed
                generic is GenericDoseLookup.NotInstalled -> DoseLookup.NotInstalled
                generic is GenericDoseLookup.Failed -> DoseLookup.Failed(generic.message)
                else -> DoseLookup.NotCovered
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

    /**
     * What the reviewed tiers say about a set of rules that already passed the patient, form and
     * strength gates.
     *
     * The gate sits here rather than in the screen so a screen cannot forget it: the caller receives
     * either calculable rules, or the reviewed sentence, or the answer that no dose applies, and the
     * sealed [DoseLookup] it builds from that is what every screen switches on. The order is 1, then
     * 2, then 3, then 4: a rule the review marked calculable outranks a text-only rule that also
     * matches, and a text-only rule never lets a number through.
     *
     * A rule with no reviewed row counts as Tier 1, which is today's behaviour. That is what makes a
     * pack without the table, or a rule added after it, behave exactly as it did before.
     */
    sealed class TierGate {
        data class Calculable(val rules: List<DoseRule>) : TierGate()
        data class Text(
            val sentenceEn: String?,
            val sentenceAr: String?,
            val ruleId: Long? = null,
            val splitNote: String? = null,
        ) : TierGate()
        data object NoDose : TierGate()
    }

    internal fun tierGate(rules: List<DoseRule>): TierGate {
        if (rules.isEmpty()) return TierGate.Calculable(emptyList())
        // A rule the review split into phases is never computed from one of them: the numbers belong
        // to different parts of the course, so the answer is the reviewer's own text for each phase.
        // This is a first step, not the destination: 31 rules stay text-only until the screen can ask
        // which phase the reader is in, with maintenance as the default (main, 18 Dec 2026).
        rules.firstOrNull { it.isMultiPhase }?.let { split ->
            val phases = split.norm.filter { it.phase != null }.sortedBy { it.phase }
            val en = phases.mapNotNull { it.rewrittenEn?.takeIf { s -> s.isNotBlank() } }.joinToString("\n")
            val ar = phases.mapNotNull { it.rewrittenAr?.takeIf { s -> s.isNotBlank() } }.joinToString("\n")
            return TierGate.Text(
                en.ifBlank { null },
                ar.ifBlank { null },
                split.id,
                split.normPrimary?.splitNote,
            )
        }
        val best = rules.minOf { it.tier }
        if (best >= 4) return TierGate.NoDose
        if (best == 3) return textGate(rules.filter { it.tier == 3 })
        return TierGate.Calculable(rules.filter { it.tier == best })
    }

    /** The reviewed sentence for a text-only rule, falling back to the rule's own label quote. */
    private fun textGate(rules: List<DoseRule>): TierGate {
        val rule = rules.first()
        val en = rule.normPrimary?.rewrittenEn?.takeIf { it.isNotBlank() }
            ?: rule.sourceQuote?.takeIf { it.isNotBlank() }
        val ar = rule.normPrimary?.rewrittenAr?.takeIf { it.isNotBlank() }
            ?: rule.sourceQuoteAr?.takeIf { it.isNotBlank() }
        return TierGate.Text(en, ar, rule.id, rule.normPrimary?.splitNote)
    }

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
     * The drug's own interactions text, from the leaflet file on the phone. Three outcomes are kept
     * apart on purpose: text, "the label has no such section", and "this product is not in the
     * leaflet dataset". A fourth says the leaflet file itself is not installed, so the screen asks
     * for it instead of blaming the data.
     */
    /**
     * One product's interaction profile: every substance the pair file records against its own
     * ingredients, with the coverage facts around it. Read from the phone, like the selection read
     * above, and answered with the same three states so the screen never has to guess.
     */
    suspend fun profileForRow(
        productId: Long,
        ctx: android.content.Context? = null,
        /** The product's own code (`pd_med`): the identity the interaction file is keyed by. */
        pdMed: String? = null,
    ): ProfileLookup = withContext(Dispatchers.IO) {
        if (ctx == null) return@withContext ProfileLookup.NotInstalled
        // The pair file is keyed by its own codes, and the pack reader is the only thing that reads
        // it. The old fallback that asked interaction_pair for ingredient_a_id / ingredient_b_id is
        // gone: no shipped pack has those columns, so it could only answer "nothing found" and hid
        // the fact that there was no second reader at all.
        return@withContext LocalInteractionsFivePack.profileForRow(ctx, productId, pdMed) ?: ProfileLookup.NotInstalled
    }

    /**
     * The standalone pair check: two products in, what the file records between their substances out.
     * Answered with the same states the profile read uses, so the screen never has to guess.
     */
    suspend fun pairCheck(
        rowA: Long,
        rowB: Long,
        ctx: android.content.Context? = null,
        pdMedA: String? = null,
        pdMedB: String? = null,
    ): PairCheck = withContext(Dispatchers.IO) {
        if (ctx == null) return@withContext PairCheck.NotInstalled
        val a = when (val look = profileForRow(rowA, ctx, pdMedA)) {
            is ProfileLookup.Loaded -> look.profile
            ProfileLookup.NotInstalled -> return@withContext PairCheck.NotInstalled
            is ProfileLookup.NoData -> return@withContext PairCheck.NoIngredient
            is ProfileLookup.Failed -> return@withContext PairCheck.Failed(look.message)
        }
        val b = when (val look = profileForRow(rowB, ctx, pdMedB)) {
            is ProfileLookup.Loaded -> look.profile
            ProfileLookup.NotInstalled -> return@withContext PairCheck.NotInstalled
            is ProfileLookup.NoData -> return@withContext PairCheck.NoIngredient
            is ProfileLookup.Failed -> return@withContext PairCheck.Failed(look.message)
        }
        pairBetween(a, b)
    }

    /** The one number a search row shows: how many substances the file records against a product. */
    suspend fun interactionSummary(
        productId: Long,
        ctx: android.content.Context? = null,
        pdMed: String? = null,
    ): RowInteractionSummary? = withContext(Dispatchers.IO) {
        if (ctx == null) return@withContext null
        LocalInteractionsFivePack.summaryForRow(ctx, productId, pdMed)
    }

    suspend fun labelInteractions(
        productId: Long,
        arabic: Boolean,
        ctx: Context? = null,
    ): LabelInteraction = withContext(Dispatchers.IO) {
        if (ctx == null || !LocalLeaflet.isInstalled(ctx)) return@withContext LabelInteraction.NotDownloaded
        val uuid = LocalInteractions.productUuidForRow(ctx, productId)
            ?: return@withContext LabelInteraction.NotCovered
        val want = if (arabic) "ar" else "en"
        val other = if (arabic) "en" else "ar"
        val own = LocalLeaflet.load(ctx, uuid, want)
        own?.firstOrNull { it.code.equals("interactions", true) }?.let {
            return@withContext sectionText(it, want)
        }
        val second = LocalLeaflet.load(ctx, uuid, other)
        second?.firstOrNull { it.code.equals("interactions", true) }?.let {
            return@withContext sectionText(it, other)
        }
        if (own == null && second == null) return@withContext LabelInteraction.NotCovered
        LabelInteraction.NoSection
    }

    private fun sectionText(sec: com.younes.pharmadex.data.v3.LeafletSection, lang: String): LabelInteraction {
        val text = sec.blocks.joinToString("\n") { it.text }.trim()
        return if (text.isEmpty()) LabelInteraction.NoSection else LabelInteraction.Text(text, lang)
    }

    /**
     * A typo guard, not a clinical value. A child under 12 years above 60 kg, a weight under 2 kg,
     * or above 250 kg is far more likely a slip than a patient, so the screen asks for confirmation
     * before showing a dose.
     */
    fun weightNeedsConfirmation(ageMonths: Double?, weightKg: Double): Boolean {
        if (weightKg < 2.0 || weightKg > 250.0) return true
        if (ageMonths != null && ageMonths < 144 && weightKg > 60.0) return true
        // Age and weight have to be plausible together, not only each on its own: 20 kg with 20
        // months was accepted without a word (his round of 20 Dec 2026). The band is deliberately
        // wide and it never blocks anything - it raises the existing "check these numbers" prompt,
        // which the calculator already shows and the user can confirm past.
        if (ageMonths != null && ageMonths >= 1.0 && ageMonths <= 120.0) {
            val expected = 8.0 + 2.0 * (ageMonths / 12.0)
            if (weightKg > expected * 1.6 || weightKg < expected * 0.5) return true
        }
        return false
    }
}
