package com.younes.pharmadex

import com.younes.pharmadex.data.InteractionPartner
import com.younes.pharmadex.ui.screens2.partnerName
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * His IMG_2649: the sheet named the grade and the mechanism and left the drug's name blank, because
 * the English screen printed the English name with no fallback and that row has none.
 */
class PartnerNameFallbackTest {

    private fun partner(nameEn: String = "", nameAr: String? = null, code: String? = null) =
        InteractionPartner(
            ingredientId = "PD-ING-00001",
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

            lowEvidence = false,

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
        assertEquals(
            "Not named in the source · PD-ING-00001",
            partnerName(partner("", null, "PD-ING-00001"), false),
        )
    }

    @Test
    fun anEmDashIsNotANameSoTheOtherLanguageIsUsed() {
        // 4,415 of the pack's partner rows store "—" in name_en; 4,081 of them carry a real name_ar.
        assertEquals("5-هيدروكسي تريبتوفان", partnerName(partner("—", "5-هيدروكسي تريبتوفان"), false))
        assertEquals("5-هيدروكسي تريبتوفان", partnerName(partner("—", "5-هيدروكسي تريبتوفان"), true))
    }

    @Test
    fun everyDashShapeCountsAsNoName() {
        listOf("—", "–", "-", "_", "...", " ").forEach { dash ->
            assertEquals(
                "a dash ($dash) must not print as a name",
                "Not named in the source · PD-ING-00001",
                partnerName(partner(dash, dash, "PD-ING-00001"), false),
            )
        }
    }

    @Test
    fun theGenuinelyNamelessRowsSayTheyAreNotNamedInTheSource() {
        // 334 substances have no name in either language: external, not in his registry at all.
        assertEquals(
            "Not named in the source · PD-EXT-0002",
            partnerName(partner("—", "—", "PD-EXT-0002"), false),
        )
        assertEquals(
            "مادة غير مسمّاة في المصدر · PD-EXT-0002",
            partnerName(partner("—", "—", "PD-EXT-0002"), true),
        )
    }

    @Test
    fun aRowWithNothingSaysSoInsteadOfLookingEmpty() {
        assertEquals("Not named in the source", partnerName(partner("", null, null), false))
        assertEquals("مادة غير مسمّاة في المصدر", partnerName(partner("", null, null), true))
    }
}
