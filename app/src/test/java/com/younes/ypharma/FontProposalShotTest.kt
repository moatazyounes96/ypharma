package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.theme.YpharmaTheme
import com.younes.ypharma.ui.theme.YpFont
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 0.1.49: the price-number font question is settled — the app ships exactly two families, so this
 * shot compares the two approved faces only (Cairo vs Quicksand) instead of the retired proposals,
 * whose .ttf files no longer exist.
 */
private val propFonts = listOf(
    "Cairo · Bold (Arabic)" to YpFont.Cairo,
    "Quicksand · Bold (Latin)" to YpFont.Quicksand
)

private val navy = Color(0xFF0B2545)
private val muted = Color(0xFF51627A)
private val goldBg = Color(0xFFFBF3D6)
private val goldText = Color(0xFF8A6D00)
private val border = Color(0xFFE1E8F0)

@Composable
private fun PriceCardProposal(numberFont: FontFamily, arabic: Boolean) {
    val label = if (arabic) "السعر الرسمي" else "OFFICIAL PRICE"
    val cur = if (arabic) "ج.م" else "EGP"
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = navy.copy(alpha = 0.14f), spotColor = navy.copy(alpha = 0.14f))
            .clip(RoundedCornerShape(24.dp)).background(Color.White).padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = TextStyle(fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = muted, letterSpacing = if (arabic) 0.sp else 0.96.sp, textDirection = TextDirection.Content))
            // Currency badge sits snug on the digit baseline, immediately next to the number (the alignment fix)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("26.00", style = TextStyle(fontFamily = numberFont, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = navy, lineHeight = 44.sp, textDirection = TextDirection.Ltr))
                Box(Modifier.padding(bottom = 7.dp).clip(RoundedCornerShape(8.dp)).background(goldBg).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(cur, style = TextStyle(fontFamily = if (arabic) YpFont.Cairo else YpFont.Quicksand, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = goldText, textDirection = TextDirection.Content))
                }
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class FontProposalShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun sheet(arabic: Boolean) {
        rule.setShotContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Column(Modifier.fillMaxSize().background(Color(0xFFF4F7FA)).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            propFonts.forEach { (label, family) ->
                                Column {
                                    Text(label, style = TextStyle(fontFamily = YpFont.Quicksand, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = muted), modifier = Modifier.padding(start = 20.dp, bottom = 4.dp))
                                    PriceCardProposal(family, arabic)
                                }
                            }
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("fontproposals-${if (arabic) "ar" else "en"}.png")
    }

    @Test fun ar() = sheet(true)
    @Test fun en() = sheet(false)
}
