package com.younes.pharmadex.data

import android.content.Context

/**
 * The searchable catalogue, read from the static file instead of an asset shipped in the APK.
 *
 * The bundle used to be a gzip of tab-separated rows parsed into memory at startup, and the name
 * index was a second copy of the same names. Both are gone: the static file already carries the
 * product, its two names, the normalised keys the ranking uses, the strength, the dosage form, the
 * company and the ATC code, and its ingredients through `product_ingredient`. The indexes on
 * `name_key` and `name_key_ar` are in the file, so a query is a lookup rather than a scan of 83,000
 * rows parsed into strings.
 *
 * Measured on the published 2026121401 build, on a desktop core (a phone is slower, the shape is
 * the same): exact name 2.6 ms, prefix 240 ms cold / far less warm, contains 25 ms, ingredient join
 * 8 ms, and a full row with its form and company 34 ms.
 *
 * The ranking tiers are the bundle's, unchanged and in the same order, because two search surfaces
 * that rank differently is the bug this exists to avoid:
 *
 *   1. the name is the query, exactly;
 *   2. the name starts with the query;
 *   3. a word in the name starts with the query;
 *   4. an active ingredient starts with the query;
 *   5. the name contains the query.
 *
 * A row found at an earlier tier never reappears at a later one: the tiers are asked in order and
 * the ids already seen are skipped.
 */
internal object StaticCatalog {

    /** One product, as the screens need it. The bundle's row, field for field. */
    class Row(
        val productId: String,
        val dept: String?,
        val nameEn: String,
        val nameAr: String?,
        val nameKey: String?,
        val nameKeyAr: String?,
        val strength: String?,
        val formEn: String?,
        val formAr: String?,
        val companyId: String?,
        val atc: String?,
        /** The cheapest current price, or null when the catalogue has none. Ranking only. */
        val priceFrom: Double? = null,
    ) {
        val nameEnLower: String = nameEn.lowercase()
        val nameArLower: String? = nameAr?.lowercase()
    }

    // The medicines pack is the catalogue: it carries the product row, the department, the dosage
    // form, the company and the canonical form and route columns, and prices attach beside it. The
    // static pack's pack and product_form_route tables do not exist here, so the form comes from the
    // product's own canonical columns with the dosage_form row as the fallback.
    private const val COLUMNS = """
        p.pd_med, d.code, p.trade_name_en, p.trade_name_ar, p.name_key, p.name_key_ar,
        p.strength_display,
        COALESCE(NULLIF(trim(p.dosage_form_std_en), ''), df.name_en),
        COALESCE(NULLIF(trim(p.dosage_form_std_ar), ''), df.name_ar),
        p.company_id, p.atc_code, ps.price_from_egp
    """

    private const val FROM = """
        FROM product p
        LEFT JOIN department d ON d.department_id = p.department_id
        LEFT JOIN dosage_form df ON df.dosage_form_id = p.dosage_form_id
        LEFT JOIN {PRICES}product_price_summary ps ON ps.pd_med = p.pd_med
    """

    /** [FROM] with the price table resolved in whichever file actually holds it. */
    private fun fromFor(ctx: android.content.Context): String =
        FROM.replace("{PRICES}", DeviceDb.pricePrefix(ctx))

    /** [COLUMNS] with the price column as NULL when the prices pack is not attached. */
    private fun columns(): String =
        if (DeviceDb.hasSearchPacks()) COLUMNS else COLUMNS.replace("ps.price_from_egp", "NULL")

    /** [FROM] without the prices join when the prices pack is not attached. */
    private fun from(ctx: android.content.Context): String =
        if (DeviceDb.hasSearchPacks()) fromFor(ctx)
        else FROM.replace("LEFT JOIN {PRICES}product_price_summary ps ON ps.pd_med = p.pd_med", "")

    private fun row(c: android.database.Cursor): Row = Row(
        productId = c.getString(0) ?: "",
        dept = if (c.isNull(1)) null else c.getString(1),
        nameEn = c.getString(2) ?: "",
        nameAr = if (c.isNull(3)) null else c.getString(3),
        nameKey = if (c.isNull(4)) null else c.getString(4),
        nameKeyAr = if (c.isNull(5)) null else c.getString(5),
        strength = if (c.isNull(6)) null else c.getString(6),
        formEn = if (c.isNull(7)) null else c.getString(7),
        formAr = if (c.isNull(8)) null else c.getString(8),
        companyId = if (c.isNull(9)) null else c.getString(9),
        atc = if (c.isNull(10)) null else c.getString(10),
        priceFrom = if (c.columnCount > 11 && !c.isNull(11)) c.getDouble(11) else null,
    )

    /**
     * What tells two products with the same trade name, strength and form apart: the company and the
     * pack. The owner's report on 16 Dec - "ليه نفس التركيز مكرر مرتين" - was two rows of Augmentin
     * 156 mg / 5 ml that differed only here, so a suggestion list that leaves this out shows two lines
     * that look identical and lets him tap either.
     */
    class Identity(
        val companyEn: String?,
        val companyAr: String?,
        val packEn: String?,
        val packAr: String?,
        /**
         * The dosage form in the file's own canonical wording: Tablet, Syrup, Ampoule, Cream.
         * StaticCatalog.Row's form comes from the product's own form row and is empty for some
         * products; this one is filled for nearly all of them, so it is the fallback that keeps the
         * form on the suggestion line (owner, 16 Dec: «اقصد الشكل الدوائى»).
         */
        val formStdEn: String? = null,
        val formStdAr: String? = null,
    )

    fun identityFor(ctx: Context, productId: String): Identity? {
        if (productId.isBlank()) return null
        val db = DeviceDb.openSearch(ctx) ?: return null
        return try {
            // The pack text is in the prices pack, which attaches as the `prices` schema. Without
            // it the join and its two columns are dropped rather than the whole statement failing,
            // which used to take the company and the form down with the pack text.
            val withPrices = DeviceDb.hasSearchPacks()
            val priceJoin = if (withPrices) {
                "LEFT JOIN prices.product_pack_price pk ON pk.pd_med = p.pd_med AND pk.is_current = 1"
            } else ""
            val priceCols = if (withPrices) "pk.pack_description_en, pk.pack_description_ar" else "NULL, NULL"
            db.rawQuery(
                """SELECT c.name_en, c.name_ar, $priceCols,
                          p.dosage_form_std_en, p.dosage_form_std_ar
                   FROM product p
                   LEFT JOIN company c ON c.company_id = p.company_id
                   $priceJoin
                   WHERE p.pd_med = ? LIMIT 1""",
                arrayOf(productId),
            ).use { cur ->
                if (cur.moveToFirst()) {
                    Identity(
                        companyEn = if (cur.isNull(0)) null else cur.getString(0),
                        companyAr = if (cur.isNull(1)) null else cur.getString(1),
                        packEn = if (cur.isNull(2)) null else cur.getString(2),
                        packAr = if (cur.isNull(3)) null else cur.getString(3),
                        formStdEn = if (cur.isNull(4)) null else cur.getString(4),
                        formStdAr = if (cur.isNull(5)) null else cur.getString(5),
                    )
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** One company's own price for a product, for the multi-company card and its price sheet. */
    data class CompanyPrice(
        val companyEn: String?,
        val companyAr: String?,
        val price: Double?,
    )

    private val companyPriceCache = HashMap<String, List<CompanyPrice>>()

    /**
     * Every company that makes this product, with its own price.
     *
     * His note of 22 Dec 2026: a product sold by more than one company says "أكتر من شركة" on the card
     * and opens a sheet with each company's price. The pack has no many-to-many table, so "the same
     * product" is read as the same trade-name key with the same strength and the same dosage form, and
     * each row in that group is one company's version of it. Measured on the live merged pack
     * (2026122203): 313 groups, 633 of 97,638 products - mostly plain generics such as paracetamol
     * 500 mg, which is what the phrase means. The price is the prices pack's own range low for that
     * company's row; a row with no price keeps a null rather than borrowing one.
     */
    fun companyPrices(ctx: Context, productId: String): List<CompanyPrice> {
        if (productId.isBlank()) return emptyList()
        synchronized(companyPriceCache) { companyPriceCache[productId] }?.let { return it }
        val db = DeviceDb.openSearch(ctx) ?: return emptyList()
        // The merged medicines pack carries the price tables itself and they are then in the main
        // schema; a phone that still has the separate prices file attaches it as "prices". The prefix
        // comes from the same helper the catalogue statement uses, so this join cannot point at a
        // schema that is not there.
        val px = DeviceDb.pricePrefix(ctx)
        val out = ArrayList<CompanyPrice>()
        try {
            db.rawQuery(
                """SELECT c.name_en, c.name_ar, ps.price_from_egp, ps.price_to_egp
                   FROM product p
                   LEFT JOIN company c ON c.company_id = p.company_id
                   LEFT JOIN ${px}product_price_summary ps ON ps.pd_med = p.pd_med
                   WHERE p.name_key <> ''
                     AND p.name_key = (SELECT name_key FROM product WHERE pd_med = ?)
                     AND IFNULL(p.strength_display, '') = (SELECT IFNULL(strength_display, '') FROM product WHERE pd_med = ?)
                     AND IFNULL(p.dosage_form_id, -1) = (SELECT IFNULL(dosage_form_id, -1) FROM product WHERE pd_med = ?)
                   ORDER BY ps.price_from_egp""",
                arrayOf(productId, productId, productId),
            ).use { cur ->
                while (cur.moveToNext()) {
                    val en = if (cur.isNull(0)) null else cur.getString(0)
                    val ar = if (cur.isNull(1)) null else cur.getString(1)
                    if (en.isNullOrBlank() && ar.isNullOrBlank()) continue
                    val price = when {
                        !cur.isNull(2) -> cur.getDouble(2)
                        !cur.isNull(3) -> cur.getDouble(3)
                        else -> null
                    }
                    out.add(CompanyPrice(en, ar, price))
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        // One row per company: the pack can carry two rows for the same maker, and the card counts
        // companies, not rows.
        val seen = HashSet<String>()
        val deduped = out.filter { seen.add((it.companyEn ?: it.companyAr ?: "").trim().lowercase()) }
        synchronized(companyPriceCache) { companyPriceCache[productId] = deduped }
        return deduped
    }

    /**
     * Whether the pack marks this product as advertised.
     *
     * The flag is a column in the medicines pack - `product.is_advertised`, an integer that defaults to
     * 0 on every row, so nothing is advertised until a row is set. The app reads it defensively: a pack
     * built before the column existed answers false and the card draws its normal tint. Chosen over an
     * admin flag because it needs no network and no new table, and because the card already reads the
     * product row for everything else it shows.
     */
    fun isAdvertised(ctx: Context, productId: String): Boolean {
        if (productId.isBlank()) return false
        val db = DeviceDb.openSearch(ctx) ?: return false
        return try {
            db.rawQuery("SELECT is_advertised FROM product WHERE pd_med = ? LIMIT 1", arrayOf(productId))
                .use { cur -> cur.moveToFirst() && !cur.isNull(0) && cur.getInt(0) != 0 }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * The two catalogue fields the search payload does not carry: the standardised route
     * (product.route_std_en / route_std_ar) and the product row's own pack size (product.pack_size_en
     * / pack_size_ar, filled on 14,500 of 96,929 products in the 18 Dec build).
     *
     * Each read is its own statement inside its own try/catch, so a pack built before either column
     * existed answers null for that field and keeps the other: the card then falls back to the parsed
     * prices-pack description and leaves the route out. Nothing here invents a value.
     */
    class CardExtras(
        val routeEn: String?,
        val routeAr: String?,
        val packEn: String?,
        val packAr: String?,
    )

    private val extrasCache = HashMap<String, CardExtras>()

    fun cardExtras(ctx: Context, productId: String): CardExtras {
        if (productId.isBlank()) return CardExtras(null, null, null, null)
        synchronized(extrasCache) { extrasCache[productId] }?.let { return it }
        val db = DeviceDb.openSearch(ctx) ?: return CardExtras(null, null, null, null)
        var routeEn: String? = null
        var routeAr: String? = null
        try {
            db.rawQuery(
                "SELECT route_std_en, route_std_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { cur ->
                if (cur.moveToFirst()) {
                    routeEn = if (cur.isNull(0)) null else cur.getString(0)
                    routeAr = if (cur.isNull(1)) null else cur.getString(1)
                }
            }
        } catch (_: Exception) {
        }
        var packEn: String? = null
        var packAr: String? = null
        try {
            db.rawQuery(
                "SELECT pack_size_en, pack_size_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { cur ->
                if (cur.moveToFirst()) {
                    packEn = if (cur.isNull(0)) null else cur.getString(0)
                    packAr = if (cur.isNull(1)) null else cur.getString(1)
                }
            }
        } catch (_: Exception) {
        }
        val extras = CardExtras(routeEn, routeAr, packEn, packAr)
        synchronized(extrasCache) {
            if (extrasCache.size > 4000) extrasCache.clear()
            extrasCache[productId] = extras
        }
        return extras
    }

    /** True when the static file is on the phone and open. */
    fun ready(ctx: Context): Boolean = DeviceDb.open(ctx, DeviceDb.Part.Medicines) != null

    /** One product by id, or null. This is what a result card opens. */
    fun rowFor(ctx: Context, productId: String): Row? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            db.rawQuery("SELECT ${columns()} ${from(ctx)} WHERE p.pd_med = ? LIMIT 1", arrayOf(productId)).use { c ->
                if (c.moveToFirst()) row(c) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * The ranking, tier by tier. [dept] narrows to one department when the screen is inside one;
     * null searches all of them, which is what the home search does.
     *
     * A null return means there is no static file on the phone. That is not "no results" and the
     * screen must not draw it as one: it is "the database has not been downloaded yet", which is a
     * different sentence and a different action.
     */
    fun search(ctx: Context, query: String, dept: String?, limit: Int = 40): List<Row>? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        // Every hit keeps the tier it came from, so the owner's rule of 16 Dec can be applied at the
        // end: anything with a price above anything without, and inside each of those two groups the
        // match order unchanged. Collected up to twice the limit so a priced row found at a later
        // tier can still rise above an unpriced row from an earlier one.
        val cap = limit * 2
        val out = ArrayList<Pair<Int, Row>>(cap)
        val seen = HashSet<String>(cap * 2)
        val deptClause = if (dept != null) " AND d.code = ?" else ""

        var tier = 0
        fun run(sql: String, args: List<String>) {
            val thisTier = tier++
            if (out.size >= cap) return
            try {
                db.rawQuery(sql, args.toTypedArray()).use { c ->
                    while (c.moveToNext() && out.size < cap) {
                        val r = row(c)
                        if (seen.add(r.productId)) out.add(thisTier to r)
                    }
                }
            } catch (_: Exception) {
                // A tier that fails must not take the tiers after it with it.
            }
        }

        fun args(vararg v: String): List<String> =
            if (dept != null) v.toList() + dept else v.toList()

        // 1. the name is the query, exactly
        run("SELECT ${columns()} ${from(ctx)} WHERE (p.name_key = ? OR p.name_key_ar = ?)$deptClause LIMIT ${limit * 2}",
            args(q, q))
        // 2. the name starts with it. A range, not a LIKE: SQLite's LIKE is case-insensitive for
        // ASCII, so it cannot use the BINARY index on name_key and scans all 81,191 rows - 210 ms
        // measured against 2 ms for the same query written as a range. The upper bound is the
        // query with the highest code point appended, which is what "everything starting with q"
        // means in a byte-ordered index.
        val hi = q + "\uFFFF"
        run(
            "SELECT ${columns()} ${from(ctx)} WHERE ((p.name_key >= ? AND p.name_key < ?) OR (p.name_key_ar >= ? AND p.name_key_ar < ?))$deptClause LIMIT ${limit * 4}",
            args(q, hi, q, hi)
        )
        val qLike = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        // The same word with the alef left out: «بنادول» for «بانادول», which the indexed tiers
        // above cannot forgive. Anchored to a word boundary so «بندولين» stays out, and only run
        // when those tiers came back nearly empty, because it is a scan of the whole file.
        if (out.size < 3) {
            val fold = qLike.replace("ا", "")
            if (fold.isNotEmpty() && fold != qLike) {
                run(
                    "SELECT ${columns()} ${from(ctx)} WHERE (replace(p.name_key_ar,'ا','') = ? OR replace(p.name_key_ar,'ا','') LIKE ? ESCAPE '\\')$deptClause LIMIT ${limit * 3}",
                    args(fold, "$fold %")
                )
            }
        }
        // 3. a word in the name starts with it
        run("SELECT ${columns()} ${from(ctx)} WHERE (p.name_key LIKE ? ESCAPE '\\' OR p.name_key_ar LIKE ? ESCAPE '\\')$deptClause LIMIT ${limit * 6}",
            args("% $qLike%", "% $qLike%"))
        // 4. an active ingredient starts with it
        run(
            """SELECT ${columns()} ${from(ctx)}
               JOIN product_ingredient pi ON pi.pd_med = p.pd_med
               JOIN ingredient i ON i.pd_ing = pi.pd_ing
               WHERE (i.name_key LIKE ? ESCAPE '\' OR i.inn_name_ar LIKE ? ESCAPE '\')$deptClause
               GROUP BY p.pd_med LIMIT ${limit * 4}""".trimIndent(),
            args("$qLike%", "$qLike%")
        )
        // 5. the name contains it
        run("SELECT ${columns()} ${from(ctx)} WHERE (p.name_key LIKE ? ESCAPE '\\' OR p.name_key_ar LIKE ? ESCAPE '\\')$deptClause LIMIT ${limit * 8}",
            args("%$qLike%", "%$qLike%"))
        // Priced first, then unpriced; inside each group the tier order, and inside a tier the order
        // the queries returned. sortedWith is stable, so nothing else moves.
        return out
            .sortedWith(compareBy({ if (it.second.priceFrom == null) 1 else 0 }, { it.first }))
            .map { it.second }
            .take(limit)
    }

    /** How many products the file holds, for the updates page and for a sanity check. */
    fun productCount(ctx: Context): Long = DeviceDb.productCount(ctx)
    /** Status and percentage for one page of results, read once per search rather than per row. */
    class Avail(val status: String?, val pct: Double?)

    fun availabilityBatch(ctx: Context, ids: List<String>): Map<String, Avail> {
        if (ids.isEmpty()) return emptyMap()
        val db = DeviceDb.open(ctx, DeviceDb.Part.Prices)
            ?: DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyMap()
        val out = HashMap<String, Avail>(ids.size * 2)
        for (chunk in ids.distinct().chunked(400)) {
            val marks = chunk.joinToString(",") { "?" }
            try {
                db.rawQuery(
                    "SELECT pd_med, availability_status, availability_pct FROM product_price_summary " +
                        "WHERE pd_med IN ($marks)",
                    chunk.toTypedArray(),
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        out[id] = Avail(
                            if (c.isNull(1)) null else c.getString(1),
                            if (c.isNull(2)) null else c.getDouble(2),
                        )
                    }
                }
            } catch (_: Exception) {
                // A prices pack without the column is a pack from before this rule: the order then
                // falls back to relevance, which is what the screen showed before it existed.
            }
        }
        return out
    }

    /** The recorded market status, keyed by the same pd_med code used by the detail screen. */
    fun availabilityFor(ctx: Context, productId: String): String? {
        if (productId.isBlank()) return null
        val db = DeviceDb.open(ctx, DeviceDb.Part.Prices) ?: return null
        return try {
            db.rawQuery(
                "SELECT availability_status FROM product_price_summary WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
