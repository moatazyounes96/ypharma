package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.resultMetaLine
import com.younes.pharmadex.ui.screens2.singlePackSize
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * His IMG_2651: the "Paraffin Gauze Dressing" card had no second line while its neighbours had one,
 * and a card whose fields were partly empty left a gap where the missing one belonged.
 */
class ResultMetaLineTest {

    @Test
    fun allFourKnownReadInOneLine() {
        // His final word on 23 Dec 2026: exactly pack size | dosage form | route | company.
        assertEquals(
            "110 ml | Lotion | Oral | Laboratoires Gilbert",
            resultMetaLine("Lotion", "Oral", "110 ml", "Laboratoires Gilbert"),
        )
    }

    @Test
    fun aRowWithoutARouteReadsWithoutAGap() {
        assertEquals(
            "110 ml | Lotion | Laboratoires Gilbert",
            resultMetaLine("Lotion", null, "110 ml", "Laboratoires Gilbert"),
        )
    }

    @Test
    fun thePackSizeIsTheFinalOneOnly() {
        assertEquals("80 ml", singlePackSize("5 ml; 80 ml"))
        assertEquals("14 tab", singlePackSize("1 g; 14 tab"))
        assertEquals("10 tablets", singlePackSize("10 tablets"))
        assertEquals("70 ml", singlePackSize("5 ml؛ 70 ml"))
        assertEquals(null, singlePackSize("  "))
    }

    @Test
    fun theAugmentinSyrupLineHasFourSlots() {
        // IMG_2810: "5 ml; 80 ml | Powder for oral suspension | Oral | GSK" becomes this.
        assertEquals(
            "80 ml | Powder for oral suspension | Oral | GSK",
            resultMetaLine("Powder for oral suspension", "Oral", singlePackSize("5 ml; 80 ml"), "GSK"),
        )
        assertEquals(
            "10 tablets | Tablet | Oral | GSK",
            resultMetaLine("Tablet", "Oral", singlePackSize("10 tablets"), "GSK"),
        )
    }

    @Test
    fun aMissingFormLeavesNoGap() {
        // The defect: an empty form used to leave "· 110 ml · Gilbert" with a leading separator.
        assertEquals("110 ml | Gilbert", resultMetaLine("", null, "110 ml", "Gilbert"))
        assertEquals("110 ml | Gilbert", resultMetaLine(null, null, "110 ml", "Gilbert"))
    }

    @Test
    fun theCompanyAloneIsStillPrinted() {
        assertEquals("GSK", resultMetaLine(null, " ", " ", "GSK"))
    }

    @Test
    fun nothingKnownMeansNoLineAtAll() {
        assertEquals("", resultMetaLine(null, null, null, null))
        assertEquals("", resultMetaLine("", "", "", ""))
        assertEquals("", resultMetaLine("—", "-", "null", "null"))
    }
}
