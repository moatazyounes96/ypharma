package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.*
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Read-only catalogue snapshot replay. It is not an APK screenshot or a fresh request. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1650dp-port-mdpi-keyshidden-nonav")
class AlternativesAuditFramesTest {
    @get:Rule val rule = createComposeRule()
    private val fixture by lazy { JSONObject(javaClass.getResourceAsStream("/alternatives-audit-live.json")!!.bufferedReader().use { it.readText() }) }
    private fun JSONObject.string(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }
    private fun JSONArray.rows() = List(length()) { i -> getJSONObject(i).let { r ->
        CloudCatalogRepository.AltRow(r.getLong("row_no"), r.string("trade_name_en"), r.string("trade_name_ar"),
            r.string("dosage_form_short_en"), r.string("dosage_form_short_ar"), if (r.isNull("price_egp")) null else r.getDouble("price_egp"),
            null, false, r.string("name_strength_en"), r.string("name_strength_ar"))
    } }
    private fun alt(key: String) {
        val picked = fixture.getJSONObject(key)
        val atc = picked.getJSONObject("atc")
        AlternativesPickedOverride = SearchIdxRow(category = picked.getString("category"), rowNo = picked.getLong("row"),
            tradeNameEn = picked.getString("name"), tradeNameAr = picked.string("nameAr"), ingredientEn = picked.string("ingredient"), shortFormEn = picked.string("form"))
        AlternativesPeersOverride = picked.getJSONArray("similar").rows()
        AlternativesAtcOverride = CloudCatalogRepository.AtcAlternatives(atc.string("atc_code"), atc.string("prefix"), atc.getJSONArray("peers").rows())
        rule.setContent { YpharmaTheme { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { AlternativesScreen(arabic = true) } } }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("alt-audit-$key.png")
    }
    @After fun reset() {
        AlternativesPickedOverride = null; AlternativesPeersOverride = null; AlternativesAtcOverride = null; LasaFrameOverride = null
    }
    @Test fun yasmin() = alt("yasmin")
    @Test fun arcoxia() = alt("arcoxia")
    @Test fun maxilase() = alt("maxilase")
    @Test fun lookAlikeNames() {
        fun cand(a: JSONArray) = CloudCatalogRepository.LasaCand(a.getString(2), a.optString(3), a.getString(4), a.getString(1))
        val data = fixture.getJSONArray("lasa"); val peers = data.getJSONArray(1)
        LasaFrameOverride = cand(data.getJSONArray(0)) to List(peers.length()) { cand(peers.getJSONArray(it)) }
        rule.setContent { YpharmaTheme { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {}) } } }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("alt-audit-lookalike.png")
    }
}
