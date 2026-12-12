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

/**
 * Product-page screens for the 1.0.158 QA: Panadol Extra with the real stored overdose text,
 * Yasmin with the real address / stub-class / ATC fields, and a biological with a long Arabic
 * name. The text below is copied from the live catalog on 2026-12-06.
 */
private val panadolExtra = PackageDetail(
    category = "drugs", rowNo = 4269L, productId = "4269",
    tradeNameEn = "PANADOL EXTRA", tradeNameAr = "بانادول إكسترا",
    nameStrengthEn = "500 mg + 65 mg", nameStrengthAr = "500 مجم + 65 مجم",
    activeIngredientEn = "Paracetamol + Caffeine", activeIngredientAr = "باراسيتامول + كافيين",
    formManufacturerEn = "Tablets / GlaxoSmithKline", formManufacturerAr = "أقراص / جلاكسو سميث كلاين",
    packsPriceEn = "20 tablets - 30.00 EGP", packsPriceAr = "20 قرص - 30.00 جنيه",
    overdoseEn = "• Paracetamol overdose may cause liver failure which can lead to liver transplant or.\n• death.\n• Acute pancreatitis has been observed, usually with hepatic dysfunction and liver.\n• toxicity.\n• There is a risk of poisoning with paracetamol particularly in elderly subjects, young.\n• children, patients with liver disease, cases of chronic alcoholism and in patients with.\n• chronic malnutrition.\n• Overdosing may be fatal in these cases.\n• Symptoms generally\n• appear within the first 24 hours and may comprise: nausea, vomiting, anorexia, pallor,\n• and abdominal pain, or patients may be asymptomatic.\n• Overdose of paracetamol in a single administration in adults or in children can cause.\n• liver cell necrosis likely to induce complete and irreversible necrosis, resulting in.\n• hepatocellular insufficiency, metabolic acidosis and encephalopathy which may.\n• lead to coma and death.\n• Simultaneously, increased levels of hepatic transaminases.\n• (AST, ALT), lactate dehydrogenase and bilirubin are observed together with.\n• increased prothrombin levels that may appear 12 to 48 hours after administration.\n• Liver damage is likely in adults who have taken more than the recommended amounts.\n• of paracetamol.\n• It is considered that excess quantities of toxic metabolite (usually.\n• adequately detoxified by glutathione when normal doses of paracetamol are ingested),\n• become irreversibly bound to liver tissue.\n• Some patients may be at increased risk of liver damage from paracetamol toxicity.\n• Risk Factors include: If the patient.\n• Is on long-term treatment with carbamazepine, phenobarbitone, phenytoin,\n• primidone, rifampicin, St John's Wort or other drugs that induce liver enzymes.\n• Regularly consumes ethanol in excess of recommended amounts.\n• Is likely to be glutathione depleted e.g. eating disorders, cystic fibrosis, HIV.\n• infection, starvation, cachexia\n• Immediate transfer to hospital.\n• Blood sampling to determine initial paracetamol plasma concentration.\n• In the case of.\n• a single acute overdose, paracetamol plasma concentration should be measured 4.\n• hours post ingestion.\n• Administration of activated charcoal should be considered if >150mg/kg paracetamol.\n• has been taken within 1 hour.\n• The antidote N-acetylcysteine, should be administered.\n• as soon as possible in accordance with National treatment guidelines.\n• Symptomatic treatment should be implemented.\n• Overdose of caffeine may result in epigastric pain, vomiting, diuresis, tachycardia or.\n• cardiac arrhythmia, CNS stimulation (insomnia, restlessness, excitement, agitation,\n• jitteriness, tremors and convulsions).\n• It must be noted that for clinically significant symptoms of caffeine overdose to occur.\n• with this product, the amount ingested would be associated with serious paracetamol.\n• related liver toxicity.\n• No specific antidote is available, but supportive measures such as beta adrenoreceptor.\n• antagonists to reverse the cardiotoxic effects may be used.",
    overdoseAr = "• قد تسبب الجرعة الزائدة من paracetamol فشلًا كبديًا قد يؤدي إلى زرع الكبد أو\n• الوفاة.\n• لوحظ التهاب البنكرياس الحاد، عادةً مع خلل في وظيفة الكبد وسمية\n• كبدية.\n• يوجد خطر للتسمم بـ paracetamol، خاصة لدى كبار السن\n• والأطفال الصغار ومرضى الكبد وحالات إدمان الكحول المزمن وسوء\n• التغذية المزمن.\n• قد تكون الجرعة الزائدة مميتة في هذه الحالات.\n• تظهر الأعراض عمومًا\n• خلال أول 24 ساعة وقد تشمل الغثيان والقيء وفقدان الشهية والشحوب وألم\n• البطن، أو قد لا تظهر أعراض على المرضى.\n• قد تسبب الجرعة الزائدة من paracetamol بإعطاء واحد لدى البالغين أو الأطفال\n• نخرًا في خلايا الكبد يرجح أن يؤدي إلى نخر كامل غير عكوس،\n• مما يسبب قصورًا كبديًا خلويًا وحماضًا استقلابيًا واعتلالًا دماغيًا قد يؤدي\n• إلى الغيبوبة والوفاة.\n• في الوقت نفسه تُلاحظ زيادة في مستويات ناقلات\n• الأمين الكبدية (AST وALT) وlactate dehydrogenase وbilirubin مع زيادة\n• مستويات البروثرومبين، وقد تظهر بعد 12 إلى 48 ساعة من الإعطاء.\n• يرجح حدوث تلف كبدي لدى البالغين الذين تناولوا أكثر من الكميات الموصى بها\n• من paracetamol.\n• تصبح الكميات الزائدة من الناتج الاستقلابي السام (الذي يُزال\n• سمّه عادةً بشكل كاف بواسطة glutathione عند تناول جرعات paracetamol الطبيعية)\n• مرتبطة بأنسجة الكبد ارتباطًا غير عكوس.\n• قد يكون بعض المرضى أكثر عرضة لخطر تلف\n• الكبد من سمية paracetamol.\n• يتلقى علاجًا طويل الأمد بـ carbamazepine أو phenobarbitone أو phenytoin أو\n• primidone أو rifampicin أو St John's Wort أو أدوية أخرى تحفز إنزيمات الكبد.\n• يتناول الإيثانول بانتظام بكميات تفوق الموصى بها.\n• يرجح أن يكون مستنزف glutathione، مثل اضطرابات الأكل والتليف الكيسي والإصابة\n• بـ HIV والتجويع والهزال.\n• النقل الفوري إلى المستشفى.\n• أخذ عينة دم لتحديد التركيز الأولي لـ paracetamol\n• في البلازما.\n• في الجرعة الزائدة الحادة المفردة ينبغي قياس تركيز paracetamol في البلازما بعد 4\n• ساعات من الابتلاع.\n• ينبغي النظر في إعطاء الفحم المنشط إذا تُناول أكثر من 150 mg/kg من\n• paracetamol خلال ساعة واحدة.\n• ينبغي إعطاء الترياق N-acetylcysteine في\n• أسرع وقت ممكن وفق إرشادات العلاج الوطنية.\n• ينبغي تطبيق العلاج العرضي.\n• قد تسبب الجرعة الزائدة من caffeine ألمًا شرسوفيًا وقيئًا وإدرارًا للبول وتسرع\n• القلب أو اضطراب نظم القلب وتنبيهًا للجهاز العصبي المركزي (أرق وعدم استقرار\n• وإثارة وهياج وارتجاف ورعاش وتشنجات).\n• لكي تحدث أعراض ذات أهمية سريرية لجرعة caffeine الزائدة مع\n• هذا المنتج، فإن الكمية المبتلعة ستكون مرتبطة بسمية كبدية خطيرة\n• ناتجة عن paracetamol.\n• لا يتوفر ترياق نوعي، لكن يمكن استخدام تدابير داعمة مثل حاصرات\n• مستقبلات بيتا الأدرينالية لعكس التأثيرات السامة للقلب."
)

private val yasmin = PackageDetail(
    category = "drugs", rowNo = 2974L, productId = "2974",
    tradeNameEn = "Yasmin", tradeNameAr = "ياسمين",
    nameStrengthEn = "0.030 mg + 3 mg", nameStrengthAr = "0.030 مجم + 3 مجم + 46 مجم + 48.17 مجم",
    activeIngredientEn = "Ethinylestradiol + Drospirenone", activeIngredientAr = "إثينيليستراديول + دروسبيرينون",
    compositionTextEn = "Coated tablets: each tablet contains ethinylestradiol 0.030 mg and drospirenone 3 mg.",
    compositionTextAr = "أقراص مغلفة: يحتوي كل قرص على إيثينيل إستراديول 0.030 مجم ودروسبيرينون 3 مجم؛ سواغ ذو تأثير معروف: لاكتوز 46 مجم (كلاكتوز أحادي هيدرات 48.17 مجم).",
    productDescriptionAr = "باير AG، شارع كايزر فيلهلم 1 51368 ليفركوزن، ألمانيا",
    atcGroupAr = "(",
    atcAr = "• المجموعة العلاجية الدوائية (\n• كود ATC: G03AA",
    formManufacturerEn = "Coated tablets / Bayer AG", formManufacturerAr = "أقراص مغلفة / باير",
    packsPriceEn = "21 tablets - 195.00 EGP", packsPriceAr = "21 قرص - 195.00 جنيه"
)

private val biological = PackageDetail(
    category = "biological", rowNo = 88001L, productId = "88001",
    tradeNameEn = "INSULIN GLARGINE BIOSIMILAR 100 IU/ML",
    tradeNameAr = "إنسولين جلارجين بيوسيميلار 100 وحدة دولية/مل محلول للحقن تحت الجلد",
    nameStrengthEn = "100 IU/mL", nameStrengthAr = "100 وحدة دولية/مل",
    activeIngredientEn = "Insulin glargine", activeIngredientAr = "إنسولين جلارجين",
    formManufacturerEn = "Solution for injection / Example Biologics", formManufacturerAr = "محلول للحقن / مثال للبيولوجيات",
    packsPriceEn = "1 pen - 250.00 EGP", packsPriceAr = "قلم واحد - 250.00 جنيه"
)

abstract class BaseProductPageShot(private val arabic: Boolean) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @After fun reset() { DetailPreviewOverride = null; AppThemeState.mode = ThemeMode.LIGHT }
    protected fun shot(name: String, pkg: PackageDetail, openLabel: String? = null) {
        DetailPreviewOverride = pkg
        AppThemeState.mode = ThemeMode.LIGHT
        rule.setShotContent { CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) { DetailScreen(category = pkg.category, rowNo = pkg.rowNo, arabic = arabic) } }
        if (openLabel != null) rule.onNodeWithText(openLabel).performClick()
        rule.settleForShot()
        rule.captureShotFrame("pp-$name.png")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class ProductPageScreenShotArTest : BaseProductPageShot(arabic = true) {
    @Test fun panadolOverdose() = shot("panadol-overdose-ar", panadolExtra, "الجرعة الزائدة وعلاجها")
    @Test fun yasmin() = shot("yasmin-ar", yasmin)
    @Test fun yasminComposition() = shot("yasmin-composition-ar", yasmin, "التركيب والتركيز")
    @Test fun biological() = shot("biological-ar", biological)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class ProductPageScreenShotEnTest : BaseProductPageShot(arabic = false) {
    @Test fun panadolOverdose() = shot("panadol-overdose-en", panadolExtra, "Overdose Management")
    @Test fun yasmin() = shot("yasmin-en", yasmin)
}
