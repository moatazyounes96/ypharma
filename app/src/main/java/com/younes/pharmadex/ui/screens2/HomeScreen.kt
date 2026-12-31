package com.younes.pharmadex.ui.screens2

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import com.younes.pharmadex.Perf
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
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.HomeSlideDebug
import com.younes.pharmadex.SearchHit
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.NameIndex
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.dbFailureMessage
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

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
internal fun homeSuggestions(term: String, ar: Boolean, ctx: android.content.Context? = null): List<String> {
    Perf.begin("suggest-rank")
    // The suggestions come from the search index pack, through the same search the result list uses.
    // They used to come from NameIndex, which only answered once the whole catalogue had been read
    // into memory - and that read was removed because it held the database and stopped every search
    // (23 Dec 2026). One indexed query on a 70 MB pack costs milliseconds and needs nothing in
    // memory, so the row keeps working and the app no longer has to carry a copy of the catalogue.
    val rows = if (ctx == null) emptyList() else runCatching {
        com.younes.pharmadex.data.OfflineBundle.searchFromDb(ctx.applicationContext, term.trim(), null, 24)
    }.getOrNull().orEmpty()
    val out = rows.map { if (ar) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(6)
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
    /**
     * A therapeutic class was tapped: (ingredient seed, Arabic name, English name). The host opens
     * the class page, which lists the whole group (24 Dec 2026).
     */
    onOpenClass: (String, String, String) -> Unit = { _, _, _ -> },
    /** A company was tapped: (company key, English name, logo name). */
    onOpenCompany: (String, String, String) -> Unit = { _, _, _ -> },
    /** The companies list behind "View all" in the companies section. */
    onOpenCompanies: () -> Unit = {},
    /** Only for the visual fixtures: a field that already carries text. */
    initialQuery: String = "",
) {
    val ar = arabic
    val dbCtx = androidx.compose.ui.platform.LocalContext.current
    val staticGeneration = DbRun.staticGeneration
    val anyGeneration = DbRun.anyGeneration
    val missingCoreDb = remember(dbCtx, staticGeneration, anyGeneration) {
        if (robolectricRuntime || SearchPreviewOverride != null) emptyList()
        else com.younes.pharmadex.data.DeviceDb.Part.values().filter {
            !it.optional && !com.younes.pharmadex.data.DeviceDb.hasDatabase(dbCtx, it)
        }
    }
    val tokens = ddTokens()
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var panelOpen by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var dosageFilter by rememberSaveable { mutableStateOf("all") }
    // The order and the filters of the section's results, in one state: availability first by
    // default (his decision, 24 Dec 2026), relevance still available in the sort list.
    var filter by remember { mutableStateOf(CatalogFilterState()) }
    var filterSheet by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current
    var searchFocusSignal by remember { mutableIntStateOf(0) }
    var showTherapeuticDirectory by rememberSaveable { mutableStateOf(false) }
    var directoryGroupId by rememberSaveable { mutableStateOf<String?>(null) }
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
    if (showTherapeuticDirectory) {
        TherapeuticDirectoryScreen(
            arabic = ar,
            tokens = tokens,
            initialGroupId = directoryGroupId,
            onBack = { showTherapeuticDirectory = false },
            onSelectClass = { item ->
                // A class opens its own page, not a name search. The search box matched trade names,
                // so a class the card counted at 449 opened with the 40 products whose name carries
                // the word, and the number and the list disagreed on screen (his defect, 24 Dec 2026).
                showTherapeuticDirectory = false
                onOpenClass(item.searchQuery, item.ar, item.en)
            },
            onSelectTab = { tab ->
                showTherapeuticDirectory = false
                onSelectTab(tab)
            },
        )
        return
    }

    // System back closes what is open on this screen before it can leave the app. The results panel
    // is a state of the home destination, not a route, so without this the system back button
    // finished the activity from a list the user was reading (his defect, 24 Dec 2026: "زرار الباك
    // بيخرج بره التطبيق بدل ما يرجع صفحة لورا").
    androidx.activity.compose.BackHandler(enabled = query.isNotEmpty() || category != null) {
        query = ""
        category = null
        dosageFilter = "all"
        panelOpen = false
        focus.clearFocus()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDetailFont provides if (ar) PdFont.Cairo else PdFont.Quicksand,
    ) {
        Box(Modifier.fillMaxSize()) {
            DdCanvas(tokens) {
                val term = query.trim()
                // One character used to leave the panel closed, so typing "a" showed the tool grid and
                // said nothing about why nothing was searched (frame 16-state-one-char, 14 Dec). The
                // panel opens as soon as there is a character, and the existing "type at least two
                // letters" card explains itself.
                val showResults = term.isNotEmpty() || category != null
                // One debounced block for the search and the suggestions. The old pair ran two timers
                // at once: a keystroke could have a catalogue search in flight while a rank was still
                // queued behind it, and neither cancelled the other. A LaunchedEffect cancels its own
                // previous coroutine when the term changes, so the last keystroke is the only work left
                // running (his 1.0.26 plan, 20 Dec 2026).
                var hits by remember(term, category, refresh, staticGeneration) {
                    mutableStateOf<Resource<List<SearchIdxRow>>>(Resource.Loading)
                }
                var rankedSuggestions by remember { mutableStateOf(emptyList<String>()) }
                val searchScope = androidx.compose.runtime.rememberCoroutineScope()
                var inflightSearch by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                // staticGeneration is in the key on purpose: a pack that finishes installing resets
                // the result holder above, and without this the screen sat on the shimmer with no
                // search in flight and nothing to log (his 1.0.80 trace, 23 Dec 2026).
                LaunchedEffect(term, ar, category, refresh, staticGeneration) {
                    if (HomeSuggestionOverride != null || term.length < 2) rankedSuggestions = emptyList()
                    if (term.isEmpty() || (robolectricRuntime && SearchPreviewOverride == null)) {
                        hits = Resource.Success(emptyList())
                        return@LaunchedEffect
                    }
                    Perf.end("search-dispatch")
                    delay(180)
                    // The wait is the debounce plus whatever the state change costs; the search itself
                    // is timed inside OfflineBundle.search.
                    Perf.end("search-wait")
                    // His report of 22 Dec 2026: after an update the results area sat on the two
                    // shimmer rows for ever - no results, no error. The cause is a search that blocks
                    // inside the database (a pack being installed holds the handle), and a timeout
                    // built on cancellation cannot rescue a call that never reaches a suspension
                    // point: the effect stays suspended and the shimmer never resolves. So the work
                    // runs on its own dispatcher and the UI races it against a plain delay, which
                    // always fires; whatever the database is doing, the screen leaves the loading
                    // state and says what happened.
                    // The query runs in the composition's scope, not inside this effect. A
                    // coroutineScope here cannot return until its child does, so the eight-second
                    // race could never release the screen: the timeout was computed and thrown away
                    // while the effect waited for the query, which is the "begin with no done" in his
                    // trace (work order item 5, 23 Dec 2026). The previous query is cancelled before
                    // a new one starts, so abandoned keystrokes cannot pile up.
                    inflightSearch?.cancel()
                    val rowsFound = run {
                        val work = searchScope.async(Dispatchers.IO) {
                            com.younes.pharmadex.data.PdTrace.note("ui.search", "begin len=${term.length}")
                            val tWork = System.currentTimeMillis()
                            runCatching { loadCatalogResults(term, category, localContext = dbCtx) }.getOrNull()
                                .also { com.younes.pharmadex.data.PdTrace.done("ui.search", tWork, "ok=${it != null}") }
                        }
                        inflightSearch = work
                        withTimeoutOrNull(8_000) { work.await() }
                            ?: run {
                                // The budget ran out but the query is still inside the pack: keep the
                                // shimmer and let the late result land. Painting a failure here is
                                // what put "Database connection failed" on the first search after a
                                // cold start, while the search itself returned its twenty rows a
                                // second later (the run's own trace, 30 Dec 2026).
                                com.younes.pharmadex.data.PdTrace.note("ui.search", "past 8s, the query is still inside the pack; waiting for it")
                                hits = Resource.Loading
                                withTimeoutOrNull(22_000) { work.await() } ?: run {
                                    // Thirty seconds in all, and now the words are the truth: the pack
                                    // is still opening, not "a database connection failure".
                                    com.younes.pharmadex.data.PdTrace.note("ui.search", "gave up at 30s, the query never came back")
                                    Resource.Error(
                                        if (ar) "قاعدة البيانات ما زالت تُفتح، أعد المحاولة بعد لحظة"
                                        else "The catalogue is still opening. Try again in a moment.",
                                        isOffline = true,
                                    )
                                }
                            }
                    }
                    Perf.begin("results-to-row")
                    hits = rowsFound
                    // The suggestions share the same debounce and the same cancelled job, off the
                    // frame thread; the list is the same list the separate effect produced.
                    if (HomeSuggestionOverride == null && term.length >= 2) {
                        rankedSuggestions = withContext(Dispatchers.Default) { homeSuggestions(term, ar, dbCtx) }
                    }
                }
                // The test hook stays synchronous: the screenshot tests set it and expect a frame with
                // the dropdown already drawn.
                val suggestions = HomeSuggestionOverride ?: rankedSuggestions

                // ===== HERO: his Fusion mock's dark card — greeting, count, ECG, pills =====
                // Search mode: entering the field lifts the bar to the top of the page and folds the
                // hero away, so the results sit directly under the bar. Leaving restores the page and
                // keeps whatever he typed until he clears it.
                // Saved, not remembered: coming back from a drug page rebuilt the home from
                // scratch and the hero was drawn fully expanded again, losing the fold the person
                // left (his report, 30 Dec 2026). It survives the same way the typed query does.
                var searchMode by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(panelOpen, query) {
                    if (panelOpen) searchMode = true
                }
                // Read from the disk on a worker thread at launch. The badge states what the phone
                // holds; before this it read a list that only fills when search builds its index, so
                // a cold start with a good pack said "not downloaded" until something bumped the
                // generation, which a load never does (owner's phone, 30 Dec 2026).
                val heroPack by produceState<com.younes.pharmadex.data.PackState?>(null) {
                    value = withContext(Dispatchers.IO) {
                        com.younes.pharmadex.data.PackStates.of(dbCtx, com.younes.pharmadex.data.DeviceDb.Part.Medicines)
                    }
                }
                // No product count is read or drawn on this screen any more (his correction,
                // 31 Dec 2026): the number is gone from home entirely, the line and the watermark
                // both. Nothing here asks the pack for a row count for display.
                val heroName = remember(ar) { com.younes.pharmadex.data.AuthStore.displayName(ar) }
                // The page's own scroll, named so the hero can read it: the card folds as the page
                // moves and comes back as it returns (his ask, 30 Dec 2026).
                val homeScroll = androidx.compose.foundation.rememberScrollState()
                // The fold is a fraction of the card's own height, driven by the scroll itself, not
                // a threshold that flips a boolean: the card shrinks with the finger instead of
                // waiting for 16px and then collapsing in one step (his report, 30 Dec 2026). The
                // typing path has no scroll to follow, so there it springs to closed.
                // The card's own height is the fold's distance and its scale, so it is measured
                // once at rest rather than assumed: a card that grew by a line would otherwise be
                // clipped at the bottom before anyone scrolled.
                var heroFullPx by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                val heroDensity = androidx.compose.ui.platform.LocalDensity.current
                val heroFull = if (heroFullPx > 0f) heroFullPx else with(heroDensity) { 232.dp.toPx() }
                val foldTarget = if (searchMode) 1f
                else (homeScroll.value.toFloat() / heroFull).coerceIn(0f, 1f)
                val fold by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = foldTarget,
                    animationSpec = if (searchMode) {
                        // A spring with no bounce: fast, and it lands without overshooting the page.
                        androidx.compose.animation.core.spring(
                            dampingRatio = 0.9f,
                            stiffness = 700f,
                        )
                    } else {
                        // Following the finger: no tween at all, so the card is never behind the
                        // scroll it is supposed to be tracking.
                        androidx.compose.animation.core.tween(0)
                    },
                    label = "hero-fold",
                )
                // The card is drawn at its full height inside a box that is clipped to the folded
                // height, and it fades as it goes: the height and the content move together, so
                // nothing inside the card snaps when the fold finishes.
                val heroHeight = with(heroDensity) { (heroFull * (1f - fold)).toDp() }
                // The card is fully gone by 70% of the fold. A card that is still half-drawn while
                // the box around it is half its height shows its own clipped rectangle - a dark band
                // that travels with the search card and sits behind it (his report, 31 Dec 2026).
                // Fading it out first, and not drawing it at all past that point, leaves the search
                // card alone on the page, which is what he asked for.
                val heroAlpha = (1f - fold / 0.70f).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clipToBounds(),
                ) {
                    if (heroAlpha > 0.01f) {
                    HomeHeroCard(
                        tokens = tokens,
                        ar = ar,
                        greeting = homeGreeting(heroName, ar),
                        packState = heroPack,
                        onOpenNotifications = { onSelectTab("notifications") },
                        onOpenSaved = onOpenSaved,
                        onCycleLanguage = onCycleLanguage,
                        selectedCategory = category,
                        availableOnly = filter.availability.contains(AVAIL_AVAILABLE),
                        onSelectCategory = { selectCategory(it) },
                        onToggleAvailability = { filter = filter.toggleAvailability(AVAIL_AVAILABLE) },
                        // Measured unbounded so the clip above cuts the card instead of squeezing
                        // its content: the rows inside keep their own height all the way down.
                        modifier = Modifier
                            .wrapContentHeight(unbounded = true)
                            .onSizeChanged { if (fold < 0.02f) heroFullPx = it.height.toFloat() }
                            .graphicsLayer { alpha = heroAlpha },
                    )
                    }
                }
                // The search field sits under the card and 16dp further in than the card's own 18dp.
                // It is a sibling of the scrolling page, not part of it, so in search mode it is
                // pinned: the hero folds away above it and it settles under the status bar, with the
                // results scrolling in the space beneath. The top padding animates with the hero, so
                // the bar rises in one motion instead of snapping up when the fold ends.
                val statusTop = with(androidx.compose.ui.platform.LocalDensity.current) {
                    WindowInsets.statusBars.getTop(this).toDp()
                }
                // The field's resting place is the same fraction: 6dp under the band while the hero
                // is out, the status bar plus 6dp once it is folded, and every point in between.
                val barTopPad = androidx.compose.ui.unit.lerp(6.dp, statusTop + 6.dp, fold)
                Box(
                    Modifier
                        .fillMaxWidth()
                        // The field is the only thing on its line (his word, 31 Dec 2026: "يسيب شريط
                        // البحث بس كانه عايم"). It rides above the page so the slider passes behind
                        // it instead of sitting on a strip of page colour, and nothing is painted
                        // around it: no band, no panel, no container.
                        .zIndex(2f)
                        .padding(start = 34.dp, end = 34.dp, top = barTopPad),
                ) {
                    HomeSearchField(
                        tokens = tokens,
                        ar = ar,
                        query = query,
                        onQueryChange = {
                            query = it; panelOpen = true
                            Perf.begin("type-to-first-row")
                            Perf.begin("search-wait")
                            Perf.begin("search-dispatch")
                        },
                        onSubmit = {
                            panelOpen = false
                            focus.clearFocus()
                        },
                        onClear = {
                            query = ""; dosageFilter = "all"; panelOpen = false; searchMode = false
                            // Belt and braces: the field drops its own focus too, but if anything
                            // held it, the page still unfolds and the keyboard still goes.
                            focus.clearFocus()
                        },
                        focusSignal = searchFocusSignal,
                        onActivate = { searchMode = true },
                        onFocusChange = { focused ->
                            // One flag, set by focus: gained means search mode, lost with nothing
                            // typed means back to the page. The tap callback stays as a second way in.
                            if (focused) searchMode = true
                            else if (query.isEmpty()) searchMode = false
                        },
                        onFilter = { filterSheet = true },
                        // The field always carries its own shape and shadow now: it is the only
                        // thing on its line, and the shadow is what makes it read as floating over
                        // the page rather than pasted onto it (his word, 31 Dec 2026).
                        elevated = true,
                    )
                }
                // Department chips, directly under the search as the mock sets them.
                Spacer(Modifier.height(4.dp))

                // No gap of our own under the band. Moa (12 Dec 2026): the header ends on the last
                // pixel of the grey, and the first row of the page sits flush against it. The 14dp that
                // used to live here was a white strip between the band and the page.
                // A newer pack found when the app opened: a slim line that says so and opens the
                // Updates screen. Nothing is downloaded without a tap (24 Dec 2026).
                val packCtx = androidx.compose.ui.platform.LocalContext.current
                if (com.younes.pharmadex.data.PackUpdateCheck.newerPending(packCtx)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.brand.copy(alpha = 0.10f))
                            .border(1.dp, tokens.brand.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenUpdates)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (ar) "فيه نسخة جديدة من بيانات الأدوية — اضغط للتحديث"
                            else "Newer medicine data is available - tap to update",
                            style = ddSt(11.5f, FontWeight.Bold, tokens.brand),
                            maxLines = 2,
                        )
                    }
                }
                if (missingCoreDb.isNotEmpty() && DbRun.stage == DbStage.Idle) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.accentLookalike.copy(alpha = 0.12f))
                            .border(1.dp, tokens.accentLookalike.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            // The button says Download, so it starts one: the database page picks
                            // this flag up and begins the run instead of opening idle.
                            .clickable(onClick = { DbAutoStart.pending = true; onOpenUpdates() })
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
                    if (term.isEmpty() && category != null) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val secName = if (ar) com.younes.pharmadex.CategoryLabels.categoryLabelAr(category!!)
                                else com.younes.pharmadex.CategoryLabels.categoryLabelEn(category!!)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(sectionDotColor(category)))
                                Text(
                                    text = secName,
                                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = if (ar) "العودة للرئيسية" else "Back to home",
                                style = ddSt(11.5f, FontWeight.Bold, tokens.brand),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        category = null
                                        dosageFilter = "all"
                                        focus.clearFocus()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    // A form chosen in one section means nothing in the next: "Tablets" carried into
                    // Cosmetics hid every cream (addendum, 21 Dec 2026), so the section change clears it.
                    LaunchedEffect(category) { dosageFilter = "all" }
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
                // The dock floats over the content instead of sitting below it (owner, 24 Dec 2026:
                // "خليها ممتدة بطول الشاشة حتى تحت الشريط"): the page keeps its full height and the
                // list scrolls under a bar that is its own layer. This is the room the last row needs
                // so it can still be read in full - the bar's own height plus the system inset.
                val imeOpen = com.younes.pharmadex.ui.components.rememberImeVisible()
                val navBottom = with(androidx.compose.ui.platform.LocalDensity.current) {
                    WindowInsets.navigationBars.getBottom(this).toDp()
                }
                val dockInset =
                    if (imeOpen) 0.dp else com.younes.pharmadex.ui.components.PdDockHeight + navBottom
                Box(Modifier.weight(1f)) {
                if (showResults) {
                    // imePadding: with the keyboard up, this area stops where the keyboard starts
                    // instead of being covered by it. The no-database card's button sat under the
                    // keyboard on the emulator (device frame en-03-search-results) - the screen
                    // explained the problem and hid the way to act on it.
                    Box(
                        Modifier.fillMaxSize().padding(horizontal = 14.dp)
                            .imePadding()
                            .testTag("home-catalog-results")
                    ) {
                        when (val state = hits) {
                            is Resource.Loading -> Column(Modifier.padding(top = 14.dp)) {
                                repeat(2) { PdSearchItemSkeleton(); Spacer(Modifier.height(12.dp)) }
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
                                    !com.younes.pharmadex.data.DeviceDb.hasDatabase(
                                        hctx, com.younes.pharmadex.data.DeviceDb.Part.Medicines
                                    )
                                Column(
                                    Modifier
                                        .padding(top = 14.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    if (noDb) {
                                        PdHonestStateCard(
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
                                        PdHonestStateCard(
                                            title = if (ar) "تعذر جلب البيانات" else "Unable to load catalog",
                                            message = state.message.takeIf { it.isNotBlank() } ?: dbFailureMessage(ar), arabic = ar,
                                            actionLabel = if (ar) "إعادة المحاولة" else "Retry",
                                            onAction = { refresh++ }, isWarning = true,
                                        )
                                    }
                                }
                            }
                            is Resource.Success -> {
                                val rows = state.data
                                val dosageFiltered = remember(rows, dosageFilter) {
                                    applyDosageAndSort(rows, dosageFilter, CatalogSortMode.MATCH)
                                }
                                val facets = remember(dosageFiltered, ar) { facetsOf(dosageFiltered, ar) }
                                val filtered = remember(dosageFiltered, filter, ar, term) {
                                    applyCatalogFilters(dosageFiltered, filter, ar, term)
                                }
                                // The home box is where most people type, so it gets the same family
                                // strip as the search screen (owner's device, 29 Dec 2026: the strip
                                // never appeared here because this list was built without it).
                                val chips = remember(dosageFiltered, term, ar) {
                                    familyChips(dosageFiltered, term, ar)
                                }
                                var familyPick by remember(term) { mutableStateOf<String?>(null) }
                                // A picked family is shown as it is, makeup or not: the person chose it.
                                val hiddenMakeup = remember(dosageFiltered, familyPick, filter, term, ar) {
                                    val pick = familyPick
                                    val base = if (pick == null) dosageFiltered
                                    else dosageFiltered.filter { rowInFamily(it, pick, ar) }
                                    hiddenMakeupCount(base, filter, term)
                                }
                                val familyRows = remember(dosageFiltered, familyPick, filter, ar, term) {
                                    val pick = familyPick
                                    if (pick == null) filtered
                                    else applyCatalogFilters(
                                        dosageFiltered.filter { rowInFamily(it, pick, ar) },
                                        filter.copy(showMakeup = true), ar, term,
                                    )
                                }
                                // The rows the filter screen counts over: exactly the set the list
                                // applies the filters to, family pick included, so the number on the
                                // screen's button is the number of cards applying it will draw.
                                val filterBase = remember(dosageFiltered, familyPick, ar) {
                                    val pick = familyPick
                                    if (pick == null) dosageFiltered
                                    else dosageFiltered.filter { rowInFamily(it, pick, ar) }
                                }
                                key(term, category, dosageFilter, filter) {
                                    Column(Modifier.fillMaxSize()) {
                                    // "نتائج البحث" with the count pill, as the mock sets it above
                                    // the first card.
                                    HomeResultsHeader(
                                        count = familyRows.size,
                                        ar = ar,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    // The filter row is gone from here (his approved mock): the
                                    // filters live on their own screen, opened from the field's own
                                    // glyph, and the results page goes straight to the suggestions.
                                    if (filtered.isEmpty()) {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(top = 6.dp, bottom = dockInset + 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            item {
                                                val recentsInCategory = recents.orEmpty().filter {
                                                    category != null && it.subtitle.equals(category, ignoreCase = true)
                                                }
                                                if (term.isEmpty() && recentsInCategory.isNotEmpty()) {
                                                    HomeRecents(tokens, ar, recentsInCategory, emptyList(),
                                                        { pickQuery(it) }, onClearRecents, onOpenHit)
                                                } else {
                                                    PdHonestStateCard(
                                                        title = if (term.isEmpty()) {
                                                            if (ar) "ابدأ البحث في هذا القسم" else "Search in this section"
                                                        } else if (ar) "لا توجد نتائج" else "No results found",
                                                        message = if (term.isEmpty()) {
                                                            if (ar) "اكتب اسم الدواء أو المادة الفعالة." else "Enter the trade name or active ingredient."
                                                        } else if (filter.activeCount > 0 && rows.isNotEmpty()) {
                                                            if (ar) "مفيش نتائج بالفلاتر دي. جرّب تشيلها."
                                                            else "No results with these filters. Try clearing them."
                                                        } else if (dosageFilter != "all" && rows.isNotEmpty()) {
                                                            if (ar) "لا توجد نتائج بهذا الشكل الدوائي. جرّب اختيار «كل الأشكال»."
                                                            else "No matches for this dosage form. Try selecting “All forms”."
                                                        } else if (ar) "جرّب اسماً آخر أو اختر قسماً آخر." else "Try another name or department.",
                                                        arabic = ar,
                                                        actionLabel = when {
                                                            filter.activeCount > 0 && rows.isNotEmpty() ->
                                                                if (ar) "مسح الفلاتر" else "Clear filters"
                                                            dosageFilter != "all" && rows.isNotEmpty() ->
                                                                if (ar) "عرض كل الأشكال" else "Show all forms"
                                                            else -> null
                                                        },
                                                        onAction = when {
                                                            filter.activeCount > 0 && rows.isNotEmpty() -> {
                                                                { filter = filter.cleared() }
                                                            }
                                                            dosageFilter != "all" && rows.isNotEmpty() -> {
                                                                { dosageFilter = "all" }
                                                            }
                                                            else -> null
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        CatalogResultsList(
                                            rows = familyRows,
                                            sortMode = filter.sort,
                                            selectedCategory = category,
                                            arabic = ar,
                                            tokens = tokens,
                                            query = term,
                                            familyChips = chips,
                                            pickedFamily = familyPick,
                                            typed = term,
                                            onPickFamily = { label ->
                                                // A chip is a suggestion he picks: the family's name goes
                                                // into the search bar and the list filters on it, so the
                                                // bar always says what is on screen (29 Dec 2026). The
                                                // search itself is the filter now; the pick state stays
                                                // empty so the bar and the list cannot disagree.
                                                query = label
                                            },
                                            // The dock is a sibling below this list, not an overlay:
                                            // reserving its height here left a dead white band under
                                            // the last card (owner's device, 24 Dec 2026). The list now
                                            // ends exactly on the dock's top edge, and the last row is
                                            // fully visible above it.
                                            modifier = Modifier.fillMaxSize(),
                                            bottomInset = dockInset + 8.dp,
                                            onItemClick = { row ->
                                                Perf.begin("result-to-detail")
                                                panelOpen = false
                                                focus.clearFocus()
                                                openCatalogResult(row, term, onOpenDetail)
                                            },
                                        )
                                    }
                                    if (filterSheet) {
                                        // A full screen, as the mock sets it, drawn over the page in
                                        // its own window: the term, the count, the four cards and the
                                        // sticky bar. Its own window also means the back gesture
                                        // closes the filters instead of leaving the search, which is
                                        // what the sheet it replaces did.
                                        androidx.compose.ui.window.Dialog(
                                            onDismissRequest = { filterSheet = false },
                                            properties = androidx.compose.ui.window.DialogProperties(
                                                usePlatformDefaultWidth = false,
                                                decorFitsSystemWindows = false,
                                            ),
                                        ) {
                                            DdFilterScreen(
                                                arabic = ar,
                                                query = term,
                                                rows = filterBase,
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
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            // The page starts at the card's bottom edge, not below the search row,
                            // so the slider runs behind the field. The row itself keeps its own
                            // place; only the page moves up, which is what removes the band of page
                            // colour that used to sit around the field (his word, 31 Dec 2026).
                            .offset(y = -(barTopPad + 48.dp))
                            .verticalScroll(homeScroll)
                            .testTag("home-scroll"),
                    ) {
                        // The field's row at rest: 6dp under the card's edge plus the field's own
                        // 48dp. Content therefore begins at the field's bottom edge, and the page
                        // only passes behind the field once it is actually scrolling. Fixed on
                        // purpose: barTopPad follows the fold, and a spacer that grew while the page
                        // moved would push the content down under the finger. His note, 31 Dec 2026:
                        // the slider's first card was clipped by the floating field at rest.
                        Spacer(Modifier.height(54.dp))
                        // The admin's slider, at the top of the page and inside the scroll, so it moves
                        // with the content instead of pinning itself under the search. It reads
                        // home_slides on the platform, keeps the last good list, and draws nothing at
                        // all when the platform says the table is empty - the section was written
                        // months ago and had never been called from anywhere, which is why a slide
                        // published on the panel never reached the app (his report, 30 Dec 2026).
                        HomeSlideSection(
                            arabic = ar,
                            onOpenTarget = { target ->
                                // The panel's contract is feature:<name> or category:<slug>. The
                                // category half belongs to this page, where the department filter
                                // lives, so a slide pointing at "category:drugs" selects that
                                // department here; the feature half goes to the host, which owns
                                // those routes. Anything else still does nothing.
                                val slug = target.removePrefix("category:")
                                if (target.startsWith("category:") && slug.isNotBlank() && slug != target) {
                                    selectCategory(slug)
                                } else {
                                    onOpenTarget(target)
                                }
                            },
                        )
                        // The dark "الأكثر استخداماً" dose banner that used to sit here is gone
                        // (his word, 31 Dec 2026: شيله خالص). It was the only card between the slider
                        // and the quick tools, and the dose tile in that row keeps the calculator one
                        // tap away, so nothing became unreachable. Its spacer went with it: the quick
                        // tools section follows the slider directly.
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            HomeSectionHeaderRow(
                                title = if (ar) "الأدوات السريعة" else "Quick tools",
                                actionLabel = if (ar) "كل الأدوات (${homeToolCount(ar)})" else "All tools (${homeToolCount(ar)})",
                                arabic = ar,
                                tokens = tokens,
                                onAction = { onSelectTab("tools") },
                            )
                            HomeToolsMixed(
                                tools = homeQuickTools(tokens, ar, onTool) { onSelectTab("notifications") },
                                tokens = tokens,
                                ar = ar,
                            )



                            // Market pulse last, where the mock puts it: LIVE, built on the pack's
                            // own dated prices, flipping through them. Nothing is drawn when the
                            // pack carries no dated price.
                            val priceUpdates = remember(dbCtx, staticGeneration) {
                                com.younes.pharmadex.data.OfflineBundle.recentPriceUpdates(dbCtx)
                            }

                            // Market pulse, from the panel's public document. The pack's own dated
                            // prices stay as the fallback for a phone that cannot reach it, and
                            // nothing is drawn when neither has a row.
                            var pulse by remember { mutableStateOf<List<PulseItem>?>(null) }
                            // «أدوية بس»: the document's rows are cut down to the products this
                            // phone's own catalogue calls drugs, before anything is drawn.
                            LaunchedEffect(Unit) {
                                pulse = fetchPulseItems()?.let { filterPulseToDrugs(dbCtx, it) }
                            }
                            val pulseRows = pulse
                            if (!pulseRows.isNullOrEmpty()) {
                                Spacer(Modifier.height(20.dp))
                                FusionPulseSection(
                                    items = pulseRows,
                                    ar = ar,
                                    tokens = tokens,
                                    onOpen = { row -> row.productId?.let { onOpenDetail(it, 0L, row.nameEn, row.nameAr) } },
                                )
                            } else if (!priceUpdates.isNullOrEmpty()) {
                                Spacer(Modifier.height(20.dp))
                                com.younes.pharmadex.ui.components.FusionMarketPulseCard(
                                    updates = priceUpdates,
                                    arabic = ar,
                                    onOpen = { u -> onOpenDetail(u.productId, 0L, u.nameEn, u.nameAr) },
                                )
                            }

                            Spacer(Modifier.height(20.dp))
                            HomeTherapeuticSection(
                                arabic = ar,
                                tokens = tokens,
                                onOpenDirectory = { groupId ->
                                    directoryGroupId = groupId
                                    showTherapeuticDirectory = true
                                },
                            )

                            Spacer(Modifier.height(20.dp))
                            HomeCompaniesSection(
                                arabic = ar,
                                tokens = tokens,
                                // A company opens every product it makes. A name search for the
                                // company word answered with a handful of rows that carried the word
                                // in their trade name, so the section never filtered by company (his
                                // defect, 24 Dec 2026).
                                onSeeAllCompanies = onOpenCompanies,
                                onSelectCompany = { co ->
                                    // The page opens on every spelling the tile counted, so its
                                    // header number and its list are the same set of products.
                                    onOpenCompany(
                                        com.younes.pharmadex.data.CompanyKey.routeKey(co.aliases),
                                        co.en,
                                        co.en,
                                    )
                                },
                            )

                            // Both sections are drawn only when they hold something real: the
                            // market list lost its typed-in items and the recents rail draws only the
                            // device's own history (owner through main, 24 Dec 2026). An empty
                            // heading with nothing under it was the "panel of no data" he rejected.
                            if (!recents.isNullOrEmpty()) {
                                Spacer(Modifier.height(20.dp))
                                HomeRecentlyViewedRail(
                                    arabic = ar,
                                    tokens = tokens,
                                    recents = recents,
                                    onOpenHit = onOpenHit,
                                    onPickQuery = { pickQuery(it) },
                                )
                            }

                            if (queries.isNotEmpty()) {
                                Spacer(Modifier.height(16.dp))
                                HomeRecents(
                                    tokens = tokens,
                                    ar = ar,
                                    recents = emptyList(),
                                    queries = queries,
                                    onOpenQuery = { pickQuery(it) },
                                    onClearRecents = onClearRecents,
                                    onOpenHit = onOpenHit,
                                )
                            }
                            // The bottom nav sits over the end of this list, so the last row of
                            // recent searches was cut off behind it (his design notes, 20 Dec 2026).
                            // Clear the nav's height plus a margin instead of a token 24dp, and give
                            // back the 54dp the page was pulled up by so nothing ends out of reach.
                            Spacer(Modifier.height(dockInset + 16.dp + barTopPad + 48.dp))
                        }
                    }
                }

                HomeBottomNav(
                    tokens = tokens,
                    ar = ar,
                    activeId = "search",
                    modifier = Modifier.align(Alignment.BottomCenter),
                    onSelect = { tab ->
                        if (tab == "search" && showResults) {
                            query = ""
                            category = null
                            dosageFilter = "all"
                            panelOpen = false
                            focus.clearFocus()
                        } else {
                            onSelectTab(tab)
                        }
                    },
                )
                }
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
                recents.filter { it.nameAr.isNullOrBlank() && it.entityType == com.younes.pharmadex.EntityType.MARKET_ITEM }.forEach { h ->
                    val n = if (h.productId != null) {
                        com.younes.pharmadex.data.LocalDetail.nameForProduct(h.productId)?.second
                    } else {
                        // From the file, by the legacy row id - no catalogue call for a name.
                        com.younes.pharmadex.data.LocalDetail.nameForLegacyRow(h.entityId)?.second
                    }
                    if (!n.isNullOrBlank()) com.younes.pharmadex.Recents.setArabicName(h.id, n)
                }
            }
        }
        recents.forEach { hit ->
            val arabicHit = ar && !hit.nameAr.isNullOrBlank()
            val enLabel = com.younes.pharmadex.CategoryLabels.categoryLabelEn(hit.subtitle)
            val catLabel = if (ar) com.younes.pharmadex.CategoryLabels.categoryLabelAr(hit.subtitle) else enLabel.ifBlank { hit.subtitle }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenHit(hit) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PdIcon(PdIcons.Search, null, tokens.textSecondary, size = 14.dp)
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
    val context = androidx.compose.ui.platform.LocalContext.current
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
            // Slower than the four seconds it ran at (his voice note, 30 Dec 2026): seven seconds,
            // which is long enough to read a line of body text before the card leaves.
            delay(7000)
            state.animateScrollToItem((state.firstVisibleItemIndex + 1) % slides.size)
        }
    }
    // The dots are the panel's own count: one per slide that came back, so three slides draw three
    // and four draw four - nothing here is fixed to a number.
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
            val dotOn = theme.accent
            val dotOff = theme.textMuted.copy(alpha = 0.30f)
            val current = state.firstVisibleItemIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
            slides.indices.forEach { index ->
                val on = index == current
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (on) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (on) dotOn else dotOff),
                )
            }
        }
        HomeSlideRailBody(slides, arabic, onOpenTarget, state, touching, onTouchChange = { touching = it })
    }
}

/** The rail itself, split out so the dots above it can read the same scroll state. */
@Composable
private fun HomeSlideRailBody(
    slides: List<CloudCatalogRepository.HomeSlide>,
    arabic: Boolean,
    onOpenTarget: (String) -> Unit,
    state: androidx.compose.foundation.lazy.LazyListState,
    touching: Boolean,
    onTouchChange: (Boolean) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = PdSpace.S10
        // One card fills the inset rail, with no part of a second card visible.
        val cardWidth: Dp = maxWidth
        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
            modifier = Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onTouchChange(true)
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.changes.none { it.pressed }) break
                    }
                    onTouchChange(false)
                }
            }
        ) {
            items(slides.withIndex().toList(), key = { "${it.value.id}-${it.index}" }) { (_, slide) ->
                HomeSlideCard(slide, arabic, cardWidth) {
                    // A slide with a real https link opens it in the browser (his ask, 21 Dec 2026).
                    // The link is validated again here, at the tap, not only when the row was read:
                    // a bad or non-https value falls through to the old behaviour instead of ever
                    // reaching an intent. With no link, the tap does exactly what it did before.
                    val link = slide.linkUrl?.takeIf { CloudCatalogRepository.isOpenableHttpsLink(it) }
                    if (link != null) {
                        openExternalLink(context, link)
                    } else {
                        // An unknown or empty target does nothing at all: no dead navigation, no crash.
                        slide.target?.takeIf { it.isNotBlank() }?.let(onOpenTarget)
                    }
                }
            }
        }
    }
}


/**
 * Hands a slide's link to the system browser. Nothing here decides whether the link is safe: that is
 * [CloudCatalogRepository.isOpenableHttpsLink], which has already refused anything but https with a
 * host. A phone with no browser, or a launcher that refuses the intent, gets nothing rather than a
 * crash.
 */
private fun openExternalLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(url),
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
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
    val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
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

    // His rule (1.0.228): the card takes the image's own aspect ratio, fills its width and crops
    // inside that box - no fixed height, no letterbox, no stretch. The size comes from the w/h the
    // upload route writes into the URL; the four older slides carry none, so the decoded bitmap
    // answers instead, and 3:2 is the last resort.
    val bitmapAspect = imageOverride?.let { bmp ->
        if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else null
    }
    // Half the height it had (his voice note, 30 Dec 2026): the same width, the ratio doubled, and
    // the picture crops inside the shorter box exactly as it cropped inside the taller one.
    val baseAspect = slideAspect(imageUrl) ?: bitmapAspect ?: (3f / 2f)
    val aspect = baseAspect * 2f
    Box(
        Modifier
            .width(width)
            .aspectRatio(aspect)
            .clip(shape)
            .background(if (onImage) PdColor.SurfaceSubtle else PdColor.Surface)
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
                .padding(PdSpace.CardPadding)
        ) {
            Text(
                text = title,
                style = (if (arabic) PdType.BodyStrong16.ar() else PdType.BodyStrong16)
                    .copy(color = if (onImage) Color.White else PdColor.Text),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!body.isNullOrBlank()) {
                Spacer(Modifier.height(PdSpace.S2))
                Text(
                    text = body,
                    style = (if (arabic) PdType.Caption.ar() else PdType.Caption)
                        .copy(color = if (onImage) Color.White.copy(alpha = 0.88f) else PdColor.Mint),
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

/**
 * The pixel size the upload route writes into a slide's URL (?w=1200&h=800). A missing or absurd
 * value is treated as absent, so the card falls back to the bitmap and then to 3:2.
 */
internal fun slideAspect(url: String?): Float? {
    if (url.isNullOrBlank()) return null
    val w = Regex("[?&]w=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull()
    val h = Regex("[?&]h=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull()
    if (w == null || h == null) return null
    if (w <= 0 || h <= 0 || w > 20000 || h > 20000) return null
    return w.toFloat() / h.toFloat()
}
