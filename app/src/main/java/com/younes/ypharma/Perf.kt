package com.younes.ypharma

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
    private const val TAG = "YpPerf"
    private val start = Process.getStartElapsedRealtime()
    private val marks = LinkedHashMap<String, Long>()

    fun mark(name: String) {
        if (!BuildConfig.DEBUG) return
        val t = SystemClock.elapsedRealtime() - start
        val first = marks.put(name, t) == null
        if (first) Log.i(TAG, "$name t=$t")
    }

    /** The whole set, one line, for a reader who wants the picture rather than the sequence. */
    fun dump(what: String) {
        if (!BuildConfig.DEBUG) return
        Log.i(TAG, "$what " + marks.entries.joinToString(" ") { "${it.key}=${it.value}" })
    }
}
