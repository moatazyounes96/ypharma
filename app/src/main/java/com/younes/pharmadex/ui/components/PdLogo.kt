package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The pharmadex. brand palette.
 *
 * - Deep Plum #1A1033 - primary surface: headers, hero bands, launcher icon background.
 * - Dex Blue #2663EA - primary accent on light surfaces.
 * - Dex Blue Light #6A92FD - lifted accent on dark/plum surfaces.
 * - Mint Emerald #00C897 - positive/confirm accent & cycle stop 2.
 * - Amber Spark #F49E0C - warning/attention accent & cycle stop 3.
 * - Violet #8B5CF6 / #A78BFA - cycle stop 4 on light / dark surfaces.
 */
object PdBrandColors {
    val DeepPlum = Color(0xFF1A1033)
    val DexBlue = Color(0xFF2663EA)
    val DexBlueLight = Color(0xFF6A92FD)
    val MintEmerald = Color(0xFF00C897)
    val AmberSpark = Color(0xFFF49E0C)
    val Violet = Color(0xFF8B5CF6)
    val VioletLight = Color(0xFFA78BFA)
}

private val DexGradientLight = listOf(
    PdBrandColors.DexBlue,
    PdBrandColors.MintEmerald,
    PdBrandColors.AmberSpark,
    PdBrandColors.Violet,
    PdBrandColors.DexBlue,
)

private val DexGradientDark = listOf(
    PdBrandColors.DexBlueLight,
    PdBrandColors.MintEmerald,
    PdBrandColors.AmberSpark,
    PdBrandColors.VioletLight,
    PdBrandColors.DexBlueLight,
)

/**
 * The pharmadex wordmark, drawn in code to the owner's final spec (19 Dec 2026):
 * - lowercase "pharmadex", no trailing dot, Quicksand Bold 700 (`licenses/OFL-Quicksand.txt`),
 *   `letter-spacing: -0.03em`, forced LTR so an Arabic screen cannot reverse the two halves.
 * - "pharma" is one colour: Deep Plum (#1A1033) on light surfaces, White on the dark header and
 *   in the dark themes.
 * - "dex" carries one horizontal gradient that slides behind the letters: a Float `shift` runs 0f ->
 *   1f over 6s and back, and the brush's start and end move with it, so the colours travel across
 *   the letters instead of being swapped per letter. Same five stops in both themes; only the first
 *   and last shift to the lighter blue a dark surface needs.
 *
 * The mark used to end on a circular baseline dot; it was removed on the owner's instruction
 * (19 Dec 2026) and `ApprovedBehaviourGuardTest` fails the build if it comes back.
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
    val stops = if (dark) DexGradientDark else DexGradientLight
    val transition = rememberInfiniteTransition(label = "pdxDexGradient")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pdxDexShift",
    )
    // The gradient's travel is measured from the mark's own size, so it slides at the same visual
    // speed at 24sp in a header and at 44sp on the splash.
    val density = LocalDensity.current
    val span = with(density) { (sizeSp * 5.4f).sp.toPx() }
    val dexBrush = Brush.linearGradient(
        colors = stops,
        start = Offset(-span * shift, 0f),
        end = Offset(span * (2.8f - shift), 0f),
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, verticalAlignment = Alignment.Bottom) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = ink)) { append("pharma") }
                    withStyle(SpanStyle(brush = dexBrush)) { append("dex") }
                },
                style = TextStyle(
                    fontFamily = PdFont.Wordmark,
                    // Quicksand Regular, the weight of the icon's letterforms (Moa, 20 Dec 2026).
                    fontWeight = FontWeight.Normal,
                    fontSize = sizeSp.sp,
                    lineHeight = sizeSp.sp,
                    letterSpacing = (-0.03).em,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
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
