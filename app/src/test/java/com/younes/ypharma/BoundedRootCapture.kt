package com.younes.ypharma

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.github.takahirom.roborazzi.captureRoboImage

import androidx.compose.ui.test.onRoot

private val boundedEnabled get() = System.getProperty("boundedCapture") == "true"

/**
 * Runs the work a paused clock would otherwise strand. LaunchedEffect bodies and repository loads
 * are dispatched to the main looper; with autoAdvance off nothing drains it, so a screen stayed on
 * its loading state, and the endless spinner that comes with it, for the whole test.
 */
internal fun drainShotLooper(times: Int = 4) {
    val shadow = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
    repeat(times) { shadow.idle() }
}
internal typealias ShotRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

// Test setup is bounded, but semantic actions and assertions still use the normal Compose APIs.
internal fun ShotRule.setShotContent(content: @Composable () -> Unit) {
    if (!boundedEnabled) { setContent(content); return }
    mainClock.autoAdvance = false
    runOnUiThread {
        activity.setContentView(ComposeView(activity).apply { setContent(content) })
    }
    drainShotLooper()
    repeat(5) { mainClock.advanceTimeByFrame() }
    drainShotLooper()
    runOnUiThread { layoutShotHost() }
}

private fun ShotRule.layoutShotHost(): android.view.View {
    val root = activity.window.decorView
    val width = root.width.takeIf { it > 0 } ?: activity.resources.displayMetrics.widthPixels
    val height = root.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels
    check(width > 0 && height > 0) { "No visible host to capture" }
    val exact = android.view.View.MeasureSpec.EXACTLY
    root.measure(android.view.View.MeasureSpec.makeMeasureSpec(width, exact), android.view.View.MeasureSpec.makeMeasureSpec(height, exact))
    root.layout(0, 0, width, height)
    return root
}

internal fun ShotRule.captureShotFrame(path: String) {
    if (!boundedEnabled) { onRoot().captureRoboImage(path); return }
    val original = mainClock.autoAdvance
    mainClock.autoAdvance = false
    try {
        repeat(5) { mainClock.advanceTimeByFrame() }
        drainShotLooper()
        val bitmap = runOnUiThread {
            val root = layoutShotHost()
            val container = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
            val view = container.getChildAt(0) as? ComposeView ?: error("No Compose host to capture")
            check(view.childCount > 0 && view.width > 0 && view.height > 0) { "Compose host did not compose/layout" }
            val location = IntArray(2)
            view.getLocationInWindow(location)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                canvas.translate(-location[0].toFloat(), -location[1].toFloat())
                root.draw(canvas)
            }
        }
        try { bitmap.captureRoboImage(path) } finally { bitmap.recycle() }
    } finally {
        mainClock.autoAdvance = original
    }
}
