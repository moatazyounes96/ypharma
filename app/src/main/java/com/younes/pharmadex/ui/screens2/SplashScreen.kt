package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.younes.pharmadex.R
import com.younes.pharmadex.ui.theme.PdFont

private val SplashNavy = Color(0xFF071332)
private val SplashMint = Color(0xFFA8FFCD)
private val SplashGold = Color(0xFFE8B83C)

// English splash only: Parisienne (script) for the plant name line, Crimson Text (classic serif) for
// the description. Both are SIL OFL 1.1, see /licenses. Arabic keeps Cairo.
private val SplashScript = FontFamily(Font(R.font.parisienne_regular, FontWeight.Normal))
private val SplashArScript = FontFamily(Font(R.font.arefruqaa_regular, FontWeight.Normal))
private val SplashArSerif = FontFamily(Font(R.font.amiri_regular, FontWeight.Normal))
private val SplashSerif = FontFamily(Font(R.font.crimsontext_regular, FontWeight.Normal))
private val SplashSignature = FontFamily(
    Font(R.font.quicksand_medium, FontWeight.Normal),
    Font(R.font.quicksand_bold, FontWeight.W700),
)

/**
 * Splash: full-bleed medicinal-plant photo (rotates each launch), the pharmadex logo, the plant's
 * name and a one-line fact, a progress bar and the "from younes" signature.
 * [progressOverride] is only for screenshot tests.
 */
@Composable
fun SplashScreen(
    arabic: Boolean = true,
    plantIndex: Int = SplashPlants.current,
    durationMs: Int = 2200,
    progressOverride: Float? = null
) {
    val plant = SplashPlants.all[plantIndex.mod(SplashPlants.all.size)]
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(durationMs, easing = LinearOutSlowInEasing)) }
    val progress = progressOverride ?: anim.value

    com.younes.pharmadex.ui.theme.HeaderStatusBarColor(SplashNavy)
    Box(Modifier.fillMaxSize().background(SplashNavy)) {
        PlantPhoto(plant)
        // dark navy fade: top and bottom, photo shows through the middle
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.00f to SplashNavy.copy(alpha = 0.93f),
                    0.36f to Color.Transparent,
                    0.64f to Color.Transparent,
                    0.84f to SplashNavy.copy(alpha = 0.94f),
                    1.00f to SplashNavy.copy(alpha = 0.94f)
                )
            )
        )
        // soft glow behind the logo so flowers never cut through the letters
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(
                    Brush.radialGradient(
                        0f to SplashNavy.copy(alpha = 0.85f), 1f to Color.Transparent,
                        center = Offset(size.width / 2f, size.height * 0.435f),
                        radius = size.width * 0.62f
                    )
                )
            }
        )
        // The official mark above the name: the master's blue ellipse and the "dex" letters at the
        // same 0.76 of its box the launcher uses, with the wordmark underneath, so the splash keeps
        // saying the app's name (main, 19 Dec 2026).
        Column(
            Modifier
                .align(BiasAlignment(0f, -0.13f))
                .fillMaxWidth(0.75f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_brand_mark),
                contentDescription = "pharmadex",
                modifier = Modifier.size(120.dp).padding(12.dp),
            )
            com.younes.pharmadex.ui.components.PdWordmark(sizeSp = 40f, onDark = true)
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 43.dp)
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1058 (Moa msg 49354645): flower name big on its own line, descriptor small under it (caption is "Name — descriptor").
            val capFull = if (arabic) plant.titleAr else plant.titleEn
            val capName = capFull.substringBefore(" — ").trim()
            val capDesc = if (capFull.contains(" — ")) capFull.substringAfter(" — ").trim() else ""
            OneLineFit(
                capName,
                color = Color.White,
                maxSize = if (arabic) 46f else 50f,
                minSize = 16f,
                // 0.1.49: two families only — Cairo for Arabic, Quicksand for Latin.
                fontFamily = if (arabic) SplashArScript else SplashScript,
                fontWeight = FontWeight.Normal
            )
            if (capDesc.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                WrapFit(
                    capDesc,
                    color = Color(0xFFE6EDF3),
                    size = if (arabic) 16f else 17f,
                    minSize = 12f,
                    maxLines = 2,
                    fontFamily = if (arabic) SplashArScript else SplashScript,
                    fontWeight = FontWeight.Normal
                )
            }
            Spacer(Modifier.height(10.dp))
            // The plant line is a full sentence and the data already breaks it in two. It used to be
            // drawn on one shrunk line, so everything after the first break was cut off at the edge.
            WrapFit(
                if (arabic) plant.bodyAr else plant.bodyEn,
                color = Color(0xFFD7E0E8),
                size = if (arabic) 19f else 18f,
                minSize = 13f,
                maxLines = 3,
                fontFamily = if (arabic) SplashArSerif else SplashSerif,
                fontWeight = FontWeight.Normal
            )
            Spacer(Modifier.height(26.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (arabic) "جارٍ تجهيز التذكيرات والإعدادات..." else "Preparing reminders and settings...",
                    color = SplashMint, fontSize = 13.sp
                )
                Text("${(progress * 100).toInt()}%", color = SplashMint, fontSize = 13.sp, fontWeight = FontWeight.W700)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(SplashMint))
            }
            Spacer(Modifier.height(30.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFFC8D0DE), fontSize = 13.sp)) { append("from ") }
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.W700, fontSize = 18.sp)) { append("you") }
                    withStyle(SpanStyle(color = SplashGold, fontWeight = FontWeight.W700, fontSize = 18.sp)) { append("nes") }
                },
                fontFamily = SplashSignature
            )
        }
    }
}


/**
 * A caption that wraps: centred, at a fixed size, on up to [maxLines] lines, shrinking only when the
 * block would not fit even then and never below [minSize]. Used for the plant sentence and its
 * descriptor, which are full phrases and were being clipped to one shrunk line.
 */
@Composable
private fun WrapFit(
    text: String, color: Color, size: Float, minSize: Float, maxLines: Int,
    fontFamily: FontFamily?, fontWeight: FontWeight
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val maxW = (constraints.maxWidth * 0.92f).toInt()
        var s = size
        while (s > minSize) {
            val laid = measurer.measure(
                text,
                androidx.compose.ui.text.TextStyle(
                    fontSize = s.sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    lineHeight = (s * 1.32f).sp,
                ),
                maxLines = maxLines,
                softWrap = true,
                constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxW),
            )
            if (!laid.hasVisualOverflow) break
            s -= 0.5f
        }
        Text(
            text,
            color = color,
            fontSize = s.sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontStyle = FontStyle.Normal,
            textAlign = TextAlign.Center,
            lineHeight = (s * 1.32f).sp,
            maxLines = maxLines,
            softWrap = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Single line that shrinks (down to minSize) until it fits the available width; never wraps. */
@Composable
private fun OneLineFit(
    text: String, color: Color, maxSize: Float, minSize: Float,
    fontFamily: FontFamily?, fontWeight: FontWeight
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val maxW = (constraints.maxWidth * 0.92f).toInt() // margin: script swashes overhang the measured width
        var s = maxSize
        while (s > minSize) {
            val w = measurer.measure(
                text,
                androidx.compose.ui.text.TextStyle(fontSize = s.sp, fontFamily = fontFamily, fontWeight = fontWeight),
                maxLines = 1, softWrap = false
            ).size.width
            if (w <= maxW) break
            s -= 0.5f
        }
        Text(
            text,
            color = color,
            fontSize = s.sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontStyle = FontStyle.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
