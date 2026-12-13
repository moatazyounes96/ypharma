package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.younes.ypharma.ui.components.YpTestStatusBarInset

/**
 * The font scale a shot renders at, beside the inset hook the same shots already use.
 *
 * The harness pinned the status-bar inset but never the font scale, so no frame could show the
 * app at a large font, which is one of the two bug classes the QA sweep keeps finding on a real
 * phone and never in a frame. Nothing here reaches the shipped app: it is a composition local in
 * the test source set plus a density override, so a screen class renders at 1.3 or 2.0 by wrapping
 * its content in [YpShotSurface] and touching no app code.
 *
 * The override is a [Density] carrying the frame's own density and the requested fontScale, which
 * is exactly what the platform does when the user raises the system font size: dp stays put and sp
 * grows. Scaling a whole layout by a factor would have moved the insets and the paddings too, which
 * is not the defect being hunted.
 */
internal val YpTestFontScale = compositionLocalOf { 1f }

/** Renders [content] at [fontScale], leaving the density alone. */
@Composable
internal fun ShotFontScale(fontScale: Float = YpTestFontScale.current, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density = density.density, fontScale = fontScale)) {
        content()
    }
}

/**
 * The whole shot surface: the status-bar inset the frames already control, and the font scale.
 *
 * Existing classes keep calling `CompositionLocalProvider(YpTestStatusBarInset provides 0.dp)`
 * unchanged; a class that wants a large-font frame wraps its screen in this instead, and passes the
 * scale it is proving.
 */
@Composable
internal fun YpShotSurface(
    inset: Dp = 0.dp,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        YpTestStatusBarInset provides inset,
        YpTestFontScale provides fontScale,
    ) {
        ShotFontScale(fontScale, content)
    }
}
