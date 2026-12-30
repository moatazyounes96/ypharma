package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.components.FusionBackCircle
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.components.rememberDockInset
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.fusionColors

/**
 * Shared Fusion screen chrome (applied across all app screens per the 13-screen Fusion mockup).
 *
 * Keeps every existing composable signature intact so zero callers or logic change, while rendering
 * the exact Fusion flat top bar, full-pill sky-bordered search bar, obsidian-active segmented
 * controls, obsidian-active filter pills, and rounded 22dp Fusion surfaces.
 */

internal val DdHeaderShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/**
 * Unified Fusion flat top bar (replaces the old dark curved header block across screens 02..13):
 * - Matches the page canvas (porcelain light / obsidian dark) and sets status bar color accordingly
 * - Start: 40dp elevated circular back button with chevron (when onBack != null)
 * - Center: centered bold title (or custom brand lockup like Talk)
 * - End: topEndAction or trailing controls (sky-soft count pills, action links, circular buttons)
 */
@Composable
internal fun DdCurvedHeader(
    tokens: DdTokens,
    ar: Boolean,
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    topEndAction: (@Composable () -> Unit)? = null,
    artRes: Int? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    brand: (@Composable () -> Unit)? = null,
) {
    val fc = fusionColors()
    HeaderStatusBarColor(fc.canvas)
    Column(
        Modifier
            .fillMaxWidth()
            .background(fc.canvas)
            .then(PdTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp),
        ) {
            if (onBack != null) {
                FusionBackCircle(
                    onClick = onBack,
                    colors = fc,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 52.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (brand != null) {
                    brand()
                } else {
                    Text(
                        text = title,
                        style = ddSt(17f, FontWeight.Black, fc.ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (topEndAction != null) {
                    topEndAction()
                }
                trailing()
            }
        }
    }
}

/**
 * Page frame: Fusion canvas, flat top bar, scrolling column of 22dp Fusion cards, and floating dock.
 */
@Composable
internal fun DdScreenFrame(
    tokens: DdTokens,
    header: @Composable () -> Unit,
    background: androidx.compose.ui.graphics.Brush? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    spacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fc = fusionColors()
    Column(
        Modifier
            .fillMaxSize()
            .then(
                if (background != null) Modifier.background(background)
                else Modifier.background(fc.canvas)
            )
            .ddGlassLights(tokens),
    ) {
        header()
        val dockInset = rememberDockInset()
        Box(Modifier.weight(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp + dockInset),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content,
            )
            bottomBar?.let { bar ->
                Box(Modifier.align(Alignment.BottomCenter)) { bar() }
            }
        }
    }
}

/** A card's background mark: clipped to the card, painted subtly behind content. */
@Composable
internal fun BoxScope.DdWatermark(icon: ImageVector, tint: Color, size: Dp = 80.dp) {
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .size(size)
            .clipToBounds(),
    ) {
        PdIcon(icon, null, tint.copy(alpha = tint.alpha.coerceAtMost(0.08f)), Modifier.fillMaxSize().graphicsLayer(rotationZ = -12f))
    }
}

/** The 36dp rounded square an icon sits in when a row or a card leads with one. */
@Composable
internal fun DdIconTile(
    icon: ImageVector,
    tint: Color,
    tokens: DdTokens,
    size: Dp = 36.dp,
    radius: Dp = 12.dp,
    background: Color? = null,
) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(background ?: tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(icon, null, tint, size = size * 0.5f)
    }
}

/** A small capsule: a severity, a saving, a badge. */
@Composable
internal fun DdPill(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
    border: Color? = null,
) {
    Box(
        modifier
            .clip(CircleShape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = ddSt(10.5f, FontWeight.ExtraBold, foreground),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A card's own heading. */
@Composable
internal fun DdCardTitle(text: String, tokens: DdTokens, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = ddSt(13.5f, FontWeight.Black, tokens.textPrimary),
        modifier = modifier,
    )
}

/** Body copy inside a card. */
@Composable
internal fun DdBody(text: String, tokens: DdTokens, size: Float = 12f, color: Color? = null, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = ddSt(size, FontWeight.Normal, color ?: tokens.textSecondary, lh = size * 1.55f),
        modifier = modifier,
    )
}

/** The hairline that separates two parts of a card. */
@Composable
internal fun DdDivider(tokens: DdTokens, modifier: Modifier = Modifier) {
    val fc = fusionColors()
    Box(modifier.fillMaxWidth().height(1.dp).background(fc.hairline))
}

/**
 * Fusion full-pill search field (screens 02, 07, 09, 10):
 * 46dp tall, 999dp pill, pure white (light) / obsidian surface (dark), crisp sky hairline border,
 * and soft ambient shadow in light mode.
 */
@Composable
internal fun DdSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tokens: DdTokens,
    accent: Color,
    ltr: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
) {
    val fc = fusionColors()
    val shape = RoundedCornerShape(999.dp)
    val borderCol = if (fc.isDark) fc.sky.copy(alpha = 0.34f) else Color(0xFFBAE6FD)
    Row(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .then(
                if (!fc.isDark) Modifier.shadow(
                    elevation = 6.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x140EA5E9),
                    spotColor = Color(0x12111318),
                ) else Modifier
            )
            .clip(shape)
            .background(fc.glassSolid)
            .border(1.25.dp, borderCol, shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PdIcon(PdIcons.Search, null, fc.sky, size = 18.dp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = ddSt(12.5f, FontWeight.Medium, fc.ink3),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val field: @Composable () -> Unit = {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = ddSt(13f, FontWeight.SemiBold, fc.ink),
                    cursorBrush = SolidColor(fc.sky),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (ltr) DdLtr { field() } else field()
        }
        if (onClear != null && value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(fc.canvas2)
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Close, null, fc.ink2, size = 13.dp)
            }
        }
    }
}

/** Fusion full-pill primary CTA: solid Obsidian (#111318) in Light, Sky in Dark, white bold text. */
@Composable
internal fun DdPrimaryButton(
    label: String,
    tokens: DdTokens,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val fc = fusionColors()
    val bg = if (fc.isDark) fc.sky else fc.midnight
    Row(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            PdIcon(icon, null, Color.White, size = 16.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = ddSt(12.5f, FontWeight.ExtraBold, Color.White), maxLines = 1)
    }
}

/** Fusion quiet/outlined full-pill button. */
@Composable
internal fun DdQuietButton(
    label: String,
    tokens: DdTokens,
    onClick: () -> Unit,
    ink: Color? = null,
    modifier: Modifier = Modifier,
    minHeight: Dp = 36.dp,
    radius: Dp = 999.dp,
) {
    val fc = fusionColors()
    Box(
        modifier
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(radius))
            .background(fc.glassSolid)
            .border(1.dp, fc.glassBorder, RoundedCornerShape(radius))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ddSt(11.5f, FontWeight.ExtraBold, ink ?: fc.ink), maxLines = 1)
    }
}

/** Fusion full-pill filter chip: Obsidian #111318 active (white text), white hairline inactive. */
@Composable
internal fun DdChip(
    label: String,
    selected: Boolean,
    tokens: DdTokens,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fc = fusionColors()
    val activeBg = if (fc.isDark) fc.sky else fc.midnight
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) activeBg else fc.glassSolid)
            .border(1.dp, if (selected) activeBg else fc.glassBorder, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = ddSt(
                12f,
                if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                if (selected) Color.White else fc.ink2,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Fusion full-pill segmented control (screens 03, 05, 06):
 * canvas2 full-pill track with 4dp padding, active pill is solid Obsidian (#111318) in Light
 * and Sky in Dark with crisp white bold text.
 */
@Composable
internal fun DdSegmented(
    labels: List<String>,
    selected: Int,
    tokens: DdTokens,
    accent: Color,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fc = fusionColors()
    val outer = RoundedCornerShape(999.dp)
    val inner = RoundedCornerShape(999.dp)
    val activeBg = if (fc.isDark) fc.sky else fc.midnight
    Row(
        modifier
            .fillMaxWidth()
            .clip(outer)
            .background(fc.canvas2)
            .border(1.dp, fc.glassBorder, outer)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .then(
                        if (active && !fc.isDark) Modifier.shadow(4.dp, inner, clip = false) else Modifier
                    )
                    .clip(inner)
                    .background(if (active) activeBg else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = ddSt(
                        12f,
                        if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        if (active) Color.White else fc.ink2,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Notice card styled to Fusion 18dp rounded surface. */
@Composable
internal fun DdNoticeCard(
    icon: ImageVector,
    tint: Color,
    title: String?,
    body: String,
    tokens: DdTokens,
    radius: Dp = 18.dp,
    modifier: Modifier = Modifier,
    quiet: Boolean = false,
) {
    val dark = tokens.isDark
    val ground = when {
        quiet -> tokens.panel
        dark -> androidx.compose.ui.graphics.lerp(tokens.panel, tint, 0.22f)
        else -> tint.copy(alpha = 0.09f)
    }
    val edge = if (quiet) tint.copy(alpha = 0.28f) else if (dark) tint.copy(alpha = 0.50f) else tint.copy(alpha = 0.28f)
    val ink = if (dark) tokens.textPrimary else tokens.textSecondary
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(ground)
            .border(1.dp, edge, RoundedCornerShape(radius))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PdIcon(icon, null, tint, size = 16.dp)
        Column(Modifier.weight(1f)) {
            if (!title.isNullOrBlank()) {
                Text(title, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary))
                Spacer(Modifier.height(3.dp))
            }
            Text(body, style = ddSt(11.5f, FontWeight.Medium, ink, lh = 17f))
        }
    }
}

/** A number, a unit or a version: Latin order and start alignment inside an Arabic page. */
@Composable
internal fun DdLatin(text: String, tokens: DdTokens, size: Float = 12f, weight: FontWeight = FontWeight.Bold, color: Color? = null, modifier: Modifier = Modifier) {
    DdLtr {
        Text(
            text = text,
            style = ddSt(size, weight, color ?: tokens.textPrimary),
            textAlign = TextAlign.Start,
            modifier = modifier,
        )
    }
}

/** A price in the theme's own price colour, digits only, Latin order. */
@Composable
internal fun DdPrice(text: String, tokens: DdTokens, size: Float = 13f, modifier: Modifier = Modifier) {
    if (com.younes.pharmadex.hasArabicLetters(text)) {
        Text(
            text = com.younes.pharmadex.rtlRun(text),
            style = ddSt(size, FontWeight.ExtraBold, tokens.priceText),
            modifier = modifier,
        )
    } else {
        DdLatin(text, tokens, size = size, weight = FontWeight.ExtraBold, color = tokens.priceText, modifier = modifier)
    }
}

/** One line of a list inside a card: a dot at the top of the line, aligned in both directions. */
@Composable
internal fun DdBulletLine(text: String, tokens: DdTokens, dot: Color, size: Float = 12f) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dot),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = ddSt(size, FontWeight.Normal, tokens.textSecondary, lh = size * 1.55f),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Confirmation dialog for destructive actions. */
@Composable
internal fun DdConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, color = if (com.younes.pharmadex.ui.theme.AppThemeState.isDark) Color(0xFFF87171) else Color(0xFFB3261E), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancel) } },
    )
}

internal val DdTokens.brandInk: Color
    get() = if (isDark) Color(0xFF38BDF8) else brand
