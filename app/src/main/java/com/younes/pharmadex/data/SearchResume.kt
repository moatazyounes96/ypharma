package com.younes.pharmadex.data

import android.content.Context

/**
 * The search that was in progress when the app was last closed.
 *
 * He killed the app on a results screen and reopened it: the app came back clean, with an empty
 * search box and the search he was in the middle of gone (his verdicts on 1.0.61, 22 Dec 2026). The
 * in-session retention that already existed answers a return to the screen, not a new process, so
 * the query, the section and the form chip are kept on the phone as they change and read back on the
 * next launch.
 *
 * Kept for a day: a search from last week is not a search in progress, and coming back to a query
 * nobody typed today reads as a stale screen rather than a restored one.
 */
object SearchResume {
    private const val PREFS = "pd_search_resume"
    private const val KEY_QUERY = "query"
    private const val KEY_CATEGORY = "category"
    private const val KEY_FILTER = "filter"
    private const val KEY_AT = "at"
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    data class Saved(val query: String, val category: String?, val filter: String)

    fun save(ctx: Context, query: String, category: String?, filter: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            clear(ctx)
            return
        }
        runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_QUERY, q)
                .putString(KEY_CATEGORY, category)
                .putString(KEY_FILTER, filter)
                .putLong(KEY_AT, System.currentTimeMillis())
                .apply()
        }
    }

    fun read(ctx: Context): Saved? = runCatching {
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val q = p.getString(KEY_QUERY, null)?.takeIf { it.isNotBlank() } ?: return null
        val at = p.getLong(KEY_AT, 0L)
        if (at <= 0L || System.currentTimeMillis() - at > DAY_MS) {
            clear(ctx)
            return null
        }
        Saved(q, p.getString(KEY_CATEGORY, null), p.getString(KEY_FILTER, "all") ?: "all")
    }.getOrNull()

    fun clear(ctx: Context) {
        runCatching {
            ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
