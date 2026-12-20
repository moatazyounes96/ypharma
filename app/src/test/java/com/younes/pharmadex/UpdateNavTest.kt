package com.younes.pharmadex

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A notification tap has to reach the updates page from wherever the person is.
 *
 * The tap was ignored whenever the More tab was open, because that route was excluded from the move.
 * Nothing happened at all: no navigation, no message. The 1.0.1313 update notification was reported as
 * "nothing happens" while the cause was partly this (owner, 18 Dec 2026).
 */
class UpdateNavTest {

    @Test
    fun everyOrdinaryScreenMoves() {
        listOf("home", "more", "saved", "offers", "community", "support", "dose_calc", "dose", "reminders").forEach {
            assertTrue("$it should accept an update tap", updateNavAllowed(it))
        }
    }

    @Test
    fun moreIsNoLongerAnException() {
        assertTrue(updateNavAllowed("more"))
    }

    @Test
    fun beforeTheAppIsUpNothingNavigates() {
        assertFalse(updateNavAllowed("splash"))
        assertFalse(updateNavAllowed("login"))
        assertFalse(updateNavAllowed(null))
    }

    @Test
    fun theUpdatesPageDoesNotStackOnItself() {
        assertFalse(updateNavAllowed("updates"))
        assertFalse(updateNavAllowed("updates?setup={setup}"))
    }
}
