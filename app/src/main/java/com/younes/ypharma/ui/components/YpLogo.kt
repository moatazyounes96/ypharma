package com.younes.ypharma.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.ypharma.R
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpFont

/**
 * ypharma brand colors (approved 2024 rebrand palette):
 * - Navy 800: #132A4E (letter 'y', headers)
 * - Emerald 600: #0E9F66 (word 'pharma', underline bar)
 */
object YpBrandColors {
    val Navy = Color(0xFF132A4E)
    val Emerald = Color(0xFF0E9F66)
}

/**
 * Official ypharma Logo Icon:
 * Pure standalone letter "y" matching the official brand logo down to the millimeter.
 */
@Composable
fun YpLogoY(
    size: Dp = 44.dp,
    onDark: Boolean = false,
    color: Color? = null,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ypharma_y_logo),
        contentDescription = "y",
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

/**
 * Compatibility alias for YpEmblem using the official "y" logo
 */
@Composable
fun YpEmblem(
    size: Dp = 44.dp,
    primaryColor: Color = YpColor.Mint,
    secondaryColor: Color = YpColor.Navy,
    glowEffect: Boolean = false,
    modifier: Modifier = Modifier
) {
    YpLogoY(size = size, modifier = modifier)
}

/**
 * Draws the wordmark's underline bar and the small bandage at its right end
 * (the bandage matches the launcher icon mark).
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWordmarkBar(
    res: TextLayoutResult,
    textLength: Int,
    fontSizePx: Float,
    onDark: Boolean
) {
    val startX = res.getHorizontalPosition(1, true) + fontSizePx * 0.01f
    val endX = res.getHorizontalPosition(textLength, true) - fontSizePx * 0.02f
    val barH = fontSizePx * 0.125f
    val barTop = res.getLineBottom(0) + fontSizePx * 0.012f
    val barBrush = if (onDark) {
        Brush.horizontalGradient(listOf(Color(0xFF2FBF87), Color(0xFF7FE3B8)))
    } else {
        Brush.horizontalGradient(
            0.0f to Color(0xFF0E9F66),
            0.78f to Color(0xFF41C48E),
            1.0f to Color(0xFF6FD7A6)
        )
    }
    drawRoundRect(
        brush = barBrush,
        topLeft = Offset(startX, barTop),
        size = Size(endX - startX, barH),
        cornerRadius = CornerRadius(barH / 2f)
    )

    // Small bandage at the bar's right end, tilted like the app-icon bandage
    val bw = fontSizePx * 0.25f
    val bh = fontSizePx * 0.106f
    val cx = endX + fontSizePx * 0.02f
    val cy = barTop + barH / 2f
    withTransform({
        rotate(degrees = -18f, pivot = Offset(cx, cy))
    }) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFE3C19A), Color(0xFFD3AC7D))),
            topLeft = Offset(cx - bw / 2f, cy - bh / 2f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bh * 0.45f)
        )
        drawRoundRect(
            color = Color(0xFFC99F6E),
            topLeft = Offset(cx - bw / 2f, cy - bh / 2f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bh * 0.45f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = fontSizePx * 0.018f)
        )
        val pw = bw * 0.35f
        val ph = bh * 0.66f
        drawRoundRect(
            color = Color(0xFFECD0AB),
            topLeft = Offset(cx - pw / 2f, cy - ph / 2f),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(ph * 0.28f)
        )
    }
}

/**
 * Gradient wordmark text ("y" + "pharma") drawn in code with the approved
 * gradients, underline bar and bandage end-mark. Replaces the old bitmap assets.
 */
@Composable
fun YpGradientWordmark(
    fontSize: TextUnit = 26.sp,
    onDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val yBrush = if (onDark) {
        Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDCE6F5)))
    } else {
        Brush.linearGradient(
            0.0f to Color(0xFF0F2038),
            0.55f to Color(0xFF132A4E),
            1.0f to Color(0xFF24407A)
        )
    }
    val pharmaBrush = if (onDark) {
        Brush.linearGradient(
            0.0f to Color(0xFF2FBF87),
            0.6f to Color(0xFF4FD39C),
            1.0f to Color(0xFF7FE3B8)
        )
    } else {
        Brush.linearGradient(
            0.0f to Color(0xFF0A7A52),
            0.45f to Color(0xFF0E9F66),
            0.8f to Color(0xFF2FBD84),
            1.0f to Color(0xFF4FD39C)
        )
    }
    val word = buildAnnotatedString {
        withStyle(SpanStyle(brush = yBrush, fontWeight = FontWeight.Bold)) { append("y") }
        withStyle(SpanStyle(brush = pharmaBrush, fontWeight = FontWeight.Bold)) { append("pharma") }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier = modifier.padding(bottom = (fontSize.value * 0.22f).sp.let { with(androidx.compose.ui.platform.LocalDensity.current) { it.toDp() } })) {
        Text(
            text = word,
            fontFamily = YpFont.Quicksand,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = (-0.024f).em,
            maxLines = 1,
            onTextLayout = { layout = it }
        )
        layout?.let { res ->
            Canvas(modifier = Modifier.matchParentSize()) {
                drawWordmarkBar(res, word.length, fontSize.toPx(), onDark)
            }
        }
    }
}

/**
 * Official ypharma Wordmark:
 * Gradient wordmark drawn in code (navy 'y' + emerald 'pharma' + underline bar
 * with a small bandage at its end, matching the launcher icon).
 * - On dark/navy surfaces: white 'y' with mint 'pharma' gradient.
 * - On light surfaces: navy 'y' with emerald 'pharma' gradient.
 */
@Composable
fun YpWordmark(
    sizeSp: Float = 26f,
    onNavy: Boolean = false,
    onDark: Boolean = false,
    showTagline: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val effectiveDark = onNavy || onDark || theme.isDark

    // The approved ypharma logo artwork (vector). Its own slogan is part of the artwork; no other slogan is shown.
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(R.drawable.ypharma_logo_brand),
        contentDescription = "ypharma",
        modifier = modifier.height((sizeSp * 1.25f).dp),
        contentScale = androidx.compose.ui.layout.ContentScale.Fit
    )
}

/**
 * Official Logo Image renderer using the user's exact uploaded bitmap asset
 */
@Composable
fun YpOfficialLogoImage(
    modifier: Modifier = Modifier,
    height: Dp = 32.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ypharma_logo_brand),
        contentDescription = "ypharma",
        modifier = modifier.height(height),
        contentScale = ContentScale.Fit
    )
}

/**
 * Large Hero Logo for Splash and Login Screens
 */
@Composable
fun YpHeroLogo(
    onDark: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Gradient wordmark with underline bar + bandage end-mark
        YpWordmark(
            sizeSp = 52f,
            onDark = onDark,
            showTagline = false,
            arabic = arabic
        )
    }
}

/**
 * Compact Top-Bar Logo
 */
@Composable
fun YpCompactLogo(
    onDark: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        YpWordmark(sizeSp = 22f, onDark = onDark, arabic = arabic)
    }
}
