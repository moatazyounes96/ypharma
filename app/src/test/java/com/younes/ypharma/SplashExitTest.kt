package com.younes.ypharma

import com.younes.ypharma.ui.screens2.SplashExit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The splash leaves when the app is ready. These run the real wait loop on a fake clock, so the
 * shape is proven without a device: floor, then readiness, then the cap.
 */
class SplashExitTest {

    /** Fake clock + readiness, driven by the wait loop's own delays. */
    private class Fake(val readyAtMs: Long?) {
        var now = 0L
        fun ready(): Boolean = readyAtMs != null && now >= readyAtMsMs
        private val readyAtMsMs: Long get() = readyAtMs ?: Long.MAX_VALUE
        suspend fun delay(ms: Long) { now += ms }
    }

    private fun run(readyAtMs: Long?): Long = runBlocking {
        val f = Fake(readyAtMs)
        SplashExit.waitForApp(ready = { f.ready() }, elapsed = { f.now }, delayMs = { f.delay(it) })
    }

    @Test
    fun anAppReadyBeforeTheFloorWaitsOnlyTheFloor() {
        // The measured case: composed and ready at ~0.9 s, so the splash owes the brand floor only.
        val stay = run(readyAtMs = 100)
        assertTrue("stay=$stay", stay >= SplashExit.BRAND_FLOOR_MS)
        assertTrue("stay=$stay", stay < SplashExit.BRAND_FLOOR_MS + 2 * SplashExit.TICK_MS)
    }

    @Test
    fun aSlowAppIsNotHeldAfterItBecomesReady() {
        val readyAt = 2_000L
        val stay = run(readyAtMs = readyAt)
        assertTrue("stay=$stay", stay >= readyAt)
        assertTrue("stay=$stay", stay < readyAt + 2 * SplashExit.TICK_MS)
        assertTrue("stay=$stay", stay < SplashExit.CAP_MS)
    }

    @Test
    fun aLoadThatNeverFinishesStopsAtTheCap() {
        val stay = run(readyAtMs = null)
        assertEquals(SplashExit.CAP_MS.toDouble(), stay.toDouble(), 2.0 * SplashExit.TICK_MS)
    }

    @Test
    fun theFloorIsShorterThanTheOldFixedBrandTime() {
        // 2.4 s brand time + 600 ms hold was the old shape; the floor must not reproduce it.
        assertTrue(SplashExit.BRAND_FLOOR_MS < 2_400L)
        assertTrue(SplashExit.CAP_MS <= 3_000L)
    }
}
