package com.younes.pharmadex.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The app checking its own data path, on the phone, without the screen.
 *
 * Four builds in a row looked fixed here and stayed broken on his phone, and every round cost a day
 * because the only evidence was a screenshot of a spinner. This runs at startup, off the frame thread,
 * against the pack that is actually installed: open it, count the search rows, run three fixed queries
 * through the same functions the search box uses, and time each one. The result is three trace lines -
 * or the line that says which step it stopped at - so one tap in Settings answers "does the data path
 * work on this phone at all", independently of any UI state.
 *
 * Every step has its own timeout: a check that hangs is worthless, and a timeout here is itself the
 * finding.
 */
object SelfCheck {

    private const val STEP_TIMEOUT_MS = 20_000L

    /** Runs the check once. Safe to call at every start; the trace is the output. */
    suspend fun run(ctx: Context) = withContext(Dispatchers.IO) {
        val t0 = System.currentTimeMillis()
        PdTrace.note("selfcheck", "begin")

        val open = withTimeoutOrNull(STEP_TIMEOUT_MS) {
            val t = System.currentTimeMillis()
            val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
            PdTrace.done("selfcheck.open", t, "ok=${db != null}")
            db
        }
        if (open == null) {
            PdTrace.done("selfcheck", t0, "STOPPED: the medicines pack did not open")
            return@withContext
        }

        val rows = withTimeoutOrNull(STEP_TIMEOUT_MS) {
            val t = System.currentTimeMillis()
            try {
                open.rawQuery("SELECT count(*) FROM search_row", null).use { c ->
                    if (c.moveToFirst()) c.getLong(0) else -1L
                }
            } catch (e: Exception) {
                PdTrace.note("selfcheck", "search_row missing: ${e.message}")
                -1L
            }.also { n -> PdTrace.done("selfcheck.rows", t, "search_row=$n") }
        }
        if (rows == null) {
            PdTrace.done("selfcheck", t0, "STOPPED: reading search_row timed out")
            return@withContext
        }

        // The index load is what the search box waits for; report it separately from the queries.
        val indexT = System.currentTimeMillis()
        SearchIndex.ensure(ctx)
        PdTrace.done("selfcheck.index", indexT, "ready=${SearchIndex.ready} rows=${SearchIndex.size}")

        for ((label, query) in listOf(
            "one-char" to "t",
            "exact" to "tramadol",
            "typo" to "ترامدول",
        )) {
            val t = System.currentTimeMillis()
            val answer = withTimeoutOrNull(STEP_TIMEOUT_MS) {
                val fromIndex = SearchIndex.search(query, null)
                if (fromIndex != null) {
                    PdTrace.note("selfcheck", "$label answered by the in-memory index")
                    fromIndex
                } else {
                    PdTrace.note("selfcheck", "$label fell back to the pack query")
                    OfflineBundle.searchFromDb(ctx, query, null)
                }
            }
            val first = answer?.firstOrNull()?.tradeNameEn
            if (answer == null) {
                PdTrace.done("selfcheck.query", t, "$label TIMEOUT after ${STEP_TIMEOUT_MS}ms")
            } else {
                PdTrace.done("selfcheck.query", t, "$label rows=${answer.size} first=${first ?: "none"}")
            }
        }

        PdTrace.done("selfcheck", t0, "done")
    }
}
