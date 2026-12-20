package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.leafletHeading
import com.younes.pharmadex.ui.screens2.leafletMarker
import com.younes.pharmadex.ui.screens2.leafletSourceLines
import com.younes.pharmadex.ui.screens2.stripLeafletTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The leaflet body splits at the record's own numbering and keeps the number it writes. */
class LeafletItemsTest {

    @Test fun inlineNumberingSplitsIntoOneItemPerLine() {
        val src = "1. علاج داء المبيضات الغازي لدى البالغين - 2. علاج داء المبيضات المزمن - 3. الوقاية في مرضى نقص العدلات"
        val items = leafletSourceLines(src)
        assertEquals(3, items.size)
        assertEquals("1. علاج داء المبيضات الغازي لدى البالغين", items[0])
        assertEquals("2. علاج داء المبيضات المزمن", items[1])
        assertEquals("3. الوقاية في مرضى نقص العدلات", items[2])
    }

    @Test fun separatorDashIsGoneFromEveryItem() {
        val items = leafletSourceLines("1. first - 2. second - 3. third")
        assertEquals(listOf("1. first", "2. second", "3. third"), items)
        items.forEach { assertEquals(false, it.contains(" - ")) }
    }

    @Test fun arabicDigitsAreKeptAsTheRecordWritesThem() {
        val items = leafletSourceLines("١. أولاً - ٢. ثانياً")
        assertEquals(listOf("١. أولاً", "٢. ثانياً"), items)
        assertEquals("١.", leafletMarker(items[0]))
    }

    @Test fun aNumberThatDoesNotContinueTheRunStaysInItsSentence() {
        val items = leafletSourceLines("1. take 2. 3 times a day")
        assertEquals(1, items.size)
    }

    @Test fun aMeasurementIsNotAMarker() {
        assertNull(leafletMarker("2.5 mg every 8 hours"))
        assertNull(leafletMarker("1,000 mg a day"))
        assertEquals("1.", leafletMarker("1. a real item"))
        assertEquals("2-", leafletMarker("2- a dash item"))
    }

    @Test fun unnumberedTextStaysOneItemAndKeepsItsBullets() {
        val items = leafletSourceLines("Keep away from light.\nStore below 25 C.")
        assertEquals(2, items.size)
        assertNull(leafletMarker(items[0]))
    }

    @Test fun aHeaderTagBecomesTheHeadingTextAndIsNeverPrinted() {
        assertEquals("يُستخدم فولتارين في:", leafletHeading("[H] يُستخدم فولتارين في:"))
        assertEquals("How to use", leafletHeading("[H] How to use"))
        assertNull(leafletHeading("يُستخدم فولتارين في:"))
        assertEquals("plain line", stripLeafletTags("[H] plain line"))
    }

    @Test fun bracketedAbbreviationsAreRealTextAndStay() {
        assertEquals("العلاج قصير المدى (RA) والتهاب المفاصل (OA)", stripLeafletTags("العلاج قصير المدى (RA) والتهاب المفاصل (OA)"))
        assertNull(leafletHeading("العلاج قصير المدى (RA)"))
        assertEquals("(RA) في بداية السطر", stripLeafletTags("(RA) في بداية السطر"))
    }

    @Test fun otherLeadingTagsAreStrippedAsMarkup() {
        assertEquals("text after a tag", stripLeafletTags("[B] text after a tag"))
        assertEquals("نص بعد وسم", stripLeafletTags("[2] نص بعد وسم"))
    }

    @Test fun catalogueQualityNotesAreStrippedAndNeverShown() {
        assertEquals("نص النشرة", stripLeafletTags("[Fragment] نص النشرة"))
        assertEquals("leaflet text", stripLeafletTags("[جزء ناقص] leaflet text"))
        assertNull(leafletHeading("[Fragment] نص النشرة"))
    }
}
