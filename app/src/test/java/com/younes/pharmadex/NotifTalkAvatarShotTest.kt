package com.younes.pharmadex

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.AuthorAvatarCache
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.InboxItem
import com.younes.pharmadex.ui.screens2.NotificationsErrorOverride
import com.younes.pharmadex.ui.screens2.NotificationsFrameOverride
import com.younes.pharmadex.ui.screens2.NotificationsScreen
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The Talk row's avatar, the way he asked for it: the actor's photo when there is one, the initials
 * on the brand gradient when there is not.
 *
 * The two rows sit next to each other on purpose, so one frame answers both halves of the question:
 * does a photo crop cleanly inside the 46dp circle under the micro-badge, and does the row without
 * one still read as a person. The photo is a stand-in drawn in the test, not anybody's face: a real
 * profile photo is not mine to put in a frame that lives in the repository. The layout, the crop and
 * the badge are the things being judged here, and they are the same whatever the face is.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class NotifTalkAvatarShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun at(daysAgo: Long, hour: Int): String =
        LocalDate.now(zone).minusDays(daysAgo).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

    /** A stand-in portrait: head and shoulders on a warm ground, so the crop is visible. */
    private fun standInPhoto(): Bitmap {
        val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFB9C4CF.toInt())
        val p = Paint().apply { isAntiAlias = true }
        p.color = 0xFF7A5A45.toInt()
        c.drawCircle(80f, 62f, 34f, p)
        p.color = 0xFF26405C.toInt()
        c.drawRoundRect(26f, 104f, 134f, 176f, 30f, 30f, p)
        return bmp
    }

    private fun rows(ar: Boolean): List<InboxItem> = listOf(
        InboxItem(
            id = "t-photo",
            title = "Talk",
            body = if (ar) "سمر محمد عمل لايك على البوست بتاعك" else "samar liked your post",
            createdAt = at(0, 8),
            unread = true,
            kind = "post",
            target = "p1",
            actor = "actor-with-photo",
        ),
        InboxItem(
            id = "t-initials",
            title = "Talk",
            body = if (ar) "moataz علّق على البوست بتاعك: شكراً على المعلومة"
                   else "moataz commented: thanks for the info",
            createdAt = at(0, 7),
            unread = false,
            kind = "post",
            target = "p2",
            actor = "actor-without-photo",
        ),
    )

    @After
    fun tearDown() {
        NotificationsFrameOverride = null
        NotificationsErrorOverride = null
        AuthorAvatarCache.framePhoto = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun cell(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean) {
        AuthorAvatarCache.framePhoto = "actor-with-photo" to standInPhoto()
        NotificationsFrameOverride = rows(ar)
        NotificationsErrorOverride = null
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setContent {
            CompositionLocalProvider(PdTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    NotificationsScreen(arabic = ar)
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("notif-avatar-$name.png")
    }

    @Test fun photo_light_ar() = cell("light-ar", ThemeStyle.STANDARD, false, true)
    @Test fun photo_light_en() = cell("light-en", ThemeStyle.STANDARD, false, false)
    @Test fun photo_dark_ar() = cell("dark-ar", ThemeStyle.STANDARD, true, true)
    @Test fun photo_dark_en() = cell("dark-en", ThemeStyle.STANDARD, true, false)
}
