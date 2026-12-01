package com.younes.ypharma.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDedupeTest {
    private fun r(no: Long, name: String, s: String, form: String, price: String) =
        SearchIdxRow(category = "drugs", rowNo = no, productId = no.toString(), tradeNameEn = name, sEn = s, subtitle = form, price = price)

    @Test fun augmentinSuspensionTwoPricesBecomesOneWithHighest() {
        val rows = listOf(
            r(511, "Augmentin", "312.5 mg/5 ml + 5 ml + 250 mg + 286.97 mg", "Powder for Oral Suspension, oral", "28.0"),
            r(512, "Augmentin", "312.5 mg/5 ml + 5 ml + 250 mg + 286.97 mg", "Powder for Oral Suspension, oral", "120.0"),
            r(80624, "Augmentin", "312 mg/5ml", "Oral suspension", "120")
        )
        val out = SearchDedupe.group(rows)
        assertEquals(1, out.size)
        assertEquals(120.0, out[0].price!!.toDouble(), 0.001)
        assertEquals(512L, out[0].rowNo)
        assertEquals("312 mg/5ml", out[0].sEn)
    }

    @Test fun registryAndPriceListMatchAcrossFormats() {
        val rows = listOf(
            r(4012, "Augmentin", "457 mg /5 ml + 400mg + 57 mg", "Powder for oral suspension, orally", "137.0"),
            r(78610, "Augmentin", "457mg/5ml", "Oral suspension", "137"),
            r(1719, "Augmentin", "875 mg + 1004.43 mg + 125 mg + 148.91 mg", "Film-coated tablets, oral", "210.0"),
            r(78608, "Augmentin", "1 gm", "Film-coated tablet", "210")
        )
        val out = SearchDedupe.group(rows)
        assertEquals(2, out.size)
    }

    @Test fun differentProductsStaySeparate() {
        val rows = listOf(
            r(1, "Augmentin", "625mg", "Film-coated tablet", "117"),
            r(2, "Augmentin", "375 mg", "Tablet", "36.8"),
            r(3, "Augmentin Duo", "228mg/5ml", "Oral suspension", "107"),
            r(4, "Augmentin", "62.5mg/ml", "Drops", "86"),
            r(5, "Augmentin", "156 mg/5 ml", "Oral suspension", "99"),
            r(6, "Augmentin", "312 mg/5ml", "Oral suspension", "120")
        )
        assertEquals(6, SearchDedupe.group(rows).size)
    }

    @Test fun noDuplicatesMeansSameList() {
        val rows = listOf(r(1, "A", "10 mg", "Tablet", "5"), r(2, "B", "10 mg", "Tablet", "6"))
        assertTrue(SearchDedupe.group(rows) == rows)
    }
}
