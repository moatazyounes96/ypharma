package com.younes.pharmadex.ui.screens2

/** Four seconds of brand time, then at most three extra seconds for the offline catalogue. */
internal object SplashExit {
    /**
     * The brand minimum: the whole morph, then a beat on the finished wordmark (Moa, 20 Dec 2026).
     *
     * It is derived from the clip rather than written down, because the two drifted: the morph is
     * 107 frames at 30fps (3,567ms) and the minimum was 3,800ms, which left the sequence 233ms of
     * room. A phone whose decode ran behind had its intro cut off by the splash leaving. 600ms of
     * margin covers a slow decode and still holds the finished wordmark for a beat.
     */
    const val DISPLAY_MS = 600L + (MorphIntroSpec.COUNT * MorphIntroSpec.FRAME_MS).toLong()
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
