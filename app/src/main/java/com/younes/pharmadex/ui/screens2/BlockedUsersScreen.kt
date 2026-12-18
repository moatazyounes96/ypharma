package com.younes.pharmadex.ui.screens2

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
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ui.theme.PdColor
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color

/** Users the signed-in person blocked in Talk, with unblock. Names are first names only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedUsersScreen(arabic: Boolean = false, onBack: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    suspend fun load() {
        loading = true
        val r = CommunityApi.blockedList()
        error = if (r.ok) null else r.error
        val a = CommunityApi.items(r)
        items = (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val uid = o.optString("user_id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            uid to com.younes.pharmadex.data.NameTitle.pick(arabic, o).ifBlank { if (arabic) "مستخدم" else "User" }
        }
        loading = false
    }
    LaunchedEffect(Unit) { load() }
    Scaffold(containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(if (arabic) "المستخدمون المحظورون" else "Blocked users", fontWeight = FontWeight.Bold, color = ddTokens().textPrimary) },
                navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = ddTokens().textPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { pad ->
        Box(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Text(
                    // Guests get an honest sign-in prompt instead of a bare failure (1061, settings QA).
                    if (error == "AUTH_REQUIRED") (if (arabic) "سجّل الدخول لعرض المستخدمين المحظورين." else "Sign in to see blocked users.")
                    else (if (arabic) "تعذر التحميل." else "Could not load."),
                    color = PdColor.TextMuted, modifier = Modifier.align(Alignment.Center))
                items.isEmpty() -> Text(if (arabic) "لا يوجد مستخدمون محظورون." else "You have not blocked anyone.", color = PdColor.TextMuted, modifier = Modifier.align(Alignment.Center))
                else -> {
                    var unblockingId by remember { mutableStateOf<String?>(null) }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.first }) { (id, name) ->
                            val bt = com.younes.pharmadex.ui.theme.LocalAppTheme.current
                            Row(Modifier.fillMaxWidth().background(bt.bgCard, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, color = ddTokens().textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                TextButton(enabled = unblockingId != id, onClick = {
                                    unblockingId = id
                                    scope.launch { try { CommunityApi.unblock(id); load() } finally { unblockingId = null } }
                                }) { Text(if (arabic) "إلغاء الحظر" else "Unblock") }
                            }
                        }
                    }
                }
            }
        }
    }
}
