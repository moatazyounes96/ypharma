package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The two colours a product photo lends its own background: a vibrant swatch for the glow and a dark
 * one for the base. Vibrant comes first because a medicine box is mostly white, and the dominant
 * swatch would be white too.
 *
 * The same pair drives the preview window and the pack shot in the hero, so the two can never drift
 * apart: his ask of 23 Dec 2026 was one glow component used in both places.
 */
@Composable
internal fun rememberPhotoGlow(bitmap: android.graphics.Bitmap?): Pair<Color, Color> {
    var glow by remember(bitmap) { mutableStateOf(Color(0xFF444444)) }
    var base by remember(bitmap) { mutableStateOf(Color(0xFF1A1A1A)) }
    LaunchedEffect(bitmap) {
        if (bitmap == null) return@LaunchedEffect
        val picked = withContext(Dispatchers.Default) {
            val palette = runCatching { Palette.from(bitmap).generate() }.getOrNull()
            val glowRgb = palette?.vibrantSwatch?.rgb
                ?: palette?.lightVibrantSwatch?.rgb
                ?: palette?.dominantSwatch?.rgb
                ?: 0xFF444444.toInt()
            val baseRgb = palette?.darkMutedSwatch?.rgb
                ?: palette?.darkVibrantSwatch?.rgb
                ?: 0xFF1A1A1A.toInt()
            Color(glowRgb) to Color(baseRgb)
        }
        glow = picked.first
        base = picked.second
    }
    val animatedGlow by animateColorAsState(glow, tween(600), label = "photoGlow")
    val animatedBase by animateColorAsState(base, tween(600), label = "photoBase")
    return animatedGlow to animatedBase
}

/**
 * A product photo on its own palette glow: the base is the photo's dark swatch, the light is its
 * vibrant one, and both are drawn **inside** [shape] so the glow can never reach the name beside it.
 *
 * This is the preview window's treatment, extracted so the hero's pack shot uses the same component
 * rather than a second, near-copy of it (his ask, 23 Dec 2026). At the hero's 56dp the same paint
 * reads as a lit square behind the pack; at full screen it is the panel behind the zoomed photo.
 */
@Composable
internal fun PdPhotoGlow(
    bitmap: android.graphics.Bitmap?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    content: @Composable BoxScope.() -> Unit,
) {
    val (animatedGlow, animatedBase) = rememberPhotoGlow(bitmap)
    Box(
        modifier
            .clip(shape)
            .background(animatedBase)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(animatedBase.copy(alpha = 0.6f), Color(0xFF121010)),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedGlow.copy(alpha = 0.85f),
                            animatedGlow.copy(alpha = 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(x = size.width * 0.25f, y = size.height * 0.18f),
                        radius = size.width * 0.9f,
                    ),
                )
            },
        content = content,
    )
}
