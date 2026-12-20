package com.younes.pharmadex

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.AuthorAvatar
import com.younes.pharmadex.ui.components.AuthorAvatarCache
import com.younes.pharmadex.ui.components.UserIdentity
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.components.authorSeed
import com.younes.pharmadex.ui.screens2.InboxItem
import com.younes.pharmadex.ui.screens2.NotifRow
import com.younes.pharmadex.ui.screens2.TalkBadgeStyle
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.screens2.talkBadgeStyle
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.ThemeMode
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.PharmadexTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The comparison Moa asked for on 13 Dec: a Talk notification row directly above the Talk post
 * author line, same account, so the avatar and the name can be judged against each other in one
 * image rather than described.
 *
 * The reference row is built from the same pieces CommunityScreen draws a post author with -
 * AuthorAvatar at 30dp, then the name through UserIdentity.name in bold 14sp/16sp on one line with
 * an ellipsis, then the muted 11sp subtitle - with the same 10dp gap. It is composed here rather
 * than taken from a whole post card because a post card also carries the body, the poll and the
 * menu, and those are not what is being compared.
 *
 * The photo is a stand-in drawn in the test: a real profile photo is not mine to commit.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1200dp-port-mdpi-keyshidden-nonav")
class NotifVsTalkAuthorShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()
    private val actorId = "actor-samar"
    private val actorName = "سمر محمد"

    private fun at(hour: Int): String =
        LocalDate.now(zone).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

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

    private fun notification(ar: Boolean) = InboxItem(
        id = "t-1",
        title = "Talk",
        body = if (ar) "$actorName عمل لايك على البوست بتاعك" else "$actorName liked your post",
        createdAt = at(8),
        unread = true,
        kind = "post",
        target = "p1",
        actor = actorId,
        actorNameAr = actorName,
        actorNameEn = "Samar Mohamed",
        actorRole = "pharmacist",
    )

    /** The Talk post author line, from the same components and the same metrics. */
    @androidx.compose.runtime.Composable
    private fun TalkPostAuthorRow(ar: Boolean) {
        val tokens = ddTokens()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AuthorAvatar(
                authorId = actorId,
                role = "",
                seed = authorSeed(actorId, null),
                size = 30.dp,
            )
            Column {
                Text(
                    // Talk applies the title from the author's role, and this actor is a pharmacist,
                    // so the reference row must carry it too, or the frame would compare two different
                    // names and make the notification look wrong when the reference is what is.
                    text = UserIdentity.name(actorName, ar, withTitle = true),
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = (if (ar) "صيدلي" else "Pharmacist") + " · " + (if (ar) "قبل ساعة" else "1h ago"),
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = tokens.textSecondary,
                )
            }
        }
    }

    private fun cell(name: String, dark: Boolean, ar: Boolean, style: TalkBadgeStyle = TalkBadgeStyle.IN_META) {
        talkBadgeStyle = style
        AuthorAvatarCache.framePhoto = actorId to standInPhoto()
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    val tokens = ddTokens()
                    Column {
                        // The notification row, as the inbox draws it.
                        NotifRow(
                            n = notification(ar),
                            tokens = tokens,
                            arabic = ar,
                            fresh = false,
                            onOpen = {},
                            onDismiss = {},
                        )
                        Spacer(Modifier.height(1.dp).fillMaxWidth().background(Color(0xFFE2E8F0)))
                        TalkPostAuthorRow(ar)
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("nt-$name.png")
    }

    // The pair he judges: option A, the badge in the meta line with the avatar at talk's 30dp, a
    // Talk notification row directly above the talk post author line for the same account. The
    // option-B frames that went with the A-or-B question are gone because he chose A; the enum
    // keeps the branch so the comparison can be re-rendered in one word if he changes his mind.
    @Test fun notifAboveTalk_ar_light() = cell("ar-light", false, true)

    @Test fun notifAboveTalk_ar_dark() = cell("ar-dark", true, true)

    @After fun tearDown() {
        AuthorAvatarCache.framePhoto = null
        talkBadgeStyle = TalkBadgeStyle.IN_META
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }
}
