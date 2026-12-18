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
 * - Mint Emerald #00C897 - the positive/confirm accent.
 * - Amber Spark #F49E0C - the warning/attention accent.
 */
object PdBrandColors {
    val DeepPlum = Color(0xFF1A1033)
    val DexBlue = Color(0xFF2663EA)
    val DexBlueLight = Color(0xFF6A92FD)
    val MintEmerald = Color(0xFF00C897)
    val AmberSpark = Color(0xFFF49E0C)

}

/**
 * The pharmadex wordmark, drawn in code.
 *
 * "pharma" takes the surface's ink (white on a dark or plum surface, Deep Plum on a light one) and
 * "dex." takes the accent (Dex Blue Light on dark, Dex Blue on light) - the letters and the full
 * stop are one colour, by his decision on 19 Dec 2026, so the dot no longer cycles. Drawn rather
 * than shipped as artwork: there is one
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
                .background(accent)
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
