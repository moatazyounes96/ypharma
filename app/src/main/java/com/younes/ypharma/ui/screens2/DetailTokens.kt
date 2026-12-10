package com.younes.ypharma.ui.screens2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.AppVisualTheme
import com.younes.ypharma.ui.theme.ThemeStyle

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
) {
    val isDark: Boolean
        get() = visual == AppVisualTheme.STANDARD_DARK || visual == AppVisualTheme.GLASS_DARK
    val isGlass: Boolean
        get() = visual == AppVisualTheme.GLASS_LIGHT || visual == AppVisualTheme.GLASS_DARK
}

private val BrandRed = Color(0xFFC81E42)
private val PriceRedOnDark = Color(0xFFFB7185)
private val EmeraldLight = Color(0xFF059669)
private val EmeraldDark = Color(0xFF10B981)

private val StandardLight = DdTokens(
    visual = AppVisualTheme.STANDARD_LIGHT,
    canvas = Brush.verticalGradient(listOf(Color(0xFFF2F5FA), Color(0xFFF2F5FA))),
    glows = emptyList(),
    header = Brush.verticalGradient(listOf(Color(0xFF141926), Color(0xFF141926))),
    headerHairline = null,
    headerInk = Color.White,
    card = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color.White.copy(alpha = 0.94f))),
    cardBorder = Color.White,
    cardTopHighlight = null,
    cardShadow = 4.dp,
    recessed = Color(0xFFF8FAFC),
    recessedBorder = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF141926),
    textSecondary = Color(0xFF64748B),
    divider = Color(0xFFE2E8F0).copy(alpha = 0.70f),
    brand = BrandRed,
    priceText = BrandRed,
    emerald = EmeraldLight,
    emeraldSurface = EmeraldLight.copy(alpha = 0.09f),
    emeraldBorder = EmeraldLight.copy(alpha = 0.20f),
    emeraldDivider = EmeraldLight.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF10B981),
    accentAvailability = Color(0xFF0EA5E9),
    accentRemind = Color(0xFF6366F1),
    accentInteractions = BrandRed,
)

/** Neutral black and charcoal only: the spec forbids any blue cast in this theme. */
private val StandardDark = DdTokens(
    visual = AppVisualTheme.STANDARD_DARK,
    canvas = Brush.verticalGradient(listOf(Color(0xFF09090B), Color(0xFF09090B))),
    glows = emptyList(),
    header = Brush.verticalGradient(listOf(Color(0xFF1C1C20), Color(0xFF121215))),
    headerHairline = Color.White.copy(alpha = 0.10f),
    headerInk = Color.White,
    card = Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF18181B))),
    cardBorder = Color.White.copy(alpha = 0.09f),
    cardTopHighlight = Color.White.copy(alpha = 0.06f),
    cardShadow = 0.dp,
    recessed = Color(0xFF0E0E11),
    recessedBorder = Color.White.copy(alpha = 0.12f),
    textPrimary = Color.White,
    textSecondary = Color(0xFFA1A1AA),
    divider = Color.White.copy(alpha = 0.10f),
    brand = BrandRed,
    priceText = PriceRedOnDark,
    emerald = EmeraldDark,
    emeraldSurface = EmeraldDark.copy(alpha = 0.10f),
    emeraldBorder = EmeraldDark.copy(alpha = 0.20f),
    emeraldDivider = EmeraldDark.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF10B981),
    accentAvailability = Color(0xFF0EA5E9),
    accentRemind = Color(0xFF6366F1),
    accentInteractions = BrandRed,
)

private val GlassDark = DdTokens(
    visual = AppVisualTheme.GLASS_DARK,
    canvas = Brush.verticalGradient(listOf(Color(0xFF0D0D10), Color(0xFF050507))),
    glows = listOf(
        DdGlow(Color(0xFFC81E42).copy(alpha = 0.22f), 0.12f, 0.08f, 0.55f),
        DdGlow(Color(0xFF10B981).copy(alpha = 0.16f), 0.88f, 0.22f, 0.50f),
        DdGlow(Color.White.copy(alpha = 0.06f), 0.20f, 0.78f, 0.58f),
    ),
    header = Brush.verticalGradient(listOf(Color(0xFF18181C).copy(alpha = 0.58f), Color(0xFF18181C).copy(alpha = 0.58f))),
    headerHairline = Color.White.copy(alpha = 0.10f),
    headerInk = Color.White,
    card = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.03f))),
    cardBorder = Color.White.copy(alpha = 0.15f),
    cardTopHighlight = Color.White.copy(alpha = 0.16f),
    cardShadow = 0.dp,
    recessed = Color.Black.copy(alpha = 0.34f),
    recessedBorder = Color.White.copy(alpha = 0.12f),
    textPrimary = Color.White,
    textSecondary = Color(0xFFA1A1AA),
    divider = Color.White.copy(alpha = 0.10f),
    brand = BrandRed,
    priceText = PriceRedOnDark,
    emerald = EmeraldDark,
    emeraldSurface = EmeraldDark.copy(alpha = 0.12f),
    emeraldBorder = EmeraldDark.copy(alpha = 0.22f),
    emeraldDivider = EmeraldDark.copy(alpha = 0.15f),
    accentAlternatives = Color(0xFF10B981),
    accentAvailability = Color(0xFF0EA5E9),
    accentRemind = Color(0xFF6366F1),
    accentInteractions = BrandRed,
)

private val GlassLight = DdTokens(
    visual = AppVisualTheme.GLASS_LIGHT,
    canvas = Brush.verticalGradient(listOf(Color(0xFFE8EEF6), Color(0xFFF4F7FB), Color(0xFFEAEFF7))),
    glows = listOf(
        DdGlow(Color(0xFFC81E42).copy(alpha = 0.14f), 0.12f, 0.08f, 0.55f),
        DdGlow(Color(0xFF10B981).copy(alpha = 0.14f), 0.88f, 0.22f, 0.50f),
        DdGlow(Color(0xFF6366F1).copy(alpha = 0.12f), 0.20f, 0.78f, 0.58f),
    ),
    header = Brush.verticalGradient(listOf(Color(0xFF141926).copy(alpha = 0.78f), Color(0xFF141926).copy(alpha = 0.78f))),
    headerHairline = null,
    headerInk = Color.White,
    card = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.48f))),
    cardBorder = Color.White.copy(alpha = 0.85f),
    cardTopHighlight = Color.White.copy(alpha = 0.55f),
    cardShadow = 6.dp,
    recessed = Color.White.copy(alpha = 0.55f),
    recessedBorder = Color.White.copy(alpha = 0.82f),
    textPrimary = Color(0xFF141926),
    textSecondary = Color(0xFF64748B),
    // The spec leaves the glass-light divider open. #E2E8F0 at 70% disappears inside a white frost,
    // so the divider keeps the light theme's colour at full strength instead.
    divider = Color(0xFFE2E8F0),
    brand = BrandRed,
    priceText = BrandRed,
    emerald = EmeraldLight,
    emeraldSurface = EmeraldLight.copy(alpha = 0.10f),
    emeraldBorder = EmeraldLight.copy(alpha = 0.22f),
    emeraldDivider = EmeraldLight.copy(alpha = 0.16f),
    accentAlternatives = Color(0xFF10B981),
    accentAvailability = Color(0xFF0EA5E9),
    accentRemind = Color(0xFF6366F1),
    accentInteractions = BrandRed,
)

@Composable
@ReadOnlyComposable
internal fun ddTokens(): DdTokens {
    val glass = AppThemeState.style == ThemeStyle.GLASS
    return when {
        glass && AppThemeState.isDark -> GlassDark
        glass -> GlassLight
        AppThemeState.isDark -> StandardDark
        else -> StandardLight
    }
}
