package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.screens2.CatalogFilterSheetBody
import com.younes.pharmadex.ui.screens2.CatalogFilterState
import com.younes.pharmadex.ui.screens2.applyCatalogFilters
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.screens2.facetsOf
import com.younes.pharmadex.ui.screens2.hiddenMakeupCount
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The makeup switch in the filters sheet, drawn from seeded rows.
 *
 * The device is the judge of a screen, but the device could not be started on 29 Dec 2026, and the
 * question was narrow: after the pack's bucket reached the result rows, does the sheet show the
 * «الأقسام» section with the switch and the number of rows it is holding back? This draws the same
 * composable the sheet draws, with twelve makeup rows among the results, and asserts the number the
 * section prints is exactly the number seeded. The frames are the picture; the assertion is what
 * makes a wrong count fail the render job instead of shipping quietly.
 */
private fun row(
    id: String,
    nameEn: String,
    nameAr: String,
    bucket: String?,
    strength: String? = null,
    form: String = "Cream",
    formAr: String = "كريم",
) = SearchIdxRow(
    category = if (bucket == null) "drugs" else "cosmetics",
    rowNo = id.hashCode().toLong(),
    productId = id,
    tradeNameEn = nameEn,
    tradeNameAr = nameAr,
    sEn = strength,
    sAr = strength,
    price = "120.00",
    shortFormEn = form,
    shortFormAr = formAr,
    companyEn = "Aspta",
    companyAr = "أسبتا",
    bucket = bucket,
)

private val makeupRows = listOf(
    row("MK-1", "Ecrinal strengthening black mascara", "اكرينال ماسكارا سوداء مقوية", "makeup"),
    row("MK-2", "Ecrinal fortifying black mascara serum", "اكرينال سيروم ماسكارا سوداء", "makeup"),
    row("MK-3", "Medavita B-Refibre Maschera Restitutiva", "ميدافيتا قناع مرمم", "makeup"),
    row("MK-4", "Elgon Ritualiss Maschera Super Correttiva", "الجون قناع مصحح", "makeup"),
    row("MK-5", "Flormar Perfect Coverage Foundation", "فلورمار كريم أساس", "makeup"),
    row("MK-6", "Flormar Loose Powder", "فلورمار بودرة حرة", "makeup"),
    row("MK-7", "Bourjois Rouge Edition Lipstick", "بورجوا أحمر شفاه", "makeup"),
    row("MK-8", "Maybelline Lash Sensational Mascara", "ميبيلين ماسكارا", "makeup"),
    row("MK-9", "Essence Kajal Pencil", "ايسنس قلم كحل", "makeup"),
    row("MK-10", "Catrice Liquid Eyeliner", "كاتريس ايلاينر سائل", "makeup"),
    row("MK-11", "Golden Rose Nail Enamel", "جولدن روز طلاء أظافر", "makeup"),
    row("MK-12", "Deborah Milano Blush", "ديبورا ميلانو بلاشر", "makeup"),
)

private val careRows = (1..20).map { i ->
    row("CR-$i", "Cetaphil gentle cleanser $i", "سيتافيل غسول لطيف $i", "care", "250 ml", "Wash", "غسول")
}

private val medicineRows = (1..5).map { i ->
    row("MD-$i", "Augmentin $i", "اوجمنتين $i", null, "1 gm", "Tablets", "أقراص")
}

private val seeded = makeupRows + careRows + medicineRows

/** The query the device was searched with: a misspelling, so no makeup row matches by name. */
private const val QUERY = "mascarra"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1600dp-port-mdpi-keyshidden-nonav")
class MakeupFilterSheetShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(name: String, arabic: Boolean, showMakeup: Boolean) {
        val state = CatalogFilterState(showMakeup = showMakeup)
        val hidden = hiddenMakeupCount(seeded, state, QUERY)
        val visible = applyCatalogFilters(seeded, state, arabic, QUERY)
        // The seeded truth: twelve makeup rows, none of them named by the query.
        assertEquals(if (showMakeup) 0 else makeupRows.size, hidden)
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
                    ) {
                        CatalogFilterSheetBody(
                            tokens = tokens,
                            arabic = arabic,
                            facets = facetsOf(visible, arabic),
                            state = state,
                            resultCount = visible.size,
                            onDismiss = {},
                            onChange = {},
                            hiddenMakeup = hidden,
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun sheetArHiding() = frame("makeup-sheet-ar-hidden", true, false)

    @Test fun sheetEnHiding() = frame("makeup-sheet-en-hidden", false, false)

    @Test fun sheetArShown() = frame("makeup-sheet-ar-shown", true, true)

    @Test fun sheetEnShown() = frame("makeup-sheet-en-shown", false, true)
}
