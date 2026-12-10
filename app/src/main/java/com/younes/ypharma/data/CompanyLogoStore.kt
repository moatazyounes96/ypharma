package com.younes.ypharma.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.younes.ypharma.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Hosted company logos (table company_logo_lookup, drugs project, public read).
 * name_key is the lower-cased company name, English or Arabic as the catalog shows it.
 * The key list is cached on disk and refreshed at most once per day; image files are cached on disk by URL.
 * Everything fails quiet: no network and no cache means no logo, and the caller falls back to the bundled logo or the generic icon.
 */
object CompanyLogoStore {
    private val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS).build()
    @Volatile private var map: Map<String, String>? = null
    /** Test seam: replaces the downloaded key table. Null in the app. */
    @Volatile internal var lookupOverride: Map<String, String>? = null
    /** Test seam: replaces the image download. Null in the app. */
    @Volatile internal var urlBitmapOverride: ((String) -> Bitmap?)? = null
    /** logo_url -> "dark" | "light" from company_logo_ink, cached the same way. */
    @Volatile private var inkMap: Map<String, String>? = null
    private val bitmaps = HashMap<String, Bitmap?>()
    private const val DAY = 24L * 3600 * 1000

    private fun parse(text: String): Map<String, String> {
        val a = JSONArray(text); val m = HashMap<String, String>(a.length())
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); m[o.getString("name_key")] = o.getString("logo_url") }
        return m
    }

    @Synchronized
    private fun ensureMap(ctx: Context): Map<String, String> {
        lookupOverride?.let { return it }
        map?.let { return it }
        val f = File(ctx.filesDir, "company_logo_lookup.json")
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < DAY
        if (f.exists() && fresh) runCatching { parse(f.readText()) }.getOrNull()?.let { map = it; return it }
        runCatching {
            val base = BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/')
            val req = Request.Builder().url("$base/rest/v1/company_logo_lookup?select=name_key,logo_url&limit=5000")
                .addHeader("apikey", BuildConfig.SUPABASE_PRIMARY_ANON_KEY).addHeader("Authorization", "Bearer ${BuildConfig.SUPABASE_PRIMARY_ANON_KEY}").build()
            client.newCall(req).execute().use { r ->
                if (r.isSuccessful) { val t = r.body?.string().orEmpty(); val m = parse(t); f.writeText(t); map = m; return m }
            }
        }
        val old = if (f.exists()) runCatching { parse(f.readText()) }.getOrNull() else null
        map = old ?: emptyMap()
        return map!!
    }

    private fun parseInk(text: String): Map<String, String> {
        val a = JSONArray(text); val m = HashMap<String, String>(a.length())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            m[o.getString("logo_url")] = o.optString("ink", "")
        }
        return m
    }

    @Synchronized
    private fun ensureInkMap(ctx: Context): Map<String, String> {
        inkMap?.let { return it }
        val f = File(ctx.filesDir, "company_logo_ink.json")
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < DAY
        if (f.exists() && fresh) runCatching { parseInk(f.readText()) }.getOrNull()?.let { inkMap = it; return it }
        runCatching {
            val base = BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/')
            val req = Request.Builder().url("$base/rest/v1/company_logo_ink?select=logo_url,ink&limit=5000")
                .addHeader("apikey", BuildConfig.SUPABASE_PRIMARY_ANON_KEY).addHeader("Authorization", "Bearer ${BuildConfig.SUPABASE_PRIMARY_ANON_KEY}").build()
            client.newCall(req).execute().use { r ->
                if (r.isSuccessful) { val t = r.body?.string().orEmpty(); val m = parseInk(t); f.writeText(t); inkMap = m; return m }
            }
        }
        val old = if (f.exists()) runCatching { parseInk(f.readText()) }.getOrNull() else null
        inkMap = old ?: emptyMap()
        return inkMap!!
    }

    /**
     * Blocking (network/disk): true only when the hosted logo for this company has dark ink, so the dark
     * theme has to draw a light tile behind it or the mark disappears into the card. Any value other than
     * exactly "dark" or "light" counts as unknown and leaves the logo untiled: no guessing from pixels.
     */
    fun inkIsDark(ctx: Context, name: String?): Boolean {
        val key = name?.lowercase()?.trim().orEmpty()
        if (key.isEmpty()) return false
        val url = ensureMap(ctx)[key] ?: return false
        return ensureInkMap(ctx)[url]?.trim()?.lowercase() == "dark"
    }

    /**
     * The lookup key for a catalogue company name: the exact lower-cased key first, then the longest
     * known key the name starts with at a word boundary. The catalogue writes long legal names
     * ("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt", "القاهرة للأدوية والصناعات
     * الكيماوية") while the table keys are the short names ("kahira", "القاهرة للأدوية"), so an exact
     * match alone missed every logo for those companies and the card fell back to the bundled set.
     * Keys shorter than 4 characters are never prefix-matched: too short to identify a company.
     */
    internal fun pickLogoKey(keys: Map<String, String>, name: String?): String? {
        val n = name?.lowercase()?.trim().orEmpty()
        if (n.isEmpty()) return null
        if (keys.containsKey(n)) return n
        var best: String? = null
        for (k in keys.keys) {
            if (k.length < 4 || !n.startsWith(k)) continue
            if (n.length > k.length && n[k.length].isLetter()) continue
            if (best == null || k.length > best.length) best = k
        }
        return best
    }

    /** Blocking (network/disk): the hosted logo URL for a manufacturer name. Null when none matches. */
    fun hostedUrlFor(ctx: Context, name: String?): String? {
        val m = ensureMap(ctx)
        return pickLogoKey(m, name)?.let { m[it] }
    }

    /** Blocking (network/disk): call from Dispatchers.IO. Null when the company has no hosted logo. */
    fun forManufacturer(ctx: Context, name: String?): Bitmap? {
        val url = hostedUrlFor(ctx, name) ?: return null
        synchronized(bitmaps) { if (bitmaps.containsKey(url)) return bitmaps[url] }
        val dir = DeviceCache.logoDir() ?: File(ctx.cacheDir, "company_logos").apply { mkdirs() }
        val file = File(dir, MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(32) + ".png")
        var bmp: Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        if (bmp == null) runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (r.isSuccessful) { val b = r.body?.bytes(); if (b != null) { file.writeBytes(b); bmp = BitmapFactory.decodeByteArray(b, 0, b.size); DeviceCache.trimImages() } }
            }
        }
        if (bmp != null) synchronized(bitmaps) { bitmaps[url] = bmp }
        return bmp
    }

    /**
     * Blocking (network/disk): any remote product image, cached on disk by URL. Null when it cannot be loaded.
     * Used for the cosmetics card, where the image comes from the shop that carries the product.
     */
    fun forUrl(ctx: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank() || !url.startsWith("http")) return null
        urlBitmapOverride?.let { return it(url) }
        synchronized(bitmaps) { if (bitmaps.containsKey(url)) return bitmaps[url] }
        val dir = DeviceCache.imageDir() ?: File(ctx.cacheDir, "product_images").apply { mkdirs() }
        val file = File(dir, MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(32) + ".img")
        var bmp: Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        if (bmp == null) runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (r.isSuccessful) { val b = r.body?.bytes(); if (b != null) { file.writeBytes(b); bmp = BitmapFactory.decodeByteArray(b, 0, b.size); DeviceCache.trimImages() } }
            }
        }
        if (bmp != null) synchronized(bitmaps) { bitmaps[url] = bmp }
        return bmp
    }
}
