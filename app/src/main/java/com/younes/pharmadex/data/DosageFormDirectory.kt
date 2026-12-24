package com.younes.pharmadex.data

import android.content.Context

/**
 * The dosage forms the pack actually uses, counted on the phone.
 *
 * The owner's rule (24 Dec 2026): group by the pack's own standardised column
 * (`dosage_form_std_en` / `dosage_form_std_ar`), never by a list typed into the app and never by the
 * figure in a mockup ("18 شكل"). Whatever the pack holds is the list, and the number beside a form
 * is the number of products carrying it - the same query that produced the row. A product whose
 * standard column is empty is not dropped: it is counted under [OTHER], so the totals still add up
 * to the catalogue.
 */
internal object DosageFormDirectory {

    /** One row: what to call the form, and how many products carry it. */
    data class Row(val nameEn: String, val nameAr: String?, val products: Int)

    /** The bucket a product lands in when the pack has no standard form for it. */
    const val OTHER_EN = "Other"
    const val OTHER_AR = "أخرى"

    fun rows(ctx: Context): List<Row> {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
        return try {
            db.rawQuery(
                "SELECT COALESCE(NULLIF(TRIM(dosage_form_std_en),''),''), " +
                    "COALESCE(NULLIF(TRIM(dosage_form_std_ar),''),''), COUNT(*) " +
                    "FROM product GROUP BY 1, 2 ORDER BY COUNT(*) DESC",
                null,
            ).use { c ->
                val byEn = LinkedHashMap<String, Row>()
                var otherProducts = 0
                while (c.moveToNext()) {
                    val en = c.getString(0).orEmpty()
                    val ar = c.getString(1).orEmpty().takeIf { it.isNotBlank() }
                    val n = c.getInt(2)
                    if (en.isBlank()) {
                        otherProducts += n
                        continue
                    }
                    // Two spellings of one form are one row: the pack writes the Arabic label twice
                    // for a handful of English names.
                    val existing = byEn[en]
                    byEn[en] = if (existing == null) Row(en, ar, n)
                    else existing.copy(products = existing.products + n, nameAr = existing.nameAr ?: ar)
                }
                buildList {
                    addAll(byEn.values.sortedByDescending { it.products })
                    if (otherProducts > 0) add(Row(OTHER_EN, OTHER_AR, otherProducts))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
