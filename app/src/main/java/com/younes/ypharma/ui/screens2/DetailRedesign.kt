@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.younes.ypharma.ui.screens2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons

/**
 * The presentation half of the drug details redesign (Moa's spec, 10 Dec 2026).
 *
 * Everything here is stateless and takes plain values: DetailScreen keeps its ViewModel, its
 * StateFlows and its callbacks and only hands the values down. Nothing in this file fetches.
 */

/** Text style in the screen's own font (Cairo on the Arabic page, Quicksand on the English one). */
@Composable
internal fun ddSt(size: Float, weight: FontWeight = FontWeight.Normal, color: Color, lh: Float? = null): TextStyle =
    TextStyle(
        fontFamily = LocalDetailFont.current,
        fontSize = size.sp,
        fontWeight = weight,
        color = color,
        lineHeight = (lh ?: (size * 1.35f)).sp,
        textDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr,
    )

/** Numbers, units and registration codes keep their Latin order inside an Arabic page. */
@Composable
internal fun DdLtr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { content() }
}

private fun DrawScope.ddGlow(glow: DdGlow) {
    // Fractions of the width, but a fixed band of height: the page is one long scroll, so a glow at
    // 8% of the whole column would sit above the fold and never be seen.
    val band = 1100.dp.toPx()
    val r = size.width * glow.radiusFrac * 1.7f
    val center = Offset(size.width * glow.xFrac, band * glow.yFrac)
    drawCircle(
        brush = Brush.radialGradient(listOf(glow.color, Color.Transparent), center = center, radius = r),
        radius = r,
        center = center,
    )
}

/**
 * The soft lights the two glass themes ask for, drawn on the page itself. The screen scrolls, so this
 * has to sit on the scrolling column rather than on a fixed backdrop: without it the glass themes
 * had nothing behind their translucent panes and read exactly like DARK.
 */
internal fun Modifier.ddGlassLights(tokens: DdTokens): Modifier =
    if (tokens.glows.isEmpty()) this else this.drawBehind { tokens.glows.forEach { ddGlow(it) } }

/** Page background: the theme's canvas, plus the soft lights the two glass themes ask for. */
@Composable
internal fun DdCanvas(tokens: DdTokens, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .drawBehind { tokens.glows.forEach { ddGlow(it) } },
        content = content,
    )
}

/**
 * One card in the theme's own material: fill, border, inner top edge and the light theme's soft shadow.
 *
 * [watermark] is the large, mostly transparent glyph the Settings redesign puts behind a card's own
 * content (the spec's 80dp Verified / Shield marks). It is drawn inside the same clipped box, so it can
 * never spill past the card's corners, and it is painted before the content, so it can never sit on
 * top of a label.
 */
@Composable
internal fun DdCard(
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    radius: Dp = 16.dp,
    padding: Dp = 16.dp,
    /**
     * The large, mostly transparent glyph the seven redesigned screens put behind a card's own
     * content (the spec's 80dp marks at -12 degrees). Drawn inside the same clipped box, before the
     * content, so it can neither spill past the corners nor sit on top of a label.
     */
    watermark: (@Composable BoxScope.() -> Unit)? = null,
    /**
     * A tinted surface for a card whose colour is the message, such as a warning. Null keeps the
     * standard card brush, so every existing caller renders exactly as it did before.
     */
    tint: Color? = null,
    /** Border colour for a tinted card. Null keeps the standard card border. */
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false)
                else Modifier
            )
            .clip(shape)
            .background(if (tint != null) Brush.verticalGradient(listOf(tint, tint)) else tokens.card)
            .border(1.dp, borderColor ?: tokens.cardBorder, shape)
    ) {
        watermark?.invoke(this)
        Column(Modifier.fillMaxWidth().padding(padding), content = content)
        tokens.cardTopHighlight?.let { hl ->
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, hl, Color.Transparent)))
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 1) Top app bar + the curved arch behind the hero card
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DdTopBar(
    ar: Boolean,
    title: String,
    saved: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit,
    onLanguage: () -> Unit,
    onSaved: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            // Mirrored by the layout direction, never by a hard-coded left/right chevron.
            YpIcon(if (ar) YpIcons.ChevronRight else YpIcons.ChevronLeft, if (ar) "رجوع" else "Back", tokens.headerInk, size = 20.dp)
        }
        Text(
            title,
            style = ddSt(14f, FontWeight.Bold, tokens.headerInk),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onLanguage)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (ar) "EN" else "ع", style = ddSt(12f, FontWeight.Bold, tokens.headerInk))
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onSaved),
            contentAlignment = Alignment.Center,
        ) {
            YpIcon(
                YpIcons.Bookmark,
                if (ar) "حفظ المنتج" else "Save product",
                if (saved) tokens.brand else tokens.headerInk,
                size = 20.dp,
            )
        }
    }
}

/** The 56dp arch that continues the header under the hero card, with its 30dp bottom corners. */
@Composable
internal fun DdArch(tokens: DdTokens) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
            .background(tokens.header)
    ) {
        tokens.headerHairline?.let { hair ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(hair))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 2) Hero card
// ---------------------------------------------------------------------------------------------

internal data class DdHeroModel(
    val name: String,
    val priceNumber: String?,
    val priceCurrency: String,
    /** True on the Arabic screen: the currency is drawn to the left of the number, so the number is
     *  read first (Moa, 10 Dec 2026: "خلي ج.م بعد الرقم مش قبله"). */
    val currencyLeads: Boolean = false,
    val concentrations: List<String>,
    val selectedConcentration: Int,
    val classes: List<String>,
    val ingredientLabel: String,
    val ingredients: List<Pair<String, String?>>,
    val unpairedStrength: String?,
    val routeLabel: String,
    val route: String?,
    val formLabel: String,
    val form: String?,
    val priceButtonLabel: String,
    val priceAvailable: Boolean,
    val priceBusy: Boolean,
    /** Availability as a percentage (0-100), or null when nothing measured it. */
    val availabilityPct: Double? = null,
)

@Composable
internal fun DdHeroCard(
    model: DdHeroModel,
    formIcon: ImageVector,
    tokens: DdTokens,
    onSelectConcentration: (Int) -> Unit,
    onPrices: () -> Unit,
) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // ---- identity row: the name takes the free space, the price badge never shrinks ----
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0EA5E9).copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            YpIcon(YpIcons.Pill, null, Color(0xFF0EA5E9), size = 22.dp)
                        }
                        Text(
                            model.name,
                            style = ddSt(21f, FontWeight.ExtraBold, tokens.textPrimary, 27f),
                            softWrap = true,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).testTag("detail-primary-name"),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    model.priceNumber?.let { num ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.recessed)
                                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            DdLtr {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val numText = @Composable {
                                        Text(
                                            num,
                                            style = ddSt(19f, FontWeight.ExtraBold, tokens.priceText, 22f),
                                            maxLines = 1,
                                            modifier = Modifier.testTag("detail-price-number"),
                                        )
                                    }
                                    val curText = @Composable {
                                        Text(
                                            model.priceCurrency,
                                            style = ddSt(12f, FontWeight.Bold, tokens.priceText),
                                            maxLines = 1,
                                            modifier = Modifier.testTag("detail-price-currency"),
                                        )
                                    }
                                    if (model.currencyLeads) { curText(); numText() } else { numText(); curText() }
                                }
                            }
                        }
                    }
                        DdAvailabilityStars(model.availabilityPct, ar = model.currencyLeads, tokens = tokens)
                    }
                }

                // ---- concentrations ----
                if (model.concentrations.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.padding(start = 52.dp).testTag("detail-strength-row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        model.concentrations.forEachIndexed { index, label ->
                            val active = index == model.selectedConcentration
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) tokens.emerald else tokens.recessed)
                                    .border(
                                        1.dp,
                                        if (active) tokens.emerald else tokens.recessedBorder,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable { onSelectConcentration(index) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                val chipText: @Composable () -> Unit = {
                                    Text(
                                        label,
                                        style = ddSt(
                                            12f,
                                            FontWeight.ExtraBold,
                                            if (active) Color.White else tokens.textSecondary,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                if (com.younes.ypharma.hasArabicLetters(label)) chipText() else DdLtr { chipText() }
                            }
                        }
                    }
                }

            }

            // ---- therapeutic class tags, no "المجموعة العلاجية:" prefix ----
            if (model.classes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    model.classes.forEach { tag ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.recessed)
                                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                tag,
                                style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // ---- active ingredient panel ----
            if (model.ingredients.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.emeraldSurface)
                        .border(1.dp, tokens.emeraldBorder, RoundedCornerShape(16.dp))
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(tokens.emerald),
                            contentAlignment = Alignment.Center,
                        ) {
                            YpIcon(YpIcons.Molecule, null, Color.White, size = 15.dp)
                        }
                        Text(model.ingredientLabel, style = ddSt(11f, FontWeight.ExtraBold, tokens.emerald))
                    }
                    model.ingredients.forEachIndexed { index, row ->
                        if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.emeraldDivider))
                        // The name gets the full width and the dose chip sits under it. Side by side, a
                        // long chip ("156 مجم/5 مل + 125 مجم + 143.49 مجم") measured at its own width
                        // first, took the whole row and squeezed the ingredient name to one character
                        // per line, then drew outside the card (owner's screenshot, 16 Dec 2026).
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                row.first,
                                style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                                modifier = Modifier.fillMaxWidth(),
                                softWrap = true,
                            )
                            row.second?.let { dose ->
                                // One Text node carries the chip: background, border and padding sit on
                                // the text itself, so the chip cannot measure narrower than its content
                                // and clip the strength (the first ingredient read "1000..." before).
                                val doseText: @Composable () -> Unit = {
                                    Text(
                                        dose,
                                        style = ddSt(12f, FontWeight.ExtraBold, tokens.emerald),
                                        softWrap = true,
                                        maxLines = 2,
                                        modifier = Modifier
                                            .background(if (tokens.isDark) tokens.recessed else Color.White, RoundedCornerShape(8.dp))
                                            .border(1.dp, tokens.emeraldBorder, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                }
                                if (com.younes.ypharma.hasArabicLetters(dose)) doseText() else DdLtr { doseText() }
                            }
                        }
                    }
                    model.unpairedStrength?.let {
                        Text(it, style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary), softWrap = true)
                    }
                }
            }

            // ---- route + dosage form: two equal cards, both icons are watermarks behind the text ----
            if (model.route != null || model.form != null) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    model.route?.let { route ->
                        DdTile(tokens, model.routeLabel, route, com.younes.ypharma.ui.components.DosageFormVisualizer.routeIcon(route), tilt = -35f)
                    }
                    model.form?.let { form ->
                        DdTile(tokens, model.formLabel, form, formIcon, tilt = -42f)
                    }
                }
            }

            // ---- primary action ----
            if (model.priceAvailable) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.brand)
                        .clickable(enabled = !model.priceBusy, onClick = onPrices),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // The glyph is drawn in every state. A spinner in its place was captured as a
                        // lone arc that sat above the label; the button's interior stays the glyph and
                        // the label, and a button that is still waiting just reads quieter.
                        YpIcon(
                            DdStoreIcon,
                            null,
                            Color.White.copy(alpha = if (model.priceBusy) 0.55f else 1f),
                            size = 16.dp,
                        )
                        Text(model.priceButtonLabel, style = ddSt(14f, FontWeight.Bold, Color.White))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DdTile(
    tokens: DdTokens,
    label: String,
    value: String,
    icon: ImageVector,
    tilt: Float = 0f,
) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
            .clipToBounds(),
    ) {
        YpIcon(
            icon, null, tokens.textSecondary.copy(alpha = 0.18f), size = 56.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
                .graphicsLayer { rotationZ = tilt },
        )
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary))
            Text(
                value,
                style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                softWrap = true,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 3) Quick tools, 2x2: no front icon in a box, the icon is a tilted watermark
// ---------------------------------------------------------------------------------------------

internal data class DdTool(
    val title: String,
    val sub: String,
    val accent: Color,
    val icon: ImageVector,
    /**
     * Home / Medicines (spec §3.3): the closing card runs the full width so the third row has no
     * gap beside it, and it is a little shorter than the grid cards. Defaults keep the details
     * screen's 2x2 grid exactly as it was.
     */
    val fullWidth: Boolean = false,
    val minHeight: Dp = 84.dp,
    val watermark: Dp = 56.dp,
    /** A stable identity for the device sweep: a card a machine can name, not a word it must match.
     *  Before onClick on purpose: onClick stays last so the `DdTool(...) { }` call sites keep their
     *  trailing lambda (a tag after it made every one of them a type error). */
    val tag: String = "",
    /** Last, so the existing `DdTool(...) { }` call sites keep their trailing lambda. */
    val onClick: () -> Unit,
)

@Composable
internal fun DdToolsGrid(tools: List<DdTool>, tokens: DdTokens) {
    // A full-width tool takes its own row; the rest pair up in twos. Built in order, so the grid
    // never reorders a caller's list.
    val rows = mutableListOf<List<DdTool>>()
    val pair = mutableListOf<DdTool>()
    tools.forEach { tool ->
        if (tool.fullWidth) {
            if (pair.isNotEmpty()) { rows += pair.toList(); pair.clear() }
            rows += listOf(tool)
        } else {
            pair += tool
            if (pair.size == 2) { rows += pair.toList(); pair.clear() }
        }
    }
    if (pair.isNotEmpty()) rows += pair.toList()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowTools ->
            // The two cards in a row take the taller one's height (Moa, 11 Dec 2026): with the
            // Availability line wrapping to two lines, its card used to stand shorter than the
            // Similar medicines card beside it and the pair read as two different components.
            // IntrinsicSize.Max measures the row once, so both cards match whatever the longest
            // string in that row needs; the text inside stays top-aligned.
            Row(
                Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowTools.forEach { tool ->
                    DdToolCard(tool, tokens, if (tool.fullWidth) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxHeight())
                }
                if (rowTools.size == 1 && !rowTools[0].fullWidth) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DdToolCard(tool: DdTool, tokens: DdTokens, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .heightIn(min = tool.minHeight)
            .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .clipToBounds()
            .then(if (tool.tag.isNotEmpty()) Modifier.testTag(tool.tag) else Modifier)
            .clickable(onClick = tool.onClick),
    ) {
        YpIcon(
            tool.icon, null, tool.accent.copy(alpha = 0.16f), size = tool.watermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 8.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        Column(
            Modifier.fillMaxWidth().align(Alignment.TopStart).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(tool.title, style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary), softWrap = true)
            Text(
                tool.sub,
                style = ddSt(11f, FontWeight.SemiBold, tool.accent),
                softWrap = true,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4) Manufacturer + registration in one card
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DdMakerCard(
    makerLabel: String,
    makerName: String?,
    originLabel: String?,
    logo: ImageBitmap?,
    registrationLabel: String,
    registrationNumber: String?,
    statusLabel: String?,
    registrationExtra: String? = null,
    tokens: DdTokens,
    onCopyRegistration: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    DdCard(tokens, padding = 0.dp) {
        // Keep text and the real watermark in separate lanes in both layout directions.
        Row(
            Modifier.fillMaxWidth().clipToBounds().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(makerLabel, style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary))
                if (makerName != null) {
                    Text(
                        makerName,
                        style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                        softWrap = true,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("detail-maker-name"),
                    )
                }
                originLabel?.let {
                    Box(
                        Modifier
                            .padding(top = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("detail-maker-origin"),
                    ) {
                        Text(it, style = ddSt(11f, FontWeight.Bold, tokens.textSecondary), maxLines = 1)
                    }
                }
            }
            // No fallback graphic when the manufacturer has no logo.
            if (logo != null) {
                // Size from the mark's own aspect: square marks keep the 96dp box, wide lockups get up
                // to 132dp of width with proportional height, so a wordmark reads without crowding a
                // long maker name.
                val aspect = logo.width.toFloat() / logo.height.coerceAtLeast(1)
                val wide = aspect > 1.4f
                val boxW = if (wide) 132.dp else 96.dp
                val boxH = if (wide) (132f / aspect).dp else 96.dp
                val fitsByWidth = aspect > boxW.value / boxH.value
                val fitW = if (fitsByWidth) boxW else (boxH.value * aspect).dp
                val fitH = if (fitsByWidth) (boxW.value / aspect).dp else boxH
                // Dark theme only: the mark itself is drawn in the theme's light text colour so it
                // reads on the dark card. No halo and no tile behind it, and the light theme keeps the
                // shipped 7% watermark unchanged.
                val markAlpha = if (tokens.isDark) 0.35f else 0.07f
                Box(Modifier.size(width = boxW, height = boxH).testTag("detail-maker-logo"), contentAlignment = Alignment.Center) {
                    Image(
                        bitmap = logo,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (tokens.isDark) ColorFilter.tint(tokens.textPrimary, BlendMode.SrcIn) else null,
                        modifier = Modifier.size(width = fitW, height = fitH)
                            .graphicsLayer { rotationZ = -12f; alpha = markAlpha },
                    )
                }
            }
        }
        if (registrationNumber != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(registrationLabel, style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary))
                    Row(
                        Modifier.clickable {
                            clipboard.setText(AnnotatedString(registrationNumber))
                            onCopyRegistration()
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DdLtr {
                            Text(registrationNumber, style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 1)
                        }
                        YpIcon(YpIcons.Clipboard, null, tokens.textSecondary, size = 14.dp)
                    }
                    registrationExtra?.let {
                        Text(it, style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary), softWrap = true)
                    }
                }
                statusLabel?.let {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.emeraldSurface)
                            .border(1.dp, tokens.emeraldBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        YpIcon(YpIcons.Check, null, tokens.emerald, size = 12.dp)
                        Text(it, style = ddSt(11f, FontWeight.Bold, tokens.emerald), maxLines = 1)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 5) Leaflet accordion: one card, a divider per section, bullets as real rows
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DdSectionTitle(text: String, tokens: DdTokens) {
    Text(
        text,
        style = ddSt(12f, FontWeight.ExtraBold, tokens.textSecondary),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
    )
}

/** Outline glyph in the app's own icon style: 24 grid, one 1.8 stroke, round caps and joins. */
private fun ddGlyph(name: String, pathData: String): ImageVector = ImageVector.Builder(
    name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
    viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
    fill = null,
    stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
    strokeLineWidth = 1.8f,
    strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
    strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
).build()

/** Lucide's flask-conical: the leaflet's composition mark. A flask, never a cross. */
internal val DdFlaskIcon: ImageVector = ddGlyph(
    "dd-flask",
    "M10,2 v7.5 a2,2 0 0 1 -0.21,0.9 L4.72,20.55 a1,1 0 0 0 0.9,1.45 h12.76 a1,1 0 0 0 0.9,-1.45 L14.21,10.4 A2,2 0 0 1 14,9.5 V2 M8.5,2 h7 M7,16 h10",
)

/** Lucide's bell-ring: the mockup's Remind mark, a ringing bell rather than a plain one. */
internal val DdBellRingIcon: ImageVector = ddGlyph(
    "dd-bell-ring",
    "M10.3,21 a2,2 0 0 0 3.4,0 M22,8 c0,-2.3 -0.8,-4.3 -2,-6 M3.3,15.3 A1,1 0 0 0 4,17 h16 a1,1 0 0 0 0.74,-1.67 C19.4,14 18,12.5 18,8 A6,6 0 0 0 6,8 c0,4.5 -1.4,6 -2.7,7.3 M4,2 C2.8,3.7 2,5.7 2,8",
)

/** Lucide's arrow-left-right: the mockup's Alternatives mark, two arrows rather than a cycle. */
internal val DdArrowLeftRightIcon: ImageVector = ddGlyph(
    "dd-arrow-left-right",
    "M8,3 L4,7 L8,11 M4,7 H20 M16,21 L20,17 L16,13 M20,17 H4",
)

/** Lucide's package-check: the mockup's Availability mark. */
internal val DdPackageCheckIcon: ImageVector = ddGlyph(
    "dd-package-check",
    "m16,16 2,2 4,-4 M21,10 V8 a2,2 0 0 0 -1,-1.73 l-7,-4 a2,2 0 0 0 -2,0 l-7,4 A2,2 0 0 0 3,8 v8 a2,2 0 0 0 1,1.73 l7,4 a2,2 0 0 0 2,0 l2,-1.14 M7.5,4.27 L16.5,9.42 M3.29,7 L12,12 L20.71,7 M12,22 V12",
)

/** Lucide's shield-alert: the mockup's Interactions mark. */
internal val DdShieldAlertIcon: ImageVector = ddGlyph(
    "dd-shield-alert",
    "M20,13 c0,5 -3.5,7.5 -7.66,8.95 a1,1 0 0 1 -0.67,-0.01 C7.5,20.5 4,18 4,13 V6 a1,1 0 0 1 1,-1 c2,0 4.5,-1.2 6.24,-2.72 a1.17,1.17 0 0 1 1.52,0 C14.51,3.81 17,5 19,5 a1,1 0 0 1 1,1 Z M12,8 v4 M12,16 h0.01",
)

/**
 * The mockup's mark on the primary price button: one awning over one plain front, every stroke
 * joined to the rest, so it cannot leave a speck on the label the way the old storefront did.
 */
internal val DdStoreIcon: ImageVector = ddGlyph(
    "dd-store",
    "M3,9 L5,4 H19 L21,9 Z M5,9 V20 a1.8,1.8 0 0 0 1.8,1.8 H17.2 A1.8,1.8 0 0 0 19,20 V9 M9.6,21.8 v-5 a1,1 0 0 1 1,-1 h2.8 a1,1 0 0 1 1,1 v5",
)

/**
 * A bullet: a 6dp dot in its own box and the text in a weighted child, so a wrapped line stays
 * aligned under the first one instead of sliding under the dot. The dot takes the colour of the
 * section it belongs to, which is how the mockup tells the leaflet sections apart.
 */
/**
 * A leaflet row the record itself numbered: the number is the marker, so no bullet is drawn beside it
 * and the number is shown exactly as the record writes it.
 */
@Composable
internal fun DdNumberedRow(marker: String, text: String, tokens: DdTokens, color: Color = tokens.textPrimary) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            marker,
            style = ddSt(12f, FontWeight.Bold, color, 19f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(22.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = ddSt(12f, FontWeight.Normal, color, 19f),
            modifier = Modifier.weight(1f),
            softWrap = true,
        )
    }
}

@Composable
internal fun DdBulletRow(
    text: String,
    tokens: DdTokens,
    bold: Boolean = false,
    dot: Color = tokens.emerald,
    color: Color = tokens.textPrimary,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 6.5.dp).size(6.dp).clip(CircleShape).background(dot),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = ddSt(if (bold) 13f else 12f, if (bold) FontWeight.Bold else FontWeight.Normal, color, 19f),
            modifier = Modifier.weight(1f),
            softWrap = true,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 6) Reviews
// ---------------------------------------------------------------------------------------------

internal data class DdReviewItem(
    val name: String,
    val rating: Int,
    val body: String,
    val whenText: String,
    val pending: Boolean,
)

private const val StarPath = "M12 2.5l2.9 6.1 6.6.8-4.9 4.6 1.3 6.6L12 17.2 6.1 20.6l1.3-6.6L2.5 9.4l6.6-.8z"

@Composable
private fun DdStar(size: Dp, color: Color) {
    val path = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(StarPath).toPath() }
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            drawPath(path, color)
        }
    }
}

/**
 * The percentage one full star stands for. Five stars read as 85%, not 100%: Moa's scale, 17 Dec
 * 2026, so one star is 17%. It lives here as one constant because the divisor is the number most
 * likely to change, and nothing else in the composable should have to move with it.
 */
internal const val AVAILABILITY_PCT_PER_STAR = 17.0
internal const val AVAILABILITY_STARS = 5

/** Filled stars for a percentage, or null when nothing measured it. */
internal fun availabilityFilledStars(pct: Double?): Int? {
    if (pct == null || pct.isNaN()) return null
    val filled = kotlin.math.round(pct / AVAILABILITY_PCT_PER_STAR).toInt()
    return filled.coerceIn(0, AVAILABILITY_STARS)
}

/**
 * The availability row: five stars and the percentage under them. A product nobody measured draws
 * nothing at all, because "we did not measure" is not "unavailable"; a measured zero draws five
 * empty stars and "0%", which is a fact about the product.
 */
@Composable
internal fun DdAvailabilityStars(pct: Double?, ar: Boolean, tokens: DdTokens) {
    val filled = availabilityFilledStars(pct) ?: return
    val shown = kotlin.math.round(pct ?: 0.0).toInt()
    Column(horizontalAlignment = Alignment.End) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (n in 1..AVAILABILITY_STARS) {
                DdStar(
                    11.dp,
                    if (n <= filled) Color(0xFFF2A21B) else tokens.textSecondary.copy(alpha = 0.30f),
                )
            }
        }
        Text(
            com.younes.ypharma.ArNum.digits("$shown", ar) + "%",
            style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
            modifier = Modifier.testTag("detail-availability-pct"),
        )
    }
}

@Composable
internal fun DdReviewsHeader(ar: Boolean, countLabel: String, tokens: DdTokens) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (ar) "التقييمات والآراء" else "Ratings & reviews", style = ddSt(12f, FontWeight.ExtraBold, tokens.textSecondary), modifier = Modifier.weight(1f))
        Text(countLabel, style = ddSt(11.5f, FontWeight.SemiBold, tokens.textSecondary))
    }
}

/** Guest state: one compressed bar, no stars and no field to fill in. */
@Composable
internal fun DdReviewsGuest(ar: Boolean, tokens: DdTokens, onSignIn: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.brand.copy(alpha = 0.10f))
            .border(1.dp, tokens.brand.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (ar) "سجّل الدخول لإضافة تقييم أو تعليق" else "Sign in to rate or comment",
            style = ddSt(12.5f, FontWeight.SemiBold, tokens.textPrimary),
            modifier = Modifier.weight(1f),
            softWrap = true,
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.brand)
                .clickable(onClick = onSignIn)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(if (ar) "تسجيل الدخول" else "Sign in", style = ddSt(12f, FontWeight.Bold, Color.White), maxLines = 1)
        }
    }
}

/** Signed in: average, the five stars, the comment field and the send button, all already visible. */
@Composable
internal fun DdReviewsSignedIn(
    ar: Boolean,
    count: Int,
    average: Double?,
    pick: Int,
    onPick: (Int) -> Unit,
    text: String,
    onText: (String) -> Unit,
    onSend: () -> Unit,
    sendEnabled: Boolean,
    comments: List<DdReviewItem>,
    tokens: DdTokens,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (count > 0 && average != null) {
                DdLtr {
                    Text(String.format(java.util.Locale.US, "%.1f", average), style = ddSt(30f, FontWeight.ExtraBold, tokens.textPrimary, 32f), maxLines = 1)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        val filled = Math.round(average).toInt()
                        for (n in 1..5) DdStar(13.dp, if (n <= filled) Color(0xFFF2A21B) else tokens.textSecondary.copy(alpha = 0.35f))
                    }
                    Text(if (ar) "$count تقييم" else if (count == 1) "1 rating" else "$count ratings", style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary))
                }
            } else {
                Text(
                    if (ar) "كن أول من يقيّم هذه المعلومات" else "Be the first to rate this information",
                    style = ddSt(13f, FontWeight.SemiBold, tokens.textPrimary),
                    modifier = Modifier.weight(1f),
                    softWrap = true,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (n in 1..5) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).clickable { onPick(n) },
                    contentAlignment = Alignment.Center,
                ) {
                    DdStar(28.dp, if (n <= pick) Color(0xFFF2A21B) else tokens.textSecondary.copy(alpha = 0.30f))
                }
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = onText,
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            textStyle = ddSt(13.5f, FontWeight.Normal, tokens.textPrimary, 20f),
            placeholder = {
                Text(
                    if (ar) "اكتب تعليقك (اختياري)" else "Write a comment (optional)",
                    style = ddSt(13f, FontWeight.Normal, tokens.textSecondary),
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.recessed,
                unfocusedContainerColor = tokens.recessed,
                focusedBorderColor = tokens.brand.copy(alpha = 0.55f),
                unfocusedBorderColor = tokens.recessedBorder,
                cursorColor = tokens.brand,
            ),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (sendEnabled) tokens.brand else tokens.recessed)
                .border(1.dp, if (sendEnabled) tokens.brand else tokens.recessedBorder, RoundedCornerShape(14.dp))
                .clickable(enabled = sendEnabled, onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (ar) "إرسال" else "Submit",
                style = ddSt(13.5f, FontWeight.Bold, if (sendEnabled) Color.White else tokens.textSecondary),
            )
        }
        if (comments.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                comments.forEach { c ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(tokens.recessed),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(c.name.take(1).uppercase(), style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                                Text(c.name, style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(c.whenText, style = ddSt(11f, FontWeight.Normal, tokens.textSecondary), maxLines = 1)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                for (n in 1..5) DdStar(10.dp, if (n <= c.rating) Color(0xFFF2A21B) else tokens.textSecondary.copy(alpha = 0.30f))
                            }
                            Text(c.body, style = ddSt(13f, FontWeight.Normal, tokens.textPrimary, 19f), softWrap = true)
                            if (c.pending) Text(if (ar) "قيد المراجعة" else "Pending review", style = ddSt(11f, FontWeight.Normal, tokens.textSecondary))
                        }
                    }
                }
            }
        }
    }
}
