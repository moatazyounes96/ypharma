package com.younes.pharmadex

import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.familyChips
import com.younes.pharmadex.ui.screens2.familyOf
import com.younes.pharmadex.ui.screens2.groupResults
import com.younes.pharmadex.ui.screens2.strengthSortKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The grouping the owner approved on 28 Dec 2026: name, then form, then strength from low to high. */
class SearchGroupingTest {

    private fun row(
        name: String,
        form: String,
        strength: String,
        rowNo: Long = 1,
    ) = SearchIdxRow(
        category = "drugs",
        rowNo = rowNo,
        productId = "PD-$rowNo",
        tradeNameEn = name,
        sEn = strength,
        shortFormEn = form,
    )

    @Test
    fun `a descriptive word does not start a new family`() {
        assertEquals("Augmentin", familyOf("Augmentin Duo"))
        assertEquals("Augmentin", familyOf("Augmentin Infant"))
        assertEquals("Augmentin", familyOf("Augmentin Es-600"))
        assertEquals("Augmentin", familyOf("Augmentin adults 12"))
        assertEquals("Augmentin", familyOf("Augmentin®"))
        assertEquals("Ketofan", familyOf("Ketofan sr"))
    }

    @Test
    fun `strengths sort by value not by text`() {
        assertTrue(strengthSortKey("625 mg") < strengthSortKey("1 g"))
        assertTrue(strengthSortKey("125/31.25 mg/5 ml") < strengthSortKey("250/62.5 mg/5 ml"))
        assertTrue(strengthSortKey("228.5 mg/5 ml") < strengthSortKey("457 mg/5 ml"))
        assertEquals(1000.0, strengthSortKey("1 g"), 0.001)
        assertEquals(0.5, strengthSortKey("500 mcg"), 0.001)
    }

    @Test
    fun `one family holds its forms and each form its strengths in order`() {
        val rows = listOf(
            row("Augmentin", "Film-coated tablet", "1 g", 1),
            row("Augmentin", "Film-coated tablet", "625 mg", 2),
            row("Augmentin Duo", "Powder for oral suspension", "228.5 mg/5 ml", 3),
            row("Augram", "Film-coated tablet", "250/62.5 mg/5 ml", 4),
            row("Augram", "Film-coated tablet", "125/31.25 mg/5 ml", 5),
        )
        val grouped = groupResults(rows, arabic = false, query = "augmentin")
        assertEquals("Augmentin", grouped.first().familyLabel)
        assertEquals(3, grouped.first().productCount)
        val tablets = grouped.first().forms.first { it.formLabel == "Film-coated tablet" }
        assertEquals(listOf("625 mg", "1 g"), tablets.rows.map { it.sEn })
        val augram = grouped.first { it.familyLabel == "Augram" }
        assertEquals(listOf("125/31.25 mg/5 ml", "250/62.5 mg/5 ml"), augram.forms.first().rows.map { it.sEn })
    }

    @Test
    fun `the name closest to what was typed comes first`() {
        val rows = listOf(
            row("Augmacillin", "Powder for oral suspension", "400/75 mg/5 ml", 1),
            row("Augmacillin", "Suspension", "228.5 mg/5 ml", 2),
            row("Augmentin", "Film-coated tablet", "625 mg", 3),
            row("Augram", "Film-coated tablet", "1 g", 4),
        )
        val grouped = groupResults(rows, arabic = false, query = "augmentin")
        assertEquals("Augmentin", grouped.first().familyLabel)
        assertTrue(grouped.map { it.familyLabel }.indexOf("Augram") > 0)
    }

    @Test
    fun `the strip offers families, closest to what was typed first`() {
        val rows = listOf(
            row("Augmentin", "Film-coated tablet", "625 mg", 1),
            row("Augmentin", "Film-coated tablet", "1 g", 2),
            row("Augmentin Duo", "Powder for oral suspension", "228.5 mg/5 ml", 3),
            row("Augram", "Film-coated tablet", "1 g", 4),
            row("Ketofan", "Tablet", "500 mg", 5),
        )
        val chips = familyChips(rows, "augm", arabic = false)
        assertEquals("Augmentin", chips.first().label)
        assertEquals(3, chips.first().count)
        assertTrue(chips.none { it.label == "Ketofan" })
        assertTrue(familyChips(rows, "a", arabic = false).isEmpty())
    }
}
