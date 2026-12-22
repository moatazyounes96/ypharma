package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LegalClassStore
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.CatalogResultsList
import com.younes.pharmadex.ui.screens2.CatalogSortMode
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * His six changes of 22 Dec 2026, each one framed:
 *
 * 1. the price drawn like his sketch - the integer, and beside it one small two-line block with the
 *    decimals over the currency;
 * 2. the 3D dosage-form image in the hero's dosage-form tile, the same asset the search card draws;
 * 3. each ingredient's strength beside its own name on one line;
 * 4. the leaflet's sections closed when the tab opens;
 * 5. the price in one language, following the screen (Arabic here, English in the other frame);
 * 6. search results grouped with human and biological first, cosmetics below.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class HisChangesShotTest {

    @get:Rule val rule = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    /** One ingredient, one strength: the case his screenshot showed the chip floating above the name. */
    private val tramadol = PackageDetail(
        category = "drugs",
        rowNo = 74116L,
        productId = "PD-MED-19473",
        tradeNameEn = "Tramadol",
        tradeNameAr = "ترامادول",
        nameStrengthEn = "50 mg",
        nameStrengthAr = "50 مجم",
        activeIngredientEn = "Tramadol",
        activeIngredientAr = "ترامادول",
        priceEgp = 22.0,
        dosageFormShortEn = "Capsules",
        dosageFormShortAr = "كبسولات",
        dosageFormStd = "Capsule",
        dosageFormStdAr = "كبسولة",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Al Amriya",
        manufacturerAr = "العامرية",
        registrationType = "Local",
    )

    private fun seedPack() {
        val part = DeviceDb.Part.Classification
        File(ctx.filesDir, part.versionName).writeText("2026122203")
        File(ctx.filesDir, part.metaName).writeText(
            """{"version":2026122203,"bytes":7220,"db_bytes":102400,"sha256":"4f28b84c","built":"2026-12-22"}"""
        )
        val f = File(ctx.filesDir, part.dbName)
        f.delete()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            db.execSQL("CREATE TABLE classification (code TEXT PRIMARY KEY, cls TEXT NOT NULL, ref_row TEXT)")
            db.execSQL(
                "INSERT INTO classification VALUES ('PD-MED-19473','T1','جدول أول (قانون 182/1960 - القسم الثاني)')"
            )
        }
        LegalClassStore.invalidate()
    }

    @After
    fun tearDown() {
        DetailPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        for (part in DeviceDb.Part.values()) {
            File(ctx.filesDir, part.versionName).delete()
            File(ctx.filesDir, part.metaName).delete()
            File(ctx.filesDir, part.dbName).delete()
        }
        LegalClassStore.invalidate()
        DeviceDb.close()
    }

    private fun detail(name: String, arabic: Boolean, openLeaflet: Boolean = false, scale: Float = 1.0f) {
        AppThemeState.mode = ThemeMode.LIGHT
        DetailPreviewOverride = tramadol
        seedPack()
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    DetailScreen(category = "drugs", rowNo = 74116L, productId = "PD-MED-19473", arabic = arabic)
                }
            }
        }
        rule.settleForShot()
        if (openLeaflet) {
            // The leaflet tab carries the section count, so the match is a substring of the label.
            runCatching {
                rule.onNodeWithText(
                    if (arabic) "النشرة الدوائية" else "Leaflet",
                    substring = true,
                ).performClick()
            }
            rule.settleForShot()
        }
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun priceAr() = detail("his-price-ar-100-light", arabic = true)

    @Test fun priceEn() = detail("his-price-en-100-light", arabic = false)

    /** The same lockup at 200%, where the proportions are what he is judging. */
    @Test fun priceAr200() = detail("his-price-ar-200-light", arabic = true, scale = 2.0f)

    @Test fun priceEn200() = detail("his-price-en-200-light", arabic = false, scale = 2.0f)

    @Test fun leafletClosed() = detail("his-leaflet-closed-ar-100-light", arabic = true, openLeaflet = true)

    /** One query, four departments: two medicines, one biological, one cosmetic. */
    private fun searchFrame() {
        AppThemeState.mode = ThemeMode.LIGHT
        val rows = listOf(
            SearchIdxRow(category = "drugs", rowNo = 1, productId = "PD-MED-00001", tradeNameEn = "Tramadol", tradeNameAr = "ترامادول", price = "22", shortFormEn = "Capsules", ingredientEn = "Tramadol"),
            SearchIdxRow(category = "cosmetics", rowNo = 2, productId = "PD-COS-00002", tradeNameEn = "Tramadol cream", tradeNameAr = "كريم ترامادول", price = "80", shortFormEn = "Cream"),
            SearchIdxRow(category = "biological", rowNo = 3, productId = "PD-MED-00003", tradeNameEn = "Tramadol vaccine", tradeNameAr = "لقاح ترامادول", price = "150", shortFormEn = "Injection"),
            SearchIdxRow(category = "drugs", rowNo = 4, productId = "PD-MED-00004", tradeNameEn = "Tramadol SR", tradeNameAr = "ترامادول ممتد", price = "35", shortFormEn = "Tablets", ingredientEn = "Tramadol"),
            SearchIdxRow(category = "supplements", rowNo = 5, productId = "PD-SUP-00005", tradeNameEn = "Tramadol support", tradeNameAr = "مكمل ترامادول", price = "60", shortFormEn = "Capsules"),
        )
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, 1.0f),
                ) {
                    val tokens = ddTokens()
                    Box(Modifier.fillMaxSize().background(tokens.recessed)) {
                        CatalogResultsList(
                            rows = rows,
                            sortMode = CatalogSortMode.MATCH,
                            selectedCategory = "drugs",
                            arabic = true,
                            tokens = tokens,
                            onItemClick = {},
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("his-search-groups-ar.png")
    }

    @Test fun searchGroups() = searchFrame()
}
