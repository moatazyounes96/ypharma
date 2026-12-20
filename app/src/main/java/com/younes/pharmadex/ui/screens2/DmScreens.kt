package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.data.NameTitle
import com.younes.pharmadex.ui.components.AuthorAvatar
import com.younes.pharmadex.ui.components.RoleAvatar
import com.younes.pharmadex.ui.components.UserIdentity
import com.younes.pharmadex.ui.components.PdGlyph
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdPullRefresh
import com.younes.pharmadex.ui.components.VerifiedBadge
import com.younes.pharmadex.ui.theme.LocalAppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize

private fun dmName(arabic: Boolean, first: String, role: String): String {
    val pro = role in listOf("pharmacist", "doctor", "dentist")
    return ((if (pro) (if (arabic) NameTitle.AR else NameTitle.EN) + " " else "") + NameTitle.strip(first)).ifBlank { if (arabic) "مستخدم" else "User" }
}

private fun dmRoleLabel(arabic: Boolean, role: String): String = when (role.lowercase()) {
    "pharmacist" -> if (arabic) "صيدلي" else "Pharmacist"
    "doctor" -> if (arabic) "طبيب" else "Doctor"
    "dentist" -> if (arabic) "طبيب أسنان" else "Dentist"
    else -> if (arabic) "مستخدم" else "User"
}

private fun dmTime(epoch: Long, arabic: Boolean): String {
    if (epoch <= 0) return ""
    val ago = (CommunityApi.nowSec() - epoch).coerceAtLeast(0)
    return when {
        ago < 60 -> if (arabic) "الآن" else "now"
        ago < 3600 -> if (arabic) "منذ ${ago / 60} د" else "${ago / 60}m"
        ago < 86400 -> if (arabic) "منذ ${ago / 3600} س" else "${ago / 3600}h"
        else -> try { com.younes.pharmadex.DateText.format(epoch * 1000, "d MMM", arabic) } catch (_: Exception) { "" }
    }
}

/** Day heading for the first message in a thread: today, yesterday, or the date. */
private fun dmDayLabel(epoch: Long, arabic: Boolean): String {
    if (epoch <= 0) return if (arabic) "اليوم" else "Today"
    val zone = TimeZone.getDefault()
    val fmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = zone }
    val day = fmt.format(Date(epoch * 1000))
    val today = fmt.format(Date())
    val yesterday = fmt.format(Date(System.currentTimeMillis() - 86_400_000L))
    return when (day) {
        today -> if (arabic) "اليوم" else "Today"
        yesterday -> if (arabic) "أمس" else "Yesterday"
        else -> try { com.younes.pharmadex.DateText.format(epoch * 1000, "d MMM yyyy", arabic, zone) } catch (_: Exception) { "" }
    }
}

private fun dmClock(epoch: Long, arabic: Boolean = false): String = try {
    val raw = SimpleDateFormat("h:mm a", Locale.US).format(Date(epoch * 1000))
    if (arabic) raw.replace("AM", "ص").replace("PM", "م") else raw
} catch (_: Exception) { "" }

private fun dmLastSeen(arabic: Boolean, epoch: Long): String {
    if (epoch <= 0) return if (arabic) "آخر ظهور غير معروف" else "Last seen unknown"
    val ago = (CommunityApi.nowSec() - epoch).coerceAtLeast(0)
    val when_ = when {
        ago < 60 -> if (arabic) "الآن" else "just now"
        ago < 3600 -> if (arabic) "منذ ${ago / 60} دقيقة" else "${ago / 60} min ago"
        ago < 86400 -> if (arabic) "منذ ${ago / 3600} ساعة" else "${ago / 3600} h ago"
        else -> try { com.younes.pharmadex.DateText.format(epoch * 1000, "d MMM", arabic) } catch (_: Exception) { "" }
    }
    return (if (arabic) "آخر ظهور " else "Last seen ") + when_
}

/** Sent = one check, delivered = two checks, read = the eye. */
@Composable
private fun DmTicks(delivered: Boolean, read: Boolean, tint: Color) {
    if (read) {
        PdGlyph(PdIcons.Eye, 12.dp, tint)
    } else if (delivered) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PdGlyph(PdIcons.Check, 11.dp, tint)
            Box(Modifier.width(0.dp)) { }
            PdGlyph(PdIcons.Check, 11.dp, tint)
        }
    } else {
        PdGlyph(PdIcons.Check, 11.dp, tint)
    }
}

/** Inbox, built to the approved mockup: title bar with a new-chat button, search,
 *  All / Unread / Groups pills, then one card per conversation with the avatar,
 *  the preview and the unread count. */
@Composable
fun DmInboxScreen(arabic: Boolean = false, onBack: () -> Unit = {}, onOpenThread: (String, String) -> Unit = { _, _ -> }) {
    val theme = LocalAppTheme.current
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val inboxView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            if (err == "AUTH_REQUIRED") break
            if (inboxView.isShown) reload++
        }
    }
    LaunchedEffect(reload) {
        val r = CommunityApi.dmThreads()
        if (r.ok) {
            val a = r.data?.optJSONArray("items")
            items = if (a != null) (0 until a.length()).map { a.getJSONObject(it) } else emptyList()
            err = null
        } else if (items.isEmpty()) err = r.error
        loading = false
        refreshing = false
    }
    val shown = items.filter { t ->
        val name = dmName(arabic, com.younes.pharmadex.data.NameTitle.pick(arabic, t), t.optString("role"))
        val okQuery = query.isBlank() || name.contains(query, true) || t.optString("last_body").contains(query, true)
        val okFilter = when (filter) {
            "unread" -> t.optInt("unread") > 0
            else -> true
        }
        okQuery && okFilter
    }
    Scaffold(containerColor = Color.Transparent) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            com.younes.pharmadex.ui.theme.HeaderStatusBarColor(theme.bgSurface)
            Row(Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).minimumInteractiveComponentSize().clip(CircleShape).background(theme.bgPage).clickable { onBack() }
                    .semantics { contentDescription = if (arabic) "رجوع" else "Back" }, contentAlignment = Alignment.Center) {
                    PdGlyph(if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft, 19.dp, theme.textMain)
                }
                Spacer(Modifier.width(10.dp))
                Text(if (arabic) "الرسائل" else "Messages", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, modifier = Modifier.weight(1f))
            }
            Column(Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 14.dp).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(16.dp)).background(theme.bgPage)
                        .border(1.dp, theme.borderCard, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PdGlyph(PdIcons.Search, 16.dp, theme.textMuted)
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = theme.textMain),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(theme.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text(if (arabic) "ابحث في المحادثات..." else "Search chats...", fontSize = 13.sp, color = theme.textMuted)
                            inner()
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to (if (arabic) "الكل" else "All"), "unread" to (if (arabic) "غير مقروءة" else "Unread")).forEach { (k, label) ->
                        val on = filter == k
                        Box(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) theme.accent else theme.bgPage)
                                .border(1.dp, if (on) theme.accent else theme.borderCard, RoundedCornerShape(20.dp))
                                .clickable { filter = k }.padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (on) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMuted)
                        }
                    }
                }
            }
            if (loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else if (err != null) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (err == "AUTH_REQUIRED") (if (arabic) "سجّل الدخول لعرض الرسائل." else "Sign in to see messages.")
                    else (if (arabic) "تعذر تحميل الرسائل." else "Could not load messages."),
                    color = theme.textMuted, fontSize = 14.sp
                )
            } else PdPullRefresh(refreshing, { refreshing = true; reload++ }, Modifier.fillMaxSize()) {
                if (shown.isEmpty()) {
                    com.younes.pharmadex.ui.components.PdEmptyState(
                        when {
                            query.isNotBlank() -> if (arabic) "لا نتائج." else "No matches."
                            filter == "unread" -> if (arabic) "لا توجد رسائل غير مقروءة." else "No unread messages."
                            else -> if (arabic) "لا توجد رسائل بعد." else "No messages yet."
                        }
                    )
                } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val onlineNow = items.filter { it.optBoolean("online") }
                    if (onlineNow.isNotEmpty()) item {
                        Column(Modifier.padding(bottom = 4.dp)) {
                            Text(if (arabic) "متصلون الآن" else "Online now", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.textMuted)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(onlineNow) { t ->
                                    val nm = dmName(arabic, com.younes.pharmadex.data.NameTitle.pick(arabic, t), t.optString("role"))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(60.dp).clickable { onOpenThread(t.optString("other_id"), nm) }
                                    ) {
                                        Box {
                                            AuthorAvatar(authorId = t.optString("other_id"), role = t.optString("role"), seed = t.optString("other_id"), size = 48.dp)
                                            Box(
                                                Modifier.size(13.dp).clip(CircleShape).background(Color(0xFF22C55E))
                                                    .border(2.dp, theme.bgPage, CircleShape).align(Alignment.BottomEnd)
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(nm, fontSize = 10.sp, color = theme.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                    items(shown) { t ->
                        val role = t.optString("role")
                        val name = dmName(arabic, com.younes.pharmadex.data.NameTitle.pick(arabic, t), role)
                        val unread = t.optInt("unread")
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(theme.bgSurface)
                                .border(1.dp, theme.borderCard, RoundedCornerShape(18.dp)).padding(11.dp)
                                .clickable { onOpenThread(t.optString("other_id"), name) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box {
                                AuthorAvatar(authorId = t.optString("other_id"), role = role, seed = t.optString("other_id").ifBlank { name }, size = 44.dp)
                                if (t.optBoolean("online")) Box(
                                    Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF22C55E))
                                        .border(2.dp, theme.bgSurface, CircleShape).align(Alignment.BottomEnd)
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (t.optBoolean("verified")) UserIdentity.Badge(13)
                                    Spacer(Modifier.width(6.dp))
                                    Text(dmTime(t.optLong("last_epoch"), arabic), fontSize = 10.sp, color = theme.textMuted)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        t.optString("last_body"), fontSize = 11.5.sp,
                                        color = if (unread > 0) theme.textMain else theme.textMuted,
                                        fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                                    )
                                    if (unread > 0) Box(
                                        Modifier.defaultMinSize(minWidth = 18.dp, minHeight = 18.dp).clip(CircleShape).background(theme.accent).padding(horizontal = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Text(if (unread > 99) "99+" else "$unread", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One conversation, built to the mockup: avatar and role under the name in the bar,
 *  today's pill, bubbles with the clock inside, and the rounded composer with a send button. */
@Composable
fun DmThreadScreen(arabic: Boolean = false, otherId: String, otherName: String = "", onBack: () -> Unit = {}) {
    val theme = LocalAppTheme.current
    var msgs by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var other by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var sendErr by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val me = CommunityApi.currentUserId()
    val threadView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(otherId) {
        while (true) {
            delay(6000)
            if (err == "BLOCKED" || err == "AUTH_REQUIRED") break
            if (threadView.isShown) reload++
        }
    }
    var lastTypingSent by remember { mutableStateOf(0L) }
    LaunchedEffect(otherId, reload) {
        val r = CommunityApi.dmThread(otherId)
        if (r.ok) {
            other = r.data?.optJSONObject("other")
            val a = r.data?.optJSONArray("items")
            msgs = if (a != null) (0 until a.length()).map { a.getJSONObject(it) } else emptyList()
            err = null
        } else if (msgs.isEmpty()) err = r.error
        // Loading must clear before any scroll: scrollToItem suspends until the LazyColumn is
        // composed, and while it is composed only when loading is already false, so scrolling
        // first left the thread on a spinner for ever. That was the "chat never opens" hang.
        loading = false
    }
    // Scroll to the newest message from its own effect, once the list exists.
    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) listState.scrollToItem(msgs.size)
    }
    val role = other?.optString("role").orEmpty()
    val name = otherName.ifBlank { dmName(arabic, other?.let { com.younes.pharmadex.data.NameTitle.pick(arabic, it) }.orEmpty(), role) }
    Scaffold(containerColor = Color.Transparent) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            com.younes.pharmadex.ui.theme.HeaderStatusBarColor(theme.bgSurface)
            Row(Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    PdGlyph(if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft, 20.dp, theme.textMain)
                }
                Spacer(Modifier.width(6.dp))
                Box {
                    AuthorAvatar(authorId = otherId, role = role, seed = otherId.ifBlank { name }, size = 36.dp)
                    if (other?.optBoolean("online") == true) Box(
                        Modifier.size(11.dp).clip(CircleShape).background(Color(0xFF22C55E))
                            .border(2.dp, theme.bgSurface, CircleShape).align(Alignment.BottomEnd)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (other?.optBoolean("verified") == true) UserIdentity.Badge(13)
                    }
                    val typing = other?.optBoolean("typing") == true
                    Text(
                        when {
                            typing -> if (arabic) "يكتب الآن..." else "typing..."
                            other?.optBoolean("online") == true -> if (arabic) "متصل" else "Online"
                            else -> dmLastSeen(arabic, other?.optLong("last_seen_epoch") ?: 0L)
                        },
                        fontSize = 10.sp,
                        color = if (typing) theme.accent else theme.textMuted,
                        fontWeight = if (typing) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
            if (loading) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else if (err != null) Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (err == "BLOCKED") (if (arabic) "لا يمكن مراسلة هذا المستخدم." else "You cannot message this user.")
                    else (if (arabic) "تعذر فتح المحادثة." else "Could not open this chat."),
                    color = theme.textMuted, fontSize = 14.sp
                )
            } else LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(theme.bgSurface).border(1.dp, theme.borderCard, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 3.dp)) {
                            Text(dmDayLabel(msgs.firstOrNull()?.optLong("created_epoch") ?: 0L, arabic), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = theme.textMuted)
                        }
                    }
                }
                if (msgs.isEmpty()) item {
                    Text(
                        if (arabic) "ابدأ المحادثة." else "Say hello.",
                        color = theme.textMuted, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                items(msgs) { m ->
                    val mine = m.optString("sender_id") == me
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Column(
                            Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (mine) theme.accent else theme.bgSurface)
                                .border(1.dp, if (mine) theme.accent else theme.borderCard, RoundedCornerShape(18.dp))
                                .padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(m.optString("body"), fontSize = 13.5.sp, lineHeight = 19.sp, color = if (mine) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMain)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                Text(dmClock(m.optLong("created_epoch"), arabic), fontSize = 9.5.sp, color = if (mine) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White).copy(alpha = 0.72f) else theme.textMuted)
                                if (mine) {
                                    Spacer(Modifier.width(4.dp))
                                    DmTicks(
                                        delivered = (m.optLong("delivered_epoch") > 0L),
                                        read = (m.optLong("read_epoch") > 0L),
                                        tint = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White).copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            sendErr?.let { msg ->
                Text(
                    msg, color = theme.textMuted, fontSize = 11.5.sp,
                    modifier = Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 14.dp, vertical = 3.dp)
                )
            }
            Row(
                Modifier.fillMaxWidth().background(theme.bgSurface).imePadding().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(theme.bgPage)
                        .border(1.dp, theme.borderCard, RoundedCornerShape(22.dp)).padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = text, onValueChange = { nv ->
                            text = nv
                            val nowMs = System.currentTimeMillis()
                            if (nv.isNotBlank() && nowMs - lastTypingSent > 3000) {
                                lastTypingSent = nowMs
                                scope.launch { CommunityApi.dmTyping(otherId) }
                            }
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = theme.textMain),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(theme.accent),
                        maxLines = 4,
                        decorationBox = { inner ->
                            if (text.isEmpty()) Text(if (arabic) "اكتب رسالتك..." else "Write a message...", fontSize = 13.sp, color = theme.textMuted)
                            inner()
                        }
                    )
                }
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(if (sending || text.isBlank()) theme.textMuted else theme.accent)
                        .clickable(enabled = !sending && text.isNotBlank()) {
                            val t = text.trim()
                            if (t.isEmpty()) return@clickable
                            sending = true
                            sendErr = null
                            scope.launch {
                                val r = CommunityApi.dmSend(otherId, t)
                                if (r.ok) { text = ""; reload++ } else {
                                    sendErr = when (r.error) {
                                        "AUTH_REQUIRED" -> if (arabic) "سجّل الدخول لإرسال الرسائل." else "Sign in to send messages."
                                        else -> if (arabic) "تعذر إرسال الرسالة. حاول مرة أخرى." else "Could not send. Try again."
                                    }
                                }
                                sending = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PdGlyph(if (arabic) PdIcons.ArrowLeft else PdIcons.ArrowRight, 19.dp, (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White))
                }
            }
        }
    }
}
