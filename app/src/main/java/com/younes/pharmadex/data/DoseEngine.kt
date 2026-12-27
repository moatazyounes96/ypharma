package com.younes.pharmadex.data

import android.content.Context
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class DoseCoverageProfile(
    val keyCode: String,
    val routeNorm: String,
    val formNorm: String,
    val releaseType: String,
    val availableMethods: List<String>,
    val defaultMethod: String,
    val coversInfant: Boolean,
    val coversChild: Boolean,
    val coversAdolescent: Boolean,
    val coversAdult: Boolean,
    val hasRenalRule: Boolean,
    val hasHepaticRule: Boolean,
    val needsIndicationPick: Boolean,
    val needsSeverityPick: Boolean,
)

data class MatchedEngineRule(
    val ruleId: String,
    val keyCode: String,
    val nameAr: String?,
    val nameEn: String?,
    val computabilityTier: String,
    val calcMethodSlot: String,
    val routeNorm: String,
    val formNorm: String,
    val population: String,
    val indicationGroup: String,
    val severityTier: String,
    val calcBasis: String,
    val doseMin: Double?,
    val doseMax: Double?,
    val doseUnitNorm: String?,
    val dosePeriod: String?,
    val intervalHoursMin: Double?,
    val intervalHoursMax: Double?,
    val dosesPerDayMin: Double?,
    val dosesPerDayMax: Double?,
    val maxSingleVal: Double?,
    val maxSingleUnit: String?,
    val maxDailyVal: Double?,
    val maxDailyUnit: String?,
    val renalFlag: Boolean,
    val hepaticFlag: Boolean,
    val rewrittenAr: String?,
    val rewrittenEn: String?,
    val sourceDoseText: String?,
    val sourceFreqText: String?,
    val sourceNote: String?,
    /** The indication and population in English and Arabic, for a label that follows the UI language. */
    val indicationEn: String = "",
    val populationAr: String = "",
)

data class PatientCalcInput(
    val method: String,
    val ageMonths: Double?,
    val weightKg: Double?,
    val heightCm: Double?,
    val serumCreatinine: Double?,
    val isFemale: Boolean = false,
    val indicationGroup: String? = null,
    val severityTier: String? = null,
    val hasRenalImpairment: Boolean? = null,
    val hasHepaticImpairment: Boolean? = null,
)

sealed class SingleDoseResult {
    data class Computed(
        val rule: MatchedEngineRule,
        val singleDoseLow: Double,
        val singleDoseHigh: Double,
        val unit: String,
        val intervalHours: Double?,
        val dosesPerDay: Double,
        val dailyTotalLow: Double,
        val dailyTotalHigh: Double,
        val maxDailyCap: Double?,
        val safetyPct: Int?,
        val capped: Boolean,
        val bsaM2: Double?,
        val crclMlMin: Double?,
        val formulaStepsAr: List<String>,
        val formulaStepsEn: List<String>,
        val clinicalWarningAr: String?,
        val clinicalWarningEn: String?,
    ) : SingleDoseResult()

    /**
     * [reason] says which guard refused to produce a number, because "the source text only" hides
     * whether the text has no frequency at all or states a daily total that must not be read as one
     * dose. His rule (25 Dec 2026): a guard that fires shows a short reason in the user's language
     * and the source text, and never falls back to another rule.
     */
    data class TextOnly(val rule: MatchedEngineRule, val reason: String? = null) : SingleDoseResult()
    /**
     * No rule matched. [reason] says which filter refused, because "the sources do not cover this
     * age" was printed for a renal rule that exists at that age and was excluded by its CrCl band
     * (device check, 21 Dec 2026). [crclMlMin] is the clearance that was compared.
     */
    data class OutOfCoverage(
        val coverage: DoseCoverageProfile,
        val reason: String? = null,
        val crclMlMin: Double? = null,
    ) : SingleDoseResult()
    data object MissingWeight : SingleDoseResult()
    /**
     * The age was never entered. It used to be replaced with 300 months, which made every
     * age-banded rule fail its own band and the screen say "no verified dose for this age group"
     * while the same card listed every age group as covered (reported from the phone, 19 Dec 2026).
     */
    data object MissingAge : SingleDoseResult()
    data object MissingHeight : SingleDoseResult()
    data object MissingCreatinine : SingleDoseResult()
    data object EngineNotInstalled : SingleDoseResult()
}

internal object DoseEngine {

    /**
     * 18 years, in months. Below it an adult creatinine-clearance equation is not applied: the pack
     * carries no paediatric one, so the renal method refuses rather than estimating a child's kidney
     * function with Cockcroft-Gault (safety review, 25 Dec 2026).
     */
    private const val RENAL_ADULT_MIN_MONTHS = 216.0

    fun hasEngineTables(doses: DeviceDb.DbHandle): Boolean = try {
        doses.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name='dose_rule_engine' LIMIT 1",
            null,
        ).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    fun loadCoverageByLegacyRow(ctx: Context, legacyRow: Long): DoseCoverageProfile? {
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return null
        val pdMed = LocalDoseGeneric.pdMedForRow(medicines, legacyRow) ?: return null
        return loadCoverage(ctx, pdMed)
    }

    fun loadCoverage(ctx: Context, pdMed: String): DoseCoverageProfile? {
        val doses = DeviceDb.dosesDb(ctx) ?: return null
        if (!hasEngineTables(doses)) return null

        var keyCode: String? = null
        var routeNorm = "oral"
        var formNorm = "other"
        var releaseType = "IR"

        val profileCols = columnsOf(doses, "product_calc_profile")
        if (profileCols.isNotEmpty()) {
            val medCol = if ("pd_med" in profileCols) "pd_med" else "yp_med"
            try {
                doses.rawQuery(
                    "SELECT key_code, route_norm, form_norm, release_type FROM product_calc_profile WHERE $medCol = ? LIMIT 1",
                    arrayOf(pdMed),
                ).use { c ->
                    if (c.moveToFirst()) {
                        keyCode = c.getString(0)
                        routeNorm = c.getString(1) ?: "oral"
                        formNorm = c.getString(2) ?: "other"
                        releaseType = c.getString(3) ?: "IR"
                    }
                }
            } catch (_: Exception) {
                // Fall through to product_dose_link
            }
        }
        if (keyCode.isNullOrBlank() && profileCols.isNotEmpty()) {
            // The same profile table again, not the retired product_dose_link: this pack carries
            // product_calc_profile and nothing else, so the old fallback threw and took the whole
            // coverage read down with it.
            val medCol = if ("pd_med" in profileCols) "pd_med" else "yp_med"
            try {
                doses.rawQuery(
                    "SELECT COALESCE(NULLIF(key_code,''), set_key) FROM product_calc_profile WHERE $medCol = ? LIMIT 1",
                    arrayOf(pdMed),
                ).use { c ->
                    if (c.moveToFirst()) keyCode = c.getString(0)
                }
            } catch (_: Exception) {
                return null
            }
        }
        val key = keyCode?.takeIf { it.isNotBlank() } ?: return null

        // The row must be this product's own route and release. The old query fell back to any row
        // the key had, so a product with no rules of its own took another form's: an IV powder drew
        // oral weight and fixed doses, a topical cream drew oral ones, and an extended-release
        // capsule drew the immediate-release schedule. 62 products borrowed another route and 200
        // another release. A dose written for another route is not this product's dose, so the
        // answer is no coverage rather than a borrowed one (owner, 25 Dec 2026).
        return try {
            doses.rawQuery(
                """
                SELECT route_norm, release_type, available_methods, default_method,
                       covers_infant, covers_child, covers_adolescent, covers_adult,
                       has_renal_rule, has_hepatic_rule, needs_indication_pick, needs_severity_pick
                FROM dose_coverage_cache
                WHERE key_code = ? AND route_norm = ? AND release_type = ?
                LIMIT 1
                """.trimIndent(),
                arrayOf(key, routeNorm, releaseType),
            ).use { c ->
                if (!c.moveToFirst()) return@use null
                val rowRoute = c.getString(0) ?: routeNorm
                val rowRelease = c.getString(1) ?: releaseType
                val listed = (c.getString(2) ?: "")
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                // The cache row's list is a summary; the rules are the fact. A method is offered to
                // the reader only when this key really has rules for it on this route and release, so
                // a method the pack cannot answer with is never drawn as a choice (owner, 25 Dec 2026:
                // "مش أي حاجة تفضل مفتوحة على الفاضي والمليان"). When the rules cannot be read at all
                // the cache list stands rather than the screen going blank.
                val real = methodRuleCounts(doses, key, rowRoute, rowRelease)
                val methods = if (real == null) {
                    listed
                } else if (real.isEmpty()) {
                    emptyList()
                } else {
                    sourceDoseMethodOrder.filter { real.containsKey(it) } +
                        real.keys.filter { it !in sourceDoseMethodOrder }
                }
                DoseCoverageProfile(
                    keyCode = key,
                    routeNorm = rowRoute,
                    formNorm = formNorm,
                    releaseType = rowRelease,
                    availableMethods = methods,
                    defaultMethod = c.getString(3)?.takeIf { it in methods }
                        ?: methods.firstOrNull() ?: "none",
                    coversInfant = c.getInt(4) != 0,
                    coversChild = c.getInt(5) != 0,
                    coversAdolescent = c.getInt(6) != 0,
                    coversAdult = c.getInt(7) != 0,
                    hasRenalRule = c.getInt(8) != 0,
                    hasHepaticRule = c.getInt(9) != 0,
                    needsIndicationPick = c.getInt(10) != 0,
                    needsSeverityPick = c.getInt(11) != 0,
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun methodKeysByRow(ctx: Context, legacyRows: List<Long>): Map<Long, List<String>>? {
        if (legacyRows.isEmpty()) return emptyMap()
        val medicines = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: DeviceDb.open(ctx, DeviceDb.Part.Static)
            ?: return null
        val doses = DeviceDb.dosesDb(ctx) ?: return null
        if (!hasEngineTables(doses)) return null
        val out = HashMap<Long, List<String>>()
        for (row in legacyRows.distinct()) {
            val pdMed = LocalDoseGeneric.pdMedForRow(medicines, row) ?: continue
            val cov = loadCoverage(ctx, pdMed) ?: continue
            if (cov.availableMethods.isNotEmpty()) {
                out[row] = cov.availableMethods
            }
        }
        return out
    }

    fun ruleCountsByMethod(ctx: Context, cov: DoseCoverageProfile): Map<String, Int> {
        val doses = DeviceDb.dosesDb(ctx) ?: return emptyMap()
        if (!hasEngineTables(doses)) return emptyMap()
        return methodRuleCounts(doses, cov.keyCode, cov.routeNorm, cov.releaseType) ?: emptyMap()
    }

    /**
     * How many rule rows the pack carries for each method slot of this key, route and release.
     * Null means the count could not be read at all, which is different from zero: a caller that
     * cannot count falls back to what it already had instead of emptying the screen.
     */
    private fun methodRuleCounts(
        doses: DeviceDb.DbHandle,
        keyCode: String,
        routeNorm: String,
        releaseType: String,
    ): Map<String, Int>? = try {
        doses.rawQuery(
            """
            SELECT calc_method_slot, COUNT(*)
            FROM dose_rule_engine
            WHERE key_code = ? AND route_norm = ? AND release_type = ?
              AND calc_method_slot IN ('weight', 'age', 'bsa', 'renal', 'fixed')
            GROUP BY calc_method_slot
            """.trimIndent(),
            arrayOf(keyCode, routeNorm, releaseType),
        ).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val slot = c.getString(0) ?: continue
                    put(slot, c.getInt(1))
                }
            }
        }
    } catch (_: Exception) {
        null
    }

    /**
     * The method a product opens on follows the form the pack gives it: a tablet or a capsule starts
     * on the pack's fixed doses, a syrup, drops, suspension or anything else starts on its
     * per-kilogram ones (owner, 25 Dec 2026: "الافتراضي يتبع شكل المنتج"). The pick is made only
     * among the methods this medicine really has rules for, and nothing is invented: when the form's
     * own method is absent the other one is used, and otherwise the first method the pack lists.
     */
    fun defaultMethodForForm(formStd: String?, methods: List<String>): String? {
        if (methods.isEmpty()) return null
        val first = if (isSolidDoseForm(formStd)) "fixed" else "weight"
        val second = if (first == "fixed") "weight" else "fixed"
        return when {
            first in methods -> first
            second in methods -> second
            else -> methods.first()
        }
    }

    /** Tablets and capsules are the solid oral forms; everything else starts from weight. */
    fun isSolidDoseForm(formStd: String?): Boolean {
        val f = formStd?.trim()?.lowercase(java.util.Locale.US) ?: return false
        if (f.isEmpty()) return false
        return listOf("tablet", "capsule", "caplet", "lozenge", "pill", "قرص", "أقراص", "كبسول")
            .any { f.contains(it) }
    }

    /**
     * One rule's own bounds, as the pack states them: the age band it applies to and the weight band
     * it was written for. The screen turns these into the range it shows beside the input, so the
     * limits come from dose_rule_engine and are never a number typed into the app (main, 19 Dec 2026).
     */
    data class MethodBand(
        val method: String,
        val ageMinMonths: Double?,
        val ageMaxMonths: Double?,
        val weightMinKg: Double?,
        val weightMaxKg: Double?,
        /** The group the rule was written for: child, adult, infant, ... as the pack spells it. */
        val population: String? = null,
        /** The same group in Arabic, when the pack carries it. */
        val populationAr: String? = null,
        /**
         * Whether the rule states a weight band at all. 38,670 of the 41,417 rules do not, and their
         * 0-300 is a placeholder rather than a limit (owner, 24 Dec 2026): a screen that shows it as
         * a range tells a parent that a 45 kg child is fine on a dose written for 40.
         */
        val hasExplicitWeight: Boolean = false,
    )

    fun methodBands(ctx: Context, cov: DoseCoverageProfile): List<MethodBand> {
        val doses = DeviceDb.dosesDb(ctx) ?: return emptyList()
        if (!hasEngineTables(doses)) return emptyList()
        return try {
            doses.rawQuery(
                """
                SELECT calc_method_slot, eff_age_min_m, eff_age_max_m,
                       eff_weight_min_kg, eff_weight_max_kg,
                       population, population_ar, has_explicit_weight
                FROM dose_rule_engine
                WHERE key_code = ? AND route_norm = ? AND release_type = ?
                  AND calc_method_slot IN ('weight', 'age', 'bsa', 'renal', 'fixed')
                """.trimIndent(),
                arrayOf(cov.keyCode, cov.routeNorm, cov.releaseType),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val slot = c.getString(0) ?: continue
                        add(
                            MethodBand(
                                method = slot,
                                ageMinMonths = if (c.isNull(1)) null else c.getDouble(1),
                                ageMaxMonths = if (c.isNull(2)) null else c.getDouble(2),
                                weightMinKg = if (c.isNull(3)) null else c.getDouble(3),
                                weightMaxKg = if (c.isNull(4)) null else c.getDouble(4),
                                population = if (c.isNull(5)) null else c.getString(5),
                                populationAr = if (c.isNull(6)) null else c.getString(6),
                                hasExplicitWeight = !c.isNull(7) && c.getInt(7) == 1,
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun availableIndications(ctx: Context, cov: DoseCoverageProfile, method: String, ageMonths: Double?): List<String> {
        val doses = DeviceDb.dosesDb(ctx) ?: return emptyList()
        if (!hasEngineTables(doses)) return emptyList()
        // No age, no list: an indication offered for an invented 25-year-old is a wrong choice on
        // screen. The screen asks for the age first (19 Dec 2026).
        val age = ageMonths ?: return emptyList()
        return try {
            doses.rawQuery(
                """
                SELECT DISTINCT indication_group
                FROM dose_rule_engine
                WHERE key_code = ? AND route_norm = ? AND release_type = ? AND calc_method_slot = ?
                  AND ? BETWEEN eff_age_min_m AND eff_age_max_m
                ORDER BY specificity_score DESC, is_default_rule DESC
                LIMIT 12
                """.trimIndent(),
                arrayOf(cov.keyCode, cov.routeNorm, cov.releaseType, method, age.toString()),
            ).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.takeIf { it.isNotBlank() }?.let(::add) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** True when a renal rule exists for this medicine, route and age, before CrCl is applied. */
    private fun renalRulesExistAtAge(doses: DeviceDb.DbHandle, cov: DoseCoverageProfile, ageMonths: Double): Boolean = try {
        doses.rawQuery(
            """
            SELECT 1 FROM dose_rule_engine
            WHERE key_code = ? AND route_norm = ? AND release_type = ?
              AND calc_method_slot = 'renal'
              AND ? BETWEEN eff_age_min_m AND eff_age_max_m
            LIMIT 1
            """.trimIndent(),
            arrayOf(cov.keyCode, cov.routeNorm, cov.releaseType, ageMonths.toString()),
        ).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    internal fun toBaseMg(value: Double, unit: String?): Double? =
        when (unit?.trim()?.lowercase(java.util.Locale.US)) {
            "mg" -> value
            "g" -> value * 1_000.0
            "mcg", "µg", "ug" -> value / 1_000.0
            else -> null
        }

    internal fun convertUnit(value: Double, from: String?, to: String?): Double? {
        if (from != null && to != null && from.trim().equals(to.trim(), ignoreCase = true)) return value
        val mg = toBaseMg(value, from) ?: return null
        return when (to?.trim()?.lowercase(java.util.Locale.US)) {
            "mg" -> mg
            "g" -> mg / 1_000.0
            "mcg", "µg", "ug" -> mg * 1_000.0
            else -> null
        }
    }

    fun mostellerBsa(heightCm: Double, weightKg: Double): Double? =
        if (heightCm > 0.0 && weightKg > 0.0) sqrt((heightCm * weightKg) / 3600.0) else null

    fun cockcroftGaultCrCl(ageYears: Double, weightKg: Double, scrMgDl: Double, isFemale: Boolean): Double? {
        if (ageYears <= 0.0 || weightKg <= 0.0 || scrMgDl <= 0.0) return null
        var v = ((140.0 - ageYears) * weightKg) / (72.0 * scrMgDl)
        if (isFemale) v *= 0.85
        return max(5.0, min(180.0, v))
    }

    fun matchAndCalculate(ctx: Context, cov: DoseCoverageProfile, input: PatientCalcInput): SingleDoseResult {
        val doses = DeviceDb.dosesDb(ctx) ?: return SingleDoseResult.EngineNotInstalled
        if (!hasEngineTables(doses)) return SingleDoseResult.EngineNotInstalled

        if (input.method in listOf("weight", "bsa", "renal") && (input.weightKg == null || input.weightKg <= 0.0)) {
            return SingleDoseResult.MissingWeight
        }
        if (input.method == "bsa" && (input.heightCm == null || input.heightCm <= 0.0)) {
            return SingleDoseResult.MissingHeight
        }
        if (input.method == "renal" && (input.serumCreatinine == null || input.serumCreatinine <= 0.0)) {
            return SingleDoseResult.MissingCreatinine
        }

        // No invented patient. Every rule in the engine carries an age band, so a lookup without
        // an age cannot answer: it returns MissingAge and the screen asks for the age instead of
        // reporting the medicine as uncovered.
        val ageM = input.ageMonths ?: return SingleDoseResult.MissingAge
        // Cockcroft-Gault is an adult equation: it is built on (140 - age) and an adult muscle mass,
        // and there is no paediatric clearance equation in the pack (only six rules mention Schwartz
        // or Bedside in their own text, none of them implemented). Applying it to a child would print
        // a clearance the child does not have and then pick a renal rule from it, so the renal method
        // is refused under 18 years and the screen says why (safety review, 25 Dec 2026).
        if (input.method == "renal" && ageM < RENAL_ADULT_MIN_MONTHS) {
            return SingleDoseResult.OutOfCoverage(cov, reason = "renal_adult_only")
        }
        // An indication or a severity the source distinguishes between is the reader's choice, not
        // the app's. When the coverage row says this medicine needs one and the screen handed none,
        // nothing is calculated: the rule that would have matched is only the default one, and a dose
        // on a silently picked indication is a dose for a patient nobody described
        // (safety review, 25 Dec 2026).
        if (cov.needsIndicationPick && input.indicationGroup.isNullOrBlank()) {
            return SingleDoseResult.OutOfCoverage(cov, reason = "indication_required")
        }
        if (cov.needsSeverityPick && input.severityTier.isNullOrBlank()) {
            return SingleDoseResult.OutOfCoverage(cov, reason = "severity_required")
        }
        // No invented patient. A weight the screen did not send is not 70 kg and a body surface it
        // did not send is not 1 m2: the rule is chosen from the patient's own weight, and a rule that
        // states a weight band cannot be read without one (the owner's list, 27 Dec 2026).
        val wKg = input.weightKg?.takeIf { it > 0.0 }
        val bsa = if (input.method == "bsa") {
            mostellerBsa(input.heightCm!!, wKg ?: return SingleDoseResult.MissingWeight)
        } else null
        val crcl = if (input.method == "renal") {
            cockcroftGaultCrCl(
                ageM / 12.0,
                wKg ?: return SingleDoseResult.MissingWeight,
                input.serumCreatinine!!,
                input.isFemale,
            )
        } else null

        val args = arrayListOf(
            cov.keyCode, cov.routeNorm, cov.releaseType, input.method,
            ageM.toString(),
        )
        val extraWhere = StringBuilder()
        // A rule that states no weight band does not depend on the weight. One that does cannot be
        // read without it, and is not selected on an assumed 70 kg: the screen asks for the weight.
        if (wKg != null) {
            extraWhere.append(" AND ? BETWEEN eff_weight_min_kg AND eff_weight_max_kg")
            args.add(wKg.toString())
        } else {
            extraWhere.append(
                " AND (eff_weight_min_kg IS NULL OR eff_weight_min_kg <= 0.0)" +
                    " AND (eff_weight_max_kg IS NULL OR eff_weight_max_kg >= 299.5)",
            )
        }
        if (!input.indicationGroup.isNullOrBlank()) {
            extraWhere.append(" AND indication_group = ?")
            args.add(input.indicationGroup)
        }
        if (!input.severityTier.isNullOrBlank() && input.severityTier != "standard") {
            extraWhere.append(" AND severity_tier = ?")
            args.add(input.severityTier)
        }
        if (crcl != null) {
            extraWhere.append(" AND (crcl_min IS NULL OR ? >= crcl_min) AND (crcl_max IS NULL OR ? <= crcl_max)")
            args.add(crcl.toString())
            args.add(crcl.toString())
        }

        // A severity the reader picked is part of the patient. When no rule carries it, the answer is
        // that nothing is documented for that patient - never another tier's dose, which would print a
        // figure the source never gave for this severity (the owner's list, 27 Dec 2026).
        val rule = queryTopRule(doses, extraWhere.toString(), args)

        if (rule == null) {
            // Why it refused matters as much as the refusal: a renal rule can exist for this age and
            // still be excluded by its own CrCl band, and the card then blamed the age while printing
            // a band that contains it.
            val renalBandRefused = crcl != null && input.method == "renal" && renalRulesExistAtAge(doses, cov, ageM)
            return SingleDoseResult.OutOfCoverage(
                cov,
                reason = if (renalBandRefused) "renal_band" else null,
                crclMlMin = if (renalBandRefused) crcl else null,
            )
        }

        if (rule.computabilityTier.startsWith("Tier 3") || rule.doseMin == null || rule.doseUnitNorm == null) {
            return SingleDoseResult.TextOnly(rule)
        }

        guardRefusal(
            period = rule.dosePeriod,
            dosesPerDay = rule.dosesPerDayMin,
            intervalHours = rule.intervalHoursMin,
            sourceDose = rule.sourceDoseText,
            sourceFreq = rule.sourceFreqText,
            doseMin = rule.doseMin,
            doseMax = rule.doseMax ?: rule.doseMin,
            unit = rule.doseUnitNorm,
        )?.let { return SingleDoseResult.TextOnly(rule, it) }

        val dLowBase = rule.doseMin
        val dHighBase = rule.doseMax ?: rule.doseMin
        val unit = rule.doseUnitNorm
        // A missing frequency is not one dose a day. The rule has to state how often the dose is
        // taken, or the interval it repeats at; when the source states neither, nothing is calculated
        // and the card says the frequency is not in the source (safety review, 25 Dec 2026).
        val dosesPerDay = rule.dosesPerDayMin
            ?: rule.intervalHoursMin?.takeIf { it > 0.0 }?.let { 24.0 / it }
            ?: return SingleDoseResult.OutOfCoverage(cov, reason = "frequency_missing")
        val isPerDayRule = rule.dosePeriod == "per_day"

        val stepsAr = mutableListOf<String>()
        val stepsEn = mutableListOf<String>()

        val rawLow: Double
        val rawHigh: Double
        when (rule.calcBasis) {
            "per_kg" -> {
                val w = wKg ?: return SingleDoseResult.MissingWeight
                rawLow = dLowBase * w
                rawHigh = dHighBase * w
                val rangeStr = if (dHighBase != dLowBase) "${fmtClean(dLowBase)}–${fmtClean(dHighBase)}" else fmtClean(dLowBase)
                stepsAr += "${fmtClean(w)} كجم × $rangeStr $unit/كجم = ${fmtClean(rawLow)}${if (rawHigh != rawLow) "–${fmtClean(rawHigh)}" else ""} $unit"
                stepsEn += "${fmtClean(w)} kg × $rangeStr $unit/kg = ${fmtClean(rawLow)}${if (rawHigh != rawLow) "–${fmtClean(rawHigh)}" else ""} $unit"
            }
            "per_m2" -> {
                // No invented body surface: a per-m2 rule without a height is refused, not times one.
                val b = bsa ?: return SingleDoseResult.MissingHeight
                rawLow = dLowBase * b
                rawHigh = dHighBase * b
                val rangeStr = if (dHighBase != dLowBase) "${fmtClean(dLowBase)}–${fmtClean(dHighBase)}" else fmtClean(dLowBase)
                stepsAr += "مسطح الجسم BSA (Mosteller) = ${"%.2f".format(b)} م² × $rangeStr $unit/م²"
                stepsEn += "BSA (Mosteller) = ${"%.2f".format(b)} m² × $rangeStr $unit/m²"
            }
            else -> {
                rawLow = dLowBase
                rawHigh = dHighBase
                val rangeStr = if (dHighBase != dLowBase) "${fmtClean(dLowBase)}–${fmtClean(dHighBase)}" else fmtClean(dLowBase)
                stepsAr += "الجرعة القياسية الموثّقة: $rangeStr $unit"
                stepsEn += "Verified standard dose: $rangeStr $unit"
            }
        }

        var singleLow = if (isPerDayRule && dosesPerDay > 1.0) rawLow / dosesPerDay else rawLow
        var singleHigh = if (isPerDayRule && dosesPerDay > 1.0) rawHigh / dosesPerDay else rawHigh
        if (isPerDayRule && dosesPerDay > 1.0) {
            stepsAr += "مقسّمة على ${fmtClean(dosesPerDay)} جرعات يوميًا للجرعة الواحدة"
            stepsEn += "Divided across ${fmtClean(dosesPerDay)} doses per day"
        }
        if (crcl != null) {
            stepsAr += "تصفية الكرياتينين CrCl (Cockcroft-Gault) = ${crcl.roundToInt()} مل/دقيقة"
            stepsEn += "CrCl (Cockcroft-Gault) = ${crcl.roundToInt()} mL/min"
        }

        var capped = false
        if (rule.maxSingleVal != null) {
            val singleCap = convertUnit(rule.maxSingleVal, rule.maxSingleUnit, unit)
                ?: return SingleDoseResult.TextOnly(rule)
            if (singleLow > singleCap) { singleLow = singleCap; capped = true }
            if (singleHigh > singleCap) { singleHigh = singleCap; capped = true }
            if (capped) {
                stepsAr += "تم تطبيق سقف الجرعة الواحدة الآمن (${fmtClean(singleCap)} $unit)"
                stepsEn += "Applied single-dose safety cap (${fmtClean(singleCap)} $unit)"
            }
        }

        var dailyLow = singleLow * dosesPerDay
        var dailyHigh = singleHigh * dosesPerDay
        val maxDailyCap: Double? = if (rule.maxDailyVal != null) {
            convertUnit(rule.maxDailyVal, rule.maxDailyUnit, unit)
                ?: return SingleDoseResult.TextOnly(rule)
        } else null

        if (maxDailyCap != null && dailyHigh > maxDailyCap) {
            dailyHigh = maxDailyCap
            if (dailyLow > maxDailyCap) dailyLow = maxDailyCap
            singleHigh = dailyHigh / dosesPerDay
            singleLow = dailyLow / dosesPerDay
            capped = true
            stepsAr += "تم تقييد الجرعة عند الحد اليومي الأقصى (${fmtClean(maxDailyCap)} $unit/يوم)"
            stepsEn += "Capped at maximum daily limit (${fmtClean(maxDailyCap)} $unit/day)"
        }

        val safetyPct = maxDailyCap?.takeIf { it > 0.0 }?.let { min(100, ((dailyHigh / it) * 100.0).roundToInt()) }

        val warnAr = buildList {
            if (rule.renalFlag && input.hasRenalImpairment != false) {
                add(
                    if (input.hasRenalImpairment == true) "تنبيه: يوجد قصور كلوي — راجع تعديل الجرعة أو الفاصل الزمني."
                    else "تنبيه سريري: حالة الكلى غير معروفة، وتوجد قاعدة تعديل كلوي لهذا الدواء.",
                )
            }
            if (rule.hepaticFlag && input.hasHepaticImpairment != false) {
                add(
                    if (input.hasHepaticImpairment == true) "تنبيه: يوجد قصور كبدي — راجع تعديل الجرعة والحد اليومي."
                    else "تنبيه سريري: حالة الكبد غير معروفة، وتوجد قاعدة تعديل كبدي لهذا الدواء.",
                )
            }
        }.joinToString(" ").ifBlank { null }

        val warnEn = buildList {
            if (rule.renalFlag && input.hasRenalImpairment != false) {
                add(
                    if (input.hasRenalImpairment == true) "Caution: renal impairment reported — review dose or interval."
                    else "Clinical caution: renal status unknown; a renal adjustment rule exists.",
                )
            }
            if (rule.hepaticFlag && input.hasHepaticImpairment != false) {
                add(
                    if (input.hasHepaticImpairment == true) "Caution: hepatic impairment reported — review dose and daily cap."
                    else "Clinical caution: hepatic status unknown; a hepatic adjustment rule exists.",
                )
            }
        }.joinToString(" ").ifBlank { null }

        return SingleDoseResult.Computed(
            rule = rule,
            singleDoseLow = singleLow,
            singleDoseHigh = singleHigh,
            unit = unit,
            intervalHours = rule.intervalHoursMin,
            dosesPerDay = dosesPerDay,
            dailyTotalLow = dailyLow,
            dailyTotalHigh = dailyHigh,
            maxDailyCap = maxDailyCap,
            safetyPct = safetyPct,
            capped = capped,
            bsaM2 = bsa,
            crclMlMin = crcl,
            formulaStepsAr = stepsAr,
            formulaStepsEn = stepsEn,
            clinicalWarningAr = warnAr,
            clinicalWarningEn = warnEn,
        )
    }

    private fun queryTopRule(doses: DeviceDb.DbHandle, extraWhere: String, args: List<String>): MatchedEngineRule? = try {
        doses.rawQuery(
            """
            SELECT rule_id, key_code, name_ar, name_en, computability_tier, calc_method_slot,
                   route_norm, form_norm, population, indication_group, severity_tier, calc_basis,
                   dose_min, dose_max, dose_unit_norm, dose_period,
                   interval_hours_min, interval_hours_max, doses_per_day_min, doses_per_day_max,
                   max_single_val, max_single_unit, max_daily_val, max_daily_unit,
                   renal_flag, hepatic_flag, rewritten_ar, rewritten_en,
                   source_dose_text, source_freq_text, source_note
            FROM dose_rule_engine
            WHERE key_code = ?
              AND route_norm = ?
              AND release_type = ?
              AND calc_method_slot = ?
              AND ? BETWEEN eff_age_min_m AND eff_age_max_m
              $extraWhere
            ORDER BY specificity_score DESC, is_default_rule DESC
            LIMIT 1
            """.trimIndent(),
            args.toTypedArray(),
        ).use { c ->
            if (!c.moveToFirst()) null else MatchedEngineRule(
                ruleId = c.getString(0) ?: "",
                keyCode = c.getString(1) ?: "",
                nameAr = c.getString(2),
                nameEn = c.getString(3),
                computabilityTier = c.getString(4) ?: "",
                calcMethodSlot = c.getString(5) ?: "",
                routeNorm = c.getString(6) ?: "oral",
                formNorm = c.getString(7) ?: "other",
                population = c.getString(8) ?: "",
                indicationGroup = c.getString(9) ?: "",
                severityTier = c.getString(10) ?: "standard",
                calcBasis = c.getString(11) ?: "fixed",
                doseMin = if (c.isNull(12)) null else c.getDouble(12),
                doseMax = if (c.isNull(13)) null else c.getDouble(13),
                doseUnitNorm = c.getString(14),
                dosePeriod = c.getString(15),
                intervalHoursMin = if (c.isNull(16)) null else c.getDouble(16),
                intervalHoursMax = if (c.isNull(17)) null else c.getDouble(17),
                dosesPerDayMin = if (c.isNull(18)) null else c.getDouble(18),
                dosesPerDayMax = if (c.isNull(19)) null else c.getDouble(19),
                maxSingleVal = if (c.isNull(20)) null else c.getDouble(20),
                maxSingleUnit = c.getString(21),
                maxDailyVal = if (c.isNull(22)) null else c.getDouble(22),
                maxDailyUnit = c.getString(23),
                renalFlag = c.getInt(24) != 0,
                hepaticFlag = c.getInt(25) != 0,
                rewrittenAr = c.getString(26),
                rewrittenEn = c.getString(27),
                sourceDoseText = c.getString(28),
                sourceFreqText = c.getString(29),
                sourceNote = c.getString(30),
            )
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Which safety guard refuses to produce a number for this rule, or null when the rule may be
     * computed. Kept separate from the calculation so every rule of the set can be replayed in a
     * test without a database.
     *
     * Guard 4 (25 Dec 2026): no repetition and no interval, so the card would invent "every 24
     * hours". Guard 5: the source states a daily total or divided doses while the stored number is
     * one amount, so the daily total would be read as a single dose. Guard on concentrations: the
     * number the rule stores is a concentration ("3,300 units/g"), not a dose. His rule: one error
     * in the sample hides the whole set, and a guard never falls back to another rule.
     */
    fun guardRefusal(
        period: String?,
        dosesPerDay: Double?,
        intervalHours: Double?,
        sourceDose: String?,
        sourceFreq: String?,
        doseMin: Double?,
        doseMax: Double? = doseMin,
        unit: String? = null,
    ): String? {
        // A single one-off dose needs no repetition to be computable, but it is exactly where a
        // daily total gets stored: "daily dose 33-70 mg" sat on a single_dose row. So single_dose
        // is exempt from guard 4 and still subject to guard 5.
        val flexibleTiming = period == "as_needed" || period == "continuous"
        if (flexibleTiming) return null
        if (dosesPerDay == null && intervalHours == null && period != "single_dose") return "no_frequency"
        val concentration = Regex("""([\d][\d,\.]*)\s*(?:units?|mg|mcg|g|ml)\s*/\s*(?:g|ml|mL)\b""")
            .find(sourceDose?.lowercase() ?: "")
        if (concentration != null) {
            val n = concentration.groupValues[1].replace(",", "").trimEnd('.').toDoubleOrNull()
            if (n != null && doseMin != null && kotlin.math.abs(n - doseMin) < 0.001) {
                return "concentration_not_a_dose"
            }
        }
        val sourceWords = ((sourceDose ?: "") + " " + (sourceFreq ?: "")).lowercase()
        val statesDailyTotal = sourceWords.contains("/day") || sourceWords.contains("daily") ||
            sourceWords.contains("divided") || sourceWords.contains("per day")
        val storedAsOneAmount = period == null || period == "per_dose" || period == "single_dose"
        if (statesDailyTotal && storedAsOneAmount &&
            !isStatedPerAdministration(sourceDose, sourceFreq, doseMin, doseMax, unit)
        ) return "daily_total_as_single_dose"
        return null
    }

    /**
     * "500 mg twice daily" is one dose and its frequency, not a day total (owner, 26 Dec 2026).
     * Narrow on purpose: the stored amount (both ends of a range) and its unit must be written
     * directly before the frequency or "per dose". A sentence that ties the dose to a condition
     * (kidney, liver, interaction, body surface, toxicity) or gives it as a ceiling or a step up is
     * not the ordinary dose and stays blocked (review of the 589 opened rules, 26 Dec 2026).
     */
    private fun isStatedPerAdministration(
        sourceDose: String?,
        sourceFreq: String?,
        doseMin: Double?,
        doseMax: Double?,
        unit: String?,
    ): Boolean {
        val low = doseMin ?: return false
        val high = doseMax ?: low
        val text = sourceDose?.lowercase()?.replace(Regex("(?<=\\d),(?=\\d{3})"), "") ?: return false
        val all = text + " " + (sourceFreq?.lowercase() ?: "")
        if (listOf("/day", "per day", "divided", "daily dose", "total daily", "daily total").any { it in text }) {
            return false
        }
        if (CONDITIONAL.containsMatchIn(all)) return false
        val number = """(\d+(?:\.\d+)?)"""
        val units = """(mg|mcg|micrograms?|g|ml|drops?|sprays?|tablets?|capsules?|units?|puffs?)(?![a-z])"""
        val count = """(?:once|twice|one|two|three|four|[1-6])"""
        val frequency = """(?:once daily|twice daily|$count(?:\s*(?:-|–|to|or)\s*$count)?\s*times\s+(?:a day|daily)|once (?:or|to) (?:twice|$count times) (?:a day|daily))"""
        val pattern = Regex(
            """(?<![\d./])$number(?:\s*(?:-|–|to)\s*$number)?\s*$units(?:/kg|/m2)?""" +
                """(?:\s+per dose|(?:\s+orally|\s+into each nostril)?\s+$frequency)""",
        )
        fun norm(u: String) = u.lowercase().removeSuffix("s").let { if (it == "microgram") "mcg" else it }
        return pattern.findAll(text).any { m ->
            val from = m.groupValues[1].toDouble()
            val to = m.groupValues[2].ifEmpty { m.groupValues[1] }.toDouble()
            kotlin.math.abs(from - low) < 0.001 && kotlin.math.abs(to - high) < 0.001 &&
                (unit == null || norm(unit) == norm(m.groupValues[3])) &&
                !STEP_OR_CEILING.containsMatchIn(text.substring(0, m.range.first))
        }
    }

    private val CONDITIONAL = Regex(
        "renal|kidney|hepatic|liver|crcl|clcr|egfr|child-pugh|creatinine|inhibitor|inducer|toxicit|" +
            "adverse reaction|dose reduction|reduc|bsa|every other day|warning|do not use|not a [a-z ]*dose",
    )
    private val STEP_OR_CEILING = Regex(
        """(increased? (the dose )?to|up to|max(imum|\.)?( recommended)?( oral)?( dose)?( of)?)\s*$""",
    )

    /**
     * The stored rewritten line is a transcription, and two of them collapsed the number by a
     * factor of a thousand: "1 mg" for 1,000 mg and "12-500 IU" for 12,000-500,000 IU
     * (PD-DOSE-16166 and PD-DOSE-23026, 25 Dec 2026). A line whose first number disagrees with the
     * stored dose by ten times or more is not shown; the computed figure is the one to stand behind.
     */
    fun rewrittenIsTrustworthy(rewritten: String?, doseMin: Double?): Boolean {
        if (rewritten.isNullOrBlank()) return false
        val stored = doseMin ?: return true
        val first = Regex("""\d[\d,\.]*""").find(rewritten)?.value
            ?.replace(",", "")?.trimEnd('.')?.toDoubleOrNull() ?: return true
        if (first == 0.0 || stored == 0.0) return true
        val ratio = if (first > stored) first / stored else stored / first
        return ratio < 10.0
    }

    private fun columnsOf(doses: DeviceDb.DbHandle, table: String): Set<String> = try {
        doses.rawQuery("PRAGMA table_info($table)", null).use { c ->
            buildSet { while (c.moveToNext()) c.getString(1)?.let { add(it) } }
        }
    } catch (_: Exception) {
        emptySet()
    }

    private fun fmtClean(v: Double): String {
        val r = (v * 100.0).roundToInt() / 100.0
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }
}
