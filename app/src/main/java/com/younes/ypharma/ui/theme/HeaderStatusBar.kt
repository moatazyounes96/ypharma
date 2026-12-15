package com.younes.ypharma.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.RadialGradient
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.SweepGradient
import androidx.compose.ui.graphics.luminance

/**
 * The colour the window's status bar takes while a header is on screen.
 *
 * He asked on 15 Dec for the system status bar to take the app header's colour. The app has one
 * status bar and several headers, and every header already paints its own colour (the navy band, the
 * theme's header colour, the detail page's header), with the band extending behind the status bar
 * through `statusBarsPadding()`. So the header that is actually at the top edge reports its own
 * colour here, and [YpharmaTheme] applies it to the window. A screen with no header reports nothing
 * and gets the page background, which is what sits behind the bar there.
 *
 * A stack rather than one value: a header can compose inside another (a dialog over a screen, a
 * nested scroll), and the inner one disposing must not take the outer one's colour with it.
 */
object HeaderStatusBar {
    private val stack = mutableStateListOf<Color>()

    /** The colour the top-most header asked for, or null when no header is showing. */
    val current: Color? get() = stack.lastOrNull()

    fun push(color: Color) {
        stack.add(color)
    }

    fun pop(color: Color) {
        stack.remove(color)
    }
}

/**
 * Icons on the bar are chosen by the bar's own brightness, not by the theme's dark flag: a light
 * header in a dark theme is a real combination here, and white icons on it would be invisible.
 */
internal fun statusBarWantsDarkIcons(background: Color): Boolean = background.luminance() > 0.5f

/** Call from a header with the exact colour it paints. Cleared when the header leaves. */
@Composable
fun HeaderStatusBarColor(color: Color) {
    DisposableEffect(color) {
        HeaderStatusBar.push(color)
        onDispose { HeaderStatusBar.pop(color) }
    }
}

/**
 * A header that paints a brush rather than a colour: the four-token headers and the detail page's
 * header are brushes, and most of them are a solid one. The bar takes the brush's first stop, which
 * is the top edge for a gradient that starts at the top - the only shape those headers use.
 */
@Composable
fun HeaderStatusBarColor(brush: Brush) {
    val fallback = LocalAppTheme.current.bgPage
    val color = when (brush) {
        is SolidColor -> brush.value
        is LinearGradient -> brush.colors.firstOrNull() ?: fallback
        is RadialGradient -> brush.colors.firstOrNull() ?: fallback
        is SweepGradient -> brush.colors.firstOrNull() ?: fallback
        else -> fallback
    }
    HeaderStatusBarColor(color)
}
