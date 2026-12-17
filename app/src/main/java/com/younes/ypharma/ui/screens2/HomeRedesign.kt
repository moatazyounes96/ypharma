package com.younes.ypharma.ui.screens2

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
 * The brand: the original logo asset the app itself has always shipped,
 * app/src/main/res/drawable/ypharma_logo_brand.xml - 44 paths, viewport 1101x263, md5 38350da6,
 * byte-identical in 0.1.44, 1.0.142 and 1.0.252. It is drawn at 30dp straight onto the header navy,
 * no plate and no crop, which is exactly what the 0.1.44 header did through YpWordmark. Nothing here
 * draws the name as text, and no slogan other than the one inside his artwork is shown anywhere.
 */
@Composable
internal fun HomeWordmark(tokens: DdTokens, ar: Boolean) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(com.younes.ypharma.R.drawable.ypharma_logo_brand),
        contentDescription = "ypharma",
        modifier = Modifier.height(30.dp).testTag("home-wordmark"),
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
    )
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
    val fieldBorder = if (editing) tokens.brand.copy(alpha = 0.60f) else tokens.searchFieldBorder
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(tokens.searchField)
            .border(if (editing) 1.5.dp else 1.dp, fieldBorder, shape)
            .then(if (!editing) Modifier.clickable { editing = true } else Modifier)
            .padding(horizontal = 14.dp)
            .testTag("home-search-field"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YpIcon(YpIcons.Search, null, tokens.brand, size = 17.dp)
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
                    textStyle = ddSt(13.5f, FontWeight.Bold, tokens.textPrimary),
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
                        13f, if (query.isEmpty()) FontWeight.SemiBold else FontWeight.Bold,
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
            // The circle stays 24dp because that is the design; the thing you press is 44dp, because a
            // 24dp target is half the minimum and this one sits next to the text you are trying to
            // select (frame 24-state-font200-results shows it as a 24dp dot in a 48dp field).
            Box(
                Modifier
                    .size(44.dp)
                    .clickable(onClick = onClear)
                    .testTag("home-search-clear"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tokens.textSecondary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    YpIcon(YpIcons.Close, if (ar) "مسح" else "Clear", tokens.textSecondary, size = 12.dp)
                }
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
                    text = cleanTradeName(name),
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
// Quick tools: the details screen's grid, with the spec's five tools
// ---------------------------------------------------------------------------------------------

/** The five tools in the spec's order, with its own two languages and its own accent per tool. */
/**
 * The home dose tile's title, in one place. The device test used to wait on a literal "Dose
 * calculator", which home has never drawn (its English title is "Dose calc"), so six entry checks
 * failed at the door while home was on screen. A test that types its own copy of a label drifts the
 * moment the label changes; this is the label.
 */
internal fun homeDoseTitle(ar: Boolean): String = if (ar) "حاسبة الجرعات" else "Dose calc"

@Composable
internal fun homeQuickTools(
    tokens: DdTokens,
    ar: Boolean,
    onTool: (String) -> Unit,
    onAlerts: () -> Unit,
): List<DdTool> = listOf(
    DdTool(
        title = homeDoseTitle(ar),
        sub = if (ar) "حساب الجرعة بالوزن والعمر" else "Weight & age dosing",
        accent = tokens.accentAlternatives,
        icon = YpIcons.Calculator,
        onClick = { onTool("dose") },
        tag = "yp-tool-dose",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التداخلات" else "Interactions",
        sub = if (ar) "فحص الأمان الدوائي" else "Safety check",
        accent = tokens.accentInteractions,
        icon = YpIcons.Interactions,
        onClick = { onTool("interact") },
        tag = "yp-tool-interact",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "البدائل" else "Alternatives",
        sub = if (ar) "نفس المادة الفعالة" else "Same ingredient",
        accent = tokens.accentAvailability,
        icon = YpIcons.SwapArrows,
        onClick = { onTool("alternatives") },
        tag = "yp-tool-alternatives",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "تنبيه التشابه" else "Look-alike names",
        sub = if (ar) "أدوية متشابهة الأسماء" else "LASA alerts",
        accent = tokens.accentLookalike,
        icon = YpIcons.WarningTriangle,
        onClick = { onTool("lasa") },
        tag = "yp-tool-lasa",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التخزين" else "Storage",
        sub = if (ar) "درجات الحرارة وشروط الحفظ" else "Temperature & stability conditions",
        accent = tokens.accentRemind,
        icon = YpIcons.Thermometer,
        onClick = { onTool("storage") },
        tag = "yp-tool-storage",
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
    notifBadge: Int? = NotifBadge.count,
) {
    // Null means the unread read never answered; it draws nothing, the same as a real zero.
    val unread = notifBadge ?: 0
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
                        .testTag("nav-${item.id}")
                        // The label below sits outside the 68dp bar's clip, so the tree reports it with
                        // zero bounds and the tappable node carried no name at all: TalkBack read five
                        // unlabelled "View"s, and the device walk could not find Settings by any of its
                        // words (frame 10-missing-settings, run 49210006941). The name goes on the
                        // node that is actually tapped.
                        .semantics { contentDescription = if (ar) item.labelAr else item.labelEn },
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
                        if (item.id == "notifications" && unread > 0) {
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
                                    if (unread > 99) "\u206699+\u2069" else unread.toString(),
                                    style = ddSt(9f, FontWeight.Bold, Color.White),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    // The label keeps its design size whatever the user's font scale, exactly as
                    // YpBottomNav does on every other screen: at 2.0 five labels across a phone collide
                    // even when wrapped, because the limit is width, not height. Home scaled its own
                    // bar and the result was "Medicine" and "Notificati" running into each other
                    // (frame 23-state-font200-home, 14 Dec), while the same bar on Settings read
                    // correctly. One bar, one behaviour.
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                            androidx.compose.ui.platform.LocalDensity.current.density,
                            fontScale = 1f,
                        ),
                    ) {
                        Text(
                            text = if (ar) item.labelAr else item.labelEn,
                            style = ddSt(10f, if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                if (active) tokens.navActive else tokens.textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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

/** The search field's placeholder in both languages, for callers that need it before composing. */
internal fun homeSearchPlaceholder(ar: Boolean): String =
    if (ar) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
    else "Trade name, active substance or Arabic name..."

/** Padding constant the spec gives the header (16 horizontal, 8 top, 20 bottom). */
internal val HomeHeaderPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)

/** Kept for callers that want the spec's card height without importing Dp. */
internal val HomeToolMinHeight: Dp = 86.dp
