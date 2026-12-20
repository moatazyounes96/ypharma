package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.theme.Apoth
import com.younes.pharmadex.ui.theme.ApothSignature
import com.younes.pharmadex.ui.theme.CairoApoth
import com.younes.pharmadex.ui.theme.CormorantApoth
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.QuicksandApoth
import com.younes.pharmadex.ui.theme.RuqaaApoth

/**
 * Splash, Editorial Apothecary: one full-bleed plant photo, a soft forest scrim over it and the
 * text set straight on the photo. No card, no glass panel behind the text (main, 19 Dec 2026).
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
    val progress = (progressOverride ?: anim.value).coerceIn(0f, 1f)
    val statusInset = PdTestStatusBarInset.current

    HeaderStatusBarColor(Apoth.Bg)
    Box(Modifier.fillMaxSize().background(Apoth.Bg)) {
        PlantPhoto(plant)

        // The scrim from the spec: 72% -> 10% -> 6% -> 74% -> 97% of #0B1210, top to bottom.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.00f to Apoth.Bg.copy(alpha = 0.72f),
                    0.26f to Apoth.Bg.copy(alpha = 0.10f),
                    0.46f to Apoth.Bg.copy(alpha = 0.06f),
                    0.72f to Apoth.Bg.copy(alpha = 0.74f),
                    1.00f to Apoth.Bg.copy(alpha = 0.97f),
                )
            )
        )

        // The lockup: the `pd` mark large and centred with `pharmadex` under it (Moa, 20 Dec 2026).
        // It sits 94dp under the status bar so a lit leaf behind it never eats the letters.
        BoxWithConstraints(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(
                    statusInset?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding()
                )
                .padding(top = 94.dp, start = 24.dp, end = 24.dp)
        ) {
            val markSp = (maxWidth.value * 0.105f).coerceIn(32f, 48f)
            // The splash is the one place the `pd` mark stands alone: the transparent mark large in
            // the middle, the wordmark under it (Moa, 20 Dec 2026). Every other screen sets the
            // wordmark on its own.
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                com.younes.pharmadex.ui.components.PdMonogramMark(size = (markSp * 1.9f).dp)
                Spacer(Modifier.height(18.dp))
                com.younes.pharmadex.ui.components.PdWordmark(
                    // The name reads as the second half of the lockup, not a caption under it
                    // (Moa, 20 Dec 2026).
                    sizeSp = markSp * 1.55f,
                    onDark = true,
                )
            }
        }

        // Everything below is set on the photo itself, aligned to the start of the line.
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // 1. Kicker: mint dot, the plant's category, a separator, the Latin name.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Apoth.Mint)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (arabic) plant.catAr else plant.catEn,
                    color = Apoth.Sand,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "·",
                    color = Apoth.Sand.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontFamily = QuicksandApoth,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = plant.latin,
                    color = Apoth.Sand.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.W600,
                    fontFamily = QuicksandApoth,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
            }

            Spacer(Modifier.height(10.dp))

            // 2. The plant's name: Aref Ruqaa Bold in Arabic, Cormorant SemiBold Italic in English.
            Text(
                text = if (arabic) plant.titleAr else plant.titleEn,
                color = Apoth.TextMain,
                fontSize = if (arabic) 40.sp else 38.sp,
                lineHeight = if (arabic) 56.sp else 42.sp,
                fontWeight = if (arabic) FontWeight.W700 else FontWeight.W600,
                fontStyle = if (arabic) FontStyle.Normal else FontStyle.Italic,
                fontFamily = if (arabic) RuqaaApoth else CormorantApoth,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(0f, 2f),
                        blurRadius = 14f,
                    )
                ),
            )

            Spacer(Modifier.height(6.dp))

            // 3. One or two lines of description, never wider than 290dp.
            Text(
                text = if (arabic) plant.bodyAr else plant.bodyEn,
                color = Apoth.TextMain.copy(alpha = 0.88f),
                fontSize = if (arabic) 18.sp else 17.sp,
                lineHeight = if (arabic) 28.sp else 24.sp,
                fontWeight = FontWeight.W400,
                fontStyle = if (arabic) FontStyle.Normal else FontStyle.Italic,
                fontFamily = if (arabic) RuqaaApoth else CormorantApoth,
                maxLines = 2,
                modifier = Modifier.widthIn(max = 290.dp),
            )

            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Apoth.Sand14))
            Spacer(Modifier.height(14.dp))

            // 5. Progress: the status line and bar on one side, the percentage on the other.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (arabic) "جارٍ تجهيز التذكيرات والإعدادات…" else "Preparing reminders and settings…",
                        color = Apoth.TextMain.copy(alpha = 0.66f),
                        fontSize = 11.sp,
                        fontFamily = if (arabic) CairoApoth else QuicksandApoth,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Apoth.Sand16)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(Apoth.Mint)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = Apoth.Sand,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuicksandApoth,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(textDirection = TextDirection.Ltr),
                )
            }

            Spacer(Modifier.height(22.dp))

            // 6. The signature.
            Box(Modifier.fillMaxWidth()) {
                ApothSignature(
                    sizeSp = 11.5f,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
