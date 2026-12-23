package com.younes.pharmadex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import android.util.LruCache

/**
 * Product photos, and the only place they come from: the `product_image` table of the images pack.
 *
 * His ask, 23 Dec 2026: the result card should show the pack shot where the drawn dosage-form
 * artwork sits. The pack is a separate file so a new photo batch costs a small download and no app
 * release; a phone without the pack, or a product the folder has no photo for, keeps the drawn icon
 * exactly as it was.
 */
object ProductImageStore {

    private val bitmaps = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 12).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    /** Test seam: a JVM test has no images pack on disk. Production never sets it. */
    @Volatile internal var testPackImage: Bitmap? = null

    /** Products already traced, so one card cannot flood the trace on every recomposition. */
    private val reported = java.util.Collections.synchronizedSet(HashSet<String>())

    /**
     * The full-size photo for the preview window, or null when it cannot be had.
     *
     * The pack carries a 300px thumbnail - enough for a card, blurred when it fills a preview (his
     * word, 23 Dec 2026). The CDN serves the original 1024px photo at `img/full/<pd_med>.webp`; this
     * fetches it once, keeps it in filesDir/product_images_full and returns it from there afterwards.
     * Blocking (disk and network): call from Dispatchers.IO.
     */
    fun fullFor(ctx: Context, productId: String?): Bitmap? {
        val id = productId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val dir = File(ctx.filesDir, "product_images_full").apply { mkdirs() }
        val f = File(dir, "$id.webp")
        if (f.isFile) {
            val cached = runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            if (cached != null) return cached
            f.delete()
        }
        val url = DeviceDb.WORKER_BASE + "/img/full/$id.webp"
        val bytes = runCatching {
            val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (c.responseCode != 200) return@runCatching null
                c.inputStream.use { it.readBytes() }
            } finally {
                c.disconnect()
            }
        }.getOrNull() ?: return null
        val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() ?: return null
        runCatching { f.writeBytes(bytes) }
        PdTrace.note("preview.image", "pd_med=$id full ${bmp.width}x${bmp.height} bytes=${bytes.size}")
        return bmp
    }

    /**
     * The photo for a catalogue product, or null when the pack has no row for it.
     * Blocking (disk): call from Dispatchers.IO.
     */
    fun forProduct(ctx: Context, productId: String?): Bitmap? {
        testPackImage?.let { return it }
        val id = productId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        bitmaps.get(id)?.let { return it }
        // A photo the incremental sync fetched lives beside the packs and wins over the pack row:
        // it is the newer one by definition, because it was fetched when its sha changed.
        val synced = runCatching { ImagesSync.photoFile(ctx, id) }.getOrNull()
        if (synced != null && synced.isFile) {
            val bmp = runCatching { BitmapFactory.decodeFile(synced.absolutePath) }.getOrNull()
            if (bmp != null) {
                PdTrace.note("card.image", "pd_med=$id from synced file ${bmp.width}x${bmp.height}")
                bitmaps.put(id, bmp)
                return bmp
            }
        }
        val db = runCatching { DeviceDb.open(ctx, DeviceDb.Part.Images) }.getOrNull()
        if (db == null) {
            if (reported.add("nopack")) PdTrace.note("card.image", "no images pack on disk")
            return null
        }
        val bmp = runCatching {
            db.rawQuery("SELECT webp FROM product_image WHERE pd_med = ? LIMIT 1", arrayOf(id)).use { c ->
                if (!c.moveToNext()) return@use null
                val b = c.getBlob(0) ?: return@use null
                BitmapFactory.decodeByteArray(b, 0, b.size)
            }
        }.getOrNull()
        if (bmp == null) {
            if (reported.add("miss:$id")) PdTrace.note("card.image", "pd_med=$id no row in the images pack")
            return null
        }
        PdTrace.note("card.image", "pd_med=$id decoded=${bmp.width}x${bmp.height}")
        bitmaps.put(id, bmp)
        return bmp
    }
}
