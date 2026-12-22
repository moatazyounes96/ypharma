package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.younes.pharmadex.ui.screens2.CatalogSortMode
import com.younes.pharmadex.ui.screens2.DbSectionCard
import com.younes.pharmadex.ui.screens2.SearchFilterStrip
import com.younes.pharmadex.ui.screens2.UpdateSectionCard
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The database block and the filter chips at the three text sizes he reads in, in both themes.
 *
 * The crawl frames were all at the default size: the 200% breakage was found on his phone, not in
 * the pictures. These exist so the block he asked to be more compact, and the chip row that was
 * being cut at the screen edge, are looked at at 100, 150 and 200% before anything ships.
 *
 * The window is tall (2000dp) on purpose: at 200% the card is longer than a phone screen, and a
 * frame that ends mid-card cannot show whether the block as a whole reads as compact.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2000dp-port-mdpi-keyshidden-nonav")
class UpdatesScaleShotTest {

    @get:Rule val rule = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val installedMeta = DeviceDb.Meta(
        version = 2026121401,
        bytes = 32_485_532,
        dbBytes = 216_694_784,
        sha256 = "d1e9a3fa",
        built = "2026-12-14",
        products = 97_638,
        pairs = 392_732,
        doseRules = 281,
    )

    private val changingMeta = DeviceDb.Meta(
        version = 2026121401,
        bytes = 1_381_296,
        dbBytes = 25_305_088,
        sha256 = "d2aaff8d",
        built = "2026-12-14",
        products = 0,
        pairs = 116_244,
        doseRules = 281,
    )

    private val leafletMeta = DeviceDb.Meta(
        version = 2026121401,
        bytes = 336_972_324,
        dbBytes = 333_295_616,
        sha256 = "9c660d54",
        built = "2026-12-14",
        products = 71_229,
        pairs = 0,
        doseRules = 0,
    )

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
        for (part in DeviceDb.Part.values()) {
            File(ctx.filesDir, part.versionName).delete()
            File(ctx.filesDir, part.metaName).delete()
            File(ctx.filesDir, part.dbName).delete()
        }
        DeviceDb.close()
    }

    private fun jsonOf(m: DeviceDb.Meta): String =
        """{"version":${m.version},"bytes":${m.bytes},"db_bytes":${m.dbBytes},"sha256":"${m.sha256}","built":"${m.built}","products":${m.products},"pairs":${m.pairs},"dose_rules":${m.doseRules}}"""

    private fun seedInstalled() {
        val parts = listOf(
            DeviceDb.Part.Static to installedMeta,
            DeviceDb.Part.Changing to changingMeta,
            DeviceDb.Part.Leaflet to leafletMeta,
        )
        for ((part, m) in parts) {
            File(ctx.filesDir, part.versionName).writeText(m.version.toString())
            File(ctx.filesDir, part.metaName).writeText(jsonOf(m))
            val f = File(ctx.filesDir, part.dbName)
            f.delete()
            android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
                db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
                db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            }
        }
    }

    private fun frame(
        name: String,
        arabic: Boolean,
        dark: Boolean,
        scale: Float,
        content: @Composable () -> Unit,
    ) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    content()
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    /** The block that sits in Settings and on the updates page. */
    private fun dbBlock(name: String, ar: Boolean, dark: Boolean, scale: Float) = frame(name, ar, dark, scale) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            DbSectionCard(arabic = ar, tokens = ddTokens())
        }
    }

    /** The Settings card: the three versions and the update line above the database block. */
    private fun settingsBlock(name: String, ar: Boolean, dark: Boolean, scale: Float) = frame(name, ar, dark, scale) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            UpdateSectionCard(arabic = ar, tokens = ddTokens(), onOpenUpdates = {})
        }
    }

    /** The form chips as the search page draws them, at the edge of a 390dp screen. */
    private fun chips(name: String, ar: Boolean, dark: Boolean, scale: Float) = frame(name, ar, dark, scale) {
        val tokens = ddTokens()
        Column(Modifier.fillMaxWidth().background(tokens.canvas)) {
            SearchFilterStrip(
                tokens = tokens,
                arabic = ar,
                selectedDosageForm = "all",
                onSelectDosageForm = {},
                sortMode = CatalogSortMode.MATCH,
                onCycleSort = {},
            )
        }
    }

    // ---- the database block: 100 / 150 / 200%, both themes, both languages

    @Test fun dbBlockArabic100Light() { seedInstalled(); dbBlock("scale-dbblock-ar-100-light", true, false, 1.0f) }

    @Test fun dbBlockArabic150Light() { seedInstalled(); dbBlock("scale-dbblock-ar-150-light", true, false, 1.5f) }

    @Test fun dbBlockArabic200Light() { seedInstalled(); dbBlock("scale-dbblock-ar-200-light", true, false, 2.0f) }

    @Test fun dbBlockArabic100Dark() { seedInstalled(); dbBlock("scale-dbblock-ar-100-dark", true, true, 1.0f) }

    @Test fun dbBlockArabic150Dark() { seedInstalled(); dbBlock("scale-dbblock-ar-150-dark", true, true, 1.5f) }

    @Test fun dbBlockArabic200Dark() { seedInstalled(); dbBlock("scale-dbblock-ar-200-dark", true, true, 2.0f) }

    @Test fun dbBlockEnglish100Light() { seedInstalled(); dbBlock("scale-dbblock-en-100-light", false, false, 1.0f) }

    @Test fun dbBlockEnglish200Light() { seedInstalled(); dbBlock("scale-dbblock-en-200-light", false, false, 2.0f) }

    @Test fun dbBlockEnglish100Dark() { seedInstalled(); dbBlock("scale-dbblock-en-100-dark", false, true, 1.0f) }

    @Test fun dbBlockEnglish200Dark() { seedInstalled(); dbBlock("scale-dbblock-en-200-dark", false, true, 2.0f) }

    // ---- the Settings card around it

    @Test fun settingsArabic100Light() { seedInstalled(); settingsBlock("scale-settings-ar-100-light", true, false, 1.0f) }

    @Test fun settingsArabic200Light() { seedInstalled(); settingsBlock("scale-settings-ar-200-light", true, false, 2.0f) }

    @Test fun settingsArabic100Dark() { seedInstalled(); settingsBlock("scale-settings-ar-100-dark", true, true, 1.0f) }

    @Test fun settingsArabic200Dark() { seedInstalled(); settingsBlock("scale-settings-ar-200-dark", true, true, 2.0f) }

    @Test fun settingsEnglish100Light() { seedInstalled(); settingsBlock("scale-settings-en-100-light", false, false, 1.0f) }

    @Test fun settingsEnglish200Light() { seedInstalled(); settingsBlock("scale-settings-en-200-light", false, false, 2.0f) }

    @Test fun settingsEnglish100Dark() { seedInstalled(); settingsBlock("scale-settings-en-100-dark", false, true, 1.0f) }

    @Test fun settingsEnglish200Dark() { seedInstalled(); settingsBlock("scale-settings-en-200-dark", false, true, 2.0f) }

    // ---- the filter chips at the screen edge

    @Test fun chipsArabic100Light() { chips("scale-chips-ar-100-light", true, false, 1.0f) }

    @Test fun chipsArabic200Light() { chips("scale-chips-ar-200-light", true, false, 2.0f) }

    @Test fun chipsArabic200Dark() { chips("scale-chips-ar-200-dark", true, true, 2.0f) }

    @Test fun chipsEnglish100Light() { chips("scale-chips-en-100-light", false, false, 1.0f) }

    @Test fun chipsEnglish200Light() { chips("scale-chips-en-200-light", false, false, 2.0f) }

    @Test fun chipsEnglish200Dark() { chips("scale-chips-en-200-dark", false, true, 2.0f) }
}
