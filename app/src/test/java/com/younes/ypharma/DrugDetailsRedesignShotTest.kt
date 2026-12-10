package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.DetailPreviewOverride
import com.younes.ypharma.ui.screens2.DetailReviewsPreviewOverride
import com.younes.ypharma.ui.screens2.DetailScreen
import com.younes.ypharma.ui.screens2.RatingComment
import com.younes.ypharma.ui.screens2.DetailReviewsPreview
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Frames for the redesigned drug details screen: one image per theme, plus the guest reviews state
 * and an English LTR frame. The product is a stress record on purpose - a very long Arabic trade
 * name, three concentrations, three active ingredients, a manufacturer, a registration number and
 * three leaflet sections - so the frames show what happens at the worst case, not at the easy one.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2600dp-port-mdpi-keyshidden-nonav")
class DrugDetailsRedesignShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DetailPreviewOverride = null
        DetailReviewsPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
    }

    private val stress = PackageDetail(
        category = "drugs",
        rowNo = 4269L,
        productId = "PRD-4269",
        tradeNameEn = "Paracetamol + Caffeine + Codeine Extra Forte",
        tradeNameAr = "باراسيتامول وكافيين وكودايين إكسترا فورت للألم الشديد والصداع النصفي المزمن",
        nameStrengthEn = "1000 mg + 625 mg + 457 mg/5ml",
        nameStrengthAr = "١٠٠٠ مجم + ٦٢٥ مجم + ٤٥٧ مجم/٥ مل",
        activeIngredientEn = "Paracetamol + Caffeine + Codeine phosphate",
        activeIngredientAr = "باراسيتامول + كافيين + فوسفات الكودايين",
        dosageFormShortEn = "Film-coated tablets",
        dosageFormShortAr = "أقراص مغلفة",
        dosageFormStd = "Film-coated tablet",
        dosageFormStdAr = "قرص مغلف",
        // The composition sentence a real row carries. Without it the composition section only
        // repeats the card's ingredients and is filtered out, so the frame could never show it.
        compositionTextEn = "Each film-coated tablet contains 1000 mg paracetamol, 625 mg caffeine and 457 mg codeine phosphate.",
        compositionTextAr = "يحتوي كل قرص مغلف على ١٠٠٠ مجم باراسيتامول و٦٢٥ مجم كافيين و٤٥٧ مجم فوسفات الكودايين.",
        routeStd = "Oral",
        routeStdAr = "فموي",
        manufacturerEn = "Alexandria Pharmaceuticals",
        manufacturerAr = "الإسكندرية للأدوية",
        registrationType = "Local",
        licenseStatus = "Valid",
        registrationNo = "1234/2024",
        atcGroupEn = "Analgesics; Antipyretics; Anilides",
        atcGroupAr = "مسكنات؛ خافضات حرارة؛ أنيليدات",
        indicationsAr = "• علاج الصداع النصفي الحاد والمزمن عند البالغين\n• تسكين الآلام المتوسطة والشديدة\n• خافض للحرارة في حالات الإنفلونزا",
        indicationsEn = "• Acute migraine in adults\n• Moderate to severe pain\n• Fever",
        warningsAr = "• لا يُستخدم مع أدوية تحتوي على باراسيتامول آخر\n• تجنب القيادة بعد تناوله\n• لا يتجاوز ٤ جرعات في اليوم",
        warningsEn = "• Do not combine with other paracetamol products",
        storageShelfLifeAr = "• يُحفظ في مكان جاف بعيدًا عن الضوء\n• مدة الصلاحية ٢٤ شهرًا من تاريخ الإنتاج",
        storageShelfLifeEn = "• Store below 25C\n• Shelf life 24 months",
        claimsAr = "• مسكن قوي للآلام المتوسطة والشديدة\n• بديل عملي عند تعذر الدواء الأصلي",
        claimsEn = "• Strong pain relief",
    )

    private val reviews = DetailReviewsPreview(
        count = 27,
        average = 4.4,
        comments = listOf(
            RatingComment(5, "معلومات دقيقة وسهلة القراءة، شكرًا على التفاصيل.", "published", false, "منى", System.currentTimeMillis() - 3_600_000L),
            RatingComment(4, "التركيزات واضحة لكن كنت أتمنى تفاصيل أكثر عن الجرعة.", "published", false, "أحمد", System.currentTimeMillis() - 86_400_000L),
        ),
    )

    private fun shot(name: String, ar: Boolean, glass: Boolean, dark: Boolean, signedIn: Boolean) {
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        DetailPreviewOverride = stress
        DetailReviewsPreviewOverride = if (signedIn) reviews else null
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    DetailScreen(category = "drugs", rowNo = 4269L, productId = "PRD-4269", arabic = ar)
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("dd-$name.png")
    }

    @Test fun lightArabicSignedIn() = shot("light-ar-signedin", ar = true, glass = false, dark = false, signedIn = true)
    @Test fun darkArabicSignedIn() = shot("dark-ar-signedin", ar = true, glass = false, dark = true, signedIn = true)
    @Test fun glassDarkArabicSignedIn() = shot("glassdark-ar-signedin", ar = true, glass = true, dark = true, signedIn = true)
    @Test fun glassLightArabicSignedIn() = shot("glasslight-ar-signedin", ar = true, glass = true, dark = false, signedIn = true)
    @Test fun lightArabicGuest() = shot("light-ar-guest", ar = true, glass = false, dark = false, signedIn = false)
    @Test fun lightEnglishSignedIn() = shot("light-en-signedin", ar = false, glass = false, dark = false, signedIn = true)
}
