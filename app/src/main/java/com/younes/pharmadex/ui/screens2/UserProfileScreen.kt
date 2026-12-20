package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.data.NameTitle
import com.younes.pharmadex.ui.components.PdGlyph
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdPullRefresh
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdColor
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Public profile of a talk member, opened by tapping any name. Built to the owner's own design
 * (his HTML, 52575795): cover banner, avatar, name with the verification badge tight beside it,
 * handle / location / role line, bio, specialty chips, four counters, Follow + Message, then posts.
 * Only public fields are read; nothing private (no email, no phone, no documents).
 */
@Composable
fun UserProfileScreen(
    arabic: Boolean = false,
    authorId: String,
    onBack: () -> Unit = {},
    onOpenThread: (String, String) -> Unit = { _, _ -> }
) {
    val theme = LocalAppTheme.current
    var author by remember { mutableStateOf<JSONObject?>(null) }
    var posts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var following by remember { mutableStateOf(false) }
    var isSelf by remember { mutableStateOf(false) }
    var followBusy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var blockConfirm by remember { mutableStateOf(false) }
    var blockBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(authorId, reload) {
        val r = CommunityApi.publicProfile(authorId)
        if (!r.ok) {
            err = r.error; loading = false; refreshing = false
        } else {
            val a = r.data?.optJSONObject("author")
            author = a
            following = a?.optBoolean("is_following") ?: false
            isSelf = a?.optBoolean("self") ?: false
            val arr = r.data?.optJSONArray("posts")
            posts = if (arr != null) parseCommunityPosts(arr, arabic) else emptyList()
            err = null; loading = false; refreshing = false
        }
    }

    // optString returns the literal "null" for a JSON null, which is how "null" used to appear on
    // other members' profiles. Read every public field through one null-safe helper instead.
    val firstName = if (arabic) jstr(author, "first_name_ar").ifBlank { jstr(author, "first_name") } else jstr(author, "first_name")
    val role = jstr(author, "role")
    val handle = jstr(author, "handle")
    val location = jstr(author, "location")
    val bio = jstr(author, "bio")
    val verified = author?.optBoolean("verified") ?: false
    val pro = role in listOf("pharmacist", "doctor", "dentist")
    val name = ((if (pro) (if (arabic) NameTitle.AR else NameTitle.EN) + " " else "") + NameTitle.strip(firstName))
        .ifBlank { if (arabic) "مستخدم" else "User" }
    // No invented fallback role: an unknown or empty role prints nothing.
    val roleLabel = when (role.lowercase()) {
        "pharmacist" -> if (arabic) "صيدلي" else "Pharmacist"
        "doctor" -> if (arabic) "طبيب" else "Doctor"
        "dentist" -> if (arabic) "طبيب أسنان" else "Dentist"
        "patient", "user" -> if (arabic) "مستخدم" else "User"
        else -> ""
    }
    val specialties = remember(author) {
        val arr = author?.optJSONArray("specialties")
        if (arr == null) emptyList() else (0 until arr.length()).mapNotNull {
            arr.optString(it).takeIf { v -> v.isNotBlank() && v != "null" }
        }
    }
    val postCount = author?.optInt("post_count") ?: 0
    val followers = author?.optInt("followers") ?: 0
    val followingCount = author?.optInt("following_count") ?: 0
    val helpful = author?.optInt("likes_received") ?: 0
    val resolvedAuthorId = jstr(author, "id").ifBlank { authorId }
    val authorObj = author
    val authorVariant = if (authorObj == null || authorObj.isNull("avatar_variant")) null else authorObj.optInt("avatar_variant")

    Scaffold(containerColor = Color.Transparent) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // Top bar
            com.younes.pharmadex.ui.theme.HeaderStatusBarColor(theme.bgSurface)
            Row(
                Modifier.fillMaxWidth().background(theme.bgSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(theme.bgPage).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    PdGlyph(if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft, 20.dp, theme.textMain)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(name, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, maxLines = 1)
                        if (verified) com.younes.pharmadex.ui.components.UserIdentity.Badge(14)
                    }
                    if (handle.isNotBlank()) Text("@" + handle, fontSize = 11.sp, color = theme.textMuted, maxLines = 1)
                }
                // Blocking was only reachable from a post's menu; Moa asked for it on the profile too.
                if (!isSelf && author != null) {
                    Box(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(theme.bgPage)
                            .clickable(enabled = !blockBusy) { blockConfirm = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (arabic) "حظر" else "Block",
                            color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFB3261E), fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (blockConfirm) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { blockConfirm = false },
                    title = { Text(if (arabic) "حظر هذا المستخدم؟" else "Block this user?") },
                    text = {
                        Text(
                            if (arabic) "لن ترى منشوراته ولن يستطيع مراسلتك، ولن ترى أنت رسائله."
                            else "You will not see their posts, they cannot message you, and you will not see their messages."
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                blockConfirm = false
                                if (!blockBusy) {
                                    blockBusy = true
                                    scope.launch {
                                        val br = CommunityApi.block(resolvedAuthorId)
                                        blockBusy = false
                                        if (br.ok) onBack()
                                        else { blockConfirm = false; err = if (arabic) "تعذر حظر المستخدم. حاول مرة أخرى." else "Could not block user. Please try again." }
                                    }
                                }
                            }
                        ) { Text(if (arabic) "حظر" else "Block", color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFB3261E)) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { blockConfirm = false }) {
                            Text(if (arabic) "إلغاء" else "Cancel")
                        }
                    }
                )
            }

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (err != null) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        when (err) {
                            "AUTH_REQUIRED" -> if (arabic) "سجّل الدخول لعرض الملفات." else "Sign in to view profiles."
                            // The server refuses both directions once either side has blocked the other.
                            "BLOCKED" -> if (arabic) "هذا الملف غير متاح." else "This profile is unavailable."
                            else -> if (arabic) "تعذر تحميل الملف." else "Could not load this profile."
                        },
                        color = theme.textMuted, fontSize = 14.sp
                    )
                }
            } else {
                PdPullRefresh(refreshing, { refreshing = true; reload++ }, Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        // Cover banner
                        item {
                            Box(Modifier.fillMaxWidth().height(112.dp).background(
                                Brush.linearGradient(listOf(Color(0xFF0F7657), Color(0xFF168A62), Color(0xFF4A46C8)))
                            )) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(12.dp)
                                        .clip(RoundedCornerShape(20.dp)).background(Color(0x40000000))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("PD Community", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        item {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                // Avatar overlapping the cover
                                Box(Modifier.offset(y = (-48).dp).size(96.dp).clip(CircleShape).background(theme.bgPage).padding(4.dp)) {
                                    Box(
                                        Modifier.fillMaxSize().clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(0xFFE7F6F0), Color(0xFFCCEFE3)))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (resolvedAuthorId.isNotBlank() && resolvedAuthorId == com.younes.pharmadex.data.CommunityApi.currentUserId()) {
                                            com.younes.pharmadex.ui.components.MyAvatar(88.dp)
                                        } else {
                                            com.younes.pharmadex.ui.components.AuthorAvatar(
                                                authorId = resolvedAuthorId,
                                                role = role,
                                                seed = com.younes.pharmadex.ui.components.authorSeed(resolvedAuthorId.ifBlank { name }, authorVariant),
                                                size = 88.dp
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.offset(y = (-40).dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // Name + verified pill, tight together
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain, maxLines = 1)
                                        if (verified) Box(
                                            Modifier.clip(RoundedCornerShape(20.dp)).background(PdColor.MintTint)
                                                .border(1.dp, PdColor.Mint, RoundedCornerShape(20.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                PdGlyph(PdIcons.Check, 12.dp, PdColor.MintText)
                                                Text(
                                                    if (arabic) "موثّق" else "Verified",
                                                    color = PdColor.MintText, fontSize = 11.sp, fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    // The role sits on its own line under the name, the same as on your own profile.
                                    if (roleLabel.isNotBlank()) Box(
                                        Modifier.clip(RoundedCornerShape(20.dp)).background(theme.bgSurface)
                                            .border(1.dp, theme.borderCard, RoundedCornerShape(20.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(roleLabel, color = theme.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (handle.isNotBlank()) Text("@" + handle, fontSize = 12.sp, color = theme.textMuted)
                                        if (location.isNotBlank()) Text(location, fontSize = 12.sp, color = theme.textMuted)
                                    }
                                    if (bio.isNotBlank()) Text(bio, fontSize = 13.sp, lineHeight = 19.sp, color = theme.textMain)
                                    if (specialties.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            specialties.take(3).forEach { s ->
                                                Box(
                                                    Modifier.clip(RoundedCornerShape(20.dp)).background(theme.bgPage)
                                                        .border(1.dp, theme.borderCard, RoundedCornerShape(20.dp))
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) { Text(s, fontSize = 11.sp, color = theme.textMain) }
                                            }
                                        }
                                    }
                                }
                                // Four counters
                                Row(
                                    Modifier.offset(y = (-28).dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                        .background(theme.bgSurface).border(1.dp, theme.borderCard, RoundedCornerShape(16.dp))
                                        .padding(vertical = 10.dp)
                                ) {
                                    StatCell(if (arabic) "منشور" else "Posts", postCount.toString(), theme, Modifier.weight(1f))
                                    StatCell(if (arabic) "متابع" else "Followers", followers.toString(), theme, Modifier.weight(1f))
                                    StatCell(if (arabic) "يتابع" else "Following", followingCount.toString(), theme, Modifier.weight(1f))
                                    StatCell(if (arabic) "مفيد" else "Helpful", helpful.toString(), theme, Modifier.weight(1f), accent = true)
                                }
                                // Follow + Message
                                Row(
                                    Modifier.offset(y = (-16).dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isSelf) {
                                        Box(
                                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                                                .background(if (following) theme.bgSurface else theme.accent)
                                                .border(1.dp, if (following) theme.borderCard else theme.accent, RoundedCornerShape(12.dp))
                                                .clickable(enabled = !followBusy) {
                                                    followBusy = true
                                                    val want = !following
                                                    following = want
                                                    scope.launch {
                                                        val r = CommunityApi.followUser(resolvedAuthorId, want)
                                                        if (!r.ok) following = !want
                                                        followBusy = false
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (following) (if (arabic) "متابَع" else "Following") else (if (arabic) "متابعة" else "Follow"),
                                                color = if (following) theme.textMain else (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White),
                                                fontWeight = FontWeight.Bold, fontSize = 14.sp
                                            )
                                        }
                                        Box(
                                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                                                .background(theme.bgSurface)
                                                .border(1.dp, theme.borderCard, RoundedCornerShape(12.dp))
                                                .clickable { onOpenThread(resolvedAuthorId, name) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (arabic) "رسالة" else "Message",
                                                color = theme.textMain, fontWeight = FontWeight.Bold, fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                                Text(
                                    if (arabic) "المنشورات" else "Posts",
                                    fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = theme.textMain,
                                    modifier = Modifier.offset(y = (-6).dp).padding(bottom = 6.dp)
                                )
                            }
                        }
                        if (posts.isEmpty()) {
                            item {
                                Text(
                                    if (arabic) "لا توجد منشورات بعد." else "No posts yet.",
                                    color = theme.textMuted, fontSize = 13.sp,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
                                )
                            }
                        }
                        items(posts) { post ->
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                CommunityPostCard(post = post, arabic = arabic, onOpenDrug = {}, myVote = post.myVote, saved = post.saved, onOpenAuthor = {})
                            }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, theme: com.younes.pharmadex.ui.theme.PharmadexPalette, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (accent) theme.accent else theme.textMain, maxLines = 1)
        Text(label, fontSize = 11.sp, color = theme.textMuted, maxLines = 1)
    }
}

/** Public profile fields arrive as JSON null often; never render the literal "null". */
private fun jstr(o: JSONObject?, key: String): String {
    if (o == null || o.isNull(key)) return ""
    val v = o.optString(key)
    return if (v == "null") "" else v
}
