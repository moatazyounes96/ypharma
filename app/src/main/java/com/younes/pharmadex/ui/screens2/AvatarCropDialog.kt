package com.younes.pharmadex.ui.screens2

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.younes.pharmadex.ui.theme.PdColor
import kotlinx.coroutines.launch

/**
 * Square crop window for the profile photo (Moa: changing the photo did not open a crop window at all).
 * Pinch to zoom, drag to move, then "Use" crops what is inside the square and hands it back; the caller
 * uploads and saves it straight away, so there is no second save tap.
 */
@Composable
fun AvatarCropDialog(
    source: Bitmap,
    arabic: Boolean,
    onCancel: () -> Unit,
    onCropped: (Bitmap) -> Unit
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    var scale by remember(source) { mutableStateOf(1f) }
    var offset by remember(source) { mutableStateOf(Offset.Zero) }
    var sidePx by remember { mutableStateOf(0f) }
    var cropping by remember(source) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val imgBitmap = remember(source) { source.asImageBitmap() }

    // What the square window shows, in source-image pixels.
    fun cropRect(): IntArray {
        val side = sidePx
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        if (side <= 0f || w <= 0f || h <= 0f) return intArrayOf(0, 0, minOf(w, h).toInt().coerceAtLeast(1), minOf(w, h).toInt().coerceAtLeast(1))
        val base = maxOf(side / w, side / h)          // ContentScale.Crop at scale 1
        val shownW = w * base * scale
        val shownH = h * base * scale
        val left = side / 2f + offset.x - shownW / 2f
        val top = side / 2f + offset.y - shownH / 2f
        val perScreenPx = 1f / (base * scale)          // screen px -> source px
        var x = (0f - left) * perScreenPx
        var y = (0f - top) * perScreenPx
        var size = side * perScreenPx
        x = x.coerceIn(0f, (w - 1f).coerceAtLeast(0f))
        y = y.coerceIn(0f, (h - 1f).coerceAtLeast(0f))
        size = size.coerceIn(1f, minOf(w - x, h - y).coerceAtLeast(1f))
        return intArrayOf(x.toInt(), y.toInt(), size.toInt().coerceAtLeast(1))
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = PdColor.Surface, shape = RoundedCornerShape(24.dp), modifier = Modifier.padding(18.dp)) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t("اضبط الصورة", "Adjust the photo"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PdColor.Navy)
                Spacer(Modifier.height(4.dp))
                Text(t("اسحب بإصبعك وقرّب بالصوابع جوه المربع.", "Drag and pinch inside the square."), fontSize = 11.sp, color = PdColor.TextMuted)
                Spacer(Modifier.height(12.dp))
                BoxWithConstraints(
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.Black)
                        .pointerInput(source) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val ns = (scale * zoom).coerceIn(1f, 6f)
                                val sw = source.width.toFloat().coerceAtLeast(1f)
                                val sh = source.height.toFloat().coerceAtLeast(1f)
                                val baseScale = maxOf(size.width / sw, size.height / sh)
                                val maxX = ((sw * baseScale * ns - size.width) / 2f).coerceAtLeast(0f)
                                val maxY = ((sh * baseScale * ns - size.height) / 2f).coerceAtLeast(0f)
                                scale = ns
                                offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                            }
                        }
                ) {
                    val side = constraints.maxWidth.toFloat()
                    LaunchedEffect(side) { sidePx = side }
                    Image(
                        bitmap = imgBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer(
                            scaleX = scale, scaleY = scale,
                            translationX = offset.x, translationY = offset.y
                        )
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PdSecondaryButton(t("إلغاء", "Cancel"), modifier = Modifier.weight(1f)) { onCancel() }
                    PdPrimaryButton(t("استخدم الصورة", "Use photo"), enabled = !cropping, modifier = Modifier.weight(1f)) {
                        if (cropping) return@PdPrimaryButton
                        cropping = true
                        val r = cropRect()
                        scope.launch {
                            val scaled = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                                val cut = try {
                                    Bitmap.createBitmap(source, r[0], r[1], r[2], r[2])
                                } catch (_: Throwable) {
                                    source
                                }
                                try {
                                    val out = Bitmap.createScaledBitmap(cut, 512, 512, true)
                                    if (cut !== source && cut !== out) cut.recycle()
                                    out
                                } catch (_: Throwable) {
                                    cut
                                }
                            }
                            cropping = false
                            onCropped(scaled)
                        }
                    }
                }
            }
        }
    }
}
