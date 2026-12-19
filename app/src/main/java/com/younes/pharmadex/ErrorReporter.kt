package com.younes.pharmadex

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.TextStyle
import com.younes.pharmadex.ui.theme.PdColor
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Queues user-initiated error reports locally and delivers them to the admin
 * platform (pharmadex.kineticegypt.com) once the device is online. Failure
 * screens only ever show a generic "database connection failed" message;
 * technical details travel inside the report only.
 */
object ErrorReporter {
    private const val PREFS = "error_reports_queue"
    private const val KEY = "queue"
    private val ENDPOINT = BuildConfig.AUTH_URL.trimEnd('/') + "/rest/v1/rpc/submit_error_report"
    private const val MAX_QUEUED = 50
    private const val MAX_COMMENT = 2000

    private val lock = Any()
    @Volatile private var lastAutoKey: String? = null
    @Volatile private var lastAutoAt: Long = 0L
    private val executor = java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var installed = false
    @Volatile var currentScreen: String = "app"

    private enum class DeliverStatus { SENT, DROP_PERMANENT, RETRY_LATER }

    private fun buildReport(appCtx: Context, screen: String, comment: String, error: String, source: String): JSONObject =
        JSONObject()
            .put("id", java.util.UUID.randomUUID().toString())
            .put("app_version", appVersion(appCtx))
            .put("time", isoNow())
            .put("screen", screen.take(80))
            .put("comment", if (source == "user") comment.take(MAX_COMMENT) else "")
            .put("device", deviceInfo())
            .put("source", source)
            .put(
                "error", when {
                    source == "auto-crash" -> "uncaught_exception"
                    source != "user" && error.isNotBlank() -> error
                    else -> "database_connection_failed"
                }
            )

    fun enqueue(ctx: Context, screen: String, comment: String, error: String, source: String = "user") {
        val appCtx = ctx.applicationContext
        if (source == "auto-crash") {
            val fp = Build.FINGERPRINT
            if (fp != null && fp.lowercase(Locale.US).contains("robolectric")) return
            // Best-effort persist without acquiring the shared lock (prevents deadlock if the crashing thread holds it).
            runCatching {
                val arr = load(appCtx)
                arr.put(buildReport(appCtx, screen, "", "", source))
                while (arr.length() > MAX_QUEUED) arr.remove(0)
                save(appCtx, arr)
            }
            return
        }
        executor.execute {
            if (source != "user") {
                val fp = Build.FINGERPRINT
                if (fp != null && fp.lowercase(Locale.US).contains("robolectric")) return@execute
                val key = screen + "|" + source
                val nowMs = System.currentTimeMillis()
                synchronized(lock) {
                    if (key == lastAutoKey && nowMs - lastAutoAt < 5 * 60 * 1000L) return@execute
                    lastAutoKey = key
                    lastAutoAt = nowMs
                }
            }
            val report = buildReport(appCtx, screen, comment, error, source)
            synchronized(lock) {
                val arr = load(appCtx)
                arr.put(report)
                while (arr.length() > MAX_QUEUED) arr.remove(0)
                save(appCtx, arr)
            }
            flushPendingSync(appCtx)
        }
    }

    fun installCrashCapture(ctx: Context) {
        synchronized(lock) {
            if (installed) return
            installed = true
        }
        val appCtx = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try { enqueue(appCtx, currentScreen, "", "", "auto-crash") } catch (_: Throwable) { }
            if (previous != null) previous.uncaughtException(thread, throwable)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    fun flushPending(ctx: Context) {
        val appCtx = ctx.applicationContext
        executor.execute { flushPendingSync(appCtx) }
    }

    private fun flushPendingSync(appCtx: Context) {
        val snapshot = synchronized(lock) { load(appCtx) }
        for (i in 0 until snapshot.length()) {
            val report = snapshot.getJSONObject(i)
            val status = try { deliver(report) } catch (_: Exception) { DeliverStatus.RETRY_LATER }
            if (status == DeliverStatus.RETRY_LATER) break
            // Remove both SENT and permanent 4xx rejections so one malformed report never blocks the queue.
            synchronized(lock) {
                val current = load(appCtx)
                val keep = JSONArray()
                for (j in 0 until current.length()) {
                    val row = current.getJSONObject(j)
                    if (row.optString("id") != report.optString("id")) keep.put(row)
                }
                save(appCtx, keep)
            }
        }
    }

    private fun deliver(report: JSONObject): DeliverStatus {
        val body = JSONObject()
            .put("p_app_version", report.optString("app_version"))
            .put("p_screen", report.optString("screen"))
            .put("p_kind", report.optString("source", "user"))
            .put("p_device", report.optString("device"))
            .put("p_comment", report.optString("comment"))
            .put("p_error", report.optString("error"))
            .toString()
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            when {
                code in 200..299 -> DeliverStatus.SENT
                code in 400..499 && code != 408 && code != 429 -> DeliverStatus.DROP_PERMANENT
                else -> DeliverStatus.RETRY_LATER
            }
        } finally { conn.disconnect() }
    }

    private fun load(ctx: Context): JSONArray = try {
        JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]")
    } catch (_: Exception) { JSONArray() }

    private fun save(ctx: Context, arr: JSONArray) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).commit()
    }

    private fun appVersion(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "unknown"
    } catch (_: Exception) { "unknown" }

    private fun isoNow(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    private fun deviceInfo(): String =
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
}

private val MutedText: Color get() = PdColor.Navy.copy(alpha = 0.65f)

/** Generic localized failure message: never leaks host names or stack details. */
fun dbFailureMessage(arabic: Boolean): String =
    if (arabic) "فشل الاتصال بقاعدة البيانات" else "Database connection failed"

/** Dialog asking for an optional comment, then queues the report for delivery. */
@Composable
fun ReportErrorDialog(
    arabic: Boolean,
    screen: String,
    error: String,
    onDismiss: () -> Unit
) {
    var comment by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                .border(1.dp, PdColor.Border, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (arabic) "الإبلاغ عن خطأ" else "Report a problem",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PdColor.Navy)
            )
            Text(
                if (arabic) "اكتب تعليقًا (اختياري) وسيصل البلاغ لفريق الإدارة عند توفر الإنترنت."
                else "Add a comment (optional). The report reaches the admin team once you are back online.",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = MutedText)
            )
            BasicTextField(
                value = comment,
                onValueChange = { if (it.length <= 2000) comment = it },
                textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = PdColor.Navy),
                cursorBrush = SolidColor(PdColor.Navy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    
                    .border(1.dp, PdColor.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp)).clickable { onDismiss() }.padding(horizontal = 16.dp, vertical = 8.dp)
                ) { Text(if (arabic) "إلغاء" else "Cancel", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MutedText)) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(PdColor.NavyFill)
                        .clickable {
                            ErrorReporter.enqueue(ctx, screen, comment, error)
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) { Text(if (arabic) "إرسال" else "Send", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)) }
            }
        }
    }
}
