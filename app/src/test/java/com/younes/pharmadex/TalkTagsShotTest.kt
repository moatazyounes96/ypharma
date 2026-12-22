package com.younes.pharmadex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.CommunityPost
import com.younes.pharmadex.ui.screens2.CommunityScreen
import com.younes.pharmadex.ui.screens2.FeedCache
import com.younes.pharmadex.ui.screens2.TagCache
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.PharmadexTheme
import com.younes.pharmadex.ui.theme.ThemeMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Talk hashtag chip row, at 100, 150 and 200% text.
 *
 * His verdicts on 1.0.61 were about this row: at 200% the fourth chip was cut mid-label at the
 * screen edge with nothing saying the row went on, and "#العناية بالبشرة" came out in halves. The
 * chips are now sized by their own text and the row clips and fades towards the side it continues
 * on. The render set only ever had the empty feed, so this is the first frame that shows the row.
 *
 * The chips come from a network read; a frame cannot wait on that, so the test puts the same keys
 * the read returns into TagCache, which is where the screen keeps them between opens.
 */
private val tagKeys = listOf(
    "العناية_بالبشرة",
    "اسعار_الادوية",
    "تذكير_الدواء",
    "واقي_الشمس",
    "الفيتامينات",
    "المضادات_الحيوية",
)

private fun taggedPost() = CommunityPost(
    id = "talk-tags-1",
    authorNameEn = "Dr. Samar Mohamed Abdelrahman El-Sayed",
    authorNameAr = "د. سمر محمد عبد الرحمن السيد",
    authorRoleEn = "pharmacist",
    authorRoleAr = "صيدلي",
    isVerified = true,
    timeAgoEn = "2 hours ago",
    timeAgoAr = "منذ ساعتين",
    statusEn = "PUBLISHED",
    statusAr = "PUBLISHED",
    drugCode = null,
    drugName = null,
    titleEn = "",
    titleAr = "",
    contentEn = "Reminder: check the concentration on pediatric paracetamol before dispensing.",
    contentAr = "تذكير: راجع تركيز باراسيتامول الأطفال قبل الصرف.",
    likesCount = 14,
    dislikesCount = 0,
    commentsCount = 6,
    tags = tagKeys,
    myVote = 0,
    saved = false
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h1000dp-port-mdpi-keyshidden-nonav")
class TalkTagsShotTest {

    @get:Rule val rule = createComposeRule()

    @After
    fun tearDown() {
        FeedCache.clear()
        TagCache.tags = emptyList()
        AppThemeState.mode = ThemeMode.LIGHT
    }

    private fun frame(name: String, dark: Boolean, scale: Float) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        FeedCache["guest|ar|foryou"] = listOf(taggedPost()) to null
        TagCache.tags = tagKeys
        rule.setContent {
            PharmadexTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalDensity provides Density(base.density, scale),
                ) {
                    CommunityScreen(arabic = true)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("$name.png")
    }

    @Test fun talkTags100Light() = frame("talk-tags-ar-100-light", false, 1.0f)

    @Test fun talkTags150Light() = frame("talk-tags-ar-150-light", false, 1.5f)

    @Test fun talkTags200Light() = frame("talk-tags-ar-200-light", false, 2.0f)

    @Test fun talkTags200Dark() = frame("talk-tags-ar-200-dark", true, 2.0f)
}
