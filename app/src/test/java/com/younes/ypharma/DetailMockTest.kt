package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class ProductFieldsScreenShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    // Panadol Extra seq 4269, with synthetic claims only for the conditional card test.
    private val full = PackageDetail(
        category = "drugs", rowNo = 4269L, tradeNameEn = "Panadol Extra", tradeNameAr = "بانادول إكسترا",
        nameStrengthEn = "500 mg + 65 mg", nameStrengthAr = "500 مجم + 65 مجم",
        activeIngredientEn = "Paracetamol + Caffeine", activeIngredientAr = "باراسيتامول + كافيين",
        dosageFormShortEn = "Film-coated tablets", dosageFormShortAr = "أقراص مغلفة",
        formManufacturerEn = "Film-coated tablets / Alexandria Pharmaceuticals",
        formManufacturerAr = "أقراص مغلفة / الإسكندرية للأدوية",
        atcGroupEn = "Analgesics, anilides", atcGroupAr = "المسكنات، الأنيليدات",
        compositionTextEn = "Each tablet contains 500 mg paracetamol and 65 mg caffeine.",
        compositionTextAr = "يحتوي كل قرص على 500 مجم باراسيتامول و65 مجم كافيين.",
        productDescriptionEn = "White capsule-shaped film-coated tablets with a score line.",
        productDescriptionAr = "أقراص مغلفة بيضاء على شكل كبسولة محدبة الوجهين، منقوش عليها بانادول إكسترا على جانب واحد وذات خط تقسيم على الجانب الآخر",
        claimsAr = "• بند تجريبي أول لاختبار العرض\n• بند تجريبي ثان لاختبار العرض\n• بند تجريبي ثالث لاختبار العرض\n• بند تجريبي رابع لاختبار التوسيع",
        claimsEn = "• Test claim one\n• Test claim two",
        indicationsAr = "قسم دواعي الاستعمال للاختبار", contraindicationsAr = "قسم موانع الاستعمال للاختبار",
        storageShelfLifeAr = "قسم الحفظ للاختبار", drivingMachinesAr = "قسم القيادة للاختبار"
    )
    @After fun reset() { DetailPreviewOverride = null }
    private fun render(p: PackageDetail) {
        DetailPreviewOverride = p
        rule.setShotContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
            DetailScreen(category = "drugs", rowNo = p.rowNo, arabic = true)
        } }
        rule.waitForIdle()
    }
    @Test fun fullArabic() {
        render(full)
        rule.captureShotFrame("vr-product-full-rtl.png")
    }
    @Test fun missingFields() {
        render(PackageDetail(category = "drugs", rowNo = 2L, tradeNameEn = "QA empty fields"))
        rule.captureShotFrame("vr-product-empty-rtl.png")
    }
    @Test fun englishClaimsMarked() {
        render(full.copy(claimsAr = null))
        rule.captureShotFrame("vr-product-en-claims-rtl.png")
    }
    @Test fun repeatedFormHidden() {
        render(full.copy(productDescriptionAr = "أقراص مغلفة", productDescriptionEn = null))
    }

    // Butacid, the real catalog row from Moa's 6 Dec 2026 screenshots: both languages must show the
    // same route glyph (Arabic and English "Parenteral" both map to the IV bag, now drawn without
    // the plus), the route and dosage-form tiles must be the same height even when the English form
    // value wraps, and the English manufacturer line, which arrives as the leaflet fragment
    // "slow IV), ampoules / CID", must not be printed at all.
    private val butacid = PackageDetail(
        category = "drugs", rowNo = 2974L, tradeNameEn = "Butacid", tradeNameAr = "بوتاسيد",
        nameStrengthEn = "20 mg + 1 ml", nameStrengthAr = "٢٠ مجم + ١ مل",
        activeIngredientEn = "Hyoscine butylbromide", activeIngredientAr = "هيوسين بوتيلبروميد",
        dosageFormShortEn = "Powder for injection/infusion", dosageFormShortAr = "مسحوق للحقن",
        routeStd = "Parenteral", routeStdAr = "حقن",
        formManufacturerEn = "Powder for injection/infusion / slow IV), ampoules / CID",
        manufacturerEn = "CID", manufacturerAr = "الشركة المصنعة",
        formManufacturerAr = "مسحوق للحقن / التنمية للصناعات الكيماوية",
        atcGroupEn = "Belladonna alkaloids, semisynthetic, quaternary ammonium compounds",
        atcGroupAr = "قلويدات البلادونا شبه الاصطناعية، مركبات الأمونيوم الرباعية",
        packsPriceEn = "Price: 27.00 EGP", packsPriceAr = "السعر: 27.00 جنيه"
    )
    private fun renderLang(p: PackageDetail, ar: Boolean) {
        DetailPreviewOverride = p
        rule.setShotContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
            DetailScreen(category = "drugs", rowNo = p.rowNo, arabic = ar)
        } }
        rule.waitForIdle()
    }
    @Test fun butacidArabic() {
        renderLang(butacid, true)
        rule.captureShotFrame("vr-butacid-rtl.png")
    }
    @Test fun butacidEnglish() {
        renderLang(butacid, false)
        rule.captureShotFrame("vr-butacid-ltr.png")
    }
}
