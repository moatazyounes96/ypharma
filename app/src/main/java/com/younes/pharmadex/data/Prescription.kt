package com.younes.pharmadex.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * One prescription being put together on the phone.
 *
 * The owner's rules for this screen (through main, 24 Dec 2026):
 *  - the pack is chosen per line, from the product's own packs in the price list, and the price
 *    follows the pack that was chosen;
 *  - the quantity is a number of packs of that size, and the total is price x quantity;
 *  - a pack with no price says "بدون سعر", counts in the item counter and is never added to the
 *    total;
 *  - the default is the smallest pack that has a price;
 *  - doses per day and the number of days are carried on the line but take no part in the money.
 *
 * Nothing here invents a figure: a price is whatever the pack row says, and a pack the price list
 * has no price for stays unpriced.
 */
internal object Prescription {

    data class Line(
        val productId: String,
        val nameEn: String,
        val nameAr: String?,
        val strength: String?,
        val companyEn: String?,
        val formEn: String?,
        val packId: Long,
        val packLabel: String?,
        val price: Double?,
        val qty: Int,
        /** Shown on the line, never multiplied into the total. */
        val dosesPerDay: Int? = null,
        val days: Int? = null,
    )

    private const val PREFS = "pd_prescription"
    private const val KEY = "draft_v1"

    /** The total of the lines that have a price. An unpriced line is not a zero, it is left out. */
    fun total(lines: List<Line>): Double = lines.sumOf { l -> (l.price ?: 0.0) * l.qty }

    /** How many lines have no price at all - the counter the screen shows beside the total. */
    fun unpriced(lines: List<Line>): Int = lines.count { it.price == null }

    /** How many packs in the whole prescription, which is not the same as how many products. */
    fun packs(lines: List<Line>): Int = lines.sumOf { it.qty }

    fun load(ctx: Context): List<Line> {
        val raw = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        Line(
                            productId = o.optString("productId"),
                            nameEn = o.optString("nameEn"),
                            nameAr = o.optString("nameAr").takeIf { it.isNotEmpty() },
                            strength = o.optString("strength").takeIf { it.isNotEmpty() },
                            companyEn = o.optString("companyEn").takeIf { it.isNotEmpty() },
                            formEn = o.optString("formEn").takeIf { it.isNotEmpty() },
                            packId = o.optLong("packId"),
                            packLabel = o.optString("packLabel").takeIf { it.isNotEmpty() },
                            price = if (o.isNull("price")) null else o.optDouble("price"),
                            qty = o.optInt("qty", 1),
                            dosesPerDay = if (o.isNull("dosesPerDay")) null else o.optInt("dosesPerDay"),
                            days = if (o.isNull("days")) null else o.optInt("days"),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(ctx: Context, lines: List<Line>) {
        val arr = JSONArray()
        lines.forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("productId", l.productId)
                    put("nameEn", l.nameEn)
                    put("nameAr", l.nameAr ?: "")
                    put("strength", l.strength ?: "")
                    put("companyEn", l.companyEn ?: "")
                    put("formEn", l.formEn ?: "")
                    put("packId", l.packId)
                    put("packLabel", l.packLabel ?: "")
                    put("price", l.price ?: JSONObject.NULL)
                    put("qty", l.qty)
                    put("dosesPerDay", l.dosesPerDay ?: JSONObject.NULL)
                    put("days", l.days ?: JSONObject.NULL)
                }
            )
        }
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }

    fun clear(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}
