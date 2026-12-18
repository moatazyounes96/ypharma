package com.younes.ypharma

import com.younes.ypharma.data.InteractionPartner
import com.younes.ypharma.ui.screens2.partnerName
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * His IMG_2649: the sheet named the grade and the mechanism and left the drug's name blank, because
 * the English screen printed the English name with no fallback and that row has none.
 */
class PartnerNameFallbackTest {

    private fun partner(nameEn: String = "", nameAr: String? = null, code: String? = null) =
        InteractionPartner(
            ingredientId = "YP-ING-00001",
            nameEn = nameEn,
            nameAr = nameAr,
            code = code,
            severity = "Major",
            mechanism = null,
            management = null,
            citation = null,
            sourceName = "DDInter 2.0",
            sourceUrl = null,
            evidenceLevel = null,
            provenance = null,
            lowEvidence = false,
            classWarnings = emptyList(),
            withinProduct = false,
        )

    @Test
    fun theScreensOwnLanguageWins() {
        assertEquals("Ibuprofen", partnerName(partner("Ibuprofen", "إيبوبروفين"), false))
        assertEquals("إيبوبروفين", partnerName(partner("Ibuprofen", "إيبوبروفين"), true))
    }

    @Test
    fun aMissingEnglishNameFallsBackToTheOtherLanguage() {
        // The blank line he saw: English screen, no English name, an Arabic one present.
        assertEquals("إيبوبروفين", partnerName(partner("", "إيبوبروفين"), false))
    }

    @Test
    fun aRowWithNeitherNameFallsBackToTheFilesCode() {
        assertEquals("YP-ING-00001", partnerName(partner("", null, "YP-ING-00001"), false))
    }

    @Test
    fun aRowWithNothingSaysSoInsteadOfLookingEmpty() {
        assertEquals(
            "The file does not name this substance",
            partnerName(partner("", null, null), false),
        )
        assertEquals(
            "الملف لا يذكر اسم هذه المادة",
            partnerName(partner("", null, null), true),
        )
    }
}
