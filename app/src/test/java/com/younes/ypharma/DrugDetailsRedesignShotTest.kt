package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CompanyLogoStore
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
import org.junit.Assert.assertTrue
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
/**
 * QUARANTINED ASSERTION, named rather than skipped.
 *
 * `longArabicWraps` failed once on run 48889918779 at "exactly one node reads قرص مغلف", on a
 * hardcoded Tenotens fixture, on a class that never touches the dose screen, in a build whose only
 * changes were to the dose card and a new dose test. It did not reproduce on the next run
 * (48890542514, 721 tests, this class green), so it is neither proved broken nor proved sound.
 *
 * A silent skip would be the false green the workflow sweep spent 2026-12-12 removing, so it stays
 * in the suite and carries this note. It must be re-run deliberately until it has passed twenty
 * consecutive times or failed again, and only then is it either trusted or given a real cause.
 * If it fails again, look at the frame from the failed run first: zero nodes means the form is
 * missing from the card, two means the same word is printed twice on a product page.
 */
class DrugDetailsRedesignShotTest {
    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DetailPreviewOverride = null
        DetailReviewsPreviewOverride = null
        CompanyLogoStore.lookupOverride = null
        CompanyLogoStore.urlBitmapOverride = null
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

    private val tenotens = PackageDetail(
        category = "drugs", rowNo = 3712L, productId = "3712",
        tradeNameEn = "Tenotens", tradeNameAr = "تينوتينس", nameStrengthEn = "100 mg",
        activeIngredientEn = "Atenolol", activeIngredientAr = "أتينولول", priceEgp = 11.0,
        dosageFormStd = "Film-coated tablet", dosageFormStdAr = "قرص مغلف",
        manufacturerEn = "Kahira Pharmaceutical &chemical Industries, Cairo, Egypt",
        manufacturerAr = "القاهرة للأدوية والصناعات الكيماوية", registrationType = "Local",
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
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dd-$name.png")
    }

    /**
     * A strength written per kilogram, on the Arabic page.
     *
     * `localizeDose` words the units for the screen, and "kg" joined its list so a pack size or a
     * per-kilo strength reads «كجم» beside «مجم» instead of staying Latin (owner, 18 Dec 2026).
     * The order matters more than the word: «20 مجم/كجم» has to read number first, which is what the
     * frame is for. The assertions fail if the unit stays Latin or disappears, because a frame of the
     * wrong wording still looks like a frame.
     */
    private val kgStrength = PackageDetail(
        category = "drugs",
        rowNo = 5150L,
        productId = "PRD-5150",
        tradeNameEn = "Vancomycin",
        tradeNameAr = "فانكومايسين",
        nameStrengthEn = "20 mg/kg",
        activeIngredientEn = "Vancomycin",
        activeIngredientAr = "فانكومايسين",
        dosageFormStd = "Injection",
        dosageFormStdAr = "حقن",
        routeStd = "Intravenous",
        routeStdAr = "وريدي",
    )

    @Test fun arabicStrengthInKg() {
        DetailPreviewOverride = kgStrength
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    DetailScreen(category = "drugs", rowNo = 5150L, productId = "PRD-5150", arabic = true)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dd-strength-kg.png")
        assertTrue(
            "the unit should be worded as كجم on the Arabic page",
            rule.onAllNodesWithText("كجم", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(
            "no Latin mg/kg should be left on the Arabic page",
            rule.onAllNodesWithText("mg/kg", substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    private fun verifyHeaderAndMaker(ar: Boolean, dark: Boolean, long: Boolean = false, noArabicMaker: Boolean = false) {
        val pkg = if (long) tenotens.copy(
            tradeNameEn = stress.tradeNameEn, tradeNameAr = stress.tradeNameAr,
            nameStrengthEn = "1000 mg + 625 mg + 457 mg/5ml + 250 mg + 125 mg + 75 mg",
            activeIngredientEn = null, activeIngredientAr = null,
        ) else if (noArabicMaker) tenotens.copy(manufacturerAr = null) else tenotens
        DetailPreviewOverride = pkg
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    DetailScreen(category = "drugs", rowNo = pkg.rowNo, productId = pkg.productId, arabic = ar)
                }
            }
        }
        rule.waitForIdle()
        fun bounds(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val primary = bounds("detail-primary-name")
        val strengths = bounds("detail-strength-row")
        assertTrue(primary.bottom <= strengths.top)
        rule.onAllNodesWithText(if (ar) pkg.tradeNameEn else pkg.tradeNameAr.orEmpty()).assertCountEquals(0)
        if (noArabicMaker) rule.onNodeWithTag("detail-maker-name").assertDoesNotExist()
        else rule.onNodeWithTag("detail-maker-name").assertTextEquals(if (ar) pkg.manufacturerAr.orEmpty() else pkg.manufacturerEn.orEmpty())
        assertTrue(if (ar) primary.right == strengths.right else primary.left == strengths.left)
        if (long) assertTrue(strengths.height > 38f)
        rule.onAllNodesWithText(if (ar) "قرص مغلف" else "Film-coated tablet").assertCountEquals(1)
        val tag = bounds("detail-maker-origin")
        rule.waitUntil(5_000) { rule.onNodeWithTag("detail-maker-logo").isDisplayed() }
        val logo = bounds("detail-maker-logo")
        if (!noArabicMaker) assertTrue(bounds("detail-maker-name").bottom < tag.top)
        assertTrue(if (ar) logo.right <= tag.left else tag.right <= logo.left)
        val lang = if (ar) "ar" else "en"
        val theme = if (dark) "dark" else "light"
        val sample = if (long) "long" else if (noArabicMaker) "no-ar-maker" else "tenotens"
        rule.onRoot().captureRoboImage("dd-header-$sample-$lang-$theme.png")
    }

    /**
     * Draws the Tenotens card with the hosted logo sources replaced by a fixed image and captures it.
     * [hosted] is the real hosted Kahira lockup (351x99, the file the collection serves), so the frame
     * shows what the card will draw on the device: the wide wordmark where the bundled square used to
     * be. If neither the stored URL nor the tolerant name lookup were consulted, the bundled Kahira
     * square would appear instead, and the frame would show it.
     */
    private fun shotMakerLogo(
        name: String,
        ar: Boolean,
        dark: Boolean,
        hostedUrl: String?,
        lookup: Map<String, String>,
        longName: Boolean = false,
    ) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mark = javaClass.classLoader!!.getResourceAsStream("hosted-kahira.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        CompanyLogoStore.lookupOverride = lookup
        CompanyLogoStore.urlBitmapOverride = { mark }
        val pkg = if (longName) tenotens.copy(
            tradeNameEn = stress.tradeNameEn, tradeNameAr = stress.tradeNameAr,
            nameStrengthEn = "1000 mg + 625 mg + 457 mg/5ml + 250 mg + 125 mg + 75 mg",
            manufacturerLogoUrl = hostedUrl,
        ) else tenotens.copy(manufacturerLogoUrl = hostedUrl)
        DetailPreviewOverride = pkg
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    DetailScreen(category = "drugs", rowNo = pkg.rowNo, productId = pkg.productId, arabic = ar)
                }
            }
        }
        rule.settleForShot()
        rule.waitUntil(5_000) { rule.onNodeWithTag("detail-maker-logo").isDisplayed() }
        rule.onRoot().captureRoboImage("dd-logo-$name.png")
    }

    /**
     * The price badge order he asked for: "ج.م" comes after the number, so on the Arabic screen the
     * currency sits to the left of the number and the number is what is read first.
     */
    private fun priceBadgeOrder(ar: Boolean) {
        DetailPreviewOverride = tenotens
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    DetailScreen(category = "drugs", rowNo = tenotens.rowNo, productId = tenotens.productId, arabic = ar)
                }
            }
        }
        rule.waitForIdle()
        val number = rule.onNodeWithTag("detail-price-number").fetchSemanticsNode().boundsInRoot
        val currency = rule.onNodeWithTag("detail-price-currency").fetchSemanticsNode().boundsInRoot
        if (ar) assertTrue("currency must sit left of the number", currency.right <= number.left + 0.5f)
        else assertTrue("currency must sit right of the number", number.right <= currency.left + 0.5f)
    }

    @Test fun arabicPriceBadgeReadsNumberThenCurrency() = priceBadgeOrder(true)

    @Test fun englishPriceBadgeReadsNumberThenCurrency() = priceBadgeOrder(false)

    /**
     * The mark the card draws now: the bundled Kahira square, as it was before this branch. He asked
     * for exactly that back ("خلي لوجو شركة القاهرة يظهر زى ماكان كده"), so these two frames are the
     * light and dark cases of the bundled mark.
     */
    @Test fun bundledMarkLight() =
        shotMakerLogo("bundled-ar-light", ar = true, dark = false, hostedUrl = null, lookup = emptyMap())

    @Test fun bundledMarkDark() =
        shotMakerLogo("bundled-ar-dark", ar = true, dark = true, hostedUrl = null, lookup = emptyMap())

    /** A square mark keeps the 96dp box; the box comes from the mark's own aspect, not a fixed size. */
    /** The maker mark's box, measured from the laid-out card: no overrides, the bundled mark only. */
    private fun logoBoxShape(): Pair<Float, Float> {
        CompanyLogoStore.lookupOverride = emptyMap()
        CompanyLogoStore.urlBitmapOverride = null
        val pkg = tenotens.copy(manufacturerLogoUrl = null)
        DetailPreviewOverride = pkg
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    DetailScreen(category = "drugs", rowNo = pkg.rowNo, productId = pkg.productId, arabic = false)
                }
            }
        }
        rule.waitForIdle()
        rule.waitUntil(5_000) { rule.onNodeWithTag("detail-maker-logo").isDisplayed() }
        val b = rule.onNodeWithTag("detail-maker-logo").fetchSemanticsNode().boundsInRoot
        return b.width to b.height
    }

    @Test fun bundledSquareKeepsTheSquareBox() {
        val (w, h) = logoBoxShape()
        assertTrue("square mark keeps the 96dp box: ${w}x$h", kotlin.math.abs(w - h) < 1f)
        assertTrue("square box is 96dp: $w", kotlin.math.abs(w - 96f) < 1f)
    }

    @Test fun tenotensLightArabic() = verifyHeaderAndMaker(true, false)
    @Test fun tenotensDarkArabic() = verifyHeaderAndMaker(true, true)
    @Test fun tenotensLightEnglish() = verifyHeaderAndMaker(false, false)
    @Test fun tenotensDarkEnglish() = verifyHeaderAndMaker(false, true)
    @Test fun arabicMakerAbsentKeepsLogoAndTag() = verifyHeaderAndMaker(true, false, noArabicMaker = true)
    @Test fun longArabicWraps() = verifyHeaderAndMaker(true, false, true)
    @Test fun longEnglishWraps() = verifyHeaderAndMaker(false, false, true)

    @Test fun lightArabicSignedIn() = shot("light-ar-signedin", ar = true, glass = false, dark = false, signedIn = true)
    @Test fun darkArabicSignedIn() = shot("dark-ar-signedin", ar = true, glass = false, dark = true, signedIn = true)
    @Test fun glassDarkArabicSignedIn() = shot("glassdark-ar-signedin", ar = true, glass = true, dark = true, signedIn = true)
    @Test fun glassLightArabicSignedIn() = shot("glasslight-ar-signedin", ar = true, glass = true, dark = false, signedIn = true)
    @Test fun lightArabicGuest() = shot("light-ar-guest", ar = true, glass = false, dark = false, signedIn = false)
    @Test fun lightEnglishSignedIn() = shot("light-en-signedin", ar = false, glass = false, dark = false, signedIn = true)
}
