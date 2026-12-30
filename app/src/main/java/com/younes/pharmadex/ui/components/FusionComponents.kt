package com.younes.pharmadex.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.FusionColors
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.fusionColors

/**
 * The pieces every Fusion screen draws, lifted from the "Complete Fusion Redesign" mockup set.
 *
 * These components read their colours from FusionPalette, so both Light (porcelain) and Dark
 * (obsidian) modes stay unified across every screen without duplicating hex values.
 */

/** The sheet's card: a 22dp radius surface, a 1dp glass border and soft ambient card shadow. */
@Composable
fun FusionCard(
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
    radius: Dp = 22.dp,
    padding: Dp = 14.dp,
    shadowed: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .then(
                if (shadowed && !colors.isDark) Modifier.shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x16111318),
                    spotColor = Color(0x14111318),
                ) else Modifier
            )
            .clip(shape)
            .background(colors.glassSolid)
            .border(1.dp, colors.glassBorder, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Elevated 40dp circular back button used on all Fusion flat top bars. */
@Composable
fun FusionBackCircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .size(40.dp)
            .then(
                if (!colors.isDark) Modifier.shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color(0x1A111318),
                    spotColor = Color(0x14111318),
                ) else Modifier
            )
            .clip(CircleShape)
            .background(colors.glassSolid)
            .border(1.dp, colors.glassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(
            if (rtl) PdIcons.ChevronRight else PdIcons.ChevronLeft,
            contentDescription = if (rtl) "رجوع" else "Back",
            tint = colors.ink,
            size = 20.dp,
        )
    }
}

/** Soft sky-tinted pill used on the trailing side of Fusion top bars (counts, actions, versions). */
@Composable
fun FusionTrailingPill(
    text: String,
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
    tint: Color = colors.sky,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier
            .clip(shape)
            .background(tint.copy(alpha = if (colors.isDark) 0.18f else 0.13f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (colors.isDark) tint.copy(alpha = 0.95f) else Color(0xFF0284C7).takeIf { tint == colors.sky } ?: tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Clean flat Fusion top bar (screens 02..13 in the mockup):
 * - Matches the page canvas (porcelain light / obsidian dark) and updates status bar color
 * - Start: 40dp elevated circular back button (when onBack != null)
 * - Center: bold centered title or custom brand lockup (e.g., Talk)
 * - End: trailing pill, circular action button, or text action
 */
@Composable
fun FusionTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    colors: FusionColors = fusionColors(),
    centerContent: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    HeaderStatusBarColor(colors.canvas)
    Box(
        modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .then(PdTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .heightIn(min = 42.dp),
    ) {
        if (onBack != null) {
            FusionBackCircle(
                onClick = onBack,
                colors = colors,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 52.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (centerContent != null) {
                centerContent()
            } else {
                Text(
                    text = title,
                    color = colors.ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (trailing != null) {
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = trailing,
            )
        }
    }
}

/**
 * Full-width brand-gradient info/advisory banner (screens 01, 03, 04, 06, 08, 09, 10, 12).
 * Draws a crisp sky->teal->mint gradient with an outlined info circle and optional white pill CTA.
 */
@Composable
fun FusionBrandBanner(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    badge: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showInfoIcon: Boolean = true,
    colors: FusionColors = fusionColors(),
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (!colors.isDark) Modifier.shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = colors.sky.copy(alpha = 0.25f),
                    spotColor = colors.teal.copy(alpha = 0.22f),
                ) else Modifier
            )
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF14B8C4), Color(0xFF10B981))))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showInfoIcon && actionLabel == null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "i",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!badge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = badge,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = text,
                    color = Color.White.copy(alpha = if (title != null) 0.92f else 0.98f),
                    fontSize = 12.sp,
                    fontWeight = if (title != null) FontWeight.SemiBold else FontWeight.Bold,
                    lineHeight = 18.sp,
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        color = Color(0xFF0284C7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Obsidian dark hero/summary card used across Drug Detail, Interactions, Dose, Alternatives,
 * Prescription, Storage, LASA, and Settings.
 */
@Composable
fun FusionObsidianCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    padding: Dp = 16.dp,
    glowColor: Color = Color(0xFF0EA5E9),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x33090B0E),
                spotColor = Color(0x2E090B0E),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF171B24), Color(0xFF10131A))))
            .drawBehind {
                val r = size.width * 0.58f
                val center = Offset(size.width * 0.85f, size.height * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowColor.copy(alpha = 0.16f), Color.Transparent),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(padding),
        content = content,
    )
}

/**
 * Stacked brand-gradient top tab with an overlapping Obsidian dark hero card underneath
 * (screens 01 Market Pulse, 03 Drug Detail, 08 Prescription).
 */
@Composable
fun FusionStackedHero(
    stripStart: String,
    stripEnd: String?,
    modifier: Modifier = Modifier,
    glowColor: Color = Color(0xFF0EA5E9),
    content: @Composable ColumnScope.() -> Unit,
) {
    val outerShape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = outerShape,
                clip = false,
                ambientColor = Color(0x2E090B0E),
                spotColor = Color(0x240EA5E9),
            )
            .clip(outerShape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF14B8C4), Color(0xFF10B981)))),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stripStart,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!stripEnd.isNullOrBlank()) {
                    Text(
                        text = stripEnd,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF161D28), Color(0xFF0E1218))))
                    .drawBehind {
                        val r = size.width * 0.55f
                        val c = Offset(size.width * 0.8f, size.height * 0.25f)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(glowColor.copy(alpha = 0.18f), Color.Transparent), center = c, radius = r),
                            radius = r,
                            center = c,
                        )
                    }
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                content = content,
            )
        }
    }
}

/** Circular progress ring gauge used in Interactions, Dose, Storage, and Settings hero cards. */
@Composable
fun FusionRingGauge(
    progress: Float,
    centerValue: String,
    centerLabel: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    strokeWidth: Dp = 6.5.dp,
    activeColor: Color = Color(0xFF0EA5E9),
    secondaryColor: Color? = null,
    trackColor: Color = Color.White.copy(alpha = 0.12f),
    valueColor: Color = Color.White,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            val clamped = progress.coerceIn(0.05f, 1f)
            val sweep = 360f * clamped
            if (secondaryColor != null) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(activeColor, secondaryColor, activeColor)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            } else {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                color = valueColor,
                fontSize = if (size >= 72.dp) 18.sp else 12.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
            if (!centerLabel.isNullOrBlank()) {
                Text(
                    text = centerLabel,
                    color = Color(0xFF94A3B8),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Vertical rounded cyan bars for price comparison (Drug Detail & Alternatives). */
@Composable
fun FusionPriceSpreadBars(
    prices: List<Double>,
    modifier: Modifier = Modifier,
    barColor: Color = Color(0xFF0EA5E9),
    height: Dp = 54.dp,
) {
    val valid = prices.filter { it > 0.0 }.sorted()
    if (valid.isEmpty()) return
    val sampled = if (valid.size <= 12) {
        valid
    } else {
        List(12) { i -> valid[(i * (valid.size - 1)) / 11] }
    }
    val maxP = sampled.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        sampled.forEachIndexed { idx, p ->
            val frac = (p / maxP).toFloat().coerceIn(0.22f, 1f)
            val alpha = 0.45f + 0.55f * (idx.toFloat() / (sampled.size - 1).coerceAtLeast(1))
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor.copy(alpha = alpha)),
            )
        }
    }
}

/** A section title with a leading vertical teal/sky bar and optional trailing action link. */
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                Modifier
                    .width(3.5.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(colors.sky, colors.mint))),
            )
            Text(
                text = title,
                color = colors.ink,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (action != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = if (onAction != null) Modifier.clickable { onAction() } else Modifier,
            ) {
                Text(action, color = colors.sky, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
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
 * 40 to 70, rose below 40. A product with no measured availability draws no bar at all.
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

/** The severity chip: a dot and a grade name. */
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

/** The LIVE badge on the market pulse card: a dot beside the word. */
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
            .background(Color.White.copy(alpha = 0.20f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
        Text(label, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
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
