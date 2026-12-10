package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.CategoryLabels
import com.younes.ypharma.ui.components.NotifBadge
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.components.YpNavItems
import com.younes.ypharma.ui.theme.YpFont

/**
 * The presentation half of the Home / Medicines redesign (Moa's spec and mockup, 10 Dec 2026).
 *
 * Same material as the drug details redesign: the tokens come from [ddTokens] and the surfaces are
 * [DdCard], [DdToolsGrid] and [DdTool], so a card here and a card there cannot drift apart. Nothing
 * in this file fetches, navigates or holds state beyond what a control needs to draw itself.
 *
 * The four themes are the app's own two axes (STANDARD/GLASS x LIGHT/DARK); the spec's LIGHT, DARK,
 * GLASS_DARK and GLASS_LIGHT are those four combinations.
 */

// ---------------------------------------------------------------------------------------------
// Header: wordmark, language, prompt, live search
// ---------------------------------------------------------------------------------------------

/** The 30dp bottom curve the spec gives the header (RoundedCornerShape(bottomStart/End = 30.dp)). */
internal val HomeHeaderShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)

/**
 * The brand wordmark: the text "ypharma" with a 6dp crimson dot after it, and the tagline under it.
 * No medical cross anywhere: the shipped logo artwork carries one, so this screen draws the name
 * instead of the bitmap (spec §1.2).
 */
@Composable
internal fun HomeWordmark(tokens: DdTokens, ar: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = "ypharma",
                style = ddSt(23f, FontWeight.ExtraBold, tokens.headerInk).copy(
                    // The display face is the app's one heavy Latin family; no serif is shipped.
                    fontFamily = YpFont.Unbounded,
                    letterSpacing = (-0.4).sp,
                ),
            )
            Box(
                Modifier
                    .padding(start = 3.dp, top = 3.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tokens.brand)
            )
        }
        Text(
            text = if (ar) "اعرف الدواء. شارك في الحوار" else "Know the Medicine. Join the Conversation",
            style = ddSt(9f, FontWeight.Medium, tokens.headerInk.copy(alpha = 0.55f)).copy(letterSpacing = 0.2.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** The 36dp header control: bookmark, language. Same size and radius as the details top bar. */
@Composable
internal fun HomeHeaderButton(
    tokens: DdTokens,
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) YpIcon(icon, contentDescription, tokens.headerInk, size = 18.dp)
        else Text(label.orEmpty(), style = ddSt(12f, FontWeight.ExtraBold, tokens.headerInk))
    }
}

/**
 * The search field: 48dp, 16dp corners, the recessed fill of the active theme, a crimson lens and a
 * clear button that only exists while there is something to clear.
 */
@Composable
internal fun HomeSearchField(
    tokens: DdTokens,
    ar: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    focusSignal: Int = 0,
) {
    val shape = RoundedCornerShape(16.dp)
    // The editable field only exists while it is being edited; at rest the query is drawn as a Text,
    // which is the only way Compose gives a real ellipsis. BasicTextField clips mid-glyph, and that
    // is what ran the name under the clear button in both directions.
    var editing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSignal) { if (focusSignal > 0) editing = true }
    LaunchedEffect(editing) { if (editing) focusRequester.requestFocus() }
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(tokens.searchField)
            .border(1.dp, tokens.searchFieldBorder, shape)
            .padding(horizontal = 14.dp)
            .testTag("home-search-field"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YpIcon(YpIcons.Search, null, tokens.brand, size = 16.dp)
        Spacer(Modifier.width(10.dp))
        // weight(1f) is the text's edge: the clear button is a sibling, so its space is reserved and
        // the text can never reach it, in either layout direction.
        Box(Modifier.weight(1f)) {
            if (editing) {
                var receivedFocus by remember { mutableStateOf(false) }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = ddSt(12f, FontWeight.SemiBold, tokens.textPrimary),
                    cursorBrush = SolidColor(tokens.brand),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { editing = false; onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { state ->
                            // The first callback can be inactive before requestFocus runs.
                            if (state.isFocused) receivedFocus = true
                            else if (receivedFocus) editing = false
                        }
                        .testTag("home-search-input"),
                )
            } else {
                Text(
                    text = if (query.isEmpty()) {
                        if (ar) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
                        else "Trade name, active substance or Arabic name..."
                    } else query,
                    style = ddSt(
                        12f, FontWeight.SemiBold,
                        if (query.isEmpty()) tokens.textSecondary else tokens.textPrimary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editing = true }
                        .testTag("home-search-query"),
                )
            }
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(tokens.textSecondary.copy(alpha = 0.18f))
                    .clickable(onClick = onClear)
                    .testTag("home-search-clear"),
                contentAlignment = Alignment.Center,
            ) {
                YpIcon(YpIcons.Close, if (ar) "مسح" else "Clear", tokens.textSecondary, size = 12.dp)
            }
        }
    }
}

/** The instant-results panel under the field: one card, one row per name. */
@Composable
internal fun HomeSearchDropdown(
    tokens: DdTokens,
    ar: Boolean,
    names: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(tokens.panel)
            .border(1.dp, tokens.cardBorder, shape)
            .testTag("home-search-dropdown"),
    ) {
        names.forEachIndexed { index, name ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(name) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YpIcon(YpIcons.Search, null, tokens.textSecondary, size = 13.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = name,
                    style = ddSt(12.5f, FontWeight.SemiBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (index != names.lastIndex) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The seven-department filter (kept from the Medicines screen, rebuilt so it provably scrolls)
// ---------------------------------------------------------------------------------------------

internal data class HomeDepartment(
    val code: String?,
    val label: String,
    val icon: ImageVector,
)

/** The catalogue's seven departments in the order the app already shows them. */
internal fun homeDepartments(ar: Boolean): List<HomeDepartment> {
    val icons = mapOf(
        "drugs" to YpIcons.HumanMedicines,
        "cosmetics" to YpIcons.Cosmetics,
        "supplements" to YpIcons.Sachet,
        "herbal" to YpIcons.Drops,
        "biological" to YpIcons.Biological,
        "biocides" to YpIcons.Pesticides,
        "devices" to YpIcons.Thermometer,
    )
    return CategoryLabels.DEPARTMENTS.map { code ->
        HomeDepartment(
            code = code,
            label = if (ar) CategoryLabels.categoryLabelAr(code) else CategoryLabels.categoryLabelEn(code),
            icon = icons[code] ?: YpIcons.Pill,
        )
    }
}

/**
 * One chip. Selected is the brand red with white ink; unselected is the theme's own card material,
 * so the rail reads as part of the page in all four themes instead of sitting on a fixed navy band.
 */
@Composable
private fun HomeDeptChip(
    tokens: DdTokens,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .height(36.dp)
            .clip(shape)
            .then(if (selected) Modifier.background(tokens.brand) else Modifier.background(tokens.card))
            .border(1.dp, if (selected) tokens.brand else tokens.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YpIcon(
            icon, null,
            if (selected) Color.White else tokens.textSecondary,
            size = 14.dp,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = ddSt(11.5f, FontWeight.Bold, if (selected) Color.White else tokens.textPrimary),
            maxLines = 1,
        )
    }
}

/**
 * The department rail.
 *
 * Why this one moves: the row is a LazyRow whose width is the measured viewport of the box it sits
 * in (BoxWithConstraints), so the content is laid out wider than the viewport and the list owns the
 * horizontal drag. The previous rail was a Row with a scroll modifier inside a parent that also
 * constrained it, which measured a scrollable range and still lost the gesture; nothing here depends
 * on a gesture path outside the list itself.
 *
 * The end padding lets the next chip peek, which is how the row says "there is more to the side"
 * without painting a fade in a colour the four themes do not share.
 */
@Composable
internal fun YpDepartmentRail(
    tokens: DdTokens,
    ar: Boolean,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    showAll: Boolean = true,
) {
    val departments = homeDepartments(ar)
    val state = rememberLazyListState()
    BoxWithConstraints(modifier.fillMaxWidth().testTag("dept-rail")) {
        // The measured viewport. Handing the list this width is what makes the drag real: the list
        // is exactly as wide as the screen and its content is wider.
        val viewport = maxWidth
        LazyRow(
            state = state,
            modifier = Modifier.width(viewport).testTag("dept-rail-list"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 32.dp),
        ) {
            if (showAll) {
                item(key = "all") {
                    HomeDeptChip(
                        tokens = tokens,
                        label = if (ar) "الكل" else "All",
                        icon = YpIcons.Pill,
                        selected = selected == null,
                        testTag = "dept-all",
                        onClick = { onSelect(null) },
                    )
                }
            }
            items(departments, key = { it.code ?: "all" }) { dept ->
                HomeDeptChip(
                    tokens = tokens,
                    label = dept.label,
                    icon = dept.icon,
                    selected = selected != null && selected == dept.code,
                    testTag = "dept-${dept.code}",
                    onClick = { onSelect(dept.code) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Featured drug-search banner
// ---------------------------------------------------------------------------------------------

/**
 * The 160dp hero banner. The mockup's photograph is not in the app and cannot be fetched at
 * runtime, so the same picture is drawn here: a crimson panel, three tilted capsules and a lens
 * ring, under the spec's black scrim. It costs no asset, no network and no licence, and it follows
 * the theme because it is painted from the tokens.
 */
@Composable
internal fun HomeHeroBanner(
    tokens: DdTokens,
    ar: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.15f), shape)
            .clipToBounds()
            .clickable(onClick = onOpen)
            .testTag("home-hero"),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF2A0A12), Color(0xFF8E1030), Color(0xFF3A0B16)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
            )
            // Three capsules, tilted, in two tints of the brand red and one white.
            val capsule = Size(w * 0.42f, h * 0.24f)
            rotate(-26f, pivot = Offset(w * 0.70f, h * 0.34f)) {
                drawRoundRect(
                    color = Color(0xFFFF6B8A).copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.50f, h * 0.16f),
                    size = capsule,
                    cornerRadius = CornerRadius(h * 0.12f),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.20f),
                    topLeft = Offset(w * 0.58f, h * 0.44f),
                    size = capsule,
                    cornerRadius = CornerRadius(h * 0.12f),
                )
                drawRoundRect(
                    color = Color(0xFFC81E42).copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.38f, h * 0.62f),
                    size = capsule,
                    cornerRadius = CornerRadius(h * 0.12f),
                )
            }
            // The lens ring, and the handle that makes it a magnifier.
            val lensCenter = Offset(w * 0.20f, h * 0.34f)
            val lensRadius = h * 0.22f
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = lensRadius,
                center = lensCenter,
                style = Stroke(width = h * 0.035f),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(lensCenter.x + lensRadius * 0.72f, lensCenter.y + lensRadius * 0.72f),
                end = Offset(lensCenter.x + lensRadius * 1.35f, lensCenter.y + lensRadius * 1.35f),
                strokeWidth = h * 0.035f,
            )
        }
        // The spec's scrim: black at the bottom for the text, clearing toward the top.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.35f),
                        Color.Black.copy(alpha = 0.10f),
                    )
                )
            )
        )
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (ar) "البحث الدوائي" else "Drug search",
                    style = ddSt(16f, FontWeight.ExtraBold, Color.White),
                )
                Text(
                    text = if (ar) "ابحث بالمادة الفعالة أو الاسم التجاري في ثوانٍ."
                    else "Search by active ingredient or brand name in seconds.",
                    style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.80f), 15f),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.brand),
                contentAlignment = Alignment.Center,
            ) {
                // Mirrored by the layout direction, never by a hard-coded left/right arrow.
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                YpIcon(
                    if (rtl) YpIcons.ArrowLeft else YpIcons.ArrowRight,
                    null, Color.White, size = 18.dp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Quick tools: the details screen's grid, with the spec's five tools
// ---------------------------------------------------------------------------------------------

/** The five tools in the spec's order, with its own two languages and its own accent per tool. */
@Composable
internal fun homeQuickTools(
    tokens: DdTokens,
    ar: Boolean,
    onTool: (String) -> Unit,
    onAlerts: () -> Unit,
): List<DdTool> = listOf(
    DdTool(
        title = if (ar) "حاسبة الجرعات" else "Dose calc",
        sub = if (ar) "حساب الجرعة بالوزن والعمر" else "Weight & age dosing",
        accent = tokens.accentAlternatives,
        icon = YpIcons.Calculator,
        onClick = { onTool("dose") },
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التداخلات" else "Interactions",
        sub = if (ar) "فحص الأمان الدوائي" else "Safety check",
        accent = tokens.accentInteractions,
        icon = YpIcons.Interactions,
        onClick = { onTool("interact") },
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "البدائل" else "Alternatives",
        sub = if (ar) "نفس المادة الفعالة" else "Same ingredient",
        accent = tokens.accentAvailability,
        icon = YpIcons.SwapArrows,
        onClick = { onTool("alternatives") },
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "تنبيه التشابه" else "Look-alike names",
        sub = if (ar) "أدوية متشابهة الأسماء" else "LASA alerts",
        accent = tokens.accentLookalike,
        icon = YpIcons.WarningTriangle,
        onClick = { onTool("lasa") },
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التخزين" else "Storage",
        sub = if (ar) "درجات الحرارة وشروط الحفظ" else "Temperature & stability conditions",
        accent = tokens.accentRemind,
        icon = YpIcons.Thermometer,
        onClick = { onTool("storage") },
        minHeight = 86.dp,
    ),
    // Sixth tool (owner, 15:31). It opens the app's existing notifications screen through the same
    // callback the bottom bar uses; there is no second alerts source and no unread count here.
    DdTool(
        title = if (ar) "التنبيهات" else "Alerts",
        sub = if (ar) "إشعاراتك وتحديثاتك" else "Your notifications and updates",
        accent = tokens.accentAlerts,
        icon = YpIcons.Bell,
        onClick = { onAlerts() },
        minHeight = 86.dp,
    ),
)

// ---------------------------------------------------------------------------------------------
// Bottom bar
// ---------------------------------------------------------------------------------------------

/**
 * The five-item bar in the spec's styling: a 32x4 crimson indicator over the active item, a 10sp
 * ExtraBold label, and the muted ink for the rest.
 *
 * The items are the app's own [YpNavItems] and the callback is the same `onSelect(route)`, so the
 * routes do not change: the redesign restyles the bar, it does not re-route it.
 */
@Composable
internal fun HomeBottomNav(
    tokens: DdTokens,
    ar: Boolean,
    activeId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    notifBadge: Int = NotifBadge.count,
) {
    Column(modifier.fillMaxWidth().background(tokens.navBar)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.navBarBorder))
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.Top) {
            YpNavItems.filter { it.id != "offers" }.forEach { item ->
                val active = item.id == activeId
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(item.id) }
                        .testTag("nav-${item.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(32.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (active) tokens.brand else Color.Transparent)
                    )
                    Spacer(Modifier.height(6.dp))
                    Box {
                        YpIcon(
                            item.icon,
                            contentDescription = null,
                            tint = if (active) tokens.navActive else tokens.textSecondary,
                            size = 22.dp,
                        )
                        if (item.id == "notifications" && notifBadge > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-4).dp)
                                    .defaultMinSize(minWidth = 16.dp)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.brand)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (notifBadge > 99) "99+" else notifBadge.toString(),
                                    style = ddSt(9f, FontWeight.Bold, Color.White),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (ar) item.labelAr else item.labelEn,
                        style = ddSt(10f, if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            if (active) tokens.navActive else tokens.textSecondary),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** The section label the spec puts over the tools: 11sp, uppercase, 0.8sp tracking, muted. */
@Composable
internal fun HomeSectionLabel(text: String, tokens: DdTokens) {
    Text(
        text = text.uppercase(),
        style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary).copy(letterSpacing = 0.8.sp),
        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
    )
}

/** Numbers and Latin names keep their own order inside an Arabic page. */
@Composable
internal fun HomeLtr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { content() }
}

/** The search field's placeholder in both languages, for callers that need it before composing. */
internal fun homeSearchPlaceholder(ar: Boolean): String =
    if (ar) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
    else "Trade name, active substance or Arabic name..."

/** Padding constant the spec gives the header (16 horizontal, 8 top, 20 bottom). */
internal val HomeHeaderPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)

/** Kept for callers that want the spec's card height without importing Dp. */
internal val HomeToolMinHeight: Dp = 86.dp
