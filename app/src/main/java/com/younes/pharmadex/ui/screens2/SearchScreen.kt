package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.AppLanguage
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.CategoryLabels
import com.younes.pharmadex.EntityType
import com.younes.pharmadex.ErrorReporter
import com.younes.pharmadex.Recents
import com.younes.pharmadex.ReportErrorDialog
import com.younes.pharmadex.SearchHit
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LocalDetail
import com.younes.pharmadex.data.NameIndex
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.UserTierManager
import com.younes.pharmadex.dbFailureMessage
import com.younes.pharmadex.hasArabicLetters
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Test hook for JVM screenshot rendering: when set, doSearch() returns these rows instead of hitting the network.
internal var SearchPreviewOverride: List<SearchIdxRow>? = null

// Test hook for the suggestion panel (preserved for test compatibility).
internal var SuggestionPreviewOverride: List<NameIndex.Hit>? = null

// Test hook: how many searches reached the fetch path, i.e. got past the "same key" guard.
internal var SearchFetchCount = 0

/**
 * The last answer the search screen painted, kept outside the screen so a trip into a drug page does
 * not throw it away and re-run the query on the way back.
 */
class SearchRetention {
    internal var key: Triple<String, String?, String>? = null
    internal var rows: List<SearchIdxRow> = emptyList()
}

@Composable
fun SearchScreen(
    arabic: Boolean = false,
    initialQuery: String = "",
    initialCategory: String? = null,
    onBack: () -> Unit = {},
    onOpenDetail: (category: String, rowNo: Long, sourceDb: String, productId: String?) -> Unit = { _, _, _, _ -> },
    onSelectTab: (String) -> Unit = {},
    /** Where the no-database prompt sends the user: the updates page's database card. */
    onOpenUpdates: () -> Unit = {},
    recents: List<SearchHit>? = null,
    queries: List<String> = emptyList(),
    onOpenHit: (SearchHit) -> Unit = {},
    onClearRecents: () -> Unit = {},
    retention: SearchRetention? = null,
) {
    val scope = rememberCoroutineScope()
    val tokens = ddTokens()
    val focusMgr = LocalFocusManager.current
    val dbCtx = LocalContext.current

    var isArabicView by remember(arabic) { mutableStateOf(arabic) }
    var text by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    // The order and the filters of a result list live in one state, so the chips, the counter and
    // the list can never read two different answers. The default order is availability first (his
    // decision, 24 Dec 2026), and relevance stays as a choice in the sort list.
    var filter by remember { mutableStateOf(CatalogFilterState()) }
    // The family a chip stands for, when one is picked: the results narrow to it until it is tapped
    // again (owner, 28 Dec 2026: tapping a suggestion opens that family's products).
    var familyPick by remember { mutableStateOf<String?>(null) }
    var filterSheet by remember { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(initialCategory) }

    val restore = retention?.takeIf { it.key == Triple(text.trim(), selectedCategory, selectedFilter) }
    // A search in progress when the app was killed comes back: the query, the section and the form
    // chip are written to the phone as they change and read on the next launch (his verdicts on
    // 1.0.61, 22 Dec 2026). Only when this screen was opened without a query of its own, so a tap
    // that names a medicine never fights the restored one.
    LaunchedEffect(Unit) {
        if (initialQuery.isBlank() && text.isBlank()) {
            val saved = com.younes.pharmadex.data.SearchResume.read(dbCtx)
            if (saved != null) {
                text = saved.query
                selectedCategory = saved.category
                selectedFilter = saved.filter
            }
        }
    }
    LaunchedEffect(text, selectedCategory, selectedFilter) {
        if (text.isNotBlank()) {
            com.younes.pharmadex.data.SearchResume.save(dbCtx, text, selectedCategory, selectedFilter)
        }
    }
    var searchState by remember {
        mutableStateOf<Resource<List<SearchIdxRow>>>(
            restore?.let { Resource.Success(it.rows) } ?: Resource.Success(emptyList())
        )
    }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var quotaExceeded by remember { mutableStateOf(false) }

    val staticGeneration = DbRun.staticGeneration
    val anyGeneration = DbRun.anyGeneration
    val databaseReady = remember(dbCtx, staticGeneration, anyGeneration) {
        DeviceDb.hasDatabase(dbCtx, DeviceDb.Part.Medicines)
    }
    val changingMissing = remember(dbCtx, staticGeneration, anyGeneration) {
        databaseReady && DeviceDb.interactionsDb(dbCtx) == null
    }
    // A search index can be on the phone and still be unreadable, and this screen used to answer
    // "no results" for that - the same words it uses for a search that genuinely found nothing. The
    // probe is the pack's own answer: open it with the key and read the schema through it, off the
    // main thread because the open pays the cipher's key derivation (31 Dec 2026).
    var searchIndexBroken by remember { mutableStateOf(false) }
    var indexProbe by remember { mutableStateOf(0) }
    LaunchedEffect(dbCtx, anyGeneration, indexProbe) {
        searchIndexBroken = withContext(Dispatchers.IO) {
            runCatching {
                DeviceDb.hasDatabase(dbCtx, DeviceDb.Part.Search) &&
                    !DeviceDb.probePack(dbCtx, DeviceDb.Part.Search)
            }.getOrDefault(false)
        }
    }
    val installingStatic = DbRun.stage == DbStage.Downloading && !databaseReady

    var lastKey by remember { mutableStateOf(restore?.key) }
    var searchGen by remember { mutableStateOf(0) }
    var lastDatabaseGeneration by remember { mutableStateOf(staticGeneration) }

    fun paint(state: Resource<List<SearchIdxRow>>) {
        searchState = state
        if (state is Resource.Success) retention?.rows = state.data
    }

    fun doSearch() {
        val key = Triple(text.trim(), selectedCategory, selectedFilter)
        if (key == lastKey && staticGeneration == lastDatabaseGeneration && searchState !is Resource.Error) return
        lastKey = key
        lastDatabaseGeneration = staticGeneration
        retention?.key = key
        SearchFetchCount++
        val gen = ++searchGen
        searchJob?.cancel()
        // Cancelling the coroutine does not stop a statement already inside SQLite, so the previous
        // search's statements are interrupted too: otherwise a slow keystroke keeps the connection
        // and the next one waits for it (his 23 Dec 2026 trace).
        com.younes.pharmadex.data.OfflineBundle.cancelSearches()
        searchJob = scope.launch {
            SearchPreviewOverride?.let { paint(Resource.Success(it)); return@launch }
            val q = text.trim()
            if (q.isEmpty() || !databaseReady) {
                paint(Resource.Success(emptyList()))
                return@launch
            }
            paint(Resource.Loading)
            val res = loadCatalogResults(q, selectedCategory, localContext = dbCtx) { partial ->
                withContext(Dispatchers.Main) { if (gen == searchGen) paint(Resource.Success(partial)) }
            }
            if (gen == searchGen) paint(res)
        }
    }

    LaunchedEffect(text.trim(), selectedCategory, staticGeneration) {
        if (text.trim().isNotEmpty()) {
            delay(180)
            doSearch()
        } else {
            searchJob?.cancel()
            searchGen++
            lastKey = null
            retention?.key = null
            paint(Resource.Success(emptyList()))
        }
    }

    val ar = isArabicView
    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDetailFont provides if (ar) PdFont.Cairo else PdFont.Quicksand,
    ) {
        DdCanvas(tokens) {
            SearchHeader(
                tokens = tokens,
                arabic = ar,
                query = text,
                selectedCategory = selectedCategory,
                onQueryChange = { text = it },
                onClearQuery = {
                    text = ""
                    selectedFilter = "all"
                },
                onSearchSubmit = {
                    focusMgr.clearFocus()
                    doSearch()
                },
                onOpenFilters = { filterSheet = true },
                activeFilters = filter.activeCount,
                onSelectCategory = { next ->
                    focusMgr.clearFocus()
                    selectedCategory = next
                    doSearch()
                },
                onBack = onBack,
                onToggleLanguage = {
                    isArabicView = !isArabicView
                    AppSettings.updateLanguage(
                        if (isArabicView) AppLanguage.ARABIC else AppLanguage.ENGLISH
                    )
                },
                onOpenUpdates = onOpenUpdates,
            )

            if (changingMissing && SearchPreviewOverride == null && DbRun.stage == DbStage.Idle) {
                SearchMissingDbBanner(tokens = tokens, arabic = ar, onOpenUpdates = onOpenUpdates)
            }

            if (text.isNotBlank() || selectedCategory != null) {
                // The same rule as home: a form from one section does not carry into the next.
                LaunchedEffect(selectedCategory) { selectedFilter = "all" }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .imePadding(),
            ) {
                when {
                    quotaExceeded -> {
                        val limit = UserTierManager.currentTier.dailyLimit
                        Column(
                            Modifier
                                .fillMaxSize()
                                .padding(top = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PdHonestStateCard(
                                title = if (ar) "نفد رصيد الاستعلامات اليومي" else "Daily Search Limit Reached",
                                message = if (ar) {
                                    isolateNumbers("لقد استنفدت $limit استعلامًا المخصصة لحسابك اليوم. يتجدد الرصيد غدًا.")
                                } else {
                                    "You have reached your $limit free searches today. Quota resets tomorrow."
                                },
                                arabic = ar,
                                actionLabel = if (ar) "الإعدادات" else "Settings",
                                onAction = { onSelectTab("more") },
                                isWarning = true,
                            )
                        }
                    }

                    installingStatic && SearchPreviewOverride == null -> {
                        Spacer(Modifier.height(8.dp))
                    }

                    !databaseReady && SearchPreviewOverride == null -> {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PdHonestStateCard(
                                title = if (ar) "قاعدة البيانات غير موجودة على الهاتف" else "The database is not on the phone yet",
                                message = if (ar) "تُنزَّل مرة واحدة من صفحة التحديثات، ثم يعمل البحث بدون إنترنت."
                                else "It downloads once from the updates page, then search works without internet.",
                                arabic = ar,
                                actionLabel = if (ar) "فتح صفحة التحديثات" else "Open the updates page",
                                onAction = onOpenUpdates,
                                icon = PdIcons.Refresh,
                                showIcon = false,
                            )
                        }
                    }

                    else -> when (val state = searchState) {
                        is Resource.Loading -> {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(4) { PdSearchItemSkeleton() }
                            }
                        }

                        is Resource.Error -> {
                            SearchErrorState(
                                tokens = tokens,
                                arabic = ar,
                                message = state.message,
                                onRetry = { doSearch() },
                            )
                        }

                        is Resource.Success -> {
                            val recentByPid = HashMap<String, Int>()
                            val recentByRow = HashMap<Long, Int>()
                            Recents.recents
                                .filter { it.entityType == EntityType.MARKET_ITEM }
                                .filter { hit -> selectedCategory != null && hit.subtitle.equals(selectedCategory, true) }
                                .forEachIndexed { i, hit ->
                                    hit.productId?.takeIf { it.isNotBlank() }?.let { recentByPid.putIfAbsent(it, i) }
                                    if (hit.entityId > 0L) recentByRow.putIfAbsent(hit.entityId, i)
                                }

                            val baseHits = if (text.isBlank() && (recentByPid.isNotEmpty() || recentByRow.isNotEmpty())) {
                                state.data.sortedBy { row ->
                                    row.productId?.let { recentByPid[it] }
                                        ?: row.rowNo.takeIf { it > 0L }?.let { recentByRow[it] }
                                        ?: Int.MAX_VALUE
                                }
                            } else {
                                state.data
                            }

                            val dosageFiltered = remember(baseHits, selectedFilter) {
                                applyDosageAndSort(baseHits, selectedFilter, CatalogSortMode.MATCH)
                            }
                            // The chips are built from what the results actually hold, before the
                            // filters are applied, so a count never shrinks under the person's hand.
                            val facets = remember(dosageFiltered, ar) { facetsOf(dosageFiltered, ar) }
                            val chips = remember(dosageFiltered, text, ar) {
                                familyChips(dosageFiltered, text, ar)
                            }
                            val familyRows = remember(dosageFiltered, familyPick, ar) {
                                val pick = familyPick
                                if (pick == null) dosageFiltered
                                else dosageFiltered.filter { rowInFamily(it, pick, ar) }
                            }
                            // A picked family is the person's own choice, so it is shown even when it
                            // is makeup and the makeup switch is off.
                            val effectiveFilter = remember(filter, familyPick) {
                                if (familyPick != null) filter.copy(showMakeup = true) else filter
                            }
                            val filtered = remember(familyRows, effectiveFilter, ar, text) {
                                applyCatalogFilters(familyRows, effectiveFilter, ar, text)
                            }
                            val hiddenMakeup = remember(familyRows, filter, text) {
                                hiddenMakeupCount(familyRows, filter, text)
                            }
                            // The number in the strip and the cards under it come from one list. The
                            // near part drops a medicine already drawn above it, so counting the rows
                            // before that split counts a card the list never draws (owner's device,
                            // 27 Dec 2026: 26 shown, two cards on screen).
                            val drawnCount = remember(filtered) {
                                val (literal, near) = com.younes.pharmadex.data.SearchIds.splitForDisplay(filtered)
                                literal.size + near.size
                            }

                            Column(Modifier.fillMaxSize()) {
                            // The filter row is gone from this page too: the filters have their own
                            // screen, opened from the field's glyph, so both search surfaces behave
                            // the same way (his approved mock, 30 Dec 2026).

                            if (filtered.isEmpty()) {
                                SearchEmptyAndRecents(
                                    tokens = tokens,
                                    arabic = ar,
                                    query = text,
                                    selectedCategory = selectedCategory,
                                    selectedFilter = selectedFilter,
                                    hasUnfilteredHits = baseHits.isNotEmpty(),
                                    recents = recents,
                                    queries = queries,
                                    onResetFilter = { selectedFilter = "all"; filter = filter.cleared() },
                                    onPickQuery = { text = it },
                                    onOpenHit = onOpenHit,
                                    onClearRecents = onClearRecents,
                                    indexBroken = searchIndexBroken,
                                    onRedownloadIndex = {
                                        DeviceDb.forgetPack(dbCtx, DeviceDb.Part.Search)
                                        com.younes.pharmadex.ui.screens2.DbRun.start(dbCtx, listOf(DeviceDb.Part.Search))
                                        indexProbe++
                                    },
                                )
                            } else {
                                CatalogResultsList(
                                    rows = filtered,
                                    sortMode = filter.sort,
                                    selectedCategory = selectedCategory,
                                    arabic = ar,
                                    tokens = tokens,
                                    query = text.trim(),
                                    familyChips = chips,
                                    pickedFamily = familyPick,
                                    typed = text,
                                    onPickFamily = { label ->
                                        // The picked suggestion is written into the bar and the search
                                        // runs on it (29 Dec 2026).
                                        text = label
                                    },
                                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("search-results-list"),
                                    onItemClick = { row ->
                                        focusMgr.clearFocus()
                                        openCatalogResult(row, text.trim(), onOpenDetail)
                                    },
                                )
                            }

                            if (filterSheet) {
                                androidx.compose.ui.window.Dialog(
                                    onDismissRequest = { filterSheet = false },
                                    properties = androidx.compose.ui.window.DialogProperties(
                                        usePlatformDefaultWidth = false,
                                        decorFitsSystemWindows = false,
                                    ),
                                ) {
                                    DdFilterScreen(
                                        arabic = ar,
                                        query = text,
                                        rows = familyRows,
                                        facets = facets,
                                        state = filter,
                                        onDismiss = { filterSheet = false },
                                        onApply = { chosen -> filter = chosen; filterSheet = false },
                                    )
                                }
                            }
                            }
                        }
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

// ---------------------------------------------------------------------------------------------
// Private Subcomponents
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchHeader(
    tokens: DdTokens,
    arabic: Boolean,
    query: String,
    selectedCategory: String?,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenUpdates: () -> Unit,
    /** The filters control: the strip that used to open them is gone, so the pill carries it. */
    onOpenFilters: (() -> Unit)? = null,
    activeFilters: Int = 0,
) {
    val dbCtx = LocalContext.current
    var searchFocused by remember { mutableStateOf(false) }

    val fc = fusionColors()
    Column(
        Modifier
            .fillMaxWidth()
            .testTag("search-header")
            .background(fc.canvas)
            .padding(bottom = 10.dp),
    ) {
        FusionTopBar(
            title = if (arabic) "البحث في الدليل" else "Search catalog",
            onBack = onBack,
            colors = fc,
            trailing = {
                FusionTrailingPill(
                    text = if (arabic) "EN" else "عربي",
                    onClick = onToggleLanguage,
                )
            },
        )

        // Prompt + Sections Dropdown Row
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (arabic) "تبحث عن ماذا؟" else "What are you looking for?",
                style = ddSt(14f, FontWeight.Black, fc.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            SearchSectionDropdown(
                selectedCategory = selectedCategory,
                arabic = arabic,
                tokens = tokens,
                onSelect = onSelectCategory,
            )
        }

        // Unified 48dp Full-Pill Fusion Search Bar
        val pillShape = RoundedCornerShape(999.dp)
        val pillBorder = if (searchFocused) tokens.brand.copy(alpha = 0.60f) else tokens.searchFieldBorder
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp)
                .height(48.dp)
                .clip(pillShape)
                .background(tokens.searchField)
                .border(if (searchFocused) 1.5.dp else 1.dp, pillBorder, pillShape)
                .padding(horizontal = 14.dp)
                .testTag("search-input-pill"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PdIcon(PdIcons.Search, contentDescription = null, tint = tokens.brand, size = 17.dp)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = if (arabic) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
                        else "Trade name, active substance or Arabic name...",
                        style = ddSt(13f, FontWeight.SemiBold, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = ddSt(13.5f, FontWeight.Bold, tokens.textPrimary),
                    cursorBrush = SolidColor(tokens.brand),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { searchFocused = it.isFocused }
                        .testTag("search-input-field"),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clickable(onClick = onClearQuery)
                        .testTag("search-clear-btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(tokens.textSecondary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            PdIcons.Close,
                            contentDescription = if (arabic) "مسح" else "Clear",
                            tint = tokens.textSecondary,
                            size = 11.dp,
                        )
                    }
                }
            }
            if (onOpenFilters != null) {
                Box(
                    Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(tokens.cardBorder),
                )
                Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (activeFilters > 0) tokens.brand.copy(alpha = 0.10f) else Color.Transparent)
                        .clickable(onClick = onOpenFilters)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("search-filter-btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PdIcon(
                        PdIcons.Tune,
                        contentDescription = if (arabic) "الفلاتر" else "Filters",
                        tint = if (activeFilters > 0) tokens.brand else tokens.textPrimary,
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

        // Background catalogue download / update offer strip
        if (DbRun.stage != DbStage.Idle) {
            Spacer(Modifier.height(8.dp))
            DbSearchProgress(arabic, onOpenUpdates)
        } else {
            val offer = CatalogueAutoUpdate.offer
            if (offer != null) {
                Spacer(Modifier.height(8.dp))
                DbOfferBar(
                    offer = offer,
                    arabic = arabic,
                    onDownload = {
                        CatalogueAutoUpdate.clearOffer()
                        DbRun.start(dbCtx.applicationContext, offer.pending.map { it.part })
                    },
                    onLater = { CatalogueAutoUpdate.decline(dbCtx.applicationContext) },
                )
            }
        }
    }
}

@Composable
private fun SearchMissingDbBanner(
    tokens: DdTokens,
    arabic: Boolean,
    onOpenUpdates: () -> Unit,
) {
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
        Text(
            text = if (arabic) "قاعدة التفاعلات والجرعات ناقصة. اضغط لتحميلها."
            else "Interactions & doses database is missing. Tap to download.",
            style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (arabic) "تحميل" else "Download",
            style = ddSt(11f, FontWeight.ExtraBold, tokens.accentLookalike),
        )
    }
}

@Composable
private fun SearchErrorState(
    tokens: DdTokens,
    arabic: Boolean,
    message: String,
    onRetry: () -> Unit,
) {
    var showReport by remember { mutableStateOf(false) }
    val reportContext = LocalContext.current
    LaunchedEffect(message) {
        ErrorReporter.currentScreen = "search"
        // The report carries what actually failed. It used to carry empty strings, so every one of
        // these read "auto-error" with no detail and the reason was lost (27 Dec 2026).
        ErrorReporter.enqueue(reportContext, "search", "", message.ifBlank { "search failed" }, "auto-error")
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PdHonestStateCard(
            title = if (arabic) "تعذر جلب البيانات" else "Unable to load catalog",
            // What actually went wrong, not a standing sentence about the database. The hardcoded
            // line said "the database connection failed" for any failure at all, including a network
            // one and a catalogue that was not open yet, which is what made a missing trigram table
            // read as a broken database (owner's device, 27 Dec 2026).
            message = message.ifBlank { dbFailureMessage(arabic) },
            arabic = arabic,
            actionLabel = if (arabic) "إعادة المحاولة" else "Retry",
            onAction = onRetry,
            isWarning = true,
        )
        Box(
            Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable { showReport = true }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                if (arabic) "الإبلاغ عن الخطأ" else "Report error",
                style = ddSt(13f, FontWeight.SemiBold, tokens.brand),
            )
        }
    }
    if (showReport) {
        ReportErrorDialog(
            arabic = arabic,
            screen = "search",
            error = message,
            onDismiss = { showReport = false },
        )
    }
}

@Composable
private fun SearchEmptyAndRecents(
    tokens: DdTokens,
    arabic: Boolean,
    query: String,
    selectedCategory: String?,
    selectedFilter: String,
    hasUnfilteredHits: Boolean,
    recents: List<SearchHit>?,
    queries: List<String>,
    onResetFilter: () -> Unit,
    onPickQuery: (String) -> Unit,
    onOpenHit: (SearchHit) -> Unit,
    onClearRecents: () -> Unit,
    indexBroken: Boolean = false,
    onRedownloadIndex: () -> Unit = {},
) {
    val blankState = query.isBlank() && selectedCategory == null && selectedFilter == "all"

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PdHonestStateCard(
            title = when {
                indexBroken -> if (arabic) "تعذّر قراءة فهرس البحث" else "The search index could not be read"
                query.trim().isNotEmpty() -> if (arabic) "لا توجد نتائج" else "No results found"
                else -> if (arabic) "ابدأ البحث في الأدوية" else "Search the official catalog"
            },
            message = when {
                indexBroken -> if (arabic) {
                    "ملف البحث موجود على الجهاز لكنه لا يُقرأ، فالبحث لا يستطيع أن يجيب. إعادة تنزيله تصلحه، وهي لا تمسّ بياناتك ولا صورك."
                } else {
                    "The search file is on this phone but cannot be read, so search has nothing to answer from. Downloading it again repairs it, and it does not touch your data or your photos."
                }
                query.trim().isNotEmpty() -> {
                if (selectedFilter != "all") {
                    if (arabic) "لا توجد نتائج بهذا الشكل الدوائي. جرّب اختيار «كل الأشكال»."
                    else "No matches for this dosage form. Try selecting \"All forms\"."
                } else if (arabic) {
                    "لم نجد أي دواء بهذا الاسم. جرّب كتابة مختلفة أو اسم المادة الفعالة."
                } else {
                    "No medicine matched your search. Try another spelling or the active substance."
                }
                }
                else -> {
                    if (arabic) "اكتب الاسم التجاري أو المادة الفعالة للبحث الفوري بدون إنترنت."
                    else "Type a trade name or active ingredient for instant offline search."
                }
            },
            arabic = arabic,
            actionLabel = when {
                indexBroken -> if (arabic) "إعادة تنزيل" else "Re-download"
                selectedFilter != "all" && hasUnfilteredHits -> if (arabic) "عرض كل الأشكال" else "Show all forms"
                else -> null
            },
            onAction = when {
                indexBroken -> onRedownloadIndex
                selectedFilter != "all" && hasUnfilteredHits -> onResetFilter
                else -> null
            },
            icon = PdIcons.Search,
            showIcon = true,
        )

        if (blankState && (!recents.isNullOrEmpty() || queries.isNotEmpty())) {
            if (arabic && !recents.isNullOrEmpty()) {
                LaunchedEffect(recents.map { it.id }) {
                    withContext(Dispatchers.IO) {
                        recents.filter {
                            it.nameAr.isNullOrBlank() && it.entityType == EntityType.MARKET_ITEM
                        }.forEach { h ->
                            val n = if (h.productId != null) {
                                LocalDetail.nameForProduct(h.productId)?.second
                            } else {
                                LocalDetail.nameForLegacyRow(h.entityId)?.second
                            }
                            if (!n.isNullOrBlank()) Recents.setArabicName(h.id, n)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (arabic) "عمليات البحث الأخيرة" else "RECENT SEARCHES",
                        style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (arabic) "مسح" else "Clear",
                        style = ddSt(11f, FontWeight.Bold, tokens.brand),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearRecents)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))

                if (queries.isNotEmpty()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        queries.distinct().forEach { q ->
                            val shownQ = if (arabic && !hasArabicLetters(q)) ltrRun(q) else q
                            Text(
                                text = shownQ,
                                style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.card)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(999.dp))
                                    .clickable { onPickQuery(q) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                recents.orEmpty()
                    .filter { it.entityType == EntityType.MARKET_ITEM }
                    .forEach { hit ->
                        val catLabel = CategoryLabels.categoryLabelAr(hit.subtitle)
                        val enLabel = CategoryLabels.categoryLabelEn(hit.subtitle)
                        val arabicHit = arabic && !hit.nameAr.isNullOrBlank()
                        val rawHitName = if (arabicHit) hit.nameAr!! else hit.name
                        val shownHitName = when {
                            !arabic -> rawHitName
                            !hasArabicLetters(rawHitName) -> ltrRun(rawHitName)
                            else -> isolateNumbers(rawHitName)
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenHit(hit) }
                                .padding(horizontal = 6.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PdIcon(PdIcons.Search, null, tokens.textSecondary, size = 14.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = shownHitName,
                                style = ddSt(13f, FontWeight.SemiBold, tokens.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            val shownCat = if (arabic) catLabel else enLabel.ifBlank { hit.subtitle }
                            if (shownCat.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = shownCat,
                                    style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
