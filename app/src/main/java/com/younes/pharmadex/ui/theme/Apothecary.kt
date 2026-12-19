package com.younes.pharmadex.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.R
import com.younes.pharmadex.ui.components.PdBrandColors

/**
 * Editorial Apothecary tokens: the forest-dark palette, the hairline borders and the four families
 * the intro screens are built from (main, 19 Dec 2026). Every value here is the spec's value, in one
 * place, so the splash, the sign-in sheet and the sign-up sheet cannot drift apart.
 */
object Apoth {
    // Forest dark (default)
    val Bg = Color(0xFF0B1210)
    val Sheet = Color(0xFF121715)
    val Field = Color(0xFF1B221F)
    val Mint = Color(0xFF00C897)
    val Sand = Color(0xFFE6D8C0)
    val Amber = Color(0xFFE5A00D)
    val TextMain = Color(0xFFF5F2EB)
    val TextSub = Color(0xFF9BA7A1)
    val TextFaint = Color(0xFF6B7872)
    /** Ink for text sitting on the mint accent. */
    val OnMint = Color(0xFF0B1210)

    // Hairlines: #E8DFD1 at 10% and 18%; sand at 14% and 16%.
    val Hair10 = Color(0xFFE8DFD1).copy(alpha = 0.10f)
    val Hair18 = Color(0xFFE8DFD1).copy(alpha = 0.18f)
    val Sand14 = Color(0xFFE6D8C0).copy(alpha = 0.14f)
    val Sand16 = Color(0xFFE6D8C0).copy(alpha = 0.16f)
    val Mint13 = Color(0xFF00C897).copy(alpha = 0.13f)
    val Sand10 = Color(0xFFE6D8C0).copy(alpha = 0.10f)
    val Sand22 = Color(0xFFE6D8C0).copy(alpha = 0.22f)

    // Warm ivory sheet (light theme)
    val LightSheet = Color(0xFFF6F3EC)
    val LightField = Color(0xFFECE7DC)
    val LightText = Color(0xFF111A17)
    val LightTextSub = Color(0xFF5A6660)
    val LightAccent = Color(0xFF0A5C47)
}

/** Arabic interface family: Cairo 400/500/600/700/800. */
val CairoApoth = FontFamily(
    // cairo_medium, not the cairo_regular file added with the intro fonts: a lone Arabic
    // glyph set in that face was drawn with its ink outside the advance and looked cut
    // (Moa, 19 Dec 2026). This is the same Cairo face the rest of the app already uses.
    Font(R.font.cairo_medium, FontWeight.W400),
    Font(R.font.cairo_medium, FontWeight.W500),
    Font(R.font.cairo_semibold, FontWeight.W600),
    Font(R.font.cairo_bold, FontWeight.W700),
    Font(R.font.cairo_extrabold, FontWeight.W800),
)

/** Latin interface, numbers, emails and codes: Quicksand 500/600/700 (strict LTR). */
val QuicksandApoth = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.W400),
    Font(R.font.quicksand_medium, FontWeight.W500),
    Font(R.font.quicksand_semibold, FontWeight.W600),
    Font(R.font.quicksand_bold, FontWeight.W700),
)

/** Arabic plant name and description on the splash: Aref Ruqaa, bold for the name. */
val RuqaaApoth = FontFamily(
    Font(R.font.arefruqaa_regular, FontWeight.W400),
    Font(R.font.arefruqaa_bold, FontWeight.W700),
)

/** English plant name and description on the splash: Cormorant Garamond Italic 500/600. */
val CormorantApoth = FontFamily(
    Font(R.font.cormorant_italic_medium, FontWeight.W500, FontStyle.Italic),
    Font(R.font.cormorant_italic_semibold, FontWeight.W600, FontStyle.Italic),
)

/**
 * The wordmark: `pharma` in warm ivory and `dex` in sage mint, Quicksand Bold, -0.03em tracking, and
 * always LTR so the name never mirrors inside an Arabic screen. No medical cross anywhere.
 */
@Composable
fun ApothWordmark(
    sizeSp: Float,
    modifier: Modifier = Modifier,
    ink: Color? = null,
    accent: Color? = null,
    shadow: androidx.compose.ui.graphics.Shadow? = null,
    twoLines: Boolean = false,
) {
    // The colours follow the app theme unless a caller names them: warm ivory on the forest dark,
    // plum on the ivory sheet, and the same sage mint for `dex` in both (Moa, 19 Dec 2026).
    val dark = LocalAppTheme.current.isDark
    val inkColor = ink ?: if (dark) Apoth.TextMain else PdBrandColors.DeepPlum
    val dexColor = accent ?: Apoth.Mint

    @Composable
    fun line(text: String, color: Color) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = QuicksandApoth,
                // Regular, the weight of the icon's letterforms (Moa, 19 Dec 2026).
                fontWeight = FontWeight.Normal,
                fontSize = sizeSp.sp,
                lineHeight = (sizeSp * 1.02f).sp,
                letterSpacing = (-0.03).em,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                textDirection = TextDirection.Ltr,
                shadow = shadow,
            ),
            maxLines = 1,
            softWrap = false,
            color = color,
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (twoLines) {
            // The intro mark: `pharma` over `dex`, both on the same start line.
            Column(modifier, horizontalAlignment = androidx.compose.ui.Alignment.Start) {
                line("pharma", inkColor)
                line("dex", dexColor)
            }
        } else {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = inkColor)) { append("pharma") }
                    withStyle(SpanStyle(color = dexColor)) { append("dex") }
                },
                style = TextStyle(
                    fontFamily = QuicksandApoth,
                    // Regular, the weight of the icon's letterforms (Moa, 19 Dec 2026).
                    fontWeight = FontWeight.Normal,
                    fontSize = sizeSp.sp,
                    lineHeight = sizeSp.sp,
                    letterSpacing = (-0.03).em,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    textDirection = TextDirection.Ltr,
                    shadow = shadow,
                ),
                maxLines = 1,
                softWrap = false,
                modifier = modifier,
            )
        }
    }
}

/** `from younes`, the signature at the foot of the splash: `you` in ivory, `nes` in amber. */
@Composable
fun ApothSignature(sizeSp: Float = 11.5f, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Apoth.TextSub)) { append("from ") }
                withStyle(SpanStyle(color = Apoth.TextMain, fontWeight = FontWeight.Bold)) { append("you") }
                withStyle(SpanStyle(color = Apoth.Amber, fontWeight = FontWeight.Bold)) { append("nes") }
            },
            style = TextStyle(
                fontFamily = QuicksandApoth,
                fontWeight = FontWeight.Medium,
                fontSize = sizeSp.sp,
                textDirection = TextDirection.Ltr,
            ),
            maxLines = 1,
            softWrap = false,
            modifier = modifier,
        )
    }
}
