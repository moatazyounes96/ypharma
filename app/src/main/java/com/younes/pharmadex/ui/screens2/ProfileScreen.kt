package com.younes.pharmadex.ui.screens2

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
import com.younes.pharmadex.ui.theme.*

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
    val email = com.younes.pharmadex.data.AuthStore.signedInId
    val isGuest = email == null
    val reqRole = com.younes.pharmadex.data.AuthStore.requestedRole()
    val rawName = com.younes.pharmadex.data.AuthStore.displayName(arabic) ?: email?.substringBefore('@')?.replaceFirstChar { it.uppercase() } ?: (if (arabic) "ضيف" else "Guest")
    val proRole = reqRole in listOf("pharmacist", "doctor", "dentist")
    val displayName = if (proRole) (if (arabic) com.younes.pharmadex.data.NameTitle.AR else com.younes.pharmadex.data.NameTitle.EN) + " " + com.younes.pharmadex.data.NameTitle.strip(rawName) else rawName
    val verified = com.younes.pharmadex.data.AuthStore.isVerified()
    var selectedTab by remember { mutableStateOf(0) } // 0: My posts, 1: Saved
    // Public profile fields (the same set another member's profile shows).
    var pubHandle by remember { mutableStateOf("") }
    var pubLoaded by remember { mutableStateOf(false) }
    var pubLocation by remember { mutableStateOf("") }
    var pubBio by remember { mutableStateOf("") }
    var pubSpec by remember { mutableStateOf<List<String>>(emptyList()) }
    var pubFollowers by remember { mutableStateOf(0) }
    var pubHelpful by remember { mutableStateOf(0) }
    LaunchedEffect(email) {
        if (email == null) return@LaunchedEffect
        val pr = try { com.younes.pharmadex.data.CommunityApi.myProfile() } catch (_: Exception) { null }
        val pd = pr?.data
        if (pr?.ok == true && pd != null) {
            pubHandle = if (pd.isNull("handle")) "" else pd.optString("handle")
            pubLoaded = true
            pubLocation = if (pd.isNull("location")) "" else pd.optString("location")
            pubBio = if (pd.isNull("bio")) "" else pd.optString("bio")
            pubFollowers = pd.optInt("followers")
            pubHelpful = pd.optInt("likes_received")
            val arr = pd.optJSONArray("specialties")
            if (arr != null) {
                val l = ArrayList<String>()
                for (i in 0 until arr.length()) { val v = arr.optString(i); if (v.isNotBlank() && v != "null") l.add(v) }
                pubSpec = l
            }
        }
    }
    LaunchedEffect(email) {
        if (email != null) com.younes.pharmadex.ui.components.MyAvatarState.ensureLoaded()
    }

    // Accounts without a username get a non-blocking chip that opens this dialog on tap.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var showHandlePrompt by remember { mutableStateOf(false) }
    var handleDraft by remember { mutableStateOf("") }
    var handleErr by remember { mutableStateOf<String?>(null) }
    var handleAvail by remember { mutableStateOf<Boolean?>(null) }
    var handleBusy by remember { mutableStateOf(false) }
    val handleScope = rememberCoroutineScope()
    // Live availability: the server owns the rules (shape, reserved words, uniqueness), so ask it while
    // the person types instead of only at save time, and say which rule stopped it.
    LaunchedEffect(handleDraft, showHandlePrompt) {
        if (!showHandlePrompt) { handleErr = null; handleAvail = null; return@LaunchedEffect }
        val d = handleDraft.trim()
        if (d.isEmpty()) { handleErr = null; handleAvail = null; return@LaunchedEffect }
        val shape = com.younes.pharmadex.data.Username.error(d, arabic)
        if (shape != null) { handleErr = shape; handleAvail = false; return@LaunchedEffect }
        handleErr = null
        handleAvail = null
        kotlinx.coroutines.delay(450)
        val r = try { com.younes.pharmadex.data.CommunityApi.handleCheck(d) } catch (_: Exception) { null }
        if (handleDraft.trim() != d) return@LaunchedEffect
        val code = r?.data?.optString("error")?.takeIf { it.isNotBlank() }
        handleErr = when (code) {
            null -> null
            "HANDLE_TAKEN" -> if (arabic) "هذا الاسم محجوز، اختر غيره." else "That name is taken."
            "HANDLE_RESERVED" -> if (arabic) "هذا الاسم محجوز للنظام، اختر غيره." else "That name is reserved."
            else -> if (arabic) "من 3 إلى 30 حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية." else "3-30 characters: lowercase letters, digits, dot or underscore."
        }
        handleAvail = (r != null && r.ok && code == null)
    }
    // The username prompt is never automatic: a small chip on the profile opens it on tap.
    var myPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var myPostsLoaded by remember { mutableStateOf(false) }
    var myPostsMore by remember { mutableStateOf(false) }
    var savedPosts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var savedLoaded by remember { mutableStateOf(false) }
    var deleteFor by remember { mutableStateOf<CommunityPost?>(null) }
    var deleteMsg by remember { mutableStateOf<String?>(null) }
    val delScope = rememberCoroutineScope()
    LaunchedEffect(email, arabic) {
        if (isGuest) {
            myPostsLoaded = true
            savedLoaded = true
            return@LaunchedEffect
        }
        val m = com.younes.pharmadex.data.CommunityApi.feed("mine")
        if (m.ok) {
            myPosts = parseCommunityPosts(com.younes.pharmadex.data.CommunityApi.items(m), arabic)
            myPostsMore = m.data?.optJSONObject("data")?.let { !it.isNull("cursor") } ?: false
        }
        myPostsLoaded = m.ok
        val sv = com.younes.pharmadex.data.CommunityApi.feed("saved")
        if (sv.ok) savedPosts = parseCommunityPosts(com.younes.pharmadex.data.CommunityApi.items(sv), arabic)
        savedLoaded = sv.ok
    }

    if (showHandlePrompt) {
        val cairo = if (arabic) com.younes.pharmadex.ui.theme.PdFont.Cairo else com.younes.pharmadex.ui.theme.PdFont.Quicksand
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showHandlePrompt = false
                ctx.getSharedPreferences("pd_username", android.content.Context.MODE_PRIVATE).edit().putBoolean("prompted", true).apply()
            },
            title = { Text(if (arabic) "اختر اسم المستخدم" else "Choose a username", fontWeight = FontWeight.Bold, fontFamily = cairo) },
            text = {
                Column {
                    Text(
                        if (arabic) "بيظهر تحت اسمك في Talk، وتقدر تغيّره كل 40 يوم."
                        else "It shows under your name in Talk, and can be changed once every 40 days.",
                        fontSize = 12.sp, color = PdColor.TextMuted, fontFamily = cairo
                    )
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = handleDraft,
                        onValueChange = { handleDraft = com.younes.pharmadex.data.Username.typing(it); handleErr = null },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (arabic) "مثال: moataz.p" else "e.g. moataz.p", fontFamily = cairo) }
                    )
                    handleErr?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = PdColor.Danger, fontSize = 12.sp, fontFamily = cairo)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${handleDraft.length}/30", color = if (handleDraft.length > 30) PdColor.Danger else PdColor.TextMuted, fontSize = 11.sp, fontFamily = cairo)
                    if (handleErr == null && handleAvail == true) {
                        Spacer(Modifier.height(6.dp))
                        Text(if (arabic) "الاسم متاح." else "Available.", color = PdColor.MintDark, fontSize = 12.sp, fontFamily = cairo)
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val e = com.younes.pharmadex.data.Username.error(handleDraft, arabic)
                        if (handleBusy) {
                            // ignore double taps while the save is in flight
                        } else if (e != null) {
                            handleErr = e
                        } else {
                        handleBusy = true
                        handleScope.launch {
                            val r = com.younes.pharmadex.data.CommunityApi.setMyProfile(handleDraft.trim(), pubLocation, pubBio, pubSpec)
                            handleBusy = false
                            if (r.ok) {
                                pubHandle = handleDraft.trim()
                                handleAvail = null
                                showHandlePrompt = false
                                ctx.getSharedPreferences("pd_username", android.content.Context.MODE_PRIVATE).edit().putBoolean("prompted", true).apply()
                            } else {
                                val d = com.younes.pharmadex.data.Username.cooldownDays(r.error)
                                val err = r.error ?: ""
                                handleErr = when {
                                    d != null -> if (arabic) "تقدر تغيّره بعد $d يوم." else "You can change it in $d days."
                                    err.contains("HANDLE_TAKEN") -> if (arabic) "هذا الاسم محجوز، اختر غيره." else "That name is taken."
                                    err.contains("HANDLE_RESERVED") -> if (arabic) "هذا الاسم محجوز للنظام، اختر غيره." else "That name is reserved."
                                    err.contains("HANDLE_INVALID") -> if (arabic) "من 3 إلى 30 حرف: حروف صغيرة وأرقام ونقطة أو شرطة سفلية." else "3-30 characters: lowercase letters, digits, dot or underscore."
                                    err.contains("BIO_TOO_LONG") -> if (arabic) "النبذة أطول من 400 حرف." else "Bio is over 400 characters."
                                    err.contains("LOCATION_TOO_LONG") -> if (arabic) "المكان أطول من 80 حرف." else "Location is over 80 characters."
                                    err.contains("TOO_MANY_SPECIALTIES") -> if (arabic) "6 تخصصات كحد أقصى." else "Six specialties at most."
                                    err.contains("AUTH_REQUIRED") -> if (arabic) "سجّل الدخول مرة أخرى." else "Sign in again."
                                    else -> if (arabic) "تعذر الحفظ. حاول مرة أخرى." else "Couldn't save. Try again."
                                }
                            }
                        }
                        }
                    },
                    enabled = !handleBusy && handleAvail == true
                ) { Text(if (arabic) "حفظ" else "Save", fontFamily = cairo, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showHandlePrompt = false
                    ctx.getSharedPreferences("pd_username", android.content.Context.MODE_PRIVATE).edit().putBoolean("prompted", true).apply()
                }) { Text(if (arabic) "لاحقًا" else "Later", fontFamily = cairo) }
            }
        )
    }
    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgSurface)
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
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.pharmadex.ui.components.PdGlyph(if (arabic) com.younes.pharmadex.ui.components.PdIcons.ArrowRight else com.younes.pharmadex.ui.components.PdIcons.ArrowLeft, 20.dp, ddTokens().textPrimary)
                    }

                    Text(
                        text = if (arabic) "الملف الشخصي" else "Profile",
                        style = if (arabic) PdType.ScreenTitle.ar() else PdType.ScreenTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ddTokens().textPrimary
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Gear, 20.dp, ddTokens().textPrimary)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                
                .padding(padding)
        ) {
            // COVER BANNER + PROFILE HEADER (same style as another member's profile)
            item {
                Box(
                    Modifier.fillMaxWidth().height(112.dp).background(
                        Brush.linearGradient(listOf(Color(0xFF0F7657), Color(0xFF168A62), Color(0xFF4A46C8)))
                    )
                ) {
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
                    // Outer box is NOT clipped: the edit badge is drawn last, on top of the avatar ring,
                    // and only the avatar disc itself is clipped to the circle.
                    Box(
                        Modifier.offset(y = (-48).dp).size(96.dp)
                    ) {
                        Box(Modifier.fillMaxSize().clip(CircleShape).background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgPage).padding(4.dp)) {
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PdColor.Mint, PdColor.Navy))),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = com.younes.pharmadex.ui.components.MyAvatarState.bmp
                            if (bmp != null) androidx.compose.foundation.Image(
                                bmp.asImageBitmap(), null, Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            ) else com.younes.pharmadex.ui.components.RoleAvatar(
                                role = reqRole, seed = email ?: displayName, size = 88.dp
                            )
                        }
                        }
                        if (email != null) {
                            com.younes.pharmadex.ui.components.AvatarEditBadge(size = 28.dp) {
                                onEditAccount()
                            }
                        }
                    }
                    Column(Modifier.offset(y = (-40).dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Name and the verified mark only; the role sits on its own line just under it.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = com.younes.pharmadex.ui.components.UserIdentity.name(displayName, arabic, withTitle = proRole),
                                fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = ddTokens().textPrimary, maxLines = 1
                            )
                            if (verified) com.younes.pharmadex.ui.components.UserIdentity.Badge(18)
                        }
                        val roleText = when (reqRole) {
                            "pharmacist" -> if (arabic) "صيدلي" else "Pharmacist"
                            "doctor" -> if (arabic) "طبيب" else "Doctor"
                            "dentist" -> if (arabic) "طبيب أسنان" else "Dentist"
                            else -> ""
                        }
                        if (roleText.isNotBlank()) Box(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(PdColor.MintTint)
                                .border(1.dp, PdColor.Mint, RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(roleText, color = PdColor.MintText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                email ?: (if (arabic) "لم تسجل الدخول" else "Not signed in"),
                                color = PdColor.TextMuted, fontSize = 12.sp, maxLines = 1
                            )
                            if (pubHandle.isNotBlank()) Text("@" + pubHandle, color = PdColor.TextMuted, fontSize = 12.sp, maxLines = 1)
                            if (pubLocation.isNotBlank()) Text(pubLocation, color = PdColor.TextMuted, fontSize = 12.sp, maxLines = 1)
                        }
                        if (pubLoaded && pubHandle.isBlank() && email != null) Box(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(PdColor.MintTint)
                                .border(1.dp, PdColor.Mint, RoundedCornerShape(20.dp))
                                .clickable { showHandlePrompt = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (arabic) "اختر اسم المستخدم" else "Choose a username", color = PdColor.MintText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (pubBio.isNotBlank()) Text(pubBio, fontSize = 13.sp, lineHeight = 19.sp, color = PdColor.Text)
                        if (pubSpec.isNotEmpty()) Text(
                            pubSpec.take(4).joinToString(" · "),
                            fontSize = 11.sp, color = PdColor.TextMuted, maxLines = 2
                        )
                    }
                    Row(
                        Modifier.offset(y = (-28).dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgCard).border(1.dp, com.younes.pharmadex.ui.theme.LocalAppTheme.current.borderCard, RoundedCornerShape(16.dp))
                            .padding(vertical = 10.dp)
                    ) {
                        ProfileStat(if (arabic) "منشور" else "Posts", if (myPostsLoaded) myPosts.size.toString() + (if (myPostsMore) "+" else "") else "…", Modifier.weight(1f))
                        ProfileStat(if (arabic) "محفوظ" else "Saved", if (savedLoaded) savedPosts.size.toString() else "…", Modifier.weight(1f))
                        ProfileStat(if (arabic) "متابع" else "Followers", pubFollowers.toString(), Modifier.weight(1f))
                        ProfileStat(if (arabic) "مفيد" else "Helpful", pubHelpful.toString(), Modifier.weight(1f), accent = true)
                    }
                    Row(
                        Modifier.offset(y = (-16).dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (email != null) onEditAccount() else onSignOut() },
                            modifier = Modifier.weight(1f).height(PdDs.ControlHeight),
                            shape = PdDs.Shape
                        ) {
                            Text(
                                if (email != null) (if (arabic) "تعديل الحساب" else "Edit account")
                                else (if (arabic) "تسجيل الدخول" else "Sign in"),
                                color = ddTokens().textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenSettings() },
                            modifier = Modifier.weight(1f).height(PdDs.ControlHeight),
                            shape = PdDs.Shape
                        ) {
                            Text(if (arabic) "الإعدادات" else "Settings", color = ddTokens().textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                    if (email != null && !verified) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(PdDs.Shape)
                                .background(PdColor.MintTint)
                                .padding(PdDs.Inset)
                        ) {
                            Text(
                                text = if (arabic) "أكمل توثيق الصيدلي" else "Complete pharmacist verification",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ddTokens().textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (arabic) "ارفع كارنيه النقابة لتفعيل شارة التوثيق." else "Upload your syndicate ID to unlock the verified badge.",
                                fontSize = 12.sp,
                                color = PdColor.TextMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            androidx.compose.material3.Button(
                                onClick = { onOpenVerification() },
                                modifier = Modifier.fillMaxWidth().height(PdDs.ControlHeight),
                                shape = PdDs.Shape,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = PdColor.NavyFill)
                            ) {
                                Text(if (arabic) "توثيق الآن" else "Verify now", fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                // TABS (My posts / Saved)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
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
                                color = if (isSelected) PdColor.Mint else PdColor.TextMuted,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(3.dp)
                                        .background(PdColor.Mint, RoundedCornerShape(2.dp))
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
                            color = PdColor.TextMuted, fontSize = 14.sp
                        )
                    }
                }
            }
            items(shown, key = { it.id }) { post ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    CommunityPostCard(
                        post = post, arabic = arabic,
                        onOpenDrug = {
                            post.drugCode?.takeIf { it.isNotBlank() }?.let { c ->
                                val label = DrugNameCache[c + (if (arabic) "#ar" else "")] ?: DrugNameCache[c] ?: c
                                onOpenDrugDetail(label)
                            }
                        },
                        myVote = post.myVote, saved = post.saved,
                        mine = selectedTab == 0,
                        onDelete = { if (selectedTab == 0) { deleteMsg = null; deleteFor = post } }
                    )
                }
            }
        }
    }
    deleteFor?.let { dp ->
        var delBusy by remember(dp.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!delBusy) { deleteMsg = null; deleteFor = null } },
            title = { Text(if (arabic) "حذف هذا المنشور؟" else "Delete this post?") },
            text = {
                Column {
                    Text(if (arabic) "سيُحذف منشورك نهائياً. لا يمكن التراجع عن هذا." else "This will permanently remove your post. This can't be undone.")
                    deleteMsg?.let { Text(it, color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F), fontWeight = FontWeight.SemiBold) }
                }
            },
            confirmButton = {
                TextButton(enabled = !delBusy, onClick = {
                    delBusy = true
                    deleteMsg = null
                    delScope.launch {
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
                            myPosts = myPosts.filter { it.id != dp.id }
                            savedPosts = savedPosts.filter { it.id != dp.id }
                            deleteMsg = null
                            delBusy = false
                            deleteFor = null
                        } else {
                            deleteMsg = if (arabic) "تعذر حذف المنشور." else "Could not delete the post."
                            delBusy = false
                        }
                    }
                }) { Text(if (arabic) "حذف" else "Delete", color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFD32F2F)) }
            },
            dismissButton = { TextButton(enabled = !delBusy, onClick = { deleteMsg = null; deleteFor = null }) { Text(if (arabic) "إلغاء" else "Cancel") } }
        )
    }
}

@Composable
private fun ProfileStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (accent) PdColor.MintDark else ddTokens().textPrimary, maxLines = 1)
        Text(label, fontSize = 11.sp, color = PdColor.TextMuted, maxLines = 1)
    }
}
