package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.younes.ypharma.data.DeviceDb
import com.younes.ypharma.ui.screens2.DbSectionCard
import com.younes.ypharma.ui.screens2.DbStage
import com.younes.ypharma.ui.screens2.DbUpdateBar
import com.younes.ypharma.ui.screens2.ddTokens
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpharmaTheme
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
        File(ctx.filesDir, "catalogue-static.v1.version").delete()
        File(ctx.filesDir, "catalogue-static.v1.meta").delete()
        DeviceDb.close()
    }

    /** What the phone holds after a successful download: the version, and the file it came from. */
    private fun seedInstalled(meta: DeviceDb.Meta = installedMeta) {
        File(ctx.filesDir, "catalogue.v1.version").writeText(meta.version.toString())
        File(ctx.filesDir, "catalogue.v1.meta").writeText(
            """{"version":${meta.version},"bytes":${meta.bytes},"db_bytes":${meta.dbBytes},"sha256":"${meta.sha256}","built":"${meta.built}","products":${meta.products},"pairs":${meta.pairs},"dose_rules":${meta.doseRules},"leaflet":false}"""
        )
    }

    private fun shoot(name: String, arabic: Boolean, dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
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
            val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (dark) theme.bgSurface else YpColor.NavyFill)
                    .padding(horizontal = YpSpace.ScreenPadding, vertical = 10.dp)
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

    private fun card(name: String, arabic: Boolean, dark: Boolean, newer: DeviceDb.Meta? = null) {
        shoot(name, arabic, dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                DbSectionCard(arabic = arabic, tokens = ddTokens(), previewNewer = newer)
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
}
