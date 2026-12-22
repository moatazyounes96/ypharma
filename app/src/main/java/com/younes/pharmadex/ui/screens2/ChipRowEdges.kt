package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** The colour of a token brush when it is one flat colour, which is what a scrim needs. */
internal fun Brush.flatColor(fallback: Color): Color = (this as? SolidColor)?.value ?: fallback

/**
 * The two things a chip row has to do at the edge of the screen: stop at it, and show that it goes on.
 *
 * Clipping is the first half - a row that cannot draw outside its box cannot run under a control
 * beside it. The second is a scrim: the row fades into the surface behind it on the side it continues
 * towards, in the reading direction.
 *
 * The first version faded the chips themselves with a destination-in mask over an offscreen layer.
 * It rendered in the JVM frames and not on his phone: two builds later the device still showed a chip
 * cut mid-label with no fade at all (his verdicts on 1.0.61 and 1.0.62, 22 Dec 2026). A scrim is a
 * plain gradient rectangle of the surface colour - it cannot be skipped by a device that will not
 * composite an offscreen layer, which is why the fade is one now. The caller passes the colour behind
 * the row, because only the caller knows which surface the row is sitting on.
 */
@Composable
internal fun Modifier.chipRowEdges(
    state: LazyListState,
    fadeColor: Color,
    fadeWidthDp: Int = 26,
): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val moreForward = state.canScrollForward
    val moreBack = state.canScrollBackward
    return this
        .clipToBounds()
        .drawWithContent {
            drawContent()
            val fadeWidth = fadeWidthDp.dp.toPx()
            fun fadeAt(atStart: Boolean) {
                val left = if (atStart) 0f else size.width - fadeWidth
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = if (atStart) {
                            listOf(fadeColor, fadeColor.copy(alpha = 0f))
                        } else {
                            listOf(fadeColor.copy(alpha = 0f), fadeColor)
                        },
                        startX = left,
                        endX = left + fadeWidth,
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(fadeWidth, size.height),
                )
            }
            // In RTL the row continues towards the left edge, which is where "forward" ends.
            if (moreForward) fadeAt(atStart = rtl)
            if (moreBack) fadeAt(atStart = !rtl)
        }
}
