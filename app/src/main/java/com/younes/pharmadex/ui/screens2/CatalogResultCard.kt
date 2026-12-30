package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.CategoryLabels
import com.younes.pharmadex.EntityType
import com.younes.pharmadex.Perf
import com.younes.pharmadex.Recents
import com.younes.pharmadex.SearchHit
import com.younes.pharmadex.data.CompanyLogoStore
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.LegalClassStore
import com.younes.pharmadex.data.OfflineBundle
import com.younes.pharmadex.data.PdTrace
import com.younes.pharmadex.data.ProductImageStore

import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.StaticCatalog
import com.younes.pharmadex.data.v3.PdCatalog
import com.younes.pharmadex.hasArabicLetters
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------------------------
// Catalog Query & Navigation Helpers
// ---------------------------------------------------------------------------------------------

internal suspend fun loadCatalogResults(
    query: String,
    category: String?,
    localContext: android.content.Context? = null,
    networkSearch: suspend (String, String?, (suspend (List<SearchIdxRow>) -> Unit)?) -> Resource<List<SearchIdxRow>> =
        // Offline-first: search answers from the local database on device; no server fallback.
        { _, _, _ -> Resource.Error("no local catalogue", isOffline = true) },
    onPartial: (suspend (List<SearchIdxRow>) -> Unit)? = null,
): Resource<List<SearchIdxRow>> {
    SearchPreviewOverride?.let { return Resource.Success(it) }
    val dept = PdCatalog.deptForAppCategory(category)
    val local = OfflineBundle
    // The pack answers first, and it answers without loading the whole catalogue into memory. The
    // in-memory index is 97,639 rows plus a trigram table and two sorts; a cold dose search used to
    // pay for all of that inside a 20-second cap, and on his phone the cap is what turned a search
    // into "the catalogue could not be searched" while the medicines pack sat complete on the disk
    // (his verdicts on 1.0.61, 22 Dec 2026). searchFromDb is one statement against the pack.
    // Nothing on this path reaches the network: there is no server search here, and the fallback at
    // the bottom is the caller's own (the dose screen passes none).
    val fromDb = if (localContext != null) {
        withContext(Dispatchers.IO) {
            // One road, and it is a query against the pack: the indexed tiers answer in milliseconds even
            // on an encrypted 286 MB file, and nothing is loaded into memory first. The in-memory index
            // this used to wait for took 16-18 seconds to build on his phone and every keystroke issued
            // in that window queued behind it (his trace, 22 Dec 2026) - so it is gone from this path.
            PdTrace.note("ui.search.card", "begin len=${query.length}")
            val tCard = System.currentTimeMillis()
            // The order the owner asked for is decided inside the search, before the cut: stage
            // first, availability inside a stage. It used to be applied here, after the list had
            // already been cut, so an available prefix match could not displace an unavailable exact
            // match that arrived above it (27 Dec 2026).
            val rows = runCatching {
                local.searchFromDb(
                    localContext.applicationContext, query, dept, availabilityOrder = true,
                )
            }.getOrNull()
            // The line that says whether the pack answered at all, and how many rows it gave: the
            // screen's own search, not the function's internal steps (his 1.0.86 trace had a begin
            // and an eight-second timeout with nothing in between).
            PdTrace.note(
                "ui.search.card",
                "end rows=${rows?.size ?: -1} in ${System.currentTimeMillis() - tCard}ms",
            )
            rows
        }
    } else null
    if (fromDb != null) {
        // Already ordered and already cut, with availability read for the candidates.
        return Resource.Success(fromDb)
    }
    // No in-memory catalogue is built from here, ever.
    //
    // This fallback read every row of the 286 MB pack through SQLCipher when the pack had not
    // answered yet, and that read held the database: every later keystroke began and never finished
    // (his 1.0.87 trace, 23 Dec 2026 - "bundle.load start" at 10:58:11 and nothing after it). The
    // pack answers or it does not; when it does not, the screen says the catalogue could not be read
    // instead of quietly starting a read that blocks the next search.
    if (local.ready) {
        val found = withContext(Dispatchers.Default) { local.search(query, dept) }
        found?.let { return Resource.Success(it) }
    }
    return networkSearch(query, dept, onPartial)
}

/**
 * His rule, 21 Dec 2026: available first, then scarce, then unavailable; inside each status the
 * higher recorded percentage first; a product with no price row has no status at all, so it goes
 * last as its own group instead of being called unavailable. The percentage is a sorting input and
 * is never printed - the card shows the status only. sortedWith is stable, so inside equal status
 * and percentage the relevance order the search produced is kept and a name match still wins.
 */
internal fun orderByAvailability(
    ctx: android.content.Context,
    rows: List<SearchIdxRow>,
): List<SearchIdxRow> {
    if (rows.isEmpty()) return rows
    // One enricher for every surface: the card, the class page and the search all read the same
    // status and percentage, so two screens cannot disagree about one product.
    // The enrichment runs even for a single row: a one-result search used to return before it, so
    // the card said "no availability" and the facet line counted 0 with data while the pack held
    // the status all along (found on 1.0.130, 24 Dec 2026).
    val enriched = enrichAvailability(ctx, rows)
    if (enriched.size < 2) return enriched
    return enriched.sortedWith(
        compareBy<SearchIdxRow> { availabilityRank(it) }
            .thenByDescending { it.availPct ?: -1.0 }
    )
}

internal fun openCatalogResult(
    row: SearchIdxRow,
    query: String,
    onOpenDetail: (String, Long, String, String?) -> Unit,
) {
    Recents.pushQuery(query)
    PdCatalog.rememberRow(row)
    if (row.rowNo > 0 || row.productId != null) {
        Recents.push(
            SearchHit(
                EntityType.MARKET_ITEM,
                row.rowNo,
                row.tradeNameEn,
                row.category,
                "",
                row.tradeNameAr,
                row.productId,
            )
        )
    }
    onOpenDetail(row.category, row.rowNo, row.sourceDb, row.productId)
}

// ---------------------------------------------------------------------------------------------
// Shared Search Controls: Sort Mode, Dosage Filters, Category Accents
// ---------------------------------------------------------------------------------------------

/**
 * The order of a catalogue list.
 *
 * His decision of 24 Dec 2026, final: the default in a section's results and in search is the
 * highest recorded availability first, then the lowest price, and a product with no availability
 * row last. Relevance is still there, as a choice in the sort list, not as the default.
 */
internal enum class CatalogSortMode { AVAILABILITY, MATCH, PRICE_ASC, PRICE_DESC, ALPHA }

internal fun CatalogSortMode.next(): CatalogSortMode = when (this) {
    CatalogSortMode.AVAILABILITY -> CatalogSortMode.MATCH
    CatalogSortMode.MATCH -> CatalogSortMode.PRICE_ASC
    CatalogSortMode.PRICE_ASC -> CatalogSortMode.PRICE_DESC
    CatalogSortMode.PRICE_DESC -> CatalogSortMode.ALPHA
    CatalogSortMode.ALPHA -> CatalogSortMode.AVAILABILITY
}

internal fun CatalogSortMode.label(arabic: Boolean): String = when (this) {
    CatalogSortMode.AVAILABILITY -> if (arabic) "التوافر أولًا" else "Availability first"
    CatalogSortMode.MATCH -> if (arabic) "المطابقة" else "Best match"
    CatalogSortMode.PRICE_ASC -> if (arabic) "الأقل سعرًا" else "Lowest price"
    CatalogSortMode.PRICE_DESC -> if (arabic) "الأعلى سعرًا" else "Highest price"
    CatalogSortMode.ALPHA -> if (arabic) "أبجديًا" else "A–Z"
}

/** The one line under a sort option that says what it does, in the person's own terms. */
internal fun CatalogSortMode.hint(arabic: Boolean): String = when (this) {
    CatalogSortMode.AVAILABILITY ->
        if (arabic) "الأعلى نسبة توافر الأول، وبعدها الأقل سعرًا، واللي مفيش له بيانات في الآخر"
        else "Highest availability first, then the lowest price, no data last"
    CatalogSortMode.MATCH ->
        if (arabic) "الصلة بالفلاتر المختارة" else "Relevance to the chosen filters"
    CatalogSortMode.PRICE_ASC ->
        if (arabic) "الأقل سعرًا الأول، واللي بدون سعر في الآخر" else "Cheapest first, no price last"
    CatalogSortMode.PRICE_DESC ->
        if (arabic) "الأعلى سعرًا الأول، واللي بدون سعر في الآخر" else "Highest price first, no price last"
    CatalogSortMode.ALPHA ->
        if (arabic) "أبجديًا حسب اسم المنتج" else "Alphabetical by product name"
}

internal data class CatalogDosageFilter(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector?,
)

internal val CATALOG_DOSAGE_FILTERS = listOf(
    CatalogDosageFilter("all", "كل الأشكال", "All forms", null),
    CatalogDosageFilter("tablet", "أقراص", "Tablets", PdFormIcons.FormTablet),
    CatalogDosageFilter("syrup", "شراب", "Syrup", PdFormIcons.FormSyrup),
    CatalogDosageFilter("suspension", "معلق ومحلول", "Suspension", PdFormIcons.FormSuspension),
    CatalogDosageFilter("suppository", "لبوس", "Suppository", PdFormIcons.FormSuppository),
    CatalogDosageFilter("injection", "حقن", "Injection", PdFormIcons.FormInjectionInfusionSolution),
    CatalogDosageFilter("cream", "كريم وجل", "Cream & Gel", PdFormIcons.FormCream),
)

/**
 * The form chips for a section that is not the drug list.
 *
 * Cosmetics, supplements and the rest were showing All forms / Tablets / Syrup / Suspension while
 * every result was a cream, a shampoo or an oil (user crawl addendum, 21 Dec 2026). These are the
 * forms the cosmetics department actually holds, taken from the pack's own form column, most common
 * first.
 */
internal val COSMETIC_DOSAGE_FILTERS = listOf(
    CatalogDosageFilter("all", "كل الأشكال", "All forms", null),
    CatalogDosageFilter("c_cream", "كريم", "Cream", PdFormIcons.FormCream),
    CatalogDosageFilter("c_lotion", "لوشن", "Lotion", PdFormIcons.FormCream),
    CatalogDosageFilter("c_gel", "جل", "Gel", PdFormIcons.FormCream),
    CatalogDosageFilter("c_shampoo", "شامبو", "Shampoo", PdFormIcons.FormSuspension),
    CatalogDosageFilter("c_wash", "غسول وصابون", "Wash & soap", PdFormIcons.FormSuspension),
    CatalogDosageFilter("c_oil", "زيت", "Oil", PdFormIcons.FormSuspension),
    CatalogDosageFilter("c_spray", "سبراي", "Spray", PdFormIcons.FormInjectionInfusionSolution),
)

/** The chip row this section deserves: the drug forms for medicines, the cosmetic ones otherwise. */
internal fun dosageFiltersFor(department: String?): List<CatalogDosageFilter> =
    if (department?.trim()?.lowercase() == "cosmetics") COSMETIC_DOSAGE_FILTERS else CATALOG_DOSAGE_FILTERS

internal fun matchesDosageFilter(row: SearchIdxRow, filterId: String): Boolean {
    if (filterId == "all") return true
    val text = listOfNotNull(row.shortFormEn, row.shortFormAr).joinToString(" ").lowercase()
    if (text.isBlank()) return false
    return when (filterId) {
        "tablet" -> text.contains("tab") || text.contains("cap") || text.contains("قرص") || text.contains("أقراص") || text.contains("اقراص") || text.contains("كبسول")
        "syrup" -> text.contains("syrup") || text.contains("شراب")
        "suspension" -> text.contains("susp") || text.contains("solut") || text.contains("drop") || text.contains("معلق") || text.contains("محلول") || text.contains("نقط") || text.contains("قطر")
        "suppository" -> text.contains("suppos") || text.contains("لبوس") || text.contains("تحاميل")
        "injection" -> text.contains("inject") || text.contains("ampoul") || text.contains("vial") || text.contains("infus") || text.contains("pen") || text.contains("حقن") || text.contains("أمبول") || text.contains("امبول") || text.contains("فيال")
        "cream" -> text.contains("cream") || text.contains("gel") || text.contains("oint") || text.contains("lotion") || text.contains("كريم") || text.contains("جل") || text.contains("مرهم") || text.contains("لوشن")
        // The cosmetic forms: matched on the pack's own form words, in both languages.
        "c_cream" -> text.contains("cream") || text.contains("كريم")
        "c_lotion" -> text.contains("lotion") || text.contains("لوشن")
        "c_gel" -> text.contains("gel") || text.contains("جل")
        "c_shampoo" -> text.contains("shampoo") || text.contains("شامبو")
        "c_wash" -> text.contains("wash") || text.contains("soap") || text.contains("cleanser") || text.contains("غسول") || text.contains("صابون")
        "c_oil" -> text.contains("oil") || text.contains("زيت")
        "c_spray" -> text.contains("spray") || text.contains("سبراي") || text.contains("بخاخ")
        else -> true
    }
}

internal fun numericPriceOf(row: SearchIdxRow): Double? {
    // The pack's own price is the product's price; the community figure is a separate observation and
    // only fills in when the pack carries none. Both surfaces read this same order, so a row and the
    // page it opens cannot quote two numbers for one product (his QA, 21 Dec 2026).
    val raw = (row.price?.takeIf { it.isNotBlank() } ?: row.finalPrice?.takeIf { it.isNotBlank() })?.trim()
        ?: return null
    val match = Regex("""\d+(?:[.,]\d+)?""").find(raw)?.value?.replace(',', '.') ?: return null
    return match.toDoubleOrNull()?.takeIf { it > 0.0 }
}

/**
 * The watermark's box on a card, in pixels: 45% of the card body's height (the card down to the
 * divider over the ingredient row), never wider than a third of the card, with the logo's own
 * proportions kept - a wider mark is scaled down to fit that third, never stretched.
 *
 * 80% of the body put the mark's own lettering straight through the product name and the price on a
 * real card, so the name and the number were both harder to read (QA round on 1.0.119, 24 Dec 2026:
 * the mark must sit further behind the content or be smaller). It is smaller and lighter now.
 */
internal fun watermarkBox(
    cardWidth: Float,
    cardHeight: Float,
    footerHeight: Float,
    aspect: Float,
): Pair<Float, Float> {
    val body = (cardHeight - footerHeight).coerceAtLeast(0f)
    val safeAspect = aspect.coerceAtLeast(0.01f)
    // His call, 24 Dec 2026: the company mark on the card is bigger and clearer. Size carries that,
    // not alpha - 0.22/0.24 made the lettering read through the name and the price (QA 24 Dec 2026).
    var h = body * 0.62f
    var w = h * safeAspect
    val maxW = cardWidth * 0.42f
    if (w > maxW) {
        w = maxW
        h = w / safeAspect
    }
    return w to h
}

internal fun applyDosageAndSort(
    rows: List<SearchIdxRow>,
    dosageFilter: String,
    sortMode: CatalogSortMode,
): List<SearchIdxRow> {
    val filtered = if (dosageFilter == "all") rows else rows.filter { matchesDosageFilter(it, dosageFilter) }
    return when (sortMode) {
        // The availability order needs the pack's status on every row, which only the enricher puts
        // there; a caller that asks for it here gets the list as it came and the screens apply the
        // full order through applyCatalogFilters instead.
        CatalogSortMode.AVAILABILITY -> filtered
        CatalogSortMode.MATCH -> filtered
        CatalogSortMode.PRICE_ASC -> filtered.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenBy { numericPriceOf(it) ?: Double.MAX_VALUE }
        )
        CatalogSortMode.PRICE_DESC -> filtered.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenByDescending { numericPriceOf(it) ?: Double.MIN_VALUE }
        )
        CatalogSortMode.ALPHA -> filtered.sortedBy { it.tradeNameEn.lowercase() }
    }
}

internal fun sectionDotColor(code: String?): Color = when (CategoryLabels.normalizeDepartment(code)) {
    "drugs" -> Color(0xFF059669)
    "biological" -> Color(0xFF7C3AED)
    "cosmetics" -> Color(0xFF0284C7)
    "supplements" -> Color(0xFFD97706)
    "herbal" -> Color(0xFF15803D)
    "biocides" -> Color(0xFF0891B2)
    "devices" -> Color(0xFF2563EB)
    else -> Color(0xFF0284C7)
}

internal fun categoryHaloColor(category: String?, isDark: Boolean): Color = when (CategoryLabels.normalizeDepartment(category)) {
    "drugs" -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
    "biological" -> if (isDark) Color(0x1F8B5CF6) else Color(0x147C3AED)
    "cosmetics" -> if (isDark) Color(0x1F6A92FD) else Color(0x142663EA)
    "supplements" -> if (isDark) Color(0x1FF59E0B) else Color(0x14D97706)
    "herbal" -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
    "biocides" -> if (isDark) Color(0x1F06B6D4) else Color(0x140E7490)
    "devices" -> if (isDark) Color(0x1F3B82F6) else Color(0x142563EB)
    else -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
}

// ---------------------------------------------------------------------------------------------
// Sections Dropdown, Filter Strip & Group Header
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SearchSectionDropdown(
    selectedCategory: String?,
    arabic: Boolean,
    tokens: DdTokens,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeLabel = if (selectedCategory == null) {
        if (arabic) "كل الأقسام" else "All sections"
    } else {
        if (arabic) CategoryLabels.categoryLabelAr(selectedCategory).ifBlank { "كل الأقسام" }
        else CategoryLabels.categoryLabelEn(selectedCategory).ifBlank { "All sections" }
    }
    val activeDot = sectionDotColor(selectedCategory)
    val pillShape = RoundedCornerShape(999.dp)

    Box(modifier) {
        Row(
            Modifier
                .clip(pillShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0284C7), Color(0xFF0EA5E9))
                    )
                )
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.50f), pillShape)
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 4.5.dp)
                .testTag("search-section-dropdown"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(activeDot))
            Text(
                text = activeLabel,
                style = ddSt(11.5f, FontWeight.Bold, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PdIcon(
                icon = PdIcons.ChevronDown,
                contentDescription = null,
                tint = Color.White,
                size = 13.dp,
                modifier = Modifier.graphicsLayer(rotationZ = if (expanded) 180f else 0f),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .width(224.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.panel)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Column(Modifier.fillMaxWidth()) {
                    val allOptions: List<Pair<String?, String>> = buildList {
                        add(null to (if (arabic) "كل الأقسام" else "All sections"))
                        CategoryLabels.DEPARTMENTS.forEach { code ->
                            add(
                                code to (
                                    if (arabic) CategoryLabels.categoryLabelAr(code)
                                    else CategoryLabels.categoryLabelEn(code)
                                )
                            )
                        }
                    }
                    allOptions.forEach { (code, label) ->
                        val isSelected = selectedCategory == code
                        val rowBg = if (isSelected) {
                            tokens.brand.copy(alpha = if (tokens.isDark) 0.20f else 0.10f)
                        } else {
                            Color.Transparent
                        }
                        val rowText = if (isSelected) {
                            if (tokens.isDark) Color(0xFFFDA4AF) else tokens.brand
                        } else {
                            tokens.textPrimary
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(rowBg)
                                .clickable {
                                    expanded = false
                                    onSelect(code)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(sectionDotColor(code)))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = ddSt(12f, FontWeight.Bold, rowText),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(6.dp))
                                PdIcon(PdIcons.Check, contentDescription = null, tint = rowText, size = 13.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchFilterStrip(
    tokens: DdTokens,
    arabic: Boolean,
    selectedDosageForm: String,
    onSelectDosageForm: (String) -> Unit,
    sortMode: CatalogSortMode,
    onCycleSort: () -> Unit,
    modifier: Modifier = Modifier,
    // Everything the search screen filters by lives in this one row now: the forms, the strengths,
    // the availability buckets, then the sort and the Filters button pinned at the trailing edge with
    // the count (owner's design, approved through main 24 Dec 2026). Four stacked rows of controls
    // cost ~280 px before the first medicine; one row costs 44.
    facets: CatalogFacets? = null,
    filterState: CatalogFilterState? = null,
    resultCount: Int = 0,
    onToggleStrength: (String) -> Unit = {},
    onToggleAvailability: (String) -> Unit = {},
    onOpenSheet: () -> Unit = {},
    /** The screen already pads its content: the strip adds none there, and 14.dp where it does not. */
    horizontalPadding: Dp = 14.dp,
    // The section decides which forms are worth offering: a cosmetics result is never a syrup.
    formFilters: List<CatalogDosageFilter> = CATALOG_DOSAGE_FILTERS,
) {
    val chipState = rememberLazyListState()
    // At large text the pinned block (the sort control, the count and Filters) grows until the chip
    // row beside it has almost nothing left: at 200% the selected chip was drawn as "Al" under the
    // row's own edge fade (QA round 3, 26 Dec 2026). Past the threshold the chips take the first
    // line and the pinned controls move under them, so neither side loses its room; below it the
    // strip stays the single row the owner approved on 24 Dec 2026.
    val stacked = LocalDensity.current.fontScale > 1.25f
    val chipLine: @Composable (Modifier) -> Unit = { m ->
            Box(m.chipRowEdges(chipState, tokens.card.flatColor(tokens.recessed))) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search-form-chips"),
                state = chipState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(start = 0.dp, top = 2.dp, end = 18.dp, bottom = 2.dp),
            ) {
                items(formFilters, key = { it.id }) { filter ->
                    val active = selectedDosageForm == filter.id
                    val chipShape = RoundedCornerShape(999.dp)
                    Row(
                        Modifier
                            .clip(chipShape)
                            .background(if (active) SolidColor(tokens.brand) else tokens.card)
                            .border(1.dp, if (active) tokens.brand else tokens.cardBorder, chipShape)
                            .clickable { onSelectDosageForm(filter.id) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("form-chip-${filter.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (filter.icon != null) {
                            PdIcon(
                                icon = filter.icon,
                                contentDescription = null,
                                tint = if (active) Color.White else tokens.textSecondary,
                                size = 14.dp,
                            )
                        }
                        Text(
                            text = if (arabic) filter.labelAr else filter.labelEn,
                            style = ddSt(
                                11f,
                                FontWeight.Bold,
                                if (active) Color.White else tokens.textSecondary,
                            ),
                            maxLines = 1,
                        )
                    }
                }
                // The strengths and the availability buckets join the same row, so the search has one
                // strip of controls instead of four stacked ones.
                val fx = facets
                if (fx != null) {
                    items(fx.strengths.take(8), key = { "s-" + it.first }) { (label, count) ->
                        FilterChip(
                            label = label,
                            count = count,
                            active = filterState?.strengths?.contains(label) == true,
                            tokens = tokens,
                            ink = tokens.brand,
                            bg = tokens.brand.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
                            onClick = { onToggleStrength(label) },
                            tag = "strength-chip-$label",
                        )
                    }
                    items(
                        listOf(AVAIL_AVAILABLE, AVAIL_SCARCE, AVAIL_UNAVAILABLE, AVAIL_NODATA)
                            .filter { (fx.availability[it] ?: 0) > 0 },
                        key = { "a-$it" },
                    ) { bucket ->
                        FilterChip(
                            label = availLabel(bucket, arabic),
                            count = fx.availability[bucket],
                            active = filterState?.availability?.contains(bucket) == true,
                            tokens = tokens,
                            ink = availInk(bucket, tokens.isDark),
                            bg = availBg(bucket, tokens.isDark),
                            onClick = { onToggleAvailability(bucket) },
                            tag = "avail-chip-$bucket",
                        )
                    }
                }
            }
            }
    }
    val pinned: @Composable () -> Unit = {
            val sortShape = RoundedCornerShape(12.dp)
            val sortActive = sortMode != CatalogSortMode.AVAILABILITY
            val sortInk = if (sortActive) {
                if (tokens.isDark) Color(0xFFFDA4AF) else tokens.brand
            } else {
                tokens.textPrimary
            }
            val sortBg: Brush = if (sortActive) {
                SolidColor(tokens.brand.copy(alpha = if (tokens.isDark) 0.18f else 0.10f))
            } else {
                tokens.card
            }
            Row(
                Modifier
                    .clip(sortShape)
                    .background(sortBg)
                    .border(1.dp, if (sortActive) tokens.brand.copy(alpha = 0.45f) else tokens.cardBorder, sortShape)
                    .clickable(onClick = onCycleSort)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("search-sort-btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Canvas(Modifier.size(12.dp)) {
                    val sw = 1.6.dp.toPx()
                    drawLine(sortInk, Offset(size.width * 0.10f, size.height * 0.25f), Offset(size.width * 0.90f, size.height * 0.25f), sw, StrokeCap.Round)
                    drawLine(sortInk, Offset(size.width * 0.27f, size.height * 0.50f), Offset(size.width * 0.73f, size.height * 0.50f), sw, StrokeCap.Round)
                    drawLine(sortInk, Offset(size.width * 0.40f, size.height * 0.75f), Offset(size.width * 0.60f, size.height * 0.75f), sw, StrokeCap.Round)
                }
                Text(
                    text = sortMode.label(arabic),
                    style = ddSt(11f, FontWeight.Bold, sortInk),
                    maxLines = 1,
                )
            }
            // Pinned, not scrolled: the count and the Filters button stay at the trailing edge while the
            // chips move under them.
            if (facets != null) {
                Text(
                    text = if (arabic) isolateNumbers("$resultCount / ${facets.total}") else "$resultCount of ${facets.total}",
                    style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.recessed)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("search-count"),
                    maxLines = 1,
                )
                val activeN = filterState?.activeCount ?: 0
                com.younes.pharmadex.ui.components.FusionFilterIconButton(
                    activeCount = activeN,
                    onClick = onOpenSheet,
                    modifier = Modifier.testTag("search-filters"),
                )
            }
    }
    val stripPad = Modifier.padding(start = horizontalPadding, end = horizontalPadding, top = 8.dp, bottom = 4.dp)
    if (stacked) {
        Column(
            modifier.fillMaxWidth().then(stripPad),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            chipLine(Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(Modifier.weight(1f))
                pinned()
            }
        }
    } else {
        Row(
            modifier.fillMaxWidth().then(stripPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chipLine(Modifier.weight(1f))
            pinned()
        }
    }

}

@Composable
internal fun SearchGroupHeader(
    label: String,
    count: Int,
    dotColor: Color,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(
                text = label,
                style = ddSt(11.5f, FontWeight.ExtraBold, tokens.textSecondary),
                maxLines = 1,
            )
        }
        // The count that used to sit here is the strip's own "16 of 16" chip now; leaving a second
        // number under the row read as a stray badge (owner, 24 Dec 2026).
    }
}

/**
 * The name a group of results belongs to, with how many products sit under it. His mockup of
 * 28 Dec 2026: the trade name reads at the size of a section, and the count beside it is what tells
 * him "Augmentin" here is seventeen products and not one.
 */
@Composable
internal fun NameSectionHeader(
    label: String,
    count: Int,
    tokens: DdTokens,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    /** The only form under this name, drawn in brackets on the same line (his mock, 30 Dec 2026). */
    formLabel: String? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The mock's line: the name in ink, the one form it holds in brackets beside it, and the
        // count on the opposite side. The form rides here only when there is exactly one; a name
        // with two forms keeps its own line per form, so nothing is merged that differs.
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)) { append(label) }
                if (formLabel != null) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = tokens.textSecondary)) {
                        append(" ("); append(formLabel); append(")")
                    }
                }
            },
            style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (arabic) "$count منتج" else "$count products",
            style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
            maxLines = 1,
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider.copy(alpha = 0.55f)))
}

/**
 * One dosage form inside a name. The header is drawn for every form, including one that holds a
 * single product: without it the single card read as part of the section above (29 Dec 2026).
 */
@Composable
internal fun FormSectionHeader(
    label: String,
    count: Int,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tokens.brand.copy(alpha = 0.75f)))
        Text(
            text = label,
            style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
            maxLines = 1,
        )
        Text(
            text = count.toString(),
            style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Shared Grouped Results List (used by both SearchScreen and HomeScreen)
// ---------------------------------------------------------------------------------------------

/**
 * Search grouping, his order of 22 Dec 2026: human medicines first, then biologicals, then every
 * other department (cosmetics, supplements, herbal, devices, biocides, other). Only the group order
 * changes; the relevance order inside a group is left exactly as the search returned it.
 */
internal fun categoryGroup(category: String?): Int = when (category?.trim()?.lowercase()) {
    "drugs", "drug", "medicines", "medicine", "human" -> 0
    "biological", "biologicals", "biologic", "biologics" -> 1
    else -> 2
}

/**
 * True when the query is literally in the name: equal to it, a prefix of it, or the start of one of
 * its words. The list uses this to decide what it may call an exact match, so a misspelling can
 * never be shown under "Exact matches" whatever tier the search engine answered it from (QA round
 * on 1.0.119: "panadl" listed 32 rows as exact, 24 Dec 2026).
 */
internal fun literalNameMatch(query: String, row: SearchIdxRow): Boolean {
    val q = com.younes.pharmadex.data.OfflineBundle.normalizeAr(query).trim()
    if (q.isEmpty()) return true
    val qs = q.replace(" ", "")
    fun hit(name: String?): Boolean {
        val n = com.younes.pharmadex.data.OfflineBundle.normalizeAr(name ?: "").trim()
        if (n.isEmpty()) return false
        if (n == q || n.replace(" ", "") == qs) return true
        if (n.startsWith(q)) return true
        var i = 0
        while (i < n.length) {
            val c = n[i]
            val boundary = i == 0 || !(c.isLetterOrDigit())
            if (boundary && n.startsWith(q, i)) return true
            i++
        }
        return false
    }
    return hit(row.tradeNameEn) || hit(row.tradeNameAr)
}

@Composable
internal fun CatalogResultsList(
    rows: List<SearchIdxRow>,
    sortMode: CatalogSortMode,
    selectedCategory: String?,
    arabic: Boolean,
    tokens: DdTokens,
    onItemClick: (SearchIdxRow) -> Unit,
    modifier: Modifier = Modifier,
    /** What was typed, so the list can tell an exact hit from a spelling suggestion itself. */
    query: String = "",
    /** Room at the end for a bar that floats over the list, so the last card is readable in full. */
    bottomInset: Dp = 14.dp,
    /** The family strip, drawn as the first row of the list so it scrolls and is never clipped. */
    familyChips: List<FamilyChip> = emptyList(),
    pickedFamily: String? = null,
    typed: String = "",
    onPickFamily: (String) -> Unit = {},
) {
    // His ask of 22 Dec 2026: human and biological products come first, ahead of the other
    // departments (cosmetics and the rest stay in the list, below). A stable sort, so the relevance
    // order inside each group is exactly the order the search produced - this groups the list, it
    // does not re-rank it.
    val orderedRows = remember(rows) { rows.sortedBy { categoryGroup(it.category) } }
    val exactRows = remember(orderedRows, sortMode, query) {
        if (sortMode == CatalogSortMode.MATCH) {
            orderedRows.filter { !it.nearMatch && literalNameMatch(query, it) }
        } else emptyList()
    }
    // The owner's grouping (28 Dec 2026): name, then form, then strength. Computed beside the
    // rows, not inside the list builder, so it is worked out once per result set.
    val groupedExact = remember(exactRows, arabic, query) { groupResults(exactRows, arabic, query) }
    val nearRows = remember(orderedRows, sortMode, query) {
        if (sortMode == CatalogSortMode.MATCH) {
            orderedRows.filter { it.nearMatch || !literalNameMatch(query, it) }
        } else emptyList()
    }
    // Every order keeps the headings (owner, 29 Dec 2026). Best match folds by distance; the other
    // orders fold in their own order, so the sort decides which family and which form comes first
    // and the rows inside a form stay in that sort instead of being re-sorted by strength.
    val sortedSplit = remember(orderedRows, sortMode) {
        if (sortMode == CatalogSortMode.MATCH) null
        else com.younes.pharmadex.data.SearchIds.splitForDisplay(orderedRows)
    }
    val groupedLiteral = remember(sortedSplit, arabic) {
        groupResultsKeepingOrder(sortedSplit?.first.orEmpty(), arabic)
    }
    val groupedNear = remember(sortedSplit, arabic) {
        groupResultsKeepingOrder(sortedSplit?.second.orEmpty(), arabic)
    }
    val drawnSoFar = remember(sortedSplit) { intArrayOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The family strip lives here, inside the list: above the list it was clipped away the
        // moment the keyboard opened, which is exactly when a person is typing and wants it.
        if (familyChips.isNotEmpty() && typed.trim().length >= 2) {
            item(key = "family-strip") {
                FamilyChipsRow(
                    chips = if (pickedFamily == null) familyChips else listOf(FamilyChip(pickedFamily, 0)),
                    typed = typed,
                    tokens = tokens,
                    onPick = { onPickFamily(it.label) },
                )
            }
        }
        if (sortMode == CatalogSortMode.MATCH) {
            if (exactRows.isNotEmpty()) {
                item(key = "hdr-exact") {
                    SearchGroupHeader(
                        label = if (arabic) "مطابقة تامة" else "Exact matches",
                        count = exactRows.size,
                        dotColor = sectionDotColor(selectedCategory ?: "drugs"),
                        tokens = tokens,
                    )
                }
                var drawn = 0
                groupedExact.forEach { section ->
                    val onlyForm = section.forms.singleOrNull()
                    item(key = "fam-${section.familyLabel}") {
                        NameSectionHeader(
                            label = section.familyLabel,
                            count = section.productCount,
                            tokens = tokens,
                            arabic = arabic,
                            formLabel = onlyForm?.formLabel,
                        )
                    }
                    section.forms.forEach { form ->
                        // Every form carries its header, a single-product form included. Without it the
                        // one card sat under the family heading with no form of its own, so a tablet
                        // read as part of the oral suspension above it (his report, 29 Dec 2026).
                        if (onlyForm == null) {
                            item(key = "form-${section.familyLabel}-${form.formLabel}") {
                                FormSectionHeader(
                                    label = form.formLabel,
                                    count = form.rows.size,
                                    tokens = tokens,
                                )
                            }
                        }
                        itemsIndexed(
                            form.rows,
                            key = { idx, r -> "grp-${r.productId ?: r.rowNo}-$idx" },
                        ) { idx, row ->
                            val first = drawn == 0 && idx == 0
                            CatalogResultCard(
                                item = row,
                                isArabicView = arabic,
                                showCategory = false,
                                first = first,
                                modifier = if (first) Modifier.drawWithContent {
                                    drawContent()
                                    Perf.end("type-to-first-row")
                                    Perf.end("suggestion-to-results")
                                    Perf.end("results-to-row")
                                } else Modifier,
                                onClick = { onItemClick(row) },
                            )
                        }
                        drawn += form.rows.size
                    }
                }
            }
            if (nearRows.isNotEmpty()) {
                // When nothing matched literally, the first row is a correction of what he typed, so
                // the list says so in one line instead of presenting a different spelling as if it
                // were his (main, 20 Dec 2026, «بتدوّر على …؟»).
                if (exactRows.isEmpty()) {
                    item(key = "near-hint") {
                        val top = nearRows.first()
                        val name = (if (arabic) (top.tradeNameAr ?: top.tradeNameEn) else top.tradeNameEn).trim()
                        Text(
                            text = if (arabic) "بتدوّر على «$name»؟" else "Looking for \"$name\"?",
                            style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        )
                    }
                }
                item(key = "hdr-near") {
                    SearchGroupHeader(
                        label = if (arabic) "أسماء قريبة" else "Similar names",
                        count = nearRows.size,
                        dotColor = Color(0xFF0284C7),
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
                        isArabicView = arabic,
                        showCategory = false,
                        first = exactRows.isEmpty() && idx == 0,
                        modifier = if (exactRows.isEmpty() && idx == 0) Modifier.drawWithContent {
                            drawContent()
                            Perf.end("type-to-first-row")
                            Perf.end("suggestion-to-results")
                            Perf.end("results-to-row")
                        } else Modifier,
                        onClick = { onItemClick(row) },
                    )
                }
            }
        } else {
            // No header over a sorted list: the order is already named in the strip above, and the
            // line repeated it with a dot that meant nothing (owner's device, 24 Dec 2026). The count
            // lives in the strip too, so nothing is lost.
            // A misspelling is labelled in every sort mode, not only under "best match". The band is
            // already on the row and the near band sorts last, so the list splits cleanly: everything
            // above the first near row is a literal match, and the near rows carry the same header the
            // best-match mode uses (owner's device, 27 Dec 2026: a typo's results looked exactly like
            // exact ones).
            drawGroupedRows(
                sections = groupedLiteral,
                arabic = arabic,
                tokens = tokens,
                keyPrefix = "sorted",
                onItemClick = onItemClick,
                drawnSoFar = drawnSoFar,
            )
            if (groupedNear.isNotEmpty()) {
                if (groupedLiteral.isEmpty()) {
                    item(key = "near-hint-sorted") {
                        val top = sortedSplit!!.second.first()
                        val name = (if (arabic) (top.tradeNameAr ?: top.tradeNameEn) else top.tradeNameEn).trim()
                        Text(
                            text = if (arabic) "بتدوّر على «$name»؟" else "Looking for \"$name\"?",
                            style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        )
                    }
                }
                item(key = "hdr-near-sorted") {
                    SearchGroupHeader(
                        label = if (arabic) "أسماء قريبة" else "Similar names",
                        count = sortedSplit!!.second.size,
                        dotColor = Color(0xFF0284C7),
                        tokens = tokens,
                        modifier = if (groupedLiteral.isNotEmpty()) Modifier.padding(top = 6.dp) else Modifier,
                    )
                }
                drawGroupedRows(
                    sections = groupedNear,
                    arabic = arabic,
                    tokens = tokens,
                    keyPrefix = "near-sorted",
                    onItemClick = onItemClick,
                    drawnSoFar = drawnSoFar,
                )
            }
        }
    }
}

/**
 * Draws the folded list: a name header, then a form header when the form holds more than one card,
 * then the cards in the order the chosen sort produced. Used by every order other than best match,
 * so the headings are on screen whatever the sort (owner, 29 Dec 2026).
 */
private fun androidx.compose.foundation.lazy.LazyListScope.drawGroupedRows(
    sections: List<NameSection>,
    arabic: Boolean,
    tokens: DdTokens,
    keyPrefix: String,
    onItemClick: (SearchIdxRow) -> Unit,
    drawnSoFar: IntArray,
) {
    sections.forEachIndexed { si, section ->
        val onlyForm = section.forms.singleOrNull()
        item(key = "$keyPrefix-fam-$si") {
            NameSectionHeader(
                label = section.familyLabel,
                count = section.productCount,
                tokens = tokens,
                arabic = arabic,
                formLabel = onlyForm?.formLabel,
            )
        }
        section.forms.forEachIndexed { fi, form ->
            // The header is drawn for every form, however many products it holds (29 Dec 2026) - and
            // left out when the name holds just the one form, because that form is already named on
            // the name's own line (his mock, 30 Dec 2026).
            if (onlyForm == null) {
                item(key = "$keyPrefix-form-$si-$fi") {
                    FormSectionHeader(label = form.formLabel, count = form.rows.size, tokens = tokens)
                }
            }
            itemsIndexed(
                form.rows,
                key = { idx, r -> "$keyPrefix-${r.productId ?: r.rowNo}-$idx" },
            ) { _, row ->
                val first = drawnSoFar[0] == 0
                CatalogResultCard(
                    item = row,
                    isArabicView = arabic,
                    showCategory = false,
                    first = first,
                    modifier = if (first) Modifier.drawWithContent {
                        drawContent()
                        Perf.end("type-to-first-row")
                        Perf.end("suggestion-to-results")
                        Perf.end("results-to-row")
                    } else Modifier,
                    onClick = { onItemClick(row) },
                )
                drawnSoFar[0]++
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Catalog Result Card
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CatalogResultCard(
    item: SearchIdxRow,
    isArabicView: Boolean,
    showCategory: Boolean,
    first: Boolean,
    modifier: Modifier = Modifier,
    /** T1..T4 from the classification pack, or null when the sheet does not classify this product. */
    legalClass: String? = null,
    /** The sheet's own classification cell for this row, appended after the class reference. */
    legalRefRow: String? = null,
    onClick: () -> Unit,
) {
    val tokens = ddTokens()
    val rawName = if (isArabicView) {
        item.tradeNameAr?.takeIf { hasArabicLetters(it) } ?: item.tradeNameEn
    } else {
        item.tradeNameEn
    }.trim()
    val displayName = when {
        !isArabicView -> rawName
        !hasArabicLetters(rawName) -> ltrRun(rawName)
        else -> isolateNumbers(rawName)
    }

    // The Arabic column first, then the English one. A strength the checker does not recognise used
    // to end the search instead of moving to the next candidate, so a row whose Arabic strength is
    // Arabic text lost its chip on the Arabic card while the English card kept it.
    // One definition of the card's strength, shared with the strength chips, so the badge and the
    // chip that filters it can never name two different things. A strength the pack does not carry
    // is written out rather than left as an empty slot (owner, 24 Dec 2026).
    // No strength in the pack means no chip: a card that says "not specified" is noise on every
    // second row, and the absence is already visible (owner, 24 Dec 2026).
    val strength = cardStrength(item, isArabicView)?.takeIf { it.isNotBlank() }
    // A combination's own list, one entry per substance. Computed here so the badge and the row
    // below it cannot disagree about whether the card carries a combination.
    val strengthPairs = cardStrengthPairs(item, isArabicView)

    val form = DosageForms.display(item.shortFormEn, item.shortFormAr, isArabicView)
    val company = (if (isArabicView) item.companyAr?.takeIf { hasArabicLetters(it) } ?: item.companyEn else item.companyEn)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { if (isArabicView && !hasArabicLetters(it)) ltrRun(it) else it }
    // Only what exists, and nothing where a field is missing: a form the catalogue does not carry
    // used to leave an empty string in the list, so the line read "· 110 ml · Gilbert" with a gap
    // where the form should be, or a lone "—" where nothing was known at all (IMG_2651, 18 Dec
    // 2026). Blank, and the placeholder dashes some rows carry, are dropped rather than printed.

    val rawIng = (if (isArabicView) item.ingredientAr?.takeIf { hasArabicLetters(it) } ?: item.ingredientEn else item.ingredientEn)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    val displayIng = rawIng?.let {
        when {
            !isArabicView -> it
            !hasArabicLetters(it) -> ltrRun(it)
            else -> isolateNumbers(it)
        }
    }

    // A company that is really the active ingredient is not drawn in the company slot.
    //
    // He read the result card as mixing the two up (23 Dec 2026). In the index the company column is
    // a company for all but one row, so this is a guard rather than a fix: when the pack puts the
    // ingredient where the company belongs, the slot stays empty instead of printing the ingredient a
    // second time under the name it is already shown with.
    val companyNotIngredient = company?.takeIf { c ->
        val ing = (item.ingredientEn ?: "").trim()
        ing.isEmpty() || !c.equals(ing, ignoreCase = true)
    }

    val priceText = (item.price?.takeIf { it.isNotBlank() } ?: item.finalPrice?.takeIf { it.isNotBlank() })?.trim()

    val ctx = LocalContext.current

    // The legal classification, when this product has one: from the caller when it already knows,
    // otherwise from the classification pack by PD-MED code. Null means the sheet does not classify
    // it, and then neither the strip nor the box is drawn.
    val legalEntry = remember(item.productId, legalClass, legalRefRow) {
        val fromPack = if (legalClass == null) LegalClassStore.of(ctx.applicationContext, item.productId) else null
        LegalClass.of(legalClass ?: fromPack?.cls)?.let { cls -> cls to (legalRefRow ?: fromPack?.refRow) }
    }
    // The search payload does not always carry the company, so a row without one resolves it from the
    // catalogue on the phone by product id - the same join the detail page reads.
    val companyNames by produceState<Pair<String?, String?>>(
        initialValue = item.companyEn to item.companyAr,
        item.productId, item.companyEn, item.companyAr,
    ) {
        // The payload's company column is the ingredient on some rows (his card, 23 Dec 2026: the
        // logo lookup was handed "Amoxicillin, Clavulanic Acid" for an Augmentin card). When that is
        // what it says, the pack is asked for the real company rather than trusting the row.
        val looksLikeIngredient = run {
            val c = item.companyEn?.trim().orEmpty()
            val ing = item.ingredientEn?.trim().orEmpty()
            c.isNotEmpty() && ing.isNotEmpty() && c.equals(ing, ignoreCase = true)
        }
        value = if (
            ((!item.companyEn.isNullOrBlank() || !item.companyAr.isNullOrBlank()) && !looksLikeIngredient) ||
            item.productId.isNullOrBlank()
        ) {
            item.companyEn to item.companyAr
        } else {
            withContext(Dispatchers.IO) {
                runCatching { StaticCatalog.identityFor(ctx.applicationContext, item.productId!!) }.getOrNull()
                    ?.let { it.companyEn to it.companyAr } ?: (null to null)
            }
        }
    }
    // Nothing is advertised today: the pack's column defaults to 0 on every row, so this is false
    // unless a row is set.
    val advertised by produceState(initialValue = false, item.productId) {
        value = if (item.productId.isNullOrBlank()) false else withContext(Dispatchers.IO) {
            runCatching { StaticCatalog.isAdvertised(ctx.applicationContext, item.productId!!) }.getOrDefault(false)
        }
    }
    // The route and the product row's own pack size are not in the search payload, so they come from
    // the pack by product id, the same way a missing company does.
    val extras by produceState<StaticCatalog.CardExtras?>(
        initialValue = null,
        item.productId,
    ) {
        value = if (item.productId.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { StaticCatalog.cardExtras(ctx.applicationContext, item.productId!!) }.getOrNull()
        }
    }
    // Arabic takes the Arabic route when the catalogue has one and falls back to the English one, the
    // same rule the detail hero's route tile follows. No route means no field on the line.
    val route = (if (isArabicView) {
        item.routeStdAr?.takeIf { it.isNotBlank() } ?: item.routeStd?.takeIf { it.isNotBlank() }
            ?: extras?.routeAr?.takeIf { it.isNotBlank() } ?: extras?.routeEn
    } else {
        item.routeStd?.takeIf { it.isNotBlank() } ?: extras?.routeEn
    })
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { if (isArabicView && !hasArabicLetters(it)) ltrRun(it) else it }
    // The product row's own pack size is clean, so it is shown as it is. The parsed prices-pack size
    // is only the fallback, and the row's description is never printed raw.
    val packRow = (if (isArabicView) extras?.packAr?.takeIf { it.isNotBlank() } ?: extras?.packEn else extras?.packEn)
        ?.trim()
        ?.takeIf { it.isNotEmpty() && it.any(Char::isDigit) }
    val pack = (packRow ?: (if (isArabicView) item.packSizeAr ?: item.packSizeEn else item.packSizeEn))
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { if (isArabicView) isolateNumbers(it) else it }
    // form · route · pack · company: the line is drawn on one line and truncates its end, so the
    // company goes first and the pack next while the form and the route always survive.
    val localizedPack = pack?.let { if (isArabicView) formatArabicPackUnits(it) else it }
    val availStatusKey = item.availStatus?.trim()?.lowercase()
    // The status and the recorded percentage, both from the prices pack: "Available 85%". The figure
    // is the pack's own ratio, printed as a percentage and never invented; a product with no
    // recorded percentage keeps the status alone rather than a made-up number.
    // The pack stores the ratio as a percentage already (0.143 to 100 in prices.v1.db), so it is
    // printed as it is - rounding a 0.143 down to 0% is honest, multiplying it to 14% would not be.
    val availPctText = item.availPct?.let { raw ->
        val rounded = raw.roundToInt().coerceIn(0, 100)
        if (isArabicView) isolateNumbers("$rounded%") else "$rounded%"
    }
    val availText = if (!availStatusKey.isNullOrBlank()) {
        val base = availabilityLabel(availStatusKey, isArabicView)
        if (availPctText != null && availabilityKnown(availStatusKey)) "$base $availPctText" else base
    } else null
    // Compact pipe-separated metadata line: ١٥ جم | كريم | الشركة المصنعة
    // His word on 22 Dec 2026: no multi-company card at all. Every company's product is its own
    // result row with its own company, form, pack and price, so the card never groups or labels.
    // One pack size only: the final one ("80 ml", "10 tablets"), never both numbers together.
    // The name the card actually prints, so the pack line can prefer a size the name states.
    // `item.name` does not exist on SearchIdxRow - the row carries tradeNameEn/tradeNameAr and the
    // card resolves them into displayName (builds 1415 and 1416 died on that reference, 23 Dec 2026).
    val packLine = singlePackSize(localizedPack, displayName)
    val metaLine = resultMetaLine(form, route, packLine, companyNotIngredient)
    // The mark belongs to the company the card actually shows, so the lookup takes the same name the
    // footer prints and only falls back to the payload's column. Handing it the ingredient is how the
    // card drew no mark at all on his phone (23 Dec 2026).
    //
    // The logo keys in the pack are Latin ("october pharma"), so the lookup asks with the English
    // company name even on an Arabic card: matching an Arabic display name against those keys found
    // nothing, and the Arabic cards drew no watermark (his report, 24 Dec 2026).
    val companyEnClean = item.companyEn?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals(item.ingredientEn?.trim(), ignoreCase = true) }
    val logoName = companyEnClean
        ?: companyNotIngredient?.takeIf { it.isNotBlank() }
        ?: companyNames.first?.takeIf { it.isNotBlank() }
        ?: companyNames.second?.takeIf { it.isNotBlank() }
    // The monochrome set in both themes, tinted by the theme: dark ink on the light themes, white on
    // the dark ones. The coloured png set is not used by this card any more (his call, 21 Dec 2026,
    // superseding the coloured-logo answer of an hour earlier). A company with no png_mono still
    // draws nothing rather than falling back to the coloured art.
    val logoInk = if (tokens.isDark) Color.White else Color(0xFF0F172A)
    val companyLogo by produceState<android.graphics.Bitmap?>(initialValue = null, logoName) {
        value = if (logoName == null) null else withContext(Dispatchers.IO) {
            runCatching {
                CompanyLogoStore.forManufacturer(ctx.applicationContext, logoName, monochrome = true)
            }.getOrNull()
        }
    }

    // Both are pixels read off the layout, and both are used as Floats beside Size and dp: keeping
    // them as Int here is what made watermarkBox(size.width, size.height, footerHeight, aspect) a
    // compile error on 23 Dec 2026 - "actual type is kotlin.Int, but kotlin.Float was expected".
    var priceCellWidth by remember { mutableStateOf(0f) }
    // The ingredient row's height, so the watermark can stop just above it.
    var footerHeight by remember { mutableStateOf(0f) }

    val cs = CategoryStyles.of(item.category)
    val formKind = DosageForms.kindFor(item.shortFormEn ?: item.shortFormAr, item.category)
    val form3dRes = DosageForm3dIcons.drawableFor(null, item.shortFormEn, item.shortFormAr, route, item.category)
    // His final word, 23 Dec 2026: the card behaves exactly as it did in 1.0.108 - the pack shot
    // takes the dosage-form slot when the images pack has one for this product, and a product with no
    // photo keeps the drawn artwork. Nothing sits beside the name.
    val productImage by produceState<android.graphics.Bitmap?>(initialValue = null, item.productId) {
        value = if (item.productId.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { ProductImageStore.forProduct(ctx.applicationContext, item.productId) }.getOrNull()
        }
    }
    val cardPalette = DosageForm3dIcons.cardPalette(formKind, item.category, tokens.isDark)
    val cardShape = RoundedCornerShape(17.dp)
    // The card's own surface. The theme's card brush is white on the light themes - the plain surface
    // he asked for - and the palette gradient is what the dark theme has always drawn. The gold is for
    // an advertised product; nothing is advertised today. All three are brushes, which is what the
    // background call takes.
    val cardSurface: Brush = when {
        advertised -> SolidColor(Color(0xFFF5C542).copy(alpha = if (tokens.isDark) 0.22f else 0.16f))
        tokens.isDark -> cardPalette.background
        else -> tokens.card
    }

    Column(modifier.fillMaxWidth()) {
        if (showCategory) {
            Text(
                text = if (isArabicView) cs.labelAr else cs.labelEn,
                style = ddSt(11.5f, FontWeight.ExtraBold, tokens.textSecondary),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = if (first) 2.dp else 10.dp, bottom = 6.dp),
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                // His note of 22 Dec 2026: every card carries its own type's colour, the same colour as
                // that type's filter-chip dot - human medicines the green, then each type's own dot
                // colour. A tint over the card's palette, never a flood. An advertised product takes the
                // gold instead; nothing is advertised today, so no card draws gold.
                // His call, 23 Dec 2026: the card itself is a plain surface in the light theme, and
                // the category colour lives on the ingredient strip at the bottom. A tinted card made
                // every row look like a category banner; the colour now marks the one line that is
                // about the drug's kind. The dark theme keeps the card it already had.
                .background(brush = cardSurface)
                .border(1.dp, cardPalette.border, cardShape)
                .clickable(onClick = onClick)
                .drawWithContent {
                    val bmp = companyLogo
                    // Not gated on the price cell any more: a card with no price drew no mark at all,
                    // because the width it positions against was still zero.
                    if (bmp != null) {
                        // The mark is a watermark: drawn behind the content (drawContent comes after),
                        // so the price, the name and the meta line all sit on top of it. Its size and
                        // place are his final word of 23 Dec 2026, spelled out below.
                        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                        val pad = 10.dp.toPx()
                        // His word, 23 Dec 2026: the mark sits 12dp further toward the price than the
                        // 8dp gap it had - left in Arabic, right in English, which is the same
                        // trailing-edge direction the code already reads from the layout.
                        val gap = (-4).dp.toPx()
                        // The band runs from the card's top to the divider over the ingredient row.
                        val bandBottom = (size.height - footerHeight).coerceAtLeast(0f)
                        // His final word on the mark, 23 Dec 2026: 80% of the card body's own height
                        // (the card down to the divider over the ingredient row), never more than a
                        // third of the card's width - a wider logo is scaled down to fit that third
                        // with its own proportions, never stretched - and placed just inside the price
                        // column instead of the middle of the card. Behind the content, same tint,
                        // same alpha, clipped to the card's rounded bounds.
                        val (w, h) = watermarkBox(size.width, size.height, footerHeight, aspect)
                        // The price column sits on the trailing edge in both directions: on the left
                        // in Arabic, on the right in English. The mark starts just inside it, so the
                        // price keeps a column of its own and the mark fills the body beside it.
                        val rtl = layoutDirection == LayoutDirection.Rtl
                        val x = if (rtl) {
                            (priceCellWidth + gap).coerceAtMost((size.width - w).coerceAtLeast(0f))
                        } else {
                            (size.width - priceCellWidth - gap - w).coerceAtLeast(0f)
                        }
                        val y = ((bandBottom - h) / 2f).coerceAtLeast(0f)
                        clipRect(top = 0f, bottom = bandBottom) {
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = IntOffset(x.toInt(), y.toInt()),
                                dstSize = IntSize(w.toInt(), h.toInt()),
                                // 5% was invisible on his phone: the mark he approved in the mockup
                                // could not be seen on a real card, which is why he reported the
                                // background logo as missing (23 Dec 2026). Still a watermark - the
                                // name, the meta line and the price stay on top of it - but a mark
                                // that is actually there.
                                // 0.13 was measured against the test stand-in, a solid grey disc; a real
                                // mono logo is thin strokes and vanished at that alpha on the phone
                                // (23 Dec 2026). 0.22/0.24 made the mark's lettering read through the
                                // product name and the price (QA round on 1.0.119, 24 Dec 2026), so it
                                // is a mark behind the content again: still visible, never competing.
                                alpha = if (tokens.isDark) 0.14f else 0.15f,
                                colorFilter = ColorFilter.tint(logoInk, BlendMode.SrcIn),
                            )
                        }
                    }
                    drawContent()
                }
        ) {
            // Top Row: Frameless 3D Form Artwork + Name/Strength/Meta + Frameless Symmetrical Price
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val shot = productImage
                    if (shot != null) {
                        Image(
                            bitmap = shot.asImageBitmap(),
                            contentDescription = form,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(form3dRes),
                            contentDescription = form,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(Modifier.width(9.dp))

                // At a large system font the name was cut to "Panadol ..." while the price kept its full
                // width (user crawl, 21 Dec 2026, 2.0x). Above 1.3x the name gets two lines and the
                // strength badge moves under it, so the name is the thing that survives the squeeze.
                val bigRow = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
                // His screenshot, 23 Dec 2026: a long strength ("156.25 mg / 5 ml", "457 mg / 5 ml",
                // "1100 microgram + 99 mg + 25 mg + ...") took the width it wanted and the name was
                // squeezed to nothing under it. A strength that cannot sit beside the name now takes
                // its own line under it, so the name always gets the full width.
                // His rule, 23 Dec 2026: the name never carries the strength. The card prints the name
                // without it and the badge beside it, so the same numbers are not read twice. Whether
                // the badge sits beside the name is decided by measuring them, not by their length.
                val titleName = displayNameWithoutStrength(displayName)
                val strengthBadge: @Composable () -> Unit = {
                    val badgeBg = if (tokens.isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF111318).copy(alpha = 0.07f)
                    // A combination prints one line per ingredient: "name strength". His screenshot,
                    // 25 Dec 2026, was every concentration welded into one chip.
                    val pairs = cardStrengthPairs(item, isArabicView)
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        if (pairs != null) {
                            Column {
                                pairs.forEach { (name, value) ->
                                    Text(
                                        text = "\u2066" + name + " " + value + "\u2069",
                                        style = ddSt(10f, FontWeight.ExtraBold, tokens.textPrimary, lh = 13f),
                                        // Whole, never cut: at the largest text size the substance
                                        // and its strength no longer fit one line and the chip used
                                        // to lose the number ("Hydrochlorothiazide 12.5") - QA
                                        // round 3 at 200% on 1.0.181, 26 Dec 2026.
                                        maxLines = 2,
                                        overflow = TextOverflow.Clip,
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "\u2066" + (strength ?: "") + "\u2069",
                                style = ddSt(10f, FontWeight.ExtraBold, tokens.textPrimary, lh = 14f),
                                // Whole, never cut: a strength that needs two lines gets them.
                                maxLines = 2,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    // His correction, 23 Dec 2026: the search card carries no product photo at all -
                    // the drawn dosage form only, exactly as it was before the photos existed.
                    NameAndBadge(
                        name = titleName,
                        // No strength, no chip: the badge is drawn only when the pack carries one. A
                        // combination is drawn under the name instead (see below).
                        badge = if (strength != null && strengthPairs == null) strengthBadge else null,
                        forceOwnLine = bigRow,
                        tokens = tokens,
                    )
                    // A combination prints one line per substance, on its own line under the name.
                    // Inside the name's row the badge was measured against the name and dropped, so
                    // the card lost its strength entirely (QA round 2 on 1.0.178, 26 Dec 2026).
                    if (strengthPairs != null) {
                        Spacer(Modifier.height(3.dp))
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (tokens.isDark) Color.White.copy(alpha = 0.09f)
                                    else Color(0xFF111318).copy(alpha = 0.07f)
                                )
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        ) {
                            strengthPairs.forEach { (substance, value) ->
                                Text(
                                    text = "\u2066" + substance + " " + value + "\u2069",
                                    style = ddSt(10f, FontWeight.ExtraBold, tokens.textPrimary, lh = 13f),
                                    // Same rule as the badge above: two lines before a cut.
                                    maxLines = 2,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }
                    }
                    // The class strip sits on its own full-width line between the name and the meta
                    // line, so it never squeezes the name and never truncates the manufacturer. A
                    // product the sheet does not classify draws nothing here at all.
                    legalEntry?.let { (cls, _) ->
                        LegalClassStrip(cls = cls, arabic = isArabicView, tokens = tokens)
                    }
                    if (metaLine.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = resultMetaLineStyled(form, route, packLine, companyNotIngredient),
                            style = ddSt(11.2f, FontWeight.SemiBold, tokens.textSecondary, lh = 15f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                CatalogPriceCell(
                    priceText = priceText,
                    isArabicView = isArabicView,
                    tokens = tokens,
                    palette = cardPalette,
                    // A fixed width: a price that grew with its own digits pushed the name around and
                    // made two cards of one list disagree about where the name ends (owner, 24 Dec 2026).
                    modifier = Modifier
                        .widthIn(min = 68.dp)
                        .onSizeChanged { priceCellWidth = it.width.toFloat() },
                )
            }

            // Compact Footer Strip: Active Ingredient (start) + Availability Pill (end)
            if (displayIng != null || availText != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF0F172A).copy(alpha = 0.055f))
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        // The one coloured part of the card: the ingredient strip, in the colour of the
                        // drug's category - the same colour its dot carries in the departments list.
                        // A gradient that starts at the strip's leading edge and fades out, so the text
                        // keeps its contrast at both ends of the line.
                        .background(
                            // His correction of 23 Dec 2026, after the first frames: the gradient starts
                            // where the text starts, not at the strip's geometric left edge. Arabic reads
                            // right to left, so there the strong end is on the right and it fades leftward.
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                if (isArabicView) {
                                    listOf(
                                        sectionDotColor(item.category).copy(alpha = if (tokens.isDark) 0.06f else 0.03f),
                                        sectionDotColor(item.category).copy(alpha = if (tokens.isDark) 0.30f else 0.17f),
                                    )
                                } else {
                                    listOf(
                                        sectionDotColor(item.category).copy(alpha = if (tokens.isDark) 0.30f else 0.17f),
                                        sectionDotColor(item.category).copy(alpha = if (tokens.isDark) 0.06f else 0.03f),
                                    )
                                }
                            )
                        )
                        .onSizeChanged { footerHeight = it.height.toFloat() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (displayIng != null) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PdIcon(PdIcons.Molecule, null, tint = tokens.textSecondary.copy(alpha = 0.8f), size = 12.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = displayIng,
                                style = ddSt(11f, FontWeight.Bold, tokens.textSecondary, lh = 15f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    if (availText != null) {
                        AvailabilityStatusPill(
                            statusKey = availStatusKey,
                            label = availText,
                            isDark = tokens.isDark,
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun AvailabilityStatusPill(
    statusKey: String?,
    label: String,
    isDark: Boolean,
) {
    val (bg, fg) = when (statusKey) {
        "available" -> if (isDark) Color(0x2E10B981) to Color(0xFF34D399) else Color(0xFFD1FAE5) to Color(0xFF047857)
        "scarce" -> if (isDark) Color(0x2EF59E0B) to Color(0xFFFBBF24) else Color(0xFFFEF3C7) to Color(0xFFB45309)
        "unavailable" -> if (isDark) Color(0x2EEF4444) to Color(0xFFF87171) else Color(0xFFFEE2E2) to Color(0xFFB91C1C)
        else -> if (isDark) Color(0x1FFFFFFF) to Color(0xFF94A3B8) else Color(0xFFE2E8F0) to Color(0xFF475569)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(5.5.dp).clip(CircleShape).background(fg))
        Text(
            text = label,
            style = ddSt(10f, FontWeight.ExtraBold, fg, lh = 14f),
            maxLines = 1,
        )
    }
}

@Composable
private fun CatalogPriceCell(
    priceText: String?,
    isArabicView: Boolean,
    tokens: DdTokens,
    palette: CardGradientPalette,
    modifier: Modifier = Modifier,
) {
    if (priceText != null) {
        val numeric = Regex("""\d+(?:[.,]\d+)?""").find(priceText)?.value?.replace(',', '.')?.toDoubleOrNull()
        val intPart: String
        val decPart: String
        if (numeric != null) {
            val formatted = String.format(java.util.Locale.US, "%.2f", numeric)
            val parts = formatted.split('.')
            intPart = parts[0]
            decPart = parts.getOrElse(1) { "00" }
        } else {
            intPart = priceText
            decPart = ""
        }
        Column(modifier = modifier, horizontalAlignment = Alignment.End) {
            PriceBox(
                integer = intPart,
                decimals = decPart,
                currency = if (isArabicView) "ج.م" else "EGP",
                color = palette.priceSolid,
                currencyColor = palette.priceCurrencyColor,
                numberFont = PdFont.Poppins,
                currencyFont = PdFont.Cairo,
                // His correction of 23 Dec 2026: the block goes back to its 1.0.91 height, and the
                // currency sits a little shorter than it did there, on the number's own baseline.
                height = 21.dp,
                currencyScale = 0.35f,
            )
        }
    } else {
        Box(
            Modifier
                .then(modifier)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isArabicView) "غير مسعّر" else "No price",
                style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.78f), lh = 12f),
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatArabicPackUnits(raw: String): String = raw
    .replace(Regex("""\b(?:gm|g)\b""", RegexOption.IGNORE_CASE), "جم")
    .replace(Regex("""\bml\b""", RegexOption.IGNORE_CASE), "مل")

private val STRENGTH_RE = Regex(
    // A strength written as a ratio is still a strength: "125/31.25 mg/5 ml" is the amoxicillin
    // suspension's own way of writing it, and the pattern used to read only the first number, find no
    // unit behind it, and drop the badge. Two Augram tablets then drew identical cards at the same
    // price with nothing to tell them apart (his screenshot, 28 Dec 2026).
    // An SPF is not a dose, but it is the one number a sunscreen's card has to carry, and the
    // checker used to drop it, so every sunscreen drew a card with no strength at all (main,
    // 28 Dec 2026: show it like any other strength).
    """^\s*(?:spf\s*\d+(?:[.,]\d+)?\s*\+?""" +
        """|\d+(?:[.,]\d+)?(?:\s*/\s*\d+(?:[.,]\d+)?)*\s*(?:[-–]\s*\d+(?:[.,]\d+)?\s*)?""" +
        """(?:%|٪|(?:mg|mcg|µg|μg|gm|g|ml|l|iu|u|units?|meq|mmol|mol)\b""" +
        """(?:\s*/\s*\d+(?:[.,]\d+)?\s*(?:ml|l|g|dose|tablet|tab|caps?)?)?""" +
        """|(?:ميكروجرام|ملجم|ملغ|مجم|كجم|جرام|جم|مل|لتر|وحدات|وحدة)))""",
    RegexOption.IGNORE_CASE,
)

/** True only for a value that reads as a strength: 500 mg, 0.5%, 10,000 IU, 250-500 mg. */
internal fun isRealStrength(value: String): Boolean = STRENGTH_RE.containsMatchIn(value)

/** Dosage-form icon for the card's icon box, from the row's form text, in the sheet's artwork. */
private fun formIcon(form: String?): ImageVector =
    DosageForms.kindOf(form)?.icon ?: PdIcons.Package

/**
 * The card's second line: the form, the pack and the company, in that order, separated by the same
 * dot - and only the parts the catalogue actually carries.
 *
 * A missing field must leave no trace: not an empty slot between two separators, and not a dash
 * standing in for something nobody knows. All three missing means no line at all, which the caller
 * gets back as an empty string and does not draw.
 */
/**
 * The name and the strength badge, placed by measuring them instead of by a rule of thumb.
 *
 * The badge stays beside the name whenever the two really fit on one line - the name is measured at
 * its natural width and the badge at its own - and drops under the name only when they do not. A
 * system font above 1.3x forces its own line, because there the name needs the whole width to keep
 * its words (his call, 21 Dec 2026).
 */
@Composable
private fun NameAndBadge(
    name: String,
    badge: (@Composable () -> Unit)?,
    forceOwnLine: Boolean,
    tokens: DdTokens,
) {
    // His report, 24 Dec 2026: in Arabic the strength badge came before the name and pushed the name
    // toward the price. The row must read, from the right: product icon, name, strength, price. This
    // layout places its two parts at absolute pixels, so it has to mirror itself: in RTL the name
    // sits at the box's right edge (the edge nearest the icon) and the badge goes to its left.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val nameStyle = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary, lh = 18f)
    // One place for the badge, on every card (owner, 24 Dec 2026): the end of the name's own area,
    // level with the first line. It used to jump between beside the name and under it depending on
    // how long that name was, which made two cards of the same list look like two designs and moved
    // the row's height about. The name keeps two lines inside the room that is left, and the badge
    // never moves while it wraps.
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val maxW = constraints.maxWidth
        val gap = 6.dp.roundToPx()
        val badgePlaceable = badge?.let { b ->
            subcompose("badge", b).first().measure(Constraints(maxWidth = maxW))
        }
        // Beside the name only when the two really fit on one line; otherwise the badge takes its
        // own line under the name, whole (owner, 24 Dec 2026: a long strength like
        // "1100 microgram + 99 mg + 25 mg" must never be cut).
        val natural = subcompose("probe") {
            Text(name, style = nameStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }.first().measure(Constraints(maxWidth = maxW))
        val fitsBeside = badgePlaceable != null && natural.width + gap + badgePlaceable.width <= maxW
        if (fitsBeside && badgePlaceable != null) {
            val namePlaceable = subcompose("name") {
                Text(name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }.first().measure(Constraints(maxWidth = (maxW - gap - badgePlaceable.width).coerceAtLeast(0)))
            val h = maxOf(namePlaceable.height, badgePlaceable.height)
            layout(maxW, h) {
                if (rtl) {
                    val nameX = maxW - namePlaceable.width
                    namePlaceable.place(nameX, 0)
                    badgePlaceable.place(nameX - gap - badgePlaceable.width, 0)
                } else {
                    namePlaceable.place(0, 0)
                    badgePlaceable.place(namePlaceable.width + gap, 0)
                }
            }
        } else {
            val namePlaceable = subcompose("name") {
                Text(name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }.first().measure(Constraints(maxWidth = maxW))
            val gapY = if (badgePlaceable != null) 3.dp.roundToPx() else 0
            val h = namePlaceable.height + (badgePlaceable?.let { gapY + it.height } ?: 0)
            layout(maxW, h) {
                if (rtl) {
                    namePlaceable.place(maxW - namePlaceable.width, 0)
                    badgePlaceable?.place(maxW - badgePlaceable.width, namePlaceable.height + gapY)
                } else {
                    namePlaceable.place(0, 0)
                    badgePlaceable?.place(0, namePlaceable.height + gapY)
                }
            }
        }
    }
}

/**
 * The product name as the card prints it: with the strength taken out.
 *
 * His rule, 23 Dec 2026: "I do not want the name to carry the strength at all". Every number that
 * carries a unit is dropped together with its unit - "600 mg", "75/400 mg/5 ml", "(15 ml)",
 * "0.05 %" - so "اوجماسيلين 75/400 مجم/5 مل معلق" prints as "اوجماسيلين معلق" and
 * "Zithromax 600 mg (15 ml) suspension 200 mg/5 ml" as "Zithromax suspension". A number with no
 * unit is left alone: it belongs to the brand, not to a dose ("B12", "D3", "Co Q10", "56/514").
 * The stored name never changes - this is a display rule only.
 */
internal fun displayNameWithoutStrength(name: String?): String {
    val raw = name?.trim().orEmpty()
    if (raw.isEmpty()) return raw
    val units = "(?:miu|i\\.?\\s?u\\.?|mg|mcg|µg|ug|g|ml|%|مجم|مل|جم|ميكروجرام|ميكروغرام|وحدة|وحدات)"
    val number = "\\d+(?:[.,]\\d+)?"
    val dose = Regex(
        "\\(?\\s*" + number + "(?:\\s*[/+\\-]\\s*" + number + ")*\\s*" + units +
            "(?:\\s*/\\s*(?:" + number + "\\s*)?" + units + ")?\\s*\\)?",
        RegexOption.IGNORE_CASE,
    )
    var out = dose.replace(raw, " ")
    out = out.replace(Regex("\\s+"), " ")
    // A bracket the removed dose left without a partner ("(15 ml)") must not survive as a stray.
    while (out.count { it == ')' } > out.count { it == '(' }) {
        val i = out.lastIndexOf(')')
        out = out.removeRange(i, i + 1)
    }
    while (out.count { it == '(' } > out.count { it == ')' }) {
        val i = out.lastIndexOf('(')
        out = out.removeRange(i, i + 1)
    }
    out = out.replace(Regex("\\(\\s*\\)"), " ")
    out = out.replace(Regex("\\s*([,،])(\\s*[,،])+"), "$1")
    out = out.replace(Regex("\\s+([,،])"), "$1")
    out = out.trim().trim(',', '،').trim()
    return out.ifEmpty { raw }
}


internal fun resultMetaLine(form: String?, route: String?, pack: String?, company: String?): String {
    fun clean(v: String?): String? = v?.trim()?.takeIf { it.isNotEmpty() && it != "—" && it != "-" && it != "null" }
    // His final word on 23 Dec 2026: exactly four slots, in this order - pack size, dosage form,
    // route of administration, company. The strength is gone from this line: it lives in the badge
    // above and on the product page, so the card never repeats it.
    return listOfNotNull(clean(pack), clean(form), clean(route), clean(company)).joinToString(" | ")
}

/**
 * The pack size is one slot, and the catalogue often carries two numbers in it ("5 ml; 80 ml" for a
 * bottle and its fill, "1 g; 14 tab" for a vial and its tablets). He asked for the final pack size
 * only, so the last segment wins and the earlier ones are dropped.
 */
internal fun singlePackSize(pack: String?, nameHint: String? = null): String? {
    val p = pack?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    // The catalogue writes the pack several ways: "5 ml; 80 ml" (dose then bottle), "1 g; 14 tab",
    // and rows that carry the same value twice or more ("15 ml | 15 ml | 22.5 ml | 22.5 ml"). His
    // Zithromax card printed all four (23 Dec 2026), so every separator is split and the repeats
    // dropped before one value is chosen.
    val parts = p.split(';', '|', '؛').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (parts.size <= 1) return parts.firstOrNull() ?: p
    // One value, the one the product is sold in: a size the name already states wins ("Zithromax
    // 600 mg (15 ml)"), otherwise the last is the pack the earlier numbers add up to ("5 ml; 80 ml").
    val hint = nameHint?.lowercase().orEmpty()
    if (hint.isNotEmpty()) {
        val named = parts.firstOrNull { hint.contains(it.lowercase()) }
        if (named != null) return named
    }
    return parts.last()
}

/**
 * The same line as [resultMetaLine], with the dosage form set in bold: his close-up of the price asks
 * for the form to carry more weight than the pack and the company beside it. The parts and their
 * order are shared with [resultMetaLine], so a missing field still leaves no trace.
 */
internal fun resultMetaLineStyled(form: String?, route: String?, pack: String?, company: String?): AnnotatedString {
    fun clean(v: String?): String? = v?.trim()?.takeIf { it.isNotEmpty() && it != "—" && it != "-" && it != "null" }
    val parts = listOfNotNull(
        clean(pack)?.let { it to false },
        clean(form)?.let { it to true },
        clean(route)?.let { it to false },
        clean(company)?.let { it to false },
    )
    return buildAnnotatedString {
        parts.forEachIndexed { index, (text, bold) ->
            if (index > 0) append(" | ")
            if (bold) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text) }
            } else {
                append(text)
            }
        }
    }
}
