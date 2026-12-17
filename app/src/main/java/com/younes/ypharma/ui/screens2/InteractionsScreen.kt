@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.younes.ypharma.ui.screens2

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.InteractionPair
import com.younes.ypharma.data.InteractionsLookup
import com.younes.ypharma.data.LabelInteraction
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.SelectionLookup
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactions screen.
 *
 * The pair data comes from the DailyMed-derived dataset (Zenodo v4, CC BY 4.0) through the
 * read-only wrapper public.product_interactions_for. Three outcomes stay visibly different:
 * a recorded pair with its severity, mechanism and label citation; the dataset covers the
 * ingredients but has no pair record for them; and none of the product's ingredients is in the
 * dataset at all. A missing record is never shown as reassurance, and a blank management field
 * is shown as "no action stated in the label", never as advice.
 *
 * The label sentences are quoted in English, which is how the source carries them; the UI labels
 * follow the screen language.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
/** Test-only: the frames render a recorded pair without the network. Null in the app. */
internal var InteractionsFrameOverride: SelectionLookup? = null

/**
 * Test-only: force the search to fail with this message, so a frame can show the failure state
 * without needing the network to break. Null in the app.
 */
internal var InteractionsSearchErrorForTest: String? = null
internal var InteractionsFrameSelected: List<Pair<Long, String>>? = null

@Composable
fun InteractionsScreen(
    arabic: Boolean = false,
    // When the screen is opened from a product page, that product is already in the list, so the
    // user never retypes a name they are looking at. It is the same id the manual checker adds
    // (the catalog row number) and the same lookup runs for it.
    initialProductId: Long? = null,
    initialProductName: String = "",
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenUpdates: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var searchError by remember { mutableStateOf<String?>(null) }
    // True when the catalogue file itself is missing, which is a different fact from a failed search.
    var indexMissing by remember { mutableStateOf(false) }
    var searchRetry by remember { mutableStateOf(0) }
    var selected by remember(initialProductId) {
        mutableStateOf(
            InteractionsFrameSelected ?: if (initialProductId != null) listOf(initialProductId to initialProductName)
            else emptyList()
        )
    }
    // One call answers for the whole list: the pairs the medicines share with each other, and each
    // product's coverage from the same answer. There is no per-product interaction call any more.
    var selection by remember { mutableStateOf<SelectionLookup?>(null) }
    // The product's own leaflet text, read separately from the pair dataset: a product can be in
    // the pair dataset and still carry label sentences the pair record does not quote.
    var labelStates by remember(arabic) { mutableStateOf<Map<Long, LabelInteraction>>(emptyMap()) }
    var searching by remember { mutableStateOf(false) }

    val focus = LocalFocusManager.current
    val view = LocalView.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    // Adding a medicine puts the pairs on the screen, and the keyboard would sit over them. The
    // field gives up focus and the keyboard is dismissed as soon as a medicine is added.
    fun dismissKeyboard() {
        focus.clearFocus()
        (ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    // Opened from a product page: the product is already in the list, so the field is not focused
    // and the keyboard never opens.
    LaunchedEffect(initialProductId) { if (initialProductId != null) dismissKeyboard() }

    LaunchedEffect(query, searchRetry) {
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); searchError = null; indexMissing = false; searching = false; return@LaunchedEffect }
        // A test that forces a failure has to be able to reach the error state without a network
        // call: this hook used to sit after the search, so a test run with no network threw inside
        // the effect and never drew the error it was asserting on (InteractionsSearchFrameTest,
        // red in run 49120381474). It is checked first, and it only fires when a test sets it.
        InteractionsSearchErrorForTest?.let { results = emptyList(); searchError = it; searching = false; return@LaunchedEffect }
        searching = true
        try {
            delay(300)
            // The same path the main search takes: the phone's own index first, the server only when the
            // index cannot answer. This screen used to call the server path alone, which is how it could
            // be broken for as long as it was while the main search kept working: two surfaces over one
            // catalogue, and only one of them was ever exercised.
            // The phone's own index is the only search source now: there is no host behind it any
            // more, so a miss is a miss and a phone without the file says which file it needs.
            val hasLocalDb = com.younes.ypharma.data.DeviceDb.hasDatabase(ctx, com.younes.ypharma.data.DeviceDb.Part.Static) ||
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
            results = if (r is Resource.Success) r.data.take(8) else emptyList()
            // A failure is never drawn as an empty result: "nothing matches" and "we could not ask" are
            // different facts and the reader is owed the difference.
            searchError = (r as? Resource.Error)?.message
        } finally {
            searching = false
        }
    }

    LaunchedEffect(selected, arabic) {
        val ov = InteractionsFrameOverride
        if (ov != null) { selection = ov; return@LaunchedEffect }
        selection = null
        selection = if (selected.isEmpty()) null
                    else ClinicalReference.interactionsForProducts(selected.map { it.first }, ctx)
        // The product's own leaflet text stays its own read: it is a different dataset from the
        // interaction pairs, and it is quoted per product.
        selected.forEach { (id, _) ->
            if (!labelStates.containsKey(id)) {
                labelStates = labelStates + (id to ClinicalReference.labelInteractions(id, arabic, ctx))
            }
        }
    }

    /** The selection's answer, cut down to one product, so a card keeps its three states. */
    fun lookupFor(id: Long): InteractionsLookup? {
        val sel = selection ?: return null
        if (sel is SelectionLookup.NotInstalled) return InteractionsLookup.NotInstalled
        if (sel is SelectionLookup.Failed) return InteractionsLookup.Failed(sel.message)
        sel as SelectionLookup.Loaded
        val own = sel.data.products.firstOrNull { it.productId == id }
        if (own != null) return InteractionsLookup.Loaded(own)
        return if (sel.data.unresolved.contains(id))
            InteractionsLookup.Failed("row $id is not a product in the catalogue") else null
    }

    val tokens = ddTokens()
    val brand = tokens.brand
    val amber = tokens.accentLookalike

    DdScreenFrame(
        tokens = tokens,
        header = {
            DdCurvedHeader(
                tokens = tokens,
                ar = arabic,
                title = if (arabic) "التداخلات الدوائية" else "Drug interactions",
                subtitle = if (arabic) "ما تسجله النشرات الرسمية ومجموعات بيانات التداخلات المرخّصة لكل مستحضر"
                else "What the official labels and licensed interaction datasets record for each product",
                onBack = onBack,
            )
        },
        bottomBar = { YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
            DdNoticeCard(
                icon = YpIcons.Info,
                tint = amber,
                title = null,
                body = if (arabic) "هذه الشاشة لا تحسب تداخلًا من عندها. تعرض ما سجّلته النشرات الرسمية ومجموعات بيانات التداخلات المرخّصة، وغياب السجل لا يعني أن الدواءين آمنان معًا."
                else "This screen does not compute interactions. It shows what the official labels and licensed interaction datasets record; a missing record does not mean two medicines are safe together.",
                tokens = tokens,
                quiet = true,
            )

            DdCard(
                tokens = tokens,
                radius = 24.dp,
                // No watermark on this card: the glyph is large enough to cross the search field's
                // edge, and an arc through the field reads as a rendering fault rather than as a mark.
                watermark = null,
            ) {
                DdCardTitle(if (arabic) "أضف دواءً" else "Add a medicine", tokens)
                Spacer(Modifier.height(10.dp))
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "اسم الدواء" else "Medicine name",
                    tokens = tokens,
                    accent = brand,
                )
                // Distinct states, in this order: a failure we can name and retry, then a genuine
                // miss, then the rows. Before this, both of the first two drew nothing at all.
                val missingChangingDb = InteractionsFrameOverride == null &&
                    !com.younes.ypharma.data.DeviceDb.hasDatabase(ctx, com.younes.ypharma.data.DeviceDb.Part.Changing)
                if (indexMissing || missingChangingDb) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "قاعدة البيانات المطلوبة للتداخلات غير مكتملة على الهاتف. نزّلها من صفحة التحديثات للعمل بدون إنترنت."
                        else "Required database files for interactions are missing on this phone. Download them from Updates to work offline.",
                        style = ddSt(11.5f, FontWeight.SemiBold, tokens.brandInk, lh = 17f),
                    )
                    Spacer(Modifier.height(6.dp))
                    DdQuietButton(
                        if (arabic) "فتح صفحة تحميل القواعد" else "Open database downloads",
                        tokens,
                        onClick = onOpenUpdates,
                        ink = brand,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                val err = searchError
                if (err != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "تعذر تحميل نتائج البحث. هذا ليس «لا توجد نتائج»، بل لم يصل الرد."
                        else "The search could not be loaded. That is not \"no matches\": the answer never arrived.",
                        style = ddSt(11.5f, FontWeight.SemiBold, tokens.brandInk, lh = 17f),
                    )
                    Spacer(Modifier.height(2.dp))
                    // Our plumbing is not a sentence for a pharmacist: the guard's own text ("rate limit
                    // reached, 8 requests / 10s") stays in the log, and the screen says what it means for
                    // the reader, in their language.
                    Text(
                        if (arabic) "لم يتمكن البحث من العمل الآن. أعد المحاولة بعد لحظات."
                        else "The search could not run just now. Try again in a moment.",
                        style = ddSt(10f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                    )
                    Spacer(Modifier.height(6.dp))
                    DdQuietButton(if (arabic) "إعادة المحاولة" else "Retry", tokens, onClick = {
                        searchError = null
                        searchRetry += 1
                    }, ink = brand)
                } else if (!searching && query.trim().length >= 2 && results.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "لا توجد نتائج مطابقة لِـ \"" + query.trim() + "\"."
                        else "No matches for \"" + query.trim() + "\".",
                        style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                    )
                }
                // The same rule as the dose picker, from the same helper: name, then strength,
                // dosage form and company, with the pack only when two lines would still read the
                // same, and one line per medicine rather than one per catalogue row.
                val shownRows = shownSuggestions(ctx, results, arabic)
                val perDisplay = displayCounts(shownRows)
                shownRows.forEach { shown ->
                    val row = shown.row
                    val sugStrength = shown.strength
                    val sugForm = shown.form
                    Spacer(Modifier.height(8.dp))
                    DdDivider(tokens)
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().clickable {
                            val pid = row.productId?.takeIf { it.isNotBlank() }
                            val name = cleanTradeName(if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn)
                            val directRn = row.rowNo.takeIf { it > 0L }
                            query = ""; results = emptyList()
                            dismissKeyboard()
                            if (directRn != null) {
                                if (selected.none { it.first == directRn }) selected = selected + (directRn to name)
                            } else if (pid != null) {
                                scope.launch {
                                    val rn = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.younes.ypharma.data.LocalDetail.legacyRowFor(ctx, pid)
                                    }
                                    if (rn != null && rn > 0L && selected.none { it.first == rn }) {
                                        selected = selected + (rn to name)
                                    }
                                }
                            }
                        }.padding(vertical = 4.dp)
                    ) {
                        Text(
                            shown.name,
                            style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
                            // A search row could carry a 299-character catalogue name with no limit here, so
                            // it wrapped until the card gave up. Two lines and an ellipsis, like every other
                            // place a name is drawn.
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val beside = listOfNotNull(
                            sugStrength,
                            sugForm?.takeIf { it.isNotBlank() },
                            shown.company,
                            if ((perDisplay[shown.displayKey] ?: 0) > 1) shown.pack else null,
                        ).joinToString(" · ")
                        if (beside.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(beside, style = ddSt(11f, FontWeight.Medium, tokens.textSecondary, lh = 15f))
                        }
                    }
                }
            }

            if (selected.isEmpty()) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(
                        if (arabic) "لم تُضف أدوية بعد" else "No medicines added yet",
                        style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "أضف دواءين أو أكثر لترى ما تسجّله النشرات ومجموعات البيانات بينها."
                        else "Add two or more medicines to see what the labels and the datasets record between them.",
                        style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                    )
                }
            } else {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        DdCardTitle(
                            (if (arabic) "الأدوية المختارة" else "Selected medicines") + " (" + selected.size + ")",
                            tokens,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        DdQuietButton(if (arabic) "مسح الكل" else "Clear all", tokens, onClick = {
                            selected = emptyList(); labelStates = emptyMap()
                        }, ink = brand)
                    }
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        selected.forEach { (id, name) ->
                            Row(
                                Modifier
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(tokens.recessed)
                                    .border(1.dp, tokens.recessedBorder, androidx.compose.foundation.shape.CircleShape)
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 190.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    Modifier
                                        .size(20.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .clickable {
                                            selected = selected.filterNot { it.first == id }
                                            labelStates = labelStates - id
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    YpIcon(
                                        YpIcons.Close,
                                        if (arabic) "حذف الدواء" else "Remove medicine",
                                        tokens.textSecondary,
                                        size = 12.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Between the medicines themselves. This is the question the screen exists to answer and
            // the reason a person adds a second medicine, so it comes before the per-product blocks.
            // A pair that is both inside one combination product and between two of them is one row
            // here and is not repeated on the product card below.
            val sel = selection
            // A pair that two of the selected products both record is one risk, not two. It is drawn
            // once here, tagged with the product that supplied each side, and dropped from the product
            // cards below, so the same sentence never appears twice on one screen and the line above
            // can never contradict the cards.
            val crossPairs = linkedMapOf<String, InteractionPair>()
            var anyPairAtAll = false
            if (sel is SelectionLookup.Loaded && selected.size >= 2) {
                fun keyOf(pr: InteractionPair) =
                    listOf(pr.a.trim().lowercase(), pr.b.trim().lowercase()).sorted().joinToString("|")
                // The pairs the selected medicines share with each other arrive in their own array,
                // not on the product rows: that array is the whole reason a second medicine is added,
                // so it is read first and drawn before the per-product cards.
                sel.data.pairs.forEach { sp ->
                    anyPairAtAll = true
                    val pr = sp.asPair()
                    crossPairs.getOrPut(keyOf(pr)) { pr }
                }
                val owners = mutableMapOf<String, MutableSet<Long>>()
                sel.data.products.forEach { p ->
                    p.ingredients.forEach { ing ->
                        owners.getOrPut(ing.name.trim().lowercase()) { mutableSetOf() }.add(p.productId)
                    }
                }
                sel.data.products.forEach { p ->
                    p.pairs.forEach { pr ->
                        anyPairAtAll = true
                        val a = owners[pr.a.trim().lowercase()].orEmpty()
                        val b = owners[pr.b.trim().lowercase()].orEmpty()
                        if ((a + b).size >= 2) {
                            crossPairs.getOrPut(keyOf(pr)) { pr }
                        }
                    }
                }
            }
            if (crossPairs.isNotEmpty()) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    crossPairs.values.forEach { pr ->
                        PairBlock(pr, arabic, pr.a + " + " + pr.b)
                    }
                }
            } else if (sel is SelectionLookup.Loaded && selected.size >= 2 &&
                !anyPairAtAll && sel.data.products.any { it.inDataset }
            ) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    DdCardTitle(
                        if (arabic) "لا يوجد تداخل مسجّل بين الأدوية المضافة"
                        else "No interaction is recorded between the medicines in your list",
                        tokens,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "هذا يعني أن السجل لا يحتوي على تداخل بينها، وليس تأكيدًا للسلامة."
                        else "That means the record holds no interaction between them. It is not a confirmation of safety.",
                        style = ddSt(11f, FontWeight.Medium, tokens.accentLookalike),
                    )
                }
            }

            // One medicine is not a comparison. The screen used to answer a single selection with
            // nothing at all above the product card, and the product card's own sentence was the
            // only thing on screen, which reads as an answer when the question has not been asked.
            // It now asks for the second medicine in as many words.
            if (sel is SelectionLookup.Loaded && selected.size == 1) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    DdCardTitle(
                        if (arabic) "أضف دواءً آخر للمقارنة" else "Add a second medicine to compare",
                        tokens,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "تُفحص التداخلات بين الأدوية في قائمتك. بدواء واحد لا يوجد ما يُقارن هنا، والبطاقة أدناه تغطي هذا المنتج وحده."
                        else "Interactions are checked between the medicines in your list. With one medicine there is nothing to compare here, and the card below covers this product on its own.",
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().accentLookalike)
                        else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().accentLookalike),
                    )
                }
            }

            selected.forEach { (id, name) ->
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = if (arabic) YpType.DrugName.ar().copy(fontSize = 15.sp, color = ddTokens().textPrimary)
                        else YpType.DrugName.copy(fontSize = 15.sp, color = ddTokens().textPrimary), modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                    when (val s = lookupFor(id)) {
                        null -> Text(if (arabic) "جاري التحميل…" else "Loading…",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary))

                        is InteractionsLookup.NotInstalled -> Column {
                            Text(
                                if (arabic) "ملف التفاعلات والجرعات مش منزّل على هذا الهاتف بعد، فمفيش قاعدة تداخلات نقراها."
                                else "The interactions and doses file is not on this phone yet, so there is no interaction record to read.",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                            )
                            Spacer(Modifier.height(8.dp))
                            DdQuietButton(if (arabic) "نزّل الملف" else "Download the file", ddTokens(), onClick = { onSelectTab("updates") })
                        }

                        is InteractionsLookup.Failed -> Text(
                            if (arabic) "تعذر تحميل بيانات التداخلات. حاول مرة أخرى."
                            else "Interaction data could not be loaded: ${s.message}",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().brandInk)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().brandInk)
                        )

                        is InteractionsLookup.Loaded -> {
                            val d = s.data
                            val own = d.pairs.filterNot { pr ->
                                crossPairs.containsKey(
                                    listOf(pr.a.trim().lowercase(), pr.b.trim().lowercase()).sorted().joinToString("|")
                                )
                            }
                            when {
                                own.isNotEmpty() -> {
                                    own.forEach { p -> PairBlock(p, arabic) }
                                }

                                d.ingredientCount == 0 -> Column {
                                    Text(
                                        if (arabic) (if (d.rolesKnown) "لا يوجد ربط لمادة فعالة على هذا المستحضر في الملف، فلا يوجد ما يُقارن بقاعدة بيانات التداخلات. هذا نقص في البيانات وليس نتيجة، ولا يعني أن المستحضر بلا مادة فعالة."
                                                     else "لا توجد مكوّنات مسجّلة لهذا المستحضر، فلا يوجد ما يُقارن بقاعدة بيانات التداخلات. غياب السجل نقص في البيانات، وليس نتيجة.")
                                        else (if (d.rolesKnown) "No active ingredient is linked to this product in the file, so there is nothing to compare with the interaction dataset. That is a gap in the data, not a result, and it does not mean the product has no active substance."
                                              else "No components are recorded for this product, so there is nothing to compare with the interaction dataset. A missing record is a gap in the data, not a result."),
                                        style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                        else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                    )
                                    // The build records why it left a product unlinked. Saying which of the
                                    // three reasons applies turns "we know nothing" into a fact the reader
                                    // can act on (a missing leaflet is our gap, not the medicine's).
                                    gapReasonLine(d.gapReason, arabic)?.let { line ->
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            line,
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                            else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                        )
                                    }
                                }

                                d.inDataset -> Text(
                                    // One ingredient has no "them" to be between, and no pair inside the
                                    // product can exist. Saying so, and where its pairs do appear, is the
                                    // honest sentence; a plural one read as a comparison that was made.
                                    if (d.ingredientCount == 1) {
                                        if (arabic) "لهذا المستحضر مادة فعالة واحدة في قاعدة البيانات، فلا يوجد زوج داخله. تظهر تداخلاته مع دواء آخر عند إضافته."
                                        else "This product has one active ingredient in the dataset, so there is no pair inside it. Its interactions with another medicine appear when you add that medicine."
                                    } else if (arabic) "هذا المستحضر ${d.ingredientCount} مكوّنًا في الملف، ${d.coveredCount} منها لها سجل تداخل فيه، ولا يحتوي السجل على تداخل بينها. غياب السجل نقص في البيانات، وليس تأكيدًا للسلامة."
                                    else "This product has ${d.ingredientCount} ${plural(d.ingredientCount, "component", "components")} in the file, ${d.coveredCount} of which have interaction records there, and the file records no interaction between them. A missing record is a gap in the data, not a confirmation of safety.",
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                    else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                )

                                else -> Text(
                                    if (arabic) "لا توجد أي مادة فعالة من هذا المستحضر في قاعدة بيانات التداخلات، فلا يوجد ما يُعرض له. هذا عدم شمول، وليس نتيجة."
                                    else "None of this product's active ingredients is in the interaction dataset, so nothing is recorded for it. That is non-coverage, not a result.",
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                    else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                )
                            }
                            if (d.ingredients.isNotEmpty()) {
                                Spacer(Modifier.height(YpSpace.S8))
                                IngredientCoverage(d, arabic)
                            }
                            // Non-coverage used none of the dataset, so the dataset's citation is
                            // dropped on that state: attribution for data that was never used reads as
                            // boilerplate at best and as a false provenance line at worst. The licences
                            // and the adapted-data sentence below still render, because they describe
                            // what the app does with the data it does use (main, 2026-12-13).
                            val nonCoverage = own.isEmpty() && d.ingredientCount != 0 && !d.inDataset
                            if (!nonCoverage) {
                            Spacer(Modifier.height(YpSpace.S6))
                            Text(
                                // The attribution is a dataset value and is printed verbatim: a
                                // provenance line that gets translated is no longer provenance. It is
                                // marked the way the English sentences above it are marked, so the card
                                // reads consistently instead of one line being special, and the value
                                // is isolated so a Latin run keeps its order in the Arabic line.
                                if (arabic) "المصدر (بالإنجليزية كما ورد): " + com.younes.ypharma.ltrRun(d.attribution)
                                else "Source: ${d.attribution}",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = ddTokens().textSecondary)
                                else YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary)
                            )
                            }
                            // CC BY-NC-SA 4.0 asks an adapter to say that the material was modified,
                            // and to point a reader at the licence rather than only naming it. Both
                            // sentences below are about what we did to the data, never about the
                            // drugs, and the two licence names are tappable links to their texts.
                            Spacer(Modifier.height(YpSpace.S4))
                            Text(
                                if (arabic) "البيانات معدّلة: وُحّدت أسماء المواد الفعالة مع الكتالوج المصري، ورُبطت التداخلات بصفوف المواد الفعالة في الكتالوج، وحُجبت التداخلات غير المصنّفة حتى تُصنَّف."
                                else "The data is adapted: ingredient names are normalised to the Egyptian catalogue, pairs are mapped onto the catalogue's own ingredient rows, and pairs with no graded severity are held back until they are graded.",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = ddTokens().textSecondary)
                                else YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary)
                            )
                            Spacer(Modifier.height(YpSpace.S4))
                            LicenceLinks(arabic)
                        }
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                    when (val li = labelStates[id]) {
                        null -> Unit

                        is LabelInteraction.Text -> {
                            Text(
                                if (arabic) "نص النشرة الرسمية" else "Official leaflet text",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().brandInk)
                                else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().brandInk)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(li.text,
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 13.sp)
                                else YpType.Body.copy(fontSize = 13.sp))
                        }

                        is LabelInteraction.NoSection -> Text(
                            if (arabic) "نشرة هذا المستحضر في قاعدة البيانات لا تحتوي على قسم للتداخلات. هذا نقص في البيانات، وليس تأكيدًا لعدم وجود تداخل."
                            else "This product's leaflet in the dataset has no interactions section. That is a gap in the data, not a confirmation that no interaction exists.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                        )

                        is LabelInteraction.NotCovered -> Text(
                            if (arabic) "هذا المستحضر غير مشمول في بيانات النشرات، فلا توجد معلومات تداخلات له."
                            else "This product is not in the leaflet dataset, so no interaction information exists for it.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                        )

                        is LabelInteraction.NotDownloaded -> Column {
                            Text(
                                if (arabic) "ملف النشرات مش منزّل على هذا الهاتف بعد، فنص النشرة الرسمي مش موجود."
                                else "The leaflet file is not on this phone yet, so the official leaflet text is not here.",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                                else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().accentLookalike)
                            )
                            Spacer(Modifier.height(8.dp))
                            DdQuietButton(if (arabic) "نزّل الملف" else "Download the file", ddTokens(), onClick = { onSelectTab("updates") })
                        }

                        is LabelInteraction.Failed -> Text(
                            if (arabic) "تعذر تحميل نص النشرة" else "The leaflet text could not be loaded",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().brandInk)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().brandInk)
                        )
                    }
                }
            }

            Spacer(Modifier.height(YpSpace.S8))
    }
}

/** One recorded pair: severity, the label sentence, the action the label states, and the citation. */
@Composable
private fun PairBlock(p: InteractionPair, arabic: Boolean, header: String? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tokens = ddTokens()
    val tint = severityColor(p.severity)
    Spacer(Modifier.height(10.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                DdLtr {
                    Text(
                        text = header ?: (p.a + " + " + p.b),
                        style = ddSt(12.5f, FontWeight.ExtraBold, tint),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // A row whose grade and wording came from a class template says so, so a template-derived severity
            // is never read as the drug's own source evidence. The provenance stays in the data; this is display only.
            if (p.provenance == "class_template") {
                DdPill(
                    text = if (arabic) "قالب فئة" else "class template",
                    background = tint.copy(alpha = 0.18f),
                    foreground = tint,
                )
                Spacer(Modifier.width(6.dp))
            }
            Spacer(Modifier.width(8.dp))
            DdPill(
                text = severityLabel(p.severity, arabic),
                background = if (isFilledSeverity(p.severity)) tint else tint.copy(alpha = 0.18f),
                foreground = if (isFilledSeverity(p.severity)) Color.White else tint,
            )
        }
        // Severity is a value one source records, not the app's own verdict. The line that carries it
        // names that source, so a bare "moderate" is never read as a judgement this app made.
        Spacer(Modifier.height(YpSpace.S6))
        Text(
            // One provenance line per external row, not two (main, 2026-12-13; the pair used to print
            // "الشدة من DDInter..." and then "المصدر ليس النشرة: DDInter..." as separate lines, both
            // correct, the pair wrong). The severity line now carries the "not from the label" fact as
            // well, and the footer that repeated it is gone for external rows.
            run {
                val sev = severitySource(p, arabic)
                when {
                    arabic && p.isExternal -> "الشدة من $sev · ليست من النشرة"
                    arabic -> "الشدة من $sev"
                    p.isExternal -> "Severity from $sev · not from the label"
                    else -> "Severity from $sev"
                }
            },
            style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = ddTokens().textSecondary)
            else YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary),
        )
        p.mechanism?.let { m ->
            Spacer(Modifier.height(YpSpace.S8))
            Text(
                if (p.isExternal) {
                    if (arabic) "ملاحظة من قاعدة بيانات خارجية (ليست من النشرة)" else "Dataset note (not from the label)"
                } else {
                    if (arabic) "نص النشرة (بالإنجليزية كما ورد)" else "Label sentence (quoted)"
                },
                style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = ddTokens().textSecondary)
                else YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary))
            Text(m, style = YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textPrimary))
        }
        Spacer(Modifier.height(YpSpace.S8))
        val management = p.management?.takeIf { it.isNotBlank() }
        Text(
            management ?: if (p.isExternal) {
                // DDInter 2.0 ships a level and nothing else: no advice, no mechanism. Saying so is the
                // honest line. A blank space under a severity reads as "nothing to do".
                if (arabic) "قاعدة البيانات لا تحتوي على نص إرشاد لهذا التداخل، فلا يوجد نص يُعرض."
                else "The dataset records no advice text for this interaction, so none can be shown."
            } else {
                if (arabic) "لا يوجد إجراء مذكور في النشرة لهذا التداخل."
                else "No action is stated in the label for this interaction."
            },
            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = if (management == null) ddTokens().textSecondary else ddTokens().textPrimary)
            else YpType.Body.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = if (management == null) ddTokens().textSecondary else ddTokens().textPrimary)
        )
        p.citation?.let { c ->
            // Moa, 09:01:50: drop the repeated excerpt ("شيل المكرر"), but only when the excerpt says
            // nothing the quoted sentence does not already say. Compared after trimming and collapsing
            // whitespace, with the [Section: ...] marker set aside, because the marker stays either way.
            if (!sameAsQuotedSentence(c, p.mechanism)) {
                Spacer(Modifier.height(YpSpace.S8))
                Text(c, style = YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary))
            } else {
                sectionMarker(c)?.let { m ->
                    Spacer(Modifier.height(YpSpace.S8))
                    Text(m, style = YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary))
                }
            }
        }
        // No separate provenance line for external rows: the severity line above already names the
        // dataset and says it is not the label. A second line repeating it was the defect.
        if (!p.isExternal) {
            Spacer(Modifier.height(YpSpace.S8))
            val url = "https://dailymed.nlm.nih.gov/dailymed/search.cfm?labeltype=all&query=" +
                java.net.URLEncoder.encode(p.a, "UTF-8")
            Text(
                if (arabic) "ابحث عن النشرة في DailyMed (رابط بحث)" else "Search DailyMed for the label (search link)",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = tokens.accentAvailability, fontWeight = FontWeight.Bold)
                else YpType.Body.copy(fontSize = 11.sp, color = tokens.accentAvailability, fontWeight = FontWeight.Bold),
                modifier = Modifier.clickable {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        )
                    }
                }
            )
        }
    }
}


private val SECTION_MARKER = Regex("""\[\s*Section\s*:[^\]]*\]""")

private fun plural(n: Int, one: String, many: String) = if (n == 1) one else many

/** The citation's own [Section: ...] marker, which is kept even when the excerpt text is dropped. */
private fun sectionMarker(citation: String): String? = SECTION_MARKER.find(citation)?.value

/** True when the citation adds no words beyond the quoted sentence, so printing it would repeat it. */
private fun sameAsQuotedSentence(citation: String, quote: String?): Boolean {
    if (quote.isNullOrBlank()) return false
    fun norm(s: String) = SECTION_MARKER.replace(s, " ").replace(Regex("\\s+"), " ").trim()
    val a = norm(citation); val b = norm(quote)
    return a.isNotEmpty() && a == b
}

/** Which of the product's ingredients the dataset knows, in the catalog's own Arabic name when available. */
@Composable
private fun IngredientCoverage(d: com.younes.ypharma.data.ProductInteractions, arabic: Boolean) {
    // The file records every component of the product, actives and excipients alike, so the heading
    // says components. Calling the list "active ingredients" made dextrose and water read as
    // ingredients that should have had interactions (owner, 16 Dec 2026).
    Text(
        if (arabic) "المكوّنات المسجّلة في الملف" else "Components recorded in the file",
        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ddTokens().textSecondary)
        else YpType.Body.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ddTokens().textSecondary)
    )
    Text(
        if (arabic) "ليست كلها مواد فعالة: الملف يسرد ما في المستحضر كما ورد في مصدره."
        else "Not all of them are active substances: the file lists what the product contains, as its source states it.",
        style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = ddTokens().textSecondary)
        else YpType.Body.copy(fontSize = 10.sp, color = ddTokens().textSecondary)
    )
    d.ingredients.forEach { ing ->
        // A name that is the owner's own spelling rather than an official Arabic name says so, in both
        // languages, so nothing on this row can be read as an official name for the substance.
        val unverified = ing.nameSource == "owner_spelling_unverified"
        val label = (if (arabic) (ing.nameAr ?: ing.name) else ing.name) +
            if (unverified) (if (arabic) " (اسم غير موثّق)" else " (unverified spelling)") else ""
        // "has records in this file" / "no record in this file". Not "not an interaction substance":
        // an ingredient can be absent from the dataset because it was never sourced, which is a
        // different fact from having been checked and found clean (owner, 16 Dec 2026).
        val tag = if (ing.covered) (if (arabic) "له سجل تداخل" else "has interaction records")
        else (if (arabic) "لا يوجد له سجل في الملف" else "no record in this file")
        // The row's order is written out per language instead of being mirrored by the layout
        // direction, and the weight sits between the name and the tag. Both ways this row has been
        // wrong are on record: run 48483158344 put the bullet on the left with the tag jammed
        // against the name, and 1.0.204 mirrored the bullet but left the name at the far left with
        // the tag still touching it ("مشمولةWarfarin"). With the order explicit, the name cannot
        // leave the bullet's side and the tag cannot touch the name.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.Top) {
                if (arabic) {
                    Text(tag, style = coverageTagStyle(ing.covered))
                    Spacer(Modifier.width(8.dp))
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textPrimary))
                    Spacer(Modifier.width(6.dp))
                    Text("•", style = YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary))
                } else {
                    Text("•", style = YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary))
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textPrimary))
                    Spacer(Modifier.width(8.dp))
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(tag, style = coverageTagStyle(ing.covered))
                }
            }
        }
    }
}

/** The coverage tag's own style: the colour is the only thing that changes between the two states. */
@Composable
private fun coverageTagStyle(covered: Boolean) = YpType.Body.copy(
    fontSize = 10.sp,
    color = if (covered) ddTokens().emerald else ddTokens().accentLookalike
)

/** Which source the severity value came from, named next to it. */
/** The two licences, named and tappable, because naming a licence is not pointing at it. */
@Composable
private fun LicenceLinks(arabic: Boolean) {
    val tokens = ddTokens()
    val handler = androidx.compose.ui.platform.LocalUriHandler.current
    val label = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = tokens.textSecondary)
                else YpType.Body.copy(fontSize = 10.sp, color = tokens.textSecondary)
    val link = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = tokens.brandInk)
               else YpType.Body.copy(fontSize = 10.sp, color = tokens.brandInk)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (arabic) "الترخيص: " else "Licence: ", style = label)
        DdLtr {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "CC BY-NC-SA 4.0",
                    style = link,
                    modifier = Modifier.clickable { handler.openUri("https://creativecommons.org/licenses/by-nc-sa/4.0/") },
                )
                Text("  ·  ", style = label)
                Text(
                    "CC BY 4.0",
                    style = link,
                    modifier = Modifier.clickable { handler.openUri("https://creativecommons.org/licenses/by/4.0/") },
                )
            }
        }
    }
}

private fun severitySource(p: InteractionPair, arabic: Boolean): String {
    if (!p.isExternal) return if (arabic) "نص النشرة" else "the label"
    // The dataset and its date, never the import batch: "DDInter 2.0 (2026-12-12)". The batch name
    // ("CSV download ... unknown") is plumbing and stays in the database.
    val base = com.younes.ypharma.data.datasetDisplayLabel(
        p.sourceName.ifBlank { "external dataset" },
        p.sourceVersion,
    )
    return if (arabic) "$base (قاعدة بيانات خارجية)" else "$base (external dataset)"
}

private fun severityLabel(severity: String, arabic: Boolean): String = when (severity.lowercase()) {
    "contraindicated" -> if (arabic) "مُضاد استطباب: لا يُجمعان" else "Contraindicated: do not combine"
    "major" -> if (arabic) "خطورة عالية" else "Major"
    "moderate" -> if (arabic) "متوسط" else "Moderate"
    "minor" -> if (arabic) "خفيف" else "Minor"
    // 14,190 of the 35,265 recorded pairs carry the level "Unknown". Without this it printed the raw
    // English code inside an Arabic card.
    "unknown" -> if (arabic) "غير محددة" else "Unknown"
    else -> severity
}

/** The mockup fills the pill only for the top severity; the lower ones are a tint of their colour. */
private fun isFilledSeverity(severity: String): Boolean =
    severity.lowercase() == "contraindicated" || severity.lowercase() == "major"

@Composable
private fun severityColor(severity: String): Color {
    val tokens = ddTokens()
    return when (severity.lowercase()) {
        "contraindicated", "major" -> tokens.brand
        "moderate" -> tokens.accentLookalike
        else -> tokens.textSecondary
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val tokens = ddTokens()
    DdCard(tokens = tokens, radius = 16.dp, padding = 14.dp) { content() }
}

/**
 * Why the catalogue has no ingredient link for a product, in one plain sentence, or null when the
 * build recorded no reason (a linked product, or a pack that predates the gap table). Each sentence
 * says what is missing from our data. None of them says anything about the medicine itself.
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
