package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.InteractionIngredient
import com.younes.ypharma.data.InteractionPair
import com.younes.ypharma.data.ProductInteractions
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.SelectionInteractions
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.AlternativesHitsOverride
import com.younes.ypharma.ui.screens2.AlternativesPeersOverride
import com.younes.ypharma.ui.screens2.AlternativesPickedOverride
import com.younes.ypharma.ui.screens2.AlternativesScreen
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.InteractionsFrameOverride
import com.younes.ypharma.ui.screens2.InteractionsFrameSelected
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.screens2.LasaFrameOverride
import com.younes.ypharma.ui.screens2.LasaPageScreen
import com.younes.ypharma.ui.screens2.NotificationsFrameOverride
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.screens2.SavedScreen
import com.younes.ypharma.ui.screens2.UpdatesScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The seven redesigned screens, one PNG per frame, rendered from the real composables.
 *
 * Arabic light and Arabic dark for every one of the seven, plus glass dark for the dose calculator and
 * the notifications inbox, which is the set Moa asked to see. The themes are the app's own two axes, so
 * the spec's names map like this: LIGHT = STANDARD+LIGHT, DARK = STANDARD+DARK, GLASS_DARK = GLASS+DARK.
 *
 * The data each screen would fetch is supplied through the same preview hooks the details and home
 * frames use, so a frame shows a reviewed dose, a recorded interaction, real alternatives rows, a
 * confusable pair, a filled inbox and two saved medicines instead of the empty state a harness with no
 * network always lands in. Nothing here writes to the app's data.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class SevenScreensShotTest {
    @get:Rule val rule = createComposeRule()

    private val amox = SearchIdxRow(
        category = "drugs",
        rowNo = 6467L,
        productId = "30259",
        tradeNameEn = "Augmentin 1 g Film-Coated Tablets",
        tradeNameAr = "أوجمنتين ١ جم أقراص مغلفة",
        sEn = "875 mg / 125 mg",
        subtitle = "Film-coated tablets",
        price = "139.00",
        shortFormEn = "F.C. Tab.",
        shortFormAr = "أقراص مغلفة",
        ingredientEn = "Amoxicillin + Clavulanic acid",
        ingredientAr = "أموكسيسيلين + حمض الكلافولانيك",
    )

    private val rule1 = DoseRule(
        id = 350L,
        ingredientKey = "amoxicillin",
        ingredientLabel = "Amoxicillin",
        route = "oral",
        formFilter = "suspension",
        doseUnit = "mg",
        strengthRatio = "457 mg / 5 ml",
        unitStrengthMg = 91.4,
        indicationKey = "standard",
        indicationEn = "Standard paediatric dose",
        indicationAr = "الجرعة القياسية للأطفال",
        conditionEn = "Community-acquired infection",
        conditionAr = "عدوى مكتسبة من المجتمع",
        population = "child",
        doseBasis = "per_dose",
        dosesPerDayMin = 2,
        dosesPerDayMax = 2,
        ageMinMonths = 3.0,
        ageMaxMonths = 144.0,
        ageFloorAssumed = false,
        weightMinKg = 5.0,
        weightMaxKg = 45.0,
        weightFloorKg = null,
        weightFloorNote = null,
        mgPerKgLow = 25.0,
        mgPerKgHigh = 25.0,
        fixedMgLow = null,
        fixedMgHigh = null,
        intervalHours = 12.0,
        maxDosesPerDay = 2.0,
        maxSingleMg = 1000.0,
        maxDailyMg = 2000.0,
        maxMgPerKgPerDay = null,
        freqEn = "Every 12 hours",
        freqAr = "كل ١٢ ساعة",
        noteEn = "Take with food.",
        noteAr = "يُؤخذ مع الطعام.",
        sourceTitle = "Augmentin SmPC",
        sourcePublisher = "Egyptian leaflet - Augmentin",
        sourceUrl = null,
        sourceSection = "4.2 Posology",
        sourceQuote = "The usual dose is 25 mg/kg/day in two divided doses.",
        sourceQuoteAr = "الجرعة المعتادة ٢٥ مجم/كجم/يوم مقسمة على جرعتين.",
        reviewStatus = "approved",
    )

    private val pair = InteractionPair(
        a = "Warfarin",
        b = "Aspirin",
        severity = "major",
        mechanism = "Additive bleeding risk through platelet inhibition and vitamin K antagonism.",
        management = "Avoid the combination unless a specialist prescribes it, and monitor INR closely.",
        citation = "DailyMed warfarin label [Section: 7 Drug Interactions]",
        sourceName = "DailyMed",
        sourceVersion = "v4",
        sourceSetId = null,
        evidenceLevel = "label",
    )

    @Before
    fun setUp() {
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin",
                ingredientLabel = "Amoxicillin",
                rules = listOf(rule1),
                approval = null,
                concentrationMgPerMl = 91.4,
            ),
            weightText = "18",
        )
        InteractionsFrameSelected = listOf(1L to "Warfarin 5 mg tablets", 2L to "Aspirin 81 mg tablets")
        InteractionsFrameOverride = SelectionLookup.Loaded(
            SelectionInteractions(
                products = listOf(
                    ProductInteractions(
                        productId = 1L,
                        inDataset = true,
                        ingredientCount = 1,
                        coveredCount = 1,
                        ingredients = listOf(InteractionIngredient("Warfarin", "وارفارين", true, "Warfarin")),
                        pairs = listOf(pair),
                        dataset = "DailyMed",
                        license = "CC BY 4.0",
                        attribution = "DailyMed label text, NLM",
                    ),
                    ProductInteractions(
                        productId = 2L,
                        inDataset = true,
                        ingredientCount = 1,
                        coveredCount = 1,
                        ingredients = listOf(InteractionIngredient("Aspirin", "أسبرين", true, "Aspirin")),
                        pairs = listOf(pair),
                        dataset = "DailyMed",
                        license = "CC BY 4.0",
                        attribution = "DailyMed label text, NLM",
                    ),
                ),
                pairs = emptyList(),
                unresolved = emptyList(),
                dataset = "DailyMed",
                license = "CC BY 4.0",
                attribution = "DailyMed label text, NLM",
            )
        )
        AlternativesPickedOverride = amox
        AlternativesHitsOverride = listOf(amox)
        AlternativesPeersOverride = listOf(
            CloudCatalogRepository.AltRow(
                rowNo = 7001L,
                nameEn = "Amoxil 1 g Tablets",
                nameAr = "أموكسيل ١ جم أقراص",
                formEn = "Tablets",
                formAr = "أقراص",
                price = 108.0,
                availability = null,
                sameForm = true,
                strengthEn = "875 mg / 125 mg",
                strengthAr = "٨٧٥ مجم / ١٢٥ مجم",
            ),
            CloudCatalogRepository.AltRow(
                rowNo = 7002L,
                nameEn = "Hiconcil 1 g Tablets",
                nameAr = "هايكونسيل ١ جم أقراص",
                formEn = "Tablets",
                formAr = "أقراص",
                price = 96.5,
                availability = null,
                sameForm = true,
                strengthEn = "875 mg / 125 mg",
                strengthAr = "٨٧٥ مجم / ١٢٥ مجم",
            ),
        )
        LasaFrameOverride = CloudCatalogRepository.LasaCand(
            name = "Losec",
            nameAr = "لوزيك",
            ingredient = "Omeprazole",
            key = "losec",
        ) to listOf(
            CloudCatalogRepository.LasaCand("Lasix", "لازيكس", "Furosemide", "lasix"),
            CloudCatalogRepository.LasaCand("Lopraz", "لوبراز", "Lorazepam", "lopraz"),
        )
        NotificationsFrameOverride = listOf(
            InboxItem(
                id = "n1",
                title = "تحديث جديد",
                body = "الإصدار 1.0.252 متاح الآن.",
                createdAt = "2026-12-10T15:40:00+02:00",
                unread = true,
                kind = "updates",
                target = "",
            ),
            InboxItem(
                id = "n2",
                title = "تذكير جرعة",
                body = "أوجمنتين ١ جم، الجرعة الثانية بعد ١٢ ساعة.",
                createdAt = "2026-12-10T13:05:00+02:00",
                unread = true,
                kind = "reminder",
                target = "",
            ),
            InboxItem(
                id = "n3",
                title = "رد في توك",
                body = "د. سارة ردّت على منشورك عن أموكسيسيلين.",
                createdAt = "2026-12-09T21:10:00+02:00",
                unread = false,
                kind = "talk",
                target = "",
            ),
        )
        Recents.toggleSaved(savedHit(1L, "Augmentin 1 g Film-Coated Tablets", "أوجمنتين ١ جم أقراص مغلفة"))
        Recents.toggleSaved(savedHit(2L, "Panadol Extra 500 mg Tablets", "بنادول إكسترا ٥٠٠ مجم أقراص"))
    }

    private fun savedHit(id: Long, en: String, ar: String) = SearchHit(
        entityType = EntityType.MARKET_ITEM,
        entityId = id,
        name = en,
        subtitle = "drugs",
        status = "",
        nameAr = ar,
        productId = "p$id",
    )

    @After
    fun tearDown() {
        DosePreviewOverride = null
        InteractionsFrameOverride = null
        InteractionsFrameSelected = null
        AlternativesPickedOverride = null
        AlternativesHitsOverride = null
        AlternativesPeersOverride = null
        LasaFrameOverride = null
        NotificationsFrameOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    private fun frame(name: String, style: ThemeStyle, dark: Boolean, screen: @Composable () -> Unit) {
        setTheme(style, dark)
        rule.setContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("seven-$name.png")
    }

    private fun allThemes(prefix: String, screen: @Composable () -> Unit, glassDark: Boolean = false) {
        frame("$prefix-light-ar", ThemeStyle.STANDARD, false, screen)
        frame("$prefix-dark-ar", ThemeStyle.STANDARD, true, screen)
        if (glassDark) frame("$prefix-glass-dark-ar", ThemeStyle.GLASS, true, screen)
    }

    @Test fun dose() = allThemes("dose", { DoseScreen(arabic = true) }, glassDark = true)

    @Test fun interactions() = allThemes("interactions", { InteractionsScreen(arabic = true) })

    @Test fun alternatives() = allThemes("alternatives", { AlternativesScreen(arabic = true) })

    @Test fun lookAlike() = allThemes("lasa", { LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {}) })

    @Test fun notifications() = allThemes("notifications", { NotificationsScreen(arabic = true) }, glassDark = true)

    @Test fun updates() = allThemes("updates", { UpdatesScreen(arabic = true) })

    @Test fun saved() = allThemes("saved", { SavedScreen(arabic = true, onBack = {}, onOpen = {}, onSelectTab = {}) })
}
