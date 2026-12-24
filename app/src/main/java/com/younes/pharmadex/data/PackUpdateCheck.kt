package com.younes.pharmadex.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Looks for a newer data pack when the app opens.
 *
 * One small request per live pack against its version file - the same request the Updates screen
 * makes, and the same CDN the app is allowed to talk to. It never downloads anything on its own: a
 * person's data allowance is not the app's to spend, so the answer is a flag the home screen shows
 * as a slim banner, and the download itself stays a deliberate tap (owner's decision through main,
 * 24 Dec 2026). The manual check on the Updates screen keeps working exactly as before.
 *
 * Throttled to once every six hours, so opening the app ten times a day is still one check.
 */
object PackUpdateCheck {

    private const val PREFS = "pack_update_check"
    private const val KEY_AT = "checked_at"
    private const val KEY_NEWER = "newer"
    private const val WINDOW_MS = 6L * 60L * 60L * 1000L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** True when the last check found a pack newer than the copy on this phone. */
    fun newerPending(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_NEWER, false)

    /** Cleared by the Updates screen once it has pulled everything. */
    fun clear(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_NEWER, false).apply()
    }

    /**
     * Runs the check, unless one ran within the window and [force] is false. Blocking; call off the
     * main thread. Any failure is "no answer", which leaves the flag as it was: an offline phone must
     * not be told its data is current, and must not be told it is stale either.
     */
    suspend fun run(ctx: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        if (!force && now - p.getLong(KEY_AT, 0L) < WINDOW_MS) return@withContext p.getBoolean(KEY_NEWER, false)
        var newer = false
        var answered = false
        for (part in DeviceDb.LIVE_PARTS) {
            when (val r = DeviceDb.check(ctx, part)) {
                is DeviceDb.Check.Newer -> {
                    newer = true
                    answered = true
                    break
                }
                DeviceDb.Check.UpToDate -> answered = true
                DeviceDb.Check.Failed -> Unit
            }
        }
        if (answered) p.edit().putLong(KEY_AT, now).putBoolean(KEY_NEWER, newer).apply()
        p.getBoolean(KEY_NEWER, false)
    }
}
