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
 */
internal object TherapeuticCounts {

    /** drugs, herbal, biological - the departments this directory is about. */
    private const val DEPARTMENTS = "(1,4,5)"

    private const val SQL = "SELECT COUNT(DISTINCT s.pd_med) FROM search_row s " +
        "JOIN product p ON p.pd_med = s.pd_med " +
        "WHERE p.department_id IN $DEPARTMENTS " +
        "AND replace(s.ing_key, ' ', '') LIKE ?"

    /**
     * One count per seed. A seed the pack cannot answer comes back as -1, which the card draws as
     * "no data" rather than as a zero: "we could not read it" and "there are none" are different
     * statements, and the directory must not make the second one on the first one's behalf.
     */
    fun counts(ctx: Context, seeds: List<String>): Map<String, Int> {
        if (seeds.isEmpty()) return emptyMap()
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyMap()
        val out = HashMap<String, Int>(seeds.size * 2)
        for (seed in seeds) {
            val needle = seed.trim().lowercase().replace(" ", "")
            if (needle.isEmpty()) continue
            out[seed] = try {
                db.rawQuery(SQL, arrayOf("%$needle%")).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else -1
                }
            } catch (_: Exception) {
                -1
            }
        }
        return out
    }
}
