package com.younes.pharmadex

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * The two-press exit at a tab root.
 *
 * His report, 25 Dec 2026: the second press showed the prompt again instead of leaving the app. The
 * cause was not this logic but the way the activity was found - LocalContext is often a
 * ContextThemeWrapper, so `as? Activity` returned null and nothing happened. The window lives here,
 * as a plain object, so the state machine can be tested without an Activity.
 */
internal class DoubleBackExit(private val windowMs: Long = 2500L) {

    private var armedAt: Long? = null

    /** True when this press should leave the app; false when it only arms (or re-arms) the window. */
    fun onRootBack(nowMs: Long): Boolean {
        val at = armedAt
        if (at != null && nowMs - at in 0..windowMs) {
            armedAt = null
            return true
        }
        armedAt = nowMs
        return false
    }

    fun isArmed(nowMs: Long): Boolean = armedAt?.let { nowMs - it in 0..windowMs } ?: false
}

/** The Activity behind whatever wrapper the composition handed us. */
internal fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? Activity
}
