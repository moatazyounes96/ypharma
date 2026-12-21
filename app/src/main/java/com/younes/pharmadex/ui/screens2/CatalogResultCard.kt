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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.younes.pharmadex.data.OfflineBundle
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.StaticCatalog
import com.younes.pharmadex.data.v3.PdCatalog
import com.younes.pharmadex.hasArabicLetters
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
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
    if (localContext != null && !local.ready && DeviceDb.hasDatabase(localContext)) {
        withContext(Dispatchers.IO) {
            local.load(localContext.applicationContext)
        }
    }
    val fromDb = if (localContext != null) {
        withContext(Dispatchers.IO) {
            runCatching { local.searchFromDb(localContext.applicationContext, query, dept) }.getOrNull()
        }
    } else null
    if (fromDb != null) {
        return Resource.Success(
            if (localContext == null) fromDb
            else withContext(Dispatchers.IO) { orderByAvailability(localContext.applicationContext, fromDb) }
        )
    }

    val found = withContext(Dispatchers.Default) {
        local.search(query, dept)
    }
    found?.let { return Resource.Success(it) }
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
    if (rows.size < 2) return rows
    val info = com.younes.pharmadex.data.StaticCatalog.availabilityBatch(ctx, rows.mapNotNull { it.productId })
    if (info.isEmpty()) return rows
    fun rank(s: String?): Int = when (s?.trim()?.lowercase()) {
        "available" -> 0
        "scarce" -> 1
        "unavailable" -> 2
        else -> 3
    }
    return rows
        .map { r -> info[r.productId]?.let { r.copy(availStatus = it.status, availPct = it.pct) } ?: r }
        .sortedWith(
            compareBy<SearchIdxRow> { rank(it.availStatus) }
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

internal enum class CatalogSortMode { MATCH, PRICE_ASC, PRICE_DESC }

internal fun CatalogSortMode.next(): CatalogSortMode = when (this) {
    CatalogSortMode.MATCH -> CatalogSortMode.PRICE_ASC
    CatalogSortMode.PRICE_ASC -> CatalogSortMode.PRICE_DESC
    CatalogSortMode.PRICE_DESC -> CatalogSortMode.MATCH
}

internal fun CatalogSortMode.label(arabic: Boolean): String = when (this) {
    CatalogSortMode.MATCH -> if (arabic) "المطابقة" else "Best match"
    CatalogSortMode.PRICE_ASC -> if (arabic) "الأقل سعرًا" else "Lowest price"
    CatalogSortMode.PRICE_DESC -> if (arabic) "الأعلى سعرًا" else "Highest price"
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

internal fun applyDosageAndSort(
    rows: List<SearchIdxRow>,
    dosageFilter: String,
    sortMode: CatalogSortMode,
): List<SearchIdxRow> {
    val filtered = if (dosageFilter == "all") rows else rows.filter { matchesDosageFilter(it, dosageFilter) }
    return when (sortMode) {
        CatalogSortMode.MATCH -> filtered
        CatalogSortMode.PRICE_ASC -> filtered.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenBy { numericPriceOf(it) ?: Double.MAX_VALUE }
        )
        CatalogSortMode.PRICE_DESC -> filtered.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenByDescending { numericPriceOf(it) ?: Double.MIN_VALUE }
        )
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
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.20f), pillShape)
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 5.dp)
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
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyRow(
            modifier = Modifier
                .weight(1f)
                .testTag("search-form-chips"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(CATALOG_DOSAGE_FILTERS, key = { it.id }) { filter ->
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
        }

        val sortShape = RoundedCornerShape(12.dp)
        val sortActive = sortMode != CatalogSortMode.MATCH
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
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = count.toString(),
                    style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Shared Grouped Results List (used by both SearchScreen and HomeScreen)
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CatalogResultsList(
    rows: List<SearchIdxRow>,
    sortMode: CatalogSortMode,
    selectedCategory: String?,
    arabic: Boolean,
    tokens: DdTokens,
    onItemClick: (SearchIdxRow) -> Unit,
    modifier: Modifier = Modifier,
    query: String? = null,
) {
    val exactRows = remember(rows, sortMode) {
        if (sortMode == CatalogSortMode.MATCH) rows.filter { !it.nearMatch } else emptyList()
    }
    val nearRows = remember(rows, sortMode) {
        if (sortMode == CatalogSortMode.MATCH) rows.filter { it.nearMatch } else emptyList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
        // No gap: the rows share one sheet, and the divider between them is the frame line each row
        // draws for itself.
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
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
                itemsIndexed(
                    exactRows,
                    key = { idx, r -> "exact-${r.productId ?: r.rowNo}-$idx" },
                ) { idx, row ->
                    CatalogResultCard(
                        item = row,
                        isArabicView = arabic,
                        showCategory = false,
                        first = idx == 0,
                        last = idx == exactRows.lastIndex,
                        query = query,
                        modifier = if (idx == 0) Modifier.drawWithContent {
                            drawContent()
                            Perf.end("type-to-first-row")
                            Perf.end("suggestion-to-results")
                            Perf.end("results-to-row")
                        } else Modifier,
                        onClick = { onItemClick(row) },
                    )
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
                        last = idx == nearRows.lastIndex,
                        query = query,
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
            item(key = "hdr-sorted") {
                SearchGroupHeader(
                    label = sortMode.label(arabic),
                    count = rows.size,
                    dotColor = sectionDotColor(selectedCategory),
                    tokens = tokens,
                )
            }
            itemsIndexed(
                rows,
                key = { idx, r -> "sorted-${r.productId ?: r.rowNo}-$idx" },
            ) { idx, row ->
                CatalogResultCard(
                    item = row,
                    isArabicView = arabic,
                    showCategory = false,
                    first = idx == 0,
                    last = idx == rows.lastIndex,
                    query = query,
                    modifier = if (idx == 0) Modifier.drawWithContent {
                        drawContent()
                        Perf.end("type-to-first-row")
                        Perf.end("suggestion-to-results")
                        Perf.end("results-to-row")
                    } else Modifier,
                    onClick = { onItemClick(row) },
                )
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
    last: Boolean = true,
    query: String? = null,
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
    val rawStrength = (if (isArabicView) {
        listOfNotNull(item.sAr?.takeIf { hasArabicLetters(it) }, item.sEn)
    } else {
        listOfNotNull(item.sEn)
    })
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !isPlaceholderStrength(it) && isRealStrength(it) }
    val strength = rawStrength
        ?.let { totalStrength(it) ?: it }
        ?.let { if (isArabicView) localizeDose(it) else it }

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

    val priceText = (item.price?.takeIf { it.isNotBlank() } ?: item.finalPrice?.takeIf { it.isNotBlank() })?.trim()

    val ctx = LocalContext.current
    // The search payload does not always carry the company, so a row without one resolves it from the
    // catalogue on the phone by product id - the same join the detail page reads.
    val companyNames by produceState<Pair<String?, String?>>(
        initialValue = item.companyEn to item.companyAr,
        item.productId, item.companyEn, item.companyAr,
    ) {
        value = if (!item.companyEn.isNullOrBlank() || !item.companyAr.isNullOrBlank() || item.productId.isNullOrBlank()) {
            item.companyEn to item.companyAr
        } else {
            withContext(Dispatchers.IO) {
                runCatching { StaticCatalog.identityFor(ctx.applicationContext, item.productId!!) }.getOrNull()
                    ?.let { it.companyEn to it.companyAr } ?: (null to null)
            }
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
    // The status the order is built from, printed so the order is legible. The percentage stays
    // internal: it is a sorting input, never a label (his correction, 21 Dec 2026).
    val availText = availabilityLabel(item.availStatus, isArabicView)
    val metaLine = listOf(availText, resultMetaLine(form, route, pack, company))
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val logoName = companyNames.first?.takeIf { it.isNotBlank() }
        ?: companyNames.second?.takeIf { it.isNotBlank() }
    // The pack carries two sets per company: the coloured logo and the white monochrome one. The
    // light themes draw the coloured set and the dark themes the monochrome one, and a company with
    // no logo in the theme's own set draws nothing at all (main, 21 Dec 2026).
    val monochromeLogo = tokens.isDark
    val companyLogo by produceState<android.graphics.Bitmap?>(initialValue = null, logoName, monochromeLogo) {
        value = if (logoName == null) null else withContext(Dispatchers.IO) {
            runCatching {
                CompanyLogoStore.forManufacturer(ctx.applicationContext, logoName, monochrome = monochromeLogo)
            }.getOrNull()
        }
    }

    // The price cell's measured width, so the logo overlay can sit beside it. Measured, not assumed:
    // the cell is widthIn(66..80).dp and its width follows the price text.
    var priceCellWidth by remember { mutableStateOf(0) }

    val cs = CategoryStyles.of(item.category)
    // The unified sheet, as he specified it: one surface for the whole result list, so a row is only
    // rounded where the sheet ends and the line between two rows is the sheet's own divider. The
    // list stays lazy, so the corners follow the position in the list rather than a wrapper.
    val sheetBg = if (tokens.isDark) Color(0xFF151820) else Color(0xFFFFFFFF)
    val frameColor = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE9EEF5)
    val sheetRadius = 20.dp
    val rowShape = RoundedCornerShape(
        topStart = if (first) sheetRadius else 0.dp,
        topEnd = if (first) sheetRadius else 0.dp,
        bottomStart = if (last) sheetRadius else 0.dp,
        bottomEnd = if (last) sheetRadius else 0.dp,
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val accent = sectionDotColor(item.category)
    // The category tint: it starts on the reading side and fades out across the row, so two rows of
    // different departments read differently without a second border.
    val tintBrush = remember(item.category, tokens.isDark, rtl) {
        val near = accent.copy(alpha = if (tokens.isDark) 0.13f else 0.08f)
        val mid = accent.copy(alpha = if (tokens.isDark) 0.04f else 0.025f)
        if (rtl) Brush.horizontalGradient(1f to near, 0.55f to mid, 0f to Color.Transparent)
        else Brush.horizontalGradient(0f to near, 0.45f to mid, 1f to Color.Transparent)
    }

    Column(modifier.fillMaxWidth()) {
        if (showCategory) {
            Text(
                text = if (isArabicView) cs.labelAr else cs.labelEn,
                style = ddSt(11.5f, FontWeight.ExtraBold, tokens.textSecondary),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = if (first) 2.dp else 10.dp, bottom = 6.dp),
            )
        }

        Box(
            Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(sheetBg)
                    .background(tintBrush)
                    // The frame is the sheet's outline, not each row's: the sides always, the top edge
                    // as the divider above every row but the first, and the bottom edge only where the
                    // sheet ends. That is one 1.dp line between neighbours, not two.
                    .drawBehind {
                        val w = 1.dp.toPx()
                        if (!first) drawLine(frameColor, Offset(0f, 0f), Offset(size.width, 0f), w)
                        if (last) drawLine(frameColor, Offset(0f, size.height), Offset(size.width, size.height), w)
                        drawLine(frameColor, Offset(0f, 0f), Offset(0f, size.height), w)
                        drawLine(frameColor, Offset(size.width, 0f), Offset(size.width, size.height), w)
                    }
                    .clickable(onClick = onClick)
                    // The company logo is a background layer: it takes no layout space, so the name, the
                    // form chip, the meta line and the price lay out exactly as they do with no logo at all.
                    // Drawn behind the content (drawContent comes after), on the leading side of the price
                    // cell, 30% opacity, 84dp wide cap. No logo in the pack: nothing is drawn.
                    .drawWithContent {
                        val bmp = companyLogo
                        if (bmp != null) {
                            // His watermark, as specified: a 42 to 48.dp mark on the leading side of the
                            // price column, centred vertically, tilted -12 degrees, tinted with the
                            // department's accent at 0.07 in the light themes and 0.08 in the dark ones,
                            // and faded to nothing at its edges so it never reads as a picture.
                            val side = 46.dp.toPx()
                            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                            var w = side
                            var h = side / aspect.coerceAtLeast(0.01f)
                            if (h > side) {
                                h = side
                                w = h * aspect
                            }
                            val pad = 12.dp.toPx()
                            val gap = 8.dp.toPx()
                            val priceCol = if (priceCellWidth > 0) priceCellWidth.toFloat() else 66.dp.toPx()
                            val x = if (layoutDirection == LayoutDirection.Rtl) {
                                pad + priceCol + gap
                            } else {
                                size.width - pad - priceCol - gap - w
                            }
                            val y = (size.height - h) / 2f
                            val cx = x + w / 2f
                            val cy = y + h / 2f
                            val alpha = if (tokens.isDark) 0.08f else 0.07f
                            val tint = ColorFilter.tint(accent)
                            val image = bmp.asImageBitmap()
                            drawIntoCanvas { canvas ->
                                val layer = canvas.saveLayer(
                                    Rect(x - w, y - h, x + w * 2f, y + h * 2f),
                                    androidx.compose.ui.graphics.Paint(),
                                )
                                rotate(-12f, pivot = Offset(cx, cy)) {
                                    drawImage(
                                        image = image,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(bmp.width, bmp.height),
                                        dstOffset = IntOffset(x.toInt(), y.toInt()),
                                        dstSize = IntSize(w.toInt(), h.toInt()),
                                        alpha = alpha,
                                        colorFilter = tint,
                                    )
                                }
                                // The soft edge: a radial fade painted over the mark with DstIn, so the
                                // middle survives and the rim disappears.
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.Black, Color.Black, Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = maxOf(w, h) * 0.72f,
                                    ),
                                    size = Size(w * 3f, h * 3f),
                                    topLeft = Offset(cx - w * 1.5f, cy - h * 1.5f),
                                    blendMode = BlendMode.DstIn,
                                )
                                canvas.restoreToCount(layer)
                            }
                        }
                        drawContent()
                    }
            ) {
                // Top Row: Form Icon + Name/Strength/Meta + Price Cell
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The availability bar on the leading edge, his spec: 4 by 38.dp, fully rounded,
                    // green when available, amber when scarce, red when out.
                    Box(
                        Modifier
                            .width(4.dp)
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(availabilityBarColor(item.availStatus, tokens.isDark))
                    )
                    Spacer(Modifier.width(10.dp))
                    val iconShape = RoundedCornerShape(5.dp)
                    val catAccent = sectionDotColor(item.category)
                    // His spec: the dosage form as an 18.dp glyph on a light category tint, never the
                    // medical cross, in place of the molecule icon that used to sit here.
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(iconShape)
                            .background(catAccent.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(formIcon(form), null, tint = catAccent, size = 12.dp)
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = displayName,
                                style = ddSt(13.8f, FontWeight.ExtraBold, tokens.textPrimary, lh = 19f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (strength != null) {
                                Spacer(Modifier.width(6.dp))
                                val badgeBg = if (tokens.isDark) Color(0xFF222734) else Color(0xFFF1F5F9)
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        // Isolated as one left-to-right run: on an RTL line the bidi
                                        // algorithm was reordering a combination strength into
                                        // "mg + 125 mg 1000" and "mg / 5 ml + 31.25 mg / 5 ml 125", which
                                        // reads as a different product (his round of 20 Dec 2026).
                                        // U+2066 LRI ... U+2069 PDI keeps the numbers and units in the
                                        // order they were written, whatever the line direction.
                                        text = "\u2066" + strength + "\u2069",
                                        style = ddSt(10.5f, FontWeight.Bold, tokens.textPrimary, lh = 15f)
                                            .copy(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (metaLine.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            // His line, in his order and his weights: the status first, bold and in its
                            // own colour, then the form, the size and the company in one medium line.
                            val statusColor = availabilityTextColor(item.availStatus, tokens.isDark)
                            val rest = resultMetaLine(form, null, pack, company)
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = statusColor, fontWeight = FontWeight.Bold)) {
                                        append(availText)
                                    }
                                    if (rest.isNotBlank()) {
                                        withStyle(SpanStyle(color = tokens.textSecondary, fontWeight = FontWeight.Medium)) {
                                            append(" · ")
                                            append(rest)
                                        }
                                    }
                                },
                                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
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
                        modifier = Modifier.onSizeChanged { priceCellWidth = it.width },
                    )
                }

                // His third line: the dosage form as a glyph, then each active ingredient as its own
                // soft pill. The pill whose ingredient matches what was typed is the one he asked to
                // mark, in sky blue, and the match runs across scripts: "gent" marks جنتامايسين
                // because the row carries the English ingredient too (main, 21 Dec 2026).
                val pillParts = (displayIng ?: "")
                    .split("+", "،")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (pillParts.isNotEmpty()) {
                    val q = query?.trim()?.lowercase()?.takeIf { it.length >= 2 }
                    val highlight = Color(0xFF0EA5E9)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        pillParts.take(3).forEach { part ->
                            val matched = q != null && listOfNotNull(part, item.ingredientEn, item.ingredientAr)
                                .any { it.lowercase().contains(q) }
                            Text(
                                text = part,
                                style = ddSt(10.5f, FontWeight.Bold, if (matched) highlight else tokens.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (matched) highlight.copy(alpha = if (tokens.isDark) 0.15f else 0.11f)
                                        else if (tokens.isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF8FAFC)
                                    )
                                    .border(
                                        1.dp,
                                        if (matched) highlight.copy(alpha = 0.24f)
                                        else if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFEDF1F6),
                                        RoundedCornerShape(7.dp),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The status word's colour in the meta line: the same signal as the bar, readable as text. */
private fun availabilityTextColor(status: String?, dark: Boolean): Color = when (status?.trim()?.lowercase()) {
    "available" -> if (dark) Color(0xFF34D399) else Color(0xFF0C915B)
    "scarce" -> if (dark) Color(0xFFFBBF24) else Color(0xFFB45309)
    "unavailable" -> if (dark) Color(0xFFF87171) else Color(0xFFDC2626)
    else -> if (dark) Color(0xFF94A3B8) else Color(0xFF64748B)
}

/**
 * The availability bar's colour, per theme: available is the green, scarce the amber, out the red,
 * and a row with no recorded status stays neutral rather than claiming scarcity.
 */
private fun availabilityBarColor(status: String?, dark: Boolean): Color = when (status?.trim()?.lowercase()) {
    "available" -> if (dark) Color(0xFF34D399) else Color(0xFF10B981)
    "scarce" -> if (dark) Color(0xFFFBBF24) else Color(0xFFF59E0B)
    "unavailable" -> Color(0xFFEF4444)
    else -> if (dark) Color(0xFF475569) else Color(0xFFCBD5E1)
}

@Composable
private fun CatalogPriceCell(
    priceText: String?,
    isArabicView: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    // His spec, as written: a fixed 66.dp column, a hairline separating it from the row, no box and no
    // frame around the number, no currency mark at all, always two decimals, the integer at 21.sp
    // ExtraBold and the fraction at 11.sp at 0.78 alpha sharing one baseline, the whole number
    // isolated left-to-right with tabular figures (main, 21 Dec 2026).
    val hairline = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFEEF2F7)
    val accentPrice = if (tokens.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val value = priceText?.trim()?.replace(",", "")?.toDoubleOrNull()
    val formatted = value?.let { String.format(java.util.Locale.US, "%.2f", it) }
    Row(
        modifier
            .width(66.dp)
            .heightIn(min = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(1.dp).height(34.dp).background(hairline))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier.weight(1f).padding(start = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom,
            ) {
                if (formatted == null) {
                    Text(
                        text = "—",
                        style = ddSt(14f, FontWeight.ExtraBold, tokens.textSecondary),
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = formatted.substringBefore('.'),
                        modifier = Modifier.alignByBaseline(),
                        style = TextStyle(
                            fontFamily = PdFont.Cairo,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentPrice,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "." + formatted.substringAfter('.'),
                        modifier = Modifier.alignByBaseline(),
                        style = TextStyle(
                            fontFamily = PdFont.Cairo,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentPrice.copy(alpha = 0.78f),
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private val STRENGTH_RE = Regex(
    """^\s*\d+(?:[.,]\d+)?\s*(?:[-–]\s*\d+(?:[.,]\d+)?\s*)?""" +
        """(?:%|٪|(?:mg|mcg|µg|μg|gm|g|ml|l|iu|u|units?|meq|mmol|mol)\b""" +
        """|(?:ميكروجرام|ملجم|ملغ|مجم|كجم|جرام|جم|مل|لتر|وحدات|وحدة))""",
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
internal fun resultMetaLine(form: String?, route: String?, pack: String?, company: String?): String {
    fun clean(v: String?): String? = v?.trim()?.takeIf { it.isNotEmpty() && it != "—" && it != "-" && it != "null" }
    // The order is the line's priority, because the card draws one line and truncates its end.
    return listOfNotNull(clean(form), clean(route), clean(pack), clean(company)).joinToString(" · ")
}
