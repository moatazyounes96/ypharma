package com.younes.pharmadex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache

/**
 * Company logos, and the only place they come from: the `logo` table of the logos pack.
 *
 * His rule, 19 Dec 2026: every logo in every screen is a row in that pack. The network fetch, the
 * hosted logo_url column in the catalogue and the bundled artwork are all gone - if the pack is
 * missing, or the company has no row, the card draws no logo and shows its text instead. Nothing
 * falls back to a request.
 */
object CompanyLogoStore {

    private val bitmaps = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    /** The pack version the cached key set was read from, so a new pack is seen without a restart. */
    @Volatile private var keysVersion: Long = Long.MIN_VALUE
    @Volatile private var keys: Set<String> = emptySet()

    /**
     * Test seam, and the only way a JVM test can stand in for the pack: a test run has no logos pack
     * on disk. Production never sets either field, and neither can add a source of its own - they
     * replace the pack read, nothing else.
     */
    @Volatile internal var testPackKeys: Set<String>? = null
    @Volatile internal var testPackLogo: Bitmap? = null

    /**
     * The company keys the pack carries. Blocking (disk): call from Dispatchers.IO.
     *
     * Read from the pack itself rather than from a cached lookup file: the file was a copy of a
     * column that no longer exists, and a stale copy is how a company showed no logo while its row
     * was in the file on the phone.
     */
    @Synchronized
    private fun keys(ctx: Context): Set<String> {
        testPackKeys?.let { return it }
        val v = DeviceDb.storedVersion(ctx, DeviceDb.Part.Logos)
        if (v == keysVersion && keys.isNotEmpty()) return keys
        val fresh = runCatching {
            val db = DeviceDb.open(ctx, DeviceDb.Part.Logos)
                ?: DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return@runCatching null
            db.rawQuery("SELECT name_key FROM logo", null).use { c ->
                val out = HashSet<String>(c.count.coerceAtLeast(16))
                while (c.moveToNext()) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
                out
            }
        }.getOrNull()
        if (!fresh.isNullOrEmpty()) {
            keys = fresh
            keysVersion = v
        }
        return keys
    }

    /**
     * The lookup key for a catalogue company name: the exact lower-cased key first, then the longest
     * known key the name starts with at a word boundary. The catalogue writes long legal names
     * ("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt", "القاهرة للأدوية والصناعات
     * الكيماوية") while the table keys are the short names ("kahira", "القاهرة للأدوية"), so an exact
     * match alone missed every logo for those companies. Keys shorter than 4 characters are never
     * prefix-matched: too short to identify a company.
     */
    internal fun pickLogoKey(keys: Collection<String>, name: String?): String? {
        val n = name?.lowercase()?.trim().orEmpty()
        if (n.isEmpty()) return null
        if (keys.contains(n)) return n
        var best: String? = null
        for (k in keys) {
            if (k.length < 4 || !n.startsWith(k)) continue
            if (n.length > k.length && n[k.length].isLetter()) continue
            if (best == null || k.length > best.length) best = k
        }
        return best
    }

    /**
     * Blocking (disk): call from Dispatchers.IO. Null when the pack is absent or has no row for this
     * company - and then the card draws no logo, by his instruction.
     */
    fun forManufacturer(ctx: Context, name: String?, monochrome: Boolean = false): Bitmap? {
        val key = pickLogoKey(keys(ctx), name) ?: return null
        val cacheKey = (if (monochrome) "pack-mono:" else "pack:") + key
        bitmaps.get(cacheKey)?.let { return it }
        return logoFromPack(ctx, key, monochrome)?.also { bitmaps.put(cacheKey, it) }
    }

    /** One logo's bytes out of the pack, decoded. Null when the pack is absent or has no row. */
    private fun logoFromPack(ctx: Context, key: String, monochrome: Boolean): Bitmap? {
        testPackLogo?.let { return it }
        val db = runCatching { DeviceDb.open(ctx, DeviceDb.Part.Logos) }.getOrNull()
            ?: runCatching { DeviceDb.open(ctx, DeviceDb.Part.Medicines) }.getOrNull() ?: return null
        if (!monochrome) return runCatching { blobFor(db, key, "png") }.getOrNull()
        // The monochrome set arrived with pack 2026122102. A NULL in png_mono means this company has
        // no mono logo, and then the dark themes draw no watermark at all rather than the coloured
        // one (main, 21 Dec 2026). A pack from before that version has no png_mono column at all,
        // and there the coloured logo is the only set there is, so it is the one drawn.
        runCatching { blobFor(db, key, "png_mono") }.getOrNull()?.let { return it }
        val hasMonoColumn = runCatching {
            db.rawQuery("SELECT png_mono FROM logo LIMIT 1", null).use { true }
        }.getOrDefault(false)
        return if (hasMonoColumn) null else runCatching { blobFor(db, key, "png") }.getOrNull()
    }

    /** One logo row's decoded bitmap for a named column. */
    private fun blobFor(db: DeviceDb.DbHandle, key: String, column: String): Bitmap? {
        db.rawQuery("SELECT $column FROM logo WHERE name_key = ? LIMIT 1", arrayOf(key)).use { c ->
            if (!c.moveToNext()) return null
            val b = c.getBlob(0) ?: return null
            return BitmapFactory.decodeByteArray(b, 0, b.size)
        }
    }
}
