package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The pharmadex Obsidian Charcoal + pd brand palette:
 * - Obsidian Charcoal (#111318) - primary dark surface, headers, launcher icon base & light-mode ink.
 * - Electric Sky (#0EA5E9 / #0284C7) - start of the `p` gradient and primary interactive accent.
 * - Aqua Cyan (#14B8C4 / #22D3EE) - bridge between `p` and `d`.
 * - Vitality Mint (#10B981 / #34D399) - upper `d` stem and safe/positive accent.
 * - Fresh Lime (#84CC16 / #A3E635) - lower `d` bowl and signature vibrancy stop.
 * - Ocean Shadow (#204C81) - translucent inner lower arc of `p`.
 */
object PdBrandColors {
    val Obsidian = Color(0xFF111318)
    val DeepPlum = Color(0xFF111318)       // Alias preserved for source compatibility -> Obsidian Charcoal
    val OceanShadow = Color(0xFF204C81)
    val SkyBlue = Color(0xFF0EA5E9)
    val AquaCyan = Color(0xFF14B8C4)
    val VitalityMint = Color(0xFF34D399)
    val FreshLime = Color(0xFF84CC16)

    // Preserved legacy token names mapped cleanly to the new brand spectrum
    val DexBlue = Color(0xFF0284C7)
    val DexBlueLight = Color(0xFF38BDF8)
    val MintEmerald = Color(0xFF14B8C4)
    val AmberSpark = Color(0xFF34D399)
    val Violet = Color(0xFF84CC16)
    val VioletLight = Color(0xFFA3E635)
}

private val DexGradientLight = listOf(
    PdBrandColors.DexBlue,
    PdBrandColors.AquaCyan,
    Color(0xFF10B981),
    PdBrandColors.FreshLime,
    PdBrandColors.DexBlue,
)

private val DexGradientDark = listOf(
    PdBrandColors.DexBlueLight,
    Color(0xFF22D3EE),
    PdBrandColors.VitalityMint,
    Color(0xFFA3E635),
    PdBrandColors.DexBlueLight,
)

/**
 * Pure-Compose geometric `pd` monogram drawn with uniform monoline strokes, flat terminals,
 * layered translucent inner curve on `p`, and the signature sky-blue -> cyan -> lime gradient.
 */
@Composable
fun PdMonogramMark(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = size * 1.18f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = h * 0.165f
        val r = h * 0.275f

        val pCx = w * 0.31f
        val pCy = h * 0.56f
        val dCx = w * 0.69f
        val dCy = h * 0.56f

        val pShadowBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF173B66), PdBrandColors.OceanShadow),
            start = Offset(pCx - r, pCy),
            end = Offset(pCx + r, pCy + r),
        )
        val pBrush = Brush.linearGradient(
            colors = listOf(PdBrandColors.SkyBlue, PdBrandColors.AquaCyan),
            start = Offset(pCx - r, pCy - r),
            end = Offset(pCx - r, h * 0.94f),
        )
        val dBrush = Brush.linearGradient(
            colors = listOf(PdBrandColors.AquaCyan, PdBrandColors.VitalityMint, PdBrandColors.FreshLime),
            start = Offset(dCx - r, dCy - r),
            end = Offset(dCx + r, dCy + r),
        )

        // 1. Subtle layered lower arc of `p`
        drawArc(
            brush = pShadowBrush,
            startAngle = 38f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = Offset(pCx - r, pCy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )

        // 2. Main open-bowl `p` arc + vertical descending stem
        drawArc(
            brush = pBrush,
            startAngle = 180f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(pCx - r, pCy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        drawLine(
            brush = pBrush,
            start = Offset(pCx - r, pCy),
            end = Offset(pCx - r, h * 0.94f),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt,
        )

        // 3. Geometric `d` bowl + tall ascending stem
        drawArc(
            brush = dBrush,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(dCx - r, dCy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
        )
        drawLine(
            brush = dBrush,
            start = Offset(dCx + r, dCy),
            end = Offset(dCx + r, h * 0.06f),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt,
        )
    }
}

/**
 * The pharmadex wordmark with the preserved 6s sliding gradient animation on `dex`
 * and optional geometric `pd` monogram beside it.
 */
@Composable
fun PdWordmark(
    sizeSp: Float = 26f,
    onNavy: Boolean = false,
    onDark: Boolean = false,
    showTagline: Boolean = false,
    arabic: Boolean = false,
    showMark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val dark = onNavy || onDark || theme.isDark
    val ink = if (dark) Color.White else PdBrandColors.Obsidian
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
    val density = LocalDensity.current
    val span = with(density) { (sizeSp * 5.4f).sp.toPx() }
    val dexBrush = Brush.linearGradient(
        colors = stops,
        start = Offset(-span * shift, 0f),
        end = Offset(span * (2.8f - shift), 0f),
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (showMark) {
                PdMonogramMark(size = (sizeSp * 1.06f).dp)
                Spacer(Modifier.width((sizeSp * 0.34f).dp))
            }
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = ink)) { append("pharma") }
                    withStyle(SpanStyle(brush = dexBrush)) { append("dex") }
                },
                style = TextStyle(
                    fontFamily = PdFont.Wordmark,
                    fontWeight = FontWeight.Bold,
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
 * Large stacked hero lockup for auth, recovery and one-time-code screens.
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
        PdMonogramMark(size = 54.dp)
        Spacer(Modifier.height(14.dp))
        PdWordmark(
            sizeSp = 38f,
            onDark = onDark,
            showTagline = false,
            arabic = arabic,
            showMark = false,
        )
    }
}
