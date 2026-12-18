package com.younes.pharmadex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.younes.pharmadex.BuildConfig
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
    private val bitmaps = object : android.util.LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(4 * 1024, 24 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.allocationByteCount / 1024).coerceAtLeast(1)
    }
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
        // The lookup is a column in the catalogue file (company.name_key -> company.logo_url), so it
        // is read from the phone. The owner's rule, 15 Dec 2026: logos are the only images allowed to
        // come from our hosting, and the table that names them is local.
        runCatching {
            val db = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
            if (db != null) {
                val m = HashMap<String, String>()
                db.rawQuery(
                    "SELECT name_key, logo_url FROM company WHERE logo_url IS NOT NULL AND logo_url <> ''",
                    null,
                ).use { c ->
                    while (c.moveToNext()) {
                        val k = c.getString(0) ?: continue
                        val u = c.getString(1) ?: continue
                        m[k] = u
                    }
                }
                if (m.isNotEmpty()) { map = m; return m }
            }
        }
        val old = if (f.exists()) runCatching { parse(f.readText()) }.getOrNull() else null
        if (old != null) map = old
        return old ?: emptyMap()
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
        // The ink hint (does this logo need a light tile behind it) is not a column in the catalogue
        // file, and it is cosmetic: with no answer the logo is drawn untiled, which is the documented
        // behaviour for an unknown value. Nothing is asked of a server for it.
        val old = if (f.exists()) runCatching { parseInk(f.readText()) }.getOrNull() else null
        if (old != null) inkMap = old
        return old ?: emptyMap()
    }

    /**
     * Blocking (network/disk): true only when the hosted logo for this company has dark ink, so the dark
     * theme has to draw a light tile behind it or the mark disappears into the card. Any value other than
     * exactly "dark" or "light" counts as unknown and leaves the logo untiled: no guessing from pixels.
     */
    fun inkIsDark(ctx: Context, name: String?): Boolean {
        val url = hostedUrlFor(ctx, name) ?: return false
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
        pickLogoKey(m, name)?.let { return m[it] }
        // A miss is worth one fresh read of the catalogue file before the answer is "no logo". The
        // cached lookup file is a day old at most, but the catalogue it came from can be newer than
        // that, and a company added since then had no key here - which is how a card showed no
        // watermark while the same company's logo was in the file and served (owner, 16 Dec 2026).
        if (lookupOverride == null) {
            map = null
            val fresh = ensureMap(ctx)
            if (fresh !== m) pickLogoKey(fresh, name)?.let { return fresh[it] }
        }
        return null
    }

    /**
     * Blocking (network/disk): call from Dispatchers.IO. Null when the company has no logo at all.
     *
     * The logo pack comes first: it is one sealed file downloaded with the catalogue, so a card
     * resolves its logo from the phone with no request at all. The hosted image stays as the path for
     * a company the pack does not carry yet, and the bundled set is the last resort.
     */
    fun forManufacturer(ctx: Context, name: String?): Bitmap? {
        val m = ensureMap(ctx)
        val key = pickLogoKey(m, name)
        if (key != null) {
            bitmaps.get("pack:$key")?.let { return it }
            logoFromPack(ctx, key)?.let { bitmaps.put("pack:$key", it); return it }
        }
        val url = key?.let { m[it] } ?: return null
        return forUrl(ctx, url)
    }

    /** One logo's bytes out of the logo pack, decoded. Null when the pack is absent or has no row. */
    private fun logoFromPack(ctx: Context, key: String): Bitmap? = runCatching {
        val db = DeviceDb.open(ctx, DeviceDb.Part.Logos) ?: return null
        db.rawQuery("SELECT png FROM logo WHERE name_key = ? LIMIT 1", arrayOf(key)).use { c ->
            if (!c.moveToNext()) return null
            val b = c.getBlob(0) ?: return null
            BitmapFactory.decodeByteArray(b, 0, b.size)
        }
    }.getOrNull()

    /**
     * Blocking (network/disk): any remote product image, cached on disk by URL. Null when it cannot be loaded.
     * Used for the cosmetics card, where the image comes from the shop that carries the product.
     */
    fun forUrl(ctx: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank() || !url.startsWith("http")) return null
        urlBitmapOverride?.let { return it(url) }
        bitmaps.get(url)?.let { return it }
        val dir = DeviceCache.imageDir() ?: File(ctx.cacheDir, "product_images").apply { mkdirs() }
        val file = File(dir, MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(32) + ".img")
        var bmp: Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        if (bmp == null) runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (r.isSuccessful) { val b = r.body?.bytes(); if (b != null) { val tmp = File(file.parentFile, file.name + ".tmp." + Thread.currentThread().id); tmp.writeBytes(b); if (!tmp.renameTo(file)) { file.writeBytes(b); tmp.delete() }; bmp = BitmapFactory.decodeByteArray(b, 0, b.size); DeviceCache.trimImages() } }
            }
        }
        bmp?.let { bitmaps.put(url, it) }
        return bmp
    }
}
