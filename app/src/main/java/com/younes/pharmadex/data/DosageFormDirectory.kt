package com.younes.pharmadex.data

import android.content.Context
import com.younes.pharmadex.ui.components.DosageForms
import com.younes.pharmadex.ui.components.FormKind

/**
 * The dosage forms as the app already classifies them, counted on the phone.
 *
 * The pack's own standard column carries 327 raw spellings ("Serum / Viscous liquid", "Wash / Soap"),
 * which is a list of strings, not a screen. The app already owns the classification: [DosageForms]
 * maps a form to one of its icon kinds, and that is what a person recognises. So the screen groups by
 * [FormKind], and a form the classifier does not recognise is counted under [OTHER] rather than
 * dropped - the totals still add up to the catalogue.
 *
 * The owner's rule (24 Dec 2026): when the classified list is longer than a screenful, the categories
 * that carry at least [BIG] products are the list and everything else folds into [OTHER]; the number
 * on each row is measured here, never typed in.
 */
internal object DosageFormDirectory {

    /** One row: the classification, its two names, its icon kind and how many products carry it. */
    data class Row(
        val kind: FormKind?,
        val nameEn: String,
        val nameAr: String,
        val products: Int,
    )

    const val OTHER_EN = "Other"
    const val OTHER_AR = "أخرى"

    /** The threshold above which a category earns its own row on the screen. */
    const val BIG = 500

    /** How many distinct classifications the app can draw. */
    val classificationCount: Int get() = FormKind.values().size

    fun rows(ctx: Context): List<Row> {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
        return try {
            db.rawQuery(
                "SELECT COALESCE(NULLIF(TRIM(dosage_form_std_en),''),''), COUNT(*) " +
                    "FROM product GROUP BY 1",
                null,
            ).use { c ->
                val byKind = LinkedHashMap<FormKind, Int>()
                var other = 0
                while (c.moveToNext()) {
                    val form = c.getString(0).orEmpty()
                    val n = c.getInt(1)
                    val kind = if (form.isBlank()) null else DosageForms.kindFor(form, null)
                    if (kind == null) other += n else byKind[kind] = (byKind[kind] ?: 0) + n
                }
                val all = byKind.entries
                    .sortedByDescending { it.value }
                    .map { Row(it.key, it.key.en, it.key.ar, it.value) }
                val kept = if (all.size > 25) all.filter { it.products >= BIG } else all
                val folded = all.filterNot { kept.contains(it) }.sumOf { it.products } + other
                buildList {
                    addAll(kept)
                    if (folded > 0) add(Row(null, OTHER_EN, OTHER_AR, folded))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
