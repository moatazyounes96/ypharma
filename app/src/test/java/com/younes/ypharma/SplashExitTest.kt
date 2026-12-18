package com.younes.ypharma

import com.younes.ypharma.ui.screens2.SplashExit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The splash is displayed for four seconds because the screen carries information and the owner set
 * its time. These run the real wait loop on a fake clock: readiness never cuts the time short, and a
 * slow load never extends it.
 */
class SplashExitTest {

    private class Fake(val readyAtMs: Long?) {
        var now = 0L
        fun ready(): Boolean = readyAtMs != null && now >= readyAtMs
    }

    private data class Result(val displayedMs: Long, val appReadyAtMs: Long?)

    private fun run(readyAtMs: Long?): Result = runBlocking {
        val f = Fake(readyAtMs)
        var appReadyAt: Long? = null
        val displayed = SplashExit.waitForApp(
            ready = { f.ready() },
            elapsed = { f.now },
            delayMs = { f.now += it },
            onAppReady = { appReadyAt = it },
        )
        Result(displayed, appReadyAt)
    }

    @Test
    fun theSplashIsDisplayedForFourSeconds() {
        val r = run(readyAtMs = 900)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs >= SplashExit.DISPLAY_MS)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs < SplashExit.DISPLAY_MS + 2 * SplashExit.TICK_MS)
        assertEquals(4_000L, SplashExit.DISPLAY_MS)
    }

    @Test
    fun anAppReadyInUnderASecondDoesNotCutTheTimeShort() {
        // The measured case: composed and ready at ~0.9 s. The splash still shows for the full four.
        val r = run(readyAtMs = 900)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs >= 4_000L)
        assertTrue("the readiness is logged inside the window", r.appReadyAtMs != null)
        assertTrue("ready at ${r.appReadyAtMs}", r.appReadyAtMs!! <= 900L + SplashExit.TICK_MS)
    }

    @Test
    fun aSlowLoadDoesNotExtendTheSplashPastFourSeconds() {
        // Ready only at 6.5 s: the splash still ends at four and reports no readiness inside it.
        val r = run(readyAtMs = 6_500)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs >= 4_000L)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs < 4_000L + 2 * SplashExit.TICK_MS)
        assertNull("nothing to report inside the window", r.appReadyAtMs)
    }

    @Test
    fun aLoadThatNeverFinishesStillEndsAtFourSeconds() {
        val r = run(readyAtMs = null)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs >= 4_000L)
        assertTrue("displayed=${r.displayedMs}", r.displayedMs < 4_000L + 2 * SplashExit.TICK_MS)
        assertNull(r.appReadyAtMs)
    }
}
