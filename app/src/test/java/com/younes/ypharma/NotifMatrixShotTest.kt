package com.younes.ypharma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpTestStatusBarInset
import com.younes.ypharma.ui.screens2.InboxItem
import com.younes.ypharma.ui.screens2.NotificationsErrorOverride
import com.younes.ypharma.ui.screens2.NotificationsFrameOverride
import com.younes.ypharma.ui.screens2.NotificationsScreen
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * The frame matrix for the rebuilt notifications screen: 4 themes x 2 languages x populated, empty
 * and error, plus the guest prompt in each theme, because his spec draws that as its own card.
 *
 * One test per cell: a Compose rule takes one setContent, so two cells in one test would render the
 * first one twice. The rows are the shapes the server actually writes (talk_notify_activity writes
 * "Talk" as the title and "<actor> liked your post" as the body; the admin notifier writes the
 * version into the update's body), not invented rows: what these frames show is what the screen
 * draws for real data, with the network replaced by the test-only override the screen already had.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h2400dp-port-mdpi-keyshidden-nonav")
class NotifMatrixShotTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun at(daysAgo: Long, hour: Int): String =
        LocalDate.now(zone).minusDays(daysAgo).atTime(hour, 0).atZone(zone).toOffsetDateTime().toString()

    private fun inbox(ar: Boolean): List<InboxItem> = listOf(
        InboxItem(
            id = "u1",
            title = if (ar) "تحديث جديد" else "New update",
            body = if (ar) "الإصدار 1.0.258 متاح الآن." else "Version 1.0.258 is available now.",
            createdAt = at(0, 8),
            unread = true,
            kind = "updates",
            target = "",
        ),
        InboxItem(
            id = "t1",
            title = "Talk",
            body = if (ar) "moataz عمل لايك على البوست بتاعك" else "moataz liked your post",
            createdAt = at(0, 7),
            unread = true,
            kind = "post",
            target = "p1",
        ),
        InboxItem(
            id = "t2",
            title = "Talk",
            body = if (ar) "سارة علّق على البوست بتاعك: شكراً على المعلومة"
                   else "sara commented: thanks for the info",
            createdAt = at(0, 6),
            unread = false,
            kind = "post",
            target = "p2",
        ),
        InboxItem(
            id = "u2",
            title = if (ar) "تحديث جديد" else "New update",
            body = if (ar) "الإصدار 1.0.250 متاح الآن." else "Version 1.0.250 is available now.",
            createdAt = at(1, 20),
            unread = false,
            kind = "updates",
            target = "",
        ),
        InboxItem(
            id = "s1",
            title = if (ar) "تنبيه من الإدارة" else "Notice from the team",
            body = if (ar) "تم تحديث شروط الاستخدام." else "The terms of use were updated.",
            createdAt = at(4, 12),
            unread = false,
            kind = "",
            target = "",
        ),
    )

    @After
    fun tearDown() {
        NotificationsFrameOverride = null
        NotificationsErrorOverride = null
        AppThemeState.style = ThemeStyle.STANDARD
        AppThemeState.mode = ThemeMode.LIGHT
        AppThemeState.systemDark = false
    }

    private fun setTheme(style: ThemeStyle, dark: Boolean) {
        AppThemeState.style = style
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        AppThemeState.systemDark = dark
    }

    private fun cell(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean, screen: @Composable () -> Unit) {
        setTheme(style, dark)
        rule.setShotContent {
            CompositionLocalProvider(YpTestStatusBarInset provides 0.dp) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    screen()
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("notif-after-$name.png")
    }

    private fun populated(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean) {
        NotificationsFrameOverride = inbox(ar)
        NotificationsErrorOverride = null
        cell(name, style, dark, ar) { NotificationsScreen(arabic = ar) }
    }

    /** The same inbox with the hero's own item read, so a hero read and a hero unread sit side by side. */
    private fun inboxHeroRead(ar: Boolean): List<InboxItem> =
        inbox(ar).map { if (it.id == "u1") it.copy(unread = false) else it }

    private fun hero(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean, unread: Boolean) {
        NotificationsFrameOverride = if (unread) inbox(ar) else inboxHeroRead(ar)
        NotificationsErrorOverride = null
        cell(name, style, dark, ar) { NotificationsScreen(arabic = ar) }
    }

    private fun empty(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean) {
        NotificationsFrameOverride = emptyList()
        NotificationsErrorOverride = null
        cell(name, style, dark, ar) { NotificationsScreen(arabic = ar) }
    }

    private fun failed(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean) {
        NotificationsFrameOverride = null
        NotificationsErrorOverride = "NETWORK"
        cell(name, style, dark, ar) { NotificationsScreen(arabic = ar) }
    }

    private fun guest(name: String, style: ThemeStyle, dark: Boolean, ar: Boolean) {
        NotificationsFrameOverride = null
        NotificationsErrorOverride = "AUTH_REQUIRED"
        cell(name, style, dark, ar) { NotificationsScreen(arabic = ar) }
    }

    // ---- populated
    @Test fun populated_light_ar() = populated("light-ar-populated", ThemeStyle.STANDARD, false, true)
    @Test fun populated_light_en() = populated("light-en-populated", ThemeStyle.STANDARD, false, false)
    @Test fun populated_dark_ar() = populated("dark-ar-populated", ThemeStyle.STANDARD, true, true)
    @Test fun populated_dark_en() = populated("dark-en-populated", ThemeStyle.STANDARD, true, false)
    @Test fun populated_glass_light_ar() = populated("glass-light-ar-populated", ThemeStyle.GLASS, false, true)
    @Test fun populated_glass_light_en() = populated("glass-light-en-populated", ThemeStyle.GLASS, false, false)
    @Test fun populated_glass_dark_ar() = populated("glass-dark-ar-populated", ThemeStyle.GLASS, true, true)
    @Test fun populated_glass_dark_en() = populated("glass-dark-en-populated", ThemeStyle.GLASS, true, false)

    // ---- empty
    @Test fun empty_light_ar() = empty("light-ar-empty", ThemeStyle.STANDARD, false, true)
    @Test fun empty_light_en() = empty("light-en-empty", ThemeStyle.STANDARD, false, false)
    @Test fun empty_dark_ar() = empty("dark-ar-empty", ThemeStyle.STANDARD, true, true)
    @Test fun empty_dark_en() = empty("dark-en-empty", ThemeStyle.STANDARD, true, false)
    @Test fun empty_glass_light_ar() = empty("glass-light-ar-empty", ThemeStyle.GLASS, false, true)
    @Test fun empty_glass_light_en() = empty("glass-light-en-empty", ThemeStyle.GLASS, false, false)
    @Test fun empty_glass_dark_ar() = empty("glass-dark-ar-empty", ThemeStyle.GLASS, true, true)
    @Test fun empty_glass_dark_en() = empty("glass-dark-en-empty", ThemeStyle.GLASS, true, false)

    // ---- error
    @Test fun error_light_ar() = failed("light-ar-error", ThemeStyle.STANDARD, false, true)
    @Test fun error_light_en() = failed("light-en-error", ThemeStyle.STANDARD, false, false)
    @Test fun error_dark_ar() = failed("dark-ar-error", ThemeStyle.STANDARD, true, true)
    @Test fun error_dark_en() = failed("dark-en-error", ThemeStyle.STANDARD, true, false)
    @Test fun error_glass_light_ar() = failed("glass-light-ar-error", ThemeStyle.GLASS, false, true)
    @Test fun error_glass_light_en() = failed("glass-light-en-error", ThemeStyle.GLASS, false, false)
    @Test fun error_glass_dark_ar() = failed("glass-dark-ar-error", ThemeStyle.GLASS, true, true)
    @Test fun error_glass_dark_en() = failed("glass-dark-en-error", ThemeStyle.GLASS, true, false)

    // ---- the hero's unread mark: the same list twice, once with the hero unread and once with it read
    @Test fun hero_unread_light_ar() = hero("light-ar-hero-unread", ThemeStyle.STANDARD, false, true, true)
    @Test fun hero_read_light_ar() = hero("light-ar-hero-read", ThemeStyle.STANDARD, false, true, false)
    @Test fun hero_unread_dark_ar() = hero("dark-ar-hero-unread", ThemeStyle.STANDARD, true, true, true)
    @Test fun hero_read_dark_ar() = hero("dark-ar-hero-read", ThemeStyle.STANDARD, true, true, false)

    // ---- guest
    @Test fun guest_light_ar() = guest("light-ar-guest", ThemeStyle.STANDARD, false, true)
    @Test fun guest_dark_ar() = guest("dark-ar-guest", ThemeStyle.STANDARD, true, true)
    @Test fun guest_glass_light_ar() = guest("glass-light-ar-guest", ThemeStyle.GLASS, false, true)
    @Test fun guest_glass_dark_ar() = guest("glass-dark-ar-guest", ThemeStyle.GLASS, true, true)
}
