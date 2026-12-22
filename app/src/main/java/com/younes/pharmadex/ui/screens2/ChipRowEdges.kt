package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The two things a chip row has to do at the edge of the screen: stop at it, and show that it goes on.
 *
 * The user crawl of 21 Dec 2026 and his verdicts on 1.0.61 both land here: a chip cut at the screen
 * edge reads as the end of the list, and on the home screen the cut chip was drawn *under* the sort
 * control, so the row looked broken rather than scrollable. Clipping is the first half - a row that
 * cannot draw outside its box cannot run under the control beside it - and the fade is the second:
 * the row thins out on the side it continues towards, in the reading direction, so the cut looks
 * like a cut.
 *
 * The fade thins the chips themselves (a destination-in mask over the row's own layer) rather than
 * painting a colour over them, so it needs no knowledge of the page behind: the glass themes draw a
 * gradient there, and a scrim of one guessed colour would show as a band.
 */
@Composable
internal fun Modifier.chipRowEdges(state: LazyListState, fadeWidthDp: Int = 26): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val moreForward = state.canScrollForward
    val moreBack = state.canScrollBackward
    return this
        .clipToBounds()
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fadeWidth = fadeWidthDp.dp.toPx()
            // The band is drawn, not the whole canvas: a drawRect with no size covers the layer, and
            // the clamped gradient then wipes the row instead of fading its edge (the first render
            // of this change showed an empty chip row, 22 Dec 2026).
            fun fadeAt(atStart: Boolean) {
                val left = if (atStart) 0f else size.width - fadeWidth
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = if (atStart) {
                            listOf(Color.Transparent, Color.Black)
                        } else {
                            listOf(Color.Black, Color.Transparent)
                        },
                        startX = left,
                        endX = left + fadeWidth,
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(fadeWidth, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            // In RTL the row continues towards the left edge, which is where "forward" ends.
            if (moreForward) fadeAt(atStart = rtl)
            if (moreBack) fadeAt(atStart = !rtl)
        }
}
