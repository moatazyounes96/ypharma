package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.FuzzyNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's tolerance rule (28 Dec 2026), measured on the real catalogue before it was written
 * here: a missing, extra, swapped or transposed letter is one error, an adjacent Arabic keyboard
 * key is half an error, and Arabic spelling variants are not errors at all.
 */
class FuzzyNamesTest {

    @Test
    fun `one error of every kind still finds the name`() {
        assertTrue("missing letter", FuzzyNames.matches("augmetin", "Augmentin"))
        assertTrue("extra letter", FuzzyNames.matches("augmenttin", "Augmentin"))
        assertTrue("swapped letter", FuzzyNames.matches("augmentim", "Augmentin"))
        assertTrue("transposed pair", FuzzyNames.matches("augmetnin", "Augmentin"))
    }

    @Test
    fun `arabic variants are the same name`() {
        assertTrue(FuzzyNames.matches("أوجمنتين", "اوجمنتين"))
        assertTrue(FuzzyNames.matches("باراستامول", "باراسيتامول"))
        assertTrue(FuzzyNames.matches("باراسيتاموول", "باراسيتامول"))
        assertEquals(FuzzyNames.fold("الباراسيتامول"), FuzzyNames.fold("باراسيتامول"))
        assertEquals(FuzzyNames.fold("دوكسى"), FuzzyNames.fold("دوكسي"))
    }

    @Test
    fun `a neighbouring key costs half an error`() {
        // ق and ف sit next to each other on the Arabic keyboard, so the typo is half an error.
        assertEquals(0.5, FuzzyNames.distance("فم", "قم"), 0.001)
        // A letter from another row is a whole error, and still inside the allowance.
        assertEquals(1.0, FuzzyNames.distance("باراسيتاموق", "باراسيتامول"), 0.001)
        assertTrue(FuzzyNames.matches("باراسيتاموق", "باراسيتامول"))
    }

    @Test
    fun `the allowance grows with the word`() {
        assertEquals(2.0, FuzzyNames.allowance("augmetin"), 0.001)
        assertEquals(3.0, FuzzyNames.allowance("باراسيتامول"), 0.001)
        assertTrue("two errors in a long word", FuzzyNames.matches("باراستاموول", "باراسيتامول"))
        assertTrue("three errors in a long word", FuzzyNames.matches("بارسداموول", "باراسيتامول"))
    }

    @Test
    fun `a different medicine is not a match`() {
        assertTrue(!FuzzyNames.matches("augmetin", "Cataflam"))
        assertTrue(!FuzzyNames.matches("باراسيتامول", "اموكسيسيلين"))
    }

    @Test
    fun `suggestions come back best first and never empty when something is close`() {
        val pool = listOf(
            "Augmentin" to 17,
            "Augmacillin" to 5,
            "Augram" to 12,
            "Ketofan" to 14,
        )
        assertEquals("Augmentin", FuzzyNames.suggest("augmetin", pool).first())
        val close = FuzzyNames.suggest("augmetin", pool)
        assertTrue(close.size in 1..6)
        assertTrue(close.contains("Augmentin"))
    }
}
