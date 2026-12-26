package com.younes.pharmadex.data

import android.content.Context
import org.json.JSONObject

/**
 * The standard weight for an age, from the tables WHO actually publishes.
 *
 * 0-60 months: WHO Child Growth Standards (2006), weight-for-age medians.
 * 61-120 months: WHO Growth Reference 2007, weight-for-age medians.
 * 121-240 months: CDC 2000 Growth Charts, weight-for-age P50, monthly rows.
 * Above 240 months: NCHS Series 3 No. 50 Table 3 medians by age band, the last band kept above it.
 * The screen names no source; the asset records all three.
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
    private var adultBands: List<Int> = emptyList()
    private var adult: Map<String, List<Double>> = emptyMap()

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
        root.optJSONObject("adult")?.let { ad ->
            val starts = ad.optJSONArray("band_start_months")
            if (starts != null) adultBands = (0 until starts.length()).map { starts.getInt(it) }
            adult = mapOf(
                "male" to (ad.optJSONArray("male")?.let { arr -> (0 until arr.length()).map { arr.getDouble(it) } } ?: emptyList()),
                "female" to (ad.optJSONArray("female")?.let { arr -> (0 until arr.length()).map { arr.getDouble(it) } } ?: emptyList()),
            )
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
        if (ageMonths < 0) return null
        val t = tables(ctx)
        if (month > 240) {
            // Adult bands: the band whose start is the highest one not above this age, and the last
            // band is kept above it (NCHS Table 3 has no band beyond 80 and older).
            val i = adultBands.indexOfLast { it <= month }.let { if (it < 0) 0 else it }
            fun pick(sex: String): Double? = adult[sex]?.getOrNull(i)
            val m = pick("male"); val f = pick("female")
            val (v, src) = when (female) {
                true -> (f ?: return null) to "NCHS 2025"
                false -> (m ?: return null) to "NCHS 2025"
                null -> when {
                    m != null && f != null -> ((m + f) / 2.0) to "NCHS 2025"
                    else -> (m ?: f ?: return null) to "NCHS 2025"
                }
            }
            return Point(v, src)
        }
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
