@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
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
import com.younes.pharmadex.ui.theme.PdFont
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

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
    radius: Dp = 22.dp,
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
                if (tokens.cardShadow > 0.dp) Modifier.shadow(
                    elevation = tokens.cardShadow,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x16111318),
                    spotColor = Color(0x14111318),
                )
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
    val fc = com.younes.pharmadex.ui.theme.fusionColors()
    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(fc.canvas)
    Box(
        Modifier
            .fillMaxWidth()
            .background(fc.canvas)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .heightIn(min = 42.dp),
    ) {
        com.younes.pharmadex.ui.components.FusionBackCircle(
            onClick = onBack,
            colors = fc,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = if (ar) "تفاصيل الدواء" else "Drug Details",
            style = ddSt(17f, FontWeight.Black, fc.ink),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 56.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .then(
                        if (!fc.isDark) Modifier.shadow(6.dp, CircleShape, clip = false, ambientColor = Color(0x1A111318), spotColor = Color(0x14111318))
                        else Modifier
                    )
                    .clip(CircleShape)
                    .background(fc.glassSolid)
                    .border(1.dp, fc.glassBorder, CircleShape)
                    .clickable(onClick = onSaved),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    PdIcons.Bookmark,
                    if (ar) "حفظ المنتج" else "Save product",
                    if (saved) Color(0xFFEC4899) else fc.ink2,
                    size = 19.dp,
                )
            }
        }
    }
}

/** Fusion flat canvas spacer (replaces the old dark curved arch behind the hero card). */
@Composable
internal fun DdArch(tokens: DdTokens) {
    Spacer(Modifier.fillMaxWidth().height(4.dp))
}

// ---------------------------------------------------------------------------------------------
// 2) Hero card
// ---------------------------------------------------------------------------------------------

/**
 * The price, drawn the way he sketched it on 22 Dec 2026: the integer large, and beside it one small
 * two-line block - the decimals on top, the currency under them - with a hairline between the two
 * zones. Before this the pieces sat loose around the number: the decimals floated above the
 * integer's cap and the currency hung below its baseline, so it read as three stray numbers.
 *
 * The currency arrives already worded for the screen (the Arabic mark or EGP), so the lockup never
 * mixes languages itself: it draws exactly the one string it is given.
 */
@Composable
internal fun DdPriceLockup(
    number: String?,
    currency: String,
    priceColor: Color,
    currencyColor: Color,
    intSize: Float = 30f,
    modifier: Modifier = Modifier,
) {
    if (number.isNullOrBlank()) return
    // His own block draws it: this wrapper only splits the number and hands it the colours, the fonts
    // and a height. Nothing is drawn when there is no price, and the currency is whatever the screen's
    // language asked for.
    val parts = number.trim().split('.', '\u066B')
    val intPart = parts.firstOrNull().orEmpty()
    val decPart = parts.getOrNull(1)?.take(2)?.takeIf { it.isNotBlank() }.orEmpty()
    PriceBox(
        integer = intPart,
        decimals = decPart,
        currency = currency,
        color = priceColor,
        currencyColor = currencyColor,
        numberFont = PdFont.Poppins,
        currencyFont = PdFont.Cairo,
        // His note of 22 Dec 2026: the hero's block was too tall as well. The height the caller asks
        // for is scaled down a little; the integer, the 00 and the ج.م keep their places.
        height = (intSize * 0.85f).dp,
        modifier = modifier,
    )
}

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
    val packLabel: String? = null,
    val missingIngredients: String? = null,
)

@Composable
internal fun DdHeroCard(
    model: DdHeroModel,
    formIcon: ImageVector,
    tokens: DdTokens,
    onSelectConcentration: (Int) -> Unit,
    leadingVisual: (@Composable () -> Unit)? = null,
) {
    DdCard(tokens, radius = 24.dp, padding = 16.dp) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // ---- identity row: the name takes the free space, the price badge never shrinks ----
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Same note: the hero carries no round pill tile any more.
                        leadingVisual?.invoke()
                        Text(
                            model.name,
                            // At 200% text the name broke inside a word and truncated ("Panado l /
                            // Adva...") because the price badge keeps its width beside it (his
                            // verdicts on 1.0.62, 22 Dec 2026). Above 1.5x the name gives up some of
                            // its size and takes a fourth line instead, so it keeps its words.
                            style = if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
                                ddSt(17f, FontWeight.ExtraBold, tokens.textPrimary, 22f)
                            } else {
                                ddSt(21f, FontWeight.ExtraBold, tokens.textPrimary, 27f)
                            },
                            softWrap = true,
                            maxLines = if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) 4 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).testTag("detail-primary-name"),
                        )
                    }
                    DdPriceLockup(
                        number = model.priceNumber,
                        currency = model.priceCurrency,
                        priceColor = tokens.priceText,
                        currencyColor = tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }

                // ---- concentrations ----
                if (model.packLabel != null) {
                    Text(
                        model.packLabel,
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.brandInk),
                        modifier = Modifier.padding(start = 52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.brandInk.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("detail-pack-chip"),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else if (model.concentrations.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.padding(start = 52.dp).testTag("detail-strength-row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        model.concentrations.forEachIndexed { index, label ->
                            val active = index == model.selectedConcentration
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) tokens.emerald.copy(alpha = 0.14f) else tokens.recessed)
                                    .border(
                                        1.dp,
                                        if (active) tokens.emerald.copy(alpha = 0.34f) else tokens.recessedBorder,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable { onSelectConcentration(index) }
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                            ) {
                                val chipText: @Composable () -> Unit = {
                                    Text(
                                        label,
                                        style = ddSt(
                                            11.5f,
                                            FontWeight.ExtraBold,
                                            if (active) tokens.emerald else tokens.textSecondary,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                if (com.younes.pharmadex.hasArabicLetters(label)) chipText() else DdLtr { chipText() }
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
            if (model.ingredients.isNotEmpty() || model.missingIngredients != null) {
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
                            PdIcon(PdIcons.Molecule, null, Color.White, size = 15.dp)
                        }
                        Text(model.ingredientLabel, style = ddSt(11f, FontWeight.ExtraBold, tokens.emerald))
                    }
                    model.missingIngredients?.let {
                        Text(it, style = ddSt(13f, FontWeight.Medium, tokens.textSecondary))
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
                                            .background(tokens.emerald.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                            .border(1.dp, tokens.emerald.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                                if (com.younes.pharmadex.hasArabicLetters(dose)) doseText() else DdLtr { doseText() }
                            }
                        }
                    }
                    model.unpairedStrength?.let {
                        Text(it, style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary), softWrap = true)
                    }
                }
            }

            // ---- route + dosage form + pack: equal cards with subtle tilted background watermark icons ----
            if (model.route != null || model.form != null || !model.packLabel.isNullOrBlank()) {
                val packText = model.packLabel?.substringAfter(":")?.trim().takeUnless { it.isNullOrBlank() } ?: model.packLabel
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    model.route?.let { route ->
                        DdTile(
                            tokens = tokens,
                            label = model.routeLabel,
                            value = route,
                            icon = com.younes.pharmadex.ui.components.DosageFormVisualizer.routeIcon(route),
                            tilt = -12f,
                            wmTint = Color(0xFF38BDF8),
                        )
                    }
                    model.form?.let { form ->
                        DdTile(
                            tokens = tokens,
                            label = model.formLabel,
                            value = form,
                            icon = formIcon,
                            tilt = -12f,
                            wmTint = tokens.emerald,
                        )
                    }
                    packText?.let { pack ->
                        DdTile(
                            tokens = tokens,
                            label = if (com.younes.pharmadex.hasArabicLetters(model.routeLabel)) "العبوة" else "Pack",
                            value = pack,
                            icon = PdIcons.Layers,
                            tilt = -12f,
                            wmTint = Color(0xFF6366F1),
                        )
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
    tilt: Float = -12f,
    wmTint: Color = tokens.textSecondary,
) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(14.dp))
            .clipToBounds(),
    ) {
        PdIcon(
            icon, null, wmTint.copy(alpha = 0.18f), size = 46.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp)
                .graphicsLayer { rotationZ = tilt },
        )
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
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
    /**
     * The owner's own 3D artwork for this tool, drawn as-is and never tinted (his instruction,
     * 24 Dec 2026: "من غير أي تلوين أو تغيير في الشكل"). Null keeps the vector glyph, which is what
     * every other card still uses.
     */
    val artRes: Int? = null,
    /** A stable identity for the device sweep: a card a machine can name, not a word it must match.
     *  Before onClick on purpose: onClick stays last so the `DdTool(...) { }` call sites keep their
     *  trailing lambda (a tag after it made every one of them a type error). */
    val tag: String = "",
    /** Last, so the existing `DdTool(...) { }` call sites keep their trailing lambda. */
    val onClick: () -> Unit,
)

@Composable
internal fun DdToolsGrid(
    tools: List<DdTool>,
    tokens: DdTokens,
    /**
     * The drug page's cards are one treatment: white, the same hairline and the same soft shadow as
     * every other card on that page. The home grid keeps its accent-tinted frame, so this defaults
     * to false and no other caller moves (his defect, 30 Dec 2026: "a strange colour on the borders"
     * on the Alternatives and Availability cards).
     */
    neutralFrame: Boolean = false,
) {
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
                    DdToolCard(
                        tool, tokens,
                        if (tool.fullWidth) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxHeight(),
                        neutralFrame = neutralFrame,
                    )
                }
                if (rowTools.size == 1 && !rowTools[0].fullWidth) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DdToolCard(
    tool: DdTool,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    neutralFrame: Boolean = false,
) {
    val shape = RoundedCornerShape(20.dp)
    if (neutralFrame) {
        // One frame for the whole drug page: the card's own white, the page's hairline, the page's
        // shadow. The tool's accent stays on its bar and its label, never on the edge.
        Box(
            modifier
                .heightIn(min = maxOf(tool.minHeight, 102.dp))
                .ddCardShadow(shape)
                .clip(shape)
                .background(tokens.card)
                .border(1.dp, Color(0xFFEBF0F4), shape)
                .clipToBounds()
                .then(if (tool.tag.isNotEmpty()) Modifier.testTag(tool.tag) else Modifier)
                .clickable(onClick = tool.onClick),
        ) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 13.dp)
                    .width(3.5.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(topEnd = 99.dp, bottomEnd = 99.dp))
                    .background(tool.accent)
            )
            PdIcon(
                tool.icon, null, tool.accent.copy(alpha = if (tokens.isDark) 0.18f else 0.13f), size = tool.watermark,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer { rotationZ = -10f },
            )
            Column(
                Modifier.fillMaxSize().padding(start = 15.dp, end = 14.dp, top = 14.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    tool.title,
                    style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tool.accent.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
                        .border(1.dp, Color(0xFFEBF0F4), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.5.dp),
                ) {
                    Text(
                        tool.sub,
                        style = ddSt(10.5f, FontWeight.ExtraBold, if (tokens.isDark) Color.White.copy(alpha = 0.92f) else tool.accent),
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        return
    }
    val cardBg = if (tokens.isDark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF1C212C),
                Color(0xFF13171F),
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White,
                tool.accent.copy(alpha = 0.09f),
            )
        )
    }
    val cardBorderColor = tool.accent.copy(alpha = if (tokens.isDark) 0.28f else 0.24f)
    Box(
        modifier
            .heightIn(min = maxOf(tool.minHeight, 102.dp))
            .then(if (tokens.cardShadow > 0.dp && !tokens.isDark) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(cardBg)
            .border(1.25.dp, cardBorderColor, shape)
            .clipToBounds()
            .then(if (tool.tag.isNotEmpty()) Modifier.testTag(tool.tag) else Modifier)
            .clickable(onClick = tool.onClick),
    ) {
        // Semantic top-start accent bar
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(top = 13.dp)
                .width(3.5.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(topEnd = 99.dp, bottomEnd = 99.dp))
                .background(tool.accent)
        )
        PdIcon(
            tool.icon, null, tool.accent.copy(alpha = if (tokens.isDark) 0.22f else 0.16f), size = tool.watermark,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .graphicsLayer { rotationZ = -10f },
        )
        Column(
            Modifier.fillMaxSize().padding(start = 15.dp, end = 14.dp, top = 14.dp, bottom = 13.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                tool.title,
                style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
                softWrap = true,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (tokens.isDark) tool.accent.copy(alpha = 0.16f) else tool.accent.copy(alpha = 0.11f))
                    .border(1.dp, cardBorderColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.5.dp),
            ) {
                Text(
                    tool.sub,
                    style = ddSt(10.5f, FontWeight.ExtraBold, if (tokens.isDark) Color.White.copy(alpha = 0.92f) else tool.accent),
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
                        PdIcon(PdIcons.Clipboard, null, tokens.textSecondary, size = 14.dp)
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
                        PdIcon(PdIcons.Check, null, tokens.emerald, size = 12.dp)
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


// ---------------------------------------------------------------------------------------------
// 7) Legal Classification Card (Hidden automatically when no schedule is registered)
// ---------------------------------------------------------------------------------------------

internal data class DdLegalModel(
    val code: String? = null,
    val scheduleBadge: String?,
    val subtitle: String? = null,
    val legalReference: String? = null,
    val footnoteAr: String = "يُراعى مراجعة أحدث قرارات هيئة الدواء المصرية عند الصرف الفعلي بالصيدلية.",
    val footnoteEn: String = "Please verify the latest Egyptian Drug Authority (EDA) decisions when dispensing at the pharmacy.",
    /**
     * The approved per-class colours (T1 red, T2 orange, T3 amber, T4 indigo), already resolved for
     * the theme. Null keeps the card's own single amber, which is what it draws when nothing supplies
     * a class. The class colours are what he approved on 22 Dec 2026; this card is his layout, so the
     * colours travel in rather than the card guessing one.
     */
    val style: LegalClassStyle? = null,
)

/**
 * Displays the controlled/scheduled drug legal classification card.
 * Renders NOTHING if [model] is null or [DdLegalModel.scheduleBadge] is null/blank.
 */
@Composable
internal fun DdLegalClassificationCard(
    model: DdLegalModel?,
    ar: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    val badge = model?.scheduleBadge?.takeIf { it.isNotBlank() } ?: return
    val shape = RoundedCornerShape(20.dp)
    val cls = model.style
    val bg = cls?.tint ?: (if (tokens.isDark) Color(0xFFB46C0C).copy(alpha = 0.14f) else Color(0xFFFEF6E4))
    val border = cls?.border ?: (if (tokens.isDark) Color(0xFFF59E0B).copy(alpha = 0.34f) else Color(0xFFF2D298))
    val ink = cls?.accent ?: (if (tokens.isDark) Color(0xFFFCD34D) else Color(0xFF7C4300))
    val pillBg = cls?.accent ?: Color(0xFF9A5B06)
    val subInk = (cls?.accent ?: (if (tokens.isDark) Color(0xFFFDE68A) else Color(0xFF925207))).copy(alpha = 0.90f)

    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // At a large system font the title and the code cannot share one line: the code is a single
        // token and the title wrapped to two lines because of it (200% frames, 22 Dec 2026). There the
        // code moves onto its own line above the title, and the title keeps one line. Below 1.3x the
        // trailing layout stays as he drew it.
        val bigHeader = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        val codeText: @Composable (() -> Unit)? = model.code?.takeIf { it.isNotBlank() }?.let { code ->
            {
                DdLtr {
                    Text(
                        code,
                        style = ddSt(10.5f, FontWeight.Bold, subInk.copy(alpha = 0.85f)),
                        // The code is one token: it never wraps to "PD-MED-006" and "30".
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (bigHeader) codeText?.invoke()
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(pillBg),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(PdIcons.AlertCircle, null, Color.White, size = 16.dp)
                }
                Text(
                    if (ar) "التصنيف القانوني" else "Legal Classification",
                    style = ddSt(13.5f, FontWeight.Black, ink),
                )
            }
            if (!bigHeader) codeText?.invoke()
        }

        // Schedule pill
        Row(
            Modifier
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PdIcon(PdIcons.AlertCircle, null, Color.White, size = 13.dp)
            Text(badge, style = ddSt(11.5f, FontWeight.ExtraBold, Color.White))
        }

        model.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
            Text(sub, style = ddSt(12.5f, FontWeight.ExtraBold, ink), softWrap = true)
        }
        model.legalReference?.takeIf { it.isNotBlank() }?.let { ref ->
            Text(ref, style = ddSt(11.5f, FontWeight.Bold, subInk), softWrap = true)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pillBg.copy(alpha = 0.22f))
        )

        Text(
            if (ar) model.footnoteAr else model.footnoteEn,
            style = ddSt(10.5f, FontWeight.SemiBold, subInk.copy(alpha = 0.85f)),
            softWrap = true,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 8) Frameless Leaflet Accordion Header (No box / no background behind section icons)
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DdLeafletSectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    tokens: DdTokens,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PdIcon(icon, null, iconTint, size = 19.dp)
        Text(
            title,
            style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        PdIcon(
            PdIcons.ChevronDown,
            null,
            tokens.textSecondary,
            size = 18.dp,
            modifier = Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f },
        )
    }
}


// ---------------------------------------------------------------------------------------------
// 9) Unified Obsidian Drug Hero Cockpit (1-to-1 match with approved redesign mockup)
// ---------------------------------------------------------------------------------------------

@Composable
internal fun DdObsidianDrugHero(
    ar: Boolean,
    categoryTitle: String,
    availabilityText: String?,
    availabilityPositive: Boolean,
    saved: Boolean,
    name: String,
    priceNumber: String?,
    priceCurrency: String,
    concentrations: List<String>,
    selectedConcentration: Int,
    manufacturerShort: String?,
    routeLabel: String,
    route: String?,
    formLabel: String,
    form: String?,
    packLabel: String?,
    formIcon: ImageVector,
    /**
     * The bundled 3D dosage-form image the search cards already draw, used in the "dosage form" tile
     * instead of the line-art glyph (his ask, 22 Dec 2026). Null keeps the glyph.
     */
    formDrawable: Int? = null,
    /**
     * The product's own pack shot, when the images pack holds one for it. It stands in the place the
     * drawn dosage form fills in the "dosage form" tile, and a tap opens it full screen; null keeps
     * the drawing and no preview (his ask, 23 Dec 2026).
     */
    productImage: android.graphics.Bitmap? = null,
    /** The catalogue id the preview asks the CDN for its full-size photo by. */
    photoProductId: String? = null,
    tokens: DdTokens,
    onBack: () -> Unit,
    onLanguage: () -> Unit,
    onSaved: () -> Unit,
    onSelectConcentration: (Int) -> Unit,
    leadingVisual: (@Composable () -> Unit)? = null,
    /**
     * False when the page draws his white top bar and class strip above this hero: the hero then
     * drops its own back/wordmark row and its status-bar padding, because the bar owns both.
     */
    showChrome: Boolean = true,) {
    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(tokens.header, tokens.headerTop)
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.header)
            .then(if (showChrome) Modifier.statusBarsPadding() else Modifier),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            
            if (showChrome) {
// Row 1: Back | Centered original PNG pharmadex wordmark | EN + Bookmark
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(12.dp))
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

                com.younes.pharmadex.ui.components.PdWordmark(
                    sizeSp = 24f,
                    onDark = true,
                    arabic = ar,
                    modifier = Modifier.align(Alignment.Center),
                )

                Row(
                    Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onLanguage)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (ar) "EN" else "عربي", style = ddSt(11.5f, FontWeight.ExtraBold, tokens.headerInk))
                    }
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (saved) Color(0xFFFBBF24).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                            .border(
                                1.dp,
                                if (saved) Color(0xFFFBBF24).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.11f),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable(onClick = onSaved),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            PdIcons.Bookmark,
                            if (ar) "حفظ المنتج" else "Save product",
                            if (saved) Color(0xFFFBBF24) else tokens.headerInk,
                            size = 18.dp,
                        )
                    }
                }
            }

            
            }

            // Row 2: Category pill + live availability pill
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        categoryTitle,
                        style = ddSt(11f, FontWeight.Bold, Color.White.copy(alpha = 0.86f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!availabilityText.isNullOrBlank()) {
                    val dotColor = if (availabilityPositive) Color(0xFF34D399) else Color(0xFFFBBF24)
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.14f))
                            .border(1.dp, dotColor.copy(alpha = 0.34f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                        Text(availabilityText, style = ddSt(11f, FontWeight.ExtraBold, dotColor), maxLines = 1)
                    }
                }
            }

            // Row 3: 3D Dosage Form icon + Drug Name + Glassy Strength Badge | Symmetrical Dotless Split Price
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // His note of 22 Dec 2026: the round pill tile above the hero goes completely, and
                    // the product name takes its place at the edge of the card. Only a caller that
                    // passes its own leading visual still gets one there.
                    leadingVisual?.invoke()
                    // His word, 23 Dec 2026: the pack shot floats beside the drug name here, not in
                    // the dosage-form tile. No plain frame: it sits on the same palette glow the
                    // preview window uses (one shared component, PhotoGlow.kt), 56dp with 14dp
                    // corners as the approved B, and the glow is drawn inside those corners so it
                    // never reaches the name beside it. Nothing at all when the product has no photo.
                    if (productImage != null) {
                        var previewOpen by remember { mutableStateOf(false) }
                        val photoShape = RoundedCornerShape(14.dp)
                        PdPhotoGlow(
                            bitmap = productImage,
                            shape = photoShape,
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(elevation = 8.dp, shape = photoShape, clip = false)
                                .clickable { previewOpen = true }
                                .testTag("detail-hero-photo"),
                        ) {
                            Image(
                                bitmap = productImage.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp),
                            )
                        }
                        if (previewOpen) {
                            ProductPhotoPreview(productImage, photoProductId, ar) { previewOpen = false }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Symmetry first (his word, 23 Dec 2026): the name block and the price are the
                        // two children of one full-width row, centred on the same axis, with the same
                        // 16dp inset on both sides. The photo lives inside the weighted side, so it
                        // can never move the price: with a photo and without one the price sits in the
                        // same place, and only the start of the name differs. At 200% text the name
                        // gives up a little size to keep its words inside its two lines.
                        val bigText = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
                        Text(
                            name,
                            style = if (bigText) ddSt(18f, FontWeight.Black, Color.White, lh = 23f)
                            else ddSt(20f, FontWeight.Black, Color.White, lh = 24f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("detail-primary-name"),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val activeStrength = concentrations.getOrNull(selectedConcentration)
                            if (!activeStrength.isNullOrBlank()) {
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399).copy(alpha = 0.14f))
                                        .border(1.dp, Color(0xFF34D399).copy(alpha = 0.34f), CircleShape)
                                        .clickable(enabled = concentrations.size > 1) {
                                            onSelectConcentration((selectedConcentration + 1) % concentrations.size)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 2.dp),
                                ) {
                                    val stText: @Composable () -> Unit = {
                                        Text(
                                            activeStrength,
                                            style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFF6EE7B7)),
                                            maxLines = 1,
                                        )
                                    }
                                    if (com.younes.pharmadex.hasArabicLetters(activeStrength)) stText() else DdLtr { stText() }
                                }
                            }
                            if (!manufacturerShort.isNullOrBlank()) {
                                // At 200% one line cuts the maker to "For Pharmaceutica…" (QA round on
                                // 1.0.177, 26 Dec 2026): a large font gets the second line.
                                val bigFont = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
                                Text(
                                    manufacturerShort,
                                    style = ddSt(10.5f, FontWeight.SemiBold, Color.White.copy(alpha = 0.65f)),
                                    maxLines = if (bigFont) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                DdPriceLockup(
                    number = priceNumber,
                    currency = priceCurrency,
                    // One price colour in both places, and the card is the source of it (owner's
                    // decision, 24 Dec 2026): the search card colours the price by the product's
                    // form and category through DosageForm3dIcons.cardPalette, and this page drew a
                    // fixed emerald instead, so Panadol Baby read amber in the list and green here.
                    // Same call, same arguments, so the two can never drift again.
                    priceColor = com.younes.pharmadex.ui.components.DosageForm3dIcons
                        .cardPalette(
                            com.younes.pharmadex.ui.components.DosageForms.kindOf(form),
                            categoryTitle,
                            tokens.isDark,
                        ).priceSolid,
                    currencyColor = Color.White.copy(alpha = 0.80f),
                )
            }

            // Row 4: Integrated 3-Column Clinical Specs Strip with tilted background watermarks
            val packValue = packLabel?.substringAfter(":")?.trim().takeUnless { it.isNullOrBlank() } ?: packLabel
            if (route != null || form != null || !packValue.isNullOrBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .height(IntrinsicSize.Max)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    route?.let { r ->
                        DdHeroSpecCell(
                            label = routeLabel,
                            value = r,
                            icon = com.younes.pharmadex.ui.components.DosageFormVisualizer.routeIcon(r),
                            tint = Color(0xFF38BDF8),
                        )
                    }
                    form?.let { fm ->
                        DdHeroSpecCell(
                            label = formLabel,
                            value = fm,
                            icon = formIcon,
                            tint = Color(0xFF34D399),
                            imageRes = formDrawable,
                        )
                    }
                    packValue?.let { pk ->
                        DdHeroSpecCell(
                            label = if (ar) "العبوة" else "Pack",
                            value = pk,
                            icon = PdIcons.Layers,
                            tint = Color(0xFFA5B4FC),
                        )
                    }
                }
            }
        }
        tokens.headerHairline?.let { hair ->
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(hair))
        }
    }
}

@Composable
private fun RowScope.DdHeroSpecCell(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    imageRes: Int? = null,
) {
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        if (imageRes != null) {
            // The same 3D image the search card draws, upright in the corner and at full strength: a
            // photograph of a capsule has no outline to tint, so it is not washed down like the
            // line-art watermark it replaces.
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 4.dp)
                    .size(40.dp),
            )
        } else {
            PdIcon(
                icon, null, tint.copy(alpha = 0.18f), size = 44.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 6.dp)
                    .graphicsLayer { rotationZ = -12f },
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = ddSt(10f, FontWeight.SemiBold, Color.White.copy(alpha = 0.65f)), maxLines = 1)
            Text(
                value,
                style = ddSt(11.5f, FontWeight.ExtraBold, Color.White),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The product's pack shot, full screen: pinch to zoom, drag to move, and a close that is always
 * there. Built for the drug page (his ask, 23 Dec 2026).
 *
 * The backdrop is not the whole screen: the colours taken from the photo fill a rounded panel that is
 * exactly the photo's own shape, and that panel is what zooms and drags. The rest of the screen stays
 * a calm dark so the panel reads as a card (his word, 22:09).
 */
@Composable
internal fun ProductPhotoPreview(
    bitmap: android.graphics.Bitmap,
    productId: String?,
    ar: Boolean,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        // decorFitsSystemWindows = false: without it the dialog window is inset by the status and
        // navigation bars and the page behind shows through as two bright strips at the top and
        // bottom of the screen (his screenshot, 23 Dec 2026). With it the scrim covers everything.
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false,
        ),
    ) {
        // The pack holds a 50px thumbnail now (his choice, 28 Dec 2026), so the window opens on the
        // photo the card already has, at once, and the 1024px original is fetched over it. A product
        // with no big photo on the CDN keeps the thumbnail and says nothing; a phone that cannot
        // reach the CDN says so and offers a retry (his ask, 28 Dec 2026).
        val ctx = androidx.compose.ui.platform.LocalContext.current
        var shown by remember(bitmap) { mutableStateOf(bitmap) }
        var offline by remember(bitmap, productId) { mutableStateOf(false) }
        var attempt by remember(bitmap, productId) { mutableStateOf(0) }
        LaunchedEffect(bitmap, productId, attempt) {
            offline = false
            val result = withContext(Dispatchers.IO) {
                runCatching { com.younes.pharmadex.data.ProductImageStore.fullFor(ctx.applicationContext, productId) }
                    .getOrNull()
            }
            when (result) {
                is com.younes.pharmadex.data.ProductImageStore.FullPhoto.Ok -> shown = result.bitmap
                com.younes.pharmadex.data.ProductImageStore.FullPhoto.Offline -> offline = true
                // Missing: the CDN has no big photo for this code, and a thumbnail is what there is.
                else -> Unit
            }
        }
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val zoomState = rememberTransformableState { zoomChange, panChange, _ ->
            scale = (scale * zoomChange).coerceIn(1f, 6f)
            offset = if (scale <= 1.01f) Offset.Zero else offset + panChange
        }
        // The panel's palette comes from the one shared component (PhotoGlow.kt), so the ring around
        // the panel and the panel's own paint are the same pair of colours. The hero's pack shot
        // calls the same component: one glow, two sizes.
        val (animatedGlow, _) = rememberPhotoGlow(shown)
        val ratio = if (shown.height > 0) shown.width.toFloat() / shown.height.toFloat() else 1f
        val panelShape = RoundedCornerShape(24.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0D0D).copy(alpha = 0.97f))
                .testTag("detail-photo-preview"),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 48.dp)) {
                // The panel is the photo's own shape, as large as it can be without cropping it.
                val maxW = maxWidth
                val maxH = maxHeight
                val width = if (maxW / ratio <= maxH) maxW else maxH * ratio
                // One frame, one edge (his defect, 24 Dec 2026: "خطين أبيض على الحدود، وفريمين
                // بيترسموا فوق بعض"). The glow used to be four nested rounded rects drawn behind a
                // panel of a different size, so every ring showed as a hard line around the photo and
                // the panel's own edge read as a second frame. A shadow carries the colour now: it
                // has no edge to see, and nothing is drawn at a size other than the panel's.
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(width = width, height = width / ratio)
                        .shadow(
                            elevation = 26.dp,
                            shape = panelShape,
                            clip = false,
                            ambientColor = animatedGlow.copy(alpha = 0.55f),
                            spotColor = animatedGlow.copy(alpha = 0.55f),
                        )
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                        .transformable(zoomState),
                ) {
                    PdPhotoGlow(
                        bitmap = shown,
                        shape = panelShape,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Image(
                            bitmap = shown.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                        )
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable { onClose() }
                    .testTag("detail-photo-preview-close"),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Close, null, Color.White, size = 22.dp)
            }
            if (offline) {
                // Only a failure to reach the CDN reaches this bar. A 404 never does: the thumbnail
                // is the whole photo for that product, and a message would invent a fault.
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("detail-photo-preview-offline"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (ar) "الصورة الكبيرة محتاجة اتصال بالإنترنت"
                        else "The big photo needs an internet connection",
                        style = ddSt(12.5f, FontWeight.SemiBold, Color.White),
                        textAlign = TextAlign.Center,
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { attempt++ }
                            .padding(horizontal = 18.dp, vertical = 7.dp)
                            .testTag("detail-photo-preview-retry"),
                    ) {
                        Text(
                            if (ar) "إعادة المحاولة" else "Retry",
                            style = ddSt(12f, FontWeight.Bold, Color.White),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DdActiveIngredientCard(
    label: String,
    ingredients: List<Pair<String, String?>>,
    unpairedStrength: String?,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    if (ingredients.isEmpty() && unpairedStrength.isNullOrBlank()) return
    val fc = com.younes.pharmadex.ui.theme.fusionColors()
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (!fc.isDark) Modifier.shadow(10.dp, shape, clip = false, ambientColor = Color(0x16111318), spotColor = Color(0x14111318))
                else Modifier
            )
            .clip(shape)
            .background(fc.glassSolid)
            .border(1.dp, fc.glassBorder, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = ddSt(11.5f, FontWeight.Bold, fc.ink3),
            maxLines = 1,
        )
        ingredients.forEach { (ingName, dose) ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    ingName,
                    style = ddSt(14.5f, FontWeight.Black, fc.ink),
                    modifier = Modifier.weight(1f),
                    softWrap = true,
                )
                if (!dose.isNullOrBlank()) {
                    Box(
                        Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(999.dp))
                            .background(fc.skySoft)
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                    ) {
                        val dText: @Composable () -> Unit = {
                            Text(dose, style = ddSt(11f, FontWeight.ExtraBold, Color(0xFF0284C7)), maxLines = 1)
                        }
                        if (com.younes.pharmadex.hasArabicLetters(dose)) dText() else DdLtr { dText() }
                    }
                }
            }
        }
        unpairedStrength?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = ddSt(11.5f, FontWeight.Medium, fc.ink2), softWrap = true)
        }
    }
}

@Composable
internal fun DdDetailTabSwitcher(
    tokens: DdTokens,
    selectedTab: Int,
    firstLabel: String,
    secondLabel: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fc = com.younes.pharmadex.ui.theme.fusionColors()
    val stacked = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
    val activeBg = if (fc.isDark) fc.sky else fc.midnight
    val container = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(999.dp))
        .background(fc.canvas2)
        .border(1.dp, fc.glassBorder, RoundedCornerShape(999.dp))
        .padding(4.dp)
    val tab: @Composable (Int, String, Modifier) -> Unit = { idx, label, tabModifier ->
        val active = selectedTab == idx
        Box(
            tabModifier
                .clip(RoundedCornerShape(999.dp))
                .then(
                    if (active) Modifier
                        .then(if (!fc.isDark) Modifier.shadow(4.dp, RoundedCornerShape(999.dp), clip = false) else Modifier)
                        .background(activeBg)
                    else Modifier
                )
                .clickable { onSelect(idx) }
                .padding(vertical = 10.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = ddSt(
                    12f,
                    if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    if (active) Color.White else fc.ink2,
                ),
                maxLines = if (stacked) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (stacked) {
        Column(container, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            tab(0, firstLabel, Modifier.fillMaxWidth())
            tab(1, secondLabel, Modifier.fillMaxWidth())
        }
    } else {
        Row(container, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tab(0, firstLabel, Modifier.weight(1f))
            tab(1, secondLabel, Modifier.weight(1f))
        }
    }
}
