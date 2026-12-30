package com.younes.pharmadex.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.FusionColors
import com.younes.pharmadex.ui.theme.fusionColors

/**
 * The pieces every Fusion screen draws, lifted from his "Complete Fusion Redesign" sheet (29 Dec 2026).
 *
 * These are the components the sheet repeats across its screens: the card surface, the section title
 * with its "show all" action, the big number over its label, the price as the sheet sets it (the
 * pounds large, the piastres small, the currency small), the availability bar, the severity chip and
 * the LIVE badge. They read their colours from FusionPalette, so a screen never carries a hex of its
 * own.
 */

/** The sheet's card: a 22 radius surface, a 1dp glass border and the card shadow. */
@Composable
fun FusionCard(
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
    radius: Dp = 22.dp,
    padding: Dp = 14.dp,
    shadowed: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .then(if (shadowed) Modifier.shadow(if (colors.isDark) 0.dp else 12.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(colors.glassSolid)
            .border(1.dp, colors.glassBorder, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(padding),
        content = content,
    )
}

/** A section title with an optional action on the trailing side, as the sheet draws "عرض الكل". */
@Composable
fun FusionSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    colors: FusionColors = fusionColors(),
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = colors.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (action != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = if (onAction != null) Modifier.clickable { onAction() } else Modifier,
            ) {
                Text(action, color = colors.sky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("‹", color = colors.sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A number over its label: the sheet's "40.8K / قاعدة" and "1,420 / ثلاجة". */
@Composable
fun FusionStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = fusionColors().ink,
    colors: FusionColors = fusionColors(),
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(label, color = colors.ink3, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * The price as the sheet sets it: the pounds at 17 in black, the piastres at 11 raised, and the
 * currency at 9.5 muted. A product with no price draws nothing rather than a zero.
 */
@Composable
fun FusionPrice(
    priceEgp: Double?,
    currency: String = "ج.م",
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
) {
    if (priceEgp == null || priceEgp <= 0.0) return
    val whole = priceEgp.toInt()
    val frac = ((priceEgp - whole) * 100).toInt()
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(whole),
            color = colors.ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
        )
        Text(
            text = "." + frac.toString().padStart(2, '0'),
            color = colors.ink3,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            text = currency,
            color = colors.ink3,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 1.5.dp, start = 2.dp),
        )
    }
}

/**
 * The availability bar. The fill colour follows the number the sheet draws: mint above 70, amber from
 * 40 to 70, rose below 40. A product with no measured availability draws no bar at all, because a bar
 * at zero would say "none available" when the truth is "not measured".
 */
@Composable
fun FusionAvailabilityBar(
    percent: Int?,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    colors: FusionColors = fusionColors(),
) {
    if (percent == null) return
    val p = percent.coerceIn(0, 100)
    val fill = when {
        p >= 70 -> colors.mint
        p >= 40 -> Color(0xFFF59E0B)
        else -> colors.rose
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showLabel) {
            Text(
                text = "$p%",
                color = fill,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(colors.canvas2),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(p / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(fill),
            )
        }
    }
}

/** The severity chip: a dot, a grade name and the action the sheet puts under it. */
@Composable
fun FusionGradeChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    colors: FusionColors = fusionColors(),
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.13f))
            .border(1.dp, color.copy(alpha = if (filled) 0f else 0.30f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(if (filled) Color.White else color))
        Text(
            text = label,
            color = if (filled) Color.White else color,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

/** A tinted pill carrying a word and, when the sheet has one, its count. */
@Composable
fun FusionPill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = fusionColors().sky,
    count: String? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    colors: FusionColors = fusionColors(),
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) color else color.copy(alpha = 0.11f))
            .border(1.dp, color.copy(alpha = if (selected) 0f else 0.26f), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else color,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        if (count != null) {
            Text(
                text = count,
                color = if (selected) Color.White.copy(alpha = 0.85f) else color.copy(alpha = 0.75f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/** The LIVE badge on the market pulse card: a pulsing dot beside the word. */
@Composable
fun FusionLiveBadge(
    label: String = "LIVE",
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .clip(shape)
            .background(colors.rose.copy(alpha = 0.13f))
            .border(1.dp, colors.rose.copy(alpha = 0.30f), shape)
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.rose))
        Text(label, color = colors.rose, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

/** The 1dp hairline the sheet draws between rows inside a card. */
@Composable
fun FusionHairline(modifier: Modifier = Modifier, colors: FusionColors = fusionColors()) {
    Box(modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
}

/** A well: the recessed strip the sheet puts under a row of chips or a note. */
@Composable
fun FusionWell(
    modifier: Modifier = Modifier,
    radius: Dp = 14.dp,
    colors: FusionColors = fusionColors(),
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(colors.canvas2)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(radius)),
        content = content,
    )
}

/** A row that has a leading dot, a title and a trailing value: the sheet's summary lines. */
@Composable
fun FusionSummaryRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    colors: FusionColors = fusionColors(),
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (dot != null) Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
            Text(title, color = colors.ink2, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Text(value, color = colors.ink, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

/**
 * The two large cards the sheet puts above the quick tools: the calculator and the interactions
 * checker, each with a number on it. The number is the real count the pack can answer - the dose
 * rules today - and a card whose count cannot be read simply carries no number instead of a figure
 * nothing supports (owner, 30 Dec 2026).
 */
@Composable
fun FusionToolStatCard(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    stat: String? = null,
    statLabel: String? = null,
    onClick: () -> Unit = {},
    colors: FusionColors = fusionColors(),
) {
    FusionCard(modifier, colors = colors, padding = 13.dp, onClick = onClick) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = colors.ink,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = colors.ink3,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (stat != null && statLabel != null) {
            Spacer(Modifier.height(7.dp))
            FusionStat(stat, statLabel, valueColor = accent, colors = colors)
        }
    }
}
