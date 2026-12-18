package com.younes.ypharma.ui.screens2

/**
 * How long the splash is displayed.
 *
 * Four seconds, deliberately, because the screen carries information: the owner's own instruction of
 * 13 December 2026, 21:28 - «احنا عاملينها متعمدين عشان بيبقى فيها معلومة وكده فاحنا عاملينها اربع
 * ثواني متعمدين». The time is the feature, so readiness never cuts it short: an app that is ready in
 * 0.9 s still shows the splash for the full four seconds.
 *
 * The other half of that same agreement is the load running behind it, and the splash never running
 * longer than four seconds even when the load is slow. So readiness never extends it either: at four
 * seconds the app is entered whatever the bundle is doing, which is the lesser wait.
 *
 * 18 Dec: an earlier change here exited on readiness with a 700 ms floor. That shortened a deliberate
 * four-second brand screen the owner had set, so it is reverted.
 */
internal object SplashExit {
    const val DISPLAY_MS = 4_000L
    const val TICK_MS = 16L

    /**
     * Holds the splash for exactly [DISPLAY_MS] of the caller's clock.
     *
     * [onAppReady] fires once, with the elapsed time at which [ready] first became true while the
     * splash was up, so the launch log can show the load fitting inside the four seconds. A load that
     * is not ready inside the window reports nothing: it did not fit, and the splash ends anyway.
     *
     * Returns the elapsed time at the end, as [elapsed] reports it.
     */
    suspend fun waitForApp(
        ready: () -> Boolean,
        elapsed: () -> Long,
        delayMs: suspend (Long) -> Unit,
        onAppReady: (Long) -> Unit = {},
    ): Long {
        var readyReported = false
        while (elapsed() < DISPLAY_MS) {
            if (!readyReported && ready()) {
                readyReported = true
                onAppReady(elapsed())
            }
            delayMs(TICK_MS)
        }
        if (!readyReported && ready()) onAppReady(elapsed())
        return elapsed()
    }
}
