package com.younes.pharmadex.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A product photo, drawn so the product itself fills the tile.
 *
 * The pack's photos keep the file's own frame, so a cut-out with a transparent background carried a
 * wide margin of nothing and the product sat small in the middle of the tile (his note, 2 Jan 2027).
 * This measures the bitmap's alpha bounding box and fits THAT to the tile, so the product fills the
 * space the frame was wasting.
 *
 * Three things it must never do, and does not: it never stretches (one scale for both axes, the
 * smaller of the two), it never crops the file (the whole alpha box is always inside the tile), and it
 * never upscales past the source pixels.
 *
 * A photo with no transparency, or one whose alpha box is the whole frame, takes the ordinary path
 * below and is drawn exactly as before - the change is invisible to every image that does not need it.
 */
@Composable
fun PdProductImage(
    bitmap: Bitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    /** How many pixels inside the alpha box are treated as transparent noise. */
    alphaFloor: Int = 8,
) {
    val bounds = remember(bitmap, alphaFloor) { alphaBoundsOf(bitmap, alphaFloor) }
    val fullFrame = bounds == null
    if (fullFrame) {
        // No usable transparency: the ordinary fit, unchanged from before this widget existed.
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        return
    }
    val box = bounds!!
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Canvas(modifier) {
        val srcW = box[2] - box[0]
        val srcH = box[3] - box[1]
        if (srcW <= 0 || srcH <= 0) return@Canvas
        val fit = min(size.width / srcW.toFloat(), size.height / srcH.toFloat())
        // Never past the source pixels: a small file is drawn at its own size, centred, not blown up.
        val scale = min(fit, 1f)
        val dstW = (srcW * scale).roundToInt()
        val dstH = (srcH * scale).roundToInt()
        drawImage(
            image = image,
            srcOffset = IntOffset(box[0], box[1]),
            srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset(((size.width - dstW) / 2f).roundToInt(), ((size.height - dstH) / 2f).roundToInt()),
            dstSize = IntSize(dstW, dstH),
        )
    }
}

/**
 * The bitmap's alpha bounding box as [left, top, right, bottom], or null when there is nothing to
 * trim - no transparent pixel at all, or a box that is the whole frame.
 *
 * Sampled on a grid first so the common case costs a few hundred reads, then tightened by scanning
 * the four edges the grid points at. A photo that is opaque everywhere returns null on the first pass.
 */
internal fun alphaBoundsOf(bitmap: Bitmap, alphaFloor: Int = 8): IntArray? {
    if (!bitmap.hasAlpha()) return null
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1
    val stepX = (w / 64).coerceAtLeast(1)
    val stepY = (h / 64).coerceAtLeast(1)
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            if (((bitmap.getPixel(x, y) ushr 24) and 0xFF) > alphaFloor) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
            x += stepX
        }
        y += stepY
    }
    if (maxX < 0) return null
    // Tighten: walk inward from each coarse edge until a row/column with content is found.
    var left = minX
    while (left > 0 && !columnHasContent(bitmap, left - 1, alphaFloor)) left--
    var right = maxX
    while (right < w - 1 && !columnHasContent(bitmap, right + 1, alphaFloor)) right++
    var top = minY
    while (top > 0 && !rowHasContent(bitmap, top - 1, alphaFloor)) top--
    var bottom = maxY
    while (bottom < h - 1 && !rowHasContent(bitmap, bottom + 1, alphaFloor)) bottom++
    val left2 = left
    val top2 = top
    val right2 = right
    val bottom2 = bottom
    // Nothing trimmed means nothing to do: the ordinary path, so opaque photos are untouched.
    if (left2 <= 0 && top2 <= 0 && right2 >= w - 1 && bottom2 >= h - 1) return null
    return intArrayOf(left2, top2, right2 + 1, bottom2 + 1)
}

private fun columnHasContent(bitmap: Bitmap, x: Int, alphaFloor: Int): Boolean {
    var y = 0
    while (y < bitmap.height) {
        if (((bitmap.getPixel(x, y) ushr 24) and 0xFF) > alphaFloor) return true
        y++
    }
    return false
}

private fun rowHasContent(bitmap: Bitmap, y: Int, alphaFloor: Int): Boolean {
    var x = 0
    while (x < bitmap.width) {
        if (((bitmap.getPixel(x, y) ushr 24) and 0xFF) > alphaFloor) return true
        x++
    }
    return false
}
