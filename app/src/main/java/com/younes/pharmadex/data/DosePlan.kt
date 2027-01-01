package com.younes.pharmadex.data

import com.younes.pharmadex.DoseConversion
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The whole calculator logic in one pure place: rules + patient + product in, every regimen that
 * applies out. No screen decides anything about a dose.
 */
data class PlanRule(
    val rule: MatchedEngineRule,
    val ageMinM: Double,
    val ageMaxM: Double,
    val weightMinKg: Double,
    val weightMaxKg: Double,
    val crclMin: Double?,
    val crclMax: Double?,
    val textOnly: Boolean = false,
)

data class PlanPatient(
    val ageMonths: Double,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val serumCreatinine: Double? = null,
    val isFemale: Boolean = false,
)

data class PlanProduct(
    val isSolid: Boolean = false,
    val unitStrengthMg: Double? = null,
    val mgPerMl: Double? = null,
    /** For a combination: the ingredient the conversion is made on. */
    val component: String? = null,
    /** The form and strength the conversion came from, as the catalog prints it ("Tablet 200 mg"). */
    val strengthLabel: String? = null,
    /** Other products of the same substance whose form can be measured (suspension, syrup, drops). */
    val alternatives: List<PlanProduct> = emptyList(),
)

enum class PlanNeed { WEIGHT, HEIGHT, CREATININE }

enum class Block {
    TEXT_ONLY, NO_FREQUENCY, DAILY_AS_SINGLE, CONCENTRATION, CRCL_AS_DOSE, SUSPECT_CAP,
    CAP_UNIT, UNSUPPORTED_PERIOD, NEEDS_WEIGHT, NEEDS_HEIGHT, RENAL_APPLIES,
    /** The owner marked this rule's number as depending on kidney or liver function. */
    RENAL_HEPATIC_GATED,
}

enum class RenalAlert { CONTRAINDICATED, NOT_RECOMMENDED, CHECK_TEXT }

data class Timing(
    val timesMin: Double?,
    val timesMax: Double?,
    val hoursMin: Double?,
    val hoursMax: Double?,
    val asNeeded: Boolean = false,
    val once: Boolean = false,
)

data class Dose(
    val low: Double,
    val high: Double,
    val unit: String,
    /** Set when [unit] is a mass and the product can be converted. */
    val lowProduct: DoseConversion.Result? = null,
    val highProduct: DoseConversion.Result? = null,
    /**
     * The dose poured from another product of the same substance, when the picked product's own
     * strength cannot carry it. The milligrams still come from the source sentence; the catalog
     * only supplies the form (owner, 27 Dec 2026).
     */
    val giveable: Giveable? = null,
)

data class Giveable(val ml: Double, val label: String, val mgPerMl: Double)

data class PlanLine(
    val ruleId: String,
    val indication: String,
    val severity: String,
    val dose: Dose?,
    val timing: Timing?,
    val block: Block?,
    val capped: Boolean,
    val maxDaily: Double?,
    val maxTimesByCap: Int?,
    val sourceText: String,
    /** Set by the planner: the rule's single-dose ceiling, and whether its figure is a day total. */
    val singleCap: Double? = null,
    val perDayTotal: Boolean = false,
    /** The source's own contraindication sentence, shown open beside the dose. */
    val contraindication: String? = null,
    /**
     * Severity tiers that printed exactly the same line and were merged into this card.
     *
     * The owner's decision (26 Dec 2026): within one indication, cards whose printed dose line is
     * identical are one card, and every qualifier that differed survives as a labelled sub-line, so a
     * severe tier still reads "severe: same dose" instead of disappearing. The tier itself is never
     * merged away in the data; only the drawing is.
     */
    val alsoAppliesTo: List<String> = emptyList(),
    /** The indication in English and the rule's population, so a label can follow the UI language. */
    val indicationEn: String = "",
    /**
     * The row's own rewritten text, in both languages, carried so a text-only row can print the
     * language the screen is in. [sourceText] is the single source column and is what used to be
     * printed on an Arabic card - an English sentence inside an otherwise Arabic row (his frame,
     * 1 Jan 2027). The source sentence stays as the last resort for a row with no rewritten text.
     */
    val rewrittenAr: String = "",
    val rewrittenEn: String = "",
    val population: String = "",
    val populationAr: String = "",
)

data class Alert(val kind: RenalAlert, val sourceText: String)

data class DosePlan(
    /** The dose came from a weight band the age sits outside: the label divides by weight here. */
    val weightLed: Boolean = false,
    /** The weight band that produced the figure, so the card can name it. */
    val weightLedMinKg: Double? = null,
    val weightLedMaxKg: Double? = null,
    val alerts: List<Alert>,
    val groups: Map<String, List<PlanLine>>,
    val needs: Set<PlanNeed>,
    val crcl: Double?,
    /** A renal rule exists but was not applied (under 18, or no creatinine yet). */
    val renalUnchecked: Boolean,
    /** The pack marks a rule that applies here as needing care in kidney or liver disease. */
    val renalCaution: Boolean = false,
    val hepaticCaution: Boolean = false,
)

object DosePlanner {
    private const val ADULT_MONTHS = 216.0
    /** The pack's sentinel for a band with no upper weight: anything below it states a weight. */
    private const val FULL_WEIGHT_KG = 299.5
    private const val SUSPECT_CAP_KG = 3.0
    private val SUPPORTED_PERIODS = setOf(null, "per_dose", "per_day", "single_dose", "as_needed")

    private fun words(r: MatchedEngineRule) =
        listOfNotNull(r.sourceDoseText, r.sourceNote).joinToString(" ").lowercase()

    private fun source(r: MatchedEngineRule) =
        listOfNotNull(r.sourceDoseText, r.sourceFreqText).filter { it.isNotBlank() }.distinct()
            .joinToString("\n")

    /**
     * The source's own contraindication sentence, when it has one.
     *
     * The owner's decision (26 Dec 2026): a dose whose source prohibits it in severe impairment keeps
     * its number, because that number is right for an ordinary patient, and the prohibition is shown
     * as a line under it in his own words from the source. Blocking the row would take a correct dose
     * away from everyone to protect one group.
     */
    fun contraindicationLine(r: MatchedEngineRule): String? =
        listOfNotNull(r.sourceNote, r.sourceDoseText)
            // Split on the sentence end only: a ";" is a clause break inside one sentence, and splitting
            // on it dropped the clause after the mark (the loxoprofen tail went missing that way).
            .flatMap { it.split(Regex("\\.\\s+")) }
            .filter { s ->
                val l = s.lowercase()
                "contraindicat" in l || "not for use" in l || "should not be used" in l
            }
            .map { cleanMarks(it.trim().trim(';', ',', ' ')) }
            .filter { it.isNotBlank() }
            .distinct().joinToString("; ").ifBlank { null }

    // Some source notes carry the mark with a space in front of it ("impairment ; and"), which read as
    // " ;" on the device in 1.0.188 (26 Dec 2026). The owner's decision: normalise it wherever it
    // appears, for every rule, and clean the stored pack text on the next pack build.
    private val semicolons = Regex("""\s*;\s*""")
    private fun cleanMarks(s: String) = semicolons.replace(s, "; ").trim().trimEnd(';', ' ')

    fun prohibition(r: MatchedEngineRule): RenalAlert? {
        val w = words(r)
        return when {
            "contraindicat" in w || "should not be given" in w || "should not be used" in w ->
                RenalAlert.CONTRAINDICATED
            "not recommended" in w || "avoid" in w -> RenalAlert.NOT_RECOMMENDED
            else -> null
        }
    }

    private fun saysNoAdjustment(r: MatchedEngineRule) =
        Regex("""no (dose |dosage )?(adjustment|change)""").containsMatchIn(words(r))

    /** The stored "dose" is really the clearance threshold the sentence names. */
    fun isCrclThreshold(p: PlanRule): Boolean {
        val dose = p.rule.doseMin ?: return false
        val w = words(p.rule)
        if ("crcl" !in w && "creatinine clearance" !in w && "gfr" !in w) return false
        val matchesBound = p.crclMin == dose || p.crclMax == dose
        val n = if (dose == dose.toLong().toDouble()) dose.toLong().toString() else dose.toString()
        val named = Regex(
            """(crcl|clearance|gfr)[^.;]{0,40}?(<|>|≤|≥|less than|below|above|under)\s*=?\s*${Regex.escape(n)}(?![\d.])""",
        ).containsMatchIn(w)
        val massUnit = DoseEngine.toBaseMg(1.0, p.rule.doseUnitNorm) != null
        // A milligram dose that happens to equal a threshold is a real dose; a "mL" one is not.
        return (matchesBound || named) && !massUnit &&
            !Regex("""(?<![\d.])${Regex.escape(n)}\s*ml(?!\s*/)""").containsMatchIn(w)
    }

    /**
     * Is this weight inside the rule's band, with the upper end read the way the source writes it?
     *
     * The bands come from sentences like "11 kg to less than 16 kg", and the stored maximum is the
     * number in the text, inclusive. Two bands of the same drug then both claim a child of exactly
     * 16 kg and the screen shows two doses (the owner's worry, 26 Dec 2026). The upper end is
     * therefore exclusive in two cases only: the source says "less than", or another band of the
     * same drug starts at that same number. Anywhere else it stays inclusive - "40 kg or less" must
     * keep its 40 kg child.
     */
    private fun inWeightBand(p: PlanRule, w: Double, siblings: List<PlanRule>): Boolean {
        if (w < p.weightMinKg) return false
        if (w < p.weightMaxKg) return true
        if (w > p.weightMaxKg) return false
        val nextStartsHere = siblings.any { it !== p && kotlin.math.abs(it.weightMinKg - p.weightMaxKg) < 1e-9 }
        val text = (p.rule.sourceDoseText ?: "").lowercase()
        val top = if (p.weightMaxKg == p.weightMaxKg.toLong().toDouble()) p.weightMaxKg.toLong().toString()
        else p.weightMaxKg.toString()
        val saysLessThan = Regex("""less than\s*${Regex.escape(top)}(?![\d.])""").containsMatchIn(text)
        return !(nextStartsHere || saysLessThan)
    }

    fun plan(rules: List<PlanRule>, patient: PlanPatient, product: PlanProduct): DosePlan {
        val age = patient.ageMonths
        val w = patient.weightKg
        val needs = linkedSetOf<PlanNeed>()

        var forAge = rules.filter { age >= it.ageMinM && age <= it.ageMaxM }
            .filter { w == null || inWeightBand(it, w, rules) }
        // Some labels split by weight, not by age: Augmentin gives under 40 kg the mg/kg band and
        // 40 kg and over the adult dose, and the sentence names no age at all. Our keys carry an age
        // cap as well, so 15 years at 32 kg fell between the pediatric cap (144 months) and the adult
        // floor (216) and the screen said "no documented dose" (the owner's frame, 26 Dec 2026).
        // Where a weight-stated band covers the weight and the patient is OLDER than that band's age
        // top, the weight band decides and the mismatch is reported on the card. A patient younger
        // than the band is never given it, so nothing new is offered to a child below a label's floor.
        var weightLed = false
        var ledBand: PlanRule? = null
        if (forAge.isEmpty() && w != null) {
            val byWeight = rules.filter {
                inWeightBand(it, w, rules) &&
                    (it.weightMaxKg < FULL_WEIGHT_KG || it.weightMinKg > 0.0) &&
                    age > it.ageMaxM
            }
            if (byWeight.isNotEmpty()) { forAge = byWeight; weightLed = true; ledBand = byWeight.first() }
        }
        val renal = forAge.filter { it.rule.calcMethodSlot == "renal" }
        val general = forAge.filter { it.rule.calcMethodSlot != "renal" }

        var crcl: Double? = null
        if (renal.isNotEmpty() && age >= ADULT_MONTHS) {
            if (patient.serumCreatinine == null) needs += PlanNeed.CREATININE
            if (w == null) needs += PlanNeed.WEIGHT
            if (patient.serumCreatinine != null && w != null) {
                crcl = DoseEngine.cockcroftGaultCrCl(age / 12.0, w, patient.serumCreatinine, patient.isFemale)
            }
        }
        val applied = crcl?.let { c ->
            renal.filter {
                val inverted = it.crclMin != null && it.crclMax != null && it.crclMin > it.crclMax
                // An inverted band cannot be read, so its sentence is shown rather than skipped.
                inverted || (c >= (it.crclMin ?: 0.0) && c <= (it.crclMax ?: Double.MAX_VALUE))
            }
        }.orEmpty()

        val alerts = mutableListOf<Alert>()
        val renalLines = mutableListOf<PlanLine>()
        var prohibited = false
        // A renal rule that applies to this patient but whose own band does not contain the clearance
        // is a refusal, not a reason to print the ordinary dose: the old engine refused here, and the
        // planner printed the adult dose for a clearance no rule covers (the owner's list, 27 Dec 2026).
        var adjusts = crcl != null && renal.isNotEmpty() && applied.isEmpty()
        for (p in applied) {
            val ban = prohibition(p.rule)
            val inverted = p.crclMin != null && p.crclMax != null && p.crclMin > p.crclMax
            when {
                ban != null -> { prohibited = true; alerts += Alert(ban, source(p.rule)) }
                saysNoAdjustment(p.rule) -> Unit
                inverted || isCrclThreshold(p) -> { adjusts = true; alerts += Alert(RenalAlert.CHECK_TEXT, source(p.rule)) }
                else -> { adjusts = true; renalLines += line(p, patient, product, needs) }
            }
        }

        val generalLines = general.map { line(it, patient, product, needs) }
        // A renal ban or adjustment never falls back to the normal dose.
        val lines = (renalLines + generalLines).map { l ->
            val isRenal = renalLines.any { it === l }
            if (prohibited || (adjusts && !isRenal)) {
                l.copy(dose = null, timing = null, block = Block.RENAL_APPLIES, maxDaily = null,
                    maxTimesByCap = null, capped = false)
            } else l
        }.distinctBy { listOf(it.indication, it.severity, it.dose, it.timing, it.block, it.sourceText) }

        return DosePlan(
            weightLed = weightLed,
            weightLedMinKg = ledBand?.weightMinKg,
            weightLedMaxKg = ledBand?.weightMaxKg,
            alerts = alerts.distinct(),
            groups = lines.groupBy { it.indication }.mapValues { (_, ls) -> mergeSameLine(ls) },
            needs = needs,
            crcl = crcl,
            // Only when a renal rule actually applies to this patient: a child's screen said
            // «renal adjustment not applied» because an adult renal rule existed on the key
            // (acyclovir, 1 year, 27 Dec 2026).
            renalUnchecked = forAge.any { it.rule.calcMethodSlot == "renal" } && crcl == null,
            renalCaution = forAge.any { it.rule.renalFlag },
            hepaticCaution = forAge.any { it.rule.hepaticFlag },
        ).let { plan ->
            // per_day rules with two frequencies give two lines
            plan.copy(groups = plan.groups.mapValues { (_, ls) -> ls.flatMap { split(it, product) } })
        }
    }

    /**
     * One card per printed line inside an indication group.
     *
     * Two rules can carry the same numbers for different severity tiers, and the result drew the same
     * line twice (دوكسيريف on 1.0.189). Merging them is a drawing decision only: the surviving card
     * keeps the standard tier when there is one, every other tier becomes a labelled sub-line, the
     * contraindication sentences are unioned without repeats, and a block on any member is kept, never
     * dropped and never invented.
     */
    private fun mergeSameLine(lines: List<PlanLine>): List<PlanLine> {
        val out = mutableListOf<PlanLine>()
        val byLine = LinkedHashMap<List<Any?>, MutableList<PlanLine>>()
        for (l in lines) {
            // A card with no figure (a block, or text-only) prints its own source sentence, so it is
            // never merged: doing so would drop one sentence in favour of the other.
            val key = if (l.dose == null || l.timing == null) {
                listOf<Any?>(l.ruleId, l.block, l.sourceText)
            } else {
                listOf<Any?>(l.dose, l.timing, l.capped, l.maxDaily, l.maxTimesByCap, l.perDayTotal)
            }
            byLine.getOrPut(key) { mutableListOf() }.add(l)
        }
        for (members in byLine.values) {
            if (members.size == 1) { out += members.single(); continue }
            val survivor = members.firstOrNull { it.severity == "standard" } ?: members.first()
            val tiers = members.map { it.severity }.filter { it != survivor.severity }.distinct()
            val bans = members.mapNotNull { it.contraindication }.flatMap { it.split("; ") }
                .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val union = bans.map { it.trimEnd('.') }.joinToString("; ").let { if (it.isBlank()) null else "$it." }
            out += survivor.copy(
                alsoAppliesTo = (survivor.alsoAppliesTo + tiers).distinct(),
                contraindication = union ?: survivor.contraindication,
                block = members.firstNotNullOfOrNull { it.block } ?: survivor.block,
            )
        }
        return out
    }

    private fun blocked(p: PlanRule, block: Block) = PlanLine(
        ruleId = p.rule.ruleId, indication = p.rule.indicationGroup, severity = p.rule.severityTier,
        dose = null, timing = null, block = block, capped = false, maxDaily = null,
        maxTimesByCap = null, sourceText = source(p.rule),
        indicationEn = p.rule.indicationEn, population = p.rule.population,
        populationAr = p.rule.populationAr,
        rewrittenAr = p.rule.rewrittenAr.orEmpty(), rewrittenEn = p.rule.rewrittenEn.orEmpty(),
    )

    private fun line(p: PlanRule, patient: PlanPatient, product: PlanProduct, needs: MutableSet<PlanNeed>): PlanLine {
        val r = p.rule
        val w = patient.weightKg
        if (p.textOnly || r.computabilityTier.startsWith("Tier 3") || r.doseMin == null || r.doseUnitNorm == null) {
            return blocked(p, Block.TEXT_ONLY)
        }
        // The owner's classification (26 Dec 2026): these numbers depend on kidney or liver function,
        // so the line shows the source text and no figure. The list is exactly his 48, by id.
        if (RenalHepaticGate.isGated(r.ruleId)) return blocked(p, Block.RENAL_HEPATIC_GATED)
        if (r.dosePeriod !in SUPPORTED_PERIODS) return blocked(p, Block.UNSUPPORTED_PERIOD)
        DoseEngine.guardRefusal(
            r.dosePeriod, r.dosesPerDayMin, r.intervalHoursMin, r.sourceDoseText, r.sourceFreqText, r.doseMin,
            r.doseMax ?: r.doseMin, r.doseUnitNorm,
        )?.let {
            return blocked(p, when (it) {
                "no_frequency" -> Block.NO_FREQUENCY
                "concentration_not_a_dose" -> Block.CONCENTRATION
                else -> Block.DAILY_AS_SINGLE
            })
        }
        if (isCrclThreshold(p)) return blocked(p, Block.CRCL_AS_DOSE)

        val hasBand = p.weightMinKg > 0.0 || p.weightMaxKg < 300.0
        if (w == null && (r.calcBasis == "per_kg" || r.calcBasis == "per_m2" || hasBand)) {
            needs += PlanNeed.WEIGHT
            return blocked(p, Block.NEEDS_WEIGHT)
        }
        val factor = when (r.calcBasis) {
            "per_kg" -> w!!
            "per_m2" -> {
                val bsa = patient.heightCm?.let { DoseEngine.mostellerBsa(it, w!!) }
                if (bsa == null) {
                    needs += PlanNeed.HEIGHT
                    return blocked(p, Block.NEEDS_HEIGHT)
                }
                bsa
            }
            else -> 1.0
        }

        val unit = r.doseUnitNorm
        val perDayBasis = r.dosePeriod == "per_day"
        val singleCap = r.maxSingleVal?.let {
            DoseEngine.convertUnit(it, r.maxSingleUnit, unit) ?: return blocked(p, Block.CAP_UNIT)
        }
        val dailyCap = r.maxDailyVal?.let {
            DoseEngine.convertUnit(it, r.maxDailyUnit, unit) ?: return blocked(p, Block.CAP_UNIT)
        }

        val once = r.dosePeriod == "single_dose"
        val asNeeded = r.dosePeriod == "as_needed"
        val fromHoursMax = r.intervalHoursMin?.takeIf { it > 0 }?.let { 24.0 / it }
        val fromHoursMin = r.intervalHoursMax?.takeIf { it > 0 }?.let { 24.0 / it }
        val timesMin = if (once) 1.0 else r.dosesPerDayMin ?: fromHoursMin ?: fromHoursMax
        val timesMax = if (once) 1.0 else r.dosesPerDayMax ?: fromHoursMax ?: timesMin

        // "Divided into 3" stored with one time a day would print the whole day as one dose.
        if (perDayBasis) {
            val text = listOfNotNull(r.sourceDoseText, r.sourceFreqText).joinToString(" ").lowercase()
            val parts = Regex("""divided (?:in|into) (\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
            val times = timesMax ?: 0.0
            if (("divided" in text && times <= 1.0) || (parts != null && times < parts)) {
                return blocked(p, Block.DAILY_AS_SINGLE)
            }
        }

        // A per-kg coefficient stored as an absolute ceiling is reached by a newborn.
        if (r.calcBasis == "per_kg") {
            val top = r.doseMax ?: r.doseMin
            val suspectSingle = singleCap != null && !perDayBasis && singleCap <= top * SUSPECT_CAP_KG
            val suspectDaily = dailyCap != null &&
                dailyCap <= top * (if (perDayBasis) 1.0 else (timesMax ?: 1.0)) * SUSPECT_CAP_KG
            if (suspectSingle || suspectDaily) return blocked(p, Block.SUSPECT_CAP)
        }

        return PlanLine(
            ruleId = r.ruleId, indication = r.indicationGroup, severity = r.severityTier,
            dose = Dose(r.doseMin * factor, (r.doseMax ?: r.doseMin) * factor, unit),
            timing = Timing(timesMin, timesMax, r.intervalHoursMin, r.intervalHoursMax, asNeeded, once),
            block = null, capped = false, maxDaily = dailyCap, maxTimesByCap = null,
            sourceText = source(r), singleCap = singleCap, perDayTotal = perDayBasis,
            contraindication = contraindicationLine(r),
            indicationEn = r.indicationEn, population = r.population, populationAr = r.populationAr,
            rewrittenAr = r.rewrittenAr.orEmpty(), rewrittenEn = r.rewrittenEn.orEmpty(),
        )
    }

    private fun split(l: PlanLine, product: PlanProduct): List<PlanLine> {
        if (l.block != null || l.dose == null || l.timing == null) return listOf(l)
        if (!l.perDayTotal) return listOf(finish(l, product))
        val times = listOfNotNull(l.timing.timesMin, l.timing.timesMax).distinct()
        if (times.isEmpty() || times.any { it < 1.0 }) {
            return listOf(l.copy(dose = null, timing = null, block = Block.UNSUPPORTED_PERIOD))
        }
        return times.map { n ->
            val hours = if (times.size > 1) 24.0 / n else l.timing.hoursMin
            val hoursMax = if (times.size > 1) 24.0 / n else l.timing.hoursMax
            finish(
                l.copy(
                    dose = l.dose.copy(low = l.dose.low / n, high = l.dose.high / n),
                    timing = l.timing.copy(timesMin = n, timesMax = n, hoursMin = hours, hoursMax = hoursMax),
                ),
                product,
            )
        }
    }

    private fun finish(l: PlanLine, product: PlanProduct): PlanLine {
        val singleCap = l.singleCap
        val d = l.dose!!
        val t = l.timing!!
        var low = d.low
        var high = d.high
        var capped = false
        if (singleCap != null && high > singleCap) { high = singleCap; low = minOf(low, high); capped = true }
        val daily = l.maxDaily
        if (daily != null) {
            // The cap has to hold at the highest frequency the patient may use: dividing it by the
            // lowest one ("4 to 6 times a day" divided by 4) let six doses reach 1.5x the daily cap.
            val timesUsed = maxOf(t.timesMax ?: 1.0, t.timesMin ?: 1.0)
            val perDose = daily / timesUsed
            if (high > perDose) { high = perDose; low = minOf(low, high); capped = true }
        }

        val perUnit = DoseEngine.toBaseMg(1.0, d.unit)
        // The ceiling in milligrams, carried into every conversion - including the one made on
        // another product's pack, which used to round up past it (the owner's list, 27 Dec 2026).
        val capMg = perUnit?.let { high * it * (1 + 1e-9) }
        fun convert(v: Double) = perUnit?.let {
            DoseConversion.convert(
                mg = v * it,
                unitStrengthMg = product.unitStrengthMg,
                concentrationMgPerMl = product.mgPerMl,
                isSolid = product.isSolid,
                capMg = capMg,
            )
        }
        var lowP = convert(low)
        var highP = convert(high)
        // The picked product cannot carry the dose. Another product of the same substance can, so the
        // card pours the dose from that one instead of refusing (owner, 27 Dec 2026).
        var giveable: Giveable? = null
        if (highP is DoseConversion.Result.StrengthDoesNotFit && perUnit != null) {
            for (alt in product.alternatives) {
                val altLow = DoseConversion.convert(
                    low * perUnit, alt.unitStrengthMg, alt.mgPerMl, alt.isSolid, capMg = capMg,
                )
                val altHigh = DoseConversion.convert(
                    high * perUnit, alt.unitStrengthMg, alt.mgPerMl, alt.isSolid, capMg = capMg,
                )
                val lo = altLow as? DoseConversion.Result.Amount
                val hi = altHigh as? DoseConversion.Result.Amount
                if (lo?.ml != null && hi?.ml != null && alt.mgPerMl != null) {
                    lowP = altLow
                    highP = altHigh
                    giveable = Giveable(hi.ml!!, alt.strengthLabel.orEmpty(), alt.mgPerMl!!)
                    break
                }
            }
        }

        // Times a day the ceiling allows, measured on what is actually swallowed.
        val maxTimes = daily?.let { cap ->
            val amount = (highP as? DoseConversion.Result.Amount)?.let { a ->
                val mg = a.count?.let { c -> c * product.unitStrengthMg!! }
                    ?: a.ml!! * (giveable?.mgPerMl ?: product.mgPerMl!!)
                mg / perUnit!!
            } ?: high
            floor(cap / amount + 1e-9).toInt()
        }
        return l.copy(
            dose = Dose(low, high, d.unit, lowP, highP, giveable),
            capped = capped,
            maxTimesByCap = maxTimes?.takeIf { t.timesMax == null || it < t.timesMax.roundToInt() },
        )
    }
}
