package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.DoseFrameOverride
import com.younes.ypharma.ui.screens2.DosePreviewOverride
import com.younes.ypharma.ui.screens2.DoseScreen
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
 * The mockup's four stages, one frame each.
 *
 * Stage 1 is seeded with the mockup's own three medicines so the list can be read against the HTML
 * it was drawn from: a syrup, a tablet, and a combination syrup, each with the methods the pack
 * records for it. Stages 2 to 4 are added as they are built.
 */

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class DoseStagesShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        DosePreviewOverride = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun cetamolSyrup() = SearchIdxRow(
        category = "drugs",
        rowNo = 11L,
        productId = "p-cetamol-syrup",
        tradeNameEn = "Cetamol Syrup",
        tradeNameAr = "سيتامول شراب",
        shortFormEn = "Oral suspension",
        shortFormAr = "شراب فموي",
        companyEn = "Medical Union",
        companyAr = "الاتحاد الطبي",
        ingredientEn = "Paracetamol",
        ingredientAr = "باراسيتامول",
    )

    private fun cetamolTab() = SearchIdxRow(
        category = "drugs",
        rowNo = 12L,
        productId = "p-cetamol-tab",
        tradeNameEn = "Cetamol 500 mg",
        tradeNameAr = "سيتامول 500 مجم",
        shortFormEn = "Tablet",
        shortFormAr = "قرص",
        companyEn = "Medical Union",
        companyAr = "الاتحاد الطبي",
        ingredientEn = "Paracetamol",
        ingredientAr = "باراسيتامول",
    )

    private fun augmentin() = SearchIdxRow(
        category = "drugs",
        rowNo = 13L,
        productId = "p-augmentin",
        tradeNameEn = "Augmentin 457",
        tradeNameAr = "أوجمنتين 457 شراب",
        shortFormEn = "Oral suspension",
        shortFormAr = "شراب فموي",
        companyEn = "GSK",
        companyAr = "جلاكسو",
        ingredientEn = "Amoxicillin + Clavulanic acid",
        ingredientAr = "أموكسيسيلين + كلافولانيك",
    )

private fun aug193Rule(formFilter: String = "oral_liquid", unitStrengthMg: Double? = null) = DoseRule(
    id = 193,
    ingredientKey = "amoxicillin_clavulanate",
    ingredientLabel = "Amoxicillin + Clavulanic acid",
    route = "oral",
    formFilter = formFilter,
    doseUnit = "mg",
    strengthRatio = null,
    unitStrengthMg = unitStrengthMg,
    indicationKey = "bacterial_infection_7to1",
    indicationEn = "Susceptible bacterial infection, 7:1 formulation",
    indicationAr = "عدوى بكتيرية حساسة، تركيبة ٧:١",
    conditionEn = null,
    conditionAr = null,
    population = "child",
    doseBasis = "per_day",
    dosesPerDayMin = 2,
    dosesPerDayMax = 2,
    ageMinMonths = 3.0,
    ageMaxMonths = null,
    ageFloorAssumed = false,
    weightMinKg = null,
    weightMaxKg = null,
    weightFloorKg = null,
    weightFloorNote = null,
    mgPerKgLow = 25.0,
    mgPerKgHigh = 45.0,
    fixedMgLow = null,
    fixedMgHigh = null,
    intervalHours = null,
    maxDosesPerDay = null,
    maxSingleMg = null,
    maxDailyMg = null,
    maxMgPerKgPerDay = null,
    freqEn = "25 to 45 mg/kg per day of the amoxicillin component, divided every 12 hours",
    freqAr = null,
    noteEn = null,
    noteAr = null,
    sourceTitle = "Egyptian leaflet - AUGMENTIN 457 mg/5 ml (EDA 24563)",
    sourcePublisher = "Augmentin 457 mg/5 ml powder for oral suspension",
    sourceUrl = null,
    sourceSection = "4.2 Posology and method of administration",
    sourceQuote = "Lower Dose: 25 mg/3.6 mg/kg/day to 45 mg/6.4 mg/kg/day given as two divided doses",
    sourceQuoteAr = null,
    reviewStatus = "approved",
)

    private fun augTablet() = aug193Rule(formFilter = "oral_solid", unitStrengthMg = 500.0)

    @Test
    fun stage2Light() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(aug193Rule()),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
            stage = 2,
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-stage2-ar-light.png")
    }

    @Test
    fun stage2BeforeTap() {
        shootStage2(method = null, name = "dose-stage2-before-tap.png")
    }

    @Test
    fun stage2AfterTap() {
        shootStage2(method = "weight", name = "dose-stage2-after-tap.png")
    }

    private fun shootStage2(method: String?, name: String) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(aug193Rule()),
                approval = null,
            ),
            form = "Oral suspension",
            stage = 2,
            method = method,
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage(name)
    }

    @Test
    fun stage4Tablet() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(augTablet()),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Tablet",
            stage = 4,
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-stage4-tablet.png")
    }

    @Test fun stage1Dark() = shootDark(1, "dose-stage1-dark.png", method = null)
    @Test fun stage2Dark() = shootDark(2, "dose-stage2-dark.png", method = "weight")
    @Test fun stage3Dark() = shootDark(3, "dose-stage3-dark.png", method = "weight")
    @Test fun stage4Dark() = shootDark(4, "dose-stage4-dark.png", method = "weight")

    /** The same stages in the dark theme: he switches themes, so every stage is checked in both. */
    private fun shootDark(stageNo: Int, name: String, method: String?) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.DARK
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(aug193Rule()),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
            stage = stageNo,
            method = method,
            searchResults = if (stageNo == 1) listOf(cetamolSyrup(), cetamolTab(), augmentin()) else emptyList(),
            methodKeys = if (stageNo == 1) mapOf(11L to listOf("weight", "age"), 12L to listOf("weight", "age"), 13L to listOf("weight")) else emptyMap(),
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = if (stageNo == 1) null else 3431L, productName = if (stageNo == 1) null else "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage(name)
    }

    @Test
    fun stage3Light() {
        shootStage(3, "dose-stage3-ar-light.png")
    }

    @Test
    fun stage4Light() {
        shootStage(4, "dose-stage4-ar-light.png")
    }

    @Test
    fun genericAnswer() {
        // The answer the live pack can actually give for almost every product: the file's own rows,
        // its own computed figure where it has one, its own sentence where it does not.
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        fun row(
            id: String,
            popAr: String?,
            text: String?,
            freq: String?,
            value: com.younes.ypharma.data.DoseValue,
            usable: Boolean = true,
        ) = com.younes.ypharma.data.GenericDoseRule(
            doseId = id,
            ingredientCode = "YP-ING-0009",
            ingredientNameAr = "أموكسيسيلين",
            ingredientNameEn = "Amoxicillin",
            population = "adult",
            populationAr = popAr,
            indication = "Upper respiratory tract infection",
            calcMethod = "fixed",
            calcMethodAr = null,
            ageMin = 18.0,
            ageMax = null,
            ageUnit = "year",
            weightMinKg = null,
            weightMaxKg = null,
            doseText = text,
            dosePerKg = null,
            frequencyText = freq,
            maxSingleText = null,
            maxDailyText = null,
            routeForm = "oral",
            sourceName = "drugs.com",
            sourceUrl = "https://example.invalid/a",
            note = null,
            usable = usable,
            status = "available",
            doseValue = value,
        )
        val product = com.younes.ypharma.data.ProductDose(
            ypMed = "YP-MED-00001",
            tradeNameAr = "أوجمنتين",
            tradeNameEn = "Augmentin",
            combinationType = "منفرد",
            ingredientCodes = "YP-ING-0009",
            ruleCount = 3,
            weightRuleCount = 0,
            ageRuleCount = 0,
            fixedRuleCount = 3,
            rules = listOf(
                row("D1", "بالغين", "500 mg every 8 hours", "every 8 hours", com.younes.ypharma.data.DoseValue.Range("250", "450", "mg")),
                row("D2", "أطفال", "See the leaflet for the weight-based dose", "as directed", com.younes.ypharma.data.DoseValue.None),
                row("D3", null, "see leaflet", null, com.younes.ypharma.data.DoseValue.None, usable = false),
            ),
        )
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Generic(product),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
            stage = 4,
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-generic-answer.png")
    }

    @Test
    fun stage4Font150() = shootStage(4, "dose-stage4-ar-font150.png", fontScale = 1.5f)

    @Test
    fun stage4Font200() = shootStage(4, "dose-stage4-ar-font200.png", fontScale = 2.0f)

    private fun shootStage(stageNo: Int, name: String, fontScale: Float = 1.0f) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.Rules(
                ingredientKey = "amoxicillin_clavulanate",
                ingredientLabel = "Amoxicillin + Clavulanic acid",
                rules = listOf(aug193Rule()),
                approval = null,
            ),
            weightText = "20",
            ageMonthsText = "24",
            form = "Oral suspension",
            stage = stageNo,
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val base = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                        DoseScreen(arabic = true, productId = 3431L, productName = "Augmentin")
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage(name)
    }

    @Test
    fun stage1Light() {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        DosePreviewOverride = DoseFrameOverride(
            pending = false,
            releaseUnknown = false,
            lookup = DoseLookup.NotCovered,
            stage = 1,
            searchResults = listOf(cetamolSyrup(), cetamolTab(), augmentin()),
            methodKeys = mapOf(
                11L to listOf("weight", "age"),
                12L to listOf("weight", "age"),
                13L to listOf("weight"),
            ),
        )
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DoseScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-stage1-ar-light.png")
    }
}
