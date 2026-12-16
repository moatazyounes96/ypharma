package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.CategoryLabels
import com.younes.ypharma.EntityType
import com.younes.ypharma.Recents
import com.younes.ypharma.SearchHit
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.v3.YpCatalog
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

internal suspend fun loadCatalogResults(
    query: String,
    category: String?,
    localContext: android.content.Context? = null,
    networkSearch: suspend (String, String?, (suspend (List<SearchIdxRow>) -> Unit)?) -> Resource<List<SearchIdxRow>> =
        // No server fallback: search answers from the file on the phone, and a phone without the
        // file says so instead of reaching for the catalogue API.
        { _, _, _ -> Resource.Error("no local catalogue", isOffline = true) },
    onPartial: (suspend (List<SearchIdxRow>) -> Unit)? = null,
): Resource<List<SearchIdxRow>> {
    SearchPreviewOverride?.let { return Resource.Success(it) }
    val dept = YpCatalog.deptForAppCategory(category)
    val local = com.younes.ypharma.data.OfflineBundle
    if (localContext != null && !local.ready && com.younes.ypharma.data.DeviceDb.hasDatabase(localContext)) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            local.load(localContext.applicationContext)
        }
    }
    // Straight out of the catalogue file first: the in-memory path has to load all 81,091 rows
    // before it can scan them, and that load - not the scan - is what made the first search after
    // launch sit on a skeleton (measured 16 Dec 2026: 556 ms for the load query alone on a desktop,
    // several times that through SQLCipher on a phone, against ~1 ms for the indexed tiers).
    val fromDb = if (localContext != null) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { local.searchFromDb(localContext.applicationContext, query, dept) }.getOrNull()
        }
    } else null
    if (fromDb != null) return Resource.Success(fromDb)
    // The in-memory copy stays as the fallback: if the database path fails for any reason the user
    // still sees results instead of an empty screen.
    val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        local.search(query, dept)
    }
    found?.let { return Resource.Success(it) }
    return networkSearch(query, dept, onPartial)
}

internal fun openCatalogResult(
    row: SearchIdxRow, query: String,
    onOpenDetail: (String, Long, String, String?) -> Unit,
) {
    Recents.pushQuery(query)
    YpCatalog.rememberRow(row)
    if (row.rowNo > 0 || row.productId != null) {
        Recents.push(SearchHit(EntityType.MARKET_ITEM, row.rowNo, row.tradeNameEn, row.category, "", row.tradeNameAr, row.productId))
    }
    onOpenDetail(row.category, row.rowNo, row.sourceDb, row.productId)
}

// ---------------------------------------------------------------------------------------------
// Search Mockup Shared Controls: Sections Dropdown, Dosage-Form Filter Strip, Sort & Grouping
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
    CatalogDosageFilter("tablet", "أقراص", "Tablets", YpIcons.Tablet),
    CatalogDosageFilter("syrup", "شراب", "Syrup", YpIcons.SyrupBottle),
    CatalogDosageFilter("suspension", "معلق ومحلول", "Suspension", YpIcons.FormSuspension),
    CatalogDosageFilter("suppository", "لبوس", "Suppository", YpIcons.FormSuppository),
    CatalogDosageFilter("injection", "حقن", "Injection", YpIcons.Syringe),
    CatalogDosageFilter("cream", "كريم وجل", "Cream & Gel", YpIcons.Tube),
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
    val raw = (row.finalPrice?.takeIf { it.isNotBlank() } ?: row.price?.takeIf { it.isNotBlank() })?.trim()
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
    "cosmetics" -> Color(0xFFC81E42)
    "supplements" -> Color(0xFF0F766E)
    "herbal" -> Color(0xFF15803D)
    "biocides" -> Color(0xFF0891B2)
    "devices" -> Color(0xFF2563EB)
    else -> Color(0xFFC81E42)
}

internal fun categoryHaloColor(category: String?, isDark: Boolean): Color = when (CategoryLabels.normalizeDepartment(category)) {
    "drugs" -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
    "biological" -> if (isDark) Color(0x1F8B5CF6) else Color(0x147C3AED)
    "cosmetics" -> if (isDark) Color(0x1FF43F5E) else Color(0x14C81E42)
    "supplements" -> if (isDark) Color(0x12FFFFFF) else Color(0x0F141926)
    "herbal" -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
    "biocides" -> if (isDark) Color(0x1F06B6D4) else Color(0x140E7490)
    "devices" -> if (isDark) Color(0x1F3B82F6) else Color(0x142563EB)
    else -> if (isDark) Color(0x1F10B981) else Color(0x14059669)
}

/**
 * Sections dropdown pill sitting beside "تبحث عن ماذا؟" inside the curved header (mockup spec).
 */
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
                .border(1.dp, Color.White.copy(alpha = 0.18f), pillShape)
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
            YpIcon(
                icon = YpIcons.ChevronDown,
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
                .width(220.dp)
                .background(tokens.panel)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            val allOptions: List<Pair<String?, String>> = buildList {
                add(null to (if (arabic) "كل الأقسام" else "All sections"))
                CategoryLabels.DEPARTMENTS.forEach { code ->
                    add(code to (if (arabic) CategoryLabels.categoryLabelAr(code) else CategoryLabels.categoryLabelEn(code)))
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
                        YpIcon(YpIcons.Check, contentDescription = null, tint = rowText, size = 13.dp)
                    }
                }
            }
        }
    }
}

/**
 * Single filter strip under the curved header: scrollable Dosage Form pills + fixed Sort pill (mockup spec).
 */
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
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LazyRow(
            modifier = Modifier.weight(1f).testTag("search-form-chips"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(CATALOG_DOSAGE_FILTERS, key = { it.id }) { filter ->
                val active = selectedDosageForm == filter.id
                val chipShape = RoundedCornerShape(999.dp)
                Row(
                    Modifier
                        .clip(chipShape)
                        .then(
                            if (active) Modifier.background(tokens.brand)
                            else Modifier.background(tokens.card)
                        )
                        .border(1.dp, if (active) tokens.brand else tokens.cardBorder, chipShape)
                        .clickable { onSelectDosageForm(filter.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("form-chip-${filter.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (filter.icon != null) {
                        YpIcon(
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
        Row(
            Modifier
                .clip(sortShape)
                .background(tokens.card)
                .border(1.dp, tokens.cardBorder, sortShape)
                .clickable(onClick = onCycleSort)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("search-sort-btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val iconColor = tokens.textPrimary
            Canvas(Modifier.size(12.dp)) {
                val sw = 1.6.dp.toPx()
                drawLine(iconColor, Offset(size.width * 0.10f, size.height * 0.25f), Offset(size.width * 0.90f, size.height * 0.25f), sw, StrokeCap.Round)
                drawLine(iconColor, Offset(size.width * 0.27f, size.height * 0.50f), Offset(size.width * 0.73f, size.height * 0.50f), sw, StrokeCap.Round)
                drawLine(iconColor, Offset(size.width * 0.40f, size.height * 0.75f), Offset(size.width * 0.60f, size.height * 0.75f), sw, StrokeCap.Round)
            }
            Text(
                text = sortMode.label(arabic),
                style = ddSt(11f, FontWeight.Bold, tokens.textPrimary),
                maxLines = 1,
            )
        }
    }
}

/**
 * Compact group header: dot + label ("مطابقة تامة" / "أسماء قريبة") on start, count on end.
 */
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
            .padding(horizontal = 4.dp, vertical = 2.dp),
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
                style = ddSt(11.5f, FontWeight.Bold, tokens.textSecondary),
                maxLines = 1,
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = count.toString(),
                style = ddSt(11f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.75f)),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CatalogResultCard(
    item: SearchIdxRow,
    isArabicView: Boolean,
    showCategory: Boolean,
    first: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = ddTokens()
    val hasAr = { s: String? -> s != null && s.any { it in '\u0600'..'\u06FF' } }
    val name = if (isArabicView) (item.tradeNameAr?.takeIf { hasAr(it) } ?: item.tradeNameEn) else item.tradeNameEn
    val rawStrength = (if (isArabicView) item.sAr?.takeIf { hasAr(it) } ?: item.sEn else item.sEn)
        ?.trim()?.takeIf { it.isNotEmpty() }?.takeIf { isRealStrength(it) }
    // The Arabic card words the unit itself and isolates the number-and-unit run: "457مجم/5مل" in an
    // RTL line otherwise reorders around the slash (owner, 16 Dec 2026).
    val strength = rawStrength?.let { totalStrength(it) ?: it }
        ?.let { if (isArabicView) com.younes.ypharma.isolateNumbers(localizeDose(it)) else it }
    val form = com.younes.ypharma.ui.components.DosageForms.display(item.shortFormEn, item.shortFormAr, isArabicView)
    val pack = (if (isArabicView) item.packSizeAr ?: item.packSizeEn else item.packSizeEn)
        ?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { if (isArabicView) com.younes.ypharma.isolateNumbers(it) else it }
    val company = (if (isArabicView) item.companyAr?.takeIf { hasAr(it) } ?: item.companyEn else item.companyEn)?.trim()?.takeIf { it.isNotEmpty() }
    val metaLine = listOfNotNull(form, pack, company).joinToString(" · ")
    val ing = (if (isArabicView) item.ingredientAr?.takeIf { hasAr(it) } ?: item.ingredientEn else item.ingredientEn)?.trim()?.takeIf { it.isNotEmpty() }
    val priceText = (item.finalPrice?.takeIf { it.isNotBlank() } ?: item.price?.takeIf { it.isNotBlank() })?.trim()
    // Company logo, faint, bottom-end corner, behind the text (owner, 16 Dec: "خليها خلفية باهتة").
    // The store is already a disk cache with an LRU over bitmaps (CompanyLogoStore), so this never
    // blocks layout: the card draws without it and the watermark appears when the bytes are there.
    // A product whose company has no hosted logo draws nothing at all.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // The logo store's keys are the catalogue's company name_key, which is the English name, so the
    // English name is what is asked for first - the detail page has always done it that way and its
    // watermark works. Asking with the Arabic name found nothing and every card drew the placeholder
    // (owner's screenshot, 16 Dec 2026).
    val logoName = item.companyEn?.takeIf { it.isNotBlank() }
        ?: item.companyAr?.takeIf { it.isNotBlank() }
    val companyLogo by produceState<android.graphics.Bitmap?>(initialValue = null, logoName) {
        value = if (logoName == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.younes.ypharma.data.CompanyLogoStore.forManufacturer(ctx.applicationContext, logoName) }.getOrNull()
        }
    }
    val cs = CategoryStyles.of(item.category)
    val halo = categoryHaloColor(item.category, tokens.isDark)
    val outerShape = RoundedCornerShape(18.dp)
    val innerShape = RoundedCornerShape(15.dp)

    Column(modifier.fillMaxWidth()) {
        if (showCategory) {
            Text(
                text = if (isArabicView) cs.labelAr else cs.labelEn,
                style = ddSt(11.5f, FontWeight.ExtraBold, tokens.textSecondary),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = if (first) 2.dp else 10.dp, bottom = 6.dp),
            )
        }
        // Ultra-subtle 3dp harmonized category halo around the glass card (mockup spec)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(outerShape)
                .background(halo)
                .padding(3.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(innerShape)
                    .background(tokens.card)
                    .border(1.dp, tokens.cardBorder, innerShape)
                    .clickable(onClick = onClick)
                    .then(
                        if (companyLogo == null) Modifier else Modifier.drawWithContent {
                            val bmp = companyLogo!!
                            val w = 64.dp.toPx()
                            val h = w * bmp.height / bmp.width.coerceAtLeast(1)
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = androidx.compose.ui.unit.IntOffset(
                                    (size.width - w).toInt(),
                                    (size.height - h).toInt(),
                                ),
                                dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                                alpha = 0.09f,
                            )
                            drawContent()
                        }
                    )
            ) {
                // Compact Top Row: Unified Recessed Icon + Single-Line Info + Dedicated Aligned Price Cell
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val iconShape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(iconShape)
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, iconShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        YpIcon(formIcon(form), null, tint = tokens.textPrimary, size = 18.dp)
                    }

                    Spacer(Modifier.width(10.dp))

                    // Middle Info: Strictly Single-Line Rows
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = name,
                                style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary, lh = 19f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (strength != null) {
                                Spacer(Modifier.width(6.dp))
                                val badgeBg = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF141926).copy(alpha = 0.06f)
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    // No forced LTR here: the strength already leaves isolateNumbers()
                                    // as its own left-to-right run, and the forced direction put the
                                    // number at the wrong end of the chip on the Arabic list while the
                                    // detail card, which has no override, read correctly (owner, 16 Dec).
                                    Text(
                                        text = strength,
                                        style = TextStyle(
                                            fontFamily = YpFont.Quicksand,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.textPrimary,
                                            lineHeight = 12.sp,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (metaLine.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = metaLine,
                                style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary, lh = 15f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Dedicated Vertically Aligned Price Cell (58dp fixed width)
                    val priceShape = RoundedCornerShape(12.dp)
                    if (priceText != null) {
                        Column(
                            Modifier
                                .width(58.dp)
                                .clip(priceShape)
                                .background(tokens.recessed)
                                .border(1.dp, tokens.recessedBorder, priceShape)
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = priceText,
                                    style = TextStyle(
                                        fontFamily = YpFont.Quicksand,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tokens.textPrimary,
                                        lineHeight = 16.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (isArabicView) "ج.م" else "EGP",
                                style = ddSt(9.5f, FontWeight.Bold, tokens.emerald, lh = 11f),
                                maxLines = 1,
                            )
                        }
                    } else {
                        val dashColor = if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.65f)
                        Box(
                            Modifier
                                .width(58.dp)
                                .clip(priceShape)
                                .drawBehind {
                                    val r = 12.dp.toPx()
                                    drawRoundRect(
                                        color = dashColor,
                                        cornerRadius = CornerRadius(r, r),
                                        style = Stroke(
                                            width = 1.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                        ),
                                    )
                                }
                                .padding(vertical = 7.dp, horizontal = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isArabicView) "غير مسعّر" else "No price",
                                style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary.copy(alpha = 0.85f), lh = 11.5f),
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Slim Compact Active-Ingredient Strip
                if (ing != null) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.divider.copy(alpha = 0.65f)))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (tokens.isDark) Color.White.copy(alpha = 0.025f) else Color(0xFFF8FAFC))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YpIcon(YpIcons.Molecule, null, tint = tokens.emerald, size = 12.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = ing,
                            style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary, lh = 14f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private val STRENGTH_RE = Regex(
    """^\s*\d+(?:[.,]\d+)?\s*(?:[-–]\s*\d+(?:[.,]\d+)?\s*)?""" +
        """(?:%|(?:mg|mcg|µg|μg|gm|g|ml|l|iu|u|units?|meq|mmol|mol)\b)""",
    RegexOption.IGNORE_CASE,
)

/** True only for a value that reads as a strength: 500 mg, 0.5%, 10,000 IU, 250-500 mg. */
internal fun isRealStrength(value: String): Boolean = STRENGTH_RE.containsMatchIn(value)

/** Dosage-form icon for the card's icon box, chosen from the form's short name. */
private fun formIcon(form: String?): ImageVector {
    val f = (form ?: "").lowercase()
    return when {
        f.contains("suppos") || f.contains("لبوس") || f.contains("تحاميل") -> YpIcons.FormSuppository
        f.contains("susp") || f.contains("معلق") -> YpIcons.FormSuspension
        f.contains("syrup") || f.contains("شراب") -> YpIcons.SyrupBottle
        f.contains("drop") || f.contains("قطر") || f.contains("نقط") -> YpIcons.Drops
        f.contains("inhal") || f.contains("spray") || f.contains("بخاخ") || f.contains("استنشاق") -> YpIcons.Inhaler
        f.contains("sachet") || f.contains("powder") || f.contains("كيس") || f.contains("أكياس") || f.contains("اكياس") || f.contains("مسحوق") -> YpIcons.Sachet
        f.contains("ampoul") || f.contains("vial") || f.contains("أمبول") || f.contains("امبول") -> YpIcons.Ampoule
        f.contains("cream") || f.contains("ointment") || f.contains("gel") || f.contains("مرهم") || f.contains("كريم") || f.contains("جل") -> YpIcons.Tube
        f.contains("inject") || f.contains("حقن") || f.contains("قلم") -> YpIcons.Syringe
        f.contains("tab") || f.contains("قرص") || f.contains("أقراص") || f.contains("اقراص") -> YpIcons.Tablet
        else -> YpIcons.Pill
    }
}
