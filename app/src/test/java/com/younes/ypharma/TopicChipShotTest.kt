package com.younes.ypharma

// THROWAWAY evidence harness for the topic chip. Scratch branch only, never merged.
// It seeds the feed cache with topic posts so the Arabic topic names, the topic line on a
// card, the hashtag row and the filtered state can be photographed.

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.CommunityPost
import com.younes.ypharma.ui.screens2.CommunityScreen
import com.younes.ypharma.ui.screens2.FeedCache
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun topicPost(id: String, name: String, body: String, topic: String) = CommunityPost(
    id = id, authorNameEn = name, authorNameAr = name,
    authorRoleEn = "pharmacist", authorRoleAr = "صيدلي", isVerified = true,
    timeAgoEn = "2h ago", timeAgoAr = "منذ ساعتين", statusEn = "PUBLISHED", statusAr = "PUBLISHED",
    drugCode = null, drugName = null, titleEn = "", titleAr = "",
    contentEn = body, contentAr = body,
    likesCount = 12, dislikesCount = 0, commentsCount = 3, tags = emptyList(),
    topicKey = topic
)

private fun drugPost(id: String, name: String, body: String) = CommunityPost(
    id = id, authorNameEn = name, authorNameAr = name,
    authorRoleEn = "doctor", authorRoleAr = "طبيب", isVerified = true,
    timeAgoEn = "5h ago", timeAgoAr = "منذ ٥ ساعات", statusEn = "PUBLISHED", statusAr = "PUBLISHED",
    drugCode = "DR1006467", drugName = "إيكالتا", titleEn = "", titleAr = "",
    contentEn = body, contentAr = body,
    likesCount = 31, dislikesCount = 0, commentsCount = 8, tags = emptyList()
)

private val skin1 = topicPost("t1", "أحمد سامي", "روتين بسيط للبشرة الدهنية: غسول لطيف مرتين في اليوم وواقي شمس خفيف صباحًا.", "العناية_بالبشرة")
private val skin2 = topicPost("t2", "منى عادل", "هل جرب أحدكم سيروم النياسيناميد مع البشرة الحساسة؟ النتيجة عندي كانت جيدة بعد شهر.", "العناية_بالبشرة")
private val prices = topicPost("t3", "كريم فؤاد", "فرق السعر بين العلبة والصيدلية اللي جنبها وصل ٤٠ جنيهًا لنفس الصنف.", "اسعار_الادوية")
private val drugOne = drugPost("t4", "هالة منير", "هل واجه أحدكم تحسسًا شديدًا مع التسريب الوريدي لأنيدولافونجين؟")

private val allPosts = listOf(skin1, skin2, prices, drugOne)
private val skinOnly = listOf(skin1, skin2)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class TopicChipShotTest {
    @get:Rule val rule = createComposeRule()

    private fun seed(dark: Boolean) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        FeedCache["guest|ar|foryou"] = allPosts to null
        FeedCache["guest|ar|drug:العناية_بالبشرة"] = skinOnly to null
    }

    private fun render(name: String, dark: Boolean) {
        seed(dark)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        CommunityScreen(arabic = true)
                    }
                }
            }
        }
        rule.waitUntil(timeoutMillis = 8_000) {
            rule.onAllNodesWithText("العناية بالبشرة", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/topic/topic-$name.png")
    }

    @Test fun feedLight() = render("feed-light", false)

    @Test fun feedDark() = render("feed-dark", true)

    @Test fun filtered() {
        seed(false)
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        CommunityScreen(arabic = true)
                    }
                }
            }
        }
        rule.waitUntil(timeoutMillis = 8_000) {
            rule.onAllNodesWithText("العناية بالبشرة", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("العناية بالبشرة", substring = true).onFirst().performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/topic/topic-filtered.png")
    }

    @After fun clean() {
        FeedCache.clear()
        AppThemeState.mode = ThemeMode.LIGHT
    }
}
