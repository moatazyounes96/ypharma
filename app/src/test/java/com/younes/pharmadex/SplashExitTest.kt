package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.SplashExit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The real splash gate on a fake clock, including failure and timeout. */
class SplashExitTest {
    private data class Result(val displayedMs: Long, val brandAtMs: List<Long>, val readyAtMs: List<Long>)

    private fun run(completeAtMs: Long?, succeeds: Boolean = true): Result = runBlocking {
        var now = 0L
        val readyAt = mutableListOf<Long>()
        val brandAt = mutableListOf<Long>()
        fun finished() = completeAtMs != null && now >= completeAtMs
        val displayed = SplashExit.waitForApp(
            ready = { succeeds && finished() },
            loadFinished = ::finished,
            elapsed = { now },
            delayMs = { now += it },
            onAppReady = { readyAt.add(it) },
            onMinimumShown = { brandAt.add(now) },
        )
        Result(displayed, brandAt, readyAt)
    }

    @Test fun fastLoadStillShowsFourSeconds() {
        val r = run(completeAtMs = 900)
        assertEquals(SplashExit.DISPLAY_MS, r.displayedMs)
        assertEquals(listOf(SplashExit.DISPLAY_MS), r.brandAtMs)
        assertTrue(r.readyAtMs.single() in 900L..(900L + SplashExit.TICK_MS))
    }

    @Test fun slowLoadExtendsSplashUntilReady() {
        val r = run(completeAtMs = 6_500)
        assertTrue(r.displayedMs in 6_500L..(6_500L + SplashExit.TICK_MS))
        assertEquals(listOf(SplashExit.DISPLAY_MS), r.brandAtMs)
        assertEquals(listOf(r.displayedMs), r.readyAtMs)
    }

    @Test fun failureDoesNotWaitForReadyOrTheDeadline() {
        val early = run(completeAtMs = 900, succeeds = false)
        val late = run(completeAtMs = 5_000, succeeds = false)
        assertEquals(SplashExit.DISPLAY_MS, early.displayedMs)
        assertTrue(late.displayedMs in 5_000L..(5_000L + SplashExit.TICK_MS))
        assertEquals(emptyList<Long>(), early.readyAtMs)
        assertEquals(emptyList<Long>(), late.readyAtMs)
    }

    @Test fun unfinishedOrOverDeadlineEndsAtSevenSeconds() {
        for (time in listOf(null, 9_000L)) {
            val r = run(completeAtMs = time)
            assertEquals(7_000L, r.displayedMs)
            assertEquals(listOf(SplashExit.DISPLAY_MS), r.brandAtMs)
            assertEquals(emptyList<Long>(), r.readyAtMs)
        }
    }
}
