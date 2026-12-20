package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
import com.younes.pharmadex.R
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The pharmadex Obsidian Charcoal + pd brand palette, taken from the owner's charcoal kit
 * (20 Dec 2026) by sampling the delivered PNGs, not by eye:
 * - Obsidian Charcoal (#111318) - primary dark surface, headers, launcher icon base and light-mode ink.
 * - Electric Sky (#15A1F8) - bluest pixel of the `pd` monogram in pd-app-icon-charcoal-1024.
 * - Aqua Cyan (#23B3BE) - the middle of the same monogram, where `p` meets `d`.
 * - Vitality Mint (#45C48C) - the measured midpoint between the cyan and the green.
 * - Fresh Lime (#64D262) - greenest pixel of the same monogram.
 * - Ocean Shadow (#204C81) - translucent inner lower arc of `p`.
 */
object PdBrandColors {
    val Obsidian = Color(0xFF111318)
    val DeepPlum = Color(0xFF111318)       // Alias preserved for source compatibility -> Obsidian Charcoal
    val OceanShadow = Color(0xFF204C81)
    val SkyBlue = Color(0xFF15A1F8)
    val AquaCyan = Color(0xFF23B3BE)
    val VitalityMint = Color(0xFF45C48C)
    val FreshLime = Color(0xFF64D262)

    // Preserved legacy token names mapped cleanly to the new brand spectrum
    val DexBlue = Color(0xFF0B79C4)
    val DexBlueLight = Color(0xFF15A1F8)
    val MintEmerald = Color(0xFF23B3BE)
    val AmberSpark = Color(0xFF45C48C)
    val Violet = Color(0xFF45C48C)
    val VioletLight = Color(0xFF64D262)
}

// The charcoal kit's wordmark carries the gradient on `dex` only. Measured across that word in
// pharmadex-wordmark-transparent-for-dark-bg.png: teal to lime (20 Dec 2026).
private val DexGradient = listOf(
    Color(0xFF2EB2BF),
    Color(0xFF33C09D),
    Color(0xFF53C766),
    Color(0xFF91CB43),
)

/** How the `pd` mark is drawn: the kit's blue-to-lime gradient, or its white counterpart. */
enum class PdMonogramTone { Colour, WhiteGradient }

/**
 * Pure-Compose geometric `pd` monogram drawn with uniform monoline strokes, flat terminals,
 * layered translucent inner curve on `p`, and the signature sky-blue -> cyan -> lime gradient.
 */
@Composable
fun PdMonogramMark(
    size: Dp = 28.dp,
    tone: PdMonogramTone = PdMonogramTone.Colour,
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

        // The monochrome tone is a gradient too, not a flat white: the kit's mark runs light to
        // dark along its own axis, and the white copy follows the same axis so it reads as the same
        // drawing (Moa, 20 Dec 2026).
        val whiteGradient = tone == PdMonogramTone.WhiteGradient
        val pShadowBrush = if (whiteGradient) Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f)),
            start = Offset(pCx - r, pCy),
            end = Offset(pCx + r, pCy + r),
        ) else Brush.linearGradient(
            colors = listOf(Color(0xFF173B66), PdBrandColors.OceanShadow),
            start = Offset(pCx - r, pCy),
            end = Offset(pCx + r, pCy + r),
        )
        val pBrush = if (whiteGradient) Brush.linearGradient(
            colors = listOf(Color.White, Color.White.copy(alpha = 0.62f)),
            start = Offset(pCx - r, pCy - r),
            end = Offset(pCx - r, h * 0.94f),
        ) else Brush.linearGradient(
            colors = listOf(PdBrandColors.SkyBlue, PdBrandColors.AquaCyan),
            start = Offset(pCx - r, pCy - r),
            end = Offset(pCx - r, h * 0.94f),
        )
        val dBrush = if (whiteGradient) Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.50f)),
            start = Offset(dCx - r, dCy - r),
            end = Offset(dCx + r, dCy + r),
        ) else Brush.linearGradient(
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
 * The pharmadex wordmark, drawn from the owner's own art: white on dark surfaces, ink on light ones.
 * [sizeSp] sets its height, so a caller keeps working in the units it always used.
 */
@Composable
fun PdWordmark(
    sizeSp: Float = 26f,
    onNavy: Boolean = false,
    onDark: Boolean = false,
    showTagline: Boolean = false,
    arabic: Boolean = false,
    showMark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val dark = onNavy || onDark || theme.isDark
    // The owner's own wordmark files, not a drawn line: the white-on-navy art on dark surfaces and
    // the ink art on light ones (Moa, 20 Dec 2026). Each is a real-alpha PNG at every density, so it
    // stays crisp at any height the screen gives it.
    val art = if (dark) R.drawable.pharmadex_wordmark_dark else R.drawable.pharmadex_wordmark_light
    // Each art keeps its own width-to-height ratio, so the box the image is drawn in has exactly the
    // art's shape: the wordmark can never be stretched, at any height a screen asks for.
    val artRatio = if (dark) 1588f / 253f else 1196f / 223f
    val artHeight = (sizeSp * 0.94f).dp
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
            Image(
                painter = painterResource(art),
                contentDescription = "pharmadex",
                modifier = Modifier.height(artHeight).width(artHeight * artRatio),
                contentScale = ContentScale.Fit,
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
        PdWordmark(
            sizeSp = 38f,
            onDark = onDark,
            showTagline = false,
            arabic = arabic,
            showMark = false,
        )
    }
}
