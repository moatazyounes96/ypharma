package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.R
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The pharmadex Obsidian Charcoal + pd brand palette, taken from the owner's charcoal kit
 * (20 Dec 2026) by sampling the delivered PNGs, not by eye:
 * - Obsidian Charcoal (#111318) - primary dark surface, headers, launcher icon base and light-mode ink.
 * - Electric Sky (#15A1F8) - bluest pixel of the `pd` monogram in pd-app-icon-charcoal-1024.
 * - Aqua Cyan (#23B3BE) - the middle of the same monogram, where `p` meets `d`.
 * - Vitality Mint (#45C48C) - the measured midpoint between the cyan and the green.
 * - Fresh Lime (#64D262) - greenest pixel of the same monogram.
 * - Ocean Shadow (#204C81) - translucent inner lower arc of `p`.
 */
object PdBrandColors {
    val Obsidian = Color(0xFF111318)
    val DeepPlum = Color(0xFF111318)       // Alias preserved for source compatibility -> Obsidian Charcoal
    val OceanShadow = Color(0xFF204C81)
    val SkyBlue = Color(0xFF15A1F8)
    val AquaCyan = Color(0xFF23B3BE)
    val VitalityMint = Color(0xFF45C48C)
    val FreshLime = Color(0xFF64D262)

    // Preserved legacy token names mapped cleanly to the new brand spectrum
    val DexBlue = Color(0xFF0B79C4)
    val DexBlueLight = Color(0xFF15A1F8)
    val MintEmerald = Color(0xFF23B3BE)
    val AmberSpark = Color(0xFF45C48C)
    val Violet = Color(0xFF45C48C)
    val VioletLight = Color(0xFF64D262)
}

// The charcoal kit's wordmark carries the gradient on `dex` only. Measured across that word in
// pharmadex-wordmark-transparent-for-dark-bg.png: teal to lime (20 Dec 2026).
private val DexGradient = listOf(
    Color(0xFF2EB2BF),
    Color(0xFF33C09D),
    Color(0xFF53C766),
    Color(0xFF91CB43),
)

/** How the `pd` mark is drawn: the kit's blue-to-lime gradient, or its white counterpart. */
enum class PdMonogramTone { Colour, WhiteGradient }

/** The transparent `pd` mark's own width-to-height ratio, from pd-icon-transparent.png. */
private const val PdMarkRatio = 750f / 600f

// The wordmark arts' own width-to-height ratios, read off the delivered PNGs' canvases, which is
// what the Image is fitted to. Two numbers, not four: the light and dark art of one language share
// one canvas, so the letters cannot jump when the surface changes, and only the language changes
// the box. A shared number across languages would stretch one of the two scripts.
private const val WordmarkRatioLatin = 4.7050f    // Latin light and dark share one canvas
private const val WordmarkRatioArabic = 4.6174f   // Arabic light and dark share one canvas

@Composable
fun PdMonogramMark(
    size: Dp = 28.dp,
    tone: PdMonogramTone = PdMonogramTone.Colour,
    modifier: Modifier = Modifier,
) {
    // The owner's own transparent mark from the charcoal kit (20 Dec 2026), not a drawing: the PNG
    // with its background removed and its symmetry corrected, used as delivered. Sized by height
    // with the art's own ratio, so it can never stretch.
    Image(
        painter = painterResource(R.drawable.pd_mark),
        contentDescription = null,
        modifier = modifier.size(width = size * PdMarkRatio, height = size),
        contentScale = ContentScale.Fit,
        colorFilter = if (tone == PdMonogramTone.WhiteGradient) ColorFilter.tint(Color.White) else null,
    )
}

/**
 * The pharmadex wordmark, drawn from the owner's own art: white on dark surfaces, ink on light ones,
 * and the Arabic lockup when [arabic] is set. [sizeSp] sets its height, so a caller keeps working in
 * the units it always used.
 */
@Composable
fun PdWordmark(
    sizeSp: Float = 26f,
    onNavy: Boolean = false,
    onDark: Boolean = false,
    showTagline: Boolean = false,
    arabic: Boolean = false,
    showMark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val dark = onNavy || onDark || theme.isDark
    // The owner's own wordmark files, not a drawn line: the white-on-navy art on dark surfaces and
    // the ink art on light ones (Moa, 20 Dec 2026). Each is a real-alpha PNG at every density, so it
    // stays crisp at any height the screen gives it.
    //
    // Four arts since 31 Dec 2026: the Latin wordmark and the Arabic one (فارماديكس), each on dark
    // and on light surfaces, chosen by the language the reader is in as well as the surface behind
    // it. The language is the `arabic` parameter this composable has always taken; nothing here
    // reads the system locale.
    val art = when {
        arabic && dark -> R.drawable.pharmadex_wordmark_ar_dark
        arabic -> R.drawable.pharmadex_wordmark_ar_light
        dark -> R.drawable.pharmadex_wordmark_dark
        else -> R.drawable.pharmadex_wordmark_light
    }
    // Each art keeps its own width-to-height ratio, so the box the image is drawn in has exactly the
    // art's shape: a mark can never be stretched, at any height a screen asks for.
    val artRatio = if (arabic) WordmarkRatioArabic else WordmarkRatioLatin
    val artHeight = (sizeSp * 0.94f).dp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (showMark) {
                PdMonogramMark(size = (sizeSp * 1.06f).dp)
                Spacer(Modifier.width((sizeSp * 0.34f).dp))
            }
            Image(
                painter = painterResource(art),
                contentDescription = "pharmadex",
                modifier = Modifier.height(artHeight).width(artHeight * artRatio),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

/**
 * Large stacked hero lockup for auth, recovery and one-time-code screens.
 */
@Composable
fun PdHeroLogo(
    onDark: Boolean = false,
    arabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PdWordmark(
            sizeSp = 38f,
            onDark = onDark,
            showTagline = false,
            arabic = arabic,
            showMark = false,
        )
    }
}
