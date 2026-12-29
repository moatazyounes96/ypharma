@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
package com.younes.pharmadex.ui.screens2

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.ClinicalReference
import com.younes.pharmadex.data.InteractionPartner
import com.younes.pharmadex.data.PairCheck
import com.younes.pharmadex.data.InteractionProfile
import com.younes.pharmadex.data.LabelInteraction
import com.younes.pharmadex.data.ProfileLookup
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.RowInteractionSummary
import com.younes.pharmadex.data.SelectionLookup
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.PdFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The drug interaction checker, in the shape the owner specified on 17 Dec 2026.
 *
 * Three steps, one screen: pick the medicine, read its interaction profile, open one interaction.
 * The pair data, the leaflet text and the search all come from the same phone files the previous
 * screen read - nothing here computes an interaction, and nothing here fills a gap in the data with
 * a guess. Three states stay visibly different on every row and in the sheet: a recorded
 * interaction with its grade, a substance the file says it checked and found nothing for, and a
 * product the file does not cover at all.
 */

/** Superseded by [InteractionsProfileOverride]: kept so the older frame tests still compile. */
internal var InteractionsFrameOverride: SelectionLookup? = null

/** Test-only: force the search to fail with this message, so a frame can show the failure state. */
internal var InteractionsSearchErrorForTest: String? = null

/** Superseded by [InteractionsFrameChosen]: kept so the older frame tests still compile. */
internal var InteractionsFrameSelected: List<Pair<Long, String>>? = null

/** Test-only: the profile a frame renders instead of reading the phone's files. Null in the app. */
internal var InteractionsProfileOverride: ProfileLookup? = null

/** Test-only: the medicine a frame opens on, so step 2 and 3 can be rendered without a search. */
internal var InteractionsFrameChosen: ChosenDrug? = null

/** Test-only: open the detail sheet on this row when the frame is drawn. Null in the app. */
internal var InteractionsFrameOpenPartner: InteractionPartner? = null

/** The medicine the screen is currently answering for. */
internal data class ChosenDrug(
    val rowNo: Long,
    val name: String,
    val strength: String? = null,
    val form: String? = null,
    /**
     * The product's own code (`pd_med`). The interaction file is keyed by it, and the row number is
     * only the search index's own numbering - a pack that renumbers rows must not turn a product
     * into "not in the catalogue" (his report of 23 Dec 2026).
     */
    val productId: String? = null,
)

@Composable
fun InteractionsScreen(
    arabic: Boolean = false,
    // Opened from a product page, that product is already the medicine, so the user never retypes
    // a name they are looking at.
    initialProductId: Long? = null,
    initialProductName: String = "",
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    /** Where the app keeps its medication reminders. Empty until the app wires it. */
    onOpenReminders: () -> Unit = {},
) {
    val tokens = ddTokens()
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var chosen by remember(initialProductId) {
        mutableStateOf(
            InteractionsFrameChosen
                ?: initialProductId?.let { ChosenDrug(it, initialProductName) },
        )
    }
    var step by remember { mutableIntStateOf(if (chosen != null) 2 else 1) }
    // Back closes the keyboard first, then steps back inside the tool, and only then leaves it.
    // Before this, Back on the interactions screen took the whole tool away and threw out the
    // search he had typed (his round of 20 Dec 2026).
    // Measured rather than asked of a newer Compose API: the keyboard is up when its inset has
    // height, which every Compose foundation version this app builds against can answer.
    val imeBottom = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    androidx.activity.compose.BackHandler {
        when {
            imeBottom > 0 -> focus.clearFocus()
            step > 1 -> step = 1
            else -> onBack()
        }
    }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ShownSuggestion>>(emptyList()) }
    var summaries by remember { mutableStateOf<Map<Long, RowInteractionSummary>>(emptyMap()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var indexMissing by remember { mutableStateOf(false) }
    var searchRetry by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf<ProfileLookup?>(null) }
    var levelFilter by remember { mutableStateOf<InteractionLevel?>(null) }
    var listQuery by remember { mutableStateOf("") }
    var listOpen by remember { mutableStateOf(true) }
    var openPartner by remember { mutableStateOf(InteractionsFrameOpenPartner) }
    // The standalone pair check: a second drug picked from the same index the first step searches,
    // and the pair the file records between the two (his voice note, 21 Dec 2026).
    var pairSecond by remember { mutableStateOf<ChosenDrug?>(null) }
    var pairState by remember { mutableStateOf<PairCheck?>(null) }
    var pairBusy by remember { mutableStateOf(false) }

    fun dismissKeyboard() {
        focus.clearFocus()
        (ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    fun choose(drug: ChosenDrug) {
        chosen = drug
        levelFilter = null
        listQuery = ""
        listOpen = true
        step = 2
        dismissKeyboard()
    }

    fun reset() {
        chosen = null
        profile = null
        pairSecond = null
        pairState = null
        pairBusy = false
        levelFilter = null
        listQuery = ""
        query = ""
        results = emptyList()
        step = 1
    }

    // Search: the phone's own index, the same path the main search takes.
    LaunchedEffect(query, searchRetry) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList(); searchError = null; indexMissing = false; searching = false
            return@LaunchedEffect
        }
        InteractionsSearchErrorForTest?.let {
            results = emptyList(); searchError = it; searching = false; return@LaunchedEffect
        }
        searching = true
        try {
            delay(300)
            val hasLocalDb = com.younes.pharmadex.data.DeviceDb.hasDatabase(ctx, com.younes.pharmadex.data.DeviceDb.Part.Medicines) ||
                com.younes.pharmadex.data.NameIndex.ready
            if (!hasLocalDb) {
                results = emptyList(); indexMissing = true; searchError = null
                return@LaunchedEffect
            }
            indexMissing = false
            val r = try {
                loadCatalogResults(q, null, localContext = ctx)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            // Interactions are a pharmacist's tool for medicines: a cosmetic or a device has no
            // interaction pairs and is not offered as a side of the check (owner's decision through
            // main, 26 Dec 2026). They stay in search and the catalogue untouched.
            val rows = if (r is Resource.Success) {
                shownSuggestions(ctx, r.data.filter { com.younes.pharmadex.CategoryLabels.isDrugDepartment(it.category) }.take(8), arabic)
            } else {
                emptyList()
            }
            results = rows
            searchError = (r as? Resource.Error)?.message
            // One cheap count per row, so a picker row carries a real number or no number at all.
            summaries = rows.mapNotNull { hit ->
                val rn = hit.row.rowNo.takeIf { it > 0L } ?: return@mapNotNull null
                ClinicalReference.interactionSummary(rn, ctx, hit.row.productId)?.let { rn to it }
            }.toMap()
        } finally {
            searching = false
        }
    }

    // The profile of the chosen medicine.
    LaunchedEffect(chosen?.rowNo, chosen?.productId, arabic) {
        val drug = chosen ?: run { profile = null; return@LaunchedEffect }
        InteractionsProfileOverride?.let { profile = it; return@LaunchedEffect }
        profile = null
        // The product's own code, not its row number: the row number is the search index's, and a
        // pack that renumbers it must not turn a product into "not in the catalogue".
        profile = ClinicalReference.profileForRow(drug.rowNo, ctx, drug.productId)
    }

    // The pair between the medicine on screen and the second one the reader picked, read from the
    // same file the single-drug list above comes from. Cleared with the pair, so a stale answer can
    // never sit under a newly picked medicine.
    LaunchedEffect(chosen?.rowNo, chosen?.productId, pairSecond?.rowNo, pairSecond?.productId) {
        val first = chosen
        val other = pairSecond
        if (first == null || other == null) {
            pairState = null
            pairBusy = false
            return@LaunchedEffect
        }
        // The same medicine is not a pair: say so instead of asking the file about a drug with
        // itself (owner, 24 Dec 2026).
        val same = (first.productId != null && first.productId == other.productId) ||
            (first.productId == null && other.productId == null && first.rowNo == other.rowNo)
        if (same) {
            pairState = PairCheck.SameProduct
            pairBusy = false
            return@LaunchedEffect
        }
        pairBusy = true
        pairState = ClinicalReference.pairCheck(
            first.rowNo, other.rowNo, ctx, first.productId, other.productId,
        )
        pairBusy = false
    }

    CompositionLocalProvider(LocalDetailFont provides PdFont.Cairo) {
        DdScreenFrame(
            tokens = tokens,
            header = {
                InteractionsHeader(
                    tokens = tokens,
                    arabic = arabic,
                    step = if (openPartner != null) 3 else step,
                    chosen = chosen,
                    onBack = if (step > 1) ({ step = 1 }) else null,
                    onReset = ::reset,
                )
            },
            bottomBar = { PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
        ) {
            // Not BoxWithConstraints: its content scope is a Box, and a Box stacks every card on top
            // of the one before it. The width comes from the configuration and the cards stay in the
            // frame's Column, which is what lays them out down the page.
            Column(Modifier.fillMaxWidth()) {
                val interStep = if (openPartner != null) 3 else step
                val interStageName = when (interStep) {
                    1 -> if (arabic) "اختيار الدواء" else "Select medicine"
                    2 -> if (arabic) "التداخلات" else "Interactions"
                    else -> if (arabic) "التفاصيل" else "Details"
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (arabic) "الخطوة $interStep من 3 · $interStageName" else "Step $interStep of 3 · $interStageName",
                        style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (i in 1..3) {
                            val active = i == interStep
                            val done = i < interStep
                            Box(
                                Modifier
                                    .width(if (active) 24.dp else 18.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> tokens.brand
                                            done -> tokens.emerald
                                            else -> tokens.cardBorder
                                        },
                                    ),
                            )
                        }
                    }
                }
                val wide = LocalConfiguration.current.screenWidthDp >= 720
                when (step) {
                    1 -> StepOne(
                        tokens = tokens,
                        arabic = arabic,
                        query = query,
                        onQuery = { query = it },
                        results = results,
                        summaries = summaries,
                        searching = searching,
                        searchError = searchError,
                        indexMissing = indexMissing,
                        onRetry = { searchError = null; searchRetry += 1 },
                        onOpenUpdates = onOpenUpdates,
                        onPick = { shown ->
                            choose(
                                ChosenDrug(
                                    rowNo = shown.row.rowNo,
                                    name = shown.name,
                                    strength = shown.strength,
                                    form = shown.form,
                                    productId = shown.row.productId,
                                ),
                            )
                        },
                        onPickProductId = { pid, name ->
                            scope.launch {
                                val rn = withContext(Dispatchers.IO) {
                                    com.younes.pharmadex.data.LocalDetail.legacyRowFor(ctx, pid)
                                }
                                if (rn != null && rn > 0L) choose(ChosenDrug(rn, name, productId = pid))
                            }
                        },
                    )

                    else -> StepTwo(
                        tokens = tokens,
                        arabic = arabic,
                        drug = chosen,
                        profile = profile,
                        levelFilter = levelFilter,
                        onFilter = { levelFilter = it },
                        listQuery = listQuery,
                        onListQuery = { listQuery = it },
                        listOpen = listOpen,
                        onToggleList = { listOpen = !listOpen },
                        onChangeDrug = { step = 1 },
                        onOpenUpdates = onOpenUpdates,
                        onOpen = { openPartner = it },
                        wide = wide,
                        pairSecond = pairSecond,
                        pairState = pairState,
                        pairBusy = pairBusy,
                        onPickPair = { picked -> pairSecond = picked; pairState = null },
                        onClearPair = { pairSecond = null; pairState = null },
                        onOpenPair = { openPartner = it },
                    )
                }
            }
        }

        val partner = openPartner
        if (partner != null) {
            InteractionDetailSheet(
                tokens = tokens,
                arabic = arabic,
                drug = chosen,
                partner = partner,
                onDismiss = { openPartner = null },
                onOpenReminders = onOpenReminders,
            )
        }
    }
}

/** The header: wordmark, badge, the step's own title, and three thin progress dashes. */
@Composable
private fun InteractionsHeader(
    tokens: DdTokens,
    arabic: Boolean,
    step: Int,
    chosen: ChosenDrug?,
    onBack: (() -> Unit)?,
    onReset: () -> Unit,
) {
    HeaderStatusBarColor(tokens.header, tokens.headerTop)
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(tokens.header)) {
        // The owner's artwork as the header's watermark (his note, 24 Dec 2026): the same shape the
        // card carries, faint and tilted, instead of the drawn nodes this header used before.
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_inter_3d),
            contentDescription = null,
            alpha = 0.16f,
            modifier = Modifier
                .size(112.dp)
                .align(Alignment.TopEnd)
                .offset(x = (-10).dp, y = 6.dp)
                .rotate(-12f),
        )
        Column(
            Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                // Step 2's summary card is pulled up 28dp over this header on purpose, so the
                // header keeps that much empty room at its foot: the dashes and the strength line
                // stay above the card instead of being covered by it.
                bottom = if (step >= 2) 56.dp else 12.dp,
            ),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
            ) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            if (arabic) PdIcons.ArrowRight else PdIcons.ArrowLeft,
                            if (arabic) "رجوع" else "Back",
                            Color.White,
                            size = 20.dp,
                        )
                    }
                }
                com.younes.pharmadex.ui.components.PdWordmark(
                    sizeSp = 24f,
                    onDark = true,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onReset),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(PdIcons.Refresh, if (arabic) "فحص جديد" else "New check", Color.White, size = 18.dp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (step == 1 || chosen == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_inter_3d),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        if (arabic) "فاحص التداخلات" else "Drug Interactions",
                        style = ddSt(16.5f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) "ابحث بالاسم التجاري أو المادة الفعالة، ثم اقرأ ما يسجّله الملف عن تداخلاته."
                    else "Search by trade name or active substance, then read what the file records for it.",
                    style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.74f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            chosen.name,
                            style = ddSt(16f, FontWeight.ExtraBold, Color.White),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // The strength is worded by the same function the detail page uses, so the
                        // unit reads «مجم» on the Arabic screen here too (owner, 18 Dec 2026).
                        val line = listOfNotNull(
                            chosen.strength?.let { if (arabic) localizeDose(it) else it },
                            chosen.form,
                        ).filter { it.isNotBlank() }
                        if (line.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            DdLtr {
                                Text(
                                    line.joinToString(" · "),
                                    style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.72f)),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .clickable { onBack?.invoke() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            if (arabic) "تغيير الدواء" else "Change medicine",
                            style = ddSt(10.5f, FontWeight.ExtraBold, Color.White),
                            maxLines = 1,
                        )
                    }
                }
            }

        }
    }
}

/** Step 1: one clean search field and one card of rows, each carrying its own real count. */
@Composable
private fun StepOne(
    tokens: DdTokens,
    arabic: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    results: List<ShownSuggestion>,
    summaries: Map<Long, RowInteractionSummary>,
    searching: Boolean,
    searchError: String?,
    indexMissing: Boolean,
    onRetry: () -> Unit,
    onOpenUpdates: () -> Unit,
    onPick: (ShownSuggestion) -> Unit,
    onPickProductId: (String, String) -> Unit,
) {
    val ctx = LocalContext.current
    // The pairs live in the interactions pack on the five-pack build and in the changing file on the
    // old one; either counts as "we have the file". Asking for the changing part by name told a phone
    // holding the five packs that its database was incomplete.
    val missingInteractionsDb = InteractionsProfileOverride == null &&
        com.younes.pharmadex.data.DeviceDb.interactionsDb(ctx) == null

    DdCard(tokens = tokens, radius = 24.dp, padding = 14.dp) {
        DdSearchField(
            value = query,
            onValueChange = onQuery,
            placeholder = if (arabic) "اسم الدواء التجاري أو المادة الفعالة" else "Trade name or active substance",
            tokens = tokens,
            accent = tokens.brand,
        )
        if (query.isBlank() && !searching && !indexMissing && !missingInteractionsDb) {
            Spacer(Modifier.height(12.dp))
            com.younes.pharmadex.ui.components.FusionToolIntroBanner(
                title = if (arabic) "فحص التداخلات الدوائية الفوري" else "Instant Drug Interaction Check",
                subtitle = if (arabic) "تحقق من شدة التداخلات والآلية السريرية بين الأدوية بدون إنترنت."
                else "Verify interaction severity and clinical mechanism offline.",
                accent = Color(0xFFF43F5E),
                pills = listOf(
                    (if (arabic) "خطير" else "Major") to Color(0xFFF43F5E),
                    (if (arabic) "متوسط" else "Moderate") to Color(0xFFF59E0B),
                    (if (arabic) "طفيف" else "Minor") to Color(0xFF10B981),
                ),
                examples = listOf("Warfarin", "Aspirin", "Omeprazole"),
                examplesLabel = if (arabic) "جرّب البحث السريع:" else "Quick examples:",
                onPickExample = onQuery,
            )
        }
        if (indexMissing || missingInteractionsDb) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "ملفات قاعدة البيانات غير مكتملة على هذا الهاتف. نزّلها من صفحة التحديثات ليعمل الفحص بدون إنترنت."
                else "The database files are not complete on this phone. Download them from Updates so the check works offline.",
                style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
            )
            Spacer(Modifier.height(6.dp))
            DdQuietButton(if (arabic) "فتح صفحة التحديثات" else "Open Updates", tokens, onClick = onOpenUpdates, ink = tokens.brand, minHeight = 34.dp, radius = 14.dp)
        }
        if (searchError != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "تعذر تحميل نتائج البحث. هذا ليس «لا توجد نتائج»، بل لم يصل الرد."
                else "The search could not be loaded. That is not \"no matches\": the answer never arrived.",
                style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
            )
            Spacer(Modifier.height(6.dp))
            DdQuietButton(if (arabic) "إعادة المحاولة" else "Retry", tokens, onClick = onRetry, ink = tokens.brand)
        } else if (!searching && query.trim().length >= 2 && results.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "لا توجد نتائج مطابقة لِـ \"" + query.trim() + "\"." else "No matches for \"" + query.trim() + "\".",
                style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
            )
        }
    }

    if (results.isNotEmpty()) {
        DdCard(tokens = tokens, radius = 24.dp, padding = 4.dp) {
            results.forEachIndexed { index, shown ->
                if (index > 0) DdDivider(tokens)
                val summary = summaries[shown.row.rowNo]
                DrugPickRow(
                    tokens = tokens,
                    arabic = arabic,
                    shown = shown,
                    summary = summary,
                    query = query.trim(),
                    onPick = { onPick(shown) },
                    onPickProductId = { pid -> onPickProductId(pid, shown.name) },
                )
            }
        }
    }

    if (results.isEmpty() && query.trim().length < 2) {
        // The two cards were siblings in a Column with no arrangement, so the search card and this
        // one sat flush against each other while every other pair on the screen has the same gap
        // (IMG_2661, 18 Dec 2026). One value, IX_CARD_GAP, the same one the grid uses.
        Spacer(Modifier.height(IX_CARD_GAP))
        DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "ابدأ باسم الدواء" else "Start with a medicine name",
                style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "يعرض الفاحص ما يسجّله ملف التداخلات عن المواد الفعالة لهذا الدواء، وكل مادة يتداخل معها."
                else "The checker shows what the interaction file records for this medicine's active substances, and every substance it interacts with.",
                style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
            )
        }
    }
}

/** One row in step 1: the medicine, its strength and substance, and a real count or the badge. */
@Composable
private fun DrugPickRow(
    tokens: DdTokens,
    arabic: Boolean,
    shown: ShownSuggestion,
    summary: RowInteractionSummary?,
    query: String,
    onPick: () -> Unit,
    onPickProductId: (String) -> Unit,
) {
    val level = summary?.severityCounts?.keys?.let { worstLevel(it) }
    val linked = summary?.linked ?: true
    val covered = summary?.covered ?: false
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                val pid = shown.row.productId?.takeIf { it.isNotBlank() }
                if (shown.row.rowNo > 0L) onPick() else if (pid != null) onPickProductId(pid)
            }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(
                        if (level != null) level.gradient()
                        else listOf(tokens.recessed, tokens.recessed),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(
                when (level) {
                    InteractionLevel.CONTRAINDICATED, InteractionLevel.MAJOR -> PdIcons.ShieldAlert
                    InteractionLevel.MODERATE -> PdIcons.AlertCircle
                    InteractionLevel.MINOR -> PdIcons.Info
                    else -> PdIcons.Pill
                },
                null,
                if (level != null) Color.White else tokens.textSecondary,
                size = 22.dp,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                highlightMatch(shown.name, query),
                style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val beside = listOfNotNull(
                shown.strength?.takeIf { it.isNotBlank() }?.let { if (arabic) localizeDose(it) else it },
                shown.form?.takeIf { it.isNotBlank() },
                shown.company?.takeIf { it.isNotBlank() },
            )
            if (beside.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DdLtr {
                        Text(
                            beside.joinToString(" · "),
                            style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            !linked -> DdPill(
                if (arabic) "غير مشمول" else "not covered",
                background = tokens.recessed,
                foreground = tokens.textSecondary,
                border = tokens.recessedBorder,
            )
            covered && (summary?.partners ?: 0) > 0 -> DdPill(
                (summary?.partners ?: 0).toString(),
                background = (level ?: InteractionLevel.UNKNOWN).tint().copy(alpha = 0.14f),
                foreground = (level ?: InteractionLevel.UNKNOWN).tint(),
            )
            summary?.checkedNone == true -> DdPill(
                if (arabic) "لا سجل" else "no entry",
                background = tokens.emeraldSurface,
                foreground = tokens.emerald,
                border = tokens.emeraldBorder,
            )
            else -> DdPill(
                if (arabic) "غير مشمول" else "not covered",
                background = tokens.recessed,
                foreground = tokens.textSecondary,
                border = tokens.recessedBorder,
            )
        }
    }
}

/** Step 2: the summary, the grades, and the list of substances the file records against the drug. */
@Composable
private fun StepTwo(
    tokens: DdTokens,
    arabic: Boolean,
    drug: ChosenDrug?,
    profile: ProfileLookup?,
    levelFilter: InteractionLevel?,
    onFilter: (InteractionLevel?) -> Unit,
    listQuery: String,
    onListQuery: (String) -> Unit,
    listOpen: Boolean,
    onToggleList: () -> Unit,
    onChangeDrug: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpen: (InteractionPartner) -> Unit,
    wide: Boolean,
    pairSecond: ChosenDrug? = null,
    pairState: PairCheck? = null,
    pairBusy: Boolean = false,
    onPickPair: (ChosenDrug) -> Unit = {},
    onClearPair: () -> Unit = {},
    onOpenPair: (InteractionPartner) -> Unit = {},
) {
    val loaded = (profile as? ProfileLookup.Loaded)?.profile
    // One canonical set: the distinct partners, each at its worst recorded grade. The ring, the
    // breakdown line, the count pill and the list all count from this set, so the grades on the card
    // add up to the number it prints (owner, 18 Dec 2026). A product's own ingredients are already
    // gone by the time the profile arrives.
    val distinct = remember(loaded) { partnerRows(loaded?.partners.orEmpty(), null, "") }
    val counts = countsByLevel(distinct.map { it.severity })
    val total = distinct.size
    val rows = remember(distinct, levelFilter, listQuery) {
        partnerRows(distinct, levelFilter, listQuery)
    }

    when {
        profile == null -> DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "جاري قراءة ملف التداخلات…" else "Reading the interaction file…",
                style = ddSt(12f, FontWeight.SemiBold, tokens.textSecondary),
            )
        }

        profile is ProfileLookup.NotInstalled -> DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "ملف التداخلات غير منزّل على هذا الهاتف بعد، فلا توجد قاعدة نقرأ منها."
                else "The interactions file is not on this phone yet, so there is no record to read.",
                style = ddSt(12f, FontWeight.SemiBold, tokens.textPrimary, lh = 18f),
            )
            Spacer(Modifier.height(8.dp))
            DdQuietButton(if (arabic) "فتح صفحة التحديثات" else "Open Updates", tokens, onClick = onOpenUpdates, ink = tokens.brand, minHeight = 34.dp, radius = 14.dp)
        }

        profile is ProfileLookup.Failed -> DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "تعذرت قراءة ملف التداخلات على هذا الهاتف." else "The interaction file could not be read on this phone.",
                style = ddSt(12f, FontWeight.SemiBold, tokens.textPrimary, lh = 18f),
            )
            Spacer(Modifier.height(4.dp))
            Text(profile.message, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary))
        }

        // Not a failure: the product is not in the medicines catalogue the interaction file is keyed
        // against (a cosmetic, a device, or a row the pack no longer carries). The tool stays usable
        // and says which of the two it is (his report of 23 Dec 2026).
        profile is ProfileLookup.NoData -> DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "مفيش بيانات تداخلات للمنتج ده." else "No interaction data for this product.",
                style = ddSt(12f, FontWeight.SemiBold, tokens.textPrimary, lh = 18f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "ملف التداخلات مربوط بأدوية الكاتالوج، والمنتج ده مش منها."
                else "The interaction file covers the medicines catalogue, and this product is not part of it.",
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
            )
        }

        loaded == null -> Unit

        else -> {
            val hero: @Composable () -> Unit = {
                HeroCard(
                    tokens = tokens,
                    arabic = arabic,
                    profile = loaded,
                    counts = counts,
                    total = total,
                    onOpenWorst = { onOpen(it) },
                )
            }
            val grid: @Composable () -> Unit = {
                LevelGrid(
                    tokens = tokens,
                    arabic = arabic,
                    counts = counts,
                    total = total,
                    selected = levelFilter,
                    onFilter = onFilter,
                )
            }
            val list: @Composable () -> Unit = {
                PartnerList(
                    tokens = tokens,
                    arabic = arabic,
                    profile = loaded,
                    rows = rows,
                    total = total,
                    filter = levelFilter,
                    onFilter = onFilter,
                    listQuery = listQuery,
                    onListQuery = onListQuery,
                    listOpen = listOpen,
                    onToggleList = onToggleList,
                    onOpen = onOpen,
                )
            }
            // The pair check, above the list and below the summary. It answers the question the
            // single-drug list cannot - what the file says about this medicine and a second one -
            // and it used to sit under that list, which on a product with 1,046 recorded pairs is
            // 1,046 rows below the fold: he reported that the tool only lists one medicine's records
            // and that there is no way to ask about a pair (his verdicts on 1.0.61, 22 Dec 2026).
            // Nothing it replaces: the list keeps its own pairs, this card sits above them.
            val pair: @Composable () -> Unit = {
                PairCheckCard(
                    tokens = tokens,
                    arabic = arabic,
                    drug = drug ?: ChosenDrug(loaded.productId, loaded.productName),
                    second = pairSecond,
                    state = pairState,
                    busy = pairBusy,
                    onPick = onPickPair,
                    onClear = onClearPair,
                    onOpen = onOpenPair,
                )
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        hero(); pair(); grid()
                    }
                    Column(Modifier.weight(1f)) { list() }
                }
            } else {
                hero()
                Spacer(Modifier.height(IX_CARD_GAP))
                pair()
                Spacer(Modifier.height(IX_CARD_GAP))
                grid()
                // The grid's own rows are IX_CARD_GAP apart, and the card under it was flush
                // against the last row, so the space below "Not graded" was not the space above
                // it. One gap, used everywhere the cards stack (owner, IMG_2650, 18 Dec 2026).
                Spacer(Modifier.height(IX_CARD_GAP))
                list()
            }

            // Coverage, in the product's own terms: what the file covers and what it does not.
            Spacer(Modifier.height(IX_CARD_GAP))
            CoverageCard(tokens = tokens, arabic = arabic, profile = loaded)
        }
    }
}

/** The one vertical gap between the cards on this screen, so the rhythm is a single value. */
private val IX_CARD_GAP = 12.dp

/**
 * The pair check: the medicine on screen plus a second one the reader picks, answered from the same
 * file the single-drug list above is read from (his voice note, 21 Dec 2026).
 *
 * It replaces nothing. This product's own recorded pairs stay exactly where they were; this answers
 * the one question that list cannot - what the file records between two medicines the reader holds.
 * When the file records no pair, the card says that and nothing more: an absent entry is not a
 * statement that combining the two is safe.
 */
@Composable
private fun PairCheckCard(
    tokens: DdTokens,
    arabic: Boolean,
    drug: ChosenDrug,
    second: ChosenDrug?,
    state: PairCheck?,
    busy: Boolean,
    onPick: (ChosenDrug) -> Unit,
    onClear: () -> Unit,
    onOpen: (InteractionPartner) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ShownSuggestion>>(emptyList()) }
    var summaries by remember { mutableStateOf<Map<Long, RowInteractionSummary>>(emptyMap()) }
    var searching by remember { mutableStateOf(false) }

    // The second medicine is searched exactly the way the first one was: the phone's own index,
    // offline, with the same rows and the same counts. No second search path to keep in step.
    LaunchedEffect(pickOpen, query, arabic) {
        val q = query.trim()
        if (!pickOpen || q.length < 2) {
            results = emptyList(); summaries = emptyMap(); searching = false
            return@LaunchedEffect
        }
        searching = true
        try {
            delay(300)
            val r = try {
                loadCatalogResults(q, null, localContext = ctx)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            val rows = if (r is Resource.Success) {
                shownSuggestions(ctx, r.data.filter { com.younes.pharmadex.CategoryLabels.isDrugDepartment(it.category) }.take(6), arabic)
            } else {
                emptyList()
            }
            results = rows
            summaries = rows.mapNotNull { hit ->
                val rn = hit.row.rowNo.takeIf { it > 0L } ?: return@mapNotNull null
                ClinicalReference.interactionSummary(rn, ctx, hit.row.productId)?.let { rn to it }
            }.toMap()
        } finally {
            searching = false
        }
    }

    fun pick(shown: ShownSuggestion) {
        onPick(ChosenDrug(shown.row.rowNo, shown.name, shown.strength, shown.form, shown.row.productId))
        pickOpen = false
        query = ""
    }

    DdCard(tokens = tokens, radius = 20.dp, padding = 14.dp) {
        Text(
            if (arabic) "تحقّق من زوج دوائين" else "Check a pair",
            style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            if (arabic) "أضف دواءً ثانيًا لتعرف ما يسجّله الملف بينه وبين " + drug.name + "."
            else "Add a second medicine to see what the file records between it and " + drug.name + ".",
            style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
        )

        if (second == null) {
            Spacer(Modifier.height(10.dp))
            DdQuietButton(
                if (pickOpen) (if (arabic) "إغلاق البحث" else "Close the search")
                else (if (arabic) "إضافة الدواء الثاني" else "Add the second medicine"),
                tokens,
                onClick = { pickOpen = !pickOpen; query = "" },
                ink = tokens.brand,
            )
        } else {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(second.name, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary))
                    val sub = listOfNotNull(
                        second.strength?.takeIf { it.isNotBlank() },
                        second.form?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(sub, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary))
                    }
                }
                DdQuietButton(
                    if (arabic) "تغيير" else "Change",
                    tokens,
                    onClick = { onClear(); pickOpen = true; query = "" },
                    ink = tokens.brand,
                )
            }
            Spacer(Modifier.height(10.dp))
            when {
                busy || state == null -> Text(
                    if (arabic) "جاري قراءة الزوج…" else "Reading the pair…",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textSecondary),
                )

                state is PairCheck.Found -> {
                    val partner = state.partner
                    val level = InteractionLevel.of(partner.severity)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DdPill(level.title(arabic), level.tint().copy(alpha = 0.14f), level.tint())
                        Spacer(Modifier.width(8.dp))
                        Text(
                            partnerName(partner, arabic),
                            style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        (if (arabic) "بين " else "Between ") + drug.name + " + " + second.name +
                            (state.otherIngredientName.takeIf { it.isNotBlank() }?.let {
                                (if (arabic) " (المادة: " else " (substance: ") + it + ")"
                            } ?: ""),
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                    // The grade exactly as the file wrote it, whenever that is not already the word on
                    // the pill. The pill is the screen's own vocabulary; this line is the source's -
                    // read in the screen's own language, so an English page never prints the Arabic
                    // word the row happens to carry (QA round on 1.0.119, 24 Dec 2026).
                    if (!partner.severity.equals(level.title(arabic), ignoreCase = true)) {
                        val sourceGrade = if (arabic) partner.severity else {
                            val mapped = InteractionLevel.of(partner.severity)
                            if (mapped == InteractionLevel.UNKNOWN) partner.severity else mapped.title(false)
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            (if (arabic) "الدرجة كما يسجّلها الملف: " else "Grade as the file records it: ") + sourceGrade,
                            style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        partner.mechanism ?: if (arabic) "لا يوجد نص في المصدر." else "No text in the source.",
                        style = ddSt(11.5f, FontWeight.Medium, tokens.textPrimary, lh = 17f),
                    )
                    // The wording is the source's own; when it was written in the other language the
                    // card marks it rather than hiding the pair (main, 19 Dec 2026).
                    val rowLang = partner.textLang?.lowercase()
                    val otherLang = when {
                        rowLang == null || rowLang.isBlank() -> false
                        arabic -> !rowLang.startsWith("ar")
                        else -> rowLang.startsWith("ar")
                    }
                    if (otherLang) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (arabic) "النص الأصلي (" + (if (rowLang!!.startsWith("ar")) "عربي" else "إنجليزي") + ")"
                            else "Original text (" + (if (rowLang!!.startsWith("ar")) "Arabic" else "English") + ")",
                            style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                        )
                    }
                    if (state.reversed) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (arabic) "الملف يسجّل هذا الزوج من جهة الدواء الثاني."
                            else "The file records this pair from the second medicine's side.",
                            style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DdQuietButton(
                        if (arabic) "تفاصيل التداخل" else "Interaction details",
                        tokens,
                        onClick = { onOpen(partner) },
                        ink = tokens.brand,
                    )
                }

                state is PairCheck.NoEntry -> Text(
                    if (arabic) "الملف لا يسجّل زوجًا بين هاتين المادتين. هذا ليس حكمًا بأن جمعهما آمن."
                    else "The file records no pair between these two substances. That is not a claim that combining them is safe.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )

                state is PairCheck.SameProduct -> Text(
                    if (arabic) "ده نفس الدواء، مش دواءين — فمفيش زوج تداخل تقرأه."
                    else "This is the same medicine, not two, so there is no interaction pair to read.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )

                state is PairCheck.NoIngredient -> Text(
                    if (arabic) "أحد الدوائين غير مرتبط بمادة فعالة في الملف، فلا يوجد زوج نقرأه."
                    else "One of the two medicines has no active substance linked in the file, so there is no pair to read.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )

                state is PairCheck.NotInstalled -> Text(
                    if (arabic) "ملف التداخلات غير منزّل على هذا الهاتف بعد، فلا توجد قاعدة نقرأ منها."
                    else "The interactions file is not on this phone yet, so there is no record to read.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )

                state is PairCheck.Failed -> {
                    Text(
                        if (arabic) "تعذرت قراءة ملف التداخلات على هذا الهاتف."
                        else "The interaction file could not be read on this phone.",
                        style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(state.message, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary))
                }
            }
        }

        if (pickOpen && second == null) {
            Spacer(Modifier.height(10.dp))
            DdSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = if (arabic) "اسم الدواء الثاني" else "The second medicine's name",
                tokens = tokens,
                accent = tokens.brand,
            )
            if (searching) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) "جاري البحث…" else "Searching…",
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                )
            } else if (query.trim().length >= 2 && results.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) "لا توجد نتائج مطابقة." else "No matches.",
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                )
            }
            results.forEach { shown ->
                DdDivider(tokens)
                DrugPickRow(
                    tokens = tokens,
                    arabic = arabic,
                    shown = shown,
                    summary = summaries[shown.row.rowNo],
                    query = query.trim(),
                    onPick = { pick(shown) },
                    onPickProductId = { pid ->
                        scope.launch {
                            val rn = withContext(Dispatchers.IO) {
                                com.younes.pharmadex.data.LocalDetail.legacyRowFor(ctx, pid)
                            }
                            if (rn != null && rn > 0L) {
                                onPick(ChosenDrug(rn, shown.name, productId = pid))
                                pickOpen = false
                                query = ""
                            }
                        }
                    },
                )
            }
        }
    }
}

/** The summary card: the ring, the count, the verdict in one line, and the worst one at a tap. */
@Composable
private fun HeroCard(
    tokens: DdTokens,
    arabic: Boolean,
    profile: InteractionProfile,
    counts: Map<InteractionLevel, Int>,
    total: Int,
    onOpenWorst: (InteractionPartner) -> Unit,
) {
    // The row the reader lands on: partnerRows sorts by grade and puts a named substance above an
    // unnamed one of the same grade, so this is the most severe substance the list actually names.
    // The label says "in the list" for that reason - it never claims to be the file's maximum, and
    // it never points at a row that is not there (his QA, 21 Dec 2026).
    val worst = partnerRows(profile.partners, null, "").firstOrNull()
    val worstLevel = worst?.let { InteractionLevel.of(it.severity) }
    val contraCount = counts[InteractionLevel.CONTRAINDICATED] ?: 0
    val majorCount = counts[InteractionLevel.MAJOR] ?: 0
    val modCount = counts[InteractionLevel.MODERATE] ?: 0
    val minorPlusUnknown = (counts[InteractionLevel.MINOR] ?: 0) + (counts[InteractionLevel.UNKNOWN] ?: 0)
    val criticalCount = contraCount + majorCount
    val verdictTint = when {
        contraCount > 0 -> InteractionLevel.CONTRAINDICATED.tint()
        majorCount > 0 -> InteractionLevel.MAJOR.tint()
        modCount > 0 -> InteractionLevel.MODERATE.tint()
        total > 0 -> InteractionLevel.MINOR.tint()
        else -> tokens.emerald
    }
    DdCard(
        tokens = tokens,
        radius = 24.dp,
        padding = 16.dp,
        // Tucked under the curved header, never over the step line above it: at -28dp the card
        // covered "Step 2 of 3 · Interactions" and the label was cut in half (QA round on 1.0.119,
        // 24 Dec 2026). The step row keeps a 10dp gap, so the card may rise at most that far.
        modifier = Modifier.offset(y = (-6).dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutRing(counts = counts, total = total, tokens = tokens, arabic = arabic)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(verdictTint.copy(alpha = 0.11f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(verdictTint))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        verdictLine(counts, total, arabic, profile.partners),
                        style = ddSt(10.5f, FontWeight.ExtraBold, verdictTint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "ملخّص التداخلات المسجّلة" else "Recorded interaction summary",
                    style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                if (total > 0) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (arabic) "$criticalCount حرج/عالٍ · $modCount متوسط · $minorPlusUnknown خفيف/غير محدد"
                        else "$criticalCount critical/major · $modCount moderate · $minorPlusUnknown minor/ungraded",
                        style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary, lh = 15f),
                    )
                }
            }
        }
        if (worst != null && worstLevel != null &&
            (worstLevel == InteractionLevel.CONTRAINDICATED || worstLevel == InteractionLevel.MAJOR)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(worstLevel.tint().copy(alpha = 0.10f))
                    .clickable { onOpenWorst(worst) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(worstLevel.tint()))
                Spacer(Modifier.width(8.dp))
                Text(
                    (if (arabic) "الأشد خطورة في القائمة: " else "Most severe in the list: ") + partnerName(worst, arabic),
                    style = ddSt(11.5f, FontWeight.ExtraBold, worstLevel.tint()),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (arabic) "عرض" else "View",
                    style = ddSt(11f, FontWeight.ExtraBold, worstLevel.tint()),
                )
                PdIcon(if (arabic) PdIcons.ChevronLeft else PdIcons.ChevronRight, null, worstLevel.tint(), size = 14.dp)
            }
        }
    }
}

/** The ring: one arc per grade, and the count in the middle. Drawn, not an image. */
@Composable
private fun DonutRing(counts: Map<InteractionLevel, Int>, total: Int, tokens: DdTokens, arabic: Boolean) {
    val order = InteractionLevel.main + InteractionLevel.UNKNOWN
    // The ring is a fixed 88dp in the spec, but its centre carries a number: at 200% font a
    // fixed ring cuts the label, so the ring grows with the text (up to 1.6x) and never shrinks.
    val ringSize = 88.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.width / 2f

            // Track (full circle, so the cap type is irrelevant here).
            drawArc(
                color = tokens.recessed,
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(width = stroke),
            )

            if (total > 0) {
                val active = order.filter { (counts[it] ?: 0) > 0 }

                // Slices touch each other with no gap. Minimum slice is defined in dp
                // (arc length on the ring centre-line) so tiny slices stay visible.
                fun dpToDeg(dp: Float) = Math.toDegrees((dp.dp.toPx() / radius).toDouble()).toFloat()
                val minSweep = dpToDeg(1.5f)
                val overlap = 0.4f // hides the anti-aliasing hairline between neighbours

                var start = -90f
                for (level in active) {
                    val n = counts[level] ?: 0
                    val slot = 360f * n.toFloat() / total.toFloat()        // the slice's true share
                    val sweep = if (active.size == 1) 360f
                                else slot.coerceAtLeast(minSweep) + overlap
                    drawArc(
                        color = level.tint(),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        // Butt caps: round caps extend every arc by stroke/2 on both ends
                        // (~6 degrees here), which is what made neighbouring colours collide.
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    start += slot
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DdLtr {
                Text(
                    total.toString(),
                    style = ddSt(20f, FontWeight.ExtraBold, tokens.textPrimary),
                )
            }
            Text(
                // One row is one partner substance, and this ring counts rows. The product tile counts
                // substance pairs, which is a different measure: each label now names its own
                // (main, 26 Dec 2026).
                if (arabic) "مادة" else "substances",
                style = ddSt(9f, FontWeight.Bold, tokens.textSecondary),
            )
        }
    }
}

/** The 2x2 grid of grades, and the fifth grade as its own full-width row. */
@Composable
private fun LevelGrid(
    tokens: DdTokens,
    arabic: Boolean,
    counts: Map<InteractionLevel, Int>,
    total: Int,
    selected: InteractionLevel?,
    onFilter: (InteractionLevel?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(IX_CARD_GAP)) {
        val main = InteractionLevel.main
        for (pair in main.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(IX_CARD_GAP), modifier = Modifier.fillMaxWidth()) {
                for (level in pair) {
                    LevelCard(
                        tokens = tokens,
                        arabic = arabic,
                        level = level,
                        count = counts[level] ?: 0,
                        total = total,
                        selected = selected == level,
                        onClick = { onFilter(if (selected == level) null else level) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        val unknown = counts[InteractionLevel.UNKNOWN] ?: 0
        val unknownPct = percentOf(unknown, total)
        Row(
            Modifier
                .fillMaxWidth()
                .alpha(if (unknown == 0) 0.55f else 1f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (selected == InteractionLevel.UNKNOWN) InteractionLevel.UNKNOWN.tint().copy(alpha = 0.10f)
                    else tokens.panel,
                )
                .border(
                    if (selected == InteractionLevel.UNKNOWN) 1.5.dp else 1.dp,
                    if (selected == InteractionLevel.UNKNOWN) InteractionLevel.UNKNOWN.tint().copy(alpha = 0.48f) else tokens.cardBorder,
                    RoundedCornerShape(16.dp),
                )
                .clickable { onFilter(if (selected == InteractionLevel.UNKNOWN) null else InteractionLevel.UNKNOWN) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(InteractionLevel.UNKNOWN.gradient())),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.ShieldQuestion, null, Color.White, size = 18.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "غير محددة" else "Not graded",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                Text(
                    if (arabic) "تداخل مسجّل دون تصنيف شدة في المصدر، وليس آمنًا." else "Recorded without a grade in the source. That is not the same as safe.",
                    style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DdLtr {
                    Text("$unknownPct%", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(InteractionLevel.UNKNOWN.tint().copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    DdLtr {
                        Text(unknown.toString(), style = ddSt(13f, FontWeight.ExtraBold, InteractionLevel.UNKNOWN.tint()))
                    }
                }
            }
        }
        if (selected != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (arabic) "القائمة مصفّاة على درجة واحدة." else "The list is filtered to one grade.",
                    style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                )
                Spacer(Modifier.weight(1f))
                DdQuietButton(
                    (if (arabic) "إظهار الكل (" else "Show all (") + total.toString() + ")",
                    tokens,
                    onClick = { onFilter(null) },
                    ink = tokens.brand,
                )
            }
        }
    }
}

@Composable
private fun LevelCard(
    tokens: DdTokens,
    arabic: Boolean,
    level: InteractionLevel,
    count: Int,
    total: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pct = percentOf(count, total)
    Column(
        modifier
            .alpha(if (count == 0) 0.50f else 1f)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) level.tint().copy(alpha = 0.10f) else tokens.panel)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) level.tint().copy(alpha = 0.50f) else tokens.cardBorder,
                RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(level.gradient()))
                    .drawBehind {
                        drawCircle(
                            color = level.tint().copy(alpha = 0.24f),
                            radius = size.maxDimension * 0.62f,
                            center = Offset(size.width / 2f, size.height / 2f),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    when (level) {
                        InteractionLevel.CONTRAINDICATED -> PdIcons.ShieldX
                        InteractionLevel.MAJOR -> PdIcons.ShieldAlert
                        InteractionLevel.MODERATE -> PdIcons.AlertCircle
                        InteractionLevel.MINOR -> PdIcons.Info
                        InteractionLevel.UNKNOWN -> PdIcons.ShieldQuestion
                    },
                    null,
                    Color.White,
                    size = 26.dp,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                DdLtr {
                    Text(
                        count.toString(),
                        style = ddSt(24f, FontWeight.ExtraBold, if (count > 0) level.tint() else tokens.textSecondary),
                    )
                }
                DdLtr {
                    Text(pct.toString() + "%", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(level.title(arabic), style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 1)
        Text(level.hint(arabic), style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary), maxLines = 1)
        // The tile used to draw its own short segment here: a fraction of the tile's width, so it
        // read as a bar that had been cut off. The share is now drawn once, edge to edge, in the
        // summary card above; the tile keeps the number and the grade, not a second scale.
    }
}

/** The combobox: one card, one search field, hairline rows, and the reason before the tap. */
@Composable
private fun PartnerList(
    tokens: DdTokens,
    arabic: Boolean,
    profile: InteractionProfile,
    rows: List<InteractionPartner>,
    /** Every distinct partner, before the level filter and the search narrow the list. */
    total: Int,
    filter: InteractionLevel?,
    onFilter: (InteractionLevel?) -> Unit,
    listQuery: String,
    onListQuery: (String) -> Unit,
    listOpen: Boolean,
    onToggleList: () -> Unit,
    onOpen: (InteractionPartner) -> Unit,
) {
    // The container at 18, as he approved on 29 Dec 2026, so it stays one step outside the 17 of
    // the cards it holds.
    DdCard(tokens = tokens, radius = 18.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (arabic) "المواد المتداخلة" else "Interacting substances",
                style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.weight(1f),
            )
            DdPill(
                // The total, not the filtered count: the grades on the card above add up to this.
                if (arabic) "$total دواء" else "$total",
                background = tokens.brand.copy(alpha = 0.10f),
                foreground = tokens.brand,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.recessed)
                    .border(1.dp, tokens.recessedBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleList),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    if (listOpen) PdIcons.ChevronDown else PdIcons.ChevronLeft,
                    if (arabic) "طي القائمة" else "Collapse",
                    tokens.textSecondary,
                    size = 14.dp,
                )
            }
        }
        if (filter != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DdPill(
                    filter.title(arabic),
                    background = filter.tint().copy(alpha = 0.14f),
                    foreground = filter.tint(),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    // How many of the total survive the filter, so the pill above and this list
                    // never look like they disagree.
                    if (arabic) "${rows.size} من $total" else "${rows.size} of $total",
                    style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary),
                )
                Spacer(Modifier.weight(1f))
                DdQuietButton(if (arabic) "إلغاء" else "Clear", tokens, onClick = { onFilter(null) }, ink = tokens.brand)
            }
        }
        if (!listOpen) return@DdCard
        Spacer(Modifier.height(10.dp))
        DdSearchField(
            value = listQuery,
            onValueChange = onListQuery,
            placeholder = if (arabic) "اكتب أول أحرف الدواء المتداخل…" else "Type the start of the interacting drug…",
            tokens = tokens,
            accent = tokens.brand,
        )
        if (rows.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "لا شيء يطابق هذه التصفية في القائمة." else "Nothing in the list matches this filter.",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary, lh = 16f),
            )
            return@DdCard
        }
        // A LazyColumn, not a Column: tacrolimus has 444 distinct partners, and composing all of
        // them on every open is a real cost on a low-end phone. Every row is still reachable - the
        // list scrolls inside the card - and the page around it keeps its own scroll. The height cap
        // is what makes a lazy list legal inside a vertically scrolling page.
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
        ) {
            // The key must be unique by construction: `partnerRows` folds on ingredient and
            // withinProduct together, so the same ingredient can appear twice with different flags.
            itemsIndexed(rows, key = { _, p -> p.ingredientId + "|" + p.withinProduct }) { index, partner ->
                // Each partner is its own card now, so the divider between them is gone and the gap
                // does the separating (his 29 Dec 2026 approval).
                if (index > 0) Spacer(Modifier.height(6.dp))
                PartnerRow(
                    tokens = tokens,
                    arabic = arabic,
                    partner = partner,
                    query = listQuery.trim(),
                    onOpen = { onOpen(partner) },
                )
            }
        }
    }
}

@Composable
private fun PartnerRow(
    tokens: DdTokens,
    arabic: Boolean,
    partner: InteractionPartner,
    query: String,
    onOpen: () -> Unit,
) {
    val level = InteractionLevel.of(partner.severity)
    val spacing = statedSpacingHours(partner.management)
    // The result card, to the sheet he approved on 29 Dec 2026: the severity plate in the image
    // slot, the severity pill in the trailing cell, and the line in a strip across the bottom of the
    // card. The card carries the grade at low strength the way the sheet draws it, so the list reads
    // by severity before it reads by name, and the divider that used to sit between partners is gone
    // because the gap between cards does that job now.
    //
    // The sheet also draws a strength badge and a "form | one active substance" line beside the
    // name. Neither is on this row's data: a partner here is a substance, and the pack carries no
    // strength and no dosage form for a substance. Those two are left out rather than invented.
    val bigFont = LocalDensity.current.fontScale > 1.3f
    val tint = level.tint()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(tokens.card)
            .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(17.dp))
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(level.gradient())),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(
                    when (level) {
                        InteractionLevel.CONTRAINDICATED -> PdIcons.ShieldX
                        InteractionLevel.MAJOR -> PdIcons.ShieldAlert
                        InteractionLevel.MODERATE -> PdIcons.AlertCircle
                        InteractionLevel.MINOR -> PdIcons.Info
                        InteractionLevel.UNKNOWN -> PdIcons.ShieldQuestion
                    },
                    null,
                    Color.White,
                    size = 20.dp,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    highlightMatch(partnerName(partner, arabic), query),
                    style = ddSt(15.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // At 200% font the pill and the name compete for one line and the name loses: it came
                // out as "Amioda...". The pill lives in the trailing cell now, but a large font still
                // cannot share that line with the name, so there it moves under the name instead.
                if (bigFont) {
                    Spacer(Modifier.height(3.dp))
                    DdPill(
                        level.title(arabic),
                        background = tint.copy(alpha = 0.14f),
                        foreground = tint,
                    )
                }
            }
            if (!bigFont) {
                Spacer(Modifier.width(8.dp))
                DdPill(
                    level.title(arabic),
                    background = tint.copy(alpha = 0.14f),
                    foreground = tint,
                )
            }
        }
        val reason = partner.mechanism?.trim()?.takeIf { it.isNotEmpty() }
        // A sentence lifted from one product's label can name that product: the aspirin row for
        // Panadol Advance reads "Concomitant use of COMBOGESIC and analgesic doses of aspirin..."
        // (his morning item, still there in 1.0.58, and still there in 1.0.61 behind a caveat line).
        // A caveat above a sentence that names another product does not fix it: the row stops
        // quoting the label entirely and says where the words come from instead. The sentence is
        // not rewritten and is not lost - the detail sheet still carries it, with its source note
        // (his verdicts on 1.0.61, 22 Dec 2026).
        val labelText = partner.evidenceLevel?.equals("label-derived", ignoreCase = true) == true
        val reasonLine = reason?.takeIf { !labelText }?.let { r ->
            if (r.length > 90) r.take(90) + "…" else r
        }
        val labelLine = if (labelText) {
            if (arabic) "مسجّل من نشرة منتج — النص الكامل بالداخل" else "From a product label - the wording is inside"
        } else null
        val line = when {
            spacing != null -> (if (arabic) "فصل " else "separate ") +
                spacing.toString() + (if (arabic) " ساعات على الأقل" else " hours at least")
            labelLine != null -> labelLine
            reasonLine != null -> reasonLine
            partner.withinProduct -> if (arabic) "بين مكوّنات هذا المستحضر نفسه" else "Between this product's own substances"
            else -> if (arabic) "مسجّل في الملف بدون سبب مذكور" else "Recorded, with no reason stated"
        }
        // A row whose sentence is in the other language says so on the list too, with the same
        // words the detail card uses. Before this the Arabic paragraph appeared under an English
        // name with no label at all, so it read as the app's own wording (QA round on 1.0.177,
        // 26 Dec 2026).
        val rowLang = partner.textLang?.lowercase()
        val otherLang = !rowLang.isNullOrBlank() &&
            (if (arabic) !rowLang.startsWith("ar") else rowLang.startsWith("ar"))
        val langTag = if (otherLang) {
            if (arabic) "النص الأصلي (" + (if (rowLang!!.startsWith("ar")) "عربي" else "إنجليزي") + ")"
            else "Original text (" + (if (rowLang!!.startsWith("ar")) "Arabic" else "English") + ")"
        } else null
        Row(
            Modifier.fillMaxWidth().background(tint.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PdIcon(PdIcons.Info, null, tint, size = 12.dp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                if (langTag != null) {
                    Text(langTag, style = ddSt(9f, FontWeight.Bold, tint))
                    Spacer(Modifier.height(1.dp))
                }
                Text(line, style = ddSt(10f, FontWeight.Medium, tint, lh = 14f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** What the file covers for this product, and what it does not. Never a zero that means nothing. */
@Composable
private fun CoverageCard(tokens: DdTokens, arabic: Boolean, profile: InteractionProfile) {
    DdCard(tokens = tokens, radius = 20.dp, padding = 14.dp) {
        Text(
            if (arabic) "ما يغطيه الملف لهذا المستحضر" else "What the file covers for this product",
            style = ddSt(11.5f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        Spacer(Modifier.height(6.dp))
        when {
            profile.ingredientCount == 0 -> {
                Text(
                    if (arabic) "لا يوجد ربط لمادة فعالة على هذا المستحضر في الملف، فلا يوجد ما يُقارن بقاعدة التداخلات. هذا نقص في البيانات وليس نتيجة، ولا يعني أن المستحضر بلا مادة فعالة."
                    else "No active ingredient is linked to this product in the file, so there is nothing to compare with the interaction data. That is a gap in our data, not a result, and it does not mean the product has no active substance.",
                    style = ddSt(11f, FontWeight.Medium, tokens.accentLookalike, lh = 17f),
                )
                gapReasonLine(profile.gapReason, arabic)?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary, lh = 15f))
                }
            }
            !profile.hasCoverage -> {
                Text(
                    if (arabic) "المواد الفعالة لهذا المستحضر (" + profile.ingredientCount.toString() + ") ليست في ملف التداخلات، فلا يوجد سجل له. هذا عدم شمول، وليس نتيجة."
                    else "This product's active substances (" + profile.ingredientCount.toString() + ") are not in the interaction file, so nothing is recorded for it. That is non-coverage, not a result.",
                    style = ddSt(11f, FontWeight.Medium, tokens.accentLookalike, lh = 17f),
                )
                profile.checkedNone.firstOrNull()?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        (if (arabic) "سُجّل في الملف أنه فُحص ولم يوجد له سجل: " else "The file records this as checked with no entry: ") + partnerNameOf(it, arabic),
                        style = ddSt(10f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                }
            }
            else -> {
                DdLtr {
                    Text(
                        profile.coveredCount.toString() + " / " + profile.ingredientCount.toString(),
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.emerald),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) "مادة فعالة من مواد هذا المستحضر لها سجل في ملف التداخلات. غياب السجل عن مادة أخرى ليس تأكيدًا لسلامتها."
                    else "of this product's active substances have a record in the interaction file. A substance with no record is not thereby confirmed safe.",
                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 16f),
                )
            }
        }
        if (profile.attribution.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            DdDivider(tokens)
            Spacer(Modifier.height(6.dp))
            Text(
                if (arabic) "المصدر (بالإنجليزية كما ورد): " + com.younes.pharmadex.ltrRun(profile.attribution)
                else "Source: " + profile.attribution,
                style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
            )
        }
    }
}

/** Step 3: one interaction, in full, with the one action the data can actually back. */
@Composable
private fun InteractionDetailSheet(
    tokens: DdTokens,
    arabic: Boolean,
    drug: ChosenDrug?,
    partner: InteractionPartner,
    onDismiss: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.panel,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        InteractionDetailSheetBody(tokens, arabic, drug, partner, onOpenReminders)
    }
}

/**
 * The sheet's own content, kept out of the sheet window.
 *
 * A ModalBottomSheet is a dialog with its own window, and a font scale set on the page does not reach
 * that window - the 200% frame of this sheet came out byte-identical to the 100% one. Separating the
 * body lets a frame render the real content at any font scale, while the sheet itself still draws it
 * inside the window in the app.
 */
@Composable
internal fun InteractionDetailSheetBody(
    tokens: DdTokens,
    arabic: Boolean,
    drug: ChosenDrug?,
    partner: InteractionPartner,
    onOpenReminders: () -> Unit,
) {
    val level = InteractionLevel.of(partner.severity)
    val clipboard = LocalClipboardManager.current
    val handler = androidx.compose.ui.platform.LocalUriHandler.current
    val spacing = statedSpacingHours(partner.management)
    var copied by remember(partner) { mutableStateOf(false) }
    Column(
            Modifier
                .fillMaxWidth()
                // The sheet caps its own height and the body scrolls inside it. The cap is in dp, so
                // at 200% font it cut the primary action off the first screen; it grows with the text.
                .heightIn(max = if (LocalDensity.current.fontScale > 1.3f) 980.dp else 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            // The grade's colour, in the sheet's header: a strip across the top and a tinted band
            // behind the icon, the grade pill and the name. It used to be white on white, so the one
            // thing a person needs first - how serious this is - was carried by a small pill alone.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(level.gradient())),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(level.tint().copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(level.gradient())),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(
                        when (level) {
                            InteractionLevel.CONTRAINDICATED -> PdIcons.ShieldX
                            InteractionLevel.MAJOR -> PdIcons.ShieldAlert
                            InteractionLevel.MODERATE -> PdIcons.AlertCircle
                            InteractionLevel.MINOR -> PdIcons.Info
                            InteractionLevel.UNKNOWN -> PdIcons.ShieldQuestion
                        },
                        null,
                        Color.White,
                        size = 26.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    DdPill(
                        level.title(arabic),
                        background = level.tint().copy(alpha = 0.14f),
                        foreground = level.tint(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        partnerName(partner, arabic),
                        style = ddSt(16f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (partner.withinProduct && partner.ownIngredientName != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (arabic) "بين مكوّنات هذا المستحضر نفسه" else "Between this product's own substances",
                            style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            DdLtr {
                Text(
                    listOfNotNull(
                        realName(partner.ownIngredientName),
                        realName(partner.nameEn) ?: realName(partner.nameAr),
                    ).joinToString("  ↔  "),
                    style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                    maxLines = 2,
                )
            }

            Spacer(Modifier.height(14.dp))
            DdCard(tokens = tokens, radius = 18.dp, padding = 14.dp) {
                Text(
                    if (arabic) "الآلية والأثر السريري" else "Mechanism and clinical effect",
                    style = ddSt(10.5f, FontWeight.ExtraBold, level.tint()),
                )
                // The sentence is the source's own text for this pair, and it often names one of the
                // two products (the acetylsalicylic-acid row carries the COMBOGESIC wording). Saying
                // so is the honest fix: the text is not rewritten, and the reader is not left
                // thinking the app wrote it about the pair in front of them (his QA, 21 Dec 2026).
                // Naming the pair in the label is the point: the sentence below is the source's own
                // text for these two substances and it is often written around one of them by name,
                // so a reader who sees "COMBOGESIC" on an aspirin + paracetamol row is owed the
                // reason on the same card, not a footnote (his QA, 21 Dec 2026).
                Spacer(Modifier.height(2.dp))
                Text(
                    text = (if (arabic) "نص المصدر لزوج " else "The source's own text for the pair ") +
                        partnerName(partner, arabic) +
                        (partner.ownIngredientName?.let { (if (arabic) " + " else " + ") + it } ?: "") +
                        (if (arabic) "، وقد يذكر أحد المنتجين بالاسم." else ", which may name one of the two products."),
                    style = ddSt(10f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    // An empty text in the source is a fact about the source, not a broken panel.
                    // It says so in the same words everywhere (main, 20 Dec 2026), so the reader never
                    // has to guess whether the screen failed to load or the file simply has nothing.
                    partner.mechanism ?: if (arabic) "لا يوجد نص في المصدر." else "No text in the source.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textPrimary, lh = 19f),
                )
                // DDInter ships a severity-level definition, not a sentence written for this pair.
                // The line says so rather than letting the reader take it as a description.
                if (partner.evidenceLevel.equals("label-derived", ignoreCase = true)) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "الجملة منقولة من نشرة منتج معيّن (DailyMed)، وقد يظهر في نصها اسم ذلك المنتج وليس اسم الدواء الذي تفتحه."
                        else "This sentence is quoted from a specific product's label (DailyMed). The label's own product name may appear in it, and it is not the medicine you are viewing.",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                }
                if (partner.evidenceLevel == "ddinter2.0-level-definition") {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (arabic) "تعريف الدرجة من المصدر (DDInter 2.0)، وليس وصفًا خاصًا بهذا الزوج."
                        else "Source level definition (DDInter 2.0), not a description of this pair.",
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                }
                // The label-derived rows carry the same sentence in both fields, so the card printed
                // it twice on one card (his verdicts on 1.0.62, 22 Dec 2026). Once is enough: the
                // second block is skipped when it would repeat the first word for word.
                val mechText = partner.mechanism?.trim().orEmpty()
                val mgmtText = partner.management?.trim().orEmpty()
                if (!(mgmtText.isNotEmpty() && mgmtText == mechText)) {
                Spacer(Modifier.height(10.dp))
                DdDivider(tokens)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (arabic) "التصرّف الموصى به" else "Recommended handling",
                    style = ddSt(10.5f, FontWeight.ExtraBold, tokens.emerald),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    partner.management ?: if (arabic) "لا يوجد نص في المصدر."
                    else "No text in the source.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textPrimary, lh = 19f),
                )
                }
                // The wording is the source's own. When the source wrote it in another language, the
                // card says so instead of dropping the row: hiding a clinical interaction is worse
                // than showing it in the language the file has (main, 19 Dec 2026).
                val rowLang = partner.textLang?.lowercase()
                val otherLang = when {
                    rowLang == null || rowLang.isBlank() -> false
                    arabic -> !rowLang.startsWith("ar")
                    else -> rowLang.startsWith("ar")
                }
                if (otherLang) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "النص الأصلي (" + (if (rowLang!!.startsWith("ar")) "عربي" else "إنجليزي") + ")"
                        else "Original text (" + (if (rowLang!!.startsWith("ar")) "Arabic" else "English") + ")",
                        style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                    )
                }
            }

            // The interval, only when the sentence states one number. The sentence is quoted under
            // the button either way, so the reader always sees the wording the number came from.
            if (spacing != null) {
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.emeraldSurface)
                        .border(1.dp, tokens.emeraldBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PdIcon(PdIcons.DoseClock, null, tokens.emerald, size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (arabic) "فصل زمني " + spacing.toString() + " ساعات" else "Separate by " + spacing.toString() + " hours",
                            style = ddSt(12f, FontWeight.ExtraBold, tokens.emerald),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        spacingSentence(partner.management).orEmpty(),
                        style = ddSt(10.5f, FontWeight.Medium, tokens.textPrimary, lh = 16f),
                    )
                }
            }

            // The owner's spec puts a green "safer alternative" bar here. It is deliberately absent:
            // an interaction partner is an active substance, not a product, and the app's alternatives
            // feature is per product - there is no product id to hand that screen from this row, and
            // the pair data names no substitute at all. The one thing that would fill this slot today
            // is invented advice, so the slot stays empty until a product-level alternatives read for
            // the partner's own products exists. Do not fill it with a guess.
            Spacer(Modifier.height(12.dp))
            val actionLabel = if (spacing != null) {
                if (arabic) "جدولة فصل زمني (" + spacing.toString() + " ساعات) في التنبيهات"
                else "Schedule a " + spacing.toString() + "-hour gap in Alerts"
            } else {
                if (arabic) "نسخ ملخص التداخل" else "Copy the interaction summary"
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.brand)
                    .clickable {
                        clipboard.setText(AnnotatedString(detailSummaryText(drug, partner, arabic, spacing)))
                        copied = true
                        if (spacing != null) onOpenReminders()
                    }
                    .padding(vertical = 13.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PdIcon(
                    if (spacing != null) PdIcons.DoseClock else PdIcons.Clipboard,
                    null,
                    Color.White,
                    size = 16.dp,
                )
                Spacer(Modifier.width(8.dp))
                // Two lines, centred: at 200% font the label "جدولة فصل زمني (2 ساعات) في التنبيهات"
                // does not fit one line and was cut mid-sentence on the screen's primary action.
                Text(
                    actionLabel,
                    style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            if (copied) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "نُسخ الملخص، والصقه في التنبيهات أو عند المراجعة."
                    else "The summary is copied; paste it into Alerts or into your notes.",
                    style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary),
                )
            }

            // Class-level warnings need a class model in the pack - a class is not a substance - not a
            // UI branch: nothing here draws one until the pack carries it (owner, 18 Dec 2026).
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (partner.lowEvidence) {
                    DdPill(
                        if (arabic) "دليل محدود" else "low evidence",
                        background = tokens.recessed,
                        foreground = tokens.textSecondary,
                        border = tokens.recessedBorder,
                    )
                }
            }
            // Only where the row carries a link. A source line with nothing behind it is worse than none.
            partner.sourceUrl?.let { url ->
                Spacer(Modifier.height(8.dp))
                DdLtr {
                    Text(
                        url,
                        style = ddSt(9.5f, FontWeight.Medium, tokens.brand),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { runCatching { handler.openUri(url) } },
                    )
                }
            }
            val codes = listOfNotNull(partner.ownCode, partner.code)
            if (codes.size >= 2) {
                Spacer(Modifier.height(10.dp))
                DdLtr {
                    Text(
                        "(" + codes.joinToString(" × ") + ")",
                        style = ddSt(9f, FontWeight.Medium, tokens.textSecondary),
                    )
                }
            }
        }
}

/**
 * The interacting substance's name, and never an empty line.
 *
 * The row carries a name in each language and either can be missing. The sheet used to print the
 * English name on an English screen with no fallback, so a row with no English name drew a blank
 * where the drug's name belongs - the sheet he opened showed the grade and the mechanism and no
 * name at all (IMG_2649, 18 Dec 2026). The chain ends at the file's own code, and if even that is
 * absent the line says the file does not name it rather than looking empty.
 */
internal fun partnerName(p: InteractionPartner, arabic: Boolean): String {
    val preferred = if (arabic) realName(p.nameAr) else realName(p.nameEn)
    val other = if (arabic) realName(p.nameEn) else realName(p.nameAr)
    val code = p.code?.takeIf { it.isNotBlank() }
    return preferred ?: other
        ?: code?.let { unregisteredLabel(arabic) + " · " + it }
        ?: unregisteredLabel(arabic)
}

/**
 * What a substance with no name in either language is called.
 *
 * The owner's instruction (18 Dec 2026): the PD-EXT codes are substances that are not in his
 * registry at all, so the row says that plainly and carries the code, rather than showing a dash.
 * Kept short because the row prints it on one line beside the grade pill.
 */
internal fun unregisteredLabel(arabic: Boolean): String =
    if (arabic) "مادة غير مسمّاة في المصدر" else "Not named in the source"

/**
 * A name the file actually carries, or null.
 *
 * 4,415 of the pack's 7,440 partner substances store an em dash in name_en instead of leaving it
 * empty, and 4,081 of those carry a real name_ar beside it - PD-EXT-0001 is "—" in English and
 * «5-هيدروكسي تريبتوفان» in Arabic (main's count, 18 Dec 2026). The screen printed the dash because
 * it read name_en and stopped. A dash is not a name: an em dash, an en dash, a hyphen or blanks all
 * count as nothing, so the fallback moves on to the language that has one.
 */
internal fun realName(v: String?): String? {
    val t = v?.trim() ?: return null
    if (t.isEmpty()) return null
    if (t.all { it == '—' || it == '–' || it == '-' || it == '_' || it == '.' }) return null
    return t
}

private fun partnerNameOf(s: com.younes.pharmadex.data.InteractionSubstance, arabic: Boolean): String =
    (if (arabic) realName(s.nameAr) ?: realName(s.nameEn) else realName(s.nameEn) ?: realName(s.nameAr))
        ?: unregisteredLabel(arabic)

/** One row per partner substance, keeping the most serious grade the file records for it. */
private fun partnerRows(
    partners: List<InteractionPartner>,
    filter: InteractionLevel?,
    query: String,
): List<InteractionPartner> {
    val q = query.trim()
    val best = LinkedHashMap<String, InteractionPartner>()
    for (p in partners) {
        val key = p.ingredientId + "|" + p.withinProduct
        val current = best[key]
        if (current == null || InteractionLevel.of(p.severity).rank > InteractionLevel.of(current.severity).rank) {
            best[key] = p
        }
    }
    return best.values
        .filter { filter == null || InteractionLevel.of(it.severity) == filter }
        .filter {
            q.isEmpty() || it.nameEn.contains(q, ignoreCase = true) ||
                (it.nameAr?.contains(q, ignoreCase = true) == true)
        }
        .sortedWith(
            compareByDescending<InteractionPartner> { InteractionLevel.of(it.severity).rank }
                // A substance the file never names is not a substance that sorts first. 148 of them
                // have no name anywhere in his source (main, 20 Dec 2026), and the old order put
                // them at the top of every list, ahead of the substances he can actually read.
                .thenBy { realName(it.nameEn) == null && realName(it.nameAr) == null }
                .thenBy { it.nameEn.lowercase() },
        )
}

/** The one-line verdict under the ring, chosen from what the file actually holds. */
internal fun verdictLine(
    counts: Map<InteractionLevel, Int>,
    total: Int,
    arabic: Boolean,
    partners: List<InteractionPartner>,
): String {
    val contra = counts[InteractionLevel.CONTRAINDICATED] ?: 0
    val major = counts[InteractionLevel.MAJOR] ?: 0
    val moderate = counts[InteractionLevel.MODERATE] ?: 0
    val minor = counts[InteractionLevel.MINOR] ?: 0
    val unknown = counts[InteractionLevel.UNKNOWN] ?: 0
    val spaced = partners.any { statedSpacingHours(it.management) != null }
    return when {
        total == 0 -> if (arabic) "لا يوجد تداخل مسجّل لهذا الدواء في الملف." else "No interaction is recorded for this medicine in the file."
        contra > 0 -> (if (arabic) "يوجد " else "") + contra.toString() +
            (if (arabic) " تداخل ممنوع الجمع" else " contraindicated")
        major > 0 -> (if (arabic) "" else "") + major.toString() +
            (if (arabic) " تداخل عالي الخطورة" else " major interactions")
        spaced -> if (arabic) "تحتاج فصلًا زمنيًا بين الجرعات" else "Some need a time gap between doses"
        moderate > 0 -> moderate.toString() + (if (arabic) " تداخل متوسط" else " moderate interactions")
        minor > 0 -> if (arabic) "تداخلات خفيفة غالبًا" else "Mostly minor interactions"
        unknown > 0 -> unknown.toString() + (if (arabic) " تداخل مسجّل دون تصنيف شدة" else " recorded without a grade")
        else -> if (arabic) "لا يوجد تداخل مسجّل" else "No interaction recorded"
    }
}

/** The search letters, marked in the name. Case-insensitive, and safe on an empty query. */
private fun highlightMatch(text: String, query: String): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val lower = text.lowercase()
    val q = query.lowercase()
    return buildAnnotatedString {
        var from = 0
        while (true) {
            val at = lower.indexOf(q, from)
            if (at < 0) { append(text.substring(from)); break }
            append(text.substring(from, at))
            withStyle(SpanStyle(background = Color(0x332663EA), fontWeight = FontWeight.ExtraBold)) {
                append(text.substring(at, at + q.length))
            }
            from = at + q.length
        }
    }
}

/** What the copy button puts on the clipboard: the pair, the grade, the action, and the source. */
private fun detailSummaryText(
    drug: ChosenDrug?,
    partner: InteractionPartner,
    arabic: Boolean,
    spacing: Int?,
): String {
    val head = if (arabic) "تداخل: " else "Interaction: "
    val lines = ArrayList<String>()
    lines.add(head + listOfNotNull(partner.ownIngredientName, partner.nameEn).joinToString(" + ") +
        " (" + partner.severity + ")")
    if (drug != null) lines.add((if (arabic) "المستحضر: " else "Product: ") + drug.name)
    partner.mechanism?.let { lines.add((if (arabic) "الأثر: " else "Effect: ") + it) }
    partner.management?.let { lines.add((if (arabic) "التصرّف: " else "Handling: ") + it) }
    if (spacing != null) {
        lines.add((if (arabic) "فصل زمني: " else "Separation: ") + spacing.toString() + (if (arabic) " ساعات" else " hours"))
    }
    lines.add(if (arabic) "المصدر: ملف التداخلات المحلي" else "Source: the local interaction file")
    return lines.joinToString("\n")
}

/**
 * Why the catalogue has no ingredient link for a product, in one plain sentence, or null when the
 * build recorded no reason. Each sentence says what is missing from our data, never anything about
 * the medicine itself.
 */
private fun gapReasonLine(reason: String?, arabic: Boolean): String? = when (reason) {
    "leaflet_names_several" -> if (arabic)
        "سبب عدم الربط: نص النشرة يسمّي أكثر من مادة في سطر التركيب، ولم نحدد أيّها المادة الفعالة."
    else "Why nothing is linked: the leaflet names more than one substance in its composition line, and we could not tell which one is the active ingredient."
    "no_leaflet" -> if (arabic)
        "سبب عدم الربط: لا يوجد نص نشرة لهذا المستحضر في الملف، فلم يكن هناك نص نربط منه."
    else "Why nothing is linked: the file holds no leaflet text for this product, so there was no text to link from."
    "leaflet_names_nothing_known" -> if (arabic)
        "سبب عدم الربط: نص النشرة يذكر مواد ليست في قائمة المواد المعروفة في الملف."
    else "Why nothing is linked: the leaflet names substances that are not in the file's list of known ingredients."
    else -> null
}
