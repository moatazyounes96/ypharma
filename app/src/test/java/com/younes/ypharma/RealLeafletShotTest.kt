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

    private fun fetchRows(): List<Pair<PackageDetail, List<Section>>> {
        val base = BuildConfig.SUPABASE_PRIMARY_URL.trimEnd('/')
        val cols = "category,row_no,trade_name_en,trade_name_ar," +
            "indications_en,indications_ar,contraindications_en,contraindications_ar," +
            "dosage_en,dosage_ar,warnings_en,warnings_ar,adverse_effects_en,adverse_effects_ar"
        val url = URL("$base/rest/v1/packages?select=$cols&category=eq.drugs&indications_ar=not.is.null&limit=400")
        val c = url.openConnection() as HttpURLConnection
        c.setRequestProperty("apikey", BuildConfig.SUPABASE_PRIMARY_ANON_KEY)
        c.setRequestProperty("Authorization", "Bearer ${BuildConfig.SUPABASE_PRIMARY_ANON_KEY}")
        c.connectTimeout = 30_000
        c.readTimeout = 30_000
        val body = c.inputStream.bufferedReader().readText()
        assertTrue("catalogue read failed: HTTP ${c.responseCode}", c.responseCode in 200..299)
        val json = Json { ignoreUnknownKeys = true }
        return json.parseToJsonElement(body).jsonArray.map { el ->
            val o = el.jsonObject
            val pkg = json.decodeFromString(PackageDetail.serializer(), o.toString())
            val sections = listOf(
                Section("indications", "دواعي الاستعمال", "Indications", pkg.indicationsAr, pkg.indicationsEn),
                Section("contraindications", "موانع الاستعمال", "Contraindications", pkg.contraindicationsAr, pkg.contraindicationsEn),
                Section("dosage", "الجرعة وطريقة الاستعمال", "Dosage & Administration", pkg.dosageAr, pkg.dosageEn),
                Section("warnings", "التحذيرات والاحتياطات", "Warnings & Precautions", pkg.warningsAr, pkg.warningsEn),
                Section("adverse_effects", "الآثار الجانبية", "Adverse Effects", pkg.adverseEffectsAr, pkg.adverseEffectsEn),
            )
            pkg to sections
        }
    }

    private fun worst(arabic: Boolean): Triple<PackageDetail, Section, Int> {
        var best: Triple<PackageDetail, Section, Int>? = null
        for ((pkg, sections) in fetchRows()) {
            for (s in sections) {
                val text = if (arabic) s.ar else s.en
                if (text.isNullOrBlank()) continue
                // The row that proves the fix is the one carrying the most numbered items, not merely
                // the most lines: an unnumbered leaflet was never the defect.
                val n = leafletSourceLines(text).count { leafletMarker(it) != null }
                if (best == null || n > best!!.third) best = Triple(pkg, s, n)
            }
        }
        assertTrue("no numbered leaflet section found in the sample", best != null && best!!.third > 0)
        return best!!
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
