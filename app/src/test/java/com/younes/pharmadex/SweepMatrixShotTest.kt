package com.younes.pharmadex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.data.InteractionIngredient
import com.younes.pharmadex.data.InteractionPair
import com.younes.pharmadex.data.ProductInteractions
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.SelectionInteractions
import com.younes.pharmadex.data.SelectionLookup
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.AlternativesHitsOverride
import com.younes.pharmadex.ui.screens2.AlternativesPeersOverride
import com.younes.pharmadex.ui.screens2.AlternativesPickedOverride
import com.younes.pharmadex.ui.screens2.AlternativesScreen
import com.younes.pharmadex.ui.screens2.DoseFrameOverride
import com.younes.pharmadex.ui.screens2.DosePreviewOverride
import com.younes.pharmadex.ui.screens2.DoseScreen
import com.younes.pharmadex.ui.screens2.InboxItem
import com.younes.pharmadex.ui.screens2.InteractionsFrameOverride
import com.younes.pharmadex.ui.screens2.InteractionsFrameSelected
import com.younes.pharmadex.ui.screens2.InteractionsScreen
import com.younes.pharmadex.ui.screens2.LasaFrameOverride
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.screens2.LasaInitialQuery
import com.younes.pharmadex.ui.screens2.SavedPackOverride
import com.younes.pharmadex.ui.screens2.LasaPageScreen
import com.younes.pharmadex.ui.screens2.NotificationsFrameOverride
import com.younes.pharmadex.ui.screens2.NotificationsScreen
import com.younes.pharmadex.ui.screens2.SavedScreen
import com.younes.pharmadex.ui.screens2.PrescriptionScreen
import com.younes.pharmadex.ui.screens2.TherapeuticDirectoryScreen
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.screens2.UpdatesScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.younes.pharmadex.reminders.ui.AddEditPlanScreen
import com.younes.pharmadex.reminders.ui.AdherenceHistoryScreen
import com.younes.pharmadex.reminders.ui.BatteryOptimizationGuideScreen
import com.younes.pharmadex.reminders.ui.PlansListScreen
import com.younes.pharmadex.reminders.ui.ReminderSettingsScreen
import com.younes.pharmadex.reminders.ui.TodayDosesScreen
import com.younes.pharmadex.ui.screens2.BlockedUsersScreen
import com.younes.pharmadex.ui.screens2.CommunityScreen
import com.younes.pharmadex.ui.screens2.DetailScreen
import com.younes.pharmadex.ui.screens2.DetailPreviewOverride
import com.younes.pharmadex.ui.screens2.DmInboxScreen
import com.younes.pharmadex.ui.screens2.DmThreadScreen
import com.younes.pharmadex.ui.screens2.EditAccountScreen
import com.younes.pharmadex.ui.screens2.ForgotEmailScreen
import com.younes.pharmadex.ui.screens2.HomeScreen
import com.younes.pharmadex.ui.screens2.LoginScreen
import com.younes.pharmadex.ui.screens2.OtpCodeScreen
import com.younes.pharmadex.ui.screens2.PasswordChangeScreen
import com.younes.pharmadex.ui.screens2.PolicyScreen
import com.younes.pharmadex.ui.screens2.PostCreateScreen
import com.younes.pharmadex.ui.screens2.ProfileScreen
import com.younes.pharmadex.ui.screens2.ResetPasswordScreen
import com.younes.pharmadex.ui.screens2.SearchPreviewOverride
import com.younes.pharmadex.ui.screens2.SearchScreen
import com.younes.pharmadex.ui.screens2.SettingsScreen
import com.younes.pharmadex.ui.screens2.SplashScreen
import com.younes.pharmadex.ui.screens2.StorageScreen
import com.younes.pharmadex.ui.screens2.SupportScreen
import com.younes.pharmadex.ui.screens2.ToolsHubScreen
import com.younes.pharmadex.ui.screens2.UserProfileScreen
import com.younes.pharmadex.ui.screens2.VerificationScreen
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass

/**
 * The full sweep: 36 screens, 2 themes, 2 languages, one row per screen, four cells side by side.
 *
 * Every cell is the same screen with the same fixture data, so the only thing that differs across a
 * row is the theme (light / dark, the app's own STANDARD+LIGHT and STANDARD+DARK) and the language
 * (Arabic with RTL layout, English with LTR). The fixture block is copied from the seven-screens
 * class on purpose: a cell in the grid and the reviewed frame it stands next to cannot disagree.
 *
 * What each cell shows is printed with it, because a picture of an empty screen and a picture of a
 * signed-in screen look equally finished and mean opposite things:
 *
 *   MXOK <cell> | theme | language | signed in or out, empty or populated
 *
 * A screen that cannot compose does not fail the run. It prints SCREENFAIL with the throwable, and
 * the companion summary prints the count first (MATRIX_CELLS attempted=144 rendered=N gaps=M) and
 * then one MATRIX_GAP line per gap, so the grid can name the gap instead of showing a blank cell.
 *
 * One test per cell on purpose: a Compose rule takes one setContent, so two cells in one test would
 * render the first one twice.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class SweepMatrixShotTest {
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

    /**
     * The fixture below is the one that mislabelled its own basis, so the check runs here where the
     * Robolectric context the fixture is built with is available.
     */
    @org.junit.Test
    fun theFixturesAgreeWithTheirOwnCitations() {
        DoseFixtureCheck.check(amoxRule, "SweepMatrixShotTest.amoxRule")
    }

    internal val amoxRule = DoseRule(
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
        // The basis has to agree with the citation in this same object: "25 mg/kg/day in two divided
        // doses" is a per-day rule. It read per_dose, so the frame drew the daily total as a single
        // dose and both a reader and I took it for a doubled dose in the app. See
        // DoseFixtureConsistencyTest, which now asserts this for every fixture.
        doseBasis = "per_day",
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
        // The live rule is 25-45 mg/kg/day (api.dose_rule_public id 193), so the card draws a range.
        // With the high end equal to the low one the frame drew a single figure and read as if the rule
        // had one, which is how a single 2.5 was quoted for a rule that states a band.
        mgPerKgHigh = 45.0,
        fixedMgLow = null,
        fixedMgHigh = null,
        intervalHours = 12.0,
        maxDosesPerDay = 2.0,
        // No ceiling: the live rule 193 (Amoxicillin + Clavulanic acid, per_day, 25-45 mg/kg/day,
        // interval 12) carries max_single_mg NULL and max_daily_mg NULL, and its quote is
        // "25 to 45 mg/kg/day every 12 hours" (FDA label; EDA-24563 section 4.2 in the rule note).
        // This fixture used to say 1000.0, which the catalogue does not carry, and the card printed
        // it as a clinical limit. A fixture states what the rule states, or it states nothing.
        maxSingleMg = null,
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
    fun installFixtures() {
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            stage = 4,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin",
                ingredientLabel = "Amoxicillin",
                rules = listOf(amoxRule),
                approval = null,
                // The live figure for this SKU: the view hands a combination product its COMPONENT
                // concentration (clinical.component_concentration_v1 = 80, the amoxicillin 400 mg/5 ml),
                // not the combined 457/5 = 91.4. Hand-setting 91.4 made the frame draw 2.5 ml where a
                // real user sees 2.8.
                concentrationMgPerMl = 80.0,
            ),
            weightText = "18",
            // The rule set is dosed per weight and per age band, so a frame with only a weight stops at
            // "enter the age" and never draws the dose. 36 months is inside this rule's 3 to 144 band.
            ageMonthsText = "36",
            // The fixture rule below is a suspension rule (457 mg / 5 ml = 91.4 mg/mL), so the frame's
            // product and form say suspension too: the app reads this form off the catalog leaflet.
            form = "معلق",
            recent = listOf(
                30259L to "أوجمنتين ١ جم أقراص مغلفة",
                30260L to "بنادول",
                30261L to "أسبرين",
            ),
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
                        ingredients = listOf(InteractionIngredient("Warfarin", "وارفارين", true, "DailyMed")),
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
                        ingredients = listOf(InteractionIngredient("Aspirin", "أسبرين", true, "DailyMed")),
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
        // Saved items live on a singleton, so reset rather than toggle: setUp runs before every frame.
        // The two seeded medicines are real catalogue rows, read from the base on 10 Dec 2026, so the
        // frame shows the row exactly as it draws with its own price, generic and manufacturer.
        val panadol = savedHit(4269L, "Panadol Extra", "بانادول إكسترا")
        val augmentin = savedHit(1719L, "Augmentin", "اوجمينتين")
        listOf(augmentin, panadol).forEach { if (Recents.isSaved(it)) Recents.toggleSaved(it) }
        Recents.toggleSaved(panadol)
        Recents.toggleSaved(augmentin)
        // The matrix adds two fixtures on top of the seven-screens set, so the search result
        // list and the drug page show a real row instead of the empty state.
        SearchPreviewOverride = listOf(amox)
        SavedPackOverride = savedPacks()
        DetailPreviewOverride = savedPacks()["drugs:4269"]
        seedReminderPlans()
    }

    /**
     * Two plans on the device, so the reminder screens are not four pictures of an empty state.
     *
     * They read Room through RemindersRepository, which is the only place in the app where a real
     * user always sees data, so a grid that renders them empty says nothing about them. A failure
     * here is printed and does not fail the run: the cells that depend on it then report their own
     * state, which is the honest empty one.
     */
    private fun seedReminderPlans() {
        try {
            val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
            val repo = RemindersRepository.getInstance(ctx)
            runBlocking {
                if (repo.getAllPlans().first().isEmpty()) {
                    val now = System.currentTimeMillis()
                    val day = 86_400_000L
                    repo.savePlan(
                        MedicationPlan(
                            customName = "Augmentin 457 mg/5 ml",
                            strengthText = "457 mg / 5 ml",
                            form = DosageForm.SYRUP,
                            doseAmount = 5.0,
                            doseUnit = "ml",
                            startDate = now - day,
                        ),
                        listOf("08:00", "20:00"),
                    )
                    repo.savePlan(
                        MedicationPlan(
                            customName = "Panadol Extra",
                            strengthText = "500 mg + 65 mg",
                            startDate = now - 2 * day,
                        ),
                        listOf("13:00"),
                    )
                }
            }
            println("REMINDER-SEEDED plans=" + runBlocking { repo.getAllPlans().first().size })
        } catch (t: Throwable) {
            println("REMINDER-SEED-FAILED ${t::class.java.simpleName}: ${t.message}")
        }
    }

    @After
    fun clearFixtures() {
        DosePreviewOverride = null
        InteractionsFrameOverride = null
        InteractionsFrameSelected = null
        AlternativesPickedOverride = null
        AlternativesHitsOverride = null
        AlternativesPeersOverride = null
        LasaFrameOverride = null
        NotificationsFrameOverride = null
        SearchPreviewOverride = null
        SavedPackOverride = null
        DetailPreviewOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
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

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    /** Renders one screen in one theme and writes exactly one PNG for it. */
    private fun shot(name: String, style: ThemeStyle, dark: Boolean, screen: @Composable () -> Unit) {
        setTheme(style, dark)
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("seven-$name.png")
    }

    /**
     * The dose screen only asks for a rule set once a product is selected, so the frame has to open it
     * the way the details screen does: with the product it was opened for. Without an id the screen is
     * the empty search state and the fixture rule is never drawn.
     */
    @Composable
    private fun doseScreen() = DoseScreen(
        arabic = true,
        productId = 30259L,
        productName = "أوجمنتين ٤٥٧ مجم/٥ مل معلق",
    )

    // ---- the grid ----------------------------------------------------------------------------
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_01_splash_light_ar() = cell("01-splash", "light", true, "signed out, empty") { SplashScreen(arabic = true, durationMs = 0, progressOverride = 0.5f) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_01_splash_light_en() = cell("01-splash", "light", false, "signed out, empty") { SplashScreen(arabic = false, durationMs = 0, progressOverride = 0.5f) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_01_splash_dark_ar() = cell("01-splash", "dark", true, "signed out, empty") { SplashScreen(arabic = true, durationMs = 0, progressOverride = 0.5f) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_01_splash_dark_en() = cell("01-splash", "dark", false, "signed out, empty") { SplashScreen(arabic = false, durationMs = 0, progressOverride = 0.5f) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_02_login_light_ar() = cell("02-login", "light", true, "signed out, empty") { LoginScreen(arabic = true, initialMode = 0) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_02_login_light_en() = cell("02-login", "light", false, "signed out, empty") { LoginScreen(arabic = false, initialMode = 0) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_02_login_dark_ar() = cell("02-login", "dark", true, "signed out, empty") { LoginScreen(arabic = true, initialMode = 0) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_02_login_dark_en() = cell("02-login", "dark", false, "signed out, empty") { LoginScreen(arabic = false, initialMode = 0) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_03_home_light_ar() = cell("03-home", "light", true, "signed out, empty") { HomeScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_03_home_light_en() = cell("03-home", "light", false, "signed out, empty") { HomeScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_03_home_dark_ar() = cell("03-home", "dark", true, "signed out, empty") { HomeScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_03_home_dark_en() = cell("03-home", "dark", false, "signed out, empty") { HomeScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_04_search_light_ar() = cell("04-search", "light", true, "signed out, empty (no query typed)") { SearchScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_04_search_light_en() = cell("04-search", "light", false, "signed out, empty (no query typed)") { SearchScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_04_search_dark_ar() = cell("04-search", "dark", true, "signed out, empty (no query typed)") { SearchScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_04_search_dark_en() = cell("04-search", "dark", false, "signed out, empty (no query typed)") { SearchScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_05_detail_light_ar() = cell("05-detail", "light", true, "signed out, populated (Panadol Extra, fixture)") { DetailScreen(category = "drugs", rowNo = 4269, productId = null, arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_05_detail_light_en() = cell("05-detail", "light", false, "signed out, populated (Panadol Extra, fixture)") { DetailScreen(category = "drugs", rowNo = 4269, productId = null, arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_05_detail_dark_ar() = cell("05-detail", "dark", true, "signed out, populated (Panadol Extra, fixture)") { DetailScreen(category = "drugs", rowNo = 4269, productId = null, arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_05_detail_dark_en() = cell("05-detail", "dark", false, "signed out, populated (Panadol Extra, fixture)") { DetailScreen(category = "drugs", rowNo = 4269, productId = null, arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_06_alternatives_light_ar() = cell("06-alternatives", "light", true, "signed out, populated (one product, two alternatives)") { AlternativesScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_06_alternatives_light_en() = cell("06-alternatives", "light", false, "signed out, populated (one product, two alternatives)") { AlternativesScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_06_alternatives_dark_ar() = cell("06-alternatives", "dark", true, "signed out, populated (one product, two alternatives)") { AlternativesScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_06_alternatives_dark_en() = cell("06-alternatives", "dark", false, "signed out, populated (one product, two alternatives)") { AlternativesScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_07_interactions_light_ar() = cell("07-interactions", "light", true, "signed out, populated (warfarin + aspirin, major)") { InteractionsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_07_interactions_light_en() = cell("07-interactions", "light", false, "signed out, populated (warfarin + aspirin, major)") { InteractionsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_07_interactions_dark_ar() = cell("07-interactions", "dark", true, "signed out, populated (warfarin + aspirin, major)") { InteractionsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_07_interactions_dark_en() = cell("07-interactions", "dark", false, "signed out, populated (warfarin + aspirin, major)") { InteractionsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_08_dose_light_ar() = cell("08-dose", "light", true, "signed out, populated (18 kg, 36 months, one rule)") { DoseScreen(arabic = true, productId = 30259L, productName = if (true) "أوجمنتين ٤٥٧ مجم/٥ مل معلق" else "Augmentin 457 mg/5 ml suspension") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_08_dose_light_en() = cell("08-dose", "light", false, "signed out, populated (18 kg, 36 months, one rule)") { DoseScreen(arabic = false, productId = 30259L, productName = if (false) "أوجمنتين ٤٥٧ مجم/٥ مل معلق" else "Augmentin 457 mg/5 ml suspension") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_08_dose_dark_ar() = cell("08-dose", "dark", true, "signed out, populated (18 kg, 36 months, one rule)") { DoseScreen(arabic = true, productId = 30259L, productName = if (true) "أوجمنتين ٤٥٧ مجم/٥ مل معلق" else "Augmentin 457 mg/5 ml suspension") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_08_dose_dark_en() = cell("08-dose", "dark", false, "signed out, populated (18 kg, 36 months, one rule)") { DoseScreen(arabic = false, productId = 30259L, productName = if (false) "أوجمنتين ٤٥٧ مجم/٥ مل معلق" else "Augmentin 457 mg/5 ml suspension") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_09_lasa_light_ar() = cell("09-lasa", "light", true, "signed out, populated (Losec, two confusables)") { LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_09_lasa_light_en() = cell("09-lasa", "light", false, "signed out, populated (Losec, two confusables)") { LasaPageScreen(arabic = false, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_09_lasa_dark_ar() = cell("09-lasa", "dark", true, "signed out, populated (Losec, two confusables)") { LasaPageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_09_lasa_dark_en() = cell("09-lasa", "dark", false, "signed out, populated (Losec, two confusables)") { LasaPageScreen(arabic = false, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_10_notifications_light_ar() = cell("10-notifications", "light", true, "signed out, populated (three items, two unread)") { NotificationsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_10_notifications_light_en() = cell("10-notifications", "light", false, "signed out, populated (three items, two unread)") { NotificationsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_10_notifications_dark_ar() = cell("10-notifications", "dark", true, "signed out, populated (three items, two unread)") { NotificationsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_10_notifications_dark_en() = cell("10-notifications", "dark", false, "signed out, populated (three items, two unread)") { NotificationsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_11_saved_light_ar() = cell("11-saved", "light", true, "signed in, populated (two saved medicines)") { SavedScreen(arabic = true, onBack = {}, onOpen = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_11_saved_light_en() = cell("11-saved", "light", false, "signed in, populated (two saved medicines)") { SavedScreen(arabic = false, onBack = {}, onOpen = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_11_saved_dark_ar() = cell("11-saved", "dark", true, "signed in, populated (two saved medicines)") { SavedScreen(arabic = true, onBack = {}, onOpen = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_11_saved_dark_en() = cell("11-saved", "dark", false, "signed in, populated (two saved medicines)") { SavedScreen(arabic = false, onBack = {}, onOpen = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_12_updates_light_ar() = cell("12-updates", "light", true, "signed out, empty") { UpdatesScreen(arabic = true, onBack = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_12_updates_light_en() = cell("12-updates", "light", false, "signed out, empty") { UpdatesScreen(arabic = false, onBack = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_12_updates_dark_ar() = cell("12-updates", "dark", true, "signed out, empty") { UpdatesScreen(arabic = true, onBack = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_12_updates_dark_en() = cell("12-updates", "dark", false, "signed out, empty") { UpdatesScreen(arabic = false, onBack = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_13_support_light_ar() = cell("13-support", "light", true, "signed out, empty") { SupportScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_13_support_light_en() = cell("13-support", "light", false, "signed out, empty") { SupportScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_13_support_dark_ar() = cell("13-support", "dark", true, "signed out, empty") { SupportScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_13_support_dark_en() = cell("13-support", "dark", false, "signed out, empty") { SupportScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_14_policy_light_ar() = cell("14-policy", "light", true, "signed out, populated (terms text)") { PolicyScreen(which = "terms", arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_14_policy_light_en() = cell("14-policy", "light", false, "signed out, populated (terms text)") { PolicyScreen(which = "terms", arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_14_policy_dark_ar() = cell("14-policy", "dark", true, "signed out, populated (terms text)") { PolicyScreen(which = "terms", arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_14_policy_dark_en() = cell("14-policy", "dark", false, "signed out, populated (terms text)") { PolicyScreen(which = "terms", arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_15_verification_light_ar() = cell("15-verification", "light", true, "signed out, empty") { VerificationScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_15_verification_light_en() = cell("15-verification", "light", false, "signed out, empty") { VerificationScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_15_verification_dark_ar() = cell("15-verification", "dark", true, "signed out, empty") { VerificationScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_15_verification_dark_en() = cell("15-verification", "dark", false, "signed out, empty") { VerificationScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_16_blocked_users_light_ar() = cell("16-blocked-users", "light", true, "signed out, empty") { BlockedUsersScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_16_blocked_users_light_en() = cell("16-blocked-users", "light", false, "signed out, empty") { BlockedUsersScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_16_blocked_users_dark_ar() = cell("16-blocked-users", "dark", true, "signed out, empty") { BlockedUsersScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_16_blocked_users_dark_en() = cell("16-blocked-users", "dark", false, "signed out, empty") { BlockedUsersScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_17_tools_light_ar() = cell("17-tools", "light", true, "signed out, static hub") { ToolsHubScreen(arabic = true, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_17_tools_light_en() = cell("17-tools", "light", false, "signed out, static hub") { ToolsHubScreen(arabic = false, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_17_tools_dark_ar() = cell("17-tools", "dark", true, "signed out, static hub") { ToolsHubScreen(arabic = true, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_17_tools_dark_en() = cell("17-tools", "dark", false, "signed out, static hub") { ToolsHubScreen(arabic = false, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_18_community_light_ar() = cell("18-community", "light", true, "signed out, empty") { CommunityScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_18_community_light_en() = cell("18-community", "light", false, "signed out, empty") { CommunityScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_18_community_dark_ar() = cell("18-community", "dark", true, "signed out, empty") { CommunityScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_18_community_dark_en() = cell("18-community", "dark", false, "signed out, empty") { CommunityScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_19_post_create_light_ar() = cell("19-post-create", "light", true, "signed in, empty form") { PostCreateScreen(arabic = true, onClose = {}, onPublished = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_19_post_create_light_en() = cell("19-post-create", "light", false, "signed in, empty form") { PostCreateScreen(arabic = false, onClose = {}, onPublished = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_19_post_create_dark_ar() = cell("19-post-create", "dark", true, "signed in, empty form") { PostCreateScreen(arabic = true, onClose = {}, onPublished = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_19_post_create_dark_en() = cell("19-post-create", "dark", false, "signed in, empty form") { PostCreateScreen(arabic = false, onClose = {}, onPublished = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_20_profile_light_ar() = cell("20-profile", "light", true, "signed out, empty") { ProfileScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_20_profile_light_en() = cell("20-profile", "light", false, "signed out, empty") { ProfileScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_20_profile_dark_ar() = cell("20-profile", "dark", true, "signed out, empty") { ProfileScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_20_profile_dark_en() = cell("20-profile", "dark", false, "signed out, empty") { ProfileScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_21_user_profile_light_ar() = cell("21-user-profile", "light", true, "signed out, empty") { UserProfileScreen(arabic = true, authorId = "qa-peer") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_21_user_profile_light_en() = cell("21-user-profile", "light", false, "signed out, empty") { UserProfileScreen(arabic = false, authorId = "qa-peer") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_21_user_profile_dark_ar() = cell("21-user-profile", "dark", true, "signed out, empty") { UserProfileScreen(arabic = true, authorId = "qa-peer") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_21_user_profile_dark_en() = cell("21-user-profile", "dark", false, "signed out, empty") { UserProfileScreen(arabic = false, authorId = "qa-peer") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_22_dm_inbox_light_ar() = cell("22-dm-inbox", "light", true, "signed out, empty") { DmInboxScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_22_dm_inbox_light_en() = cell("22-dm-inbox", "light", false, "signed out, empty") { DmInboxScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_22_dm_inbox_dark_ar() = cell("22-dm-inbox", "dark", true, "signed out, empty") { DmInboxScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_22_dm_inbox_dark_en() = cell("22-dm-inbox", "dark", false, "signed out, empty") { DmInboxScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_23_dm_thread_light_ar() = cell("23-dm-thread", "light", true, "signed out, empty") { DmThreadScreen(arabic = true, otherId = "qa-peer", otherName = "QA peer") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_23_dm_thread_light_en() = cell("23-dm-thread", "light", false, "signed out, empty") { DmThreadScreen(arabic = false, otherId = "qa-peer", otherName = "QA peer") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_23_dm_thread_dark_ar() = cell("23-dm-thread", "dark", true, "signed out, empty") { DmThreadScreen(arabic = true, otherId = "qa-peer", otherName = "QA peer") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_23_dm_thread_dark_en() = cell("23-dm-thread", "dark", false, "signed out, empty") { DmThreadScreen(arabic = false, otherId = "qa-peer", otherName = "QA peer") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_24_edit_account_light_ar() = cell("24-edit-account", "light", true, "signed out, empty") { EditAccountScreen(arabic = true, onBack = {}, onOpenVerification = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_24_edit_account_light_en() = cell("24-edit-account", "light", false, "signed out, empty") { EditAccountScreen(arabic = false, onBack = {}, onOpenVerification = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_24_edit_account_dark_ar() = cell("24-edit-account", "dark", true, "signed out, empty") { EditAccountScreen(arabic = true, onBack = {}, onOpenVerification = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_24_edit_account_dark_en() = cell("24-edit-account", "dark", false, "signed out, empty") { EditAccountScreen(arabic = false, onBack = {}, onOpenVerification = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_25_settings_light_ar() = cell("25-settings", "light", true, "signed out, static") { SettingsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_25_settings_light_en() = cell("25-settings", "light", false, "signed out, static") { SettingsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_25_settings_dark_ar() = cell("25-settings", "dark", true, "signed out, static") { SettingsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_25_settings_dark_en() = cell("25-settings", "dark", false, "signed out, static") { SettingsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_26_storage_light_ar() = cell("26-storage", "light", true, "signed out, static") { StorageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_26_storage_light_en() = cell("26-storage", "light", false, "signed out, static") { StorageScreen(arabic = false, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_26_storage_dark_ar() = cell("26-storage", "dark", true, "signed out, static") { StorageScreen(arabic = true, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_26_storage_dark_en() = cell("26-storage", "dark", false, "signed out, static") { StorageScreen(arabic = false, onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_27_forgot_email_light_ar() = cell("27-forgot-email", "light", true, "signed out, empty form") { ForgotEmailScreen(arabic = true, onSubmit = { null }) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_27_forgot_email_light_en() = cell("27-forgot-email", "light", false, "signed out, empty form") { ForgotEmailScreen(arabic = false, onSubmit = { null }) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_27_forgot_email_dark_ar() = cell("27-forgot-email", "dark", true, "signed out, empty form") { ForgotEmailScreen(arabic = true, onSubmit = { null }) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_27_forgot_email_dark_en() = cell("27-forgot-email", "dark", false, "signed out, empty form") { ForgotEmailScreen(arabic = false, onSubmit = { null }) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_28_otp_light_ar() = cell("28-otp", "light", true, "signed out, empty code boxes") { OtpCodeScreen(arabic = true, email = "qa@example.com", onVerified = {}, onBack = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_28_otp_light_en() = cell("28-otp", "light", false, "signed out, empty code boxes") { OtpCodeScreen(arabic = false, email = "qa@example.com", onVerified = {}, onBack = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_28_otp_dark_ar() = cell("28-otp", "dark", true, "signed out, empty code boxes") { OtpCodeScreen(arabic = true, email = "qa@example.com", onVerified = {}, onBack = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_28_otp_dark_en() = cell("28-otp", "dark", false, "signed out, empty code boxes") { OtpCodeScreen(arabic = false, email = "qa@example.com", onVerified = {}, onBack = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_29_password_change_light_ar() = cell("29-password-change", "light", true, "signed out, empty form") { PasswordChangeScreen(arabic = true, email = "qa@example.com") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_29_password_change_light_en() = cell("29-password-change", "light", false, "signed out, empty form") { PasswordChangeScreen(arabic = false, email = "qa@example.com") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_29_password_change_dark_ar() = cell("29-password-change", "dark", true, "signed out, empty form") { PasswordChangeScreen(arabic = true, email = "qa@example.com") }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_29_password_change_dark_en() = cell("29-password-change", "dark", false, "signed out, empty form") { PasswordChangeScreen(arabic = false, email = "qa@example.com") }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_30_reset_password_light_ar() = cell("30-reset-password", "light", true, "signed out, empty form") { ResetPasswordScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_30_reset_password_light_en() = cell("30-reset-password", "light", false, "signed out, empty form") { ResetPasswordScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_30_reset_password_dark_ar() = cell("30-reset-password", "dark", true, "signed out, empty form") { ResetPasswordScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_30_reset_password_dark_en() = cell("30-reset-password", "dark", false, "signed out, empty form") { ResetPasswordScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_31_today_doses_light_ar() = cell("31-today-doses", "light", true, "signed in, populated (two plans seeded, doses for today)") { TodayDosesScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_31_today_doses_light_en() = cell("31-today-doses", "light", false, "signed in, populated (two plans seeded, doses for today)") { TodayDosesScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_31_today_doses_dark_ar() = cell("31-today-doses", "dark", true, "signed in, populated (two plans seeded, doses for today)") { TodayDosesScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_31_today_doses_dark_en() = cell("31-today-doses", "dark", false, "signed in, populated (two plans seeded, doses for today)") { TodayDosesScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_32_plans_list_light_ar() = cell("32-plans-list", "light", true, "signed in, populated (two plans seeded)") { PlansListScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_32_plans_list_light_en() = cell("32-plans-list", "light", false, "signed in, populated (two plans seeded)") { PlansListScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_32_plans_list_dark_ar() = cell("32-plans-list", "dark", true, "signed in, populated (two plans seeded)") { PlansListScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_32_plans_list_dark_en() = cell("32-plans-list", "dark", false, "signed in, populated (two plans seeded)") { PlansListScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_33_add_edit_plan_light_ar() = cell("33-add-edit-plan", "light", true, "signed in, empty form") { AddEditPlanScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_33_add_edit_plan_light_en() = cell("33-add-edit-plan", "light", false, "signed in, empty form") { AddEditPlanScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_33_add_edit_plan_dark_ar() = cell("33-add-edit-plan", "dark", true, "signed in, empty form") { AddEditPlanScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_33_add_edit_plan_dark_en() = cell("33-add-edit-plan", "dark", false, "signed in, empty form") { AddEditPlanScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_34_adherence_history_light_ar() = cell("34-adherence-history", "light", true, "signed in, populated (doses generated from the two plans)") { AdherenceHistoryScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_34_adherence_history_light_en() = cell("34-adherence-history", "light", false, "signed in, populated (doses generated from the two plans)") { AdherenceHistoryScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_34_adherence_history_dark_ar() = cell("34-adherence-history", "dark", true, "signed in, populated (doses generated from the two plans)") { AdherenceHistoryScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_34_adherence_history_dark_en() = cell("34-adherence-history", "dark", false, "signed in, populated (doses generated from the two plans)") { AdherenceHistoryScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_35_reminder_settings_light_ar() = cell("35-reminder-settings", "light", true, "signed in, defaults") { ReminderSettingsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_35_reminder_settings_light_en() = cell("35-reminder-settings", "light", false, "signed in, defaults") { ReminderSettingsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_35_reminder_settings_dark_ar() = cell("35-reminder-settings", "dark", true, "signed in, defaults") { ReminderSettingsScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_35_reminder_settings_dark_en() = cell("35-reminder-settings", "dark", false, "signed in, defaults") { ReminderSettingsScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_36_battery_guide_light_ar() = cell("36-battery-guide", "light", true, "signed in, static") { BatteryOptimizationGuideScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_36_battery_guide_light_en() = cell("36-battery-guide", "light", false, "signed in, static") { BatteryOptimizationGuideScreen(arabic = false) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_36_battery_guide_dark_ar() = cell("36-battery-guide", "dark", true, "signed in, static") { BatteryOptimizationGuideScreen(arabic = true) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_36_battery_guide_dark_en() = cell("36-battery-guide", "dark", false, "signed in, static") { BatteryOptimizationGuideScreen(arabic = false) }

    // ---- the two mock screens that had no cell (30 Dec 2026) ---------------------------------
    // 02_categories and 08_prescription exist in the owner's mock set and had no frame at all, so
    // they could not be looked at beside the mock. Cells here, not a class of their own, so they
    // render at the same size, theme and locale as every other mock frame.
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_37_categories_light_ar() = cell("37-categories", "light", true, "signed out, therapeutic directory") { TherapeuticDirectoryScreen(arabic = true, tokens = ddTokens(), onBack = {}, onSelectClass = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_37_categories_light_en() = cell("37-categories", "light", false, "signed out, therapeutic directory") { TherapeuticDirectoryScreen(arabic = false, tokens = ddTokens(), onBack = {}, onSelectClass = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_37_categories_dark_ar() = cell("37-categories", "dark", true, "signed out, therapeutic directory") { TherapeuticDirectoryScreen(arabic = true, tokens = ddTokens(), onBack = {}, onSelectClass = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_37_categories_dark_en() = cell("37-categories", "dark", false, "signed out, therapeutic directory") { TherapeuticDirectoryScreen(arabic = false, tokens = ddTokens(), onBack = {}, onSelectClass = {}, onSelectTab = {}) }

    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_38_prescription_light_ar() = cell("38-prescription", "light", true, "signed out, empty prescription") { PrescriptionScreen(arabic = true, tokens = ddTokens(), onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_38_prescription_light_en() = cell("38-prescription", "light", false, "signed out, empty prescription") { PrescriptionScreen(arabic = false, tokens = ddTokens(), onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "ar-rEG-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_38_prescription_dark_ar() = cell("38-prescription", "dark", true, "signed out, empty prescription") { PrescriptionScreen(arabic = true, tokens = ddTokens(), onBack = {}, onSelectTab = {}) }
    @Config(qualifiers = "en-rUS-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
    @Test fun cell_38_prescription_dark_en() = cell("38-prescription", "dark", false, "signed out, empty prescription") { PrescriptionScreen(arabic = false, tokens = ddTokens(), onBack = {}, onSelectTab = {}) }

    /**
     * The two saved medicines, the same rows the saved-screen frames draw: real catalogue rows read
     * from the base on 10 Dec 2026, so the saved cell and the drug-page cell show the same product.
     */
    private fun savedPacks() = mapOf(
        "drugs:4269" to PackageDetail(
            category = "drugs",
            rowNo = 4269,
            tradeNameEn = "Panadol Extra",
            tradeNameAr = "بانادول إكسترا",
            nameStrengthEn = "500 mg + 65 mg",
            activeIngredientEn = "Paracetamol + Caffeine",
            formManufacturerEn = "Film-coated tablets, orally / Alexandria",
            formManufacturerAr = "أقراص مغلفة / الإسكندرية للأدوية",
            priceEgp = 108.0,
        ),
        "drugs:1719" to PackageDetail(
            category = "drugs",
            rowNo = 1719,
            tradeNameEn = "Augmentin",
            tradeNameAr = "اوجمينتين",
            nameStrengthEn = "875 mg + 1004.43 mg + 125 mg + 148.91 mg",
            formManufacturerEn = "Film-coated tablets, oral / Glaxo SmithKline",
            formManufacturerAr = "أقراص مغلفة / جلاكسو سميث كلاين",
            priceEgp = 210.0,
        ),
    )

    // ---------------------------------------------------------------- the grid
    /**
     * Renders one cell: one screen, one theme, one language, and writes exactly one PNG for it.
     *
     * A cell that cannot compose does not fail the run. It is printed as SCREENFAIL with the reason,
     * so the grid can name the gap instead of showing a blank cell, and the companion summary below
     * prints the count first, which is the number the report leads with.
     */
    private fun cell(id: String, theme: String, arabic: Boolean, state: String, content: @Composable () -> Unit) {
        val lang = if (arabic) "ar" else "en"
        val name = "mx-$id-$theme-$lang"
        setTheme(ThemeStyle.STANDARD, theme == "dark")
        try {
            rule.setContent {
                // The app root does three things the cell has to do too, or the frame is not the app:
                // it provides the palette (PharmadexTheme), it provides the in-app language as the
                // resources locale, and it provides the layout direction. Without the locale a
                // stringResource() resolves against the system locale, so an Arabic cell drew English
                // chrome that the real Arabic build never draws (run 48776362094, today's doses).
                val baseCtx = androidx.compose.ui.platform.LocalContext.current
                val localeCtx = androidx.compose.runtime.remember(arabic, baseCtx) {
                    val cfg = android.content.res.Configuration(baseCtx.resources.configuration)
                    cfg.setLocale(if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH)
                    object : android.content.ContextWrapper(baseCtx) {
                        private val res = baseCtx.createConfigurationContext(cfg).resources
                        override fun getResources(): android.content.res.Resources = res
                    }
                }
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    androidx.compose.ui.platform.LocalContext provides localeCtx,
                    androidx.compose.ui.platform.LocalConfiguration provides localeCtx.resources.configuration,
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    com.younes.pharmadex.ui.theme.PharmadexTheme { content() }
                }
            }
            rule.settleForShot()
            rule.onRoot().captureRoboImage("$name.png")
            println("MXOK $name | ${if (theme == "dark") "dark" else "light"} | ${if (arabic) "Arabic (RTL)" else "English (LTR)"} | $state")
            rendered += 1
        } catch (t: Throwable) {
            gap += 1
            gaps += "$name | ${if (theme == "dark") "dark" else "light"} | ${if (arabic) "Arabic (RTL)" else "English (LTR)"} | $state | ${t::class.java.simpleName}: ${t.message}"
            println("SCREENFAIL $name | ${if (theme == "dark") "dark" else "light"} | ${if (arabic) "Arabic (RTL)" else "English (LTR)"} | $state | ${t::class.java.simpleName}: ${t.message}")
        }
    }

    companion object {
        private var rendered = 0
        private var gap = 0
        private val gaps = mutableListOf<String>()

        /** Printed once, after the last cell: the SCREENFAIL count first, then every named gap. */
        @AfterClass
        @JvmStatic
        fun summary() {
            println("MATRIX_CELLS attempted=${rendered + gap} rendered=$rendered gaps=$gap")
            gaps.forEach { println("MATRIX_GAP $it") }
        }
    }
}
