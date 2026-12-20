package com.younes.pharmadex.ui.screens2

/** Four seconds of brand time, then at most three extra seconds for the offline catalogue. */
internal object SplashExit {
    /**
     * The brand minimum. The morph is 3.57s, so 3.8s leaves the finished wordmark on screen for a
     * beat and then opens the app, instead of holding to a flat four seconds (Moa, 20 Dec 2026).
     */
    const val DISPLAY_MS = 3_800L
    const val MAX_DISPLAY_MS = 7_000L
    const val TICK_MS = 16L

    /**
     * A successful or failed load ends the wait once the minimum has been shown. A load still
     * in progress at the deadline is left running by the caller, which owns its lifetime.
     */
    suspend fun waitForApp(
        ready: () -> Boolean,
        loadFinished: () -> Boolean,
        elapsed: () -> Long,
        delayMs: suspend (Long) -> Unit,
        onAppReady: (Long) -> Unit = {},
        onMinimumShown: () -> Unit = {},
    ): Long {
        var readyReported = false
        var minimumReported = false
        while (true) {
            val now = elapsed()
            if (!readyReported && ready()) {
                readyReported = true
                onAppReady(now)
            }
            if (!minimumReported && now >= DISPLAY_MS) {
                minimumReported = true
                onMinimumShown()
            }
            if (now >= MAX_DISPLAY_MS || (minimumReported && (readyReported || loadFinished()))) return now
            val nextBoundary = if (minimumReported) MAX_DISPLAY_MS else DISPLAY_MS
            delayMs(minOf(TICK_MS, nextBoundary - now))
        }
    }
}
