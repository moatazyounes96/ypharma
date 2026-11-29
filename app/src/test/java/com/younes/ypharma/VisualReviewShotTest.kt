package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.reminders.ui.AddEditPlanScreen
import com.younes.ypharma.reminders.ui.AdherenceHistoryScreen
import com.younes.ypharma.reminders.ui.BatteryOptimizationGuideScreen
import com.younes.ypharma.reminders.ui.PlansListScreen
import com.younes.ypharma.reminders.ui.ReminderSettingsScreen
import com.younes.ypharma.reminders.ui.TodayDosesScreen
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.*
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val vrPosts = listOf(
    CommunityPost(
        id = "vr1", authorNameEn = "Ahmed Samy", authorNameAr = "أحمد سامي",
        authorRoleEn = "pharmacist", authorRoleAr = "صيدلي", isVerified = true,
        timeAgoEn = "2 hours ago", timeAgoAr = "منذ ساعتين",
        statusEn = "PUBLISHED", statusAr = "PUBLISHED",
        drugCode = "DR1006467", drugName = "إيكالتا",
        titleEn = "", titleAr = "",
        contentEn = "Has anyone seen anaphylaxis with anidulafungin infusion in practice? Two cases reported in our hospital this month.",
        contentAr = "هل واجه أحدكم حالات تحسس شديد مع التسريب الوريدي لأنيدولافونجين؟ تم الإبلاغ عن حالتين في مستشفانا هذا الشهر.",
        likesCount = 14, dislikesCount = 1, commentsCount = 6, tags = emptyList()
    ),
    CommunityPost(
        id = "vr2", authorNameEn = "Mona Adel", authorNameAr = "منى عادل",
        authorRoleEn = "doctor", authorRoleAr = "طبيب", isVerified = true,
        timeAgoEn = "5 hours ago", timeAgoAr = "منذ ٥ ساعات",
        statusEn = "PUBLISHED", statusAr = "PUBLISHED",
        drugCode = null, drugName = null,
        titleEn = "", titleAr = "",
        contentEn = "Reminder: always double-check pediatric paracetamol concentration. The 120mg/5ml and 250mg/5ml syrups are easily confused.",
        contentAr = "تذكير: راجعوا دائمًا تركيز باراسيتامول للأطفال. الشراب 120مجم/5مل و250مجم/5مل سهل الخلط بينهما.",
        likesCount = 32, dislikesCount = 0, commentsCount = 11, tags = emptyList(),
        myVote = 1, saved = true
    )
)

private val vrHits = listOf(
    SearchIdxRow(
        category = "drugs", rowNo = 6467L, productId = "30259",
        tradeNameEn = "Ecalta 100 mg", tradeNameAr = "إكالتا ١٠٠ مجم", sEn = "Anidulafungin", sAr = "إكالتا 100 مجم • أنيدولافونجين 100 مجم لكل فيال\nيحتوي كل فيال على 100 مجم أنيدولافونجين.",
        subtitle = "Powder for concentrate for solution for infusion", price = "2960.00 EGP",
        shortFormAr = "مسحوق لمحلول للتسريب", shortFormEn = "Powder for infusion"
    ),
    SearchIdxRow(
        category = "drugs", rowNo = 1201L, productId = "11023",
        tradeNameEn = "Panadol Extra", tradeNameAr = "بانادول إكسترا", sEn = "Paracetamol + Caffeine", sAr = "بانادول إكسترا\nيحتوي كل قرص على 500 مجم باراسيتامول و65 مجم كافيين.",
        subtitle = "24 film coated tablets", price = "45.00 EGP",
        shortFormAr = "أقراص مغلفة", shortFormEn = "Film coated tablets"
    ),
    SearchIdxRow(
        category = "drugs", rowNo = 880L, productId = "09211",
        tradeNameEn = "Augmentin 1g", tradeNameAr = "أوجمنتين ١ جم", sEn = "Amoxicillin + Clavulanic acid", sAr = "أوجمنتين\nيحتوي كل قرص على 875 مجم أموكسيسيلين و125 مجم حمض كلافولانيك.",
        subtitle = "14 tablets", price = "110.00 EGP",
        shortFormAr = "أقراص", shortFormEn = "Tablets"
    )
)

private val vrRecents = listOf(
    SearchHit(EntityType.MARKET_ITEM, 6467L, "Ecalta 100 mg", "drugs", "saved", "إكالتا ١٠٠ مجم"),
    SearchHit(EntityType.MARKET_ITEM, 1201L, "Panadol Extra", "drugs", "recent", "بانادول إكسترا"),
    SearchHit(EntityType.MARKET_ITEM, 880L, "Augmentin 1g", "drugs", "recent", "أوجمنتين ١ جم")
)

abstract class BaseVrShots(private val tag: String, private val arabic: Boolean, private val dark: Boolean, private val glass: Boolean = false) {
    @get:Rule val composeRule = createComposeRule()

    protected fun shot(name: String, content: @Composable () -> Unit) = shotInternal(name, null, content)

    protected fun shotAwait(name: String, awaitSubstring: String, content: @Composable () -> Unit) =
        shotInternal(name, awaitSubstring, content)

    private fun shotInternal(name: String, awaitSubstring: String?, content: @Composable () -> Unit) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.style = if (glass) com.younes.ypharma.ui.theme.ThemeStyle.GLASS else com.younes.ypharma.ui.theme.ThemeStyle.STANDARD
        composeRule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) { content() }
                }
            }
        }
        if (awaitSubstring != null) {
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithText(awaitSubstring, substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("vr-$name-$tag.png")
    }

    @After fun resetHooks() {
        SearchPreviewOverride = null
        DetailPreviewOverride = null
        FeedCache.clear()
        AppThemeState.mode = ThemeMode.LIGHT
    }

    protected fun seedFeed() { FeedCache["all"] = vrPosts to null }
    protected fun seedSearch() { SearchPreviewOverride = vrHits }
}

// ---------- Arabic (RTL), light theme: the user's primary language ----------
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewArTest : BaseVrShots("ar", arabic = true, dark = false) {
    @Test fun home() = shot("home") { HomeScreen(arabic = true) }
    @Test fun homeRecents() = shot("home-recents") { HomeScreen(arabic = true, recents = vrRecents) }
    @Test fun searchEmpty() = shot("search-empty") { SearchScreen(arabic = true) }
    @Test fun searchResults() { seedSearch(); shotAwait("search-results", "إكالتا") { SearchScreen(arabic = true, initialQuery = "ecalta") } }
    @Test fun dose() = shot("dose") { DoseScreen(arabic = true) }
    @Test fun interactions() = shot("interactions") { InteractionsScreen(arabic = true) }
    @Test fun offers() = shot("offers") { OffersScreen(arabic = true) }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen(wired = true, arabic = true) }
    @Test fun lasa() = shot("lasa") { LasaSheet(arabic = true) }
    @Test fun settings() = shot("settings") { SettingsScreen(arabic = true) }
    @Test fun communityEmpty() = shot("community-empty") { CommunityScreen(arabic = true) }
    @Test fun communityFeed() { seedFeed(); shot("community-feed") { CommunityScreen(arabic = true) } }
    @Test fun profile() = shot("profile") { ProfileScreen(arabic = true) }
    @Test fun login() = shot("login") { LoginScreen(arabic = true) }
    @Test fun splash() = shot("splash") { SplashScreen(arabic = true) }
}

// ---------- English (LTR), light theme ----------
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewEnTest : BaseVrShots("en", arabic = false, dark = false) {
    @Test fun home() = shot("home") { HomeScreen(arabic = false) }
    @Test fun homeRecents() = shot("home-recents") { HomeScreen(arabic = false, recents = vrRecents) }
    @Test fun searchEmpty() = shot("search-empty") { SearchScreen(arabic = false) }
    @Test fun searchResults() { seedSearch(); shotAwait("search-results", "Ecalta") { SearchScreen(arabic = false, initialQuery = "ecalta") } }
    @Test fun dose() = shot("dose") { DoseScreen(arabic = false) }
    @Test fun interactions() = shot("interactions") { InteractionsScreen(arabic = false) }
    @Test fun offers() = shot("offers") { OffersScreen(arabic = false) }
    @Test fun alternatives() = shot("alternatives") { AlternativesScreen(wired = true, arabic = false) }
    @Test fun lasa() = shot("lasa") { LasaSheet(arabic = false) }
    @Test fun settings() = shot("settings") { SettingsScreen(arabic = false) }
    @Test fun communityEmpty() = shot("community-empty") { CommunityScreen(arabic = false) }
    @Test fun communityFeed() { seedFeed(); shot("community-feed") { CommunityScreen(arabic = false) } }
    @Test fun profile() = shot("profile") { ProfileScreen(arabic = false) }
    @Test fun login() = shot("login") { LoginScreen(arabic = false) }
    @Test fun splash() = shot("splash") { SplashScreen(arabic = false) }
}

// ---------- Reminders module, Arabic + English ----------
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewRemindersArTest : BaseVrShots("rem-ar", arabic = true, dark = false) {
    @Test fun today() = shot("today") { TodayDosesScreen(arabic = true) }
    @Test fun plans() = shot("plans") { PlansListScreen(arabic = true) }
    @Test fun addPlan() = shot("add-plan") { AddEditPlanScreen(arabic = true) }
    @Test fun adherence() = shot("adherence") { AdherenceHistoryScreen(arabic = true) }
    @Test fun settings() = shot("rem-settings") { ReminderSettingsScreen(arabic = true) }
    @Test fun battery() = shot("battery") { BatteryOptimizationGuideScreen(arabic = true) }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewRemindersEnTest : BaseVrShots("rem-en", arabic = false, dark = false) {
    @Test fun today() = shot("today") { TodayDosesScreen(arabic = false) }
    @Test fun plans() = shot("plans") { PlansListScreen(arabic = false) }
    @Test fun addPlan() = shot("add-plan") { AddEditPlanScreen(arabic = false) }
    @Test fun adherence() = shot("adherence") { AdherenceHistoryScreen(arabic = false) }
    @Test fun settings() = shot("rem-settings") { ReminderSettingsScreen(arabic = false) }
    @Test fun battery() = shot("battery") { BatteryOptimizationGuideScreen(arabic = false) }
}

// ---------- Dark theme spot checks (Arabic) ----------
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewDarkTest : BaseVrShots("dark-ar", arabic = true, dark = true) {
    @Test fun home() = shot("home") { HomeScreen(arabic = true, recents = vrRecents) }
    @Test fun searchResults() { seedSearch(); shotAwait("search-results", "إكالتا") { SearchScreen(arabic = true, initialQuery = "ecalta") } }
    @Test fun settings() = shot("settings") { SettingsScreen(arabic = true) }
    @Test fun communityFeed() { seedFeed(); shot("community-feed") { CommunityScreen(arabic = true) } }
    @Test fun dose() = shot("dose") { DoseScreen(arabic = true) }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class VisualReviewDarkGlassTest : BaseVrShots("dg-ar", arabic = true, dark = true, glass = true) {
    @Test fun home() = shot("home") { HomeScreen(arabic = true, recents = vrRecents) }
    @Test fun searchResults() { seedSearch(); shotAwait("search-results", "إكالتا") { SearchScreen(arabic = true, initialQuery = "ecalta") } }
    @Test fun settings() = shot("settings") { SettingsScreen(arabic = true) }
    @Test fun communityFeed() { seedFeed(); shot("community-feed") { CommunityScreen(arabic = true) } }
    @Test fun dose() = shot("dose") { DoseScreen(arabic = true) }
}
