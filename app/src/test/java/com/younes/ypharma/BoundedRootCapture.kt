package com.younes.ypharma

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.github.takahirom.roborazzi.captureRoboImage

// Probe only. Rule.setContent and SemanticsNodeInteraction.captureRoboImage both wait for idle.
internal fun AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>.captureBoundedRoot(
    path: String,
    extraFixtureMillis: Long = 0,
    content: @Composable () -> Unit,
) {
    val original = mainClock.autoAdvance
    mainClock.autoAdvance = false
    try {
        lateinit var view: ComposeView
        runOnUiThread {
            view = ComposeView(activity).apply { setContent(content) }
            activity.setContentView(view)
        }
        repeat(5) { mainClock.advanceTimeByFrame() }
        if (extraFixtureMillis > 0) mainClock.advanceTimeBy(extraFixtureMillis)
        val bitmap = runOnUiThread {
            val root = activity.window.decorView
            val width = root.width.takeIf { it > 0 } ?: activity.resources.displayMetrics.widthPixels
            val height = root.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels
            check(width > 0 && height > 0) { "No visible host to capture" }
            // Explicit traversal is needed in Robolectric; it does not draw a real window.
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY))
            root.layout(0, 0, width, height)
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
