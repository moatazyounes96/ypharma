package com.younes.pharmadex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.screens2.InboxItem
import com.younes.pharmadex.ui.screens2.NotifRow
import com.younes.pharmadex.ui.screens2.ddTokens
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.LocalAppTheme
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
 * The Talk mark on a notification row's avatar, with the disc and the ring gone.
 *
 * Moa, 09:33: the small mark at the avatar's bottom corner had a filled disc behind it and a ring
 * cutting it out of the row. He asked for the mark itself with no frame and no background, so both
 * cells here are the app's own row on the release branch, one per theme.
 *
 * The last two cells are not the row: they are the same mark at the same size and position over a
 * stand-in portrait gradient, which is the only way to answer his question about a photograph
 * without putting a stranger's face in the app. They are labelled in their file names.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h900dp-port-mdpi-keyshidden-nonav")
class TalkBadgeRowScreenShotTest {

    @get:Rule val rule = createComposeRule()

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun at(daysAgo: Long, hour: Int): String =
        LocalDate.now(zone).minusDays(daysAgo).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

    private fun row(ar: Boolean): InboxItem = InboxItem(
        id = "t1",
        title = if (ar) "توك" else "Talk",
        // A Latin display name over an Arabic action is the real mixed-script row, and it is the
        // shape that actually gives the avatar its initials.
        body = if (ar) "Moataz Younes عمل لايك على البوست بتاعك" else "Moataz Younes liked your post",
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

    private fun theme(dark: Boolean) {
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    /** One real notification row from the screen, composed as the list composes it. */
    private fun rowCell(name: String, dark: Boolean) {
        theme(dark)
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    val tokens = ddTokens()
                    Box(Modifier.fillMaxWidth().background(LocalAppTheme.current.bgSurface)) {
                        NotifRow(
                            n = row(true),
                            tokens = tokens,
                            arabic = true,
                            fresh = true,
                            onOpen = {},
                            onDismiss = {},
                        )
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("badge-row-$name.png")
    }

    /**
     * The mark alone over a portrait-toned ramp, at the avatar's 46dp and the mark's 15dp in the
     * bottom-end corner. A stand-in for a photograph, not a photograph.
     */
    private fun standInCell(name: String, dark: Boolean) {
        theme(dark)
        rule.setContent {
            PharmadexTheme {
                CompositionLocalProvider(
                    PdTestStatusBarInset provides 0.dp,
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.fillMaxWidth().background(LocalAppTheme.current.bgSurface)) {
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFF0D3B4), Color(0xFFB98B62), Color(0xFF4A3324)),
                                    ),
                                ),
                        ) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp)
                                    .size(20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                PdIcon(PdIcons.TalkBubbles, null, Color.Unspecified, size = 18.dp)
                            }
                        }
                    }
                }
            }
        }
        rule.settleForShot()
        rule.onRoot().captureRoboImage("badge-photo-standin-$name.png")
    }

    @Test fun rowLight() = rowCell("light", dark = false)
    @Test fun rowDark() = rowCell("dark", dark = true)
    @Test fun standInLight() = standInCell("light", dark = false)
    @Test fun standInDark() = standInCell("dark", dark = true)
}
