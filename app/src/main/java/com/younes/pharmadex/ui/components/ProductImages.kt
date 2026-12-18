package com.younes.pharmadex.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp

/**
 * One product picture slot, shared by every screen that shows a product.
 *
 * When there is an image it fills the whole tile: no inset, no tile colour behind it, no frame,
 * cropped to the slot. The tile colour and whatever the caller passes as [placeholder] are the
 * no-image state only. Cosmetics gets its image from the cosmetics price payload; the medicine
 * side has no image source yet, so it passes null and keeps its framed placeholder until one is
 * wired.
 */
@Composable
fun ProductImageTile(
    bitmap: android.graphics.Bitmap?,
    size: Dp,
    corner: Dp,
    tileColor: Color,
    placeholder: @Composable () -> Unit
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(corner))
            .then(if (bitmap == null) Modifier.background(tileColor) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else placeholder()
    }
}
