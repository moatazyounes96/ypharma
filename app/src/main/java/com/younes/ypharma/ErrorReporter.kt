package com.younes.ypharma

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
import com.younes.ypharma.ui.theme.YpColor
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
 * platform (ypharma.kineticegypt.com) once the device is online. Failure
 * screens only ever show a generic "database connection failed" message;
 * technical details travel inside the report only.
 */
object ErrorReporter {
    private const val PREFS = "error_reports_queue"
    private const val KEY = "queue"
    private const val ENDPOINT = "https://ypharma.kineticegypt.com/api/report_error.php"
    private const val TOKEN = "66660758a24c8e1d8669794b0b9e10b2" // anti-spam token, not a credential
    private const val MAX_QUEUED = 50
    private const val MAX_COMMENT = 2000

    @Volatile private var flushing = false

    fun enqueue(ctx: Context, screen: String, comment: String, error: String, source: String = "user") {
        val appCtx = ctx.applicationContext
        val report = JSONObject()
            .put("app_version", appVersion(appCtx))
            .put("time", isoNow())
            .put("screen", screen)
            .put("comment", comment.take(MAX_COMMENT))
            .put("device", deviceInfo())
            .put("source", source)
            .put("error", error.take(1000))
        synchronized(this) {
            val arr = load(appCtx)
            // skip if an identical report (same screen + error) is already queued
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                if (r.optString("screen") == screen && r.optString("error") == error.take(1000)) return
            }
            arr.put(report)
            while (arr.length() > MAX_QUEUED) arr.remove(0)
            save(appCtx, arr)
        }
        flushPending(appCtx)
    }

    /** Automatic crash capture: queues a report for any uncaught exception, then chains. */
    fun installCrashCapture(ctx: Context) {
        val appCtx = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                enqueue(
                    appCtx,
                    screen = "crash",
                    comment = "",
                    error = "${thread.name}: ${throwable.javaClass.simpleName}: ${throwable.message}",
                    source = "auto-crash"
                )
            } catch (_: Exception) { }
            previous?.uncaughtException(thread, throwable)
        }
    }

    /** Try to deliver every queued report. Safe to call often; no-op while offline. */
    fun flushPending(ctx: Context) {
        val appCtx = ctx.applicationContext
        if (flushing) return
        Thread {
            synchronized(this) {
                if (flushing) return@Thread
                flushing = true
            }
            try {
                val arr = load(appCtx)
                if (arr.length() == 0) return@Thread
                val remaining = JSONArray()
                var changed = false
                for (i in 0 until arr.length()) {
                    val ok = try { deliver(arr.getJSONObject(i)) } catch (_: Exception) { false }
                    if (ok) changed = true else remaining.put(arr.getJSONObject(i))
                }
                if (changed) synchronized(this) { save(appCtx, remaining) }
            } finally {
                flushing = false
            }
        }.start()
    }

    private fun deliver(report: JSONObject): Boolean {
        val body = JSONObject(report.toString()).put("token", TOKEN).toString()
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }

    private fun load(ctx: Context): JSONArray = try {
        JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
    } catch (_: Exception) { JSONArray() }

    private fun save(ctx: Context, arr: JSONArray) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    private fun appVersion(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "unknown"
    } catch (_: Exception) { "unknown" }

    private fun isoNow(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    private fun deviceInfo(): String =
        "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
}

private val MutedText: Color get() = YpColor.Navy.copy(alpha = 0.65f)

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
                .background(YpColor.Surface)
                .border(1.dp, YpColor.Border, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (arabic) "الإبلاغ عن خطأ" else "Report a problem",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = YpColor.Navy)
            )
            Text(
                if (arabic) "اكتب تعليقًا (اختياري) وسيصل البلاغ لفريق الإدارة عند توفر الإنترنت."
                else "Add a comment (optional). The report reaches the admin team once you are back online.",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = MutedText)
            )
            BasicTextField(
                value = comment,
                onValueChange = { if (it.length <= 2000) comment = it },
                textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = YpColor.Navy),
                cursorBrush = SolidColor(YpColor.NavyFill),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(YpColor.Bg)
                    .border(1.dp, YpColor.Border, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp)).clickable { onDismiss() }.padding(horizontal = 16.dp, vertical = 8.dp)
                ) { Text(if (arabic) "إلغاء" else "Cancel", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MutedText)) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(18.dp)).background(YpColor.NavyFill)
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
