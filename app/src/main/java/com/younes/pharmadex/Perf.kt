package com.younes.pharmadex

import android.os.Process
import android.os.SystemClock
import android.util.Log

/**
 * Three timestamps on the paths the owner judges the app by, so "it feels fast" becomes a number.
 *
 * Every mark is milliseconds since this process started, which is the same zero `am start -W` uses,
 * so a log line and the platform's own launch figure can be read side by side. Debug builds only:
 * a release build compiles every call away.
 */
internal object Perf {
    private const val TAG = "PdPerf"
    private val start = Process.getStartElapsedRealtime()
    private val marks = java.util.Collections.synchronizedMap(LinkedHashMap<String, Long>())

    fun mark(name: String) {
        if (!BuildConfig.DEBUG) return
        val t = SystemClock.elapsedRealtime() - start
        val first = marks.put(name, t) == null
        if (first) Log.i(TAG, "$name t=$t")
    }

    private val pending = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /**
     * Start of an interval, at the moment the user did the thing that starts it: the keystroke, the
     * tap. Paired with [end] this answers "how long from my key to a row", which is the question
     * behind "it should be fast" - the marks above answer a different one, how far into the process
     * each step landed.
     */
    fun begin(name: String) {
        if (!BuildConfig.DEBUG) return
        pending[name] = SystemClock.elapsedRealtimeNanos()
    }

    /** End of an interval: one line, in milliseconds, then the interval is forgotten. */
    fun end(name: String) {
        if (!BuildConfig.DEBUG) return
        val t0 = pending.remove(name) ?: return
        val ms = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000.0
        Log.i(TAG, "span " + name + " " + String.format(java.util.Locale.US, "%.1f", ms) + "ms")
    }

    /** A number that belongs with a span, such as how many rows the scan looked at. */
    fun note(name: String, value: Int) {
        if (!BuildConfig.DEBUG) return
        Log.i(TAG, "value " + name + " " + value)
    }

    /** The whole set, one line, for a reader who wants the picture rather than the sequence. */
    fun dump(what: String) {
        if (!BuildConfig.DEBUG) return
        Log.i(TAG, "$what " + marks.entries.joinToString(" ") { "${it.key}=${it.value}" })
    }
}
