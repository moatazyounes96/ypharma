package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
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
    @get:Rule val rule = createComposeRule()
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
        rule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
            DetailScreen(category = "drugs", rowNo = p.rowNo, arabic = true)
        } }
        rule.waitForIdle()
    }
    @Test fun fullArabic() {
        render(full)
        rule.onNodeWithText("الشكل والعلامات").assertExists()
        rule.onNodeWithText("الفوائد المعلنة").assertExists()
        rule.onNodeWithText("التركيب والتركيز").performScrollTo().performClick()
        rule.onNodeWithText(full.compositionTextAr!!, substring = true).assertExists()
        rule.onRoot().captureRoboImage("vr-product-full-rtl.png")
    }
    @Test fun missingFields() {
        render(PackageDetail(category = "drugs", rowNo = 2L, tradeNameEn = "QA empty fields"))
        rule.onNodeWithText("الشكل والعلامات").assertDoesNotExist()
        rule.onNodeWithText("الفوائد المعلنة").assertDoesNotExist()
        rule.onNodeWithText("المجموعة العلاجية:", substring = true).assertDoesNotExist()
        rule.onRoot().captureRoboImage("vr-product-empty-rtl.png")
    }
    @Test fun englishClaimsMarked() {
        render(full.copy(claimsAr = null))
        rule.onNodeWithText("EN").assertExists()
        rule.onNodeWithText("Test claim one", substring = true).assertExists()
        rule.onRoot().captureRoboImage("vr-product-en-claims-rtl.png")
    }
    @Test fun repeatedFormHidden() {
        render(full.copy(productDescriptionAr = "أقراص مغلفة", productDescriptionEn = null))
        rule.onNodeWithText("الشكل والعلامات").assertDoesNotExist()
    }
}
