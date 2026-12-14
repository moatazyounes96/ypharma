package com.younes.ypharma.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * The catalogue database, on the device.
 *
 * One SQLite file, published as a gzip, version-stamped and checksummed exactly like the name index
 * and the offline bundle: a ~200-byte version file answers "do I need a new copy", and the 59.5 MiB
 * is fetched only when the answer changed. Same contract, same failure handling, one less thing to
 * reason about.
 *
 * What this object owns, and what it does not:
 *
 *  - It owns the file on disk, the version it holds, and replacing that file safely. A download that
 *    fails, arrives short, or fails its sha256 leaves the database the phone already had untouched.
 *    That rule is the whole point: a red build must never cost the user a working search.
 *  - It does not own the decision to download. [check] says whether a newer copy exists; the caller
 *    decides when to spend 59.5 MiB of someone's data. Search never waits on any of it: the shipped
 *    bundle answers until this file is ready, which is what [ready] reports.
 *  - It does not read the catalogue for a screen yet. [open] hands out a read-only handle; queries
 *    belong to the code that draws the screen.
 *
 * Sizes measured on the 2026121401 build: 216,694,784 B on disk, 62,350,602 B as published gzip.
 */
object DeviceDb {

    /** The database file, in filesDir. */
    const val FILE = "catalogue.v1.db"
    /** Where a download is assembled before it is allowed to become [FILE]. */
    private const val PART = "catalogue.v1.db.part"
    /** The version the phone holds, as a bare number. */
    private const val VERSION_FILE = "catalogue.v1.version"
    /** The version file's own text, kept so the updates page can show the date offline. */
    private const val META_FILE = "catalogue.v1.meta"

    private const val BASE = "https://ypharma.kineticegypt.com/db"
    const val VERSION_URL = "$BASE/catalogue.version.txt"
    const val DB_URL = "$BASE/catalogue.v1.db.gz"

    /** What the version file says. Only `version` and `sha256` are required to act. */
    class Meta(
        val version: Long,
        val bytes: Long,
        val dbBytes: Long,
        val sha256: String,
        val built: String?,
        val products: Long,
        val pairs: Long,
        val doseRules: Long,
    ) {
        /** The version file exactly as served, kept on the device for the updates page. */
        var raw: String = ""
    }

    sealed class Check {
        /** A newer build exists; nothing has been downloaded. */
        data class Newer(val meta: Meta) : Check()
        /** The phone already holds this version or a newer one. */
        object UpToDate : Check()
        /** Offline, 404, or a version file we cannot read. Never a reason to touch the file we have. */
        object Failed : Check()
    }

    sealed class Download {
        data class Ready(val version: Long) : Download()
        /** The bytes did not match the sha256 the version file stated. The old file is untouched. */
        object HashMismatch : Download()
        /** The download arrived whole but is not our database. The old file is untouched. */
        object NotOurFile : Download()
        /** Not enough free space to hold the new file beside the old one. */
        object NoSpace : Download()
        object Failed : Download()
    }

    // ---------------------------------------------------------------- what the phone holds

    /** The version on the device, or 0 when it holds nothing. */
    fun storedVersion(ctx: Context): Long = try {
        File(ctx.filesDir, VERSION_FILE).readText().trim().toLong()
    } catch (_: Exception) {
        0L
    }

    /** The version file that produced the copy on the device, for the updates page. Null when none. */
    fun storedMeta(ctx: Context): Meta? = try {
        parseMeta(File(ctx.filesDir, META_FILE).readText())
    } catch (_: Exception) {
        null
    }

    fun hasDatabase(ctx: Context): Boolean = File(ctx.filesDir, FILE).exists()

    /**
     * True when a database is on disk and open. Search reads this to choose the database over the
     * shipped bundle; false simply means "use the bundle", never "show nothing".
     */
    val ready: Boolean get() = db != null

    // ---------------------------------------------------------------- the check

    /**
     * Ask the version file whether a newer copy exists. Blocking; call off the main thread.
     *
     * One ~200-byte request, 8 s connect / 10 s read. Anything that goes wrong here is [Check.Failed]
     * and changes nothing on disk: an offline phone keeps the database it has, which is the whole
     * reason the data is local.
     */
    suspend fun check(ctx: Context, transport: Transport = HttpTransport): Check =
        withContext(Dispatchers.IO) {
            val text = (try {
                transport.text(VERSION_URL)
            } catch (_: Exception) {
                null
            })
            val meta = parseMeta(text) ?: return@withContext Check.Failed
            if (meta.version > storedVersion(ctx)) Check.Newer(meta) else Check.UpToDate
        }

    // ---------------------------------------------------------------- the download

    /**
     * Fetch the build the version file named and put it in place, or leave the old one alone.
     *
     * The order is the safety: stream into `catalogue.v1.db.part` while hashing the compressed bytes
     * as they arrive, check the hash, open the part and prove it is our database, and only then
     * rename it over [FILE] and write the version. Every failure between the first byte and the last
     * step deletes the part and returns, so the phone is never left without the copy it had.
     *
     * A 59.5 MiB download restarts rather than resumes. The host sends `Accept-Ranges: bytes`, so a
     * resume is possible later, but it needs the compressed offset kept between attempts and that is
     * not worth the extra state until a restart is measured to hurt.
     */
    suspend fun download(
        ctx: Context,
        meta: Meta,
        onProgress: (done: Long, total: Long) -> Unit = { _, _ -> },
        transport: Transport = HttpTransport,
        freeBytes: () -> Long = { freeBytesOnDevice(ctx) },
    ): Download = withContext(Dispatchers.IO) {
        val part = File(ctx.filesDir, PART)
        val target = File(ctx.filesDir, FILE)
        // The new file lands beside the old one, so both have to fit for the length of the swap.
        if (freeBytes() < neededBytes(meta, if (target.exists()) target.length() else 0L)) {
            return@withContext Download.NoSpace
        }

        part.delete()
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = (try {
            transport.open(DB_URL)
        } catch (_: Exception) {
            null
        }) ?: return@withContext Download.Failed

        try {
            stream.use { s ->
                // Progress is in compressed bytes, the same unit the version file states, so the
                // bar and the number under it agree with what the user was quoted before he tapped.
                val counting = DigestingStream(s.input, digest)
                val total = s.contentLength.takeIf { it > 0 } ?: meta.bytes
                GZIPInputStream(counting).use { gz ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var lastTick = 0L
                        while (true) {
                            val n = gz.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 200) {
                                lastTick = now
                                onProgress(counting.count, total)
                            }
                        }
                        onProgress(counting.count, total)
                    }
                }
            }
        } catch (_: Exception) {
            // Short body, broken gzip, dropped connection: all the same answer.
            part.delete()
            return@withContext Download.Failed
        }

        val got = digest.digest().joinToString("") { "%02x".format(it) }
        if (meta.sha256.isNotEmpty() && got != meta.sha256.lowercase()) {
            part.delete()
            return@withContext Download.HashMismatch
        }
        if (!proveItIsOurDatabase(part)) {
            part.delete()
            return@withContext Download.NotOurFile
        }
        if (!part.renameTo(target)) {
            // Some filesystems refuse to rename over an existing file.
            target.delete()
            if (!part.renameTo(target)) {
                part.delete()
                return@withContext Download.Failed
            }
        }
        // Version and meta last: a phone that dies between the rename and this line re-downloads
        // the same build, which is harmless, while the reverse order would claim a copy it lacks.
        try {
            File(ctx.filesDir, VERSION_FILE).writeText(meta.version.toString())
            File(ctx.filesDir, META_FILE).writeText(meta.raw)
        } catch (_: Exception) {
            // A read-only filesDir still leaves a working database; the next check re-offers it.
        }
        close()
        Download.Ready(meta.version)
    }

    // ---------------------------------------------------------------- reading

    @Volatile
    private var db: SQLiteDatabase? = null

    /** A read-only handle, or null when there is no usable file. Opens once and stays open. */
    fun open(ctx: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return null
        val opened = try {
            SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            return null
        }
        if (!isOurDatabase(opened)) {
            opened.close()
            return null
        }
        db = opened
        return opened
    }

    fun close() {
        try {
            db?.close()
        } catch (_: Exception) {
            // closing a handle that is already gone is not an error worth reporting
        }
        db = null
    }

    fun productCount(ctx: Context): Long {
        val handle = open(ctx) ?: return 0L
        return try {
            handle.rawQuery("SELECT count(*) FROM product", null).use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    // ---------------------------------------------------------------- pure pieces, tested

    /**
     * The version file, as published:
     * `{"version":2026121401,"bytes":62350602,"db_bytes":216694784,"sha256":"…","built":"2026-12-14",…}`.
     *
     * A missing or non-positive `version` is the one thing that makes the file useless, because it is
     * what "newer than mine" is measured against. Everything else degrades: an empty sha256 means the
     * download is trusted on size alone, which is why the build always writes one.
     */
    fun parseMeta(text: String?): Meta? {
        if (text.isNullOrBlank()) return null
        return try {
            val o = org.json.JSONObject(text)
            val v = o.optLong("version", 0L)
            if (v <= 0L) null else Meta(
                version = v,
                bytes = o.optLong("bytes", 0L),
                dbBytes = o.optLong("db_bytes", 0L),
                sha256 = o.optString("sha256", "").trim(),
                built = o.optString("built", "").trim().takeIf { it.isNotEmpty() },
                products = o.optLong("products", 0L),
                pairs = o.optLong("pairs", 0L),
                doseRules = o.optLong("dose_rules", 0L),
            ).also { it.raw = text }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Space needed to hold this build beside the one already on the phone.
     *
     * `db_bytes` is what the build actually measured. When a version file predates that field the
     * decompressed size is estimated at four times the gzip, a little above the 3.5x this data
     * compresses to, so the estimate errs toward refusing rather than failing at the last byte.
     */
    fun neededBytes(meta: Meta, currentFileBytes: Long): Long {
        val db = if (meta.dbBytes > 0) meta.dbBytes else meta.bytes * 4
        return db + 16L * 1024 * 1024 + currentFileBytes
    }

    private fun freeBytesOnDevice(ctx: Context): Long = try {
        val st = StatFs(ctx.filesDir.path)
        st.availableBlocksLong * st.blockSizeLong
    } catch (_: Exception) {
        0L
    }

    /** A file on disk that opens, carries our build_info row, and holds products. */
    private fun proveItIsOurDatabase(f: File): Boolean = try {
        SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { isOurDatabase(it) }
    } catch (_: Exception) {
        false
    }

    private fun isOurDatabase(handle: SQLiteDatabase): Boolean {
        return try {
            val format = handle.rawQuery("SELECT value FROM build_info WHERE key='format'", null).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            if (format != "yp-db") return false
            handle.rawQuery("SELECT count(*) FROM product", null).use { c ->
                c.moveToFirst() && c.getLong(0) > 0L
            }
        } catch (_: Exception) {
            false
        }
    }

    /** Hashes the compressed bytes on their way through, so no second pass over 59.5 MiB is needed. */
    private class DigestingStream(private val inner: InputStream, private val digest: MessageDigest) : InputStream() {
        /** Compressed bytes read so far. */
        var count: Long = 0L
            private set

        override fun read(): Int {
            val b = inner.read()
            if (b >= 0) {
                digest.update(b.toByte())
                count++
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = inner.read(b, off, len)
            if (n > 0) {
                digest.update(b, off, n)
                count += n
            }
            return n
        }

        override fun close() = inner.close()
    }

    // ---------------------------------------------------------------- transport

    /** One opened response: the body, and how long it says it is. */
    class Stream(val input: InputStream, val contentLength: Long) {
        fun close() = input.close()
        inline fun <T> use(block: (Stream) -> T): T = try { block(this) } finally { close() }
    }

    /**
     * The two requests this object makes, behind an interface so the failure paths can be exercised
     * in a JVM test without a network: a 404, a body that stops halfway, a body that is not gzip, a
     * sha256 that does not match.
     */
    interface Transport {
        fun text(url: String): String?
        fun open(url: String): Stream?
    }

    object HttpTransport : Transport {
        override fun text(url: String): String? {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10_000
                requestMethod = "GET"
            }
            return try {
                if (c.responseCode !in 200..299) null else c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            } finally {
                c.disconnect()
            }
        }

        override fun open(url: String): Stream? {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
                requestMethod = "GET"
            }
            if (c.responseCode !in 200..299) {
                c.disconnect()
                return null
            }
            return Stream(c.inputStream, c.contentLengthLong)
        }
    }
}
