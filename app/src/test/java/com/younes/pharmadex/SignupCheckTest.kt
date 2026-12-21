package com.younes.pharmadex

import com.younes.pharmadex.data.SignupCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The password confirmation, which blocked every new account on 1.0.45: the form answered "The two
 * passwords don't match" with both fields looking identical.
 *
 * Two tests are the contract he asked for - the same string twice passes, two different strings
 * fail - and the rest cover the characters a keyboard adds that a masked field never shows, because
 * that is what made the two entries differ while the boxes looked the same.
 */
class SignupCheckTest {

    @Test
    fun theSameStringTypedTwicePasses() {
        assertTrue(SignupCheck.matches("Panadol2026!", "Panadol2026!"))
    }

    @Test
    fun twoDifferentStringsFail() {
        assertFalse(SignupCheck.matches("Panadol2026!", "Panadol2026?"))
        assertFalse(SignupCheck.matches("Panadol2026!", "panadol2026!"))
        assertFalse(SignupCheck.matches("Panadol2026!", "Panadol2026"))
        assertFalse(SignupCheck.matches("Panadol2026!", ""))
    }

    @Test
    fun aTrailingSpaceFromTheKeyboardIsNotAMismatch() {
        assertTrue(SignupCheck.matches("Panadol2026! ", "Panadol2026!"))
        assertTrue(SignupCheck.matches("Panadol2026!", "Panadol2026!  "))
    }

    @Test
    fun aLineBreakOrTabIsNotAMismatch() {
        assertTrue(SignupCheck.matches("Panadol2026!\n", "Panadol2026!"))
        assertTrue(SignupCheck.matches("Panadol2026!\t", "Panadol2026!"))
    }

    @Test
    fun anInvisibleBidiOrZeroWidthCharacterIsNotAMismatch() {
        assertTrue(SignupCheck.matches("Panadol\u200F2026!", "Panadol2026!"))
        assertTrue(SignupCheck.matches("Panadol\u200B2026!", "Panadol2026!"))
        assertTrue(SignupCheck.matches("\uFEFFPanadol2026!", "Panadol2026!"))
    }

    @Test
    fun aSpaceInsideThePasswordIsStillPartOfIt() {
        assertFalse(SignupCheck.matches("Panadol 2026!", "Panadol2026!"))
    }

    @Test
    fun thePasswordSentKeepsEverythingThePersonTypedButTheInvisible() {
        assertEquals("Panadol2026!", SignupCheck.passwordToSend("Panadol2026!\n"))
        assertEquals("Panadol2026!", SignupCheck.passwordToSend("Panadol\u200B2026!"))
        // A deliberate space is the person's choice and is not trimmed away behind their back.
        assertEquals(" Panadol 2026! ", SignupCheck.passwordToSend(" Panadol 2026! "))
    }
}
