package com.younes.pharmadex.data

import android.content.Context

/**
 * The companies the pack really holds, measured on the phone.
 *
 * The list is every company with at least five products, ordered by how many it makes, which is the
 * rule the owner set on 24 Dec 2026 for the companies screen. The count on a row is the same query
 * that produced the row, so a number can never describe a list it was not counted from.
 *
 * The pack's company table also carries rows that are not companies: an address in the name column,
 * a sentence lifted out of a leaflet, a row whose name is only digits. They are left out of the
 * screen by [looksLikeACompanyName], and they are not deleted from the pack - the owner asked for a
 * sheet of them so his data can be cleaned at the source (24 Dec 2026). The same filter feeds that
 * sheet, so the rows the screen hides and the rows the sheet lists are one set.
 */
internal object CompanyDirectory {

    /** A company as the screen draws it: what to call it, what to open, and how many it makes. */
    data class Row(
        val companyId: Long,
        val routeKey: String,
        val nameEn: String,
        val nameAr: String?,
        val products: Int,
    )

    /** The owner's threshold: five products or more is a company the app lists. */
    const val MIN_PRODUCTS = 5

    /**
     * The one statement both the screen and the clean-up sheet read, with the threshold written into
     * the SQL rather than bound as a string argument.
     *
     * Why it is written in (25 Dec 2026): the pack handle takes `Array<String>` selection args, so
     * `HAVING COUNT(p.pd_med) >= ?` was bound as the text `"5"`. SQLite orders every integer below
     * every text value, so the comparison was false for every company and the screen drew "0 شركة"
     * with the empty state while the pack held 12,352 companies - the count was never the data's.
     * The threshold is a compile-time [Int] from this file, so writing it in is both correct and
     * injection-free.
     */
    internal fun listSql(minProducts: Int = MIN_PRODUCTS): String {
        val floor = minProducts.coerceAtLeast(0)
        return "SELECT c.company_id, COALESCE(c.name_en,''), COALESCE(c.name_ar,''), COUNT(p.pd_med) " +
            "FROM company c JOIN product p ON p.company_id = c.company_id " +
            "GROUP BY c.company_id HAVING COUNT(p.pd_med) >= $floor " +
            "ORDER BY COUNT(p.pd_med) DESC, COALESCE(c.name_en,'') ASC"
    }

    /**
     * A pack row that is not a company name: a sentence lifted from a leaflet, or a bare number.
     *
     * The owner's rule (24 Dec 2026) was three shapes: a name over 60 characters, a name carrying a
     * full stop and a space, and a name that is only digits. Measured against the pack, the length
     * rule alone would hide 97 companies that are real - EIPICO, Eva Pharma's long legal name,
     * "Swiss Egyptian Company Sesic For Oral Care Products And Cosmetics" - so it is not applied,
     * and those names stay on the screen and on the clean-up sheet for him to judge. What is applied
     * is the sentence shape (a full stop and a space after a word that is not a common abbreviation,
     * so "Co. KG" and "Dr. Foods" survive) and the bare-number shape.
     */
    fun looksLikeACompanyName(nameEn: String?): Boolean {
        val n = nameEn?.trim().orEmpty()
        if (n.isEmpty()) return false
        val sentence = Regex("([A-Za-z]{1,6})\\.\\s").findAll(n).any {
            it.groupValues[1].lowercase() !in ABBREVIATIONS
        }
        if (sentence) return true
        if (n.all { it.isDigit() || it.isWhitespace() || it == '-' || it == '.' }) return true
        return false
    }

    /** The short forms that legitimately end in a full stop, so they are not read as a sentence. */
    private val ABBREVIATIONS = setOf(
        "co", "dr", "ltd", "inc", "corp", "mfg", "pharm", "ind", "no", "st", "mr", "mrs", "ms",
        "int", "intl", "bros", "jr", "sr", "vs", "etc", "ph", "u", "s", "a", "g", "f", "e", "l",
        "p", "r",
    )

    /** Every company the screen lists, heaviest first. Empty when the pack is not on the phone. */
    /**
     * What the screen needs to tell apart: rows to draw, no pack on the phone, or a read that failed
     * while the pack is there. Before this, a failed read came back as an empty list, so the screen
     * told the reader the pack was missing when it was not (main, 29 Dec 2026).
     */
    sealed interface RowsState {
        data class Ready(val rows: List<Row>) : RowsState
        object NoPack : RowsState
        data class Failed(val reason: String?) : RowsState
    }

    fun rowsState(ctx: Context, minProducts: Int = MIN_PRODUCTS): RowsState {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return RowsState.NoPack
        return try {
            RowsState.Ready(
                db.rawQuery(listSql(minProducts), null).use { c ->
                    buildList {
                        while (c.moveToNext()) {
                            val nameEn = c.getString(1).orEmpty()
                            if (looksLikeACompanyName(nameEn)) continue
                            val nameAr = if (c.isNull(2)) null else c.getString(2)
                            add(
                                Row(
                                    companyId = c.getLong(0),
                                    routeKey = CompanyKey.routeKey(listOf(nameEn)),
                                    nameEn = nameEn,
                                    nameAr = nameAr,
                                    products = c.getInt(3),
                                )
                            )
                        }
                    }
                }
            )
        } catch (e: Exception) {
            RowsState.Failed(e.message)
        }
    }

    fun rows(ctx: Context, minProducts: Int = MIN_PRODUCTS): List<Row> =
        (rowsState(ctx, minProducts) as? RowsState.Ready)?.rows ?: emptyList()

    /**
     * The rows the screen leaves out, for the owner's clean-up sheet: code, both names and the count.
     * Same threshold, same filter as [rows], so the sheet and the screen describe one dataset.
     */
    fun rejectedRows(ctx: Context, minProducts: Int = MIN_PRODUCTS): List<Row> {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
        return try {
            db.rawQuery(listSql(minProducts), null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val nameEn = c.getString(1).orEmpty()
                        if (!looksLikeACompanyName(nameEn)) continue
                        add(
                            Row(
                                companyId = c.getLong(0),
                                routeKey = CompanyKey.routeKey(listOf(nameEn)),
                                nameEn = nameEn,
                                nameAr = if (c.isNull(2)) null else c.getString(2),
                                products = c.getInt(3),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
