package com.younes.pharmadex.ui.screens2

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
import com.younes.pharmadex.CategoryLabels
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.NotifBadge
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdNavItems
import com.younes.pharmadex.ui.theme.PdFont
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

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
 * The brand: drawn in code, not shipped as an asset. "pharma" in white and "dex" in Dex Blue Light
 * on the Deep Plum header, with the brand dot cycling beside it (PdWordmark, ui/components/PdLogo.kt).
 * One source for the mark means the header, the splash and the login hero can never drift apart, and
 * no raster or vector artwork of the old identity is left in the tree.
 */
@Composable
internal fun HomeWordmark(tokens: DdTokens, ar: Boolean) {
    com.younes.pharmadex.ui.components.PdWordmark(
        sizeSp = 24f,
        onDark = true,
        arabic = ar,
        modifier = Modifier.testTag("home-wordmark"),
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
        if (icon != null) PdIcon(icon, contentDescription, tokens.headerInk, size = 18.dp)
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
    /** Fired the moment the field is entered - a tap, a focus - not only on the first character. */
    onActivate: (() -> Unit)? = null,
    /** Fired when the field gains or loses focus. This is the signal the tap cannot swallow. */
    onFocusChange: ((Boolean) -> Unit)? = null,
    /** The mock's dark round refine control at the end of the field. Null draws nothing. */
    onFilter: (() -> Unit)? = null,
    activeFilters: Int = 0,
    /**
     * True while the field is the page's header (the hero folded away): the card then carries the
     * page's own soft shadow, so its bounds are the field's rounded shape rather than a solid area
     * (his word, 30 Dec 2026).
     */
    elevated: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    // One field, present from the first frame (Moa, 20 Dec 2026, on 1.0.21: the bar took a tap and a
    // typed name and answered with nothing). The old shape swapped a Text for a BasicTextField on the
    // first tap and asked for focus from outside the field, so on a real device the swap could leave
    // the bar looking idle: no cursor, no keyboard, no text. The field now never leaves composition,
    // a tap on the bar can only mean focus, and the keyboard is asked for on the same tap.
    val focusRequester = remember { FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(focusSignal) {
        if (focusSignal > 0) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val fieldBorder = if (focused) tokens.brand.copy(alpha = 0.60f) else tokens.searchFieldBorder
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(
                if (elevated) Modifier.shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color(0x1A111318),
                    spotColor = Color(0x14111318),
                ) else Modifier
            )
            .clip(shape)
            .background(tokens.searchField)
            .border(if (focused) 1.5.dp else 1.dp, fieldBorder, shape)
            .clickable {
                // A tap anywhere on the bar is a tap on the field: the drawn text, the placeholder,
                // and the padding beside them all lead to the same cursor.
                focusRequester.requestFocus()
                keyboard?.show()
                // The tap is the trigger for search mode, not the first character typed.
                onActivate?.invoke()
            }
            .padding(horizontal = 14.dp)
            .testTag("home-search-field"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PdIcon(PdIcons.Search, null, tokens.brand, size = 17.dp)
        Spacer(Modifier.width(10.dp))
        // weight(1f) is the text's edge: the clear button is a sibling, so its space is reserved and
        // the text can never reach it, in either layout direction. The tag sits on this box, not on
        // the drawn text, so a test (and a reader) finds one stable node whether or not there is a
        // query in it yet.
        Box(Modifier.weight(1f).testTag("home-search-query")) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                // At rest the field's own glyphs are transparent and the Text below draws them: a
                // BasicTextField clips mid-glyph where a Text ellipsizes, and that clipping is what
                // ran the name under the clear button in both directions. The field itself stays.
                textStyle = ddSt(
                    13.5f,
                    FontWeight.Bold,
                    if (focused) tokens.textPrimary else Color.Transparent,
                ),
                cursorBrush = SolidColor(tokens.brand),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusRequester.freeFocus()
                        keyboard?.hide()
                        onSubmit()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                        focused = state.isFocused
                        // The BasicTextField inside a clickable row consumes the tap, so the row's
                        // clickable can miss it. Focus is the system's own signal and always fires.
                        onFocusChange?.invoke(state.isFocused)
                    }
                    .testTag("home-search-input"),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = if (ar) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
                            else "Trade name, active substance or Arabic name...",
                            style = ddSt(13f, FontWeight.SemiBold, tokens.textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    inner()
                },
            )
            if (!focused && query.isNotEmpty()) {
                Text(
                    text = query,
                    style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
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
                    // Clearing also leaves the field: with focus driving search mode, emptying the
                    // text alone would leave the page folded with nothing in the bar.
                    .clickable {
                        onClear()
                        focusRequester.freeFocus()
                        keyboard?.hide()
                    }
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
                    PdIcon(PdIcons.Close, if (ar) "مسح" else "Clear", tokens.textSecondary, size = 12.dp)
                }
            }
        }
        // His approved mock, 30 Dec 2026: the end of the field is a hairline and the sliders glyph on
        // the page's own white, no dark circle. When filters are on, the glyph and a small count take
        // the brand so the field says so before anyone opens the screen.
        if (onFilter != null) {
            Box(
                Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(tokens.cardBorder),
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (activeFilters > 0) tokens.brand.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable(onClick = onFilter)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("home-search-filter"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PdIcon(
                    PdIcons.Tune,
                    if (ar) "الفلاتر" else "Filters",
                    if (activeFilters > 0) tokens.brand else tokens.textPrimary,
                    size = 19.dp,
                )
                if (activeFilters > 0) {
                    Text(
                        isolateNumbers(activeFilters.toString()),
                        style = ddSt(10.5f, FontWeight.Black, tokens.brand),
                        maxLines = 1,
                    )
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
                PdIcon(PdIcons.Search, null, tokens.textSecondary, size = 13.dp)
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
        "drugs" to PdIcons.HumanMedicines,
        "cosmetics" to PdIcons.Cosmetics,
        "supplements" to PdIcons.Sachet,
        "herbal" to PdIcons.Drops,
        "biological" to PdIcons.Biological,
        "biocides" to PdIcons.Pesticides,
        "devices" to PdIcons.Thermometer,
    )
    return CategoryLabels.DEPARTMENTS.map { code ->
        HomeDepartment(
            code = code,
            label = if (ar) CategoryLabels.categoryLabelAr(code) else CategoryLabels.categoryLabelEn(code),
            icon = icons[code] ?: PdIcons.Pill,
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
            .then(if (selected) Modifier.background(Color(0xFF111318)) else Modifier.background(tokens.card))
            .border(1.dp, if (selected) Color(0xFF111318) else tokens.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PdIcon(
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
internal fun PdDepartmentRail(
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
                        icon = PdIcons.Pill,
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
internal fun homeDoseTitle(ar: Boolean): String = if (ar) "حساب الجرعة" else "Dose calculator"

@Composable
internal fun homeQuickTools(
    tokens: DdTokens,
    ar: Boolean,
    onTool: (String) -> Unit,
    onAlerts: () -> Unit,
): List<DdTool> = listOf(
    DdTool(
        title = homeDoseTitle(ar),
        sub = if (ar) "احسب الجرعة بدقة" else "Work the dose out precisely",
        accent = tokens.accentAlternatives,
        icon = PdIcons.Calculator,
        artRes = com.younes.pharmadex.R.drawable.ic_calc_3d,
        onClick = { onTool("dose") },
        tag = "pd-tool-dose",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التداخلات الدوائية" else "Drug interactions",
        sub = if (ar) "ما تسجله النشرات الرسمية" else "What the official labels record",
        accent = tokens.accentInteractions,
        icon = PdIcons.Interactions,
        artRes = com.younes.pharmadex.R.drawable.ic_inter_3d,
        onClick = { onTool("interact") },
        tag = "pd-tool-interact",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "البدائل" else "Alternatives",
        sub = if (ar) "نفس المادة الفعالة من شركات أخرى" else "Same active ingredient, other companies",
        accent = tokens.accentAvailability,
        icon = PdIcons.SwapArrows,
        artRes = com.younes.pharmadex.R.drawable.ic_alt_3d,
        onClick = { onTool("alternatives") },
        tag = "pd-tool-alternatives",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "تنبيه التشابه" else "Look-alike names",
        sub = if (ar) "أدوية متشابهة الأسماء" else "LASA alerts",
        accent = tokens.accentLookalike,
        icon = PdIcons.WarningTriangle,
        artRes = com.younes.pharmadex.R.drawable.ic_lasa_3d,
        onClick = { onTool("lasa") },
        tag = "pd-tool-lasa",
        minHeight = 86.dp,
    ),
    // His mock's second big card: the prescription calculator. It had no entry in this list, which
    // is why the bento filled that slot with البدائل.
    DdTool(
        title = if (ar) "حساب روشتة" else "Prescription",
        sub = if (ar) "احسب الإجمالي والتحليل للأومر" else "Total and the cheaper match",
        accent = tokens.accentAvailability,
        icon = PdIcons.Calculator,
        artRes = com.younes.pharmadex.R.drawable.ic_tool_rx_calc,
        onClick = { onTool("rx") },
        tag = "pd-tool-rx",
        minHeight = 86.dp,
    ),
    DdTool(
        title = if (ar) "التخزين" else "Storage",
        sub = if (ar) "درجات الحرارة وشروط الحفظ" else "Temperature & stability conditions",
        accent = tokens.accentRemind,
        icon = PdIcons.Thermometer,
        artRes = com.younes.pharmadex.R.drawable.ic_store_3d,
        onClick = { onTool("storage") },
        tag = "pd-tool-storage",
        minHeight = 86.dp,
    ),
    // The same card the Tools tab draws for the same destination: one name, one route (main's
    // decision on 20 Dec 2026 - the Tools tab is the source of truth for what a tool is called).
    // His call, 24 Dec 2026: the prescription card takes this slot. Notifications are one tap away
    // in the dock, and a calculator that totals a prescription is the thing this grid was missing.
    DdTool(
        title = if (ar) "حساب روشتة" else "Prescription",
        sub = if (ar) "اجمع الإجمالي" else "Add items, total up",
        accent = tokens.accentAlerts,
        icon = PdIcons.Pill,
        artRes = com.younes.pharmadex.R.drawable.ic_rx_3d,
        onClick = { onTool("rx") },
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
 * The items are the app's own [PdNavItems] and the callback is the same `onSelect(route)`, so the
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
    com.younes.pharmadex.ui.components.PdBottomNavOverlay(
        activeId = activeId,
        arabic = ar,
        onSelect = onSelect,
        modifier = modifier,
        notifBadge = notifBadge,
        tagPrefix = "nav-",
    )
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
