package com.younes.pharmadex.ui.screens2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The brand morph on the splash: the `pd` mark turning into the `pharmadex` wordmark
 * (Moa, 20 Dec 2026). The source is a 3.04s clip; it ships as 73 WebP frames with a real alpha
 * channel and is drawn here one frame at a time, because Android's alpha video playback is not
 * reliable across devices.
 *
 * It plays once at 24fps and then holds the last frame (the finished wordmark) for as long as the
 * splash stays up. The splash cannot leave before [SplashExit.DISPLAY_MS] (4000ms), so the clip
 * always completes before the app moves on.
 */
internal object MorphIntroSpec {
    const val COUNT = 107
    const val WIDTH = 998f
    const val HEIGHT = 244f

    /** The clip's own rate. Kept as a whole number so the splash minimum can be a constant too. */
    const val FPS = 30

    /** 30fps: the clip's morph, 107 frames, plays in 3.57s and then holds. */
    const val FRAME_MS = 1000.0 / FPS

    /** How many frames ahead of the playhead stay decoded. */
    const val LOOKAHEAD = 14

    /**
     * The finished wordmark is 944 of the strip's 998px wide. Scaling the whole strip so that
     * wordmark lands at 72% of the screen keeps the finished lockup the size the drawn wordmark
     * had; the opening `pd` mark then reads at its own proportion in the clip.
     */
    const val STRIP_SCALE = 0.72f * 998f / 944f

    /** The first frame's mark starts 8px into the strip's 244px height. */
    const val INK_TOP_FRACTION = 8f / 244f

    fun assetName(index: Int): String = "morph/" + index.toString().padStart(3, '0') + ".webp"
}

private fun decodeFrame(context: Context, index: Int): Bitmap? = runCatching {
    context.assets.open(MorphIntroSpec.assetName(index)).use { stream ->
        BitmapFactory.decodeStream(stream)
    }
}.getOrNull()

/** The decoded frames, held only for the short window around the playhead. */
private class FrameCache {
    private val frames = HashMap<Int, ImageBitmap>()

    @Synchronized
    fun put(index: Int, image: ImageBitmap) {
        frames[index] = image
    }

    @Synchronized
    fun get(index: Int): ImageBitmap? = frames[index]

    @Synchronized
    fun trimBefore(index: Int) {
        val iterator = frames.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().key < index) iterator.remove()
        }
    }
}

/**
 * @param frameOverride only for screenshot tests: draw this frame and do not animate.
 */
@Composable
fun MorphIntro(modifier: Modifier = Modifier, frameOverride: Int? = null) {
    val context = LocalContext.current
    val cache = remember { FrameCache() }

    // The opening frame is decoded up front so the mark is on screen from the first draw, with no
    // empty beat before the animation starts.
    var shown by remember {
        mutableStateOf(
            decodeFrame(context, (frameOverride ?: 0).coerceIn(0, MorphIntroSpec.COUNT - 1))
                ?.asImageBitmap()
        )
    }
    val cursor = remember { AtomicInteger(frameOverride ?: 0) }

    if (frameOverride == null) {
        // Decode a few frames ahead of the playhead and let the ones behind it go, so the whole
        // clip is never held in memory at once.
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                for (index in 0 until MorphIntroSpec.COUNT) {
                    while (index > cursor.get() + MorphIntroSpec.LOOKAHEAD) delay(4)
                    val bitmap = decodeFrame(context, index) ?: continue
                    cache.put(index, bitmap.asImageBitmap())
                }
            }
        }

        LaunchedEffect(Unit) {
            // Every frame, in order, at the clip's own 30fps, none skipped.
            //
            // The playhead used to follow the clock alone: an index that had not been decoded yet
            // simply drew the previous frame and the animation moved on, so on a phone whose decode
            // fell behind the clip played as a series of jumps and never showed all 107 frames (his
            // QA, 21 Dec 2026). Now the playhead waits for the frame it is about to draw, and then
            // holds it until its own slot on the clock has passed, so the sequence is complete and
            // the rate is the clip's rate.
            val start = withFrameNanos { it }
            var index = 0
            while (index < MorphIntroSpec.COUNT) {
                cursor.set(index)
                var waited = 0
                while (cache.get(index) == null && waited < 240) {
                    withFrameNanos { }
                    waited++
                }
                // A frame that never arrived is stepped over rather than freezing the splash.
                cache.get(index)?.let { shown = it }
                cache.trimBefore(index - 8)
                val due = start + ((index + 1) * MorphIntroSpec.FRAME_MS * 1_000_000.0).toLong()
                var now = withFrameNanos { it }
                while (now < due) now = withFrameNanos { it }
                index++
            }
        }
    }

    Canvas(modifier.aspectRatio(MorphIntroSpec.WIDTH / MorphIntroSpec.HEIGHT)) {
        val image = shown ?: return@Canvas
        drawImage(
            image = image,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        )
    }
}
