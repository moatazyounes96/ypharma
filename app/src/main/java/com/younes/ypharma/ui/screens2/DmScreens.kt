package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.data.NameTitle
import com.younes.ypharma.ui.components.YpGlyph
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.components.YpPullRefresh
import com.younes.ypharma.ui.components.VerifiedBadge
import com.younes.ypharma.ui.theme.LocalAppTheme
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun dmName(arabic: Boolean, first: String, role: String): String {
    val pro = role in listOf("pharmacist", "doctor", "dentist")
    return ((if (pro) (if (arabic) NameTitle.AR else NameTitle.EN) + " " else "") + NameTitle.strip(first)).ifBlank { if (arabic) "مستخدم" else "User" }
}

private fun dmTime(epoch: Long, arabic: Boolean): String {
    if (epoch <= 0) return ""
    val ago = (CommunityApi.nowSec() - epoch).coerceAtLeast(0)
    return when {
        ago < 60 -> if (arabic) "الآن" else "now"
        ago < 3600 -> if (arabic) "منذ ${ago / 60} د" else "${ago / 60}m"
        ago < 86400 -> if (arabic) "منذ ${ago / 3600} س" else "${ago / 3600}h"
        else -> try { SimpleDateFormat("d MMM", if (arabic) Locale("ar") else Locale.US).format(Date(epoch * 1000)) } catch (_: Exception) { "" }
    }
}

/** Inbox: every private conversation, newest first, with the unread dot. */
@Composable
fun DmInboxScreen(arabic: Boolean = false, onBack: () -> Unit = {}, onOpenThread: (String, String) -> Unit = { _, _ -> }) {
    val theme = LocalAppTheme.current
    var items by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        val r = CommunityApi.dmThreads()
        if (r.ok) {
            val a = r.data?.optJSONArray("items")
            items = if (a != null) (0 until a.length()).map { a.getJSONObject(it) } else emptyList()
            err = null
        } else err = r.error
        loading = false
        refreshing = false
    }
    Scaffold(containerColor = theme.bgPage) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(theme.bgPage).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    YpGlyph(if (arabic) YpIcons.ArrowRight else YpIcons.ArrowLeft, 20.dp, theme.textMain)
                }
                Spacer(Modifier.width(12.dp))
                Text(if (arabic) "الرسائل" else "Messages", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain)
            }
            if (loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else if (err != null) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (err == "AUTH_REQUIRED") (if (arabic) "سجّل الدخول لعرض الرسائل." else "Sign in to see messages.")
                    else (if (arabic) "تعذر تحميل الرسائل." else "Could not load messages."),
                    color = theme.textMuted, fontSize = 14.sp
                )
            } else YpPullRefresh(refreshing, { refreshing = true; reload++ }, Modifier.fillMaxSize()) {
                if (items.isEmpty()) {
                    Text(
                        if (arabic) "لا توجد رسائل بعد." else "No messages yet.",
                        color = theme.textMuted, fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items) { t ->
                        val first = t.optString("first_name")
                        val role = t.optString("role")
                        val name = dmName(arabic, first, role)
                        val unread = t.optInt("unread")
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(theme.bgSurface)
                                .border(1.dp, theme.borderCard, RoundedCornerShape(14.dp)).padding(12.dp)
                                .clickable { onOpenThread(t.optString("other_id"), name) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(theme.accentTint), contentAlignment = Alignment.Center) {
                                Text(name.take(1).uppercase(), color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.textMain, maxLines = 1)
                                    if (t.optBoolean("verified")) VerifiedBadge(13.dp)
                                }
                                Text(t.optString("last_body"), fontSize = 12.sp, color = theme.textMuted, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(dmTime(t.optLong("last_epoch"), arabic), fontSize = 11.sp, color = theme.textMuted)
                                if (unread > 0) Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFD81B60)))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One conversation: bubbles, composer, send. Opening the thread marks it read server side. */
@Composable
fun DmThreadScreen(arabic: Boolean = false, otherId: String, otherName: String = "", onBack: () -> Unit = {}) {
    val theme = LocalAppTheme.current
    var msgs by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var other by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val me = CommunityApi.currentUserId()
    LaunchedEffect(otherId, reload) {
        val r = CommunityApi.dmThread(otherId)
        if (r.ok) {
            other = r.data?.optJSONObject("other")
            val a = r.data?.optJSONArray("items")
            msgs = if (a != null) (0 until a.length()).map { a.getJSONObject(it) } else emptyList()
            err = null
            if (msgs.isNotEmpty()) listState.scrollToItem(msgs.size - 1)
        } else err = r.error
        loading = false
    }
    val name = otherName.ifBlank { dmName(arabic, other?.optString("first_name").orEmpty(), other?.optString("role").orEmpty()) }
    Scaffold(containerColor = theme.bgPage) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(theme.bgPage).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    YpGlyph(if (arabic) YpIcons.ArrowRight else YpIcons.ArrowLeft, 20.dp, theme.textMain)
                }
                Spacer(Modifier.width(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, maxLines = 1)
                    if (other?.optBoolean("verified") == true) VerifiedBadge(14.dp)
                }
            }
            if (loading) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else if (err != null) Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(if (arabic) "تعذر فتح المحادثة." else "Could not open this chat.", color = theme.textMuted, fontSize = 14.sp)
            } else LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (mine) theme.accent else theme.bgSurface)
                                .border(1.dp, if (mine) theme.accent else theme.borderCard, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(m.optString("body"), fontSize = 14.sp, color = if (mine) Color(0xFF06281F) else theme.textMain)
                            Text(dmTime(m.optLong("created_epoch"), arabic), fontSize = 10.sp, color = if (mine) Color(0x9906281F) else theme.textMuted)
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(text, { text = it }, modifier = Modifier.weight(1f), minLines = 1, maxLines = 4,
                    placeholder = { Text(if (arabic) "اكتب رسالة" else "Write a message") })
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (sending) theme.textMuted else theme.accent)
                        .clickable(enabled = !sending) {
                            val t = text.trim()
                            if (t.isEmpty()) return@clickable
                            sending = true
                            scope.launch {
                                val r = CommunityApi.dmSend(otherId, t)
                                if (r.ok) { text = ""; reload++ }
                                sending = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    YpGlyph(YpIcons.Chat, 20.dp, Color(0xFF06281F))
                }
            }
        }
    }
}
