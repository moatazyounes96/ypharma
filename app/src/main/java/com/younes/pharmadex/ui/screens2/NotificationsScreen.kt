package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ui.components.NotifBadge
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdPullRefresh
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
    // The month name in the app's language, the numbers Western: a formatter built from Locale("ar")
    // prints the day and year in Arabic-Indic digits unless the decimal style is pinned (Moa, 10 Dec).
    val fmt = java.time.format.DateTimeFormatter
        .ofPattern("d MMM yyyy", if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH)
        .withDecimalStyle(java.time.format.DecimalStyle.STANDARD)
    return day.format(fmt)
}

/**
 * One row of my_notifications as the screen draws it.
 *
 * It is its own function so the payload contract can be tested without a screen: a frame fixture and
 * a real row reach the screen by different roads, and only this one is the road the app actually
 * takes. actor_id is the id the Talk row's photo is looked up by, and it is absent from every row
 * written before that column existed.
 */
internal fun inboxItemFrom(o: org.json.JSONObject): InboxItem = InboxItem(
    id = o.optString("id"),
    title = o.optString("title"),
    body = o.optString("body"),
    createdAt = o.optString("created_at"),
    unread = o.isNull("read_at"),
    kind = if (o.isNull("target_kind")) "" else o.optString("target_kind"),
    target = if (o.isNull("target_id")) "" else o.optString("target_id"),
    versionCode = if (o.isNull("version_code")) null else o.optInt("version_code", 0).takeIf { it > 0 },
    actor = if (o.isNull("actor_id")) null else o.optString("actor_id").takeIf { it.isNotBlank() },
    // The actor's own name and role, so the row shows what talk shows: the same name, title
    // included, rather than a name reconstructed from the action sentence. Both come from the
    // profile the RPC joins on actor_id, and both are absent on a row that has no actor.
    actorNameAr = if (o.isNull("actor_name_ar")) null else o.optString("actor_name_ar").takeIf { it.isNotBlank() },
    actorNameEn = if (o.isNull("actor_name_en")) null else o.optString("actor_name_en").takeIf { it.isNotBlank() },
    actorRole = if (o.isNull("actor_role")) null else o.optString("actor_role").takeIf { it.isNotBlank() },
)

internal data class InboxItem(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val unread: Boolean,
    val kind: String,
    val target: String,
    /**
     * A row whose moment has passed and whose only content is that it passed. It recedes: the tile
     * drops to the neutral surface and the unread bar to the muted line, so the row that still wants
     * an action is the one carrying weight. False for every row the server writes.
     */
    val muted: Boolean = false,
    /** The release an update row was written for, when the server sends it. */
    val versionCode: Int? = null,
    /** Who did it, for a Talk row: the id the photo is looked up by. Null until the server sends one. */
    val actor: String? = null,
    /** The actor's profile name in each language, and their role, for the title talk also draws. */
    val actorNameAr: String? = null,
    val actorNameEn: String? = null,
    val actorRole: String? = null
)

/**
 * A local dose row as the inbox row it becomes. The medicine is the row's title so it reads first,
 * and the body says what the row is asking: due now, or the window closed.
 */
private fun com.younes.pharmadex.reminders.data.DoseInboxRow.toInboxItem(arabic: Boolean): InboxItem {
    val when_ = java.time.Instant.ofEpochMilli(atMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toOffsetDateTime()
        .toString()
    val body = when (kind) {
        com.younes.pharmadex.reminders.data.DoseInboxKind.DUE ->
            if (arabic) "الجرعة ميعادها الآن · $amount" else "Dose is due now · $amount"
        com.younes.pharmadex.reminders.data.DoseInboxKind.MISSED ->
            if (arabic) "فات ميعاد الجرعة · $amount" else "Dose was missed · $amount"
    }
    return InboxItem(
        id = DOSE_ROW_PREFIX + eventId,
        title = medicine,
        body = body,
        createdAt = when_,
        unread = unread,
        kind = "reminder",
        target = DOSE_TARGET_PREFIX + eventId,
        muted = kind == com.younes.pharmadex.reminders.data.DoseInboxKind.MISSED,
    )
}

/** Newest first, comparing instants: ISO strings with different offsets do not sort as text. */
private fun newestFirst(items: List<InboxItem>): List<InboxItem> = items.sortedByDescending { row ->
    runCatching { java.time.OffsetDateTime.parse(row.createdAt).toInstant().toEpochMilli() }
        .getOrElse {
            runCatching {
                java.time.LocalDate.parse(row.createdAt.take(10))
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }.getOrDefault(0L)
        }
}

/** Test-only: the frames render a filled inbox without the network. Null in the app. */
internal var NotificationsFrameOverride: List<InboxItem>? = null

/**
 * Where a Talk row's 18dp mark sits, the one thing still undecided between two options: on the
 * avatar with the avatar at 46dp (ON_AVATAR), or out of the avatar in the row's meta line with the
 * avatar at talk's own 30dp (IN_META). Both are drawn for the frames; one is deleted when he picks.
 */
internal enum class TalkBadgeStyle { ON_AVATAR, IN_META }
// Moa, 13 Dec 16:00: option A is in. The badge sits in the row's meta line and the avatar stays at
// talk's own 30dp, because matching talk's avatar was the request and the mark was what pushed it
// off that size. B (the mark on the avatar, avatar at 46dp) is one word away if he wants it back,
// which is why the enum keeps both rather than deleting the loser.
internal var talkBadgeStyle: TalkBadgeStyle = TalkBadgeStyle.IN_META

/** Test-only: the frames render the error state without the network. Null in the app. */
internal var NotificationsErrorOverride: String? = null

/**
 * Test-only: the frames supply the local half of the inbox, already built from real dose entities by
 * the same pure mapper the app uses. Null in the app, where the rows are read from the device.
 */
internal var NotificationsLocalRowsOverride: List<com.younes.pharmadex.reminders.data.DoseInboxRow>? = null

/**
 * Test-only: the frames redirect the dismissal write, because a frame render has no device database
 * to write to. Null in the app, where dismissing a dose row records it in the local inbox state.
 */
internal var NotificationsDismissOverride: ((Long) -> Unit)? = null

/** The id and target prefixes a local dose row carries, so a row can be routed without a lookup. */
private const val DOSE_ROW_PREFIX = "dose-"
private const val DOSE_TARGET_PREFIX = "dose:"
private const val PUSH_ROW_PREFIX = com.younes.pharmadex.data.LocalPushInbox.ID_PREFIX

private fun com.younes.pharmadex.data.LocalPushInbox.Entry.toInboxItem(): InboxItem = InboxItem(
    id = id,
    title = title,
    body = body,
    createdAt = createdAt,
    unread = unread,
    kind = kind,
    target = target,
    versionCode = versionCode,
)

/** Drop any local push row that already exists in the server list (same id or same title+body+day). */
private fun dedupePushAgainstServer(
    pushRows: List<InboxItem>,
    serverRows: List<InboxItem>,
): List<InboxItem> {
    if (pushRows.isEmpty() || serverRows.isEmpty()) return pushRows
    val serverIds = serverRows.map { it.id }.toSet()
    val serverKeys = serverRows.map {
        "${it.title.trim().lowercase()}|${it.body.trim().lowercase()}|${it.createdAt.take(10)}"
    }.toSet()
    return pushRows.filterNot { p ->
        val rawId = p.id.removePrefix(PUSH_ROW_PREFIX)
        val key = "${p.title.trim().lowercase()}|${p.body.trim().lowercase()}|${p.createdAt.take(10)}"
        rawId in serverIds || p.id in serverIds || key in serverKeys
    }
}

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
    // The ids that were unread when this visit opened the inbox. Captured before the inbox is marked
    // read, so a row that arrived on this visit keeps its highlight until the screen is left.
    var freshUnreadIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAllEarlier by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // The reminder rows live in the reminders database on this device: the server never writes one.
    val localDb = remember {
        com.younes.pharmadex.reminders.data.RemindersDatabase.getInstance(context)
    }
    val pushRev = com.younes.pharmadex.data.LocalPushInbox.revision
    LaunchedEffect(reload, arabic, pushRev) {
        if (items.isEmpty()) loading = true
        // The local half of the inbox: dose reminders + received FCM push notifications.
        val localDoseRows = (NotificationsLocalRowsOverride ?: runCatching {
            com.younes.pharmadex.reminders.data.loadDoseInboxRows(localDb)
        }.getOrDefault(emptyList())).map { it.toInboxItem(arabic) }
        val localPushRows = if (NotificationsFrameOverride != null || NotificationsErrorOverride != null) {
            emptyList()
        } else {
            runCatching {
                com.younes.pharmadex.data.LocalPushInbox.list(context).map { it.toInboxItem() }
            }.getOrDefault(emptyList()).filterNot { row ->
                com.younes.pharmadex.data.isSupersededUpdate(
                    row.kind, row.title, row.body, row.versionCode,
                    com.younes.pharmadex.BuildConfig.VERSION_NAME,
                    com.younes.pharmadex.BuildConfig.VERSION_CODE,
                )
            }
        }
        val ov = NotificationsFrameOverride
        if (ov != null) {
            val merged = newestFirst(ov + localDoseRows)
            items = merged
            freshUnreadIds = merged.filter { it.unread }.map { it.id }.toSet()
            error = null
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        val forcedError = NotificationsErrorOverride
        if (forcedError != null) {
            items = emptyList()
            freshUnreadIds = emptySet()
            error = forcedError
            loading = false
            refreshing = false
            return@LaunchedEffect
        }
        val r = CommunityApi.myNotifications()
        val a = r.data?.optJSONArray("items")
        val markSeen: suspend (String) -> Unit = { id ->
            when {
                id.startsWith(DOSE_ROW_PREFIX) -> {
                    id.removePrefix(DOSE_ROW_PREFIX).toLongOrNull()?.let {
                        com.younes.pharmadex.reminders.data.markDoseRowsSeen(localDb, listOf(it))
                    }
                }
                id.startsWith(PUSH_ROW_PREFIX) -> {
                    com.younes.pharmadex.data.LocalPushInbox.markRead(context, id)
                }
                else -> {
                    CommunityApi.markNotificationRead(id)
                }
            }
        }
        if (r.ok) {
            error = null
            val parsed = (0 until (a?.length() ?: 0)).map {
                a!!.getJSONObject(it).let { o -> inboxItemFrom(o) }
            }
            val shown = parsed.filterNot { row ->
                com.younes.pharmadex.data.isSupersededUpdate(
                    row.kind, row.title, row.body, row.versionCode,
                    com.younes.pharmadex.BuildConfig.VERSION_NAME,
                    com.younes.pharmadex.BuildConfig.VERSION_CODE,
                )
            }
            val uniquePushes = dedupePushAgainstServer(localPushRows, shown)
            val opened = openInbox(
                { newestFirst(shown + uniquePushes + localDoseRows) },
                markSeen,
            )
            items = opened.items
            freshUnreadIds = opened.freshUnreadIds
            NotifBadge.count = 0
        } else {
            val localCombined = newestFirst(localPushRows + localDoseRows)
            if (localCombined.isNotEmpty()) {
                // Offline or guest with local push/dose notifications: display them cleanly instead of an error wall.
                error = null
                val opened = openInbox({ localCombined }, markSeen)
                items = opened.items
                freshUnreadIds = opened.freshUnreadIds
                NotifBadge.count = 0
            } else {
                error = r.error
            }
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
                // His spec item 1: the count of newly arrived unread items as a compact mint pill
                // next to the title, hidden at zero, and two glass action pills. The pill counts the
                // rows this visit arrived with that are still on screen, so it is derived from the
                // list rather than frozen at the visit's start: dismissing a row (or deleting all)
                // takes it out of the count at the moment it leaves the list. freshUnreadIds still
                // drives the row highlight, because opening the inbox reads the rows and a highlight
                // must not go grey under the reader's eyes.
                val unreadCount = items.count { it.id in freshUnreadIds }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (unreadCount > 0) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF15A1F8))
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
                                        val localIds = items.filter { it.unread && it.id.startsWith(DOSE_ROW_PREFIX) }
                                            .mapNotNull { it.target.removePrefix(DOSE_TARGET_PREFIX).toLongOrNull() }
                                        com.younes.pharmadex.reminders.data.markDoseRowsSeen(localDb, localIds)
                                        com.younes.pharmadex.data.LocalPushInbox.markAllRead(context)
                                        items.filter { it.unread && !it.id.startsWith(DOSE_ROW_PREFIX) && !it.id.startsWith(PUSH_ROW_PREFIX) }
                                            .forEach { CommunityApi.markNotificationRead(it.id) }
                                        items = items.map { it.copy(unread = false) }
                                        freshUnreadIds = emptySet()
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
            val reminderCount = items.count { classifyNotification(it.kind, it.title) == NotifCategory.REMINDER }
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
                // His spec item 2: the reminders tab only when the inbox actually holds one. No server
                // writer emits a reminder row today, so this tab stays hidden on real data.
                buildList {
                    add(Triple("all", if (arabic) "الكل" else "All", items.size))
                    add(Triple("talk", if (arabic) "المجتمع" else "Talk", talkCount))
                    add(Triple("updates", if (arabic) "التحديثات" else "Updates", updateCount))
                    if (reminderCount > 0) {
                        add(Triple("reminders", if (arabic) "التذكيرات" else "Reminders", reminderCount))
                    }
                }.forEach { (key, label, count) ->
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

        // The dock floats over the inbox, and the list keeps the full page height: the content
        // scrolls under the bar and its last row clears it by the bar's height plus the inset
        // (owner, 24 Dec 2026).
        val dockInset = com.younes.pharmadex.ui.components.rememberDockInset()
        Box(Modifier.weight(1f)) {
        PdPullRefresh(
            refreshing = refreshing,
            onRefresh = { refreshing = true; reload++ },
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                when {
                    loading -> CircularProgressIndicator(
                        Modifier.align(Alignment.Center),
                        color = tokens.brandInk,
                        strokeWidth = 2.5.dp,
                    )
                    error != null -> NotifStateSlot {
                        // A guest is told to sign in; anything else is a load that can be retried.
                        if (error == "AUTH_REQUIRED") {
                            NotifGuestCard(tokens = tokens, arabic = arabic)
                        } else {
                            NotifErrorCard(tokens = tokens, arabic = arabic, onRetry = { reload++ })
                        }
                    }
                    items.isEmpty() -> NotifStateSlot {
                        NotifEmptyCard(tokens = tokens, arabic = arabic, forTab = false)
                    }
                    else -> {
                        val visible = when (filter) {
                            "talk" -> items.filter { classifyNotification(it.kind, it.title) == NotifCategory.TALK }
                            "updates" -> items.filter { classifyNotification(it.kind, it.title) == NotifCategory.UPDATE }
                            "reminders" -> items.filter { classifyNotification(it.kind, it.title) == NotifCategory.REMINDER }
                            else -> items
                        }
                        // His spec item 4: the newest update in the filtered list is a hero card, so an
                        // app update is not one more row inside a list of them.
                        val hero = visible.firstOrNull()
                            ?.takeIf { classifyNotification(it.kind, it.title) == NotifCategory.UPDATE }
                        val rest = if (hero != null) visible.drop(1) else visible
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + dockInset),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (hero != null) {
                                item {
                                    NotifHeroCard(
                                        tokens = tokens,
                                        arabic = arabic,
                                        hero = hero,
                                        fresh = hero.id in freshUnreadIds,
                                    ) {
                                        onOpenTarget(hero.kind, hero.target)
                                    }
                                }
                            }
                            if (visible.isEmpty()) {
                                item { NotifEmptyCard(tokens = tokens, arabic = arabic, forTab = true) }
                            }
                            // His spec item 5: one card per day group, rows inside it separated by a
                            // hairline, so the list reads as three surfaces rather than N cards.
                            notifGroups(rest).forEach { group ->
                                item {
                                    NotifGroupHeader(
                                        day = group.day,
                                        count = group.items.size,
                                        tokens = tokens,
                                        arabic = arabic,
                                    )
                                }
                                item {
                                    DdCard(tokens = tokens, radius = 22.dp, padding = 0.dp) {
                                        val shown = if (group.day == NotifDay.EARLIER && !showAllEarlier) {
                                            group.items.take(EARLIER_PAGE)
                                        } else {
                                            group.items
                                        }
                                        shown.forEachIndexed { index, n ->
                                            if (index > 0) DdDivider(tokens)
                                            NotifRow(
                                                n = n,
                                                tokens = tokens,
                                                arabic = arabic,
                                                fresh = n.id in freshUnreadIds,
                                                onOpen = { onOpenTarget(n.kind, n.target) },
                                                onDismiss = { confirmOne = n },
                                            )
                                        }
                                        if (group.day == NotifDay.EARLIER && group.items.size > EARLIER_PAGE) {
                                            DdDivider(tokens)
                                            NotifShowMore(
                                                tokens = tokens,
                                                arabic = arabic,
                                                hidden = group.items.size - EARLIER_PAGE,
                                                expanded = showAllEarlier,
                                                onToggle = { showAllEarlier = !showAllEarlier },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

            Box(Modifier.align(Alignment.BottomCenter)) {
                PdBottomNavOverlay(activeId = "notifications", arabic = arabic, onSelect = onSelectTab)
            }
        }
    }

    confirmOne?.let { n ->
        val isDose = n.id.startsWith(DOSE_ROW_PREFIX)
        DdConfirmDialog(
            title = if (arabic) "حذف الإشعار؟" else "Delete notification?",
            // A reminder row is not a dose action. The copy says so, because a dialog that only says
            // "removed from your inbox" leaves him guessing whether the medicine was recorded.
            body = when {
                isDose && arabic -> "سيُزال من الإشعارات فقط، والجرعة كما هي."
                isDose -> "It leaves the inbox only. The dose itself is unchanged."
                arabic -> "سيُزال من حسابك فقط."
                else -> "It will be removed from your inbox only."
            },
            confirm = if (arabic) "حذف" else "Delete",
            cancel = if (arabic) "إلغاء" else "Cancel",
            onConfirm = {
                confirmOne = null
                items = items.filter { it.id != n.id }
                if (isDose) {
                    n.target.removePrefix(DOSE_TARGET_PREFIX).toLongOrNull()?.let { eventId ->
                        val hook = NotificationsDismissOverride
                        scope.launch {
                            if (hook != null) hook(eventId)
                            else com.younes.pharmadex.reminders.data.dismissDoseRow(localDb, eventId)
                        }
                    }
                } else if (n.id.startsWith(PUSH_ROW_PREFIX)) {
                    com.younes.pharmadex.data.LocalPushInbox.delete(context, n.id)
                } else {
                    scope.launch {
                        val res = CommunityApi.notifDelete(n.id)
                        if (!res.ok) items = listOf(n) + items.filter { it.id != n.id }
                    }
                }
            },
            onDismiss = { confirmOne = null },
        )
    }

    if (confirmAll) {
        DdConfirmDialog(
            title = if (arabic) "حذف كل الإشعارات؟" else "Delete all notifications?",
            body = if (arabic) "ستُزال جميعها من حسابك." else "All of them will be removed from your inbox.",
            confirm = if (arabic) "حذف الكل" else "Delete all",
            cancel = if (arabic) "إلغاء" else "Cancel",
            onConfirm = {
                confirmAll = false
                // Deleting all takes the reminder rows out of the inbox too, and again records nothing
                // about the medication: dismissal is an inbox action, never a dose action.
                val doseIds = items.filter { it.id.startsWith(DOSE_ROW_PREFIX) }
                    .mapNotNull { it.target.removePrefix(DOSE_TARGET_PREFIX).toLongOrNull() }
                items = emptyList()
                NotifBadge.count = 0
                val hook = NotificationsDismissOverride
                com.younes.pharmadex.data.LocalPushInbox.deleteAll(context)
                scope.launch {
                    doseIds.forEach {
                        if (hook != null) hook(it)
                        else com.younes.pharmadex.reminders.data.dismissDoseRow(localDb, it)
                    }
                    CommunityApi.notifDeleteAll()
                }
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

// ---------------------------------------------------------------------------------------------
// The inbox itself: day groups, one row per notification, and the three non-list states.
// ---------------------------------------------------------------------------------------------

/** How many of the older rows the list shows before the show-more row appears. */
private const val EARLIER_PAGE = 3

/** The empty, error and guest states all sit in the same padded slot above the bottom bar. */
@Composable
private fun NotifStateSlot(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 16.dp),
        content = content,
    )
}

/** اليوم / أمس / سابقاً, with the row count on the far end so a group's size is legible at a glance. */
@Composable
private fun NotifGroupHeader(day: NotifDay, count: Int, tokens: DdTokens, arabic: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when (day) {
                NotifDay.TODAY -> if (arabic) "اليوم" else "Today"
                NotifDay.YESTERDAY -> if (arabic) "أمس" else "Yesterday"
                NotifDay.EARLIER -> if (arabic) "سابقاً" else "Earlier"
            },
            style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(
            text = count.toString(),
            style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
            textAlign = TextAlign.Start,
            maxLines = 1,
        )
    }
}

/**
 * One notification. Talk rows lead with the actor's initials on the brand gradient and carry the
 * app's own Talk mark; every other category leads with its own tinted icon tile. The unread state is
 * a tinted wash plus the accent bar on the start edge, so it reads in all four themes without relying
 * on a dot that the dark themes swallow.
 */
@Composable
internal fun NotifRow(
    n: InboxItem,
    tokens: DdTokens,
    arabic: Boolean,
    fresh: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val category = classifyNotification(n.kind, n.title)
    val tint = when (category) {
        NotifCategory.UPDATE -> tokens.brandInk
        NotifCategory.REMINDER -> tokens.emerald
        NotifCategory.TALK -> tokens.accentAvailability
        NotifCategory.SYSTEM -> tokens.textSecondary
    }
    // A line that mixes an actor with an action mixes scripts too ("moataz" + an Arabic action), and
    // TextDirection.Content then takes its direction from the first strong character: a Latin name in
    // an Arabic page laid the line out left-to-right and pushed the actor to the end of it. The
    // paragraph follows the page instead, so the actor always leads.
    // A missed dose is not an error, so it gets no colour of its own: it recedes instead. The tile
    // goes to the neutral surface tone, which leaves the row that is due now as the only row on the
    // list carrying the emerald weight that asks for an action. The wash and the category pill stay
    // as they are, because they say what the row is rather than how much it wants.
    //
    // "Unread" and "wants an action" are two different facts, and a row can carry both. Muting the
    // tile says this dose's window has closed and it no longer competes for attention; it must not
    // also claim he has seen it. A missed dose he has not looked at is the one where silence is
    // worst, because nothing else on the screen will tell him later. So the unread bar goes to the
    // muted ink rather than to the muted line: measured against the row behind it, the muted line
    // gave 1.94 in the dark theme and 1.23 in the light one, which is not a quiet signal but an
    // absent one, and the muted ink gives 6.91 and 4.72.
    val tileBackground = if (n.muted) tokens.recessed else tint.copy(alpha = 0.14f)
    val tileInk = if (n.muted) tokens.textSecondary else tint
    val barInk = if (n.muted) tokens.textSecondary else tint
    val dir = if (arabic) TextDirection.Rtl else TextDirection.Ltr
    val split = if (category == NotifCategory.TALK) splitTalkActor(n.body) else null
    val head = split?.first ?: n.title
    val tail = split?.second ?: n.body
    val line = buildAnnotatedString {
        if (head.isNotBlank()) {
            withStyle(SpanStyle(color = tokens.textPrimary, fontWeight = FontWeight.ExtraBold)) { append(head) }
            if (tail.isNotBlank()) append(" ")
        }
        if (tail.isNotBlank()) {
            withStyle(SpanStyle(color = tokens.textSecondary, fontWeight = FontWeight.Medium)) { append(tail) }
        }
    }
    val tag = when (category) {
        NotifCategory.UPDATE -> notifVersion(n.title, n.body) ?: (if (arabic) "تحديث" else "Update")
        NotifCategory.TALK -> if (arabic) "المجتمع" else "Talk"
        NotifCategory.REMINDER -> if (arabic) "تذكير" else "Reminder"
        NotifCategory.SYSTEM -> if (arabic) "النظام" else "System"
    }
    val icon = when (category) {
        NotifCategory.UPDATE -> PdIcons.Refresh
        NotifCategory.REMINDER -> PdIcons.DoseClock
        NotifCategory.TALK -> PdIcons.TalkBubbles
        NotifCategory.SYSTEM -> PdIcons.Bell
    }
    Box(
        Modifier
            .fillMaxWidth()
            .background(if (fresh) tint.copy(alpha = 0.06f) else Color.Transparent),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            if (fresh) {
                Box(Modifier.width(3.5.dp).fillMaxHeight().background(barInk))
            }
            Row(
                Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 15.dp)
                    .clickable(enabled = n.kind.isNotBlank() || n.target.isNotBlank(), onClick = onOpen),
                verticalAlignment = Alignment.Top,
            ) {
                if (category == NotifCategory.TALK) {
                    TalkActorAvatar(actor = head, actorId = n.actor, tokens = tokens)
                } else {
                    DdIconTile(
                        icon = icon,
                        tint = tileInk,
                        tokens = tokens,
                        size = 46.dp,
                        radius = 15.dp,
                        background = tileBackground,
                    )
                }
                Spacer(Modifier.width(12.dp))
                // The 34dp end inset is the dismiss button's lane, so a long body never runs under it.
                Column(Modifier.weight(1f).padding(end = 34.dp)) {
                    // A Talk row is a person, so it is drawn the way a Talk post's author is drawn:
                    // the name on its own line in talk's typography (bold, 14sp/16sp, one line,
                    // ellipsis) with the action under it, instead of one 12.5sp sentence that mixes
                    // the two. Moa, 13 Dec: the name and the avatar should read as the same app as
                    // talk, so the size and the weight here are talk's, not this screen's.
                    if (category == NotifCategory.TALK && head.isNotBlank()) {
                        // The same name talk draws, built the same way: the actor's profile name with
                        // the professional title when their role carries one. Falling back to the
                        // name parsed out of the sentence only when the row has no profile.
                        val titled = com.younes.pharmadex.ui.components.UserIdentity.name(
                            if (arabic) (n.actorNameAr ?: n.actorNameEn ?: head) else (n.actorNameEn ?: n.actorNameAr ?: head),
                            arabic,
                            withTitle = n.actorRole?.lowercase() in listOf("pharmacist", "doctor", "dentist"),
                        )
                        Text(
                            text = titled,
                            style = ddSt(14f, FontWeight.Bold, tokens.textPrimary, lh = 16f).copy(textDirection = dir),
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                        Text(
                            text = tail,
                            style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary, lh = 18f).copy(textDirection = dir),
                            textAlign = TextAlign.Start,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else Text(
                        text = line,
                        style = ddSt(12.5f, FontWeight.Medium, tokens.textPrimary, lh = 18f).copy(textDirection = dir),
                        textAlign = TextAlign.Start,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DdPill(text = tag, background = tint.copy(alpha = 0.14f), foreground = tint)
                        Spacer(Modifier.width(8.dp))
                        if (category == NotifCategory.TALK && talkBadgeStyle == TalkBadgeStyle.IN_META) {
                            TalkBadgeInline()
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = notifWhen(n.createdAt, arabic),
                            style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(
                PdIcons.Close,
                if (arabic) "حذف الإشعار" else "Delete notification",
                tokens.textSecondary,
                size = 14.dp,
            )
        }
    }
}

/**
 * The actor's face: their uploaded photo when they have one, otherwise their initials centred on
 * the navy-to-emerald brand gradient. Both carry the app's own Talk mark alone at the bottom-end
 * corner: Moa, 09:33, the mark has no frame and no background, so the filled disc and the cut-out
 * ring are gone and the artwork sits straight on the avatar. The photo is looked up by the actor's
 * id, which the row carries as actor_id; a row from a server that does not send it draws the
 * initials exactly as before, so nothing here waits on the network to look right.
 */
@Composable
private fun TalkActorAvatar(actor: String, actorId: String?, tokens: DdTokens) {
    // Moa, 13 Dec: show the name and the avatar the way talk does, so this row and a talk post read
    // as one app. The avatar is talk's own component at talk's own size (30dp): it carries the
    // uploaded photo when there is one and the drawn role avatar when there is not, so this screen
    // no longer draws its own initials circle. The 18dp Talk mark he approved at 09:54 is untouched,
    // no disc and no ring, in the same 20dp corner box.
    // A: the avatar at talk's own 30dp with the mark moved to the meta line. B: the avatar at 46dp
    // with the mark on it, as approved at 09:54. One of the two goes once he has picked.
    val avatarSize = if (talkBadgeStyle == TalkBadgeStyle.IN_META) 30.dp else 46.dp
    Box(Modifier.size(avatarSize)) {
        com.younes.pharmadex.ui.components.AuthorAvatar(
            authorId = actorId ?: "",
            role = "",
            seed = com.younes.pharmadex.ui.components.authorSeed(actorId ?: actor, null),
            size = avatarSize,
        )
        if (talkBadgeStyle == TalkBadgeStyle.ON_AVATAR) {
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

/** The mark on its own, for the meta line in option A: same 18dp artwork, no disc, no ring. */
@Composable
private fun TalkBadgeInline() {
    PdIcon(PdIcons.TalkBubbles, null, Color.Unspecified, size = 18.dp)
}

/** The show-more row under the older group, from the mockup's toggle. */
@Composable
private fun NotifShowMore(
    tokens: DdTokens,
    arabic: Boolean,
    hidden: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (expanded) {
                if (arabic) "عرض أقل" else "Show less"
            } else {
                if (arabic) "عرض $hidden إشعارات أقدم" else "Show $hidden older notifications"
            },
            style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
    }
}

@Composable
private fun NotifEmptyCard(tokens: DdTokens, arabic: Boolean, forTab: Boolean) {
    DdCard(
        tokens = tokens,
        radius = 22.dp,
        padding = 20.dp,
        watermark = { DdWatermark(PdIcons.Bell, tokens.brand.copy(alpha = 0.10f)) },
    ) {
        NotifStateMark(PdIcons.Bell, tokens.accentAvailability)
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (forTab) {
                if (arabic) "لا توجد إشعارات في هذا القسم" else "Nothing in this tab"
            } else {
                if (arabic) "لا توجد إشعارات حالياً" else "No notifications right now"
            },
            style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (forTab) {
                if (arabic) "جرّب تبويبًا آخر." else "Try another tab."
            } else {
                if (arabic) "تحديثات التطبيق وردود «المجتمع» ستظهر هنا." else "App updates and Talk replies will show up here."
            },
            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NotifErrorCard(tokens: DdTokens, arabic: Boolean, onRetry: () -> Unit) {
    DdCard(tokens = tokens, radius = 22.dp, padding = 20.dp) {
        NotifStateMark(PdIcons.TriangleAlert, tokens.brand)
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (arabic) "تعذر تحميل الإشعارات" else "Could not load notifications",
            style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (arabic) "تحقق من الاتصال وحاول مرة أخرى." else "Check your connection and try again.",
            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.brand)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = if (arabic) "إعادة المحاولة" else "Try again",
                    style = ddSt(11.5f, FontWeight.ExtraBold, Color.White),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NotifGuestCard(tokens: DdTokens, arabic: Boolean) {
    DdCard(tokens = tokens, radius = 22.dp, padding = 20.dp) {
        NotifStateMark(PdIcons.User, tokens.accentAvailability)
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (arabic) "سجّل الدخول لعرض الإشعارات" else "Sign in to see notifications",
            style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (arabic) "إشعاراتك بتظهر بعد تسجيل الدخول." else "Your notifications appear after you sign in.",
            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

/** The 64dp tinted tile the empty, error and guest cards all lead with. */
@Composable
private fun NotifStateMark(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(icon, null, tint, size = 28.dp)
        }
    }
}

/** The newest app update, drawn as the spotlight card rather than as a list row. */
@Composable
private fun NotifHeroCard(
    tokens: DdTokens,
    arabic: Boolean,
    hero: InboxItem,
    fresh: Boolean,
    onOpen: () -> Unit,
) {
    val kicker = buildString {
        append(if (arabic) "أحدث إصدار" else "Latest version")
        notifVersion(hero.title, hero.body)?.let { append(" · ").append(it) }
        val when_ = notifWhen(hero.createdAt, arabic)
        if (when_.isNotBlank()) append(" · ").append(when_)
    }
    val shape = RoundedCornerShape(22.dp)
    val mint = Color(0xFF15A1F8)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF0E2747), Color(0xFF0B4A42), Color(0xFF0A7A4F))))
            .drawWithContent {
                drawContent()
                // The card's hairline. On an unread hero the row's own signal goes on the start edge
                // as well: the 3.5dp bar, drawn over the hairline rather than beside it, because a
                // hairline next to a bar reads as a border that got brighter instead of a bar.
                drawRoundRect(
                    color = mint.copy(alpha = 0.30f),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
                if (fresh) {
                    // White rather than the mint of the pill: against the card's own emerald end the
                    // mint measured 2.92:1, just under the 3:1 a state mark needs, and white measures
                    // 5.51:1. The shape, the width and the start edge are what make it the row's mark;
                    // the colour adapts to the surface it sits on.
                    val barWidth = 3.5.dp.toPx()
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(if (arabic) size.width - barWidth else 0f, 0f),
                        size = Size(barWidth, size.height),
                    )
                }
            },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(PdIcons.Refresh, null, Color(0xFF15A1F8), size = 22.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = kicker,
                    style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFF15A1F8))
                        .copy(textDirection = if (arabic) TextDirection.Rtl else TextDirection.Ltr),
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = hero.title,
                style = ddSt(15f, FontWeight.ExtraBold, Color.White)
                    .copy(textDirection = if (arabic) TextDirection.Rtl else TextDirection.Ltr),
                textAlign = TextAlign.Start,
                maxLines = 2,
            )
            if (hero.body.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = hero.body,
                    style = ddSt(11.5f, FontWeight.Medium, Color.White.copy(alpha = 0.85f))
                        .copy(textDirection = if (arabic) TextDirection.Rtl else TextDirection.Ltr),
                    textAlign = TextAlign.Start,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF15A1F8))
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(
                    text = if (arabic) "تحديث الآن" else "Update",
                    style = ddSt(11.5f, FontWeight.ExtraBold, Color(0xFF06281F)),
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Pure pieces: the day buckets, the Talk body split, the initials, and the read-order rule.
// ---------------------------------------------------------------------------------------------

internal enum class NotifDay { TODAY, YESTERDAY, EARLIER }

internal data class NotifGroup(val day: NotifDay, val items: List<InboxItem>)

/** Which bucket a stored ISO timestamp falls in, in the device's own day boundaries. */
internal fun notifDayOf(iso: String, today: java.time.LocalDate = java.time.LocalDate.now()): NotifDay {
    val raw = iso.trim()
    if (raw.isEmpty()) return NotifDay.EARLIER
    val zone = java.time.ZoneId.systemDefault()
    val day = runCatching { java.time.OffsetDateTime.parse(raw).atZoneSameInstant(zone).toLocalDate() }
        .recoverCatching { java.time.LocalDate.parse(raw.take(10)) }
        .getOrNull() ?: return NotifDay.EARLIER
    return when (day) {
        today -> NotifDay.TODAY
        today.minusDays(1) -> NotifDay.YESTERDAY
        else -> NotifDay.EARLIER
    }
}

/** The list split into its day groups, newest bucket first, each keeping the server's order. */
internal fun notifGroups(items: List<InboxItem>): List<NotifGroup> =
    listOf(NotifDay.TODAY, NotifDay.YESTERDAY, NotifDay.EARLIER).mapNotNull { day ->
        val ofDay = items.filter { notifDayOf(it.createdAt) == day }
        if (ofDay.isEmpty()) null else NotifGroup(day, ofDay)
    }

/**
 * A Talk notification's body is "<actor> liked your post" / "<actor> commented: ..." (see the
 * server's talk_notify_activity). The actor is what the row bolds and what the avatar takes its
 * initials from, so the split has to come from the writer's own phrases rather than a guess at
 * where the first space is.
 */
internal fun splitTalkActor(body: String): Pair<String, String> {
    val text = body.trim()
    if (text.isEmpty()) return "" to ""
    val markers = listOf(
        // His own notification on 25 Dec 2026 read "moataz علّق على البوست بتاعك: تمام" and the actor
        // came back empty, because only the "منشورك" wording was listed.
        " عمل لايك على البوست",
        " عمل لايك على المنشور",
        " علّق على البوست",
        " علّق على المنشور",
        " علّق على منشورك",
        " أعجب بمنشورك",
        " commented",
        " liked your post",
        " replied",
        " liked",
    )
    var at = -1
    for (marker in markers) {
        val i = text.indexOf(marker)
        if (i > 0 && (at < 0 || i < at)) at = i
    }
    return if (at > 0) text.substring(0, at).trim() to text.substring(at).trim() else "" to text
}

/** Up to two letters for the avatar: the first letter of the actor's first two words. */
internal fun notifInitials(actor: String): String {
    val words = actor.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters = words.take(2).mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
    return letters.joinToString("").uppercase()
}

internal data class InboxOpenState(val items: List<InboxItem>, val freshUnreadIds: Set<String>)

/**
 * Opening the inbox reads it, but the highlight has to survive that read. The unread ids are taken
 * from the fetched rows BEFORE any row is marked read, so the visit keeps the rows it arrived with
 * highlighted instead of greying them on the frame that drew them. Taking the snapshot after the
 * marking would always be empty, which is the defect this shape exists to prevent.
 */
internal suspend fun openInbox(fetch: () -> List<InboxItem>, markRead: suspend (String) -> Unit): InboxOpenState {
    val parsed = fetch()
    val fresh = parsed.filter { it.unread }.map { it.id }.toSet()
    parsed.filter { it.unread }.forEach { markRead(it.id) }
    return InboxOpenState(parsed, fresh)
}
