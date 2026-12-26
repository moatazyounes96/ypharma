package com.younes.pharmadex.data

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.json.JSONObject

/**
 * Chunked pack delivery: download only the 4 MiB blocks this phone does not already hold.
 *
 * Why (26 Dec 2026): every pack update re-downloaded the whole file - 337 MB for the leaflets. The
 * pack build now publishes the database cut into fixed blocks, each stored under its own sha256 and
 * listed in a block index signed with the same key the version file uses. This object reads that
 * index, fetches the blocks that are missing, assembles them in order and hands the result to the
 * existing verification and sealing steps unchanged.
 *
 * Nothing here is trusted on its own. The index must name the part, the version, the database
 * length and the database sha256 the signed version file already states, and its own signature must
 * verify against a pinned key. Each block is unsealed, hashed, and only then written. The assembled
 * file is then checked against the same db_sha256 the whole-file path checks, so a block set that
 * does not add up is exactly as rejected as a corrupted download.
 *
 * Any doubt at all - no index published, a signature that does not verify, a block that fails its
 * hash, a stop - returns false and the caller falls back to the whole-file download it already had.
 */
internal object ChunkedFetch {

    const val SCHEME = "pd-chunk-index-v1"

    /** The fields the index signature covers, in this order. */
    private val FIELDS =
        listOf("part", "version", "chunk_size", "chunk_count", "db_bytes", "db_sha256", "encoding", "chunks")

    const val CHUNK = 4 * 1024 * 1024

    data class Index(
        val part: String,
        val version: Long,
        val chunkSize: Int,
        val chunkCount: Int,
        val dbBytes: Long,
        val dbSha256: String,
        val chunks: List<String>,
    )

    private fun canonical(doc: JSONObject): ByteArray {
        val sb = StringBuilder(SCHEME).append('\n')
        for (f in FIELDS) {
            val v = when (f) {
                "version", "chunk_size", "chunk_count", "db_bytes" -> doc.optLong(f, Long.MIN_VALUE).toString()
                else -> doc.optString(f, "")
            }
            sb.append(f).append('=').append(v).append('\n')
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    /**
     * Read and verify one index. Returns null when it is malformed, signed with a key this build does
     * not trust, or describes a different part, version or database than the signed version file.
     */
    fun parseIndex(
        json: String,
        pinned: List<CatalogueManifest.Pinned>,
        part: String,
        version: Long,
        dbSha256: String,
        dbBytes: Long,
    ): Index? {
        val doc = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (FIELDS.any { !doc.has(it) }) return null
        if (doc.optLong("version", 0L) != version) return null
        if (doc.optString("part") != part) return null
        if (doc.optString("db_sha256") != dbSha256.lowercase()) return null
        if (dbBytes > 0L && doc.optLong("db_bytes", -1L) != dbBytes) return null
        val size = doc.optInt("chunk_size", 0)
        val count = doc.optInt("chunk_count", 0)
        if (size <= 0 || count <= 0 || size > 64 * 1024 * 1024) return null
        if (doc.optString("encoding") != "sealed+gzip") return null
        val hashes = doc.optString("chunks").split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (hashes.size != count) return null
        if (hashes.any { it.length != 64 || it.any { c -> c !in "0123456789abcdef" } }) return null

        val keyId = doc.optString("key_id")
        val key = pinned.firstOrNull { it.keyId == keyId } ?: return null
        if (doc.optString("alg") != "ES256") return null
        val sig = runCatching { java.util.Base64.getUrlDecoder().decode(doc.optString("sig")) }.getOrNull() ?: return null
        val body = canonical(doc)
        val ok = runCatching {
            val s = java.security.Signature.getInstance("SHA256withECDSA")
            s.initVerify(key.publicKey)
            s.update(body)
            s.verify(sig)
        }.getOrDefault(false)
        if (!ok) return null
        return Index(part, version, size, count, doc.optLong("db_bytes"), dbSha256.lowercase(), hashes)
    }

    private fun open(url: String, timeoutMs: Int = 30_000): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = 60_000
        c.setRequestProperty("User-Agent", "pharmadex-app/1.0")
        return c
    }

    private fun fetchText(url: String): String? = runCatching {
        open(url).run {
            try {
                if (responseCode != 200) return null
                inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            } finally {
                disconnect()
            }
        }
    }.getOrNull()

    private fun fetchBytes(url: String): ByteArray? = runCatching {
        open(url).run {
            try {
                if (responseCode != 200) return null
                inputStream.use { it.readBytes() }
            } finally {
                disconnect()
            }
        }
    }.getOrNull()

    private fun sha256(b: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /**
     * Assemble the database into [out] from blocks, fetching only what the cache lacks.
     *
     * @return true when [out] holds exactly [Index.dbBytes] bytes and [digest] was updated over them.
     *   False means "use the whole-file download": the caller treats every false the same way.
     */
    fun assemble(
        ctx: Context,
        part: DeviceDb.Part,
        meta: DeviceDb.Meta,
        manifest: String?,
        fileKey: ByteArray?,
        out: File,
        digest: MessageDigest,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
        onPhase: (String, Long, Long) -> Unit = { _, _, _ -> },
        shouldStop: () -> Boolean = { false },
        baseUrl: String = DeviceDb.WORKER_BASE,
    ): Boolean {
        if (manifest == null || fileKey == null) return false
        val version = meta.version
        val indexUrl = "$baseUrl/${part.key}.chunks.$version.json"
        val json = fetchText(indexUrl) ?: return false
        val index = parseIndex(json, DeviceDb.pinnedManifestKeys(), part.key, version, meta.dbSha256, meta.dbBytes)
            ?: return false
        if (index.dbBytes <= 0L) return false

        val cache = File(ctx.filesDir, "chunks").apply { mkdirs() }
        val total = index.dbBytes
        var done = 0L
        onPhase("download", 0L, total)
        try {
            java.io.FileOutputStream(out, false).use { sink ->
                for (hash in index.chunks) {
                    if (shouldStop()) {
                        out.delete()
                        return false
                    }
                    val cached = File(cache, hash)
                    val plain = if (cached.isFile) {
                        val bytes = cached.readBytes()
                        if (sha256(bytes) == hash) bytes else null
                    } else null
                    val block = plain ?: run {
                        val sealed = fetchBytes("$baseUrl/chunks/$hash") ?: return false
                        // Sealed, then gzipped by the build; opened and inflated here, and only
                        // the result is held to the block's hash.
                        val opened = runCatching {
                            CatalogueSealing.open(sealed.inputStream(), fileKey).use { raw ->
                                java.util.zip.GZIPInputStream(raw).use { it.readBytes() }
                            }
                        }.getOrNull() ?: return false
                        if (sha256(opened) != hash) return false
                        runCatching { cached.writeBytes(opened) }
                        opened
                    }
                    sink.write(block)
                    digest.update(block)
                    done += block.size
                    onProgress(done, total)
                }
            }
        } catch (_: Exception) {
            out.delete()
            return false
        }
        if (done != total) {
            out.delete()
            return false
        }
        // The cache holds the blocks of the version now on the phone and nothing else, so it costs
        // about one pack of storage and never grows with every update.
        runCatching {
            val keep = index.chunks.toHashSet()
            cache.listFiles()?.forEach { f -> if (f.name !in keep) f.delete() }
        }
        return true
    }
}
