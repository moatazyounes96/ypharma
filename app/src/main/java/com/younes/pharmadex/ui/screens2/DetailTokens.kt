package com.younes.pharmadex.ui.screens2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.AppVisualTheme
import com.younes.pharmadex.ui.theme.ThemeStyle

/**
 * Colour tokens for the redesigned drug details screen, taken verbatim from Moa's specification
 * (10 Dec 2026, "إعادة تصميم شاشة تفاصيل الدواء") so the four themes are one table instead of four
 * copies of the same screen.
 *
 * The four themes the spec names map onto the app's own two axes:
 *   LIGHT       = STANDARD + LIGHT
 *   DARK        = STANDARD + DARK
 *   GLASS_LIGHT = GLASS + LIGHT
 *   GLASS_DARK  = GLASS + DARK
 */
internal data class DdGlow(val color: Color, val xFrac: Float, val yFrac: Float, val radiusFrac: Float)

internal data class DdTokens(
    val visual: AppVisualTheme,
    /** Page background: a solid colour for the two standard themes, a gradient for the two glass ones. */
    val canvas: Brush,
    /** Soft radial lights drawn behind the glass pages. Empty for the standard themes. */
    val glows: List<DdGlow>,
    val header: Brush,
    /** The colour the header band starts with: what the window status bar takes. */
    val headerTop: Color = Color.Unspecified,
    val headerHairline: Color?,
    /** Top app bar controls sit on this: always white per the spec. */
    val headerInk: Color,
    val card: Brush,
    val cardBorder: Color,
    /** 1dp inner top edge on a card; null when the theme has none. */
    val cardTopHighlight: Color?,
    val cardShadow: Dp,
    val recessed: Color,
    val recessedBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    /** Fixed brand red: the primary button and the price digits. */
    val brand: Color,
    val priceText: Color,
    /** Active ingredient and the "valid" state. */
    val emerald: Color,
    val emeraldSurface: Color,
    val emeraldBorder: Color,
    val emeraldDivider: Color,
    /** The four quick-tool accents (spec §2 هـ). */
    val accentAlternatives: Color,
    val accentAvailability: Color,
    val accentRemind: Color,
    val accentInteractions: Color,
    /**
     * Home / Medicines screen (Moa's spec, 10 Dec 2026 §2-§3): the same table, widened with the
     * surfaces that screen owns. The details screen does not read them, so nothing there moves.
     */
    val navBar: Color,
    val navBarBorder: Color,
    val searchField: Color,
    val searchFieldBorder: Color,
    /** Fifth quick tool (Look-alike names, #F59E0B): the four above are the details screen's set. */
    val accentLookalike: Color,
    /** Active bottom-nav ink: brand red on the light themes, the rose that reads on black. */
    val navActive: Color,
    /**
     * A surface that has to cover what is behind it: the instant-results panel over the department
     * rail. The card brush is deliberately see-through in the two glass themes, which is right for a
     * card sitting on the page and wrong for a panel that lands on top of other content.
     */
    val panel: Color,
    /** Home's sixth quick tool (Alerts). The fifth colour, distinct from the four above. */
    val accentAlerts: Color,
) {
    val isDark: Boolean
        get() = visual == AppVisualTheme.STANDARD_DARK || visual == AppVisualTheme.GLASS_DARK
    val isGlass: Boolean
        get() = visual == AppVisualTheme.GLASS_LIGHT || visual == AppVisualTheme.GLASS_DARK
    val accentDanger: Color
        get() = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
}

private val BrandBlue = Color(0xFF0284C7)
private val PriceRedOnDark = Color(0xFF38BDF8)
private val EmeraldLight = Color(0xFF059669)
private val EmeraldDark = Color(0xFF23B3BE)

internal val StandardLight = DdTokens(
    visual = AppVisualTheme.STANDARD_LIGHT,
    canvas = Brush.verticalGradient(listOf(Color(0xFFF6F7F9), Color(0xFFF6F7F9))),
    glows = emptyList(),
    header = Brush.verticalGradient(listOf(Color(0xFF111318), Color(0xFF111318))),
    headerTop = Color(0xFF111318),
    headerHairline = null,
    headerInk = Color.White,
    card = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color.White.copy(alpha = 0.94f))),
    cardBorder = Color.White,
    cardTopHighlight = null,
    cardShadow = 4.dp,
    recessed = Color(0xFFF8FAFC),
    recessedBorder = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF525866),
    divider = Color(0xFFE2E8F0).copy(alpha = 0.70f),
    brand = BrandBlue,
    priceText = BrandBlue,
    emerald = EmeraldLight,
    emeraldSurface = EmeraldLight.copy(alpha = 0.09f),
    emeraldBorder = EmeraldLight.copy(alpha = 0.20f),
    emeraldDivider = EmeraldLight.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF23B3BE),
    accentAvailability = Color(0xFF0EA5E9),
    accentRemind = Color(0xFF6366F1),
    accentInteractions = BrandBlue,
    navBar = Color.White.copy(alpha = 0.95f),
    navBarBorder = Color(0xFFE2E8F0),
    searchField = Color.White,
    // His mock's field carries a 1dp sky hairline (#BAE6FD), not a white one: on a white page the
    // white border left the field with no edge at all.
    searchFieldBorder = Color(0xFFBAE6FD),
    accentLookalike = Color(0xFFF59E0B),
    navActive = BrandBlue,
    panel = Color.White.copy(alpha = 0.98f),
    accentAlerts = Color(0xFFEC4899),
)

/** Neutral black and charcoal only: the spec forbids any blue cast in this theme. */
internal val StandardDark = DdTokens(
    visual = AppVisualTheme.STANDARD_DARK,
    canvas = Brush.verticalGradient(listOf(Color(0xFF0B0D11), Color(0xFF0B0D11))),
    glows = emptyList(),
    header = Brush.verticalGradient(listOf(Color(0xFF181B22), Color(0xFF111318))),
    headerTop = Color(0xFF181B22),
    headerHairline = Color.White.copy(alpha = 0.10f),
    headerInk = Color.White,
    card = Brush.verticalGradient(listOf(Color(0xFF1A1D24), Color(0xFF1A1D24))),
    cardBorder = Color.White.copy(alpha = 0.09f),
    cardTopHighlight = Color.White.copy(alpha = 0.06f),
    cardShadow = 0.dp,
    recessed = Color(0xFF111318),
    recessedBorder = Color.White.copy(alpha = 0.12f),
    textPrimary = Color.White,
    textSecondary = Color(0xFFA1A1AA),
    divider = Color.White.copy(alpha = 0.10f),
    brand = BrandBlue,
    priceText = PriceRedOnDark,
    emerald = EmeraldDark,
    emeraldSurface = EmeraldDark.copy(alpha = 0.10f),
    emeraldBorder = EmeraldDark.copy(alpha = 0.20f),
    emeraldDivider = EmeraldDark.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF2DD4BF),
    accentAvailability = Color(0xFF38BDF8),
    accentRemind = Color(0xFFA5B4FC),
    accentInteractions = Color(0xFF60A5FA),
    navBar = Color(0xFF111318).copy(alpha = 0.96f),
    navBarBorder = Color.White.copy(alpha = 0.09f),
    searchField = Color(0xFF111318),
    searchFieldBorder = Color.White.copy(alpha = 0.12f),
    accentLookalike = Color(0xFFFBBF24),
    navActive = PriceRedOnDark,
    panel = Color(0xFF1A1D24).copy(alpha = 0.98f),
    accentAlerts = Color(0xFFF472B6),
)

internal val GlassDark = DdTokens(
    visual = AppVisualTheme.GLASS_DARK,
    canvas = Brush.verticalGradient(listOf(Color(0xFF0D0D10), Color(0xFF050507))),
    glows = listOf(
        DdGlow(Color(0xFF0EA5E9).copy(alpha = 0.20f), 0.12f, 0.08f, 0.55f),
        DdGlow(Color(0xFF23B3BE).copy(alpha = 0.16f), 0.88f, 0.22f, 0.50f),
        DdGlow(Color.White.copy(alpha = 0.06f), 0.20f, 0.78f, 0.58f),
    ),
    header = Brush.verticalGradient(listOf(Color(0xFF18181C).copy(alpha = 0.58f), Color(0xFF18181C).copy(alpha = 0.58f))),
    headerTop = Color(0xFF18181C).copy(alpha = 0.58f),
    headerHairline = Color.White.copy(alpha = 0.10f),
    headerInk = Color.White,
    card = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f))),
    cardBorder = Color.White.copy(alpha = 0.15f),
    // Same rule as glass light: the hairline is the only edge.
    cardTopHighlight = null,
    cardShadow = 0.dp,
    recessed = Color.Black.copy(alpha = 0.34f),
    recessedBorder = Color.White.copy(alpha = 0.12f),
    textPrimary = Color.White,
    textSecondary = Color(0xFFA1A1AA),
    divider = Color.White.copy(alpha = 0.10f),
    brand = BrandBlue,
    priceText = PriceRedOnDark,
    emerald = EmeraldDark,
    emeraldSurface = EmeraldDark.copy(alpha = 0.12f),
    emeraldBorder = EmeraldDark.copy(alpha = 0.22f),
    emeraldDivider = EmeraldDark.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF2DD4BF),
    accentAvailability = Color(0xFF38BDF8),
    accentRemind = Color(0xFFA5B4FC),
    accentInteractions = Color(0xFF60A5FA),
    navBar = Color(0xFF121216).copy(alpha = 0.65f),
    navBarBorder = Color.White.copy(alpha = 0.14f),
    searchField = Color.Black.copy(alpha = 0.36f),
    searchFieldBorder = Color.White.copy(alpha = 0.14f),
    accentLookalike = Color(0xFFFBBF24),
    navActive = PriceRedOnDark,
    // Near-opaque on purpose: a 0.34-black panel let the chip rail read straight through the
    // suggestions. This keeps a trace of the glass (2% light) and none of the content behind it.
    panel = Color(0xFF1B1B1F).copy(alpha = 0.97f),
    accentAlerts = Color(0xFFF472B6),
)

internal val GlassLight = DdTokens(
    visual = AppVisualTheme.GLASS_LIGHT,
    canvas = Brush.verticalGradient(listOf(Color(0xFFE8EEF6), Color(0xFFF4F7FB), Color(0xFFEAEFF7))),
    glows = listOf(
        DdGlow(Color(0xFF0EA5E9).copy(alpha = 0.14f), 0.12f, 0.08f, 0.55f),
        DdGlow(Color(0xFF23B3BE).copy(alpha = 0.14f), 0.88f, 0.22f, 0.50f),
        DdGlow(Color(0xFF6366F1).copy(alpha = 0.12f), 0.20f, 0.78f, 0.58f),
    ),
    header = Brush.verticalGradient(listOf(Color(0xFF111318).copy(alpha = 0.84f), Color(0xFF111318).copy(alpha = 0.84f))),
    headerTop = Color(0xFF111318).copy(alpha = 0.84f),
    headerHairline = null,
    headerInk = Color.White,
    card = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.48f))),
    // One 1dp hairline, nothing else: the 6dp shadow drew a grey ring outside the clip and the
    // 0.55 top highlight drew a second line just inside the stroke, which is what read as a
    // doubled, wrong-coloured border on the glass cards. The solid themes keep their shadow.
    cardBorder = Color.White.copy(alpha = 0.85f),
    cardTopHighlight = null,
    cardShadow = 0.dp,
    recessed = Color.White.copy(alpha = 0.55f),
    recessedBorder = Color.White.copy(alpha = 0.82f),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF525866),
    // The spec leaves the glass-light divider open. #E2E8F0 at 70% disappears inside a white frost,
    // so the divider keeps the light theme's colour at full strength instead.
    divider = Color(0xFFE2E8F0),
    brand = BrandBlue,
    priceText = BrandBlue,
    emerald = EmeraldLight,
    emeraldSurface = EmeraldLight.copy(alpha = 0.10f),
    emeraldBorder = EmeraldLight.copy(alpha = 0.22f),
    emeraldDivider = EmeraldLight.copy(alpha = 0.16f),
    accentAlternatives = Color(0xFF2DD4BF),
    accentAvailability = Color(0xFF38BDF8),
    accentRemind = Color(0xFFA5B4FC),
    accentInteractions = Color(0xFF60A5FA),
    navBar = Color.White.copy(alpha = 0.72f),
    navBarBorder = Color.White.copy(alpha = 0.85f),
    searchField = Color.White.copy(alpha = 0.85f),
    searchFieldBorder = Color.White.copy(alpha = 0.92f),
    accentLookalike = Color(0xFFF59E0B),
    navActive = BrandBlue,
    panel = Color(0xFFFDFDFE).copy(alpha = 0.97f),
    accentAlerts = Color(0xFFEC4899),
)

internal fun ddTokensNow(): DdTokens {
    val glass = AppThemeState.style == ThemeStyle.GLASS
    return when {
        glass && AppThemeState.isDark -> GlassDark
        glass -> GlassLight
        AppThemeState.isDark -> StandardDark
        else -> StandardLight
    }
}

@Composable
@ReadOnlyComposable
internal fun ddTokens(): DdTokens = ddTokensNow()
