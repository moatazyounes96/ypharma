package com.younes.pharmadex.ui.screens2

import kotlinx.coroutines.sync.withLock
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.theme.fusionColors

enum class CommunityTab(val titleEn: String, val titleAr: String) {
    FOR_YOU("For you", "لك"),
    FOLLOWING("Following", "تتابعهم"),
    TRENDING("Trending", "الأكثر تفاعلاً")
}

data class PollOption(val label: String, val votes: Int)
data class PollData(val options: List<PollOption>, val total: Int, val my: Int?)

data class CommunityPost(
    val id: String,
    val authorId: String = "",
    val authorVariant: Int? = null,
    val authorNameEn: String,
    val authorNameAr: String,
    val authorRoleEn: String,
    val authorRoleAr: String,
    val isVerified: Boolean,
    val timeAgoEn: String,
    val timeAgoAr: String,
    val statusEn: String,
    val statusAr: String,
    val drugCode: String?,
    val drugName: String?,
    val titleEn: String,
    val titleAr: String,
    val contentEn: String,
    val contentAr: String,
    val likesCount: Int,
    val dislikesCount: Int,
    val commentsCount: Int,
    val tags: List<String>,
    val myVote: Int = 0,
    val saved: Boolean = false,
    val mine: Boolean = false,
    val version: Int = -1,
    val poll: PollData? = null,
    val reposts: Int = 0,
    val myRepost: Boolean = false,
    /** Topic key for a topic post: the exact talk_posts.drug_id string. Never a drug code. */
    val topicKey: String? = null,
)

@Composable
fun CommunityScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenAuthor: (String) -> Unit = {},
    onOpenDrugDetail: (String) -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    focusPost: String? = null
) {
    val theme = LocalAppTheme.current
    var selectedTab by remember { mutableStateOf(CommunityTab.FOR_YOU) }
    val scope = rememberCoroutineScope()
    var live by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    HiddenPosts.init(androidx.compose.ui.platform.LocalContext.current)
    var loadMsg by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var composeOpen by remember { mutableStateOf(false) }
    var commentFor by remember { mutableStateOf<CommunityPost?>(null) }
    var reportFor by remember { mutableStateOf<CommunityPost?>(null) }
    var deleteFor by remember { mutableStateOf<CommunityPost?>(null) }
    var editFor by remember { mutableStateOf<CommunityPost?>(null) }
    val feedScope = when (selectedTab) {
        CommunityTab.FOLLOWING -> "following"; CommunityTab.TRENDING -> "trending"; else -> "foryou"
    }
    var drugFilter by remember { mutableStateOf<Pair<String, String>?>(null) }
    var tagFilter by remember { mutableStateOf<String?>(null) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    val effScope = if (drugFilter != null) "drug" else feedScope
    val effDrug = drugFilter?.first ?: ""
    // His decision of 24 Dec 2026: the feed says it is showing saved content while the phone is
    // offline, and reloads itself the moment the connection comes back.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val online = rememberOnlineState()
    // The system's own answer is the first word, not the only one: a Wi-Fi that is connected but
    // dead still reports a validated network. A load that never arrived is the other half of the
    // truth, so the feed is offline while either says so.
    var serverReachable by remember { mutableStateOf(true) }
    val offline = !online || !serverReachable
    var wasOnline by remember { mutableStateOf(online) }
    fun offlineNote() {
        android.widget.Toast.makeText(
            ctx,
            if (arabic) "أوفلاين — الكتابة محتاجة نت" else "Offline - this needs a connection",
            android.widget.Toast.LENGTH_SHORT,
        ).show()
    }
    LaunchedEffect(online) {
        if (online && !wasOnline) reload++
        wasOnline = online
    }
    val accountScope = com.younes.pharmadex.data.AuthStore.signedInId ?: "guest"
    val cacheKey = "$accountScope|${if (arabic) "ar" else "en"}|" +
        (if (drugFilter != null) "drug:" + effDrug else feedScope) +
        (tagFilter?.let { "|#" + it } ?: "")
    var cursor by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(reload) {
        // The chips the last read returned draw at once, so the row does not pop in a moment after
        // the feed. The read below still replaces them when it answers.
        if (tags.isEmpty() && TagCache.tags.isNotEmpty()) tags = TagCache.tags
        val hr = com.younes.pharmadex.data.CommunityApi.hashtags()
        val ja = hr.data?.optJSONObject("data")?.optJSONArray("tags")
        if (hr.ok && ja != null) {
            val fetched = (0 until ja.length()).mapNotNull { k -> ja.optJSONObject(k)?.optString("tag")?.takeIf { it.isNotBlank() } }
            if (fetched.isNotEmpty()) { TagCache.tags = fetched; tags = fetched }
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // A notification can point at one post: bring it into view once the feed has loaded.
    LaunchedEffect(focusPost, live) {
        val target = focusPost ?: return@LaunchedEffect
        val idx = live.filter { !HiddenPosts.isHidden(it.id) }.indexOfFirst { it.id == target }
        if (idx >= 0) { runCatching { listState.animateScrollToItem(idx) } }
    }
    fun parsePosts(arr: org.json.JSONArray) = parseCommunityPosts(arr, arabic)
    LaunchedEffect(cacheKey, reload) {
        loadMsg = null
        // Show the cached page at once, then refresh in the background.
        val cached = FeedCache[cacheKey]
        if (cached != null) { live = cached.first; cursor = cached.second; loading = false } else { live = emptyList(); loading = true }
        val r = com.younes.pharmadex.data.CommunityApi.feed2(effScope, tagFilter ?: "", "", effDrug)
        serverReachable = r.ok
        if (!r.ok) {
            if (cached == null) live = emptyList()
            // A refused or expired session is not a broken section: it asks for sign-in, which is a
            // path the person can act on. The failure panel is kept for a real transport failure.
            loadMsg = if (com.younes.pharmadex.data.CommunityApi.isTokenFailure(r))
                          (if (arabic) "سجّل الدخول لعرض talk" else "Sign in to see talk")
                      else (if (arabic) "تعذر تحميل المنشورات" else "Could not load posts")
        } else {
            val out = parsePosts(com.younes.pharmadex.data.CommunityApi.items(r))
            live = if (effScope == "mine") out.map { it.copy(mine = true) } else out
            cursor = r.data?.optJSONObject("data")?.let { if (it.isNull("cursor")) null else it.optString("cursor") }
            FeedCache[cacheKey] = out to cursor
        }
        loading = false
        refreshing = false
    }
    // Infinite scroll: load the next page when the last items come into view.
    LaunchedEffect(listState, cacheKey) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }.collect { last ->
            val c = cursor
            if (c != null && !loadingMore && !loading && live.isNotEmpty() && last >= live.size - 3) {
                loadingMore = true
                val r = com.younes.pharmadex.data.CommunityApi.feed2(effScope, tagFilter ?: "", c, effDrug)
                if (r.ok) {
                    val more = parsePosts(com.younes.pharmadex.data.CommunityApi.items(r)).let { ms -> if (effScope == "mine") ms.map { it.copy(mine = true) } else ms }
                    live = live + more.filter { m -> live.none { it.id == m.id } }
                    cursor = r.data?.optJSONObject("data")?.let { if (it.isNull("cursor")) null else it.optString("cursor") }
                    FeedCache[cacheKey] = live to cursor
                }
                loadingMore = false
            }
        }
    }
    @Suppress("UNUSED_VARIABLE") val sampleHidden = 0

    // Sample initial community post representing clinical interaction discussion
    val samplePosts = remember {
        listOf(
            CommunityPost(
                id = "post-1",
                authorNameEn = "Dr. Moataz",
                authorNameAr = "د. معتز",
                authorRoleEn = "Clinical Pharmacist",
                authorRoleAr = "صيدلي إكلينيكي",
                isVerified = true,
                timeAgoEn = "2 hours ago",
                timeAgoAr = "منذ ساعتين",
                statusEn = "PUBLISHED",
                statusAr = "منشور",
                drugCode = "DR16764",
                drugName = "TIMOPTOLOL 0.5% EYE DROPS",
                titleEn = "Clinical note on Timoptolol with systemic beta-blockers",
                titleAr = "ملاحظة سريرية حول استخدام تيموبتولول مع حاصرات بيتا الجهازية",
                contentEn = "Ophthalmic beta-blockers may have additive systemic effects on intraocular pressure and cardiovascular conduction. Advise patients to perform nasolacrimal occlusion for 2 minutes after instillation to minimize systemic absorption.",
                contentAr = "حاصرات بيتا الموضعية للعين قد تسبب تأثيرات جهازية مضاعفة على ضغط الدم ومعدل ضربات القلب. يُنصح بالضغط على الزاوية الأنفية للعين لمدة دقيقتين لتقليل الامتصاص الجهازي.",
                likesCount = 14,
                dislikesCount = 0,
                commentsCount = 5,
                tags = listOf("Glaucoma", "Ophthalmology", "EDA-2026")
            )
        )
    }

    commentFor?.let { cp ->
        var text by remember(cp.id) { mutableStateOf("") }
        var err by remember(cp.id) { mutableStateOf<String?>(null) }
        var sending by remember(cp.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!sending) commentFor = null },
            title = { Text(if (arabic) "أضف تعليقاً" else "Add a comment") },
            text = { Column { OutlinedTextField(text, { text = it }, minLines = 2); err?.let { Text(it, color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F), fontSize = 12.sp) } } },
            confirmButton = {
                TextButton(enabled = !sending && text.trim().isNotEmpty(), onClick = {
                    if (sending) return@TextButton
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) return@TextButton
                    sending = true; err = null
                    scope.launch {
                        val r = com.younes.pharmadex.data.CommunityApi.comment(cp.id, trimmed)
                        sending = false
                        if (r.ok) { commentFor = null; reload++ } else err = if (arabic) "تعذر إرسال التعليق. حاول مرة أخرى." else "Could not send comment. Please try again."
                    }
                }) { Text(if (arabic) "إرسال" else "Send") }
            },
            dismissButton = { TextButton(onClick = { commentFor = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }
    deleteFor?.let { dp ->
        var resultMsg by remember(dp.id) { mutableStateOf<String?>(null) }
        var deleteBusy by remember(dp.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) deleteFor = null },
            title = { Text(if (arabic) "حذف هذا المنشور؟" else "Delete this post?") },
            text = {
                Column {
                    Text(if (arabic) "سيُحذف منشورك نهائياً. لا يمكن التراجع عن هذا." else "This will permanently remove your post. This can't be undone.")
                    resultMsg?.let { Text(it, color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F), fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                TextButton(enabled = !deleteBusy, onClick = {
                    deleteBusy = true
                    resultMsg = null
                    scope.launch {
                        var ok = false
                        var v = if (dp.version > 0) dp.version else 1
                        for (attempt in 0..2) {
                            val r = com.younes.pharmadex.data.CommunityApi.deletePost(dp.id, v)
                            if (r.ok) { ok = true; break }
                            val e = r.error ?: ""
                            if (e.contains("version", true) || e.contains("conflict", true) || e.contains("stale", true)) { v++; continue }
                            break
                        }
                        if (ok) {
                            live = live.filter { it.id != dp.id }
                            FeedCache.entries.forEach { (k, pair) -> FeedCache[k] = pair.first.filter { it.id != dp.id } to pair.second }
                            resultMsg = if (arabic) "تم حذف المنشور." else "Post deleted."
                            deleteBusy = false
                            deleteFor = null
                        } else {
                            resultMsg = if (arabic) "تعذر حذف المنشور." else "Could not delete the post."
                            deleteBusy = false
                        }
                    }
                }) { Text(if (arabic) "حذف" else "Delete", color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F)) }
            },
            dismissButton = { TextButton(enabled = !deleteBusy, onClick = { deleteFor = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }

    editFor?.let { ep ->
        var eTitle by remember(ep.id) { mutableStateOf(if (arabic) ep.titleAr else ep.titleEn) }
        var eBody by remember(ep.id) { mutableStateOf(if (arabic) ep.contentAr else ep.contentEn) }
        var busy by remember(ep.id) { mutableStateOf(false) }
        var errMsg by remember(ep.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) editFor = null },
            title = { Text(if (arabic) "تعديل المنشور" else "Edit post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(eTitle, { eTitle = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(if (arabic) "العنوان" else "Title") })
                    OutlinedTextField(eBody, { eBody = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 8, label = { Text(if (arabic) "النص" else "Text") })
                    errMsg?.let { Text(it, color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    val t = eTitle.trim(); val bd = eBody.trim()
                    if (t.isEmpty() || bd.isEmpty()) {
                        errMsg = if (arabic) "العنوان والنص مطلوبان." else "Title and text are required."
                    } else {
                        busy = true; errMsg = null
                        scope.launch {
                            var v = if (ep.version > 0) ep.version else 1
                            var r = com.younes.pharmadex.data.CommunityApi.editPost(ep.id, v, t, bd)
                            var tries = 0
                            while (!r.ok && tries < 2 && ((r.error ?: "").contains("version", true) || (r.error ?: "").contains("conflict", true))) {
                                tries++; v++; r = com.younes.pharmadex.data.CommunityApi.editPost(ep.id, v, t, bd)
                            }
                            if (r.ok) {
                                val upd: (CommunityPost) -> CommunityPost = { p -> if (p.id == ep.id) p.copy(titleEn = t, titleAr = t, contentEn = bd, contentAr = bd, version = v + 1) else p }
                                live = live.map(upd)
                                FeedCache.entries.forEach { (k, pair) -> FeedCache[k] = pair.first.map(upd) to pair.second }
                                editFor = null
                            } else {
                                errMsg = if (arabic) "تعذر الحفظ." else "Could not save."
                            }
                            busy = false
                        }
                    }
                }) { Text(if (arabic) "حفظ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { editFor = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }

    reportFor?.let { rp ->
        var resultMsg by remember(rp.id) { mutableStateOf<String?>(null) }
        var confirmBlock by remember(rp.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { reportFor = null },
            title = { Text(if (confirmBlock) (if (arabic) "حظر هذا المستخدم؟" else "Block this user?") else (if (arabic) "خيارات المنشور" else "Post options")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (confirmBlock) {
                        Text(if (arabic) "لن ترى منشوراته ولن يرى منشوراتك أو يعلّق عليها. يمكنك إلغاء الحظر من الإعدادات." else "You will not see their posts and they cannot see or comment on yours. You can unblock in Settings.")
                    } else {
                        Text(if (arabic) "سيراجع فريق الإدارة البلاغ." else "The moderation team reviews every report.")
                        TextButton(onClick = {
                            scope.launch { val r = com.younes.pharmadex.data.CommunityApi.report(rp.id, "other", ""); resultMsg = if (r.ok) (if (arabic) "تم إرسال بلاغ المنشور." else "Post reported.") else (if (arabic) "تعذر الإبلاغ." else "Could not report.") }
                        }) { Text(if (arabic) "الإبلاغ عن المنشور" else "Report this post") }
                        TextButton(onClick = {
                            scope.launch { val r = com.younes.pharmadex.data.CommunityApi.authorAction("report_author", postId = rp.id, reason = "other"); resultMsg = if (r.ok) (if (arabic) "تم الإبلاغ عن الحساب." else "Profile reported.") else (if (arabic) "تعذر الإبلاغ." else "Could not report.") }
                        }) { Text(if (arabic) "الإبلاغ عن الحساب" else "Report this profile") }
                        TextButton(onClick = { confirmBlock = true }) { Text(if (arabic) "حظر المستخدم" else "Block this user") }
                    }
                    resultMsg?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                if (confirmBlock) TextButton(onClick = {
                    scope.launch {
                        val r = com.younes.pharmadex.data.CommunityApi.authorAction("block_author", postId = rp.id)
                        if (r.ok) { live = live.filter { it.id != rp.id && (rp.authorId.isNullOrBlank() || it.authorId != rp.authorId) }; FeedCache.clear(); reportFor = null } else { resultMsg = if (arabic) "تعذر الحظر." else "Could not block."; confirmBlock = false }
                    }
                }) { Text(if (arabic) "حظر" else "Block") }
            },
            dismissButton = { TextButton(onClick = { if (confirmBlock) confirmBlock = false else reportFor = null }) { Text(if (confirmBlock) (if (arabic) "إلغاء" else "Cancel") else (if (arabic) "إغلاق" else "Close")) } }
        )
    }

    // One root Box so the dock is a sibling of the page, the same arrangement home and
    // search use, rather than a slot the page can cover.
    Box(Modifier.fillMaxSize()) {
    Scaffold(containerColor = Color.Transparent, 
        bottomBar = {},
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.bgPage)
                // The bar floats over the feed, so the page keeps its full height and only the top
                // inset stays; the lists already end with room for the bar (owner, 24 Dec 2026).
                .padding(top = padding.calculateTopPadding())
        ) {
            // The identity's band (30 Dec 2026), carrying Talk's own lockup at the start and the
            // three controls where they already were, with the page title and its line under them.
            val fc = fusionColors()
            FusionTopBar(
                title = "talk",
                onBack = onBack,
                colors = fc,
                centerContent = {
                    com.younes.pharmadex.ui.components.TalkWordmark(
                        letterColor = fc.ink,
                        height = 30.dp,
                    )
                },
                trailing = {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(fc.glassSolid)
                            .border(1.dp, fc.glassBorder, CircleShape)
                            .clickable { onSelectTab("dm") }
                            .semantics { contentDescription = if (arabic) "الرسائل" else "Messages" },
                        contentAlignment = Alignment.Center,
                    ) {
                        com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Chat, 18.dp, fc.ink)
                    }
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(fc.glassSolid)
                            .border(1.dp, fc.glassBorder, CircleShape)
                            .clickable { onSelectTab("search") }
                            .semantics { contentDescription = if (arabic) "بحث" else "Search" },
                        contentAlignment = Alignment.Center,
                    ) {
                        com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Search, 18.dp, fc.ink)
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF6366F1).copy(alpha = 0.45f), CircleShape)
                            .clickable { onOpenProfile() }
                            .semantics { contentDescription = if (arabic) "الملف الشخصي" else "Profile" },
                        contentAlignment = Alignment.Center,
                    ) { com.younes.pharmadex.ui.components.MyAvatar(36.dp) }
                },
            )

            // REDESIGNED TALK PILL TABS (cyan-to-purple Talk brand identity)
            val talkActiveGrad = androidx.compose.ui.graphics.Brush.horizontalGradient(
                listOf(Color(0xFF6366F1), Color(0xFF7C3AED), Color(0xFF8B5CF6))
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(fc.canvas)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CommunityTab.values().forEach { tab ->
                    val isSelected = selectedTab == tab
                    val pillShape = RoundedCornerShape(999.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .then(
                                if (isSelected) {
                                    Modifier.background(talkActiveGrad)
                                } else {
                                    Modifier
                                        .background(theme.bgPage)
                                        .border(1.dp, theme.borderCard, pillShape)
                                }
                            )
                            .clickable { selectedTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (arabic) tab.titleAr else tab.titleEn,
                            color = if (isSelected) Color.White else theme.textMuted,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(theme.borderCard))

            drugFilter?.let { df ->
                Row(Modifier.fillMaxWidth().background(theme.accentTint).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text((if (arabic) "منشورات: " else "Posts about: ") + df.second, color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable { drugFilter = null },
                    ) {
                        Text(if (arabic) "إلغاء الفلتر" else "Clear filter", color = theme.textMuted, fontSize = 12.sp)
                        PdIcon(PdIcons.Close, null, tint = theme.textMuted, size = 13.dp)
                    }
                }
            }
            // REDESIGNED TALK COMPOSER CARD
            val compShape = RoundedCornerShape(22.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(compShape)
                    .background(theme.bgSurface)
                    .border(1.25.dp, Color(0xFF3B6BFF).copy(alpha = if (theme.isDark) 0.30f else 0.18f), compShape)
                    .clickable { if (!offline) composeOpen = true else offlineNote() }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                com.younes.pharmadex.ui.components.MyAvatar(36.dp)
                Text(
                    if (arabic) "شارك حالة سريرية، نقاش، أو استطلاع..." else "Share a clinical note, discussion, or poll...",
                    color = theme.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(talkActiveGrad)
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (arabic) "نشر" else "Post",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            if (tags.isNotEmpty()) {
                // The row clips to its own box and fades towards the side it continues on: at 200%
                // text the fourth chip was cut mid-label at the screen edge with no cue that the
                // row went on (his verdicts on 1.0.61). The chips themselves are now sized by their
                // own text instead of a width guessed from the label length, which is what cut
                // "#العناية بالبشرة" in half once the font grew.
                val tagRowState = androidx.compose.foundation.lazy.rememberLazyListState()
                LazyRow(
                    Modifier.fillMaxWidth().chipRowEdges(tagRowState, theme.bgSurface),
                    state = tagRowState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 34.dp),
                ) {
                    item {
                        val allOn = tagFilter == null
                        Box(
                            Modifier.clip(RoundedCornerShape(22.dp))
                                .background(if (allOn) theme.textMain else theme.bgSurface)
                                .border(1.dp, if (allOn) theme.textMain else theme.borderCard, RoundedCornerShape(22.dp))
                                .clickable { tagFilter = null }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                if (arabic) "الكل" else "All",
                                color = if (allOn) theme.bgSurface else theme.textMain,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.wrapContentWidth(unbounded = true)
                            )
                        }
                    }
                    items(tags.filter { TopicLabels.containsKey(it) }) { tg ->
                        val on = tagFilter == tg
                        val label = TopicLabels[tg] ?: tg
                        val tagAr = label.any { it in '\u0600'..'\u06FF' }
                        // The chip is sized from its own tag and the tag is never cut: no fixed width,
                        // no ellipsis, no clipping. The allowance below is generous for both faces at
                        // Sized by the chip's own text: no fixed width, no ellipsis, no clipping. A
                        // width worked out from the label's length ignored the font scale, which is
                        // how a tag was cut in half at 200% text.
                        Box(
                            Modifier.clip(RoundedCornerShape(22.dp))
                                .background(if (on) theme.accent else theme.bgSurface)
                                .border(1.dp, if (on) theme.accent else theme.borderCard, RoundedCornerShape(22.dp))
                                .clickable { tagFilter = if (on) null else tg }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "#" + label,
                                color = if (on) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMuted,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                fontFamily = if (tagAr) PdFont.Arabic else PdFont.Quicksand,
                                maxLines = 1, softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // FEED CONTENT
            com.younes.pharmadex.ui.components.PdPullRefresh(
                refreshing = refreshing,
                onRefresh = { refreshing = true; reload++ },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    // Bottom clearance so the ExtendedFloatingActionButton never covers post content (LTR and RTL).
                    contentPadding = PaddingValues(top = 16.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Fake sample post hidden: the live community feed is not wired in the app yet.
                    val feed = live.filter { !HiddenPosts.isHidden(it.id) }
                    // Offline, and above the posts: what is on screen was saved, not fetched now.
                    if (offline) item(key = "offline-banner") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.textMuted.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (arabic) "أوفلاين — بتشوف محتوى محفوظ" else "Offline - you are seeing saved content",
                                color = theme.textMain,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                if (arabic) "هيتحدّث لوحده" else "Reloads itself",
                                color = theme.textMuted,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    if (feed.isEmpty() && loading) items(4) { SkeletonCard() }
                    else if (feed.isEmpty()) item {
                        val df = drugFilter
                        // A failed load is not an empty feed, and it is not a dead end either: it says
                        // what happened and offers the retry (user crawl, 21 Dec 2026 - "Could not load
                        // posts" with no button and no mention of being offline).
                        Column(
                            Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                loadMsg ?: (if (df != null)
                                    (if (arabic)
                                        "لا توجد منشورات عن ${df.second} بعد"
                                    else
                                        "No posts about ${df.second} yet")
                                else
                                    (if (arabic) "لا توجد منشورات بعد" else "No community posts yet")),
                                color = theme.textMuted,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (loadMsg != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (arabic) "هذا يعني أن الرد لم يصل، وليس أن القسم فارغ."
                                    else "That means the answer never arrived, not that the feed is empty.",
                                    color = theme.textMuted,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    if (arabic) "إعادة المحاولة" else "Try again",
                                    color = theme.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.accent.copy(alpha = 0.12f))
                                        .clickable { reload++ }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    // Cached posts are still on screen after a failed refresh: say so instead of
                    // letting them pass for live ones.
                    if (loadMsg != null && feed.isNotEmpty()) item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.accent.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (arabic) "تعذر الوصول للسيرفر — هذه المنشورات المحفوظة."
                                else "Couldn't reach the server - these are saved posts.",
                                color = theme.textMuted,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                if (arabic) "تحديث" else "Refresh",
                                color = theme.accent,
                                modifier = Modifier
                                    .clickable { reload++ }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    items(feed, key = { it.id }) { post ->
                        CommunityPostCard(
                            post = post,
                            arabic = arabic,
                            onOpenDrug = {
                                val tk = post.topicKey
                                if (tk != null) TopicLabels[tk]?.let { lbl -> drugFilter = tk to lbl }
                                else if (!post.drugCode.isNullOrBlank()) {
                                    val dn = DrugNameCache[post.drugCode + (if (arabic) "#ar" else "")] ?: DrugNameCache[post.drugCode] ?: post.drugCode
                                    onOpenDrugDetail(dn)
                                }
                            },
                            myVote = post.myVote, saved = post.saved,
                            online = !offline,
                            onVote = { v ->
                                if (offline) offlineNote() else scope.launch {
                                    if (com.younes.pharmadex.data.CommunityApi.vote("post", post.id, if (v == 0) null else v).ok) reload++
                                }
                            },
                            onSave = { want ->
                                if (offline) offlineNote() else scope.launch {
                                    if (com.younes.pharmadex.data.CommunityApi.save(post.id, want).ok) reload++
                                }
                            },
                            onComment = { if (offline) offlineNote() else commentFor = post },
                            onDelete = { deleteFor = post },
                            onHide = { HiddenPosts.hide(post.id) },
                            onEdit = { editFor = post },
                            onPollVote = { idx ->
                                if (offline) offlineNote() else scope.launch {
                                    if (com.younes.pharmadex.data.CommunityApi.pollVote(post.id, idx).ok) reload++
                                }
                            },
                            onRepost = {
                                if (offline) offlineNote() else scope.launch {
                                    if (com.younes.pharmadex.data.CommunityApi.repost(post.id, !post.myRepost).ok) reload++
                                }
                            },
                            mine = post.mine,
                            onReport = { reportFor = post },
                            onOpenAuthor = onOpenAuthor
                        )
                    }

                    if (loadingMore) item { SkeletonCard() }
                }
            }
        }
    }

        // The dock is drawn here, over the page, instead of in the Scaffold's bottomBar slot.
        // In the slot it was painted but its taps did not reach it on this screen (his report,
        // 30 Dec 2026: Talk would not navigate), and a slot whose height is zero is the one thing
        // this screen had that the working screens do not. Here it is a sibling of the page, with
        // real bounds, exactly as home and search draw it.
        com.younes.pharmadex.ui.components.PdBottomNavOverlay(
            activeId = "community",
            onSelect = onSelectTab,
            arabic = arabic,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (composeOpen) {
        com.younes.pharmadex.ui.screens2.PostCreateScreen(
            arabic = arabic,
            onClose = { composeOpen = false },
            onPublished = { composeOpen = false; reload++ }
        )
    }
}

/** 1061 (owner msgs 51927729 + 51934796): device-local hidden talk posts. Hidden posts only ever
 *  reappear after clearing app data; there is no server-side hide action. */
private object HiddenPosts {
    private var prefs: android.content.SharedPreferences? = null
    val ids = androidx.compose.runtime.mutableStateOf<Set<String>>(emptySet())
    fun init(context: android.content.Context) {
        if (prefs != null) return
        val p = context.getSharedPreferences("pd_talk_hidden", android.content.Context.MODE_PRIVATE)
        prefs = p
        ids.value = p.getStringSet("ids", emptySet()) ?: emptySet()
    }
    fun isHidden(id: String) = ids.value.contains(id)
    fun hide(id: String) {
        ids.value = ids.value + id
        prefs?.edit()?.putStringSet("ids", ids.value)?.apply()
    }
}

internal val FeedCache = java.util.concurrent.ConcurrentHashMap<String, Pair<List<CommunityPost>, String?>>()

/**
 * The hashtag chips the Talk row draws, kept from the last successful read. A frame cannot wait on
 * the network, so a shot sets this directly and the screen draws the row exactly as it does for him.
 */
internal object TagCache {
    @Volatile var tags: List<String> = emptyList()
}

/**
 * Arabic display names for the topic keys carried in talk_posts.drug_id when catalog = 'topic'.
 * There is no topics table and no label column anywhere in the database, and the key itself
 * (for example the underscore-joined topic slug) is a database value, not a label a reader should
 * see. So the topic control only appears for a key that has a name here, and nothing is derived
 * from the key. Filled with the names Moataz approves for the 13 keys.
 */
internal val TopicLabels = mapOf<String, String>(
    "العناية_بالبشرة" to "العناية بالبشرة",
    "اسعار_الادوية" to "أسعار الأدوية",
    "تذكير_الدواء" to "تذكير الدواء",
    "واقي_الشمس" to "واقي الشمس",
    "الفيتامينات" to "الفيتامينات",
    "الضغط" to "الضغط",
    "السكر" to "السكر",
    "المضادات_الحيوية" to "المضادات الحيوية",
    "الحساسية" to "الحساسية",
    "البدائل" to "البدائل",
    "الصداع" to "الصداع",
    "حب_الشباب" to "حب الشباب",
    "talk" to "منوعات",
)
internal val DrugNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

@Composable
fun CommunityPostCard(
    post: CommunityPost,
    arabic: Boolean,
    onOpenDrug: () -> Unit,
    onVote: (Int) -> Unit = {},
    onComment: () -> Unit = {},
    onReport: () -> Unit = {},
    onDelete: () -> Unit = {},
    onHide: () -> Unit = {},
    onEdit: () -> Unit = {},
    mine: Boolean = false,
    onSave: (Boolean) -> Unit = {},
    myVote: Int = 0,
    saved: Boolean = false,
    onOpenAuthor: (String) -> Unit = {},
    onPollVote: (Int) -> Unit = {},
    onRepost: () -> Unit = {},
    /** False while the phone is offline: the two writes this card makes itself are refused. */
    online: Boolean = true
) {
    val theme = LocalAppTheme.current
    val cardScope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var threadComments by remember { mutableStateOf<List<ThreadComment>>(emptyList()) }
    var threadLoading by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    var replyErr by remember { mutableStateOf<String?>(null) }
    var extraComments by remember { mutableStateOf(0) }
    suspend fun loadThread() {
        threadLoading = true
        val pr = com.younes.pharmadex.data.CommunityApi.post(post.id)
        val ca = pr.data?.optJSONObject("data")?.optJSONArray("comments")
        if (pr.ok && ca != null) threadComments = (0 until ca.length()).map { k -> ca.getJSONObject(k).let { ThreadComment(it.optString("id"), (if (it.optString("role") in listOf("pharmacist", "doctor", "dentist")) (if (arabic) com.younes.pharmadex.data.NameTitle.AR else com.younes.pharmadex.data.NameTitle.EN) + " " else "") + com.younes.pharmadex.data.NameTitle.strip(com.younes.pharmadex.data.NameTitle.pick(arabic, it)), it.optString("body"), it.optInt("vote_score"), if (it.isNull("my_vote")) 0 else it.optInt("my_vote"), it.optString("public_author_id").takeIf { a -> a.isNotBlank() && a != "null" } ?: "", it.optBoolean("verified"), it.optString("role"), if (it.isNull("avatar_variant")) null else it.optInt("avatar_variant")) } }
        threadLoading = false
    }
    val fc = fusionColors()
    val shape = RoundedCornerShape(22.dp)
    val name = (if (arabic) post.authorNameAr else post.authorNameEn).ifBlank { if (arabic) "مستخدم" else "User" }
    val roleLabel = when (post.authorRoleEn.lowercase()) {
        "pharmacist" -> if (arabic) "صيدلي" else "Pharmacist"
        "doctor" -> if (arabic) "طبيب" else "Doctor"
        "dentist" -> if (arabic) "طبيب أسنان" else "Dentist"
        "patient", "user", "" -> if (arabic) "مستخدم" else "User"
        else -> (if (arabic) post.authorRoleAr else post.authorRoleEn).ifBlank { if (arabic) "مستخدم" else "User" }
    }
    val drugLabel by produceState<String?>(initialValue = DrugNameCache[(post.drugCode ?: "") + (if (arabic) "#ar" else "")], post.drugCode, arabic) {
        val code = post.drugCode
        if (value == null && code != null && code.startsWith("DR")) {
            val row = code.drop(2).toLongOrNull()?.minus(1000000L)
            if (row != null && row > 0) {
                val key = code + (if (arabic) "#ar" else "")
                // One lookup at a time with retries: the catalog client throttles bursts, and every card asks at once.
                drugLookupLock.withLock {
                    var tries = 0
                    while (value == null && tries < 5) {
                        DrugNameCache[key]?.let { value = it; return@withLock }
                        // The post names its drug with the old DR code, which is the row number. That is
                        // resolved to a product_id and the name comes from the new api; the old host is
                        // only asked when the code no longer resolves.
                        val pid = com.younes.pharmadex.data.LocalDetail.productIdForLegacyRow(row)
                        val names = if (pid != null) {
                            com.younes.pharmadex.data.LocalDetail.nameForProduct(pid)
                        } else {
                            com.younes.pharmadex.data.LocalDetail.nameForLegacyRow(row)
                        }
                        val n = (if (arabic) names?.second?.takeIf { it.isNotBlank() } else null) ?: names?.first
                        if (!n.isNullOrBlank()) { DrugNameCache[key] = n; value = n }
                        else { tries++; kotlinx.coroutines.delay(450) }
                    }
                }
            }
        }
    }
    val body = (if (arabic) post.contentAr else post.contentEn).ifBlank { if (arabic) post.titleAr else post.titleEn }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides (if (arabic) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!fc.isDark) Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color(0x16111318),
                        spotColor = Color(0x12111318),
                    ) else Modifier
                )
                .clip(shape)
                .background(fc.glassSolid)
                .border(1.dp, fc.glassBorder, shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (post.authorId.isNotBlank() && post.authorId == com.younes.pharmadex.data.CommunityApi.currentUserId()) {
                    com.younes.pharmadex.ui.components.MyAvatar(30.dp)
                } else {
                    com.younes.pharmadex.ui.components.AuthorAvatar(
                        authorId = post.authorId,
                        role = post.authorRoleEn,
                        seed = com.younes.pharmadex.ui.components.authorSeed(post.authorId.ifBlank { post.authorNameEn }, post.authorVariant),
                        size = 30.dp
                    )
                }
                Column(Modifier.weight(1f)) {
                    val namePart = androidx.compose.ui.text.buildAnnotatedString {
                        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = theme.textMain)) { append(com.younes.pharmadex.ui.components.UserIdentity.name(name, arabic, withTitle = post.authorRoleEn.lowercase() in listOf("pharmacist", "doctor", "dentist"))) }
                    }
                    val drugPart = if (post.drugCode != null) androidx.compose.ui.text.buildAnnotatedString {
                        withStyle(androidx.compose.ui.text.SpanStyle(color = theme.textMain)) { append(if (arabic) " يحكي عن " else " on ") }
                        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = theme.accent)) {
                            append(drugLabel ?: post.drugName ?: (if (arabic) "دواء (كتالوج قديم)" else "Drug (legacy catalog)"))
                        }
                    } else null
                    val topicPart = if (post.drugCode == null) post.topicKey?.let { k -> TopicLabels[k] }?.let { lbl ->
                        androidx.compose.ui.text.buildAnnotatedString {
                            withStyle(androidx.compose.ui.text.SpanStyle(color = theme.textMain)) { append(if (arabic) " عن " else " in ") }
                            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = theme.accent)) { append(lbl) }
                        }
                    } else null
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            // One line, always: a name that wrapped pushed its second line onto the role
                            // line underneath it (Moa, 11 Dec 2026). Ellipsis, never a wrap.
                            namePart, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                                .then(if (post.authorId.isNotBlank()) Modifier.clickable { onOpenAuthor(post.authorId) } else Modifier)
                        )
                        if (post.isVerified) com.younes.pharmadex.ui.components.UserIdentity.Badge(14)
                        if (drugPart != null) Text(
                            drugPart, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).clickable { onOpenDrug() }
                        ) else if (topicPart != null) Text(
                            topicPart, fontSize = 14.sp, lineHeight = 16.sp, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).clickable { onOpenDrug() }
                        )
                    }
                    Text(roleLabel + " · " + (if (arabic) post.timeAgoAr else post.timeAgoEn), fontSize = 11.sp, lineHeight = 13.sp, color = theme.textMuted, modifier = Modifier.offset(y = (-3).dp))
                }
                // Owner request 3:31: the corner chip is gone and a three-dot menu sits in its place.
                // Own posts: edit / hide / delete. Other people's: hide / report.
                Box(contentAlignment = Alignment.Center) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box(Modifier.size(28.dp).clip(CircleShape).clickable { menuOpen = true }, contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                            repeat(3) { Box(Modifier.size(3.5.dp).clip(CircleShape).background(theme.textMuted)) }
                        }
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (mine) {
                            DropdownMenuItem(
                                text = { Text(if (arabic) "تعديل المنشور" else "Edit post") },
                                onClick = { menuOpen = false; onEdit() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (arabic) "إخفاء المنشور" else "Hide post") },
                            onClick = { menuOpen = false; onHide() }
                        )
                        if (mine) {
                            DropdownMenuItem(
                                text = { Text(if (arabic) "حذف المنشور" else "Delete post", color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFD32F2F)) },
                                onClick = { menuOpen = false; onDelete() }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(if (arabic) "الإبلاغ عن المنشور" else "Report post", color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFD32F2F)) },
                                onClick = { menuOpen = false; onReport() }
                            )
                        }
                    }
                }
            }
            if (post.statusEn == "PENDING") Text(if (arabic) "قيد المراجعة" else "Pending review", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = theme.accent)
            Text(body, fontSize = 14.sp, lineHeight = 19.sp, color = theme.textMain)
            post.poll?.let { pl ->
                Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pl.options.forEachIndexed { idx, opt ->
                        val pct = if (pl.total > 0) (opt.votes * 100 / pl.total) else 0
                        val chosen = pl.my == idx
                        val voted = pl.my != null
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .border(1.dp, if (chosen) theme.accent else theme.borderCard, RoundedCornerShape(12.dp))
                                .clickable { onPollVote(idx) }.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(Modifier.matchParentSize()) {
                                Box(
                                    Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                                        .background(if (chosen) Color(0xFF0EA5E9).copy(alpha = 0.22f) else Color(0xFF6366F1).copy(alpha = 0.10f))
                                )
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    opt.label, color = if (chosen) theme.accent else theme.textMain, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                                )
                                Text("$pct%", color = if (chosen) theme.accent else theme.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("${pl.total} " + (if (arabic) "صوت" else "votes"), color = theme.textMuted, fontSize = 11.sp)
                }
            }

            var savedLocal by remember(saved) { mutableStateOf(saved) }
            Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(1.dp).background(fc.glassBorder))
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // The active vote colours the thumb itself; there is no circle behind it (Moa, 11 Dec 2026).
                    Box(Modifier.size(30.dp).clickable { onVote(if (myVote == 1) 0 else 1) }, contentAlignment = Alignment.Center) {
                        com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Thumb, 16.dp, if (myVote == 1) theme.accent else theme.textMuted)
                    }
                    Text("${post.likesCount}", fontSize = 12.sp, color = if (myVote != 0) theme.accent else theme.textMuted, maxLines = 1, softWrap = false)
                    Box(Modifier.size(30.dp).clickable { onVote(if (myVote == -1) 0 else -1) }, contentAlignment = Alignment.Center) {
                        com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.ThumbDown, 16.dp, if (myVote == -1) theme.accent else theme.textMuted)
                    }
                }
                Row(Modifier.clickable { expanded = !expanded; if (expanded) cardScope.launch { loadThread() } }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Chat, 17.dp, theme.textMuted)
                    Text("${post.commentsCount + extraComments}", fontSize = 12.sp, color = theme.textMuted, maxLines = 1, softWrap = false)
                }
                Row(Modifier.clickable { onRepost() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Repost, 17.dp, if (post.myRepost) theme.accent else theme.textMuted)
                    Text("${post.reposts}", fontSize = 12.sp, color = if (post.myRepost) theme.accent else theme.textMuted, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.weight(1f))
                val shareCtx = androidx.compose.ui.platform.LocalContext.current
                com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Share, 18.dp, theme.textMuted, Modifier.clickable {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, body)
                    }
                    runCatching { shareCtx.startActivity(android.content.Intent.createChooser(send, if (arabic) "مشاركة المنشور" else "Share post")) }
                })
                com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Bookmark, 18.dp, if (savedLocal) theme.accent else theme.textMuted, Modifier.clickable { savedLocal = !savedLocal; onSave(savedLocal) })
            }

            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (threadLoading) Text(if (arabic) "جارٍ التحميل..." else "Loading...", fontSize = 12.sp, color = theme.textMuted)
                    else if (threadComments.isEmpty()) Text(if (arabic) "لا توجد تعليقات بعد" else "No comments yet", fontSize = 12.sp, color = theme.textMuted)
                    threadComments.forEach { tc ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(theme.bgPage).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (tc.authorId.isNotBlank() && tc.authorId == com.younes.pharmadex.data.CommunityApi.currentUserId()) {
                                    com.younes.pharmadex.ui.components.MyAvatar(22.dp)
                                } else {
                                    com.younes.pharmadex.ui.components.AuthorAvatar(authorId = tc.authorId, role = tc.role, seed = com.younes.pharmadex.ui.components.authorSeed(tc.authorId.ifBlank { tc.who }, tc.variant), size = 22.dp)
                                }
                                Text(
                                    com.younes.pharmadex.ui.components.UserIdentity.name(tc.who, arabic, withTitle = tc.role.lowercase() in listOf("pharmacist", "doctor", "dentist")), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.accent,
                                    modifier = if (tc.authorId.isNotBlank()) Modifier.clickable { onOpenAuthor(tc.authorId) } else Modifier
                                )
                                if (tc.verified) com.younes.pharmadex.ui.components.UserIdentity.Badge(12)
                            }
                            Text(tc.body, fontSize = 13.sp, color = theme.textMain)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                fun castVote(v: Int) {
                                    if (tc.id.isBlank()) return
                                    if (!online) {
                                        replyErr = if (arabic) "أوفلاين — محتاج نت" else "Offline - needs a connection"
                                        return
                                    }
                                    val newV = if (tc.myVote == v) 0 else v
                                    val before = threadComments
                                    threadComments = threadComments.map { x -> if (x.id == tc.id) x.copy(score = x.score - x.myVote + newV, myVote = newV) else x }
                                    cardScope.launch {
                                        val r = com.younes.pharmadex.data.CommunityApi.vote("comment", tc.id, if (newV == 0) null else newV)
                                        if (!r.ok) threadComments = before
                                    }
                                }
                                Box(Modifier.size(30.dp).clip(CircleShape).background(if (tc.myVote == 1) theme.accent else Color.Transparent).clickable { castVote(1) }, contentAlignment = Alignment.Center) {
                                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Thumb, 14.dp, if (tc.myVote == 1) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMuted)
                                }
                                Text("${tc.score}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.textMain, maxLines = 1, softWrap = false)
                                Box(Modifier.size(30.dp).clip(CircleShape).background(if (tc.myVote == -1) theme.textMuted else Color.Transparent).clickable { castVote(-1) }, contentAlignment = Alignment.Center) {
                                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.ThumbDown, 14.dp, if (tc.myVote == -1) Color.White else theme.textMuted)
                                }
                            }
                        }
                    }
                    OutlinedTextField(replyText, { replyText = it }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 4,
                        placeholder = { Text(if (arabic) "اكتب تعليقًا" else "Write a comment") })
                    replyErr?.let { Text(it, color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFD32F2F), fontSize = 12.sp) }
                    Button(onClick = {
                        val t = replyText.trim()
                        if (t.isEmpty()) return@Button
                        if (!online) {
                            replyErr = if (arabic) "أوفلاين — التعليق محتاج نت" else "Offline - commenting needs a connection"
                            return@Button
                        }
                        cardScope.launch {
                            val r = com.younes.pharmadex.data.CommunityApi.comment(post.id, t)
                            if (r.ok) { replyText = ""; replyErr = null; extraComments += 1; loadThread() }
                            else replyErr = if (arabic) "تعذر إرسال التعليق. حاول مرة أخرى." else "Could not send comment. Please try again."
                        }
                    }, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White))) { Text(if (arabic) "إرسال" else "Send") }
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    val theme = LocalAppTheme.current
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "sk")
    val a by t.animateFloat(initialValue = 0.35f, targetValue = 0.8f, animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800), androidx.compose.animation.core.RepeatMode.Reverse), label = "a")
    val c = theme.textMuted.copy(alpha = 0.18f * a)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(theme.bgSurface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(c))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.width(120.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(c))
                Box(Modifier.width(80.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(c))
            }
        }
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(c))
        Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(c))
        Box(Modifier.width(90.dp).height(26.dp).clip(RoundedCornerShape(13.dp)).background(c))
    }
}

internal data class ThreadComment(val id: String, val who: String, val body: String, val score: Int, val myVote: Int, val authorId: String = "", val verified: Boolean = false, val role: String = "", val variant: Int? = null)

private val drugLookupLock = kotlinx.coroutines.sync.Mutex()

internal fun parseCommunityPosts(arr: org.json.JSONArray, arabic: Boolean = false): List<CommunityPost> {
    val out = ArrayList<CommunityPost>()
    for (k in 0 until arr.length()) {
        val o = arr.getJSONObject(k)
        val ago = (com.younes.pharmadex.data.CommunityApi.nowSec() - o.optLong("created_at")).coerceAtLeast(0)
        val en = when { ago < 60 -> "just now"; ago < 3600 -> "${ago / 60}m ago"; ago < 86400 -> "${ago / 3600}h ago"; else -> "${ago / 86400}d ago" }
        val arT = when { ago < 60 -> "الآن"; ago < 3600 -> "منذ ${ago / 60} د"; ago < 86400 -> "منذ ${ago / 3600} س"; else -> "منذ ${ago / 86400} ي" }
        val role = o.optString("role")
        val pro = role in listOf("pharmacist", "doctor", "dentist")
        val name = (if (pro) (if (arabic) com.younes.pharmadex.data.NameTitle.AR else com.younes.pharmadex.data.NameTitle.EN) + " " else "") + com.younes.pharmadex.data.NameTitle.strip(com.younes.pharmadex.data.NameTitle.pick(arabic, o))
        out.add(CommunityPost(
            id = o.getString("id"), authorId = o.optString("public_author_id").takeIf { a -> a.isNotBlank() && a != "null" } ?: "", authorVariant = if (o.isNull("avatar_variant")) null else o.optInt("avatar_variant"), authorNameEn = name, authorNameAr = name, authorRoleEn = role, authorRoleAr = role,
            isVerified = o.optBoolean("verified"), timeAgoEn = en, timeAgoAr = arT,
            statusEn = o.optString("status").uppercase(), statusAr = if (o.optString("status") == "pending") "قيد المراجعة" else o.optString("status"),
            drugCode = if (o.optString("catalog") == "topic") null else o.optString("drug_id").ifBlank { null }, drugName = null,
            topicKey = if (o.optString("catalog") == "topic") o.optString("drug_id").ifBlank { null } else null,
            titleEn = o.optString("title"), titleAr = o.optString("title"),
            contentEn = o.optString("body"), contentAr = o.optString("body"),
            likesCount = o.optInt("likes", o.optInt("vote_score")), dislikesCount = 0, commentsCount = o.optInt("comment_count"),
            tags = o.optJSONArray("tags")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } } } ?: emptyList(),
            poll = o.optJSONObject("poll")?.let { pj ->
                val oa = pj.optJSONArray("options")
                PollData(
                    options = if (oa == null) emptyList() else (0 until oa.length()).map { k -> oa.getJSONObject(k).let { PollOption(it.optString("label"), it.optInt("votes")) } },
                    total = pj.optInt("total"),
                    my = if (pj.isNull("my")) null else pj.optInt("my")
                )
            },
            reposts = o.optInt("reposts"),
            myRepost = o.optBoolean("my_repost"),
            myVote = if (o.isNull("my_vote")) 0 else o.optInt("my_vote"), saved = o.optBoolean("saved"),
            mine = o.optBoolean("mine"), version = o.optInt("version", -1)
        ))
    }
    return out
}