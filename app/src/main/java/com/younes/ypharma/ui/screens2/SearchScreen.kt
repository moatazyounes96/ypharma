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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import com.younes.ypharma.Perf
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
import com.younes.ypharma.data.CatalogueAutoUpdate
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.NameIndex
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.UserTierManager
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

// Test hook: how many searches reached the fetch path, i.e. got past the "same key" guard. The
// retention test asserts this number does not move when the screen is entered again with its old
// answer, which is the whole point of the retention: no second call, not merely the same picture.
internal var SearchFetchCount = 0

/**
 * The last answer the search screen painted, kept outside the screen so a trip into a drug page does
 * not throw it away and re-run the query on the way back.
 *
 * It is held by the navigation host (one instance for the search destination), not by the screen:
 * the screen leaves composition while a drug page is open, so a plain remember takes the rows with
 * it. A test can hand one in directly, so rendering the screen needs no ViewModelStoreOwner.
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
    val theme = LocalAppTheme.current
    var isArabicView by remember(arabic) { mutableStateOf(arabic) }
    // The query, the filter and the category survive a trip into a drug page and back.
    // With plain remember, coming back from a detail reset the screen to "All", so the
    // category list he was browsing (and its recent-first order) was thrown away every time.
    var text by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(initialCategory) }

    // Coming back from a drug page used to re-run the query and repaint from a spinner, because the
    // rows lived in a plain remember and went with the composition (main, S-04). The retained answer
    // is used only when it answers the question the screen is showing right now, and its key is
    // restored with it, so the LaunchedEffect below asks doSearch for exactly the query it already
    // answered and the guard hands back what is on screen instead of calling the network.
    val restore = retention?.takeIf { it.key == Triple(text.trim(), selectedCategory, selectedFilter) }
    var searchState by remember {
        mutableStateOf<Resource<List<SearchIdxRow>>>(restore?.let { Resource.Success(it.rows) } ?: Resource.Success(emptyList()))
    }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var quotaExceeded by remember { mutableStateOf(false) }

    val dbCtx = LocalContext.current
    val staticGeneration = DbRun.staticGeneration
    val databaseReady = remember(dbCtx, staticGeneration) {
        com.younes.ypharma.data.DeviceDb.hasDatabase(dbCtx)
    }
    val installingStatic = DbRun.stage == DbStage.Downloading && !databaseReady

    var lastKey by remember { mutableStateOf(restore?.key) }
    var searchGen by remember { mutableStateOf(0) }
    var lastDatabaseGeneration by remember { mutableStateOf(staticGeneration) }

    // One place paints the result state, so the retained copy cannot drift from what is on screen.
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
            // Owner decision 2026-12-11: under three characters nothing goes to the server at all,
            // with or without a department chip; up to two characters the on-device name list answers.
            // Measured through the app's own API: one character costs 8.07 s on drugs and 4.00 s on
            // cosmetics, two characters 0.63-1.25 s per department.
            if (q.length < 3) {
                paint(Resource.Success(emptyList()))
                return@launch
            }

            // 1061 (owner decision): a search only counts when the user opens a drug
            // details page (see DetailScreen). Typing and running searches are free.
            paint(Resource.Loading)
            // The catalogue is the new api schema now: api.search answers by product_id, and its own
            // ranking covers exact names, prefixes, a trigram fuzzy tier and same-brand variants, so
            // the phone's old name index is no longer consulted here.
            // Paint each department as it answers instead of waiting for the slowest one (owner
            // decision 2026-12-11). The generation check keeps a stale fan-out from painting over a
            // newer query, and the Main dispatch is what makes the state write a UI-thread write.
            if (!databaseReady) {
                paint(Resource.Success(emptyList()))
                return@launch
            }
            val res = loadCatalogResults(q, selectedCategory, localContext = dbCtx) { partial ->
                withContext(Dispatchers.Main) { if (gen == searchGen) paint(Resource.Success(partial)) }
            }
            if (gen == searchGen) paint(res)
        }
    }

    LaunchedEffect(text.trim(), selectedCategory, selectedFilter, staticGeneration) {
        if (text.trim().isNotEmpty() || selectedCategory != null) {
            delay(280)
            doSearch()
        } else {
            searchJob?.cancel()
            searchGen++
            lastKey = null
            retention?.key = null
            paint(Resource.Success(emptyList()))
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

            // The catalogue database, arriving in the background. It sits between the field and the
            // suggestions so it can never cover a result, and every keystroke keeps answering from
            // the files already on the phone until the rest are ready (14 Dec: search must never
            // wait on a download). The handle itself is remembered at the top of the screen, because
            // the empty state further down needs it too.
            if (DbRun.stage != DbStage.Idle) {
                Spacer(Modifier.height(8.dp))
                DbSearchProgress(isArabicView, onOpenUpdates)
            } else {
                // A newer data file is waiting and nothing is transferring. The check that found it
                // ran on its own at launch; this bar is where the download gets its yes (16 Dec:
                // "لا خليه ينزل بعد موافقه المستخدم"). It sits exactly where the transfer bar sits, so
                // it can never cover a result, and dismissing it is not a modal.
                val offer = CatalogueAutoUpdate.offer
                if (offer != null) {
                    Spacer(Modifier.height(8.dp))
                    DbOfferBar(
                        offer = offer,
                        arabic = isArabicView,
                        onDownload = {
                            CatalogueAutoUpdate.clearOffer()
                            DbRun.start(dbCtx.applicationContext, offer.pending.map { it.part })
                        },
                        onLater = { CatalogueAutoUpdate.decline(dbCtx.applicationContext) },
                    )
                }
            }

            // Instant suggestions from the encrypted on-device name list
            // Ask for more names than we show, then keep one row per name: the index holds a row per strength
            // and pack, so "Augmentin" used to appear six times with nothing to tell the rows apart.
            //
            // The scan is off the main thread (2026-12-11). ranked() walks all 83,323 entries, and it used to
            // run inside remember, which means during composition on the UI thread on every keystroke:
            // measured 19-47 ms per scan on a desktop JIT, so a phone pays a multiple of that while typing.
            // The previous answer stays on screen until the new one lands, so the panel does not flicker.
            var suggestions by remember { mutableStateOf<List<NameIndex.Hit>>(emptyList()) }
            LaunchedEffect(text, isArabicView, picked, editing) {
                if (!editing || text.isBlank() || text == picked) { suggestions = emptyList(); return@LaunchedEffect }
                val onePerName: (List<NameIndex.Hit>) -> List<NameIndex.Hit> = { hits ->
                    hits.distinctBy {
                        if (isArabicView) (it.entry.ar ?: it.entry.en).trim().lowercase()
                        else it.entry.en.trim().lowercase()
                    }.take(6)
                }
                val preview = SuggestionPreviewOverride
                if (preview != null) { suggestions = onePerName(preview); return@LaunchedEffect }
                delay(60)   // coalesce a fast typist's keystrokes into one scan
                suggestions = onePerName(withContext(Dispatchers.Default) { NameIndex.ranked(text, 24) })
            }
            // The panel shows while the query is being edited and is gone the moment editing ends
            // (S-04): a department chip tap, a result tap or leaving the screen all close it.
            if (editing && suggestions.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                val panelCap = (maxHeight * 0.42f).coerceIn(96.dp, 240.dp)
                Column(
                    Modifier.fillMaxWidth().heightIn(max = panelCap).clip(RoundedCornerShape(YpRadius.Input)).testTag("search-suggest-panel").background(if (theme.isDark) theme.bgCard else Color.White).verticalScroll(rememberScrollState())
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
                            .background(if (allSelected) theme.accent else (if (theme.isDark) Color(0xFF1C1C1C) else Color(0xFF2D3F70)))
                            .clickable { focusMgr.clearFocus(); selectedCategory = null; doSearch() }
                            .padding(horizontal = YpSpace.S12, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabicView) "الكل" else "All",
                            style = if (isArabicView) YpType.Caption.ar().copy(color = if (allSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else Color(0xFFE2E8F0), fontWeight = FontWeight.Bold)
                            else YpType.Caption.copy(color = if (allSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else Color(0xFFE2E8F0), fontWeight = FontWeight.Bold)
                        )
                    }
                }

                items(catList) { cat ->
                    val (catId, arLabel, enLabel, icon) = cat
                    val isSelected = selectedCategory == catId
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(YpRadius.Pill))
                            .background(if (isSelected) theme.accent else (if (theme.isDark) Color(0xFF1C1C1C) else Color(0xFF2D3F70)))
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
                                tint = if (isSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else Color(0xFFCFEBDC),
                                size = 14.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isArabicView) arLabel else enLabel,
                                style = if (isArabicView) YpType.Caption.ar().copy(
                                    color = if (isSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Bold
                                ) else YpType.Caption.copy(
                                    color = if (isSelected) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else Color(0xFFE2E8F0),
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
            } else if (installingStatic && SearchPreviewOverride == null) {
                // The progress bar above owns this state; do not offer another download.
                Spacer(Modifier.height(YpSpace.S8))
            } else if (!databaseReady && SearchPreviewOverride == null) {
                // No database on the phone is not a connection failure. This branch comes before the
                // error state on purpose: with the seed gone from the APK, a fresh install that
                // searches has nothing local to read, and the request it used to fall back on now
                // fails - which would tell the user to check their connection when the truth is that
                // the 20.4 MiB file was never downloaded. The frame for this state is db-search-nodb.
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = YpSpace.S8),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    YpHonestStateCard(
                        title = if (isArabicView) "قاعدة البيانات غير موجودة على الهاتف" else "The database is not on the phone yet",
                        message = if (isArabicView) "تُنزَّل مرة واحدة من صفحة التحديثات، ثم يعمل البحث بدون إنترنت."
                        else "It downloads once from the updates page, then search works without internet.",
                        arabic = isArabicView,
                        // The action navigates; the download is started from the updates page's
                        // database card, which is the one place that shows the three files, their
                        // versions and their dates (owner, 14 Dec). The bar here still shows the
                        // progress while it runs.
                        actionLabel = if (isArabicView) "فتح صفحة التحديثات" else "Open the updates page",
                        onAction = onOpenUpdates,
                        icon = YpIcons.Refresh,
                        // No circle above the title: this card shares the screen with the keyboard,
                        // and the frame showed the button cut off under it (en-03-search-results).
                        showIcon = false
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
                                // Nothing on the phone yet is not "no results". The seed that used to
                                // ship inside the APK is gone, so a fresh install has no catalogue at
                                // all until the static file arrives, and a screen that answers "no
                                // medicine matched" would be telling the user their search was wrong
                                // when the truth is the data is not here yet. The card says that, and
                                // carries the download itself.
                                val noDb = !databaseReady && SearchPreviewOverride == null
                                YpHonestStateCard(
                                    title = if (noDb) (if (isArabicView) "قاعدة البيانات غير موجودة على الهاتف" else "The database is not on the phone yet")
                                        else if (text.trim().length >= 3) (if (isArabicView) "لا توجد نتائج" else "No results found")
                                        else if (text.trim().length in 1..2) (if (isArabicView) "اكتب 3 أحرف على الأقل" else "Type at least 3 letters")
                                        else (if (isArabicView) "ابدأ البحث في الأدوية" else "Search the official catalog"),
                                    message = if (noDb) (if (isArabicView) "تُنزَّل مرة واحدة من صفحة التحديثات، ثم يعمل البحث بدون إنترنت." else "It downloads once from the updates page, then search works without internet.")
                                        else if (text.trim().length >= 3) (if (isArabicView) "لم نجد أي دواء بهذا الاسم. جرّب كتابة مختلفة أو اسم المادة الفعالة." else "No medicine matched your search. Try another spelling or the active substance.")
                                        else if (text.trim().length in 1..2) (if (isArabicView) "البحث يبدأ من 3 أحرف." else "Search starts from 3 letters.")
                                        else if (isArabicView) "اكتب اسم الدواء أو استعرض الأدوية المتاحة."
                                    else "Type medicine name or active substance above to browse registered drugs.",
                                    arabic = isArabicView,
                                    actionLabel = if (noDb) (if (isArabicView) "فتح صفحة التحديثات" else "Open the updates page") else null,
                                    onAction = if (noDb) onOpenUpdates else null,
                                    icon = if (noDb) YpIcons.Refresh else YpIcons.Search,
                                    showIcon = !noDb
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
                                                    com.younes.ypharma.data.LocalDetail.nameForProduct(h.productId)?.second
                                                } else {
                                                    com.younes.ypharma.data.LocalDetail.nameForLegacyRow(h.entityId)?.second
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
                                itemsIndexed(hits, key = { i, h -> "${h.productId ?: h.rowNo}-$i" }) { idx, item ->
                                    CatalogResultCard(
                                        item, isArabicView,
                                        showCategory = idx == 0 || hits[idx - 1].category != item.category,
                                        first = idx == 0,
                                        modifier = if (idx == 0) Modifier.drawWithContent {
                                            drawContent(); Perf.end("suggestion-to-results")
                                        } else Modifier,
                                    ) { Perf.begin("result-to-detail"); openCatalogResult(item, text, onOpenDetail) }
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
