package com.younes.pharmadex.data

import com.younes.pharmadex.BuildConfig
import com.younes.pharmadex.CategoryLabels
import com.younes.pharmadex.security.AntiScrapingGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

sealed class Resource<out T> {
    data object Loading : Resource<Nothing>()
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(val message: String, val isOffline: Boolean = false) : Resource<Nothing>()
}

data class EndpointConfig(
    val id: String,
    val name: String,
    val baseUrl: String,
    val anonKey: String
)

/**
 * Sharded Complementary Databases Repository:
 *
 * Each database holds a disjoint subset of items (partitioned by catalog slice).
 * - Database 1 (db1): "eda-drugs-b" (https://ymygbewxutoxxksdtxpo.supabase.co)
 * - Database 2 (db2): (https://zzksryycvywtdduhbgwb.supabase.co)
 *
 * Operations:
 * 1. Search queries are broadcasted to both shards in parallel.
 * 2. Every item remembers its origin `sourceDb` ("db1" or "db2").
 * 3. Detail queries for a package are dispatched directly to its home database shard.
 * 4. Category totals sum the counts from both partitions.
 */
object CloudCatalogRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val db1 = EndpointConfig(
        id = "db1",
        name = "EDA Shard 1 (eda-drugs-b)",
        baseUrl = RetiredHosts.BASE.trimEnd('/'),
        anonKey = RetiredHosts.KEY
    )

    val db2 = EndpointConfig(
        id = "db2",
        name = "EDA Shard 2",
        baseUrl = RetiredHosts.BASE.trimEnd('/'),
        anonKey = RetiredHosts.KEY
    )

    /**
     * True when the catalogue hosts are gone. They are: the owner retired them on 2026-12-15 and
     * every catalogue read comes from the file on the phone now. These functions answer "nothing"
     * instead of building a request against a blank base.
     */
    private val catalogueRetired: Boolean get() = db1.baseUrl.isBlank()

    /** True when both configured URLs point at the same Supabase project (the single-project layout). Then db2 is skipped so nothing is queried or listed twice. */
    val singleProject: Boolean = db1.baseUrl == db2.baseUrl

    val allShards = if (singleProject) listOf(db1) else listOf(db1, db2)

    // One list, from the one table that names a department: four literals here rejected supplements,
    // herbal and devices (B-06). Only the icon is local, since the table does not carry one.
    private val CATEGORY_ICONS = mapOf(
        "drugs" to "pill", "cosmetics" to "sparkles", "biocides" to "shield", "biological" to "dna",
        "supplements" to "pill", "herbal" to "herbal", "devices" to "devices"
    )
    val knownCategories = CategoryLabels.DEPARTMENTS.map { code ->
        CategoryInfo(code, CategoryLabels.categoryLabelEn(code), CategoryLabels.categoryLabelAr(code),
            0, CATEGORY_ICONS[code] ?: "pill")
    }

    /**
     * One card in the home slider. The admin platform owns these rows; the app only reads them.
     * `categoryId` is the deep-link target and must be one of [knownCategories] ids, otherwise the
     * card opens nothing (the admin form enforces the same list).
     */
    data class HomeSlide(
        val id: String,
        val sortOrder: Int,
        val titleEn: String,
        val titleAr: String,
        val bodyEn: String?,
        val bodyAr: String?,
        val imageUrl: String?,
        /** Where the card goes: feature:<name> or category:<slug>. Anything else does not navigate. */
        val target: String?,
        /**
         * An external link the admin put on the slide. When it is a real https URL the tap opens it
         * in the browser instead of the in-app target; when it is null or not https, the tap behaves
         * exactly as it did before this field existed.
         */
        val linkUrl: String? = null
    )

    /**
     * True only for a link the app may hand to the system browser: https, with a host, and nothing
     * else. Checked again at the moment of the tap, not only when the row was read, so a bad value
     * that reached the table can never launch an intent.
     */
    internal fun isOpenableHttpsLink(raw: String?): Boolean {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return false
        return try {
            val uri = java.net.URI(value)
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null
        } catch (_: Exception) {
            false
        }
    }

    /**
     * The slider as the admin left it: visible rows only, in the admin's order.
     *
     * Returns null when the read itself failed (network, non-2xx, unreadable body) and a list -
     * possibly empty - when the platform answered. The two are different facts: an empty list is the
     * admin hiding everything, and null is the app not knowing. Conflating them is what made a failed
     * read look like an admin decision.
     */
    suspend fun fetchHomeSlides(): List<HomeSlide>? = withContext(Dispatchers.IO) {
        try {
            // The app's own project, the one the build already points at: the table was moved there
            // on 21 Dec 2026 so the slider needs no second host and no second key.
            val base = com.younes.pharmadex.BuildConfig.AUTH_URL.trimEnd('/')
            val key = com.younes.pharmadex.BuildConfig.AUTH_PUBLISHABLE_KEY
            if (base.isBlank() || key.isBlank()) return@withContext null
            val path = "home_slides?select=id,sort_order,title_en,title_ar,body_en,body_ar,image_url,target,link_url" +
                "&is_hidden=eq.false&order=sort_order.asc&limit=20"
            val request = okhttp3.Request.Builder()
                .url("$base/rest/v1/$path")
                .header("apikey", key)
                .header("Authorization", "Bearer $key")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                val arr = org.json.JSONArray(body)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").orEmpty()
                    if (id.isBlank()) return@mapNotNull null
                    HomeSlide(
                        id = id,
                        sortOrder = o.optInt("sort_order", 0),
                        titleEn = o.optString("title_en").orEmpty(),
                        titleAr = o.optString("title_ar").orEmpty(),
                        bodyEn = o.optString("body_en").ifBlank { null },
                        bodyAr = o.optString("body_ar").ifBlank { null },
                        imageUrl = o.optString("image_url").ifBlank { null },
                        target = o.optString("target").ifBlank { null },
                        linkUrl = o.optString("link_url").ifBlank { null }
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * What the home slider shows, and the only rule it follows: the platform is the source of truth.
     *
     * - the platform answered: that answer is shown, even an empty one. An admin who hides every slide
     *   keeps the section hidden, and the app never resurrects a default over that decision.
     * - the read failed: that is not a decision, so the last known good list is shown instead of
     *   nothing. With no last known good list (a first launch that never reached the platform) there
     *   is nothing to show, and the section stays away rather than showing a placeholder.
     */
    suspend fun loadHomeSlides(context: android.content.Context): List<HomeSlide> {
        // The platform is the source of truth again (main, 21 Dec 2026). Its table moved into the
        // app's own project, so the read uses the URL and publishable key the build already carries;
        // no new host, and the retired catalogue hosts stay retired.
        val cached = readCachedHomeSlides(context)
        val fresh = fetchHomeSlides()
        if (fresh != null) writeCachedHomeSlides(context, fresh)
        // The pack's own rows are the last resort, and only for a phone that has never heard from
        // the platform: once the platform has answered - even with nothing - its answer stands.
        val packed = if (fresh == null && cached == null) {
            com.younes.pharmadex.data.LocalDetail.homeSlides(context)
        } else {
            null
        }
        return decideHomeSlidesWithPack(cached, fresh, packed)
    }

    /** The rule above, as one line, so it can be proved without a network. */
    internal fun decideHomeSlides(cached: List<HomeSlide>?, fresh: List<HomeSlide>?): List<HomeSlide> =
        fresh ?: cached ?: emptyList()

    /**
     * The same rule with the pack's own slides behind it: the platform's answer wins, a failed read
     * keeps the last good list, and the pack only shows on a phone that has never reached the
     * platform at all. The section still hides itself when the platform says it is empty.
     */
    internal fun decideHomeSlidesWithPack(
        cached: List<HomeSlide>?,
        fresh: List<HomeSlide>?,
        packed: List<HomeSlide>?,
    ): List<HomeSlide> = when {
        fresh != null -> fresh
        cached != null -> cached
        else -> packed ?: emptyList()
    }

    internal fun readCachedHomeSlides(context: android.content.Context): List<HomeSlide>? {
        val raw = context.getSharedPreferences(SLIDE_PREFS, android.content.Context.MODE_PRIVATE)
            .getString(SLIDE_CACHE_KEY, null) ?: return null
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").orEmpty()
                if (id.isBlank()) return@mapNotNull null
                HomeSlide(
                    id = id,
                    sortOrder = o.optInt("sort_order", 0),
                    titleEn = o.optString("title_en").orEmpty(),
                    titleAr = o.optString("title_ar").orEmpty(),
                    bodyEn = o.optString("body_en").ifBlank { null },
                    bodyAr = o.optString("body_ar").ifBlank { null },
                    imageUrl = o.optString("image_url").ifBlank { null },
                    target = o.optString("target").ifBlank { null },
                    linkUrl = o.optString("link_url").ifBlank { null }
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun writeCachedHomeSlides(context: android.content.Context, slides: List<HomeSlide>) {
        val arr = org.json.JSONArray()
        slides.forEach { s ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", s.id)
                    put("sort_order", s.sortOrder)
                    put("title_en", s.titleEn)
                    put("title_ar", s.titleAr)
                    put("body_en", s.bodyEn)
                    put("body_ar", s.bodyAr)
                    put("image_url", s.imageUrl)
                    put("target", s.target)
                    put("link_url", s.linkUrl)
                }
            )
        }
        context.getSharedPreferences(SLIDE_PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(SLIDE_CACHE_KEY, arr.toString()).apply()
    }

    private const val SLIDE_PREFS = "pd_home_slides"
    private const val SLIDE_CACHE_KEY = "last_good_v1"

    /** F13: a category is one of the catalog's seven departments; anything else is invalid or injection. */
    fun isKnownCategory(category: String): Boolean = com.younes.pharmadex.CategoryLabels.isDepartmentCode(category)

    /** F13: every category that reaches a PostgREST filter is percent-encoded, never interpolated raw. */
    private fun encodeCategory(category: String): String =
        URLEncoder.encode(category, StandardCharsets.UTF_8.toString())

    private fun newRequestBuilder(endpoint: EndpointConfig, path: String): Request.Builder {
        val url = "${endpoint.baseUrl}/rest/v1/$path"
        val builder = Request.Builder()
            .url(url)
            .addHeader("apikey", endpoint.anonKey)
            .addHeader("Authorization", "Bearer ${endpoint.anonKey}")
            .addHeader("Accept", "application/json")

        AntiScrapingGuard.getClientSignatureHeaders().forEach { (k, v) ->
            builder.addHeader(k, v)
        }

        return builder
    }

    private fun queryShardSearch(
        endpoint: EndpointConfig,
        queryParts: String
    ): Result<List<SearchIdxRow>> = runCatching {
        val request = newRequestBuilder(endpoint, "search_idx?$queryParts").get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("${endpoint.name} search failed (HTTP ${response.code}).")
            }
            val body = response.body?.string()
                ?: throw IOException("${endpoint.name} returned an empty response.")
            val rows = json.decodeFromString<List<SearchIdxRow>>(body)
            // Tag each row with its home database shard.
            rows.map { it.copy(sourceDb = endpoint.id) }
        }
    }

    /**
     * Runs a catalog read and retries it with a short backoff before the caller ever sees an
     * error. A cold start on the free tier could answer the first burst of queries with a 429,
     * which used to reach a brand-new user as a database error card on first open.
     * A throttle/quota answer is returned as-is: retrying it would only add load.
     */
    private suspend fun retryResource(
        attempts: Int = 3,
        firstDelayMs: Long = 350,
        block: suspend () -> Resource<List<SearchIdxRow>>
    ): Resource<List<SearchIdxRow>> {
        var wait = firstDelayMs
        var last: Resource<List<SearchIdxRow>> = Resource.Error("")
        for (i in 0 until attempts) {
            last = block()
            if (last is Resource.Success) return last
            val msg = (last as? Resource.Error)?.message.orEmpty()
            if (msg.contains("throttled", true) || msg.contains("quota", true)) return last
            if (i < attempts - 1) {
                kotlinx.coroutines.delay(wait)
                wait *= 2
            }
        }
        return last
    }

    /**
     * Searches both database shards concurrently and unifies their distinct items
     */
    suspend fun search(
        query: String,
        category: String? = null,
        limit: Int = 25,
        offset: Int = 0
    ): Resource<List<SearchIdxRow>> = withContext(Dispatchers.IO) {
        if (catalogueRetired) return@withContext Resource.Error("no catalogue server", isOffline = true)
        val safeLimit = limit.coerceAtMost(AntiScrapingGuard.MAX_PAGE_SIZE)

        val guardCheck = AntiScrapingGuard.validateRequest(safeLimit)
        if (guardCheck.isFailure) {
            return@withContext Resource.Error(guardCheck.exceptionOrNull()?.message ?: "Request throttled.")
        }
        retryResource { searchCore(query, category, safeLimit, offset) }
    }

    /** The search itself, without the rate guard (the guard is applied once per user search by the callers). */
    private suspend fun searchCore(
        query: String,
        category: String?,
        safeLimit: Int,
        offset: Int
    ): Resource<List<SearchIdxRow>> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2 && category.isNullOrBlank()) {
            return@withContext Resource.Success(emptyList())
        }

        // F13: reject an unknown category instead of sending it to the server.
        if (!category.isNullOrBlank() && !isKnownCategory(category)) {
            return@withContext Resource.Error("Unknown catalog category.")
        }

        val encodedQuery = URLEncoder.encode("*$q*", StandardCharsets.UTF_8.toString())
        val filterParam = if (q.isNotEmpty()) {
            "or=(trade_name_en.ilike.$encodedQuery,s_en.ilike.$encodedQuery,s_ar.ilike.$encodedQuery)"
        } else ""

        val categoryParam = if (!category.isNullOrBlank()) {
            "category=eq.${encodeCategory(category)}"
        } else {
            // Every department the app can open, taken from CategoryLabels.DEPARTMENTS so this filter
            // cannot fall behind it. All seven are displayable, so nothing is filtered out here on the
            // grounds that a screen could not show it.
            "category=in.(${allCategories.joinToString(",")})"
        }

        // Only the columns the result list renders: the view has many more and they were all being
        // transferred on every keystroke.
        val selectParam = "select=category,row_no,product_id,trade_name_en,s_en,s_ar,subtitle,price"
        val queryParts = listOfNotNull(
            selectParam,
            filterParam.takeIf { it.isNotEmpty() },
            categoryParam.takeIf { it.isNotEmpty() },
            "order=row_no.asc",
            "limit=$safeLimit",
            "offset=$offset"
        ).joinToString("&")

        // Fan out search across shards. A failed shard must not look like a genuine empty result.
        val deferred1 = async { queryShardSearch(db1, queryParts) }
        val deferred2 = async { if (singleProject) Result.success(emptyList()) else queryShardSearch(db2, queryParts) }

        // Second pool: names that START with the query (so close matches are not cut off by row order)
        val prefEnc = URLEncoder.encode("$q*", StandardCharsets.UTF_8.toString())
        val prefParts = listOfNotNull(
            selectParam,
            if (q.isNotEmpty()) "trade_name_en=ilike.$prefEnc" else null,
            categoryParam.takeIf { it.isNotEmpty() },
            "order=row_no.asc", "limit=$safeLimit", "offset=$offset"
        ).joinToString("&")

        val result1 = deferred1.await()
        val result2 = deferred2.await()
        // Merge, do not gate: a shard that fails costs its own rows and nothing else. Treating one
        // shard's failure as the whole search's failure is how a rate-limited request on one shard
        // turned into "no results at all" on a screen that then hid the error. The search only fails
        // when every shard fails.
        val items1 = result1.getOrDefault(emptyList())
        val items2 = result2.getOrDefault(emptyList())
        if (result1.isFailure && result2.isFailure) {
            val reasons = listOfNotNull(result1.exceptionOrNull()?.message, result2.exceptionOrNull()?.message)
            return@withContext Resource.Error(
                reasons.joinToString(" ").ifBlank { "The medicine catalog is temporarily unavailable. Please retry." },
                isOffline = reasons.any { it.contains("failed to connect", true) || it.contains("timeout", true) || it.contains("unable to resolve", true) }
            )
        }
        // Prefix lookup improves ranking, but the main shard result above remains authoritative.
        // It now runs only when the main pool did not already return a name that starts with the query,
        // so an ordinary search costs one round trip instead of two.
        val ql0 = q.lowercase().trim()
        val pref: List<SearchIdxRow> = if (q.isNotEmpty() &&
            (items1 + items2).none { it.tradeNameEn.lowercase().trim().startsWith(ql0) }
        ) {
            val a = queryShardSearch(db1, prefParts)
            val b = if (singleProject) Result.success(emptyList<SearchIdxRow>()) else queryShardSearch(db2, prefParts)
            a.getOrDefault(emptyList()) + b.getOrDefault(emptyList())
        } else emptyList()

        val ql = q.lowercase()
        fun score(n: String): Int {
            val x = n.lowercase().trim()
            return when {
                x == ql -> 0
                x.startsWith(ql) -> 1
                x.split(' ', '-', '/', '(').any { it.startsWith(ql) } -> 2
                x.contains(ql) -> 3
                else -> 4
            }
        }
        // Combine distinct items from both databases, best match first
        val combined = (pref + items1 + items2).filter { it.tradeNameEn.isNotBlank() }
            .distinctBy { "${it.sourceDb}-${it.category}-${it.rowNo}" }
            .sortedWith(compareBy({ if (q.isEmpty()) 0 else score(it.tradeNameEn) }, { if (q.isEmpty()) 0 else it.tradeNameEn.length }))
            .take(safeLimit)
        Resource.Success(rankByAvailability(withPriceFinal(SearchDedupe.group(withShortForms(combined)))))
    }

    /**
     * Search answered from the phone's own index first: trade names, active ingredients, Arabic
     * spelling folds, spaces ignored, and a labelled spelling tier. The index supplies the row
     * numbers only, so one live read then fills the current price and availability - the phone never
     * holds a price. An empty result means nothing local matched and the caller may fall back to the
     * server-side search.
     */
    suspend fun searchLocal(query: String, category: String? = null, limit: Int = 40): Resource<List<SearchIdxRow>> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext Resource.Success(emptyList())
        // Prefer the offline SQLite bundle first (zero network, zero rate-limit, full strengths/forms/prices).
        if (OfflineBundle.ready) {
            val dept = com.younes.pharmadex.data.v3.PdCatalog.deptForAppCategory(category)
            OfflineBundle.search(q, dept, limit)?.let { return@withContext Resource.Success(it) }
        }
        if (q.length < 2 || !NameIndex.ready) return@withContext Resource.Success(emptyList())
        val targetCat = category?.let { com.younes.pharmadex.CategoryLabels.normalizeDepartment(it) }
        val hits = NameIndex.ranked(q, limit).filter { h ->
            val cat = com.younes.pharmadex.CategoryLabels.normalizeDepartment(h.entry.dept ?: h.entry.category)
            (targetCat == null || cat == targetCat) && cat in allCategories
        }
        if (hits.isEmpty()) return@withContext Resource.Success(emptyList())
        val guardCheck = AntiScrapingGuard.validateRequest(1)
        if (guardCheck.isFailure) {
            return@withContext Resource.Error(guardCheck.exceptionOrNull()?.message ?: "Request throttled.")
        }
        val stubs = hits.map { h ->
            val cat = com.younes.pharmadex.CategoryLabels.normalizeDepartment(h.entry.dept ?: h.entry.category)
            SearchIdxRow(
                category = cat,
                rowNo = h.entry.rowNo,
                productId = h.entry.productId,
                tradeNameEn = h.entry.en,
                tradeNameAr = h.entry.ar,
                ingredientEn = h.entry.ingEn,
                ingredientAr = h.entry.ingAr,
                sourceDb = h.entry.sourceDb
            )
        }
        // Prices come from the pack rows on the phone. price_final lived on the retired catalogue
        // host, so the card had nothing to show; a product with no priced pack keeps a null price
        // and the card draws nothing for it.
        val rows = SearchDedupe.group(withStrengths(withShortForms(stubs))).map { r ->
            val p = com.younes.pharmadex.data.LocalDetail.cheapestPrice(r.productId)
            if (p == null) r else r.copy(price = String.format(java.util.Locale.US, "%.2f", p))
        }
        val nearKeys = hits.filter { it.near }.map {
            val cat = com.younes.pharmadex.CategoryLabels.normalizeDepartment(it.entry.dept ?: it.entry.category)
            it.entry.productId ?: "$cat-${it.entry.rowNo}"
        }.toSet()
        if (nearKeys.isNotEmpty()) rows.forEach { r -> if ((r.productId ?: "${r.category}-${r.rowNo}") in nearKeys) r.nearMatch = true }
        Resource.Success(rows)
    }

    private val allCategories = com.younes.pharmadex.CategoryLabels.DEPARTMENTS

    /**
     * Home search across every category (Moa, msg 47582874): one small query per category in parallel, so a big
     * category (cosmetics) cannot crowd out a small one. Order: drugs first, then the other categories by number
     * of matches. Availability ranking happens inside each category's own search (only drugs have availability).
     * Grouping to one card per product is per category already (its key includes the category).
     */
    suspend fun searchAll(query: String, perCategory: Int = 8): Resource<List<SearchIdxRow>> = withContext(Dispatchers.IO) {
        if (catalogueRetired) return@withContext Resource.Error("no catalogue server", isOffline = true)
        val guardCheck = AntiScrapingGuard.validateRequest(perCategory)
        if (guardCheck.isFailure) {
            return@withContext Resource.Error(guardCheck.exceptionOrNull()?.message ?: "Request throttled.")
        }
        // Sequenced in small batches. A cold start used to fire one query per category at once
        // (seven categories, four shard reads each), which the free tier's rate limit could answer
        // with a burst of 429s and an error card on a brand-new user's first open.
        val results = mutableListOf<Pair<String, Resource<List<SearchIdxRow>>>>()
        val batches = allCategories.chunked(2)
        batches.forEachIndexed { index, batch ->
            results += coroutineScope {
                batch.map { cat -> async { cat to retryResource(attempts = 2) { searchCore(query, cat, perCategory, 0) } } }.awaitAll()
            }
            if (index < batches.size - 1) kotlinx.coroutines.delay(120)
        }
        val ok = results.mapNotNull { (cat, r) -> (r as? Resource.Success)?.let { cat to it.data } }
        if (ok.isEmpty()) {
            val firstError = results.firstNotNullOfOrNull { it.second as? Resource.Error }
            return@withContext firstError ?: Resource.Success(emptyList())
        }
        val ordered = ok.sortedWith(compareBy({ if (it.first == "drugs") 0 else 1 }, { -it.second.size }))
        Resource.Success(ordered.flatMap { it.second })
    }

    /** One batched read per shard and category of packages.dosage_form_short_*; rows keep null when it is empty. */
    private suspend fun withShortForms(rows: List<SearchIdxRow>): List<SearchIdxRow> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext rows
        data class Pkg(val formAr: String?, val formEn: String?, val price: String?, val ingEn: String?, val ingAr: String?)
        val found = HashMap<String, Pkg>()
        val foundAr = HashMap<String, String>()
        rows.groupBy { it.sourceDb to it.category }.map { (k, list) ->
            async {
                try {
                    val ep = if (k.first == db1.id || singleProject) db1 else db2
                    val ids = list.joinToString(",") { it.rowNo.toString() }
                    val req = newRequestBuilder(ep, "packages?category=eq.${encodeCategory(k.second)}&row_no=in.($ids)&select=row_no,trade_name_ar,dosage_form_short_ar,dosage_form_short_en,packs_price_en,packs_price_ar,active_ingredient_en,active_ingredient_ar").get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val arr = org.json.JSONArray(resp.body?.string().orEmpty())
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                val ar = o.optString("dosage_form_short_ar").takeIf { it.isNotBlank() && it != "null" }
                                val en = o.optString("dosage_form_short_en").takeIf { it.isNotBlank() && it != "null" }
                                // packs_price_* in the migrated data is a plain EGP number; extractOfficialPrice
                                // also still accepts the older "price: X" blob shape.
                                val priceEn = o.optString("packs_price_en").takeIf { it.isNotBlank() && it != "null" }
                                val priceAr = o.optString("packs_price_ar").takeIf { it.isNotBlank() && it != "null" }
                                val price = extractOfficialPrice(priceEn) ?: extractOfficialPrice(priceAr)
                                val ingEn = o.optString("active_ingredient_en").takeIf { it.isNotBlank() && it != "null" }
                                val ingAr = o.optString("active_ingredient_ar").takeIf { it.isNotBlank() && it != "null" }
                                o.optString("trade_name_ar").takeIf { it.isNotBlank() && it != "null" }?.let { n ->
                                    synchronized(foundAr) { foundAr["${k.first}-${k.second}-${o.optLong("row_no")}"] = n }
                                }
                                synchronized(found) { found["${k.first}-${k.second}-${o.optLong("row_no")}"] = Pkg(ar, en, price, ingEn, ingAr) }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }.forEach { it.await() }
        rows.map { r ->
            found["${r.sourceDb}-${r.category}-${r.rowNo}"]?.let { p ->
                r.copy(shortFormAr = p.formAr, shortFormEn = p.formEn, price = p.price ?: extractOfficialPrice(r.price),
                    ingredientEn = p.ingEn ?: r.ingredientEn, ingredientAr = p.ingAr ?: r.ingredientAr,
                    tradeNameAr = foundAr["${r.sourceDb}-${r.category}-${r.rowNo}"] ?: r.tradeNameAr)
            } ?: r.copy(price = extractOfficialPrice(r.price))
        }
    }

    /**
     * Strength text for rows that came from the phone's own index. NameIndex carries names and active
     * ingredients only, so searchLocal's rows have s_en/s_ar empty and the card's strength chip never
     * draws (Moa, msg 63209990) - and SearchDedupe then treats different strengths as equal, so a whole
     * family collapses into one card. One batched live read per shard and category, the same shape as
     * withShortForms, so the chip is filled from the catalog instead of frozen into the index.
     */
    private suspend fun withStrengths(rows: List<SearchIdxRow>): List<SearchIdxRow> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext rows
        val found = HashMap<String, Pair<String?, String?>>()
        rows.groupBy { it.sourceDb to it.category }.map { (k, list) ->
            async {
                try {
                    val ep = if (k.first == db1.id || singleProject) db1 else db2
                    val ids = list.joinToString(",") { it.rowNo.toString() }
                    val req = newRequestBuilder(ep, "search_idx?category=eq.${encodeCategory(k.second)}&row_no=in.($ids)&select=row_no,s_en,s_ar").get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val arr = org.json.JSONArray(resp.body?.string().orEmpty())
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                val en = o.optString("s_en").takeIf { it.isNotBlank() && it != "null" }
                                val ar = o.optString("s_ar").takeIf { it.isNotBlank() && it != "null" }
                                synchronized(found) { found["${k.first}-${k.second}-${o.optLong("row_no")}"] = en to ar }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }.forEach { it.await() }
        rows.map { r ->
            found["${r.sourceDb}-${r.category}-${r.rowNo}"]?.let { (en, ar) ->
                r.copy(sEn = en ?: r.sEn, sAr = ar ?: r.sAr)
            } ?: r
        }
    }

    private val priceLineRegex = Regex("^(?:\\d+\\s*[-–.)]\\s*)?[-•–]?\\s*(price|السعر)\\s*[:：]", RegexOption.IGNORE_CASE)
    private val priceExtractRegex = Regex(
        "^(?:\\d+\\s*[-–.)]\\s*)?[-•–]?\\s*(?:price|السعر)\\s*[:：]\\s*[^0-9]*([0-9]+(?:[.,][0-9]+)?)",
        RegexOption.IGNORE_CASE,
    )

    /** First official price in a packs_price value, as a plain number string (e.g. "2960.00"); null when the data has none. */
    internal fun extractOfficialPrice(blob: String?): String? {
        if (blob.isNullOrBlank()) return null
        val t = blob.trim()
        // Migrated shape: the whole value is already a plain EGP number.
        if (t.matches(Regex("^[0-9]+(?:[.,][0-9]+)?$"))) return t
        val line = blob.lineSequence().map { it.trim().trimStart('•', '-', ' ').trim() }
            .firstOrNull { priceLineRegex.containsMatchIn(it) } ?: return null
        return priceExtractRegex.find(line)?.groupValues?.get(1)
    }

    /**
     * Sum counts from all database partitions
     */
    suspend fun fetchCategoryCount(category: String): Long = withContext(Dispatchers.IO) {
        if (!isKnownCategory(category)) return@withContext 0L
        var total = 0L
        for (shard in allShards) {
            try {
                val path = "search_idx?category=eq.${encodeCategory(category)}&limit=1"
                val request = newRequestBuilder(shard, path)
                    .addHeader("Prefer", "count=exact")
                    .addHeader("Range", "0-0")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val contentRange = response.header("Content-Range")
                    if (!contentRange.isNullOrBlank() && contentRange.contains("/")) {
                        val countStr = contentRange.substringAfterLast("/")
                        val c = countStr.toLongOrNull() ?: 0L
                        total += c
                    }
                }
            } catch (_: Exception) {}
        }
        // The live count is the only count: the old hardcoded fallback made one launch show
        // 27,731 / 52,051 while another showed the real DB counts.
        total
    }

    /**
     * Fetches package details directly from the item's home shard, or falls back to searching both.
     *
     * F1: the row is returned with its real `ingredient_ids` (packages.ingredient_ids, bigint[]).
     * The query has no explicit `select`, so the column arrives with the rest of the row as soon as
     * the cloud schema has it; when it is absent the field stays null and callers must treat the
     * interaction check as unavailable instead of substituting row_no.
     */
    suspend fun fetchPackageDetail(
        category: String,
        rowNo: Long,
        preferredSourceDb: String? = null,
        redirected: Boolean = false
    ): Resource<PackageDetail> = withContext(Dispatchers.IO) {
        val guardCheck = AntiScrapingGuard.validateRequest(1)
        if (guardCheck.isFailure) {
            return@withContext Resource.Error(guardCheck.exceptionOrNull()?.message ?: "Request throttled.")
        }

        // F13: never build a filter from an unvalidated category.
        if (!isKnownCategory(category)) {
            return@withContext Resource.Error("Unknown catalog category.")
        }

        // Determine order of shards: check home shard first if known
        val targetShards = if (preferredSourceDb != null) {
            allShards.sortedByDescending { it.id == preferredSourceDb }
        } else {
            allShards
        }

        var lastError: String? = null
        var isOffline = false

        for (shard in targetShards) {
            try {
                val path = "packages?category=eq.${encodeCategory(category)}&row_no=eq.$rowNo&limit=1"
                val request = newRequestBuilder(shard, path).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        // Keep the record on the device, so this product opens again with no network.
                        DeviceCache.putDetail(category, rowNo, body)
                        val items = json.decodeFromString<List<PackageDetail>>(body)
                        val item = items.firstOrNull()
                        if (item != null) {
                            return@withContext Resource.Success(withPriceFinalDetail(withManufacturer(shard, withLeaflet(item.copy(sourceDb = shard.id)))))
                        }
                    } else {
                        lastError = "${shard.name}: HTTP ${response.code}"
                    }
                }
            } catch (e: IOException) {
                isOffline = true
                lastError = "${shard.name}: Offline/timeout."
            } catch (e: Exception) {
                lastError = "${shard.name}: ${e.localizedMessage}"
            }
        }

        // 1043: a duplicate that was merged away keeps working for saved items: follow merged_redirect once.
        if (!redirected && !isOffline) {
            for (shard in targetShards) {
                try {
                    val path = "merged_redirect?category=eq.${encodeCategory(category)}&row_no=eq.$rowNo&select=merged_into&limit=1"
                    val req = newRequestBuilder(shard, path).get().build()
                    val target: Long? = httpClient.newCall(req).execute().use { r ->
                        if (!r.isSuccessful) null else
                            Regex("\"merged_into\"\\s*:\\s*(\\d+)").find(r.body?.string().orEmpty())?.groupValues?.get(1)?.toLongOrNull()
                    }
                    if (target != null && target != rowNo) {
                        return@withContext fetchPackageDetail(category, target, null, redirected = true)
                    }
                } catch (e: Exception) { /* try next shard */ }
            }
        }

        // Nothing came back from any shard: a record downloaded earlier still opens, from the device.
        DeviceCache.getDetail(category, rowNo)?.let { cached ->
            runCatching { json.decodeFromString<List<PackageDetail>>(cached).firstOrNull() }.getOrNull()?.let { item ->
                return@withContext Resource.Success(withPriceFinalDetail(withLeaflet(item)))
            }
        }

        Resource.Error(lastError ?: "Product record not found in registered shards.", isOffline = isOffline)
    }

    /**
     * Full leaflet sections live in a second Supabase project (view package_details, keyed by the same row_no).
     * Best effort: when DETAILS_URL is not configured or the read fails, the core record is returned unchanged.
     */
    /** Section provenance tags (scope + source) from package_section_sources; best effort. */
    private fun fetchSectionSources(base: String, rowNo: Long): Map<String, Pair<String, String>> {
        if (base.isBlank() || RetiredHosts.KEY.isBlank()) return emptyMap()
        return try {
            val req = Request.Builder()
                .url("$base/rest/v1/package_section_sources?row_no=eq.${rowNo}&select=field,scope,source")
                .addHeader("apikey", RetiredHosts.KEY)
                .addHeader("Authorization", "Bearer ${RetiredHosts.KEY}")
                .addHeader("Accept", "application/json")
                .get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                val arr = JSONArray(resp.body?.string().orEmpty())
                val out = HashMap<String, Pair<String, String>>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val field = o.optString("field").takeIf { it.isNotBlank() } ?: continue
                    val scope = o.optString("scope").takeIf { it == "substance" || it == "product" } ?: continue
                    val source = o.optString("source").trim()
                    out.putIfAbsent(field, scope to source)
                }
                out
            }
        } catch (e: Exception) { emptyMap() }
    }


    /** One batched read of price_final (market price + availability ratio); best effort, never blocks search. */
    private suspend fun withPriceFinal(rows: List<SearchIdxRow>): List<SearchIdxRow> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext rows
        val found = HashMap<String, Triple<Int?, Int?, String?>>()
        try {
            // One request per category, all in flight together: this used to be a sequential loop, so an
            // all-category search waited for up to seven round trips one after another.
            coroutineScope {
                rows.groupBy { it.category }.map { (cat, list) ->
                    async {
                        val ids = list.joinToString(",") { it.rowNo.toString() }
                        val req = newRequestBuilder(db1, "price_final?category=eq.${encodeCategory(cat)}&row_no=in.($ids)&select=row_no,final_price,availability_ok,availability_checked").get().build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val arr = org.json.JSONArray(resp.body?.string().orEmpty())
                                for (i in 0 until arr.length()) {
                                    val o = arr.getJSONObject(i)
                                    synchronized(found) {
                                        found["$cat-${o.optLong("row_no")}"] = Triple(
                                            if (o.isNull("availability_ok")) null else o.optInt("availability_ok"),
                                            if (o.isNull("availability_checked")) null else o.optInt("availability_checked"),
                                            if (o.isNull("final_price")) null else o.optString("final_price")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        } catch (_: Exception) {}
        rows.map { r -> found["${r.category}-${r.rowNo}"]?.let { (ok, n, fp) ->
            r.copy(availOk = ok, availChecked = n, finalPrice = fp, price = fp ?: r.price)
        } ?: r }
    }

    /**
     * Availability ranking (Moa, voice note 45989275): higher availability ratio first. Products never checked
     * count as neutral (0.5) so they keep their place between known-available and known-unavailable ones.
     * Stable sort: relevance order is kept inside each ratio bucket. Nothing is hidden or removed.
     */
    internal fun rankByAvailability(rows: List<SearchIdxRow>): List<SearchIdxRow> {
        if (rows.none { it.availChecked != null }) return rows
        fun score(r: SearchIdxRow): Double {
            val n = r.availChecked ?: return 0.5
            if (n <= 0) return 0.5
            return (r.availOk ?: 0).toDouble() / n
        }
        return rows.sortedByDescending { score(it) }
    }

    data class AltRow(val rowNo: Long, val nameEn: String?, val nameAr: String?, val formEn: String?, val formAr: String?,
                      val price: Double?, val availability: String?, val sameForm: Boolean,
                      /** Only set by [fetchSameIngredient]: the peer's own strength, shown so a different
                       *  strength is visible instead of being read as an interchangeable substitute. */
                      val strengthEn: String? = null, val strengthAr: String? = null,
                      /**
                       * Whether the price badge may be drawn on this row. Main's rule, 2026-12-11:
                       * only when the peer matches the reference on strength, form and route as well
                       * as ingredient, and the manufacturer differs. A cheaper product with a
                       * different strength is not a discount on this one, and the badge said it was.
                       */
                      val badge: Boolean = false,
                      val productId: String? = null)
    data class WarehouseOffer(val name: String, val gov: String, val store: String, val price: Double, val discount: String, val date: String)
    data class ChefaaOffer(val title: String, val price: Double, val url: String?, val titleEn: String = "")
    data class LivePrices(val state: String, val fetchedAt: String?, val warehouse: List<WarehouseOffer>?, val chefaa: List<ChefaaOffer>?, val warehouseOk: Boolean, val chefaaOk: Boolean,
                          val warehouseState: String = "", val chefaaState: String = "",
                          val shops: List<ShopOffer> = emptyList(), val shopsSearched: List<String> = emptyList())
    /** One pharmacy shop read live by the price server: its own price, stock flag and product page. */
    data class ShopOffer(val src: String, val price: Double, val inStock: Boolean, val url: String?)
    data class PharmacyPrice(val source: String, val url: String?, val price: Double?, val inStock: Boolean?, val checkedAt: String?, val imageUrl: String? = null)

    /**
     * 1044: same active ingredient + same strength (server-side alternatives_for). Drugs only.
     *
     * Null when the request failed, empty when the catalogue has no peer. The product page drew
     * "No similar medicines" for a failed call, because both arrived here as an empty list.
     */
    suspend fun fetchAlternatives(category: String, rowNo: Long): List<AltRow>? = withContext(Dispatchers.IO) {
        if (!category.equals("drugs", true) && !category.equals("drug", true)) return@withContext emptyList()
        try {
            val body = "{\"rn\":$rowNo}".toRequestBody("application/json".toMediaType())
            val req = newRequestBuilder(db1, "rpc/alternatives_for").post(body).build()
            httpClient.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                val a = JSONArray(r.body?.string().orEmpty())
                (0 until a.length()).map { i -> val o = a.getJSONObject(i)
                    AltRow(o.optLong("row_no"), o.optString("trade_name_en").takeIf { it.isNotBlank() && !o.isNull("trade_name_en") },
                        o.optString("trade_name_ar").takeIf { it.isNotBlank() && !o.isNull("trade_name_ar") },
                        o.optString("form_en").takeIf { it.isNotBlank() && !o.isNull("form_en") },
                        o.optString("form_ar").takeIf { it.isNotBlank() && !o.isNull("form_ar") },
                        if (o.isNull("price")) null else o.optDouble("price"),
                        if (o.isNull("availability")) null else o.optString("availability"),
                        o.optBoolean("same_form")) }
            }
        } catch (e: Exception) { null }
    }

    /** Percent-encodes one PostgREST filter value; a literal space must reach the server as %20. */
    private fun q(v: String): String = URLEncoder.encode(v, StandardCharsets.UTF_8.toString()).replace("+", "%20")

    /**
     * Same active ingredient, any strength, read straight from packages.
     *
     * alternatives_for matches the exact strength string, so a drug whose strength is a four-part
     * combination comes back empty (Yasmin, row 2974) even though the catalog holds dozens of other
     * products on the same ingredient. An empty list is a dead end on a drug page, so this lists the
     * real same-ingredient products with their own strength attached. Nothing here is called
     * interchangeable: same ingredient, strength shown, substitution left to the pharmacist.
     */
    /**
     * Peers with the same active ingredient, or null when the question could not be answered.
     *
     * The null matters: this used to return an empty list for a failed request, and the screen drew
     * "No similar medicines" - a clinical negative nobody established (device sweep, 13 Dec, with the
     * network off). Empty now means empty; null means ask again later.
     */
    suspend fun fetchSameIngredient(item: PackageDetail, limit: Int = 24): List<AltRow>? = withContext(Dispatchers.IO) {
        if (catalogueRetired) return@withContext null
        var ing = item.activeIngredientEn?.trim().orEmpty()
        if (ing.equals("null", true)) ing = ""
        try {
            var myMfg: String? = null
            var myRoute: String? = null
            var myStrength: String? = null
            run {
                // The picked row's own manufacturer, so a peer from the same company can be left out
                // (his definition of Similar is "a different company"). Read it even when the
                // ingredient is already known: a search row carries no manufacturer at all.
                try {
                    val lk = newRequestBuilder(db1, "packages?select=form_manufacturer_en,route_std,name_strength_en&category=eq.${q(item.category)}&row_no=eq.${item.rowNo}&limit=1").get().build()
                    httpClient.newCall(lk).execute().use { lr ->
                        if (lr.isSuccessful) {
                            val arr = JSONArray(lr.body?.string().orEmpty())
                            val o = arr.optJSONObject(0)
                            myMfg = manufacturerOf(o?.optString("form_manufacturer_en").orEmpty())
                            myRoute = o?.optString("route_std")?.takeIf { it.isNotBlank() && !o.isNull("route_std") }
                            myStrength = o?.optString("name_strength_en")?.takeIf { it.isNotBlank() && !o.isNull("name_strength_en") }
                        }
                    }
                } catch (_: Exception) { myMfg = null }
            }
            if (ing.isEmpty()) {
                // A search row carries the name and strength but not always the ingredient, so read it
                // from the row itself before giving up: otherwise the list would look empty for a drug
                // that does have same-ingredient peers.
                val lookup = newRequestBuilder(db1, "packages?select=active_ingredient_en&category=eq.${q(item.category)}&row_no=eq.${item.rowNo}&limit=1").get().build()
                httpClient.newCall(lookup).execute().use { lr ->
                    if (lr.isSuccessful) {
                        val arr = JSONArray(lr.body?.string().orEmpty())
                        ing = arr.optJSONObject(0)?.optString("active_ingredient_en").orEmpty().trim()
                        if (ing.equals("null", true)) ing = ""
                    }
                }
            }
            if (ing.isEmpty()) return@withContext emptyList()
            // The catalogue keeps the salt and the hydrate inside the ingredient name, so an exact
            // match on that string hides peers of the same substance (IngredientKey explains the
            // split). Ask for every row whose ingredient mentions the substance, then keep only the
            // rows whose key equals this product's key.
            val key = IngredientKey.of(ing)
            val term = IngredientKey.lookupTerm(ing)
            if (key.isEmpty() || term.isEmpty()) return@withContext emptyList()
            val path = "packages?select=row_no,trade_name_en,trade_name_ar,form_manufacturer_en,form_manufacturer_ar," +
                "name_strength_en,name_strength_ar,price_egp,dosage_form_short_en,dosage_form_short_ar,active_ingredient_en,route_std" +
                "&category=eq.${q(item.category)}&active_ingredient_en=ilike.${q("*$term*")}&row_no=neq.${item.rowNo}" +
                "&order=price_egp.asc.nullsfirst&limit=${limit * 3}"
            val req = newRequestBuilder(db1, path).get().build()
            httpClient.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                val a = JSONArray(r.body?.string().orEmpty())
                (0 until a.length()).mapNotNull { i ->
                    val o = a.optJSONObject(i) ?: return@mapNotNull null
                    if (IngredientKey.of(o.optString("active_ingredient_en")) != key) return@mapNotNull null
                    // Same company is not a competitor. An empty or slash-less manufacturer is
                    // unknown, so the row is kept: a wrong exclusion hides a real alternative.
                    val peerMfg = manufacturerOf(o.optString("form_manufacturer_en"))
                    if (myMfg != null && peerMfg != null && peerMfg == myMfg) return@mapNotNull null
                    val nameEn = o.optString("trade_name_en").takeIf { it.isNotBlank() && !o.isNull("trade_name_en") }
                    val nameAr = o.optString("trade_name_ar").takeIf { it.isNotBlank() && !o.isNull("trade_name_ar") }
                    if (nameEn == null && nameAr == null) return@mapNotNull null
                    val form = o.optString("dosage_form_short_en").takeIf { it.isNotBlank() && !o.isNull("dosage_form_short_en") }
                        ?: o.optString("form_manufacturer_en").takeIf { it.isNotBlank() && !o.isNull("form_manufacturer_en") }
                    val formAr = o.optString("dosage_form_short_ar").takeIf { it.isNotBlank() && !o.isNull("dosage_form_short_ar") }
                        ?: o.optString("form_manufacturer_ar").takeIf { it.isNotBlank() && !o.isNull("form_manufacturer_ar") }
                    val peerStrength = o.optString("name_strength_en").takeIf { it.isNotBlank() && !o.isNull("name_strength_en") }
                    val sameForm = form != null && item.dosageFormShortEn != null &&
                        form.equals(item.dosageFormShortEn, ignoreCase = true)
                    // The badge needs all four to agree and the maker to differ. Anything unknown
                    // counts as "cannot say", and cannot say is no badge: the pill is a price claim.
                    val peerRoute = o.optString("route_std").takeIf { it.isNotBlank() && !o.isNull("route_std") }
                    val sameRoute = myRoute != null && peerRoute != null && norm(myRoute) == norm(peerRoute)
                    val sameStrength = myStrength != null && peerStrength != null && norm(myStrength) == norm(peerStrength)
                    val makerDiffers = myMfg != null && peerMfg != null && myMfg != peerMfg
                    AltRow(o.optLong("row_no"), nameEn, nameAr, form, formAr,
                        if (o.isNull("price_egp")) null else o.optDouble("price_egp"),
                        null,
                        sameForm,
                        peerStrength,
                        o.optString("name_strength_ar").takeIf { it.isNotBlank() && !o.isNull("name_strength_ar") },
                        badge = sameStrength && sameForm && sameRoute && makerDiffers)
                }.take(limit)
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { null }
    }

    /** One shape for comparing strength and route strings: lowercase, single spaces, no padding. */
    private fun norm(v: String): String = v.trim().lowercase().replace(Regex("\\s+"), " ")

    /** The manufacturer part of "Form / Manufacturer". Null when the field cannot say. */
    private fun manufacturerOf(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty() || t.equals("null", true)) return null
        val cut = t.lastIndexOf('/')
        val name = (if (cut >= 0) t.substring(cut + 1) else t).trim().lowercase()
        if (name.isEmpty()) return null
        return name.replace(Regex("\\s+"), " ")
    }

    /** What the alternatives list came back as: the product's own code, the group it sits in, its peers. */
    data class AtcAlternatives(val atcCode: String?, val prefix: String?, val peers: List<AltRow>)

    /**
     * Same ATC group as this package (level 3, four characters), which is his Alternative: a
     * different molecule with the same therapeutic effect, not the same ingredient. One request to
     * public.atc_alternatives_for. Null means the call failed, which the screen shows as
     * unavailable rather than empty; a body with a null atc_code means the product has no
     * classification code, which the screen explains in words.
     */
    suspend fun fetchAtcAlternatives(item: PackageDetail, prefixLen: Int = 4, limit: Int = 24): AtcAlternatives? =
        withContext(Dispatchers.IO) {
            if (catalogueRetired) return@withContext null
            try {
                val json = JSONObject()
                    .put("p_category", item.category)
                    .put("p_row_no", item.rowNo)
                    .put("p_prefix_len", prefixLen)
                    .put("p_limit", limit)
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val req = newRequestBuilder(db1, "rpc/atc_alternatives_for").post(body).build()
                httpClient.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) return@withContext null
                    val o = JSONObject(r.body?.string().orEmpty())
                    val code = o.optString("atc_code").takeIf { it.isNotBlank() && it != "null" }
                    val prefix = o.optString("prefix").takeIf { it.isNotBlank() && it != "null" }
                    val arr = o.optJSONArray("peers") ?: JSONArray()
                    val rows = (0 until arr.length()).mapNotNull { i ->
                        val x = arr.optJSONObject(i) ?: return@mapNotNull null
                        val nameEn = x.optString("trade_name_en").takeIf { it.isNotBlank() && it != "null" }
                        val nameAr = x.optString("trade_name_ar").takeIf { it.isNotBlank() && it != "null" }
                        if (nameEn == null && nameAr == null) return@mapNotNull null
                        val form = x.optString("dosage_form_short_en").takeIf { it.isNotBlank() && it != "null" }
                        val formAr = x.optString("dosage_form_short_ar").takeIf { it.isNotBlank() && it != "null" }
                        AltRow(x.optLong("row_no"), nameEn, nameAr, form, formAr,
                            if (x.isNull("price_egp")) null else x.optDouble("price_egp"),
                            null,
                            form != null && item.dosageFormShortEn != null && form.equals(item.dosageFormShortEn, ignoreCase = true),
                            x.optString("name_strength_en").takeIf { it.isNotBlank() && it != "null" },
                            x.optString("name_strength_ar").takeIf { it.isNotBlank() && it != "null" })
                    }
                    AtcAlternatives(code, prefix, rows)
                }
            } catch (e: Exception) { null }
        }

    /** Live/cached warehouse offers (DrugEye guest search) and Chefaa prices via our price server. Cached 24h server-side. Null on failure. */
    suspend fun fetchLivePrices(seq: Long, refresh: Boolean): LivePrices? = withContext(Dispatchers.IO) {
        try {
            val url = "https://cdn.pharmadex.workers.dev/prices?seq=$seq" + if (refresh) "&refresh=1" else ""
            val c = httpClient.newBuilder().readTimeout(45, java.util.concurrent.TimeUnit.SECONDS).callTimeout(50, java.util.concurrent.TimeUnit.SECONDS).build()
            c.newCall(Request.Builder().url(url).get().build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                val o = JSONObject(r.body?.string().orEmpty())
                val de = o.optJSONArray("drugeye")?.let { a -> (0 until a.length()).map { i -> val x = a.getJSONObject(i)
                    WarehouseOffer(x.optString("name"), x.optString("gov"), x.optString("store"), x.optDouble("price"), x.optString("discount"), x.optString("date")) } }
                val ch = o.optJSONArray("chefaa")?.let { a -> (0 until a.length()).map { i -> val x = a.getJSONObject(i)
                    ChefaaOffer(x.optString("title"), x.optDouble("price"), x.optString("url").takeIf { it.startsWith("https://chefaa.com") }, x.optString("title_en")) } }
                LivePrices(o.optString("state"), o.optString("fetched_at").takeIf { it.isNotBlank() }, de, ch, o.optBoolean("drugeye_ok", true), o.optBoolean("chefaa_ok", true),
                    o.optString("drugeye_state"), o.optString("chefaa_state"),
                    o.optJSONArray("shops")?.let { a -> (0 until a.length()).mapNotNull { i -> val x = a.getJSONObject(i)
                        val pr = x.optDouble("price"); if (pr.isNaN() || pr <= 0) null else ShopOffer(x.optString("src"), pr, x.optBoolean("in_stock", false), x.optString("url").takeIf { it.startsWith("https://") }) } } ?: emptyList(),
                    o.optJSONArray("shops_searched")?.let { a -> (0 until a.length()).map { i -> a.getString(i) } } ?: emptyList())
            }
        } catch (e: Exception) { null }
    }

    /** One offer per shop for a cosmetic, from the cosmetics price worker. */
    data class CosOffer(val id: String, val nameEn: String, val nameAr: String, val status: String, val price: Double?,
                        val title: String?, val url: String?, val pack: String?, val offers: Int,
                        /** Set when this row keeps a price from an earlier check because the shop could not be asked again now. */
                        val carriedFrom: String? = null)
    /** Cosmetics live prices: the per-shop rows, the average of same-pack-size offers, and the product image/description the source has. */
    data class CosPrices(val state: String, val checkedAt: String?, val size: String?, val image: String?, val desc: String?,
                         val avgCount: Int, val avgPrice: Double?, val avgSize: String?, val sources: List<CosOffer>)

    /**
     * Cosmetics prices (Chefaa, Bloom, Feel22, Drug Eye, Egypt rows only) from our cosmetics worker.
     * The worker answers from its 24h cache when it has one, so this is cheap to call on every open.
     * Null on any failure: the sheet then says it could not check, never that nothing exists.
     */
    suspend fun fetchCosPrices(name: String, size: String?, refresh: Boolean): CosPrices? = withContext(Dispatchers.IO) {
        try {
            val b = okhttp3.HttpUrl.Builder().scheme("https").host("cdn.pharmadex.workers.dev").addPathSegment("cosmetics")
                .addQueryParameter("name", name)
            if (!size.isNullOrBlank()) b.addQueryParameter("size", size)
            if (refresh) b.addQueryParameter("refresh", "1")
            val c = httpClient.newBuilder().readTimeout(45, java.util.concurrent.TimeUnit.SECONDS).callTimeout(50, java.util.concurrent.TimeUnit.SECONDS).build()
            c.newCall(Request.Builder().url(b.build()).get().build()).execute().use { r ->
                if (!r.isSuccessful) return@withContext null
                val o = JSONObject(r.body?.string().orEmpty())
                val arr = o.optJSONArray("sources")
                val list = (0 until (arr?.length() ?: 0)).map { i ->
                    val x = arr!!.getJSONObject(i)
                    CosOffer(x.optString("id"), x.optString("name_en"), x.optString("name_ar"), x.optString("status"),
                        if (x.isNull("price")) null else x.optDouble("price"),
                        x.optString("title").takeIf { it.isNotBlank() && it != "null" },
                        x.optString("url").takeIf { it.startsWith("http") },
                        x.optString("pack").takeIf { it.isNotBlank() && it != "null" },
                        x.optInt("offers", 0))
                }
                val avg = o.optJSONObject("avg")
                val sizeTxt = o.optString("size").takeIf { it.isNotBlank() && it != "null" }
                CosPrices(o.optString("state"), o.optString("checked_at").takeIf { it.isNotBlank() && it != "null" }, sizeTxt,
                    o.optString("image").takeIf { it.startsWith("http") },
                    o.optString("desc").takeIf { it.isNotBlank() && it != "null" },
                    avg?.optInt("count") ?: 0,
                    if (avg == null || avg.isNull("price")) null else avg.optDouble("price"),
                    avg?.optString("size")?.takeIf { it.isNotBlank() && it != "null" },
                    list)
            }
        } catch (e: Exception) { null }
    }

    /**
     * Cosmetics have no active ingredient to match on, so alternatives are the same brand from the catalog,
     * cheapest first. Grounded in the catalog rows themselves: nothing here is invented.
     */
    suspend fun fetchCosmeticAlternatives(rowNo: Long, nameEn: String): List<AltRow> = withContext(Dispatchers.IO) {
        try {
            val words = nameEn.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length > 1 && !it[0].isDigit() }.take(2)
            if (words.isEmpty()) return@withContext emptyList()
            // The phone's own index finds the same-brand names (offline, spelling-tolerant). The live
            // read below then fills each alternative's current price, which the index never carries.
            val brandIds = NameIndex.ranked(words.joinToString(" "), 40)
                .map { it.entry }
                .filter { it.category == "cosmetics" && it.rowNo != rowNo }
                .distinctBy { it.rowNo }
                .take(8)
                .map { it.rowNo }
            if (brandIds.isNotEmpty()) {
                val localPath = "search_idx?category=eq.cosmetics&row_no=in.(${brandIds.joinToString(",")})" +
                    "&select=row_no,trade_name_en,s_en,subtitle,price&order=price.asc.nullslast&limit=8"
                val localRows = try {
                    val lreq = newRequestBuilder(db1, localPath).get().build()
                    httpClient.newCall(lreq).execute().use { r ->
                        if (!r.isSuccessful) emptyList() else {
                            val a = JSONArray(r.body?.string().orEmpty())
                            (0 until a.length()).map { i ->
                                val o = a.getJSONObject(i)
                                AltRow(o.optLong("row_no"), o.optString("trade_name_en").takeIf { it.isNotBlank() }, null,
                                    o.optString("subtitle").takeIf { it.isNotBlank() }, null,
                                    if (o.isNull("price")) null else o.optString("price").toDoubleOrNull(), null, false)
                            }
                        }
                    }
                } catch (_: Exception) { emptyList() }
                if (localRows.isNotEmpty()) return@withContext localRows
            }
            val pattern = URLEncoder.encode("*" + words.joinToString("*") + "*", StandardCharsets.UTF_8.toString())
            val path = "search_idx?category=eq.cosmetics&trade_name_en=ilike.$pattern&row_no=neq.$rowNo" +
                "&select=row_no,trade_name_en,s_en,subtitle,price&order=price.asc.nullslast&limit=8"
            val req = newRequestBuilder(db1, path).get().build()
            httpClient.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext emptyList()
                val a = JSONArray(r.body?.string().orEmpty())
                (0 until a.length()).map { i ->
                    val o = a.getJSONObject(i)
                    AltRow(o.optLong("row_no"), o.optString("trade_name_en").takeIf { it.isNotBlank() }, null,
                        o.optString("subtitle").takeIf { it.isNotBlank() }, null,
                        if (o.isNull("price")) null else o.optString("price").toDoubleOrNull(), null, false)
                }
            }
        } catch (e: Exception) { emptyList() }
    }

    /** 1044: per-pharmacy rows from the price script (pharmacy_prices). Empty when none. */
    suspend fun fetchPharmacyPrices(category: String, rowNo: Long): List<PharmacyPrice> = withContext(Dispatchers.IO) {
        if (catalogueRetired) return@withContext emptyList()
        if (!isKnownCategory(category)) return@withContext emptyList()
        try {
            val req = newRequestBuilder(db1, "pharmacy_prices?category=eq.${encodeCategory(category)}&row_no=eq.$rowNo&select=source,source_url,price,in_stock,checked_at,image_url&order=price.asc").get().build()
            httpClient.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext emptyList()
                val a = JSONArray(r.body?.string().orEmpty())
                (0 until a.length()).map { i -> val o = a.getJSONObject(i)
                    PharmacyPrice(o.optString("source"), if (o.isNull("source_url")) null else o.optString("source_url"),
                        if (o.isNull("price")) null else o.optDouble("price"),
                        if (o.isNull("in_stock")) null else o.optBoolean("in_stock"),
                        if (o.isNull("checked_at")) null else o.optString("checked_at"),
                        if (o.isNull("image_url")) null else o.optString("image_url")) }
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun withPriceFinalDetail(item: PackageDetail): PackageDetail {
        return try {
            val req = newRequestBuilder(db1, "price_final?category=eq.${encodeCategory(item.category)}&row_no=eq.${item.rowNo}&select=final_price,availability_ok,availability_checked,checked_at&limit=1").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return item
                val o = JSONArray(resp.body?.string().orEmpty()).optJSONObject(0) ?: return item
                item.copy(
                    finalPrice = if (o.isNull("final_price")) null else o.optDouble("final_price"),
                    availOk = if (o.isNull("availability_ok")) null else o.optInt("availability_ok"),
                    availChecked = if (o.isNull("availability_checked")) null else o.optInt("availability_checked"),
                    availAt = if (o.isNull("checked_at")) null else o.optString("checked_at").take(10)
                )
            }
        } catch (e: Exception) { item }
    }

    /**
     * Clean manufacturer from products.manufacturer_en/ar in the product's own shard, keyed by the
     * same row number (packages.product_id = products.id). The page prefers this column because
     * packages.form_manufacturer_* is a scraped blob whose tail is not always a company: Butacid
     * stores "Solution for injection (IM / slow IV), ampoules / CID" there (Moa, 6 Dec 2026).
     * Best effort: any failure leaves the record unchanged.
     */
    private fun withManufacturer(shard: EndpointConfig, item: PackageDetail): PackageDetail {
        val key = item.productId ?: item.rowNo.toString()
        val base = try {
            val req = newRequestBuilder(shard, "products?id=eq.$key&select=manufacturer_en,manufacturer_ar&limit=1").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return item
                val o = JSONArray(resp.body?.string().orEmpty()).optJSONObject(0) ?: return item
                fun f(k: String): String? = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }
                item.copy(manufacturerEn = f("manufacturer_en"), manufacturerAr = f("manufacturer_ar"))
            }
        } catch (e: Exception) { item }
        // Always looked up: the table only carries products whose manufacturer is unknown to the
        // card, so a product with a real manufacturer finds no row here. The card shows the company
        // only when every manufacturer source came up empty.
        return withCompanyFallback(shard, base, key)
    }

    /**
     * The applicant / license-holder name (table product_company_fallback, keyed by the same product
     * id). Reversible at the data side: the table is the only source, so dropping its rows removes
     * every company the card shows. Best effort: any failure leaves the record unchanged.
     */
    private fun withCompanyFallback(shard: EndpointConfig, item: PackageDetail, key: String): PackageDetail {
        return try {
            val req = newRequestBuilder(shard, "product_company_fallback?product_id=eq.$key&select=company_en,company_ar,logo_match&limit=1").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return item
                val o = JSONArray(resp.body?.string().orEmpty()).optJSONObject(0) ?: return item
                fun f(k: String): String? = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }
                // A logo may follow only a name that already matches an existing logo key; a new
                // company name gets the generic icon until it has a logo of its own.
                item.copy(companyEn = f("company_en"), companyAr = f("company_ar"), companyLogoOk = f("logo_match") != null)
            }
        } catch (e: Exception) { item }
    }

    private fun withLeaflet(item: PackageDetail): PackageDetail {
        val base = RetiredHosts.BASE.trimEnd('/')
        if (base.isBlank() || RetiredHosts.KEY.isBlank()) return item
        return try {
            val req = Request.Builder()
                .url("$base/rest/v1/package_details?row_no=eq.${item.rowNo}&limit=1")
                .addHeader("apikey", RetiredHosts.KEY)
                .addHeader("Authorization", "Bearer ${RetiredHosts.KEY}")
                .addHeader("Accept", "application/json")
                .get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return item
                val arr = JSONArray(resp.body?.string().orEmpty())
                val o = arr.optJSONObject(0) ?: return item
                fun f(k: String): String? = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }
                item.copy(
                    dosageEn = f("dosage_en") ?: item.dosageEn, dosageAr = f("dosage_ar") ?: item.dosageAr,
                    warningsEn = f("warnings_en") ?: item.warningsEn, warningsAr = f("warnings_ar") ?: item.warningsAr,
                    adverseEffectsEn = f("adverse_effects_en") ?: item.adverseEffectsEn, adverseEffectsAr = f("adverse_effects_ar") ?: item.adverseEffectsAr,
                    interactionsEn = f("interactions_en") ?: item.interactionsEn, interactionsAr = f("interactions_ar") ?: item.interactionsAr,
                    pregnancyLactationEn = f("pregnancy_lactation_en") ?: item.pregnancyLactationEn, pregnancyLactationAr = f("pregnancy_lactation_ar") ?: item.pregnancyLactationAr,
                    overdoseEn = f("overdose_en") ?: item.overdoseEn, overdoseAr = f("overdose_ar") ?: item.overdoseAr,
                    pharmacologyEn = f("pharmacology_en") ?: item.pharmacologyEn, pharmacologyAr = f("pharmacology_ar") ?: item.pharmacologyAr,
                    sectionSources = fetchSectionSources(base, item.rowNo)
                )
            }
        } catch (e: Exception) { item }
    }

    data class StorageHit(val name: String, val nameAr: String?, val storageEn: String?, val storageAr: String?, val key: String)

    /** Storage conditions from packages.storage_shelf_life_*; optional filter keywords match the English text. */
    suspend fun searchStorage(query: String, patterns: List<String>, limit: Int = 30): List<StorageHit> =
        searchStorageOrNull(query, patterns, limit) ?: emptyList()

    /**
     * The same query, but null when nothing could be fetched at all: the request was refused, or every
     * shard failed. A screen that shows "no results" needs that difference, so a dropped connection
     * cannot read as an answer about how a medicine is stored.
     */
    suspend fun searchStorageOrNull(query: String, patterns: List<String>, limit: Int = 30): List<StorageHit>? = withContext(Dispatchers.IO) {
        if (catalogueRetired) return@withContext null
        // F12: this path used to bypass the guard entirely.
        val guardCheck = AntiScrapingGuard.validateBulkRequest(limit)
        if (guardCheck.isFailure) return@withContext null

        val q = query.trim()
        val parts = ArrayList<String>()
        parts += "select=category,row_no,trade_name_en,trade_name_ar,storage_shelf_life_en,storage_shelf_life_ar"
        parts += "storage_shelf_life_en=not.is.null"
        if (q.length >= 2) parts += "trade_name_en=ilike." + URLEncoder.encode("$q*", StandardCharsets.UTF_8.toString())
        if (patterns.isNotEmpty()) parts += "or=(" + patterns.joinToString(",") { "storage_shelf_life_en.ilike." + URLEncoder.encode("*$it*", StandardCharsets.UTF_8.toString()) } + ")"
        parts += "order=row_no.asc"
        parts += "limit=$limit"
        val qs = parts.joinToString("&")
        val out = ArrayList<StorageHit>()
        var answered = false
        for (shard in allShards) {
            try {
                val req = newRequestBuilder(shard, "packages?$qs").get().build()
                httpClient.newCall(req).execute().use { r ->
                    if (r.isSuccessful) {
                        answered = true
                        val arr = org.json.JSONArray(r.body?.string().orEmpty())
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            fun sv(k: String) = if (o.isNull(k)) null else o.getString(k).trim().ifBlank { null }
                            out += StorageHit(sv("trade_name_en") ?: continue, sv("trade_name_ar"), sv("storage_shelf_life_en"), sv("storage_shelf_life_ar"), "${shard.id}-${o.optString("category")}-${o.optLong("row_no")}")
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (!answered) null else out.distinctBy { it.key }.take(limit)
    }

    /**
     * Saved-list read: the catalogue row behind each saved medicine, keyed by row_no.
     *
     * One request per category with row_no=in.(...), selecting only what a saved row shows: the
     * manufacturer, the pack price text, the numeric price, the strength and the generic. The Latin
     * generic column is asked for first and dropped if the base refuses it, so a base without that
     * column still returns the rest instead of failing the whole read. A row that does not resolve is
     * simply absent from the map, and the screen draws what it already has rather than inventing a price.
     */
    suspend fun savedPackageRows(category: String, rowNos: List<Long>): Map<Long, PackageDetail> = withContext(Dispatchers.IO) {
        if (rowNos.isEmpty() || !isKnownCategory(category)) return@withContext emptyMap()
        val ids = rowNos.distinct().take(200).joinToString(",")
        val select = "category,row_no,trade_name_en,trade_name_ar,form_manufacturer_en,form_manufacturer_ar," +
            "name_strength_en,name_strength_ar,price_egp,dosage_form_short_en,dosage_form_short_ar," +
            "active_ingredient_ar,packs_price_en,packs_price_ar"
        val suffix = "&category=eq.${encodeCategory(category)}&row_no=in.($ids)"
        val paths = listOf("packages?select=active_ingredient_en,$select$suffix", "packages?select=$select$suffix")
        val merged = LinkedHashMap<Long, PackageDetail>()
        // A flag, not a `break`: the response is read inside use{}, an inline lambda, and a break
        // there is an experimental feature that does not compile without an opt-in.
        var answered = false
        for (shard in allShards) {
            if (answered) break
            for (path in paths) {
                if (answered) break
                try {
                    val request = newRequestBuilder(shard, path).get().build()
                    httpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val rows = json.decodeFromString<List<PackageDetail>>(response.body?.string().orEmpty())
                            rows.forEach { merged.putIfAbsent(it.rowNo, it) }
                            answered = true
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // this shard or select did not answer; the next attempt covers it
                }
            }
        }
        merged
    }

    data class LasaCand(val name: String, val nameAr: String?, val ingredient: String?, val key: String)

    /** Candidate drug names starting with the same letters (human medicines only); similarity is scored on the device. */
    suspend fun lasaCandidates(prefix: String, limit: Int = 600): List<LasaCand> =
        lasaCandidatesOrNull(prefix, limit) ?: emptyList()

    /**
     * The same query, but null when nothing could be fetched at all: the request was refused, or every
     * shard failed. A caller that shows "no similar names" needs that difference, because a dropped
     * connection must not read as a clean result on a warning about confusable drug names.
     */
    suspend fun lasaCandidatesOrNull(prefix: String, limit: Int = 600): List<LasaCand>? = withContext(Dispatchers.IO) {
        val p = prefix.trim()
        if (p.length < 2) return@withContext emptyList()
        // F12: this path used to bypass the guard entirely.
        val guardCheck = AntiScrapingGuard.validateBulkRequest(limit)
        if (guardCheck.isFailure) return@withContext null

        val enc = URLEncoder.encode("$p*", StandardCharsets.UTF_8.toString())
        val qs = "select=category,row_no,trade_name_en,trade_name_ar,active_ingredient_en&category=eq.drugs&trade_name_en=ilike.$enc&order=row_no.asc&limit=$limit"
        val out = ArrayList<LasaCand>()
        var answered = false
        for (shard in allShards) {
            try {
                val req = newRequestBuilder(shard, "packages?$qs").get().build()
                httpClient.newCall(req).execute().use { r ->
                    if (r.isSuccessful) {
                        answered = true
                        val arr = org.json.JSONArray(r.body?.string().orEmpty())
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            fun sv(k: String) = if (o.isNull(k)) null else o.getString(k).trim().ifBlank { null }
                            out += LasaCand(sv("trade_name_en") ?: continue, sv("trade_name_ar"), sv("active_ingredient_en"), "${shard.id}-${o.optLong("row_no")}")
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (!answered) null else out
    }

    /** Every product name (English and Arabic) from both shards, paged, for the on-device suggestion list. */
    suspend fun fetchAllNames(): List<NameIndex.Entry> = withContext(Dispatchers.IO) {
        val out = ArrayList<NameIndex.Entry>(90000)
        for (shard in allShards) {
            // Keyset paging on row_no: the old offset pager asked the server to skip up to 80k rows
            // and a deep page was answered with a statement timeout, so the refresh never finished.
            var lastRowNo = 0L
            while (true) {
                // F12: the name-index pager used to bypass the guard entirely; each page is now
                // charged to the documented bulk budget.
                val guardCheck = AntiScrapingGuard.validateBulkRequest(1000)
                if (guardCheck.isFailure) {
                    throw IOException(guardCheck.exceptionOrNull()?.message ?: "name list page throttled")
                }
                var page: org.json.JSONArray? = null
                for (attempt in 0 until 3) {
                    try {
                        val req = newRequestBuilder(shard, "packages?select=category,row_no,trade_name_en,trade_name_ar,active_ingredient_en,active_ingredient_ar&order=row_no.asc&row_no=gt.$lastRowNo&limit=1000").get().build()
                        httpClient.newCall(req).execute().use { r -> if (r.isSuccessful) page = org.json.JSONArray(r.body?.string().orEmpty()) }
                    } catch (_: Exception) {}
                    if (page != null) break
                    kotlinx.coroutines.delay(1000)
                }
                val arr = page ?: throw java.io.IOException("name list page failed")
                var maxRow = lastRowNo
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rn = o.optLong("row_no")
                    if (rn > maxRow) maxRow = rn
                    val en = if (o.isNull("trade_name_en")) "" else o.getString("trade_name_en").trim()
                    if (en.isEmpty()) continue
                    val ar = if (o.isNull("trade_name_ar")) null else o.getString("trade_name_ar").trim().ifBlank { null }
                    val ie = if (o.isNull("active_ingredient_en")) null else o.getString("active_ingredient_en").trim().ifBlank { null }
                    val ia = if (o.isNull("active_ingredient_ar")) null else o.getString("active_ingredient_ar").trim().ifBlank { null }
                    out += NameIndex.Entry(en, ar, o.optString("category"), rn, shard.id, ie, ia)
                }
                if (arr.length() < 1000) break
                if (maxRow <= lastRowNo) break
                lastRowNo = maxRow
                kotlinx.coroutines.delay(150)
            }
        }
        out
    }

}
