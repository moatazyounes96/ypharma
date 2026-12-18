package com.younes.pharmadex

import com.younes.pharmadex.data.IngredientKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientKeyTest {

    @Test
    fun saltAndHydrateDoNotSplitOneSubstance() {
        assertEquals(IngredientKey.of("Amoxicillin"), IngredientKey.of("Amoxicillin trihydrate"))
        assertEquals(IngredientKey.of("Azithromycin"), IngredientKey.of("Azithromycin dihydrate"))
        assertEquals(IngredientKey.of("Ciprofloxacin"), IngredientKey.of("ciprofloxacin HCl monohydrate"))
        assertEquals(IngredientKey.of("Metoclopramide hydrochloride"),
            IngredientKey.of("Metoclopramide hydrochloride monohydrate"))
    }

    @Test
    fun wordOrderOfTheCationDoesNotMatter() {
        assertEquals(IngredientKey.of("Sodium valproate"), IngredientKey.of("valproate Sodium"))
    }

    @Test
    fun differentCationsStayDifferent() {
        assertNotEquals(IngredientKey.of("Sodium chloride"), IngredientKey.of("Potassium chloride"))
        assertNotEquals(IngredientKey.of("Calcium carbonate"), IngredientKey.of("Calcium citrate"))
    }

    @Test
    fun aCombinationOnlyMatchesTheSameCombination() {
        // Both spellings the catalogue actually holds for amoxicillin/clavulanate rows.
        assertEquals(IngredientKey.of("Amoxicillin trihydrate + Clavulanic acid potassium clavulanate"),
            IngredientKey.of("Amoxicillin + Clavulanic acid potassium clavulanate"))
        // A combination never matches its own single ingredient, which is a different product.
        assertNotEquals(IngredientKey.of("Amoxicillin"), IngredientKey.of("Amoxicillin + Clavulanic acid"))
        assertNotEquals(IngredientKey.of("Amoxicillin"), IngredientKey.of("Amoxicillin + Clavulanic acid potassium clavulanate"))
    }

    @Test
    fun gradeWordsAreDropped() {
        assertEquals(IngredientKey.of("Paracetamol"), IngredientKey.of("Paracetamol microfined"))
        assertEquals(IngredientKey.of("Isoflurane"), IngredientKey.of("isoflurane NLT"))
    }

    @Test
    fun aLeadingCationIsNotTheSearchTerm() {
        // The catalogue holds both spellings; both have to search for the substance, not the cation.
        assertEquals("valproate", IngredientKey.lookupTerm("Sodium valproate"))
        assertEquals("valproate", IngredientKey.lookupTerm("valproate Sodium"))
        assertEquals(IngredientKey.of("Sodium valproate"), IngredientKey.of("valproate Sodium"))
        assertEquals("valproate", IngredientKey.lookupTerm("Sodium Valproate"))
    }

    @Test
    fun theLookupTermFindsTheSubstanceNotTheSalt() {
        assertEquals("amoxicillin", IngredientKey.lookupTerm("Amoxicillin trihydrate"))
        assertEquals("ciprofloxacin", IngredientKey.lookupTerm("ciprofloxacin HCl monohydrate"))
        assertEquals("", IngredientKey.lookupTerm(null))
        assertTrue(IngredientKey.lookupTerm("Vitamin C").isNotEmpty())
    }
}
