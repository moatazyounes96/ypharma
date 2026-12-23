package com.younes.pharmadex.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The catalog's names and active ingredients kept on the phone, so searching works offline and
 * never waits for the network.
 *
 * Two sources feed it, in this order:
 *  1. the copy shipped inside the app (assets/names.v1.tsv.gz), used on the very first launch so a
 *     brand-new install can search before it has ever reached the server;
 *  2. the live catalog, refreshed in the background and cached encrypted (AES-GCM, key in the
 *     Android Keystore). The cache is what every later launch reads, and a successful refresh
 *     replaces the shipped copy for good.
 *
 * Prices and availability are never kept here: only names, active ingredients and the row number
 * that points at the live row, so a stale name list can never show a stale price.
 */
object NameIndex {
    class Entry(
        val en: String,
        val ar: String?,
        val category: String,
        val rowNo: Long,
        val sourceDb: String,
        val ingEn: String? = null,
        val ingAr: String? = null,
        /**
         * The catalogue product_id from the new api's name_index view. This is what a near-match hit
         * opens; the old numeric id stays for a cache written before the cutover, and a row with
         * neither is dropped rather than guessed at.
         */
        val productId: String? = null,
        /**
         * The catalogue's own department code ('drugs', 'cosmetics', 'biocides', 'biological'), the
         * same vocabulary api.search reports, so the row can label itself before anything opens it.
         * Null on a cache written before the column existed, and the label is simply left off then.
         */
        val dept: String? = null
    ) {
        internal val enLower = en.lowercase()
        internal val arNorm = ar?.let { norm(it) }
        internal val ingEnNorm = ingEn?.let { norm(it) }
        internal val ingArNorm = ingAr?.let { norm(it) }
        /** Name with every space removed, so "panadol extra" also matches a typed "panadolextra". */
        internal val enSquash = enLower.replace(" ", "")
        internal val arSquash = arNorm?.replace(" ", "")
    }

    /**
     * One search hit. Tiers 0..4 are literal matches: 0 exact name, 1 the name starts with the text,
     * 2 a word in the name starts with it, 3 the active ingredient matches, 4 it appears inside the
     * name. Tier 5 is a spelling near match and the screen must show it as one, never as an exact hit.
     */
    class Hit(val entry: Entry, val tier: Int) {
        val near: Boolean get() = tier >= 5
    }

    private const val ALIAS = "pd_name_index_key"
    // v4: the entry grew product_id and then the department code. The name is the version marker, so
    // a cache written by an older build is not read at all rather than parsed into half-filled rows.
    private const val FILE = "names.v4.enc"
    // The seed is packaged again, deliberately: a brand-new install with no network could not suggest
    // anything at all, which is not acceptable for a reference app (owner, 13 Dec 2026). It is used
    // ONLY while no download has ever succeeded (see DOWNLOADED_MARKER below): once the app has
    // reached the server, a missing cache means "go to the network", never "go back to the seed".
    // Cost: 3,240,348 packed bytes for 83,323 rows (14,859,717 raw). The earlier removal was for the
    // 25 MB Drive delivery cap; the APK is 24,139,738 bytes today, so this puts it at about 27.4 MB.
    // Named .dat, not .gz, on purpose: the build un-gzips an asset whose name ends in .gz and stores
    // it uncompressed under the name without the suffix (14,859,717 bytes in the APK instead of
    // 3,240,348), which is why the shipped seed was never found when it was called names.v1.tsv.gz.
    // A neutral suffix leaves the gzip stream alone.
    private const val MAX_AGE_MS = 7L * 24 * 3600 * 1000
    /**
     * How many candidates the spelling stage may examine. A scan cap, not a hit cap: it only stops
     * a pathological query from walking the whole index twice (host measurement, 20 Dec 2026:
     * 97,639 rows, 2-11 ms per misspelling at this cap).
     */
    private const val NEAR_SCAN_CAP = 40000

    /**
     * Where the current index lives: one tiny version file, then one compressed download when that
     * version is newer than the copy on the phone. A static file costs the catalog project no database
     * egress at all, which is why this replaced the paged REST refresh (83 requests of 1000 rows each,
     * every seven days, per phone).
     */
    private const val VERSION_URL = "https://cdn.pharmadex.workers.dev/names.version.txt"
    private const val INDEX_URL = "https://cdn.pharmadex.workers.dev/names.v3.tsv.gz"
    private const val VERSION_FILE = "names.v3.version"
    /** Written the first time a download succeeds. While it is absent the shipped seed may be read. */
    private const val DOWNLOADED_MARKER = "names.downloaded"
    private const val REST_FALLBACK_AFTER_MS = 30L * 24 * 3600 * 1000

    @Volatile private var entries: List<Entry> = emptyList()
    private val ensureMutex = Mutex()
    @Volatile private var lastRefreshAttemptMs = 0L
    private const val RETRY_INTERVAL_MS = 15L * 60 * 1000
    val size: Int get() = entries.size
    val ready: Boolean get() = entries.isNotEmpty()

    /** Arabic spelling folds: hamza forms and alef maksura to their plain letters, ta marbuta to ha, diacritics and tatweel dropped. */
    internal fun norm(s: String): String = s.lowercase()
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        return c.iv + c.doFinal(plain)
    }

    private fun decrypt(blob: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob, 0, 12))
        return c.doFinal(blob, 12, blob.size - 12)
    }

    /** sourceDb, category, rowNo, name en, name ar, active ingredient en, active ingredient ar, product_id, department. */
    private fun serialize(list: List<Entry>): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).bufferedWriter(Charsets.UTF_8).use { w ->
            for (e in list) w.append(e.sourceDb).append('\t').append(e.category).append('\t').append(e.rowNo.toString()).append('\t')
                .append(e.en.replace('\t', ' ')).append('\t').append((e.ar ?: "").replace('\t', ' ')).append('\t')
                .append((e.ingEn ?: "").replace('\t', ' ')).append('\t').append((e.ingAr ?: "").replace('\t', ' ')).append('\t')
                .append(e.productId ?: "").append('\t').append(e.dept ?: "").append('\n')
        }
        return bos.toByteArray()
    }

    /**
     * Test-only: load a real index file through the same parser the download uses, so a proof runs
     * the shipped ranking over the shipped corpus instead of a hand-built list.
     */
    /**
     * The name index as a table inside the static pack. Empty when this pack predates it or the read
     * fails, which sends the caller down the older download path unchanged.
     */
    private fun readFromPack(ctx: Context): List<Entry> {
        // Block body: the "no pack yet" answer is a return, which an expression body cannot carry.
        return try {
            val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
            db.rawQuery(
                "SELECT db, category, row_no, name_en, name_ar, ing_en, ing_ar FROM name_index",
                null,
            ).use { c ->
                val out = ArrayList<Entry>(c.count)
                while (c.moveToNext()) {
                    out.add(
                        Entry(
                            en = c.getString(3) ?: "",
                            ar = if (c.isNull(4)) null else c.getString(4)?.takeIf { it.isNotBlank() },
                            category = c.getString(1) ?: "",
                            rowNo = if (c.isNull(2)) 0L else c.getLong(2),
                            sourceDb = c.getString(0) ?: "",
                            ingEn = if (c.isNull(5)) null else c.getString(5)?.takeIf { it.isNotBlank() },
                            ingAr = if (c.isNull(6)) null else c.getString(6)?.takeIf { it.isNotBlank() },
                        )
                    )
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun seedFromBytesForTest(gz: ByteArray) { entries = parse(gz) }

    /**
     * Test-only reads over the entries the shipped loader parsed on this device, so a device proof can
     * say how many names each department actually has without re-implementing the parser or the load
     * path. It reads [entries]; it does not change them, and [ranked] is untouched.
     */
    internal fun deptCountsForTest(): Map<String, Int> =
        entries.groupingBy { it.dept ?: "" }.eachCount()

    /** Test-only: the first English name in a department, so a proof queries with a real row. */
    internal fun firstNameInDeptForTest(dept: String): String? =
        entries.firstOrNull { it.dept == dept }?.en

    /**
     * The downloaded file, through the one parser that knows both published shapes.
     *
     * This used to read the columns inline, product_id from 8 and the department from 9, which the
     * 7-column file the site publishes does not have: every row then had no department (so no
     * suggestion drew a department label) and no product_id (so every tap took the legacy route).
     * The shape rules live in [NameIndexParser], where a JVM test can feed it both files.
     */
    private fun parse(bytes: ByteArray): List<Entry> =
        NameIndexParser.parse(bytes).map {
            Entry(
                en = it.nameEn,
                ar = it.nameAr,
                category = it.category,
                rowNo = it.rowNo,
                sourceDb = it.sourceDb,
                ingEn = it.ingredientEn,
                ingAr = it.ingredientAr,
                productId = it.productId,
                dept = it.dept,
            )
        }

    /** The names and ingredients shipped inside the app: one short line per catalog row. */
    /**
     * The suggestion source, from the bundle's products section.
     *
     * This used to read a separate 3.24 MB names seed: a second copy of the same names with a worse
     * shape (no product id, no department code) and a parser of its own. The bundle already carries
     * those rows and the join gave every one its id, so the seed is gone and this reads the same
     * catalogue the result list reads. Two seeds meant two answers to the same question.
     */
    private fun readBundle(ctx: Context): List<Entry>? {
        OfflineBundle.load(ctx)
        if (!OfflineBundle.ready) return null
        val rows = OfflineBundle.all()
        val out = ArrayList<Entry>(rows.size)
        for (r in rows) {
            if (r.nameEn.isBlank()) continue
            out += Entry(
                en = r.nameEn,
                ar = r.nameAr?.ifBlank { null },
                category = r.dept ?: "drugs",
                rowNo = r.rowNo,
                sourceDb = "primary",
                ingEn = r.ingEn?.ifBlank { null },
                ingAr = r.ingAr?.ifBlank { null },
                productId = r.productId?.ifBlank { null },
                dept = r.dept,
            )
        }
        return out
    }

    /** Loads the encrypted cache, seeds it from the shipped copy on a first launch, then refreshes it when stale. */
    suspend fun ensure(ctx: Context) = withContext(Dispatchers.IO) {
        ensureMutex.lock()
        try {
            // The catalogue pack carries the name index from static 2026121607 onwards, so the app
            // reads it out of the file it has already opened: no second download, no separate
            // version check, no encrypted copy to age out, and nothing left on the host.
            if (entries.isEmpty()) {
                val fromPack = readFromPack(ctx)
                if (fromPack.isNotEmpty()) {
                    entries = fromPack
                    return@withContext
                }
            }
            val f = File(ctx.filesDir, FILE)
            if (entries.isEmpty() && f.exists()) {
                try {
                    entries = parse(decrypt(f.readBytes()))
                } catch (_: Exception) {
                    // Keep the bad file out of the way; a successful network refresh can replace it.
                    f.delete()
                }
            }
            // The seed answers only while the app has never reached the server. After one successful
            // download the marker exists, so a missing cache sends the app to the network instead of
            // back to a snapshot that is older than the one it already had.
            val everDownloaded = File(ctx.filesDir, DOWNLOADED_MARKER).exists()
            if (entries.isEmpty() && !everDownloaded) {
                val shipped = readBundle(ctx)
                if (!shipped.isNullOrEmpty()) {
                    entries = shipped
                    try {
                        f.writeBytes(encrypt(serialize(shipped)))
                    } catch (_: Exception) {
                        // Searching works from memory even when the cache cannot be written.
                    }
                }
            }

            val now = System.currentTimeMillis()
            val cacheMissingOrStale = !everDownloaded || !f.exists() || now - f.lastModified() > MAX_AGE_MS
            val retryWindowPassed = now - lastRefreshAttemptMs >= RETRY_INTERVAL_MS
            if (cacheMissingOrStale && retryWindowPassed) {
                lastRefreshAttemptMs = now
                // What a first launch actually costs, in the app's own words. Main asked for the size on
                // disk and the first-launch cost, and neither can be measured from a desktop: the walk is
                // 82 network pages and the parse is 81,000 rows on a phone. One line, read from logcat by
                // the emulator harness (tag PdNames).
                val t0 = System.currentTimeMillis()
                var how = "cache"
                try {
                    // The new project's api.name_index is the source now: one row per product, keyed by
                    // product_id, so every entry can open its own record. The old host's static file is
                    // kept only as the offline path, and it writes rows without a product_id.
                    val fromApi = newApiNames()
                    val fresh = fromApi ?: when (val r = fetchStatic(ctx, f)) {
                        is StaticResult.New -> r.entries
                        StaticResult.UpToDate -> null
                        StaticResult.Failed -> fallbackRest(f, now)
                    }
                    how = if (fromApi != null) "api.name_index" else "static"
                    if (fresh != null && fresh.isNotEmpty()) {
                        val tmp = File(ctx.filesDir, "$FILE.tmp")
                        tmp.writeBytes(encrypt(serialize(fresh)))
                        if (tmp.renameTo(f)) {
                            entries = fresh
                            try {
                                File(ctx.filesDir, DOWNLOADED_MARKER).writeText(now.toString())
                            } catch (_: Exception) {
                                // The marker is an optimisation for the next launch, never a correctness need.
                            }
                        } else {
                            tmp.delete()
                        }
                    }
                    android.util.Log.i(
                        "PdNames",
                        "index refresh from $how: ${entries.size} entries, ${System.currentTimeMillis() - t0} ms, " +
                            "file ${f.length()} bytes on disk"
                    )
                } catch (_: Exception) {
                    // Preserve a previously loaded stale cache; the next ensure retries after 15 minutes.
                }
            }
        } finally {
            ensureMutex.unlock()
        }
    }

    private sealed class StaticResult {
        class New(val entries: List<Entry>) : StaticResult()
        object UpToDate : StaticResult()
        object Failed : StaticResult()
    }

    private fun httpGet(url: String, readTimeoutMs: Int): ByteArray? = try {
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = readTimeoutMs
            c.useCaches = false
            c.setRequestProperty("Cache-Control", "no-cache")
            c.setRequestProperty("Accept-Encoding", "identity")
            if (c.responseCode !in 200..299) null else c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    } catch (_: Exception) {
        null
    }

    private fun remoteVersion(): Long? {
        return try {
            // Busted like every other version read: the bare path answered a version three publishes
            // old on the medicines file (pricing agent, 23 Dec 2026), and this file has the same host
            // and the same caching in front of it.
            val body = httpGet(bustUrl(VERSION_URL, System.currentTimeMillis().toString()), 10_000)
                ?.toString(Charsets.UTF_8) ?: return null
            org.json.JSONObject(body).optLong("version", 0L).takeIf { it > 0L }
        } catch (_: Exception) {
            null
        }
    }

    private fun cachedVersion(ctx: Context): Long = try {
        val f = File(ctx.filesDir, VERSION_FILE)
        if (f.exists()) f.readText().trim().toLongOrNull() ?: 0L else 0L
    } catch (_: Exception) {
        0L
    }

    /** The published index: check the version, download the compressed file once, keep it as the cache. */
    private fun fetchStatic(ctx: Context, cache: File): StaticResult {
        val remote = remoteVersion() ?: return StaticResult.Failed
        if (cache.exists() && entries.isNotEmpty() && remote <= cachedVersion(ctx)) {
            // Nothing new. Mark the cache fresh so the version check waits a week instead of retrying.
            cache.setLastModified(System.currentTimeMillis())
            return StaticResult.UpToDate
        }
        // Keyed by the version the check just read, so the bytes and the version cannot disagree.
        val gz = httpGet(bustUrl(INDEX_URL, remote.toString()), 90_000) ?: return StaticResult.Failed
        val parsed = try {
            parse(gz)
        } catch (_: Exception) {
            emptyList()
        }
        if (parsed.isEmpty()) return StaticResult.Failed
        try {
            File(ctx.filesDir, VERSION_FILE).writeText(remote.toString())
        } catch (_: Exception) {
            // The names still load for this run; the next refresh downloads the file again.
        }
        return StaticResult.New(parsed)
    }

    /** Last resort for a phone that has not managed a download in a month: the old paged REST read. */
    /**
     * No REST fallback: the name file comes from our own hosting like the catalogue files, and the
     * owner's rule is that no screen reads a live server. A phone that cannot fetch the file keeps
     * the index it has.
     */
    private suspend fun newApiNames(): List<Entry>? = null

    private suspend fun fallbackRest(cache: File, now: Long): List<Entry>? {
        val age = if (cache.exists()) now - cache.lastModified() else Long.MAX_VALUE
        if (age < REST_FALLBACK_AFTER_MS) return null
        return null
    }

    /**
     * Ranked matches, best first. Literal tiers run in one pass over the index; the spelling tier runs
     * when the literal tiers left room under [limit], over the rows that share a three-letter run with
     * the query and whose length is within one or two edits of it, and it labels every hit it adds as
     * a near match.
     */
    fun ranked(query: String, limit: Int = 12): List<Hit> {
        val q = query.trim()
        if (q.isEmpty() || entries.isEmpty()) return emptyList()
        val ql = q.lowercase()
        val qn = norm(q)
        val qs = ql.replace(" ", "")
        val qsn = qn.replace(" ", "")
        val tiers = Array(5) { ArrayList<Entry>() }
        for (e in entries) {
            val ne = e.enLower
            val na = e.arNorm
            val ie = e.ingEnNorm
            val ia = e.ingArNorm
            if (ne == ql || (na != null && na == qn) || e.enSquash == qs || (e.arSquash != null && e.arSquash == qsn)) {
                tiers[0].add(e); continue
            }
            if (ne.startsWith(ql) || (na != null && na.startsWith(qn)) || e.enSquash.startsWith(qs) || (e.arSquash != null && e.arSquash.startsWith(qsn))) {
                tiers[1].add(e); continue
            }
            if (ne.contains(" $ql") || ne.contains("-$ql") || (na != null && na.contains(" $qn"))) {
                tiers[2].add(e); continue
            }
            if (ie != null && (ie == ql || ie.startsWith(ql) || ie.contains(" $ql") || (ql.length >= 4 && ie.contains(ql)))) {
                tiers[3].add(e); continue
            }
            if (ia != null && (ia == qn || ia.startsWith(qn) || ia.contains(" $qn") || (qn.length >= 4 && ia.contains(qn)))) {
                tiers[3].add(e); continue
            }
            if (ql.length >= 3 && (ne.contains(ql) || (na != null && na.contains(qn)))) tiers[4].add(e)
        }
        val out = ArrayList<Hit>(limit)
        for (t in tiers.indices) {
            for (e in tiers[t]) {
                out.add(Hit(e, t))
                if (out.size >= limit) return out
            }
        }
        if (out.size >= limit || qsn.length < 4) return out
        // A misspelling is not a prefix, so the literal tiers above cannot answer it. This stage
        // does, and every hit it adds is tier 5: the screen shows those as near matches, never as
        // exact ones (his requirement of 20 Dec 2026, «كمان عاوز البحث يتقبل اخطاء الكتابه»).
        //
        // It runs whenever the literal tiers left room, not only when they found nothing: a typo
        // that still matches a shorter name literally used to hide the name he meant.
        //
        // The candidate filter is shared three-letter runs, not a fixed head. The earlier head of
        // the first two characters assumed a typo never touches them, so بنادل could never reach
        // بنادول, and a typo in letter one reached nothing at all. A name one or two edits away
        // always keeps at least one three-letter run of the query.
        val grams = HashSet<String>(qsn.length)
        if (qsn.length < 3) grams.add(qsn) else for (i in 0..qsn.length - 3) grams.add(qsn.substring(i, i + 3))
        val cap = if (qsn.length >= 5) 2 else 1
        val seen = out.mapTo(HashSet<Entry>(out.size * 2)) { it.entry }
        val scored = ArrayList<Pair<Int, Entry>>()
        var scanned = 0
        for (e in entries) {
            if (seen.contains(e)) continue
            val a = e.enSquash
            val b = e.arSquash
            val inEn = Math.abs(a.length - qsn.length) <= cap && sharesGram(a, grams)
            val inAr = b != null && b.isNotEmpty() && Math.abs(b.length - qsn.length) <= cap && sharesGram(b, grams)
            if (!inEn && !inAr) continue
            if (++scanned > NEAR_SCAN_CAP) break
            var d = editDistance(qsn, a, cap)
            if (b != null && b.isNotEmpty()) d = minOf(d, editDistance(qsn, b, cap))
            if (d <= cap) scored.add(d to e)
        }
        scored.sortBy { it.first }
        for ((_, e) in scored) {
            out.add(Hit(e, 5))
            if (out.size >= limit) break
        }
        return out
    }

    /** True when [s] holds any of the query's three-letter runs; the filter before an edit distance. */
    private fun sharesGram(s: String, grams: Set<String>): Boolean {
        if (grams.isEmpty()) return false
        if (s.length < 3) return grams.contains(s)
        for (i in 0..s.length - 3) if (grams.contains(s.substring(i, i + 3))) return true
        return false
    }

    /** Damerau-Levenshtein distance capped at [cap]; returns cap + 1 as soon as it is known to be worse. */
    internal fun editDistance(a: String, b: String, cap: Int): Int {
        val la = a.length
        val lb = b.length
        if (Math.abs(la - lb) > cap) return cap + 1
        var prevPrev: IntArray? = null
        var prev = IntArray(lb + 1) { it }
        for (i in 1..la) {
            val cur = IntArray(lb + 1)
            cur[0] = i
            var best = cur[0]
            for (j in 1..lb) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                val pp = prevPrev
                if (pp != null && i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, pp[j - 2] + 1)
                cur[j] = v
                if (v < best) best = v
            }
            if (best > cap) return cap + 1
            prevPrev = prev
            prev = cur
        }
        return prev[lb]
    }

    /** Best matches first, as plain entries (used by the reminder drug-name search and the suggestion list). */
    fun suggest(query: String, arabic: Boolean, limit: Int = 6): List<Entry> =
        ranked(query, limit * 3)
            .map { it.entry }
            .distinctBy { (if (arabic) (it.ar ?: it.en) else it.en).lowercase() }
            .take(limit)
}
