package com.younes.pharmadex.ui.screens2

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The salt-equivalent rule, pinned to evidence.
 *
 * The rule drops a strength token that is the salt form of the token before it. It used to fire on a
 * ratio alone (1.03 to 1.25 in the same unit), which cannot tell a base-and-salt pair from two
 * genuinely different amounts sitting next to each other. It now fires only when the product's own
 * composition or leaflet wording states the relationship. These cases are the ones that decided it.
 */
class SaltEquivalentRuleTest {

    /** The Augmentin 156 mg/5 ml row, where the leaflet spells the pair out. */
    @Test
    fun saltTokenIsDroppedWhenTheLeafletStatesIt() {
        val doses = listOf("156 mg/5 ml", "5 ml", "125 mg", "143.49 mg")
        val evidence = "Augmentin 156 mg/5 ml: when reconstituted, each 5 ml contains amoxicillin " +
            "125 mg (as amoxicillin trihydrate 143.49 mg) + clavulanic acid 31.25 mg " +
            "(as potassium clavulanate 37.23 mg)."
        assertEquals(
            listOf("156 mg/5 ml", "5 ml", "125 mg"),
            dropSaltEquivalents(doses, evidence),
        )
    }

    /** Two genuinely different amounts in the same unit, and no sentence that links them. */
    @Test
    fun twoDistinctSameUnitAmountsBothSurvive() {
        val doses = listOf("10 mg", "12.5 mg")
        val evidence = "Each tablet contains 10 mg of substance A and 12.5 mg of substance B."
        assertEquals(doses, dropSaltEquivalents(doses, evidence))
    }

    /** Two different ingredients whose amounts happen to sit inside the ratio band. */
    @Test
    fun twoIngredientsInsideTheRatioBandBothSurvive() {
        val doses = listOf("Lactoferrin 100 mg", "Vit C 110 mg")
        val evidence = "Each sachet contains lactoferrin 100 mg and vitamin C 110 mg."
        assertEquals(doses, dropSaltEquivalents(doses, evidence))
    }

    /** No wording at all: nothing is dropped, because nothing can be proven. */
    @Test
    fun nothingIsDroppedWithoutEvidence() {
        val doses = listOf("125 mg", "143.49 mg")
        assertEquals(doses, dropSaltEquivalents(doses, null))
        assertEquals(doses, dropSaltEquivalents(doses, ""))
    }

    /** The Arabic wording counts as the statement, not only the English. */
    @Test
    fun arabicWordingStatesItToo() {
        val doses = listOf("125 mg", "143.49 mg")
        val evidence = "يحتوي كل 5 مل على أموكسيسيلين 125 مجم (في صورة أموكسيسيلين ثلاثي الهيدرات 143.49 مجم)."
        assertEquals(listOf("125 mg"), dropSaltEquivalents(doses, evidence))
    }

    /** A bare volume is the pack size, not a strength, whether or not there is evidence. */
    @Test
    fun bareVolumeIsNotAStrength() {
        assertEquals(listOf("156 mg/5 ml", "125 mg"), dropBareVolumes(listOf("156 mg/5 ml", "5 ml", "125 mg")))
        assertEquals(listOf("156 mg/5 ml"), dropBareVolumes(listOf("156 mg/5 ml", "80 مل")))
    }
}
