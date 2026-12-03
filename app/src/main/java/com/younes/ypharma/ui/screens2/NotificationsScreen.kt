package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.theme.YpColor

/** Private notifications sent to the signed-in user from the admin panel. Opening the inbox marks them read. */
private data class InboxItem(val id: String, val title: String, val body: String, val createdAt: String, val unread: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(arabic: Boolean = false, onBack: () -> Unit = {}) {
    var items by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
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
                        createdAt = o.optString("created_at").take(10),
                        unread = o.isNull("read_at")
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
        topBar = {
            TopAppBar(
                title = { Text(if (arabic) "الإشعارات" else "Notifications", fontWeight = FontWeight.Bold, color = YpColor.Navy) },
                navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = YpColor.Navy) } },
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
                    color = YpColor.TextMuted, modifier = Modifier.align(Alignment.Center))
                items.isEmpty() -> Text(if (arabic) "لا توجد إشعارات بعد." else "No notifications yet.", color = YpColor.TextMuted, modifier = Modifier.align(Alignment.Center))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items) { n ->
                        Column(Modifier.fillMaxWidth().background(YpColor.Surface, RoundedCornerShape(12.dp)).padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (n.unread) Box(Modifier.size(8.dp).background(YpColor.Navy, RoundedCornerShape(4.dp)))
                                Spacer(Modifier.width(if (n.unread) 8.dp else 0.dp))
                                Text(n.title, color = YpColor.Navy, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(n.createdAt, color = YpColor.TextMuted, fontSize = 11.sp)
                            }
                            if (n.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(n.body, color = YpColor.TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
