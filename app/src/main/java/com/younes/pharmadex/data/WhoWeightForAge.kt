package com.younes.pharmadex.data

import android.content.Context
import org.json.JSONObject

/**
 * The standard weight for an age, from the tables WHO actually publishes.
 *
 * 0-60 months: WHO Child Growth Standards (2006), weight-for-age medians.
 * 61-120 months: WHO Growth Reference 2007, weight-for-age medians.
 * 121-240 months: CDC 2000 Growth Charts, weight-for-age P50, monthly rows.
 * Above 240 months there is no published weight-for-age standard in the asset, so this returns null
 * rather than reaching for another figure. The screen names no source; the asset records all three.
 *
 * The tables ship inside the app as a static asset: no network, no fetch, and the source and its
 * version travel with every number so the screen can say where it came from.
 */
object WhoWeightForAge {

    const val ASSET = "who_weight_for_age.json"
    /** Internal provenance: kept in the asset and here, never printed on the screen. */
    const val SOURCE_NOTE_AR =
        "وزن تقديري: معايير منظمة الصحة العالمية 2006 (0-5 سنوات) والمرجع 2007 (5-10 سنوات)، ثم منحنيات CDC 2000 (10-20 سنة)."
    const val SOURCE_NOTE_EN =
        "Estimated weight: WHO Child Growth Standards 2006 (0-5 y) and Growth Reference 2007 (5-10 y), then CDC 2000 Growth Charts (10-20 y)."

    /** One month's median, with the table it came from. */
    data class Point(val medianKg: Double, val source: String)

    private var loaded: Map<String, Map<Int, Point>>? = null

    private fun tables(ctx: Context): Map<String, Map<Int, Point>> {
        loaded?.let { return it }
        val text = ctx.assets.open(ASSET).bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val out = mutableMapOf<String, Map<Int, Point>>()
        for (sex in listOf("male", "female")) {
            val months = root.optJSONObject(sex) ?: continue
            val byMonth = mutableMapOf<Int, Point>()
            for (key in months.keys()) {
                val month = key.toIntOrNull() ?: continue
                val row = months.getJSONObject(key)
                byMonth[month] = Point(row.getDouble("median"), row.optString("source"))
            }
            out[sex] = byMonth
        }
        loaded = out
        return out
    }

    /**
     * The standard weight for [ageMonths], or null where the standards publish nothing.
     *
     * With no sex given, the two published medians are averaged and the point says so; it is never
     * one sex's figure passed off as both.
     */
    fun standardWeight(ctx: Context, ageMonths: Double, female: Boolean?): Point? {
        val month = ageMonths.toInt()
        if (ageMonths < 0 || month > 240) return null
        val t = tables(ctx)
        val boys = t["male"]?.get(month)
        val girls = t["female"]?.get(month)
        return when (female) {
            true -> girls
            false -> boys
            null -> when {
                boys != null && girls != null -> Point(
                    (boys.medianKg + girls.medianKg) / 2.0,
                    "${boys.source} / ${girls.source}",
                )
                else -> boys ?: girls
            }
        }
    }
}
