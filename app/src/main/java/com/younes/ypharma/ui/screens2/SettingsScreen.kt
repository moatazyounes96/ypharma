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
    onOpenCommunity: () -> Unit = {},
    onOpenVerification: () -> Unit = {},
    onOpenBlocked: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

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
    var onlineStatus by remember { mutableStateOf(true) }

    Scaffold(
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
                .background(YpColor.Bg)
                .padding(padding)
        ) {
            // TOP BAR
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YpColor.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // (settings search box removed: it did not filter anything)

                // 2. USER ACCOUNT CARD
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenProfile() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(YpColor.Mint, YpColor.Navy)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text((com.younes.ypharma.data.AuthStore.signedInId?.firstOrNull()?.uppercase() ?: "G"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = com.younes.ypharma.data.AuthStore.signedInId?.substringBefore("@") ?: (if (arabic) "ضيف" else "Guest"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = YpColor.Navy
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    if (com.younes.ypharma.data.AuthStore.isVerified()) Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(YpColor.Mint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        com.younes.ypharma.ui.components.YpGlyph(com.younes.ypharma.ui.components.YpIcons.Check, 14.dp, Color.White)
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (com.younes.ypharma.data.AuthStore.signedInId == null) (if (arabic) "غير مسجّل · الفئة المجانية" else "Not signed in · Free Tier")
                                    else (if (arabic) "الفئة المجانية" else "Free Tier"),
                                    color = YpColor.TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "فتح إعدادات الحساب" else "Open account settings",
                                color = YpColor.MintDark,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowLeft else com.younes.ypharma.ui.components.YpIcons.ArrowRight, 18.dp, YpColor.MintDark)
                        }
                    }
                }

                // 3. APPEARANCE & 4 THEMES SECTION
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "المظهر والتخصيص البصري" else "APPEARANCE & THEMES",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // LIVE MINI-PREVIEW CARD
                        val currentAccent = accentColors[selectedAccentColor]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (themeMode == ThemeMode.DARK) Color(0xFF0F172A)
                                    else if (appStyle == AppStyle.GLASS) Color(0xFFE2F3ED)
                                    else Color(0xFFF8FAFC)
                                )
                                .border(
                                    1.dp,
                                    if (themeMode == ThemeMode.DARK) Color(0xFF1E293B)
                                    else Color(0xFFE2E8F0),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(currentAccent)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (arabic) "دليل الأدوية ٢٥,٠٧٠" else "Medicine catalog 25,070",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (themeMode == ThemeMode.DARK) Color(0xFF94A3B8) else Color(0xFF64748B)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(currentAccent.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (appStyle == AppStyle.GLASS) "GLASS" else "STANDARD",
                                            color = currentAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "PANADOL ADVANCE 500 MG",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (themeMode == ThemeMode.DARK) Color.White else YpColor.Navy
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (arabic) "باراسيتامول · ٢٤ قرص فموي" else "Paracetamol · 24 Oral Tablets",
                                    fontSize = 11.sp,
                                    color = if (themeMode == ThemeMode.DARK) Color(0xFF94A3B8) else YpColor.TextMuted
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = if (themeMode == ThemeMode.DARK) Color(0xFFF2C94C) else currentAccent
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(currentAccent)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (arabic) "عرض البدائل" else "View Specs",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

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
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) (if (darkNow) YpColor.Mint else YpColor.NavyFill) else YpColor.Surface)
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
                                        color = if (active) (if (darkNow) YpColor.Navy else Color.White) else YpColor.Navy,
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) YpColor.Mint else YpColor.Surface)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(BgStyle.MESH, BgStyle.SILK, BgStyle.DOTS, BgStyle.PLAIN).forEach { bg ->
                                val active = bgStyle == bg
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) YpColor.NavyFill else YpColor.Surface)
                                        .border(1.dp, if (active) YpColor.NavyFill else YpColor.Navy.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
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

                        Spacer(modifier = Modifier.height(14.dp))

                        // BUTTON SHAPE: Pill / Rounded / Soft square
                        Text(
                            text = if (arabic) "شكل الأزرار (Button Shape)" else "Button Shape",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = YpColor.Navy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ButtonShape.values().forEach { shape ->
                                val active = buttonShape == shape
                                // Each tile previews the corner shape it selects, so what you tap is what you get.
                                val tileShape = when (shape) {
                                    ButtonShape.PILL -> RoundedCornerShape(50)
                                    ButtonShape.ROUNDED -> RoundedCornerShape(14.dp)
                                    else -> RoundedCornerShape(6.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(tileShape)
                                        .background(if (active) YpColor.Mint else YpColor.Surface)
                                        .border(1.dp, if (active) YpColor.Mint else YpColor.Navy.copy(alpha = 0.14f), tileShape)
                                        .clickable { buttonShape = shape; com.younes.ypharma.ui.theme.AppThemeState.setShape(shape.ordinal) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (arabic) shape.labelAr else shape.labelEn,
                                        color = if (active) Color.White else YpColor.Navy,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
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
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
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
                                .background(YpColor.Mint)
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (arabic) "تغيير الباقة يتم من لوحة الإدارة فقط." else "Plan changes are managed by the admin only.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                    }
                }

                // 5. LANGUAGE & NUMERALS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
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
                                AppLanguage.ENGLISH to "EN",
                                AppLanguage.ARABIC to "ع"
                            ).forEach { (lang, label) ->
                                val active = AppSettings.language == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) YpColor.NavyFill else YpColor.Surface)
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
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = YpColor.Mint
                                )
                            )
                        }
                    }
                }

                // 6. DEVICE NOTIFICATIONS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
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

                // 7. VERIFICATION STATUS HIERARCHY
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "مستوى توثيق البيانات السريرية" else "VERIFICATION STATUS",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(
                            (if (arabic) "بدون مصدر مرجعي" else "No source") to (if (arabic) "مخفي (Hidden)" else "Hidden"),
                            (if (arabic) "مستخرج آلياً" else "Machine-extracted") to (if (arabic) "يظهر مع تحذير" else "Shown with warning"),
                            (if (arabic) "مُراجع سريرياً" else "Reviewed") to (if (arabic) "يظهر (Shown)" else "Shown"),
                            (if (arabic) "موثق بواسطة صيدلي" else "Verified by pharmacist") to (if (arabic) "يظهر بختم الثقة" else "Shown with verified badge")
                        ).forEach { (status, rule) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(status, fontSize = 12.sp, color = YpColor.Navy, fontWeight = FontWeight.Medium)
                                Text(rule, fontSize = 11.sp, color = YpColor.MintDark, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (arabic) "إظهار المحتوى غير الموثق" else "Show unverified content",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = YpColor.Navy
                            )
                            Switch(
                                checked = showUnverified,
                                onCheckedChange = { showUnverified = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = YpColor.Mint
                                )
                            )
                        }
                    }
                }

                // 9. COMMUNITY SETTINGS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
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
                                onCheckedChange = { onlineStatus = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = YpColor.Mint
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenCommunity() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(
                                text = if (arabic) "فتح talk >" else "Open talk >",
                                color = YpColor.Navy,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenVerification() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "توثيق الحساب >" else "Verify your account >", color = YpColor.Navy, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenBlocked() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "المستخدمون المحظورون >" else "Blocked users >", color = YpColor.Navy, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenNotifications() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button
                        ) {
                            Text(text = if (arabic) "الإشعارات >" else "Notifications >", color = YpColor.Navy, fontSize = 13.sp)
                        }
                    }
                }

                // 10. SUPPORT THE DEVELOPER (INSTAPAY / VODAFONE CASH / ETISALAT CASH)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = YpColor.Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (arabic) "ادعم المطور واستمرارية المشروع" else "SUPPORT THE DEVELOPER",
                            style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (arabic) "تطبيق ypharma مجاني للصيادلة في مصر. دعمك يساهم في تغطية تكاليف الخوادم وقواعد البيانات السحابية."
                            else "ypharma is built for Egyptian healthcare professionals. Your support helps maintain the dual cloud shards.",
                            fontSize = 12.sp,
                            color = YpColor.TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        // PAYMENT CHIPS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "InstaPay" to Color(0xFF6B21A8),
                                "Vodafone Cash" to Color(0xFFE60000),
                                "Etisalat Cash" to Color(0xFF007A33)
                            ).forEach { (name, color) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(color.copy(alpha = 0.1f))
                                        .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { /* Open support link */ },
                            modifier = Modifier.fillMaxWidth(),
                            shape = com.younes.ypharma.ui.theme.YpShape.button,
                            colors = ButtonDefaults.buttonColors(containerColor = YpColor.NavyFill)
                        ) {
                            Text(
                                text = if (arabic) "فتح صفحة الدعم والمساهمة >" else "Open support page >",
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                UpdateSection(arabic)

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
