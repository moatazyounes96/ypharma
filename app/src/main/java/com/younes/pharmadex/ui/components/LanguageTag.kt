package com.younes.pharmadex.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.AppThemeState

/**
 * The one way this app shows foreign text on an Arabic screen: the text, and this chip beside it saying
 * the text is English. Main's rule, 2026-12-09 19:55: foreign text may appear only when it is labelled as
 * foreign, so the label is a component rather than a string, and a screen that falls back to English uses
 * this one instead of drawing its own.
 *
 * It lives here because the detail page had a private copy (the leaflet, the description card and the ATC
 * class all used it) and the storage screen needed the same thing. Two copies would have drifted.
 */
@Composable
fun EnTag(fontFamily: FontFamily? = null) {
    val dark = AppThemeState.isDark
    val bg = if (dark) Color(0xFF27272A) else Color(0xFFEEF2F7)
    val ink = if (dark) Color(0xFFA1A1AA) else Color(0xFF51627A)
    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 5.dp, vertical = 1.dp)) {
        Text(
            "EN",
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                textDirection = TextDirection.Ltr
            )
        )
    }
}
