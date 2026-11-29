package com.younes.ypharma

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** Recents and saved items, device-local only (SharedPreferences JSON). */
object Recents {
    var recents by mutableStateOf<List<SearchHit>>(emptyList())
        private set
    var saved by mutableStateOf<List<SearchHit>>(emptyList())
        private set
    private var store: android.content.SharedPreferences? = null

    fun init(context: Context) {
        val d = context.getSharedPreferences("yp_recents", Context.MODE_PRIVATE)
        store = d
        recents = decode(d.getString("yp_recents", null))
        saved = decode(d.getString("yp_saved", null))
    }

    fun push(hit: SearchHit) {
        recents = (listOf(hit) + recents.filter { it.id != hit.id }).take(10)
        persist()
    }

    fun setArabicName(id: String, nameAr: String) {
        recents = recents.map { if (it.id == id && it.nameAr.isNullOrBlank()) it.copy(nameAr = nameAr) else it }
        saved = saved.map { if (it.id == id && it.nameAr.isNullOrBlank()) it.copy(nameAr = nameAr) else it }
        persist()
    }

    fun toggleSaved(hit: SearchHit) {
        saved = if (saved.any { it.id == hit.id }) saved.filter { it.id != hit.id }
                else listOf(hit) + saved
        persist()
    }

    fun isSaved(hit: SearchHit): Boolean = saved.any { it.id == hit.id }

    private fun persist() {
        store?.edit()
            ?.putString("yp_recents", encode(recents))
            ?.putString("yp_saved", encode(saved))
            ?.apply()
    }

    private fun encode(list: List<SearchHit>): String {
        val a = JSONArray()
        list.forEach { h ->
            a.put(JSONObject()
                .put("t", h.entityType.raw).put("i", h.entityId)
                .put("n", h.name).put("s", h.subtitle).put("v", h.status).put("na", h.nameAr ?: ""))
        }
        return a.toString()
    }

    private fun decode(json: String?): List<SearchHit> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val a = JSONArray(json)
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i)
                val t = EntityType.from(o.getString("t")) ?: return@mapNotNull null
                SearchHit(t, o.getLong("i"), o.getString("n"), o.optString("s"), o.optString("v"), o.optString("na").ifBlank { null })
            }
        } catch (_: Throwable) { emptyList() }
    }
}
