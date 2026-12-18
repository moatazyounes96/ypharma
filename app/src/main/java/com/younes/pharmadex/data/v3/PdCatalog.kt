package com.younes.pharmadex.data.v3

import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The mapper between the new api schema and the models the screens already render.
 *
 * Nothing here invents a value. A field the new schema does not carry stays null and its card hides,
 * and a product whose row carries no legacy id gets rowNo 0 rather than a made-up number.
 *
 * The one identity rule: api.search and api.drug_page both key a product by product_id (a uuid).
 * legacy_row_no / legacy_category are the old numeric keys, kept only for things that still live on
 * the old hosts (the community host's DR key, saved items, the device cache) and for the
 * detail/{category}/{rowNo} route that older builds and old saved items still open.
 *
 * The four departments the app can render. The new schema also has supplements, herbal, devices and
 * other; no screen has a category for them, so an unqualified search asks for these four only, which
 * is what the old app did.
 */
object PdCatalog {
    /**
     * Every department the catalogue has, from the one table that names them. This used to be a
     * four-code literal here and another one in the legacy repository, which is why supplements,
     * herbal and devices (2,726 products) were unreachable by search: the API could answer, the app
     * never asked. Nothing in the app may keep its own copy of this list.
     */
    val APP_DEPTS: List<String> = com.younes.pharmadex.CategoryLabels.DEPARTMENTS

    private const val NAME_INDEX_COLS = "product_id,trade_name_en,trade_name_ar,ingredient_names,department_code"

    private val STRENGTH = Regex("""^[\d.,]+\s*(mg|mcg|µg|ug|g|ml|iu|%|units?)$""", RegexOption.IGNORE_CASE)

    /**
     * True only when the whole string is one plain strength ("500 mg", "0.5 mg/ml" is not: it carries
     * a second unit). strength_display is a human-written label and is not trusted to be a strength:
     * it holds whole INCI composition sentences for cosmetic rows and, on Torvast, four salt masses
     * joined with " + ". A card that shows that reads as garbage, so anything that is not a single
     * number and unit shows nothing at all (main, 2026-12-09 17:22).
     */
    fun looksLikeStrength(s: String?): Boolean {
        val t = s?.trim() ?: return false
        if (t.isEmpty() || t.length > 24) return false
        if (t.contains('\n') || t.contains('+')) return false
        return STRENGTH.matches(t)
    }

    /** Department code the app's category maps to on the new schema. Null means "no category chosen". */
    fun deptForAppCategory(appCategory: String?): String? {
        val c = appCategory?.trim()?.lowercase().orEmpty()
        if (c.isEmpty()) return null
        if (c == "pesticides" || c == "disinfectants" || c == "biocides") return "biocides"
        // The old app had no category for supplements, herbal, devices or other, so it never showed them.
        return c.takeIf { it in APP_DEPTS }
    }

    /** App category for a search row: the old category when it is one the app can render, else the department. */
    private fun appCategoryOf(row: JSONObject): String {
        val legacy = row.optString("legacy_category").trim().lowercase()
        if (legacy in APP_DEPTS) return legacy
        val dept = row.optString("department_code").trim().lowercase()
        return if (dept in APP_DEPTS) dept else "drugs"
    }

    // ---- display-only enrichment ----------------------------------------------------------------
    // api.drug_page carries no dosage form and no company name (only company_id), but the detail
    // screen renders both. The search row already has form_en/form_ar and company_name, so the last
    // rows the user actually saw are kept here and used to fill those two fields when the same
    // product is opened. This is display only: nothing is keyed or looked up by it, and a miss just
    // leaves the card hidden.

    private const val ROW_CACHE = 200
    private val rowsByProduct = object : LinkedHashMap<String, SearchIdxRow>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SearchIdxRow>?): Boolean = size > ROW_CACHE
    }

    fun rememberRow(row: SearchIdxRow) {
        row.productId?.let { synchronized(rowsByProduct) { rowsByProduct[it] = row } }
    }

    fun rememberedRow(productId: String): SearchIdxRow? = synchronized(rowsByProduct) { rowsByProduct[productId] }

    // ---- search ---------------------------------------------------------------------------------

    /**
     * api.search(q, dept, lim). [dept] null searches every department the app can render, one call
     * each, merged by the server's own rank tier (0 exact, 1 prefix, 2 fuzzy, 3 same brand), then
     * common strengths first, then by name.
     *
     * Progressive paint (owner decision 2026-12-11): [onPartial] receives the merged list every
     * time a department answers, so the screen paints the departments that came back instead of
     * waiting for the slowest one. No department is dropped, and the final list is the same merged
     * list the wait-for-all path produced. A department that fails while others have already
     * painted does not blank the screen; if nothing came back at all, the failure is thrown and
     * becomes the usual error state.
     */
    suspend fun search(
        query: String,
        dept: String? = null,
        limit: Int = 25,
        onPartial: (suspend (List<SearchIdxRow>) -> Unit)? = null,
    ): Resource<List<SearchIdxRow>> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            // A blank query is not a browse. api.search with no text scans the whole department, and the
            // cosmetics department alone is 53,857 rows: measured 2026-12-09, that call dies with 57014
            // statement timeout after about forty seconds and comes back as a 500, which the user would
            // read as "the catalogue is down" the moment he taps a chip with an empty box. The screen
            // already shows the category's own recents for a blank search, so nothing is lost by not asking.
            if (q.isEmpty()) return@withContext Resource.Success(emptyList<SearchIdxRow>())
            try {
                val raw = when {
                    dept != null -> callSearch(q, dept, limit)
                    onPartial == null -> coroutineScope {
                        APP_DEPTS.map { d -> async { callSearch(q, d, limit) } }.flatMap { it.await() }
                    }
                    else -> fanOutProgressive(q, limit, onPartial)
                }
                Resource.Success(merge(raw, limit))
            } catch (e: com.younes.pharmadex.data.v3.PdApiException) {
                // 400 + SQLSTATE 22023 means the app asked for a department the catalogue does not have,
                // and the body names it. That is a bug on this side, never an empty result: an empty
                // array from a valid department is "nothing matched", and the two must not look alike.
                android.util.Log.e("PdSearch", "search rejected (${e.code}): ${e.body.take(300)}")
                Resource.Error(
                    if (e.code == 400) "The medicine catalog could not answer this search."
                    else "The medicine catalog is temporarily unavailable. Please retry.",
                    isOffline = false
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Resource.Error(
                    "The medicine catalog is temporarily unavailable. Please retry.",
                    isOffline = e.message?.contains("failed to connect", true) == true ||
                        e.message?.contains("timeout", true) == true ||
                        e.message?.contains("unable to resolve", true) == true
                )
            }
        }

    /**
     * The merged list the screen renders: best rank_tier first, then common strengths, then by name,
     * one row per product_id. Identical for a full wait and for a partial paint, so a department
     * landing late can only reorder the list, never duplicate a product.
     */
    private fun merge(raw: List<JSONObject>, limit: Int): List<SearchIdxRow> {
        val ranked = raw.sortedWith(
            compareBy<JSONObject>({ it.optInt("rank_tier", 3) }, { if (it.optBoolean("is_common_strength")) 0 else 1 },
                { it.optString("trade_name_en").lowercase() })
        )
        val seen = HashSet<String>()
        val out = ArrayList<SearchIdxRow>(limit)
        for (r in ranked) {
            val pid = r.optString("product_id").trim()
            if (pid.isEmpty() || !seen.add(pid)) continue
            out.add(searchRow(r))
            if (out.size >= limit) break
        }
        return out
    }

    /**
     * The seven-department fan-out, painted as it arrives (owner decision 2026-12-11).
     *
     * Each department is its own request and the screen used to wait for all seven, so the cost was
     * the slowest department, not the average. Here every answer is merged and handed to [onPartial]
     * immediately, then the rest join as they land; later paints are throttled to one per 120 ms so
     * a burst of fast answers does not repaint the list seven times.
     */
    private suspend fun fanOutProgressive(
        q: String, limit: Int, onPartial: suspend (List<SearchIdxRow>) -> Unit,
    ): List<JSONObject> = coroutineScope {
        val ch = Channel<List<JSONObject>>(Channel.UNLIMITED)
        val failures = java.util.Collections.synchronizedList(ArrayList<Throwable>())
        val jobs = APP_DEPTS.map { d ->
            launch {
                try {
                    ch.send(callSearch(q, d, limit))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    failures.add(e)
                }
            }
        }
        launch { jobs.joinAll(); ch.close() }
        val acc = ArrayList<JSONObject>()
        var painted = false
        var lastPaintAt = 0L
        for (batch in ch) {
            acc += batch
            val now = android.os.SystemClock.elapsedRealtime()
            if (!painted || now - lastPaintAt >= 120) {
                painted = true
                lastPaintAt = now
                onPartial(merge(acc, limit))
            }
        }
        if (acc.isEmpty() && failures.isNotEmpty()) throw failures[0]
        if (failures.isNotEmpty()) {
            android.util.Log.w("PdSearch", "search: ${failures.size} of ${APP_DEPTS.size} departments failed; the rest are shown")
        }
        acc
    }

    private suspend fun callSearch(q: String, dept: String, limit: Int): List<JSONObject> {
        val arr = PdApi.rpcArray("search", JSONObject().put("q", q).put("dept", dept).put("lim", limit))
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    }

    /**
     * A text column as the UI should see it.
     *
     * TRAP, and the reason this exists: org.json's optString returns the four letters "null" for a
     * JSON null on some paths instead of an empty string, and that word then renders on the card and
     * on the detail header (the v3path frames show "Null" under the trade name). Any new field read
     * from this API goes through text() (or isNull() first), never through optString directly.
     */
    private fun JSONObject.text(key: String): String? =
        optString(key).trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

    /**
     * The strength as catalog.product states it: strength_value with strength_unit, rendered exactly
     * as given (the database's units are not normalised yet, so no unit dictionary lives in the app).
     * Null when the value is absent, which arrives as both fields null together; 0 counts as absent
     * (72 products carry a 0). A percent is a strength in its own right and is never turned into a mass.
     */
    private fun strengthOf(r: JSONObject): String? {
        val v = if (r.isNull("strength_value")) null else r.optDouble("strength_value").takeIf { !it.isNaN() && it > 0 }
        val u = r.optString("strength_unit").trim()
        if (v == null) return null
        return if (u.isEmpty()) num(v) else "${num(v)} $u"
    }

    /** One api.search row as the result list renders it. */
    fun searchRow(r: JSONObject): SearchIdxRow {
        // api.search's ingredient_text_en is the whole composition, excipients included ("Atorvastatin
        // + Lactose monohydrate + Croscarmellose sodium + ..."), and the card renders each part as a
        // substance pill. Showing an excipient as if it were an active substance misleads a pharmacist,
        // so the card carries no ingredient line until the search row offers the actives alone. The
        // detail page already lists the actives from drug_page.
        val ingredient = ""
        return SearchIdxRow(
            category = appCategoryOf(r),
            // The old numeric id, when this product has one. 0 means "no legacy id": the detail screen
            // opens it by product_id and hides the things that are still keyed by the old id.
            rowNo = if (r.isNull("legacy_row_no")) 0L else r.optLong("legacy_row_no", 0L),
            productId = r.text("product_id"),
            tradeNameEn = r.text("trade_name_en").orEmpty(),
            tradeNameAr = r.text("trade_name_ar"),
            // The card's strength chip comes from the numeric field, never from strength_display,
            // which is a human-written label (main, 2026-12-09 17:26).
            sEn = strengthOf(r),
            subtitle = listOfNotNull(r.text("form_en")).joinToString("|").takeIf { it.isNotEmpty() },
            price = listOf("price_egp", "price_from_egp")
                .firstNotNullOfOrNull { k -> if (r.isNull(k)) null else r.optDouble(k, 0.0) }
                ?.takeIf { it > 0 }?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() },
            shortFormEn = r.text("form_en"),
            shortFormAr = r.text("form_ar"),
            // The company, when the search row carries it. A row that does not still gets its logo:
            // the card resolves the name from the catalogue on the phone by product id.
            companyEn = r.text("company_en"),
            companyAr = r.text("company_ar"),
            ingredientEn = ingredient.takeIf { it.isNotEmpty() },
            sourceDb = "api"
        )
    }

    // ---- detail ---------------------------------------------------------------------------------

    /**
     * api.drug_page(p_product_id) as a PackageDetail, plus the leaflet text for [lang].
     *
     * [category] and [rowNo] come from the row the user opened, because drug_page does not carry the
     * legacy id on its product object. They are for the old-keyed things only (community key, saved
     * items, cache); the record itself is fetched and identified by [productId].
     */
    suspend fun detail(
        productId: String,
        lang: String,
        category: String = "drugs",
        rowNo: Long = 0L
    ): Resource<PackageDetail> = withContext(Dispatchers.IO) {
        try {
            val page = PdApi.rpcObjectOrNull("drug_page", JSONObject().put("p_product_id", productId))
                ?: return@withContext Resource.Error("This product is not in the catalogue.")
            val prod = page.optJSONObject("product")
                ?: return@withContext Resource.Error("This product is not in the catalogue.")
            // Keep the record on the device under its product id, so this product opens again with no
            // network. The leaflet text is fetched separately and is not part of the stored record.
            com.younes.pharmadex.data.DeviceCache.putDetailByProduct(productId, page.toString())
            // Ask the catalogue whether this product's leaflet is usable before fetching any text. A
            // suppressed leaflet is not fetched at all: not from the leaflet project, and not from the
            // bundle file, which holds the same wrong text. Null (the question could not be answered)
            // behaves exactly as before, so a network blip cannot blank a good leaflet.
            val state = PdLeaflet.state(productId)
            val suppressed = state == PdLeaflet.STATE_NOT_USABLE || state == PdLeaflet.STATE_NONE
            val sections = if (suppressed) Leaflets(null, null) else leafletFor(page, productId, lang)
            val company = companyOf(prod)
            Resource.Success(mapDetail(page, prod, sections, lang, category, rowNo, company, state))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = com.younes.pharmadex.data.DeviceCache.getDetailByProduct(productId)?.let {
                runCatching { org.json.JSONObject(it) }.getOrNull()
            }
            val cachedProd = cached?.optJSONObject("product")
            if (cached != null && cachedProd != null) {
                Resource.Success(mapDetail(cached, cachedProd, Leaflets(null, null), lang, category, rowNo, companyOf(cachedProd), null))
            } else Resource.Error(
                "This product could not be loaded. Please retry.",
                isOffline = e.message?.contains("failed to connect", true) == true ||
                    e.message?.contains("timeout", true) == true
            )
        }
    }

    /** The bundle filename drug_page lists for [lang]; for a language with no leaflet, the English one. */
    private fun bundleFor(page: JSONObject, lang: String): String? {
        val arr = page.optJSONArray("leaflets") ?: return null
        var fallback: String? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val b = o.optString("bundle").trim()
            if (b.isEmpty()) continue
            if (o.optString("lang").equals(lang, true)) return b
            if (o.optString("lang").equals("en", true)) fallback = b
        }
        return fallback
    }

    /**
     * The leaflet in the requested language, plus the English one when that language has none. The
     * English text then lands in the English column only, so an Arabic screen shows nothing rather
     * than English dressed as Arabic.
     */
    private data class Leaflets(val own: List<LeafletSection>?, val englishFallback: List<LeafletSection>?)

    private suspend fun leafletFor(page: JSONObject, productId: String, lang: String): Leaflets {
        val own = PdLeaflet.load(productId, lang, bundleFor(page, lang))
        if (own != null || lang.equals("en", true)) return Leaflets(own, null)
        return Leaflets(null, PdLeaflet.load(productId, "en", bundleFor(page, "en")))
    }

    private data class Company(val nameEn: String?, val nameAr: String?, val logoUrl: String?)

    /** product.company_id -> api.company, best effort. A miss leaves the company card hidden. */
    private suspend fun companyOf(prod: JSONObject): Company? {
        val id = if (prod.isNull("company_id")) return null else prod.optInt("company_id", -1)
        if (id <= 0) return null
        return try {
            val arr = PdApi.get("company?company_id=eq.$id&select=name_en,name_ar,logo_url&limit=1")
            val o = arr.optJSONObject(0) ?: return null
            Company(
                o.text("name_en"),
                o.text("name_ar"),
                o.text("logo_url")
            )
        } catch (e: Exception) { null }
    }

    private fun num(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

    /**
     * The product's own strength on the detail page: strength_value + unit, and only when that is
     * absent, strength_display if it is one plain strength. The card never uses the display string;
     * the detail page keeps this fallback because a missing strength at the top of the page loses more
     * than a chip does.
     */
    private fun strengthOfProduct(prod: JSONObject): String? {
        val v = if (prod.isNull("strength_value")) null else prod.optDouble("strength_value").takeIf { !it.isNaN() }
        val u = prod.optString("strength_unit").trim()
        if (v != null && v > 0 && u.isNotEmpty()) return "${num(v)} $u"
        val d = prod.optString("strength_display").trim()
        return d.takeIf { looksLikeStrength(it) }
    }

    private fun section(sections: List<LeafletSection>?, code: String): String? {
        val s = sections?.firstOrNull { it.code == code } ?: return null
        val t = s.blocks.joinToString("\n") { it.text }.trim()
        return t.takeIf { it.isNotEmpty() }
    }

    /**
     * drug_page -> PackageDetail. Every leaflet section keeps the payload's own code, so the section
     * titles and order the detail screen already knows stay the same.
     */
    private fun mapDetail(
        page: JSONObject,
        prod: JSONObject,
        sections: Leaflets,
        lang: String,
        category: String,
        rowNo: Long,
        company: Company?,
        leafletState: String? = null
    ): PackageDetail {
        val ar = lang.equals("ar", true)

        // The requested language goes into its own column; a fallback English leaflet lands in the
        // English column only.
        val enSections = if (ar) sections.englishFallback else sections.own
        val arSections = if (ar) sections.own else null
        fun leaf(code: String): Pair<String?, String?> = section(enSections, code) to section(arSections, code)

        val ingredients = page.optJSONArray("ingredients") ?: JSONArray()
        val ingEn = ArrayList<String>()
        val ingAr = ArrayList<String>()
        for (i in 0 until ingredients.length()) {
            val o = ingredients.optJSONObject(i) ?: continue
            o.text("name")?.let { ingEn.add(it) }
            o.text("name_ar")?.let { ingAr.add(it) }
        }

        val form = rememberedRow(prod.optString("product_id"))
        // The standardised dosage form, when the page carries it. This is the form the row must show;
        // the remembered search row is only a fallback for a route that has no standard value, and
        // the manufacturer is never a fallback at all (Moa, 10 Dec 2026: Yasmin showed "باير").
        val formStdEn = prod.text("dosage_form_std_en") ?: prod.text("dosage_form_std")
        val formStdAr = prod.text("dosage_form_std_ar")
        // Each part is cleaned before the join: cleanAtc strips bullets only at the start of a line,
        // so cleaning the joined string leaves a stray bullet in the middle of the ATC line. A row
        // with a code and no group word prints the code alone, never a dangling separator.
        val atcEn = listOfNotNull(
            com.younes.pharmadex.data.LeafletText.cleanAtc(prod.text("atc_code")),
            com.younes.pharmadex.data.LeafletText.cleanAtc(prod.text("atc_group_en"))
        ).joinToString(" - ").takeIf { it.isNotEmpty() }
        val atcAr = listOfNotNull(
            com.younes.pharmadex.data.LeafletText.cleanAtc(prod.text("atc_code")),
            com.younes.pharmadex.data.LeafletText.cleanAtc(prod.text("atc_group_ar"))
        ).joinToString(" - ").takeIf { it.isNotEmpty() }

        // The column is price_egp. "price_from_egp" was asked for by this reader and by the search card
        // and is produced by nothing in the catalogue, so every price came back null and the screen fell
        // back to the leaflet line. Read the column that exists, keep the old key as a second chance for
        // a payload that still sends it, and treat 0 as no price rather than a free product.
        val price = listOf("price_egp", "price_from_egp")
            .firstNotNullOfOrNull { k -> if (prod.isNull(k)) null else prod.optDouble(k, 0.0) }
            ?.takeIf { it > 0 }

        // The logo gate: companyLogoOk is @Transient and defaults to false, and only the legacy
        // repository ever set it, so on this path DetailScreen returned before looking at either logo
        // source. A company row here is enough to let the hosted lookup answer, with the bundled set
        // as the offline fallback.
        return PackageDetail(
            companyLogoOk = company != null,
            category = category,
            rowNo = rowNo,
            productId = prod.text("product_id"),
            tradeNameEn = prod.text("trade_name_en").orEmpty(),
            tradeNameAr = prod.text("trade_name_ar"),
            nameStrengthEn = strengthOfProduct(prod),
            activeIngredientEn = ingEn.joinToString(", ").takeIf { it.isNotEmpty() },
            activeIngredientAr = ingAr.joinToString(", ").takeIf { it.isNotEmpty() },
            compositionTextEn = prod.text("composition_text_en"),
            compositionTextAr = prod.text("composition_text_ar"),
            dosageFormShortEn = form?.shortFormEn,
            dosageFormShortAr = form?.shortFormAr,
            dosageFormStd = formStdEn,
            dosageFormStdAr = formStdAr,
            // The standardised route, which the catalogue keeps on the product row. The served view
            // names it route_std / route_std_ar and the pack names it route_std_en / route_std_ar,
            // so both spellings are accepted. Null leaves the route tile hidden rather than invented.
            routeStd = prod.text("route_std") ?: prod.text("route_std_en"),
            routeStdAr = prod.text("route_std_ar"),
            // The product row's own pack size, when the payload carries it. Null leaves the detail
            // chip to the parsed prices-pack description, and nothing is invented.
            packSizeEn = prod.text("pack_size_en"),
            packSizeAr = prod.text("pack_size_ar"),
            // "form | manufacturer" is one row, so it only exists when there is a form to put first.
            // Built from the manufacturer alone it printed the company as the dosage form on every
            // product opened without a remembered search row.
            formManufacturerEn = (formStdEn ?: form?.shortFormEn)?.let { f ->
                listOfNotNull(f, company?.nameEn).joinToString(" | ")
            },
            formManufacturerAr = (formStdAr ?: form?.shortFormAr)?.let { f ->
                listOfNotNull(f, company?.nameAr).joinToString(" | ")
            },
            manufacturerEn = company?.nameEn,
            manufacturerAr = company?.nameAr,
            manufacturerLogoUrl = company?.logoUrl,
            productDescriptionEn = prod.text("description_en"),
            productDescriptionAr = prod.text("description_ar"),
            atcEn = atcEn,
            atcAr = atcAr,
            registrationNo = prod.text("registration_no"),
            registrationType = prod.text("registration_type"),
            marketingType = prod.text("marketing_type"),
            licenseStatus = prod.text("license_status"),
            pricingStatus = prod.text("pricing_status"),
            shelfLifeMonths = if (prod.isNull("shelf_life_months")) null else prod.optDouble("shelf_life_months").takeIf { !it.isNaN() },
            priceEgp = price,
            indicationsEn = leaf("indications").first,
            indicationsAr = leaf("indications").second,
            dosageEn = leaf("dosage").first,
            dosageAr = leaf("dosage").second,
            contraindicationsEn = leaf("contraindications").first,
            contraindicationsAr = leaf("contraindications").second,
            warningsEn = leaf("warnings").first,
            warningsAr = leaf("warnings").second,
            adverseEffectsEn = leaf("side_effects").first,
            adverseEffectsAr = leaf("side_effects").second,
            interactionsEn = leaf("interactions").first,
            interactionsAr = leaf("interactions").second,
            pregnancyLactationEn = leaf("pregnancy").first,
            pregnancyLactationAr = leaf("pregnancy").second,
            overdoseEn = leaf("overdose").first,
            overdoseAr = leaf("overdose").second,
            storageShelfLifeEn = leaf("storage").first,
            storageShelfLifeAr = leaf("storage").second,
            drivingMachinesEn = leaf("driving_machines").first,
            drivingMachinesAr = leaf("driving_machines").second,
            pharmacologyEn = leaf("pharmacology").first,
            pharmacologyAr = leaf("pharmacology").second,
            sourceDb = "api",
            leafletState = leafletState
        )
    }

    /**
     * Just the two trade names for a product, for the places that only need a label (a recent whose
     * Arabic name was never stored, a community post naming its drug). One drug_page call, no leaflet
     * and no company read, so it is cheap enough to run for a card.
     */
    suspend fun nameOf(productId: String): Pair<String?, String?>? = withContext(Dispatchers.IO) {
        try {
            val page = PdApi.rpcObjectOrNull("drug_page", JSONObject().put("p_product_id", productId))
                ?: return@withContext null
            val prod = page.optJSONObject("product") ?: return@withContext null
            prod.text("trade_name_en") to prod.text("trade_name_ar")
        } catch (e: Exception) { null }
    }

    // ---- the name index ---------------------------------------------------------------------------

    /**
     * Every name the catalogue has, from api.name_index: one row per product, keyed by product_id.
     * 81,231 rows on 2026-12-09, about 180 bytes each as tab-separated text (14.6 MB raw, 6.6 MB
     * gzipped), which is why the caller keeps it compressed on the device and loads it in the
     * background rather than before the first search.
     *
     * Keyset walk, never offset: order by product_id and ask for product_id=gt.<the last id seen>,
     * 1,000 rows at a time. Each row carries the department code, the same vocabulary api.search uses,
     * so a suggestion row labels itself without a second call.
     */
    suspend fun allNames(pageSize: Int = 1000): List<com.younes.pharmadex.data.NameIndex.Entry> =
        withContext(Dispatchers.IO) {
            val out = ArrayList<com.younes.pharmadex.data.NameIndex.Entry>(90000)
            var last = ""
            while (true) {
                val path = "name_index?select=$NAME_INDEX_COLS" +
                    "&order=product_id.asc&limit=$pageSize" +
                    if (last.isEmpty()) "" else "&product_id=gt.$last"
                // No fallback column list. The view carries department_code now (api.name_index row one
                // answered with it on 2026-12-09 18:23), and a retry without it would silently hand every
                // suggestion row a blank department and the wrong label. An error here is an error: the
                // caller keeps a previously loaded cache and retries later.
                val arr = try { PdApi.get(path) } catch (e: Exception) {
                    throw e
                }
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pid = o.text("product_id") ?: continue
                    val en = o.text("trade_name_en") ?: continue
                    out.add(
                        com.younes.pharmadex.data.NameIndex.Entry(
                            en = en,
                            ar = o.text("trade_name_ar"),
                            // name_index carries no department; the hit opens by product_id.
                            category = "",
                            rowNo = 0L,
                            sourceDb = "api",
                            ingEn = o.text("ingredient_names"),
                            ingAr = null,
                            productId = pid,
                            dept = o.text("department_code")?.lowercase()
                        )
                    )
                    last = pid
                }
                if (arr.length() < pageSize) break
            }
            out
        }

    // ---- legacy ---------------------------------------------------------------------------------

    /**
     * api.resolve_legacy(category, rowNo) -> product_id. The only fallback for a key saved before
     * the cutover: the old detail route, a saved item or a device cache entry whose product_id was
     * never stored. Returns null when the old id maps to nothing, which is not an error.
     */
    suspend fun resolveLegacy(category: String?, rowNo: Long): String? = withContext(Dispatchers.IO) {
        try {
            val args = JSONObject().put("p_row_no", rowNo)
                .put("p_category", if (category.isNullOrBlank()) JSONObject.NULL else category)
            val arr = PdApi.rpcArray("resolve_legacy", args)
            arr.optJSONObject(0)?.optString("product_id")?.trim()?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) { null }
    }
}
