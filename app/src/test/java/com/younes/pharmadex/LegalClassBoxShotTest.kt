package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LegalClassStore
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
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
 * The legal classification box on the drug page, at 100, 150 and 200% text.
 *
 * The box sits directly under the hero card and above the four quick tools. This frame exists
 * because the strip's own 200% frame clipped a word: the same class of defect has to be looked at
 * on the page, not assumed from the component. The classification pack is seeded here with the one
 * row the fixture needs, so the frame shows what a phone with the pack draws.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class LegalClassBoxShotTest {

    @get:Rule val rule = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val alprazolam = PackageDetail(
        category = "drugs",
        rowNo = 630L,
        productId = "PD-MED-00630",
        tradeNameEn = "Alprax",
        tradeNameAr = "ألبراكس",
        nameStrengthEn = "1 mg",
        nameStrengthAr = "١ مجم",
        activeIngredientEn = "Alprazolam",
        activeIngredientAr = "ألبرازولام",
        priceEgp = 69.0,
        dosageFormShortEn = "Tablets",
        dosageFormShortAr = "أقراص",
        dosageFormStd = "Tablet",
        dosageFormStdAr = "قرص",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Hikma",
        manufacturerAr = "حكمة",
        registrationType = "Local",
        atcGroupEn = "Benzodiazepines",
        atcGroupAr = "البنزوديازيبينات",
    )

    /** The same product with no price row and no pack size, which is most of the catalogue. */
    private val unpriced = PackageDetail(
        category = "drugs",
        rowNo = 631L,
        productId = "PD-MED-00630",
        tradeNameEn = "Alprax",
        tradeNameAr = "ألبراكس",
        nameStrengthEn = "1 mg",
        nameStrengthAr = "١ مجم",
        activeIngredientEn = "Alprazolam",
        activeIngredientAr = "ألبرازولام",
        dosageFormShortEn = "Tablets",
        dosageFormShortAr = "أقراص",
        dosageFormStd = "Tablet",
        dosageFormStdAr = "قرص",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Hikma",
        manufacturerAr = "حكمة",
        registrationType = "Local",
    )

    /** The one row the frame needs, written the way the published pack carries it. */
    private fun seedPack() {
        val part = DeviceDb.Part.Classification
        File(ctx.filesDir, part.versionName).writeText("2026122201")
        File(ctx.filesDir, part.metaName).writeText(
            """{"version":2026122201,"bytes":7220,"db_bytes":102400,"sha256":"4f28b84c","built":"2026-12-22"}"""
        )
        val f = File(ctx.filesDir, part.dbName)
        f.delete()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            db.execSQL("CREATE TABLE classification (code TEXT PRIMARY KEY, cls TEXT NOT NULL, ref_row TEXT)")
            db.execSQL(
                "INSERT INTO classification VALUES ('PD-MED-00630','T3','جدول ثالث (القسم الرابع - بنزوديازيبينات)')"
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

    private fun frame(name: String, arabic: Boolean, dark: Boolean, scale: Float) =
        frameWith(name, alprazolam, arabic, dark, scale)

    private fun frameWith(name: String, product: PackageDetail, arabic: Boolean, dark: Boolean, scale: Float) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        DetailPreviewOverride = product
        seedPack()
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    DetailScreen(category = "drugs", rowNo = 630L, productId = "PD-MED-00630", arabic = arabic)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun boxAr100Light() = frame("legal-box-ar-100-light", true, false, 1.0f)

    @Test fun boxAr100Dark() = frame("legal-box-ar-100-dark", true, true, 1.0f)

    @Test fun boxAr150Light() = frame("legal-box-ar-150-light", true, false, 1.5f)

    @Test fun boxAr200Light() = frame("legal-box-ar-200-light", true, false, 2.0f)

    @Test fun boxAr200Dark() = frame("legal-box-ar-200-dark", true, true, 2.0f)

    @Test fun boxEn200Light() = frame("legal-box-en-200-light", false, false, 2.0f)

    @Test fun unpricedAr100Light() = frameWith("hero-unpriced-ar-100-light", unpriced, true, false, 1.0f)

    @Test fun unpricedAr200Dark() = frameWith("hero-unpriced-ar-200-dark", unpriced, true, true, 2.0f)
}
