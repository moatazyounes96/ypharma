package com.younes.pharmadex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DetailScreen
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The glyph chosen from the canonical form code rather than the form text, on three real rows from
 * pack v2026121784: a drug foam, a cosmetic foam, and a vaginal tablet/pessary. Each carries the
 * code the catalogue statement now returns, so a frame proves the code path and not the name rules.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class FormGlyphShotTest {
    @get:Rule val rule = createComposeRule()

    /** Regaine, drugs department, code `foam`. */
    private val regaine = PackageDetail(
        category = "drugs", rowNo = 1L, productId = "a6f6c17c-e5c8-4418-93cc-a8bd34aff129",
        tradeNameEn = "Regaine for men extra strength 5%",
        tradeNameAr = "ريجاين لمين إكسترا سترينجث",
        nameStrengthEn = "5%", nameStrengthAr = "5%",
        activeIngredientEn = "Regaine cutaneous foam",
        dosageFormShortEn = "Foam", dosageFormShortAr = "فوم", formCode = "foam",
        manufacturerEn = "JNTL Consumer Health", manufacturerAr = "جنتل كونسومير هيلث",
    )

    /** Cerave Foaming Cleanser, cosmetics department, code `foam`, no Arabic name in the pack. */
    private val cerave = PackageDetail(
        category = "cosmetics", rowNo = 2L, productId = "007b42bd-2a5c-4fde-8f2a-765f18bf36f7",
        tradeNameEn = "Cerave Foaming Cleanser",
        nameStrengthEn = "237ml", nameStrengthAr = "237ml",
        dosageFormShortEn = "Foam", dosageFormShortAr = "فوم", formCode = "foam",
    )

    /** Locasten 500 mg, drugs department, code `vaginal tablet pessary`. */
    private val locasten = PackageDetail(
        category = "drugs", rowNo = 3L, productId = "f88a88b0-9ad6-4f7c-834a-2dae3f4b1a8e",
        tradeNameEn = "Locasten", tradeNameAr = "لوكاستين",
        nameStrengthEn = "500 mg", nameStrengthAr = "500 مجم",
        activeIngredientEn = "Clotrimazole", activeIngredientAr = "كلوتريمازول",
        dosageFormShortEn = "Vaginal tablet/pessary", dosageFormShortAr = "لبوس / أقراص مهبلية",
        formCode = "vaginal tablet pessary",
        manufacturerEn = "Alexandria", manufacturerAr = "الإسكندرية للأدوية",
    )

    @After fun reset() { DetailPreviewOverride = null }

    private fun render(p: PackageDetail, arabic: Boolean) {
        DetailPreviewOverride = p
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                DetailScreen(category = p.category, rowNo = p.rowNo, arabic = arabic)
            }
        }
        rule.waitForIdle()
    }

    @Test fun foamDrug() {
        render(regaine, arabic = true)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-form-foam-drug-rtl.png")
    }

    @Test fun foamCosmetic() {
        render(cerave, arabic = true)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-form-foam-cosmetic-rtl.png")
    }

    @Test fun vaginalTabletArabic() {
        render(locasten, arabic = true)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-form-vaginal-rtl.png")
    }

    @Test fun vaginalTabletEnglish() {
        render(locasten, arabic = false)
        rule.settleForShot()
        rule.onRoot().captureRoboImage("vr-form-vaginal-en.png")
    }
}
