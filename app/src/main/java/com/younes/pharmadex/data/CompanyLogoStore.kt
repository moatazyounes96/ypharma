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

    /**
     * The pack versions the cached key set and the decoded bitmaps were read from, so a new pack is
     * seen without a restart. Both packs are in the stamp because both can carry the table (the
     * logos pack is retired and the medicines pack holds it now), and a new medicines pack is how a
     * company's new artwork arrives. Without the bitmap half of this, a pack that replaces a mark
     * under the same key kept drawing the old one until the process died (31 Dec 2026: the new GSK
     * mark is the same key as the old one, so nothing else would have shown it).
     */
    @Volatile private var keysVersion: String = ""
    @Volatile private var bitmapsVersion: String = ""
    @Volatile private var keys: Set<String> = emptySet()

    /**
     * Test seam, and the only way a JVM test can stand in for the pack: a test run has no logos pack
     * on disk. Production never sets either field, and neither can add a source of its own - they
     * replace the pack read, nothing else.
     */
    /** Companies already reported, so one card cannot flood the trace on recomposition. */
    private val reported = java.util.Collections.synchronizedSet(HashSet<String>())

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
        val v = packStamp(ctx)
        if (v != bitmapsVersion) {
            // A pack changed: every decoded logo in the cache came from the old one.
            bitmaps.evictAll()
            bitmapsVersion = v
        }
        if (v == keysVersion && keys.isNotEmpty()) return keys
        val fresh = runCatching {
            // Every pack that can carry the table, not just the first one that opens: the logos pack
            // is retired, and an open that succeeds on a pack without the table must not end the
            // search. The card drew no mark at all on his phone because this stopped early
            // (23 Dec 2026).
            var found: Set<String>? = null
            for (db in logoDbs(ctx)) {
                val read = runCatching {
                    db.rawQuery("SELECT name_key FROM logo", null).use { c ->
                        val out = HashSet<String>(c.count.coerceAtLeast(16))
                        while (c.moveToNext()) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
                        out
                    }
                }.getOrNull()
                if (!read.isNullOrEmpty()) {
                    found = read
                    break
                }
            }
            found
        }.getOrNull()
        if (!fresh.isNullOrEmpty()) {
            keys = fresh
            keysVersion = v
        }
        return keys
    }

    /**
     * The versions of the two packs a logo can come from, as one string. A pack install bumps its
     * stored version, so this changes exactly when the artwork on the phone changes.
     */
    private fun packStamp(ctx: Context): String =
        DeviceDb.storedVersion(ctx, DeviceDb.Part.Logos).toString() + "/" +
            DeviceDb.storedVersion(ctx, DeviceDb.Part.Medicines).toString()

    /**
     * The lookup key for a catalogue company name: the exact lower-cased key first, then the longest
     * known key the name starts with at a word boundary. The catalogue writes long legal names
     * ("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt", "القاهرة للأدوية والصناعات
     * الكيماوية") while the table keys are the short names ("kahira", "القاهرة للأدوية"), so an exact
     * match alone missed every logo for those companies. Keys shorter than 4 characters are never
     * prefix-matched: too short to identify a company.
     */
    /**
     * The one normalisation both sides go through before they are compared: lower case, every run of
     * anything that is not a letter or a digit becomes one space, trimmed.
     *
     * The catalogue's keys are written this way ("al debeiky", "bath body works") while the names the
     * card holds keep their punctuation ("Al-debeiky", "Bath & Body Works"), and the old comparison
     * only lower-cased. That is why 60 companies with a logo row drew nothing, and why 88 of the 674
     * keys could never be reached from any company name (audit, 30 Dec 2026).
     */
    internal fun normKey(s: String?): String {
        val out = StringBuilder()
        var pendingSpace = false
        for (ch in (s ?: "").lowercase()) {
            if (ch.isLetterOrDigit()) {
                if (pendingSpace && out.isNotEmpty()) out.append(' ')
                pendingSpace = false
                out.append(ch)
            } else {
                pendingSpace = true
            }
        }
        return out.toString()
    }

    internal fun pickLogoKey(keys: Collection<String>, name: String?): String? {
        val n = normKey(name)
        if (n.isEmpty()) return null
        // The key that goes back to the caller is the pack's own spelling, never the normalised one:
        // the caller reads it out of the logo table by name_key.
        var best: String? = null
        var bestLen = 0
        for (raw in keys) {
            val k = normKey(raw)
            if (k.isEmpty()) continue
            if (k == n) return raw
            // Three letters is enough for a real brand ("gsk" against "GSK Consumer Healthcare"),
            // and the boundary check below is what stops a short key matching inside a word.
            if (k.length < 3 || !n.startsWith(k)) continue
            if (n.length > k.length && n[k.length].isLetter()) continue
            if (k.length > bestLen) {
                best = raw
                bestLen = k.length
            }
        }
        if (best != null) return best
        // His word, 1 Jan 2027: a company whose logo the pack files under its acronym should find it -
        // "Egyptian Company For Cosmetics E.c.c" is filed as `ecc`, and the card fell back to initials
        // while his own logo sat in the data. The candidate is built only from the company's own name
        // and it wins only on an EXACT match against a key the pack already holds: no near-match, no
        // fuzzy web-style matching, because a logo that is not in the data must never be drawn.
        val acronym = acronymOf(n)
        if (acronym != null) {
            for (raw in keys) if (normKey(raw) == acronym) return raw
        }
        return null
    }

    /**
     * The acronym a company's own name spells out: the run of one-letter words it ends with, so
     * "Egyptian Company For Cosmetics E.c.c" gives "ecc"; or, when the name is written without the
     * dots, its last word if that word is long enough to be an acronym.
     *
     * Deliberately narrow. A general "first letter of every word" acronym would produce candidates for
     * every company in the pack, and the more candidates there are the more chances one of them
     * matches some other company's key - which is the fault he reported, a mark on a company that has
     * no logo of its own.
     */
    private fun acronymOf(normalised: String): String? {
        val words = normalised.split(' ').filter { it.isNotBlank() }
        val tail = words.takeLastWhile { it.length == 1 }
        if (tail.size >= 2) return tail.joinToString("")
        return words.lastOrNull()?.takeIf { it.length in 3..6 }?.takeIf { words.size > 1 }
    }

    /**
     * Blocking (disk): call from Dispatchers.IO. Null when the pack is absent or has no row for this
     * company - and then the card draws no logo, by his instruction.
     */
    fun forManufacturer(ctx: Context, name: String?, monochrome: Boolean = false): Bitmap? {
        val known = keys(ctx)
        val key = pickLogoKey(known, name)
        if (key == null) {
            // Once per company per process: the card asks on every recomposition, and the trace is
            // for the one line that explains why nothing was drawn.
            if (name != null && reported.add("miss:$name")) {
                PdTrace.note("card.logo", "company=$name no key among ${known.size} keys")
            }
            return null
        }
        val cacheKey = (if (monochrome) "pack-mono:" else "pack:") + key
        bitmaps.get(cacheKey)?.let { return it }
        return logoFromPack(ctx, key, monochrome)?.also { bitmaps.put(cacheKey, it) }
    }

    /** One logo's bytes out of the pack, decoded. Null when the pack is absent or has no row. */
    private fun logoFromPack(ctx: Context, key: String, monochrome: Boolean): Bitmap? {
        testPackLogo?.let { return it }
        // His rule, 23 Dec 2026: the card's background mark is the monochrome logo from png_mono and
        // nothing else. A company without a mono logo draws no mark - the coloured logo is never a
        // stand-in for it, and there is no other source. Every pack from 2026122102 on carries the
        // column, and 2026122306 carries a mono for all 674 rows.
        val column = if (monochrome) "png_mono" else "png"
        for (db in logoDbs(ctx)) {
            val bmp = runCatching { blobFor(db, key, column) }.getOrNull()
            if (bmp != null) return bmp
        }
        PdTrace.note("card.logo", "no $column row for key=$key in any pack")
        return null
    }

    /**
     * The packs a logo can come from, in the order they are asked. The medicines pack has to stay in
     * this list: it is where the table lives since the logos pack was retired, and a lookup that
     * stops at the retired pack finds nothing on a fresh install.
     */
    internal fun logoPackKeys(): List<String> =
        listOf(DeviceDb.Part.Logos.key, DeviceDb.Part.Medicines.key)

    private fun logoDbs(ctx: Context): List<DeviceDb.DbHandle> =
        listOf(DeviceDb.Part.Logos, DeviceDb.Part.Medicines).mapNotNull { p ->
            runCatching { DeviceDb.open(ctx, p) }.getOrNull()
        }

    /** One logo row's decoded bitmap for a named column. */
    private fun blobFor(db: DeviceDb.DbHandle, key: String, column: String): Bitmap? {
        db.rawQuery("SELECT $column FROM logo WHERE name_key = ? LIMIT 1", arrayOf(key)).use { c ->
            if (!c.moveToNext()) return null
            val b = c.getBlob(0) ?: return null
            val bmp = BitmapFactory.decodeByteArray(b, 0, b.size)
            // The diagnostic he asked for: the row was found, here is its size, and here is what it
            // decoded to. A null decode with a non-zero blob is a format problem, not a lookup one.
            PdTrace.note(
                "card.logo",
                "key=$key column=$column bytes=${b.size} decoded=" +
                    (if (bmp == null) "null" else "${bmp.width}x${bmp.height}"),
            )
            return bmp
        }
    }
}
