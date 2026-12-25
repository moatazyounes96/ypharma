package com.younes.pharmadex

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The two-press exit. His report, 25 Dec 2026: the prompt came back a second time instead of the app
 * closing. This pins the state machine so the window cannot silently stop working again.
 */
class DoubleBackExitTest {

    @Test
    fun `the first press arms and does not exit`() {
        val gate = DoubleBackExit()
        assertFalse(gate.onRootBack(1_000))
        assertTrue(gate.isArmed(1_000))
    }

    @Test
    fun `a second press inside the window exits`() {
        val gate = DoubleBackExit()
        assertFalse(gate.onRootBack(1_000))
        assertTrue(gate.onRootBack(2_000))
    }

    @Test
    fun `a press after the window only re-arms`() {
        val gate = DoubleBackExit()
        assertFalse(gate.onRootBack(1_000))
        assertFalse("past 2.5 s the window has expired", gate.onRootBack(1_000 + 2_501))
        assertTrue("that press armed a new window", gate.isArmed(1_000 + 2_501))
        assertTrue(gate.onRootBack(1_000 + 3_000))
    }

    @Test
    fun `exiting clears the arm so the next run starts from the prompt`() {
        val gate = DoubleBackExit()
        gate.onRootBack(0)
        assertTrue(gate.onRootBack(10))
        assertFalse(gate.isArmed(10))
        assertFalse("a fresh press after exiting arms again", gate.onRootBack(20))
    }
}
