package com.younes.ypharma

import com.younes.ypharma.data.DoseValue
import com.younes.ypharma.data.sourceDoseFigure
import com.younes.ypharma.data.sourceDoseMethod
import com.younes.ypharma.data.sourceDosesByMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceDoseMethodsTest {
    @Test fun usesDistinctLoadedRowsNotStaleLinkCounts() {
        val product = SourceDoseMethodFixtures.product(false)
        assertEquals(23, product.rules.size)
        assertEquals(23, product.rules.map { it.doseId }.distinct().size)
        val methods = sourceDosesByMethod(product)
        assertEquals(mapOf("weight" to 2, "age" to 15, "fixed" to 3), methods.mapValues { it.value.size })
        assertEquals(setOf("YP-DOSE-02442", "YP-DOSE-02443", "YP-DOSE-02444"), methods.getValue("fixed").map { it.doseId }.toSet())
    }

    @Test fun aPlaceholderCannotBecomeAMethodOrAFigure() {
        val p = SourceDoseMethodFixtures.product(true)
        assertEquals(1, p.rules.size)
        assertTrue(p.shownRules.isEmpty())
        assertTrue(sourceDosesByMethod(p).isEmpty())
        assertNull(sourceDoseFigure(p.rules.single()))
    }

    @Test fun aPartialTypedDoseDoesNotOverrideTheSource() {
        val r = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "YP-DOSE-02446" }
        assertNull(sourceDoseFigure(r.copy(doseValue = DoseValue.Weight("18", "mg/kg/day", "kg"))))
        assertNull(sourceDoseFigure(r.copy(doseText = "9 to 18 mg", doseValue = DoseValue.Single("18", "mg"))))
        assertEquals("18 mg", sourceDoseFigure(r.copy(doseText = "18 mg", doseValue = DoseValue.Single("18", "mg"))))
        assertNull(sourceDoseMethod(r.copy(calcMethod = "bsa")))
    }
}
