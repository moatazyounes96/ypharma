package com.younes.pharmadex.data

import com.younes.pharmadex.CategoryLabels
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

/**
 * The name index file, parsed. One parser for every shape the site has published.
 *
 * The file the app downloads has had two shapes, and both are still in the wild: the phone may hold a
 * cache written from either, and the site may serve either on any given day.
 *
 *  - **7 columns**, the shape published as version 2026121001:
 *    `db, category, row_no, name en, name ar, ingredient en, ingredient ar`
 *  - **9 columns**, the shape the view grew into:
 *    the same seven, then `product_id`, then `department_code`
 *
 * The defect this file exists to end: the loader read column 8 as product_id and column 9 as the
 * department, so against the published 7-column file every row came out with no product_id and no
 * department. A search suggestion draws its department label only when the department is present, so
 * on the shipped build no suggestion ever carried one, and every tap fell back to the legacy numeric
 * route instead of opening by uuid.
 *
 * Three rules, and they are the whole contract:
 *
 * 1. A column the file does not carry is absent, not empty-by-accident. The department is the file's
 *    own department column when there is one, and otherwise the category column it does carry,
 *    normalized through [CategoryLabels] so the seven codes are spelled one way app-wide.
 * 2. A product_id that is not in the file stays null. Nothing here derives one from the row number:
 *    the numeric row number is a legacy key, and an invented uuid opens the wrong product or nothing.
 * 3. A line that is not a row is skipped, never guessed at. That covers a header line, a blank line,
 *    a row with no numeric row number, and a row with no English name.
 *
 * This is pure Kotlin with no Android type in its signature on purpose: it is the part of the index
 * that can be proved in a JVM unit test, with the real published file as the input.
 */
internal object NameIndexParser {

    /** One catalogue row, exactly as the index states it. */
    class Row(
        val sourceDb: String,
        val category: String,
        val rowNo: Long,
        val nameEn: String,
        val nameAr: String?,
        val ingredientEn: String?,
        val ingredientAr: String?,
        val productId: String?,
        val dept: String?,
    )

    /** The seven columns every shape carries, in order. */
    private const val COL_DB = 0
    private const val COL_CATEGORY = 1
    private const val COL_ROW_NO = 2
    private const val COL_NAME_EN = 3
    private const val COL_NAME_AR = 4
    private const val COL_ING_EN = 5
    private const val COL_ING_AR = 6
    /** The two columns only the newer shape carries. Absent in a 7-column file. */
    private const val COL_PRODUCT_ID = 7
    private const val COL_DEPT = 8

    fun parse(gz: ByteArray): List<Row> =
        GZIPInputStream(ByteArrayInputStream(gz)).bufferedReader(Charsets.UTF_8).useLines { parse(it) }

    fun parse(lines: Sequence<String>): List<Row> {
        val out = ArrayList<Row>(90000)
        for (line in lines) {
            if (line.isBlank()) continue
            val p = line.split('\t')
            if (p.size < 7) continue
            val rowNo = p[COL_ROW_NO].trim().toLongOrNull() ?: continue
            val nameEn = p[COL_NAME_EN].trim()
            if (nameEn.isBlank()) continue
            val category = CategoryLabels.normalizeDepartment(p[COL_CATEGORY])
            val dept = p.getOrNull(COL_DEPT)?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { CategoryLabels.normalizeDepartment(it) }
                ?: category.takeIf { it.isNotEmpty() }
            out += Row(
                sourceDb = p[COL_DB].trim(),
                category = category,
                rowNo = rowNo,
                nameEn = nameEn,
                nameAr = p.getOrNull(COL_NAME_AR)?.trim()?.takeIf { it.isNotEmpty() },
                ingredientEn = p.getOrNull(COL_ING_EN)?.trim()?.takeIf { it.isNotEmpty() },
                ingredientAr = p.getOrNull(COL_ING_AR)?.trim()?.takeIf { it.isNotEmpty() },
                productId = p.getOrNull(COL_PRODUCT_ID)?.trim()?.takeIf { it.isNotEmpty() },
                dept = dept,
            )
        }
        return out
    }
}
