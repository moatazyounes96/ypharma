@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
package com.younes.ypharma.ui.screens2

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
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
import androidx.compose.ui.draw.shadow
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
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.InteractionPartner
import com.younes.ypharma.data.InteractionProfile
import com.younes.ypharma.data.LabelInteraction
import com.younes.ypharma.data.ProfileLookup
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.RowInteractionSummary
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.HeaderStatusBarColor
import com.younes.ypharma.ui.theme.YpFont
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
            val hasLocalDb = com.younes.ypharma.data.DeviceDb.hasDatabase(ctx, com.younes.ypharma.data.DeviceDb.Part.Medicines) ||
                com.younes.ypharma.data.NameIndex.ready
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
            val rows = if (r is Resource.Success) shownSuggestions(ctx, r.data.take(8), arabic) else emptyList()
            results = rows
            searchError = (r as? Resource.Error)?.message
            // One cheap count per row, so a picker row carries a real number or no number at all.
            summaries = rows.mapNotNull { it.row.rowNo.takeIf { rn -> rn > 0L } }
                .distinct()
                .mapNotNull { rn -> ClinicalReference.interactionSummary(rn, ctx)?.let { rn to it } }
                .toMap()
        } finally {
            searching = false
        }
    }

    // The profile of the chosen medicine.
    LaunchedEffect(chosen?.rowNo, arabic) {
        val drug = chosen ?: run { profile = null; return@LaunchedEffect }
        InteractionsProfileOverride?.let { profile = it; return@LaunchedEffect }
        profile = null
        profile = ClinicalReference.profileForRow(drug.rowNo, ctx)
    }

    CompositionLocalProvider(LocalDetailFont provides YpFont.Cairo) {
        DdScreenFrame(
            tokens = tokens,
            header = {
                InteractionsHeader(
                    tokens = tokens,
                    arabic = arabic,
                    step = if (openPartner != null) 3 else step,
                    chosen = chosen,
                    // The mockup's subtitle names the active substance before the strength and the
                    // form. It arrives with the profile, so the header shows strength and form
                    // alone until that read lands rather than inventing a name.
                    ingredient = (profile as? ProfileLookup.Loaded)?.profile?.ingredients
                        ?.firstOrNull()?.let { partnerNameOf(it, arabic) },
                    onBack = if (step > 1) ({ step = 1 }) else null,
                    onReset = ::reset,
                )
            },
            bottomBar = { YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
        ) {
            // Not BoxWithConstraints: its content scope is a Box, and a Box stacks every card on top
            // of the one before it. The width comes from the configuration and the cards stay in the
            // frame's Column, which is what lays them out down the page.
            Column(Modifier.fillMaxWidth()) {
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
                                ),
                            )
                        },
                        onPickProductId = { pid, name ->
                            scope.launch {
                                val rn = withContext(Dispatchers.IO) {
                                    com.younes.ypharma.data.LocalDetail.legacyRowFor(ctx, pid)
                                }
                                if (rn != null && rn > 0L) choose(ChosenDrug(rn, name))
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
    ingredient: String? = null,
    onBack: (() -> Unit)?,
    onReset: () -> Unit,
) {
    HeaderStatusBarColor(tokens.header, tokens.headerTop)
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(tokens.header)) {
        // The mockup puts the interlocking mark at left:-14px top:14px, 108px, -12 degrees, 11%
        // white. It hangs 14dp past the start edge, which is the left edge on the Arabic page.
        Canvas(
            Modifier
                .size(108.dp)
                .align(Alignment.TopEnd)
                .offset(x = 14.dp, y = 14.dp)
                .rotate(-12f),
        ) {
            val s = size.width / 120f
            val strokeInk = Color.White.copy(alpha = 0.11f)
            val fillInk = Color.White.copy(alpha = 0.032f)
            drawCircle(strokeInk, 18f * s, Offset(38f * s, 40f * s), style = Stroke(width = 5f * s))
            drawCircle(strokeInk, 18f * s, Offset(82f * s, 80f * s), style = Stroke(width = 5f * s))
            drawLine(
                color = strokeInk,
                start = Offset(51f * s, 53f * s),
                end = Offset(69f * s, 67f * s),
                strokeWidth = 5f * s,
                cap = StrokeCap.Round,
            )
            drawCircle(fillInk, 9f * s, Offset(84f * s, 36f * s))
            drawCircle(fillInk, 9f * s, Offset(36f * s, 84f * s))
        }
        Column(
            Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                // The mockup's header is px-5 pt-4 pb-12 on steps 2 and 3 and pb-6 on step 1: the
                // summary card is pulled 28dp up over the header, so the header keeps that room.
                bottom = if (step >= 2) 48.dp else 24.dp,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        YpIcon(
                            if (arabic) YpIcons.ArrowRight else YpIcons.ArrowLeft,
                            if (arabic) "رجوع" else "Back",
                            Color.White,
                            size = 16.dp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                FlowRow(
                    verticalArrangement = Arrangement.Center,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "ypharma",
                            style = ddSt(20f, FontWeight.Black, Color.White),
                            maxLines = 1,
                        )
                        Box(
                            Modifier.padding(start = 4.dp, top = 8.dp).size(6.dp).clip(CircleShape)
                                .background(Color(0xFFC81E42)),
                        )
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (arabic) "فاحص التداخلات" else "Interactions",
                            style = ddSt(11f, FontWeight.Bold, Color.White.copy(alpha = 0.95f)),
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onReset),
                    contentAlignment = Alignment.Center,
                ) {
                    YpIcon(YpIcons.Refresh, if (arabic) "فحص جديد" else "New check", Color.White, size = 16.dp)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (step == 1 || chosen == null) {
                Text(
                    if (arabic) "اختيار الدواء الأول" else "Choose the first medicine",
                    style = ddSt(22f, FontWeight.Black, Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) "ابدأ باختيار الدواء لمعرفة تداخلاته ودرجات خطورتها"
                    else "Start by choosing the medicine, to see its interactions and their grades",
                    style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.70f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            chosen.name,
                            style = ddSt(22f, FontWeight.Black, Color.White),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val line = listOfNotNull(ingredient, chosen.strength, chosen.form)
                            .filter { it.isNotBlank() }
                        if (line.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            DdLtr {
                                Text(
                                    line.joinToString(" · "),
                                    style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.70f)),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                            .clickable { onBack?.invoke() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            if (arabic) "تغيير الدواء" else "Change medicine",
                            style = ddSt(11f, FontWeight.ExtraBold, Color.White),
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (i in 1..3) {
                    val active = i == step
                    val done = i < step
                    // The mockup's active dash carries a 10px crimson glow; Compose has no box-shadow,
                    // so the dash draws a 6dp crimson elevation shadow instead.
                    val dash = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .then(
                            if (active) Modifier.shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = Color(0xFFC81E42),
                                spotColor = Color(0xFFC81E42),
                            ) else Modifier,
                        )
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> Color(0xFFC81E42)
                                done -> Color(0xFF34D399).copy(alpha = 0.90f)
                                else -> Color.White.copy(alpha = 0.20f)
                            },
                        )
                    Box(dash)
                }
            }
        }
    }
}

/** Step 1: one search card, one card of rows, each carrying its own real count. */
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
        com.younes.ypharma.data.DeviceDb.interactionsDb(ctx) == null

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // The mockup's search field is its own floating card with no inner box: 16dp corners, 14/12.
        DdCard(tokens = tokens, radius = 16.dp, padding = 0.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BareSearchField(
                    value = query,
                    onValueChange = onQuery,
                    placeholder = if (arabic) "ابحث باسم الدواء أو المادة الفعالة..."
                    else "Search by trade name or active substance...",
                    ink = tokens.brand,
                    textColor = tokens.textPrimary,
                    placeholderColor = tokens.textSecondary,
                    textSize = 13f,
                    modifier = Modifier.weight(1f),
                )
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.recessed)
                            .clickable { onQuery("") }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("✕", style = ddSt(11f, FontWeight.Bold, tokens.textSecondary))
                    }
                }
            }
        }

        if (results.isNotEmpty()) {
            DdCard(tokens = tokens, radius = 24.dp, padding = 0.dp) {
                results.forEachIndexed { index, shown ->
                    if (index > 0) DdDivider(tokens)
                    DrugPickRow(
                        tokens = tokens,
                        arabic = arabic,
                        shown = shown,
                        summary = summaries[shown.row.rowNo],
                        query = query.trim(),
                        onPick = { onPick(shown) },
                        onPickProductId = { pid -> onPickProductId(pid, shown.name) },
                    )
                }
            }
        }

        if (indexMissing || missingInteractionsDb) {
            DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
                Text(
                    if (arabic) "ملفات قاعدة البيانات غير مكتملة على هذا الهاتف. نزّلها من صفحة التحديثات ليعمل الفحص بدون إنترنت."
                    else "The database files are not complete on this phone. Download them from Updates so the check works offline.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )
                Spacer(Modifier.height(6.dp))
                DdQuietButton(if (arabic) "فتح صفحة التحديثات" else "Open Updates", tokens, onClick = onOpenUpdates, ink = tokens.brand)
            }
        }

        if (searchError != null) {
            DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
                Text(
                    if (arabic) "تعذر تحميل نتائج البحث. هذا ليس «لا توجد نتائج»، بل لم يصل الرد."
                    else "The search could not be loaded. That is not \"no matches\": the answer never arrived.",
                    style = ddSt(11.5f, FontWeight.SemiBold, tokens.textPrimary, lh = 17f),
                )
                Spacer(Modifier.height(6.dp))
                DdQuietButton(if (arabic) "إعادة المحاولة" else "Retry", tokens, onClick = onRetry, ink = tokens.brand)
            }
        } else if (!searching && query.trim().length >= 2 && results.isEmpty()) {
            // The mockup's empty row: one centred line, 12px bold, muted, inside the list card.
            DdCard(tokens = tokens, radius = 24.dp, padding = 0.dp) {
                Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (arabic) "لا توجد نتائج مطابقة لِـ \"" + query.trim() + "\"."
                        else "No matches for \"" + query.trim() + "\".",
                        style = ddSt(12f, FontWeight.Bold, tokens.textSecondary),
                    )
                }
            }
        }

        if (results.isEmpty() && query.trim().length < 2 && !indexMissing && !missingInteractionsDb && searchError == null) {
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
}

/**
 * The mockup's bare search row: no box of its own, because the card it sits in is the box.
 * Shared by step 1 and by the combobox header so the two read as the same control.
 */
@Composable
private fun BareSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    ink: Color,
    textColor: Color,
    placeholderColor: Color,
    textSize: Float,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        YpIcon(YpIcons.Search, null, ink, size = 16.dp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    style = ddSt(textSize, FontWeight.SemiBold, placeholderColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = ddSt(textSize, FontWeight.SemiBold, textColor),
                cursorBrush = SolidColor(ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The strength capsule the mockup puts beside a medicine's name: 6dp corners, 9% of its own ink. */
@Composable
private fun StrengthChip(text: String, ink: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ink.copy(alpha = 0.09f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        DdLtr {
            Text(text, style = ddSt(10f, FontWeight.ExtraBold, ink), maxLines = 1)
        }
    }
}

/** One row in step 1: the medicine, its strength and form, and a real count or the badge. */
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
    val ink = level?.tint() ?: tokens.textSecondary
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                val pid = shown.row.productId?.takeIf { it.isNotBlank() }
                if (shown.row.rowNo > 0L) onPick() else if (pid != null) onPickProductId(pid)
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        if (level != null) level.gradient()
                        else listOf(tokens.recessed, tokens.recessed),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            YpIcon(
                when (level) {
                    InteractionLevel.CONTRAINDICATED, InteractionLevel.MAJOR -> YpIcons.ShieldAlert
                    InteractionLevel.MODERATE -> YpIcons.AlertCircle
                    InteractionLevel.MINOR -> YpIcons.Info
                    else -> YpIcons.Pill
                },
                null,
                if (level != null) Color.White else tokens.textSecondary,
                size = 20.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    highlightMatch(shown.name, query),
                    style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                shown.strength?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.width(6.dp))
                    // The mockup tints this capsule with the medicine's own colour, which this
                    // screen does not carry; it takes the row's grade ink instead.
                    StrengthChip(it, ink)
                }
            }
            val beside = listOfNotNull(
                shown.form?.takeIf { it.isNotBlank() },
                shown.company?.takeIf { it.isNotBlank() },
            )
            if (beside.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    beside.joinToString(" · "),
                    style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            !linked -> Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF64748B).copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    if (arabic) "غير مشمول" else "not covered",
                    style = ddSt(10f, FontWeight.Bold, Color(0xFF64748B)),
                    maxLines = 1,
                )
            }
            covered && (summary?.partners ?: 0) > 0 -> Box(
                Modifier
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                DdLtr {
                    Text(
                        (summary?.partners ?: 0).toString(),
                        style = ddSt(11f, FontWeight.ExtraBold, ink),
                        maxLines = 1,
                    )
                }
            }
            summary?.checkedNone == true -> Box(
                Modifier
                    .clip(CircleShape)
                    .background(tokens.emeraldSurface)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    if (arabic) "لا سجل" else "no entry",
                    style = ddSt(10f, FontWeight.ExtraBold, tokens.emerald),
                    maxLines = 1,
                )
            }
            else -> Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF64748B).copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    if (arabic) "غير مشمول" else "not covered",
                    style = ddSt(10f, FontWeight.Bold, Color(0xFF64748B)),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        YpIcon(
            if (arabic) YpIcons.ChevronLeft else YpIcons.ChevronRight,
            null,
            tokens.textSecondary.copy(alpha = 0.40f),
            size = 16.dp,
        )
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
) {
    val loaded = (profile as? ProfileLookup.Loaded)?.profile
    val severities = loaded?.partners?.map { it.severity }.orEmpty()
    val counts = countsByLevel(severities)
    val total = severities.size
    val rows = remember(loaded, levelFilter, listQuery) {
        partnerRows(loaded?.partners.orEmpty(), levelFilter, listQuery)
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
            DdQuietButton(if (arabic) "فتح صفحة التحديثات" else "Open Updates", tokens, onClick = onOpenUpdates, ink = tokens.brand)
        }

        profile is ProfileLookup.Failed -> DdCard(tokens = tokens, radius = 24.dp, padding = 16.dp) {
            Text(
                if (arabic) "تعذرت قراءة ملف التداخلات على هذا الهاتف." else "The interaction file could not be read on this phone.",
                style = ddSt(12f, FontWeight.SemiBold, tokens.textPrimary, lh = 18f),
            )
            Spacer(Modifier.height(4.dp))
            Text(profile.message, style = ddSt(10f, FontWeight.Medium, tokens.textSecondary))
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
                    filter = levelFilter,
                    onFilter = onFilter,
                    listQuery = listQuery,
                    onListQuery = onListQuery,
                    listOpen = listOpen,
                    onToggleList = onToggleList,
                    onOpen = onOpen,
                )
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        hero(); grid()
                    }
                    Column(Modifier.weight(1f)) { list() }
                }
            } else {
                hero()
                grid()
                list()
            }

            // Coverage, in the product's own terms: what the file covers and what it does not.
            CoverageCard(tokens = tokens, arabic = arabic, profile = loaded)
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
    val worst = profile.partners.maxByOrNull { InteractionLevel.of(it.severity).rank }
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
        modifier = Modifier.offset(y = (-28).dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutRing(counts = counts, total = total, tokens = tokens, arabic = arabic)
            Spacer(Modifier.width(16.dp))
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
                        style = ddSt(11f, FontWeight.ExtraBold, verdictTint),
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
                        style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary, lh = 15f),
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
                    (if (arabic) "الأخطر: " else "Highest risk: ") + partnerName(worst, arabic),
                    style = ddSt(11f, FontWeight.ExtraBold, worstLevel.tint()),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (arabic) "عرض" else "View",
                    style = ddSt(11f, FontWeight.ExtraBold, worstLevel.tint()),
                )
                YpIcon(if (arabic) YpIcons.ChevronLeft else YpIcons.ChevronRight, null, worstLevel.tint(), size = 14.dp)
            }
        }
    }
}

/**
 * The ring: one arc per grade, and the count in the middle. Drawn, not an image.
 *
 * Geometry taken from the mockup's own SVG, not from a screenshot: an 88-unit box, r=34, stroke
 * 8.5, each arc shortened by 2.2 units of circumference (never shorter than 2) and started at the
 * accumulated fraction, the whole ring turned -90 degrees so the first arc begins at the top.
 */
@Composable
private fun DonutRing(counts: Map<InteractionLevel, Int>, total: Int, tokens: DdTokens, arabic: Boolean) {
    val order = InteractionLevel.main + InteractionLevel.UNKNOWN
    // The ring is a fixed 88dp in the mockup, but its centre carries a number: at 200% font a
    // fixed ring cuts the label, so the ring grows with the text (up to 1.6x) and never shrinks.
    val ringSize = 88.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.width / 88f
            val stroke = 8.5f * unit
            val radius = 34f * unit
            val circumference = 2f * Math.PI.toFloat() * radius
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
            drawArc(
                color = tokens.recessed,
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(width = stroke),
            )
            if (total > 0) {
                var offset = 0f
                for (level in order) {
                    val n = counts[level] ?: 0
                    if (n <= 0) continue
                    val frac = n.toFloat() / total.toFloat()
                    val dash = (frac * circumference - 2.2f * unit).coerceAtLeast(2f * unit)
                    val startAngle = -90f + (offset / circumference) * 360f
                    drawArc(
                        color = level.tint(),
                        startAngle = startAngle,
                        sweepAngle = (dash / circumference) * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    offset += frac * circumference
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DdLtr {
                Text(
                    total.toString(),
                    style = ddSt(24f, FontWeight.Black, tokens.textPrimary),
                )
            }
            Text(
                if (arabic) "تداخل" else "entries",
                style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
            )
        }
    }
}

/** The 2x2 grid of grades under its own heading, and the fifth grade as its own full-width row. */
@Composable
private fun LevelGrid(
    tokens: DdTokens,
    arabic: Boolean,
    counts: Map<InteractionLevel, Int>,
    total: Int,
    selected: InteractionLevel?,
    onFilter: (InteractionLevel?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // The mockup puts the heading and its one-line hint above the grid, not below it.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (arabic) "توزيع درجات الخطورة" else "Severity distribution",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.weight(1f),
            )
            if (selected != null) {
                Text(
                    (if (arabic) "إظهار الكل (" else "Show all (") + total.toString() + ")",
                    style = ddSt(11f, FontWeight.ExtraBold, tokens.brand),
                    modifier = Modifier.clickable { onFilter(null) },
                )
            } else {
                Text(
                    if (arabic) "اختر درجة للتصفية" else "Pick a grade to filter",
                    style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                )
            }
        }
        val main = InteractionLevel.main
        for (pair in main.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(InteractionLevel.UNKNOWN.gradient())),
                contentAlignment = Alignment.Center,
            ) {
                YpIcon(YpIcons.ShieldQuestion, null, Color.White, size = 18.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (arabic) "غير محددة" else "Not graded",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                Text(
                    if (arabic) "تداخل مسجّل دون تصنيف شدة في المصدر، وليس آمنًا." else "Recorded without a grade in the source. That is not the same as safe.",
                    style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary, lh = 14f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DdLtr {
                    Text("$unknownPct%", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(InteractionLevel.UNKNOWN.tint().copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    DdLtr {
                        Text(unknown.toString(), style = ddSt(14f, FontWeight.Black, InteractionLevel.UNKNOWN.tint()))
                    }
                }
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
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .alpha(if (count == 0) 0.50f else 1f)
            // The mockup's selected tile carries a 3px ring of the grade's soft colour outside a
            // 1.5px edge. A Compose border is drawn inside the shape, so the ring is drawn behind
            // the tile, inflated by 3dp, before the clip.
            .then(
                if (selected) Modifier.drawBehind {
                    drawRoundRect(
                        color = level.tint().copy(alpha = 0.18f),
                        topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(
                            size.width + 6.dp.toPx(),
                            size.height + 6.dp.toPx(),
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(25.dp.toPx(), 25.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                } else Modifier,
            )
            .clip(shape)
            .background(if (selected) level.tint().copy(alpha = 0.10f) else tokens.panel)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) level.tint().copy(alpha = 0.50f) else tokens.cardBorder,
                shape,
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
                    .background(Brush.linearGradient(level.gradient())),
                contentAlignment = Alignment.Center,
            ) {
                YpIcon(
                    when (level) {
                        InteractionLevel.CONTRAINDICATED -> YpIcons.ShieldX
                        InteractionLevel.MAJOR -> YpIcons.ShieldAlert
                        InteractionLevel.MODERATE -> YpIcons.AlertCircle
                        InteractionLevel.MINOR -> YpIcons.Info
                        InteractionLevel.UNKNOWN -> YpIcons.ShieldQuestion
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
                        style = ddSt(24f, FontWeight.Black, if (count > 0) level.tint() else tokens.textSecondary),
                    )
                }
                Spacer(Modifier.height(4.dp))
                DdLtr {
                    Text(pct.toString() + "%", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(level.title(arabic), style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 1)
        Text(level.hint(arabic), style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary), maxLines = 1)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(tokens.recessed)) {
            if (pct > 0) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth(pct / 100f).clip(CircleShape)
                        .background(Brush.horizontalGradient(level.gradient())),
                )
            }
        }
    }
}

/** The combobox: one card, one search header, hairline rows, and the reason before the tap. */
@Composable
private fun PartnerList(
    tokens: DdTokens,
    arabic: Boolean,
    profile: InteractionProfile,
    rows: List<InteractionPartner>,
    filter: InteractionLevel?,
    onFilter: (InteractionLevel?) -> Unit,
    listQuery: String,
    onListQuery: (String) -> Unit,
    listOpen: Boolean,
    onToggleList: () -> Unit,
    onOpen: (InteractionPartner) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        // The mockup keeps the heading and its count outside the card, over the list.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (filter == null) {
                    if (arabic) "الأدوية المتداخلة" else "Interacting medicines"
                } else {
                    (if (arabic) "المتداخلة (" else "Interacting (") + filter.title(arabic) + ")"
                },
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(tokens.brand.copy(alpha = 0.09f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    if (arabic) rows.size.toString() + " دواء" else rows.size.toString(),
                    style = ddSt(10f, FontWeight.ExtraBold, tokens.brand),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        DdCard(tokens = tokens, radius = 24.dp, padding = 0.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BareSearchField(
                    value = listQuery,
                    onValueChange = {
                        onListQuery(it)
                        if (!listOpen) onToggleList()
                    },
                    placeholder = if (arabic) "اكتب أول أحرف الدواء المتداخل..." else "Type the start of the interacting drug...",
                    ink = tokens.brand,
                    textColor = tokens.textPrimary,
                    placeholderColor = tokens.textSecondary,
                    textSize = 12.5f,
                    modifier = Modifier.weight(1f),
                )
                if (listQuery.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.recessed)
                            .clickable { onListQuery("") }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("✕", style = ddSt(11f, FontWeight.Bold, tokens.textSecondary))
                    }
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggleList),
                    contentAlignment = Alignment.Center,
                ) {
                    YpIcon(
                        YpIcons.ChevronDown,
                        if (arabic) "طي القائمة" else "Collapse",
                        tokens.textSecondary,
                        Modifier.rotate(if (listOpen) 180f else 0f),
                        size = 16.dp,
                    )
                }
            }
            DdDivider(tokens)
            if (listOpen) {
                if (rows.isEmpty()) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (arabic) "لا توجد أدوية مطابقة لبحثك" else "No medicine matches your search",
                            style = ddSt(12f, FontWeight.Bold, tokens.textSecondary),
                        )
                    }
                } else {
                    rows.forEachIndexed { index, partner ->
                        if (index > 0) DdDivider(tokens)
                        PartnerRow(
                            tokens = tokens,
                            arabic = arabic,
                            partner = partner,
                            query = listQuery.trim(),
                            onOpen = { onOpen(partner) },
                        )
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().clickable(onClick = onToggleList).padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (if (arabic) "عرض القائمة المنسدلة (" else "Show the list (") +
                            rows.size.toString() + (if (arabic) " دواء)" else ")"),
                        style = ddSt(11f, FontWeight.ExtraBold, tokens.brand),
                    )
                }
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
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(level.gradient())),
            contentAlignment = Alignment.Center,
        ) {
            YpIcon(
                when (level) {
                    InteractionLevel.CONTRAINDICATED -> YpIcons.ShieldX
                    InteractionLevel.MAJOR -> YpIcons.ShieldAlert
                    InteractionLevel.MODERATE -> YpIcons.AlertCircle
                    InteractionLevel.MINOR -> YpIcons.Info
                    InteractionLevel.UNKNOWN -> YpIcons.ShieldQuestion
                },
                null,
                Color.White,
                size = 20.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // At 200% font the pill and the name compete for one line and the name loses: it came
            // out as "Amioda...". A large font puts the pill on its own line under the name instead.
            val bigFont = LocalDensity.current.fontScale > 1.3f
            val name = highlightMatch(partnerName(partner, arabic), query)
            val pill: @Composable () -> Unit = {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(level.tint().copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(level.title(arabic), style = ddSt(10f, FontWeight.ExtraBold, level.tint()), maxLines = 1)
                }
            }
            if (bigFont) {
                Text(name, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                pill()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    pill()
                }
            }
            val reason = partner.mechanism?.trim()?.takeIf { it.isNotEmpty() }
            val line = when {
                spacing != null -> (if (arabic) "فصل " else "separate ") +
                    spacing.toString() + (if (arabic) " ساعات على الأقل" else " hours at least")
                reason != null -> if (reason.length > 90) reason.take(90) + "…" else reason
                partner.withinProduct -> if (arabic) "بين مكوّنات هذا المستحضر نفسه" else "Between this product's own substances"
                else -> if (arabic) "مسجّل في الملف بدون سبب مذكور" else "Recorded, with no reason stated"
            }
            Spacer(Modifier.height(2.dp))
            Text(
                line,
                style = ddSt(11f, FontWeight.Normal, tokens.textSecondary, lh = 16f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
                if (arabic) "المصدر (بالإنجليزية كما ورد): " + com.younes.ypharma.ltrRun(profile.attribution)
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(level.gradient())),
                    contentAlignment = Alignment.Center,
                ) {
                    YpIcon(
                        when (level) {
                            InteractionLevel.CONTRAINDICATED -> YpIcons.ShieldX
                            InteractionLevel.MAJOR -> YpIcons.ShieldAlert
                            InteractionLevel.MODERATE -> YpIcons.AlertCircle
                            InteractionLevel.MINOR -> YpIcons.Info
                            InteractionLevel.UNKNOWN -> YpIcons.ShieldQuestion
                        },
                        null,
                        Color.White,
                        size = 26.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    // The mockup's chip is 10px ink on the grade's gradient, 10/2 padding.
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(level.gradient()))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                        Text(
                            level.title(arabic),
                            style = ddSt(10f, FontWeight.ExtraBold, Color.White),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        partnerName(partner, arabic),
                        style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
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
            Spacer(Modifier.height(6.dp))
            // The pair, in the mockup's shape: the product's own substance, a crimson arrow, the
            // partner. Both names come through partnerName, so neither side can draw blank.
            val pair = listOfNotNull(
                partner.ownIngredientName?.takeIf { it.isNotBlank() },
                partnerName(partner, arabic),
            ).joinToString("  ↔  ")
            if (pair.isNotBlank()) {
                Text(
                    pair,
                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                    maxLines = 2,
                )
            }

            Spacer(Modifier.height(14.dp))
            DdCard(tokens = tokens, radius = 24.dp, padding = 14.dp) {
                Text(
                    if (arabic) "الآلية والأثر السريري" else "Mechanism and clinical effect",
                    style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    partner.mechanism ?: if (arabic) "الملف لا يذكر آلية لهذا التداخل." else "The file states no mechanism for this interaction.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textPrimary, lh = 19f),
                )
                Spacer(Modifier.height(10.dp))
                DdDivider(tokens)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (arabic) "التصرّف السريري الموصى به" else "Recommended clinical handling",
                    style = ddSt(11f, FontWeight.ExtraBold, level.tint()),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    partner.management ?: if (arabic) "الملف لا يذكر تصرّفًا لهذا التداخل، فلا نكتب واحدًا من عندنا."
                    else "The file states no handling for this interaction, so we do not write one.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textPrimary, lh = 19f),
                )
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
                        YpIcon(YpIcons.DoseClock, null, tokens.emerald, size = 16.dp)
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.brand)
                    .clickable {
                        clipboard.setText(AnnotatedString(detailSummaryText(drug, partner, arabic, spacing)))
                        copied = true
                        if (spacing != null) onOpenReminders()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YpIcon(
                    if (spacing != null) YpIcons.DoseClock else YpIcons.Clipboard,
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

            if (partner.classWarnings.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (arabic) "تحذير على مستوى الفئة" else "Class-level warning",
                    style = ddSt(10.5f, FontWeight.ExtraBold, tokens.accentLookalike),
                )
                partner.classWarnings.forEach { w ->
                    Spacer(Modifier.height(3.dp))
                    Text(w, style = ddSt(11f, FontWeight.Medium, tokens.textPrimary, lh = 17f))
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (partner.isClassTemplate) {
                    DdPill(
                        if (arabic) "قالب فئة" else "class template",
                        background = level.tint().copy(alpha = 0.14f),
                        foreground = level.tint(),
                    )
                    Spacer(Modifier.width(6.dp))
                }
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
                        style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
}

/**
 * The partner's name in the page's language, falling back to the other one when it is empty.
 *
 * The pack is not bilingual: 370,348 of its rows carry Arabic and only ~22,167 carry English, and
 * the English column is empty - not null, empty - on the Arabic-only rows. Returning it directly
 * drew a blank line where the substance should be on an English sheet, which is the defect the
 * owner photographed. A name in the other language is always better than no name.
 */
private fun partnerName(p: InteractionPartner, arabic: Boolean): String {
    val ar = p.nameAr?.takeIf { it.isNotBlank() }
    val en = p.nameEn.takeIf { it.isNotBlank() }
    return if (arabic) (ar ?: en ?: "") else (en ?: ar ?: "")
}

private fun partnerNameOf(s: com.younes.ypharma.data.InteractionSubstance, arabic: Boolean): String {
    val ar = s.nameAr?.takeIf { it.isNotBlank() }
    val en = s.nameEn.takeIf { it.isNotBlank() }
    return if (arabic) (ar ?: en ?: "") else (en ?: ar ?: "")
}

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
            withStyle(SpanStyle(background = Color(0x33C81E42), fontWeight = FontWeight.ExtraBold)) {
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
