package com.younes.ypharma.ui.screens2

/**
 * When the splash leaves.
 *
 * Measured on the device sweep (eight cold launches, 18 Dec): the app is composed and ready at
 * ~0.9 s, while the splash stayed up to ~3.9 s because it ran a fixed 2.4 s brand time and then
 * held 600 ms on top of an app that was already ready. The rule here is the opposite: the splash
 * leaves when the app is ready.
 *
 * [BRAND_FLOOR_MS] is the only floor. It exists because the logo and the plant photo are the
 * brand the owner asked to keep, and a splash that flashes past in a couple of frames reads as a
 * glitch rather than a launch. The brand animation is given exactly this long to finish, so it
 * can never add time after readiness.
 *
 * [CAP_MS] is an escape hatch, not a target: a catalogue load that never finishes must not leave
 * the user staring at the splash. Nothing reaches it unless the bundle really is not ready.
 */
internal object SplashExit {
    const val BRAND_FLOOR_MS = 700L
    const val CAP_MS = 3_000L
    const val TICK_MS = 16L

    /**
     * Waits out the brand floor, then waits for [ready], and never past [CAP_MS].
     * Returns the elapsed time in ms as [elapsed] reports it.
     */
    suspend fun waitForApp(
        ready: () -> Boolean,
        elapsed: () -> Long,
        delayMs: suspend (Long) -> Unit,
        onFloorReached: () -> Unit = {},
    ): Long {
        while (elapsed() < BRAND_FLOOR_MS) delayMs(TICK_MS)
        onFloorReached()
        while (!ready() && elapsed() < CAP_MS) delayMs(TICK_MS)
        return elapsed()
    }
}
