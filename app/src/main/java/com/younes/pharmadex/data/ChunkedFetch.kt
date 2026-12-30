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
 * Two things keep the numbers honest, both learned on the device (26 Dec 2026):
 *
 * 1. A phone that holds no blocks downloads the whole pack instead, because a first block-only
 *    download is about 1.4x the pack. Its blocks are then seeded from that install, so the next
 *    update is the first one that can use blocks - and by then blocks are the cheaper route.
 * 2. Progress is reported in the same unit the card quotes: the pack's own byte count from the
 *    version file. The v2 index states each block's sealed size, so the bar is scaled by what this
 *    download actually has to pull and still lands exactly on the quoted figure.
 *
 * Any doubt at all - no index published, a signature that does not verify, a block that fails its
 * hash, a stop - returns false and the caller falls back to the whole-file download it already had.
 */
internal object ChunkedFetch {

    const val SCHEME = "pd-chunk-index-v1"
    const val SCHEME2 = "pd-chunk-index-v2"
    /** v3 states each block's plain length, because the blocks are cut by content, not by offset. */
    const val SCHEME3 = "pd-chunk-index-v3"

    /** The fields each index signature covers, in this order. v2 adds each block's sealed size. */
    private val FIELDS =
        listOf("part", "version", "chunk_size", "chunk_count", "db_bytes", "db_sha256", "encoding", "chunks")
    private val FIELDS2 = FIELDS + listOf("chunk_sizes")
    private val FIELDS3 = FIELDS2 + listOf("plain_sizes")

    const val CHUNK = 4 * 1024 * 1024

    data class Index(
        val part: String,
        val version: Long,
        val chunkSize: Int,
        val chunkCount: Int,
        val dbBytes: Long,
        val dbSha256: String,
        val chunks: List<String>,
        /** Each block's sealed size, when the index states it (v2). */
        val sizes: List<Long>? = null,
        /** Each block's plain length, when the index states it (v3). */
        val plainSizes: List<Long>? = null,
    )

    private fun canonical(doc: JSONObject, scheme: String, fields: List<String>): ByteArray {
        val sb = StringBuilder(scheme).append('\n')
        for (f in fields) {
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
        scheme: String = SCHEME2,
    ): Index? {
        val doc = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val fields = when (scheme) {
            SCHEME3 -> FIELDS3
            SCHEME2 -> FIELDS2
            else -> FIELDS
        }
        if (fields.any { !doc.has(it) }) return null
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

        var sizes: List<Long>? = null
        if (scheme == SCHEME2 || scheme == SCHEME3) {
            val parsed = doc.optString("chunk_sizes").split(',')
                .map { it.trim() }.filter { it.isNotEmpty() }.map { it.toLongOrNull() ?: return null }
            if (parsed.size != count) return null
            if (parsed.any { it <= 0L }) return null
            sizes = parsed
        }
        var plainSizes: List<Long>? = null
        if (scheme == SCHEME3) {
            val parsed = doc.optString("plain_sizes").split(',')
                .map { it.trim() }.filter { it.isNotEmpty() }.map { it.toLongOrNull() ?: return null }
            if (parsed.size != count) return null
            if (parsed.any { it <= 0L }) return null
            if (parsed.sum() != doc.optLong("db_bytes", -1L)) return null
            plainSizes = parsed
        }

        val keyId = doc.optString("key_id")
        val key = pinned.firstOrNull { it.keyId == keyId } ?: return null
        if (doc.optString("alg") != "ES256") return null
        val sig = runCatching { java.util.Base64.getUrlDecoder().decode(doc.optString("sig")) }.getOrNull() ?: return null
        val body = canonical(doc, scheme, fields)
        val ok = runCatching {
            val s = java.security.Signature.getInstance("SHA256withECDSA")
            s.initVerify(key.publicKey)
            s.update(body)
            s.verify(sig)
        }.getOrDefault(false)
        if (!ok) return null
        return Index(part, version, size, count, doc.optLong("db_bytes"), dbSha256.lowercase(), hashes, sizes, plainSizes)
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

    /** The v2 index for this version when the build published one, else the v1 index, else null. */
    fun loadIndex(
        baseUrl: String,
        part: DeviceDb.Part,
        meta: DeviceDb.Meta,
        pinned: List<CatalogueManifest.Pinned>,
    ): Index? {
        // v3 first: its plain block lengths are what let a whole-file install fill the cache on the
        // boundaries the blocks were actually cut at.
        val v3 = fetchText("$baseUrl/${part.key}.chunks3.${meta.version}.json")?.let {
            parseIndex(it, pinned, part.key, meta.version, meta.dbSha256, meta.dbBytes, SCHEME3)
        }
        if (v3 != null) return v3
        val v2 = fetchText("$baseUrl/${part.key}.chunks2.${meta.version}.json")?.let {
            parseIndex(it, pinned, part.key, meta.version, meta.dbSha256, meta.dbBytes, SCHEME2)
        }
        if (v2 != null) return v2
        val v1 = fetchText("$baseUrl/${part.key}.chunks.${meta.version}.json")?.let {
            parseIndex(it, pinned, part.key, meta.version, meta.dbSha256, meta.dbBytes, SCHEME)
        }
        return v1
    }

    /**
     * One block cache per part, under files/chunks/<part.key>.
     *
     * It used to be one flat files/chunks shared by every part, pruned against whichever part had
     * just installed - so installing the photo pack deleted the search index's blocks, and the next
     * search install had nothing to assemble from and paid for the whole 31,646,404-byte file even
     * though every block had been on the phone minutes earlier (proof run 52683133751, 30 Dec 2026:
     * cache 58 files before the second run, 24 after, "seeded 24 blocks from the whole file").
     */
    /**
     * Deletes every block cached for one part, and says how many went.
     *
     * Called when a pack is forgotten: a cache cut from a file that is about to be replaced describes
     * bytes that will never be on the phone again, and a stale block that happens to match a new
     * index would assemble a database out of two different files (31 Dec 2026).
     */
    fun forget(ctx: Context, part: DeviceDb.Part): Int {
        var removed = 0
        runCatching {
            cacheDir(ctx, part).listFiles()?.forEach { if (it.isFile && it.delete()) removed++ }
        }
        return removed
    }

    private fun cacheDir(ctx: Context, part: DeviceDb.Part): File {
        val root = File(ctx.filesDir, "chunks")
        // Loose files directly under chunks/ are the old flat layout: they can never hash to a block
        // this index names, so they are dead weight from the moment this build first runs.
        root.listFiles()?.forEach { if (it.isFile) it.delete() }
        return File(root, part.key).apply { mkdirs() }
    }

    /**
     * The bytes this part will actually download if it is installed now, for the card to quote.
     *
     * Null means "quote the pack size": either there is no usable index, or the phone holds too few
     * blocks for blocks to be the cheaper route, so the whole file is what it will fetch.
     */
    fun plannedBytes(ctx: Context, part: DeviceDb.Part, meta: DeviceDb.Meta): Long? {
        if (meta.dbBytes <= 0L) return null
        val index = loadIndex(DeviceDb.WORKER_BASE, part, meta, DeviceDb.pinnedManifestKeys()) ?: return null
        val sizes = index.sizes ?: return null
        val cache = cacheDir(ctx, part)
        val missing = index.chunks.indices.filter { !File(cache, index.chunks[it]).isFile }
        if (missing.size * 2 > index.chunkCount) return null
        val total = missing.sumOf { sizes[it] }
        return if (total > 0L) total else null
    }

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
        val index = loadIndex(baseUrl, part, meta, DeviceDb.pinnedManifestKeys()) ?: return false
        if (index.dbBytes <= 0L) return false

        val cache = cacheDir(ctx, part)
        val cached = index.chunks.count { File(cache, it).isFile }
        // A phone that holds little or nothing of this pack downloads the whole file: a first
        // block-only download is about 1.4x the pack, and the card quotes the pack. seed() fills the
        // cache from that install, so the next update is the one that uses blocks.
        if (cached * 2 < index.chunkCount) return false

        val missing = index.chunks.indices.filter { !File(cache, index.chunks[it]).isFile }
        val sizes = index.sizes
        // What this download will really pull. With a v2 index that is the sum of the missing
        // blocks' sealed sizes - the same number plannedBytes() put on the card - so the bar and the
        // card speak in one unit and the bar lands on the quoted figure.
        val wireTotal = if (sizes != null) missing.sumOf { sizes[it] }.coerceAtLeast(1L) else 0L
        val quoted = when {
            wireTotal > 0L -> wireTotal
            meta.bytes > 0L -> meta.bytes
            else -> index.dbBytes
        }
        var wireDone = 0L
        fun report() {
            val shown = if (wireTotal > 0L) wireDone
            else if (quoted <= 0L) 0L
            else (quoted * wireDone) / index.chunks.size.toLong().coerceAtLeast(1L)
            onPhase("download", shown.coerceIn(0L, quoted), quoted)
        }
        report()

        var done = 0L
        try {
            java.io.FileOutputStream(out, false).use { sink ->
                for (i in index.chunks.indices) {
                    if (shouldStop()) {
                        out.delete()
                        return false
                    }
                    val hash = index.chunks[i]
                    val cachedFile = File(cache, hash)
                    val plain = if (cachedFile.isFile) {
                        val bytes = cachedFile.readBytes()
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
                        runCatching { cachedFile.writeBytes(opened) }
                        wireDone += sizes?.getOrNull(i) ?: 1L
                        report()
                        opened
                    }
                    sink.write(block)
                    digest.update(block)
                    done += block.size
                }
            }
        } catch (_: Exception) {
            out.delete()
            return false
        }
        if (done != index.dbBytes) {
            out.delete()
            return false
        }
        onPhase("download", quoted, quoted)
        // The cache holds the blocks of the version now on the phone and nothing else, so it costs
        // about one pack of storage and never grows with every update.
        prune(cache, index)
        return true
    }

    /**
     * Fill the block cache from a database that arrived whole, so the next update can use blocks.
     *
     * Called after a successful whole-file install, the retry included. The blocks are cut here by
     * ChunkCdc, not read from the index: the boundaries are the same bytes the build cut, so this
     * works with any index version and with no network at all. The index, when it loads, is used
     * only to prune what this version does not name.
     *
     * Every way out writes its reason to the trace, because a silent zero here is invisible on the
     * phone and shows up three weeks later as "it downloads the whole pack every time".
     */
    fun seed(
        ctx: Context,
        part: DeviceDb.Part,
        meta: DeviceDb.Meta,
        plain: File,
        baseUrl: String = DeviceDb.WORKER_BASE,
    ): Int {
        if (!plain.isFile) {
            PdTrace.note("db.verify", "${part.key} seed skipped: no plain file")
            return 0
        }
        if (meta.dbBytes <= 0L || plain.length() != meta.dbBytes) {
            PdTrace.note(
                "db.verify",
                "${part.key} seed skipped: ${plain.length()} bytes on disk, the version file says ${meta.dbBytes}",
            )
            return 0
        }
        val cache = cacheDir(ctx, part)
        var written = 0
        var already = 0
        try {
            plain.inputStream().use { input ->
                ChunkCdc.blocks(input) { block ->
                    // A block the cache already holds is not written again. That is what makes a
                    // second run cheap: an interrupted seed is finished by re-cutting the file and
                    // skipping everything it already wrote, not by copying 242 MB a second time
                    // (30 Dec 2026 - the seed used to run once and never again).
                    val f = File(cache, sha256(block))
                    if (f.isFile && f.length() == block.size.toLong()) already++
                    else {
                        f.writeBytes(block)
                        written++
                    }
                }
            }
        } catch (e: Exception) {
            PdTrace.note(
                "db.verify",
                "${part.key} seed stopped after $written blocks: ${e.javaClass.simpleName}: ${e.message}",
            )
        }
        val index = loadIndex(baseUrl, part, meta, DeviceDb.pinnedManifestKeys())
        if (index != null) prune(cache, index)
        else PdTrace.note("db.verify", "${part.key} seed kept its own blocks: no usable index for ${meta.version}")
        PdTrace.note("db.verify", "${part.key} seeded $written blocks from the whole file, $already already there")
        return written
    }

    /**
     * True when this phone's cache holds enough of this version's blocks for an update to use them.
     *
     * A pack whose cache is short is the one state that costs a whole-file update, and encryption is
     * what makes that state permanent: once the pack is encrypted its bytes are no longer the bytes
     * the index describes, so nothing can be cut back out of it. So the encryption pass asks this
     * first and leaves a short-seeded pack plaintext for one more launch, where repair() finishes the
     * job from a file that still matches the index (the owner, 30 Dec 2026).
     *
     * No index, or no signed version to name one, answers true: there is nothing to wait for.
     */
    fun covers(ctx: Context, part: DeviceDb.Part, meta: DeviceDb.Meta?): Boolean {
        if (meta == null || meta.dbBytes <= 0L) return true
        val index = loadIndex(DeviceDb.WORKER_BASE, part, meta, DeviceDb.pinnedManifestKeys()) ?: return true
        val cache = cacheDir(ctx, part)
        val held = index.chunks.count { File(cache, it).isFile }
        return held * 2 >= index.chunkCount
    }

    /**
     * Fill a cache that a killed seed left short, while the pack is still plaintext.
     *
     * seed() runs once, right after a whole-file install, on an IO thread with no resumption: closing
     * the app, a read error or a full disk leaves it part-done, and nothing ever looked again - so the
     * next update took the whole file instead of the changed blocks (his 203 MB images update, 30 Dec
     * 2026: the index shared 46 of its 56 blocks with the previous version, so a seeded phone would
     * have pulled about 36 MB).
     *
     * Only a plaintext pack can be cut back into the blocks the build cut, so this runs while the pack
     * is still awaiting encryption and leaves an encrypted one alone, saying so in the trace. It is
     * resumable by construction: it re-cuts the file and writes only the blocks the cache lacks, so a
     * run cut short is finished by the next one.
     */
    fun repair(ctx: Context, part: DeviceDb.Part, meta: DeviceDb.Meta, plain: File): Int {
        if (!plain.isFile) return 0
        if (meta.dbBytes <= 0L || plain.length() != meta.dbBytes) {
            PdTrace.note(
                "db.verify",
                "${part.key} repair skipped: ${plain.length()} bytes on disk, the version file says ${meta.dbBytes}",
            )
            return 0
        }
        val index = loadIndex(DeviceDb.WORKER_BASE, part, meta, DeviceDb.pinnedManifestKeys()) ?: run {
            PdTrace.note("db.verify", "${part.key} repair skipped: no usable index for ${meta.version}")
            return 0
        }
        val cache = cacheDir(ctx, part)
        val held = index.chunks.count { File(cache, it).isFile }
        if (held * 2 >= index.chunkCount) {
            PdTrace.note("db.verify", "${part.key} cache already covers $held of ${index.chunkCount} blocks")
            return 0
        }
        PdTrace.note("db.verify", "${part.key} cache repair: $held of ${index.chunkCount} blocks, seeding from the installed file")
        return seed(ctx, part, meta, plain)
    }

    private fun prune(cache: File, index: Index) {
        runCatching {
            val keep = index.chunks.toHashSet()
            cache.listFiles()?.forEach { f -> if (f.name !in keep) f.delete() }
        }
    }
}
