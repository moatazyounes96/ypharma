package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.NotifRow
import com.younes.ypharma.ui.screens2.ddTokens
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The Talk row's label, before and after it lost its pill.
 *
 * Moa, 09:19: the توك chip in a notification row sat in a pale blue rounded pill, and he asked for
 * no frame and no background: the word in its own blue at the same size and weight, plain on the
 * row surface. One cell per theme so both are judged, on the row shape the server actually writes.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h900dp-port-mdpi-keyshidden-nonav")
class TalkTagRowScreenShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun at(daysAgo: Long, hour: Int): String =
        LocalDate.now(zone).minusDays(daysAgo).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

    /** What talk_notify_activity writes: title "Talk", body "<actor> liked your post". */
    private fun row(ar: Boolean): InboxItem = InboxItem(
        id = "t1",
        title = if (ar) "توك" else "Talk",
        body = if (ar) "moataz أعجب بمنشورك" else "moataz liked your post",
        createdAt = at(0, 9),
        unread = true,
        kind = "talk",
        target = "post-1",
    )

    @After
    fun reset() {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun cell(name: String, dark: Boolean, ar: Boolean) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    YpTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    val tokens = ddTokens()
                    Box(Modifier.fillMaxWidth().background(LocalAppTheme.current.bgSurface)) {
                        NotifRow(
                            n = row(ar),
                            tokens = tokens,
                            arabic = ar,
                            fresh = true,
                            onOpen = {},
                            onDismiss = {},
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("talk-tag-$name.png")
    }

    @Test fun lightArabic() = cell("light-ar", dark = false, ar = true)
    @Test fun darkArabic() = cell("dark-ar", dark = true, ar = true)
}
