package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ErrorReporter
import com.younes.ypharma.ReportErrorDialog
import com.younes.ypharma.dbFailureMessage
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.UserTierManager
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Medicine Catalog Search Screen matching design reference (Pages 1 & 3):
 * - Top header with count badge and instant language toggle button
 * - Clean white search field with clear and scan action icons
 * - Filter pills (All, Tablet, Syrup, Injection, etc.)
 * - Rich medicine cards with active ingredients, form, route, pack size, price in EGP
 * - Complete separation of Arabic and English with dynamic toggle
 */
// Test hook for JVM screenshot rendering: when set, doSearch() returns these rows instead of hitting the network.
internal var SearchPreviewOverride: List<SearchIdxRow>? = null

// Test hook for the suggestion panel: when set, the panel is fed from here instead of the on-device
// name index, which reads an encrypted cache and has no rows in a JVM test. Only the panel's own
// visibility rule is under test, never the ranking.
internal var SuggestionPreviewOverride: List<NameIndex.Hit>? = null

@Composable
fun SearchScreen(
    arabic: Boolean = false,
    initialQuery: String = "",
    initialCategory: String? = null,
    onBack: () -> Unit = {},
    onOpenDetail: (category: String, rowNo: Long, sourceDb: String, productId: String?) -> Unit = { _, _, _, _ -> },
    onSelectTab: (String) -> Unit = {},
    recents: List<com.younes.ypharma.SearchHit>? = null,
    queries: List<String> = emptyList(),
    onOpenHit: (com.younes.ypharma.SearchHit) -> Unit = {},
    onClearRecents: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val theme = LocalAppTheme.current
    var isArabicView by remember(arabic) { mutableStateOf(arabic) }
    // The query, the filter and the category survive a trip into a drug page and back.
    // With plain remember, coming back from a detail reset the screen to "All", so the
    // category list he was browsing (and its recent-first order) was thrown away every time.
    var text by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(initialCategory) }

    var searchState by remember { mutableStateOf<Resource<List<SearchIdxRow>>>(Resource.Success(emptyList())) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var quotaExceeded by remember { mutableStateOf(false) }

    var lastKey by remember { mutableStateOf<Triple<String, String?, String>?>(null) }
    var searchGen by remember { mutableStateOf(0) }
    fun doSearch() {
        val key = Triple(text.trim(), selectedCategory, selectedFilter)
        if (key == lastKey && searchState !is Resource.Error) return
        lastKey = key
        val gen = ++searchGen
        searchJob?.cancel()
        searchJob = scope.launch {
            SearchPreviewOverride?.let { searchState = Resource.Success(it); return@launch }
            val q = text.trim()
            if (q.length < 2 && selectedCategory == null && selectedFilter == "All") {
                searchState = Resource.Success(emptyList())
                return@launch
            }

            // 1061 (owner decision): a search only counts when the user opens a drug
            // details page (see DetailScreen). Typing and running searches are free.
            searchState = Resource.Loading
            val mappedCat = when (selectedCategory) {
                "pesticides", "disinfectants" -> "biocides"
                else -> selectedCategory
            }
            // The catalogue is the new api schema now: api.search answers by product_id, and its own
            // ranking covers exact names, prefixes, a trigram fuzzy tier and same-brand variants, so
            // the phone's old name index is no longer consulted here.
            val res: Resource<List<SearchIdxRow>> =
                com.younes.ypharma.data.v3.YpCatalog.search(q, com.younes.ypharma.data.v3.YpCatalog.deptForAppCategory(mappedCat))
            if (gen == searchGen) searchState = res
        }
    }

    LaunchedEffect(text.trim(), selectedCategory, selectedFilter) {
        if (text.trim().isNotEmpty() || selectedCategory != null) {
            delay(280)
            doSearch()
        }
    }

    Column(Modifier.fillMaxSize()) {
        // TOP NAVY BAR WITH FULL "ypharma" WORDMARK & LANGUAGE TOGGLE
        CatalogTopBar(
            title = "ypharma",
            arabic = isArabicView,
            onBack = onBack,
            onToggleLanguage = {
                isArabicView = !isArabicView
                AppSettings.updateLanguage(if (isArabicView) com.younes.ypharma.AppLanguage.ARABIC else com.younes.ypharma.AppLanguage.ENGLISH)
            }
        )

        // HEADER SEARCH & FILTER AREA
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (theme.isDark) theme.bgSurface else YpColor.NavyFill)
                .padding(horizontal = YpSpace.ScreenPadding, vertical = 10.dp)
        ) {
            var picked by remember { mutableStateOf("") }
            // Whether the user is editing the query right now, and the one thing the suggestion panel
            // follows (main, 2026-12-10 14:30, finding S-04). It used to follow the text alone, so a
            // department chip left an unfiltered suggestion list sitting on top of the filtered
            // results: the screen answered the same question two ways and the louder answer was the
            // wrong one (frame 18, Biologicals selected, cosmetics still offered). Focus is the
            // editing state, not a second flag: the chip tap already clears focus, so the panel closes
            // there and the next keystroke (which needs the field focused) brings it back with the text
            // untouched. Nothing clears the query on a chip tap, because the filtered search is what
            // that text is for.
            var editing by remember { mutableStateOf(false) }
            // SEARCH INPUT FIELD (Clean search field without barcode scanner)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(YpRadius.Input))
                    .background(if (theme.isDark) theme.bgCard else Color.White)
                    .padding(horizontal = YpSpace.S14),
                verticalAlignment = Alignment.CenterVertically
            ) {
                YpIcon(YpIcons.Search, contentDescription = null, tint = theme.accent, size = 20.dp)
                Spacer(Modifier.width(YpSpace.S8))
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(
                            text = if (isArabicView) "ابحث بالاسم التجاري أو المادة الفعالة..." else "Search trade name or active substance...",
                            style = if (isArabicView) YpType.Body.ar().copy(color = theme.textMuted)
                            else YpType.Body.copy(color = theme.textMuted)
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        textStyle = if (isArabicView) YpType.BodyStrong.ar().copy(color = theme.textMain)
                        else YpType.BodyStrong.copy(color = theme.textMain),
                        cursorBrush = SolidColor(theme.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { picked = text; doSearch() }),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { editing = it.isFocused }
                    )
                }
                if (text.isNotEmpty()) {
                    // The clear button is drawn 24dp but has to be tappable: 48dp of hit area
                    // around the same circle, so nothing moves on screen.
                    Box(
                        Modifier
                            .size(48.dp)
                            .clickable { text = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(theme.borderCard),
                            contentAlignment = Alignment.Center
                        ) {
                            YpIcon(YpIcons.Close, contentDescription = if (isArabicView) "مسح" else "Clear", tint = theme.textMain, size = 12.dp)
                        }
                    }
                }
            }

            // Instant suggestions from the encrypted on-device name list
            // Ask for more names than we show, then keep one row per name: the index holds a row per strength
            // and pack, so "Augmentin" used to appear six times with nothing to tell the rows apart.
            val suggestions = remember(text, isArabicView) {
                if (text.isBlank() || text == picked) emptyList()
                else (SuggestionPreviewOverride ?: NameIndex.ranked(text, 24))
                    .distinctBy { if (isArabicView) (it.entry.ar ?: it.entry.en).trim().lowercase() else it.entry.en.trim().lowercase() }
                    .take(6)
            }
            // The panel shows while the query is being edited and is gone the moment editing ends
            // (S-04): a department chip tap, a result tap or leaving the screen all close it.
            if (editing && suggestions.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(YpRadius.Input)).background(if (theme.isDark) theme.bgCard else Color.White)
                ) {
                    suggestions.forEach { sg ->
                        val base = if (isArabicView) (sg.entry.ar ?: sg.entry.en) else sg.entry.en
                        // A spelling near match says so; it is never offered as if it were the exact name.
                        val label = if (sg.near) base + (if (isArabicView) "  (قريب إملائياً)" else "  (near match)") else base
                        Row(
                            // The label carries the "(near match)" note; the query must be the plain name,
                            // or tapping a near match searches for the note and finds nothing.
                            Modifier.fillMaxWidth().clickable { picked = base; text = base; doSearch() }.padding(horizontal = YpSpace.S14, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            YpIcon(YpIcons.Search, contentDescription = null, tint = theme.textMuted, size = 14.dp)
                            Spacer(Modifier.width(YpSpace.S10))
                            Text(label, style = (if (isArabicView) YpType.Body.ar() else YpType.Body).copy(color = theme.textMain), maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                            // The department, from the index row itself, so a name that is a cosmetic is not
                            // read as a medicine before anything opens. Absent when the row carries no code.
                            // The department label comes from the tables the rest of the app already
                            // prints through: categoryLabelAr for Arabic and CategoryStyles for English,
                            // so a row and a card cannot name one department two ways. Both accept the
                            // catalogue's plural codes. Blank means no label, never a raw key.
                            val deptText = if (isArabicView) com.younes.ypharma.CategoryLabels.categoryLabelAr(sg.entry.dept)
                                           else com.younes.ypharma.CategoryLabels.categoryLabelEn(sg.entry.dept)
                            if (sg.entry.dept != null && deptText.isNotBlank()) {
                                Spacer(Modifier.width(YpSpace.S8))
                                Text(
                                    deptText,
                                    style = (if (isArabicView) YpType.Caption.ar() else YpType.Caption).copy(color = theme.textMuted),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(YpSpace.S12))

            // 1. ONE CHIP PER CATALOGUE DEPARTMENT, DIRECTLY UNDER SEARCH. Seven, because the catalogue
            // has seven and a department the user cannot filter is a department he cannot find: three of
            // them (supplements, herbal, devices) had no chip and no search behind them at all.
            // The row is wider than the screen in every language, and a label sliced through the
            // middle of a word at the edge reads as a rendering bug rather than as "there is more
            // to the side" (main, 2026-12-09 20:12). Two things fix that at the row: room at the end
            // so the last chip can come fully into view, and a fade at both edges, which says the row
            // continues whichever way the language runs. His approved names are not touched.
            val chipRowBg = if (theme.isDark) theme.bgSurface else YpColor.NavyFill
            // A chip tap asks for a new list: drop the keyboard so the list it asked for is visible.
            val focusMgr = androidx.compose.ui.platform.LocalFocusManager.current
            // Rebuilt on the mechanism that provably scrolls (see YpDepartmentRail): a lazy list whose
            // width IS the measured viewport, so the horizontal drag belongs to the list and the chips
            // past the third one are reachable. The chips themselves are unchanged.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
            val chipViewport = maxWidth
            LazyRow(
                state = rememberLazyListState(),
                modifier = Modifier.width(chipViewport).testTag("search-dept-rail"),
                horizontalArrangement = Arrangement.spacedBy(YpSpace.S8),
                contentPadding = PaddingValues(end = 40.dp)
            ) {
                // Labels come from CategoryLabels (the approved wording); this list only decides the
                // icon and the order, so a department can never be named two ways in two places.
                val chipIcons = mapOf(
                    "drugs" to YpIcons.HumanMedicines,
                    "cosmetics" to YpIcons.Cosmetics,
                    "supplements" to YpIcons.Sachet,
                    "herbal" to YpIcons.Drops,
                    "biological" to YpIcons.Biological,
                    "biocides" to YpIcons.Pesticides,
                    "devices" to YpIcons.Thermometer
                )
                val catList = com.younes.ypharma.CategoryLabels.DEPARTMENTS.map { code ->
                    CatItem(
                        code,
                        com.younes.ypharma.CategoryLabels.categoryLabelAr(code),
                        com.younes.ypharma.CategoryLabels.categoryLabelEn(code),
                        chipIcons[code] ?: YpIcons.Pill
                    )
                }

                item(key = "all") {
                    val allSelected = selectedCategory == null
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(YpRadius.Pill))
                            .background(if (allSelected) theme.accent else (if (theme.isDark) Color(0xFF1E293B) else Color(0xFF2D3F70)))
                            .clickable { focusMgr.clearFocus(); selectedCategory = null; doSearch() }
                            .padding(horizontal = YpSpace.S12, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabicView) "الكل" else "All",
                            style = if (isArabicView) YpType.Caption.ar().copy(color = if (allSelected) Color.White else Color(0xFFE2E8F0), fontWeight = FontWeight.Bold)
                            else YpType.Caption.copy(color = if (allSelected) Color.White else Color(0xFFE2E8F0), fontWeight = FontWeight.Bold)
                        )
                    }
                }

                items(catList) { cat ->
                    val (catId, arLabel, enLabel, icon) = cat
                    val isSelected = selectedCategory == catId
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(YpRadius.Pill))
                            .background(if (isSelected) theme.accent else (if (theme.isDark) Color(0xFF1E293B) else Color(0xFF2D3F70)))
                            .clickable {
                                // A chip tap ends editing, and the suggestion panel follows editing
                                // (S-04): the panel closes here and the typed query stays, because the
                                // filtered search is what that text is for.
                                focusMgr.clearFocus()
                                selectedCategory = if (isSelected) null else catId
                                doSearch()
                            }
                            .padding(horizontal = YpSpace.S12, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(
                                icon = icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else Color(0xFFCFEBDC),
                                size = 14.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isArabicView) arLabel else enLabel,
                                style = if (isArabicView) YpType.Caption.ar().copy(
                                    color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Bold
                                ) else YpType.Caption.copy(
                                    color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
            // A fade at both edges, in the colour the row sits on, so a label meeting the edge reads as
            // more content rather than as a broken word. Both ends because the row runs either way.
            Box(Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0f to chipRowBg, 0.05f to chipRowBg.copy(alpha = 0f),
                    0.95f to chipRowBg.copy(alpha = 0f), 1f to chipRowBg
                )
            ))
            }

            Spacer(Modifier.height(YpSpace.S8))
        }

        // RESULTS LIST
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            if (quotaExceeded) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(top = YpSpace.S24),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    YpHonestStateCard(
                        title = if (isArabicView) "نفد رصيد الاستعلامات اليومي" else "Daily Search Limit Reached",
                        message = if (isArabicView) "لقد استنفدت ${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit} استعلاماً المخصصة لحسابك اليوم. يتجدد الرصيد غداً."
                        else "You have reached your ${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit} free searches today. Quota resets tomorrow.",
                        arabic = isArabicView,
                        actionLabel = if (isArabicView) "الإعدادات" else "Settings",
                        onAction = { onSelectTab("more") },
                        isWarning = true
                    )
                }
            } else {
                when (val state = searchState) {
                    is Resource.Loading -> {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(top = YpSpace.S14),
                            verticalArrangement = Arrangement.spacedBy(YpSpace.S12)
                        ) {
                            repeat(4) {
                                YpSearchItemSkeleton()
                            }
                        }
                    }

                    is Resource.Error -> {
                        var showReport by remember { mutableStateOf(false) }
                        val reportContext = androidx.compose.ui.platform.LocalContext.current
                        LaunchedEffect(state.message) {
                            ErrorReporter.currentScreen = "search"
                            ErrorReporter.enqueue(reportContext, "search", "", "", "auto-error")
                        }
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(top = YpSpace.S24),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            YpHonestStateCard(
                                title = if (isArabicView) "تعذر جلب البيانات" else "Unable to load catalog",
                                message = dbFailureMessage(isArabicView),
                                arabic = isArabicView,
                                actionLabel = if (isArabicView) "إعادة المحاولة" else "Retry",
                                onAction = { doSearch() },
                                isWarning = true
                            )
                            Box(
                                Modifier
                                    .padding(top = YpSpace.S12)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { showReport = true }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    if (isArabicView) "الإبلاغ عن الخطأ" else "Report error",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.accent
                                )
                            }
                        }
                        if (showReport) {
                            ReportErrorDialog(
                                arabic = isArabicView,
                                screen = "search",
                                error = state.message,
                                onDismiss = { showReport = false }
                            )
                        }
                    }

                    is Resource.Success -> {
                        // 1061 (owner report 51947106): category browsing ordered by row_no showed the same
                        // first items forever. Float items he recently viewed in this category to the top;
                        // the sort is stable, so catalog order is preserved for everything else.
                        // Per-category recents (owner, msg 60902505): a category opened with an empty search
                        // leads with the drugs he opened in THAT category, newest first. Device-local only;
                        // everything else keeps catalog order, so a first-run list is the plain default list.
                        val recentByPid = HashMap<String, Int>()
                        val recentByRow = HashMap<Long, Int>()
                        com.younes.ypharma.Recents.recents
                            .filter { it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }
                            .filter { hit -> selectedCategory != null && hit.subtitle.equals(selectedCategory, true) }
                            .forEachIndexed { i, hit ->
                                hit.productId?.takeIf { it.isNotBlank() }?.let { recentByPid.putIfAbsent(it, i) }
                                if (hit.entityId > 0L) recentByRow.putIfAbsent(hit.entityId, i)
                            }
                        val hits = if (recentByPid.isNotEmpty() || recentByRow.isNotEmpty())
                            state.data.sortedBy { row ->
                                row.productId?.let { recentByPid[it] }
                                    ?: row.rowNo.takeIf { it > 0L }?.let { recentByRow[it] }
                                    ?: Int.MAX_VALUE
                            }
                        else state.data
                        if (hits.isEmpty()) {
                            // Online-only catalog: there is no on-device database any more, so an
                            // empty result is simply "nothing matched" - never a missing-file state.
                            val blankState = text.isBlank() && selectedCategory == null && selectedFilter == "All"
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(top = YpSpace.S24),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                YpHonestStateCard(
                                    title = if (text.trim().length >= 2 || selectedCategory != null) (if (isArabicView) "لا توجد نتائج" else "No results found")
                                        else if (text.trim().length == 1) (if (isArabicView) "اكتب حرفين على الأقل" else "Type at least 2 letters")
                                        else (if (isArabicView) "ابدأ البحث في الأدوية" else "Search the official catalog"),
                                    message = if (text.trim().length >= 2 || selectedCategory != null) (if (isArabicView) "لم نجد أي دواء بهذا الاسم. جرّب كتابة مختلفة أو اسم المادة الفعالة." else "No medicine matched your search. Try another spelling or the active substance.")
                                        else if (text.trim().length == 1) (if (isArabicView) "البحث يبدأ من حرفين." else "Search starts from 2 letters.")
                                        else if (isArabicView) "اكتب اسم الدواء أو استعرض الأدوية المتاحة."
                                    else "Type medicine name or active substance above to browse registered drugs.",
                                    arabic = isArabicView,
                                    icon = YpIcons.Search
                                )

                                // 1061 (owner report 51947106): the blank search screen showed nothing but the
                                // hint, so "the same drugs every time" was all a category ever offered. Surface
                                // the device-local recent searches and viewed items here, same as Home.
                                if (blankState && (!recents.isNullOrEmpty() || queries.isNotEmpty())) {
                                    if (isArabicView && !recents.isNullOrEmpty()) {
                                        LaunchedEffect(recents.map { it.id }) {
                                            recents.filter { it.nameAr.isNullOrBlank() && it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }.forEach { h ->
                                                // A recent pushed since the cutover carries its product_id, so the name comes from the
                                                // new api; an older entry only has the numeric id and keeps the old read.
                                                val n = if (h.productId != null) {
                                                    try { com.younes.ypharma.data.v3.YpCatalog.nameOf(h.productId)?.second } catch (_: Exception) { null }
                                                } else {
                                                    val res = try { com.younes.ypharma.data.CloudCatalogRepository.fetchPackageDetail(h.subtitle.ifBlank { "drugs" }, h.entityId, null) } catch (_: Exception) { null }
                                                    (res as? com.younes.ypharma.data.Resource.Success)?.data?.tradeNameAr
                                                }
                                                if (!n.isNullOrBlank()) com.younes.ypharma.Recents.setArabicName(h.id, n)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(YpSpace.S24))
                                    Column(Modifier.fillMaxWidth().padding(horizontal = YpSpace.ScreenPadding)) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (isArabicView) "عمليات البحث الأخيرة" else "RECENT SEARCHES",
                                                style = if (isArabicView) YpType.SectionLabel.ar() else YpType.SectionLabel,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (isArabicView) "مسح" else "Clear",
                                                style = (if (isArabicView) YpType.SectionLabel.ar() else YpType.SectionLabel).copy(color = theme.accent),
                                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClearRecents).padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(YpSpace.S8))
                                        if (queries.isNotEmpty()) {
                                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                                                queries.forEach { q ->
                                                    Text(
                                                        text = q,
                                                        style = (if (isArabicView) YpType.SectionLabel.ar() else YpType.SectionLabel).copy(color = theme.textMain),
                                                        modifier = Modifier.clip(RoundedCornerShape(50)).background(theme.bgCard)
                                                            .clickable { text = q }.padding(horizontal = 14.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(YpSpace.S8))
                                        }
                                        recents.orEmpty().filter { it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }.forEach { hit ->
                                            // Arabic mode prints the Arabic category even when the item itself has no
                                            // Arabic name yet: the name is data, the category label is UI text.
                                            val catLabel = com.younes.ypharma.categoryLabelAr(hit.subtitle)
                                            val arabicHit = isArabicView && !hit.nameAr.isNullOrBlank()
                                            val enLabel = com.younes.ypharma.CategoryLabels.categoryLabelEn(hit.subtitle)
                                            YpListRow(if (arabicHit) hit.nameAr!! else hit.name, if (isArabicView) catLabel else enLabel.ifBlank { hit.subtitle }, null, null, { onOpenHit(hit) })
                                            Spacer(Modifier.height(YpSpace.S8))
                                        }
                                    }
                                }
                            }
                        } else {
                            // The list keeps its scroll position by item key, so when a recent floats to the
                            // top the viewport stays anchored to the drug that used to be first and the
                            // floated card sits hidden just above the fold. Show the new head of the list.
                            val listState = rememberLazyListState()
                            val firstId = hits.firstOrNull()?.id
                            LaunchedEffect(firstId) { if (firstId != null) listState.scrollToItem(0) }
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = YpSpace.S14, bottom = YpSpace.S14),
                                verticalArrangement = Arrangement.spacedBy(YpSpace.S12)
                            ) {
                                itemsIndexed(hits, key = { i, h -> h.productId ?: "row-$i" }) { idx, item ->
                                    // Parse fields cleanly for the reference card layout
                                    val hasArLetters = { l: String -> l.any { it in '\u0600'..'\u06FF' } }
                                    // Substance names come from packages.active_ingredient_* (enriched).
                                    // Nothing else may stand in for them: a leaflet fragment and the
                                    // trade name both used to reach this pill, so the card could label a
                                    // product with a sentence from its leaflet or with its own name
                                    // (review H-06). With no substance, the line is hidden instead.
                                    val activeIng = if (isArabicView) {
                                        item.ingredientAr?.takeIf { it.isNotBlank() && hasArLetters(it) }
                                    } else {
                                        item.ingredientEn?.takeIf { it.isNotBlank() }
                                    }
                                    // Total strength only (Moa, msg 44615936); the full breakdown stays on
                                    // the detail page. totalStrength lives in DetailScreen.kt (same package).
                                    val strengthStr = totalStrength(if (isArabicView) item.sAr else item.sEn)

                                    val arName = item.tradeNameAr?.trim()?.takeIf { l -> l.isNotEmpty() && hasArLetters(l) } ?: item.sAr?.lineSequence()?.firstOrNull()?.let { cleanLeafletLine(it) }
                                        ?.takeIf { l -> l.length in 2..30 && l.none { it.isDigit() } && hasArLetters(l) }

                                    val subtitleParts = item.subtitle?.split("|")?.map { it.trim() } ?: emptyList()
                                    val shortForm = com.younes.ypharma.ui.components.DosageForms.display(item.shortFormEn, item.shortFormAr, isArabicView)
                                    val form = if (isArabicView) {
                                        shortForm ?: subtitleParts.getOrNull(0)?.let { com.younes.ypharma.ui.components.DosageForms.kindOf(it)?.ar }
                                    } else {
                                        shortForm ?: subtitleParts.getOrNull(0)?.let { cleanLeafletLine(it) }
                                    }
                                    val route = if (isArabicView) {
                                        com.younes.ypharma.ui.components.DosageForms.routeAr(subtitleParts.getOrNull(1))
                                    } else {
                                        subtitleParts.getOrNull(1)?.let { cleanLeafletLine(it) }
                                    }

                                    val catStyle = com.younes.ypharma.ui.components.CategoryStyles.of(item.category)
                                    Column {
                                        if (idx == 0 || hits[idx - 1].category != item.category) {
                                            Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp, top = if (idx == 0) 0.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(Modifier.size(10.dp).clip(CircleShape).background(catStyle.strong))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (isArabicView) catStyle.labelAr else catStyle.labelEn,
                                                    style = if (isArabicView) YpType.Caption.ar().copy(color = catStyle.strong, fontWeight = FontWeight.Bold)
                                                    else YpType.Caption.copy(color = catStyle.strong, fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                        if (item.nearMatch) {
                                            Text(
                                                text = if (isArabicView) "قريب إملائياً" else "Near match",
                                                style = (if (isArabicView) YpType.Caption.ar() else YpType.Caption).copy(color = theme.accent, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                                            )
                                        }
                                        Box(
                                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                                                .background(if (theme.isDark) catStyle.strong.copy(alpha = 0.20f) else catStyle.tint)
                                                .padding(6.dp)
                                        ) {
                                        YpMedicineCard(
                                            tradeNameEn = item.tradeNameEn,
                                            tradeNameAr = if (isArabicView) arName else null,
                                            category = item.category,
                                            manufacturer = null,
                                            activeIngredient = activeIng,
                                            strength = strengthStr,
                                            packSize = null,
                                            form = form,
                                            route = route,
                                            price = item.price?.lineSequence()?.firstOrNull()?.let { cleanLeafletLine(it) }?.let { Regex("[0-9]+(?:\\.[0-9]+)?").find(it)?.value }?.takeIf { it.isNotEmpty() }?.let { raw -> raw.toDoubleOrNull()?.let { v -> if (v % 1.0 == 0.0) java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(v.toLong()) else java.text.NumberFormat.getNumberInstance(java.util.Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }.format(v) } ?: raw },
                                            arabicView = isArabicView,
                                            onClick = {
                                                com.younes.ypharma.Recents.pushQuery(text)
                                                com.younes.ypharma.data.v3.YpCatalog.rememberRow(item)
                                                if (item.rowNo > 0 || item.productId != null) com.younes.ypharma.Recents.push(com.younes.ypharma.SearchHit(com.younes.ypharma.EntityType.MARKET_ITEM, item.rowNo, item.tradeNameEn, item.category, "", item.tradeNameAr, item.productId))
                                                onOpenDetail(item.category, item.rowNo, item.sourceDb, item.productId)
                                            }
                                        )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        YpBottomNav(activeId = "search", arabic = isArabicView, onSelect = onSelectTab)
    }
}

private data class CatItem(val id: String, val ar: String, val en: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
