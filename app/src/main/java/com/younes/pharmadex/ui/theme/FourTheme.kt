package com.younes.pharmadex.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The four-theme design language Moa specified on 11 Dec 2026 for the Tools hub and Edit account
 * screens, and the one both screens are drawn with.
 *
 * It is deliberately its own token set and not the app-wide palette: the app palette is the older
 * emerald/navy language that the other screens still use, and re-pointing it would repaint every
 * screen in the app. These two screens read their colours from here, so the spec can be matched to
 * the value without moving anything else.
 *
 * The four themes are one list of tokens, resolved from the appearance state the app already keeps
 * ([AppThemeState.style] for glass, [AppThemeState.isDark] for dark), so the screen a person is
 * looking at is the theme they picked in Appearance.
 */
enum class FourTheme { LIGHT, DARK, GLASS_DARK, GLASS_LIGHT }

/** One radial glow of the glass page: colour, opacity, centre as a fraction of the page, and radius. */
@Immutable
data class FourGlow(
    val color: Color,
    val alpha: Float,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
)

@Immutable
data class FourTokens(
    val theme: FourTheme,
    /** Page background. Solid in the two flat themes, a vertical gradient in the two glass ones. */
    val canvas: Brush,
    /** The three radial glows the glass pages are made of. Empty in the flat themes. */
    val glows: List<FourGlow> = emptyList(),
    val header: Brush,
    /** The colour the header band starts with: what the window status bar takes. */
    val headerTop: Color = Color.Unspecified,
    /** Hairline under the header. Transparent where the spec has none. */
    val headerEdge: Color = Color.Transparent,
    val card: Brush,
    val cardBorder: Color,
    val recessed: Color,
    val recessedBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** The picked option in the role and practice grids. */
    val selectedFill: Color,
    val selectedBorder: Color,
    val selectedText: Color,
    val navBar: Color,
    val navBorder: Color,
    val isDark: Boolean,
    val isGlass: Boolean,
) {
    /** Text and icons on the header: white in all four themes, the header is dark in all four. */
    val onHeader: Color get() = Color.White

    /** The header's second line: white at 65%. */
    val onHeaderMuted: Color get() = Color(0xA6FFFFFF)

    /**
     * A semantic accent as it is drawn on this theme. The spec names one colour per tool (crimson for
     * interactions, emerald for the dose calculator, and so on); on the dark themes that colour is
     * lifted to the tint the spec itself uses for dark text (#2663EA becomes #FB7185), because the
     * base tone sits at about 2:1 on a #18181B card.
     */
    fun accent(base: Color, lifted: Color): Color = if (isDark) lifted else base

    /** The card an overlaid sheet or a menu would use, for anything drawn above the page. */
    val sheet: Color get() = if (isDark) Color(0xFF18181B) else Color.White
}

private val Light = FourTokens(
    theme = FourTheme.LIGHT,
    canvas = SolidColor(Color(0xFFF2F5FA)),
    header = SolidColor(Color(0xFF141926)),
    headerTop = Color(0xFF141926),
    card = SolidColor(Color(0xF0FFFFFF)),          // #FFFFFF at 94%
    cardBorder = Color(0xFFFFFFFF),
    recessed = Color(0xFFF8FAFC),
    recessedBorder = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF141926),
    textSecondary = Color(0xFF64748B),
    selectedFill = Color(0x1A141926),              // navy at 10%
    selectedBorder = Color(0x33141926),            // navy at 20%
    selectedText = Color(0xFF141926),
    navBar = Color(0xFFFFFFFF),
    navBorder = Color(0xFFE2E8F0),
    isDark = false,
    isGlass = false,
)

private val Dark = FourTokens(
    theme = FourTheme.DARK,
    canvas = SolidColor(Color(0xFF09090B)),
    header = Brush.verticalGradient(listOf(Color(0xFF1C1C20), Color(0xFF121215))),
    headerTop = Color(0xFF1C1C20),
    headerEdge = Color(0x1AFFFFFF),                // white at 10%
    card = SolidColor(Color(0xFF18181B)),
    cardBorder = Color(0x17FFFFFF),                // white at 9%
    recessed = Color(0xFF0E0E11),
    recessedBorder = Color(0x1FFFFFFF),            // white at 12%
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA1A1AA),
    selectedFill = Color(0x1FFFFFFF),              // white at 12%
    selectedBorder = Color(0x33FFFFFF),            // white at 20%
    selectedText = Color(0xFFFFFFFF),
    navBar = Color(0xFF0E0E11),
    navBorder = Color(0x17FFFFFF),
    isDark = true,
    isGlass = false,
)

private val GlassDark = FourTokens(
    theme = FourTheme.GLASS_DARK,
    canvas = Brush.verticalGradient(listOf(Color(0xFF0D0D10), Color(0xFF050507))),
    glows = listOf(
        FourGlow(Color(0xFF2663EA), 0.22f, 0.12f, 0.08f, 0.62f),
        FourGlow(Color(0xFF10B981), 0.16f, 0.88f, 0.24f, 0.58f),
        FourGlow(Color(0xFFFFFFFF), 0.06f, 0.20f, 0.78f, 0.60f),
    ),
    // The spec's header here is #18181C at 58% with a backdrop blur. A real blur of what is behind
    // the header needs the page captured into a layer; what the header does instead is the same
    // smoked pane the rest of the glass style uses, with a light top edge so it reads as a sheet.
    header = Brush.verticalGradient(listOf(Color(0x9E1D1D22), Color(0x8F141418))),
    headerTop = Color(0x9E1D1D22),
    headerEdge = Color(0x1AFFFFFF),
    card = Brush.linearGradient(listOf(Color(0x17FFFFFF), Color(0x08FFFFFF))),  // white 9% -> 3%
    cardBorder = Color(0x26FFFFFF),                // white at 15%
    recessed = Color(0x5C000000),                  // black at 36%
    recessedBorder = Color(0x24FFFFFF),            // white at 14%
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA1A1AA),
    selectedFill = Color(0x1FFFFFFF),
    selectedBorder = Color(0x33FFFFFF),
    selectedText = Color(0xFFFFFFFF),
    navBar = Color(0xD1141418),
    navBorder = Color(0x1FFFFFFF),
    isDark = true,
    isGlass = true,
)

private val GlassLight = FourTokens(
    theme = FourTheme.GLASS_LIGHT,
    canvas = Brush.verticalGradient(
        listOf(Color(0xFFE8EEF6), Color(0xFFF4F7FB), Color(0xFFEAEFF7))
    ),
    glows = listOf(
        FourGlow(Color(0xFF2663EA), 0.14f, 0.12f, 0.06f, 0.62f),
        FourGlow(Color(0xFF10B981), 0.14f, 0.90f, 0.28f, 0.58f),
        FourGlow(Color(0xFF6366F1), 0.12f, 0.24f, 0.84f, 0.60f),
    ),
    header = SolidColor(Color(0xCC141926)),        // #141926 at 80%
    headerTop = Color(0xCC141926),
    card = Brush.linearGradient(listOf(Color(0xBDFFFFFF), Color(0x7AFFFFFF))),  // white 74% -> 48%
    cardBorder = Color(0xDBFFFFFF),                // white at 86%
    recessed = Color(0xCCFFFFFF),                  // white at 80%
    recessedBorder = Color(0xEBFFFFFF),            // white at 92%
    textPrimary = Color(0xFF141926),
    textSecondary = Color(0xFF64748B),
    selectedFill = Color(0x1A141926),
    selectedBorder = Color(0x33141926),
    selectedText = Color(0xFF141926),
    navBar = Color(0xE6FFFFFF),
    navBorder = Color(0xEBFFFFFF),
    isDark = false,
    isGlass = true,
)

fun fourThemeTokens(theme: FourTheme): FourTokens = when (theme) {
    FourTheme.LIGHT -> Light
    FourTheme.DARK -> Dark
    FourTheme.GLASS_DARK -> GlassDark
    FourTheme.GLASS_LIGHT -> GlassLight
}

/** The tokens for the appearance the app is in right now. */
@Composable
fun rememberFourThemeTokens(): FourTokens {
    val dark = AppThemeState.isDark
    val glass = AppThemeState.style == ThemeStyle.GLASS
    return fourThemeTokens(
        when {
            glass && dark -> FourTheme.GLASS_DARK
            glass -> FourTheme.GLASS_LIGHT
            dark -> FourTheme.DARK
            else -> FourTheme.LIGHT
        }
    )
}

/**
 * Text style for these screens: Cairo in both languages (Moa's rule: one family, Cairo carries the
 * Latin glyphs too), an Arabic line height when the screen is Arabic, and the page's direction.
 */
fun fourStyle(
    arabic: Boolean,
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified,
    lineHeight: Float? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    direction: TextDirection = if (arabic) TextDirection.Rtl else TextDirection.Ltr,
): TextStyle = TextStyle(
    fontFamily = if (arabic) PdFont.Cairo else PdFont.Quicksand,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (lineHeight ?: (size * if (arabic) 1.55f else 1.35f)).sp,
    letterSpacing = letterSpacing,
    color = color,
    textDirection = direction,
)

/** The section heading above a card: 11sp extra bold, muted, wide tracking. */
@Composable
fun FourSectionLabel(text: String, tokens: FourTokens, arabic: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = fourStyle(
            arabic = arabic,
            size = 11f,
            weight = FontWeight.ExtraBold,
            color = tokens.textSecondary,
            letterSpacing = if (arabic) TextUnit.Unspecified else 0.08.em,
        ),
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** The page itself: the canvas gradient plus, in the glass themes, the three radial glows. */
@Composable
fun FourCanvas(tokens: FourTokens, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(tokens.canvas)
            .then(
                if (tokens.glows.isEmpty()) Modifier else Modifier.drawBehind {
                    tokens.glows.forEach { glow ->
                        drawRect(
                            Brush.radialGradient(
                                // The outer stop is the same colour at zero alpha, not
                                // Color.Transparent: the transparent stop is not premultiplied and
                                // fades toward grey, which leaves a faint halo instead of a glow.
                                colors = listOf(
                                    glow.color.copy(alpha = glow.alpha),
                                    glow.color.copy(alpha = 0f)
                                ),
                                center = Offset(size.width * glow.centerX, size.height * glow.centerY),
                                radius = size.maxDimension * glow.radius
                            )
                        )
                    }
                }
            ),
        content = content
    )
}

/** The curved header: bottom corners at 28dp, the theme's header surface, its hairline underneath. */
@Composable
fun FourHeader(
    tokens: FourTokens,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    HeaderStatusBarColor(tokens.header, tokens.headerTop)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.header)
            .then(
                if (tokens.headerEdge.alpha > 0f) Modifier.drawBehind {
                    drawLine(
                        color = tokens.headerEdge,
                        start = Offset(0f, size.height - 0.5f),
                        end = Offset(size.width, size.height - 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                } else Modifier
            ),
        content = content,
    )
}

/** A card: the theme's card surface inside its 1dp edge, clipped so a tilted watermark cannot spill. */
@Composable
fun SurfaceGlass(
    tokens: FourTokens,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    /** Overridden by a card that carries a state colour, such as a rejected or a verified request. */
    borderColor: Color = tokens.cardBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, borderColor, shape),
        content = content,
    )
}

/** The inset surface fields and secondary buttons sit on. */
@Composable
fun RecessedSurface(
    tokens: FourTokens,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .clip(shape)
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, shape),
        content = content,
    )
}

/**
 * A card's watermark: the tool's own glyph, large, faint and tilted 12 degrees behind the text.
 * The parent card clips it, so the part that hangs past the corner is cut instead of bleeding.
 */
@Composable
fun BoxScope.Watermark(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    alignment: Alignment,
    rotation: Float = -12f,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .align(alignment)
            .offset(x = offsetX, y = offsetY)
            .size(size)
            .graphicsLayer(rotationZ = rotation),
    )
}