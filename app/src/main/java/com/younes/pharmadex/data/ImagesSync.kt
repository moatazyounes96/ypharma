package com.younes.pharmadex.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * The product photos, kept up to date without re-downloading the pack.
 *
 * His rule, 23 Dec 2026: one logical pack, and an update fetches only what the phone is missing. The
 * CDN carries `images.index.json` (one entry per photo: pd_med, bytes, sha256, file) and every photo
 * as its own object under `img/`. This compares that index with what the phone already holds and
 * pulls only the missing or changed photos, verifying each sha256 before it is stored.
 *
 * The first install still comes from the sealed images pack - this runs after it and on every update
 * check, so a new batch of photos costs only the new photos.
 */
object ImagesSync {

    private const val BASE = DeviceDb.WORKER_BASE
    private const val INDEX = "$BASE/images.index.json"

    /** pd_med -> sha256 of the photo on this phone. One small file, rewritten only when it changes. */
    private fun shaFile(ctx: Context) = File(ctx.filesDir, "images.sha")

    /** The result of one sync: what the index holds and what the phone holds after it. */
    data class Result(val total: Int, val held: Int, val downloaded: Int, val failed: Int) {
        val complete: Boolean get() = total > 0 && held >= total
    }

    private fun readLocal(ctx: Context): MutableMap<String, String> {
        val out = HashMap<String, String>()
        val f = shaFile(ctx)
        if (!f.isFile) return out
        runCatching {
            f.forEachLine { line ->
                val i = line.indexOf('\t')
                if (i > 0) out[line.substring(0, i)] = line.substring(i + 1).trim()
            }
        }
        return out
    }

    private fun writeLocal(ctx: Context, map: Map<String, String>) {
        val f = shaFile(ctx)
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(map.entries.joinToString("") { "${it.key}\t${it.value}\n" })
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun get(url: String, timeoutMs: Int = 20_000): ByteArray? = runCatching {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            // The edge caches; a new index and a changed photo must not come from yesterday.
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (c.responseCode != 200) return null
            c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }.getOrNull()

    /**
     * One pass. Blocking: call from Dispatchers.IO.
     *
     * The photos themselves are written into the images pack's own table by the caller, so this only
     * fetches and hands back the bytes it could not find on the phone.
     */
    /** Where a synced photo lives: one small file per product, beside the packs. */
    fun photoFile(ctx: Context, pdMed: String): File =
        File(File(ctx.filesDir, "product_images"), "$pdMed.webp")

    private fun store(ctx: Context, pdMed: String, bytes: ByteArray): Boolean = runCatching {
        val dir = File(ctx.filesDir, "product_images")
        if (!dir.isDirectory) dir.mkdirs()
        val f = File(dir, "$pdMed.webp")
        val tmp = File(dir, "$pdMed.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
        true
    }.getOrDefault(false)

    suspend fun sync(ctx: Context): Result = withContext(Dispatchers.IO) {
        val raw = get(INDEX) ?: return@withContext Result(0, 0, 0, 0)
        val index = runCatching { JSONArray(String(raw, Charsets.UTF_8)) }.getOrNull()
            ?: return@withContext Result(0, 0, 0, 0)
        val local = readLocal(ctx)
        var downloaded = 0
        var failed = 0
        val entries = ArrayList<Pair<String, String>>(index.length())
        for (i in 0 until index.length()) {
            val o = index.optJSONObject(i) ?: continue
            val id = o.optString("pd_med").trim()
            val sha = o.optString("sha256").trim()
            val file = o.optString("file").trim()
            if (id.isEmpty() || sha.isEmpty() || file.isEmpty()) continue
            entries.add(id to sha)
            if (local[id] == sha) continue
            val bytes = get("$BASE/$file") ?: run { failed++; null } ?: continue
            if (sha256(bytes) != sha) { failed++; continue }
            if (store(ctx, id, bytes)) {
                local[id] = sha
                downloaded++
            } else {
                failed++
            }
        }
        writeLocal(ctx, local)
        val held = entries.count { local[it.first] == it.second }
        PdTrace.note(
            "images.sync",
            "index=${entries.size} held=$held downloaded=$downloaded failed=$failed",
        )
        Result(entries.size, held, downloaded, failed)
    }

    /** How many of the index's photos this phone holds, without touching the network. */
    fun heldLocally(ctx: Context): Int = readLocal(ctx).size
}
