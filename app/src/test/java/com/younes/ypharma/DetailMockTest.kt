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
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class DetailMockTest {
    @get:Rule val rule = createComposeRule()
    private val fake = PackageDetail(
        category = "drugs", rowNo = 1L, productId = "30259", tradeNameEn = "Ecalta", nameStrengthAr = "• Ecalta\n• يحتوي كل فيال على 100 مجم أنيدولافونجين.\n• إيكالتا 100 مجم مسحوق لعمل مركز لمحلول للتسريب الوريدي",
        formManufacturerEn = "• Tablets\n• ORALLY\n• Misr company for Pharmaceuticals",
        formManufacturerAr = "• مسحوق لمركز لمحلول للتسريب الوريدي.\n• مادة صلبة بيضاء\n• بعد إعادة الحل: محلول صافٍ عديم اللون\n• صنع بواسطة: Pfizer Boulevard de la Plaine 17 تاريخ مراجعة النص سبتمبر 2025",
        packsPriceEn = "Price: 26.00 EGP", packsPriceAr = "السعر: 26.00 جنيه",
        indicationsEn = "1- Relief of mild to moderate pain\n2- Fever reduction\nUsed for headache",
        indicationsAr = "1- تسكين الألم الخفيف إلى المتوسط\n2- خفض الحرارة\nيستخدم للصداع",
        dosageEn = "Adults: 1 tablet every 6 hours.", dosageAr = "البالغين: قرص كل ٦ ساعات.",
        warningsEn = "Do not exceed 4 g per day.",
        // 1.0.154 blocks: therapeutic class, composition sentence, physical appearance, claims.
        atcGroupEn = "Analgesics, anilides;", atcGroupAr = "المسكنات، الأنيليدات؛",
        compositionTextEn = "Each tablet contains 500 mg paracetamol and 65 mg caffeine.",
        compositionTextAr = "يحتوي كل قرص على 500 مجم باراسيتامول و65 مجم كافيين.",
        productDescriptionEn = "White capsule-shaped film-coated tablets, debossed with the name on one side and a score line on the other.",
        productDescriptionAr = "أقراص مغلفة بيضاء على شكل كبسولة محدبة الوجهين، منقوش عليها الاسم على جانب واحد وذات خط تقسيم على الجانب الآخر",
        claimsEn = "• Relieves mild to moderate pain\n• Reduces fever",
        claimsAr = "• تخفيف الألم الخفيف إلى المتوسط\n• خفض الحرارة"
    )

    /** The same screen for a product that carries none of the 1.0.154 fields: every new block must hide. */
    private val bare = PackageDetail(
        category = "drugs", rowNo = 2L, productId = "30260", tradeNameEn = "Bare Product",
        indicationsEn = "Pain", indicationsAr = "ألم"
    )
    @After fun reset() { DetailPreviewOverride = null }
    private fun shot(name: String, arabic: Boolean, open: String? = null) {
        DetailPreviewOverride = fake
        rule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = "drugs", rowNo = 1L, arabic = arabic) } }
        if (open != null) rule.onNodeWithText(open).performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("mock-$name.png")
    }
    @Test fun en() = shot("en", false)
    @Test fun ar() = shot("ar", true)
    @Test fun enOpen() = shot("en-open", false, "Indications")
    @Test fun arBare() {
        DetailPreviewOverride = bare
        rule.setContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = "drugs", rowNo = 2L, arabic = true) } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("mock-ar-bare.png")
    }
}
