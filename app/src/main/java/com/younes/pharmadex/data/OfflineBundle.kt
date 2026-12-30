package com.younes.pharmadex.data

import android.content.Context
import com.younes.pharmadex.CategoryLabels
import com.younes.pharmadex.Perf
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * The whole searchable catalogue, on the device.
 *
 * One gzip stream from the site, version-stamped and checksummed exactly like the name index:
 *
 * ```
 * {"format":"pd-bundle","format_version":1,"version":2026121301,"sections":{...}}
 * #products
 * id \t legacy_row \t dept \t name_en \t name_ar \t strength \t form_en \t form_ar \t company_id \t atc \t ing_en \t ing_ar
 * #ingredients
 * #interactions
 * #dose_rules
 * ```
 *
 * Why: search used to be seven server calls per query (one per department). A scan of 83,323 local
 * rows answers in milliseconds and costs no egress, and the database is touched only when the user
 * opens a result for its price, availability and leaflet — which is the rule the owner set on
 * 13 December 2026.
 *
 * The ranking tiers are the name index's, deliberately: exact name, name prefix, word prefix,
 * ingredient, contains. Two search surfaces that rank differently are the bug this avoids.
 */
internal object OfflineBundle {

    class Row(
        val productId: String?,
        val rowNo: Long,
        val dept: String?,
        val nameEn: String,
        val nameAr: String?,
        val strength: String?,
        val formEn: String?,
        val formAr: String?,
        val companyId: String?,
        val atc: String?,
        val ingEn: String?,
        val ingAr: String?,
        /** The company, so the search card can name it beside the form (owner, 16 Dec 2026). */
        val companyEn: String? = null,
        val companyAr: String? = null,
        /** The cheapest current pack price, which is the price the card shows. */
        val priceEgp: Double? = null,
        /** The size of that same pack, so the price and the size describe one box. */
        val packEn: String? = null,
        val packAr: String? = null,
        /** The canonical form code behind [formEn], so the glyph is chosen by code and not by text. */
        val formCode: String? = null,
        /**
         * Which cosmetic bucket the pack put this row in: "makeup", "care", or "unknown".
         * Null for everything that is not a cosmetic. The pack computes it; the app never guesses
         * from the name (owner, 28 Dec 2026: makeup is hidden by default, and a wrong guess would
         * hide a real medicine).
         */
        val bucket: String? = null,
    ) {
        /**
         * The lowercase name and ingredient, computed once when the bundle is parsed.
         *
         * The scan used to call `nameEn.lowercase()` for every one of 83,323 rows on every keystroke,
         * and `ingEn.lowercase()` for every row that fell through to the third tier - two fresh
         * strings per row per character typed. The comparison is unchanged, because these are the same
         * strings `lowercase()` produced; only the moment they are produced moved.
         */
        val nameEnLower: String = nameEn.lowercase()
        /** The Arabic name normalized once, so Arabic queries match regardless of alef/teh marbuta forms. */
        val nameArLower: String? = nameAr?.let { normalizeAr(it) }
        val ingEnLower: String? = ingEn?.lowercase()
        val ingArLower: String? = ingAr?.let { normalizeAr(it) }
        /** The name with its spaces removed, computed once, for the spelling tier. */
        val enSquash: String = nameEnLower.replace(" ", "")
        val arSquash: String? = nameArLower?.replace(" ", "")
        /**
         * The same Arabic name with every alef removed.
         *
         * The catalogue spells Panadol «بانادول» and he types «بنادول»; one letter of difference that
         * no exact, prefix or contains test forgives, and it matched one unrelated product instead of
         * Panadol (his QA pass, 20 Dec 2026). Arabic writes the long alef in the middle of a word or
         * leaves it out, and the two spellings are the same word, so both sides are compared with it
         * removed. Computed once, here, like the other folded forms.
         */
        val arFold: String? = arSquash?.replace("ا", "")
        /**
         * The strings the spelling tier compares against: the name, and each ingredient on its own.
         *
         * A misspelling is as often an ingredient as a brand - his session on 20 Dec 2026 typed
         * "paracetmol" and got nothing, because the tier only ever looked at the brand name. The
         * ingredients are split here, once, rather than for every row on every keystroke.
         */
        val nearTokens: List<String> = run {
            val out = ArrayList<String>(6)
            if (enSquash.isNotEmpty()) out.add(enSquash)
            arSquash?.let { if (it.isNotEmpty()) out.add(it) }
            for (s in listOf(ingEnLower, ingArLower)) {
                if (s == null) continue
                for (t in s.split('|', ' ', ',', '/', '-')) {
                    val x = t.replace(" ", "")
                    if (x.length >= 3 && x != enSquash && !out.contains(x)) out.add(x)
                }
            }
            out
        }
    }

    private const val FILE = "bundle.v1.gz"
    private const val VERSION_FILE = "bundle.v1.version"

    /**
     * The signature slot. Empty until the owner's public key exists (13 Dec 2026: the private half
     * can only be placed in the repository's Actions secrets by hand, so the key is not made yet).
     * While it is empty the bundle is trusted on its sha256 over HTTPS, and the seed inside the APK is
     * covered by the APK signature. Filling it in is a one-line change here plus a call to [verify].
     */
    private const val BUNDLE_PUBLIC_KEY_B64 = "" // TODO: owner's ECDSA P-256 public key

    /** The version the phone holds, or 0 when it holds nothing. */
    fun storedVersion(ctx: Context): Long =
        try { File(ctx.filesDir, VERSION_FILE).readText().trim().toLong() } catch (_: Exception) { 0L }

    @Volatile private var rows: List<Row> = emptyList()

    val ready: Boolean get() = rows.isNotEmpty()

    /** Every product row, for the code that used to read a separate names seed. */
    fun all(): List<Row> = rows

    @Volatile private var byId: Map<String, Row>? = null
    @Volatile private var byRowNo: Map<Long, Row>? = null

    /** The row for a product id, from the device. Null when the bundle does not hold it. */
    fun rowFor(productId: String): Row? {
        val current = rows
        if (current.isEmpty()) return null
        val idx = byId ?: synchronized(this) {
            byId ?: buildMap(current.size) {
                for (r in current) {
                    val id = r.productId
                    if (!id.isNullOrBlank()) put(id, r)
                }
            }.also { byId = it }
        }
        return idx[productId]
    }

    /** The row for a numeric rowNo/rowid, from the device. Null when the bundle does not hold it. */
    fun rowForRowNo(rowNo: Long): Row? {
        if (rowNo <= 0L) return null
        val current = rows
        if (current.isEmpty()) return null
        val idx = byRowNo ?: synchronized(this) {
            byRowNo ?: buildMap(current.size) {
                for (r in current) {
                    if (r.rowNo > 0L) put(r.rowNo, r)
                }
            }.also { byRowNo = it }
        }
        return idx[rowNo]
    }

    fun reset() = synchronized(this) {
        rows = emptyList()
        byId = null
        byRowNo = null
    }
    val size: Int get() = rows.size

    fun parse(bytes: ByteArray): List<Row> =
        GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).useLines { parse(it) }

    fun parse(lines: Sequence<String>): List<Row> {
        val out = ArrayList<Row>(90000)
        var section = ""
        var first = true
        for (line in lines) {
            if (first) { first = false; continue }        // the JSON header
            if (line.startsWith("#")) { section = line.substring(1).trim(); continue }
            if (section != "products" || line.isBlank()) continue
            val p = line.split('\t')
            if (p.size < 12) continue
            val rowNo = p[1].trim().toLongOrNull() ?: 0L
            val nameEn = p[3].trim()
            if (nameEn.isBlank()) continue
            out += Row(
                productId = p[0].trim().takeIf { it.isNotEmpty() },
                rowNo = rowNo,
                dept = p[2].trim().takeIf { it.isNotEmpty() }?.let { CategoryLabels.normalizeDepartment(it) },
                nameEn = nameEn,
                nameAr = p[4].trim().takeIf { it.isNotEmpty() },
                strength = p[5].trim().takeIf { it.isNotEmpty() },
                formEn = p[6].trim().takeIf { it.isNotEmpty() },
                formAr = p[7].trim().takeIf { it.isNotEmpty() },
                companyId = p[8].trim().takeIf { it.isNotEmpty() },
                atc = p[9].trim().takeIf { it.isNotEmpty() },
                ingEn = p[10].trim().takeIf { it.isNotEmpty() },
                ingAr = p[11].trim().takeIf { it.isNotEmpty() },
                companyEn = p.getOrNull(12)?.trim()?.takeIf { it.isNotEmpty() },
                companyAr = p.getOrNull(13)?.trim()?.takeIf { it.isNotEmpty() },
                priceEgp = p.getOrNull(14)?.trim()?.toDoubleOrNull(),
                packEn = p.getOrNull(15)?.trim()?.takeIf { it.isNotEmpty() },
                packAr = p.getOrNull(16)?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
        return out
    }

    /**
     * Fetch the version file, download the bundle only when it is newer, and keep the copy the search
     * reads. Returns the version now on the device.
     *
     * The version file is a few hundred bytes and the bundle is a few megabytes, so the phone asks the
     * cheap question on every launch and pays for the big answer only when the answer changed — the
     * same contract the name index already uses. A download is only accepted when its sha256 matches
     * the one the version file states, so a truncated or swapped file is discarded rather than parsed.
     */
    /**
     * Nothing to fetch any more. The catalogue this used to download as a bundle is one of the three
     * files [DeviceDb] owns now, with its own version file and its own date, so this only makes sure
     * the rows are loaded and answers with the version of the static file on the phone.
     *
     * Kept because callers ask it; it no longer makes a request of its own.
     */
    suspend fun ensure(ctx: Context): Long = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        load(ctx)
        DeviceDb.storedVersion(ctx, DeviceDb.Part.Medicines)
    }

    class Meta(val version: Long, val bytes: Long, val sha256: String)

    /** The version file: `{"version":2026121301,"bytes":3304277,"sha256":"..."}`. */
    fun parseVersion(text: String): Meta? = try {
        val o = org.json.JSONObject(text)
        val v = o.optLong("version", 0L)
        if (v <= 0L) null else Meta(v, o.optLong("bytes", 0L), o.optString("sha256", "").trim())
    } catch (_: Exception) { null }

    fun sha256Hex(bytes: ByteArray): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /**
     * Load the rows from the static file on the phone. Never the network, and never an asset: the
     * seed that used to ship inside the APK is gone, so a phone with no database has no rows and
     * [ready] is false, which is what the search screen turns into a download prompt.
     *
     * One query, measured at 0.44 s for all 81,191 rows with their ingredients on a desktop core;
     * on a phone that is the same order as parsing the 10.7 MiB gzip this replaces.
     */
    fun load(ctx: Context) = synchronized(this) {
        if (rows.isNotEmpty()) return
        val tLoad = System.currentTimeMillis()
        PdTrace.note("bundle.load", "start: reading the whole catalogue into memory")
        val db = DeviceDb.openSearch(ctx) ?: run {
            PdTrace.note("bundle.load", "no handle after ${System.currentTimeMillis() - tLoad}ms")
            return
        }
        val loaded = try { readAll(db, DeviceDb.pricePrefix(ctx)) } catch (_: Exception) { emptyList() }
        PdTrace.note("bundle.load", "rows=${loaded.size} in ${System.currentTimeMillis() - tLoad}ms")
        rows = loaded
        searchHandle = db
        ftsReady = try {
            db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='product_fts'", null)
                .use { it.moveToFirst() }
        } catch (_: Exception) {
            false
        }
        byId = null
        byRowNo = null
        // A new catalogue invalidates everything the last search knew about the old one.
        sortedEnIdx = IntArray(0)
        sortedArIdx = IntArray(0)
        lastQuery = ""
        lastCandidates = null
        // Build the two sorted name arrays here, on the IO thread that is already loading the
        // catalogue, instead of on the first search. He sees search sometimes fast and sometimes
        // slow (his report of 20 Dec 2026), and this is one of the two one-off costs the first
        // keystroke was paying: two sorts of 97,639 rows, measured at about 78 ms on a desktop
        // core, which is several times that on a phone.
        if (rows.isNotEmpty()) {
            Perf.begin("bundle-sort")
            sortedArrays()
            Perf.end("bundle-sort")
        }
    }

    /**
     * One statement: the catalogue is the medicines pack with prices attached, and there is no static
     * file to fall back to (owner's decision, 17 Dec 2026). A phone without the medicines pack shows
     * the download state instead of an older copy.
     */
    private fun catalogueSql(prefix: String): String =
        CATALOGUE_SQL.replace(
            "/*PRICE_COLS*/",
            if (DeviceDb.hasSearchPacks()) priceCols(prefix) else "NULL, NULL, NULL",
        )

    /**
     * The projection, for a test that runs it against a schema. Test-only: the app reads it through
     * [catalogueSql] and never calls this. It exists because the defect it guards against - a
     * projection that names a column the pack does not have - cannot be seen without running the
     * statement against a schema.
     */
    internal fun catalogueSqlForTest(): String = catalogueSql("prices.")

    /**
     * Whether an empty result means "the catalogue could not be read" rather than "nothing matched".
     *
     * A query that throws and a query that finds nothing both come back as zero rows, and the screen
     * draws the second one as "No matches for <query>" - a statement about the catalogue that nobody
     * made. When every tier that ran failed, the honest answer is that we do not know.
     */
    internal fun searchIsUnreadable(rowCount: Int, failedTiers: Int): Boolean =
        rowCount == 0 && failedTiers > 0

    private fun readAll(db: DeviceDb.DbHandle, prefix: String): List<Row> {
        val out = ArrayList<Row>(90_000)
        db.rawQuery(catalogueSql(prefix).replace("/*WHERE*/", "").replace("/*LIMIT*/", ""), null).use { c ->
            while (c.moveToNext()) out.add(rowFrom(c))
        }
        return out
    }

    /** One row of [CATALOGUE_SQL] - the projection order below must match it. */
    private fun rowFrom(c: android.database.Cursor): Row = Row(
        productId = if (c.isNull(0)) null else c.getString(0),
        rowNo = c.getLong(1),
        dept = if (c.isNull(2)) null else c.getString(2),
        nameEn = c.getString(3) ?: "",
        nameAr = if (c.isNull(4)) null else c.getString(4),
        strength = if (c.isNull(5)) null else c.getString(5),
        formEn = if (c.isNull(6)) null else c.getString(6),
        formAr = if (c.isNull(7)) null else c.getString(7),
        companyId = if (c.isNull(8)) null else c.getString(8),
        atc = if (c.isNull(9)) null else c.getString(9),
        ingEn = if (c.isNull(10)) null else c.getString(10),
        ingAr = if (c.isNull(11)) null else c.getString(11),
        companyEn = if (c.isNull(12)) null else c.getString(12),
        companyAr = if (c.isNull(13)) null else c.getString(13),
        priceEgp = if (c.isNull(14)) null else c.getDouble(14),
        packEn = if (c.isNull(15)) null else c.getString(15),
        packAr = if (c.isNull(16)) null else c.getString(16),
        formCode = if (c.isNull(17)) null else c.getString(17),
    )

    /** The card's row, read from the search index's own table. */
    internal fun rowFromIndex(c: android.database.Cursor): Row {
        // By column name, never by position. The projection above selects co_en/co_ar before
        // ing_en/ing_ar, and a positional read had them the other way round: every card showed the
        // company where the ingredient belongs, and the logo lookup was handed
        // "Amoxicillin, Clavulanic Acid" for an Augmentin card and found no mark (his card,
        // 23 Dec 2026). A name cannot be reordered by a later edit to the SELECT.
        fun text(name: String): String? {
            val i = c.getColumnIndex(name)
            return if (i < 0 || c.isNull(i)) null else c.getString(i)
        }
        fun number(name: String): Double? {
            val i = c.getColumnIndex(name)
            return if (i < 0 || c.isNull(i)) null else c.getDouble(i)
        }
        fun long(name: String): Long {
            val i = c.getColumnIndex(name)
            return if (i < 0 || c.isNull(i)) 0L else c.getLong(i)
        }
        return Row(
            productId = text("pd_med"),
            rowNo = long("row_no"),
            dept = text("dept"),
            nameEn = text("name_en") ?: "",
            nameAr = text("name_ar"),
            strength = text("strength"),
            formEn = text("form_en"),
            formAr = text("form_ar"),
            companyId = null,
            atc = null,
            companyEn = text("co_en"),
            companyAr = text("co_ar"),
            ingEn = text("ing_en"),
            ingAr = text("ing_ar"),
            priceEgp = number("price"),
            packEn = text("pack_size"),
            packAr = text("pack_size"),
            formCode = null,
            bucket = text("bucket"),
        )
    }

    /** The card's row for one catalogue row. */
    private fun toSearchIdxRow(r: Row): SearchIdxRow = SearchIdxRow(
        category = r.dept ?: "drugs",
        rowNo = r.rowNo,
        productId = r.productId,
        tradeNameEn = r.nameEn,
        tradeNameAr = r.nameAr,
        sEn = r.strength,
        sAr = r.strength,
        shortFormEn = r.formEn,
        shortFormAr = r.formAr,
        ingredientEn = r.ingEn,
        ingredientAr = r.ingAr,
        companyEn = r.companyEn,
        companyAr = r.companyAr,
        packSizeEn = r.packEn?.let { PackSize.of(it, r.formEn) },
        packSizeAr = r.packAr?.let { PackSize.of(it, r.formAr ?: r.formEn) },
        formCode = r.formCode,
        bucket = r.bucket,
        // The card pulls the first number out of this string, so a plain two-decimal value is what it
        // wants. Null when the product has no current price, and the card shows none.
        price = r.priceEgp?.let { v ->
            if (v % 1.0 == 0.0) String.format(java.util.Locale.US, "%.0f", v)
            else String.format(java.util.Locale.US, "%.2f", v)
        },
    )

    /**
     * Every product with its department, form and ingredients in one pass. The group-by is faster
     * than two correlated subqueries per row (0.44 s against 0.81 s for 81,191 rows) and returns the
     * same ingredients, joined with " | " so one product's list stays one string.
     */

    /**
     * The same result list, straight out of the catalogue file.
     *
     * The in-memory path needs every one of the 81,091 rows loaded first - the load query alone is
     * 556 ms on this machine and several times that through SQLCipher on a phone - so the first
     * keystroke after launch waited seconds for a scan it then finished in tens of milliseconds. The
     * tiers here are the same tiers in the same order, with the same priced-first ordering, so what
     * the user sees does not change; only the path does.
     *
     * Early exit is safe only in one direction: a later tier can never place a row above an earlier
     * tier's row, so once the collected set already holds [limit] rows that carry a price, nothing
     * still to come can enter the top [limit]. Anything short of that keeps running the tiers, which
     * is what protects a priced row that only appears at the last tier.
     *
     * Null when there is no catalogue file, so the caller can fall back to the in-memory copy.
     */
    /**
     * Runs one statement with a wall clock of its own.
     *
     * A statement that picks a scan on the encrypted pack can take minutes, and until now nothing
     * could stop it: the search gave up at eight seconds but the statement kept the connection, so
     * every later keystroke queued behind a query nobody wanted (his trace, 23 Dec 2026: open in
     * 0 ms, then no line at all). The cancel is the interruption SQLCipher's rawQuery accepts.
     *
     * Returns null when the statement was cancelled, so the caller can say which one it was.
     */
    /**
     * The statements a search has running right now, so the screen can stop the one it no longer
     * wants. Cancelling the coroutine does not stop a statement that is already inside SQLite: the
     * statement returns when it returns, and until then the next keystroke queues behind it (his
     * 23 Dec 2026 trace). This is the handle that actually interrupts it.
     */
    private val liveStatements: MutableSet<android.os.CancellationSignal> =
        java.util.Collections.newSetFromMap(
            java.util.concurrent.ConcurrentHashMap<android.os.CancellationSignal, Boolean>(),
        )

    /** Cancels every search statement in flight. The screen calls this before starting a new one. */
    fun cancelSearches() {
        for (s in liveStatements) runCatching { s.cancel() }
        liveStatements.clear()
    }

    private inline fun <T> boundedStatement(
        label: String,
        capMs: Long,
        body: (android.os.CancellationSignal) -> T,
    ): T? {
        val signal = android.os.CancellationSignal()
        val timer = Thread {
            try {
                Thread.sleep(capMs)
            } catch (_: InterruptedException) {
                return@Thread
            }
            if (!signal.isCanceled) {
                PdTrace.note("search.sql", "$label cancelled at ${capMs}ms")
                signal.cancel()
            }
        }
        timer.isDaemon = true
        timer.start()
        liveStatements.add(signal)
        return try {
            body(signal)
        } finally {
            liveStatements.remove(signal)
            timer.interrupt()
        }
    }

    /** How long one search statement may run before it is interrupted. */
    private const val STATEMENT_CAP_MS = 2_500L

    /**
     * [availabilityOrder] makes the owner's order the whole answer: a wide candidate list is cut
     * after the ordering, so availability decides inside a band instead of after the cut. The card
     * passes true; the other callers keep the plain tier order they had.
     */
    fun searchFromDb(
        ctx: Context,
        query: String,
        dept: String?,
        limit: Int = 80,
        availabilityOrder: Boolean = false,
    ): List<SearchIdxRow>? {
        val tSearch = System.currentTimeMillis()
        // The search index and nothing else. The medicines pack is read when a product page opens;
        // a search never touches it, so a search cannot be slowed down by a 286 MB file or by
        // whatever else is reading it (main, 23 Dec 2026).
        val db = DeviceDb.openSearchIndex(ctx) ?: run {
            PdTrace.note("search", "no index pack on the phone after ${System.currentTimeMillis() - tSearch}ms")
            return null
        }
        PdTrace.done("search.open", tSearch, "len=${query.length}")
        // A wall clock for the whole statement set. The statements below are cheap on purpose: each
        // tier reads ids from the index and nothing else, and the expensive projection - the joins,
        // the ingredients, the price subqueries - runs once, for the rows that will actually be drawn
        // (main, 23 Dec 2026: tier 0 returned 3 rows in 730 ms and tier 2 returned 11 in 2419 ms,
        // which was the projection being paid per tier, not the search being slow).
        val deadline = tSearch + 6_000L
        val q = query.trim()
        if (q.isEmpty()) return null
        val ql = normalizeAr(q)
        val target = dept?.let { CategoryLabels.normalizeDepartment(it) }
        var failedTiers = 0
        var timedOutTiers = 0
        var loggedPlan = false
        var firstFailure: String? = null

        // The stages and their SQL are in SearchIds; this only runs them, on a clock.
        val exec = SearchIds.Exec { stage, sql, args, onRow ->
            val indexed = stage == "exact" || stage == "prefix"
            if ((indexed || stage == "fts") && System.currentTimeMillis() > deadline) {
                PdTrace.note("search", "$stage skipped, budget spent at ${System.currentTimeMillis() - tSearch}ms")
                return@Exec
            }
            // A pack without product_fts, or without the near-match columns, is not a failed search.
            val counted = indexed || stage == "suggest"
            val tStage = System.currentTimeMillis()
            var n = 0
            PdTrace.note("search.sql", "$stage start cap=${STATEMENT_CAP_MS}ms")
            if (stage == "exact" && !loggedPlan) {
                loggedPlan = true
                runCatching {
                    boundedStatement("plan", 1_500L) { signal ->
                        db.rawQuery("EXPLAIN QUERY PLAN " + sql, args.toTypedArray(), signal).use { c ->
                            val plan = StringBuilder()
                            while (c.moveToNext()) {
                                plan.append(c.getString(c.columnCount - 1)).append(" | ")
                            }
                            PdTrace.note("search.sql", "plan exact: ${plan.toString().take(400)}")
                        }
                    }
                }
            }
            try {
                boundedStatement(stage, STATEMENT_CAP_MS) { signal ->
                    db.rawQuery(sql, args.toTypedArray(), signal).use { c ->
                        while (c.moveToNext()) {
                            onRow(List(c.columnCount) { c.getString(it) })
                            n++
                        }
                    }
                }
            } catch (e: android.os.OperationCanceledException) {
                if (counted) timedOutTiers++
                PdTrace.note("search.sql", "$stage cancelled at ${System.currentTimeMillis() - tStage}ms")
            } catch (e: Exception) {
                if (counted) {
                    failedTiers++
                    if (firstFailure == null) firstFailure = e.message ?: e::class.java.simpleName
                }
                android.util.Log.w("PdPackRead", "catalogue search $stage failed: ${e.message}")
            }
            PdTrace.note("search.sql", "$stage ${System.currentTimeMillis() - tStage}ms rows=$n")
            // The trigram stage now runs on every query of three characters or more, so its cost is
            // reported by name: a device session can say what it adds instead of us guessing.
            if (stage == "fts") {
                PdTrace.note("search.fts", "rows=$n in ${System.currentTimeMillis() - tStage}ms limit=${args.lastOrNull()}")
            }
        }
        // Ids and the stage that found each one. No row is built until the stages are done.
        // A wider window when availability decides inside the band: the cut comes after the
        // ordering, so the candidates have to be more than the number of rows that will be drawn.
        val candidateLimit = if (availabilityOrder) (limit * 3).coerceAtMost(240) else limit
        // Nothing the stages do may reach the screen as a failure: a stage that throws leaves the
        // rows it already delivered, and a search that cannot answer says "no results", never
        // "database connection failed" (owner's device, 27 Dec 2026).
        val hits = try {
            SearchIds.collect(ql, target, candidateLimit, exec)
        } catch (e: Exception) {
            PdTrace.note("search.error", "collect threw: ${e.message}")
            emptyList()
        }
        if (hits.isEmpty()) {
            if (searchIsUnreadable(0, failedTiers + timedOutTiers)) {
                PdTrace.done("search", tSearch, "unreadable failedTiers=$failedTiers timedOut=$timedOutTiers")
                return null
            }
            PdTrace.done("search", tSearch, "rows=0 len=${query.length}")
            return emptyList()
        }
        val stageOf = HashMap<String, SearchIds.Stage>(hits.size * 2)
        for (h in hits) stageOf[h.productId] = h.stage
        // One projection, for the rows that may be drawn: the ids the stages chose.
        val wanted = hits.map { it.productId }.take(candidateLimit.coerceAtMost(240))
        val tFetch = System.currentTimeMillis()
        val built = HashMap<String, Row>(wanted.size * 2)
        try {
            val marks = wanted.joinToString(",") { "?" }
            // One table, the columns the card draws, no join and no subquery: on the index pack this
            // is a handful of pages, whatever the catalogue's size.
            // bucket rides along with the drawn columns: the makeup filter reads it off these rows,
            // and a projection without it left every result looking like a medicine, so the hidden
            // count stayed zero and the filter had nothing to show (29 Dec 2026).
            val sql = "SELECT pd_med, row_no, dept, name_en, name_ar, strength, form_en, form_ar, " +
                "co_en, co_ar, ing_en, ing_ar, price, pack_size, bucket FROM search_row WHERE pd_med IN ($marks)"
            PdTrace.note("search.sql", "fetch start rows=${wanted.size}")
            boundedStatement("fetch", STATEMENT_CAP_MS * 2) { signal ->
                db.rawQuery(sql, wanted.toTypedArray(), signal).use { c ->
                    while (c.moveToNext()) {
                        val r = rowFromIndex(c)
                        r.productId?.let { built[it] = r }
                    }
                }
            }
            PdTrace.note("search.sql", "fetch ${System.currentTimeMillis() - tFetch}ms rows=${built.size}")
        } catch (e: Exception) {
            failedTiers++
            if (firstFailure == null) firstFailure = e.message ?: e::class.java.simpleName
            android.util.Log.w("PdPackRead", "catalogue fetch failed: $firstFailure")
        }
        if (built.isEmpty() && searchIsUnreadable(0, failedTiers + timedOutTiers)) {
            PdTrace.done("search", tSearch, "unreadable failedTiers=$failedTiers timedOut=$timedOutTiers")
            return null
        }
        // The owner's order, then the cut: band first, and inside a band availability when the caller
        // asked for it. Availability is read for the candidates, not for the drawn rows, or the
        // ordering would only be able to reorder what the cut had already decided (27 Dec 2026).
        val avail = if (availabilityOrder) StaticCatalog.availabilityBatch(ctx, wanted) else emptyMap()
        val out = SearchIds.sortForDisplay(
            wanted.mapNotNull { built[it] }.map { row ->
                val base = toSearchIdxRow(row)
                val a = avail[row.productId ?: ""]
                val r = if (a != null) base.copy(availStatus = a.status, availPct = a.pct) else base
                // The band and the near-match flag ride on the row: the screen re-sorts the list when
                // the filters are applied, and it has to be able to keep the bands apart. A trigram
                // hit is put in its band by reading the name, so a name that contains the query is
                // not ranked with the ingredients (27 Dec 2026).
                val stage = SearchIds.refine(
                    stageOf[row.productId ?: ""] ?: SearchIds.Stage.EXACT,
                    row.nameEn, row.nameAr, ql,
                )
                r.matchBand = stage.rank
                r.nearMatch = stage == SearchIds.Stage.NEAR
                r
            },
        ).take(limit)
        PdTrace.done(
            "search", tSearch,
            "rows=${out.size} candidates=${wanted.size} failedTiers=$failedTiers timedOut=$timedOutTiers len=${query.length}",
        )
        return out
    }

    /** The projection the in-memory loader uses, with a WHERE and a LIMIT the caller supplies. */
    /**
     * One statement for both callers: the in-memory load and the per-keystroke search.
     *
     * The row spine is the static file - row number, company, atc, strength, ingredients and
     * department all come from it, so a phone that updates keeps its row numbers, its deep links and
     * the community keys. The medicines pack supplies the canonical names and, where it is safe, the
     * form; the prices pack supplies the price and the pack text. The inner join on product_id is
     * what matches the result list to the medicines pack: 1,779 static rows have no medicines row
     * and drop out, and every one of them is accounted for.
     *
     * The form comes from medicines only when it refines or renames the same physical form, or when
     * static had none. Where medicines would move a product to a different form, or to a less
     * specific one, static's form stays: the pack's form assignment has a class of row-offset errors
     * under audit, and a wrong glyph is worse than a stale one. The form is never blank.
     */
    /**
     * The three columns that live in the prices pack, which attaches as the `prices` schema. They
     * are spliced into [CATALOGUE_SQL] only when that pack is attached: a phone without it used to
     * lose the whole catalogue statement to "no such table: prices.product_pack_price", which is a
     * product list that disappears because a price is missing.
     */
    private const val PRICE_COLS = """
               (SELECT ps.price_from_egp FROM {PRICES}product_price_summary ps
                 WHERE ps.pd_med = p.pd_med),
               (SELECT pk.pack_description_en FROM {PRICES}product_pack_price pk
                 WHERE pk.pd_med = p.pd_med AND pk.is_current = 1 AND pk.price_egp > 0
                 ORDER BY pk.price_egp ASC LIMIT 1),
               (SELECT pk.pack_description_ar FROM {PRICES}product_pack_price pk
                 WHERE pk.pd_med = p.pd_med AND pk.is_current = 1 AND pk.price_egp > 0
                 ORDER BY pk.price_egp ASC LIMIT 1)"""

    /** [PRICE_COLS] with the price tables resolved in whichever file actually holds them. */
    private fun priceCols(prefix: String): String = PRICE_COLS.replace("{PRICES}", prefix)

    private const val CATALOGUE_SQL = """
        SELECT p.pd_med,
               (SELECT CAST(pi2.value AS INTEGER) FROM product_identifier pi2
                 WHERE pi2.scheme = 'legacy_row_id' AND pi2.pd_med = p.pd_med LIMIT 1),
               d.code, p.trade_name_en, p.trade_name_ar,
               -- The strength the row shows. strength_display is the field the pipeline writes for
               -- display, and for a large part of the catalogue it is empty while strength_value and
               -- strength_unit hold the number (the cosmetics rows especially). The search result then
               -- printed the name and nothing else, which is what Moa reported on 1.0.23 (20 Dec 2026).
               -- The display field still wins when it has a value: it carries the form the pipeline
               -- chose, and a composed value never overwrites it.
               coalesce(
                 nullif(trim(p.strength_display), ''),
                 case
                   when p.strength_value is not null and p.strength_unit is not null
                        and trim(p.strength_unit) <> ''
                     then trim(printf('%.10g', p.strength_value)) || ' ' || trim(p.strength_unit)
                   when p.strength_value is not null
                     then trim(printf('%.10g', p.strength_value))
                 end
               ),
               coalesce(p.dosage_form_std_en, df.name_en),
               coalesce(p.dosage_form_std_ar, df.name_ar),
               p.company_id, p.atc_code,
               group_concat(i.inn_name, ' | '), group_concat(i.inn_name_ar, ' | '),
               co.name_en, co.name_ar,
               /*PRICE_COLS*/,
               df.code
        FROM product p
        LEFT JOIN department d ON d.department_id = p.department_id
        LEFT JOIN dosage_form df ON df.dosage_form_id = p.dosage_form_id
        LEFT JOIN company co ON co.company_id = p.company_id
        LEFT JOIN product_ingredient pi ON pi.pd_med = p.pd_med
        LEFT JOIN ingredient i ON i.pd_ing = pi.pd_ing
        /*WHERE*/
        GROUP BY p.pd_med
        /*LIMIT*/
    """

    /**
     * Every product in one therapeutic class, whole.
     *
     * A class is an active ingredient, and the search index's `ing_key` is the column that holds it,
     * so this is the same predicate the directory card counts with
     * ([TherapeuticCounts.MATCH]) - which is the point: the number on the card and the number at the
     * top of this list are one query, and a tap can no longer open a list shorter than the card
     * promised (his defect, 24 Dec 2026: "مكتوب عنده ٢٠٠ حاجة، تلاقي القايمة فاتحة ٤-٥ أصناف بس").
     *
     * No LIMIT and no paging: the owner asked for the whole group, and the biggest class in the pack
     * is a few hundred rows, which one statement answers. The rows come back in name order so the
     * list reads like a shelf rather than like a ranking.
     *
     * Null means the pack could not be read, which the screen says instead of drawing an empty list
     * as if the class had nothing in it.
     */
    fun productsByIngredient(ctx: Context, seed: String): List<SearchIdxRow>? {
        if (seed.trim().isEmpty()) return null
        val db = DeviceDb.openSearchIndex(ctx) ?: return null
        return try {
            val out = ArrayList<Row>(512)
            db.rawQuery(
                "SELECT * FROM search_row WHERE " + TherapeuticCounts.MATCH + " ORDER BY name_key, name_en",
                arrayOf(TherapeuticCounts.likeArg(seed)),
            ).use { c ->
                while (c.moveToNext()) out.add(rowFromIndex(c))
            }
            out.map { toSearchIdxRow(it) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Every product of one ATC group, whole - the page behind a row on the therapeutic directory.
     *
     * The directory counts its rows on the medicines pack (`atc_code`), and this list is the same
     * prefix read through the search index: the products are picked in the pack, then their cards are
     * read from the index by their own ids, so the number on the row and the list behind it are one
     * set (his rule, 25 Dec 2026). A pack that carries no ATC code answers null, never an empty list
     * that looks like "no products".
     */
    fun productsByAtc(ctx: Context, code: String): List<SearchIdxRow>? {
        val prefix = code.trim().uppercase()
        if (prefix.length < 3) return null
        val meds = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val ids = ArrayList<String>(1024)
        try {
            meds.rawQuery(
                "SELECT pd_med FROM product WHERE atc_code LIKE ? ORDER BY trade_name_en",
                arrayOf(prefix + "%"),
            ).use { c -> while (c.moveToNext()) ids.add(c.getString(0).orEmpty()) }
        } catch (_: Exception) {
            return null
        }
        if (ids.isEmpty()) return emptyList()
        val index = DeviceDb.openSearchIndex(ctx) ?: return null
        return try {
            val wanted = ids.toHashSet()
            val out = ArrayList<Row>(ids.size)
            index.rawQuery("SELECT * FROM search_row", null).use { c ->
                while (c.moveToNext()) {
                    val r = rowFromIndex(c)
                    if (r.productId in wanted) out.add(r)
                }
            }
            out.sortedBy { it.nameEn }.map { toSearchIdxRow(it) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Every product one company makes, whole - the company page behind a tile in the companies rail.
     *
     * Same shape as [productsByIngredient] and for the same reason: the rail's number and the list a
     * tap opens are one predicate (the company key), so the two cannot disagree on screen (his
     * defect, 24 Dec 2026: the section did not filter by company at all).
     */
    /**
     * Every product of one dosage form, whole.
     *
     * The forms screen groups by the app's own FormKind and each row opens this list. The index
     * carries the pack's standard form in `form_en`, which is the column the grouping counted, so the
     * number on the row and the list behind it are one query - the same rule the class and company
     * pages follow.
     */
    fun productsByForm(ctx: Context, formEn: String): List<SearchIdxRow>? {
        if (formEn.trim().isEmpty()) return null
        val db = DeviceDb.openSearchIndex(ctx) ?: return null
        return try {
            val out = ArrayList<Row>(512)
            db.rawQuery(
                "SELECT * FROM search_row WHERE TRIM(form_en) = ? ORDER BY name_key, name_en",
                arrayOf(formEn.trim()),
            ).use { c ->
                while (c.moveToNext()) out.add(rowFromIndex(c))
            }
            out.map { toSearchIdxRow(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun productsByCompany(ctx: Context, key: String): List<SearchIdxRow>? {
        if (key.trim().isEmpty()) return null
        val db = DeviceDb.openSearchIndex(ctx) ?: return null
        val aliases = CompanyKey.splitRouteKey(key).ifEmpty { listOf(key) }
        val needle = aliases.map { CompanyKey.canonical(it) }.filter { it.length >= 3 }.minByOrNull { it.length }
            ?: return emptyList()
        return try {
            val out = ArrayList<Row>(1024)
            // The SQL narrows the scan to a superset - a substring of the company's own key - and
            // CompanyKey decides: a company whose key merely contains these letters is not swept in,
            // and every spelling of one company lands on the same page. Every department is
            // included, because this page is the company's whole catalogue, not its medicines only.
            db.rawQuery(
                "SELECT * FROM search_row WHERE " + TherapeuticCounts.COMPANY_MATCH + " ORDER BY name_key, name_en",
                arrayOf("%" + needle.take(4) + "%"),
            ).use { c ->
                while (c.moveToNext()) {
                    val r = rowFromIndex(c)
                    val raw = r.companyEn?.takeIf { it.isNotBlank() }
                        ?: r.companyAr?.takeIf { it.isNotBlank() }
                        ?: r.companyId
                    if (CompanyKey.matches(raw, aliases)) out.add(r)
                }
            }
            out.map { toSearchIdxRow(it) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * How many dose rules the doses pack holds - the number the sheet puts on the calculator's card
     * ("40.8K قاعدة"). It is a count of real rows in the pack, never a constant: null when the part is
     * not open, and the caller draws no number rather than a figure nothing supports.
     */
    fun doseRuleCount(ctx: Context): Int? {
        val db = try {
            DeviceDb.open(ctx, DeviceDb.Part.Doses)
        } catch (_: Exception) {
            null
        } ?: return null
        return try {
            db.rawQuery("SELECT COUNT(*) FROM dose_rule_engine", null).use { c ->
                if (c.moveToNext()) c.getInt(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * One price that changed, for the market pulse card: the product, its price and the date the pack
     * says that price was recorded.
     */
    class PriceUpdate(
        val productId: String,
        val nameEn: String,
        val nameAr: String?,
        val priceEgp: Double,
        val date: String,
        val packEn: String?,
    )

    /**
     * The most recently dated prices in the pack, newest first - the market pulse card's only source.
     *
     * The card was drawn with a "most searched" line, and we collect no search analytics, so that
     * half does not exist and is not drawn. What the pack does carry is the date of every price it
     * holds, in product_pack_price.price_date, and that is what this reads: the real, dated changes
     * instead of a figure nothing supports (owner, 30 Dec 2026).
     *
     * Null when the medicines pack is not open, so the caller draws nothing rather than an empty card.
     */
    fun recentPriceUpdates(ctx: Context, limit: Int = 14): List<PriceUpdate>? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            val out = ArrayList<PriceUpdate>(limit)
            db.rawQuery(
                "SELECT k.pd_med, p.trade_name_en, p.trade_name_ar, k.price_egp, k.price_date, " +
                    "k.pack_description_en FROM product_pack_price k " +
                    "JOIN product p ON p.pd_med = k.pd_med " +
                    "WHERE k.is_current = 1 AND k.price_egp > 0 AND k.price_date IS NOT NULL " +
                    "AND TRIM(k.price_date) <> '' " +
                    "ORDER BY k.price_date DESC, k.price_egp DESC LIMIT ?",
                arrayOf(limit.toString()),
            ).use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                    out.add(
                        PriceUpdate(
                            productId = c.getString(0),
                            nameEn = name,
                            nameAr = if (c.isNull(2)) null else c.getString(2),
                            priceEgp = c.getDouble(3),
                            date = c.getString(4) ?: "",
                            packEn = if (c.isNull(5)) null else c.getString(5),
                        )
                    )
                }
            }
            out
        } catch (_: Exception) {
            null
        }
    }

    /**
     * The result list, from the device. Null when the bundle is not loaded, so a caller can fall back
     * to the server rather than show an empty screen as if nothing matched.
     */
    fun search(query: String, dept: String?, limit: Int = 80): List<SearchIdxRow>? {
        if (rows.isEmpty()) return null
        val q = query.trim()
        // One character is a search. The owner, 16 Dec 2026: «متربطش البحث باول حرفين خليها من اول
        // حرف عادى».
        if (q.isEmpty()) return null
        val ql = normalizeAr(q)
        val target = dept?.let { CategoryLabels.normalizeDepartment(it) }
        // The same stages as the SQL path, run through the same code. This path used to keep its own
        // copy of the tier logic, and two copies of one policy is how a stage comes to hold on one
        // path and not the other (27 Dec 2026). Nothing here decides which stage runs; SearchIds does.
        val db = searchHandle ?: return null
        Perf.note("search-len", ql.length)
        Perf.note("search-ar", if (ql.any { it.code in 0x0600..0x06FF }) 1 else 0)
        var failedStages = 0
        var timedOutStages = 0
        val exec = SearchIds.Exec { stage, sql, args, onRow ->
            val tStage = System.currentTimeMillis()
            try {
                // Bounded the same way as the SQL path, so a statement nobody wants any more is
                // cancelled instead of holding the connection for the next keystroke.
                val read = boundedStatement(stage, STATEMENT_CAP_MS) { signal ->
                    var n = 0
                    db.rawQuery(sql, args.toTypedArray(), signal).use { c ->
                        while (c.moveToNext()) {
                            onRow(List(c.columnCount) { c.getString(it) })
                            n++
                        }
                    }
                    n
                }
                if (read == null) timedOutStages++
                PdTrace.note("search.sql", "memory $stage ${System.currentTimeMillis() - tStage}ms rows=${read ?: -1}")
            } catch (_: android.os.OperationCanceledException) {
                timedOutStages++
            } catch (e: Exception) {
                failedStages++
                android.util.Log.w("PdPackRead", "in-memory search $stage failed: ${e.message}")
            }
        }
        val hits = try {
            SearchIds.collect(ql, target, limit, exec)
        } catch (e: Exception) {
            PdTrace.note("search.error", "memory collect threw: ${e.message}")
            emptyList()
        }
        Perf.note("search-hits", hits.size)
        if (hits.isEmpty()) {
            // The catalogue could not be read, which is not the same answer as "nothing matched".
            return if (searchIsUnreadable(0, failedStages + timedOutStages)) null else emptyList()
        }
        // The rows are already in memory, so the ordering needs nothing from the pack: the band is
        // the only key on this path, and availability is ordered where the caller has a context.
        val stageOf = HashMap<String, SearchIds.Stage>(hits.size * 2)
        for (h in hits) stageOf[h.productId] = h.stage
        return SearchIds.sortForDisplay(
            hits.mapNotNull { h -> rowFor(h.productId)?.let { it to toSearchIdxRow(it) } }.map { (row, r) ->
                val stage = SearchIds.refine(
                    stageOf[r.productId ?: ""] ?: SearchIds.Stage.EXACT,
                    row.nameEn, row.nameAr, ql,
                )
                r.matchBand = stage.rank
                r.nearMatch = stage == SearchIds.Stage.NEAR
                r
            },
        ).take(limit)
    }

    /** The previous query's matches, so a keystroke that extends it narrows instead of rescanning. */
    @Volatile private var lastQuery: String = ""
    @Volatile private var lastCandidates: List<Pair<Int, Row>>? = null

    /** Row indices sorted by the lowercase English name, and by the normalized Arabic name. */
    /**
     * The handle the catalogue was loaded from, kept so the trigram index in the medicines pack can
     * be queried. Null when the pack predates it, which is the same thing as [ftsReady] being false.
     */
    @Volatile private var searchHandle: DeviceDb.DbHandle? = null

    /**
     * True when the pack carries `product_fts`, the FTS5 trigram index over the normalised product
     * and ingredient names. An install on an older pack answers false and keeps the scan path, so a
     * build ships before the pack does (main, 20 Dec 2026).
     */
    @Volatile private var ftsReady: Boolean = false

    @Volatile private var sortedEnIdx: IntArray = IntArray(0)
    @Volatile private var sortedArIdx: IntArray = IntArray(0)

    /** Built once per loaded catalogue, off the frame thread, on the first search that needs it. */
    private fun sortedArrays(): Pair<IntArray, IntArray> {
        val current = rows
        if (current.isEmpty()) return IntArray(0) to IntArray(0)
        if (sortedEnIdx.size == current.size) return sortedEnIdx to sortedArIdx
        synchronized(this) {
            if (sortedEnIdx.size != current.size) {
                val byEn = (0 until current.size).sortedWith(
                    compareBy({ current[it].nameEnLower }, { current[it].nameArLower ?: "" }),
                )
                val byAr = (0 until current.size)
                    .filter { current[it].nameArLower != null }
                    .sortedWith(compareBy({ current[it].nameArLower ?: "" }, { current[it].nameEnLower }))
                sortedEnIdx = byEn.toIntArray()
                sortedArIdx = byAr.toIntArray()
                lastCandidates = null
                lastQuery = ""
            }
            return sortedEnIdx to sortedArIdx
        }
    }

    internal fun tier(ql: String, r: Row): Int? {
        val en = r.nameEnLower
        val ar = r.nameArLower
        // Only Arabic queries can match a folded Arabic name, and only when they carry an alef.
        val qlFold = if (ql.indexOf('ا') >= 0) ql.replace(" ", "").replace("ا", "") else null
        return when {
            en == ql -> 0
            // An Arabic exact match ranks with an English one. Before this, the Arabic name was only
            // ever tested with `contains` at tier 4, so an Arabic search for a name the catalogue has
            // exactly was ranked below every English name that merely contained the letters.
            ar == ql -> 0
            en.startsWith(ql) -> 1
            ar?.startsWith(ql) == true -> 1
            startsWord(en, ql) -> 2
            ar != null && startsWord(ar, ql) -> 2
            r.ingEnLower?.contains(ql) == true || r.ingArLower?.contains(ql) == true -> 3
            en.contains(ql) -> 4
            ar?.contains(ql) == true -> 4
            // The same word with the internal alef dropped: «بنادول» for «بانادول». Ranked with a
            // contains match, so an exact or prefix hit still comes first.
            qlFold != null && r.arFold?.contains(qlFold) == true -> 4
            else -> null
        }
    }

    /** The delimiters `split` breaks a name on for the third tier. */
    private const val WORD_DELIMS = " -/("

    /**
     * Tier 2: some word of the name starts with the query, where the words are what
     * `split(' ', '-', '/', '(')` would return.
     *
     * That split built a list and a substring per word for every row that reached this tier - the
     * bulk of the catalogue, on every keystroke - which was most of the second the scan took. The
     * same question is answered here without allocating: a word starts where the name begins or
     * where the character before the match is a delimiter.
     *
     * A query that itself contains one of those four characters cannot match a word at all, and the
     * answer is false without looking: splitting removes every delimiter from every word, so no word
     * can start with a string that has one in it. That case used to run the split, which is why the
     * first measurement after this change was 66.7 ms for "panadol" and still 1011 ms for a query
     * with a space in it - the guard was right but it was paying for a list to learn nothing.
     */
    private fun startsWord(en: String, ql: String): Boolean {
        if (ql.any { it == ' ' || it == '-' || it == '/' || it == '(' }) return false
        var i = en.indexOf(ql)
        while (i >= 0) {
            if (i == 0 || en[i - 1] in WORD_DELIMS) return true
            i = en.indexOf(ql, i + 1)
        }
        return false
    }

    /** Lightweight Arabic/Latin normalization for offline matching (alef, teh marbuta, alef maksura, tashkeel). */
    internal fun normalizeAr(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                'ـ' -> Unit // tatweel
                in 'ً'..'ٟ', 'ٰ' -> Unit // tashkeel
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }
}
