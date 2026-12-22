package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.CatalogResultCard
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
 * The legal-class strip in the search row, at 100, 150 and 200% text.
 *
 * The design he approved puts a full-width strip on its own line between the medicine name and the
 * meta line, instead of a badge beside the manufacturer (that one truncated the manufacturer) or
 * beside the strength (that one squeezed the name to two letters at 200%). Four rows, one per class,
 * so the four colours are seen together and the longest strip in each language is on the frame.
 */
private fun row(
    id: String,
    nameEn: String,
    nameAr: String,
    strength: String,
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
    price = "45.00",
    shortFormEn = "Tablets",
    shortFormAr = "أقراص",
    companyEn = companyEn,
    companyAr = companyAr,
)

private val rows = listOf(
    Triple(row("PD-MED-00630", "Alprax", "ألبراكس", "1 mg", "Hikma", "حكمة"), "T1", "جدول أول (قانون 182/1960 - القسم الثاني)"),
    Triple(row("PD-MED-16661", "Buvidal", "بوفيدال", "128 mg", "Camurus", "كاموروس"), "T2", "جدول ثاني (القسم الثاني - مستحضرات مستثناة)"),
    Triple(row("PD-MED-00631", "Alizolam", "اليزولام", "2 mg", "Sigma", "سيجما"), "T3", "جدول ثالث (القسم الرابع - بنزوديازيبينات)"),
    Triple(row("PD-MED-14095", "Adapin", "ادابين", "400 mg", "Mina Pharm", "مينا فارم"), "T4", "مؤثرات نفسية وقيد المتابعة (قرار وزاري 172/2011)"),
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class LegalClassStripShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(name: String, arabic: Boolean, dark: Boolean, scale: Float) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                val tokens = ddTokens()
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(tokens.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        rows.forEach { (item, cls, ref) ->
                            CatalogResultCard(
                                item = item,
                                isArabicView = arabic,
                                showCategory = false,
                                first = false,
                                legalClass = cls,
                                legalRefRow = ref,
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun stripAr100Light() = frame("legal-strip-ar-100-light", true, false, 1.0f)

    @Test fun stripAr150Light() = frame("legal-strip-ar-150-light", true, false, 1.5f)

    @Test fun stripAr200Light() = frame("legal-strip-ar-200-light", true, false, 2.0f)

    @Test fun stripAr200Dark() = frame("legal-strip-ar-200-dark", true, true, 2.0f)

    @Test fun stripEn200Light() = frame("legal-strip-en-200-light", false, false, 2.0f)
}
