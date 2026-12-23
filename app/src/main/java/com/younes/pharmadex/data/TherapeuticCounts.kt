package com.younes.pharmadex.data

import android.content.Context

/**
 * How many catalogue products each therapeutic class holds, read from the pack on the phone.
 *
 * The directory used to print numbers typed into the source - "1,240 antibacterial", "890 analgesics"
 * - none of which came from anywhere, and the owner's rule is that no screen shows a figure it did
 * not read (his word through main, 23 Dec 2026). These counts are measured against the catalogue the
 * app actually searches, so a number on a card is the number of products behind it.
 *
 * What is counted: products in the departments the directory covers - drugs, herbal, biological. The
 * cosmetics department is 65,074 products and is deliberately outside this screen ("فكك من الكوزمو",
 * 23 Dec 2026), so a class count is a count of medicines, not of everything with a price.
 *
 * The match is the same one the tap makes: the class seed against the ingredient text the search row
 * carries, with the spaces squashed the way the index squashes them, so "vitamin d" finds the
 * cholecalciferol rows and "methyl salicylate" finds the rubs. Measured on the 2026-12-23 pack:
 * ketoprofen 93, chlorpheniramine 127, clopidogrel 30.
 *
 * One pass, not one query per class: forty-eight `LIKE '%x%'` statements each scan the whole search
 * row table, which is seconds of a phone's time for a screen that opens from the home tab. The rows
 * are read once and matched in memory instead, and the counts come out of that single read.
 */
internal object TherapeuticCounts {

    /** drugs, herbal, biological - the departments this directory is about. */
    private const val DEPARTMENTS = "(1,4,5)"

    private const val ROWS = "SELECT replace(s.ing_key, ' ', ''), s.pd_med FROM search_row s " +
        "JOIN product p ON p.pd_med = s.pd_med WHERE p.department_id IN $DEPARTMENTS"

    /**
     * One count per seed. A seed the pack cannot answer comes back as -1, which the card draws as
     * "no data" rather than as a zero: "we could not read it" and "there are none" are different
     * statements, and the directory must not make the second one on the first one's behalf.
     */
    fun counts(ctx: Context, seeds: List<String>): Map<String, Int> {
        if (seeds.isEmpty()) return emptyMap()
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyMap()
        val needles = seeds.map { it.trim().lowercase().replace(" ", "") }
        val hits = Array(needles.size) { HashSet<String>() }
        return try {
            db.rawQuery(ROWS).use { c ->
                while (c.moveToNext()) {
                    val key = c.getString(0) ?: continue
                    if (key.isEmpty()) continue
                    val product = c.getString(1) ?: continue
                    for (i in needles.indices) {
                        if (needles[i].isNotEmpty() && key.contains(needles[i])) hits[i].add(product)
                    }
                }
            }
            seeds.mapIndexed { i, seed -> seed to hits[i].size }.toMap()
        } catch (_: Exception) {
            seeds.associateWith { -1 }
        }
    }
}
