package com.younes.ypharma.ui.screens2

import android.os.Build

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import com.younes.ypharma.Perf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.HomeSlideDebug
import com.younes.ypharma.SearchHit
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.dbFailureMessage
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Home / Medicines screen, redesigned to Moa's spec and mockup (10 Dec 2026).
 *
 * The admin carousel, existing search field, department rail and catalogue results share one page.
 */

/** Feeds the instant-results panel in a JVM test, where the encrypted name index has no rows. */
internal var HomeSuggestionOverride: List<String>? = null

/**
 * The suggestion names for what was typed, ranked by [NameIndex] and shaped into the dropdown's list.
 *
 * Called from the debounced search block, off the frame thread. The shaping is its own function so a
 * test can hold the expression it replaced and compare the two lists: a faster suggestion list that
 * offers different names is a regression, not an optimisation.
 */
internal fun homeSuggestions(term: String, ar: Boolean): List<String> {
    Perf.begin("suggest-rank")
    val ranked = runCatching { NameIndex.ranked(term.trim(), 24) }.getOrElse { emptyList() }
    val out = shapeSuggestions(ranked, ar)
    Perf.end("suggest-rank")
    return out
}

/** The list shaping itself, exactly as it was when it ran inline in composition. */
internal fun shapeSuggestions(ranked: List<NameIndex.Hit>, ar: Boolean, limit: Int = 6): List<String> =
    ranked.map { if (ar) (it.entry.ar ?: it.entry.en) else it.entry.en }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(limit)
internal var HomeSlidesPreviewOverride: List<CloudCatalogRepository.HomeSlide>? = null

@Composable
fun HomeScreen(
    arabic: Boolean = false,
    recents: List<SearchHit>? = null,
    queries: List<String> = emptyList(),
    onClearRecents: () -> Unit = {},
    onOpenDetail: (String, Long, String, String?) -> Unit = { _, _, _, _ -> },
    onTool: (String) -> Unit = {},
    /** A slider card's target: feature:<name> or category:<slug>. The route lives in the host. */
    onOpenTarget: (String) -> Unit = {},
    onOpenHit: (SearchHit) -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    /** Where the no-database prompt sends the user: the updates page's database card. */
    onOpenUpdates: () -> Unit = {},
    onCycleLanguage: () -> Unit = {},
    onOpenSaved: () -> Unit = {},
    /** Only for the visual fixtures: a field that already carries text. */
    initialQuery: String = "",
) {
    val ar = arabic
    val dbCtx = androidx.compose.ui.platform.LocalContext.current
    val staticGeneration = DbRun.staticGeneration
    val anyGeneration = DbRun.anyGeneration
    val missingCoreDb = remember(dbCtx, staticGeneration, anyGeneration) {
        if (robolectricRuntime || SearchPreviewOverride != null) emptyList()
        else com.younes.ypharma.data.DeviceDb.Part.values().filter {
            !it.optional && !com.younes.ypharma.data.DeviceDb.hasDatabase(dbCtx, it)
        }
    }
    val tokens = ddTokens()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var panelOpen by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var dosageFilter by rememberSaveable { mutableStateOf("all") }
    var sortMode by rememberSaveable { mutableStateOf(CatalogSortMode.MATCH) }
    var refresh by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    var searchFocusSignal by remember { mutableIntStateOf(0) }
    fun activateInlineSearch() {
        panelOpen = true
        searchFocusSignal++
    }
    fun selectCategory(next: String?) {
        category = next
        panelOpen = false
        focus.clearFocus()
    }
    fun pickQuery(next: String) {
        // A name picked from the dropdown or from the recents: the interval the owner calls
        // "suggestion tap to the list". It ends on the frame that draws the first row.
        Perf.begin("suggestion-to-results")
        query = next
        panelOpen = false
        focus.clearFocus()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDetailFont provides if (ar) YpFont.Cairo else YpFont.Quicksand,
    ) {
        Box(Modifier.fillMaxSize()) {
            DdCanvas(tokens) {
                val term = query.trim()
                // One character used to leave the panel closed, so typing "a" showed the tool grid and
                // said nothing about why nothing was searched (frame 16-state-one-char, 14 Dec). The
                // panel opens as soon as there is a character, and the existing "type at least two
                // letters" card explains itself.
                val showResults = term.isNotEmpty() || category != null
                val hits by key(term, category, refresh, staticGeneration) {
                    produceState<Resource<List<SearchIdxRow>>>(Resource.Loading) {
                        value = if (term.isEmpty() || (robolectricRuntime && SearchPreviewOverride == null)) {
                            Resource.Success(emptyList())
                        } else {
                            Perf.end("search-dispatch")
                            delay(180)
                            // The wait is the debounce plus whatever the state change costs; the
                            // search itself is timed inside OfflineBundle.search.
                            Perf.end("search-wait")
                            val rowsFound = loadCatalogResults(term, category, localContext = dbCtx)
                            Perf.begin("results-to-row")
                            rowsFound
                        }
                    }
                }
                // The suggestion list is ranked in the debounced block, off the frame thread.
                //
                // It used to run inside a remember during composition: a rank over the whole name
                // index, on the frame thread, once per character typed. That is the wrong place for it
                // whatever it costs, and on the emulator it cost the keystroke ~440 ms before the
                // search even started (search-dispatch, run 49223997819). The list is the same list;
                // only where and when it is computed changed.
                var rankedSuggestions by remember { mutableStateOf(emptyList<String>()) }
                LaunchedEffect(term, ar) {
                    if (HomeSuggestionOverride != null || term.length < 2) {
                        rankedSuggestions = emptyList()
                        return@LaunchedEffect
                    }
                    delay(280)
                    rankedSuggestions = withContext(Dispatchers.Default) { homeSuggestions(term, ar) }
                }
                // The test hook stays synchronous: the screenshot tests set it and expect a frame with
                // the dropdown already drawn.
                val suggestions = HomeSuggestionOverride ?: rankedSuggestions

                // ===== HEADER: curved, wordmark, prompt, live search =====
                Column(
                    Modifier
                        .fillMaxWidth()
                        // The tag goes first in the chain on purpose: a semantics modifier placed after
                        // the padding reports the padded content's bounds, not the painted band's, and
                        // the whole point of this node is to say where the grey area actually ends.
                        .testTag("home-header")
                        .clip(HomeHeaderShape)
                        .background(tokens.header)
                        .statusBarsPadding()
                        .padding(HomeHeaderPadding),
                ) {
                    // The band behind the status bar is this header's own colour, so the bar takes it.
                    com.younes.ypharma.ui.theme.HeaderStatusBarColor(tokens.header, tokens.headerTop)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(64.dp), contentAlignment = Alignment.CenterStart) {
                            HomeHeaderButton(
                                tokens = tokens,
                                icon = YpIcons.Bookmark,
                                contentDescription = if (ar) "الأدوية المحفوظة" else "Saved drugs",
                                onClick = onOpenSaved,
                            )
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            HomeWordmark(tokens, ar)
                        }
                        Box(Modifier.width(64.dp), contentAlignment = Alignment.CenterEnd) {
                            HomeHeaderButton(
                                tokens = tokens,
                                label = if (ar) "EN" else "ع",
                                contentDescription = if (ar) "English" else "العربية",
                                onClick = onCycleLanguage,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (ar) "تبحث عن ماذا؟" else "What are you looking for?",
                            style = ddSt(16.5f, FontWeight.ExtraBold, tokens.headerInk),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(8.dp))
                        SearchSectionDropdown(
                            selectedCategory = category,
                            arabic = ar,
                            tokens = tokens,
                            onSelect = { selectCategory(it) },
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    ) {
                        HomeSearchField(
                            tokens = tokens,
                            ar = ar,
                            query = query,
                            onQueryChange = {
                                query = it; panelOpen = true
                                Perf.begin("type-to-first-row")
                                Perf.begin("search-wait")
                                // The same instant, closed when the search block actually starts: the
                                // difference between this and search-wait is the debounce, and what is
                                // left over is what the state change itself costs.
                                Perf.begin("search-dispatch")
                            },
                            onSubmit = {
                                panelOpen = false
                                focus.clearFocus()
                            },
                            onClear = { query = ""; dosageFilter = "all"; panelOpen = false },
                            focusSignal = searchFocusSignal,
                        )
                    }
                }

                // No gap of our own under the band. Moa (12 Dec 2026): the header ends on the last
                // pixel of the grey, and the first row of the page sits flush against it. The 14dp that
                // used to live here was a white strip between the band and the page.
                if (missingCoreDb.isNotEmpty() && DbRun.stage == DbStage.Idle) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentLookalike.copy(alpha = 0.12f))
                            .border(1.dp, tokens.accentLookalike.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenUpdates)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val missingNames = missingCoreDb.joinToString(if (ar) "، " else ", ") {
                            if (ar) it.labelAr else it.labelEn
                        }
                        Text(
                            text = if (ar) "قواعد ناقصة: $missingNames" else "Missing database: $missingNames",
                            style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (ar) "تحميل" else "Download",
                            style = ddSt(11f, FontWeight.ExtraBold, tokens.accentLookalike),
                        )
                    }
                }
                if (showResults) {
                    SearchFilterStrip(
                        tokens = tokens,
                        arabic = ar,
                        selectedDosageForm = dosageFilter,
                        onSelectDosageForm = { dosageFilter = it },
                        sortMode = sortMode,
                        onCycleSort = { sortMode = sortMode.next() },
                    )
                }
                // At a large font scale the suggestion list and the results cannot both fit above the
                // keyboard: the results were squeezed to nothing and the screen read as "no matches"
                // under a category heading (frame 24-state-font200-results, 14 Dec). So when the text is
                // big and there are rows to show, the rows win and the shortcut list steps aside. At
                // the design size nothing changes.
                val bigText = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
                val haveRows = (hits as? Resource.Success)?.data?.isNotEmpty() == true
                // The dropdown of suggested names is gone on the owner's instruction (15 Dec 2026):
                // "الغي الاقتراحات اللي نازله من شريط البحث دى". The ranking below still runs - the
                // results list uses the same names - but nothing drops out of the search field.
                @Suppress("UNUSED_EXPRESSION")
                suggestions
                if (showResults) {
                    // imePadding: with the keyboard up, this area stops where the keyboard starts
                    // instead of being covered by it. The no-database card's button sat under the
                    // keyboard on the emulator (device frame en-03-search-results) - the screen
                    // explained the problem and hid the way to act on it.
                    Box(
                        Modifier.weight(1f).padding(horizontal = 14.dp)
                            .imePadding()
                            .testTag("home-catalog-results")
                    ) {
                        when (val state = hits) {
                            is Resource.Loading -> Column(Modifier.padding(top = 14.dp)) {
                                repeat(2) { YpSearchItemSkeleton(); Spacer(Modifier.height(12.dp)) }
                            }
                            is Resource.Error -> {
                                // Same rule as the search screen: with no database on the phone the
                                // failure is not a connection problem, and "check your connection"
                                // would send the user looking in the wrong place. The home screen is
                                // where the walk actually landed, so this is the card a fresh
                                // install sees first.
                                val hctx = androidx.compose.ui.platform.LocalContext.current
                                // A preview override supplies rows without a database; the prompt
                                // must not stand in front of them (SearchPanelDismissTest).
                                val noDb = SearchPreviewOverride == null &&
                                    !com.younes.ypharma.data.DeviceDb.hasDatabase(
                                        hctx, com.younes.ypharma.data.DeviceDb.Part.Static
                                    )
                                Column(
                                    Modifier
                                        .padding(top = 14.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    if (noDb) {
                                        YpHonestStateCard(
                                            title = if (ar) "قاعدة البيانات غير موجودة على الهاتف" else "The database is not on the phone yet",
                                            message = if (ar) "تُنزَّل مرة واحدة من صفحة التحديثات، ثم يعمل البحث بدون إنترنت."
                                            else "It downloads once from the updates page, then search works without internet.",
                                            arabic = ar,
                                            // Navigates, does not download here: one place manages
                                            // the three files and shows their versions and dates.
                                            actionLabel = if (ar) "فتح صفحة التحديثات" else "Open the updates page",
                                            onAction = onOpenUpdates,
                                            // The keyboard takes half the screen here; without the
                                            // circle the card and its button fit above it.
                                            showIcon = false,
                                        )
                                    } else {
                                        YpHonestStateCard(
                                            title = if (ar) "تعذر جلب البيانات" else "Unable to load catalog",
                                            message = dbFailureMessage(ar), arabic = ar,
                                            actionLabel = if (ar) "إعادة المحاولة" else "Retry",
                                            onAction = { refresh++ }, isWarning = true,
                                        )
                                    }
                                }
                            }
                            is Resource.Success -> {
                                val rows = state.data
                                val filtered = remember(rows, dosageFilter, sortMode) {
                                    applyDosageAndSort(rows, dosageFilter, sortMode)
                                }
                                val exactRows = remember(filtered, sortMode) {
                                    if (sortMode == CatalogSortMode.MATCH) filtered.filter { !it.nearMatch } else emptyList()
                                }
                                val nearRows = remember(filtered, sortMode) {
                                    if (sortMode == CatalogSortMode.MATCH) filtered.filter { it.nearMatch } else emptyList()
                                }
                                key(term, category, dosageFilter, sortMode) {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (filtered.isEmpty()) item {
                                            val recentsInCategory = recents.orEmpty().filter {
                                                category != null && it.subtitle.equals(category, ignoreCase = true)
                                            }
                                            if (term.isEmpty() && recentsInCategory.isNotEmpty()) {
                                                HomeRecents(tokens, ar, recentsInCategory, emptyList(),
                                                    { pickQuery(it) }, onClearRecents, onOpenHit)
                                            } else {
                                                YpHonestStateCard(
                                                    title = if (term.isEmpty()) {
                                                        if (ar) "ابدأ البحث في هذا القسم" else "Search in this section"
                                                    } else if (ar) "لا توجد نتائج" else "No results found",
                                                    message = if (term.isEmpty()) {
                                                        if (ar) "اكتب اسم الدواء أو المادة الفعالة." else "Enter the trade name or active ingredient."
                                                    } else if (dosageFilter != "all" && rows.isNotEmpty()) {
                                                        if (ar) "لا توجد نتائج بهذا الشكل الدوائي. جرّب اختيار «كل الأشكال»."
                                                        else "No matches for this dosage form. Try selecting “All forms”."
                                                    } else if (ar) "جرّب اسماً آخر أو اختر قسماً آخر." else "Try another name or department.",
                                                    arabic = ar,
                                                    actionLabel = if (dosageFilter != "all" && rows.isNotEmpty()) {
                                                        if (ar) "عرض كل الأشكال" else "Show all forms"
                                                    } else null,
                                                    onAction = if (dosageFilter != "all" && rows.isNotEmpty()) {
                                                        { dosageFilter = "all" }
                                                    } else null,
                                                )
                                            }
                                        } else if (sortMode == CatalogSortMode.MATCH) {
                                            if (exactRows.isNotEmpty()) {
                                                item(key = "hdr-exact") {
                                                    SearchGroupHeader(
                                                        label = if (ar) "مطابقة تامة" else "Exact matches",
                                                        count = exactRows.size,
                                                        dotColor = sectionDotColor(category ?: "drugs"),
                                                        tokens = tokens,
                                                    )
                                                }
                                                itemsIndexed(exactRows, key = { i, row -> "exact-${row.productId ?: row.rowNo}-$i" }) { i, row ->
                                                    CatalogResultCard(
                                                        row, ar,
                                                        showCategory = false,
                                                        first = i == 0,
                                                        modifier = if (i == 0) Modifier.drawWithContent {
                                                            drawContent()
                                                            Perf.end("type-to-first-row")
                                                            Perf.end("suggestion-to-results")
                                                            Perf.end("results-to-row")
                                                        } else Modifier,
                                                    ) {
                                                        Perf.begin("result-to-detail")
                                                        panelOpen = false
                                                        focus.clearFocus()
                                                        openCatalogResult(row, term, onOpenDetail)
                                                    }
                                                }
                                            }
                                            if (nearRows.isNotEmpty()) {
                                                item(key = "hdr-near") {
                                                    SearchGroupHeader(
                                                        label = if (ar) "أسماء قريبة" else "Similar names",
                                                        count = nearRows.size,
                                                        dotColor = Color(0xFFC81E42),
                                                        tokens = tokens,
                                                        modifier = if (exactRows.isNotEmpty()) Modifier.padding(top = 6.dp) else Modifier,
                                                    )
                                                }
                                                itemsIndexed(nearRows, key = { i, row -> "near-${row.productId ?: row.rowNo}-$i" }) { i, row ->
                                                    CatalogResultCard(
                                                        row, ar,
                                                        showCategory = false,
                                                        first = exactRows.isEmpty() && i == 0,
                                                    ) {
                                                        Perf.begin("result-to-detail")
                                                        panelOpen = false
                                                        focus.clearFocus()
                                                        openCatalogResult(row, term, onOpenDetail)
                                                    }
                                                }
                                            }
                                        } else {
                                            item(key = "hdr-sorted") {
                                                SearchGroupHeader(
                                                    label = sortMode.label(ar),
                                                    count = filtered.size,
                                                    dotColor = sectionDotColor(category),
                                                    tokens = tokens,
                                                )
                                            }
                                            itemsIndexed(filtered, key = { i, row -> "sorted-${row.productId ?: row.rowNo}-$i" }) { i, row ->
                                                CatalogResultCard(
                                                    row, ar,
                                                    showCategory = false,
                                                    first = i == 0,
                                                ) {
                                                    Perf.begin("result-to-detail")
                                                    panelOpen = false
                                                    focus.clearFocus()
                                                    openCatalogResult(row, term, onOpenDetail)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .testTag("home-scroll"),
                    ) {
                        // The space under the band belongs to the page, not to the header: the grey
                        // band still ends on its last pixel, and the content starts 14dp below it.
                        // Putting this on the header would grow the band, which is the one thing he
                        // asked not to change (Moa, 12 Dec 2026, correcting the earlier read).
                        // More air between the search band and the department chips: he asked for a
                        // gap here on 15 Dec 2026, the two sat too close.
                        Spacer(Modifier.height(22.dp))
                        // The department chips are page content, not header: they scroll up and away
                        // with everything below the grey header.
                        // The department rail was removed in 1279: the section dropdown above already
                        // switches department, and the owner asked for the pill row to go (16 Dec).
                        HomeSlideSection(arabic = ar, onOpenTarget = { target ->
                            when {
                                target == "feature:drug_search" -> activateInlineSearch()
                                target.startsWith("category:") -> {
                                    val slug = target.removePrefix("category:")
                                    if (CloudCatalogRepository.isKnownCategory(slug)) selectCategory(slug)
                                }
                                else -> onOpenTarget(target)
                            }
                        })
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(18.dp))
                            HomeSectionLabel(if (ar) "الأدوات السريعة" else "QUICK TOOLS", tokens)
                            DdToolsGrid(homeQuickTools(tokens, ar, onTool) { onSelectTab("notifications") }, tokens)

                            if (!recents.isNullOrEmpty() || queries.isNotEmpty()) {
                                Spacer(Modifier.height(18.dp))
                                HomeRecents(
                                    tokens = tokens,
                                    ar = ar,
                                    recents = recents,
                                    queries = queries,
                                    onOpenQuery = { pickQuery(it) },
                                    onClearRecents = onClearRecents,
                                    onOpenHit = onOpenHit,
                                )
                            }

                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }

                HomeBottomNav(
                    tokens = tokens,
                    ar = ar,
                    activeId = "search",
                    onSelect = onSelectTab,
                )
            }


        }
    }
}

/**
 * Recent searches, kept from the previous screen: the typed queries as pills and the opened drugs as
 * rows. Nothing new is fetched here; the Arabic name of an older row is filled in once, as before.
 */
@Composable
private fun HomeRecents(
    tokens: DdTokens,
    ar: Boolean,
    recents: List<SearchHit>?,
    queries: List<String>,
    onOpenQuery: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenHit: (SearchHit) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HomeSectionLabel(if (ar) "عمليات البحث الأخيرة" else "RECENT SEARCHES", tokens)
        Spacer(Modifier.weight(1f))
        Text(
            text = if (ar) "مسح" else "Clear",
            style = ddSt(11f, FontWeight.Bold, tokens.brand),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClearRecents)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
    if (queries.isNotEmpty()) {
        // Same list mechanism as the department rail: the width is the measured viewport.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val viewport = maxWidth
            LazyRow(
                Modifier.width(viewport),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 16.dp),
            ) {
                items(queries.distinct(), key = { it }) { q ->
                    Text(
                        text = q,
                        style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.card)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(999.dp))
                            .clickable { onOpenQuery(q) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (!recents.isNullOrEmpty()) {
        if (ar) {
            // Older rows were saved before Arabic names were stored: look the name up once and keep it.
            LaunchedEffect(recents.map { it.id }) {
                recents.filter { it.nameAr.isNullOrBlank() && it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }.forEach { h ->
                    val n = if (h.productId != null) {
                        com.younes.ypharma.data.LocalDetail.nameForProduct(h.productId)?.second
                    } else {
                        // From the file, by the legacy row id - no catalogue call for a name.
                        com.younes.ypharma.data.LocalDetail.nameForLegacyRow(h.entityId)?.second
                    }
                    if (!n.isNullOrBlank()) com.younes.ypharma.Recents.setArabicName(h.id, n)
                }
            }
        }
        recents.forEach { hit ->
            val arabicHit = ar && !hit.nameAr.isNullOrBlank()
            val enLabel = com.younes.ypharma.CategoryLabels.categoryLabelEn(hit.subtitle)
            val catLabel = if (ar) com.younes.ypharma.CategoryLabels.categoryLabelAr(hit.subtitle) else enLabel.ifBlank { hit.subtitle }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenHit(hit) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YpIcon(YpIcons.Search, null, tokens.textSecondary, size = 14.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (arabicHit) hit.nameAr!! else hit.name,
                    style = ddSt(13f, FontWeight.SemiBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (catLabel.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(catLabel, style = ddSt(11f, FontWeight.Normal, tokens.textSecondary), maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// HOME SLIDER
// The four fixed category cards are now an admin-managed slider: the admin platform owns the
// home_slides table (see docs/home-slides/ADMIN-CONTRACT.md), the app only reads it. Two cards are
// visible at a time and the rail snaps one card per gesture, so the gesture is a slide.
// ---------------------------------------------------------------------------------------------

/**
 * True under Robolectric, which is where the visual-review screenshots run. The slider is a network
 * read plus image requests, and neither has anywhere to go there: the request hangs on a placeholder
 * host, keeps the app from going idle, and leaks into the next test in the same JVM, which showed up as
 * AppNotIdleException on every screen after the home shot. The slider is proved on the emulator
 * instead, against real data, so the screenshots here render the page without it.
 */
private val robolectricRuntime: Boolean =
    Build.FINGERPRINT?.equals("robolectric", ignoreCase = true) == true

/**
 * Test hook: the list the section draws, for the three states the platform can put it in. Null means
 * read the platform as usual.
 */
internal var HomeSlidesOverride: List<CloudCatalogRepository.HomeSlide>? = null

@Composable
private fun HomeSlideSection(arabic: Boolean, onOpenTarget: (String) -> Unit) {
    var slides by remember { mutableStateOf<List<CloudCatalogRepository.HomeSlide>?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val injected = HomeSlidesPreviewOverride ?: HomeSlidesOverride
        slides = when {
            injected != null -> injected
            HomeSlideDebug.variant == "empty" -> emptyList()
            robolectricRuntime -> emptyList()
            // The platform is the only source of truth; a failed read keeps the last known good list
            // instead of being mistaken for the admin hiding the section. See loadHomeSlides.
            else -> CloudCatalogRepository.loadHomeSlides(context)
        }
    }
    val list = slides ?: return
    if (list.isEmpty()) return   // an empty (or fully hidden) table hides the section instead of leaving a gap
    // No header and no badge (main, 20:31): the four cards say what they are, and the categories
    // header that used to sit here named the wrong thing. A wrong header costs more than none.
    // Exact footprint of the former Drug search hero in this slot.
    Spacer(Modifier.height(14.dp))
    Box(Modifier.padding(horizontal = 16.dp).testTag("home-admin-carousel")) {
        HomeSlideRail(list, arabic, onOpenTarget)
    }
}

@Composable
private fun HomeSlideRail(
    slides: List<CloudCatalogRepository.HomeSlide>,
    arabic: Boolean,
    onOpenTarget: (String) -> Unit
) {
    val state = rememberLazyListState()
    // Moa, 23:36: one slide across the full width, flipping by itself every four seconds and wrapping
    // from the last card back to the first. It stops while a finger is down and starts again four
    // seconds after the finger lifts, and a hand swipe and a tap work as they always did. No page dots:
    // the card says what it is and the row below it is untouched.
    var touching by remember { mutableStateOf(false) }
    LaunchedEffect(slides.size, touching) {
        // Never under Robolectric: an auto-advancing loop keeps a screenshot test from ever going
        // idle. The rail is not even drawn there (the slide list is emptied for that runtime).
        if (touching || slides.size < 2 || robolectricRuntime) return@LaunchedEffect
        while (true) {
            delay(4000)
            state.animateScrollToItem((state.firstVisibleItemIndex + 1) % slides.size)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = YpSpace.S10
        // One card fills the inset rail, with no part of a second card visible.
        val cardWidth: Dp = maxWidth
        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
            modifier = Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    touching = true
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.changes.none { it.pressed }) break
                    }
                    touching = false
                }
            }
        ) {
            items(slides.withIndex().toList(), key = { "${it.value.id}-${it.index}" }) { (_, slide) ->
                HomeSlideCard(slide, arabic, cardWidth) {
                    // An unknown or empty target does nothing at all: no dead navigation, no crash.
                    slide.target?.takeIf { it.isNotBlank() }?.let(onOpenTarget)
                }
            }
        }
    }
}

/**
 * Test hook: the picture the slide card draws instead of asking Coil for it. Robolectric has no
 * network, so without this a frame of the slider can only ever show the text-only layout.
 */
internal var HomeSlideImageOverride: android.graphics.Bitmap? = null

@Composable
private fun HomeSlideCard(
    slide: CloudCatalogRepository.HomeSlide,
    arabic: Boolean,
    width: Dp,
    onClick: () -> Unit
) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    val shape = RoundedCornerShape(24.dp)
    val title = if (arabic) slide.titleAr.ifBlank { slide.titleEn } else slide.titleEn.ifBlank { slide.titleAr }
    // The body never crosses languages: an English card with no body_en shows no body line rather than
    // the Arabic one. The title may fall back, because a blank title is worse than a translated one.
    val body = if (arabic) slide.bodyAr else slide.bodyEn
    val imageUrl = slide.imageUrl
    // Coil owns the pipeline (memory + disk cache, cancellation when the card scrolls away). While
    // the image is loading, or if it fails, the card renders the plain layout rather than white
    // text on nothing.
    val painter = rememberAsyncImagePainter(model = imageUrl)
    // Test hook: Robolectric has no network, so a frame can only show the card's real look if the
    // picture is handed in. Null in the app, where Coil owns the request.
    val imageOverride = HomeSlideImageOverride
    val onImage = imageOverride != null || (imageUrl != null && painter.state is AsyncImagePainter.State.Success)

    Box(
        Modifier
            .width(width)
            .height(160.dp)
            .clip(shape)
            .background(if (onImage) YpColor.SurfaceSubtle else YpColor.Surface)
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        // The image is drawn whatever its state. Coil starts the request when the painter is drawn,
        // so gating the Image on State.Success meant the request never started and every card stayed
        // a white box (run 48143169860, four cards with the photo area blank). An empty or failed
        // painter draws nothing, and the card keeps its plain layout underneath.
        if (imageOverride != null) {
            Image(
                bitmap = imageOverride.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else if (imageUrl != null) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        if (onImage) {
            // The text sits on the photo, so it carries its own scrim to stay readable on a bright image.
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                )
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(YpSpace.CardPadding)
        ) {
            Text(
                text = title,
                style = (if (arabic) YpType.BodyStrong16.ar() else YpType.BodyStrong16)
                    .copy(color = if (onImage) Color.White else YpColor.Text),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!body.isNullOrBlank()) {
                Spacer(Modifier.height(YpSpace.S2))
                Text(
                    text = body,
                    style = (if (arabic) YpType.Caption.ar() else YpType.Caption)
                        .copy(color = if (onImage) Color.White.copy(alpha = 0.88f) else YpColor.Mint),
                    // Three lines, not two: the body is the owner's own sentence and it was being cut
                    // mid-word ("...by weight and concentration, in..."). The words are never
                    // shortened; the card gives them the room to finish.
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
