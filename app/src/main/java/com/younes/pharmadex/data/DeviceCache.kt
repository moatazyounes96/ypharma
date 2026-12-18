package com.younes.pharmadex.data

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * On-device cache for what the app downloads.
 *
 * Files live in the app's own data directory (filesDir), not in the system cache directory, so a record or a photo
 * that was downloaded once is still there after a restart and after Android clears its cache. Every directory is
 * capped: when the cap is passed, the oldest files go first, so the app never grows without a limit.
 *
 * Nothing here is required for the app to work. A miss returns null and the caller goes to the network as before.
 */
object DeviceCache {
    private const val DETAIL_DIR = "detail_cache"
    private const val IMAGE_DIR = "image_cache"
    private const val LOGO_DIR = "logo_cache"

    /** Caps: product records are small and worth keeping longer; images are the bulk of the bytes. */
    private const val DETAIL_CAP = 60L * 1024 * 1024
    private const val IMAGE_CAP = 150L * 1024 * 1024
    private const val DETAIL_TTL_MS = 14L * 24 * 3600 * 1000

    @Volatile private var app: Context? = null

    fun init(ctx: Context) { app = ctx.applicationContext }

    private fun dir(name: String): File? {
        val a = app ?: return null
        val d = File(a.filesDir, name)
        if (!d.exists()) d.mkdirs()
        return if (d.isDirectory) d else null
    }

    fun imageDir(): File? = dir(IMAGE_DIR)
    fun logoDir(): File? = dir(LOGO_DIR)

    private fun name(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(40)

    /** The stored record for one product, or null when it was never downloaded or is older than the TTL. */
    fun getDetail(category: String, rowNo: Long): String? {
        val d = dir(DETAIL_DIR) ?: return null
        val f = File(d, name("$category|$rowNo") + ".json")
        if (!f.isFile) return null
        if (System.currentTimeMillis() - f.lastModified() > DETAIL_TTL_MS) return null
        return runCatching { f.readText() }.getOrNull()
    }

    /**
     * The same record keyed by the new identity. A product has one product_id for life, so this key
     * survives the old numeric id changing; the category|rowNo files are left to expire.
     */
    fun getDetailByProduct(productId: String): String? = read(DETAIL_DIR, "p|$productId")

    fun putDetailByProduct(productId: String, body: String) {
        if (body.length < 20) return
        val d = dir(DETAIL_DIR) ?: return
        runCatching {
            File(d, name("p|$productId") + ".json").writeText(body)
            trim(d, DETAIL_CAP)
        }
    }

    private fun read(dirName: String, key: String): String? {
        val d = dir(dirName) ?: return null
        val f = File(d, name(key) + ".json")
        if (!f.isFile) return null
        if (System.currentTimeMillis() - f.lastModified() > DETAIL_TTL_MS) return null
        return runCatching { f.readText() }.getOrNull()
    }

    fun putDetail(category: String, rowNo: Long, body: String) {
        if (body.length < 20) return
        val d = dir(DETAIL_DIR) ?: return
        runCatching {
            File(d, name("$category|$rowNo") + ".json").writeText(body)
            trim(d, DETAIL_CAP)
        }
    }

    /** Delete the oldest files until the directory is under its cap. Cheap: only runs when the cap is passed. */
    fun trim(d: File, cap: Long) {
        val files = d.listFiles() ?: return
        var total = 0L
        for (f in files) total += f.length()
        if (total <= cap) return
        for (f in files.sortedBy { it.lastModified() }) {
            if (total <= cap) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    fun trimImages() { imageDir()?.let { trim(it, IMAGE_CAP) } }
}
