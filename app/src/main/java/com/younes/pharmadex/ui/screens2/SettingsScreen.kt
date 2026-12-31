package com.younes.pharmadex.ui.screens2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.AppLanguage
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.data.PdTrace
import com.younes.pharmadex.data.TierRemote
import com.younes.pharmadex.data.TierServer
import com.younes.pharmadex.data.UserTierManager
import com.younes.pharmadex.ui.components.MyAvatarState
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.RoleAvatars
import com.younes.pharmadex.ui.components.UserIdentity
import com.younes.pharmadex.ui.components.VerifiedBadge
import com.younes.pharmadex.ui.components.FusionObsidianCard
import com.younes.pharmadex.ui.components.FusionRingGauge
import com.younes.pharmadex.ui.components.FusionSectionTitle
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.components.FusionTrailingPill
import com.younes.pharmadex.ui.theme.AppThemeState
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdFont
import com.younes.pharmadex.ui.theme.ThemeStyle
import com.younes.pharmadex.ui.theme.ThemeMode as AppThemeMode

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

/**
 * Redesigned Settings & Appearance screen:
 * - Unified curved Obsidian header with centred pharmadex PNG wordmark.
 * - Combined Profile + Daily Quota hero card with collapsible invite-code drawer (zero overlapping watermarks).
 * - Compact 2-column Quick Controls bento row (Language + Light/Dark mode).
 * - Collapsible Visual Customization studio (style, mode, pattern, accent swatches).
 * - Clean grouped cards with tinted icon badges for Notifications & talk, Updates & collapsible offline DB,
 *   and Support & Privacy.
 */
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
    var verTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        if (AuthStore.signedInId != null && AuthStore.refreshSession()) verTick++
    }

    val appStyle = if (AppThemeState.style == ThemeStyle.GLASS) AppStyle.GLASS else AppStyle.STANDARD
    val themeMode = when (AppThemeState.mode) {
        AppThemeMode.DARK -> ThemeMode.DARK
        AppThemeMode.AUTO -> ThemeMode.AUTO
        else -> ThemeMode.LIGHT
    }
    val bgStyle = BgStyle.values()[AppThemeState.bgStyle.coerceIn(0, BgStyle.values().lastIndex)]
    val selectedAccentColor = AppThemeState.accentIndex
    val accentColors = AppThemeState.accentsForTheme
    val setStyle: (AppStyle) -> Unit = { style ->
        AppThemeState.style = if (style == AppStyle.GLASS) ThemeStyle.GLASS else ThemeStyle.STANDARD
    }
    val setMode: (ThemeMode) -> Unit = { mode ->
        AppThemeState.mode = when (mode) {
            ThemeMode.DARK -> AppThemeMode.DARK
            ThemeMode.AUTO -> AppThemeMode.AUTO
            else -> AppThemeMode.LIGHT
        }
    }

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
    val onlineStatus = AppSettings.onlineStatus

    val tokens = ddTokens()
    val accent = LocalAppTheme.current.accent
    val verified = verTick >= 0 && AuthStore.isVerified()
    val role = AuthStore.requestedRole()
    var showSignOut by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalDetailFont provides if (arabic) PdFont.Cairo else PdFont.Quicksand) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {},
            ) { padding ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(tokens.canvas)
                        .ddGlassLights(tokens)
                        .settingsPattern(AppThemeState.bgStyle, accent, tokens.isDark)
                        .padding(padding)
                ) {
                    SettingsHeader(arabic = arabic, tokens = tokens, onBack = onBack)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Unified Profile + Daily Quota Hero Card
                        item {
                            SettingsProfileAndQuotaCard(
                                arabic = arabic,
                                tokens = tokens,
                                accent = accent,
                                verified = verified,
                                role = role,
                                onOpenProfile = onOpenProfile,
                                onOpenEditAccount = onOpenEditAccount,
                                onOpenVerification = onOpenVerification,
                            )
                        }

                        // 2. Quick Controls Bento Row (Language + Light/Dark Mode)
                        item {
                            SettingsQuickBentoRow(
                                arabic = arabic,
                                tokens = tokens,
                                accent = accent,
                                themeMode = themeMode,
                                onMode = setMode,
                            )
                        }

                        // 3. Collapsible Visual Customization Studio
                        item {
                            SettingsAppearanceCard(
                                arabic = arabic,
                                tokens = tokens,
                                accent = accent,
                                appStyle = appStyle,
                                onStyle = setStyle,
                                themeMode = themeMode,
                                onMode = setMode,
                                bgStyle = bgStyle,
                                onBg = { bg -> AppThemeState.setBg(bg.ordinal) },
                                accentIndex = selectedAccentColor,
                                accentColors = accentColors,
                                onAccent = { index -> AppThemeState.setAccent(index) }
                            )
                        }

                        // 4. Grouped Notifications & talk Community
                        item {
                            SettingsSectionHeading(
                                text = if (arabic) "الإشعارات ومجتمع talk" else "Notifications & talk Community",
                                tokens = tokens,
                            )
                            Spacer(Modifier.height(6.dp))
                            SettingsCommCard(
                                arabic = arabic,
                                tokens = tokens,
                                accent = accent,
                                notificationsGranted = notificationsGranted,
                                onlineStatus = onlineStatus,
                                verified = verified,
                                onOpenDeviceNotif = {
                                    if (notificationsGranted) openNotifSettings()
                                    else if (android.os.Build.VERSION.SDK_INT >= 33)
                                        notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    else openNotifSettings()
                                },
                                onOnlineChange = { AppSettings.updateOnlineStatus(it) },
                                onOpenCommunity = onOpenCommunity,
                                onOpenBlocked = onOpenBlocked,
                                onOpenNotifications = onOpenNotifications,
                                onOpenVerification = onOpenVerification,
                            )
                        }

                        // 5. App Updates & Collapsible Offline Database Hub
                        item {
                            SettingsSectionHeading(
                                text = if (arabic) "التحديثات وقاعدة البيانات" else "Updates & Offline Database",
                                tokens = tokens,
                            )
                            Spacer(Modifier.height(6.dp))
                            UpdateSectionCard(
                                arabic = arabic,
                                tokens = tokens,
                                onOpenUpdates = onOpenUpdates,
                                collapsibleDbPacks = true,
                            )
                        }

                        // 5b. Search diagnostics: one tap hands over the trace file, so a search that
                        // misbehaves on one phone can be read instead of guessed at.
                        item {
                            SearchDiagnosticsRow(arabic = arabic, tokens = tokens)
                        }

                        // 6. Support, Standards & Privacy
                        item {
                            SettingsSectionHeading(
                                text = if (arabic) "الدعم والمعايير والخصوصية" else "Support, Standards & Privacy",
                                tokens = tokens,
                            )
                            Spacer(Modifier.height(6.dp))
                            SettingsSupportAndLegalCard(
                                arabic = arabic,
                                tokens = tokens,
                                accent = accent,
                                onOpenSupport = onOpenSupport,
                                onOpenPolicy = onOpenPolicy,
                            )
                        }

                        // 7. Sign Out
                        if (AuthStore.signedInId != null) {
                            item {
                                val danger = if (tokens.isDark) Color(0xFFFB7185) else Color(0xFFDC2626)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(danger.copy(alpha = if (tokens.isDark) 0.14f else 0.08f))
                                        .border(1.dp, danger.copy(alpha = 0.28f), RoundedCornerShape(15.dp))
                                        .clickable { showSignOut = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        PdIcon(PdIcons.Logout, null, danger, size = 16.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (arabic) "تسجيل الخروج" else "Sign out",
                                            style = ddSt(12.5f, FontWeight.ExtraBold, danger)
                                        )
                                    }
                                }
                            }
                        }

                        // 8. Subtle Privacy Footnote
                        item {
                            Text(
                                text = if (arabic) "الخصوصية: تُرسل تقارير أخطاء تقنية تلقائيًا لتحسين التطبيق: طراز الجهاز، إصدار أندرويد والتطبيق، الشاشة والوقت فقط. لا تُرسل بيانات الحساب أو البحث. تعليق البلاغ اختياري ويصل للإدارة عند اتصال الإنترنت."
                                else "Privacy: automatic technical error reports include device model, Android/app version, screen and time only. Account details and search text are not sent. Report comments are optional and reach the admin team when online.",
                                style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary, lh = 16f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // The dock is a sibling of the page, drawn over it, not a slot the page can cover: in
            // a zero-height bottomBar slot it was painted but its taps went to the page underneath
            // (his report, 30 Dec 2026). Every screen now draws the dock the way home does.
            PdBottomNavOverlay(
                activeId = "more",
                onSelect = onSelectTab,
                arabic = arabic,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            if (showSignOut) {
                SignOutConfirm(
                    arabic = arabic,
                    tokens = tokens,
                    accountName = UserIdentity.name(
                        AuthStore.displayName(arabic) ?: (AuthStore.signedInId ?: ""),
                        arabic,
                        withTitle = AuthStore.signedInId != null && role in listOf("pharmacist", "doctor", "dentist")
                    ),
                    onDismiss = { showSignOut = false },
                    onConfirm = {
                        showSignOut = false
                        AuthStore.signOut()
                        onSignOut()
                    }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Page chrome: unified curved header & background pattern
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsHeader(arabic: Boolean, tokens: DdTokens, onBack: () -> Unit) {
    FusionTopBar(
        title = if (arabic) "الإعدادات والبيانات" else "Settings & Data",
        onBack = onBack,
        trailing = {
            FusionTrailingPill(text = "v" + com.younes.pharmadex.BuildConfig.VERSION_NAME)
        },
    )
}

private fun Modifier.settingsPattern(style: Int, accent: Color, dark: Boolean): Modifier = this.drawBehind {
    if (style == 2) return@drawBehind
    when (style) {
        0 -> {
            drawRect(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.06f),
                    radius = size.width * 1.10f
                )
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFF23B3BE).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.44f),
                    radius = size.width * 0.95f
                )
            )
        }
        1 -> {
            val step = 18.dp.toPx()
            val ink = accent.copy(alpha = 0.16f * (if (dark) 0.28f else 1f))
            val stroke = 1.dp.toPx()
            rotate(degrees = -35f) {
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(ink, Offset(x, -size.height), Offset(x, size.height * 2f), strokeWidth = stroke)
                    x += step
                }
            }
        }
        3 -> {
            val step = 16.dp.toPx()
            val ink = Color(0xFF94A3B8).copy(alpha = 0.35f * (if (dark) 0.6f else 1f))
            val r = 0.5.dp.toPx().coerceAtLeast(1f)
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(ink, radius = r, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 1. Unified Profile + Daily Quota Hero Card
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsProfileAndQuotaCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    verified: Boolean,
    role: String,
    onOpenProfile: () -> Unit,
    onOpenEditAccount: () -> Unit,
    onOpenVerification: () -> Unit,
) {
    val nm = AuthStore.displayName(arabic)
    val shown = if (nm.isNullOrBlank())
        (AuthStore.signedInId?.substringBefore("@") ?: (if (arabic) "ضيف" else "Guest"))
    else nm
    val name = UserIdentity.name(
        shown, arabic,
        withTitle = AuthStore.signedInId != null && role in listOf("pharmacist", "doctor", "dentist")
    )
    val ring = if (tokens.isDark) Color(0xFF18181B) else Color.White

    // Quota & invite-code state
    val used = UserTierManager.searchesUsedToday
    val remaining = UserTierManager.remainingSearchesToday
    // His note, 31 Dec 2026: no plan is unlimited any more. A tier that still carries -1 is printed
    // with the top finite allowance instead - the tiers read 20, 50, 100 and 200 a day, so a
    // formerly-unlimited plan is the 200 one (his correction the same evening: 200, not 100) - and
    // the card never shows «غير محدود» or an infinity glyph again. The quota line, the percentage
    // and the bar all read this one value.
    val limit = UserTierManager.currentTier.dailyLimit.let { if (it > 0) it else 200 }
    val curTier = UserTierManager.currentTier
    val blocked = UserTierManager.isQuotaBlocked
    val quotaStatus = when {
        blocked -> if (arabic) "وصلت إلى الحد ($used/$limit)" else "Limit reached ($used/$limit)"
        used <= 0 -> if (arabic) "باقتك المجانية: $limit بحثًا يوميًا" else "Free plan: $limit searches a day"
        else -> if (arabic) "متبقي $remaining بحثًا اليوم" else "$remaining searches left today"
    }
    val pct = if (limit > 0) ((remaining.toFloat() / limit) * 100f).toInt().coerceIn(0, 100) else 100
    var inviteOpen by rememberSaveable { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf("") }
    var redeemMsg by remember { mutableStateOf<String?>(null) }
    var redeemOk by remember { mutableStateOf(false) }
    var redeemBusy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { TierServer.refresh() }
    @Suppress("UNUSED_VARIABLE") val tierVer = TierRemote.version
    val planUntil = TierServer.fmtPlanDate(UserTierManager.planExpiresIso, arabic)

    FusionObsidianCard(radius = 22.dp, padding = 0.dp, glowColor = Color(0xFF0EA5E9)) {
        // Top Profile Row (Obsidian Hero with cyan Ring Gauge)
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Box(
                    Modifier
                        .border(2.dp, Color(0xFF38BDF8).copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                ) {
                    SettingsAvatar(52.dp, 16.dp)
                }
                if (verified) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 3.dp, y = 3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(tokens.emerald)
                            .border(2.dp, ring, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        PdIcon(PdIcons.Check, null, Color.White, size = 10.dp)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = ddSt(16f, FontWeight.Black, Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = AuthStore.signedInId ?: (if (arabic) "غير مسجّل" else "Not signed in"),
                    style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.72f)).copy(
                        textDirection = TextDirection.Ltr
                    ),
                    textAlign = if (arabic) TextAlign.Right else TextAlign.Left,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                SettingsVerifiedPill(
                    arabic = arabic,
                    tokens = tokens,
                    verified = verified,
                    role = role,
                    onClick = if (!verified) onOpenVerification else null,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FusionRingGauge(
                    progress = pct / 100f,
                    // His note, 31 Dec 2026: «حرف المالانهاية شكله بايظ». The infinity glyph lived
                    // here, in the ring's centre, and it is gone with the unlimited tier - the ring
                    // always carries the percentage of the finite allowance now.
                    centerValue = "$pct%",
                    centerLabel = if (arabic) "الحصة" else "quota",
                    size = 64.dp,
                    strokeWidth = 5.5.dp,
                    activeColor = Color(0xFF0EA5E9),
                    secondaryColor = Color(0xFF34D399),
                    modifier = Modifier
                        .clickable(onClick = onOpenEditAccount)
                        .semantics {
                            contentDescription = if (arabic) "الملف العام" else "Public Profile"
                        },
                )
            }
        }

        // Integrated Quota & Invite Strip (dark glass on Obsidian hero)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (arabic) curTier.nameAr else curTier.nameEn,
                        style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                    )
                    Text(
                        text = quotaStatus,
                        style = ddSt(10f, FontWeight.ExtraBold, if (blocked) tokens.brand else tokens.emerald),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (blocked) tokens.brand.copy(alpha = 0.14f) else tokens.emeraldSurface)
                            .border(1.dp, if (blocked) tokens.brand.copy(alpha = 0.35f) else tokens.emeraldBorder, CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    // When the allowance comes back, to the hour and minute (his note, 31 Dec 2026):
                    // the window is 12 hours counted from the account's own start, so the moment it
                    // reopens is something a pharmacist can plan around instead of "later today".
                    Text(
                        text = (if (arabic) "يتجدد " else "renews ") + java.text.SimpleDateFormat(
                            "HH:mm",
                            java.util.Locale.US,
                        ).format(java.util.Date(com.younes.pharmadex.data.UserTierManager.nextRenewalAt)),
                        style = ddSt(9.5f, FontWeight.SemiBold, tokens.textSecondary),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(6.dp))
                DdLtr { Text("$pct%", style = ddSt(11f, FontWeight.ExtraBold, Color(0xFF38BDF8))) }
            }

            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(pct / 100f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF34D399))))
                )
            }

            Spacer(Modifier.height(7.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    // His note, 31 Dec 2026: the card has to say when the package ends. A date when
                    // the account has one, and a plain sentence when it genuinely has none - the old
                    // fallback («حماية قاعدة البيانات بحد استعلام يومي») named no date at all and read
                    // as if the plan never ended.
                    text = if (planUntil.isNotEmpty()) {
                        if (arabic) "تنتهي الباقة في $planUntil" else "Expires on $planUntil"
                    } else {
                        if (arabic) "الباقة بدون تاريخ انتهاء" else "No end date on this plan"
                    },
                    style = ddSt(10.5f, FontWeight.Medium, Color.White.copy(alpha = 0.68f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { inviteOpen = !inviteOpen }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (arabic) "عندك كود دعوة؟" else "Invite code?",
                        style = ddSt(11f, FontWeight.ExtraBold, Color(0xFF38BDF8)),
                    )
                    Spacer(Modifier.width(3.dp))
                    PdIcon(
                        PdIcons.ChevronDown,
                        null,
                        Color(0xFF38BDF8),
                        size = 13.dp,
                        modifier = Modifier.graphicsLayer(rotationZ = if (inviteOpen) 180f else 0f),
                    )
                }
            }

            AnimatedVisibility(visible = inviteOpen) {
                Column(Modifier.fillMaxWidth().padding(top = 9.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SettingsCodeField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it.uppercase(); redeemMsg = null },
                            enabled = !redeemBusy,
                            tokens = tokens,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        val canRedeem = !redeemBusy && inviteCode.trim().length >= 4
                        Box(
                            Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (canRedeem) accent else accent.copy(alpha = 0.45f))
                                .clickable(enabled = canRedeem) {
                                    redeemBusy = true; redeemMsg = null
                                    TierServer.redeem(inviteCode.trim()) { res ->
                                        redeemBusy = false
                                        if (res.ok) {
                                            redeemOk = true
                                            inviteCode = ""
                                            val t = res.tier
                                            val tierName = if (t == null) "" else (if (arabic) t.nameAr else t.nameEn)
                                            val lim = t?.dailyLimit ?: 0
                                            val until = TierServer.fmtPlanDate(res.expiresAtIso, arabic)
                                            redeemMsg = if (arabic)
                                                "تم تفعيل الباقة: " + tierName + (if (lim > 0) " · " + lim + " بحث يوميا" else "") + (if (until.isNotEmpty()) " حتى " + until else "")
                                            else
                                                "Plan activated: " + tierName + (if (lim > 0) " · " + lim + " searches daily" else "") + (if (until.isNotEmpty()) " until " + until else "")
                                        } else {
                                            redeemOk = false
                                            redeemMsg = when (res.error) {
                                                // His note, 31 Dec 2026: a signed-out redeem used to fall
                                                // through to "wrong code" and tell the user their code was
                                                // bad when the real fault was that nobody was signed in.
                                                "AUTH" -> if (arabic) "سجّل الدخول الأول، وبعدها فعّل الكود."
                                                    else "Sign in first, then activate the code."
                                                "EXPIRED" -> if (arabic) "الكود منتهي أو وصل لآخر عدد استخدامات." else "This code expired or reached its use limit."
                                                "LOWER_PLAN" -> if (arabic) "باقتك الحالية أعلى من باقة هذا الكود." else "Your current plan is higher than this code's plan."
                                                "RATE_LIMIT" -> if (arabic) "محاولات كثيرة. حاول مرة أخرى بعد قليل." else "Too many attempts. Try again later."
                                                "NETWORK" -> if (arabic) "لا يوجد اتصال بالإنترنت. حاول مرة أخرى." else "No connection. Try again."
                                                else -> if (arabic) "الكود غير صحيح. تحقق من الكتابة وحاول مرة أخرى." else "Wrong code. Check it and try again."
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (redeemBusy) "..." else (if (arabic) "تفعيل" else "Activate"),
                                style = ddSt(11.5f, FontWeight.ExtraBold, Color.White)
                            )
                        }
                    }
                    redeemMsg?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = ddSt(11f, FontWeight.SemiBold, if (redeemOk) tokens.emerald else Color(0xFFB3261E))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsVerifiedPill(
    arabic: Boolean,
    tokens: DdTokens,
    verified: Boolean,
    role: String,
    onClick: (() -> Unit)? = null,
) {
    val label = if (verified) {
        if (arabic) {
            when (role) {
                "doctor" -> "طبيب موثق"
                "dentist" -> "طبيب أسنان موثق"
                "pharmacist" -> "صيدلي موثق"
                else -> "حساب موثق"
            }
        } else {
            when (role) {
                "doctor" -> "Verified doctor"
                "dentist" -> "Verified dentist"
                "pharmacist" -> "Verified pharmacist"
                else -> "Verified account"
            }
        }
    } else {
        if (arabic) "القيد غير موثّق · ارفع كارنيه النقابة" else "Unverified · Upload syndicate ID"
    }
    val amberInk = if (tokens.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
    val amberBg = Color(0xFFF59E0B).copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
    val amberBorder = Color(0xFFF59E0B).copy(alpha = if (tokens.isDark) 0.30f else 0.24f)

    Row(
        Modifier
            .clip(CircleShape)
            .background(if (verified) tokens.emeraldSurface else amberBg)
            .border(1.dp, if (verified) tokens.emeraldBorder else amberBorder, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (verified) {
            VerifiedBadge(11.dp)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = ddSt(10f, FontWeight.ExtraBold, if (verified) tokens.emerald else amberInk),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Quick Controls Bento Row (Language + Light/Dark Mode)
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsQuickBentoRow(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    themeMode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Language tile
        DdCard(tokens, modifier = Modifier.weight(1f), radius = 18.dp, padding = 12.dp) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (arabic) "اللغة" else "Language",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                PdIcon(PdIcons.Globe, null, accent, size = 15.dp)
            }
            Spacer(Modifier.height(8.dp))
            RecessedSegments(
                labels = listOf("عربي", "EN"),
                selected = if (AppSettings.language == AppLanguage.ARABIC) 0 else 1,
                tokens = tokens,
                accent = accent,
                compact = true,
                onPick = { AppSettings.updateLanguage(if (it == 0) AppLanguage.ARABIC else AppLanguage.ENGLISH) },
            )
        }

        // Light / Dark quick mode tile
        DdCard(tokens, modifier = Modifier.weight(1f), radius = 18.dp, padding = 12.dp) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (arabic) "الوضع" else "Theme",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                PdIcon(PdIcons.Palette, null, accent, size = 15.dp)
            }
            Spacer(Modifier.height(8.dp))
            RecessedSegments(
                labels = if (arabic) listOf("فاتح", "داكن") else listOf("Light", "Dark"),
                selected = if (themeMode == ThemeMode.DARK || (themeMode == ThemeMode.AUTO && tokens.isDark)) 1 else 0,
                tokens = tokens,
                accent = accent,
                compact = true,
                onPick = { onMode(if (it == 0) ThemeMode.LIGHT else ThemeMode.DARK) },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Collapsible Visual Customization Studio
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsAppearanceCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    appStyle: AppStyle,
    onStyle: (AppStyle) -> Unit,
    themeMode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
    bgStyle: BgStyle,
    onBg: (BgStyle) -> Unit,
    accentIndex: Int,
    accentColors: List<Color>,
    onAccent: (Int) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val styleName = if (arabic) {
        if (appStyle == AppStyle.GLASS) "الزجاجي" else "الأساسي"
    } else {
        if (appStyle == AppStyle.GLASS) "Glass" else "Classic"
    }
    val modeName = if (arabic) {
        when (themeMode) { ThemeMode.LIGHT -> "فاتح"; ThemeMode.DARK -> "داكن"; else -> "تلقائي" }
    } else {
        when (themeMode) { ThemeMode.LIGHT -> "Light"; ThemeMode.DARK -> "Dark"; else -> "Auto" }
    }
    val accentName = if (arabic) glassAccentNamesAr.getOrElse(accentIndex) { "" }
    else glassAccentNamesEn.getOrElse(accentIndex) { "" }

    DdCard(tokens, radius = 20.dp, padding = 0.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(PdIcons.Palette, accent, accent.copy(alpha = 0.12f))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "المظهر والتخصيص البصري" else "Appearance & Customization",
                    style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(styleName, modeName, accentName).filter { it.isNotBlank() }.joinToString(" · "),
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PdIcon(
                PdIcons.ChevronDown,
                if (arabic) "فتح خيارات المظهر" else "Open appearance options",
                tokens.textSecondary,
                size = 16.dp,
                modifier = Modifier.graphicsLayer(rotationZ = if (open) 180f else 0f)
            )
        }

        AnimatedVisibility(visible = open) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(tokens.recessed.copy(alpha = if (tokens.isDark) 0.40f else 0.45f))
            ) {
                SettingsDivider(tokens)
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    SettingsLabel(if (arabic) "النمط البصري" else "Visual Style", tokens)
                    Spacer(Modifier.height(6.dp))
                    RecessedSegments(
                        labels = if (arabic) listOf("الأساسي", "الزجاجي") else listOf("Classic", "Glass"),
                        selected = AppStyle.values().indexOf(appStyle),
                        tokens = tokens,
                        accent = accent,
                        onPick = { onStyle(AppStyle.values()[it]) }
                    )
                    Spacer(Modifier.height(12.dp))

                    SettingsLabel(if (arabic) "الوضع" else "Mode", tokens)
                    Spacer(Modifier.height(6.dp))
                    RecessedSegments(
                        labels = if (arabic) listOf("تلقائي", "فاتح", "داكن") else listOf("Auto", "Light", "Dark"),
                        selected = ThemeMode.values().indexOf(themeMode),
                        tokens = tokens,
                        accent = accent,
                        onPick = { onMode(ThemeMode.values()[it]) }
                    )
                    Spacer(Modifier.height(12.dp))

                    SettingsLabel(if (arabic) "نمط الخلفية" else "Background Pattern", tokens)
                    Spacer(Modifier.height(6.dp))
                    ChipSegments(
                        labels = if (arabic) listOf("ألوان ناعمة", "خطوط انسيابية", "نقاط", "بسيط")
                        else listOf("Soft Colors", "Flow Lines", "Dots", "Minimal"),
                        selected = glassBgOrder.indexOf(bgStyle),
                        tokens = tokens,
                        accent = accent,
                        onPick = { onBg(glassBgOrder[it]) }
                    )
                    Spacer(Modifier.height(12.dp))

                    SettingsLabel(if (arabic) "اللون المميز" else "Accent Color", tokens)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        accentColors.forEachIndexed { index, color ->
                            val selected = index == accentIndex
                            val name = if (arabic) glassAccentNamesAr.getOrElse(index) { "" }
                            else glassAccentNamesEn.getOrElse(index) { "" }
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .semantics { contentDescription = name }
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { onAccent(index) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .then(
                                            if (selected) Modifier.border(2.dp, color.copy(alpha = 0.45f), CircleShape)
                                            else Modifier
                                        )
                                )
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape).background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) PdIcon(PdIcons.Check, null, Color.White, size = 15.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4. Grouped Notifications & talk Community Card
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsCommCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    notificationsGranted: Boolean,
    onlineStatus: Boolean,
    verified: Boolean,
    onOpenDeviceNotif: () -> Unit,
    onOnlineChange: (Boolean) -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVerification: () -> Unit,
) {
    DdCard(tokens, radius = 20.dp, padding = 0.dp) {
        // Device Notifications Row
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDeviceNotif)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(PdIcons.Bell, tokens.emerald, tokens.emeraldSurface)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "إشعارات الجهاز" else "Device Notifications",
                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                Text(
                    text = if (arabic) "مواعيد الجرعات والتحديثات وردود talk"
                    else "Dose reminders, updates & talk replies",
                    style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            val pillInk = if (notificationsGranted) tokens.emerald else tokens.accentDanger
            val pillBg = if (notificationsGranted) tokens.emeraldSurface else tokens.accentDanger.copy(alpha = 0.12f)
            val pillBorder = if (notificationsGranted) tokens.emeraldBorder else tokens.accentDanger.copy(alpha = 0.24f)
            Text(
                text = if (notificationsGranted) (if (arabic) "مفعّلة" else "Enabled")
                else (if (arabic) "غير مفعّلة" else "Off"),
                style = ddSt(10f, FontWeight.ExtraBold, pillInk),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillBorder, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        SettingsDivider(tokens)

        // talk Online Presence Switch Row
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(PdIcons.Chat, accent, accent.copy(alpha = 0.12f))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (arabic) "حالة التواجد في talk" else "talk Online Status",
                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                Text(
                    text = if (arabic) "إظهار أنك متصل الآن للزملاء" else "Show colleagues when you are active",
                    style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = onlineStatus,
                onCheckedChange = onOnlineChange,
                colors = pdSwitchColors(),
            )
        }
        SettingsDivider(tokens)

        SettingsBadgeRow(
            label = if (arabic) "افتح talk" else "Open talk",
            icon = PdIcons.ArrowOut,
            iconTint = accent,
            badgeBg = accent.copy(alpha = 0.12f),
            tokens = tokens,
            arabic = arabic,
            onClick = onOpenCommunity,
        )
        if (!verified) {
            val amberInk = if (tokens.isDark) Color(0xFFFCD34D) else Color(0xFFD97706)
            val amberBg = Color(0xFFF59E0B).copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
            SettingsBadgeRow(
                label = if (arabic) "توثيق الحساب" else "Verify your account",
                icon = PdIcons.BadgeCheck,
                iconTint = amberInk,
                badgeBg = amberBg,
                tokens = tokens,
                arabic = arabic,
                trailingPill = if (arabic) "غير موثّق" else "Pending",
                trailingPillInk = amberInk,
                trailingPillBg = amberBg,
                onClick = onOpenVerification,
            )
        }
        SettingsBadgeRow(
            label = if (arabic) "المستخدمون المحظورون" else "Blocked users",
            icon = PdIcons.User,
            iconTint = tokens.textSecondary,
            badgeBg = tokens.recessed,
            tokens = tokens,
            arabic = arabic,
            onClick = onOpenBlocked,
        )
        SettingsBadgeRow(
            label = if (arabic) "الإشعارات" else "Notifications",
            icon = PdIcons.Bell,
            iconTint = tokens.textSecondary,
            badgeBg = tokens.recessed,
            tokens = tokens,
            arabic = arabic,
            showDivider = false,
            onClick = onOpenNotifications,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 5. Unified Support, Standards & Privacy Card
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsSupportAndLegalCard(
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    onOpenSupport: () -> Unit,
    onOpenPolicy: (String) -> Unit,
) {
    val heartTint = if (tokens.isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    val heartBg = heartTint.copy(alpha = 0.12f)

    DdCard(tokens, radius = 20.dp, padding = 0.dp) {
        SettingsBadgeRow(
            label = if (arabic) "دعم التطبيق" else "Support the App",
            subtitle = if (arabic) "ساهم في بناء واستمرارية البنية التحتية"
            else "Help sustain our infrastructure",
            icon = PdIcons.Heart,
            iconTint = heartTint,
            badgeBg = heartBg,
            tokens = tokens,
            arabic = arabic,
            onClick = onOpenSupport,
        )
        SettingsBadgeRow(
            label = if (arabic) "معايير المجتمع" else "Community guidelines",
            icon = PdIcons.Community,
            iconTint = tokens.textSecondary,
            badgeBg = tokens.recessed,
            tokens = tokens,
            arabic = arabic,
            onClick = { onOpenPolicy("community") },
        )
        SettingsBadgeRow(
            label = if (arabic) "سياسة الخصوصية" else "Privacy policy",
            icon = PdIcons.Padlock,
            iconTint = tokens.textSecondary,
            badgeBg = tokens.recessed,
            tokens = tokens,
            arabic = arabic,
            onClick = { onOpenPolicy("privacy") },
        )
        SettingsBadgeRow(
            label = if (arabic) "إخلاء المسؤولية" else "Disclaimer",
            icon = PdIcons.WarningTriangle,
            iconTint = tokens.textSecondary,
            badgeBg = tokens.recessed,
            tokens = tokens,
            arabic = arabic,
            showDivider = false,
            onClick = { onOpenPolicy("disclaimer") },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Shared UI primitives
// ---------------------------------------------------------------------------------------------

/**
 * One tap hands over the search trace. A search that hangs on one phone and answers on the host cannot
 * be settled from a screenshot, so the app keeps a short record of what it did and this row shares it.
 */
@Composable
private fun SearchDiagnosticsRow(arabic: Boolean, tokens: DdTokens) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
            .clickable {
                val f = PdTrace.file()
                if (f == null || !f.exists() || f.length() == 0L) {
                    message = if (arabic) "لا يوجد سجل بعد: ابحث مرة واحدة ثم أعد المحاولة"
                    else "No log yet: search once, then try again"
                    return@clickable
                }
                val ok = runCatching {
                    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", f)
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "pharmadex search trace")
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    ctx.startActivity(
                        android.content.Intent.createChooser(
                            send,
                            if (arabic) "مشاركة سجل البحث" else "Share search trace",
                        )
                    )
                }.isSuccess
                message = if (ok) null else if (arabic) "تعذر المشاركة" else "Could not share"
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = if (arabic) "سجل البحث (تشخيص)" else "Search trace (diagnostics)",
            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (arabic)
                "لو البحث واقف على جهازك، شارك السجل: فيه وقت فتح قاعدة البيانات وكل خطوة بحث بالمللي ثانية."
            else
                "If search hangs on your phone, share this: it records how long the database took to open and every search step in milliseconds.",
            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
        )
        message?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
        }
    }
}

@Composable
private fun SettingsSectionHeading(text: String, tokens: DdTokens) {
    FusionSectionTitle(
        title = text,
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
    )
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color, background: Color) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        PdIcon(icon, null, tint, size = 16.dp)
    }
}

@Composable
private fun SettingsLabel(text: String, tokens: DdTokens) {
    Text(text, style = ddSt(11f, FontWeight.Bold, tokens.textSecondary))
}

@Composable
private fun SettingsDivider(tokens: DdTokens) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
}

@Composable
private fun SettingsChevron(arabic: Boolean, tokens: DdTokens) {
    PdIcon(
        if (arabic) PdIcons.ChevronLeft else PdIcons.ChevronRight,
        null,
        tokens.textSecondary,
        size = 16.dp
    )
}

@Composable
private fun SettingsBadgeRow(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    tokens: DdTokens,
    arabic: Boolean,
    subtitle: String? = null,
    trailingPill: String? = null,
    trailingPillInk: Color = tokens.textSecondary,
    trailingPillBg: Color = tokens.recessed,
    showDivider: Boolean = true,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsIconBadge(icon, iconTint, badgeBg)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (!trailingPill.isNullOrBlank()) {
                Text(
                    text = trailingPill,
                    style = ddSt(10f, FontWeight.ExtraBold, trailingPillInk),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(trailingPillBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            } else {
                SettingsChevron(arabic = arabic, tokens = tokens)
            }
        }
        if (showDivider) SettingsDivider(tokens)
    }
}

@Composable
private fun RecessedSegments(
    labels: List<String>,
    selected: Int,
    tokens: DdTokens,
    accent: Color,
    compact: Boolean = false,
    onPick: (Int) -> Unit
) {
    val inner = RoundedCornerShape(if (compact) 9.dp else 12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .padding(if (compact) 3.dp else 4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 30.dp else 34.dp)
                    .clip(inner)
                    .background(if (active) accent else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 4.dp, vertical = if (compact) 5.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = ddSt(
                        if (compact) 11.5f else 12f,
                        if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        if (active) Color.White else tokens.textPrimary
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChipSegments(
    labels: List<String>,
    selected: Int,
    tokens: DdTokens,
    accent: Color,
    onPick: (Int) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(if (active) accent else Color.Transparent)
                    .border(
                        1.dp,
                        if (active) accent else tokens.textSecondary.copy(alpha = 0.20f),
                        shape
                    )
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onPick(index) })
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = ddSt(
                        11f,
                        if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        if (active) Color.White else tokens.textPrimary
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    tokens: DdTokens,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(11.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .height(38.dp)
                .clip(shape)
                .background(if (tokens.isDark) Color(0xFF151922) else Color.White)
                .border(1.dp, tokens.recessedBorder, shape)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "PRO-XXXX-XXXX",
                    style = ddSt(12f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.70f))
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                enabled = enabled,
                textStyle = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsAvatar(size: Dp, radius: Dp) {
    androidx.compose.runtime.LaunchedEffect(Unit) { MyAvatarState.ensureLoaded() }
    val shape = RoundedCornerShape(radius)
    Box(Modifier.size(size).clip(shape)) {
        val bmp = MyAvatarState.bmp
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            Image(
                painter = painterResource(
                    id = RoleAvatars.drawableFor(
                        AuthStore.requestedRole(),
                        AuthStore.signedInId ?: "guest"
                    )
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
private fun SignOutConfirm(
    arabic: Boolean,
    tokens: DdTokens,
    accountName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss)
                .testTag("signout-overlay")
        )
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (tokens.isDark) Color(0xFF18181B) else Color.White)
                .padding(20.dp)
        ) {
            Text(
                text = if (arabic) "تأكيد تسجيل الخروج" else "Confirm Sign Out",
                style = ddSt(16f, FontWeight.ExtraBold, tokens.textPrimary)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (arabic) "هل أنت متأكد من تسجيل الخروج من حساب ${accountName}؟"
                else "Are you sure you want to sign out of $accountName?",
                style = ddSt(12f, FontWeight.Normal, tokens.textSecondary)
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFDC2626))
                        .clickable(onClick = onConfirm)
                        .testTag("signout-confirm"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "نعم، خروج" else "Yes, Sign Out",
                        style = ddSt(12f, FontWeight.ExtraBold, Color.White)
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.recessed)
                        .border(1.dp, tokens.recessedBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("signout-cancel"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "إلغاء" else "Cancel",
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary)
                    )
                }
            }
        }
    }
}

private val glassBgOrder = listOf(BgStyle.MESH, BgStyle.SILK, BgStyle.DOTS, BgStyle.PLAIN)
private val glassAccentNamesAr = listOf("قرمزي", "زمردي", "سماوي", "أزرق", "بنفسجي", "ذهبي")
private val glassAccentNamesEn = listOf("Crimson", "Emerald", "Sky", "Blue", "Purple", "Amber")
