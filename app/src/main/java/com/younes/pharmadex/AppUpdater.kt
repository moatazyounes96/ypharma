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

    fun installedVersionCode(ctx: Context): Long = try {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    } catch (_: Exception) { 0L }

    fun installedVersionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    } catch (_: Exception) { "" }

    /** Blocking. Call off the main thread. */
    fun check(ctx: Context): Check {
        val url = BuildConfig.AUTH_URL.trimEnd('/') +
            "/rest/v1/app_versions?select=*&is_active=eq.true&order=version_code.desc&limit=1"
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
                setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
            }
            try {
                if (conn.responseCode !in 200..299) return Check.Failed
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
        } catch (_: Exception) { Check.Failed }
    }

    /** One published version with its release notes, newest first. */
    data class ReleaseInfo(val versionName: String, val notesEn: String?, val notesAr: String?)

    /** Blocking. Call off the main thread. Empty list when offline or the server refuses. */
    fun changelog(ctx: Context, limit: Int = 12): List<ReleaseInfo> {
        val url = BuildConfig.AUTH_URL.trimEnd('/') +
            "/rest/v1/app_versions?select=version_name,notes_en,notes_ar&is_active=eq.true&order=version_code.desc&limit=" + limit
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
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
            if (!sameSigner(ctx, out)) { out.delete(); return Download.WrongSignature }
            Download.Ready(out)
        } catch (_: Exception) { out.delete(); Download.Failed }
    }

    /**
     * Fail-closed signer check: verifies the downloaded APK shares a SHA-256 signing certificate
     * with the currently installed app on all supported API levels (26+).
     */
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
    fun openInstallPermission(ctx: Context) {
        val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".provider", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
