package com.younes.pharmadex.data

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A short, timestamped record of what the app actually did, written where the user can hand it over.
 *
 * Why this exists: a search that never returns on one phone cannot be diagnosed from a screenshot,
 * and the same build answers in under a second on the host. This writes the few facts that separate
 * the possible causes - how long the pack took to open, whether an encryption migration ran on the
 * search path, how long each query tier took and how many rows it returned - to a file in the app's
 * own cache, and the settings screen shares that file in one tap.
 *
 * It never records what the user typed beyond the query length, never a price, never an account.
 */
object PdTrace {

    @Volatile private var dir: File? = null
    private val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private const val MAX_BYTES = 512 * 1024L
    private const val FILE = "trace.log"

    fun init(ctx: Context) {
        if (dir != null) return
        dir = runCatching { File(ctx.applicationContext.cacheDir, "diagnostics").apply { mkdirs() } }.getOrNull()
        // A launch that dies before any screen must still leave a record: without this, "it does not
        // work" and "it crashed" look identical from here.
        runCatching {
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                note(
                    "crash",
                    (error::class.java.simpleName + ": " + error.message + "\n" +
                        error.stackTraceToString().take(3000)),
                )
                previous?.uncaughtException(thread, error)
            }
        }
    }

    /** The file the settings screen shares, or null before [init]. */
    fun file(): File? {
        val d = dir ?: return null
        val f = File(d, FILE)
        if (!f.exists()) runCatching { f.writeText("") }
        return f
    }

    @Synchronized
    fun note(tag: String, msg: String) {
        val line = "${stamp.format(Date())}  $tag  $msg"
        Log.i("PdTrace", "$tag $msg")
        val d = dir ?: return
        runCatching {
            val f = File(d, FILE)
            // Keep the newest lines: a log that grows without end is one more thing that can stall a phone.
            if (f.length() > MAX_BYTES) f.writeText("")
            f.appendText(line + "\n")
        }
    }

    fun start(tag: String, what: String = ""): Long {
        note(tag, if (what.isEmpty()) "start" else "start $what")
        return System.currentTimeMillis()
    }

    fun done(tag: String, t0: Long, extra: String = "") {
        val ms = System.currentTimeMillis() - t0
        note(tag, "done ${ms}ms" + if (extra.isEmpty()) "" else " $extra")
    }
}
