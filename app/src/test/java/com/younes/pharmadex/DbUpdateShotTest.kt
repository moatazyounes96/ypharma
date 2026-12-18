package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.ui.screens2.DbSectionCard
import com.younes.pharmadex.ui.screens2.DbStage
import com.younes.pharmadex.ui.screens2.PartProgress
import com.younes.pharmadex.ui.screens2.PartStage
import com.younes.pharmadex.ui.screens2.UpdateSectionCard
import com.younes.pharmadex.ui.screens2.SearchScreen
import com.younes.pharmadex.ui.screens2.DbUpdateBar
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.components.PdHeader
import com.younes.pharmadex.ui.theme.HeaderStatusBar
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.statusBarWantsDarkIcons
import com.younes.pharmadex.ui.theme.PdSpace
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Every state the database download can be in, and the database card, as pictures.
 *
 * These exist because the states are the thing he reviews, and four of the five are unreachable
 * without either 59.5 MiB of download or a broken network. Drawing them from plain values is the
 * only way to look at them: a state nobody has seen is a state nobody has checked.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h900dp-port-mdpi-keyshidden-nonav")
class DbUpdateShotTest {

    @get:Rule val rule = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val installedMeta = DeviceDb.Meta(
        version = 2026121401,
        bytes = 62_350_602,
        dbBytes = 216_694_784,
        sha256 = "d1e9a3fa",
        built = "2026-12-14",
        products = 81_191,
        pairs = 116_244,
        doseRules = 281,
    )

    private val newerMeta = DeviceDb.Meta(
        version = 2026121501,
        bytes = 63_100_000,
        dbBytes = 219_000_000,
        sha256 = "aa11",
        built = "2026-12-15",
        products = 81_240,
        pairs = 116_300,
        doseRules = 283,
    )

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
        for (part in DeviceDb.Part.values()) {
            File(ctx.filesDir, part.versionName).delete()
            File(ctx.filesDir, part.metaName).delete()
            // The file too: presence is the database now, so a leaked one would make the next test
            // believe the phone already holds it.
            File(ctx.filesDir, part.dbName).delete()
        }
        DeviceDb.close()
    }

    /** What the phone holds after a successful download: the version, and the file it came from. */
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
        bytes = 316_132_832,
        dbBytes = 333_295_616,
        sha256 = "9c660d54",
        built = "2026-12-14",
        products = 71_229,
        pairs = 0,
        doseRules = 0,
    )

    private fun jsonOf(m: DeviceDb.Meta): String =
        """{"version":${m.version},"bytes":${m.bytes},"db_bytes":${m.dbBytes},"sha256":"${m.sha256}","built":"${m.built}","products":${m.products},"pairs":${m.pairs},"dose_rules":${m.doseRules}}"""

    /** The phone as it is after a first run: all three files, each with its own version file. */
    private fun seedInstalled(
        static: DeviceDb.Meta = installedMeta,
        changing: DeviceDb.Meta = changingMeta,
        leaflet: DeviceDb.Meta = leafletMeta,
    ) {
        val parts = listOf(
            DeviceDb.Part.Static to static,
            DeviceDb.Part.Changing to changing,
            DeviceDb.Part.Leaflet to leaflet,
        )
        for ((part, m) in parts) {
            File(ctx.filesDir, part.versionName).writeText(m.version.toString())
            File(ctx.filesDir, part.metaName).writeText(jsonOf(m))
            // The file itself, because what the phone holds is the file: the card reads its presence
            // from the database, not from the little version file beside it.
            installedFile(part)
        }
    }

    /** A real, tiny database of ours, so "installed" means a file search could open. */
    private fun installedFile(part: DeviceDb.Part) {
        val f = File(ctx.filesDir, part.dbName)
        f.delete()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
        }
    }

    private fun shoot(name: String, arabic: Boolean, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    content()
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    /** The bar on the search header, where it actually sits. */
    private fun bar(
        name: String,
        stage: DbStage,
        arabic: Boolean,
        dark: Boolean = false,
        done: Long = 0L,
        total: Long = 21_359_584L,
        part: DeviceDb.Part? = DeviceDb.Part.Static,
        partIndex: Int = 1,
        partCount: Int = 3,
    ) {
        shoot(name, arabic, dark) {
            val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (dark) theme.bgSurface else PdColor.NavyFill)
                    .padding(horizontal = PdSpace.ScreenPadding, vertical = 10.dp)
            ) {
                DbUpdateBar(
                    stage = stage,
                    meta = installedMeta,
                    done = done,
                    total = total,
                    arabic = arabic,
                    part = part,
                    partIndex = partIndex,
                    partCount = partCount,
                )
            }
        }
    }

    private fun card(
        name: String,
        arabic: Boolean,
        dark: Boolean,
        newer: DeviceDb.Meta? = null,
        parts: Map<DeviceDb.Part, PartProgress>? = null,
    ) {
        shoot(name, arabic, dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                DbSectionCard(arabic = arabic, tokens = ddTokens(), previewNewer = newer, previewParts = parts)
            }
        }
    }

    // ---- the bar

    @Test fun barIdleDrawsNothingArabic() = bar("db-bar-idle-ar", DbStage.Idle, arabic = true, part = null, partCount = 0)

    @Test fun barOffersOnMobileDataArabic() = bar("db-bar-offer-ar", DbStage.Available, arabic = true, total = 338_873_712L, part = null, partCount = 0)

    @Test fun barOffersOnMobileDataEnglish() = bar("db-bar-offer-en", DbStage.Available, arabic = false, total = 338_873_712L, part = null, partCount = 0)

    @Test fun barDownloadingArabic() =
        bar("db-bar-downloading-ar", DbStage.Downloading, arabic = true, done = 7_262_258L)

    @Test fun barDownloadingEnglish() =
        bar("db-bar-downloading-en", DbStage.Downloading, arabic = false, done = 7_262_258L)

    @Test fun barFailedArabic() = bar("db-bar-failed-ar", DbStage.Failed, arabic = true)

    @Test fun barFailedEnglish() = bar("db-bar-failed-en", DbStage.Failed, arabic = false)

    @Test fun barNoSpaceArabic() = bar("db-bar-nospace-ar", DbStage.NoSpace, arabic = true)

    @Test fun barReadyArabic() = bar("db-bar-ready-ar", DbStage.Ready, arabic = true)

    @Test fun barOfferDarkArabic() = bar("db-bar-offer-dark-ar", DbStage.Available, arabic = true, dark = true, total = 338_873_712L, part = null, partCount = 0)

    @Test fun barDownloadingDarkEnglish() =
        bar("db-bar-downloading-dark-en", DbStage.Downloading, arabic = false, dark = true, done = 41_000_000L)

    // ---- the card

    @Test fun cardInstalledArabicLight() {
        seedInstalled()
        card("db-card-installed-ar-light", arabic = true, dark = false)
    }

    @Test fun cardInstalledArabicDark() {
        seedInstalled()
        card("db-card-installed-ar-dark", arabic = true, dark = true)
    }

    // ---- the search screen with no database at all
    //
    // The seed left the APK on 14 Dec, so this is what a fresh install sees the moment it searches:
    // no rows, and a card that says the database is not on the phone yet instead of "no results".

    @Test fun searchWithoutDatabaseArabic() =
        shoot("db-search-nodb-ar", arabic = true, dark = false) {
            SearchScreen(arabic = true, initialQuery = "panadol")
        }

    @Test fun searchWithoutDatabaseEnglish() =
        shoot("db-search-nodb-en", arabic = false, dark = false) {
            SearchScreen(arabic = false, initialQuery = "panadol")
        }

    @Test fun cardInstalledEnglishLight() {
        seedInstalled()
        card("db-card-installed-en-light", arabic = false, dark = false)
    }

    /** The first thing a new user sees: no database on the phone yet. */
    @Test fun cardEmptyArabicLight() = card("db-card-empty-ar-light", arabic = true, dark = false)

    @Test fun cardEmptyEnglishLight() = card("db-card-empty-en-light", arabic = false, dark = false)

    @Test fun cardOfferArabicLight() {
        seedInstalled()
        card("db-card-offer-ar-light", arabic = true, dark = false, newer = newerMeta)
    }

    // ---- the rows: one transferring, one stopped (15 Dec)

    /** Static halfway through, the other two queued behind it. */
    @Test fun cardRowMidDownloadArabic() {
        seedInstalled()
        card(
            "db-card-row-mid-ar", arabic = true, dark = false, newer = newerMeta,
            parts = mapOf(
                DeviceDb.Part.Static to PartProgress(PartStage.Active, done = 21_000_000L, total = newerMeta.bytes),
                DeviceDb.Part.Changing to PartProgress(PartStage.Waiting),
                DeviceDb.Part.Leaflet to PartProgress(PartStage.Waiting),
            ),
        )
    }

    @Test fun cardRowMidDownloadEnglish() {
        seedInstalled()
        card(
            "db-card-row-mid-en", arabic = false, dark = false, newer = newerMeta,
            parts = mapOf(
                DeviceDb.Part.Static to PartProgress(PartStage.Active, done = 21_000_000L, total = newerMeta.bytes),
                DeviceDb.Part.Changing to PartProgress(PartStage.Waiting),
                DeviceDb.Part.Leaflet to PartProgress(PartStage.Waiting),
            ),
        )
    }

    /** The same row after the stop: no progress, the size still quoted, a download offered again. */
    @Test fun cardRowStoppedArabic() {
        seedInstalled()
        card(
            "db-card-row-stopped-ar", arabic = true, dark = false, newer = newerMeta,
            parts = mapOf(
                DeviceDb.Part.Static to PartProgress(PartStage.Stopped),
                DeviceDb.Part.Changing to PartProgress(PartStage.Waiting),
                DeviceDb.Part.Leaflet to PartProgress(PartStage.Waiting),
            ),
        )
    }

    @Test fun cardRowStoppedEnglish() {
        seedInstalled()
        card(
            "db-card-row-stopped-en", arabic = false, dark = false, newer = newerMeta,
            parts = mapOf(
                DeviceDb.Part.Static to PartProgress(PartStage.Stopped),
                DeviceDb.Part.Changing to PartProgress(PartStage.Waiting),
                DeviceDb.Part.Leaflet to PartProgress(PartStage.Waiting),
            ),
        )
    }

    // ---- the Settings block: the three versions where he asked for them

    private fun settingsBlock(name: String, arabic: Boolean, dark: Boolean) {
        shoot(name, arabic, dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                UpdateSectionCard(arabic = arabic, tokens = ddTokens(), onOpenUpdates = {})
            }
        }
    }

    @Test fun settingsShowsThreeVersionsArabic() {
        seedInstalled()
        settingsBlock("settings-db-versions-ar", arabic = true, dark = false)
    }

    @Test fun settingsShowsThreeVersionsEnglish() {
        seedInstalled()
        settingsBlock("settings-db-versions-en", arabic = false, dark = false)
    }

    // ---- the status bar taking the header's colour

    /**
     * The system bar is drawn by the platform, so a Robolectric capture of the app cannot include it.
     * What is drawn here is the app's own decision: the colour it reports for the bar, and the icon
     * tint it computes from that colour, painted in a band of the real status-bar height above the
     * real header. The band's fill is `HeaderStatusBar.current`, not a value copied by hand.
     */
    private fun statusBarFrame(
        name: String,
        arabic: Boolean,
        dark: Boolean,
        header: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        shoot(name, arabic, dark) {
            val palette = LocalAppTheme.current
            val bar = HeaderStatusBar.current ?: palette.bgPage
            val ink = if (statusBarWantsDarkIcons(bar)) Color(0xFF1A1A1A) else Color.White
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().height(24.dp).background(bar).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("12:30", color = ink, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Text("▮▮▮  87%", color = ink, fontSize = 10.sp)
                }
                header()
            }
        }
    }

    @Test fun statusBarOnNavyHeaderArabic() = statusBarFrame("status-bar-navy-ar", arabic = true, dark = false) {
        PdHeader(home = true) {
            Text("pharmadex", color = Color.White, fontSize = 20.sp)
            Text("ابحث عن دواء", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
    }

    @Test fun statusBarOnNavyHeaderEnglish() = statusBarFrame("status-bar-navy-en", arabic = false, dark = false) {
        PdHeader(home = true) {
            Text("pharmadex", color = Color.White, fontSize = 20.sp)
            Text("Search a medicine", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
    }

    /** A light header in the dark theme: the case where the theme's flag and the bar disagree. */
    @Test fun statusBarOnLightHeaderDarkThemeEnglish() = statusBarFrame("status-bar-light-dark-en", arabic = false, dark = true) {
        HeaderStatusBarColor(Color(0xFFF4F6F9))
        Column(Modifier.fillMaxWidth().background(Color(0xFFF4F6F9)).padding(20.dp)) {
            Text("Updates", color = Color(0xFF141926), fontSize = 18.sp)
        }
    }

    /** No header: the bar takes the page background, so there is no strip of another colour. */
    @Test fun statusBarWithoutHeaderArabic() = statusBarFrame("status-bar-headerless-ar", arabic = true, dark = false) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("التحديثات", color = PdColor.Navy, fontSize = 18.sp)
        }
    }
}
