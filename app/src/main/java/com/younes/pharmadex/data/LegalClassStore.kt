package com.younes.pharmadex.data

import android.content.Context

/**
 * The Egyptian legal classification of a medicine, read from its own pack by PD-MED code.
 *
 * The sheet is the only source: no class is derived from an ingredient name here, and a product the
 * sheet does not classify comes back null so the search row and the drug page draw nothing at all
 * rather than claiming "not classified". The same rule the interactions row follows for a missing
 * evidence level.
 */
object LegalClassStore {

    /** One row of the sheet: the class code (T1..T4) and the sheet's own classification cell. */
    data class Entry(val cls: String, val refRow: String?)

    @Volatile
    private var cache: Map<String, Entry>? = null

    /** The classification for one product, or null when the pack is absent or the row is not there. */
    fun of(ctx: Context, pdMed: String?): Entry? {
        if (pdMed.isNullOrBlank()) return null
        cache?.let { return it[pdMed] }
        val db = DeviceDb.open(ctx, DeviceDb.Part.Classification) ?: return null
        val loaded = HashMap<String, Entry>(1024)
        try {
            db.rawQuery("SELECT code, cls, ref_row FROM classification", null).use { c ->
                while (c.moveToNext()) {
                    val code = c.getString(0) ?: continue
                    val cls = c.getString(1) ?: continue
                    loaded[code] = Entry(cls, if (c.isNull(2)) null else c.getString(2))
                }
            }
        } catch (_: Exception) {
            return null
        }
        cache = loaded
        return loaded[pdMed]
    }

    /** Drops the in-memory copy: the pack was replaced, or the screen wants a fresh read. */
    fun invalidate() {
        cache = null
    }
}
