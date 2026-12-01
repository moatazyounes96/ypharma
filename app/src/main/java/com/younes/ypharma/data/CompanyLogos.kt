package com.younes.ypharma.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray

/** Bundled official-site logos. Mirrors the company_logos table (drugs project). Unknown companies get no logo. */
object CompanyLogos {
    private class Entry(val key: String, val aliases: List<String>)
    private var entries: List<Entry>? = null
    private val cache = HashMap<String, Bitmap?>()

    private fun load(ctx: Context): List<Entry> = entries ?: run {
        val arr = JSONArray(ctx.assets.open("company_logos/index.json").bufferedReader().use { it.readText() })
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i); val a = o.getJSONArray("match_aliases")
            Entry(o.getString("logo_key"), List(a.length()) { a.getString(it) })
        }.also { entries = it }
    }

    @Synchronized
    fun forManufacturer(ctx: Context, name: String?): Bitmap? {
        val n = name?.lowercase()?.trim().orEmpty()
        if (n.isEmpty()) return null
        val e = load(ctx).firstOrNull { en -> en.aliases.any { n.contains(it) } } ?: return null
        return cache.getOrPut(e.key) {
            runCatching { ctx.assets.open("company_logos/${e.key}.png").use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }
}
