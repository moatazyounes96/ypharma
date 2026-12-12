package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DetailSectionItem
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

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }

    private data class Section(val key: String, val arLabel: String, val enLabel: String, val ar: String?, val en: String?)

    /**
     * The catalogue answer this class renders, read from a recording checked into the test resources.
     *
     * It used to fetch live, and on 11 Dec 2026 that turned the suite red twice (java.io.IOException
     * at the read, run 48773765033) for no reason to do with the app: a suite that goes red because
     * the internet was slow trains everyone to ignore red. The recording is the exact payload the
     * live query returned on that day; the live fetch is the opt-in test at the bottom of this file.
     */
    private fun payload(path: String): String {
        if (System.getenv("YP_LIVE_CATALOGUE") == "1") return get(path)
        val file = when {
            path.startsWith("packages?select=*") -> "leaflet-sample-packages.json"
            path.startsWith("packages?select=indications_ar") -> "leaflet-sample-tags.json"
            else -> error("no recording for $path - record it and add it to the map above")
        }
        return javaClass.classLoader.getResourceAsStream(file)?.bufferedReader()?.readText()
            ?: error("recording $file is missing from the test resources")
    }

    /** The live read. Only the opt-in test below calls this. */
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

    /**
     * The live row and section that end up with the most numbered items on screen. It measures the
     * sections the screen actually builds, after the record's own cleaning and merging, because that
     * pipeline is where numbered lines used to be joined back into one paragraph.
     */
    private fun worst(arabic: Boolean): Triple<PackageDetail, DetailSectionItem, Int> {
        val body = payload("packages?select=*&category=eq.drugs&limit=150&order=row_no.desc")
        var best: Triple<PackageDetail, DetailSectionItem, Int>? = null
        for (el in json.parseToJsonElement(body).jsonArray) {
            val pkg = runCatching {
                json.decodeFromString(PackageDetail.serializer(), el.jsonObject.toString())
            }.getOrNull() ?: continue
            for (sec in pkg.buildClinicalSections()) {
                val text = (if (arabic) sec.contentAr else sec.contentEn) ?: continue
                val n = leafletSourceLines(text).count { leafletMarker(it) != null }
                if (n > (best?.third ?: -1)) best = Triple(pkg, sec, n)
            }
        }
        assertTrue("no leaflet section in the sample", best != null && best!!.third >= 1)
        return best!!
    }

    private fun shot(name: String, arabic: Boolean) {
        val (pkg, section, n) = worst(arabic)
        println("REAL-LEAFLET row_no=${pkg.rowNo} name=${pkg.tradeNameEn} section=${section.key} numbered=$n")
        DetailPreviewOverride = pkg
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setShotContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                DetailScreen(category = "drugs", rowNo = pkg.rowNo, arabic = arabic)
            }
        }
        rule.onNodeWithText(if (arabic) section.labelAr else section.labelEn).performClick()
        rule.settleForShot()
        rule.captureShotFrame("real-$name.png")
    }

    @Test fun worstSectionAr() = shot("leaflet-worst-ar", arabic = true)
    @Test fun worstSectionEn() = shot("leaflet-worst-en", arabic = false)

    /** What bracket tags the live leaflet text actually carries, so only real markup is stripped. */
    @Test fun bracketTagsInTheLiveCatalogue() {
        val body = payload("packages?select=indications_ar,indications_en,warnings_ar,warnings_en,dosage_ar,dosage_en&category=eq.drugs&limit=300")
        val rows = json.parseToJsonElement(body).jsonArray
        val sq = sortedMapOf<String, Int>()
        val paren = sortedMapOf<String, Int>()
        val reSq = Regex("\\[[^\\]\\n]{1,8}\\]")
        val rePa = Regex("\\([A-Z]{2,4}\\)")
        for (el in rows) for ((_, v) in el.jsonObject) {
            val t = v.jsonPrimitive.contentOrNull ?: continue
            reSq.findAll(t).forEach { sq[it.value] = (sq[it.value] ?: 0) + 1 }
            rePa.findAll(t).forEach { paren[it.value] = (paren[it.value] ?: 0) + 1 }
        }
        println("BRACKET-TAGS " + sq.entries.sortedByDescending { it.value }.take(40).joinToString(" | ") { "${it.key}=${it.value}" })
        println("PAREN-ABBREV " + paren.entries.sortedByDescending { it.value }.take(20).joinToString(" | ") { "${it.key}=${it.value}" })
    }

    /**
     * Opt-in: the live catalogue still answers the shape the recording was taken from.
     *
     * Off by default so the suite cannot go red because a network was slow. Run it deliberately:
     *   YP_LIVE_CATALOGUE=1 ./gradlew :app:testDebugUnitTest --tests '*RealLeafletShotTest*'
     */
    @Test fun liveCatalogueStillAnswersTheRecordedShape() {
        org.junit.Assume.assumeTrue(
            "set YP_LIVE_CATALOGUE=1 to run the live catalogue check",
            System.getenv("YP_LIVE_CATALOGUE") == "1",
        )
        val body = get("packages?select=*&category=eq.drugs&limit=150&order=row_no.desc")
        val rows = json.parseToJsonElement(body).jsonArray.size
        println("LIVE-CATALOGUE rows=$rows")
        assertTrue("the live catalogue returned no rows", rows > 0)
    }
}
