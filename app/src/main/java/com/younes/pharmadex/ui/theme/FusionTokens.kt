package com.younes.pharmadex.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * The Fusion identity, taken verbatim from his "Complete Fusion Redesign" sheet (29 Dec 2026).
 *
 * Every value here is a token the sheet declares in its own :root and dark blocks, so a screen that
 * reads this table is drawing his design rather than an approximation of it. The sheet's names are
 * kept in the comments so a value can be checked against the source: --canvas, --canvas-2, --glass,
 * --glass-border, --hairline, --ink, --ink-2, --ink-3, --midnight, --midnight-2, --obsidian,
 * --orange (the sky blue the sheet calls orange), --orange-2, --orange-soft, --brand-grad, --mint,
 * --mint-soft, --lime, --rose, --rose-soft, and the eight --cat-accent values.
 *
 * It is a separate table from DdTokens on purpose. DdTokens belongs to the December details-screen
 * specification and carries its own red brand; this one is the identity the whole app is moving to.
 * Screens move over one batch at a time, so both exist until the last screen has moved.
 */
data class FusionColors(
    /** --stage: the surface the phone sits on in the sheet, used for scrims and empty space. */
    val stage: Color,
    /** --canvas: the page. */
    val canvas: Color,
    /** --canvas-2: a second page tone, used for wells and inset strips. */
    val canvas2: Color,
    /** --glass: the surface a card takes when it floats over content. */
    val glass: Color,
    /** --glass-solid: the same surface with nothing behind it. */
    val glassSolid: Color,
    /** --glass-border: the hairline a glass card draws. */
    val glassBorder: Color,
    /** --hairline: dividers inside a card. */
    val hairline: Color,
    /** --ink: headings and the numbers that matter. */
    val ink: Color,
    /** --ink-2: body text. */
    val ink2: Color,
    /** --ink-3: labels, captions, the muted line under a title. */
    val ink3: Color,
    /** --midnight: the dark chrome (headers, the dock). */
    val midnight: Color,
    /** --midnight-2: the raised step above midnight. */
    val midnight2: Color,
    /** --obsidian: the deepest surface, used behind the dock's glass. */
    val obsidian: Color,
    /** --orange: the sheet's name for the sky blue that starts the brand gradient. */
    val sky: Color,
    /** --orange-2: the teal the gradient passes through. */
    val teal: Color,
    /** --orange-soft: the sky blue at 13% for tinted chips and wells. */
    val skySoft: Color,
    /** --mint: the green end of the gradient and the "available" state. */
    val mint: Color,
    /** --mint-soft: mint at 14%. */
    val mintSoft: Color,
    /** --lime: the sheet's second green, used on the pulse line. */
    val lime: Color,
    /** --rose: danger and the contraindicated grade. */
    val rose: Color,
    /** --rose-soft: rose at 12%. */
    val roseSoft: Color,
    val isDark: Boolean,
) {
    /** --brand-grad: 135deg from sky through teal to mint. */
    val brandGrad: List<Color> get() = listOf(sky, teal, mint)

    /** The same gradient as a brush a component can paint with. */
    val brandBrush: Brush get() = Brush.linearGradient(brandGrad)

    /** The card surface a screen draws on the page: solid in the dark theme, glass in the light one. */
    val card: Color get() = glassSolid

    /** What a card's border is drawn with on the page. */
    val cardBorder: Color get() = glassBorder

    /** The surface behind a control that is pressed into the page. */
    val recessed: Color get() = canvas2
}

object FusionPalette {
    /** The sheet's :root block. */
    val Light = FusionColors(
        stage = Color(0xFFC4CDD6),
        canvas = Color(0xFFF6F7F9),
        canvas2 = Color(0xFFEBF0F4),
        glass = Color(0xF0FFFFFF),
        glassSolid = Color(0xFFFFFFFF),
        glassBorder = Color(0x14111318),
        hairline = Color(0x12111318),
        ink = Color(0xFF111318),
        ink2 = Color(0xFF4B5563),
        ink3 = Color(0xFF838E9E),
        midnight = Color(0xFF111318),
        midnight2 = Color(0xFF1C2029),
        obsidian = Color(0xFF090B0E),
        sky = Color(0xFF0EA5E9),
        teal = Color(0xFF14B8C4),
        skySoft = Color(0x210EA5E9),
        mint = Color(0xFF10B981),
        mintSoft = Color(0x2434D399),
        lime = Color(0xFF84CC16),
        rose = Color(0xFFDC2626),
        roseSoft = Color(0x1FDC2626),
        isDark = false,
    )

    /** The sheet's dark block. Its brand colours are the same values; the surfaces and ink invert. */
    val Dark = Light.copy(
        stage = Color(0xFF07090C),
        canvas = Color(0xFF0B0D11),
        canvas2 = Color(0xFF1A1D24),
        glass = Color(0xF01A1D24),
        glassSolid = Color(0xFF1A1D24),
        glassBorder = Color(0x17FFFFFF),
        hairline = Color(0x14FFFFFF),
        ink = Color(0xFFF6F7F9),
        ink2 = Color(0xFFA6B0BF),
        ink3 = Color(0xFF748091),
        midnight = Color(0xFF111318),
        midnight2 = Color(0xFF242833),
        obsidian = Color(0xFF090B0E),
        isDark = true,
    )

    /**
     * The eight --cat-accent values the sheet gives the therapeutic cards, in its order: sky, mint,
     * rose, cyan, amber, indigo, teal, violet. A category takes one by its position, so the same
     * category keeps its colour from one screen to the next.
     */
    val categoryAccents: List<Color> = listOf(
        Color(0xFF0EA5E9),
        Color(0xFF10B981),
        Color(0xFFF43F5E),
        Color(0xFF06B6D4),
        Color(0xFFF59E0B),
        Color(0xFF6366F1),
        Color(0xFF14B8C4),
        Color(0xFF8B5CF6),
    )

    /** The colour a category at this position draws with, wrapping round the list. */
    fun accentFor(index: Int): Color = categoryAccents[index.mod(categoryAccents.size)]

    /** The soft tint of an accent: the sheet's --cat-pill-bg is the accent at about 12%. */
    fun accentSoft(color: Color): Color = color.copy(alpha = 0.12f)
}

/** The sheet's colours for the theme the app is in right now. */
@Composable
@ReadOnlyComposable
fun fusionColors(): FusionColors =
    if (AppThemeState.isDark) FusionPalette.Dark else FusionPalette.Light

/** The grades the interactions sheet draws, in its own colours. */
@Composable
@ReadOnlyComposable
fun fusionGradeColor(grade: Int): Color {
    val c = fusionColors()
    return when (grade) {
        0 -> c.rose
        1 -> Color(0xFFF59E0B)
        2 -> c.mint
        else -> c.ink3
    }
}
