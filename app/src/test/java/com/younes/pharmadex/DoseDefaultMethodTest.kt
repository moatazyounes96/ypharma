package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The default calculation method follows the product's own form (owner, 25 Dec 2026: "الافتراضي يتبع
 * شكل المنتج"). A tablet or a capsule opens on the pack's fixed doses, a syrup, drops or suspension
 * on its per-kilogram ones, and the pick is made only among the methods the medicine really has
 * rules for. Augmentin 1 g is the case he reported: a film-coated tablet whose screen opened on
 * weight while its fixed adult doses sat unused.
 */
class DoseDefaultMethodTest {

    /** Augmentin's own three slots: weight, renal and fixed all carry rules. */
    private val tabletSlots = listOf("weight", "renal", "fixed")

    /** A syrup's slots: per-kg and by-age, with a fixed dose as well. */
    private val syrupSlots = listOf("weight", "age", "fixed")

    @Test
    fun aTabletStartsOnFixed() {
        assertEquals("fixed", DoseEngine.defaultMethodForForm("Film-coated tablet", tabletSlots))
        assertEquals("fixed", DoseEngine.defaultMethodForForm("Tablet", tabletSlots))
        assertEquals("fixed", DoseEngine.defaultMethodForForm("Capsule", tabletSlots))
        assertEquals("fixed", DoseEngine.defaultMethodForForm("Extended-release capsule", tabletSlots))
    }

    @Test
    fun aTabletWithNoFixedRuleStartsOnWeight() {
        assertEquals("weight", DoseEngine.defaultMethodForForm("Tablet", listOf("weight", "renal")))
    }

    @Test
    fun aLiquidStartsOnWeight() {
        assertEquals("weight", DoseEngine.defaultMethodForForm("Syrup", syrupSlots))
        assertEquals("weight", DoseEngine.defaultMethodForForm("Suspension", syrupSlots))
        assertEquals("weight", DoseEngine.defaultMethodForForm("Drops", syrupSlots))
        assertEquals("weight", DoseEngine.defaultMethodForForm("Powder for oral suspension", syrupSlots))
        assertEquals("weight", DoseEngine.defaultMethodForForm("Viscous liquid", syrupSlots))
    }

    @Test
    fun aLiquidWithNoWeightRuleStartsOnFixed() {
        assertEquals("fixed", DoseEngine.defaultMethodForForm("Syrup", listOf("age", "fixed")))
    }

    @Test
    fun onlyTheMethodsTheMedicineHasAreEverChosen() {
        assertEquals("renal", DoseEngine.defaultMethodForForm("Tablet", listOf("renal")))
        assertEquals("age", DoseEngine.defaultMethodForForm("Syrup", listOf("age")))
        assertNull(DoseEngine.defaultMethodForForm("Tablet", emptyList()))
    }

    @Test
    fun solidFormsAreTabletsAndCapsules() {
        assertTrue(DoseEngine.isSolidDoseForm("Film-coated tablet"))
        assertTrue(DoseEngine.isSolidDoseForm("Chewable tablet"))
        assertTrue(DoseEngine.isSolidDoseForm("Orodispersible/dispersible tablet"))
        assertTrue(DoseEngine.isSolidDoseForm("Soft capsule"))
        assertTrue(DoseEngine.isSolidDoseForm("أقراص مغلفة"))
        assertTrue(DoseEngine.isSolidDoseForm("كبسولة"))
        assertFalse(DoseEngine.isSolidDoseForm("Syrup"))
        assertFalse(DoseEngine.isSolidDoseForm("شراب"))
        assertFalse(DoseEngine.isSolidDoseForm("Cream"))
        assertFalse(DoseEngine.isSolidDoseForm("Powder for injection/infusion"))
        assertFalse(DoseEngine.isSolidDoseForm(null))
        assertFalse(DoseEngine.isSolidDoseForm("   "))
    }
}
