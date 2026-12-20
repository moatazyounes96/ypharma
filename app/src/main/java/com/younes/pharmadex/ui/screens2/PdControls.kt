package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.theme.PdColor

/**
 * One shared look for every choice tile/chip in Settings: selected = filled accent with white text,
 * unselected = surface with a clearly visible border. Same min tap height everywhere.
 */
fun Modifier.pdChoice(active: Boolean, shape: Shape = RoundedCornerShape(12.dp)): Modifier = this
    .heightIn(min = 44.dp)
    .clip(shape)
    .background(if (active) PdColor.Mint else PdColor.Surface)
    .border(1.5.dp, if (active) PdColor.Mint else PdColor.Navy.copy(alpha = 0.35f), shape)

/** Switch colours: clear emerald ON, grey OFF with a visible border. */
@Composable
fun pdSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = PdColor.Mint,
    checkedBorderColor = PdColor.Mint,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = if (com.younes.pharmadex.ui.theme.AppThemeState.isDark) Color(0xFF27272A) else Color(0xFFC5CDDB),
    uncheckedBorderColor = if (com.younes.pharmadex.ui.theme.AppThemeState.isDark) Color(0xFF3F3F46) else Color(0xFFA9B4C8)
)
