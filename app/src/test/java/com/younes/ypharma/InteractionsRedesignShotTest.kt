package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.InteractionPartner
import com.younes.ypharma.data.InteractionProfile
import com.younes.ypharma.data.InteractionSubstance
import com.younes.ypharma.data.ProfileLookup
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.ChosenDrug
import com.younes.ypharma.ui.screens2.InteractionsFrameChosen
import com.younes.ypharma.ui.screens2.InteractionsFrameOpenPartner
import com.younes.ypharma.ui.screens2.InteractionsProfileOverride
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import com.younes.ypharma.ui.theme.YpFont
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Frames for the redesigned interactions screen, one per theme and per step.
 *
 * The profile is seeded through the screen's own test hooks, so these frames prove the layout, the
 * theming and the five grade buckets, not the SQL. The sample grades and sentences below are the
 * shapes the shipped file carries (Arabic grades, a spacing sentence with a number in words) and are
 * labelled as sample text inside the test, never shipped. There is no class-template case: the class
 * branch is gone until the pack carries a class model.
 */
private fun partner(
    id: String,
    name: String,
    severity: String,
    management: String?,
    mechanism: String?,
    code: String?,
    within: Boolean = false,
) = InteractionPartner(
    ingredientId = id,
    nameEn = name,
    nameAr = null,
    code = code,
    ownIngredientName = "Warfarin",
    ownCode = "YP-ING-3124",
    severity = severity,
    mechanism = mechanism,
    management = management,
    citation = null,
    sourceName = "sample",
    sourceUrl = null,
    evidenceLevel = null,
    lowEvidence = false,
    withinProduct = within,
)

private fun sampleProfile(covered: Boolean = true) = InteractionProfile(
    productId = 1L,
    productName = "Marevan",
    productCode = "YP-MED-03124",
    ingredients = listOf(
        InteractionSubstance(
            ingredientId = "i-warfarin",
            nameEn = "Warfarin",
            nameAr = "وارفارين",
            code = "YP-ING-3124",
            covered = covered,
            checkedNone = false,
        ),
    ),
    partners = if (!covered) emptyList() else listOf(
        partner(
            "i-amiodarone", "Amiodarone", "contraindicated",
            "يُمنع الجمع بالجرعة المعتادة، وعند الضرورة تُخفّض جرعة الوارفارين مع متابعة أسبوعية.",
            "يثبّط الأميودارون إنزيمات الكبد المسؤولة عن تكسير الوارفارين.",
            "YP-ING-0131",
        ),
        partner(
            "i-aspirin", "Aspirin", "عالي",
            "يُتجنّب الجمع إلا بتوجيه طبي، مع أقل جرعة ممكنة ومتابعة دورية.",
            "تثبيط الصفائح مع إضعاف بطانة المعدة يرفع احتمال النزيف.",
            "YP-ING-0210",
        ),
        partner(
            "i-ibuprofen", "Ibuprofen", "major",
            "تجنّب مضادات الالتهاب غير الستيرويدية قدر الإمكان.",
            "تزيد مضادات الالتهاب احتمال التقرّح والنزيف الهضمي.",
            "YP-ING-1459",
        ),
        partner(
            "i-iron", "Ferrous sulfate", "متوسط",
            "الفصل بينهما بساعتين على الأقل.",
            "يرتبط الحديد بالدواء في المعدة فيقلّ امتصاصه.",
            "YP-ING-1140",
        ),
        partner(
            "i-omeprazole", "Omeprazole", "moderate",
            "مراقبة تحليل INR عند بدء الأوميبرازول أو إيقافه.",
            "قد يُبطئ الأوميبرازول تكسير الوارفارين عبر CYP2C19.",
            "YP-ING-2114",
        ),
        partner(
            "i-paracetamol", "Paracetamol", "منخفض",
            "الاكتفاء بأقل جرعة فعّالة ولأقصر مدة ممكنة.",
            "الاستخدام اليومي بجرعات مرتفعة قد يرفع INR بصورة طفيفة.",
            "YP-ING-2207",
        ),
        partner(
            "i-ginkgo", "Ginkgo biloba", "unknown",
            "غياب تصنيف الشدة لا يعني الأمان.",
            "قد يؤثر المستخلص على تراكم الصفائح الدموية، والمصدر لم يحدّد الشدة.",
            "YP-ING-1280",
        ),
        partner(
            "i-vitk", "Vitamin K", "غير محددة",
            "مراجعة الطبيب قبل أي مكمّل.",
            "مضاد مباشر لعمل الوارفارين، والمصدر لم يصنّف الشدة.",
            "YP-ING-1201",
        ),
    ),
    gapReason = if (covered) null else "leaflet_names_several",
    dataset = "sample dataset",
    licence = "CC BY 4.0",
    // The real attribution the shipped pack carries for its DailyMed-derived rows, verbatim:
    // the coverage card prints this line as the dataset gives it, so the frame shows the real one.
    attribution = "DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0",
    checkedNoneReason = null,
)

/**
 * 526 partners: the median among the products that gained an interaction check today, so this is the
 * ordinary screen and not a stress case. The rows are generated, and each one says so in its own
 * mechanism line rather than only in this comment: a frame of a plausible-looking list must never be
 * readable as the pack's real pairs.
 *
 * The grade shape is the pack's own: most partners are recorded without a grade, a long tail is
 * moderate, fewer are minor, a handful major, and one contraindicated sits at the top.
 */
private fun manyPartners(total: Int = 526): List<InteractionPartner> {
    val grades = ArrayList<String>(total)
    repeat(1) { grades.add("contraindicated") }
    repeat(18) { grades.add("major") }
    repeat(210) { grades.add("moderate") }
    repeat(60) { grades.add("minor") }
    repeat(total - 289) { grades.add("unknown") }
    return grades.mapIndexed { i, grade ->
        InteractionPartner(
            ingredientId = "fixture-$i",
            nameEn = "Test substance ${i + 1}",
            nameAr = null,
            code = "YP-ING-9" + (i + 1).toString().padStart(4, '0'),
            ownIngredientName = "Warfarin",
            ownCode = "YP-ING-3124",
            severity = grade,
            mechanism = "Sample fixture row - generated for this frame, not from the interactions pack.",
            management = null,
            citation = null,
            sourceName = "sample",
            sourceUrl = null,
            evidenceLevel = null,
            lowEvidence = false,
            withinProduct = false,
        )
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1600dp-port-mdpi-keyshidden-nonav")
class InteractionsRedesignShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        InteractionsProfileOverride = null
        InteractionsFrameChosen = null
        InteractionsFrameOpenPartner = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(
        name: String,
        glass: Boolean,
        dark: Boolean,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                val base = androidx.compose.ui.platform.LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    // The owner's review rule: every screen is read at 200% font as well as 100%.
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(base.density, fontScale),
                ) { content() }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        // A bottom sheet is its own window, so the screen has two roots and onRoot() finds neither.
        // Capture the last one: the sheet sits above the page.
        val roots = rule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().size - 1].captureRoboImage("$name.png")
    }

    /**
     * The interactions pack is not on the phone.
     *
     * Since 17 Dec 2026 the pack is optional, so this is a state a working phone can be in: the
     * screen must say the database is missing rather than let an empty list read as "no interaction",
     * and it must offer the way to get it. Both are asserted here as well as captured, because a
     * frame of the wrong state still looks like a frame.
     */
    @Test fun stepOneDatabaseNotDownloaded() {
        InteractionsProfileOverride = null
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    InteractionsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onNodeWithText("ملفات قاعدة البيانات غير مكتملة", substring = true).assertExists()
        rule.onNodeWithText("فتح صفحة التحديثات").assertExists()
        rule.onRoot().captureRoboImage("int-step1-no-database.png")
    }

    /** Step 1, the empty search: the screen a pharmacist sees first. */
    @Test fun stepOneLight() = shoot("int-step1-light", glass = false, dark = false) { InteractionsScreen(arabic = true) }

    @Test fun stepOneDark() = shoot("int-step1-dark", glass = false, dark = true) { InteractionsScreen(arabic = true) }

    /** Step 2 with a profile that carries all five grades. */
    private fun stepTwo(name: String, glass: Boolean, dark: Boolean) {
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile())
        shoot(name, glass, dark) { InteractionsScreen(arabic = true) }
    }

    @Test fun stepTwoLight() = stepTwo("int-step2-light", glass = false, dark = false)

    @Test fun stepTwoDark() = stepTwo("int-step2-dark", glass = false, dark = true)

    @Test fun stepTwoGlassDark() = stepTwo("int-step2-glass-dark", glass = true, dark = true)

    @Test fun stepTwoGlassLight() = stepTwo("int-step2-glass-light", glass = true, dark = false)

    /**
     * The ordinary product: 526 partners, the median in the pack today.
     *
     * What this frame is for is the list at real scale - the card caps at 460dp and scrolls inside
     * itself, the pill prints the total, and the grade line still adds up to it. The real-data path
     * is not tested here: the app opens the pack on the phone every day, and a pack-reading test
     * would prove that path rather than the scale (owner, 18 Dec 2026).
     */
    @Test fun stepTwoManyPartners() {
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile().copy(partners = manyPartners()))
        shoot("int-step2-many-partners", glass = false, dark = false) { InteractionsScreen(arabic = true) }
    }

    /** A product the file does not cover: the honest "غير مشمول" state, not a zero. */
    @Test fun stepTwoNoCoverage() {
        InteractionsFrameChosen = ChosenDrug(2L, "مستحضر غير مربوط", null, null)
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile(covered = false))
        shoot("int-step2-no-coverage", glass = false, dark = false) { InteractionsScreen(arabic = true) }
    }

    /** The same two screens at 200% font, which is where a fixed-height row or a pill gives way. */
    @Test fun stepTwoLargeFont() {
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile())
        shoot("int-step2-large-font", glass = false, dark = false, fontScale = 2f) { InteractionsScreen(arabic = true) }
    }

    /**
     * The sheet's content at 200% font. It is rendered as the sheet's own body rather than through
     * the sheet window: a ModalBottomSheet is a dialog, the page's font scale does not reach it, and
     * the earlier attempt produced a file byte-identical to the 100% frame. The frame below is the
     * real content at double size; the sheet window itself is covered by stepThreeLight.
     */
    @Test fun stepThreeLargeFont() {
        val profile = sampleProfile()
        val partner = profile.partners.first { it.ingredientId == "i-iron" }
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                val base = androidx.compose.ui.platform.LocalDensity.current
                val tokens = com.younes.ypharma.ui.screens2.ddTokens()
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    com.younes.ypharma.ui.screens2.LocalDetailFont provides YpFont.Cairo,
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(base.density, 2f),
                ) {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color(0xFFF2F5FA)),
                    ) {
                        androidx.compose.foundation.layout.Column(
                            androidx.compose.ui.Modifier.fillMaxWidth().align(androidx.compose.ui.Alignment.BottomCenter),
                        ) {
                            com.younes.ypharma.ui.screens2.InteractionDetailSheetBody(
                                tokens = tokens,
                                arabic = true,
                                drug = ChosenDrug(1L, "ماريفان", "5 mg", "أقراص"),
                                partner = partner,
                                onOpenReminders = {},
                            )
                        }
                    }
                }
            }
        }
        // settleForShot() advances the clock and then waits; a waitForIdle here would sit inside
        // the three lines ShotSettleGuardTest forbids before a capture.
        rule.settleForShot()
        rule.onRoot().captureRoboImage("int-step3-sheet-large-font.png")
    }

    /** Step 3: one interaction in the sheet, with the interval the sentence states. */
    @Test fun stepThreeLight() {
        val profile = sampleProfile()
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(profile)
        InteractionsFrameOpenPartner = profile.partners.first { it.ingredientId == "i-iron" }
        shoot("int-step3-sheet-light", glass = false, dark = false) { InteractionsScreen(arabic = true) }
    }
}
package com.younes.ypharma

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.InteractionPartner
import com.younes.ypharma.data.InteractionProfile
import com.younes.ypharma.data.InteractionSubstance
import com.younes.ypharma.data.ProfileLookup
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ui.screens2.BgStyle
import com.younes.ypharma.ui.screens2.ChosenDrug
import com.younes.ypharma.ui.screens2.InteractionsFrameChosen
import com.younes.ypharma.ui.screens2.InteractionsFrameOpenPartner
import com.younes.ypharma.ui.screens2.InteractionsProfileOverride
import com.younes.ypharma.ui.screens2.InteractionsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode as AppThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import com.younes.ypharma.ui.theme.YpFont
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Frames for the redesigned interactions screen, one per theme and per step.
 *
 * The profile is seeded through the screen's own test hooks, so these frames prove the layout, the
 * theming and the five grade buckets, not the SQL. The sample grades and sentences below are the
 * shapes the shipped file carries (Arabic grades, a spacing sentence with a number in words) and are
 * labelled as sample text inside the test, never shipped. There is no class-template case: the class
 * branch is gone until the pack carries a class model.
 */
private fun partner(
    id: String,
    name: String,
    severity: String,
    management: String?,
    mechanism: String?,
    code: String?,
    within: Boolean = false,
) = InteractionPartner(
    ingredientId = id,
    nameEn = name,
    nameAr = null,
    code = code,
    ownIngredientName = "Warfarin",
    ownCode = "YP-ING-3124",
    severity = severity,
    mechanism = mechanism,
    management = management,
    citation = null,
    sourceName = "sample",
    sourceUrl = null,
    evidenceLevel = null,
    lowEvidence = false,
    withinProduct = within,
)

private fun sampleProfile(covered: Boolean = true) = InteractionProfile(
    productId = 1L,
    productName = "Marevan",
    productCode = "YP-MED-03124",
    ingredients = listOf(
        InteractionSubstance(
            ingredientId = "i-warfarin",
            nameEn = "Warfarin",
            nameAr = "وارفارين",
            code = "YP-ING-3124",
            covered = covered,
            checkedNone = false,
        ),
    ),
    partners = if (!covered) emptyList() else listOf(
        partner(
            "i-amiodarone", "Amiodarone", "contraindicated",
            "يُمنع الجمع بالجرعة المعتادة، وعند الضرورة تُخفّض جرعة الوارفارين مع متابعة أسبوعية.",
            "يثبّط الأميودارون إنزيمات الكبد المسؤولة عن تكسير الوارفارين.",
            "YP-ING-0131",
        ),
        partner(
            "i-aspirin", "Aspirin", "عالي",
            "يُتجنّب الجمع إلا بتوجيه طبي، مع أقل جرعة ممكنة ومتابعة دورية.",
            "تثبيط الصفائح مع إضعاف بطانة المعدة يرفع احتمال النزيف.",
            "YP-ING-0210",
        ),
        partner(
            "i-ibuprofen", "Ibuprofen", "major",
            "تجنّب مضادات الالتهاب غير الستيرويدية قدر الإمكان.",
            "تزيد مضادات الالتهاب احتمال التقرّح والنزيف الهضمي.",
            "YP-ING-1459",
        ),
        partner(
            "i-iron", "Ferrous sulfate", "متوسط",
            "الفصل بينهما بساعتين على الأقل.",
            "يرتبط الحديد بالدواء في المعدة فيقلّ امتصاصه.",
            "YP-ING-1140",
        ),
        partner(
            "i-omeprazole", "Omeprazole", "moderate",
            "مراقبة تحليل INR عند بدء الأوميبرازول أو إيقافه.",
            "قد يُبطئ الأوميبرازول تكسير الوارفارين عبر CYP2C19.",
            "YP-ING-2114",
        ),
        partner(
            "i-paracetamol", "Paracetamol", "منخفض",
            "الاكتفاء بأقل جرعة فعّالة ولأقصر مدة ممكنة.",
            "الاستخدام اليومي بجرعات مرتفعة قد يرفع INR بصورة طفيفة.",
            "YP-ING-2207",
        ),
        partner(
            "i-ginkgo", "Ginkgo biloba", "unknown",
            "غياب تصنيف الشدة لا يعني الأمان.",
            "قد يؤثر المستخلص على تراكم الصفائح الدموية، والمصدر لم يحدّد الشدة.",
            "YP-ING-1280",
        ),
        partner(
            "i-vitk", "Vitamin K", "غير محددة",
            "مراجعة الطبيب قبل أي مكمّل.",
            "مضاد مباشر لعمل الوارفارين، والمصدر لم يصنّف الشدة.",
            "YP-ING-1201",
        ),
    ),
    gapReason = if (covered) null else "leaflet_names_several",
    dataset = "sample dataset",
    licence = "CC BY 4.0",
    // The real attribution the shipped pack carries for its DailyMed-derived rows, verbatim:
    // the coverage card prints this line as the dataset gives it, so the frame shows the real one.
    attribution = "DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0",
    checkedNoneReason = null,
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h1600dp-port-mdpi-keyshidden-nonav")
class InteractionsRedesignShotTest {

    @get:Rule val rule = createComposeRule()

    @After fun reset() {
        InteractionsProfileOverride = null
        InteractionsFrameChosen = null
        InteractionsFrameOpenPartner = null
        AppSettings.language = AppLanguage.ENGLISH
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(0)
    }

    private fun shoot(
        name: String,
        glass: Boolean,
        dark: Boolean,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = if (glass) ThemeStyle.GLASS else ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                val base = androidx.compose.ui.platform.LocalDensity.current
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    // The owner's review rule: every screen is read at 200% font as well as 100%.
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(base.density, fontScale),
                ) { content() }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        // A bottom sheet is its own window, so the screen has two roots and onRoot() finds neither.
        // Capture the last one: the sheet sits above the page.
        val roots = rule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().size - 1].captureRoboImage("$name.png")
    }

    /**
     * The interactions pack is not on the phone.
     *
     * Since 17 Dec 2026 the pack is optional, so this is a state a working phone can be in: the
     * screen must say the database is missing rather than let an empty list read as "no interaction",
     * and it must offer the way to get it. Both are asserted here as well as captured, because a
     * frame of the wrong state still looks like a frame.
     */
    @Test fun stepOneDatabaseNotDownloaded() {
        InteractionsProfileOverride = null
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    InteractionsScreen(arabic = true)
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onNodeWithText("ملفات قاعدة البيانات غير مكتملة", substring = true).assertExists()
        rule.onNodeWithText("فتح صفحة التحديثات").assertExists()
        rule.onRoot().captureRoboImage("int-step1-no-database.png")
    }

    /** Step 1, the empty search: the screen a pharmacist sees first. */
    @Test fun stepOneLight() = shoot("int-step1-light", glass = false, dark = false) { InteractionsScreen(arabic = true) }

    @Test fun stepOneDark() = shoot("int-step1-dark", glass = false, dark = true) { InteractionsScreen(arabic = true) }

    /** Step 2 with a profile that carries all five grades. */
    private fun stepTwo(name: String, glass: Boolean, dark: Boolean) {
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان 5 مجم", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile())
        shoot(name, glass, dark) { InteractionsScreen(arabic = true) }
    }

    @Test fun stepTwoLight() = stepTwo("int-step2-light", glass = false, dark = false)

    @Test fun stepTwoDark() = stepTwo("int-step2-dark", glass = false, dark = true)

    @Test fun stepTwoGlassDark() = stepTwo("int-step2-glass-dark", glass = true, dark = true)

    @Test fun stepTwoGlassLight() = stepTwo("int-step2-glass-light", glass = true, dark = false)

    /** A product the file does not cover: the honest "غير مشمول" state, not a zero. */
    @Test fun stepTwoNoCoverage() {
        InteractionsFrameChosen = ChosenDrug(2L, "مستحضر غير مربوط", null, null)
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile(covered = false))
        shoot("int-step2-no-coverage", glass = false, dark = false) { InteractionsScreen(arabic = true) }
    }

    /** The same two screens at 200% font, which is where a fixed-height row or a pill gives way. */
    @Test fun stepTwoLargeFont() {
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان 5 مجم", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(sampleProfile())
        shoot("int-step2-large-font", glass = false, dark = false, fontScale = 2f) { InteractionsScreen(arabic = true) }
    }

    /**
     * The sheet's content at 200% font. It is rendered as the sheet's own body rather than through
     * the sheet window: a ModalBottomSheet is a dialog, the page's font scale does not reach it, and
     * the earlier attempt produced a file byte-identical to the 100% frame. The frame below is the
     * real content at double size; the sheet window itself is covered by stepThreeLight.
     */
    @Test fun stepThreeLargeFont() {
        val profile = sampleProfile()
        val partner = profile.partners.first { it.ingredientId == "i-iron" }
        AppSettings.language = AppLanguage.ARABIC
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = AppThemeMode.LIGHT
        AppThemeState.setBg(BgStyle.MESH.ordinal)
        rule.setContent {
            YpharmaTheme {
                val base = androidx.compose.ui.platform.LocalDensity.current
                val tokens = com.younes.ypharma.ui.screens2.ddTokens()
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    com.younes.ypharma.ui.screens2.LocalDetailFont provides YpFont.Cairo,
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(base.density, 2f),
                ) {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color(0xFFF2F5FA)),
                    ) {
                        androidx.compose.foundation.layout.Column(
                            androidx.compose.ui.Modifier.fillMaxWidth().align(androidx.compose.ui.Alignment.BottomCenter),
                        ) {
                            com.younes.ypharma.ui.screens2.InteractionDetailSheetBody(
                                tokens = tokens,
                                arabic = true,
                                drug = ChosenDrug(1L, "ماريفان 5 مجم", "5 mg", "أقراص"),
                                partner = partner,
                                onOpenReminders = {},
                            )
                        }
                    }
                }
            }
        }
        // settleForShot() advances the clock and then waits; a waitForIdle here would sit inside
        // the three lines ShotSettleGuardTest forbids before a capture.
        rule.settleForShot()
        rule.onRoot().captureRoboImage("int-step3-sheet-large-font.png")
    }

    /** Step 3: one interaction in the sheet, with the interval the sentence states. */
    @Test fun stepThreeLight() {
        val profile = sampleProfile()
        InteractionsFrameChosen = ChosenDrug(1L, "ماريفان 5 مجم", "5 mg", "أقراص")
        InteractionsProfileOverride = ProfileLookup.Loaded(profile)
        InteractionsFrameOpenPartner = profile.partners.first { it.ingredientId == "i-iron" }
        shoot("int-step3-sheet-light", glass = false, dark = false) { InteractionsScreen(arabic = true) }
    }
}
