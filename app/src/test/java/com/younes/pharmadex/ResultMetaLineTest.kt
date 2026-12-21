package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.resultMetaLine
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * His IMG_2651: the "Paraffin Gauze Dressing" card had no second line while its neighbours had one,
 * and a card whose fields were partly empty left a gap where the missing one belonged.
 */
class ResultMetaLineTest {

    @Test
    fun allFourKnownReadInOneLine() {
        // The route sits between the form and the pack, because the line is drawn on one line and
        // truncates from its end: form and route are the two that must always survive.
        assertEquals(
            "110 ml | Lotion | Oral | Laboratoires Gilbert",
            resultMetaLine("Lotion", "Oral", "110 ml", "Laboratoires Gilbert"),
        )
    }

    @Test
    fun aRowWithoutARouteReadsAsBefore() {
        assertEquals(
            "110 ml | Lotion | Laboratoires Gilbert",
            resultMetaLine("Lotion", null, "110 ml", "Laboratoires Gilbert"),
        )
    }

    @Test
    fun theRouteIsKeptWhenThePackIsDroppedFirst() {
        assertEquals("Lotion | Oral", resultMetaLine("Lotion", "Oral", null, null))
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
