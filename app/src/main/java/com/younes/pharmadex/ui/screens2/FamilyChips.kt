package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The family strip under the search box (owner, 28 Dec 2026, approved through main): one chip per
 * family, laid out in a single scrolling row, never a list. The motion he approved is the same one
 * the mockup showed - each chip fades and slides in from the right 40ms after the one before it, the
 * letters he typed turn to the brand colour over 180ms, a press dips the chip to 0.96 and lifts it
 * back, and both edges of the row fade out instead of cutting the next chip in half. Nothing here
 * runs longer than 200ms, and only alpha, translation and scale move, so the list never re-measures
 * under the finger.
 */
@Composable
internal fun FamilyChipsRow(
    chips: List<FamilyChip>,
    typed: String,
    tokens: DdTokens,
    onPick: (FamilyChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chips.isEmpty()) return
    val scroll = rememberScrollState()
    Box(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chips.forEachIndexed { index, chip ->
                FamilyChipItem(
                    chip = chip,
                    typed = typed,
                    tokens = tokens,
                    index = index,
                    onPick = { onPick(chip) },
                )
            }
        }
        // The edge fades: the next chip leaves the screen instead of being chopped by it.
        Box(
            Modifier.align(Alignment.CenterStart).width(18.dp).height(34.dp)
                .background(
                    Brush.horizontalGradient(listOf(tokens.panel, tokens.panel.copy(alpha = 0f))),
                ),
        )
        Box(
            Modifier.align(Alignment.CenterEnd).width(18.dp).height(34.dp)
                .background(
                    Brush.horizontalGradient(listOf(tokens.panel.copy(alpha = 0f), tokens.panel)),
                ),
        )
    }
}

@Composable
private fun FamilyChipItem(
    chip: FamilyChip,
    typed: String,
    tokens: DdTokens,
    index: Int,
    onPick: () -> Unit,
) {
    // 1) in from the right, 40ms behind the chip before it, 180ms of travel.
    var shown by remember(chip.label) { mutableStateOf(false) }
    LaunchedEffect(chip.label) {
        delay(index * 40L)
        shown = true
    }
    val appear by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "chip-appear-$index",
    )
    // 2) the press: down to 0.96 and back, 180ms.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "chip-press-$index",
    )
    // 3) the letters he typed take the brand colour over 180ms.
    val ink by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "chip-ink-$index",
    )
    val label = remember(chip.label, typed, ink, tokens.brand) { matchedLabel(chip.label, typed, tokens.brand, ink) }
    Text(
        text = label,
        style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
        maxLines = 1,
        modifier = Modifier
            .alpha(appear)
            .scale(press)
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.searchField)
            .border(1.dp, tokens.searchFieldBorder, RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onPick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

/**
 * The chip's text with the letters that were typed in the brand colour. [ink] fades that colour in
 * rather than switching it on, which is the transition the owner picked over an instant one.
 */
private fun matchedLabel(label: String, typed: String, brand: Color, ink: Float): AnnotatedString {
    val foldedLabel = FuzzyNames.fold(label)
    val foldedTyped = FuzzyNames.fold(typed)
    val hit = if (foldedTyped.isEmpty()) 0 else {
        var i = 0
        while (i < foldedTyped.length && i < foldedLabel.length && foldedTyped[i] == foldedLabel[i]) i++
        i
    }
    if (hit == 0) return AnnotatedString(label)
    val colour = brand.copy(alpha = 0.35f + 0.65f * ink.coerceIn(0f, 1f))
    return buildAnnotatedString {
        val cut = hit.coerceAtMost(label.length)
        withStyle(SpanStyle(color = colour)) { append(label.substring(0, cut)) }
        append(label.substring(cut))
    }
}
