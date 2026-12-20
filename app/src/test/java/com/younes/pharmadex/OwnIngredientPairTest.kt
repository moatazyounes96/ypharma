package com.younes.pharmadex

import com.younes.pharmadex.data.InteractionSubstance
import com.younes.pharmadex.data.isOwnIngredientPair
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A fixed combination carries both of its substances, and the pair file records the pair between
 * them because it is keyed by ingredient. A two-ingredient product must therefore not be warned
 * against itself: both sides of that pair are its own substances.
 *
 * The shape below is a real one - paracetamol with caffeine is a combination product, and the pair
 * exists in the pack. What this pins is the rule that decides it, which is the same rule the profile
 * builder applies to every pair before the counts are built.
 */
class OwnIngredientPairTest {

    private val paracetamol = InteractionSubstance(
        ingredientId = "PD-ING-0001", nameEn = "Paracetamol", nameAr = "باراسيتامول",
        code = "PD-ING-0001", covered = true, checkedNone = false,
    )
    private val caffeine = InteractionSubstance(
        ingredientId = "PD-ING-0002", nameEn = "Caffeine", nameAr = "كافيين",
        code = "PD-ING-0002", covered = true, checkedNone = false,
    )
    private val own = listOf(paracetamol, caffeine)

    @Test
    fun thePairBetweenTheProductsOwnIngredientsIsSuppressed() {
        // Caffeine is the partner on the paracetamol side of the pair, and vice versa.
        assertTrue(isOwnIngredientPair("PD-ING-0002", "Caffeine", own))
        assertTrue(isOwnIngredientPair("PD-ING-0001", "Paracetamol", own))
    }

    @Test
    fun aPairWithAForeignSubstanceIsKept() {
        assertFalse(isOwnIngredientPair("PD-ING-0777", "Warfarin", own))
    }

    @Test
    fun anUncodedPartnerIsStillMatchedByName() {
        assertTrue(isOwnIngredientPair(null, " caffeine ", own))
        assertTrue(isOwnIngredientPair("", "Caffeine", own))
    }

    @Test
    fun aPartnerWithNeitherCodeNorNameIsKept() {
        // Unknown is not the same as own: a row the file cannot name is not evidence of a self-pair.
        assertFalse(isOwnIngredientPair(null, null, own))
        assertFalse(isOwnIngredientPair("", "  ", own))
    }
}
