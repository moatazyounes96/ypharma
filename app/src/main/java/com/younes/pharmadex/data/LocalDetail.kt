package com.younes.pharmadex.data

import android.content.Context

/**
 * The medicine page assembled from the files on the phone.
 *
 * The owner's rule (15 Dec 2026): the app reaches only the users database, Talk and the price/stock
 * script. Everything a medicine page shows therefore comes from the catalogue files - the product
 * row, its company, its form and route, its ingredients, its packs and their prices, its leaflet -
 * and the alternatives come from the ATC code in the same file. Nothing here opens a socket.
 *
 * What is deliberately absent: per-pharmacy stock. That is live data from the price script; the
 * page hides the tile rather than assert an absence it cannot know.
 */
internal object LocalDetail {

    /** One pack as the price list shows it: what it is, what it costs, and when that price was read. */
    class Pack(
        val packId: Long,
        val descriptionEn: String?,
        val descriptionAr: String?,
        val priceEgp: Double?,
        val priceDate: String?,
    )

    /** Every current pack of one product, priced ones first and cheapest first within those. */
    fun packs(ctx: Context, productId: String): List<Pack> {
        // The packs and their prices live in the prices pack now, keyed by the medicine code.
        val db = DeviceDb.openSearch(ctx) ?: return emptyList()
        return try {
            db.rawQuery(
                "SELECT pk.pack_id, pk.pack_description_en, pk.pack_description_ar, pk.price_egp, pk.price_date " +
                    "FROM product p JOIN " + com.younes.pharmadex.data.DeviceDb.prefixFor(ctx, "product_pack_price") +
                    "product_pack_price pk ON pk.pd_med = p.pd_med " +
                    // A "pack price" row with no price is not a pack in a price list: the shipped
                    // prices pack carries rows whose description is a whole leaflet scraped by
                    // mistake (Panadol Advance, pack 19998, 23 Nov), and they rendered as a wall of
                    // text with an em dash beside the real pack. Only priced rows are packs here.
                    "WHERE p.pd_med = ? AND pk.is_current = 1 AND pk.price_egp IS NOT NULL " +
                    "ORDER BY pk.price_egp IS NULL, pk.price_egp, pk.pack_id",
                arrayOf(productId),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            Pack(
                                packId = c.getLong(0),
                                descriptionEn = if (c.isNull(1)) null else c.getString(1),
                                descriptionAr = if (c.isNull(2)) null else c.getString(2),
                                priceEgp = if (c.isNull(3)) null else c.getDouble(3),
                                priceDate = if (c.isNull(4)) null else c.getString(4),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Storage text straight out of the medicines pack.
     *
     * The screen used to ask the catalogue host for this, and the host was retired on 2026-12-15, so
     * every open ended in "Could not load storage data" while the pack on the phone carried the text
     * for 57,399 of 97,638 products (his QA, 21 Dec 2026). Null means the pack is not on this phone,
     * which the screen says instead of blaming the connection.
     */
    fun storage(
        ctx: Context,
        query: String,
        patterns: List<String>,
        limit: Int = 40,
    ): List<CloudCatalogRepository.StorageHit>? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val q = query.trim()
        val where = StringBuilder("length(trim(coalesce(storage_condition_en,''))) >= 15")
        val args = ArrayList<String>()
        if (q.length >= 2) {
            where.append(" AND (trade_name_en LIKE ? OR trade_name_ar LIKE ?)")
            args += "%" + q + "%"
            args += "%" + q + "%"
        }
        if (patterns.isNotEmpty()) {
            where.append(" AND (")
            patterns.forEachIndexed { i, pat ->
                if (i > 0) where.append(" OR ")
                where.append("storage_condition_en LIKE ?")
                args += "%" + pat + "%"
            }
            where.append(")")
        }
        args += limit.toString()
        return try {
            db.rawQuery(
                "SELECT trade_name_en, trade_name_ar, storage_condition_en, storage_condition_ar, pd_med " +
                    "FROM product WHERE " + where + " ORDER BY pd_med LIMIT ?",
                args.toTypedArray(),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            CloudCatalogRepository.StorageHit(
                                name = c.getString(0) ?: continue,
                                nameAr = if (c.isNull(1)) null else c.getString(1),
                                storageEn = if (c.isNull(2)) null else c.getString(2),
                                storageAr = if (c.isNull(3)) null else c.getString(3),
                                key = c.getString(4) ?: continue,
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Look-alike candidates for one first letter, out of the medicines pack.
     *
     * The screen's own example - Losec against Lasix - is in the pack, and the old path asked a host
     * that was retired on 2026-12-15, so it answered "nothing" for every query (his QA, 21 Dec 2026).
     * Null means the pack is not on this phone.
     */
        // The whole first letter, not the first 900 rows. A letter holds 5,000-7,000 products in this
    // catalogue (5,477 under "p", 7,141 under "c"), so the old cap handed the similarity pass an
    // arbitrary slice chosen by storage order, and the pass could not see the pair it was looking for
    // (user crawl addendum, 21 Dec 2026). One letter is a few thousand small rows, which is nothing.
    fun lasaCandidates(ctx: Context, firstChar: String, limit: Int = 20000): List<CloudCatalogRepository.LasaCand>? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val f = firstChar.trim().lowercase().take(1)
        if (f.isEmpty()) return emptyList()
        return try {
            db.rawQuery(
                "SELECT p.trade_name_en, p.trade_name_ar, " +
                    "(SELECT i.inn_name FROM product_ingredient pi JOIN ingredient i ON i.pd_ing = pi.pd_ing " +
                    " WHERE pi.pd_med = p.pd_med LIMIT 1), p.pd_med " +
                    "FROM product p WHERE p.trade_name_en IS NOT NULL AND lower(p.trade_name_en) LIKE ? " +
                    "AND p.department_id IN (SELECT department_id FROM department WHERE is_drug = 1) LIMIT ?",
                arrayOf(f + "%", limit.toString()),
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val n = c.getString(0) ?: continue
                        add(
                            CloudCatalogRepository.LasaCand(
                                key = c.getString(3) ?: continue,
                                name = n,
                                nameAr = if (c.isNull(1)) null else c.getString(1),
                                ingredient = if (c.isNull(2)) null else c.getString(2),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * The product's own price from the prices pack's summary - the same figure the search row shows.
     *
     * The detail used to take its headline price from one pack row (the cheapest), so Panadol 500 read
     * 31.00 on the page and 92.00 in the row that opened it: two numbers, both real, for two sale
     * units, and no way for the reader to tell (his QA, 21 Dec 2026). The summary is the product's
     * figure; the packs with their own prices stay on the page, listed one by one.
     */
    fun summaryPrice(ctx: Context, productId: String): Double? {
        if (productId.isBlank()) return null
        val db = DeviceDb.open(ctx, DeviceDb.Part.Prices)
            ?: DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            db.rawQuery(
                "SELECT price_from_egp FROM product_price_summary WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getDouble(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** The cheapest priced pack, with the date that price was read. Null when nothing is priced. */
    fun lowestPrice(ctx: Context, productId: String): Pack? =
        packs(ctx, productId).firstOrNull { it.priceEgp != null }

    /**
     * The current price of one product, from the price table the medicines pack carries: the owner's
     * price sheet value with its source and date. This is what the card, the product page and the
     * comparison sheet show first; the old price sits beside it in the same table and appears only in
     * the comparison sheet (owner's rule, 23 Dec 2026).
     *
     * The table name is resolved from what is on disk: a phone whose prices are merged into the
     * medicines pack reads it in the main schema, an older phone through the attached `prices` file.
     */
    class CurrentPrice(val price: Double, val source: String?, val date: String?)

    fun currentPrice(ctx: Context, productId: String): CurrentPrice? {
        if (productId.isBlank()) return null
        val db = DeviceDb.openSearch(ctx) ?: return null
        val fromTable = try {
            val table = DeviceDb.pricePrefix(ctx) + "product_price"
            db.rawQuery(
                "SELECT price_egp, price_source, price_date FROM $table WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToNext() && !c.isNull(0)) {
                    CurrentPrice(c.getDouble(0), c.getString(1), c.getString(2))
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "current price for $productId: ${e.message}")
            null
        }
        if (fromTable != null) return fromTable
        // A phone whose medicines pack predates the price table still has to show the same price the
        // card shows. The card reads the search row, so this reads the search row too - the same
        // column from the same search pack - before anything else is considered. Without this the
        // page fell back to the summary column and read 140 over a card that said 92 (his report,
        // 24 Dec 2026), which is the one thing the owner ruled out.
        return searchRowPrice(ctx, productId)
    }

    /** The price the result card draws for this product: the search pack's own search_row.price. */
    private fun searchRowPrice(ctx: Context, productId: String): CurrentPrice? {
        val db = DeviceDb.openSearchIndex(ctx) ?: return null
        return try {
            db.rawQuery(
                "SELECT price FROM search_row WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToNext() && !c.isNull(0)) CurrentPrice(c.getDouble(0), null, null) else null
            }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "search row price for $productId: ${e.message}")
            null
        }
    }

    /**
     * Products sharing this one's ATC code, same strength first, the product itself excluded.
     * Empty when the product carries no code: that is "no basis to compare", not "no peers".
     */
    fun alternativeIds(ctx: Context, productId: String, limit: Int = 24): List<String> {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return emptyList()
        val atc: String
        val strength: String?
        val form: String?
        val selfName: String
        val selfCompany: Int
        try {
            db.rawQuery(
                "SELECT atc_code, strength_display, COALESCE(NULLIF(trim(dosage_form_std_en), ''), ''), " +
                    "COALESCE(trade_name_en, ''), COALESCE(company_id, -1) " +
                    "FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (!c.moveToFirst()) return emptyList()
                atc = if (c.isNull(0)) "" else (c.getString(0) ?: "")
                strength = if (c.isNull(1)) null else c.getString(1)
                form = if (c.isNull(2)) null else c.getString(2)
                selfName = if (c.isNull(3)) "" else c.getString(3)
                selfCompany = if (c.isNull(4)) -1 else c.getInt(4)
            }
        } catch (_: Exception) {
            return emptyList()
        }
        // The same medicine in another pack is not an alternative to itself (owner, 24 Dec 2026:
        // "الدواء المرجعي بيظهر كأول بديل"): every stage skips the rows that carry the reference's own
        // trade name at its own company, and the count the screen prints leaves them out too.
        // The company id is compared as text on both sides. COALESCE drops a column's affinity, so a
        // pack that declared company_id as INTEGER would compare an integer against this string,
        // find them unequal, and let the reference product list itself as its own alternative - with
        // nothing failing (owner's review, 27 Dec 2026). The cast makes the comparison depend on the
        // value, not on how the column happens to be declared.
        val selfClause = " AND NOT (COALESCE(trade_name_en, '') = ? AND CAST(COALESCE(company_id, -1) AS TEXT) = ?) "
        // The order is the review's: the exact code first, then the level-3 group that code belongs
        // to, then the same active ingredient. Each stage fills only what the one before it left
        // empty, and the list stops at `limit`, so a product with many exact peers never pushes the
        // group or the ingredient match out of the list. Within a stage the same form comes first:
        // a tablet is a better alternative to a tablet than a syrup is.
        val out = LinkedHashSet<String>(limit)
        if (atc.isNotBlank()) {
            collectInto(
                out, db,
                "SELECT pd_med FROM product WHERE atc_code = ? AND pd_med <> ?" + selfClause +
                    "ORDER BY (COALESCE(NULLIF(trim(dosage_form_std_en), ''), '') = ?) DESC, " +
                    "(strength_display IS ?) DESC, trade_name_en LIMIT ?",
                arrayOf(atc, productId, selfName, selfCompany.toString(), form ?: "", strength ?: "", limit.toString()),
                limit,
            )
            val prefix = atc.take(4)
            val upper = prefixUpperBound(prefix)
            if (out.size < limit && upper != null) {
                collectInto(
                    out, db,
                    "SELECT pd_med FROM product WHERE atc_code >= ? AND atc_code < ? AND pd_med <> ?" + selfClause +
                        "ORDER BY (COALESCE(NULLIF(trim(dosage_form_std_en), ''), '') = ?) DESC, trade_name_en LIMIT ?",
                    arrayOf(prefix, upper, productId, selfName, selfCompany.toString(), form ?: "", limit.toString()),
                    limit,
                )
            }
        }
        if (out.size < limit) {
            sameIngredientIds(db, productId, strength, limit, selfName, selfCompany).forEach { id ->
                if (out.size < limit) out.add(id)
            }
        }
        return out.toList()
    }

    /**
     * The first code after [prefix], for a half-open range.
     *
     * `LIKE 'C07A%'` does not use the pack's index on atc_code unless case_sensitive_like is on, so
     * the same match written as `>= prefix AND < bound` is what makes it a lookup instead of a scan
     * of the whole catalogue (main, 18 Dec 2026). Null only when every character is already at the
     * top of the range, which no ATC code is.
     */
    private fun prefixUpperBound(prefix: String): String? {
        if (prefix.isEmpty()) return null
        val chars = prefix.toCharArray()
        var i = chars.size - 1
        while (i >= 0) {
            if (chars[i] < 'Z') {
                chars[i] = chars[i] + 1
                return String(chars, 0, i + 1)
            }
            i--
        }
        return null
    }

    /** Runs one id query and adds what it returns, stopping at [limit] ids in total. */
    private fun collectInto(
        out: MutableSet<String>,
        db: DeviceDb.DbHandle,
        sql: String,
        args: Array<String>,
        limit: Int,
    ) {
        if (out.size >= limit) return
        try {
            db.rawQuery(sql, args).use { c ->
                while (c.moveToNext() && out.size < limit) c.getString(0)?.let { out.add(it) }
            }
        } catch (_: Exception) {
            // A pack without atc_code or dosage_form_std_en leaves this stage empty; the next one
            // still runs, which is why the stages are separate statements.
        }
    }

    /** Products sharing the exact same set of active ingredient IDs (offline fallback when ATC is absent). */
    private fun sameIngredientIds(
        db: DeviceDb.DbHandle,
        productId: String,
        strength: String?,
        limit: Int,
        selfName: String = "",
        selfCompany: Int = -1,
    ): List<String> {
        val ingIds = try {
            db.rawQuery(
                "SELECT DISTINCT pd_ing FROM product_ingredient " +
                    "WHERE pd_med = ?",
                arrayOf(productId),
            ).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } }
            }
        } catch (_: Exception) {
            emptyList()
        }
        if (ingIds.isEmpty()) return emptyList()
        val marks = ingIds.joinToString(",") { "?" }
        return try {
            db.rawQuery(
                "SELECT p.pd_med FROM product_ingredient pi " +
                    "JOIN product p ON p.pd_med = pi.pd_med " +
                    "WHERE pi.pd_med <> ? " +
                    // The reference's own packs are not alternatives to it.
                    "AND NOT (COALESCE(p.trade_name_en, '') = ? AND COALESCE(p.company_id, -1) = ?) " +
                    "GROUP BY p.pd_med " +
                    "HAVING COUNT(DISTINCT pi.pd_ing) = ? " +
                    "AND COUNT(DISTINCT CASE WHEN pi.pd_ing IN ($marks) THEN pi.pd_ing END) = ? " +
                    "ORDER BY (p.strength_display IS ?) DESC, p.trade_name_en LIMIT ?",
                (listOf(productId, selfName, selfCompany.toString(), ingIds.size.toString()) + ingIds +
                    listOf(ingIds.size.toString(), strength ?: "", limit.toString())).toTypedArray(),
            ).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * One product as the page needs it, from the phone alone.
     *
     * The leaflet sections are not copied in here: [LocalLeaflet.load] reads them straight from the
     * leaflet file, and the screen asks for them itself, so a page without that file still shows the
     * product and simply says the leaflet is not downloaded.
     */
    fun detail(ctx: Context, productId: String, category: String, rowNo: Long, lang: String = "en"): PackageDetail? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        var nameEn = ""
        var nameAr: String? = null
        var strength: String? = null
        var companyId: String? = null
        try {
            db.rawQuery(
                "SELECT trade_name_en, trade_name_ar, strength_display, company_id FROM product " +
                    "WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (!c.moveToFirst()) return null
                nameEn = c.getString(0) ?: ""
                nameAr = if (c.isNull(1)) null else c.getString(1)
                strength = if (c.isNull(2)) null else c.getString(2)
                companyId = if (c.isNull(3)) null else c.getString(3)
            }
        } catch (_: Exception) {
            return null
        }
        if (nameEn.isBlank()) return null

        var companyEn: String? = null
        var companyAr: String? = null
        if (companyId != null) {
            try {
                db.rawQuery("SELECT name_en, name_ar FROM company WHERE company_id = ? LIMIT 1", arrayOf(companyId)).use { c ->
                    if (c.moveToFirst()) {
                        companyEn = if (c.isNull(0)) null else c.getString(0)
                        companyAr = if (c.isNull(1)) null else c.getString(1)
                    }
                }
            } catch (_: Exception) {
                // A missing company row is not a reason to lose the page.
            }
        }

        var formEn: String? = null
        var formAr: String? = null
        var formCode: String? = null
        try {
            db.rawQuery(
                "SELECT df.code FROM product p LEFT JOIN dosage_form df ON df.dosage_form_id = p.dosage_form_id " +
                    "WHERE p.pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst() && !c.isNull(0)) formCode = c.getString(0)
            }
        } catch (_: Exception) {
            // No code on the row: the glyph falls back to the form text.
        }
        try {
            db.rawQuery(
                "SELECT dosage_form_std_en, dosage_form_std_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst()) {
                    formEn = if (c.isNull(0)) null else c.getString(0)
                    // The Arabic column is empty on 13% of rows. Carrying the English form into the
                    // Arabic slot lets the screen map it to its Arabic name through the form kind,
                    // instead of dropping the field; a Latin form is still never printed as-is.
                    formAr = if (c.isNull(1)) formEn else c.getString(1)
                }
            }
        } catch (_: Exception) {
        }

        // The standardised route, which the pack keeps on the product row (product.route_std_en /
        // route_std_ar, 27.6% / 27.3% filled in medicines 2026121832). product.route_id is empty on
        // every row and there is no product_form_route or route table in the pack, so neither is
        // read here. Its own try/catch keeps a pack without those columns from costing the form.
        var routeEn: String? = null
        var routeAr: String? = null
        try {
            db.rawQuery(
                "SELECT route_std_en, route_std_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst()) {
                    routeEn = if (c.isNull(0)) null else c.getString(0)
                    routeAr = if (c.isNull(1)) null else c.getString(1)
                }
            }
        } catch (_: Exception) {
        }

        // The product row's own pack size, filled on 14,500 of 96,929 products. Its own statement and
        // its own try/catch: a pack built before those columns existed answers null and the screen
        // falls back to the prices-pack description, which is parsed rather than printed.
        var packSizeEn: String? = null
        var packSizeAr: String? = null
        try {
            db.rawQuery(
                "SELECT pack_size_en, pack_size_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst()) {
                    packSizeEn = if (c.isNull(0)) null else c.getString(0)
                    packSizeAr = if (c.isNull(1)) null else c.getString(1)
                }
            }
        } catch (_: Exception) {
        }

        // The ATC line. The pack carries the code and the plain-language group, and the detail page
        // read neither, so the section never appeared on a phone row. Each part is cleaned before the
        // join: cleanAtc strips bullets only at the start of a line, so cleaning the joined string
        // would leave a stray bullet in the middle of it. A row with a code and no group word prints
        // the code alone, never a dangling separator (main, 18 Dec 2026).
        var atcCode: String? = null
        var atcGroupEn: String? = null
        var atcGroupAr: String? = null
        try {
            db.rawQuery(
                "SELECT atc_code, atc_group_en, atc_group_ar FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (c.moveToFirst()) {
                    atcCode = if (c.isNull(0)) null else c.getString(0)
                    atcGroupEn = if (c.isNull(1)) null else c.getString(1)
                    atcGroupAr = if (c.isNull(2)) null else c.getString(2)
                }
            }
        } catch (_: Exception) {
            // A pack built before the group columns existed answers null and the line is the code
            // alone; the code column is older and its own try/catch keeps it readable.
            try {
                db.rawQuery(
                    "SELECT atc_code FROM product WHERE pd_med = ? LIMIT 1",
                    arrayOf(productId),
                ).use { c -> if (c.moveToFirst() && !c.isNull(0)) atcCode = c.getString(0) }
            } catch (_: Exception) {
            }
        }
        val atcLineEn = listOfNotNull(
            LeafletText.cleanAtc(atcCode),
            LeafletText.cleanAtc(atcGroupEn),
        ).joinToString(" - ").ifBlank { null }
        val atcLineAr = listOfNotNull(
            LeafletText.cleanAtc(atcCode),
            LeafletText.cleanAtc(atcGroupAr),
        ).joinToString(" - ").ifBlank { null }

        val ingredients = ArrayList<Pair<String?, String?>>()
        try {
            db.rawQuery(
                "SELECT i.inn_name, i.inn_name_ar FROM product_ingredient pi " +
                    "LEFT JOIN ingredient i ON i.pd_ing = pi.pd_ing " +
                    "WHERE pi.pd_med = ? ORDER BY pi.position",
                arrayOf(productId),
            ).use { c ->
                while (c.moveToNext()) {
                    val en = if (c.isNull(0)) null else c.getString(0)
                    val ar = if (c.isNull(1)) null else c.getString(1)
                    if (en != null || ar != null) ingredients.add(en to ar)
                }
            }
        } catch (_: Exception) {
        }
        val ingEn = ingredients.mapNotNull { it.first }.distinct().joinToString(" | ").ifBlank { null }
        val ingAr = ingredients.mapNotNull { it.second }.distinct().joinToString(" | ").ifBlank { null }

        // The leaflet, from the optional leaflet file. When it is not downloaded every section is
        // null and the page says the leaflet file is not downloaded - it does not reach for a server.
        val enSections = LocalLeaflet.load(ctx, productId, "en")
        // Both languages are always loaded, whichever screen asked. The pack keeps both in one blob
        // per product, so the second read is the same row, and the English screen needs the Arabic
        // body: a section that has no English text shows the pack's Arabic wording, and without the
        // Arabic side here that section was dropped from the list entirely. The 1.0.182 label for
        // exactly that case could therefore never render (QA round 3, 26 Dec 2026).
        val arSections = LocalLeaflet.load(ctx, productId, "ar")
        fun sect(list: List<com.younes.pharmadex.data.v3.LeafletSection>?, code: String): String? {
            val s = list?.firstOrNull { it.code == code } ?: return null
            return s.blocks.joinToString("\n") { it.text }.trim().takeIf { it.isNotEmpty() }
        }

        // packs() puts the cheapest priced pack first, then unpriced packs by id.
        val displayPack = packs(ctx, productId).firstOrNull()
        return PackageDetail(
            category = category,
            rowNo = rowNo,
            productId = productId,
            indicationsEn = sect(enSections, "indications"),
            indicationsAr = sect(arSections, "indications"),
            dosageEn = sect(enSections, "dosage"),
            dosageAr = sect(arSections, "dosage"),
            contraindicationsEn = sect(enSections, "contraindications"),
            contraindicationsAr = sect(arSections, "contraindications"),
            warningsEn = sect(enSections, "warnings"),
            warningsAr = sect(arSections, "warnings"),
            adverseEffectsEn = sect(enSections, "side_effects"),
            adverseEffectsAr = sect(arSections, "side_effects"),
            interactionsEn = sect(enSections, "interactions"),
            interactionsAr = sect(arSections, "interactions"),
            pregnancyLactationEn = sect(enSections, "pregnancy"),
            pregnancyLactationAr = sect(arSections, "pregnancy"),
            overdoseEn = sect(enSections, "overdose"),
            overdoseAr = sect(arSections, "overdose"),
            storageShelfLifeEn = sect(enSections, "storage"),
            storageShelfLifeAr = sect(arSections, "storage"),
            drivingMachinesEn = sect(enSections, "driving_machines"),
            drivingMachinesAr = sect(arSections, "driving_machines"),
            tradeNameEn = nameEn,
            tradeNameAr = nameAr,
            nameStrengthEn = strength,
            nameStrengthAr = strength,
            activeIngredientEn = ingEn,
            activeIngredientAr = ingAr,
            ingredientsSummaryEn = ingEn,
            ingredientsSummaryAr = ingAr,
            dosageFormShortEn = formEn,
            dosageFormShortAr = formAr,
            // The same two columns are the standardised form the hero prefers, so it is set here too
            // rather than left null for the screen to rediscover from the short form.
            dosageFormStd = formEn,
            dosageFormStdAr = formAr,
            routeStd = routeEn,
            routeStdAr = routeAr,
            formCode = formCode,
            manufacturerEn = companyEn,
            manufacturerAr = companyAr,
            // The owner's current price wins over everything: the summary column still carries the
            // figure the merged pack was built with, and the pack rows are the dated comparison data
            // (owner's rule, 23 Dec 2026).
            priceEgp = currentPrice(ctx, productId)?.price
                ?: summaryPrice(ctx, productId)
                ?: displayPack?.priceEgp,
            displayPackDescriptionEn = displayPack?.descriptionEn,
            displayPackDescriptionAr = displayPack?.descriptionAr,
            packSizeEn = packSizeEn,
            packSizeAr = packSizeAr,
            // The ATC section is built inside PackageDetail, so the detail screen needs no change to
            // draw it: setting the two fields is the whole of it.
            atcEn = atcLineEn,
            atcAr = atcLineAr,
        )
    }

    /** The product id behind an old numeric row id or SQLite rowid, read offline from Part.Medicines. */
    fun productIdForLegacyRow(ctx: Context, rowNo: Long): String? {
        if (rowNo <= 0L) return null
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        // product_identifier has no product_id column (it keys by pd_med) and product is WITHOUT
        // ROWID, so both reads this replaces threw and this answered null for every row. Resolve
        // through the columns the pack has and still hand the caller the product_id it expects.
        val viaLegacy = try {
            db.rawQuery(
                "SELECT p.pd_med FROM product_identifier pi JOIN product p ON p.pd_med = pi.pd_med " +
                    "WHERE pi.scheme = 'legacy_row_id' AND pi.value = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "product id for legacy row $rowNo: ${e.message}")
            null
        }
        if (!viaLegacy.isNullOrBlank()) return viaLegacy
        return try {
            db.rawQuery(
                "SELECT pd_med FROM product WHERE CAST(legacy_row_id AS TEXT) = ? LIMIT 1",
                arrayOf(rowNo.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "product row for legacy row $rowNo: ${e.message}")
            null
        }
    }

    /** The numeric id for a product (legacy_row_id when present, otherwise SQLite rowid). */
    fun legacyRowFor(ctx: Context, productId: String): Long? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val viaLegacy = try {
            db.rawQuery(
                "SELECT pi.value FROM product_identifier pi JOIN product p ON p.pd_med = pi.pd_med " +
                    "WHERE pi.scheme = 'legacy_row_id' AND p.pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c -> if (c.moveToFirst()) c.getString(0)?.toLongOrNull() else null }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "legacy row for $productId: ${e.message}")
            null
        }
        if (viaLegacy != null && viaLegacy > 0L) return viaLegacy
        return try {
            db.rawQuery(
                "SELECT legacy_row_id FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0)?.toLongOrNull()?.takeIf { it > 0L } else null }
        } catch (_: Exception) {
            null
        }
    }

    /** The classifications the alternatives page can group by (owner, 24 Dec 2026). */
    enum class AltClass { COMBINATION, SUBSTANCE, ATC5, ATC4, ATC3, FORM, ROUTE, STRENGTH }

    /** The orders the list can be shown in. CLOSEST is the default the owner chose. */
    enum class AltSort { CLOSEST, PRICE_ASC, PRICE_DESC, AVAILABILITY, ALPHA }

    data class AltPage(
        val counts: Map<AltClass, Int>,
        val rows: List<CloudCatalogRepository.AltRow>,
        val referenceStrength: String?,
        /**
         * The name the pack gives each therapeutic level for this product's own code, English and
         * Arabic, so the field reads "Penicillins (ATC 3)" instead of "level 3" three times over
         * (owner, 24 Dec 2026). A level the pack does not name stays absent, and the screen says
         * "level N" alone rather than repeating one name for three different groupings.
         */
        val atcNames: Map<AltClass, Pair<String?, String?>> = emptyMap(),
        /**
         * The product the comparison was asked about is not a row of the medicines pack on this
         * phone: the search that offered it reads a wider index than the pack does. That is a fact
         * about this phone, not a read that failed, and the screen says which of the two it is
         * (QA round on 1.0.177, 26 Dec 2026: the tool answered "Couldn't check now" for a product
         * it had just listed).
         */
        val referenceMissing: Boolean = false,
    )

    /**
     * A strength as one number, so "457 mg/5 ml", "91.4 mg/ml" and "0.0914 g/ml" are the same thing.
     *
     * The owner's rule of 24 Dec 2026: comparing the raw text matched 21 products where the real
     * number is 28. Everything lands in milligrams: a solid is its total mg, a liquid its mg per ml,
     * and a combination adds its parts (a salt's own mass is not in this file).
     *
     * The total is for reading a single figure. Equality is decided on [strengthParts], because two
     * different ratios can add up to the same total (owner's review, 27 Dec 2026).
     */
    fun strengthValue(text: String?): Pair<String, Double>? =
        strengthParts(text)?.let { (kind, parts) -> kind to parts.sum() }

    /**
     * A strength split into its parts, in milligrams (milligrams per millilitre for a liquid), one
     * per ingredient: "400 mg + 57 mg" is two parts, "457 mg" is one.
     *
     * Summing them made 500 mg + 125 mg equal to 400 mg + 225 mg, and 1,000 mg read as 1 mg because
     * every comma was turned into a decimal point (owner's review, 27 Dec 2026). A comma inside a
     * number is a thousands mark unless it is followed by one or two digits.
     */
    fun strengthParts(text: String?): Pair<String, List<Double>>? {
        val raw = text?.lowercase()?.replace('µ', 'u')?.replace('μ', 'u')?.trim() ?: return null
        val t = thousandsRemoved(raw).replace(',', '.').replace(Regex("\\s+"), " ")
        fun mg(v: Double, u: String?): Double? = when ((u ?: "mg").trim()) {
            "mg" -> v
            "g" -> v * 1000.0
            "mcg", "ug" -> v / 1000.0
            else -> null
        }
        // A combination keeps its parts: "1100 microgram + 99 mg + 25 mg" is three of them, and
        // "400 mg + 57 mg / 5 ml" is those parts per millilitre.
        if (t.contains('+')) {
            val part = Regex("^([0-9.]+)\\s*(mg|mcg|ug|µg|g|milligrams?|micrograms?|grams?)\\s*(?:/\\s*([0-9.]+)\\s*(?:ml|l))?$")
            val parts = mutableListOf<Double>()
            var per: Double? = null
            var readAll = true
            for (chunk in t.split('+')) {
                val piece = chunk.trim()
                if (piece.isEmpty()) continue
                val m = part.find(piece)
                if (m == null) { readAll = false; break }
                val v = m.groupValues[1].toDoubleOrNull() ?: run { readAll = false; 0.0 }
                val u = m.groupValues[2].lowercase().let {
                    when {
                        it.startsWith("micro") || it == "mcg" || it == "ug" || it == "µg" -> "mcg"
                        it.startsWith("milli") -> "mg"
                        it.startsWith("gram") -> "g"
                        else -> it
                    }
                }
                parts.add(mg(v, u) ?: run { readAll = false; 0.0 })
                m.groupValues[3].toDoubleOrNull()?.let { if (it > 0.0) per = it }
            }
            if (readAll && parts.isNotEmpty()) {
                return if (per != null) "liquid" to parts.map { it / per!! } else "solid" to parts
            }
        }
        Regex("^([0-9.]+) ?(mg|g|mcg|ug)$").find(t)?.let { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return null
            return mg(v, m.groupValues[2])?.let { "solid" to listOf(it) }
        }
        Regex("^([0-9.]+) ?(mg|g|mcg|ug) ?/ ?([0-9.]*)? ?(ml|l)?$").find(t)?.let { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return null
            val per = m.groupValues[3].toDoubleOrNull() ?: 1.0
            if (per <= 0.0) return null
            val total = mg(v, m.groupValues[2]) ?: return null
            return "liquid" to listOf(total / per)
        }
        Regex("^([0-9.]+) ?/ ?([0-9.]+) ?(mg|g|mcg|ug) ?(?:/ ?([0-9.]*)? ?(ml|l)?)?$").find(t)?.let { m ->
            val a = m.groupValues[1].toDoubleOrNull() ?: return null
            val b = m.groupValues[2].toDoubleOrNull() ?: return null
            val parts = listOf(
                mg(a, m.groupValues[3]) ?: return null,
                mg(b, m.groupValues[3]) ?: return null,
            )
            val per = m.groupValues[4].toDoubleOrNull()
            return if (per != null && per > 0.0) "liquid" to parts.map { it / per } else "solid" to parts
        }
        return null
    }

    /** "1,000" is a thousand, "0,5" is a half: a comma between digits is a thousands mark only
     *  when exactly three digits follow it and no digit follows those. */
    private fun thousandsRemoved(s: String): String =
        s.replace(Regex("(?<=\\d),(?=\\d{3}(?!\\d))"), "")

    private fun sameStrength(a: String?, b: String?): Boolean {
        val x = strengthParts(a) ?: return false
        val y = strengthParts(b) ?: return false
        if (x.first != y.first) return false
        // The same composition, part for part. A different ratio is a different strength even when
        // the parts add up to the same total.
        if (x.second.size != y.second.size) return false
        return x.second.zip(y.second).all { (p, q) ->
            kotlin.math.abs(p - q) <= maxOf(p * 0.02, 0.05)
        }
    }

    /**
     * One page of alternatives: the counts every classification would show, and the rows of the one
     * the person picked, in the order they picked.
     *
     * Every classification skips the reference's own packs (same trade name at the same company) and
     * a classification with no rows is left out of [counts] by the screen, never shown empty.
     */
    /**
     * The counts every classification would show for this product, and nothing else.
     *
     * One implementation behind both callers: this returns the map [altPage] itself returns for the
     * same product, so a count printed on the drug page can never disagree with the list behind the
     * alternatives tile. The drug page asks for the numbers alone instead of a page of rows it never
     * draws; the rows are still read inside altPage, which is the only place the count queries live.
     */
    fun altCounts(ctx: Context, productId: String, category: String): Map<AltClass, Int>? =
        altPage(ctx, productId, category, AltClass.COMBINATION, AltSort.CLOSEST, limit = 1)?.counts

    fun altPage(
        ctx: Context,
        productId: String,
        category: String,
        cls: AltClass,
        sort: AltSort,
        limit: Int = 60,
    ): AltPage? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val ref = try {
            db.rawQuery(
                "SELECT COALESCE(atc_code,''), COALESCE(strength_display,''), " +
                    "COALESCE(NULLIF(trim(dosage_form_std_en),''),''), COALESCE(route_std_en,''), " +
                    "COALESCE(trade_name_en,''), COALESCE(company_id,-1) FROM product WHERE pd_med = ? LIMIT 1",
                arrayOf(productId),
            ).use { c ->
                if (!c.moveToFirst()) return AltPage(
                    counts = emptyMap(),
                    rows = emptyList(),
                    referenceStrength = null,
                    referenceMissing = true,
                )
                listOf(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getInt(5).toString())
            }
        } catch (_: Exception) {
            return null
        }
        val atc = ref[0].trim()
        val strength = ref[1]
        val form = ref[2]
        val route = ref[3]
        val selfName = ref[4]
        val selfCompany = ref[5].toIntOrNull() ?: -1
        // Alternatives are a pharmacist's tool for medicines: cosmetics, supplements, herbal,
        // devices, biocides and "other" are not alternatives to a drug and a drug is not an
        // alternative to them (owner's decision through main, 26 Dec 2026). The department flag is
        // the catalogue's own `is_drug`, so the rule lives in one place.
        val drugOnly = " AND p.department_id IN (SELECT department_id FROM department WHERE is_drug = 1) "
        // Text on both sides, for the reason given on selfClause above.
        val self = " AND NOT (COALESCE(p.trade_name_en,'') = ? AND CAST(COALESCE(p.company_id,-1) AS TEXT) = ?) " + drugOnly
        // The reference's ingredients, widened to the pack codes that carry the same substance.
        val family = ingredientFamily(db, productId)
        val familyMarks = if (family.isEmpty()) "NULL" else family.joinToString(",") { "?" }
        // The form, route and strength classes are this medicine in another pack, not the whole
        // therapeutic group. Searching the group returned other substances under a label that reads
        // like a like-for-like match (owner's review, 27 Dec 2026). The group keeps its own
        // classification, ATC 3, where the label says what it is.
        val sameIngredient = " AND p.pd_med IN (SELECT pi2.pd_med FROM product_ingredient pi2 " +
            "WHERE pi2.pd_ing IN ($familyMarks)) "
        val selfArgs = arrayOf(selfName, selfCompany.toString())
        fun prefixRange(prefix: String): Array<String>? {
            val upper = prefixUpperBound(prefix) ?: return null
            return arrayOf(prefix, upper)
        }
        val atc3 = if (atc.length >= 4) prefixRange(atc.take(4)) else null
        val atc4 = if (atc.length >= 5) prefixRange(atc.take(5)) else null

        // No LIMIT here. The order this page shows is decided from values the pack does not hold in
        // one place (the price is in the prices pack, availability in a sentence), so cutting the
        // list before ordering made "cheapest" the cheapest of an arbitrary 60 rows
        // (owner's review, 27 Dec 2026). Every candidate is read, ordered, and only then cut.
        fun ids(sql: String, args: Array<String>): List<String> = try {
            db.rawQuery(sql, args).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } }
            }
        } catch (_: Exception) {
            emptyList()
        }
        fun countOf(sql: String, args: Array<String>): Int = try {
            db.rawQuery(sql, args).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        } catch (_: Exception) {
            0
        }

        // "Same composition" means the same set of ingredients, not "contains everything the
        // reference contains": counting only the rows that matched made paracetamol + codeine a
        // composition match for paracetamol, and it led the list (owner's review, 27 Dec 2026).
        val combination = sameCompositionQuery(productId, selfName, selfCompany, self, family)
        val combinationSql = combination.sql
        val combinationArgs = combination.args

        val substanceSql = "SELECT DISTINCT p.pd_med FROM product_ingredient pi JOIN product p ON p.pd_med = pi.pd_med " +
            "WHERE pi.pd_ing IN ($familyMarks) AND pi.pd_med <> ?" + self
        val substanceArgs = (family + listOf(productId, selfName, selfCompany.toString())).toTypedArray()

        val counts = LinkedHashMap<AltClass, Int>()
        counts[AltClass.COMBINATION] = countOf(
            "SELECT COUNT(*) FROM (" + combinationSql + ")", combinationArgs,
        )
        counts[AltClass.SUBSTANCE] = countOf("SELECT COUNT(*) FROM (" + substanceSql + ")", substanceArgs)
        if (atc.isNotEmpty()) {
            counts[AltClass.ATC5] = countOf("SELECT COUNT(*) FROM product p WHERE p.atc_code = ? AND p.pd_med <> ?" + self,
                arrayOf(atc, productId, selfName, selfCompany.toString()))
        }
        atc4?.let {
            counts[AltClass.ATC4] = countOf(
                "SELECT COUNT(*) FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ?" + self,
                arrayOf(it[0], it[1], productId, selfName, selfCompany.toString()),
            )
        }
        atc3?.let {
            counts[AltClass.ATC3] = countOf(
                "SELECT COUNT(*) FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ?" + self,
                arrayOf(it[0], it[1], productId, selfName, selfCompany.toString()),
            )
            if (form.isNotBlank()) counts[AltClass.FORM] = countOf(
                "SELECT COUNT(*) FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ? AND p.dosage_form_std_en = ?" + sameIngredient + self,
                (listOf(it[0], it[1], productId, form) + family + listOf(selfName, selfCompany.toString())).toTypedArray(),
            )
            if (route.isNotBlank()) counts[AltClass.ROUTE] = countOf(
                "SELECT COUNT(*) FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ? AND p.route_std_en = ?" + sameIngredient + self,
                (listOf(it[0], it[1], productId, route) + family + listOf(selfName, selfCompany.toString())).toTypedArray(),
            )
        }

        // The strength class is decided here rather than in SQL: the pack stores the strength as text
        // in a dozen shapes, and only the normaliser above can tell "457 mg/5 ml" from "91.4 mg/ml".
        val strengthCandidates = if (atc3 != null) {
            try {
                db.rawQuery(
                    "SELECT p.pd_med, p.strength_display FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ?" + sameIngredient + self,
                    (listOf(atc3[0], atc3[1], productId) + family + listOf(selfName, selfCompany.toString())).toTypedArray(),
                ).use { c ->
                    buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
                }
            } catch (_: Exception) {
                emptyList()
            }
        } else emptyList()
        val strengthIds = strengthCandidates.filter { sameStrength(it.second, strength) }.map { it.first }
        if (strengthIds.isNotEmpty()) counts[AltClass.STRENGTH] = strengthIds.size

        val chosenIds: List<String> = when (cls) {
            AltClass.COMBINATION -> ids(combinationSql, combinationArgs)
            AltClass.SUBSTANCE -> ids(substanceSql, substanceArgs)
            AltClass.ATC5 -> if (atc.isEmpty()) emptyList() else ids(
                "SELECT p.pd_med FROM product p WHERE p.atc_code = ? AND p.pd_med <> ?" + self,
                arrayOf(atc, productId, selfName, selfCompany.toString()),
            )
            AltClass.ATC4 -> if (atc4 == null) emptyList() else ids(
                "SELECT p.pd_med FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ?" + self,
                arrayOf(atc4[0], atc4[1], productId, selfName, selfCompany.toString()),
            )
            AltClass.ATC3 -> if (atc3 == null) emptyList() else ids(
                "SELECT p.pd_med FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ?" + self,
                arrayOf(atc3[0], atc3[1], productId, selfName, selfCompany.toString()),
            )
            AltClass.FORM -> if (atc3 == null || form.isBlank()) emptyList() else ids(
                "SELECT p.pd_med FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ? AND p.dosage_form_std_en = ?" + sameIngredient + self,
                (listOf(atc3[0], atc3[1], productId, form) + family + listOf(selfName, selfCompany.toString())).toTypedArray(),
            )
            AltClass.ROUTE -> if (atc3 == null || route.isBlank()) emptyList() else ids(
                "SELECT p.pd_med FROM product p WHERE p.atc_code >= ? AND p.atc_code < ? AND p.pd_med <> ? AND p.route_std_en = ?" + sameIngredient + self,
                (listOf(atc3[0], atc3[1], productId, route) + family + listOf(selfName, selfCompany.toString())).toTypedArray(),
            )
            AltClass.STRENGTH -> strengthIds
        }

        // A guard, not a limit that changes an answer: no ATC group in the pack holds thousands of
        // products, and building a row for every one of a runaway list would stall the page. The
        // real cut is applied to the ordered list at the end.
        val candidates = if (chosenIds.size > 2000) chosenIds.take(2000) else chosenIds
        // The badge is a price claim about THIS medicine, so it needs the peer to agree with the
        // reference on ingredient, strength, form and route and to come from another maker. Every
        // local path hardcoded it false, so the badge could never appear at all (owner's review,
        // 27 Dec 2026). Route and maker are not on the catalogue row, so they are read for the
        // candidates in one pass, in chunks small enough for the statement's parameter limit.
        val peerMeta = HashMap<String, Pair<String, String>>()
        candidates.chunked(400).forEach { chunk ->
            val marks = chunk.joinToString(",") { "?" }
            try {
                db.rawQuery(
                    "SELECT pd_med, COALESCE(route_std_en, ''), CAST(COALESCE(company_id, '') AS TEXT) " +
                        "FROM product WHERE pd_med IN ($marks)",
                    chunk.toTypedArray(),
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0) ?: continue
                        peerMeta[id] = (c.getString(1) ?: "") to (c.getString(2) ?: "")
                    }
                }
            } catch (_: Exception) {
                // No route or maker column on this pack: no badge, which is the safe answer.
            }
        }
        val rows = candidates.mapNotNull { id ->
            val row = StaticCatalog.rowFor(ctx, id) ?: return@mapNotNull null
            CloudCatalogRepository.AltRow(
                rowNo = legacyRowFor(ctx, id) ?: 0L,
                nameEn = row.nameEn,
                nameAr = row.nameAr,
                formEn = row.formEn,
                formAr = row.formAr,
                price = currentPrice(ctx, id)?.price ?: lowestPrice(ctx, id)?.priceEgp,
                availability = StaticCatalog.availabilityFor(ctx, id),
                sameForm = row.formEn != null && row.formEn.equals(form, true),
                strengthEn = row.strength,
                strengthAr = row.strength,
                badge = peerMeta[id]?.let { (peerRoute, peerCompany) ->
                    route.isNotBlank() && peerRoute.equals(route, true) &&
                        selfCompany >= 0 && peerCompany.isNotBlank() &&
                        peerCompany != selfCompany.toString() &&
                        sameStrength(row.strength, strength)
                } ?: false,
                productId = id,
            )
        }
        val sameStrengthOf = { r: CloudCatalogRepository.AltRow -> sameStrength(r.strengthEn, strength) }
        val sorted = when (sort) {
            AltSort.CLOSEST -> rows.sortedWith(
                compareByDescending<CloudCatalogRepository.AltRow> { sameStrengthOf(it) }
                    .thenByDescending { it.sameForm }
                    .thenByDescending { (it.formEn ?: "").equals(form, true) }
                    .thenBy { it.price ?: Double.MAX_VALUE },
            )
            AltSort.PRICE_ASC -> rows.sortedBy { it.price ?: Double.MAX_VALUE }
            AltSort.PRICE_DESC -> rows.sortedByDescending { it.price ?: -1.0 }
            // The pack records availability as a sentence ("Available 86%", "Not available"); the
            // number inside it is what "most available" means.
            AltSort.AVAILABILITY -> rows.sortedByDescending { r ->
                Regex("[0-9]+").find(r.availability ?: "")?.value?.toIntOrNull() ?: -1
            }
            AltSort.ALPHA -> rows.sortedBy { (it.nameEn ?: it.nameAr ?: "").lowercase() }
        }
        // The pack names a group only on the row that carries that code, so a level's own name is
        // read from a product whose code is exactly that level's code; many levels have no such row
        // and stay unnamed on purpose.
        fun groupOf(code: String?): Pair<String?, String?> {
            if (code.isNullOrBlank()) return null to null
            return try {
                db.rawQuery(
                    "SELECT atc_group_en, atc_group_ar FROM product WHERE atc_code = ? LIMIT 1",
                    arrayOf(code),
                ).use { c ->
                    if (c.moveToFirst()) {
                        (if (c.isNull(0)) null else c.getString(0)) to
                            (if (c.isNull(1)) null else c.getString(1))
                    } else null to null
                }
            } catch (_: Exception) {
                null to null
            }
        }
        val atcNames = LinkedHashMap<AltClass, Pair<String?, String?>>()
        if (atc.length >= 7) atcNames[AltClass.ATC5] = groupOf(atc)
        if (atc.length >= 5) atcNames[AltClass.ATC4] = groupOf(atc.take(5))
        if (atc.length >= 4) atcNames[AltClass.ATC3] = groupOf(atc.take(4))

        // The cut is applied to the ordered list, not before it.
        return AltPage(
            counts = counts, rows = sorted.take(limit), referenceStrength = strength, atcNames = atcNames,
        )
    }

    /** One read of an alternatives page, with the two answers that are not "no rows". */
    data class AltOutcome(val page: AltPage?, val failed: Boolean, val noBasis: Boolean)

    /**
     * The page the screen shows, read once.
     *
     * [noBasis] is the negation of having anything to compare on. A product with an ingredient and a
     * code but no peers is an answer of none; a product with neither is the other sentence. The
     * screen had the flag the wrong way round, so it said a product had no basis when it had one
     * (owner's review, 27 Dec 2026).
     */
    fun altOutcome(
        ctx: Context,
        productId: String,
        category: String,
        cls: AltClass,
        sort: AltSort,
        limit: Int = 60,
    ): AltOutcome {
        val page = altPage(ctx, productId, category, cls, sort, limit)
        return AltOutcome(page, page == null, !hasAlternativeBasis(ctx, productId))
    }

    /**
     * The reference's own ingredient codes, widened to every code in the pack that carries the same
     * substance key.
     *
     * The catalogue keeps a salt and its base under different codes ("Amoxicillin" and "Amoxicillin
     * trihydrate"), and comparing the raw codes split one medicine into several groups - the same
     * defect IngredientKey was written to fix on the cloud path, still present here because this path
     * compared pd_ing (owner's review, 27 Dec 2026). The ingredient table is a few thousand small
     * rows, so reading it once per page and matching on the key is cheap.
     */
    private fun ingredientFamily(db: DeviceDb.DbHandle, productId: String): List<String> {
        val mine = try {
            db.rawQuery(
                "SELECT pi.pd_ing, COALESCE(i.inn_name, '') FROM product_ingredient pi " +
                    "LEFT JOIN ingredient i ON i.pd_ing = pi.pd_ing WHERE pi.pd_med = ?",
                arrayOf(productId),
            ).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.let { add(it to (c.getString(1) ?: "")) } }
            }
        } catch (_: Exception) {
            emptyList()
        }
        if (mine.isEmpty()) return emptyList()
        val keys = mine.map { IngredientKey.of(it.second) }.filter { it.isNotBlank() }.toSet()
        val family = mine.map { it.first }.toMutableSet()
        if (keys.isNotEmpty()) {
            try {
                db.rawQuery("SELECT pd_ing, COALESCE(inn_name, '') FROM ingredient", null).use { c ->
                    while (c.moveToNext()) {
                        val code = c.getString(0) ?: continue
                        if (IngredientKey.of(c.getString(1)) in keys) family.add(code)
                    }
                }
            } catch (_: Exception) {
                // A pack without the ingredient table still compares the codes it has.
            }
        }
        return family.toList()
    }

    /** A statement and its arguments, kept together so a caller can append a LIMIT or wrap a COUNT. */
    internal class SqlArgs(val sql: String, val args: Array<String>)

    /**
     * The products whose own set of active ingredients is exactly this product's set.
     *
     * The count of every ingredient row has to equal the reference's ingredient count, and the count
     * of the rows that are among the reference's ingredients has to equal it too. Filtering first and
     * counting after - which is what this did until 27 Dec 2026 - counted only the match, so any
     * product that contained the reference's ingredients and more passed: paracetamol + codeine was
     * listed as the same composition as paracetamol. This is the shape [sameIngredientIds] uses.
     *
     * [self] is the caller's own exclusion clause (the reference's own packs, and non-drug
     * departments), written against the alias `p`.
     */
    internal fun sameCompositionQuery(
        productId: String,
        selfName: String,
        selfCompany: Int,
        self: String,
        family: List<String> = emptyList(),
    ): SqlArgs {
        val refCount = "(SELECT COUNT(DISTINCT pd_ing) FROM product_ingredient WHERE pd_med = ?)"
        val marks = if (family.isEmpty()) "NULL" else family.joinToString(",") { "?" }
        val sql = "SELECT p.pd_med FROM product p " +
            "JOIN product_ingredient pi ON pi.pd_med = p.pd_med " +
            "WHERE p.pd_med <> ?" + self +
            " GROUP BY p.pd_med " +
            "HAVING COUNT(DISTINCT pi.pd_ing) = $refCount " +
            "AND COUNT(DISTINCT CASE WHEN pi.pd_ing IN ($marks) THEN pi.pd_ing END) = $refCount"
        return SqlArgs(
            sql,
            (listOf(productId, selfName, selfCompany.toString(), productId) + family + productId)
                .toTypedArray(),
        )
    }

    /**
     * The alternatives sheet, built from the file: same ATC code, same strength first, each with its
     * own cheapest local price. Empty when the product carries no code - the sheet says so rather
     * than implying there are no peers.
     */
    fun altRows(ctx: Context, productId: String, category: String, limit: Int = 24): List<CloudCatalogRepository.AltRow>? {
        // Null means the medicines pack is not open on this phone, which is a read that could not be
        // made. An empty list means the pack was read and has nothing to show. The screen says
        // different things for the two, and before this it could not tell them apart: every failure
        // arrived as "no alternatives" (main, 18 Dec 2026).
        if (DeviceDb.open(ctx, DeviceDb.Part.Medicines) == null) return null
        val reference = StaticCatalog.rowFor(ctx, productId) ?: return emptyList()
        return alternativeIds(ctx, productId, limit).mapNotNull { id ->
            val row = StaticCatalog.rowFor(ctx, id) ?: return@mapNotNull null
            // The comparison rows carry each product's own current price, so a list of alternatives
            // never quotes an old sheet value as today's (owner's rule, 23 Dec 2026).
            val price = currentPrice(ctx, id)?.price ?: lowestPrice(ctx, id)?.priceEgp
            CloudCatalogRepository.AltRow(
                rowNo = legacyRowFor(ctx, id) ?: 0L,
                nameEn = row.nameEn,
                nameAr = row.nameAr,
                formEn = row.formEn,
                formAr = row.formAr,
                price = price,
                // The prices pack records a market status per product; the sheet drew "Availability
                // unknown" for every row because this was hardcoded null.
                availability = StaticCatalog.availabilityFor(ctx, id),
                sameForm = row.formEn != null && row.formEn.equals(reference.formEn, true),
                strengthEn = row.strength,
                strengthAr = row.strength,
                badge = false,
                productId = id,
            )
        }
    }

    /**
     * True when this product has anything to compare on: an ATC code or at least one ingredient.
     *
     * The screen needs this to keep three answers apart: nothing to compare with, a read that failed,
     * and a real answer of none. Without it the third sentence claims a comparison that never
     * happened (main, 18 Dec 2026).
     */
    /**
     * What the pack can compare this product on.
     *
     * [readable] is false when the question could not be answered at all (no pack open, a table the
     * installed pack does not carry), and that is not the same answer as "the product has nothing
     * recorded" (owner, 24 Dec 2026: the alternatives screen denied a basis while 24 alternatives
     * were listed under it). The two reads are separate statements for the same reason: one missing
     * table used to fail both, and the failure was reported as a fact about the product.
     */
    data class AltBasis(
        val readable: Boolean,
        val atcCode: String?,
        val ingredientCount: Int,
    ) {
        val hasAtc: Boolean get() = !atcCode.isNullOrBlank()
        val hasIngredient: Boolean get() = ingredientCount > 0
        val hasAny: Boolean get() = hasAtc || hasIngredient
    }

    fun alternativeBasis(ctx: Context, productId: String): AltBasis {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
            ?: return AltBasis(readable = false, atcCode = null, ingredientCount = 0)
        val atc = try {
            db.rawQuery("SELECT atc_code FROM product WHERE pd_med = ? LIMIT 1", arrayOf(productId))
                .use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
        } catch (_: Exception) {
            return AltBasis(readable = false, atcCode = null, ingredientCount = 0)
        }
        val ingredients = try {
            db.rawQuery(
                "SELECT COUNT(*) FROM product_ingredient WHERE pd_med = ?",
                arrayOf(productId),
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        } catch (_: Exception) {
            0
        }
        return AltBasis(readable = true, atcCode = atc, ingredientCount = ingredients)
    }

    fun hasAlternativeBasis(ctx: Context, productId: String): Boolean =
        alternativeBasis(ctx, productId).hasAny

    /**
     * The ATC group this product belongs to and its peers in it, read from the phone. [prefixLen] 4
     * is ATC level 3, the group the Alternatives screen shows. Null only when the static pack is not
     * installed; a product with no code comes back with a null [CloudCatalogRepository.AtcAlternatives.atcCode],
     * which the screen renders as "no classification recorded", not as a failure.
     */
    fun atcAlternatives(
        ctx: Context,
        productId: String,
        prefixLen: Int = 4,
        limit: Int = 24,
    ): CloudCatalogRepository.AtcAlternatives? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val raw = try {
            db.rawQuery("SELECT atc_code FROM product WHERE pd_med = ? LIMIT 1", arrayOf(productId))
                .use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (_: Exception) {
            null
        }
        val code = raw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", true) }
        if (code == null) return CloudCatalogRepository.AtcAlternatives(null, null, emptyList())
        val prefix = code.take(prefixLen.coerceAtLeast(1))
        // The product itself is excluded by its own id, not by its code: two products that share a
        // code are exactly the peers this list exists to show, and excluding the code excluded all
        // of them (main, 18 Dec 2026). The range replaces LIKE for the same reason it does above.
        val upper = prefixUpperBound(prefix)
        val ids = try {
            if (upper == null) {
                emptyList()
            } else {
                db.rawQuery(
                    "SELECT pd_med FROM product WHERE atc_code >= ? AND atc_code < ? AND pd_med <> ? LIMIT ?",
                    arrayOf(prefix, upper, productId, limit.toString()),
                ).use { c ->
                    val out = ArrayList<String>()
                    while (c.moveToNext()) c.getString(0)?.let { out.add(it) }
                    out
                }
            }
        } catch (_: Exception) {
            emptyList<String>()
        }
        val reference = StaticCatalog.rowFor(ctx, productId)
        val rows = ids.mapNotNull { id ->
            val row = StaticCatalog.rowFor(ctx, id) ?: return@mapNotNull null
            CloudCatalogRepository.AltRow(
                rowNo = legacyRowFor(ctx, id) ?: 0L,
                nameEn = row.nameEn,
                nameAr = row.nameAr,
                formEn = row.formEn,
                formAr = row.formAr,
                price = currentPrice(ctx, id)?.price ?: lowestPrice(ctx, id)?.priceEgp,
                availability = null,
                sameForm = row.formEn != null && row.formEn.equals(reference?.formEn, true),
                strengthEn = row.strength,
                strengthAr = row.strength,
                badge = false,
                productId = id,
            )
        }
        return CloudCatalogRepository.AtcAlternatives(code, prefix, rows)
    }

    /**
     * The cheapest current pack price on the phone, or null when no pack is priced. The search card
     * shows a price only when this answers: no dash, no zero, no placeholder.
     */
    fun cheapestPrice(productId: String?): Double? {
        val c = app ?: return null
        if (productId.isNullOrBlank()) return null
        return try {
            currentPrice(c, productId)?.price ?: lowestPrice(c, productId)?.priceEgp
        } catch (_: Exception) {
            null
        }
    }

    /**
     * The comparison sheet: the current price first, then one row per priced pack with the date that
     * price was read. The pack rows are the old prices - they stay here, with their own dates, and
     * are never shown as the product's price (owner's rule, 23 Dec 2026).
     */
    fun pharmacyPrices(ctx: Context, productId: String, ar: Boolean = true): List<CloudCatalogRepository.PharmacyPrice> {
        val oldRows = packs(ctx, productId).filter { it.priceEgp != null }.map { pack ->
            CloudCatalogRepository.PharmacyPrice(
                source = pack.descriptionEn?.takeIf { it.isNotBlank() } ?: pack.descriptionAr.orEmpty(),
                url = null,
                price = pack.priceEgp,
                inStock = null,
                checkedAt = pack.priceDate,
                imageUrl = null,
            )
        }
        val current = currentPrice(ctx, productId) ?: return oldRows
        val currentRow = CloudCatalogRepository.PharmacyPrice(
            source = if (ar) "السعر الحالي" else "Current price",
            url = null,
            price = current.price,
            inStock = null,
            checkedAt = current.date,
            imageUrl = null,
        )
        return listOf(currentRow) + oldRows
    }

    /**
     * How many interaction pairs the changing file records for this product's own ingredients.
     * Null when the changing file is not on the phone (so the tile can say it is not downloaded),
     * 0 when the file is there and the product has no pair recorded.
     */
    fun interactionPairCount(ctx: Context, productId: String): Int? {
        val static = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        val changing = DeviceDb.interactionsDb(ctx) ?: return null
        val ids = try {
            static.rawQuery(
                "SELECT DISTINCT pd_ing FROM product_ingredient " +
                    "WHERE pd_med = ?",
                arrayOf(productId),
            ).use { c -> buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } } }
        } catch (e: Exception) {
            android.util.Log.w("PdPackRead", "product_ingredient keys for $productId: ${e.message}")
            emptyList()
        }
        if (ids.isEmpty()) return 0
        val marks = ids.joinToString(",") { "?" }
        // The pair table is (pd_ing_a, pd_ing_b, text_id, severity_rank, low_evidence, is_external).
        // It carries no pair_id, no status and no ingredient_a_id / ingredient_b_id, so the query
        // this replaces threw on its first column and the catch turned that into null, which the
        // tile reads as "not downloaded" even with the pack on the phone. One pair is one
        // (pd_ing_a, pd_ing_b) row; the two ids are matched against the product's own ingredient
        // keys, the same column pair the interactions screen reads.
        return try {
            changing.rawQuery(
                "SELECT count(DISTINCT pd_ing_a || '|' || pd_ing_b) FROM interaction_pair " +
                    "WHERE pd_ing_a IN ($marks) OR pd_ing_b IN ($marks)",
                (ids + ids).toTypedArray(),
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        } catch (e: Exception) {
            // A shape mismatch must not look like "no interactions": say so where a sweep can see it.
            android.util.Log.w("PdPackRead", "interaction_pair count for $productId: ${e.message}")
            null
        }
    }

    /**
     * The home slider, from the catalogue file's own home_slide table: visible rows only, in the
     * order the table gives. Null when the file is not on the phone, so the caller keeps its cache.
     */
    fun homeSlides(ctx: Context): List<CloudCatalogRepository.HomeSlide>? {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines) ?: return null
        return try {
            db.rawQuery(
                "SELECT slide_id, sort_order, title_en, title_ar, body_en, body_ar, image_url, target " +
                    "FROM home_slide WHERE COALESCE(is_hidden, 0) = 0 ORDER BY sort_order",
                null,
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            CloudCatalogRepository.HomeSlide(
                                id = c.getString(0) ?: "",
                                sortOrder = c.getInt(1),
                                titleEn = if (c.isNull(2)) "" else c.getString(2),
                                titleAr = if (c.isNull(3)) "" else c.getString(3),
                                bodyEn = if (c.isNull(4)) null else c.getString(4),
                                bodyAr = if (c.isNull(5)) null else c.getString(5),
                                imageUrl = if (c.isNull(6)) null else c.getString(6),
                                target = if (c.isNull(7)) null else c.getString(7),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /** The application context, for the few call sites that only have a row number and no Context. */
    @Volatile private var app: Context? = null

    fun init(ctx: Context) { app = ctx.applicationContext }

    /**
     * Both names for an old numeric row id, from the file. Null when the file is not there or the id
     * is unknown, which is the caller's cue to leave the name as it was.
     */
    /** Same lookup for callers that have no Context at hand (a compose state block, a worker). */
    fun productIdForLegacyRow(rowNo: Long): String? {
        val ctx = app ?: return null
        return productIdForLegacyRow(ctx, rowNo)
    }

    fun nameForLegacyRow(rowNo: Long): Pair<String?, String?>? {
        val ctx = app ?: return null
        val id = productIdForLegacyRow(ctx, rowNo) ?: return null
        val row = StaticCatalog.rowFor(ctx, id) ?: return null
        return row.nameEn to row.nameAr
    }

    /** Both names for a product id, from the file. */
    fun nameForProduct(productId: String): Pair<String?, String?>? {
        val ctx = app ?: return null
        val row = StaticCatalog.rowFor(ctx, productId) ?: return null
        return row.nameEn to row.nameAr
    }
}
