package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdHonestStateCard
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdWordmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One therapeutic class - or one company - whole.
 *
 * The directory card says how many products the class holds; this page is that number. Both come
 * from one predicate - the active ingredient against the search index - so the list can never open
 * shorter than the card promised (his defect of 24 Dec 2026: the card said 200, the list opened
 * with four or five, because the card counted the ingredient and the tap ran a name search).
 *
 * The counter at the top is the length of the list that was actually read, not a figure typed
 * anywhere, and nothing here is truncated: no LIMIT, no hidden cap, and no "load more" that quietly
 * stops. A class the pack cannot read says so instead of drawing an empty shelf.
 */
internal enum class GroupKind { CLASS, COMPANY, FORM, ATC }

@Composable
internal fun TherapeuticClassScreen(
    arabic: Boolean,
    tokens: DdTokens,
    seed: String,
    titleAr: String,
    titleEn: String,
    onBack: () -> Unit,
    onOpenRow: (SearchIdxRow) -> Unit,
    onSelectTab: (String) -> Unit,
    /** A therapeutic class, or a company's whole catalogue. */
    kind: GroupKind = GroupKind.CLASS,
    /** The company whose logo heads the page, for [GroupKind.COMPANY]. */
    logoName: String? = null,
) {
    BackHandler(onBack = onBack)

    val ctx = LocalContext.current
    // Null while the pack is being read, so "still reading" is never drawn as "nothing here".
    var rows by remember(seed) { mutableStateOf<List<SearchIdxRow>?>(null) }
    var unreadable by remember(seed) { mutableStateOf(false) }
    var reload by remember(seed) { mutableIntStateOf(0) }

    LaunchedEffect(seed, reload) {
        rows = null
        unreadable = false
        val got = withContext(Dispatchers.IO) {
            when (kind) {
                GroupKind.COMPANY -> com.younes.pharmadex.data.OfflineBundle.productsByCompany(ctx, seed)
                // A dosage form is a column in the index, so its page is the same read as a class's:
                // the row's number and the list it opens are one query (owner, 24 Dec 2026).
                GroupKind.FORM -> com.younes.pharmadex.data.OfflineBundle.productsByForm(ctx, seed)
                GroupKind.CLASS -> com.younes.pharmadex.data.OfflineBundle.productsByIngredient(ctx, seed)
                // An ATC group is a code prefix in the medicines pack; the cards are the same rows.
                GroupKind.ATC -> com.younes.pharmadex.data.OfflineBundle.productsByAtc(ctx, seed)
            }
        }
        unreadable = got == null
        // The class list is read straight off the search index, which has no availability column;
        // the prices pack is asked once for the whole list so the card here carries the same status
        // and percentage the search card carries for the same product.
        rows = got?.let { enrichAvailability(ctx.applicationContext, it) } ?: emptyList()
    }

    val title = (if (arabic) titleAr else titleEn).trim().ifEmpty { if (arabic) titleAr else titleEn }
    // The company's own mark, monochrome, from the logos table in the medicine pack and nowhere else.
    // A company with no row there keeps the generic mark (his rule, 24 Dec 2026).
    val logoInk = if (tokens.isDark) Color.White else Color(0xFF0F172A)
    val logo by produceState<android.graphics.Bitmap?>(initialValue = null, logoName) {
        value = if (logoName.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                com.younes.pharmadex.data.CompanyLogoStore.forManufacturer(
                    ctx.applicationContext, logoName, monochrome = true,
                )
            }.getOrNull()
        }
    }
    val list = rows
    var filter by remember(seed) { mutableStateOf(CatalogFilterState()) }
    var filterSheet by remember(seed) { mutableStateOf(false) }
    // What the class offers to filter by, read off the class itself: the strengths it holds, the
    // pack's availability statuses, and the range of the prices on these rows.
    val facets = remember(list, arabic) { facetsOf(list ?: emptyList(), arabic) }
    val visible = remember(list, filter, arabic) {
        applyCatalogFilters(list ?: emptyList(), filter, arabic)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF12151D), Color(0xFF111318))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            if (arabic) PdIcons.ChevronRight else PdIcons.ChevronLeft,
                            contentDescription = if (arabic) "رجوع" else "Back",
                            tint = Color.White,
                            size = 20.dp,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PdWordmark(sizeSp = 22f, onDark = true)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = title,
                            style = ddSt(13f, FontWeight.ExtraBold, Color.White.copy(alpha = 0.9f)),
                            maxLines = 1,
                        )
                    }

                    Spacer(Modifier.size(38.dp))
                }

                Spacer(Modifier.height(12.dp))

                // The counter, and what it counts: the ingredient this class is.
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.18f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.34f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = when {
                                list == null -> "…"
                                unreadable -> if (arabic) "تعذر العد" else "Count unavailable"
                                else -> if (arabic) isolateNumbers("${visible.size} صنف") else "${visible.size} products"
                            },
                            style = ddSt(11.5f, FontWeight.ExtraBold, Color(0xFF38BDF8)),
                            maxLines = 1,
                        )
                    }
                    val bmp = logo
                    if (kind == GroupKind.COMPANY && bmp != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                logoInk,
                                androidx.compose.ui.graphics.BlendMode.SrcIn,
                            ),
                            modifier = Modifier.height(30.dp).widthIn(max = 140.dp),
                        )
                    } else {
                        Text(
                            text = when {
                                kind == GroupKind.COMPANY ->
                                    if (arabic) "كل أصناف الشركة" else "Every product this company makes"
                                arabic -> isolateNumbers("المادة الفعالة: $seed")
                                else -> "Active ingredient: $seed"
                            },
                            style = ddSt(11f, FontWeight.SemiBold, Color.White.copy(alpha = 0.66f)),
                            maxLines = 1,
                        )
                    }
                }
            }

            when {
                list == null -> {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (arabic) "جارٍ قراءة المجموعة…" else "Reading the class…",
                            style = ddSt(13f, FontWeight.Bold, tokens.textSecondary),
                        )
                    }
                }

                unreadable -> {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdHonestStateCard(
                            title = if (arabic) "تعذر قراءة المجموعة" else "Could not read this class",
                            message = if (arabic) "بيانات الأدوية على الجهاز مش مقروءة دلوقتي. جرّب تاني."
                            else "The medicine data on this phone could not be read. Try again.",
                            arabic = arabic,
                            actionLabel = if (arabic) "حاول تاني" else "Try again",
                            onAction = { reload++ },
                            isWarning = true,
                        )
                    }
                }

                list.isEmpty() -> {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdHonestStateCard(
                            title = if (arabic) "لا توجد أصناف" else "No products",
                            message = if (arabic) "المجموعة دي مفيهاش أصناف في البيانات المحمّلة."
                            else "This class has no products in the data on this phone.",
                            arabic = arabic,
                        )
                    }
                }

                else -> {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        CatalogFilterChips(
                            tokens = tokens,
                            arabic = arabic,
                            facets = facets,
                            state = filter,
                            onToggleStrength = { filter = filter.toggleStrength(it) },
                            onToggleAvailability = { filter = filter.toggleAvailability(it) },
                            onOpenSheet = { filterSheet = true },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        CatalogFilterSummary(
                            tokens = tokens,
                            arabic = arabic,
                            facets = facets,
                            resultCount = visible.size,
                            state = filter,
                            onOpenSheet = { filterSheet = true },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        if (visible.isEmpty()) {
                            // A filter that hides everything says so and offers the way back; it is
                            // not the same screen as a class with no products in it.
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                PdHonestStateCard(
                                    title = if (arabic) "مفيش أصناف بالفلاتر دي" else "No products match these filters",
                                    message = if (arabic) "المجموعة فيها ${isolateNumbers("${list.size}")} صنف، لكن الفلاتر المختارة مش مخليّة حاجة."
                                    else "This class holds ${list.size} products, but the chosen filters leave none.",
                                    arabic = arabic,
                                    actionLabel = if (arabic) "مسح الفلاتر" else "Clear filters",
                                    onAction = { filter = filter.cleared() },
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(
                                    visible,
                                    key = { idx, r -> "cls-${r.productId ?: r.rowNo}-$idx" },
                                ) { idx, row ->
                                    CatalogResultCard(
                                        item = row,
                                        isArabicView = arabic,
                                        showCategory = false,
                                        first = idx == 0,
                                        onClick = { onOpenRow(row) },
                                    )
                                }
                            }
                        }
                    }
                    if (filterSheet) {
                        CatalogFilterSheet(
                            tokens = tokens,
                            arabic = arabic,
                            facets = facets,
                            state = filter,
                            resultCount = visible.size,
                            onDismiss = { filterSheet = false },
                            onChange = { filter = it },
                        )
                    }
                }
            }
        }

        Box(Modifier.align(Alignment.BottomCenter)) {
            PdBottomNavOverlay(
                activeId = "search",
                arabic = arabic,
                onSelect = { tab ->
                    onBack()
                    if (tab != "search") onSelectTab(tab)
                },
            )
        }
    }
}
