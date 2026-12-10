package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.leafletMarker
import com.younes.ypharma.ui.screens2.leafletSourceLines
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.net.HttpURLConnection
import java.net.URL

/**
 * Proves the numbered-item fix on a real catalogue row rather than a fixture: it reads the live
 * packages table, picks the leaflet section that carries the most numbered items in the whole sample,
 * and renders that section open in Arabic and in English.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class RealLeafletShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }

    private data class Section(val key: String, val arLabel: String, val enLabel: String, val ar: String?, val en: String?)

    private fun get(path: String): String {
        val base = BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/')
        val c = URL("$base/rest/v1/$path").openConnection() as HttpURLConnection
        c.setRequestProperty("apikey", BuildConfig.SUPABASE_PRIMARY_ANON_KEY)
        c.setRequestProperty("Authorization", "Bearer ${BuildConfig.SUPABASE_PRIMARY_ANON_KEY}")
        c.connectTimeout = 30_000
        c.readTimeout = 60_000
        val body = c.inputStream.bufferedReader().readText()
        assertTrue("catalogue read failed: HTTP ${c.responseCode}", c.responseCode in 200..299)
        return body
    }

    private val json = Json { ignoreUnknownKeys = true }

    /** The row and section in the live catalogue that carries the most numbered items. */
    private fun worst(arabic: Boolean): Triple<PackageDetail, Section, Int> {
        val col = if (arabic) "indications_ar" else "indications_en"
        val body = get("packages?select=row_no,trade_name_en,$col&category=eq.drugs&$col=not.is.null&limit=800")
        var bestRow = -1L
        var bestN = 0
        for (el in json.parseToJsonElement(body).jsonArray) {
            val o = el.jsonObject
            val text = o[col]?.jsonPrimitive?.contentOrNull ?: continue
            val n = leafletSourceLines(text).count { leafletMarker(it) != null }
            if (n > bestN) {
                bestN = n
                bestRow = o["row_no"]?.jsonPrimitive?.content?.toLongOrNull() ?: -1L
            }
        }
        assertTrue("no numbered indications row in the sample", bestRow > 0 && bestN > 0)
        val full = get("packages?select=*&row_no=eq.$bestRow&limit=1")
        val rowObj = json.parseToJsonElement(full).jsonArray.first().jsonObject
        val pkg = json.decodeFromString(PackageDetail.serializer(), rowObj.toString())
        val section = Section("indications", "دواعي الاستعمال", "Indications", pkg.indicationsAr, pkg.indicationsEn)
        return Triple(pkg, section, bestN)
    }

    private fun shot(name: String, arabic: Boolean) {
        val (pkg, section, n) = worst(arabic)
        println("REAL-LEAFLET row_no=${pkg.rowNo} name=${pkg.tradeNameEn} section=${section.key} items=$n")
        DetailPreviewOverride = pkg
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                DetailScreen(category = "drugs", rowNo = pkg.rowNo, arabic = arabic)
            }
        }
        rule.onNodeWithText(if (arabic) section.arLabel else section.enLabel).performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("real-$name.png")
    }

    @Test fun worstSectionAr() = shot("leaflet-worst-ar", arabic = true)
    @Test fun worstSectionEn() = shot("leaflet-worst-en", arabic = false)
}
