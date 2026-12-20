package com.younes.pharmadex

import com.younes.pharmadex.data.NameIndexParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/**
 * The two shapes the name index file has been published in, through the one parser that reads it.
 *
 * The defect these tests lock down: against the 7-column file the site serves (version 2026121001),
 * the loader read product_id from column 8 and the department from column 9, so every row came out
 * with neither. A suggestion draws its department label only when the department is present, and a
 * row with no product_id opens through the legacy numeric route, so the whole suggestion list was
 * bare on the shipped build. Both shapes are asserted here so neither can regress.
 */
class NameIndexParseTest {

    /** A 7-column row, copied in shape from the published file: db, category, row_no, en, ar, ing en, ing ar. */
    private val sevenColumn = listOf(
        "db1\tdrugs\t78949\tConcor Plus 5/12.5\tكونكور بلس\tBisoprolol + Hydrochlorothiazide\tبيسوبرولول + هيدروكلوروثيازيد",
        "db1\tcosmetics\t8461\tL'oreal Paris Prodigy Kit\tلوريال بروديجي\tp-Aminophenol\tp-Aminophenol",
        "db1\tbiocides\t6812\tMD ixon flying insect killer\tإم دي إكسون\tD,D-trans-cyphenothrin\tD,D-trans-cyphenothrin",
    )

    /** The 9-column shape: the same seven, then product_id, then department_code. */
    private val nineColumn = listOf(
        "db1\tdrugs\t78949\tConcor Plus 5/12.5\tكونكور بلس\tBisoprolol + Hydrochlorothiazide\tبيسوبرولول + هيدروكلوروثيازيد\t7c9e6679-7425-40de-944b-e07fc1f90ae7\tdrugs",
        "db1\tcosmetics\t8461\tL'oreal Paris Prodigy Kit\tلوريال بروديجي\tp-Aminophenol\tp-Aminophenol\t16fd2706-8baf-433b-82eb-8c7fada847da\tcosmetics",
    )

    private fun gz(lines: List<String>): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).bufferedWriter(Charsets.UTF_8).use { w ->
            for (l in lines) w.append(l).append('\n')
        }
        return bos.toByteArray()
    }

    @Test
    fun sevenColumnFileDerivesTheDepartmentFromTheCategoryColumn() {
        val rows = NameIndexParser.parse(gz(sevenColumn))
        assertEquals(3, rows.size)
        assertEquals(listOf("drugs", "cosmetics", "biocides"), rows.map { it.dept })
        // The category column is the department the file actually carries; both fields agree.
        assertEquals(rows.map { it.category }, rows.map { it.dept })
    }

    @Test
    fun sevenColumnFileLeavesProductIdNullRatherThanInventingOne() {
        val rows = NameIndexParser.parse(gz(sevenColumn))
        rows.forEach { assertNull("product_id must not be derived from the row number", it.productId) }
        // The legacy key the row does carry is untouched.
        assertEquals(78949L, rows[0].rowNo)
        assertEquals("Concor Plus 5/12.5", rows[0].nameEn)
    }

    @Test
    fun nineColumnFileKeepsItsOwnDepartmentAndProductId() {
        val rows = NameIndexParser.parse(gz(nineColumn))
        assertEquals(2, rows.size)
        assertEquals("7c9e6679-7425-40de-944b-e07fc1f90ae7", rows[0].productId)
        assertEquals("drugs", rows[0].dept)
        assertEquals("16fd2706-8baf-433b-82eb-8c7fada847da", rows[1].productId)
        assertEquals("cosmetics", rows[1].dept)
    }

    @Test
    fun aBlankProductIdColumnIsNullNotTheWordNull() {
        val line = "db1\tdrugs\t1\tPanadol\tبنادول\tParacetamol\tباراسيتامول\t\t"
        val rows = NameIndexParser.parse(gz(listOf(line)))
        assertEquals(1, rows.size)
        assertNull(rows[0].productId)
        // No department column value: the category answers, and it is not null.
        assertEquals("drugs", rows[0].dept)
    }

    @Test
    fun aDepartmentColumnThatDisagreesWinsOverTheCategory() {
        // The catalogue's own department is authoritative when the file states it: a product filed
        // under a legacy category still opens in the department the catalogue assigns it to.
        val line = "db1\tpesticides\t42\tRaid\tريد\tEtoc\tEtoc\t-\tbiocides"
        val rows = NameIndexParser.parse(gz(listOf(line)))
        assertEquals(1, rows.size)
        assertEquals("biocides", rows[0].dept)
        assertEquals("biocides", rows[0].category)
    }

    @Test
    fun aHeaderLineAndShortLinesAreSkippedNotGuessed() {
        val lines = listOf(
            "db\tcategory\trow_no\tname en\tname ar\ting en\ting ar",   // header: row_no is not a number
            "",
            "db1\tdrugs",                                                // too short to be a row
            "db1\tdrugs\t12\t\tاسم\t\t",                                 // no English name
            "db1\tdrugs\t13\tValid Name\tاسم\tIng\tمادة",                // the only real row
        )
        val rows = NameIndexParser.parse(gz(lines))
        assertEquals(1, rows.size)
        assertEquals(13L, rows[0].rowNo)
        assertEquals("Valid Name", rows[0].nameEn)
    }
}
