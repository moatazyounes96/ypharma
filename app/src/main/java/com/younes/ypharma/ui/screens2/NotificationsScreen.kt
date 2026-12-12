package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.components.NotifBadge
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.components.YpPullRefresh
import kotlinx.coroutines.launch

/**
 * Private notifications sent to the signed-in user from the admin panel. Opening the inbox marks them read.
 * Moa's asks: a delete button on every notification (and on all of them at once), only notifications from
 * account creation onward (the server filters that), and tapping a notification takes you to the post or
 * screen it belongs to.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec: the unified curved header with the delete-all control in it, the
 * four-theme tokens, one card per notification with a semantic leading tile, the unread dot beside the
 * title, the relative time, and a round close button. Loading, marking read, deleting and the badge reset
 * are the calls this screen already made.
 */
/**
 * When a notification arrived, in the reader's own terms: relative for today ("5 min ago",
 * "3 h ago"), "Yesterday" for the day before, and a plain date for anything older, in the
 * app's current language. The stored value is a full ISO timestamp; older rows that only
 * carry a date still format, they just never read as "today".
 */
/** The version a notification talks about, when its title or body names one: v1.0.258, 1.0.258. */
internal fun notifVersion(vararg texts: String): String? {
    val re = Regex("""v?(\d+\.\d+\.\d+)""")
    for (t in texts) {
        val m = re.find(runCatching { t }.getOrDefault("")) ?: continue
        return "v" + m.groupValues[1]
    }
    return null
}

internal fun notifWhen(iso: String, arabic: Boolean): String {
    val raw = iso.trim()
    if (raw.isEmpty()) return ""
    val at = runCatching {
        java.time.OffsetDateTime.parse(raw).toInstant()
    }.recoverCatching {
        java.time.LocalDate.parse(raw.take(10)).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
    }.getOrNull() ?: return raw.take(10)
    val zone = java.time.ZoneId.systemDefault()
    val whenLocal = at.atZone(zone)
    val today = java.time.LocalDate.now(zone)
    val day = whenLocal.toLocalDate()
    if (day == today) {
        val mins = java.time.Duration.between(at, java.time.Instant.now()).toMinutes().coerceAtLeast(0)
        return when {
            mins < 1 -> if (arabic) "الآن" else "Just now"
            mins < 60 -> if (arabic) agoArabic(mins.toInt(), "دقيقة", "دقيقتين", "دقائق")
                         else "$mins min ago"
            else -> {
                val hrs = mins / 60
                if (arabic) agoArabic(hrs.toInt(), "ساعة", "ساعتين", "ساعات") else "$hrs h ago"
            }
        }
    }
    if (day == today.minusDays(1)) return if (arabic) "أمس" else "Yesterday"
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH)
    return day.format(fmt)
}

internal data class InboxItem(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val unread: Boolean,
    val kind: String,
    val target: String
)

/** Test-only: the frames render a filled inbox without the network. Null in the app. */
internal var NotificationsFrameOverride: List<InboxItem>? = null

/** Test-only: the frames render the error state without the network. Null in the app. */
internal var NotificationsErrorOverride: String? = null

@Composable
fun NotificationsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenTarget: (String, String) -> Unit = { _, _ -> }
) {
    var items by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var confirmOne by remember { mutableStateOf<InboxItem?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(reload) {
        loading = true
        val ov = NotificationsFrameOverride
        if (ov != null) {
            items = ov
            error = null
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        val forcedError = NotificationsErrorOverride
        if (forcedError != null) {
            items = emptyList()
            error = forcedError
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        val r = CommunityApi.myNotifications()
        error = if (r.ok) null else r.error
        val a = r.data?.optJSONArray("items")
        if (a != null) {
            val parsed = (0 until a.length()).map {
                a.getJSONObject(it).let { o ->
                    InboxItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        body = o.optString("body"),
                        createdAt = o.optString("created_at"),
                        unread = o.isNull("read_at"),
                        kind = if (o.isNull("target_kind")) "" else o.optString("target_kind"),
                        target = if (o.isNull("target_id")) "" else o.optString("target_id")
                    )
                }
            }
            items = parsed
            // Opening the inbox reads it: mark every unread item read, then refresh the flags locally.
            parsed.filter { it.unread }.forEach { CommunityApi.markNotificationRead(it.id) }
            items = items.map { it.copy(unread = false) }
            // Opening the inbox clears the bottom-bar badge.
            NotifBadge.count = 0
        }
        loading = false
        refreshing = false
    }

    val tokens = ddTokens()

    Column(Modifier.fillMaxSize().background(tokens.canvas).ddGlassLights(tokens)) {
        DdCurvedHeader(
            tokens = tokens,
            ar = arabic,
            title = if (arabic) "الإشعارات" else "Notifications",
            onBack = null,
            trailing = {
                // His spec item 1: the unread count as a compact mint pill next to the title, hidden
                // at zero, and two glass action pills. The count is the live unread count, so it falls
                // the moment a row is read rather than being a number we set once.
                val unreadCount = items.count { it.unread }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (unreadCount > 0) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF4FD39C))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (arabic) "$unreadCount جديد" else "$unreadCount new",
                                style = ddSt(10f, FontWeight.ExtraBold, Color(0xFF06281F)),
                                maxLines = 1,
                            )
                        }
                    }
                    if (items.isNotEmpty()) {
                        Box(
                            Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(11.dp))
                                .clickable {
                                    scope.launch {
                                        items.filter { it.unread }.forEach { CommunityApi.markNotificationRead(it.id) }
                                        items = items.map { it.copy(unread = false) }
                                        NotifBadge.count = 0
                                    }
                                }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (arabic) "قراءة الكل" else "Mark all read",
                                style = ddSt(10.5f, FontWeight.ExtraBold, tokens.headerInk),
                                maxLines = 1,
                            )
                        }
                        Box(
                            Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(11.dp))
                                .clickable { confirmAll = true }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (arabic) "حذف الكل" else "Delete all",
                                style = ddSt(10.5f, FontWeight.ExtraBold, tokens.headerInk),
                                maxLines = 1,
                            )
                        }
                    }
                }
            },
        )

        // Segmented filter bar, his spec item 2: one recessed container, three tabs, a count on each.
        // The counts are computed from the same classifier the rows use, so a tab and its rows can
        // never disagree about what is a Talk item.
        if (items.isNotEmpty()) {
            val talkCount = items.count { classifyNotification(it.kind, it.title) == NotifCategory.TALK }
            val updateCount = items.count { classifyNotification(it.kind, it.title) == NotifCategory.UPDATE }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.recessed)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    Triple("all", if (arabic) "الكل" else "All", items.size),
                    Triple("talk", if (arabic) "توك" else "Talk", talkCount),
                    Triple("updates", if (arabic) "التحديثات" else "Updates", updateCount),
                ).forEach { (key, label, count) ->
                    val active = filter == key
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .then(if (active) Modifier.background(tokens.card) else Modifier)
                            .clickable { filter = key }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            style = ddSt(
                                11.5f,
                                if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                if (active) tokens.textPrimary else tokens.textSecondary,
                            ),
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(count.toString(), style = ddSt(10f, FontWeight.ExtraBold, tokens.emerald), maxLines = 1)
                    }
                }
            }
        }

        YpPullRefresh(
            refreshing = refreshing,
            onRefresh = { refreshing = true; reload++ },
            modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp)) {
                when {
                    loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = tokens.brandInk, strokeWidth = 2.5.dp)
                    error != null -> Text(
                        // Guests get an honest sign-in prompt instead of a bare failure (1061, settings QA).
                        if (error == "AUTH_REQUIRED") (if (arabic) "سجّل الدخول لعرض الإشعارات." else "Sign in to see notifications.")
                        else (if (arabic) "تعذر التحميل." else "Could not load."),
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.align(Alignment.Center),
                    )
                    items.isEmpty() -> DdCard(
                        tokens = tokens,
                        radius = 24.dp,
                        padding = 20.dp,
                        watermark = { DdWatermark(YpIcons.Bell, tokens.brand.copy(alpha = 0.12f)) },
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            DdIconTile(YpIcons.Bell, tokens.textSecondary, tokens, size = 48.dp, radius = 16.dp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (arabic) "لا توجد إشعارات حالياً" else "No notifications right now",
                            style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    }
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val visible = when (filter) {
                            "talk" -> items.filter { classifyNotification(it.kind, it.title) == NotifCategory.TALK }
                            "updates" -> items.filter { classifyNotification(it.kind, it.title) == NotifCategory.UPDATE }
                            else -> items
                        }
                        if (visible.isEmpty()) {
                            item {
                                Text(
                                    if (arabic) "مفيش إشعارات في القسم ده." else "Nothing in this tab.",
                                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        // His spec item 4: the newest update in the filtered list becomes a hero
                        // card, so an app update is not one more row in a list of them.
                        val hero = visible.firstOrNull()
                            ?.takeIf { classifyNotification(it.kind, it.title) == NotifCategory.UPDATE }
                        if (hero != null) {
                            item {
                                val kicker = buildString {
                                    append(if (arabic) "أحدث إصدار" else "Latest version")
                                    notifVersion(hero.title, hero.body)?.let { append(" · ").append(it) }
                                    val when_ = notifWhen(hero.createdAt, arabic)
                                    if (when_.isNotBlank()) append(" · ").append(when_)
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF0E2747), Color(0xFF0B4A42), Color(0xFF0A7A4F)),
                                            ),
                                        )
                                        .border(1.dp, Color(0xFF4FD39C).copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                                        .clickable { onOpenTarget(hero.kind, hero.target) }
                                        .padding(16.dp),
                                ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color.White.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                YpIcon(YpIcons.Refresh, null, Color(0xFF4FD39C), size = 22.dp)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                kicker,
                                                style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFF4FD39C)),
                                                maxLines = 1,
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            hero.title,
                                            style = ddSt(15f, FontWeight.ExtraBold, Color.White),
                                            maxLines = 2,
                                        )
                                        if (hero.body.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                hero.body,
                                                style = ddSt(11.5f, FontWeight.Medium, Color.White.copy(alpha = 0.85f)),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF4FD39C))
                                                .clickable { onOpenTarget(hero.kind, hero.target) }
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                        ) {
                                            Text(
                                                if (arabic) "تحديث الآن" else "Update",
                                                style = ddSt(11.5f, FontWeight.ExtraBold, Color(0xFF06281F)),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        items(if (hero != null) visible.drop(1) else visible) { n ->
                            val category = classifyNotification(n.kind, n.title)
                            val isUpdate = category == NotifCategory.UPDATE
                            val isReminder = category == NotifCategory.REMINDER
                            val isTalk = category == NotifCategory.TALK
                            val tint = when {
                                isUpdate -> tokens.brandInk
                                isReminder -> tokens.emerald
                                isTalk -> tokens.accentAvailability
                                else -> tokens.textSecondary
                            }
                            val icon = when {
                                isUpdate -> YpIcons.Refresh
                                isReminder -> YpIcons.DoseClock
                                isTalk -> YpIcons.TalkBubbles
                                else -> YpIcons.Bell
                            }
                            DdCard(tokens = tokens, radius = 16.dp, padding = 14.dp) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = n.kind.isNotBlank() || n.target.isNotBlank()) { onOpenTarget(n.kind, n.target) },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DdIconTile(
                                        icon = icon,
                                        tint = if (n.unread) tint else tokens.textSecondary,
                                        tokens = tokens,
                                        size = 36.dp,
                                        radius = 12.dp,
                                        background = if (n.unread) tint.copy(alpha = 0.12f) else tokens.recessed,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        // Update rows render in the app's language only; the stored
                                        // bilingual row text stays as fallback for older rows.
                                        val dispTitle = if (isUpdate) (if (arabic) "تحديث جديد" else "New update") else n.title
                                        val ver = if (isUpdate) Regex("[0-9]+\\.[0-9.]+").find(n.body)?.value else null
                                        val dispBody = if (isUpdate) {
                                            if (ver != null) {
                                                if (arabic) "الإصدار $ver متاح الآن." else "Version $ver is available."
                                            } else if (arabic) "تحديث جديد متاح الآن." else "A new update is available."
                                        } else n.body
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            if (n.unread) {
                                                Box(Modifier.size(8.dp).clip(CircleShape).background(tokens.brandInk))
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                dispTitle,
                                                style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        if (dispBody.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            if (isUpdate && ver != null && !arabic) {
                                                DdLtr {
                                                    Text(
                                                        dispBody,
                                                        style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    dispBody,
                                                    style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        val whenText = notifWhen(n.createdAt, arabic)
                                        if (whenText.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                whenText,
                                                style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    // Delete this one. Low stakes but not undoable, so it asks first.
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(tokens.recessed)
                                            .border(1.dp, tokens.recessedBorder, CircleShape)
                                            .clickable { confirmOne = n },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        YpIcon(YpIcons.Close, if (arabic) "حذف الإشعار" else "Delete notification", tokens.textPrimary, size = 14.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        YpBottomNav(activeId = "notifications", arabic = arabic, onSelect = onSelectTab)
    }

    confirmOne?.let { n ->
        DdConfirmDialog(
            title = if (arabic) "حذف الإشعار؟" else "Delete notification?",
            body = if (arabic) "هيتشال من عندك بس." else "It will be removed from your inbox only.",
            confirm = if (arabic) "حذف" else "Delete",
            cancel = if (arabic) "إلغاء" else "Cancel",
            onConfirm = {
                confirmOne = null
                items = items.filter { it.id != n.id }
                scope.launch { CommunityApi.notifDelete(n.id) }
            },
            onDismiss = { confirmOne = null },
        )
    }

    if (confirmAll) {
        DdConfirmDialog(
            title = if (arabic) "حذف كل الإشعارات؟" else "Delete all notifications?",
            body = if (arabic) "هيتشالوا من عندك كلهم." else "All of them will be removed from your inbox.",
            confirm = if (arabic) "حذف الكل" else "Delete all",
            cancel = if (arabic) "إلغاء" else "Cancel",
            onConfirm = {
                confirmAll = false
                items = emptyList()
                NotifBadge.count = 0
                scope.launch { CommunityApi.notifDeleteAll() }
            },
            onDismiss = { confirmAll = false },
        )
    }
}

/**
 * An elapsed time in Arabic, with the agreement the count asks for: قبل ساعة, قبل ساعتين, قبل 3 ساعات.
 * The singular noun follows one, the dual follows two, the plural follows three to ten, and eleven and
 * up go back to the singular accusative, which is what a counted noun does.
 */
private fun agoArabic(n: Int, one: String, two: String, many: String): String = when {
    n == 1 -> "قبل " + one
    n == 2 -> "قبل " + two
    n in 3..10 -> "قبل $n " + many
    else -> "قبل $n " + one
}
