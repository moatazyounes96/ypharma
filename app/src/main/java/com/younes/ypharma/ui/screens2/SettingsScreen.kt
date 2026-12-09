package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.data.UserTier
import com.younes.ypharma.data.UserTierManager
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.theme.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.minimumInteractiveComponentSize

enum class AppStyle(val labelEn: String, val labelAr: String) {
    STANDARD("Standard", "الأساسي"),
    GLASS("Glass", "الزجاجي")
}

enum class ThemeMode(val labelEn: String, val labelAr: String) {
    AUTO("Auto", "تلقائي"),
    LIGHT("Light", "فاتح"),
    DARK("Dark", "داكن")
}

enum class BgStyle(val labelEn: String, val labelAr: String) {
    MESH("Mesh", "ألوان ناعمة"),
    SILK("Silk", "خطوط انسيابية"),
    PLAIN("Plain", "بسيط"),
    DOTS("Dots", "نقاط")
}

enum class ButtonShape(val labelEn: String, val labelAr: String) {
    PILL("Pill", "كبسولة"),
    ROUNDED("Rounded", "دائري"),
    SOFT_SQUARE("Soft square", "مربع ناعم")
}

@Composable
fun SettingsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenEditAccount: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenPolicy: (String) -> Unit = {},
    onOpenBlocked: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var catalogCount by remember { mutableStateOf<Long?>(null) }
    var verTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        if (com.younes.ypharma.data.AuthStore.signedInId != null && com.younes.ypharma.data.AuthStore.refreshSession()) verTick++
    }
    LaunchedEffect(Unit) {
        val n = com.younes.ypharma.data.CloudCatalogRepository.fetchCategoryCount("drugs")
        if (n > 0L) catalogCount = n
    }

    // Theme & Appearance states
    var appStyle by remember { mutableStateOf(if (com.younes.ypharma.ui.theme.AppThemeState.style == com.younes.ypharma.ui.theme.ThemeStyle.GLASS) AppStyle.GLASS else AppStyle.STANDARD) }
    var themeMode by remember { mutableStateOf(when (com.younes.ypharma.ui.theme.AppThemeState.mode) { com.younes.ypharma.ui.theme.ThemeMode.DARK -> ThemeMode.DARK; com.younes.ypharma.ui.theme.ThemeMode.AUTO -> ThemeMode.AUTO; else -> ThemeMode.LIGHT }) }
    var bgStyle by remember { mutableStateOf(BgStyle.values()[com.younes.ypharma.ui.theme.AppThemeState.bgStyle]) }
    var buttonShape by remember { mutableStateOf(ButtonShape.values()[com.younes.ypharma.ui.theme.AppThemeState.buttonShape]) }
    var selectedAccentColor by remember { mutableStateOf(com.younes.ypharma.ui.theme.AppThemeState.accentIndex) } // 0: Mint, 1: Cyan, 2: Blue, 3: Purple, 4: Pink, 5: Gold
    val accentColors = listOf(
        Color(0xFF0E9F66), // Mint
        Color(0xFF0EA5E9), // Cyan
        Color(0xFF3B82F6), // Blue
        Color(0xFF8B5CF6), // Purple
        Color(0xFFEC4899), // Pink
        Color(0xFFF59E0B)  // Gold
    )

    // Language & Numerals
    var arabicNumerals by remember { mutableStateOf(AppSettings.arabicIndicNumerals) }

    // Verification & notifications
    var showUnverified by remember { mutableStateOf(false) }
    val notifCtx = androidx.compose.ui.platform.LocalContext.current
    var notificationsGranted by remember {
        mutableStateOf(androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled())
    }
    val openNotifSettings = {
        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, notifCtx.packageName)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        try { notifCtx.startActivity(i) } catch (_: Exception) {}
    }
    val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled()
        if (!granted && !notificationsGranted) openNotifSettings()
    }
    val notifLifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(notifLifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME)
                notificationsGranted = androidx.core.app.NotificationManagerCompat.from(notifCtx).areNotificationsEnabled()
        }
        notifLifecycle.lifecycle.addObserver(obs)
        onDispose { notifLifecycle.lifecycle.removeObserver(obs) }
    }
    // Persisted, and read by the presence heartbeat: this switch used to change nothing.
    val onlineStatus = com.younes.ypharma.AppSettings.onlineStatus

    Scaffold(containerColor = Color.Transparent, 
        bottomBar = {
            YpBottomNav(
                activeId = "more",
                onSelect = onSelectTab,
                arabic = arabic
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                
                .padding(padding)
        ) {
            // TOP BAR
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            // 48dp of tap area around the same 36dp circle.
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                            .clickable { onBack() }
                            .semantics { contentDescription = if (arabic) "رجوع" else "Back" },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowRight else com.younes.ypharma.ui.components.YpIcons.ArrowLeft, 20.dp, YpColor.Navy)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (arabic) "الإعدادات والمظهر" else "Settings",
                        style = if (arabic) YpType.ScreenTitle.ar() else YpType.ScreenTitle,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = YpColor.Navy
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // (settings search box removed: it did not filter anything)

                // 2. USER ACCOUNT CARD
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenProfile() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            com.younes.ypharma.ui.components.MyAvatar(52.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val nm = com.younes.ypharma.data.AuthStore.displayName(arabic)
                                val shown = if (nm.isNullOrBlank()) (com.younes.ypharma.data.AuthStore.signedInId?.substringBefore("@") ?: (if (arabic) "ضيف" else "Guest")) else nm
                                Text(
                                    text = com.younes.ypharma.ui.components.UserIdentity.name(shown, arabic, withTitle = com.younes.ypharma.data.AuthStore.signedInId != null && com.younes.ypharma.data.AuthStore.requestedRole() in listOf("pharmacist", "doctor", "dentist")),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = YpColor.Navy
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = com.younes.ypharma.data.AuthStore.signedInId ?: (if (arabic) "غير مسجّل" else "Not signed in"),
                                    color = YpColor.TextMuted,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val verified = verTick >= 0 && com.younes.ypharma.data.AuthStore.isVerified()
                                val vRole = com.younes.ypharma.data.AuthStore.requestedRole()
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (verified) com.younes.ypharma.ui.components.VerifiedBadge(16.dp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (verified) (if (arabic) (if (vRole == "doctor") "طبيب موثق" else if (vRole == "dentist") "طبيب أسنان موثق" else if (vRole == "pharmacist") "صيدلي موثق" else "حساب موثق") else (if (vRole == "doctor") "Verified doctor" else if (vRole == "dentist") "Verified dentist" else if (vRole == "pharmacist") "Verified pharmacist" else "Verified account")) else (if (arabic) "غير موثق" else "Not verified"),
                                        color = if (verified) YpColor.MintDark else YpColor.TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2b. PUBLIC PROFILE: every field another member sees is edited from here
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenEditAccount() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (arabic) "الملف العام" else "Public profile",
                                fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = YpColor.Navy
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (arabic) "اسم المستخدم، المكان، النبذة، والتخصصات" else "Handle, location, bio and specialties",
                                color = YpColor.TextMuted, fontSize = 12.sp
                            )
                        }
                        com.younes.ypharma.ui.components.YpGlyph(
                            if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight,
                            18.dp, YpColor.TextMuted
                        )
                    }
                }

                // 3. APPEARANCE & 4 THEMES SECTION
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "المظهر والتخصيص البصري" else "APPEARANCE & THEMES",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Spacer(modifier = Modifier.height(16.dp))

                        // STYLE TOGGLE: Standard vs Glass
                        Text(
                            text = if (arabic) "النمط البصري (Style)" else "Style",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val darkNow = com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark
                            AppStyle.values().forEach { style ->
                                val active = appStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .ypChoice(active)
                                        .clickable {
                                            appStyle = style
                                            com.younes.ypharma.ui.theme.AppThemeState.style =
                                                if (style == AppStyle.GLASS) com.younes.ypharma.ui.theme.ThemeStyle.GLASS
                                                else com.younes.ypharma.ui.theme.ThemeStyle.STANDARD
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (arabic) style.labelAr else style.labelEn,
                                        color = if (active) Color.White else YpColor.Navy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // MODE: Auto / Light / Dark
                        Text(
                            text = if (arabic) "الوضع (Mode)" else "Theme Mode",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.values().forEach { mode ->
                                val active = themeMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .ypChoice(active)
                                        .clickable {
                                            themeMode = mode
                                            com.younes.ypharma.ui.theme.AppThemeState.mode = when (mode) {
                                                ThemeMode.DARK -> com.younes.ypharma.ui.theme.ThemeMode.DARK
                                                ThemeMode.AUTO -> com.younes.ypharma.ui.theme.ThemeMode.AUTO
                                                else -> com.younes.ypharma.ui.theme.ThemeMode.LIGHT
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (arabic) mode.labelAr else mode.labelEn,
                                        color = if (active) Color.White else YpColor.Navy,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // BACKGROUND STYLE: Diffusion / Orbits / Plain
                        Text(
                            text = if (arabic) "نمط الخلفية (Background Style)" else "Background Style",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // Two rows of two. Four across leaves 68dp per chip at 360dp and the Arabic
                        // labels need about 78dp, so they wrapped onto a second line and made the row
                        // ragged; at 320dp every Arabic label wrapped. 144dp each fits both languages.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(BgStyle.MESH, BgStyle.SILK, BgStyle.DOTS, BgStyle.PLAIN).chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { bg ->
                                        val active = bgStyle == bg
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .ypChoice(active)
                                                .clickable { bgStyle = bg; com.younes.ypharma.ui.theme.AppThemeState.setBg(bg.ordinal) }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (arabic) bg.labelAr else bg.labelEn,
                                                color = if (active) Color.White else YpColor.Navy,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // ACCENT COLOR PICKER
                        Text(
                            text = if (arabic) "اللون المميز (Accent Color)" else "Accent Color",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            accentColors.forEachIndexed { index, color ->
                                val isSelected = selectedAccentColor == index
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            if (isSelected) 3.dp else 0.dp,
                                            if (isSelected) YpColor.Navy else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable { selectedAccentColor = index; com.younes.ypharma.ui.theme.AppThemeState.setAccent(index) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Check, 18.dp, Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. USER TIER & QUOTA SECTION
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "تصنيف المستخدم وحد الاستعلام" else "USER TIER & SEARCH QUOTA",
                                style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                                color = YpColor.TextMuted
                            )
                            val remaining = UserTierManager.remainingSearchesToday
                            val limit = UserTierManager.currentTier.dailyLimit
                            val quotaStatus = if (limit == -1) {
                                if (arabic) "غير محدود" else "Unlimited"
                            } else {
                                if (arabic) "متبقي $remaining من $limit" else "$remaining / $limit left"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(YpColor.MintTint)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = quotaStatus,
                                    style = YpType.Caption.copy(color = YpColor.MintDark, fontWeight = FontWeight.Bold),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (arabic) "حماية قاعدة البيانات ضد السحب الشامل (Scraping Guard) مع حد استعلام يومي."
                            else "Database protected with rate limits and daily query tiers to prevent scraping.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        @Suppress("UNUSED_VARIABLE") val tierVer = com.younes.ypharma.data.TierRemote.version
                        val curTier = UserTierManager.currentTier
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(YpColor.MintSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = (if (arabic) curTier.nameAr else curTier.nameEn) + (if (curTier.dailyLimit >= 0) " (${curTier.dailyLimit})" else ""),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        val planUntil = com.younes.ypharma.data.TierServer.fmtPlanDate(UserTierManager.planExpiresIso, arabic)
                        if (planUntil.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (arabic) "تنتهي باقتك في $planUntil" else "Your plan expires on $planUntil",
                                fontSize = 12.sp,
                                color = YpColor.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (arabic) "تقدر تغيّر الباقة من لوحة الإدارة أو بكود دعوة." else "Your plan can change from the admin dashboard or with an invite code.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        // Invite code redemption (server-side plan on the account; codes come from the admin panel).
                        var inviteCode by remember { mutableStateOf("") }
                        var redeemMsg by remember { mutableStateOf<String?>(null) }
                        var redeemOk by remember { mutableStateOf(false) }
                        var redeemBusy by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { com.younes.ypharma.data.TierServer.refresh() }
                        Text(
                            text = if (arabic) "عندك كود دعوة؟" else "Have an invite code?",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inviteCode,
                                onValueChange = { inviteCode = it.uppercase(); redeemMsg = null },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                enabled = !redeemBusy,
                                placeholder = { Text("PRO-XXXX-XXXX", fontSize = 12.sp, color = YpColor.TextMuted) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    redeemBusy = true; redeemMsg = null
                                    com.younes.ypharma.data.TierServer.redeem(inviteCode.trim()) { res ->
                                        redeemBusy = false
                                        if (res.ok) {
                                            redeemOk = true
                                            inviteCode = ""
                                            val t = res.tier
                                            val name = if (t == null) "" else (if (arabic) t.nameAr else t.nameEn)
                                            val limit = t?.dailyLimit ?: 0
                                            val until = com.younes.ypharma.data.TierServer.fmtPlanDate(res.expiresAtIso, arabic)
                                            redeemMsg = if (arabic)
                                                "تم تفعيل الباقة: " + name + (if (limit > 0) " · " + limit + " بحث يوميا" else "") + (if (until.isNotEmpty()) " حتى " + until else "")
                                            else
                                                "Plan activated: " + name + (if (limit > 0) " · " + limit + " searches daily" else "") + (if (until.isNotEmpty()) " until " + until else "")
                                        } else {
                                            redeemOk = false
                                            redeemMsg = when (res.error) {
                                                "EXPIRED" -> if (arabic) "الكود منتهي أو وصل لآخر عدد استخدامات." else "This code expired or reached its use limit."
                                                "LOWER_PLAN" -> if (arabic) "باقتك الحالية أعلى من باقة هذا الكود." else "Your current plan is higher than this code's plan."
                                                "RATE_LIMIT" -> if (arabic) "محاولات كثيرة. حاول تاني بعد شوية." else "Too many attempts. Try again later."
                                                "NETWORK" -> if (arabic) "مفيش اتصال بالإنترنت. حاول تاني." else "No connection. Try again."
                                                else -> if (arabic) "الكود غير صحيح. تأكد من الكتابة وحاول تاني." else "Wrong code. Check it and try again."
                                            }
                                        }
                                    }
                                },
                                enabled = !redeemBusy && inviteCode.trim().length >= 4
                            ) {
                                Text(if (redeemBusy) "..." else (if (arabic) "تفعيل" else "Redeem"), fontSize = 13.sp)
                            }
                        }
                        redeemMsg?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                color = if (redeemOk) YpColor.MintDark else Color(0xFFB3261E)
                            )
                        }
                    }
                }

                // 5. LANGUAGE & NUMERALS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "اللغة والأرقام" else "LANGUAGE & LOCALIZATION",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AppLanguage.ENGLISH to "English",
                                AppLanguage.ARABIC to "عربي"
                            ).forEach { (lang, label) ->
                                val active = AppSettings.language == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .ypChoice(active)
                                        .clickable { AppSettings.updateLanguage(lang) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else YpColor.Navy,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Switch: Arabic-Indic numerals (١٢٣)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (arabic) "الأرقام العربية المشرقية (١٢٣)" else "Arabic-Indic numerals (١٢٣)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = YpColor.Navy
                                )
                                Text(
                                    text = if (arabic) "عرض الأسعار والتواريخ بصيغة ١٢٣" else "Render prices and quantities with ١٢٣",
                                    fontSize = 11.sp,
                                    color = YpColor.TextMuted
                                )
                            }
                            Switch(
                                checked = arabicNumerals,
                                onCheckedChange = {
                                    arabicNumerals = it
                                    AppSettings.updateArabicIndic(it)
                                },
                                colors = ypSwitchColors()
                            )
                        }
                    }
                }

                // 6. DEVICE NOTIFICATIONS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "إشعارات الجهاز" else "DEVICE NOTIFICATIONS",
                                style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                                color = YpColor.TextMuted
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (notificationsGranted) YpColor.MintTint else Color(0xFFFEE2E2))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (notificationsGranted) (if (arabic) "مفعلة" else "Granted")
                                    else (if (arabic) "غير مفعلة" else "Not granted"),
                                    color = if (notificationsGranted) YpColor.MintDark else Color(0xFFDC2626),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (arabic) "تنبيهات مواعيد الجرعات والتحديثات والردود في talk."
                            else "Dose reminders, EDA database updates, and community mentions.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (notificationsGranted) openNotifSettings()
                                else if (android.os.Build.VERSION.SDK_INT >= 33) notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                else openNotifSettings()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (notificationsGranted) YpColor.NavyFill else YpColor.Mint
                            )
                        ) {
                            Text(
                                text = if (notificationsGranted) (if (arabic) "إعدادات الإشعارات" else "Notification settings")
                                else (if (arabic) "السماح بالإشعارات" else "Allow notifications"),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // 9. COMMUNITY SETTINGS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "إعدادات talk" else "TALK PREFERENCES",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "حالة التواجد (Online status)" else "Online status",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = YpColor.Navy
                            )
                            Switch(
                                checked = onlineStatus,
                                onCheckedChange = { com.younes.ypharma.AppSettings.updateOnlineStatus(it) },
                                colors = ypSwitchColors()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenCommunity() },
                            modifier = Modifier.fillMaxWidth(),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, YpColor.Navy),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(
                                text = if (arabic) "فتح talk ‹" else "Open talk ›",
                                color = YpColor.Navy,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (!(verTick >= 0 && com.younes.ypharma.data.AuthStore.isVerified())) {
                        OutlinedButton(
                            onClick = { onOpenVerification() },
                            modifier = Modifier.fillMaxWidth(),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, YpColor.Navy),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "توثيق الحساب ‹" else "Verify your account ›", color = YpColor.Navy, fontSize = 13.sp)
                        }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenBlocked() },
                            modifier = Modifier.fillMaxWidth(),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, YpColor.Navy),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "المستخدمون المحظورون ‹" else "Blocked users ›", color = YpColor.Navy, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenNotifications() },
                            modifier = Modifier.fillMaxWidth(),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, YpColor.Navy),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "الإشعارات ‹" else "Notifications ›", color = YpColor.Navy, fontSize = 13.sp)
                        }
                    }
                }

                // 10. SUPPORT
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSupport() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "دعم التطبيق" else "SUPPORT THE APP",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (arabic) "تعرّف على التطبيق وكيف يساهم دعمك في بناء البنية التحتية."
                            else "Learn about the app and how your support helps build the infrastructure.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "فتح صفحة الدعم" else "Open support page",
                                color = YpColor.MintDark,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight, 18.dp, YpColor.MintDark)
                        }
                    }
                }

                // 11. POLICIES: community standards, privacy, disclaimer
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "المعايير والخصوصية" else "STANDARDS & PRIVACY",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        listOf(
                            "community" to (if (arabic) "معايير المجتمع" else "Community standards"),
                            "privacy" to (if (arabic) "سياسة الخصوصية" else "Privacy policy"),
                            "disclaimer" to (if (arabic) "إخلاء المسؤولية" else "Disclaimer")
                        ).forEach { (key, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenPolicy(key) }.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 13.sp, color = YpColor.Navy, fontWeight = FontWeight.Medium)
                                com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight, 16.dp, YpColor.TextMuted)
                            }
                        }
                    }
                }

                UpdateSection(arabic, onOpenUpdates)

                Text(
                    text = if (arabic) "الخصوصية: تُرسل تقارير أخطاء تقنية تلقائيًا لتحسين التطبيق: طراز الجهاز، إصدار أندرويد والتطبيق، الشاشة والوقت فقط. لا تُرسل بيانات الحساب أو البحث. تعليق البلاغ اختياري ويصل للإدارة عند اتصال الإنترنت."
                    else "Privacy: automatic technical error reports include device model, Android/app version, screen and time only. Account details and search text are not sent. Report comments are optional and reach the admin team when online.",
                    fontSize = 12.sp,
                    color = YpColor.TextMuted,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                // Last option: sign out (Moa, msg 43692632)
                if (com.younes.ypharma.data.AuthStore.signedInId != null) {
                    OutlinedButton(
                        onClick = {
                            com.younes.ypharma.data.AuthStore.signOut()
                            onSignOut()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = com.younes.ypharma.ui.theme.YpShape.button
                    ) {
                        Text(text = if (arabic) "تسجيل الخروج" else "Sign out", color = Color(0xFFDC2626), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
