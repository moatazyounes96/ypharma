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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

private val DexCycleLight = listOf(
    PdBrandColors.DexBlue,
    PdBrandColors.MintEmerald,
    PdBrandColors.AmberSpark,
    PdBrandColors.Violet,
)

private val DexCycleDark = listOf(
    PdBrandColors.DexBlueLight,
    PdBrandColors.MintEmerald,
    PdBrandColors.AmberSpark,
    PdBrandColors.VioletLight,
)

/**
 * The pharmadex. wordmark, drawn in code to match the approved brand mockup:
 * - Font: Poppins Bold (`font-weight: 700`), `letter-spacing: -0.04em`, forced LTR.
 * - "pharma" uses Deep Plum (#1A1033) on light surfaces and White (#FFFFFF) on dark/plum surfaces.
 * - "dex." (letters + circular baseline dot) cycles smoothly every 6s ease-in-out through:
 *   Light: #2663EA -> #00C897 -> #F49E0C -> #8B5CF6 -> #2663EA
 *   Dark:  #6A92FD -> #00C897 -> #F49E0C -> #A78BFA -> #6A92FD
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
    val stops = if (dark) DexCycleDark else DexCycleLight

    val transition = rememberInfiniteTransition(label = "pdxDexCycle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pdxDexPhase",
    )
    val seg = phase.toInt().coerceIn(0, 3)
    val segFrac = FastOutSlowInEasing.transform((phase - seg).coerceIn(0f, 1f))
    val accent = lerp(stops[seg], stops[(seg + 1) % 4], segFrac)

    val dotSizeDp = (sizeSp * 0.22f).coerceAtLeast(5f).dp
    val dotGapDp = (sizeSp * 0.07f).dp
    val dotBottomDp = (sizeSp * 0.14f).dp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, verticalAlignment = Alignment.Bottom) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = ink)) { append("pharma") }
                    withStyle(SpanStyle(color = accent)) { append("dex") }
                },
                style = TextStyle(
                    fontFamily = PdFont.Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = sizeSp.sp,
                    lineHeight = sizeSp.sp,
                    letterSpacing = (-0.04).em,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(dotGapDp))
            Box(
                Modifier
                    .padding(bottom = dotBottomDp)
                    .size(dotSizeDp)
                    .clip(CircleShape)
                    .background(accent)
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
