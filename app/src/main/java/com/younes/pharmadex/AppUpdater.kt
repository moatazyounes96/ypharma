package com.younes.pharmadex

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.younes.pharmadex.data.DeviceDb
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** One published build, read from the public app_versions table. */
data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val notesEn: String?,
    val notesAr: String?
)

/**
 * In-app update: check the app_versions table, download the APK, verify its SHA-256 and that it
 * is signed with the same certificate as the installed app, then hand it to the system installer.
 * Android 10 has no silent install, so the user taps Install once.
 */
object AppUpdater {
    sealed class Check {
        data class Available(val update: AppUpdate) : Check()
        object UpToDate : Check()
        object Failed : Check()
    }

    private const val UPDATE_PREFS = "app_update_ready"
    private const val KEY_READY_VERSION = "ready_version"
    private const val KEY_READY_SHA = "ready_sha"

    fun installedVersionCode(ctx: Context): Long = try {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    } catch (_: Exception) { 0L }

    fun installedVersionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (_: Exception) { "" }

    /** Blocking. Call off the main thread. */
    fun check(ctx: Context): Check {
        // Busted, like every version read: a cached answer here is an update card that never offers
        // the build that was just published, which is the shape of the report that came in on
        // 23 Dec 2026 (the version files answered three publishes old without a query).
        // No cache-busting query parameter here: this is a PostgREST endpoint, and PostgREST reads
        // every unknown query parameter as a column filter, so "&v=<ts>" made the request a 400 and
        // the section always answered "Could not check for updates" (QA round on 1.0.119,
        // 24 Dec 2026). The no-cache headers below are what keep the answer fresh.
        val url =
            BuildConfig.AUTH_URL.trimEnd('/') +
                "/rest/v1/app_versions?select=*&is_active=eq.true&order=version_code.desc&limit=1"
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
            }
            try {
                if (conn.responseCode !in 200..299) return checkViaCdn(ctx)
                val arr = JSONArray(conn.inputStream.bufferedReader().readText())
                if (arr.length() == 0) return Check.UpToDate
                val o: JSONObject = arr.getJSONObject(0)
                val u = AppUpdate(
                    versionCode = o.getLong("version_code"),
                    versionName = o.optString("version_name"),
                    apkUrl = resolveApkUrl(o.getString("apk_url")),
                    sha256 = o.getString("sha256").lowercase(java.util.Locale.US),
                    sizeBytes = o.optLong("size_bytes", 0L),
                    notesEn = o.optString("notes_en").takeIf { it.isNotBlank() && it != "null" },
                    notesAr = o.optString("notes_ar").takeIf { it.isNotBlank() && it != "null" }
                )
                // Only https links to our own allowlisted hosts are accepted.
                if (!isAllowedApkUrl(u.apkUrl)) return Check.Failed
                if (u.versionCode > installedVersionCode(ctx)) Check.Available(u) else Check.UpToDate
            } finally { conn.disconnect() }
        } catch (_: Exception) { checkViaCdn(ctx) }
    }

    /**
     * The same published row, from the CDN instead of the database.
     *
     * A network that blocks the Supabase host used to end the check at "could not check", with no
     * card and nothing to press (owner, 24 Dec 2026). The publisher now writes versions.json beside
     * the packs, carrying the fields this check reads, so a blocked host still offers the build.
     * Nothing here is trusted more than the row: the same allowlist, the same signature check on
     * download, and a manifest that will not parse is still a failed check.
     */
    private fun checkViaCdn(ctx: Context): Check {
        val url = DeviceDb.WORKER_BASE.trimEnd('/') + "/versions.json"
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
            }
            try {
                if (conn.responseCode !in 200..299) return Check.Failed
                val text = conn.inputStream.bufferedReader().readText()
                val arr = if (text.trimStart().startsWith("[")) JSONArray(text)
                          else JSONObject(text).optJSONArray("versions") ?: JSONArray()
                if (arr.length() == 0) return Check.Failed
                val best = (0 until arr.length()).map { arr.getJSONObject(it) }
                    .filter { it.optBoolean("is_active", true) }
                    .maxByOrNull { it.optLong("version_code", 0L) } ?: return Check.Failed
                val u = AppUpdate(
                    versionCode = best.getLong("version_code"),
                    versionName = best.optString("version_name"),
                    apkUrl = resolveApkUrl(best.getString("apk_url")),
                    sha256 = best.getString("sha256").lowercase(java.util.Locale.US),
                    sizeBytes = best.optLong("size_bytes", 0L),
                    notesEn = best.optString("notes_en").takeIf { it.isNotBlank() && it != "null" },
                    notesAr = best.optString("notes_ar").takeIf { it.isNotBlank() && it != "null" }
                )
                if (!isAllowedApkUrl(u.apkUrl)) return Check.Failed
                if (u.versionCode > installedVersionCode(ctx)) Check.Available(u) else Check.UpToDate
            } finally { conn.disconnect() }
        } catch (_: Exception) { Check.Failed }
    }

    /** The published manifest the fallback reads, as a link a person can open when all else fails. */
    val CDN_MANIFEST_URL: String = DeviceDb.WORKER_BASE.trimEnd('/') + "/versions.json"

    /** One published version with its release notes, newest first. */
    data class ReleaseInfo(val versionName: String, val notesEn: String?, val notesAr: String?)

    /** Blocking. Call off the main thread. Empty list when offline or the server refuses. */
    fun changelog(ctx: Context, limit: Int = 12): List<ReleaseInfo> {
        // Same rule as [check]: no query-parameter cache bust on a PostgREST URL.
        val url =
            BuildConfig.AUTH_URL.trimEnd('/') +
                "/rest/v1/app_versions?select=version_name,notes_en,notes_ar&is_active=eq.true&order=version_code.desc&limit=" + limit
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val arr = JSONArray(conn.inputStream.bufferedReader().readText())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ReleaseInfo(
                        versionName = o.optString("version_name"),
                        notesEn = o.optString("notes_en").takeIf { it.isNotBlank() && it != "null" },
                        notesAr = o.optString("notes_ar").takeIf { it.isNotBlank() && it != "null" }
                    )
                }.filter { it.versionName.isNotBlank() }
            } finally { conn.disconnect() }
        } catch (_: Exception) { emptyList() }
    }

    sealed class Download {
        data class Ready(val file: File) : Download()
        object HashMismatch : Download()
        object WrongSignature : Download()
        /**
         * The downloaded archive could not be read at all, which is not the same answer as "its
         * signature is someone else's": the first says the phone could not open the file, the second
         * says it opened it and the key differs. The check used to fold both into WrongSignature, and
         * on 19 Dec 2026 that told him his correctly signed 1.0.4 was signed with another key.
         */
        object UnreadableArchive : Download()
        object Failed : Download()
    }

    /**
     * The row's apk_url, with a bare path resolved against the host that actually serves the file.
     *
     * 1.0.1313's row carried "releases/pharmadex-1.0.1313.apk" rather than a URL. Everything below
     * refuses a value that is not an absolute https link to an allowlisted host, so the app read a
     * published build as "no update" and the updates page showed nothing to download: the tap opened
     * the page, the check failed, and no card and no button ever appeared (owner, 18 Dec 2026).
     *
     * The base is the one the database packs are fetched from - the same R2 bucket behind the Worker
     * - so a relative path resolves to the file the publisher meant. An absolute URL is returned
     * untouched, whatever its host, so the allowlist below still has the only say about it.
     */
    internal fun resolveApkUrl(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return t
        if (t.startsWith("https://", true) || t.startsWith("http://", true)) return t
        return DeviceDb.WORKER_BASE.trimEnd('/') + "/" + t.trimStart('/')
    }

    private const val MAX_APK_BYTES = 100L * 1024L * 1024L

    /** Blocking. [onProgress] gets (downloaded, total) bytes; total can be 0 when unknown. */
    internal fun isAllowedApkUrl(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        return try {
            val parsed = URL(url)
            if (!parsed.userInfo.isNullOrEmpty()) return false
            val host = parsed.host.lowercase(java.util.Locale.US)
            val authHost = try { URL(BuildConfig.AUTH_URL).host.lowercase(java.util.Locale.US) } catch (_: Exception) { "" }
            host == "pharmadex.kineticegypt.com" ||
                host == "cdn.pharmadex.workers.dev" ||
                (authHost.isNotEmpty() && host == authHost)
        } catch (_: Exception) {
            false
        }
    }

    private fun openCheckedConnection(startUrl: String): HttpURLConnection {
        var current = startUrl
        repeat(4) {
            if (!isAllowedApkUrl(current)) throw SecurityException("Disallowed redirect host")
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 20000
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location") ?: run {
                    conn.disconnect()
                    throw SecurityException("Redirect missing Location")
                }
                conn.disconnect()
                current = URL(URL(current), loc).toString()
            } else {
                return conn
            }
        }
        throw SecurityException("Too many redirects")
    }

    /**
     * Keep a verified download for the next time the app is opened.
     *
     * The file was written into the cache and the page reset to idle on the next launch, so a person
     * who downloaded an update and closed the app before installing fetched the whole 30 MB again
     * (user crawl, 21 Dec 2026). A verified file now moves into the app's own storage, keyed by the
     * version it belongs to, and is reused only when the version and the hash still match.
     */
    fun keepReady(ctx: Context, u: AppUpdate, file: File): File? = try {
        val dir = File(ctx.filesDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val dest = File(dir, "pharmadex-" + u.versionCode + ".apk")
        val moved = file.renameTo(dest) ||
            runCatching { file.copyTo(dest, overwrite = true); file.delete(); true }.getOrDefault(false)
        if (moved) {
            ctx.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_READY_VERSION, u.versionCode)
                .putString(KEY_READY_SHA, u.sha256)
                .apply()
            dest
        } else null
    } catch (_: Exception) {
        null
    }

    /** The kept file for this version, or null when there is none or it belongs to another build. */
    fun readyFile(ctx: Context, u: AppUpdate): File? {
        return try {
            val p = ctx.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            if (p.getLong(KEY_READY_VERSION, 0L) != u.versionCode) return null
            if (!p.getString(KEY_READY_SHA, "").equals(u.sha256, ignoreCase = true)) return null
            File(File(ctx.filesDir, "updates"), "pharmadex-" + u.versionCode + ".apk")
                .takeIf { it.isFile && it.length() > 0L }
        } catch (_: Exception) {
            null
        }
    }

    fun download(ctx: Context, u: AppUpdate, onProgress: (Long, Long) -> Unit): Download {
        val url = resolveApkUrl(u.apkUrl)
        if (!isAllowedApkUrl(url)) return Download.Failed
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "pharmadex-update.apk")
        return try {
            val conn = openCheckedConnection(url)
            val md = MessageDigest.getInstance("SHA-256")
            try {
                if (conn.responseCode !in 200..299) return Download.Failed
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: u.sizeBytes
                if (total > MAX_APK_BYTES) return Download.Failed
                var done = 0L
                var lastTick = 0L
                conn.inputStream.use { input ->
                    out.outputStream().use { os ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            done += n
                            if (done > MAX_APK_BYTES) throw SecurityException("APK exceeds max allowed size")
                            os.write(buf, 0, n); md.update(buf, 0, n)
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 150) { lastTick = now; onProgress(done, total) }
                        }
                    }
                }
                onProgress(done, total)
            } finally { conn.disconnect() }
            val hex = md.digest().joinToString("") { "%02x".format(java.util.Locale.US, it) }
            if (hex != u.sha256.lowercase(java.util.Locale.US)) { out.delete(); return Download.HashMismatch }
            when (signerCheck(ctx, out)) {
                SignerCheck.MATCH -> Download.Ready(out)
                SignerCheck.MISMATCH -> { out.delete(); Download.WrongSignature }
                SignerCheck.UNREADABLE -> { out.delete(); Download.UnreadableArchive }
            }
        } catch (_: Exception) { out.delete(); Download.Failed }
    }

    /**
     * Fail-closed signer check: verifies the downloaded APK shares a SHA-256 signing certificate
     * with the currently installed app on all supported API levels (26+).
     */
    internal enum class SignerCheck { MATCH, MISMATCH, UNREADABLE }

    /**
     * The three answers the signer check can give, and they are three different things to say.
     *
     * The installed app's own certificates come from PackageManager, which always answers for the
     * running package. The downloaded APK's certificates are read out of its own APK Signing Block
     * here, in this process, instead of asking PackageManager to parse a file that sits in this app's
     * private cache: on Android 10+ the package parser runs in the system server and can come back
     * with nothing for a path it cannot open, and that "nothing" was reported as a signature
     * mismatch on a file that was signed with the same key as the app (main, 19 Dec 2026).
     */
    internal fun signerCheck(ctx: Context, apk: File): SignerCheck {
        val mine = installedSignerDigests(ctx) ?: return SignerCheck.UNREADABLE
        val theirs = apkSignerDigests(apk) ?: return SignerCheck.UNREADABLE
        if (mine.isEmpty() || theirs.isEmpty()) return SignerCheck.UNREADABLE
        return if (mine.any { m -> theirs.any { t -> m.contentEquals(t) } }) SignerCheck.MATCH
        else SignerCheck.MISMATCH
    }

    @Suppress("DEPRECATION")
    private fun installedSignerDigests(ctx: Context): List<ByteArray>? = try {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
                   else PackageManager.GET_SIGNATURES
        val sigs = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageInfo(ctx.packageName, flag).signingInfo?.apkContentsSigners
        else pm.getPackageInfo(ctx.packageName, flag).signatures
        sigs?.map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()) }
    } catch (_: Exception) {
        null
    }

    private fun le32(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or ((b[o + 3].toInt() and 0xFF) shl 24)

    private fun le64(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 7 downTo 0) v = (v shl 8) or (b[o + i].toLong() and 0xFF)
        return v
    }

    /**
     * The SHA-256 of every certificate in the APK's v2/v3 signing block, or null when the file
     * carries no block this reader understands. The block sits immediately before the central
     * directory; its entries are length-prefixed pairs and the two ids below are the v2 and v3
     * signature schemes, which are what Android verifies on the API levels this app supports.
     */
    internal fun apkSignerDigests(apk: File): List<ByteArray>? {
        return try {
            java.io.RandomAccessFile(apk, "r").use { raf ->
                val len = raf.length()
                if (len < 32) return null
                val tailLen = minOf(len, 65_536L).toInt()
                val tail = ByteArray(tailLen)
                raf.seek(len - tailLen)
                raf.readFully(tail)
                var eocd = -1
                for (i in tailLen - 22 downTo 0) {
                    if (tail[i] == 'P'.code.toByte() && tail[i + 1] == 'K'.code.toByte() &&
                        tail[i + 2] == 5.toByte() && tail[i + 3] == 6.toByte()
                    ) { eocd = i; break }
                }
                if (eocd < 0) return null
                val cdOffset = le32(tail, eocd + 16).toLong() and 0xFFFFFFFFL
                if (cdOffset < 32 || cdOffset > len) return null
                val footer = ByteArray(24)
                raf.seek(cdOffset - 24)
                raf.readFully(footer)
                val magic = String(footer, 8, 16, Charsets.US_ASCII)
                if (magic != "APK Sig Block 42") return null
                val blockSize = le64(footer, 0)
                val start = cdOffset - blockSize - 8
                if (start < 0 || blockSize > 8L * 1024 * 1024) return null
                val block = ByteArray((blockSize + 8).toInt())
                raf.seek(start)
                raf.readFully(block)
                val out = ArrayList<ByteArray>()
                var off = 8
                val end = block.size - 24
                while (off + 12 <= end) {
                    val pairLen = le64(block, off)
                    if (pairLen < 4L || off + 8 + pairLen > block.size.toLong()) break
                    val id = le32(block, off + 8).toLong()
                    val value = block.copyOfRange(off + 12, (off + 8 + pairLen).toInt())
                    if (id == 0x7109871aL || id == 0xf05368c0L) {
                        out.addAll(certsInSigningBlockValue(value))
                    }
                    off += (8 + pairLen).toInt()
                }
                out.ifEmpty { null }
            }
        } catch (_: Exception) {
            null
        }
    }

    /** signers -> signer -> signed data -> (digests, certificates); certificates is what we want. */
    private fun certsInSigningBlockValue(value: ByteArray): List<ByteArray> {
        fun readLenPrefixed(b: ByteArray, off: Int): Pair<ByteArray, Int> {
            if (off + 4 > b.size) return ByteArray(0) to b.size
            val n = le32(b, off)
            if (n < 0 || off + 4 + n > b.size) return ByteArray(0) to b.size
            return b.copyOfRange(off + 4, off + 4 + n) to (off + 4 + n)
        }
        return try {
            val (signers, _) = readLenPrefixed(value, 0)
            val (signer, _) = readLenPrefixed(signers, 0)
            val (signedData, _) = readLenPrefixed(signer, 0)
            val (_, afterDigests) = readLenPrefixed(signedData, 0)
            val (certSeq, _) = readLenPrefixed(signedData, afterDigests)
            val out = ArrayList<ByteArray>()
            var p = 0
            while (p < certSeq.size) {
                val (cert, next) = readLenPrefixed(certSeq, p)
                if (cert.isEmpty() || next <= p) break
                out.add(MessageDigest.getInstance("SHA-256").digest(cert))
                p = next
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    internal fun sameSigner(ctx: Context, apk: File): Boolean = try {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
                   else PackageManager.GET_SIGNATURES
        val mine = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageInfo(ctx.packageName, flag).signingInfo?.apkContentsSigners
        else pm.getPackageInfo(ctx.packageName, flag).signatures
        val theirs = if (Build.VERSION.SDK_INT >= 28)
            pm.getPackageArchiveInfo(apk.absolutePath, flag)?.signingInfo?.apkContentsSigners
        else pm.getPackageArchiveInfo(apk.absolutePath, flag)?.signatures
        if (mine.isNullOrEmpty() || theirs.isNullOrEmpty()) false
        else {
            fun set(a: Array<android.content.pm.Signature>) =
                a.map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).toList() }.toSet()
            set(mine).intersect(set(theirs)).isNotEmpty()
        }
    } catch (_: Exception) {
        false
    }

    fun canInstall(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    /** Opens the "allow installs from this app" screen (needed once). */
    /**
     * The published update page on the CDN, for a check that could not answer at all.
     *
     * A failed check used to leave one sentence and a button that re-ran the same failing call
     * (owner, 24 Dec 2026). This page lists the published builds and downloads them, so the person
     * has somewhere to go even when the database host is unreachable from their network.
     */
    fun openUpdatesPage(ctx: Context) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(DeviceDb.WORKER_BASE.trimEnd('/') + "/updates.html"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) { }
    }

    fun openInstallPermission(ctx: Context) {
        val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }

    /**
     * Hand the downloaded APK to the system installer. True when the installer was opened.
     *
     * He reported the tap doing nothing: the button went back to «تحميل التحديث» and then stopped
     * answering, which is what a thrown exception inside the click handler looks like (his round of
     * 20 Dec 2026). Every way this can fail is answered here instead of thrown: a missing file, a
     * provider path that does not resolve, and no activity that will take the intent.
     */
    fun install(ctx: Context, apk: File): Boolean {
        if (!apk.exists() || apk.length() <= 0L) return false
        val uri = try {
            FileProvider.getUriForFile(ctx, ctx.packageName + ".provider", apk)
        } catch (e: Exception) {
            android.util.Log.w("PdUpdate", "install: no content uri for ${apk.name}: ${e.message}")
            return false
        }
        // ACTION_INSTALL_PACKAGE is what the platform documents for a package archive and is what
        // the installer app on these devices answers; ACTION_VIEW stays as the fallback for the
        // builds where it is the only one that resolves.
        val intents = listOf(
            Intent(Intent.ACTION_INSTALL_PACKAGE)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (i in intents) {
            try {
                ctx.startActivity(i)
                return true
            } catch (e: Exception) {
                android.util.Log.w("PdUpdate", "install: ${i.action} refused: ${e.message}")
            }
        }
        return false
    }
}
