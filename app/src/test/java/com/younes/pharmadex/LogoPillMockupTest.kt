package com.younes.pharmadex

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.screens2.ddSt
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The company line as his own mockup draws it (card-logo-mockup.html, 29 Dec 2026): a small inline
 * pill on the metadata row, the company's mark inside it immediately before the name.
 *
 * The spec is his: background #f8fafc, 1px #edf2f7 border, radius 7, gap 5, the mark 15x15 and never
 * shrinking, the name at 11sp/700 in #334155. The marks are the pack's own logos, cropped to their
 * icon and squared, because the pack stores wordmarks and a wordmark at 15px reads as a smudge.
 *
 * The frames are the deliverable: nothing here ships, and the card's production file is untouched.
 */
private data class Sample(
    val titleEn: String,
    val titleAr: String,
    val metaEn: String,
    val metaAr: String,
    val companyEn: String,
    val companyAr: String,
    val mark: String,
    val price: String,
)

private val samples = listOf(
    // Real catalogue rows (trade name, strength, form, company in both languages). A brand whose
    // logo carries a mark that is still recognisable at 15px shows it; everything else shows the
    // name alone. Checked at 15px, not at 200: Bayer's cross reads as a dotted ring and Novartis's
    // flame as a hook, so both are wordmarks here. A shape nobody can name is worse than no shape
    // (main, 29 Dec 2026).
    Sample("Yaz", "ياز", "0.02 mg + 3 mg · Film-coated tablets", "٠٫٠٢ مجم + ٣ مجم · أقراص مغلفة",
        "Bayer", "باير", "markc_bayer", ""),
    Sample("Slow K", "سلو كيه", "600 mg · Film-coated tablets", "٦٠٠ مجم · أقراص مغلفة",
        "Novartis", "نوفارتس فارما", "markc_novartis", ""),
    Sample("FSH", "اف اس اتش", "75 IU · Powder for injection", "٧٥ وحدة دولية · فيال للحقن",
        "SEDICO", "سيديكو", "markc_sedico", ""),
    Sample("Alkanol", "الكانول", "Solution", "محلول",
        "Hikma", "حكمة فارما", "", ""),
    Sample("Esino", "اسينو", "Gel", "جل",
        "Sanofi", "سانوفي", "", ""),
    Sample("Patrimac", "باتريماك", "20 mg · Tablet", "٢٠ مجم · أقراص",
        "Alrowad", "ألرواد", "", ""),
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1100dp-port-mdpi-keyshidden-nonav")
class LogoPillMockupTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun mark(name: String): androidx.compose.ui.graphics.ImageBitmap? {
        val stream = javaClass.classLoader?.getResourceAsStream("logos/$name.png") ?: return null
        return BitmapFactory.decodeStream(stream)?.asImageBitmap()
    }

    @Test fun pillAr() = frame("logo-pill-ar", arabic = true)

    @Test fun pillEn() = frame("logo-pill-en", arabic = false)

    private fun frame(name: String, arabic: Boolean) {
        rule.setContent {
            PharmadexTheme {
                val tokens = ddTokens()
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        androidx.compose.material3.Text(
                            text = if (arabic) "سطر الشركة: ماركة صغيرة جوه بِيل قبل الاسم"
                            else "Company line: the mark inside a small pill before the name",
                            style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                        )
                        samples.forEach { s -> card(tokens, arabic, s) }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    /** One search-result card, drawn as the app draws it, with the company pill he asked for. */
    @androidx.compose.runtime.Composable
    private fun card(
        tokens: com.younes.pharmadex.ui.screens2.DdTokens,
        arabic: Boolean,
        s: Sample,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.card)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    androidx.compose.material3.Text(
                        text = if (arabic) s.titleAr else s.titleEn,
                        style = ddSt(14.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(3.dp))
                    // His note, 29 Dec 2026: the pill sits directly under the drug name and shares
                    // that row with every detail, instead of taking a line of its own. One row:
                    // the strength, the form and then the company pill, all on the name's second line.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text(
                        text = if (arabic) s.metaAr else s.metaEn,
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    // The pill, to his numbers: #f8fafc on #edf2f7, radius 7, 5dp gap, mark 15dp.
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFEDF2F7), RoundedCornerShape(7.dp))
                            .padding(start = 6.dp, end = 7.dp, top = 1.dp, bottom = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val bmp = if (s.mark.isBlank()) null else mark(s.mark)
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                // The mark keeps the brand's own colour: the pack stores a coloured
                                // logo, and at 15px a coloured mark is recognisable where a grey
                                // silhouette is a shape nobody can name (main, 29 Dec 2026).
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        androidx.compose.material3.Text(
                            text = if (arabic) s.companyAr else s.companyEn,
                            style = ddSt(11f, FontWeight.Bold, Color(0xFF334155)),
                            maxLines = 1,
                        )
                    }
                    }
                }
                // No price is drawn when the catalogue has none: an empty slot, never a made-up
                // figure (his rule, 29 Dec 2026).
                if (s.price.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    androidx.compose.material3.Text(
                        text = s.price,
                        style = ddSt(15f, FontWeight.ExtraBold, tokens.emerald),
                        maxLines = 1,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}
