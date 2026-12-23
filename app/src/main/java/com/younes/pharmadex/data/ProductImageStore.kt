package com.younes.pharmadex.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
