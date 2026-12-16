package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ErrorReporter
import com.younes.ypharma.Perf
import com.younes.ypharma.ReportErrorDialog
import com.younes.ypharma.data.CatalogueAutoUpdate
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.dbFailureMessage
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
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
    recents: List<com.younes.ypharma.SearchHit>? = null,
    queries: List<String> = emptyList(),
    onOpenHit: (com.younes.ypharma.SearchHit) -> Unit = {},
    onClearRecents: () -> Unit = {},
    retention: SearchRetention? = null
) {
    val scope = rememberCoroutineScope()
    val tokens = ddTokens()
    val focusMgr = LocalFocusManager.current
    var isArabicView by remember(arabic) { mutableStateOf(arabic) }
    var text by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    var sortMode by rememberSaveable { mutableStateOf(CatalogSortMode.MATCH) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(initialCategory) }

    val restore = retention?.takeIf { it.key == Triple(text.trim(), selectedCategory, selectedFilter) }
    var searchState by remember {
        mutableStateOf<Resource<List<SearchIdxRow>>>(
            restore?.let { Resource.Success(it.rows) } ?: Resource.Success(emptyList())
        )
    }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var quotaExceeded by remember { mutableStateOf(false) }

    val dbCtx = LocalContext.current
    val staticGeneration = DbRun.staticGeneration
    val anyGeneration = DbRun.anyGeneration
    val databaseReady = remember(dbCtx, staticGeneration, anyGeneration) {
        com.younes.ypharma.data.DeviceDb.hasDatabase(dbCtx, com.younes.ypharma.data.DeviceDb.Part.Static)
    }
    val changingMissing = remember(dbCtx, staticGeneration, anyGeneration) {
        databaseReady && !com.younes.ypharma.data.DeviceDb.hasDatabase(dbCtx, com.younes.ypharma.data.DeviceDb.Part.Changing)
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
        searchJob = scope.launch {
            SearchPreviewOverride?.let { paint(Resource.Success(it)); return@launch }
            val q = text.trim()
            if (q.isEmpty()) {
                paint(Resource.Success(emptyList()))
                return@launch
            }
            if (!databaseReady) {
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
        LocalDetailFont provides if (ar) YpFont.Cairo else YpFont.Quicksand,
    ) {
        DdCanvas(tokens) {
            // ===== CURVED HEADER (28dp radius, mockup spec) =====
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag("search-header")
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(tokens.header)
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
            ) {
                HeaderStatusBarColor(tokens.header, tokens.headerTop)

                // Top Row: Back / Wordmark / EN-ع
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(56.dp), contentAlignment = Alignment.CenterStart) {
                        HomeHeaderButton(
                            tokens = tokens,
                            icon = YpIcons.ArrowBack,
                            contentDescription = if (ar) "رجوع" else "Back",
                            onClick = onBack,
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        HomeWordmark(tokens, ar)
                    }
                    Box(Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                        HomeHeaderButton(
                            tokens = tokens,
                            label = if (ar) "EN" else "ع",
                            contentDescription = if (ar) "English" else "العربية",
                            onClick = {
                                isArabicView = !isArabicView
                                AppSettings.updateLanguage(
                                    if (isArabicView) com.younes.ypharma.AppLanguage.ARABIC
                                    else com.younes.ypharma.AppLanguage.ENGLISH
                                )
                            },
                        )
                    }
                }

                // Prompt + Sections Dropdown Row
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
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
                        selectedCategory = selectedCategory,
                        arabic = ar,
                        tokens = tokens,
                        onSelect = { next ->
                            focusMgr.clearFocus()
                            selectedCategory = next
                            doSearch()
                        },
                    )
                }

                // Search Pill (44dp height, 16dp radius)
                val pillShape = RoundedCornerShape(16.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .height(44.dp)
                        .clip(pillShape)
                        .background(tokens.searchField)
                        .border(1.dp, tokens.searchFieldBorder, pillShape)
                        .padding(horizontal = 12.dp)
                        .testTag("search-input-pill"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YpIcon(YpIcons.Search, contentDescription = null, tint = tokens.brand, size = 17.dp)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (text.isEmpty()) {
                            Text(
                                text = if (ar) "الاسم التجاري، المادة الفعالة أو الاسم العربي..."
                                else "Trade name, active substance or Arabic name...",
                                style = ddSt(13f, FontWeight.SemiBold, tokens.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            textStyle = ddSt(14f, FontWeight.Bold, tokens.textPrimary),
                            cursorBrush = SolidColor(tokens.brand),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusMgr.clearFocus(); doSearch() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { }
                                .testTag("search-input-field"),
                        )
                    }
                    if (text.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clickable {
                                    text = ""
                                    selectedFilter = "all"
                                }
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
                                YpIcon(
                                    YpIcons.Close,
                                    contentDescription = if (ar) "مسح" else "Clear",
                                    tint = tokens.textSecondary,
                                    size = 11.dp,
                                )
                            }
                        }
                    }
                }

                // Background catalogue download / update offer strip
                if (DbRun.stage != DbStage.Idle) {
                    Spacer(Modifier.height(8.dp))
                    DbSearchProgress(ar, onOpenUpdates)
                } else {
                    val offer = CatalogueAutoUpdate.offer
                    if (offer != null) {
                        Spacer(Modifier.height(8.dp))
                        DbOfferBar(
                            offer = offer,
                            arabic = ar,
                            onDownload = {
                                CatalogueAutoUpdate.clearOffer()
                                DbRun.start(dbCtx.applicationContext, offer.pending.map { it.part })
                            },
                            onLater = { CatalogueAutoUpdate.decline(dbCtx.applicationContext) },
                        )
                    }
                }
            }

            if (changingMissing && SearchPreviewOverride == null && DbRun.stage == DbStage.Idle) {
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
                        text = if (ar) "قاعدة التفاعلات والجرعات ناقصة. اضغط لتحميلها."
                        else "Interactions & doses database is missing. Tap to download.",
                        style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (ar) "تحميل" else "Download",
                        style = ddSt(11f, FontWeight.ExtraBold, tokens.accentLookalike),
                    )
                }
            }

            // ===== SINGLE FILTER STRIP: Dosage Forms + Sort =====
            SearchFilterStrip(
                tokens = tokens,
                arabic = ar,
                selectedDosageForm = selectedFilter,
                onSelectDosageForm = { selectedFilter = it },
                sortMode = sortMode,
                onCycleSort = { sortMode = sortMode.next() },
            )

            // ===== RESULTS BODY =====
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .imePadding(),
            ) {
                if (quotaExceeded) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(top = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        YpHonestStateCard(
                            title = if (ar) "نفد رصيد الاستعلامات اليومي" else "Daily Search Limit Reached",
                            message = if (ar) "لقد استنفدت ${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit} استعلاماً المخصصة لحسابك اليوم. يتجدد الرصيد غداً."
                            else "You have reached your ${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit} free searches today. Quota resets tomorrow.",
                            arabic = ar,
                            actionLabel = if (ar) "الإعدادات" else "Settings",
                            onAction = { onSelectTab("more") },
                            isWarning = true,
                        )
                    }
                } else if (installingStatic && SearchPreviewOverride == null) {
                    Spacer(Modifier.height(8.dp))
                } else if (!databaseReady && SearchPreviewOverride == null) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        YpHonestStateCard(
                            title = if (ar) "قاعدة البيانات غير موجودة على الهاتف" else "The database is not on the phone yet",
                            message = if (ar) "تُنزَّل مرة واحدة من صفحة التحديثات، ثم يعمل البحث بدون إنترنت."
                            else "It downloads once from the updates page, then search works without internet.",
                            arabic = ar,
                            actionLabel = if (ar) "فتح صفحة التحديثات" else "Open the updates page",
                            onAction = onOpenUpdates,
                            icon = YpIcons.Refresh,
                            showIcon = false,
                        )
                    }
                } else {
                    when (val state = searchState) {
                        is Resource.Loading -> {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(4) { YpSearchItemSkeleton() }
                            }
                        }

                        is Resource.Error -> {
                            var showReport by remember { mutableStateOf(false) }
                            val reportContext = LocalContext.current
                            LaunchedEffect(state.message) {
                                ErrorReporter.currentScreen = "search"
                                ErrorReporter.enqueue(reportContext, "search", "", "", "auto-error")
                            }
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                YpHonestStateCard(
                                    title = if (ar) "تعذر جلب البيانات" else "Unable to load catalog",
                                    message = dbFailureMessage(ar),
                                    arabic = ar,
                                    actionLabel = if (ar) "إعادة المحاولة" else "Retry",
                                    onAction = { doSearch() },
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
                                        if (ar) "الإبلاغ عن الخطأ" else "Report error",
                                        style = ddSt(13f, FontWeight.SemiBold, tokens.brand),
                                    )
                                }
                            }
                            if (showReport) {
                                ReportErrorDialog(
                                    arabic = ar,
                                    screen = "search",
                                    error = state.message,
                                    onDismiss = { showReport = false },
                                )
                            }
                        }

                        is Resource.Success -> {
                            val recentByPid = HashMap<String, Int>()
                            val recentByRow = HashMap<Long, Int>()
                            com.younes.ypharma.Recents.recents
                                .filter { it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }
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
                            val filtered = applyDosageAndSort(baseHits, selectedFilter, sortMode)

                            if (filtered.isEmpty()) {
                                val blankState = text.isBlank() && selectedCategory == null && selectedFilter == "all"
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(top = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    YpHonestStateCard(
                                        title = if (text.trim().isNotEmpty()) {
                                            if (ar) "لا توجد نتائج" else "No results found"
                                        } else {
                                            if (ar) "ابدأ البحث في الأدوية" else "Search the official catalog"
                                        },
                                        message = if (text.trim().isNotEmpty()) {
                                            if (selectedFilter != "all") {
                                                if (ar) "لا توجد نتائج بهذا الشكل الدوائي. جرّب اختيار «كل الأشكال»."
                                                else "No matches for this dosage form. Try selecting \"All forms\"."
                                            } else if (ar) {
                                                "لم نجد أي دواء بهذا الاسم. جرّب كتابة مختلفة أو اسم المادة الفعالة."
                                            } else {
                                                "No medicine matched your search. Try another spelling or the active substance."
                                            }
                                        } else {
                                            if (ar) "اكتب الاسم التجاري أو المادة الفعالة للبحث الفوري بدون إنترنت."
                                            else "Type a trade name or active ingredient for instant offline search."
                                        },
                                        arabic = ar,
                                        actionLabel = if (selectedFilter != "all" && baseHits.isNotEmpty()) {
                                            if (ar) "عرض كل الأشكال" else "Show all forms"
                                        } else null,
                                        onAction = if (selectedFilter != "all" && baseHits.isNotEmpty()) {
                                            { selectedFilter = "all" }
                                        } else null,
                                        icon = YpIcons.Search,
                                        showIcon = true,
                                    )

                                    if (blankState && (!recents.isNullOrEmpty() || queries.isNotEmpty())) {
                                        if (ar && !recents.isNullOrEmpty()) {
                                            LaunchedEffect(recents.map { it.id }) {
                                                withContext(Dispatchers.IO) {
                                                    recents.filter {
                                                        it.nameAr.isNullOrBlank() && it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM
                                                    }.forEach { h ->
                                                        val n = if (h.productId != null) {
                                                            com.younes.ypharma.data.LocalDetail.nameForProduct(h.productId)?.second
                                                        } else {
                                                            com.younes.ypharma.data.LocalDetail.nameForLegacyRow(h.entityId)?.second
                                                        }
                                                        if (!n.isNullOrBlank()) com.younes.ypharma.Recents.setArabicName(h.id, n)
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(18.dp))
                                        Column(Modifier.fillMaxWidth()) {
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = if (ar) "عمليات البحث الأخيرة" else "RECENT SEARCHES",
                                                    style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = if (ar) "مسح" else "Clear",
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
                                                        Text(
                                                            text = q,
                                                            style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(tokens.card)
                                                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(999.dp))
                                                                .clickable { text = q }
                                                                .padding(horizontal = 14.dp, vertical = 7.dp),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(8.dp))
                                            }
                                            recents.orEmpty()
                                                .filter { it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }
                                                .forEach { hit ->
                                                    val catLabel = com.younes.ypharma.CategoryLabels.categoryLabelAr(hit.subtitle)
                                                    val enLabel = com.younes.ypharma.CategoryLabels.categoryLabelEn(hit.subtitle)
                                                    val arabicHit = ar && !hit.nameAr.isNullOrBlank()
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
                                                        val shownCat = if (ar) catLabel else enLabel.ifBlank { hit.subtitle }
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
                            } else {
                                val exactRows = remember(filtered, sortMode) {
                                    if (sortMode == CatalogSortMode.MATCH) filtered.filter { !it.nearMatch } else emptyList()
                                }
                                val nearRows = remember(filtered, sortMode) {
                                    if (sortMode == CatalogSortMode.MATCH) filtered.filter { it.nearMatch } else emptyList()
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().testTag("search-results-list"),
                                    contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (sortMode == CatalogSortMode.MATCH) {
                                        if (exactRows.isNotEmpty()) {
                                            item(key = "hdr-exact") {
                                                SearchGroupHeader(
                                                    label = if (ar) "مطابقة تامة" else "Exact matches",
                                                    count = exactRows.size,
                                                    dotColor = sectionDotColor(selectedCategory ?: "drugs"),
                                                    tokens = tokens,
                                                )
                                            }
                                            itemsIndexed(
                                                exactRows,
                                                key = { idx, r -> "exact-${r.productId ?: r.rowNo}-$idx" },
                                            ) { idx, row ->
                                                CatalogResultCard(
                                                    item = row,
                                                    isArabicView = ar,
                                                    showCategory = false,
                                                    first = idx == 0,
                                                    modifier = if (idx == 0) Modifier.drawWithContent {
                                                        drawContent()
                                                        Perf.end("type-to-first-row")
                                                        Perf.end("suggestion-to-results")
                                                        Perf.end("results-to-row")
                                                    } else Modifier,
                                                    onClick = {
                                                        focusMgr.clearFocus()
                                                        openCatalogResult(row, text.trim(), onOpenDetail)
                                                    },
                                                )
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
                                            itemsIndexed(
                                                nearRows,
                                                key = { idx, r -> "near-${r.productId ?: r.rowNo}-$idx" },
                                            ) { idx, row ->
                                                CatalogResultCard(
                                                    item = row,
                                                    isArabicView = ar,
                                                    showCategory = false,
                                                    first = exactRows.isEmpty() && idx == 0,
                                                    onClick = {
                                                        focusMgr.clearFocus()
                                                        openCatalogResult(row, text.trim(), onOpenDetail)
                                                    },
                                                )
                                            }
                                        }
                                    } else {
                                        item(key = "hdr-sorted") {
                                            SearchGroupHeader(
                                                label = sortMode.label(ar),
                                                count = filtered.size,
                                                dotColor = sectionDotColor(selectedCategory),
                                                tokens = tokens,
                                            )
                                        }
                                        itemsIndexed(
                                            filtered,
                                            key = { idx, r -> "sorted-${r.productId ?: r.rowNo}-$idx" },
                                        ) { idx, row ->
                                            CatalogResultCard(
                                                item = row,
                                                isArabicView = ar,
                                                showCategory = false,
                                                first = idx == 0,
                                                onClick = {
                                                    focusMgr.clearFocus()
                                                    openCatalogResult(row, text.trim(), onOpenDetail)
                                                },
                                            )
                                        }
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
