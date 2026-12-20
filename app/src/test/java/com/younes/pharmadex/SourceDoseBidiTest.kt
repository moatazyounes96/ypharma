package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.sourceDoseCellDisplay
import com.younes.pharmadex.ui.screens2.sourceDoseMetadata
import com.younes.pharmadex.ui.screens2.sourceDoseRtlLabel
import com.younes.pharmadex.ui.screens2.sourceDoseUnbrokenUnits
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceDoseBidiTest {
    @Test fun preservesCompleteLatinTermsAndSurroundingPunctuation() {
        assertEquals("مكملات الفيتامينات/المعادن \u2066(RDA/AI)\u2069، حسب الحالة.",
            sourceDoseRtlLabel("مكملات الفيتامينات/المعادن (RDA/AI)، حسب الحالة.", true))
        assertEquals("الجرعة إذا كان \u2066CrCl <30 mL/min\u2069، ثم راقب.",
            sourceDoseRtlLabel("الجرعة إذا كان CrCl <30 mL/min، ثم راقب.", true))
        assertEquals("جرعة \u20665 mg/kg/day\u2069 كل 4 إلى 6 ساعات",
            sourceDoseRtlLabel("جرعة 5 mg/kg/day كل 4 إلى 6 ساعات", true))
    }

    @Test fun metadataDoesNotMergeLatinFieldsAndEnglishRemainsVerbatim() {
        val fields = listOf("بالغين", "oral", "Drugs.com")
        assertEquals("بالغين · \u2066oral\u2069 · \u2066Drugs.com\u2069", sourceDoseMetadata(fields, true))
        assertEquals("بالغين · oral · Drugs.com", sourceDoseMetadata(fields, false))
        val once = sourceDoseRtlLabel("حسب الحالة: IV/IM، ثم راقب", true)
        assertEquals(once, sourceDoseRtlLabel(once, true))
        assertEquals("كل 4 إلى 6 ساعات", sourceDoseRtlLabel("كل 4 إلى 6 ساعات", true))
    }
    @Test fun doseUnitSlashesDoNotOfferLineBreaksButFrequencyIsUnaffected() {
        assertEquals("5\u00a0mg\u2060/\u2060kg\u2060/\u2060day", sourceDoseUnbrokenUnits("5 mg/kg/day"))
        assertEquals("mcg\u2060/\u2060kg\u2060/\u2060min", sourceDoseUnbrokenUnits("mcg/kg/min"))
        assertEquals("كل 4 إلى 6 ساعات", sourceDoseUnbrokenUnits("كل 4 إلى 6 ساعات"))
        assertEquals("(RDA/AI)", sourceDoseUnbrokenUnits("(RDA/AI)"))
    }
    @Test fun rtlCellEnclosesTheNumberAndUnitInTheSameIsolate() {
        val unit = "5\u00a0mg\u2060/\u2060kg\u2060/\u2060day"
        assertEquals("\u2066$unit\u2069", sourceDoseCellDisplay("5 mg/kg/day", true))
        assertEquals("جرعة \u2066$unit\u2069 كل 4 ساعات", sourceDoseCellDisplay("جرعة 5 mg/kg/day كل 4 ساعات", true))
        assertEquals(unit, sourceDoseCellDisplay("5 mg/kg/day", false))
        assertEquals("كل 4 إلى 6 ساعات", sourceDoseCellDisplay("كل 4 إلى 6 ساعات", true))
    }
}
