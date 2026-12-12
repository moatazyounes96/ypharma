package com.younes.ypharma

import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * How a screenshot test decides the frame is ready.
 *
 * `waitForIdle()` is not a readiness signal: it waits for the Compose clock and the main looper to
 * go quiet, and a screen with any endless or long animation never goes quiet. That is what failed
 * 22 VisualReview tests in the 1.0.255 build (11 Dec 2026, one AppNotIdleException per 60-second
 * timeout) and what fails `tenotensDarkArabic` / `tenotensLightEnglish` intermittently: the same
 * commit passes and fails on different runners, and a slow runner only makes it likelier.
 *
 * So the clock stops first. With `autoAdvance = false` the frame is driven by hand: advance a bounded
 * amount so the entry animations land, and the idle wait then has nothing left to wait for. Nothing
 * here can hang, and a screen that needs longer gets a bigger number, never an open-ended wait.
 *
 * Only the wait that gates a capture uses this. The clock is handed back on the way out, because a
 * test that carries on after its frame (a tap, a waitUntil on the next screen) needs time to move
 * again - replacing every idle wait in the suite froze the clock under those tests and failed nine
 * of them.
 */
internal fun ComposeContentTestRule.settleForShot(animationMillis: Long = 800) {
    val old = mainClock.autoAdvance
    mainClock.autoAdvance = false
    try {
        mainClock.advanceTimeBy(animationMillis)
        if (System.getProperty("boundedCapture") != "true") waitForIdle() else drainShotLooper()
    } finally {
        mainClock.autoAdvance = old
    }
}
