package com.younes.pharmadex.ui.screens2

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Price box, exactly as sketched (the lines below are imaginary guides and are not drawn):
 *
 *   +-----------+------+
 *   |           |  00  |
 *   |    50     +------+
 *   |           | ج.م  |
 *   +-----------+------+
 *
 * The integer fills the full height; decimals take the top half and the currency the bottom half.
 * Glyphs are placed by their real ink bounds (not the text line box), so the edges line up on any font.
 * Always drawn left-to-right, on Arabic and English screens alike.
 */
@Composable
internal fun PriceBox(
    integer: String,
    decimals: String,
    currency: String,
    color: Color,
    numberFont: FontFamily,
    currencyFont: FontFamily,
    height: Dp,
    modifier: Modifier = Modifier,
    currencyColor: Color = color,
    showLines: Boolean = false,
    // How much of the side cell the currency gets. The number's decimals sit above the currency, and
    // at the old even split "EGP" was drawn inside a strip barely ten dp tall, which read as a smudge
    // next to the price (his note, 23 Dec 2026). The currency now takes the larger share.
    currencyWeight: Float = 0.40f,
) {
    val resolver = LocalFontFamilyResolver.current
    val numberFace by resolver.resolve(numberFont, FontWeight.ExtraBold)
    val currencyFace by resolver.resolve(currencyFont, FontWeight.ExtraBold)

    // Grows a little with the system font, but never enough to push the product name out.
    val h = height * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)

    // His note of 22 Dec 2026: the block read too tall and the main number too narrow. The digits
    // take more of the width now and the side cell is slimmer, so the block is wider than it is tall
    // without changing where anything sits: integer on the left, 00 top-right, ج.م bottom-right.
    val squeeze = when {
        integer.length >= 5 -> 0.78f
        integer.length == 4 -> 0.88f
        else -> 0.98f
    }
    val pad = h * 0.06f
    // His note of 22 Dec 2026, after seeing the frames: the width goes up again. The side cell takes a
    // little more room as well, so the 00 and the currency are not squeezed into a hairline.
    val sideWidth = h * 0.74f

    val density = LocalDensity.current
    val integerWidth: Dp = remember(integer, numberFace, h, squeeze, density) {
        with(density) {
            val paint = pricePaint(numberFace as? Typeface, Color.Black)
            val bounds = Rect().also { paint.getTextBounds(integer, 0, integer.length, it) }
            val scale = (h - pad * 2).toPx() / bounds.height().coerceAtLeast(1)
            (bounds.width() * scale * squeeze).toDp() + pad * 2
        }
    }

    Canvas(
        modifier
            .semantics { contentDescription = "$integer.$decimals $currency" }
            .size(width = integerWidth + sideWidth, height = h)
    ) {
        val p = pad.toPx()
        val split = integerWidth.toPx()
        val half = size.height * currencyWeight

        fitText(integer, pricePaint(numberFace as? Typeface, color), p, p, split - p, size.height - p)
        if (decimals.isNotEmpty()) {
            fitText(decimals, pricePaint(numberFace as? Typeface, color), split + p, p, size.width - p, half - p * 0.6f)
        }
        fitText(currency, pricePaint(currencyFace as? Typeface, currencyColor), split + p, half + p * 0.6f, size.width - p, size.height - p)

        if (showLines) {
            val line = color.copy(alpha = 0.55f)
            val sw = 1.dp.toPx()
            drawRect(line, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
            drawLine(line, Offset(split, 0f), Offset(split, size.height), sw)
            drawLine(line, Offset(split, half), Offset(size.width, half), sw)
        }
    }
}

private fun pricePaint(face: Typeface?, color: Color): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = 100f
        this.color = color.toArgb()
    }

/** Scales the ink of [text] into the given cell, centred, without distorting it too far. */
private fun DrawScope.fitText(text: String, paint: Paint, left: Float, top: Float, right: Float, bottom: Float) {
    val b = Rect().also { paint.getTextBounds(text, 0, text.length, it) }
    if (b.width() <= 0 || b.height() <= 0) return
    var sx = (right - left) / b.width()
    var sy = (bottom - top) / b.height()
    sx = minOf(sx, sy * 1.25f)
    sy = minOf(sy, sx * 1.8f)
    drawIntoCanvas {
        val c = it.nativeCanvas
        c.save()
        c.translate((left + right) / 2f, (top + bottom) / 2f)
        c.scale(sx, sy)
        c.drawText(text, -b.exactCenterX(), -b.exactCenterY(), paint)
        c.restore()
    }
}
