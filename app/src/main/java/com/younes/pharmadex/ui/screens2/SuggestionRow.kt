package com.younes.pharmadex.ui.screens2

import android.content.Context
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.StaticCatalog
import com.younes.pharmadex.ui.components.DosageForms

/**
 * One suggestion line, built once, so the things that tell two medicines apart are the same things
 * that decide whether two lines are the same line.
 *
 * The owner's reports on 16 Dec: two rows of Augmentin 156 mg / 5 ml that read identically
 * ("ليه نفس التركيز مكرر مرتين"), and then "اقصد الشكل الدوائى" when he asked for the dosage form
 * beside the name. A suggestion row is therefore the name, then strength, dosage form and company,
 * and it carries the pack so two catalogue rows that agree on all of those are still one row here.
 */
internal class ShownSuggestion(
    val row: SearchIdxRow,
    val name: String,
    val strength: String?,
    val form: String?,
    val company: String?,
    val pack: String?,
) {
    /** What the row shows. Two lines that match on this look identical to the reader. */
    val displayKey: String = listOf(name, strength ?: "", form ?: "", company ?: "").joinToString("|")

    /** What decides whether two catalogue rows are the same row: the pack counts too. */
    val key: String = displayKey + "|" + (pack ?: "")
}

/**
 * The suggestion rows for one search result list, one line per medicine.
 *
 * Shared by the dose picker and the interactions picker: the rule is the same in both, and a rule
 * written twice is a rule that drifts (owner: "same rule everywhere a suggestion list exists").
 */
internal fun shownSuggestions(
    ctx: Context,
    rows: List<SearchIdxRow>,
    arabic: Boolean,
): List<ShownSuggestion> = rows.map { row ->
    val fileRow = row.productId?.let { StaticCatalog.rowFor(ctx, it) }
    val ident = row.productId?.let { StaticCatalog.identityFor(ctx, it) }
    val name = cleanTradeName(if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn)
    // «غير محدد» is not a strength: it is dropped here, which is upstream of the suggestion list,
    // the interaction picker and the dose cards that all read this value.
    val strength = totalStrength(fileRow?.strength ?: row.sEn ?: row.sAr)
        ?.takeIf { !isPlaceholderStrength(it) }
    // The product's own form first, then the canonical form the file keeps for it: some products
    // carry no form row of their own, which is why that line was blank for Augmentin.
    val form = DosageForms.display(
        fileRow?.formEn ?: ident?.formStdEn ?: row.shortFormEn,
        fileRow?.formAr ?: ident?.formStdAr ?: row.shortFormAr,
        arabic,
    )
    val company = companyInitialsOf(ident?.companyEn)
        ?: (if (arabic) (ident?.companyAr ?: ident?.companyEn) else ident?.companyEn)?.takeIf { it.isNotBlank() }
    val pack = (if (arabic) (ident?.packAr ?: ident?.packEn) else ident?.packEn)
        ?.takeIf { it.isNotBlank() }
    ShownSuggestion(row, name, strength, form, company, pack)
}.distinctBy { it.key }

/** How many shown lines share a display key: more than one means the pack has to be printed. */
internal fun displayCounts(rows: List<ShownSuggestion>): Map<String, Int> =
    rows.groupingBy { it.displayKey }.eachCount()
