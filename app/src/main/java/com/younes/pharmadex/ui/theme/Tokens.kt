package com.younes.pharmadex.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.AppLanguage
import com.younes.pharmadex.R

/**
 * Official pharmadex palette sampled directly from the design system specification:
 * - Brand: Dex Blue (#2663EA), Deep Plum (#1A1033), Mint Emerald (#00C897), Amber Spark (#F49E0C), Canvas (#F3F5FA)
 * - Mint Ramp: 50..800, On dark (#4FD39C)
 * - Neutrals: Ink (#0F2038), Body (#4A5573), Muted (#5A647E), Disabled (#B4BBD0), Outline (#C5CBDD), Border (#DCE0EC), Divider (#E4E7F0)
 * - Notice: Notice bg (#FFF6E4), Notice text (#8A4B00)
 */
object PdColor {
    // Brand
    val Mint: Color get() = AppThemeState.accent          // Emerald 600 (Accents, icons, indicators)
    val MintDark: Color get() = androidx.compose.ui.graphics.lerp(AppThemeState.accent, Color.Black, 0.25f)      // Emerald 700 (Buttons and links with white text)
    /**
     * Mint used as a surface behind white text. The accent itself is an accent: white on it is
     * 3.40:1 in the light theme and 1.89:1 in the dark one. This value carries white at 5.37:1 in
     * both, so banners and pills that hold white labels use it and leave the accent to icons,
     * indicators and the active toggle.
     */
    val MintSurface: Color get() = Color(0xFF0A7A4F)
    val MintLight: Color get() = androidx.compose.ui.graphics.lerp(AppThemeState.accent, Color.White, 0.25f)     // Mint On Dark
    val MintTint: Color get() = if (AppThemeState.isDark) Color(0xFF0F2A1F) else Color(0xFFDDF3E9)      // Emerald Tint
    val MintTintSoft: Color get() = if (AppThemeState.isDark) Color(0xFF0A1A13) else Color(0xFFEFF8F3)  // Mint 50
    val Mint200 = Color(0xFFCFEBDC)
    val Mint300 = Color(0xFF8FD6B3)

    /** Fixed dark-blue fill for bars/buttons (use for backgrounds; Navy is the text/heading colour). */
    val NavyFill: Color get() = if (AppThemeState.isDark) Color(0xFF1A1D24) else Color(0xFF111318)
    val Navy: Color get() = if (AppThemeState.isDark) Color(0xFFF8FAFC) else Color(0xFF111318)          // Navy 800 (Hero and top bars, headings)
    val NavyDark: Color get() = if (AppThemeState.isDark) Color(0xFFFFFFFF) else Color(0xFF0B0D11)      // Ink 900
    val Navy2 = Color(0xFF1A1D24)         // Navy Surface
    val Navy3 = Color(0xFF242833)
    val NavyBorder = Color(0xFF2B303D)

    val Gold = Color(0xFFF2C94C)          // Price on navy
    val GoldDark: Color get() = if (AppThemeState.isDark) Color(0xFFF2C94C) else Color(0xFF8F5B00)      // Gold Text / Notice text

    // 82% opaque so the theme's background pattern (mesh/silk/dots) shows through the page area
    // while cards, chips and text stay fully opaque above it.
    val Bg: Color get() = (if (AppThemeState.isDark) Color(0xFF0B0D11) else Color(0xFFF6F7F9)).copy(alpha = 0.86f)  // Canvas: App background
    val Surface: Color get() = if (AppThemeState.isDark) Color(0xFF111318) else Color(0xFFFFFFFF)
    val SurfaceSubtle: Color get() = if (AppThemeState.isDark) Color(0xFF1A1D24) else Color(0xFFF8F9FB)
    // Dark: #4A4A4A is 2.16:1 on the card (#111111) and 2.37:1 on the page (#000000). The old #262626
    // was 1.25:1 and drew no edge at all; the WCAG component-boundary number for this card is #666666
    // (3.34:1), which was deliberately not taken because at that weight the border reads as a drawn
    // outline and the card starts to look boxed.
    val Border: Color get() = if (AppThemeState.isDark) Color(0xFF2B303D) else Color(0xFFE2E5EC)        // Border
    val BorderOutline: Color get() = if (AppThemeState.isDark) Color(0xFF353B4B) else Color(0xFFCBD1DC) // Outline
    val Divider: Color get() = if (AppThemeState.isDark) Color(0xFF1F232D) else Color(0xFFE8EBF0)

    val Text: Color get() = if (AppThemeState.isDark) Color(0xFFF8FAFC) else Color(0xFF111318)          // Ink 900
    val TextBody: Color get() = if (AppThemeState.isDark) Color(0xFFD1D5DB) else Color(0xFF374151)      // Body
    /**
     * Muted text. It used to answer only to dark mode, which is why standard light and glass light
     * painted every muted line the same grey and the glass style looked like it did nothing: 177 call
     * sites across 29 files read this token, so the style has to be answered here rather than 177 times.
     * Standard light is unchanged to the byte; only glass light moves, to the value that clears 4.5:1
     * against the frosted card's real composite (5.72:1 at its darkest point, #D7EDE5).
     */
    val TextMuted: Color get() = when {
        AppThemeState.isDark -> Color(0xFFA1A7B5)
        AppThemeState.style == ThemeStyle.GLASS -> Color(0xFF4A5A72)
        else -> Color(0xFF525866)
    }
    // Dark: 3.54:1 on the card, against 5.62:1 for the old #8C8C8C, which sat close enough to the muted
    // token (#A3A3A3, 7.49:1) that a disabled control still read as a live one.
    val TextDisabled: Color get() = if (AppThemeState.isDark) Color(0xFF6B6B6B) else Color(0xFFB4BBD0)  // Disabled
    val TextOnNavyMuted = Color(0xFF9FB0C8)

    // Notice & Alerts
    val NoticeBg: Color get() = if (AppThemeState.isDark) Color(0xFF2A2008) else Color(0xFFFFF6E4)
    val NoticeText: Color get() = if (AppThemeState.isDark) Color(0xFFF2C94C) else Color(0xFF8A4B00)
    val Warning = Color(0xFFB45309)
    val WarningTint: Color get() = if (AppThemeState.isDark) Color(0xFF2A1A08) else Color(0xFFFFF4E5)
    val Danger = Color(0xFFC0352B)
    val DangerTint: Color get() = if (AppThemeState.isDark) Color(0xFF2A0F0D) else Color(0xFFFDECEA)
    val Info = Color(0xFF0284C7)
    val InfoTint: Color get() = if (AppThemeState.isDark) Color(0xFF0D1A2E) else Color(0xFFE8F1FB)

    // Restored tokens (referenced across screens; values aligned to the approved palette)
    val MintText: Color get() = if (AppThemeState.isDark) Color(0xFF4FD39C) else Color(0xFF0B7D50)      // Emerald 700 text on MintTint
    val GoldText: Color get() = if (AppThemeState.isDark) Color(0xFFF2C94C) else Color(0xFF8F5B00)      // Gold Text
    val GoldTint: Color get() = if (AppThemeState.isDark) Color(0xFF2A2008) else Color(0xFFFFF6E4)
    val BorderStrong: Color get() = if (AppThemeState.isDark) Color(0xFF404040) else Color(0xFFC5CBDD)  // Outline
    val Scrim = Color(0x99111318)         // 60% Ink 900
    val WarningSoft: Color get() = if (AppThemeState.isDark) Color(0xFF2A1A08) else Color(0xFFFFF4E5)
    val WarningAmber = Color(0xFFE0A100)
    val WarningBorder = Color(0xFFEACF9E)
    val DangerBorder = Color(0xFFF0B9B4)
    val InfoBannerText = Color(0xFF1D4ED8)
    val NoSource = Color(0xFF8A93A8)
}

object PdRadius {
    val Pill = 999.dp
    val Card = 18.dp
    val CardLarge = 22.dp
    val Small = 8.dp
    val Input = 14.dp

    // Restored tokens (referenced across screens; values inferred from usage context)
    val Chip = 999.dp
    val HomeHeaderBottom = 28.dp   // per PdHeader spec comment ("bottom radius 28")
    val SearchHome = 16.dp
    val SegmentInner = 10.dp
    val SheetTop = 28.dp
    val SmallButton = 10.dp
    val Tile = 12.dp
}

object PdSpace {
    val S2 = 2.dp
    val S4 = 4.dp
    val S6 = 6.dp
    val S8 = 8.dp
    val S10 = 10.dp
    val S12 = 12.dp
    val S14 = 14.dp
    val S16 = 16.dp
    val S18 = 18.dp
    val S20 = 20.dp
    val S24 = 24.dp
    val ScreenPadding = 16.dp
    val CardPadding = 16.dp
    val CardGap = 14.dp
    val SectionGap = 20.dp
}

/** Stroke widths and fixed sizes (restored; referenced across screens). */
object PdStroke {
    val TouchMin = 48.dp
    val CardBorder = 1.dp
    val LasaFixtureTop = 72.dp
    val LasaNavyBand = 96.dp
    val LasaAfterGrabber = 12.dp
}

/**
 * The app ships exactly two font families (0.1.49):
 * - [Cairo] for Arabic,
 * - [Quicksand] for Latin/English.
 * Every other family that 0.1.48 shipped was removed from the code and from `res/font/`.
 */
object PdFont {
    /** Unified app-wide family: Cairo across every screen (except Intro/SplashScreen). */
    val Cairo = FontFamily(
        Font(R.font.cairo_medium, FontWeight.W400),
        Font(R.font.cairo_medium, FontWeight.W500),
        Font(R.font.cairo_semibold, FontWeight.W600),
        Font(R.font.cairo_bold, FontWeight.W700),
        Font(R.font.cairo_bold, FontWeight.W800),
        Font(R.font.cairo_bold, FontWeight.W900),
    )

    /** Brand wordmark family: Poppins Bold for `pharmadex.` across every screen. */
    val Poppins = FontFamily(
        Font(R.font.poppins_bold, FontWeight.W600),
        Font(R.font.poppins_bold, FontWeight.W700),
        Font(R.font.poppins_bold, FontWeight.W800),
    )

    /**
     * The wordmark's own family: Quicksand, from Google Fonts under the SIL Open Font License
     * (`licenses/OFL-Quicksand.txt`). Only the wordmark uses it; every other text keeps Cairo, so
     * the brand can change its letterforms without the app's reading font moving with it (main,
     * 19 Dec 2026).
     */
    val Wordmark = FontFamily(
        Font(R.font.quicksand_regular, FontWeight.W400),
        Font(R.font.quicksand_bold, FontWeight.W700),
        Font(R.font.quicksand_bold, FontWeight.W800),
    )

    /** Aliases kept for source compatibility — all resolve to Cairo across the entire app. */
    val Quicksand = Cairo
    val Tajawal = Cairo
    val Unbounded = Cairo
    val Arabic = Cairo

    /** App-wide default family (Material typography + LocalTextStyle): Cairo for every language. */
    fun defaultFor(language: AppLanguage): FontFamily = Cairo
}

private val PdArabicPlatform = PlatformTextStyle(includeFontPadding = false)

/** Arabic text style: Cairo, Arabic line-height (1.55×) and no extra font padding. */
fun TextStyle.ar(size: androidx.compose.ui.unit.TextUnit? = null): TextStyle {
    val s2 = size ?: fontSize
    return copy(fontFamily = PdFont.Cairo, fontSize = s2, lineHeight = (s2.value * 1.55f).sp,
        platformStyle = PdArabicPlatform, textDirection = TextDirection.Rtl)
}

object PdType {
    val ScreenTitle = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp, textDirection = TextDirection.Unspecified)
    val DrugName = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp, textDirection = TextDirection.Unspecified)
    val Price = TextStyle(fontFamily = PdFont.Tajawal, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 28.sp, textDirection = TextDirection.Unspecified)
    val SectionLabel = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Bold,
        fontSize = 12.sp, letterSpacing = 0.05.em, textDirection = TextDirection.Unspecified)
    val BodyStrong = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp, textDirection = TextDirection.Unspecified)
    val BodyStrong16 = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, textDirection = TextDirection.Unspecified)
    val Body = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp, textDirection = TextDirection.Unspecified)
    val Secondary = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 18.sp, textDirection = TextDirection.Unspecified)
    val Caption = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp, textDirection = TextDirection.Unspecified)

    // Restored tokens (referenced across screens)
    val Label = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp, textDirection = TextDirection.Unspecified)
    val Chip = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, textDirection = TextDirection.Unspecified)
    val NavLabel = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp, textDirection = TextDirection.Unspecified)
    val SheetTitle = TextStyle(fontFamily = PdFont.Quicksand, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 24.sp, textDirection = TextDirection.Unspecified)
}
