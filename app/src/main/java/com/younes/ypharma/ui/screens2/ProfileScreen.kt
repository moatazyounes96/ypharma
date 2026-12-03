package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.theme.*

@Composable
fun ProfileScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenDrugDetail: (String) -> Unit = {},
    onSignOut: () -> Unit = {},
    onEditAccount: () -> Unit = {}
) {
    val email = com.younes.ypharma.data.AuthStore.signedInId
    val isGuest = email == null
    val reqRole = com.younes.ypharma.data.AuthStore.requestedRole()
    val rawName = com.younes.ypharma.data.AuthStore.displayName(arabic) ?: email?.substringBefore('@')?.replaceFirstChar { it.uppercase() } ?: (if (arabic) "ضيف" else "Guest")
    val proRole = reqRole in listOf("pharmacist", "doctor", "dentist")
    val displayName = if (proRole) (if (arabic) com.younes.ypharma.data.NameTitle.AR else com.younes.ypharma.data.NameTitle.EN) + " " + com.younes.ypharma.data.NameTitle.strip(rawName) else rawName
    val verified = com.younes.ypharma.data.AuthStore.isVerified()
    var selectedTab by remember { mutableStateOf(0) } // 0: My posts, 1: Saved
    var avatarBmp by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(email) {
        if (email != null) {
            val r = com.younes.ypharma.data.CommunityApi.myAccount()
            val path = r.data?.optString("avatar_path")?.takeIf { r.ok && it.isNotBlank() && it != "null" }
            if (path != null) com.younes.ypharma.data.CommunityApi.avatarBytes(path)?.let { avatarBmp = android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
        }
    }

    val myPost = remember {
        CommunityPost(
            id = "post-1",
            authorNameEn = "Moataz",
            authorNameAr = "معتز",
            authorRoleEn = "Pharmacist",
            authorRoleAr = "صيدلي",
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
    }

    var myPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var myPostsLoaded by remember { mutableStateOf(false) }
    var myPostsMore by remember { mutableStateOf(false) }
    var savedPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var savedLoaded by remember { mutableStateOf(false) }
    var deleteFor by remember { mutableStateOf<CommunityPost?>(null) }
    var deleteMsg by remember { mutableStateOf<String?>(null) }
    val delScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (isGuest) {
            myPostsLoaded = true
            savedLoaded = true
            return@LaunchedEffect
        }
        val m = com.younes.ypharma.data.CommunityApi.feed("mine")
        if (m.ok) {
            myPosts = parseCommunityPosts(com.younes.ypharma.data.CommunityApi.items(m), arabic)
            myPostsMore = m.data?.optJSONObject("data")?.let { !it.isNull("cursor") } ?: false
        }
        myPostsLoaded = m.ok
        val sv = com.younes.ypharma.data.CommunityApi.feed("saved")
        if (sv.ok) savedPosts = parseCommunityPosts(com.younes.ypharma.data.CommunityApi.items(sv), arabic)
        savedLoaded = sv.ok
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YpColor.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(YpColor.Surface)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowRight else com.younes.ypharma.ui.components.YpIcons.ArrowLeft, 20.dp, YpColor.Navy)
                    }

                    Text(
                        text = if (arabic) "الملف الشخصي" else "Profile",
                        style = if (arabic) YpType.ScreenTitle.ar() else YpType.ScreenTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = YpColor.Navy
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(YpColor.Surface)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Gear, 20.dp, YpColor.Navy)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(YpColor.Bg)
                .padding(padding)
        ) {
            // USER INFO CARD
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(YpColor.Surface)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar with Camera Icon
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(YpColor.Mint, YpColor.Navy)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = avatarBmp
                            if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            else Text(
                                text = displayName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(YpColor.Mint)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable { if (email != null) onEditAccount() },
                            contentAlignment = Alignment.Center
                        ) {
                            // Photo comes from files only (Edit account); this is an upload shortcut, not a camera.
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Plus, 16.dp, Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Name + Verified Badge
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = YpColor.Navy
                        )
                        if (verified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(YpColor.Mint),
                            contentAlignment = Alignment.Center
                        ) {
                            com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Check, 15.dp, Color.White)
                        }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Role Chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(YpColor.MintTint)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when (reqRole) {
                                "pharmacist" -> if (arabic) "صيدلي (بانتظار التوثيق)" else "Pharmacist (verification pending)"
                                "doctor" -> if (arabic) "طبيب (بانتظار التوثيق)" else "Doctor (verification pending)"
                                else -> if (arabic) "مستخدم" else "User"
                            },
                            color = YpColor.MintDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Email Verified
                    Text(
                        text = email ?: (if (arabic) "لم تسجل الدخول" else "Not signed in"),
                        color = YpColor.TextMuted,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // STATS ROW (Posts, Followers, Following)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(YpColor.Surface)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (myPostsLoaded) (myPosts.size.toString() + (if (myPostsMore) "+" else "")) else "…", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YpColor.Navy)
                            Text(if (arabic) "منشور" else "Posts", color = YpColor.TextMuted, fontSize = 12.sp)
                        }
                        Box(modifier = Modifier.width(1.dp).height(28.dp).background(YpColor.Border))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (savedLoaded) savedPosts.size.toString() else "…", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YpColor.Navy)
                            Text(if (arabic) "المحفوظات" else "Saved", color = YpColor.TextMuted, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            // Signed in: edit the account (sign-out now lives at the bottom of Settings).
                            if (email != null) onEditAccount() else onSignOut()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (email != null) (if (arabic) "تعديل الحساب" else "Edit account")
                            else (if (arabic) "تسجيل الدخول" else "Sign in"),
                            color = YpColor.Navy, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (email != null) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { onOpenVerification() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (verified) (if (arabic) "الحساب موثّق" else "Account verified")
                                else (if (arabic) "توثيق الحساب" else "Verify your account"),
                                color = YpColor.Navy, fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // ACTION BUTTONS: Edit profile & Settings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenSettings() },
                            modifier = Modifier.weight(1f),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(if (arabic) "الإعدادات" else "Settings", color = YpColor.Navy, fontSize = 13.sp)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                // TABS (My posts / Saved)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(YpColor.Surface)
                        .padding(horizontal = 16.dp)
                ) {
                    val tabs = listOf(
                        (if (arabic) "منشوراتي" else "My posts"),
                        (if (arabic) "المحفوظات" else "Saved")
                    )
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = index }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) YpColor.Mint else YpColor.TextMuted,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(3.dp)
                                        .background(YpColor.Mint, RoundedCornerShape(2.dp))
                                )
                            } else {
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                        }
                    }
                }
            }

            val shown = if (selectedTab == 0) myPosts else savedPosts
            val loadedNow = isGuest || (if (selectedTab == 0) myPostsLoaded else savedLoaded)
            if (loadedNow && shown.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isGuest) (if (arabic) "سجّل الدخول لعرض منشوراتك ومحفوظاتك" else "Sign in to see your posts and saved items")
                            else if (selectedTab == 0) (if (arabic) "لا توجد منشورات بعد" else "No posts yet") else (if (arabic) "لا توجد منشورات محفوظة" else "No saved posts yet"),
                            color = YpColor.TextMuted, fontSize = 14.sp
                        )
                    }
                }
            }
            items(shown) { post ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    CommunityPostCard(
                        post = post, arabic = arabic, onOpenDrug = {},
                        myVote = post.myVote, saved = post.saved,
                        mine = selectedTab == 0,
                        onDelete = { if (selectedTab == 0) deleteFor = post }
                    )
                }
            }
        }
    }
    deleteFor?.let { dp ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text(if (arabic) "حذف هذا المنشور؟" else "Delete this post?") },
            text = {
                Column {
                    Text(if (arabic) "سيُحذف منشورك نهائياً. لا يمكن التراجع عن هذا." else "This will permanently remove your post. This can't be undone.")
                    deleteMsg?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    delScope.launch {
                        var ok = false
                        var v = if (dp.version > 0) dp.version else 1
                        for (attempt in 0..2) {
                            val r = com.younes.ypharma.data.CommunityApi.deletePost(dp.id, v)
                            if (r.ok) { ok = true; break }
                            val e = r.error ?: ""
                            if (e.contains("version", true) || e.contains("conflict", true) || e.contains("stale", true)) { v++; continue }
                            break
                        }
                        if (ok) {
                            myPosts = myPosts.filter { it.id != dp.id }
                            deleteMsg = if (arabic) "تم حذف المنشور." else "Post deleted."
                        } else {
                            deleteMsg = if (arabic) "تعذر حذف المنشور." else "Could not delete the post."
                        }
                        deleteFor = null
                    }
                }) { Text(if (arabic) "حذف" else "Delete", color = Color(0xFFD32F2F)) }
            },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }
}
