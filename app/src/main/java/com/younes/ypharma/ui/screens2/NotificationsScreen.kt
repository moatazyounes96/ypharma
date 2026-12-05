package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.components.YpGlyph
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.YpColor
import kotlinx.coroutines.launch

/**
 * Private notifications sent to the signed-in user from the admin panel. Opening the inbox marks them read.
 * Moa's asks: a delete button on every notification (and on all of them at once), only notifications from
 * account creation onward (the server filters that), and tapping a notification takes you to the post or
 * screen it belongs to.
 */
/**
 * When a notification arrived, in the reader's own terms: relative for today ("5 min ago",
 * "3 h ago"), "Yesterday" for the day before, and a plain date for anything older, in the
 * app's current language. The stored value is a full ISO timestamp; older rows that only
 * carry a date still format, they just never read as "today".
 */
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
            mins < 60 -> if (arabic) "قبل $mins دقيقة" else "$mins min ago"
            else -> {
                val hrs = mins / 60
                if (arabic) "قبل $hrs ساعة" else "$hrs h ago"
            }
        }
    }
    if (day == today.minusDays(1)) return if (arabic) "أمس" else "Yesterday"
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH)
    return day.format(fmt)
}

private data class InboxItem(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val unread: Boolean,
    val kind: String,
    val target: String
)

@OptIn(ExperimentalMaterial3Api::class)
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
    val scope = rememberCoroutineScope()
    LaunchedEffect(reload) {
        loading = true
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
            items = parsed.map { it.copy(unread = false) }
            // Opening the inbox clears the bottom-bar badge.
            com.younes.ypharma.ui.components.NotifBadge.count = 0
        }
        loading = false
        refreshing = false
    }
    Scaffold(
        containerColor = YpColor.Bg,
        bottomBar = {
            // The bottom bar stays on the inbox too: opening notifications must not drop navigation.
            com.younes.ypharma.ui.components.YpBottomNav(
                activeId = "notifications",
                onSelect = onSelectTab,
                arabic = arabic
            )
        },
        topBar = {
            TopAppBar(
                title = { Text(if (arabic) "الإشعارات" else "Notifications", fontWeight = FontWeight.Bold, color = YpColor.Navy) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = YpColor.Navy) }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { confirmAll = true }) {
                            Text(if (arabic) "حذف الكل" else "Delete all", color = YpColor.Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = YpColor.Bg)
            )
        }
    ) { pad ->
        com.younes.ypharma.ui.components.YpPullRefresh(
            refreshing = refreshing,
            onRefresh = { refreshing = true; reload++ },
            modifier = Modifier.padding(pad).fillMaxSize()
        ) {
            Box(Modifier.padding(16.dp).fillMaxSize()) {
                when {
                    loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    error != null -> Text(
                        // Guests get an honest sign-in prompt instead of a bare failure (1061, settings QA).
                        if (error == "AUTH_REQUIRED") (if (arabic) "سجّل الدخول لعرض الإشعارات." else "Sign in to see notifications.")
                        else (if (arabic) "تعذر التحميل." else "Could not load."),
                        color = YpColor.TextMuted, modifier = Modifier.align(Alignment.Center)
                    )
                    items.isEmpty() -> Text(
                        if (arabic) "لا توجد إشعارات بعد." else "No notifications yet.",
                        color = YpColor.TextMuted, modifier = Modifier.align(Alignment.Center)
                    )
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items) { n ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(YpColor.Surface, RoundedCornerShape(12.dp))
                                    .clickable(enabled = n.kind.isNotBlank() || n.target.isNotBlank()) { onOpenTarget(n.kind, n.target) }
                                    .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (n.unread) {
                                    Box(Modifier.size(8.dp).background(YpColor.Navy, CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    // Update rows render in the app's language only; the stored
                                    // bilingual row text stays as fallback for older rows.
                                    val isUpdate = n.kind == "updates" || n.kind == "update"
                                    val dispTitle = if (isUpdate) (if (arabic) "تحديث جديد" else "New update") else n.title
                                    val ver = if (isUpdate) Regex("[0-9]+\\.[0-9.]+").find(n.body)?.value else null
                                    val dispBody = if (isUpdate) {
                                        if (ver != null) {
                                            if (arabic) "الإصدار $ver متاح الآن." else "Version $ver is available."
                                        } else if (arabic) "تحديث جديد متاح الآن." else "A new update is available."
                                    } else n.body
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(dispTitle, color = YpColor.Navy, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(notifWhen(n.createdAt, arabic), color = YpColor.TextMuted, fontSize = 11.sp)
                                    }
                                    if (dispBody.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(dispBody, color = YpColor.TextMuted, fontSize = 13.sp)
                                    }
                                }
                                // Delete this one. Low stakes but not undoable, so it asks first.
                                Box(
                                    Modifier.padding(start = 6.dp).size(34.dp).clickable { confirmOne = n },
                                    contentAlignment = Alignment.Center
                                ) {
                                    YpGlyph(YpIcons.Close, 16.dp, YpColor.TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmOne?.let { n ->
        AlertDialog(
            onDismissRequest = { confirmOne = null },
            title = { Text(if (arabic) "حذف الإشعار؟" else "Delete notification?", fontWeight = FontWeight.Bold) },
            text = { Text(if (arabic) "هيتشال من عندك بس." else "It will be removed from your inbox only.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmOne = null
                    items = items.filter { it.id != n.id }
                    scope.launch { CommunityApi.notifDelete(n.id) }
                }) { Text(if (arabic) "حذف" else "Delete", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmOne = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }

    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text(if (arabic) "حذف كل الإشعارات؟" else "Delete all notifications?", fontWeight = FontWeight.Bold) },
            text = { Text(if (arabic) "هيتشالوا من عندك كلهم." else "All of them will be removed from your inbox.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmAll = false
                    items = emptyList()
                    com.younes.ypharma.ui.components.NotifBadge.count = 0
                    scope.launch { CommunityApi.notifDeleteAll() }
                }) { Text(if (arabic) "حذف الكل" else "Delete all", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmAll = false }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }
}
