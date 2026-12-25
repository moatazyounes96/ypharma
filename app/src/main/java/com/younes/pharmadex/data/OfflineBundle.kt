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
        return try {
            body(signal)
        } finally {
            timer.interrupt()
        }
    }

    /** How long one search statement may run before it is interrupted. */
    private const val STATEMENT_CAP_MS = 2_500L

    fun searchFromDb(ctx: Context, query: String, dept: String?, limit: Int = 80): List<SearchIdxRow>? {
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
        val deptClause = if (target != null) " AND s.dept = ?" else ""
        val hi = ql + "\uFFFF"
        val qs = ql.replace(" ", "")
        // The ids the tiers found, in tier order. No row is built until the tiers are done.
        val ids = ArrayList<String>(limit * 2)
        val seen = HashSet<String>(limit * 4)
        var tier = 0
        var failedTiers = 0
        var timedOutTiers = 0
        var loggedPlan = false
        var firstFailure: String? = null

        /** The id-only statement: one indexed table, no joins beyond the department filter. */
        fun idSql(where: String): String =
            "SELECT s.pd_med FROM search_row s WHERE " + where + deptClause + " /*LIMIT*/"

        fun run(where: String, args: List<String>, cap: Int) {
            val thisTier = tier++
            if (ids.size >= limit) return
            if (System.currentTimeMillis() > deadline) {
                PdTrace.note("search", "tier $thisTier skipped, budget spent at ${System.currentTimeMillis() - tSearch}ms rows=${ids.size}")
                return
            }
            val tTier = System.currentTimeMillis()
            val sql = idSql(where).replace("/*LIMIT*/", "LIMIT $cap")
            val full = if (target != null) args + target else args
            PdTrace.note("search.sql", "tier $thisTier start cap=${STATEMENT_CAP_MS}ms where=${where.take(70)}")
            if (thisTier == 0 && !loggedPlan) {
                loggedPlan = true
                runCatching {
                    boundedStatement("plan", 1_500L) { signal ->
                        db.rawQuery("EXPLAIN QUERY PLAN " + sql, full.toTypedArray(), signal).use { c ->
                            val plan = StringBuilder()
                            while (c.moveToNext()) {
                                plan.append(c.getString(c.columnCount - 1)).append(" | ")
                            }
                            PdTrace.note("search.sql", "plan tier 0: ${plan.toString().take(400)}")
                        }
                    }
                }
            }
            try {
                val read = boundedStatement("tier $thisTier", STATEMENT_CAP_MS) { signal ->
                    var n = 0
                    db.rawQuery(sql, full.toTypedArray(), signal).use { c ->
                        while (c.moveToNext()) {
                            val pd = c.getString(0) ?: continue
                            if (seen.add(pd)) ids.add(pd)
                            n++
                        }
                    }
                    n
                }
                if (read == null) {
                    timedOutTiers++
                    PdTrace.note("search.sql", "tier $thisTier cancelled at ${System.currentTimeMillis() - tTier}ms")
                }
            } catch (e: android.os.OperationCanceledException) {
                timedOutTiers++
                PdTrace.note("search.sql", "tier $thisTier cancelled at ${System.currentTimeMillis() - tTier}ms")
            } catch (e: Exception) {
                failedTiers++
                if (firstFailure == null) firstFailure = e.message ?: e::class.java.simpleName
                android.util.Log.w("PdPackRead", "catalogue search tier $thisTier failed: $firstFailure")
            }
            PdTrace.note("search.sql", "tier $thisTier ${System.currentTimeMillis() - tTier}ms ids=${ids.size}")
        }

        if (ql.length < 2) {
            // One character is a search (his rule, 16 Dec 2026), but it is not a prefix range: a
            // single letter matches thousands of rows and the range reads every one of them before
            // the LIMIT applies. The first names in index order are the useful answer, and the index
            // gives them without touching the table (main, 23 Dec 2026: every single-character
            // keystroke was cancelled at 2.5 s and returned nothing).
            val tOne = System.currentTimeMillis()
            try {
                val read = boundedStatement("suggest", STATEMENT_CAP_MS) { signal ->
                    val sql = "SELECT pd_med FROM search_row ORDER BY name_key LIMIT $limit"
                    db.rawQuery(sql, null, signal).use { c ->
                        while (c.moveToNext()) {
                            val pd = c.getString(0) ?: continue
                            if (seen.add(pd)) ids.add(pd)
                        }
                    }
                }
                if (read == null) timedOutTiers++
            } catch (_: android.os.OperationCanceledException) {
                timedOutTiers++
            } catch (_: Exception) {
                failedTiers++
            }
            PdTrace.note("search.sql", "suggest ${System.currentTimeMillis() - tOne}ms ids=${ids.size}")
        } else {
            // 0: the name is the query
            run("(s.name_key = ? OR s.name_key_ar = ?)", listOf(ql, ql), limit)
            // 1: the name starts with it - a range on the indexed key, never a LIKE
            run("((s.name_key >= ? AND s.name_key < ?) OR (s.name_key_ar >= ? AND s.name_key_ar < ?))",
                listOf(ql, hi, ql, hi), limit * 2)
            // 1c: the trigram index, when the pack carries it
            if (ids.size < 3) {
                val fts = ftsIds(db, ql, limit * 4)
                if (fts.isNotEmpty()) {
                    val before = ids.size
                    for (pd in fts) if (seen.add(pd)) ids.add(pd)
                    PdTrace.note("search.sql", "fts ids=${ids.size - before}")
                } else {
                    PdTrace.note("search", "no trigram answer; indexed tiers only")
                }
            }
            // 5: near matches, from an index (the edit distance runs in memory over the candidates)
            if (ids.size < 3 && qs.length >= 4) {
                val first = qs.substring(0, 1)
                val hiFirst = first + "\uFFFF"
                val cand = ArrayList<Pair<String, String>>()
                try {
                    val tNear = System.currentTimeMillis()
                    PdTrace.note("search.sql", "near start cap=${STATEMENT_CAP_MS}ms")
                    boundedStatement("near", STATEMENT_CAP_MS) { signal ->
                        db.rawQuery(
                            "SELECT pd_med, name_key, name_key_ar FROM search_row " +
                                "WHERE (name_key >= ? AND name_key < ?) OR (name_key_ar >= ? AND name_key_ar < ?) " +
                                "LIMIT 4000",
                            arrayOf(first, hiFirst, first, hiFirst),
                            signal,
                        ).use { c ->
                            while (c.moveToNext()) {
                                val pd = c.getString(0) ?: continue
                                cand.add(pd to ((c.getString(1) ?: "") + " " + (c.getString(2) ?: "")))
                            }
                        }
                    }
                    PdTrace.note("search.sql", "near ${System.currentTimeMillis() - tNear}ms cand=${cand.size}")
                } catch (_: Exception) {
                    // A pack without the table has no near-match tier; the literal tiers still answered.
                }
                val near = ArrayList<Pair<Int, String>>()
                for ((pd, names) in cand) {
                    var best = 0
                    for (w in names.split(' ')) {
                        if (w.length < 4 || kotlin.math.abs(w.length - qs.length) > 2) continue
                        val d = editDistance(qs, w)
                        if (d <= 2 && (best == 0 || d < best)) best = d
                    }
                    if (best > 0) near.add(best to pd)
                }
                if (near.isNotEmpty()) {
                    near.sortBy { it.first }
                    for ((_, pd) in near.take(limit)) if (seen.add(pd)) ids.add(pd)
                    PdTrace.note("search", "near tier ${ids.size} candidates")
                }
            }
        }
        if (ids.isEmpty()) {
            if (searchIsUnreadable(0, failedTiers + timedOutTiers)) {
                PdTrace.done("search", tSearch, "unreadable failedTiers=$failedTiers timedOut=$timedOutTiers")
                return null
            }
            PdTrace.done("search", tSearch, "rows=0 len=${query.length}")
            return emptyList()
        }
        // One projection, for the rows that will be drawn: the ids the tiers chose, in their order.
        val wanted = ids.take(limit.coerceAtMost(120))
        val tFetch = System.currentTimeMillis()
        val built = HashMap<String, Row>(wanted.size * 2)
        try {
            val marks = wanted.joinToString(",") { "?" }
            // One table, the columns the card draws, no join and no subquery: on the index pack this
            // is a handful of pages, whatever the catalogue's size.
            val sql = "SELECT pd_med, row_no, dept, name_en, name_ar, strength, form_en, form_ar, " +
                "co_en, co_ar, ing_en, ing_ar, price, pack_size FROM search_row WHERE pd_med IN ($marks)"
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
        val out = wanted.mapNotNull { built[it] }
        PdTrace.done(
            "search", tSearch,
            "rows=${out.size} failedTiers=$failedTiers timedOut=$timedOutTiers len=${query.length}",
        )
        return out.map { toSearchIdxRow(it) }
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
     * The result list, from the device. Null when the bundle is not loaded, so a caller can fall back
     * to the server rather than show an empty screen as if nothing matched.
     */
    fun search(query: String, dept: String?, limit: Int = 80): List<SearchIdxRow>? {
        if (rows.isEmpty()) return null
        val q = query.trim()
        // One character is a search. The owner, 16 Dec 2026: «متربطش البحث باول حرفين خليها من اول
        // حرف عادى». A one-letter query scans the same rows as a two-letter one, so the cost is the
        // same and the list is capped at [limit] either way.
        if (q.isEmpty()) return null
        val ql = normalizeAr(q)
        val target = dept?.let { CategoryLabels.normalizeDepartment(it) }
        val current = rows

        // The exact and prefix tiers are answered by a binary search over two sorted arrays of row
        // indices, one per language, so the common case - a name that starts with what he typed -
        // never walks the catalogue. When that is enough to fill the list, the scan below is skipped
        // entirely, and the result is the same list the scan produced: tiers 0 and 1 always come
        // before every other tier (his 1.0.26 plan, 20 Dec 2026).
        // The timing points carry the case, so a session on his phone tells us which kind of query
        // was slow instead of only that something was (main, 20 Dec 2026).
        // Perf carries numbers, so the case is two of them: the length and whether it is Arabic.
        Perf.note("search-len", ql.length)
        Perf.note("search-ar", if (ql.any { it.code in 0x0600..0x06FF }) 1 else 0)
        Perf.begin("search-prefix")
        val prefix = prefixCandidates(ql, target, limit)
        Perf.end("search-prefix")
        if (prefix.size >= limit) {
            Perf.note("search-rows", 0)
            Perf.note("search-hits", prefix.size)
            Perf.begin("search-build")
            val built = prefix.take(limit).map { (t, r) -> toSearchIdxRow(r).apply { nearMatch = t >= 2 } }
            Perf.end("search-build")
            lastQuery = ql
            lastCandidates = prefix
            return built
        }

        Perf.begin("search-fts")
        val ftsHit = ftsRows(ql, target, limit)
        Perf.end("search-fts")
        Perf.note("search-fts-rows", ftsHit.size)
        Perf.begin("search-scan")
        val scored = ArrayList<Pair<Int, Row>>()
        // The trigram index answers every non-prefix case it can, so the scan below only runs for a
        // pack without the table or a query shorter than three characters.
        for (r in ftsHit) {
            val t = tier(ql, r) ?: 4
            scored += t to r
        }
        // Narrowing: the new query extends the previous one, so every row that matches it also
        // matched the previous one. Re-tier only the rows that survived, instead of the catalogue.
        val previous = lastCandidates
        if (previous != null && ql.length > lastQuery.length && ql.startsWith(lastQuery)) {
            for ((_, r) in previous) {
                if (target != null && r.dept != target) continue
                val t = tier(ql, r) ?: continue
                scored += t to r
            }
        } else if (ftsHit.isEmpty()) {
            for (r in current) {
                if (target != null && r.dept != target) continue
                val t = tier(ql, r) ?: continue
                scored += t to r
            }
        }
        Perf.end("search-scan")
        Perf.note("search-rows", if (previous != null && ql.length > lastQuery.length && ql.startsWith(lastQuery)) previous.size else current.size)
        Perf.note("search-hits", scored.size)
        // The prefix pass may have found rows the scan also matched; keep one of each.
        val seen = HashSet<String>(scored.size + prefix.size)
        for ((_, r) in scored) seen.add(r.productId ?: r.rowNo.toString())
        for ((t, r) in prefix) {
            if (seen.add(r.productId ?: r.rowNo.toString())) scored += t to r
        }
        // A misspelling is not a prefix, so no literal tier can answer it. This runs only when the
        // literal tiers left room under the limit, and every row it adds is tier 5: the card shows
        // those as near matches, never as exact hits (his 20 Dec 2026 requirement). The candidate
        // filter is a shared three-letter run plus a length window, so a typo in the first letters
        // is found too.
        if (scored.size < limit) {
            Perf.begin("search-near")
            val qs = ql.replace(" ", "")
            if (qs.length >= 4) {
                val grams = HashSet<String>(qs.length)
                for (i in 0..qs.length - 3) grams.add(qs.substring(i, i + 3))
                val cap = if (qs.length >= 5) 2 else 1
                // Third value: 0 when the brand name carried the match, 1 when only an ingredient
                // did. A paracetamol search should open with the products whose name says so before
                // the ones that only list it in the composition, so the brand match sorts first.
                val near = ArrayList<Triple<Int, Int, Row>>()
                var scanned = 0
                for (r in current) {
                    if (target != null && r.dept != target) continue
                    if (seen.contains(r.productId ?: r.rowNo.toString())) continue
                    val tokens = r.nearTokens
                    var shares = false
                    for (t in tokens) if (sharesGram(t, grams)) { shares = true; break }
                    if (!shares) continue
                    if (++scanned > NEAR_SCAN_CAP) break
                    var best = cap + 1
                    var nameHit = 0
                    for (t in tokens) {
                        val d = nearDistance(qs, t, cap)
                        if (d < best) {
                            best = d
                            nameHit = if (t === r.enSquash || t == r.arSquash) 0 else 1
                        }
                    }
                    if (best <= cap) near += Triple(best, nameHit, r)
                }
                near.sortWith(compareBy({ it.first }, { it.second }, { it.third.nameEn.length }, { it.third.nameEn }))
                for (n in near) scored += 5 to n.third
            }
            Perf.end("search-near")
        }
        Perf.begin("search-sort")
        scored.sortWith(compareBy({ it.first }, { it.second.nameEn.length }, { it.second.nameEn }, { it.second.productId ?: "" }))
        Perf.end("search-sort")
        lastQuery = ql
        lastCandidates = scored.toList()
        Perf.begin("search-build")
        val built = scored.take(limit).map { (t, r) -> toSearchIdxRow(r).apply { nearMatch = t >= 2 } }
        Perf.end("search-build")
        return built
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

    /** The first position in [sorted] whose key is not less than [key]. */
    private fun lowerBound(sorted: IntArray, key: String, arabic: Boolean): Int {
        val current = rows
        var lo = 0
        var hi = sorted.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            val s = if (arabic) current[sorted[mid]].nameArLower ?: "" else current[sorted[mid]].nameEnLower
            if (s < key) lo = mid + 1 else hi = mid
        }
        return lo
    }

    /** Tier 0 (the name is the query) and tier 1 (the name starts with it), from the sorted arrays. */
    /**
     * Rows the trigram index matches for [ql], best first, with no ranking of its own.
     *
     * The index is FTS5 with the trigram tokenizer, so a quoted query is a substring search and a
     * mid-word fragment matches: "cillin" finds Amoxycillin, which the scan tier only reached by
     * walking all 97,639 rows. Queries shorter than three characters cannot use it at all, and a
     * pack without the table answers an empty list so the caller keeps the scan.
     */
    private fun ftsRows(ql: String, target: String?, limit: Int): List<Row> {
        if (!ftsReady) return emptyList()
        val db = searchHandle ?: return emptyList()
        val q = ql.trim()
        if (q.replace(" ", "").length < 3) return emptyList()
        val out = ArrayList<Row>(limit)
        try {
            db.rawQuery(
                "SELECT pd_med, dept FROM product_fts WHERE product_fts MATCH ? LIMIT ?",
                arrayOf("\"" + q.replace("\"", "") + "\"", (limit * 4).toString()),
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val r = rowFor(id) ?: continue
                    if (target != null && r.dept != target) continue
                    out.add(r)
                    if (out.size >= limit * 4) break
                }
            }
        } catch (e: Exception) {
            // A malformed MATCH is not a reason to lose the search: fall back to the scan.
            android.util.Log.w("PdSearch", "product_fts: ${e.message}")
            return emptyList()
        }
        return out
    }

    /**
     * Product ids the pack's trigram index matches for [ql], best first, or an empty list when the pack
     * has no such table or the query is too short for it (trigrams need three characters).
     *
     * The index is FTS5 with the trigram tokenizer, so a quoted query is a substring search: "cillin"
     * finds Amoxycillin from the index, which the scan tier only reached by walking every row.
     */
    /** Bounded edit distance, used by the near-match tier. */
    private fun editDistance(a: String, b: String, cap: Int = 2): Int {
        if (kotlin.math.abs(a.length - b.length) > cap) return cap + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var best = i
            for (j in 1..b.length) {
                val v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                cur[j] = v
                if (v < best) best = v
            }
            if (best > cap) return cap + 1
            prev = cur
        }
        return prev[b.length]
    }

    private fun ftsIds(db: DeviceDb.DbHandle, ql: String, limit: Int): List<String> {
        val q = ql.trim()
        if (q.replace(" ", "").length < 3) return emptyList()
        val out = ArrayList<String>(limit)
        return try {
            val t0 = System.currentTimeMillis()
            PdTrace.note("search.sql", "fts start cap=${STATEMENT_CAP_MS}ms")
            val read = boundedStatement("fts", STATEMENT_CAP_MS) { signal ->
                db.rawQuery(
                    "SELECT s.pd_med FROM product_fts f JOIN search_row s ON s.rowid = f.rowid " +
                        "WHERE product_fts MATCH ? LIMIT ?",
                    arrayOf("\"" + q.replace("\"", "") + "\"", limit.toString()),
                    signal,
                ).use { c ->
                    while (c.moveToNext()) c.getString(0)?.let { out.add(it) }
                }
                out.size
            }
            PdTrace.note("search.sql", "fts ${System.currentTimeMillis() - t0}ms rows=${read ?: -1}")
            out
        } catch (e: Exception) {
            // No index, or a MATCH the tokenizer refuses: the scan tiers still run, exactly as before.
            android.util.Log.w("PdPackRead", "product_fts: ${e.message}")
            emptyList()
        }
    }

    private fun prefixCandidates(ql: String, target: String?, limit: Int): List<Pair<Int, Row>> {
        val current = rows
        val (byEn, byAr) = sortedArrays()
        val out = ArrayList<Pair<Int, Row>>(limit * 2)
        val seen = HashSet<Int>(limit * 4)
        fun walk(sorted: IntArray, arabic: Boolean) {
            var i = lowerBound(sorted, ql, arabic)
            val cap = limit * 50
            while (i < sorted.size && out.size < cap) {
                val idx = sorted[i]
                val s = if (arabic) current[idx].nameArLower ?: "" else current[idx].nameEnLower
                if (!s.startsWith(ql)) break
                val r = current[idx]
                if ((target == null || r.dept == target) && seen.add(idx)) {
                    out += (if (s == ql) 0 else 1) to r
                }
                i++
            }
        }
        walk(byEn, false)
        walk(byAr, true)
        // A stable order, so the same query gives the same list whether it came from here or from the
        // scan below: tier, then the shorter name, then the name itself.
        out.sortWith(compareBy({ it.first }, { it.second.nameEn.length }, { it.second.nameEn }, { it.second.productId ?: "" }))
        return out
    }

    /** The same five literal tiers the name index uses, and nothing else. */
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

    /**
     * How many rows the spelling tier may examine. A scan cap, not a hit cap: it stops a pathological
     * query from walking the catalogue twice (host measurement, 20 Dec 2026: 97,639 rows, 2-11 ms per
     * misspelling at this cap).
     */
    private const val NEAR_SCAN_CAP = 40000

    /**
     * The edit distance from [qs] to [cand], or to the front of it.
     *
     * A catalogue name carries its strength and form after the brand ("Panadol 500 mg Tablets"), so a
     * length window over the whole string rejected every row whose name is longer than the query - and
     * that is why "panadoll" found nothing on his phone (20 Dec 2026). The front of the name is the
     * brand, so every prefix inside the same window is tried, and the best distance wins.
     */
    private fun nearDistance(qs: String, cand: String, cap: Int): Int {
        if (cand.isEmpty()) return cap + 1
        var best = NameIndex.editDistance(qs, cand, cap)
        if (best <= cap) return best
        val lo = maxOf(1, qs.length - cap)
        val hi = minOf(cand.length, qs.length + cap)
        for (n in lo..hi) {
            val d = NameIndex.editDistance(qs, cand.substring(0, n), cap)
            if (d < best) best = d
        }
        return best
    }

    /** True when [s] holds any of the query's three-letter runs; the filter before an edit distance. */
    private fun sharesGram(s: String, grams: Set<String>): Boolean {
        if (grams.isEmpty()) return false
        if (s.length < 3) return grams.contains(s)
        for (i in 0..s.length - 3) if (grams.contains(s.substring(i, i + 3))) return true
        return false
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
