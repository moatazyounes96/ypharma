package com.younes.pharmadex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The acceptance table's conversion rows (his spec, 25 Dec 2026): whole tablets, millilitres to 0.1,
 * rounding that never crosses a cap, no forced "one tablet", and no number at all when the product's
 * strength cannot carry the dose.
 */
class DoseConversionTest {

    @Test
    fun `zero point two of a tablet is never shown as one tablet`() {
        val r = DoseConversion.convert(mg = 100.0, unitStrengthMg = 500.0, concentrationMgPerMl = null, isSolid = true)
        assertTrue("got $r", r is DoseConversion.Result.StrengthDoesNotFit)
    }

    @Test
    fun `one point six tablets under a one point five tablet cap does not become two`() {
        val r = DoseConversion.convert(
            mg = 800.0, unitStrengthMg = 500.0, concentrationMgPerMl = null, isSolid = true, capMg = 750.0,
        )
        assertEquals(DoseConversion.Result.Amount(mg = 800.0, count = 1), r)
    }

    @Test
    fun `a product with no strength gives milligrams only`() {
        val r = DoseConversion.convert(mg = 250.0, unitStrengthMg = null, concentrationMgPerMl = null, isSolid = true)
        assertEquals(DoseConversion.Result.MilligramsOnly(250.0), r)
    }

    @Test
    fun `a liquid is millilitres to one decimal`() {
        val r = DoseConversion.convert(
            mg = 150.0, unitStrengthMg = null, concentrationMgPerMl = 120.0, isSolid = false,
        )
        assertEquals(DoseConversion.Result.Amount(mg = 150.0, ml = 1.3), r)
    }

    @Test
    fun `a whole number of tablets stays whole`() {
        val r = DoseConversion.convert(mg = 1000.0, unitStrengthMg = 500.0, concentrationMgPerMl = null, isSolid = true)
        assertEquals(DoseConversion.Result.Amount(mg = 1000.0, count = 2), r)
    }
}
