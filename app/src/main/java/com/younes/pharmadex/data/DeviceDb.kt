package com.younes.pharmadex.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import android.os.StatFs
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tukaani.xz.XZInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * The catalogue, on the device, as three independent files.
 *
 * He settled it on 14 Dec: three versioned files, each with its own version and its own date, and
 * any one of them can update on its own without the other two coming down again. The first run is
 * the only time they move together, and even there it is sequential: one file fetched, unpacked and
 * put in place before the next one starts, with the bar saying which of the three it is on.
 *
 *   static    catalogue-static.v1.db.xz    products, packs, companies, ATC, forms, routes,
 *                                          ingredients, identifiers, home slides  (20.4 MiB)
 *   changing  catalogue-changing.v1.db.xz  interaction pairs and texts, dose rules, dose
 *                                          profiles, prices                          (1.3 MiB)
 *   leaflet   leaflet.v1.db.gz             one zlib blob per product, both languages (301.5 MiB)
 *
 * Two codecs, deliberately: xz on the two files that compress to a fraction of their size and are
 * small enough that decoding them costs a few seconds, gzip on the leaflet pack because its content
 * is already-compressed images - every codec lands at 91-95% there - so xz would buy 9 MiB and cost
 * half a minute of pure-Java decoding on the biggest file. Gzip needs nothing (java.util.zip); xz
 * needs org.tukaani:xz, 116 KB, pure Java, no native libraries.
 *
 * What this object owns, and what it does not:
 *
 *  - It owns the files on disk, the versions they hold, and replacing a file safely. A download that
 *    fails, arrives short, or fails its sha256 leaves the copy the phone already had untouched. That
 *    rule is the whole point: a red build must never cost the user a working search.
 *  - It does not own the decision to download. [check] says whether a newer copy exists for one file;
 *    the caller decides when to spend the bytes. [syncAll] is the first-run case: all three, in
 *    order, each one finished before the next starts.
 *  - It does not read the catalogue for a screen. [open] hands out a read-only handle per part;
 *    queries belong to the code that draws the screen.
 *
 * Sizes measured on the 2026121401 build, published 14 Dec 2026.
 */
object DeviceDb {

    /**
     * The one source. The packs are served from Cloudflare R2 through the Worker and from nowhere
     * else: the host path that used to be the fallback is gone, by the owner's decision on 16 Dec,
     * so a phone can never end up on a copy of the catalogue that is a day old.
     */
    internal const val WORKER_BASE = "https://cdn.pharmadex.workers.dev"

    /**
     * The publisher's signing key, pinned in the build: only the matching private key can produce a
     * manifest this app accepts. Rotation means a build that pins both ids, then a new id here.
     *
     * 22 Dec 2026: the 2026a private key was lost (the encrypted copy sat in a Drive folder that was
     * trashed and the passphrase was not held by anyone), so packs are signed with 2026b from this
     * build on. 2026a stays pinned below so a pack already published under it still verifies.
     */
    const val MANIFEST_KEY_ID = "pharmadex-db-2026b"
    const val MANIFEST_PUBLIC_KEY_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAECtssVmts1wnK8SLMC3J+Xs/eXsyq1X5T3a3IHNjSzqkqOdVWyzjMrRAKDlWqz4ODZB9QPSLtQEopIuwnoLqubA=="

    /** The retired key: trusted for reading anything signed before the rotation, never for new packs. */
    const val PREVIOUS_MANIFEST_KEY_ID = "pharmadex-db-2026a"
    const val PREVIOUS_MANIFEST_PUBLIC_KEY_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEUAPv9NDzWCGndrdCqWvnkBHtQ2Q+c9ba+/HBjt5LELkE1hiQOyTnwfcQMcfO+WHHFIrDOVqyLsYZKIAcDmJEIg=="

    /**
     * The key that opens a sealed catalogue file. It ships inside the APK on purpose: it stops bulk
     * scraping of the published files and does not protect against someone who unpacks the build.
     */
    const val FILE_KEY_B64 = "lzDk+mRW6P/YDEiP9mNAUkqljX8p9wDUf7a+f8xZim8="

    /** The pinned key as the verifier wants it, or null when this build carries none. */
    fun pinnedManifestKey(): CatalogueManifest.Pinned? =
        if (MANIFEST_PUBLIC_KEY_B64.isEmpty()) null
        else CatalogueManifest.pinnedKey(MANIFEST_KEY_ID, MANIFEST_PUBLIC_KEY_B64)

    /** Every key this build trusts, newest first: the current one, then the retired one. */
    fun pinnedManifestKeys(): List<CatalogueManifest.Pinned> = buildList {
        pinnedManifestKey()?.let { add(it) }
        if (PREVIOUS_MANIFEST_PUBLIC_KEY_B64.isNotEmpty() &&
            PREVIOUS_MANIFEST_KEY_ID != MANIFEST_KEY_ID
        ) {
            runCatching {
                add(CatalogueManifest.pinnedKey(PREVIOUS_MANIFEST_KEY_ID, PREVIOUS_MANIFEST_PUBLIC_KEY_B64))
            }
        }
    }

    fun catalogueFileKey(): ByteArray? =
        if (FILE_KEY_B64.isEmpty()) null else java.util.Base64.getDecoder().decode(FILE_KEY_B64)

    /**
     * The static file's name on disk. Kept because it is what search opens and what the tests write
     * to; the file is now one of three, and [Part.Static] is the authority for its name.
     */
    const val FILE = "catalogue-static.v1.db"

    /**
     * The plaintext copy an interrupted encryption migration leaves beside the real name.
     *
     * migratePlaintextInPlace moves the plaintext file aside, puts the encrypted one in place, and
     * deletes the copy only after the encrypted file has been proved. When the last rename fails the
     * copy is all that is left, and this is the name it is under, so open() can still read it.
     */
    const val PLAIN_BACKUP_SUFFIX = ".plain.bak"

    /**
     * Room the migration needs on top of the file it is copying.
     *
     * The plaintext original is already on disk, so the copy is one more file of the same size, and
     * the swap holds both for a moment. The margin covers the encrypted file being a little larger
     * than the plaintext one plus the journal SQLCipher writes beside it.
     */
    private const val MIGRATION_HEADROOM_BYTES = 16L * 1024L * 1024L

    /**
     * At-rest re-encryption of an installed pack. Off as a background job: the copy now runs on the
     * securing screen in front of the person, so it is never in the background (his decision, 23 Dec 2026).
     */
    private const val AUTO_ENCRYPTION = false

    /**
     * The key every published pack is encrypted with before it is signed (main, 23 Dec 2026).
     *
     * The packs are one file per part for every phone, so the key that opens them cannot be minted on
     * one device. This is the trade the sealed download already makes, in its own words: the key ships
     * inside the build and stops the file being read outside the app, not someone who unpacks the APK.
     * What it buys is the thing that was missing - the pack is encrypted before it is ever downloaded,
     * so no phone runs a 29-second copy to get there.
     */
    private const val PACK_DB_KEY_HEX = "45dcdb8d65ffedab92cae824a64ddc93fbc297889b31728c1207fafff7e75e4d"

    /** Slack above the encrypted copy's own size, for its journal and the filesystem's own blocks. */
    private const val CIPHER_HEADROOM_BYTES = 8L * 1024L * 1024L

    /** The three files, in the order a first run takes them. */
    enum class Part(
        val key: String,
        val labelAr: String,
        val labelEn: String,
        /** The codec the version file states; the version file may override it. */
        val codec: String,
        /** The file on disk once unpacked. */
        val dbName: String,
        /** Where a download is assembled before it is allowed to become [dbName]. */
        val partName: String,
        val versionName: String,
        val metaName: String,
        val optional: Boolean = false,
    ) {
        Static(
            key = "static",
            labelAr = "بيانات الأدوية",
            labelEn = "Medicine data",
            codec = "xz",
            dbName = "catalogue-static.v1.db",
            partName = "catalogue-static.v1.db.part",
            versionName = "catalogue-static.v1.version",
            metaName = "catalogue-static.v1.meta",
            // Optional and unread since 17 Dec 2026: the medicines pack carries product, ingredient,
            // name_index, department, dosage_form and company, so the static file is no longer part of
            // the catalogue. It stays in the enum only so a phone that still holds it can clear it.
            optional = true,
        ),
        Changing(
            key = "changing",
            labelAr = "التفاعلات والجرعات",
            labelEn = "Interactions and doses",
            codec = "xz",
            dbName = "catalogue-changing.v1.db",
            partName = "catalogue-changing.v1.db.part",
            versionName = "catalogue-changing.v1.version",
            metaName = "catalogue-changing.v1.meta",
            // Optional: the interactions and doses packs carry these tables, and this file is only the
            // fallback for a phone that still holds the old single-pack data.
            optional = true,
        ),
        /**
         * The company logos, one row per normalised company key. Optional until the pack is on the
         * worker: a build that shipped it as required would make every phone try to download a file
         * that does not exist yet. It flips to required in the build after the pack is published.
         */
        Logos(
            key = "logos",
            labelAr = "شعارات الشركات",
            labelEn = "Company logos",
            codec = "xz",
            dbName = "logos.v1.db",
            partName = "logos.v1.db.part",
            versionName = "logos.v1.version",
            metaName = "logos.v1.meta",
            optional = true,
        ),
        /**
         * The five per-domain packs that replace Static, Changing and Leaflet. Each is its own file
         * with its own version and signature, so a dose change costs the doses file and nothing else.
         * They stay optional until their Worker routes exist: a build that required them would make
         * every phone ask for a path the host does not serve yet.
         */
        Medicines(
            key = "medicines",
            labelAr = "بيانات الأدوية",
            labelEn = "Medicine data",
            codec = "xz",
            dbName = "medicines.v1.db",
            partName = "medicines.v1.db.part",
            versionName = "medicines.v1.version",
            metaName = "medicines.v1.meta",
            // Required since 17 Dec 2026: this is the catalogue now. A phone without it is not a
            // working app, and it says so rather than reading an older copy.
            optional = false,
        ),
        Leaflets(
            key = "leaflets",
            labelAr = "نشرات الأدوية",
            labelEn = "Leaflet text",
            codec = "gzip",
            dbName = "leaflets.v1.db",
            partName = "leaflets.v1.db.part",
            versionName = "leaflets.v1.version",
            metaName = "leaflets.v1.meta",
            optional = true,
        ),
        Interactions(
            key = "interactions",
            labelAr = "التداخلات الدوائية",
            labelEn = "Interactions",
            codec = "xz",
            dbName = "interactions.v1.db",
            partName = "interactions.v1.db.part",
            versionName = "interactions.v1.version",
            metaName = "interactions.v1.meta",
            optional = true,
        ),
        Doses(
            key = "doses",
            labelAr = "الجرعات",
            labelEn = "Dose rules",
            codec = "xz",
            dbName = "doses.v1.db",
            partName = "doses.v1.db.part",
            versionName = "doses.v1.version",
            metaName = "doses.v1.meta",
            optional = true,
        ),
        Prices(
            key = "prices",
            labelAr = "الأسعار",
            labelEn = "Prices",
            codec = "xz",
            dbName = "prices.v1.db",
            partName = "prices.v1.db.part",
            versionName = "prices.v1.version",
            metaName = "prices.v1.meta",
            optional = true,
        ),
        Leaflet(
            key = "leaflet",
            labelAr = "نشرات الأدوية",
            labelEn = "Leaflet text",
            codec = "gzip",
            dbName = "leaflet.v1.db",
            partName = "leaflet.v1.db.part",
            versionName = "leaflet.v1.version",
            metaName = "leaflet.v1.meta",
            optional = true,
        ),
        /**
         * The Egyptian legal classification (جداول المخدرات), one row per PD-MED code. Optional and
         * small (about 7 KB sealed): a product the sheet does not classify draws nothing at all, so
         * a phone without this pack simply shows no strip and no box.
         */
        Classification(
            key = "classification",
            labelAr = "التصنيف القانوني",
            labelEn = "Legal classification",
            codec = "xz",
            dbName = "classification.v1.db",
            partName = "classification.v1.db.part",
            versionName = "classification.v1.version",
            metaName = "classification.v1.meta",
            optional = true,
        );

        /** The version file, on the only host that serves the packs. */
        val versionUrl: String get() = "$WORKER_BASE/${key}.version.txt"

        /** The URL of the file itself, as the version file names it. */
        fun urlFor(file: String): String = "$WORKER_BASE/$file"

        /**
         * The same URL with a buster appended. Nothing between the phone and the worker is ours to
         * trust: a carrier proxy, a corporate cache or Cloudflare itself can answer a manifest that
         * has already been replaced, and a manifest that names the previous file is exactly how a
         * download ends in a hash mismatch that looks like a corrupted file (19 Dec).
         */
        fun busted(url: String, tag: String): String =
            url + (if (url.contains('?')) "&" else "?") + "v=" + tag
    }

    /** What a version file says. Only `version` and `sha256` are required to act. */
    class Meta(
        val version: Long,
        val bytes: Long,
        val dbBytes: Long,
        val sha256: String,
        val built: String?,
        /** The file this version describes. Older version files left it out. */
        val file: String? = null,
        /** "xz" or "gzip". Older version files left it out. */
        val codec: String? = null,
        val products: Long = 0L,
        val pairs: Long = 0L,
        val doseRules: Long = 0L,
        val dbSha256: String = "",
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
        /** The user stopped it. The part file is deleted; any installed copy is untouched. */
        object Cancelled : Download()

        /**
         * The file did not prove it is ours: a signature that does not verify, an unknown key, an
         * algorithm this build cannot check, or a version older than the installed one. Nothing is
         * downloaded and nothing on the phone changes.
         */
        class Rejected(val verdict: CatalogueManifest.Verdict) : Download()
        object Failed : Download()
    }

    /** One file's outcome in a first run: what the check said, and what the download did. */
    class PartResult(val part: Part, val check: Check, val download: Download?)

    // ---------------------------------------------------------------- what the phone holds

    /** The version on the device for one file, or 0 when it holds nothing. */
    fun storedVersion(ctx: Context, part: Part): Long {
        val fromFile = try {
            File(ctx.filesDir, part.versionName).readText().trim().toLong()
        } catch (_: Exception) {
            0L
        }
        if (fromFile > 0L) return fromFile
        return if (hasDatabase(ctx, part)) readBuildInfo(ctx, part)?.version ?: 0L else 0L
    }

    /** The version file that produced the copy on the device, for the updates page. Null when none. */
    fun storedMeta(ctx: Context, part: Part): Meta? {
        val fromFile = try {
            parseMeta(File(ctx.filesDir, part.metaName).readText())
        } catch (_: Exception) {
            null
        }
        if (fromFile != null) return fromFile
        if (!hasDatabase(ctx, part)) return null
        readBuildInfo(ctx, part)?.let { return it }
        val v = storedVersion(ctx, part)
        return if (v > 0L) {
            Meta(
                version = v,
                bytes = 0L,
                dbBytes = File(ctx.filesDir, part.dbName).length(),
                sha256 = "",
                built = null,
            )
        } else null
    }

    /**
     * Reads version and build metadata embedded inside the SQLite file's `build_info` table as a
     * fallback when the sidecar `.version` / `.meta` files are missing.
     */
    fun readBuildInfo(ctx: Context, part: Part): Meta? {
        val handle = open(ctx, part) ?: return null
        return try {
            val map = HashMap<String, String>()
            handle.rawQuery("SELECT key, value FROM build_info", null).use { c ->
                while (c.moveToNext()) {
                    val k = c.getString(0) ?: continue
                    val v = c.getString(1) ?: ""
                    map[k] = v
                }
            }
            val version = map["version"]?.trim()?.toLongOrNull()?.takeIf { it > 0L } ?: return null
            val built = map["built_at"]?.trim()?.takeIf { it.isNotEmpty() }
                ?: map["built"]?.trim()?.takeIf { it.isNotEmpty() }
            val f = File(ctx.filesDir, part.dbName)
            Meta(
                version = version,
                bytes = 0L,
                dbBytes = if (f.exists()) f.length() else 0L,
                sha256 = "",
                built = built,
                products = map["products"]?.trim()?.toLongOrNull() ?: 0L,
                pairs = map["pairs"]?.trim()?.toLongOrNull() ?: 0L,
                doseRules = map["dose_rules"]?.trim()?.toLongOrNull() ?: 0L,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun hasDatabase(ctx: Context, part: Part): Boolean {
        val f = File(ctx.filesDir, part.dbName)
        if (f.isFile && f.length() > 0L) return true
        // The copy a failed migration leaves behind counts: open() reads it, so the startup gate
        // must not send the user to a download he does not need.
        val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
        return backup.isFile && backup.length() > 0L
    }

    /**
     * Startup gate: returns true only when the core catalogue database ([Part.Static]) exists on
     * disk, is non-empty, opens as a valid SQLite database, and passes our schema/row check.
     * Call off the main thread.
     */
    /** Returns every required (non-optional) database part that is missing or cannot be opened. */
    fun missingCoreParts(ctx: Context): List<Part> =
        Part.values().filter { !it.optional && (!hasDatabase(ctx, it) || open(ctx, it) == null) }

    /** True only when ALL required core databases (Static + Changing) are present and readable. */
    fun isCoreDatabaseReady(ctx: Context): Boolean = missingCoreParts(ctx).isEmpty()

    /** The version the phone holds, or 0, for the file the search screen reads. */
    fun storedVersion(ctx: Context): Long = storedVersion(ctx, Part.Medicines)

    /** True when the static file is on disk and open. Search reads this to choose it over the bundle. */
    val ready: Boolean get() = openDbs[Part.Medicines]?.isOpen == true

    // ---------------------------------------------------------------- the check

    /**
     * Ask one file's version file whether a newer copy exists. Blocking; call off the main thread.
     *
     * One ~300-byte request per file, 8 s connect / 10 s read. Anything that goes wrong here is
     * [Check.Failed] and changes nothing on disk: an offline phone keeps the files it has, which is
     * the whole reason the data is local. One file failing its check says nothing about the others.
     */
    suspend fun check(
        ctx: Context,
        part: Part,
        transport: Transport = HttpTransport,
        sealed: Boolean = MANIFEST_PUBLIC_KEY_B64.isNotEmpty(),
    ): Check =
        withContext(Dispatchers.IO) {
            val text = try {
                transport.text(part.busted(part.versionUrl, System.currentTimeMillis().toString()))
            } catch (_: Exception) {
                null
            }
            val meta = parseMeta(text) ?: return@withContext Check.Failed
            // A cleared cache, a killed install or a restore can leave the database on the phone
            // with the little version file beside it gone. Reading that as version zero offered
            // 20 MB the phone already had (his report, 15 Dec), so a database that is there with
            // no version file reads as up to date: the phone already holds a copy it can search.
            if (!hasDatabase(ctx, part)) Check.Newer(meta)
            else if (storedVersion(ctx, part) == 0L) Check.UpToDate
            else if (meta.version > storedVersion(ctx, part)) Check.Newer(meta)
            else Check.UpToDate
        }

    // ---------------------------------------------------------------- the download

    /**
     * Fetch one file and put it in place, or leave the copy already there alone.
     *
     * The order is the safety: stream into `<file>.part` while hashing the compressed bytes as they
     * arrive, check the hash, open the part and prove it is our database, and only then rename it
     * over the real name and write the version. Every failure between the first byte and the last
     * step deletes the part and returns, so the phone is never left without the copy it had.
     */
    suspend fun download(
        ctx: Context,
        part: Part,
        meta: Meta,
        onProgress: (done: Long, total: Long) -> Unit = { _, _ -> },
        transport: Transport = HttpTransport,
        freeBytes: () -> Long = { freeBytesOnDevice(ctx) },
        shouldStop: () -> Boolean = { false },
        /** The version file as served, when the caller has it: the publisher's signature is checked. */
        manifest: String? = null,
        /** The key this build pins. Null when the build carries none, which is the case until the
         *  owner's key exists: then the signature is not checked and the sha256 is the only guard. */
        pinned: CatalogueManifest.Pinned? = null,
        /** The key that opens a sealed (compressed-then-encrypted) file. Null for the plain names. */
        fileKey: ByteArray? = null,
        /**
         * What the download is doing once the bytes have all arrived. The screen sat at 100% with a
         * spinner through the sha256, the unseal and a ~196 MB decompression, then a SQLCipher copy,
         * and none of it reported anything (his report, 16 Dec). Phase is "unpack" with the plain
         * bytes written so far, "secure" with no count, and "done" at the end.
         */
        onPhase: (phase: String, done: Long, total: Long) -> Unit = { _, _, _ -> },
        /** Internal: false on the one clean retry that follows a resumed file that would not verify. */
        allowFreshRetry: Boolean = true,
    ): Download = withContext(Dispatchers.IO) {
        // The signature is checked before anything is fetched: a file we cannot prove is ours is not
        // worth a single byte of the user's data, and refusing here means a tampered version file
        // cannot even start a download.
        if (manifest != null && pinned != null) {
            var verdict = CatalogueManifest.verify(manifest, pinned, storedVersion(ctx, part))
            if (verdict == CatalogueManifest.Verdict.UnknownKey) {
                // A pack signed with the retired key: this build still reads what was published before
                // the rotation, and the current key is always tried first.
                for (alt in pinnedManifestKeys().filter { it.keyId != pinned.keyId }) {
                    verdict = CatalogueManifest.verify(manifest, alt, storedVersion(ctx, part))
                    if (verdict == CatalogueManifest.Verdict.Trusted) break
                }
            }
            if (verdict != CatalogueManifest.Verdict.Trusted) return@withContext Download.Rejected(verdict)
        }
        val partFile = File(ctx.filesDir, part.partName)
        // Which build the bytes in the .part belong to. A resume that appends to the head of a file
        // that has since been replaced produces a digest over two different files, and that reads as
        // a corrupted download even though nothing was corrupted (his report, 19 Dec: the doses file
        // was republished under a download that was already part-way, and the card said "file
        // integrity check failed"). The name is small and only meaningful while the .part exists.
        val partShaFile = File(ctx.filesDir, part.partName + ".part.sha")
        if (!partFile.isFile) partShaFile.delete()
        val target = File(ctx.filesDir, part.dbName)
        val codec = (meta.codec ?: part.codec).lowercase()
        // The version file names the file it describes; when it does not, the name is the part's own
        // database name plus the codec's extension, which is how the build has always named them.
        val file = meta.file?.takeIf { it.isNotBlank() } ?: (part.dbName + "." + codec)
        val sealed = CatalogueSealing.isSealed(file)
        // Stage timings, reported once per install (see the db_perf line at the end).
        var tShaMs = 0L
        var tUnpackMs = 0L
        var tSecureMs = 0L
        // One query per build, never the bare name: a cached body from an older build under the same
        // path is the other half of the mismatch above, and the manifest version is what identifies
        // the bytes this download expects.
        val urls = listOf(part.busted(part.urlFor(file), meta.version.toString()))
        // The new file lands beside the old one, so both have to fit for the length of the swap.
        if (freeBytes() < neededBytes(meta, if (target.exists()) target.length() else 0L)) {
            return@withContext Download.NoSpace
        }

        // A paused download, or one the network cut, keeps the bytes it reached. The next attempt
        // asks for the rest with a Range request, appends to the same .part, and rebuilds the digest
        // over what is already on disk, so the final sha256 still covers the whole file and a resumed
        // file is never trusted on its own. A .part that is empty, longer than the manifest states,
        // or that the server will not range is discarded and fetched from zero.
        var resumedFrom = 0L
        if (partFile.isFile) {
            val have = partFile.length()
            val belongs = meta.sha256.isEmpty() || !partShaFile.isFile ||
                runCatching { partShaFile.readText().trim() }.getOrNull() == meta.sha256.lowercase()
            if (have > 0L && belongs && (meta.bytes <= 0L || have < meta.bytes)) {
                resumedFrom = have
            } else {
                partFile.delete()
                partShaFile.delete()
            }
        }
        if (meta.sha256.isNotEmpty()) runCatching { partShaFile.writeText(meta.sha256.lowercase()) }
        val digest = MessageDigest.getInstance("SHA-256")
        if (resumedFrom > 0L) {
            try {
                partFile.inputStream().use { s ->
                    val b = ByteArray(64 * 1024)
                    while (true) {
                        val n = s.read(b)
                        if (n < 0) break
                        digest.update(b, 0, n)
                    }
                }
            } catch (_: Exception) {
                resumedFrom = 0L
                partFile.delete()
                digest.reset()
            }
        }
        var opened: Stream? = null
        if (resumedFrom > 0L) {
            for (candidate in urls) {
                opened = try {
                    transport.openRange(candidate, resumedFrom)
                } catch (_: Exception) {
                    null
                }
                if (opened != null) break
            }
            if (opened == null) {
                // No range support on the other end: start the file again rather than append to it.
                resumedFrom = 0L
                partFile.delete()
                digest.reset()
            }
        }
        if (opened == null) {
            for (candidate in urls) {
                opened = try {
                    transport.open(candidate)
                } catch (_: Exception) {
                    null
                }
                if (opened != null) break
            }
        }
        val stream = opened ?: return@withContext Download.Failed

        try {
            stream.use { s ->
                // A tap on stop must land even while the read is blocked waiting for the next
                // chunk: the loop only checks between chunks, and a server that keeps the body
                // open after the last byte leaves that check unreachable. His session on 20 Dec
                // 2026 showed exactly that on the Dose and Prices packs - 100% on the bar, both
                // "Verify: pending" and "Encrypt: pending", and a stop button that did nothing for
                // over seventeen minutes. Closing the stream from here turns the blocked read into
                // an exception the loop already treats as the end of the file.
                val watch = java.util.concurrent.atomic.AtomicBoolean(true)
                val watchdog = Thread {
                    while (watch.get()) {
                        if (shouldStop()) {
                            runCatching { s.close() }
                            return@Thread
                        }
                        try {
                            Thread.sleep(200)
                        } catch (_: InterruptedException) {
                            return@Thread
                        }
                    }
                }
                watchdog.isDaemon = true
                watchdog.start()
                // Progress is in compressed bytes, the same unit the version file states, so the
                // bar and the number under it agree with what the user was quoted before he tapped.
                // The digest is over the bytes as they arrive, which is exactly what the manifest
                // signs: the ciphertext. The bytes are written exactly as they arrive, and only the
                // digest reads them.
                // Opening the sealed stream here would make a changed byte fail the cipher's tag
                // before the hash was ever compared, which reported a tampered file as a dropped
                // connection. Hash first, then open what the manifest proved.
                val counting = DigestingStream(s.input, digest)
                // The bar is the whole file, not the rest of it: a resumed stream states only what is
                // left, so the full size comes from the manifest and the resumed bytes are added in.
                val total = meta.bytes.takeIf { it > 0L }
                    ?: (resumedFrom + (s.contentLength.takeIf { it > 0L } ?: 0L))
                java.io.FileOutputStream(partFile, resumedFrom > 0L).use { out ->
                    val buf = ByteArray(64 * 1024)
                    var lastTick = 0L
                    while (true) {
                        // Stopping is checked between chunks, so a tap on stop ends the file
                        // within one read rather than at the end of 300 MiB.
                        if (shouldStop()) {
                            // An explicit stop is the user choosing to stop, so the bytes go and the
                            // space comes back with them. A dropped connection or a body short of the
                            // stated length is a failure instead, and that one keeps the .part so the
                            // next attempt resumes (see the catch below and the length check after).
                            out.flush()
                            out.close()
                            partFile.delete()
                            return@withContext Download.Cancelled
                        }
                        val n = counting.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        // The version file states the exact size, so reaching it ends the download
                        // even if the other end never closes the body. Without this the bar sat at
                        // 100% for as long as the connection stayed open.
                        if (meta.bytes > 0L && resumedFrom + counting.count >= meta.bytes) break
                        val now = System.currentTimeMillis()
                        if (now - lastTick > 200) {
                            lastTick = now
                            onProgress(resumedFrom + counting.count, total)
                        }
                    }
                    onProgress(resumedFrom + counting.count, total)
                }
                watch.set(false)
                watchdog.interrupt()
            }
        } catch (_: Exception) {
            // A stop that closed the stream mid-read is the user stopping, not a failure.
            if (shouldStop()) {
                runCatching { partFile.delete() }
                runCatching { partShaFile.delete() }
                return@withContext Download.Cancelled
            }
            // Short body, broken stream, dropped connection: all the same answer, and the bytes
            // already received stay on disk so the next attempt continues from them.
            return@withContext Download.Failed
        }

        // A body that stopped halfway is a dropped connection, not a tampered file: it is short
        // of the length the version file states, and calling that a hash mismatch would report a
        // network fault as an attack. Only a body of the full stated length whose digest differs
        // is a mismatch.
        val tVerify0 = System.currentTimeMillis()
        if (meta.bytes > 0 && partFile.length() < meta.bytes) {
            // Short of the stated length: keep what arrived and resume next time.
            return@withContext Download.Failed
        }
        tShaMs = System.currentTimeMillis() - tVerify0
        // The download is over; say so before the hash and the unpack, so the card shows a stage
        // instead of two pending chips while the file is proved and opened.
        onPhase("unpack", 0L, meta.dbBytes)
        val got = digest.digest().joinToString("") { "%02x".format(it) }
        if (meta.sha256.isNotEmpty() && got != meta.sha256.lowercase()) {
            partFile.delete()
            partShaFile.delete()
            // Bytes carried over from an older build can only be settled by fetching the file whole.
            // One clean retry does that quietly; a second mismatch means the served file really is
            // not the one the manifest names, and that is worth telling the user about.
            if (resumedFrom > 0L && allowFreshRetry) {
                return@withContext download(
                    ctx = ctx, part = part, meta = meta, onProgress = onProgress,
                    transport = transport, freeBytes = freeBytes, shouldStop = shouldStop,
                    manifest = manifest, pinned = pinned, fileKey = fileKey, onPhase = onPhase,
                    allowFreshRetry = false,
                )
            }
            return@withContext Download.HashMismatch
        }
        android.util.Log.i("PdDbPhase", "${part.key}: sha256 ${System.currentTimeMillis() - tVerify0}ms")
        PdTrace.note("db.verify", "${part.key} hash ok in ${System.currentTimeMillis() - tVerify0}ms bytes=${partFile.length()}")
        // The ciphertext is proven; now open it. A wrong key, a broken xz stream or a short
        // plaintext all end here with nothing swapped in.
        val plain = File(ctx.filesDir, part.partName + ".plain")
        plain.delete()
        val dbDigest = MessageDigest.getInstance("SHA-256")
        try {
            val raw = partFile.inputStream()
            val opened = if (sealed && fileKey != null) {
                CatalogueSealing.open(raw, fileKey)
            } else {
                raw
            }
            val tUnpack0 = System.currentTimeMillis()
            PdTrace.note("db.verify", "${part.key} unseal start sealed=$sealed key=${fileKey != null} bytes=${partFile.length()}")
            val plainTotal = meta.dbBytes.takeIf { it > 0L } ?: 0L
            var plainDone = 0L
            var lastPhaseTick = 0L
            unpackStream(opened).use { body ->
                plain.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = body.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        dbDigest.update(buf, 0, n)
                        plainDone += n
                        // The unpack is the longest stage on a phone: a 196 MB database out of an xz
                        // stream, a hundred seconds and more. It checked nothing, so a stop during it
                        // did nothing and the first-run screen sat at 100% with no way out (his QA,
                        // 21 Dec 2026). The ciphertext is already proved, so stopping here keeps it
                        // and a retry starts at the unpack instead of the network.
                        if (shouldStop()) {
                            plain.delete()
                            return@withContext Download.Cancelled
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastPhaseTick > 200) {
                            lastPhaseTick = now
                            onPhase("unpack", plainDone, plainTotal)
                        }
                    }
                }
            }
            onPhase("unpack", plainDone, plainTotal)
            PdTrace.note("db.verify", "${part.key} unpack done ${plainDone}B in ${System.currentTimeMillis() - tUnpack0}ms")
            tUnpackMs = System.currentTimeMillis() - tUnpack0
            android.util.Log.i("PdDbPhase", "${part.key}: unpack ${plainDone}B in ${tUnpackMs}ms")
        } catch (_: Exception) {
            // The ciphertext is already proved against the manifest, so a failure while opening it
            // keeps the .part: the next attempt resumes at the unpack instead of pulling the whole
            // file over the user's data again. Only the half-written plaintext goes.
            plain.delete()
            return@withContext Download.Failed
        }
        // The sealed pack stays on disk until the copy on the phone is settled: a rekey that fails
        // can then be redone from the same bytes instead of a second download over the user's data.
        val gotDbSha = dbDigest.digest().joinToString("") { "%02x".format(it) }
        if (meta.dbSha256.isNotEmpty() && gotDbSha != meta.dbSha256.lowercase()) {
            plain.delete()
            partFile.delete()
            return@withContext Download.HashMismatch
        }
        PdTrace.note("db.verify", "${part.key} db sha ok ${gotDbSha.take(12)}")
        if (!provePlainIsOurDatabase(plain, part)) {
            plain.delete()
            partFile.delete()
            PdTrace.note("db.verify", "${part.key} not our database")
            return@withContext Download.NotOurFile
        }
        PdTrace.note("db.verify", "${part.key} proved, installing")
        // Encrypt at rest with SQLCipher (device-unique Keystore-wrapped key) on Android devices.
        // The export is a storage-format change, not part of the download: a phone that cannot make
        // the encrypted copy keeps the plain database and still gets the new version. Failing the
        // whole download here is what made 1.0.1270 answer "Failed" on all three files after the
        // bytes had already arrived. The reason is written beside the database and the updates page
        // says the copy is stored without encryption, so this is never silent.
        var staged = plain
        var tSecure0 = 0L
        // Which way the copy was secured, and the note beside it when it was not: reported with the
        // stage timings after the install.
        var route = "none"
        var note: String? = null
        // Free space and the bytes an encrypted copy needs, kept for the perf line and for the
        // report: the owner asked for the numbers on the server, not only in logcat (main, 19 Dec).
        var freeAtSecure = -1L
        var needAtSecure = -1L
        var cipherPass: String? = null
        if (isSqlCipherAvailable()) {
            tSecure0 = System.currentTimeMillis()
            cipherPass = getOrCreateDbPassphrase(ctx)
            val encBytes = plain.length()
            val freeNow = freeBytes()
            freeAtSecure = freeNow
            needAtSecure = encBytes + CIPHER_HEADROOM_BYTES
            // The encrypted copy is part of the install again, as it was in 1.0.65 - the pack is not
            // installed until it is encrypted and the copy is proved. What changed is where it runs:
            // here, with byte progress on the card, instead of inside open() where it held the
            // database lock for 29 seconds and every search behind it timed out (his trace, 22 Dec
            // 2026). A phone without the room keeps the plaintext, says why, and the securing screen
            // picks it up on a later launch.
            if (cipherPass == null) note = "no_passphrase"
            else if (freeNow < needAtSecure) note = "no_space_for_cipher:$freeNow"
            PdTrace.note(
                "db.secure",
                "${part.key} install will secure bytes=$encBytes free=$freeNow need=$needAtSecure",
            )
        }
        if (tSecure0 > 0L) {
            tSecureMs = System.currentTimeMillis() - tSecure0
            android.util.Log.i("PdDbPhase", "${part.key}: secure ${tSecureMs}ms")
        }
        if (!staged.renameTo(target)) {
            // Some filesystems refuse to rename over an existing file. Never delete the installed
            // copy to make room for the new one - that was this branch's old shape, and a failed
            // rename then left the phone with nothing at all. Move the old file aside, put the new
            // one in place, and only then drop the old one; if the swap fails, put the old file back.
            val backup = File(ctx.filesDir, part.dbName + ".old")
            backup.delete()
            if (!target.renameTo(backup)) {
                staged.delete()
                return@withContext Download.Failed
            }
            if (!staged.renameTo(target)) {
                backup.renameTo(target)
                staged.delete()
                return@withContext Download.Failed
            }
            backup.delete()
        }
        // The pack has done its job: the copy on the phone is settled, so its bytes go now.
        partFile.delete()
        // Version and meta are written before the copy starts, not after it ends (work order item 7,
        // 23 Dec 2026). The new file is already in place at this point, so recording its version is
        // true, and a phone that dies during the encryption now keeps the version it installed
        // instead of re-downloading the same 57 MB - while a file that never made it into place
        // never reaches this line at all, so nothing is claimed that is not there.
        try {
            File(ctx.filesDir, part.versionName).writeText(meta.version.toString())
            File(ctx.filesDir, part.metaName).writeText(meta.raw)
        } catch (_: Exception) {
            // A read-only filesDir still leaves a working database; the next check re-offers it.
        }
        if (cipherPass != null && note == null) {
            val encBytes = target.length()
            onPhase("secure", 0L, encBytes)
            val reason = encryptInstalledWithProgress(ctx, part, cipherPass, onPhase)
            if (reason == null) {
                route = "in_place"
                notePlainAtRest(ctx, part, null)
                onPhase("secure", encBytes, encBytes)
                PdTrace.note("db.secure", "${part.key} installed encrypted ${target.length()}B")
            } else {
                note = reason
                notePlainAtRest(ctx, part, reason)
                PdTrace.note("db.secure", "${part.key} installed plaintext: $reason")
            }
        } else if (note != null) {
            notePlainAtRest(ctx, part, note)
        }
        close(part)
        PdTrace.note("db.verify", "${part.key} installed v${meta.version} ${target.length()}B")
        if (part == Part.Static) OfflineBundle.reset()
        // A pack that just landed must be the one the screens read from now on: the classification
        // store keeps its own map for the life of the process, so the install is what clears it. The
        // medicines pack carries the classification tables now, so it clears the same map.
        if (part == Part.Medicines || part == Part.Classification) LegalClassStore.invalidate()
        // One line per install, with the time each stage took and which way the copy was encrypted.
        // The stage times were only in logcat, which is not readable from here, so every question
        // about how long an install takes on a real phone was answered by guessing (main, 19 Dec).
        try {
            com.younes.pharmadex.ErrorReporter.enqueue(
                ctx,
                "updates",
                "db_perf",
                part.key + " bytes=" + target.length() +
                    " sha=" + tShaMs + "ms" +
                    " unpack=" + tUnpackMs + "ms" +
                    " secure=" + tSecureMs + "ms" +
                    " route=" + route +
                    " encrypted=" + (note == null) +
                    " free=" + freeAtSecure +
                    " need=" + needAtSecure +
                    (note?.let { " note=" + it } ?: ""),
                "auto-perf",
            )
        } catch (_: Throwable) {
        }
        Download.Ready(meta.version)
    }

    /**
     * The first run: all three files, in order, one at a time.
     *
     * Each file is checked, fetched and unpacked before the next one starts, and [onPart] says which
     * of the three is running so the bar can name it. A file that fails does not stop the others -
     * they are independent, and two good files plus one missing is a working search, not a broken
     * one. The results come back in the order the files were taken.
     */
    suspend fun syncAll(
        ctx: Context,
        parts: List<Part> = LIVE_PARTS,
        onPart: (index: Int, total: Int, part: Part) -> Unit = { _, _, _ -> },
        onProgress: (part: Part, done: Long, total: Long) -> Unit = { _, _, _ -> },
        onPhase: (part: Part, phase: String, done: Long, total: Long) -> Unit = { _, _, _, _ -> },
        transport: Transport = HttpTransport,
        freeBytes: (Part) -> Long = { freeBytesOnDevice(ctx) },
        onResult: (PartResult) -> Unit = {},
        shouldStop: () -> Boolean = { false },
        manifestOf: (Part) -> String? = { null },
        pinned: CatalogueManifest.Pinned? = null,
        fileKey: ByteArray? = null,
    ): List<PartResult> {
        val out = ArrayList<PartResult>(parts.size)
        for ((i, part) in parts.withIndex()) {
            // A stopped run does not start the files after the one that was cancelled: they were
            // never offered on their own, so starting them now would be a download nobody asked for.
            if (shouldStop()) break
            onPart(i + 1, parts.size, part)
            val check = check(ctx, part, transport)
            val done = if (check is Check.Newer) {
                // One more attempt on a failure the network caused, without asking the user to tap
                // again: a body that stopped halfway keeps its bytes in the .part file, so the second
                // attempt continues from where the first stopped instead of starting the file over.
                // A refusal (no space, a bad hash, a signature that does not verify, the user's stop)
                // is never retried - those are answers, not accidents.
                var attempt = 0
                var outcome: Download? = null
                while (attempt < 2) {
                    outcome = download(
                        ctx = ctx,
                        part = part,
                        meta = check.meta,
                        onProgress = { doneBytes, total -> onProgress(part, doneBytes, total) },
                        onPhase = { phase, doneBytes, total -> onPhase(part, phase, doneBytes, total) },
                        transport = transport,
                        freeBytes = { freeBytes(part) },
                        shouldStop = shouldStop,
                        manifest = manifestOf(part) ?: (check as? Check.Newer)?.meta?.raw,
                        pinned = pinned ?: pinnedManifestKey(),
                        fileKey = fileKey ?: catalogueFileKey(),
                    )
                    if (outcome !is Download.Failed || shouldStop()) break
                    attempt++
                    kotlinx.coroutines.delay(1200L)
                    android.util.Log.w("PdPackRead", part.key + ": download failed, retrying once with the bytes already on disk")
                }
                outcome
            } else {
                null
            }
            val result = PartResult(part, check, done)
            out.add(result)
            onResult(result)
        }
        return out
    }

    /** The one file that has not arrived yet, if the phone is missing exactly one. */
    fun firstMissing(ctx: Context): Part? = LIVE_PARTS.firstOrNull { !hasDatabase(ctx, it) }

    // ---------------------------------------------------------------- one file, unqualified
    //
    // Search and the updates card still speak in one file, and since 17 Dec 2026 that file is the
    // medicines pack: it carries product, ingredient, name_index, department, dosage_form and
    // company, and the old static file is optional and unread. Every helper below answers for
    // [Part.Medicines], so a caller that has not been moved to [Part] yet keeps compiling and keeps
    // working, and cannot silently read the retired file.

    fun storedMeta(ctx: Context): Meta? = storedMeta(ctx, Part.Medicines)

    fun hasDatabase(ctx: Context): Boolean = hasDatabase(ctx, Part.Medicines)

    suspend fun check(ctx: Context, transport: Transport = HttpTransport): Check =
        check(ctx, Part.Medicines, transport)

    suspend fun download(
        ctx: Context,
        meta: Meta,
        onProgress: (done: Long, total: Long) -> Unit = { _, _ -> },
        transport: Transport = HttpTransport,
        freeBytes: () -> Long = { freeBytesOnDevice(ctx) },
    ): Download = download(ctx, Part.Medicines, meta, onProgress, transport, freeBytes)

    /**
     * The decompressor, chosen by the file's own first bytes rather than by what a version file
     * claims. A .xz stream opens FD 37 7A 58 5A 00 and a gzip stream opens 1F 8B; six bytes decide
     * it. The version file still names the codec, and it is still what the build writes, but a
     * download must not fail because that field is missing from an older file or wrong in a new one
     * - the bytes are the truth, and the hash is checked against them either way.
     */
    private fun unpackStream(input: InputStream): InputStream {
        val pb = java.io.PushbackInputStream(input, 8)
        val head = ByteArray(6)
        // A sealed or decrypted stream can hand back fewer than six bytes on its first read, and
        // deciding on a short read is how a real pack gets classified as neither codec and copied
        // through untouched. Fill the window first; only EOF ends it early.
        var n = 0
        while (n < 6) {
            val got = pb.read(head, n, 6 - n)
            if (got < 0) break
            n += got
        }
        if (n > 0) pb.unread(head, 0, n)
        val xz = n >= 6 &&
            head[0] == 0xFD.toByte() && head[1] == 0x37.toByte() && head[2] == 0x7A.toByte() &&
            head[3] == 0x58.toByte() && head[4] == 0x5A.toByte() && head[5] == 0x00.toByte()
        val gzip = n >= 2 && head[0] == 0x1F.toByte() && head[1] == 0x8B.toByte()
        // Neither: the file is the database itself, with no compression layer at all. The medicines
        // pack is encrypted before it is sealed (23 Dec 2026), and ciphertext does not compress - an
        // xz layer over it would cost a 296 MB decode on the phone and save nothing. So the sealed
        // file is written straight through, which is also the cheapest install this app can do: one
        // copy, one hash, one rename. The hash still decides whether the bytes are right.
        return when {
            xz -> XZInputStream(pb)
            gzip -> GZIPInputStream(pb)
            else -> pb
        }
    }

    // ---------------------------------------------------------------- reading & SQLCipher at rest

    /**
     * Read-only database handle wrapping SQLCipher on real Android devices and falling back to
     * platform SQLite only when the native SQLCipher library is unavailable (JVM/Robolectric tests).
     */
    class DbHandle private constructor(
        private val cipherDb: net.zetetic.database.sqlcipher.SQLiteDatabase?,
        private val plainDb: SQLiteDatabase?,
    ) : java.io.Closeable {
        val isOpen: Boolean get() = cipherDb?.isOpen ?: plainDb?.isOpen ?: false

        /**
         * How many statements are inside this handle right now.
         *
         * Closing a handle that a query is still using is the other half of the swap problem (work
         * order item 4, 23 Dec 2026): the file is renamed under a connection that is reading it.
         * A close waits for this to reach zero first, and says in the trace when it had to.
         */
        private val inFlight = java.util.concurrent.atomic.AtomicInteger(0)

        /** Waits for running statements to finish, up to [maxMs]; returns how long it waited. */
        fun awaitIdle(maxMs: Long): Long {
            val t0 = System.currentTimeMillis()
            while (inFlight.get() > 0) {
                if (System.currentTimeMillis() - t0 > maxMs) break
                try { Thread.sleep(10) } catch (_: InterruptedException) { break }
            }
            return System.currentTimeMillis() - t0
        }

        fun rawQuery(sql: String, selectionArgs: Array<String>? = null): Cursor {
            inFlight.incrementAndGet()
            try {
                return cipherDb?.rawQuery(sql, selectionArgs) ?: plainDb!!.rawQuery(sql, selectionArgs)
            } finally {
                inFlight.decrementAndGet()
            }
        }

        /**
         * The same statement, with a way to interrupt it.
         *
         * A query on the encrypted pack that picks a scan cannot be stopped from the caller, and an
         * abandoned one keeps the connection to itself: the next keystroke then waits behind a
         * statement nobody is waiting for any more (his trace, 23 Dec 2026 - open in 0 ms, then no
         * line at all, then an 8 s timeout). SQLCipher's rawQuery takes a CancellationSignal, so a
         * statement can be given a wall clock of its own.
         */
        fun rawQuery(sql: String, selectionArgs: Array<String>?, signal: android.os.CancellationSignal?): Cursor {
            inFlight.incrementAndGet()
            try {
                return cipherDb?.rawQuery(sql, selectionArgs, signal) ?: plainDb!!.rawQuery(sql, selectionArgs, signal)
            } finally {
                inFlight.decrementAndGet()
            }
        }

        /** A statement with no result set, such as a PRAGMA that tunes the connection. */
        fun execSql(sql: String) {
            inFlight.incrementAndGet()
            try {
                cipherDb?.execSQL(sql) ?: plainDb!!.execSQL(sql)
            } finally {
                inFlight.decrementAndGet()
            }
        }

        override fun close() {
            try { cipherDb?.close() } catch (_: Exception) {}
            try { plainDb?.close() } catch (_: Exception) {}
        }

        internal companion object {
            fun wrap(db: net.zetetic.database.sqlcipher.SQLiteDatabase) = DbHandle(db, null)
            fun wrap(db: SQLiteDatabase) = DbHandle(null, db)
        }
    }

    /**
     * Why the migration was refused in this process, per part.
     *
     * A migration that cannot run - no room, or a caller on the main thread - used to be attempted
     * again on every single open, which is a loop of 96 MB copies that never succeeds. It is tried
     * once per launch, the reason is recorded where the card can show it, and the next launch tries
     * again, which is what makes freeing space actually help.
     */
    private val migrationRefusals = java.util.EnumMap<Part, String>(Part::class.java)

    /**
     * Why the in-place migration may not run now, or null when it may.
     *
     * Kept pure and internal so a test can pin all three answers without a device: a migration on
     * the main thread is a frozen screen, and a migration without room leaves a half-copied file.
     */
    internal fun migrationRefusalReason(file: File, onMainThread: Boolean, freeBytes: Long): String? = when {
        onMainThread -> "main_thread"
        freeBytes < file.length() + MIGRATION_HEADROOM_BYTES -> "no_space"
        else -> null
    }

    /**
     * How this phone can secure a copy of [plainBytes], given [freeBytes] to spare.
     *
     * Two answers, and only two: "copy" when a second database fits beside the plaintext one, and
     * "plaintext" when it does not. There is no in-place route: SQLCipher's PRAGMA rekey re-keys a
     * database that is already encrypted and refuses a plaintext one ("no codec attached to db"), so
     * a phone without the room keeps its plaintext copy untouched and is encrypted on a later launch
     * once the space is there. Pure, so a test pins both answers without a device.
     */
    internal fun secureRouteFor(freeBytes: Long, plainBytes: Long): String =
        if (cipherSpaceShortfall(freeBytes, plainBytes) == null) "copy" else "plaintext"

    /**
     * How many bytes short of the encrypted copy this phone is, or null when it can make it.
     *
     * The copy is written beside the plaintext one, so the extra space it needs is the database's own
     * size plus the headroom for its journal. Pure, so the refusal is testable without a filesystem.
     */
    internal fun cipherSpaceShortfall(freeBytes: Long, plainBytes: Long): Long? =
        (plainBytes + CIPHER_HEADROOM_BYTES - freeBytes).takeIf { it > 0L }

    @Volatile private var sqlCipherChecked = false
    @Volatile private var sqlCipherLoaded = false

    internal fun isSqlCipherAvailable(): Boolean {
        if (sqlCipherChecked) return sqlCipherLoaded
        synchronized(dbLock) {
            if (!sqlCipherChecked) {
                sqlCipherLoaded = try {
                    System.loadLibrary("sqlcipher")
                    true
                } catch (_: Throwable) {
                    false
                }
                sqlCipherChecked = true
            }
            return sqlCipherLoaded
        }
    }

    /**
     * Tries the deferred encryption again, for every part this phone holds as plaintext.
     *
     * The download path skips the encrypted copy when the phone is short of space, and the in-place
     * migration does the same on a launch where it cannot afford the copy; both leave a note saying
     * why. Nothing ever went back to those notes, so a phone that was tight on space once kept an
     * unencrypted database for good (his reports, 19 Dec: the same line on every build since 1.0.0).
     * This is the loop that closes it: on a launch where the space is now there, the copy is made.
     *
     * Runs off the main thread, closes the open handle first, and returns how many parts it converted.
     */
    suspend fun retryEncryption(ctx: Context): Int = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        // On, and only ever here: this runs off the main thread, only on a launch where the app has
        // been left, and it stops as soon as the app comes back (main, 23 Dec 2026: the pack stays
        // 57 MB on the wire, the phone encrypts it in the background, and nothing on the open or
        // search path waits for it).
        if (!AUTO_ENCRYPTION) {
            PdTrace.note("db.secure", "off in this build")
            return@withContext 0
        }
        if (!isSqlCipherAvailable()) return@withContext 0
        // Never while a screen is up, and never before the app has been left once in this process: the
        // copy takes minutes on a large pack, and doing it under the user is what made a search wait 29
        // seconds for a fresh open on a saturated CPU (his trace, 22 Dec 2026).
        if (AppVisibility.visible || !AppVisibility.leftOnce) {
            PdTrace.note("db.secure", "deferred: the app is in use")
            return@withContext 0
        }
        val pass = getOrCreateDbPassphrase(ctx) ?: return@withContext 0
        var converted = 0
        for (part in Part.values()) {
            if (AppVisibility.visible) {
                PdTrace.note("db.secure", "stopped: the app came back to the foreground")
                break
            }
            if (plainAtRest(ctx, part) == null) continue
            val f = File(ctx.filesDir, part.dbName)
            // An interrupted in-place swap leaves the plaintext copy under the backup name and
            // nothing at the real name. That case used to be skipped here for good, so the card
            // promised a retry that never came (main, 20 Dec 2026). Put the backup back first, then
            // encrypt it like any other plaintext file.
            if (!f.isFile || f.length() == 0L) {
                val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
                if (backup.isFile && backup.length() > 0L) {
                    synchronized(dbLock) { close(part) }
                    if (backup.renameTo(f)) {
                        android.util.Log.i("PdDbCipher", "${part.key}: interrupted swap restored from the backup name")
                    }
                }
            }
            if (!f.isFile || f.length() == 0L || !isPlainSqliteHeader(f)) continue
            if (migrationRefusalReason(f, onMainThread = false, freeBytes = freeBytesOnDevice(ctx)) != null) continue
            PdTrace.note("db.secure", "${part.key} encrypting ${f.length()} bytes in the background")
            val tEnc = System.currentTimeMillis()
            synchronized(dbLock) { close(part) }
            if (migratePlaintextInPlace(ctx, f, part, pass)) {
                notePlainAtRest(ctx, part, null)
                synchronized(dbLock) { migrationRefusals.remove(part) }
                converted++
                PdTrace.done("db.secure", tEnc, "${part.key} done")
                android.util.Log.i("PdDbCipher", "${part.key}: deferred encryption done on a later launch")
            } else {
                PdTrace.done("db.secure", tEnc, "${part.key} failed")
            }
        }
        converted
    }

    /**
     * The parts this phone holds as plaintext right now, in the order the securing screen takes them.
     *
     * Read once when the app opens and again whenever a pack finishes installing. An empty list is the
     * normal case: it means every pack on the phone is already encrypted.
     */
    fun partsAwaitingEncryption(ctx: Context): List<Part> = LIVE_PARTS.filter { part ->
        if (!hasDatabase(ctx, part)) return@filter false
        val f = File(ctx.filesDir, part.dbName)
        if (f.isFile && f.length() > 0L) return@filter isPlainSqliteHeader(f)
        // An interrupted swap leaves the plaintext under the backup name and nothing at the real name.
        // hasDatabase counts that copy as installed and secureInForeground restores it, so it has to be
        // queued here too - otherwise the one state the recovery exists for is the one it never sees
        // (work order item 3, 23 Dec 2026).
        val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
        backup.isFile && backup.length() > 0L
    }

    /**
     * The packs this build reads. Exactly four: prices and logos were merged into the medicines pack
     * on 22 Dec 2026, so the separate files are retired - nothing reads them, and the securing step
     * was spending its time on them (his screenshot, 23 Dec: the screen said it was preparing the
     * company logos, sitting at 16 MB of 16 MB, because a pack that no longer exists was the first
     * thing it found on disk).
     */
    val LIVE_PARTS: List<Part> = listOf(Part.Medicines, Part.Interactions, Part.Doses, Part.Leaflets)

    /**
     * Deletes every pack file this build no longer has: the database, the download it came in, the
     * version marker, the meta, the interrupted-copy names and the at-rest note.
     *
     * Runs once per launch, off the main thread, before anything is secured or counted, so a phone
     * that still holds the old logos and prices packs cleans itself up and never shows them again.
     */
    fun retireUnusedPacks(ctx: Context) {
        val live = LIVE_PARTS.toSet()
        // Nothing is deleted until the medicines pack is installed and actually answers a read of
        // the tables it absorbed. A phone with no working medicines pack and no prices or logos
        // either is worse than one carrying leftovers, so the check is the merged rows themselves,
        // not a schema open (main, 23 Dec 2026).
        if (!medicinesCarriesMergedTables(ctx)) {
            PdTrace.note("db.retire", "left alone: the medicines pack cannot answer for prices and logos yet")
            return
        }
        for (part in Part.values()) {
            if (part in live) continue
            try { synchronized(dbLock) { close(part) } } catch (_: Throwable) { }
            val names = listOf(
                part.dbName,
                part.partName,
                part.partName + ".part.sha",
                part.dbName + ".migrating",
                part.dbName + PLAIN_BACKUP_SUFFIX,
                part.dbName + ".plain-at-rest",
                part.versionName,
                part.metaName,
            )
            var removed = 0
            for (name in names) {
                val f = File(ctx.filesDir, name)
                if (f.exists() && f.delete()) removed++
            }
            if (removed > 0) PdTrace.note("db.retire", "${part.key} removed ($removed files): not part of this build")
        }
    }

    /**
     * Encrypts [part] where it lies, in front of the person waiting, and says how far it has got.
     *
     * His decision (23 Dec 2026): the copy is not a background job. It is one step the app shows,
     * with the real byte count, and it is finished before he uses the app - so the app is never slow
     * underneath him because a copy is running. His own measurement of this step is 5.5 s alone and
     * 29 s when it competes with other work, which is the whole reason nothing else runs during it.
     *
     * Resumable: if the app is killed mid-copy, [migratePlaintextInPlace] leaves the plaintext under
     * the backup name and the next launch puts it back and starts the same step again.
     */
    suspend fun secureInForeground(
        ctx: Context,
        part: Part,
        onProgress: (done: Long, total: Long) -> Unit,
    ): String? = securingLock.withLock {
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            if (!isSqlCipherAvailable()) return@withContext "cipher library missing"
            val pass = getOrCreateDbPassphrase(ctx) ?: return@withContext "no key on this phone"
            val f = File(ctx.filesDir, part.dbName)
            // An interrupted swap leaves the plaintext under the backup name and nothing at the real
            // name. Put it back first, then secure it like any other plaintext file.
            if (!f.isFile || f.length() == 0L) {
                val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
                if (backup.isFile && backup.length() > 0L) {
                    synchronized(dbLock) { close(part) }
                    if (!backup.renameTo(f)) {
                        PdTrace.note("db.secure", "${part.key} could not be put back after an interrupted swap")
                        return@withContext "interrupted copy could not be restored"
                    }
                }
            }
            if (!f.isFile || !isPlainSqliteHeader(f)) return@withContext null
            val refusal = migrationRefusalReason(f, onMainThread = false, freeBytes = freeBytesOnDevice(ctx))
            if (refusal != null) {
                PdTrace.note("db.secure", "${part.key} refused: $refusal")
                return@withContext refusal
            }
            synchronized(dbLock) { close(part) }
            val total = f.length()
            onProgress(0L, total)
            val t0 = System.currentTimeMillis()
            // The copy writes into <name>.migrating, so its length is the honest count of bytes done.
            val poll = launch {
                val enc = File(ctx.filesDir, part.dbName + ".migrating")
                while (true) {
                    val done = if (enc.isFile) enc.length() else 0L
                    onProgress(if (done > total) total else done, total)
                    delay(120)
                }
            }
            // The copy is blocking Java on its own thread, so a coroutine timeout cannot interrupt it.
            // A real wall-clock bound can: the screen moves on and says the step timed out, instead of
            // holding a full progress bar for ever (his screenshot, 23 Dec 2026: logos at 16 MB of
            // 16 MB, 100%, and there it stayed).
            val exec = java.util.concurrent.Executors.newSingleThreadExecutor()
            val ok: Boolean? = try {
                val future = exec.submit(java.util.concurrent.Callable {
                    if (!acquireCopyLock()) {
                        PdTrace.note("db.secure", "${part.key} gave up waiting for the copy in front of it")
                        false
                    } else {
                        try {
                            PdTrace.note("db.secure", "${part.key} holds the copy lock")
                            migratePlaintextInPlace(ctx, f, part, pass)
                        } finally {
                            copyLock.unlock()
                        }
                    }
                })
                try {
                    future.get(SECURE_STEP_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
                } catch (_: java.util.concurrent.TimeoutException) {
                    PdTrace.note("db.secure", "${part.key} copy timed out after ${SECURE_STEP_TIMEOUT_SECONDS}s")
                    future.cancel(true)
                    null
                } catch (_: Throwable) {
                    null
                }
            } finally {
                poll.cancel()
                exec.shutdownNow()
            }
            val reason = when (ok) {
                true -> {
                    notePlainAtRest(ctx, part, null)
                    synchronized(dbLock) { migrationRefusals.remove(part) }
                    onProgress(total, total)
                    PdTrace.done("db.secure", t0, "${part.key} secured in front of the user")
                    null
                }
                false -> lastSecureFailure ?: "the encrypted copy did not prove itself"
                null -> "the copy did not finish"
            }
            if (reason != null) PdTrace.done("db.secure", t0, "${part.key} not secured: $reason")
            reason
        }
    }

    /**
     * Encrypts the pack that has just been installed, in place, reporting the bytes as they land.
     *
     * Runs the copy on its own thread and watches the output file, because the copy itself is a
     * single blocking SQLCipher call with no progress hook of its own. Returns null when the pack is
     * encrypted and proved, or the reason it is not - and the caller then keeps the plaintext and
     * says why, which is the 1.0.65 behaviour.
     */
    private fun encryptInstalledWithProgress(
        ctx: Context,
        part: Part,
        pass: String,
        onPhase: (phase: String, done: Long, total: Long) -> Unit,
    ): String? {
        val f = File(ctx.filesDir, part.dbName)
        if (!f.isFile || !isPlainSqliteHeader(f)) return null
        val total = f.length()
        val migrated = File(ctx.filesDir, part.dbName + ".migrating")
        val exec = java.util.concurrent.Executors.newSingleThreadExecutor()
        val future = exec.submit(java.util.concurrent.Callable {
            if (!acquireCopyLock()) {
                PdTrace.note("db.secure", "${part.key} gave up waiting for the copy in front of it")
                false
            } else {
                try {
                    PdTrace.note("db.secure", "${part.key} holds the copy lock")
                    migratePlaintextInPlace(ctx, f, part, pass)
                } finally {
                    copyLock.unlock()
                }
            }
        })
        return try {
            while (!future.isDone) {
                val done = if (migrated.isFile) migrated.length() else 0L
                onPhase("secure", if (done > total) total else done, total)
                Thread.sleep(120)
            }
            val ok = try { future.get() } catch (_: Throwable) { false }
            if (ok) null else (lastSecureFailure ?: "the encrypted copy did not prove itself")
        } catch (_: InterruptedException) {
            "interrupted"
        } finally {
            exec.shutdownNow()
        }
    }

    /** One securing job at a time, whatever calls it: two at once write the same file and block. */
    private val securingLock = kotlinx.coroutines.sync.Mutex()

    /** How long one pack may take to copy before the screen says so and moves on. */
    private const val SECURE_STEP_TIMEOUT_SECONDS = 300L

    /** True only when the medicines pack opens and answers a read of the price and logo rows. */
    private fun medicinesCarriesMergedTables(ctx: Context): Boolean {
        if (!hasDatabase(ctx, Part.Medicines)) return false
        val handle = open(ctx, Part.Medicines) ?: return false
        return hasAnyRow(handle, "product_pack_price") && hasAnyRow(handle, "logo")
    }

    /** One row, no scan: enough to say the table is there and readable. */
    private fun hasAnyRow(handle: DbHandle, table: String): Boolean = try {
        handle.rawQuery("SELECT 1 FROM $table LIMIT 1", null).use { it.moveToFirst() }
    } catch (_: Exception) {
        false
    }

    /**
     * One encryption at a time, and everyone else waits for it.
     *
     * DbRun starts one job per pack, so three packs can reach the copy together. This used to be a
     * flag that refused the second one, which left that pack plaintext with no way back (work order
     * item 2, 23 Dec 2026). A lock is the right shape: the second copy waits, and a copy that
     * outlived its caller's timeout keeps holding it until it is really finished, so nothing ever
     * starts a second copy of the same file.
     */
    private val copyLock = java.util.concurrent.locks.ReentrantLock()

    /** How long a caller waits for the copy in front of it before saying so instead of hanging. */
    private const val COPY_WAIT_SECONDS = 600L

    private fun acquireCopyLock(): Boolean = try {
        copyLock.tryLock(COPY_WAIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
    } catch (_: InterruptedException) {
        false
    }

    private fun isPlainSqliteHeader(file: File): Boolean {
        if (!file.isFile || file.length() < 16L) return false
        return try {
            val head = ByteArray(16)
            file.inputStream().use { it.read(head) }
            String(head, Charsets.US_ASCII) == "SQLite format 3\u0000"
        } catch (_: Exception) {
            false
        }
    }

    /**
     * One passphrase for the whole process, minted once.
     *
     * The first run downloads its packs concurrently, and this used to be a bare read-then-write: two
     * parts could both find nothing stored, both mint a different 32-byte key and both write, so the
     * last writer's key was the only one that survived. The other part's encrypted copy was then
     * keyed with a passphrase nothing on the phone held any more - it could never be reopened, and
     * its card sat at "Encrypt: pending" for good while the parts that won the race finished. That is
     * the shape he reported: Medicines and Interactions done, Dose rules and Company logos never
     * (his QA, 21 Dec 2026). The lock makes the mint atomic, and the read-back returns whatever is
     * stored, so every part of one run encrypts with the same key.
     */
    private val passphraseLock = Any()

    private fun getOrCreateDbPassphrase(ctx: Context): String? = synchronized(passphraseLock) {
        try {
            val store = SecureStore(ctx, "pd_db_cipher_prefs")
            val hex = store.getString("db_passphrase_v1")?.takeIf { it.length >= 32 } ?: run {
                val bytes = ByteArray(32)
                SecureRandom().nextBytes(bytes)
                bytes.joinToString("") { "%02x".format(it) }.also { store.putString("db_passphrase_v1", it) }
            }
            // A raw key, not a passphrase. SQLCipher treats a bare string as a passphrase and runs
            // PBKDF2 over it - 256,000 iterations of SHA-512 on a Redmi, which his trace measured at 7
            // to 29 seconds per open (22 Dec 2026). The stored value is already 32 random bytes in hex,
            // so handing it over as x'...' uses it directly as the key and skips the derivation
            // entirely; the page reads, which are cheap, are all that is left.
            "x'" + hex + "'"
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * The keys a pack may have been written with, in the order worth trying: the device's own key
     * (which is what this app writes when it encrypts a pack in the background), the same key in its
     * pre-raw form, then the build's key, which only a pack published already-encrypted carries.
     */
    private fun openKeyCandidates(ctx: Context): List<String> = buildList {
        getOrCreateDbPassphrase(ctx)?.let {
            add(it)
            add(legacyPassphrase(it))
        }
        pinnedPackKey()?.let { add(it) }
    }

    /** The pinned key in the form SQLCipher reads as a raw key rather than a passphrase. */
    private fun pinnedPackKey(): String? =
        if (PACK_DB_KEY_HEX.length == 64) "x'" + PACK_DB_KEY_HEX + "'" else null

    /** The bare hex form, for a file that was written before the raw key above: the legacy shape. */
    private fun legacyPassphrase(key: String): String =
        if (key.startsWith("x'") && key.endsWith("'")) key.substring(2, key.length - 1) else key

    /**
     * Writes [encFile] as an encrypted copy of the plaintext [plainFile].
     *
     * Two recipes, in the order SQLCipher documents them. The first opens the *destination* with the
     * key and pulls the rows out of the plaintext file attached with an empty key - the "encrypt an
     * existing database" path from the SQLCipher docs, where the keyed database is the one this code
     * creates. The second is the older direction (plaintext main, keyed destination attached) and
     * stays as the fallback: it is the shape that has been shipping, and a phone whose SQLCipher build
     * objects to one of them still gets the other.
     *
     * Returns null on success, or the reason it failed, so the caller says why instead of writing a
     * generic note.
     */
    private fun encryptPlainSqlite(plainFile: File, encFile: File, hexPassphrase: String): String? {
        val first = exportByKeyedDestination(plainFile, encFile, hexPassphrase)
        if (first == null) return null
        val second = exportByKeyedSource(plainFile, encFile, hexPassphrase)
        if (second == null) {
            android.util.Log.w("PdDbCipher", "cipher export: destination-keyed failed ($first), source-keyed worked")
            return null
        }
        return "$first | $second"
    }

    /**
     * Writes the encrypted copy beside the plaintext one, with the file growing in the bar.
     *
     * Returns null when the copy is written and opens with the key, or the reason it is not. The
     * export is one blocking SQL call, so the only honest progress is the file it is writing.
     */
    private fun copyExport(
        plain: File,
        enc: File,
        part: Part,
        pass: String,
        encBytes: Long,
        onPhase: (phase: String, done: Long, total: Long) -> Unit,
    ): String? {
        val exporting = java.util.concurrent.atomic.AtomicBoolean(true)
        val watcher = Thread {
            while (exporting.get()) {
                try {
                    onPhase("secure", enc.length(), encBytes)
                } catch (_: Throwable) {
                }
                try { Thread.sleep(250) } catch (_: InterruptedException) { break }
            }
        }
        watcher.isDaemon = true
        watcher.start()
        val failure = try {
            encryptPlainSqlite(plain, enc, pass)
        } finally {
            exporting.set(false)
            try { watcher.join(1000) } catch (_: Throwable) { }
        }
        if (failure == null && proveCipherIsOurDatabase(enc, part, pass)) {
            android.util.Log.i("PdDbPhase", "${part.key}: secure via copy export")
            return null
        }
        enc.delete()
        val reason = failure ?: "cipher_proof_failed"
        android.util.Log.w("PdDbCipher", "${part.key}: copy export failed: $reason")
        return reason
    }




    /**
     * The key as a SQL string literal for ATTACH ... KEY.
     *
     * The key this app uses is `x'<64 hex>'` - a raw key. Putting that straight inside a single-quoted
     * literal produces `KEY 'x'45dc...''`, where SQLite ends the literal at the second quote and the
     * rest is a syntax error. The fallback export path did exactly that, so on any phone where the
     * primary path failed, the copy failed too and the only thing anyone saw was "the encrypted copy
     * did not prove itself" (work order item 1, 23 Dec 2026). Doubling the inner quotes is the SQL
     * escape and leaves the key itself unchanged.
     */
    internal fun attachKeyLiteral(key: String): String = "KEY '" + key.replace("'", "''") + "'"

    /** SQLCipher's documented recipe: keyed destination, plaintext source attached with an empty key. */
    private fun exportByKeyedDestination(plainFile: File, encFile: File, hexPassphrase: String): String? {
        var db: net.zetetic.database.sqlcipher.SQLiteDatabase? = null
        return try {
            encFile.delete()
            db = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                encFile.path,
                hexPassphrase,
                null,
                net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READWRITE or
                    android.database.sqlite.SQLiteDatabase.CREATE_IF_NECESSARY,
                null,
            )
            val safe = plainFile.path.replace("'", "''")
            db.execSQL("ATTACH DATABASE '$safe' AS plaintext KEY ''")
            db.rawQuery("SELECT sqlcipher_export('main', 'plaintext')", null).use { it.moveToFirst() }
            db.execSQL("DETACH DATABASE plaintext")
            null
        } catch (t: Throwable) {
            encFile.delete()
            t.javaClass.simpleName + (t.message?.let { ": " + it.take(120) } ?: "")
        } finally {
            try { db?.close() } catch (_: Throwable) { }
        }
    }

    /** The shape that shipped before: plaintext main, keyed destination attached. */
    private fun exportByKeyedSource(plainFile: File, encFile: File, hexPassphrase: String): String? {
        var db: net.zetetic.database.sqlcipher.SQLiteDatabase? = null
        return try {
            encFile.delete()
            // null is "this file is not encrypted"; an empty string is an empty passphrase, which is a
            // different thing to SQLCipher and is how this direction failed to open a plaintext file.
            db = net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                plainFile.path,
                null as String?,
                null,
                net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READWRITE,
                null,
            )
            val safePath = encFile.path.replace("'", "''")
            db.execSQL("ATTACH DATABASE '$safePath' AS encrypted KEY " + attachKeyLiteral(hexPassphrase))
            db.rawQuery("SELECT sqlcipher_export('encrypted')", null).use { it.moveToFirst() }
            db.execSQL("DETACH DATABASE encrypted")
            null
        } catch (t: Throwable) {
            encFile.delete()
            t.javaClass.simpleName + (t.message?.let { ": " + it.take(120) } ?: "")
        } finally {
            try { db?.close() } catch (_: Throwable) { }
        }
    }

    /** The last reason a copy or its proof failed, so the caller can say what actually happened. */
    @Volatile private var lastSecureFailure: String? = null

    private fun migratePlaintextInPlace(ctx: Context, f: File, part: Part, pass: String): Boolean {
        lastSecureFailure = null
        val migrated = File(ctx.filesDir, part.dbName + ".migrating")
        val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
        migrated.delete()
        backup.delete()
        // Each phase names itself in the trace, because the screen can only say "it is taking a
        // while" and the difference between the copy, the proof and the swap is the whole diagnosis.
        PdTrace.note("db.secure", "${part.key} copy start ${f.length()} bytes")
        val failure = encryptPlainSqlite(f, migrated, pass)
        PdTrace.note("db.secure", "${part.key} copy end ${if (failure == null) "ok" else failure} ${migrated.length()} bytes")
        val proved = failure == null && proveCipherIsOurDatabase(migrated, part, pass)
        PdTrace.note("db.secure", "${part.key} proof ${if (proved) "ok" else "failed"}")
        if (!proved) {
            lastSecureFailure = if (failure != null) "copy failed: $failure" else "proof failed: the copy did not open with the key"
            migrated.delete()
            if (failure != null) android.util.Log.w("PdDbCipher", "${part.key}: migrate export failed: $failure")
            return false
        }
        // Nothing may be holding the file we are about to rename. The copy took seconds, and a
        // search that arrived in that window opened the plaintext pack again; renaming it under an
        // open connection is a read of the wrong file (work order item 4, 23 Dec 2026).
        synchronized(dbLock) { close(part) }
        PdTrace.note("db.secure", "${part.key} handle closed before the swap")
        if (!f.renameTo(backup)) {
            lastSecureFailure = "swap failed: the plaintext could not be moved aside"
            PdTrace.note("db.secure", "${part.key} swap failed: the plaintext could not be moved aside")
            migrated.delete()
            return false
        }
        PdTrace.note("db.secure", "${part.key} plaintext moved aside")
        if (!migrated.renameTo(f)) {
            // Put the plaintext file back where the app looks for it. If even that fails, the data
            // stays in the backup and open() reads it there: a phone that keeps an unencrypted
            // database is a problem, a phone that loses the database the user already has is worse.
            if (!backup.renameTo(f)) {
                android.util.Log.w(
                    "PdDbMigrate",
                    "${part.key}: the plaintext file could not be restored to ${f.name}; it stays at ${backup.name}",
                )
            }
            migrated.delete()
            return false
        }
        backup.delete()
        PdTrace.note("db.secure", "${part.key} swapped in, plaintext deleted")
        return true
    }

    private val dbLock = Any()
    private val openDbs = java.util.EnumMap<Part, DbHandle>(Part::class.java)

    /** A read-only handle for one file, or null when there is no usable file. Opens once per part and stays open. */
    fun open(ctx: Context, part: Part): DbHandle? = synchronized(dbLock) {
        val t0 = System.currentTimeMillis()
        val cached = openDbs[part]?.let { it.isOpen }
        val handle = openInner(ctx, part)
        // The open is the one call every screen waits on, so its cost goes in the trace: a cached
        // handle answers in microseconds, a first open pays the SQLCipher KDF and, on a phone that
        // holds a plaintext copy, possibly a whole migration.
        if (cached != true) PdTrace.done("db.open", t0, "${part.key} ok=${handle != null}")
        handle
    }

    private fun openInner(ctx: Context, part: Part): DbHandle? = synchronized(dbLock) {
        openDbs[part]?.let { if (it.isOpen) return it }
        val f = File(ctx.filesDir, part.dbName)
        if (!f.exists() || f.length() == 0L) {
            // An interrupted migration can leave the old plaintext database under the backup name
            // while the real name holds nothing. The pack can be downloaded again, but on a metered
            // connection at the user's expense, so the copy is read where it lies and reported as
            // unencrypted rather than declared missing (main, 18 Dec 2026).
            val backup = File(ctx.filesDir, part.dbName + PLAIN_BACKUP_SUFFIX)
                .takeIf { it.isFile && it.length() > 0L } ?: return null
            notePlainAtRest(ctx, part, "migration_interrupted")
            val plain = try {
                DbHandle.wrap(SQLiteDatabase.openDatabase(backup.path, null, SQLiteDatabase.OPEN_READONLY))
            } catch (_: Exception) {
                null
            } ?: return null
            if (!isOurDatabase(plain, part)) {
                plain.close()
                return null
            }
            openDbs[part] = plain
            return plain
        }
        val opened: DbHandle? = if (isSqlCipherAvailable()) {
            val candidates = openKeyCandidates(ctx)
            if (candidates.isNotEmpty()) {
                if (isPlainSqliteHeader(f) && migrationRefusals[part] == null) {
                    // Nothing happens here, and that is the fix. This block used to re-encrypt the whole
                    // pack inside open() - a 29-second copy on the 286 MB file, holding the database
                    // lock the entire time, which is why the very next openSearch call read 28,957 ms
                    // and every search behind it timed out (his trace, 22 Dec 2026: the same call that
                    // read 0 ms a moment earlier). A plaintext pack opens plainly and immediately; the
                    // encrypted copy is the background job's business, and it only runs when the app has
                    // been left (see retryEncryption).
                    migrationRefusals[part] = "deferred_to_background"
                    PdTrace.note("db.migrate", "${part.key} left for the background, not opened encrypted")
                }
                if (!isPlainSqliteHeader(f)) {
                    // The pack arrives encrypted, sealed and signed, keyed with this build's own key, so
                    // opening it is one page read and nothing else happens to the file: no copy, no
                    // export, no migration, no second pass. The device key and its pre-raw form stay in
                    // the chain only for a phone that still holds a pack this app encrypted itself
                    // before today. Each candidate is tried once, in order, and a miss is silent
                    // because the next one is the answer.
                    var handle: DbHandle? = null
                    for ((index, candidate) in candidates.withIndex()) {
                        handle = try {
                            DbHandle.wrap(
                                net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                                    f.path,
                                    candidate,
                                    null,
                                    net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
                                    null,
                                )
                            )
                        } catch (_: Throwable) {
                            null
                        }
                        if (handle != null) {
                            PdTrace.note("db.open", "${part.key} opened with key ${index + 1} of ${candidates.size}")
                            break
                        }
                    }
                    handle
                } else {
                    try {
                        DbHandle.wrap(SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY))
                    } catch (_: Exception) {
                        null
                    }
                }
            } else {
                null
            }
        } else {
            try {
                DbHandle.wrap(SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY))
            } catch (_: Exception) {
                null
            }
        }
        if (opened == null) return null
        if (!isOurDatabase(opened, part)) {
            opened.close()
            return null
        }
        openDbs[part] = opened
        opened
    }

    /** The static file's handle: what the search screen reads. */
    fun open(ctx: Context): DbHandle? = open(ctx, Part.Medicines)

    /**
     * The handle the catalogue search reads: the static file with the medicines and prices packs
     * attached under their part keys, so one statement can join the row spine, the canonical names
     * and the price without copying rows between files. The base handle is opened read-only and an
     * attach that fails only leaves that alias missing; nothing is ever written.
     *
     * Null when the static file is not on the phone, which is the same "no catalogue" the callers
     * already handle.
     */
    fun openSearch(ctx: Context): DbHandle? = synchronized(dbLock) {
        val t0 = System.currentTimeMillis()
        // The medicines pack is the catalogue: it carries product, ingredient, name_index, department,
        // dosage_form and company. Prices attach beside it. There is no static base any more, by the
        // owner's decision on 17 Dec 2026: a phone without the medicines pack shows the download state
        // rather than an older copy.
        PdTrace.note("db.openSearch.step", "open start")
        val base = open(ctx, Part.Medicines) ?: run {
            PdTrace.note("db.openSearch.step", "open returned null after ${System.currentTimeMillis() - t0}ms")
            return null
        }
        PdTrace.done("db.openSearch.step", t0, "open ${System.currentTimeMillis() - t0}ms")
        // The merged medicines file carries the price tables itself; the separate file is attached
        // only on a phone that still has it and does not yet have the merged pack.
        val tMerge = System.currentTimeMillis()
        if (!hasMergedPrices(ctx)) attach(base, ctx, Part.Prices)
        PdTrace.note("db.openSearch.step", "merged-check ${System.currentTimeMillis() - tMerge}ms")
        // The catalogue is 130 MB and the connection's default page cache is 2 MB, so a scan over
        // every product re-reads and re-decrypts the same pages from the start (his 1.0.26 plan,
        // 20 Dec 2026). 16 MB of pages keeps the hot tables resident for the session.
        val tPragma = System.currentTimeMillis()
        // Named on both sides: a PRAGMA waits for the connection, and a read in progress on the same
        // handle makes it wait a long time. If the next trace ends on "pragma start", that is the
        // line to look at, not the search.
        PdTrace.note("db.openSearch.step", "pragma start")
        try { base.execSql("PRAGMA cache_size = -16384") } catch (_: Exception) {}
        PdTrace.note("db.openSearch.step", "pragma done ${System.currentTimeMillis() - tPragma}ms")
        PdTrace.done("db.openSearch", t0, "merged=${mergedPrices}")
        base
    }

    /** Parts already attached to the current search handle, so a second call does not re-attach. */
    private val attachedParts = HashSet<Part>()

    /**
     * True when both packs the catalogue statement joins are on the phone and attached. A phone that
     * has the static file but has not downloaded medicines or prices yet reads today's statement
     * instead, so a missing pack costs the canonical names, never the products.
     */
    fun hasSearchPacks(): Boolean = synchronized(dbLock) {
        Part.Prices in attachedParts || mergedPrices
    }

    /**
     * True once the medicines file carries the price tables itself.
     *
     * The prices and logos packs were merged into the medicines pack (22 Dec 2026): one file holds
     * products, prices/availability and logos. A phone that has the merged file resolves those tables
     * in the main schema; a phone still on the older separate prices file resolves them through the
     * `prices` alias. The statements therefore take their prefix from what is actually on disk,
     * rather than from a find-and-replace that would leave one of the two phones broken.
     */
    @Volatile private var mergedPrices: Boolean = false

    fun hasMergedPrices(ctx: Context): Boolean {
        if (mergedPrices) return true
        val db = open(ctx, Part.Medicines) ?: return false
        val yes = try {
            db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='product_price_summary' LIMIT 1", null)
                .use { it.moveToFirst() }
        } catch (_: Exception) {
            false
        }
        if (yes) mergedPrices = true
        return yes
    }

    /** "prices." while the separate file is what the phone has, "" once the tables are in the medicines file. */
    fun pricePrefix(ctx: Context): String = if (hasMergedPrices(ctx)) "" else "prices."

    /**
     * Where the legal-classification table lives, resolved from what is actually on disk.
     *
     * Since 22 Dec 2026 the classification travels inside the merged medicines pack, the same way the
     * price and logo tables do; a phone that still holds the separate classification file keeps
     * reading it until the merged pack lands. Nothing is renamed and nothing is assumed: the medicines
     * file is asked whether it carries the table, and only then is the plain name used.
     */
    fun classificationPrefix(ctx: Context): String = if (hasMergedClassification(ctx)) "" else "classification."

    @Volatile private var mergedClassification: Boolean? = null

    private fun hasMergedClassification(ctx: Context): Boolean {
        mergedClassification?.let { return it }
        val db = open(ctx, Part.Medicines) ?: return false
        val yes = try {
            db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='classification'",
                null,
            ).use { it.moveToFirst() }
        } catch (_: Exception) {
            false
        }
        mergedClassification = yes
        return yes
    }

    private fun attach(handle: DbHandle, ctx: Context, part: Part) {
        if (!attachedParts.add(part)) return
        // Nothing in here may cost the catalogue: a missing file, a keystore that will not open or a
        // refused attach leaves the alias out and the caller falls back to the static statement.
        try {
            val f = File(ctx.filesDir, part.dbName)
            if (!f.exists() || f.length() == 0L) {
                attachedParts.remove(part)
                return
            }
            val safePath = f.path.replace("'", "''")
            val pass = if (isSqlCipherAvailable()) getOrCreateDbPassphrase(ctx) else null
            val sql = if (pass != null) {
                "ATTACH DATABASE '$safePath' AS " + part.key + " KEY '" + pass.replace("'", "''") + "'"
            } else {
                "ATTACH DATABASE '$safePath' AS " + part.key
            }
            handle.rawQuery(sql, null).use { it.moveToFirst() }
        } catch (_: Throwable) {
            attachedParts.remove(part)
        }
    }

    fun close(part: Part) = synchronized(dbLock) {
        if (part == Part.Medicines) mergedClassification = null
        try {
            val handle = openDbs.remove(part)
            if (handle != null) {
                // A query can be inside this handle - a search, a count, a detail read - and closing
                // it underneath the statement is how a swap ends up renaming a file that is still
                // being read. Wait for it to finish, and say so when the wait was long enough to
                // matter (work order item 4, 23 Dec 2026).
                val waited = handle.awaitIdle(3_000L)
                if (waited > 250L) PdTrace.note("db.close", "${part.key} waited ${waited}ms for a running query")
                handle.close()
            }
        } catch (_: Exception) {
            // closing a handle that is already gone is not an error worth reporting
        } finally {
            if (part == Part.Medicines) attachedParts.clear() else attachedParts.remove(part)
        }
    }

    fun close() = synchronized(dbLock) {
        openDbs.values.forEach { handle ->
            try { handle.close() } catch (_: Exception) {}
        }
        openDbs.clear()
        attachedParts.clear()
    }

    fun tableCount(ctx: Context, part: Part, table: String): Long {
        val handle = open(ctx, part) ?: return 0L
        return try {
            handle.rawQuery("SELECT count(*) FROM $table", null).use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * The packs, as the readers should open them.
     *
     * The five packs split what used to be one changing file: the pairs went to [Part.Interactions],
     * the dose rules to [Part.Doses], and the product and ingredient codes to [Part.Medicines]. A
     * reader that opens the changing part by name finds nothing on a phone that downloaded the five,
     * which is exactly what the 1290 build showed as zeros. Each helper prefers the pack the table
     * actually lives in and falls back to the changing file for a phone that still holds the old one.
     */
    fun interactionsDb(ctx: Context): DbHandle? =
        open(ctx, Part.Interactions) ?: open(ctx, Part.Changing)

    fun dosesDb(ctx: Context): DbHandle? =
        open(ctx, Part.Doses) ?: open(ctx, Part.Changing)

    /** The leaflets pack, with the old single leaflet file as the fallback for an older phone. */
    fun leafletsDb(ctx: Context): DbHandle? =
        open(ctx, Part.Leaflets) ?: open(ctx, Part.Leaflet)

    /** The pack that carries pd_med and pd_ing: the medicines file when present, the static one otherwise. */
    fun catalogueDb(ctx: Context): DbHandle? =
        open(ctx, Part.Medicines) ?: open(ctx, Part.Static)

    private fun tableCountIn(handle: DbHandle?, table: String): Long {
        if (handle == null) return 0L
        return try {
            handle.rawQuery("SELECT count(*) FROM $table", null).use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    /** The number of products the phone can actually search, read from the pack that carries them. */
    fun productCount(ctx: Context): Long {
        val fromMedicines = tableCountIn(open(ctx, Part.Medicines), "product")
        return if (fromMedicines > 0L) fromMedicines else tableCount(ctx, Part.Static, "product")
    }

    fun interactionPairCount(ctx: Context): Long = tableCountIn(interactionsDb(ctx), "interaction_pair")

    // The pack's rule table is dose_rule_engine (41,417 rows). dose_rule_generic and product_dose_link
    // belong to the retired pack and are not in the shipped file (19 Dec 2026).
    fun doseRuleCount(ctx: Context): Long = tableCountIn(dosesDb(ctx), "dose_rule_engine")

    // ---------------------------------------------------------------- pure pieces, tested

    /**
     * A version file, as published:
     * `{"file":"catalogue-static.v1.db.xz","codec":"xz","version":2026121401,"bytes":21359584,
     *   "db_bytes":191680512,"sha256":"…","built":"2026-12-14","products":81191,…}`.
     *
     * A missing or non-positive `version` is the one thing that makes the file useless, because it is
     * what "newer than mine" is measured against. Everything else degrades: a missing `file` falls
     * back to the name this part expects, a missing `codec` to the codec the part ships with, and an
     * empty sha256 means the download is trusted on size alone, which is why the build always writes
     * one.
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
                file = o.optString("file", "").trim().takeIf { it.isNotEmpty() },
                codec = o.optString("codec", "").trim().takeIf { it.isNotEmpty() },
                products = o.optLong("products", 0L),
                pairs = o.optLong("pairs", o.optLong("interaction_pairs", 0L)),
                doseRules = o.optLong("dose_rules", 0L),
                dbSha256 = o.optString("db_sha256", "").trim(),
            ).also { it.raw = text }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Space needed to hold this file beside the one already on the phone.
     *
     * `db_bytes` is what the build actually measured. When a version file predates that field the
     * decompressed size is estimated at four times the compressed one, a little above the 3.5x this
     * data compresses to, so the estimate errs toward refusing rather than failing at the last byte.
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

    /** A plaintext SQLite file on disk that opens and holds the rows its part is supposed to hold. */
    private fun provePlainIsOurDatabase(f: File, part: Part): Boolean = try {
        DbHandle.wrap(SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY)).use { isOurDatabase(it, part) }
    } catch (_: Exception) {
        false
    }

    /** An encrypted SQLCipher file on disk that opens with [pass] and holds the expected rows. */
    /** Where the note lives: beside the database, so it survives restarts and is read by the card. */
    private fun plainAtRestName(part: Part): String = part.dbName + ".plain-at-rest"

    /**
     * The reason this phone holds [part] without encryption, or null when it holds the encrypted
     * copy. Read by the updates card, which says so in one line rather than leaving it invisible.
     */
    fun plainAtRest(ctx: Context, part: Part): String? = try {
        // The bytes decide, not the note. The note is written at download time and only cleared by a
        // copy that finished, so a phone whose copy happened by another path kept saying "Unencrypted,
        // encryption will be retried automatically" for ever while the securing step found nothing to
        // do (his settings screen, 1.0.82, 23 Dec 2026). A file whose first sixteen bytes are the
        // plaintext SQLite header is unencrypted; anything else is not, whatever the note says.
        val db = File(ctx.filesDir, part.dbName)
        if (!db.isFile || db.length() == 0L) {
            null
        } else if (!isPlainSqliteHeader(db)) {
            null
        } else {
            val f = File(ctx.filesDir, plainAtRestName(part))
            val reason = if (f.isFile) f.readText().trim().takeIf { it.isNotEmpty() } else null
            reason ?: "plaintext"
        }
    } catch (_: Exception) {
        null
    }

    private fun notePlainAtRest(ctx: Context, part: Part, reason: String?) {
        try {
            val f = File(ctx.filesDir, plainAtRestName(part))
            if (reason == null) f.delete() else f.writeText(reason)
        } catch (_: Exception) {
            // A read-only filesDir still leaves a working database; the card just cannot say why.
        }
    }

    /**
     * Proves the copy without reading it.
     *
     * Opening the file with the key makes SQLCipher check the first page's HMAC, so a wrong key or a
     * torn copy fails right there; one read of sqlite_master then names the table the pack exists
     * for. This used to run isOurDatabase, which does count(*) on that table - on the 286 MB
     * medicines pack that decrypts and scans every page, which is the stall at 100% (his screenshot
     * and main's read of it, 23 Dec 2026). The bytes are already covered: the source database's
     * sha256 was verified on download, and every page carries its own HMAC.
     */
    private fun proveCipherIsOurDatabase(f: File, part: Part, pass: String): Boolean = try {
        if (!f.isFile || f.length() < 1024L) {
            false
        } else {
            DbHandle.wrap(
                net.zetetic.database.sqlcipher.SQLiteDatabase.openDatabase(
                    f.path,
                    pass,
                    null,
                    net.zetetic.database.sqlcipher.SQLiteDatabase.OPEN_READONLY,
                    null,
                )
            ).use { handle ->
                requiredTables(part).any { table ->
                    try {
                        handle.rawQuery(
                            "SELECT name FROM sqlite_master WHERE type='table' AND name = ?",
                            arrayOf(table),
                        ).use { c -> c.moveToFirst() }
                    } catch (_: Exception) {
                        false
                    }
                }
            }
        }
    } catch (_: Throwable) {
        false
    }

    /** The tables a part proves itself by. */
    private fun requiredTables(part: Part): List<String> = when (part) {
        Part.Static -> listOf("product")
        Part.Changing -> listOf("interaction_pair")
        Part.Logos -> listOf("logo")
        Part.Leaflet -> listOf("leaflet")
        Part.Medicines -> listOf("product")
        Part.Leaflets -> listOf("leaflet")
        Part.Interactions -> listOf("interaction_pair")
        Part.Doses -> listOf("dose_rule_engine")
        Part.Prices -> listOf("product_pack_price")
        Part.Classification -> listOf("classification")
    }

    /**
     * Each file proves itself by the table it exists for: the static file by products, the changing
     * file by interaction pairs, the logos file by its logo rows, the leaflet file by leaflet blobs. Only the static file
     * carries `build_info`, so that marker is checked where it exists and the row count is the test
     * that works for all three. The sha256 is the real check; this one catches a file that is our
     * shape but the wrong file, which is what a mislabelled upload looks like.
     */
    private fun isOurDatabase(handle: DbHandle, part: Part): Boolean {
        val tables = requiredTables(part)
        return tables.any { table ->
            try {
                handle.rawQuery("SELECT count(*) FROM $table", null).use { c ->
                    c.moveToFirst() && c.getLong(0) > 0L
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    /** Hashes the compressed bytes on their way through, so no second pass over the file is needed. */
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
    class Stream(val input: InputStream, val contentLength: Long, private val onClose: (() -> Unit)? = null) {
        fun close() {
            try { input.close() } finally { onClose?.invoke() }
        }
        inline fun <T> use(block: (Stream) -> T): T = try { block(this) } finally { close() }
    }

    /**
     * The two requests this object makes, behind an interface so the failure paths can be exercised
     * in a JVM test without a network: a 404, a body that stops halfway, a body that is not the
     * codec it claims, a sha256 that does not match.
     */
    interface Transport {
        fun text(url: String): String?
        fun open(url: String): Stream?

        /**
         * The same file, from [from] bytes in. Null when the transport cannot resume (the default),
         * and the caller then restarts the file from zero rather than trusting a short body.
         */
        fun openRange(url: String, from: Long): Stream? = null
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
            return Stream(c.inputStream, c.contentLengthLong) { c.disconnect() }
        }

        /**
         * A Range request for the rest of the file. A 206 answers it; a 200 means the server ignored
         * the header and is sending the whole file again, which is not a resume, so that answer is
         * refused and the caller restarts from zero. The stream's length is what is left, so progress
         * stays in the same unit as the version file states.
         */
        override fun openRange(url: String, from: Long): Stream? {
            val c = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("Range", "bytes=$from-")
            }
            if (c.responseCode != 206) {
                c.disconnect()
                return null
            }
            return Stream(c.inputStream, c.contentLengthLong) { c.disconnect() }
        }
    }
}
