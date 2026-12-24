package com.younes.pharmadex

import com.younes.pharmadex.data.LocalDetail
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The owner's rule of 24 Dec 2026: a product that has something to compare on must never be called
 * "no active ingredient and no classification code", and a read that failed is not a fact about the
 * product. The reference product is the one in his screenshot: Augmentin PD-MED-01034, atc J01CR02,
 * two linked substances (Amoxicillin, Clavulanic acid).
 */
class AlternativeBasisTest {

    @Test
    fun aProductWithBothReadsAsHavingABasis() {
        val b = LocalDetail.AltBasis(readable = true, atcCode = "J01CR02", ingredientCount = 2)
        assertTrue(b.hasAtc)
        assertTrue(b.hasIngredient)
        assertTrue(b.hasAny)
    }

    @Test
    fun aProductWithOnlyIngredientsStillHasABasis() {
        val b = LocalDetail.AltBasis(readable = true, atcCode = null, ingredientCount = 2)
        assertFalse(b.hasAtc)
        assertTrue(b.hasIngredient)
        assertTrue("ingredients alone are a basis to compare on", b.hasAny)
    }

    @Test
    fun aFailedReadIsNotAnEmptyProduct() {
        val b = LocalDetail.AltBasis(readable = false, atcCode = null, ingredientCount = 0)
        assertFalse("nothing may be claimed about a product we could not read", b.readable)
        assertFalse(b.hasAny)
    }
}
