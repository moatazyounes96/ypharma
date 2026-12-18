package com.younes.pharmadex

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
    /**
     * Whether the saved list actually loaded. False means the stored JSON could not be parsed, so
     * "nothing saved" is not something this store can claim: an empty list from a failed load and an
     * empty list from a real one look identical, and the tools hub must draw neither as a zero.
     */
    var savedKnown by mutableStateOf(true)
        private set
    /** 1051: the words he typed in search (device-local, newest first, max 10). */
    var queries by mutableStateOf<List<String>>(emptyList())
        private set
    private var store: android.content.SharedPreferences? = null

    fun init(context: Context) {
        val d = context.getSharedPreferences("pd_recents", Context.MODE_PRIVATE)
        store = d
        recents = decode(d.getString("pd_recents", null))
        val rawSaved = d.getString("pd_saved", null)
        val loadedSaved = decodeOrNull(rawSaved)
        savedKnown = loadedSaved != null
        saved = loadedSaved ?: emptyList()
        queries = try { val a = JSONArray(d.getString("pd_queries", "[]")); (0 until a.length()).map { a.getString(it) } } catch (_: Throwable) { emptyList() }
    }

    fun pushQuery(q: String) {
        val t = q.trim()
        if (t.length < 2) return
        queries = (listOf(t) + queries.filter { !it.equals(t, ignoreCase = true) }).take(10)
        persist()
    }

    /** Clears recent products and typed searches. Saved (bookmarked) items stay. */
    fun clearRecents() {
        recents = emptyList(); queries = emptyList(); persist()
    }

    fun push(hit: SearchHit) {
        val old = recents.firstOrNull { it.id == hit.id }
        val keep = if (hit.nameAr.isNullOrBlank()) hit.copy(nameAr = old?.nameAr) else hit
        recents = (listOf(keep) + recents.filter { it.id != hit.id }).take(10)
        persist()
    }

    fun setArabicName(id: String, nameAr: String) {
        recents = recents.map { if (it.id == id && it.nameAr.isNullOrBlank()) it.copy(nameAr = nameAr) else it }
        saved = saved.map { if (it.id == id && it.nameAr.isNullOrBlank()) it.copy(nameAr = nameAr) else it }
        persist()
    }

    fun toggleSaved(hit: SearchHit) {
        savedKnown = true
        saved = if (saved.any { it.id == hit.id }) saved.filter { it.id != hit.id }
                else listOf(hit) + saved
        persist()
    }

    fun isSaved(hit: SearchHit): Boolean = saved.any { it.id == hit.id }

    private fun persist() {
        store?.edit()?.apply {
            putString("pd_recents", encode(recents))
            if (savedKnown) putString("pd_saved", encode(saved))
            putString("pd_queries", JSONArray(queries).toString())
            apply()
        }
    }

    private fun encode(list: List<SearchHit>): String {
        val a = JSONArray()
        list.forEach { h ->
            a.put(JSONObject()
                .put("t", h.entityType.raw).put("i", h.entityId)
                .put("n", h.name).put("s", h.subtitle).put("v", h.status).put("na", h.nameAr ?: "")
                .put("p", h.productId ?: ""))
        }
        return a.toString()
    }

    private fun decode(json: String?): List<SearchHit> = decodeOrNull(json) ?: emptyList()

    /** The same parse, but null instead of an empty list when the stored JSON cannot be read at all. */
    private fun decodeOrNull(json: String?): List<SearchHit>? {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val a = JSONArray(json)
            (0 until a.length()).mapNotNull { i ->
                try {
                    val o = a.getJSONObject(i)
                    val t = EntityType.from(o.getString("t")) ?: return@mapNotNull null
                    val na = if (o.isNull("na")) null else o.optString("na").takeIf { it.isNotBlank() && it != "null" }
                    val p = if (o.isNull("p")) null else o.optString("p").takeIf { it.isNotBlank() && it != "null" }
                    SearchHit(t, o.getLong("i"), o.getString("n"), if (o.isNull("s")) "" else o.optString("s"), if (o.isNull("v")) "" else o.optString("v"), na, p)
                } catch (_: Throwable) { null }
            }
        } catch (_: Throwable) { null }
    }
}
