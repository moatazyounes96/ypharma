package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import com.younes.pharmadex.ui.components.rememberDockInset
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
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

/**
 * The chrome the seven redesigned screens share (Moa's spec, 10 Dec 2026).
 *
 * The point of this file is that the seven screens cannot drift apart: one curved header, one page
 * canvas, one watermark treatment, one search field, one pill, one segmented control. Each of them
 * reads the same [DdTokens] table the drug details, home and settings redesigns read, so the four
 * themes are the app's own two axes (STANDARD/GLASS x LIGHT/DARK) and there is no fourth palette.
 *
 * Nothing here holds state or touches data: these are presentation pieces only.
 */

/** The header's bottom corners, the spec's 28dp on all seven screens. */
internal val DdHeaderShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/**
 * The unified curved header: an optional back control, the title, an optional subtitle, and a trailing
 * slot for the one action a screen owns (delete-all on notifications).
 *
 * [onBack] is null on a screen that is a bottom-bar tab rather than a pushed page, and then no back
 * control is drawn at all instead of a dead one.
 */
@Composable
internal fun DdCurvedHeader(
    tokens: DdTokens,
    ar: Boolean,
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    topEndAction: (@Composable () -> Unit)? = null,
    /**
     * The owner's 3D artwork for the tool this page is, drawn as-is beside the title and never
     * tinted (his instruction, 24 Dec 2026). Null draws nothing, which is every other page.
     */
    artRes: Int? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    /**
     * A screen with its own lockup instead of the pharmadex wordmark: it sits at the header's start,
     * after the back control, the way Talk draws it (owner, 30 Dec 2026). Null draws the wordmark.
     */
    brand: (@Composable () -> Unit)? = null,
) {
    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(tokens.header, tokens.headerTop)
    Box(Modifier.fillMaxWidth().clip(DdHeaderShape).background(tokens.header)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Row 1: Unified brand row with the original pharmadex PNG wordmark centred.
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            if (ar) PdIcons.ArrowRight else PdIcons.ArrowLeft,
                            if (ar) "رجوع" else "Back",
                            tokens.headerInk,
                            size = 20.dp,
                        )
                    }
                }
                if (brand != null) {
                    Row(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = if (onBack != null) 46.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { brand() }
                } else {
                    com.younes.pharmadex.ui.components.PdWordmark(
                        sizeSp = 24f,
                        onDark = true,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                if (topEndAction != null) {
                    Box(Modifier.align(Alignment.CenterEnd)) {
                        topEndAction()
                    }
                }
            }
            // Row 2: Page title, optional subtitle, and any screen-owned trailing controls.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (artRes != null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(artRes),
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = ddSt(16f, FontWeight.ExtraBold, tokens.headerInk),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = ddSt(11.5f, FontWeight.Medium, tokens.headerInk.copy(alpha = 0.74f)),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                trailing()
            }
        }
        tokens.headerHairline?.let { hair ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(hair))
        }
    }
}

/**
 * Page frame: the theme's canvas with the glass lights behind it, the header, one scrolling column of
 * cards, and the bottom bar when the screen has one. The scroll lives here so a card can never be cut
 * off by a fixed header.
 */
@Composable
internal fun DdScreenFrame(
    tokens: DdTokens,
    header: @Composable () -> Unit,
    /** Painted instead of the screen tokens' canvas when a screen draws from the four-theme set. */
    background: androidx.compose.ui.graphics.Brush? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    spacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .then(
                if (background != null) Modifier.background(background)
                else Modifier.background(tokens.canvas)
            )
            .ddGlassLights(tokens)
    ) {
        header()
        // The bar floats over the page instead of owning a row at the bottom of it (owner, 24 Dec
        // 2026): the page keeps the full height, the content scrolls under the bar, and the last card
        // clears it because the page pads its end by the bar's height plus the system inset.
        val dockInset = rememberDockInset()
        Box(Modifier.weight(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp + dockInset),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content,
            )
            bottomBar?.let { bar ->
                Box(Modifier.align(Alignment.BottomCenter)) { bar() }
            }
        }
    }
}

/**
 * A card's background mark: an 80dp glyph at -12°, clipped to the card it sits in, tinted to the
 * 11-14% the spec gives. Painted behind the content, never over a label.
 */
@Composable
internal fun BoxScope.DdWatermark(icon: ImageVector, tint: Color, size: Dp = 80.dp) {
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .size(size)
            .clipToBounds(),
    ) {
        PdIcon(icon, null, tint, Modifier.fillMaxSize().graphicsLayer(rotationZ = -12f))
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
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = ddSt(10f, FontWeight.ExtraBold, foreground),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A card's own heading, at the size the spec uses for a section inside a card. */
@Composable
internal fun DdCardTitle(text: String, tokens: DdTokens, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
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
    Box(modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
}

/**
 * The recessed search field: 44dp tall, 16dp corners, the search glyph in the screen's own accent, and
 * the value in Latin order when the field takes Latin names (the LASA screen's English-only box).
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
    /** When given, a field with text shows a clear control that calls this. */
    onClear: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PdIcon(PdIcons.Search, null, accent, size = 16.dp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val field: @Composable () -> Unit = {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = ddSt(13f, FontWeight.Medium, tokens.textPrimary),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (ltr) DdLtr { field() } else field()
        }
        // The mockup draws a clear control inside the field. It only exists while there is
        // something to clear, so an empty field stays the plain pill the other screens use.
        if (onClear != null && value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Close, null, tokens.textSecondary, size = 13.dp)
            }
        }
    }
}

/** The screen's primary action: brand red, 40dp tall, white ink. */
@Composable
internal fun DdPrimaryButton(
    label: String,
    tokens: DdTokens,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.brand)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            PdIcon(icon, null, Color.White, size = 16.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = ddSt(12f, FontWeight.ExtraBold, Color.White), maxLines = 1)
    }
}

/** A quiet action on the card's own surface. */
@Composable
internal fun DdQuietButton(
    label: String,
    tokens: DdTokens,
    onClick: () -> Unit,
    ink: Color? = null,
    modifier: Modifier = Modifier,
    // One action, one shape: the sheet draws the update action at 34 with a 14 radius, so a caller
    // that offers that action asks for it here instead of drawing its own button (main, 29 Dec 2026).
    minHeight: Dp = 32.dp,
    radius: Dp = 10.dp,
) {
    Box(
        modifier
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(radius))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(radius))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ddSt(11f, FontWeight.ExtraBold, ink ?: tokens.textPrimary), maxLines = 1)
    }
}

/** One capsule choice: the active one is filled with the screen's accent, white ink. */
@Composable
internal fun DdChip(
    label: String,
    selected: Boolean,
    tokens: DdTokens,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) accent else tokens.recessed)
            .border(1.dp, if (selected) accent else tokens.recessedBorder, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = ddSt(11.5f, if (selected) FontWeight.ExtraBold else FontWeight.Medium, if (selected) Color.White else tokens.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The two-mode switch (weight / age, and the same shape wherever a screen needs one): a recessed
 * trough with 4dp of padding and the active segment filled in the spec's crimson.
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
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(outer)
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, outer)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(inner)
                    .background(if (active) accent else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = ddSt(12f, if (active) FontWeight.ExtraBold else FontWeight.Medium, if (active) Color.White else tokens.textPrimary),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A notice: the amber "there is no reviewed rule", the amber official-notice line, the green advisory
 * box. [tint] colours the glyph and the border; the fill is the same tint at 10%.
 */
@Composable
internal fun DdNoticeCard(
    icon: ImageVector,
    tint: Color,
    title: String?,
    body: String,
    tokens: DdTokens,
    radius: Dp = 16.dp,
    modifier: Modifier = Modifier,
    /** The mockup's quiet weight: the panel ground with a tinted edge, no tint over the fill. */
    quiet: Boolean = false,
) {
    // On a dark page a 10% tint over the canvas turns muddy olive and the amber body text sits too
    // close to it in value. The dark themes blend the tint into the panel instead, so the banner reads
    // as a surface with a visible edge, and lift the body to the primary ink.
    val dark = tokens.isDark
    val ground = when {
        quiet -> tokens.panel
        dark -> androidx.compose.ui.graphics.lerp(tokens.panel, tint, 0.22f)
        else -> tint.copy(alpha = 0.10f)
    }
    val edge = if (quiet) tint.copy(alpha = 0.30f) else if (dark) tint.copy(alpha = 0.55f) else tint.copy(alpha = 0.30f)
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
                Text(title, style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary))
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

/**
 * The confirm step before something that cannot be undone (deleting a notification). Same shape the
 * screens already used, kept in one place so all seven ask the same way.
 */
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

/**
 * The brand crimson as ink: text, icons and tinted tiles drawn straight on a dark card. #0284C7 is
 * 3.0:1 on the dark card and less on its own 12% tint, so dark themes read the lifted crimson the
 * Settings accent row uses (#E4697F, about 6:1). Fills that carry white text keep [DdTokens.brand].
 */
internal val DdTokens.brandInk: Color
    get() = if (isDark) Color(0xFF38BDF8) else brand
