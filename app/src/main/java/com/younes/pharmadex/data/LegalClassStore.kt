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

    /**
     * True once the pack has been read in this process.
     *
     * The store used to answer the same null for "the pack is not on this phone" and "the pack has no
     * row for this code", so a phone holding an old or half-installed copy drew nothing on a
     * classified product and nothing said why (Tramadol, 22 Dec 2026). The two answers are different
     * facts and are now readable apart.
     */
    @Volatile
    var packRead: Boolean = false
        private set

    /** The classification for one product, or null when the pack is absent or the row is not there. */
    fun of(ctx: Context, pdMed: String?): Entry? {
        if (pdMed.isNullOrBlank()) return null
        cache?.let { return it[pdMed] }
        val loaded = readPack(ctx) ?: return null
        cache = loaded
        packRead = true
        return loaded[pdMed]
    }

    /**
     * The whole sheet, read from wherever the table actually is: the merged medicines pack when it
     * carries it (the shape since 22 Dec 2026), otherwise the separate classification file on a phone
     * that still holds one. Null when neither can be read, which is the only case that means "this
     * phone has no classification data at all".
     */
    private fun readPack(ctx: Context): Map<String, Entry>? {
        val merged = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
        if (merged != null) readFrom(merged, DeviceDb.classificationPrefix(ctx))?.let { return it }
        val own = DeviceDb.open(ctx, DeviceDb.Part.Classification) ?: return null
        return readFrom(own, "classification.")
    }

    private fun readFrom(db: DeviceDb.DbHandle, prefix: String): Map<String, Entry>? = try {
        val loaded = HashMap<String, Entry>(1024)
        db.rawQuery("SELECT code, cls, ref_row FROM ${prefix}classification", null).use { c ->
            while (c.moveToNext()) {
                val code = c.getString(0) ?: continue
                val cls = c.getString(1) ?: continue
                loaded[code] = Entry(cls, if (c.isNull(2)) null else c.getString(2))
            }
        }
        loaded.ifEmpty { null }
    } catch (_: Exception) {
        null
    }

    /**
     * Drops the in-memory copy: the pack was replaced, or the screen wants a fresh read.
     *
     * The pack installer calls this. Without it the map built before an install stayed in force for
     * the rest of the session, so a pack that landed mid-session was ignored until the app restarted.
     */
    fun invalidate() {
        cache = null
        packRead = false
    }
}
