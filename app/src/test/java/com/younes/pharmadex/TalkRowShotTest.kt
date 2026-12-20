package com.younes.pharmadex

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.ui.screens2.CommunityPost
import com.younes.pharmadex.ui.screens2.CommunityScreen
import com.younes.pharmadex.ui.screens2.FeedCache
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Talk row after the two defects Moa reported on 11 Dec 2026: an author name that wrapped onto
 * the role line under it, and an active vote drawn as a filled circle behind the icon. Both are
 * rendered here with a name long enough to overflow, in Arabic and English, with the like active.
 */
private fun longNamePost(arabic: Boolean) = CommunityPost(
    id = "talk-row-1",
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
    tags = emptyList(),
    myVote = 1,
    saved = false
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h844dp-port-mdpi-keyshidden-nonav")
class TalkRowArShotTest : BaseVrShots("ar", arabic = true, dark = false) {
    @After fun clearFeed() { FeedCache.clear() }
    @Test fun talkRowLongName() {
        FeedCache["guest|ar|foryou"] = listOf(longNamePost(true)) to null
        shot("talk-row-long-name") { CommunityScreen(arabic = true) }
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class TalkRowEnShotTest : BaseVrShots("en", arabic = false, dark = false) {
    @After fun clearFeed() { FeedCache.clear() }
    @Test fun talkRowLongName() {
        FeedCache["guest|en|foryou"] = listOf(longNamePost(false)) to null
        shot("talk-row-long-name") { CommunityScreen(arabic = false) }
    }
}
