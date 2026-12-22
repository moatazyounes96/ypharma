package com.younes.pharmadex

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
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.ui.screens2.DbSectionCard
import com.younes.pharmadex.ui.screens2.PartProgress
import com.younes.pharmadex.ui.screens2.PartStage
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
 * His collapsible pack bar, in the three states that decide it: folded away, forced open by a
 * running download, and forced open by an available update. A phone that has never downloaded
 * anything must still reach the packs, which is the folded state here - the toggle bar is the only
 * thing on the card and it is one tap.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class CollapsiblePacksShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(
        name: String,
        parts: Map<DeviceDb.Part, PartProgress>? = null,
        newer: DeviceDb.Meta? = null,
    ) {
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        DbSectionCard(
                            arabic = true,
                            tokens = ddTokens(),
                            previewNewer = newer,
                            previewParts = parts,
                            collapsiblePacks = true,
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun folded() = frame("packs-folded-ar")

    @Test fun openWhileDownloading() = frame(
        "packs-open-downloading-ar",
        parts = mapOf(DeviceDb.Part.Medicines to PartProgress(stage = PartStage.Active, done = 7_262_258L, total = 45_820_548L)),
    )

    @Test fun openWhenAnUpdateExists() = frame(
        "packs-open-update-ar",
        newer = DeviceDb.Meta(
            version = 2026122203,
            bytes = 45_820_548L,
            dbBytes = 229_707_776L,
            sha256 = "4f28b84c",
            built = "2026-12-22",
            raw = "{}",
        ),
    )
}
