package com.younes.pharmadex

import com.younes.pharmadex.data.DoseGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The dose gate's one-way latch, exactly as the owner described it on 13 December 2026: a lock
 * propagates offline, an unlock is a lease the server has to keep renewing, and winding the phone's
 * clock back does not extend it.
 *
 * Each test is one of his sentences, because the rules are his, not an engineering preference.
 */
class DoseGateTest {

    private val day = 24L * 60 * 60 * 1000
    private val t0 = 1_800_000_000_000L          // an arbitrary wall-clock instant

    @Test
    fun aServerLockKeepsTheCalculatorClosedWithNoNetwork() {
        val store = DoseGate.MemoryStore()
        DoseGate.applyServerStatus(store, "approved", t0)
        assertTrue(DoseGate.isOpen(store, t0 + day))
        // The server then says locked. No further call happens, as if the phone went offline.
        DoseGate.applyServerStatus(store, "locked", t0 + 2 * day)
        assertFalse(DoseGate.isOpen(store, t0 + 2 * day + 1000))
        assertFalse(DoseGate.isOpen(store, t0 + 30 * day))
    }

    @Test
    fun anUnlockIsALeaseThatExpiresWithoutReconfirmation() {
        val store = DoseGate.MemoryStore()
        DoseGate.applyServerStatus(store, "approved", t0)
        assertTrue("inside the week", DoseGate.isOpen(store, t0 + 6 * day))
        assertFalse("a week without the server closes it", DoseGate.isOpen(store, t0 + 8 * day))
    }

    @Test
    fun reconfirmingRenewsTheLease() {
        val store = DoseGate.MemoryStore()
        DoseGate.applyServerStatus(store, "approved", t0)
        DoseGate.applyServerStatus(store, "approved", t0 + 5 * day)
        assertTrue("renewed, so still open past the first week", DoseGate.isOpen(store, t0 + 11 * day))
    }

    @Test
    fun rollingTheClockBackDoesNotExtendAnExpiredLease() {
        val store = DoseGate.MemoryStore()
        DoseGate.applyServerStatus(store, "approved", t0)
        // The lease expires while the app is used normally, which advances the highest clock seen.
        assertFalse(DoseGate.isOpen(store, t0 + 8 * day))
        // Now the clock is wound back to just after the confirmation, the obvious way to get the week
        // back. It must not work.
        assertFalse(DoseGate.isOpen(store, t0 + day))
    }

    @Test
    fun aClockAheadOfTheConfirmationDoesNotOpenTheCalculator() {
        val store = DoseGate.MemoryStore()
        // Nothing has ever been confirmed: a phone whose clock is far ahead still reads as closed.
        assertFalse(DoseGate.isOpen(store, t0 + 365 * day))
    }

    @Test
    fun anUnknownStatusReadsAsClosed() {
        val store = DoseGate.MemoryStore()
        assertFalse(DoseGate.isOpen(store, t0))
        DoseGate.applyServerStatus(store, "not_approved", t0)
        assertFalse(DoseGate.isOpen(store, t0 + 1000))
    }

    @Test
    fun theRemainingLeaseIsReportedForACardThatWantsToSaySo() {
        val store = DoseGate.MemoryStore()
        DoseGate.applyServerStatus(store, "approved", t0)
        assertEquals(6 * day, DoseGate.remainingMillis(store, t0 + day))
        assertEquals(0L, DoseGate.remainingMillis(store, t0 + 9 * day))
    }
}
