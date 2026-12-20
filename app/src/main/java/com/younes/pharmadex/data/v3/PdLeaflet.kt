package com.younes.pharmadex.data.v3

import com.younes.pharmadex.data.RetiredHosts

import com.younes.pharmadex.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater

/** One block of a leaflet section, as the payload carries it: type ("p", "h", "li"...) and text. */
data class LeafletBlock(val type: String, val text: String)

/** One leaflet section in reading order. [code] is the section code the payload is keyed by. */
data class LeafletSection(val code: String, val nameEn: String, val nameAr: String, val blocks: List<LeafletBlock>)

/**
 * Leaflet text for one product and language, from the leaflet Supabase project first and from the
 * compressed bundle file second (main, 2026-12-09 12:27 to 12:54).
 *
 * Primary: GET {leaflet url}/rest/v1/payload?product_id=eq.<uuid>&lang=eq.<en|ar>&select=payload&limit=1
 * with Accept-Profile: leaflet. The bytea column comes back as hex text ("\x789c..."), which is a zlib
 * stream, so it is hex-decoded and then inflated with java.util.zip.Inflater. GZIPInputStream throws on it.
 *
 * Fallback: the bundle file named by drug_page.leaflets[].bundle, under PdApi.leafletBase. Those files
 * are real gzip, a JSON object keyed by product id, so they need GZIPInputStream. The two paths
 * decompress differently on purpose.
 *
 * Budget: about 2 seconds in total for the primary path, retried inside that window on a timeout, a
 * connection error or an empty result. When the budget runs out, or the primary answers with nothing,
 * the bundle is read and no error is shown. Only if the bundle also fails does the caller get null.
 * An in-flight fetch is cancelled with the calling coroutine, so leaving the screen stops it. The
 * screen must call load() once per (product, language) and keep the result; it does not retry on its own.
 */
object PdLeaflet {
    const val BUDGET_MS = 2000L

    /** The three answers api.product_leaflet_state can give. */
    const val STATE_AVAILABLE = "available"
    const val STATE_NOT_USABLE = "not_usable"
    const val STATE_NONE = "none"

    /**
     * What the catalogue says about this product's leaflet: "available", "not_usable" or "none", and
     * null when the question could not be answered.
     *
     * "not_usable" means the leaflet the catalogue holds is the wrong leaflet for this medicine (an
     * oral tablet carrying an eye-drop leaflet, a merged leaflet describing a different drug). For that
     * state the bundle file must not be read either: the bundle holds the same wrong text, so falling
     * back to it would show exactly the thing the status exists to hide. The reason the row carries is
     * for us, never for the screen.
     */
    suspend fun state(productId: String): String? = withContext(Dispatchers.IO) {
        try {
            // api.product_leaflet_state returns a row set, so PostgREST answers with an array
            // ([{"status":"not_usable","reason":"..."}]), not an object. Parsing it as an object threw,
            // the catch turned that into null, and null deliberately means "could not answer", so every
            // leaflet was fetched and the not-usable sentence never appeared on any page.
            val raw = PdApi.rpc("product_leaflet_state", JSONObject().put("p_product_id", productId)).trim()
            val o: JSONObject? = when {
                raw.isEmpty() || raw == "null" -> null
                raw.startsWith("[") -> org.json.JSONArray(raw).optJSONObject(0)
                else -> JSONObject(raw)
            }
            o?.optString("status")?.trim()?.lowercase()
                ?.takeIf { it.isNotEmpty() && it != "null" }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
    private const val PER_TRY_MS = 900L

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(3, TimeUnit.SECONDS).readTimeout(4, TimeUnit.SECONDS).build()
    }

    // ---- pure decoding, unit-testable ----------------------------------------------------------

    /** Hex text from PostgREST bytea ("\x78 9c ..." without spaces) to bytes. */
    fun hexToBytes(hex: String): ByteArray {
        val h = hex.trim().removePrefix("\\x").removePrefix("0x")
        require(h.length % 2 == 0) { "odd hex length" }
        val out = ByteArray(h.length / 2)
        for (i in out.indices) out[i] = ((Character.digit(h[2 * i], 16) shl 4) or Character.digit(h[2 * i + 1], 16)).toByte()
        return out
    }

    fun inflateZlib(b: ByteArray): ByteArray {
        val inf = Inflater()
        try {
            inf.setInput(b)
            val out = ByteArrayOutputStream(b.size * 4)
            val buf = ByteArray(8192)
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        } finally { inf.end() }
    }

    fun gunzip(b: ByteArray): ByteArray = GZIPInputStream(b.inputStream()).use { it.readBytes() }

    /**
     * The inflated payload is the JSON the bundle files carry for one product: an object keyed by
     * section code, each value {name_en, name_ar, blocks:[{type,text}]}. The bundle itself is an
     * object keyed by product id holding that same shape, so [parseProduct] takes the inner object.
     * Sections keep the order of the object's keys, which is the leaflet's reading order.
     */
    fun parseProduct(o: JSONObject): List<LeafletSection> {
        val out = ArrayList<LeafletSection>()
        val it = o.keys()
        while (it.hasNext()) {
            val code = it.next()
            val s = o.optJSONObject(code) ?: continue
            val arr: JSONArray = s.optJSONArray("blocks") ?: continue
            val blocks = ArrayList<LeafletBlock>(arr.length())
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val t = b.optString("text").trim()
                if (t.isNotEmpty()) blocks.add(LeafletBlock(b.optString("type", "p"), t))
            }
            if (blocks.isNotEmpty()) out.add(LeafletSection(code, s.optString("name_en"), s.optString("name_ar"), blocks))
        }
        return out
    }

    // ---- network ------------------------------------------------------------------------------

    private fun primaryUrl(productId: String, lang: String): String =
        RetiredHosts.BASE.trimEnd('/') + "/rest/v1/payload?product_id=eq.$productId&lang=eq.$lang&select=payload&limit=1"

    private suspend fun fetchPrimaryOnce(productId: String, lang: String): List<LeafletSection>? {
        val key = RetiredHosts.KEY
        if (key.isBlank()) return null
        val req = Request.Builder().url(primaryUrl(productId, lang))
            .header("apikey", key)
            .apply { if (key.startsWith("eyJ")) header("Authorization", "Bearer $key") }
            .header("Accept-Profile", "leaflet")
            .header("Accept", "application/json")
            .get().build()
        val call = http.newCall(req)
        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                    if (cont.isActive) cont.resumeWith(Result.success(null))
                }
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    val parsed = try {
                        response.use { r ->
                            if (!r.isSuccessful) return@use null
                            val arr = JSONArray(r.body?.string().orEmpty())
                            if (arr.length() == 0) return@use null
                            val hex = arr.getJSONObject(0).optString("payload")
                            if (hex.isBlank()) return@use null
                            val json = JSONObject(String(inflateZlib(hexToBytes(hex)), Charsets.UTF_8))
                            parseProduct(json).takeIf { it.isNotEmpty() }
                        }
                    } catch (_: Exception) {
                        null
                    }
                    if (cont.isActive) cont.resumeWith(Result.success(parsed))
                }
            })
        }
    }

    private suspend fun primaryWithinBudget(productId: String, lang: String): List<LeafletSection>? =
        withTimeoutOrNull(BUDGET_MS) {
            var attempt = 0
            while (true) {
                val r = try {
                    withTimeoutOrNull(PER_TRY_MS + attempt * 300L) {
                        fetchPrimaryOnce(productId, lang)
                    }
                } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                if (r != null) return@withTimeoutOrNull r
                attempt++
                if (attempt >= 3) return@withTimeoutOrNull null
                delay(150)
            }
            @Suppress("UNREACHABLE_CODE") null
        }

    private fun fetchBundle(bundle: String, productId: String): List<LeafletSection>? {
        val req = Request.Builder().url(PdApi.leafletBase + bundle.substringAfterLast('/')).get().build()
        http.newBuilder().readTimeout(20, TimeUnit.SECONDS).build().newCall(req).execute().use { r ->
            if (!r.isSuccessful) return null
            val all = JSONObject(String(gunzip(r.body!!.bytes()), Charsets.UTF_8))
            val one = all.optJSONObject(productId) ?: return null
            return parseProduct(one).takeIf { it.isNotEmpty() }
        }
    }

    /**
     * [bundle] is drug_page.leaflets[].bundle for this language, or null when drug_page lists no
     * leaflet for it, in which case nothing is requested at all. Returns null only when both paths
     * came back empty or failed; the caller then shows the honest "no leaflet" state.
     */
    @Volatile internal var appContext: android.content.Context? = null

    fun init(ctx: android.content.Context) {
        appContext = ctx.applicationContext
    }

    suspend fun load(
        productId: String,
        lang: String,
        bundle: String?,
        ctx: android.content.Context? = appContext,
    ): List<LeafletSection>? {
        return withContext(Dispatchers.IO) {
            // Offline-first: read local leaflet.v1.db pack when installed on the device.
            val localCtx = ctx ?: appContext
            if (localCtx != null) {
                com.younes.pharmadex.data.LocalLeaflet.load(localCtx, productId, lang)?.let { return@withContext it }
            }
            if (bundle.isNullOrBlank()) return@withContext null
            primaryWithinBudget(productId, lang)
                ?: try { fetchBundle(bundle, productId) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        }
    }
}
