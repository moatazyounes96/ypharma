package com.younes.pharmadex.screens

/**
 * Dormant engine (design PDF page 7). Only reviewed/verified dosing_rule rows may feed it;
 * the catalog has 0 such rows, so it is intentionally not wired to any UI.
 *
 * The offline-database-backed sheets that used to live in this file (domain status, interaction
 * payload, ingredient picker, item offers) were removed with the retired bundled catalog. The app
 * is online-only; the only local data is the weekly names catalog in `data/NameIndex.kt`.
 */
object DoseEngine {
    data class Rule(
        val mgPerKgPerDose: Double,
        val maxDailyMgPerKg: Double?,
        val concentrationMgPerMl: Double,
        val sourceReference: String,
        val reviewDate: String
    )
    fun perDose(weightKg: Double, rule: Rule): Triple<Double, Double, List<String>> {
        val mg = weightKg * rule.mgPerKgPerDose
        val ml = mg / rule.concentrationMgPerMl
        val steps = listOf(
            "${trim(weightKg)} kg × ${trim(rule.mgPerKgPerDose)} mg/kg = ${trim(mg)} mg",
            "${trim(mg)} mg ÷ ${trim(rule.concentrationMgPerMl)} mg/mL = ${trim(ml)} mL"
        )
        return Triple(mg, ml, steps)
    }
    private fun trim(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
}
