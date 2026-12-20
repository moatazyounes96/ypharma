package com.younes.pharmadex

/**
 * Frames-only switch for the home slider.
 *
 * The screenshot harness launches the app with
 * `am start -n com.younes.pharmadex/.MainActivity -e slide_variant wide|narrow|empty`, so every
 * variant that has to be looked at before this ships can be rendered from one build:
 * "wide" is the one-card-plus-peek width, "narrow" (or anything else) is the two-up width, and
 * "empty" makes the slider read as if the table had no rows.
 *
 * Debug builds only: a release build ignores the extra, so it can never change what a user sees.
 */
object HomeSlideDebug {
    @Volatile var variant: String = ""

    fun apply(intent: android.content.Intent?) {
        if (!BuildConfig.DEBUG) return
        variant = intent?.getStringExtra("slide_variant").orEmpty()
        // One line per launch: the frames leg proves the extra reached the app instead of photographing
        // the default rail twice and calling it a pair.
        android.util.Log.i("PdSlide", "variant=" + variant.ifEmpty { "default" })
    }
}
