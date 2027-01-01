@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.isolateNumbers
import java.util.Locale

/**
 * The filter screen, as his approved mock sets it: a full screen with the term and the result count
 * under the title, then four white cards - dosage form as a 3x3 grid, availability as 2x2, the price
 * range with its two handles, and the order as 2x2 - and a sticky bar carrying "reset" and the count
 * the apply will actually produce.
 *
 * Nothing here decides what a filter means: every rule lives in CatalogFilters.kt, which is the same
 * code the chips used, so the screen is a surface over one source of truth. Every count is read off
 * the rows the search produced; the mock's numbers are not copied anywhere.
 */
@Composable
internal fun DdFilterScreen(
    arabic: Boolean,
    query: String,
    rows: List<SearchIdxRow>,
    facets: CatalogFacets,
    state: CatalogFilterState,
    onDismiss: () -> Unit,
    onApply: (CatalogFilterState) -> Unit,
) {
    val tokens = ddTokens()
    // Everything is edited on a copy and only handed back on "show results", so backing out leaves
    // the list exactly as it was.
    var draft by remember(state) { mutableStateOf(state) }
    val resultCount = remember(draft, rows, query, arabic) {
        applyCatalogFilters(rows, draft, arabic, query).size
    }
    val forms = remember(rows, arabic) { formCountsOf(rows, arabic) }
    val formCells = remember(forms) { forms.take(8) }

    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxSize().background(tokens.canvas).statusBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            // Title on the reading side, the close control opposite it.
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (arabic) "الفلاتر" else "Filters",
                    style = ddSt(22f, FontWeight.Black, tokens.textPrimary),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                )
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.recessed)
                        .clickable(onClick = onDismiss)
                        .testTag("filter-close"),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIconLabel(PdIcons.Close, if (arabic) "إغلاق" else "Close", tokens.textPrimary)
                }
            }
            // The term and the count it produced, exactly what the screen is filtering.
            Text(
                text = buildString {
                    append(if (arabic) "بحث: " else "Search: ")
                    append(if (query.isBlank()) (if (arabic) "كل المنتجات" else "everything") else query)
                    append(" · ")
                    append(if (arabic) isolateNumbers(resultCount.toString()) else resultCount.toString())
                    append(if (arabic) " نتيجة" else " results")
                },
                style = ddSt(11.5f, FontWeight.SemiBold, tokens.textSecondary),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
                textAlign = TextAlign.Start,
            )

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1) Dosage form: All plus the eight largest, each chip as wide as its own label.
                // Equal three-across cells cut "Film-coated tablet" down to "Fil...", and in Arabic
                // two different forms both came out as "أكي...", so the chips could not be told apart
                // (sweep frames, 30 Dec 2026).
                // The card's own note says how many forms the card offers. It used to print the number
                // of forms *selected*, which read "0 forms" beside an All chip showing the whole result
                // set - two different counts in one card, and the note looked broken before anything
                // was picked (his frame, 1 Jan 2027).
                FilterCard(tokens, shape, if (arabic) "الشكل الدوائي" else "Dosage form",
                    if (arabic) "${isolateNumbers(formCells.size.toString())} أشكال" else "${formCells.size} forms") {
                    FilterFlow(tokens = tokens, cells = buildList {
                        add(FilterCellModel(
                            label = if (arabic) "الكل" else "All",
                            count = rows.size,
                            selected = draft.forms.isEmpty(),
                            tag = "filter-form-all",
                        ) { draft = draft.copy(forms = emptySet()) })
                        formCells.forEach { (label, count) ->
                            add(FilterCellModel(
                                label = label,
                                count = count,
                                selected = draft.forms.contains(label),
                                tag = "filter-form-$label",
                            ) { draft = draft.toggleForm(label) })
                        }
                    })
                }

                // 2) Availability: All plus the three statuses the pack records.
                FilterCard(tokens, shape, if (arabic) "التوافر" else "Availability",
                    if (arabic) "الحالة المسجّلة" else "recorded status") {
                    // Chips as wide as their own label, the same rule the dosage forms follow: the
                    // equal two-across grid cut the Arabic status to "مفيش بـ…" while English "No data"
                    // fitted, so the two languages showed different words for one status (sweep
                    // frames, 30 Dec 2026). "مفيش بيانات" is the app's own status name and it reads
                    // whole here now.
                    FilterFlow(tokens = tokens, cells = buildList {
                        add(FilterCellModel(
                            label = if (arabic) "الكل" else "All",
                            count = rows.size,
                            selected = draft.availability.isEmpty(),
                            tag = "filter-avail-all",
                        ) { draft = draft.copy(availability = emptySet()) })
                        // The statuses the pack records, plus the products that carry none. Without
                        // that last cell the counts did not add up: All 20 against Available 5, Scarce
                        // 7 and Not found 3 left five rows with no cell to explain them (the owner,
                        // 30 Dec 2026). "No data" is a status the rest of the app already draws.
                        val buckets = buildList {
                            add(AVAIL_AVAILABLE)
                            add(AVAIL_SCARCE)
                            add(AVAIL_UNAVAILABLE)
                            if ((facets.availability[AVAIL_NODATA] ?: 0) > 0) add(AVAIL_NODATA)
                        }
                        buckets.forEach { bucket ->
                            add(FilterCellModel(
                                label = availLabel(bucket, arabic),
                                count = facets.availability[bucket] ?: 0,
                                selected = draft.availability.contains(bucket),
                                tag = "filter-avail-$bucket",
                            ) { draft = draft.toggleAvailability(bucket) })
                        }
                    })
                }

                // 3) The price range, in the page's own currency.
                FilterCard(tokens, shape, if (arabic) "نطاق السعر" else "Price range",
                    if (arabic) "بالجنيه المصري" else "in EGP") {
                    if (facets.pricedCount == 0) {
                        Text(
                            if (arabic) "مفيش أسعار مسجّلة في النتائج دي." else "No recorded prices among these results.",
                            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                    } else {
                        val lo = draft.priceLo ?: facets.priceMin
                        val hi = draft.priceHi ?: facets.priceMax
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriceValueBox(tokens, if (arabic) "من" else "From", lo, arabic, Modifier.weight(1f))
                            PriceValueBox(tokens, if (arabic) "إلى" else "To", hi, arabic, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        PriceRangeSlider(
                            tokens = tokens,
                            minValue = facets.priceMin.toFloat(),
                            maxValue = facets.priceMax.toFloat(),
                            lo = lo.toFloat(),
                            hi = hi.toFloat(),
                            onDrag = { newLo, newHi ->
                                draft = draft.copy(
                                    priceLo = if (newLo <= facets.priceMin + 0.5f) null else newLo.toDouble(),
                                    priceHi = if (newHi >= facets.priceMax - 0.5f) null else newHi.toDouble(),
                                )
                            },
                        )
                    }
                }

                // 4) The order, with the recorded availability first as the default.
                FilterCard(tokens, shape, if (arabic) "الترتيب حسب" else "Sort by", null) {
                    FilterGrid(cellsPerRow = 2, tokens = tokens, cells = listOf(
                        CatalogSortMode.AVAILABILITY,
                        CatalogSortMode.PRICE_ASC,
                        CatalogSortMode.PRICE_DESC,
                        CatalogSortMode.ALPHA,
                    ).map { mode ->
                        FilterCellModel(
                            label = sortLabel(mode, arabic),
                            count = null,
                            selected = draft.sort == mode,
                            tag = "filter-sort-${mode.name}",
                        ) { draft = draft.copy(sort = mode) }
                    })
                }
                // 5) The strengths the results hold. The row that used to sit above the list carried
                // these; the card keeps them and they still filter. Drawn only when the results have
                // strengths to offer, so no card appears empty.
                if (facets.strengths.isNotEmpty()) {
                    FilterCard(tokens, shape, if (arabic) "التركيز" else "Strength",
                        if (arabic) "${isolateNumbers(facets.strengths.size.toString())} تركيز" else "${facets.strengths.size} strengths") {
                        FilterFlow(tokens = tokens, cells = buildList {
                            add(FilterCellModel(
                                label = if (arabic) "الكل" else "All",
                                count = rows.size,
                                selected = draft.strengths.isEmpty(),
                                tag = "filter-strength-all",
                            ) { draft = draft.copy(strengths = emptySet()) })
                            facets.strengths.take(8).forEach { (label, count) ->
                                add(FilterCellModel(
                                    label = label,
                                    count = count,
                                    selected = draft.strengths.contains(label),
                                    tag = "filter-strength-$label",
                                ) {
                                    draft = draft.copy(
                                        strengths = if (draft.strengths.contains(label)) draft.strengths - label
                                        else draft.strengths + label,
                                    )
                                })
                            }
                        })
                    }
                }

                // 6) The two switches the old sheet carried: without the makeup one a cosmetic
                // product could never be listed again, so it cannot be dropped with the sheet.
                FilterCard(tokens, shape, if (arabic) "خيارات" else "Options", null) {
                    FilterSwitchRow(
                        label = if (arabic) "إظهار منتجات التجميل" else "Show makeup products",
                        checked = draft.showMakeup,
                        tokens = tokens,
                    ) { draft = draft.copy(showMakeup = it) }
                    FilterSwitchRow(
                        label = if (arabic) "إظهار المنتجات اللي بدون سعر" else "Show products with no price",
                        checked = draft.includeNoPrice,
                        tokens = tokens,
                    ) { draft = draft.copy(includeNoPrice = it) }
                }
                // The approved mockup draws the empty state on this screen, not only in the sheet
                // (owner, 1 Jan 2027). With a term or a filter set that matches nothing, the screen
                // said "0 results" and left the space blank - the state he signed off on was missing
                // on the device because it had only been added to the sheet.
                if (resultCount <= 0) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(tokens.recessed)
                            .padding(vertical = 20.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (arabic) "مفيش منتجات بالفلاتر دي" else "No products match these filters",
                            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textSecondary),
                            maxLines = 2,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // The sticky bar: reset on one side, the real count on the other.
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(tokens.panel)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.recessed)
                        .clickable { draft = draft.cleared() }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("filter-reset"),
                ) {
                    Text(
                        if (arabic) "إعادة تعيين" else "Reset",
                        style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.brand)
                        .clickable { onApply(draft) }
                        .padding(vertical = 14.dp)
                        .testTag("filter-apply"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (arabic) "عرض ${isolateNumbers(resultCount.toString())} نتيجة"
                        else "Show $resultCount results",
                        style = ddSt(13f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A labelled switch: the label on the reading side, the control opposite it. */
@Composable
private fun FilterSwitchRow(
    label: String,
    checked: Boolean,
    tokens: DdTokens,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.brand,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = tokens.recessed,
                uncheckedBorderColor = tokens.cardBorder,
            ),
        )
    }
}

/** One of the cards: its title on the reading side, an optional note opposite it. */
@Composable
private fun FilterCard(
    tokens: DdTokens,
    shape: androidx.compose.ui.graphics.Shape,
    title: String,
    note: String?,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .ddCardShadow(shape)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            note?.let {
                Text(
                    it,
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    maxLines = 1,
                )
            }
        }
        content()
    }
}

/** One cell of a grid: its label, its count (null when the cell carries none), and its action. */
private data class FilterCellModel(
    val label: String,
    val count: Int?,
    val selected: Boolean,
    val tag: String,
    val onClick: () -> Unit,
)

/**
 * Equal cells, filled row by row. Every cell is weight(1f) in its row, so a row of three and a row of
 * two both run edge to edge and every column line agrees down the card.
 */
@Composable
private fun FilterGrid(cellsPerRow: Int, tokens: DdTokens, cells: List<FilterCellModel>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(cellsPerRow).forEach { rowCells ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowCells.forEach { cell -> FilterCell(cell, tokens, Modifier.weight(1f)) }
                repeat(cellsPerRow - rowCells.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Chips as wide as their own label, wrapped across the card. For facets whose labels are words rather
 * than numbers: an equal three-across grid cut "Film-coated tablet" to "Fil..." and made two
 * different Arabic forms both read "أكي...", so a doctor could not tell them apart (sweep frames,
 * 30 Dec 2026). The chip itself looks exactly as before; only its width is its own.
 */
@Composable
private fun FilterFlow(tokens: DdTokens, cells: List<FilterCellModel>) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cells.forEach { cell ->
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .heightIn(min = 46.dp)
                    .clip(shape)
                    .background(if (cell.selected) tokens.brand else tokens.recessed)
                    .border(1.dp, if (cell.selected) tokens.brand else tokens.cardBorder, shape)
                    .clickable(onClick = cell.onClick)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .testTag(cell.tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    cell.label,
                    style = ddSt(13f, FontWeight.ExtraBold, if (cell.selected) Color.White else tokens.textPrimary),
                    maxLines = 1,
                )
                cell.count?.let { n ->
                    Text(
                        isolateNumbers(n.toString()),
                        style = ddSt(11f, FontWeight.Bold, if (cell.selected) Color.White.copy(alpha = 0.88f) else tokens.textSecondary),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** One cell: label on the reading side, its count opposite, the chosen one filled with the brand. */
@Composable
private fun FilterCell(cell: FilterCellModel, tokens: DdTokens, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .background(if (cell.selected) tokens.brand else tokens.recessed)
            .border(1.dp, if (cell.selected) tokens.brand else tokens.cardBorder, shape)
            .clickable(onClick = cell.onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(cell.tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            cell.label,
            style = ddSt(13f, FontWeight.ExtraBold, if (cell.selected) Color.White else tokens.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        cell.count?.let { n ->
            Spacer(Modifier.weight(1f))
            Text(
                isolateNumbers(n.toString()),
                style = ddSt(11f, FontWeight.Bold, if (cell.selected) Color.White.copy(alpha = 0.88f) else tokens.textSecondary),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PriceValueBox(
    tokens: DdTokens,
    label: String,
    value: Double,
    arabic: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.recessed)
            .border(1.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary), maxLines = 1)
        Spacer(Modifier.weight(1f))
        Text(
            isolateNumbers(String.format(Locale.US, "%,.0f", value)) + " " + (if (arabic) "ج.م" else "EGP"),
            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
            maxLines = 1,
        )
    }
}

/** The four orders in his mock's words; the availability order is the default. */
private fun sortLabel(mode: CatalogSortMode, arabic: Boolean): String = when (mode) {
    CatalogSortMode.AVAILABILITY -> if (arabic) "نسبة التوافر" else "Availability"
    CatalogSortMode.PRICE_ASC -> if (arabic) "السعر: الأقل أولًا" else "Price: lowest first"
    CatalogSortMode.PRICE_DESC -> if (arabic) "السعر: الأعلى أولًا" else "Price: highest first"
    CatalogSortMode.ALPHA -> if (arabic) "أبجديًا" else "A–Z"
    CatalogSortMode.MATCH -> if (arabic) "المطابقة" else "Best match"
}

@Composable
private fun PdIconLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, tint: Color) {
    com.younes.pharmadex.ui.components.PdIcon(icon, description, tint, size = 18.dp)
}
