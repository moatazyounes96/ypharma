package com.younes.pharmadex

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.CatalogResultCard
import com.younes.pharmadex.ui.screens2.FormSectionHeader
import com.younes.pharmadex.ui.screens2.NameSectionHeader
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
 * Two mockups for the owner, drawn with the app's own components and tokens.
 *
 * 1. A form section that holds one product draws no header today, so its single card reads as part
 *    of the section above it (his report: tablets sitting under "oral suspension"). Two answers are
 *    drawn side by side for him to choose: a header on every form, or a divider between forms.
 *
 * 2. The company logo leaves the card's background and sits in the company line, at the line's own
 *    height and its natural width, with no transparency. Drawn with three real logos of different
 *    proportions (256x70, 256x39, 220x109) so a squashed or stretched treatment would be visible.
 *
 * Nothing here ships: no production file changes, and the frames are the deliverable.
 */
private fun row(
    id: String,
    nameEn: String,
    nameAr: String,
    strength: String,
    formEn: String,
    formAr: String,
    companyEn: String,
    companyAr: String,
) = SearchIdxRow(
    category = "drugs",
    rowNo = id.hashCode().toLong(),
    productId = id,
    tradeNameEn = nameEn,
    tradeNameAr = nameAr,
    sEn = strength,
    sAr = strength,
    price = "180.00",
    shortFormEn = formEn,
    shortFormAr = formAr,
    companyEn = companyEn,
    companyAr = companyAr,
)

// One family, two forms: the suspension holds a single product (the reported case), the tablets two.
private val suspension = row(
    "PD-MED-1", "Augmentin 457", "اوجمنتين ٤٥٧", "457 mg / 5 ml",
    "Oral suspension", "شراب معلق", "GSK", "جلاكسو سميثكلاين",
)
private val tablets1 = row(
    "PD-MED-2", "Augmentin 1 gm", "اوجمنتين ١ جم", "1 gm",
    "Film-coated tablets", "أقراص مغلفة", "GSK", "جلاكسو سميثكلاين",
)
private val tablets2 = row(
    "PD-MED-3", "Augmentin 625 mg", "اوجمنتين ٦٢٥ مجم", "625 mg",
    "Film-coated tablets", "أقراص مغلفة", "GSK", "جلاكسو سميثكلاين",
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class FormHeaderAndLogoMockupTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun logo(name: String): androidx.compose.ui.graphics.ImageBitmap? {
        val stream = javaClass.classLoader?.getResourceAsStream("logos/$name.png") ?: return null
        return BitmapFactory.decodeStream(stream)?.asImageBitmap()
    }

    /** Variant A: every form carries its header, a single-product form included. */
    @Test
    fun formsAlwaysHeaderAr() = formsFrame("forms-a-header-ar", arabic = true, alwaysHeader = true)

    @Test
    fun formsAlwaysHeaderEn() = formsFrame("forms-a-header-en", arabic = false, alwaysHeader = true)

    /** Variant B: today's rule (header only over more than one product) plus a divider between forms. */
    @Test
    fun formsSeparatorAr() = formsFrame("forms-b-separator-ar", arabic = true, alwaysHeader = false)

    @Test
    fun formsSeparatorEn() = formsFrame("forms-b-separator-en", arabic = false, alwaysHeader = false)

    private fun formsFrame(name: String, arabic: Boolean, alwaysHeader: Boolean) {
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
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        NameSectionHeader(
                            label = if (arabic) "اوجمنتين" else "Augmentin",
                            count = 3,
                            tokens = tokens,
                            arabic = arabic,
                        )
                        val groups = listOf(
                            (if (arabic) "شراب معلق" else "Oral suspension") to listOf(suspension),
                            (if (arabic) "أقراص مغلفة" else "Film-coated tablets") to listOf(tablets1, tablets2),
                        )
                        groups.forEachIndexed { index, (label, rows) ->
                            if (alwaysHeader || rows.size > 1) {
                                FormSectionHeader(label = label, count = rows.size, tokens = tokens)
                            } else if (index > 0) {
                                // Variant B: no header over the single card, so the forms are held apart
                                // by a rule of their own instead.
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .height(2.dp)
                                        .background(tokens.divider),
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            rows.forEach { item ->
                                CatalogResultCard(
                                    item = item,
                                    isArabicView = arabic,
                                    showCategory = false,
                                    first = false,
                                    onClick = {},
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test
    fun companyLineAr13() = companyLineFrame("card-logo-ar-13", arabic = true, logoHeight = 13)

    @Test
    fun companyLineEn13() = companyLineFrame("card-logo-en-13", arabic = false, logoHeight = 13)

    @Test
    fun companyLineAr12() = companyLineFrame("card-logo-ar-12", arabic = true, logoHeight = 12)

    private fun companyLineFrame(name: String, arabic: Boolean, logoHeight: Int) {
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
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (arabic) "لوجو الشركة ${logoHeight}dp جنب الاسم على نفس السطر، بنسبته الطبيعية، من غير شفافية ولا خلفية"
                            else "Company logo at ${logoHeight}dp beside the name on the same line, natural proportions, no transparency, no background",
                            tokens,
                        )
                        cardWithLogo(tokens, arabic, "hikma", "Hikma", "حكمة", "Augmentin 1 gm", "اوجمنتين ١ جم", logoHeight)
                        cardWithLogo(tokens, arabic, "novartis", "Novartis", "نوفارتس", "Augmentin 625 mg", "اوجمنتين ٦٢٥ مجم", logoHeight)
                        cardWithLogo(tokens, arabic, "amoun", "Amoun", "أمون", "Augmentin 457", "اوجمنتين ٤٥٧", logoHeight)
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @androidx.compose.runtime.Composable
    private fun Text(text: String, tokens: com.younes.pharmadex.ui.screens2.DdTokens) {
        androidx.compose.material3.Text(
            text = text,
            style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }

    /** One card, drawn the way the change would leave it: logo inline in the company line. */
    @androidx.compose.runtime.Composable
    private fun cardWithLogo(
        tokens: com.younes.pharmadex.ui.screens2.DdTokens,
        arabic: Boolean,
        logoName: String,
        companyEn: String,
        companyAr: String,
        titleEn: String,
        titleAr: String,
        logoHeight: Int,
    ) {
        val ink = if (tokens.isDark) Color.White else Color(0xFF0F172A)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.card)
                .padding(14.dp),
        ) {
            Column {
                androidx.compose.material3.Text(
                    text = if (arabic) titleAr else titleEn,
                    style = ddSt(14.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                androidx.compose.material3.Text(
                    text = if (arabic) "١ جم · أقراص مغلفة" else "1 gm · Film-coated tablets",
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val bmp = logo(logoName)
                    if (bmp != null) {
                        // His correction of 29 Dec 2026: the logo is smaller than the line, 12-13dp tall,
                        // and its width follows the bitmap's own proportions, so nothing is squashed or
                        // stretched. It sits on the company line, in ink, with no transparency.
                        val h = logoHeight.dp
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.tint(ink, BlendMode.SrcIn),
                            modifier = Modifier.height(h).width(h * (bmp.width.toFloat() / bmp.height.toFloat())),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    androidx.compose.material3.Text(
                        text = if (arabic) companyAr else companyEn,
                        style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
