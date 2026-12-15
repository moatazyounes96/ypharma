package com.younes.ypharma.data

import android.content.Context
import com.younes.ypharma.data.v3.LeafletBlock
import com.younes.ypharma.data.v3.LeafletSection
import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

/**
 * Leaflet text from the file on the phone (DeviceDb.Part.Leaflet), so a product page needs no network.
 *
 * The file holds one row per product: `leaflet(product_id TEXT PRIMARY KEY, blob BLOB)`. The blob is a
 * zlib stream of the product's cells joined by 0x1e, each cell "section 0x1f lang 0x1f text" - the
 * format db/build_leaflet_pack.py writes and the same shape the bundle files carry, so a caller cannot
 * tell which source answered.
 *
 * A product with no row has no leaflet text at all: the packer leaves such products out on purpose, so
 * "no row" is an answer and not an error. Anything else - no file, an unreadable file, a corrupt blob -
 * returns null and the caller falls back to the network exactly as before.
 */
internal object LocalLeaflet {

    @Volatile
    private var appCtx: Context? = null

    /** Called once from MainActivity, beside DeviceCache.init. */
    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
    }

    fun read(productId: String, lang: String): List<LeafletSection>? {
        val ctx = appCtx ?: return null
        if (productId.isBlank()) return null
        val handle = DeviceDb.open(ctx, DeviceDb.Part.Leaflet) ?: return null
        return try {
            handle.rawQuery("SELECT blob FROM leaflet WHERE product_id = ? LIMIT 1", arrayOf(productId)).use { c ->
                if (!c.moveToFirst()) return null
                val blob = c.getBlob(0) ?: return null
                decode(blob, lang)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** One product's blob for one language, in the leaflet's reading order. */
    fun decode(blob: ByteArray, lang: String): List<LeafletSection>? {
        val text = String(inflate(blob), Charsets.UTF_8)
        if (text.isEmpty()) return null
        val byCode = LinkedHashMap<String, MutableList<LeafletBlock>>()
        for (cell in text.split('\u001e')) {
            if (cell.isEmpty()) continue
            val parts = cell.split('\u001f')
            if (parts.size < 3) continue
            val code = parts[0]
            val cellLang = parts[1]
            val body = parts.subList(2, parts.size).joinToString("\u001f").trim()
            if (!cellLang.equals(lang, true) || body.isEmpty()) continue
            byCode.getOrPut(code) { ArrayList() }.add(LeafletBlock("p", body))
        }
        if (byCode.isEmpty()) return null
        return byCode.map { (code, blocks) -> LeafletSection(code, "", "", blocks) }
    }

    private fun inflate(b: ByteArray): ByteArray {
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
        } finally {
            inf.end()
        }
    }
}
