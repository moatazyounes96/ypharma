package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val diFull = PackageDetail(
    category = "drugs", rowNo = 6467L, productId = "30259", tradeNameEn = "ECALTA 100 MG",
    nameStrengthEn = "• Ecalta 100 mg powder for concentrate for solution for infusion\n• Each vial contains 100 mg anidulafungin.",
    nameStrengthAr = "• Ecalta\n• يحتوي كل فيال على 100 مجم أنيدولافونجين.\n• إيكالتا 100 مجم مسحوق لعمل مركز لمحلول للتسريب الوريدي",
    formManufacturerEn = "Dosage form: Powder for concentrate for solution for infusion\nRoute: Intravenous\nApplicant: Pfizer Egypt B.V.\nMarketing type: Local\nLicense status: Valid",
    formManufacturerAr = "الشكل الصيدلاني: مسحوق لمركز لمحلول للتسريب الوريدي\nطريقة الاستخدام: وريدي\nمقدم الطلب: فايزر مصر\nنوع التداول: محلي\nحالة الترخيص: ساري",
    dosageFormShortEn = "Powder for infusion", dosageFormShortAr = "مسحوق لمحلول للتسريب",
    packsPriceEn = "Price: 26.00 EGP", packsPriceAr = "السعر: 26.00 جنيه",
    indicationsEn = "1- Treatment of invasive candidiasis in adult patients\n2- Treatment of oesophageal candidiasis\n3- Prophylaxis in neutropenic patients",
    indicationsAr = "1- علاج داء المبيضات الغازي لدى البالغين\n2- علاج داء المبيضات المريئي\n3- الوقاية في مرضى نقص العدلات",
    dosageEn = "Adults: 100 mg once daily by IV infusion.\nDo not administer as a bolus injection.",
    dosageAr = "البالغين: 100 مجم مرة يومياً بالتسريب الوريدي.\nلا يعطى كحقنة وريدية سريعة.",
    warningsEn = "غير مذكور في النشرة\nNot stated",
    adverseEffectsEn = "• Hypokalaemia\n• Headache\n• Nausea\n• Elevated hepatic enzymes",
    storageShelfLifeEn = "Store below 25°C.\nUse immediately after reconstitution.",
    storageShelfLifeAr = "يحفظ في درجة حرارة أقل من 25°م.\nيستخدم فور إعادة التحضير."
)

private val diNoShort = diFull.copy(
    dosageFormShortEn = null, dosageFormShortAr = null,
    formManufacturerEn = "• Tablets\n• ORALLY\n• Misr company for Pharmaceuticals",
    formManufacturerAr = "• مسحوق لمركز لمحلول للتسريب الوريدي.\n• مادة صلبة بيضاء\n• بعد إعادة الحل: محلول صافٍ عديم اللون\n• صنع بواسطة: Pfizer Boulevard de la Plaine 17 تاريخ مراجعة النص سبتمبر 2025"
)

private val diNoPrice = diFull.copy(packsPriceEn = null, packsPriceAr = null)

private val diSparse = PackageDetail(
    category = "drugs", rowNo = 9999L, productId = null, tradeNameEn = "SOMADRIL 350 MG"
)

private val diLong = diFull.copy(
    indicationsEn = (1..14).joinToString("\n") { "$it- Indication line number $it with a reasonably long description that wraps onto more than one line in the accordion body" },
    indicationsAr = (1..14).joinToString("\n") { "$it- سطر دواعي استعمال رقم $it مع وصف طويل نسبياً يلتف على أكثر من سطر داخل جسم القسم المفتوح" }
)

abstract class BaseDetailInspect(private val arabic: Boolean, private val dark: Boolean = false) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }
    protected fun shot(name: String, pkg: PackageDetail, openLabel: String? = null) {
        DetailPreviewOverride = pkg
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = "drugs", rowNo = pkg.rowNo, arabic = arabic) } }
        if (openLabel != null) rule.onNodeWithText(openLabel).performClick()
        rule.settleForShot()
        rule.captureShotFrame("di-$name.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class DetailInspectArTest : BaseDetailInspect(arabic = true) {
    @Test fun full() = shot("full-ar", diFull)
    @Test fun fullOpen() = shot("full-open-ar", diFull, "دواعي الاستعمال")
    @Test fun noShortForm() = shot("noshort-ar", diNoShort)
    @Test fun noPrice() = shot("noprice-ar", diNoPrice)
    @Test fun sparse() = shot("sparse-ar", diSparse)
    @Test fun longText() = shot("long-ar", diLong, "دواعي الاستعمال")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class DetailInspectEnTest : BaseDetailInspect(arabic = false) {
    @Test fun full() = shot("full-en", diFull)
    @Test fun fullOpen() = shot("full-open-en", diFull, "Indications")
    @Test fun noShortForm() = shot("noshort-en", diNoShort)
    @Test fun noPrice() = shot("noprice-en", diNoPrice)
    @Test fun sparse() = shot("sparse-en", diSparse)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class DetailInspectDarkTest : BaseDetailInspect(arabic = true, dark = true) {
    @Test fun full() = shot("full-dark-ar", diFull)
    @Test fun noPrice() = shot("noprice-dark-ar", diNoPrice)
}
