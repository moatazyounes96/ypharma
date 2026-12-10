package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.v3.YpCatalog
import com.younes.ypharma.ui.components.DosageForms
import com.younes.ypharma.ui.components.FormKind
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.extractFacts
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Yasmin's dosage form, opened cold.
 *
 * Moa reported the form as "باير" (Bayer) on 10 Dec 2026. The data was right and the app was
 * wrong: with no remembered search row the detail fell back to the "form | manufacturer" blob and
 * took the company as the form. The fix reads product_form_route.dosage_form_std_ar/_en from the
 * product payload instead.
 *
 * This test calls the real mapper (YpCatalog.mapDetail) in a process where nothing has ever called
 * rememberRow, so the row cache is empty - that is the cold case, by construction, without a search
 * having run. The payload below is the live row, read from the catalogue's public.packages view on
 * 10 Dec 2026 (row_no 2974). If the mapper stops producing the standardised form the assertions
 * fail; the frame is never a picture of a hand-written fixture.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class YasminColdFormTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() { DetailPreviewOverride = null }

    // Live row, public.packages, row_no 2974. atc_group_ar/_en really are "(" in the row: a
    // catalogue defect, left in so the frame is the row and not a tidy version of it.
    private val yasmin = """
        {
          "product_id": "2974",
          "trade_name_en": "Yasmin",
          "trade_name_ar": "ياسمين",
          "name_strength_en": "0.030 mg + 3 mg + 46 mg + 48.17 mg",
          "name_strength_ar": "0.030 مجم + 3 مجم + 46 مجم + 48.17 مجم",
          "dosage_form_std": "Film-coated tablet",
          "dosage_form_std_ar": "قرص مغلف",
          "registration_no": "22642",
          "registration_type": "Imported",
          "marketing_type": "Local",
          "license_status": "Valid",
          "pricing_status": "Pricable",
          "shelf_life_months": 36,
          "price_from_egp": 205.00,
          "atc_group_en": "(",
          "atc_group_ar": "(",
          "description_ar": "باير AG، شارع كايزر فيلهلم 1 51368 ليفركوزن، ألمانيا",
          "composition_text_ar": "أقراص مغلفة: يحتوي كل قرص على إيثينيل إستراديول 0.030 مجم ودروسبيرينون 3 مجم؛ سواغ ذو تأثير معروف: لاكتوز 46 مجم (كلاكتوز أحادي هيدرات 48.17 مجم)."
        }
    """.trimIndent()

    /** The production mapper, called the way a cold open calls it: no search row in the process. */
    private fun coldDetail(): PackageDetail {
        val target = YpCatalog
        val cls = target.javaClass
        val leafletsCls = cls.declaredClasses.first { it.simpleName == "Leaflets" }
        val companyCls = cls.declaredClasses.first { it.simpleName == "Company" }
        val leaflets = leafletsCls.declaredConstructors.first { it.parameterCount == 2 }
            .apply { isAccessible = true }.newInstance(null, null)
        val company = companyCls.declaredConstructors.first { it.parameterCount == 3 }
            .apply { isAccessible = true }.newInstance("Bayer", "باير", null)
        val map = cls.declaredMethods.first { it.name == "mapDetail" && it.parameterCount == 8 }
            .apply { isAccessible = true }
        val page = JSONObject("""{"ingredients":[]}""")
        return map.invoke(target, page, JSONObject(yasmin), leaflets, "ar", "drugs", 2974L, company, null) as PackageDetail
    }

    @Test fun coldFormIsTheStandardisedForm() {
        val p = coldDetail()
        assertEquals("قرص مغلف", p.dosageFormStdAr)
        assertNotEquals("باير", p.dosageFormStdAr)
        // form first, company second: the row can no longer arrive as the company alone
        assertEquals("قرص مغلف | باير", p.formManufacturerAr)
        assertEquals("باير", p.manufacturerAr)
        val facts = extractFacts(p, true)
        assertEquals("قرص مغلف", facts.form)
        // the glyph the fix has to land on, not a placeholder
        assertEquals(FormKind.FC_TABLET, DosageForms.kindFor(facts.form, p.category))
    }

    @Test fun coldFrame() {
        val p = coldDetail()
        DetailPreviewOverride = p
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                DetailScreen(category = "drugs", rowNo = 2974L, arabic = true)
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/vr-yasmin-cold-rtl.png")
    }
}
