package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The pharmadex brand palette.
 *
 * - Deep Plum #1A1033 - the primary surface: headers, hero bands, the launcher icon's background.
 * - Dex Blue #2663EA - the primary accent on light surfaces, and the "dex" half of the wordmark.
 * - Dex Blue Light #6A92FD - the same accent lifted for dark surfaces, where #2663EA sinks into black.
 * - Mint Emerald #00C897 - the mark's dot and the positive/confirm accent.
 * - Amber Spark #F49E0C - the first colour the dot cycles through.
 */
object PdBrandColors {
    val DeepPlum = Color(0xFF1A1033)
    val DexBlue = Color(0xFF2663EA)
    val DexBlueLight = Color(0xFF6A92FD)
    val MintEmerald = Color(0xFF00C897)
    val AmberSpark = Color(0xFFF49E0C)

    /** The four colours the wordmark's dot moves through, in this order, without a visible jump. */
    val DotCycle = listOf(AmberSpark, MintEmerald, DexBlueLight, Color(0xFF8B5CF6))
}

/**
 * One full turn through [PdBrandColors.DotCycle], then round again.
 *
 * A single float drives it: `t` walks 0..1 over the whole loop, and the colour is the lerp between
 * the two neighbouring stops, so the change is continuous instead of four hard switches.
 */
@Composable
private fun rememberDotColor(): Color {
    val transition = rememberInfiniteTransition(label = "wordmark-dot")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wordmark-dot-position",
    )
    val stops = PdBrandColors.DotCycle
    val scaled = t * stops.size
    val index = scaled.toInt().coerceIn(0, stops.size - 1)
    val fraction = scaled - index
    return lerp(stops[index], stops[(index + 1) % stops.size], fraction)
}

/**
 * The pharmadex wordmark, drawn in code.
 *
 * "pharma" takes the surface's ink (white on a dark or plum surface, Deep Plum on a light one) and
 * "dex" takes the accent (Dex Blue Light on dark, Dex Blue on light), followed by the brand dot,
 * which cycles through the four brand colours. Drawn rather than shipped as artwork: there is one
 * definition of the mark, so the header, the splash, the login hero and the PDF report cannot drift
 * apart, and nothing of the previous identity survives in `res/`.
 *
 * [showTagline] is kept so existing call sites keep compiling; the mark carries no tagline.
 */
@Composable
fun PdWordmark(
    sizeSp: Float = 26f,
    onNavy: Boolean = false,
    onDark: Boolean = false,
    showTagline: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val dark = onNavy || onDark || theme.isDark
    val ink = if (dark) Color.White else PdBrandColors.DeepPlum
    val accent = if (dark) PdBrandColors.DexBlueLight else PdBrandColors.DexBlue
    val dot = rememberDotColor()

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = ink)) { append("pharma") }
                withStyle(SpanStyle(color = accent)) { append("dex") }
            },
            fontFamily = PdFont.Quicksand,
            fontWeight = FontWeight.Bold,
            fontSize = sizeSp.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width((sizeSp * 0.10f).dp))
        Box(
            Modifier
                .size((sizeSp * 0.17f).dp)
                .clip(CircleShape)
                .background(dot)
        )
    }
}

/**
 * Large hero mark for the splash, login, recovery and one-time-code screens.
 */
@Composable
fun PdHeroLogo(
    onDark: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PdWordmark(
            sizeSp = 46f,
            onDark = onDark,
            showTagline = false,
            arabic = arabic
        )
    }
}
