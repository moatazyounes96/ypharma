package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.data.StaticCatalog
import com.younes.pharmadex.hasArabicLetters
import com.younes.pharmadex.isolateNumbers
import kotlin.math.abs

/**
 * The filters a catalogue list carries, and the only place that decides what a filter means.
 *
 * His decisions of 24 Dec 2026, in one place:
 *   - the default order is the recorded availability first, then the lowest price, and a product
 *     with no availability row last (it is not "available", it is unrecorded);
 *   - the strength chips are the strengths the results actually hold, with how many hold each, and
 *     the availability chips are the pack's own three statuses plus a separate "no data" bucket;
 *   - the price range is worked out from the prices the results hold, and "no price" is its own
 *     chip rather than a zero;
 *   - the counter counts what is on screen after the filters, and says how many products carry
 *     availability data and how many do not.
 *
 * Nothing here invents a value: every chip, count and bound is read off the rows it is given.
 */

internal const val AVAIL_AVAILABLE = "available"
internal const val AVAIL_SCARCE = "scarce"
internal const val AVAIL_UNAVAILABLE = "unavailable"
internal const val AVAIL_NODATA = "nodata"

/** The strength the card prints, so a chip and the badge it filters can never disagree. */
internal fun cardStrength(row: SearchIdxRow, arabic: Boolean): String? =
    (if (arabic) {
        listOfNotNull(row.sAr?.takeIf { hasArabicLetters(it) }, row.sEn)
    } else {
        listOfNotNull(row.sEn)
    })
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !isPlaceholderStrength(it) && isRealStrength(it) }
        ?.let { totalStrength(it) ?: it }
        ?.let { if (arabic) localizeDose(it) else it }

/**
 * A combination product's strengths, one per ingredient, when the row carries as many names as
 * strengths. His screenshot, 25 Dec 2026: the card printed every concentration in one chip -
 * "80 mg/100 ml + 125 mg/100 ml + 150 mg/100 ml + 1000 mg/100 ml" - which is unreadable and never
 * says which number belongs to which ingredient. The pack lists the ingredients in the same order as
 * the strengths (both come from the same composition row), so pairing by position is the pack's own
 * order, not a guess. Null when the counts do not line up, and the card keeps its single string.
 */
internal fun cardStrengthPairs(row: SearchIdxRow, arabic: Boolean): List<Pair<String, String>>? {
    // The row's own string, not cardStrength(): that one rejects anything its checker does not
    // recognise as a single strength, and a combination string is by definition several of them
    // (this is why the first version of this helper returned null on the real row).
    // The Arabic field often carries a Latin strength ("80 mg/100 ml + ..."), so it is taken when it
    // is not blank - requiring Arabic letters there rejected the very row this fix exists for.
    val raw = (if (arabic) row.sAr?.takeIf { it.isNotBlank() } ?: row.sEn else row.sEn)
        ?.replace("\u2066", "")?.replace("\u2069", "")?.trim()
        ?: return null
    val names = (if (arabic) row.ingredientAr else row.ingredientEn)
        ?.split("\u060C", ",", "+", " / ")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: return null
    // One concentration per ingredient, separated by "+": "80 mg/100 ml + 125 mg/100 ml".
    val plusParts = raw.split("+").map { it.trim() }.filter { it.isNotEmpty() }
    if (plusParts.size >= 2 && names.size == plusParts.size) return names.zip(plusParts)
    // The other shape the pack uses: one slash string with the unit printed once at the end -
    // "500/25 mg" for paracetamol and diphenhydramine, "500/25/5 mg" for three ingredients, each
    // number belonging to the ingredient in the same position. A ratio such as "457 mg / 5 ml" is
    // not that shape: its parts carry their own units, so it is never split. QA round on 1.0.177,
    // 26 Dec 2026: the card still welded these into one chip after the "+" fix.
    val slashParts = raw.split("/").map { it.trim() }.filter { it.isNotEmpty() }
    if (slashParts.size >= 2 && names.size == slashParts.size) {
        val head = slashParts.dropLast(1)
        val tail = Regex("^([0-9]+(?:[.,][0-9]+)?)\\s*(\\S.*)$").find(slashParts.last())
        val bareNumber = Regex("^[0-9]+(?:[.,][0-9]+)?$")
        if (tail != null && head.all { bareNumber.matches(it) }) {
            val unit = tail.groupValues[2].trim()
            val values = head + tail.groupValues[1]
            if (unit.isNotEmpty()) return names.zip(values.map { v -> (v + " " + unit).trim() })
        }
    }
    return null
}

/** The pack's own status for this row, or the separate "no data" bucket when it has none. */
internal fun availabilityBucket(row: SearchIdxRow): String =
    when (row.availStatus?.trim()?.lowercase()) {
        "available" -> AVAIL_AVAILABLE
        "scarce" -> AVAIL_SCARCE
        "unavailable" -> AVAIL_UNAVAILABLE
        else -> AVAIL_NODATA
    }

/**
 * Sorting rank: available, then scarce, then not found, then the products with no record at all.
 * The mapping itself lives in StaticCatalog, because the search ordering needs the same four bands
 * without a row in hand.
 */
internal fun availabilityRank(row: SearchIdxRow): Int = StaticCatalog.availabilityRank(row.availStatus)

/**
 * Fills each row's availability from the prices pack, without reordering it.
 *
 * The class and company lists are read straight off the search index, which carries no availability
 * column; the search path already fills it in. Without this the class page could not show the
 * percentage the search card shows, and the two surfaces would disagree about the same product.
 */
internal fun enrichAvailability(
    ctx: android.content.Context,
    rows: List<SearchIdxRow>,
): List<SearchIdxRow> {
    if (rows.isEmpty()) return rows
    val info = StaticCatalog.availabilityBatch(ctx, rows.mapNotNull { it.productId })
    if (info.isEmpty()) return rows
    return rows.map { r ->
        val a = info[r.productId] ?: return@map r
        r.copy(availStatus = a.status, availPct = a.pct)
    }
}

/** What the current rows offer to filter by. Counts are of the unfiltered set, so they stay put. */
internal data class CatalogFacets(
    val strengths: List<Pair<String, Int>> = emptyList(),
    val availability: Map<String, Int> = emptyMap(),
    val priceMin: Double = 0.0,
    val priceMax: Double = 0.0,
    val pricedCount: Int = 0,
    val noPriceCount: Int = 0,
    val total: Int = 0,
    val withAvailData: Int = 0,
) {
    val hasPriceRange: Boolean get() = pricedCount > 0 && priceMax > priceMin
    val noDataCount: Int get() = availability[AVAIL_NODATA] ?: 0
}

/** A strength's size, so the chips read smallest first instead of in the order rows happened to come. */
private fun strengthMagnitude(label: String): Double {
    val number = Regex("""\d+(?:[.,]\d+)?""").find(label)?.value?.replace(',', '.')?.toDoubleOrNull() ?: return Double.MAX_VALUE
    val l = label.lowercase()
    val factor = when {
        l.contains("mcg") || l.contains("µg") || l.contains("μg") -> 0.001
        Regex("""\bmg\b""").containsMatchIn(l) -> 1.0
        Regex("""\bgm?\b""").containsMatchIn(l) || Regex("""\d\s*g\b""").containsMatchIn(l) -> 1000.0
        l.contains("%") || l.contains("٪") -> 0.01
        else -> 1.0
    }
    return number * factor
}

/**
 * The dosage-form counts the filter screen's first card shows: every form the results actually hold,
 * counted with the same label the cards print (formLabelOf), biggest first. The card draws "All" and
 * the eight largest of these; the rest stay reachable through the results list.
 *
 * Nothing is invented: a form that no row holds has no cell, and a count is the number of rows that
 * would survive that one cell, so the cell and the list it produces cannot disagree.
 */
internal fun formCountsOf(rows: List<SearchIdxRow>, arabic: Boolean): List<Pair<String, Int>> {
    val counts = LinkedHashMap<String, Int>()
    for (r in rows) {
        val f = formLabelOf(r, arabic)
        if (f.isNotBlank()) counts[f] = (counts[f] ?: 0) + 1
    }
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key to it.value }
}

internal fun facetsOf(rows: List<SearchIdxRow>, arabic: Boolean): CatalogFacets {
    if (rows.isEmpty()) return CatalogFacets()
    val strengths = LinkedHashMap<String, Int>()
    val avail = HashMap<String, Int>()
    var lo = Double.MAX_VALUE
    var hi = 0.0
    var priced = 0
    var noPrice = 0
    var withData = 0
    for (r in rows) {
        cardStrength(r, arabic)?.let { s -> strengths[s] = (strengths[s] ?: 0) + 1 }
        val b = availabilityBucket(r)
        avail[b] = (avail[b] ?: 0) + 1
        if (b != AVAIL_NODATA) withData++
        val p = numericPriceOf(r)
        if (p != null) {
            priced++
            if (p < lo) lo = p
            if (p > hi) hi = p
        } else {
            noPrice++
        }
    }
    val ordered = strengths.entries
        .sortedWith(compareBy({ strengthMagnitude(it.key) }, { it.key }))
        .map { it.key to it.value }
    return CatalogFacets(
        strengths = ordered,
        availability = avail,
        priceMin = if (priced > 0) lo else 0.0,
        priceMax = if (priced > 0) hi else 0.0,
        pricedCount = priced,
        noPriceCount = noPrice,
        total = rows.size,
        withAvailData = withData,
    )
}

/** What the person has chosen. Every field is "unset" by default, so the first view is unfiltered. */
internal data class CatalogFilterState(
    /**
     * The dosage forms the person picked on the filter screen's first card. Empty means "All": the
     * card's All cell clears this set rather than adding a label to it.
     */
    val forms: Set<String> = emptySet(),
    val strengths: Set<String> = emptySet(),
    val availability: Set<String> = emptySet(),
    val priceLo: Double? = null,
    val priceHi: Double? = null,
    val includeNoPrice: Boolean = true,
    val sort: CatalogSortMode = CatalogSortMode.AVAILABILITY,
    /**
     * Makeup is hidden unless this is on (owner, 28 Dec 2026). The pack marks a row's cosmetic
     * bucket, so the split is the pack's and not a guess from the name. A search that names a makeup
     * product still finds it: the row is kept when the query is literally in its name.
     */
    val showMakeup: Boolean = false,
) {
    val activeCount: Int
        get() = forms.size + strengths.size + availability.size +
            (if (priceLo != null || priceHi != null) 1 else 0) +
            (if (includeNoPrice) 0 else 1) +
            (if (showMakeup) 1 else 0)

    /** Clears the filters and keeps the chosen order: "Clear all" is not a sort reset. */
    fun cleared(): CatalogFilterState = CatalogFilterState(sort = sort)

    fun toggleForm(label: String): CatalogFilterState =
        copy(forms = if (forms.contains(label)) forms - label else forms + label)

    fun toggleStrength(label: String): CatalogFilterState =
        copy(strengths = if (strengths.contains(label)) strengths - label else strengths + label)

    fun toggleAvailability(bucket: String): CatalogFilterState =
        copy(availability = if (availability.contains(bucket)) availability - bucket else availability + bucket)
}

/**
 * Makeup is hidden by default, and a search that names it still finds it. The rule reads the pack's
 * own bucket: only a row the pack calls "makeup" is ever hidden, so a medicine can never disappear
 * behind this filter. When the query is literally in the row's name the person asked for that
 * product by name, so the row is shown whatever the switch says.
 */
internal fun makeupPasses(row: SearchIdxRow, state: CatalogFilterState, query: String): Boolean {
    if (state.showMakeup) return true
    if (!row.bucket.equals("makeup", ignoreCase = true)) return true
    return query.isNotBlank() && literalNameMatch(query, row)
}

/** How many rows in this list the makeup switch is hiding right now. */
internal fun hiddenMakeupCount(rows: List<SearchIdxRow>, state: CatalogFilterState, query: String): Int =
    if (state.showMakeup) 0 else rows.count { !makeupPasses(it, state, query) }

private fun pricePasses(row: SearchIdxRow, state: CatalogFilterState): Boolean {
    val p = numericPriceOf(row)
    if (p == null) return state.includeNoPrice
    val lo = state.priceLo
    val hi = state.priceHi
    if (lo == null && hi == null) return true
    if (lo != null && p < lo - 0.005) return false
    if (hi != null && p > hi + 0.005) return false
    return true
}

internal fun applyCatalogFilters(
    rows: List<SearchIdxRow>,
    state: CatalogFilterState,
    arabic: Boolean,
    query: String = "",
): List<SearchIdxRow> {
    if (rows.isEmpty()) return rows
    val kept = rows.filter { r ->
        (state.forms.isEmpty() || state.forms.contains(formLabelOf(r, arabic))) &&
            (state.strengths.isEmpty() || state.strengths.contains(cardStrength(r, arabic))) &&
            (state.availability.isEmpty() || state.availability.contains(availabilityBucket(r))) &&
            pricePasses(r, state) &&
            makeupPasses(r, state, query)
    }
    return when (state.sort) {
        // Best match keeps the order the search produced, which is the relevance order.
        CatalogSortMode.MATCH -> kept
        // The band first, then availability inside it. This sort used to start at availability, so
        // it lifted a prefix match above an exact one whenever the prefix match was on the shelf and
        // the exact one was not - the search had already ordered by band, and this undid it (owner's
        // device, 27 Dec 2026). One ordering function, shared with the search.
        CatalogSortMode.AVAILABILITY -> com.younes.pharmadex.data.SearchIds.sortForDisplay(kept)
        CatalogSortMode.PRICE_ASC -> kept.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenBy { numericPriceOf(it) ?: Double.MAX_VALUE }
        )
        CatalogSortMode.PRICE_DESC -> kept.sortedWith(
            compareBy<SearchIdxRow> { numericPriceOf(it) == null }
                .thenByDescending { numericPriceOf(it) ?: Double.MIN_VALUE }
        )
        // His mock's fourth order: the products by name. It sorts on the trade name the row carries,
        // which is the name the card prints.
        CatalogSortMode.ALPHA -> kept.sortedBy { it.tradeNameEn.lowercase() }
    }
}

// ---------------------------------------------------------------------------------------------
// Chips
// ---------------------------------------------------------------------------------------------

internal fun availLabel(bucket: String, arabic: Boolean): String = when (bucket) {
    AVAIL_AVAILABLE -> if (arabic) "متوفر" else "Available"
    AVAIL_SCARCE -> if (arabic) "شحيح" else "Scarce"
    AVAIL_UNAVAILABLE -> if (arabic) "غير متوفر" else "Not found"
    else -> if (arabic) "مفيش بيانات" else "No data"
}

internal fun availInk(bucket: String, dark: Boolean): Color = when (bucket) {
    AVAIL_AVAILABLE -> if (dark) Color(0xFF34D399) else Color(0xFF047857)
    AVAIL_SCARCE -> if (dark) Color(0xFFFBBF24) else Color(0xFFB45309)
    AVAIL_UNAVAILABLE -> if (dark) Color(0xFFF87171) else Color(0xFFB91C1C)
    else -> if (dark) Color(0xFF94A3B8) else Color(0xFF475569)
}

internal fun availBg(bucket: String, dark: Boolean): Color = when (bucket) {
    AVAIL_AVAILABLE -> if (dark) Color(0x2E10B981) else Color(0xFFD1FAE5)
    AVAIL_SCARCE -> if (dark) Color(0x2EF59E0B) else Color(0xFFFEF3C7)
    AVAIL_UNAVAILABLE -> if (dark) Color(0x2EEF4444) else Color(0xFFFEE2E2)
    else -> if (dark) Color(0x1FFFFFFF) else Color(0xFFE2E8F0)
}

@Composable
internal fun FilterChip(
    label: String,
    count: Int?,
    active: Boolean,
    tokens: DdTokens,
    ink: Color,
    bg: Color,
    onClick: () -> Unit,
    tag: String,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (active) bg else tokens.card.flatColor(tokens.recessed))
            .border(
                1.dp,
                if (active) ink.copy(alpha = 0.85f) else tokens.cardBorder,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            style = ddSt(11f, FontWeight.ExtraBold, if (active) ink else tokens.textSecondary),
            maxLines = 1,
        )
        if (count != null) {
            // His note, 24 Dec 2026: "250 مجم / 5 مل 2" read as one run - the count sat against the
            // value with nothing between them. A dot between the two makes the join visible in both
            // directions, and the number keeps its own small style.
            Text(
                text = "·",
                style = ddSt(10f, FontWeight.Bold, (if (active) ink else tokens.textSecondary).copy(alpha = 0.55f)),
                maxLines = 1,
            )
            Text(
                text = if (label.any { it in '\u0600'..'\u06FF' }) isolateNumbers("$count") else count.toString(),
                style = ddSt(10f, FontWeight.Bold, (if (active) ink else tokens.textSecondary).copy(alpha = 0.75f)),
                maxLines = 1,
            )
        }
    }
}

/**
 * The chips row above a catalogue list: the strengths these results hold, the pack's availability
 * statuses, and the door to the rest (price range and order) for a row that would not fit.
 */
@Composable
internal fun CatalogFilterChips(
    tokens: DdTokens,
    arabic: Boolean,
    facets: CatalogFacets,
    state: CatalogFilterState,
    onToggleStrength: (String) -> Unit,
    onToggleAvailability: (String) -> Unit,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (facets.total == 0) return
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        val strengthChips = facets.strengths.take(8)
        items(strengthChips, key = { "s-" + it.first }) { (label, count) ->
            FilterChip(
                label = label,
                count = count,
                active = state.strengths.contains(label),
                tokens = tokens,
                ink = tokens.brand,
                bg = tokens.brand.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
                onClick = { onToggleStrength(label) },
                tag = "strength-chip-$label",
            )
        }
        items(
            listOf(AVAIL_AVAILABLE, AVAIL_SCARCE, AVAIL_UNAVAILABLE, AVAIL_NODATA)
                .filter { (facets.availability[it] ?: 0) > 0 },
            key = { "a-$it" },
        ) { bucket ->
            FilterChip(
                label = availLabel(bucket, arabic),
                count = facets.availability[bucket],
                active = state.availability.contains(bucket),
                tokens = tokens,
                ink = availInk(bucket, tokens.isDark),
                bg = availBg(bucket, tokens.isDark),
                onClick = { onToggleAvailability(bucket) },
                tag = "avail-chip-$bucket",
            )
        }
    }
}

/** The counter over the list: what survived the filters, out of what the list holds. */
@Composable
internal fun CatalogFilterSummary(
    tokens: DdTokens,
    arabic: Boolean,
    facets: CatalogFacets,
    resultCount: Int,
    state: CatalogFilterState,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // One compact row, not two stacked lines: the count and the Filters button sit on the trailing
    // edge of the filter row, and the availability split moved into the availability chips and the
    // sheet (owner's design, approved through main 24 Dec 2026). The line that said "X have
    // availability data - Y do not" was a whole row of height for two numbers already on screen.
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = if (arabic) isolateNumbers("$resultCount / ${facets.total}") else "$resultCount of ${facets.total}",
            style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.recessed)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            maxLines = 1,
        )
        com.younes.pharmadex.ui.components.FusionFilterIconButton(
            activeCount = state.activeCount,
            onClick = onOpenSheet,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// The sheet: strength, availability, price range and order
// ---------------------------------------------------------------------------------------------

@Composable
internal fun CatalogFilterSheet(
    tokens: DdTokens,
    arabic: Boolean,
    facets: CatalogFacets,
    state: CatalogFilterState,
    resultCount: Int,
    onDismiss: () -> Unit,
    onChange: (CatalogFilterState) -> Unit,
    /** Makeup rows this result set is holding back, so the switch can say how many. */
    hiddenMakeup: Int = 0,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.card.flatColor(tokens.recessed),
    ) {
        CatalogFilterSheetBody(
            tokens = tokens,
            arabic = arabic,
            facets = facets,
            state = state,
            resultCount = resultCount,
            onDismiss = onDismiss,
            onChange = onChange,
            hiddenMakeup = hiddenMakeup,
        )
    }
}

/**
 * The sheet's own content, without the sheet around it.
 *
 * Split out on 29 Dec 2026 so the render tests can draw it: a ModalBottomSheet lives in its own
 * window, which a Roborazzi capture of the root does not include, so the sections, the counts and
 * the makeup switch could not be looked at without a device. The sheet and the test now draw the
 * same composable.
 */
@Composable
internal fun CatalogFilterSheetBody(
    tokens: DdTokens,
    arabic: Boolean,
    facets: CatalogFacets,
    state: CatalogFilterState,
    resultCount: Int,
    onDismiss: () -> Unit,
    onChange: (CatalogFilterState) -> Unit,
    hiddenMakeup: Int = 0,
) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (arabic) "الفلاتر" else "Filters",
                    style = ddSt(18f, FontWeight.ExtraBold, tokens.textPrimary),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (arabic) "مسح الكل" else "Clear all",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.brand),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onChange(state.cleared()) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            if (facets.strengths.isNotEmpty()) {
                SheetSectionTitle(if (arabic) "التركيز" else "Strength", tokens)
                ChunkedChips(facets.strengths.map { it.first }, perRow = 3) { label ->
                    FilterChip(
                        label = label,
                        count = facets.strengths.first { it.first == label }.second,
                        active = state.strengths.contains(label),
                        tokens = tokens,
                        ink = tokens.brand,
                        bg = tokens.brand.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
                        onClick = { onChange(state.toggleStrength(label)) },
                        tag = "sheet-strength-$label",
                    )
                }
            }

            SheetSectionTitle(
                if (arabic) "التوافر" else "Availability",
                tokens,
                note = if (arabic) "من الباكدج، مفيش أرقام مخترعة" else "from the pack, nothing invented",
            )
            ChunkedChips(
                listOf(AVAIL_AVAILABLE, AVAIL_SCARCE, AVAIL_UNAVAILABLE, AVAIL_NODATA)
                    .filter { (facets.availability[it] ?: 0) > 0 },
                perRow = 3,
            ) { bucket ->
                FilterChip(
                    label = availLabel(bucket, arabic),
                    count = facets.availability[bucket],
                    active = state.availability.contains(bucket),
                    tokens = tokens,
                    ink = availInk(bucket, tokens.isDark),
                    bg = availBg(bucket, tokens.isDark),
                    onClick = { onChange(state.toggleAvailability(bucket)) },
                    tag = "sheet-avail-$bucket",
                )
            }

            if (facets.hasPriceRange) {
                SheetSectionTitle(
                    if (arabic) "السعر (ج.م)" else "Price (EGP)",
                    tokens,
                    note = if (arabic) {
                        isolateNumbers("من ${facets.pricedCount} صنف مسعّر")
                    } else {
                        "from the ${facets.pricedCount} priced products"
                    },
                )
                PriceRangeRow(
                    tokens = tokens,
                    arabic = arabic,
                    facets = facets,
                    state = state,
                    onChange = onChange,
                )
            }
            if (facets.noPriceCount > 0) {
                Spacer(Modifier.height(8.dp))
                FilterChip(
                    label = if (arabic) "بدون سعر" else "No price",
                    count = facets.noPriceCount,
                    active = state.includeNoPrice,
                    tokens = tokens,
                    ink = tokens.textPrimary,
                    bg = tokens.textSecondary.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                    onClick = { onChange(state.copy(includeNoPrice = !state.includeNoPrice)) },
                    tag = "sheet-no-price",
                )
            }

            // Makeup is hidden by default (owner, 28 Dec 2026). The switch says how many products
            // it is holding back, so nothing disappears without a number beside it.
            if (hiddenMakeup > 0 || state.showMakeup) {
                SheetSectionTitle(
                    if (arabic) "الأقسام" else "Sections",
                    tokens,
                    note = if (arabic) {
                        isolateNumbers(
                            if (state.showMakeup) "المكياج ظاهر في النتائج" else "$hiddenMakeup منتج مكياج مخفي",
                        )
                    } else {
                        if (state.showMakeup) "makeup is shown in the results"
                        else "$hiddenMakeup makeup products hidden"
                    },
                )
                FilterChip(
                    label = if (arabic) "إظهار المكياج" else "Show makeup",
                    count = hiddenMakeup,
                    active = state.showMakeup,
                    tokens = tokens,
                    ink = tokens.brand,
                    bg = tokens.brand.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
                    onClick = { onChange(state.copy(showMakeup = !state.showMakeup)) },
                    tag = "sheet-makeup",
                )
            }

            SheetSectionTitle(if (arabic) "الترتيب" else "Sort", tokens)
            CatalogSortMode.entries.forEach { mode ->
                SortOptionRow(
                    label = mode.label(arabic),
                    hint = mode.hint(arabic),
                    selected = state.sort == mode,
                    tokens = tokens,
                    onClick = { onChange(state.copy(sort = mode)) },
                    tag = "sheet-sort-${mode.name}",
                )
            }

            // The approved mockup draws the empty state inside the sheet instead of leaving it blank
            // (owner, 1 Jan 2027). A set that matches nothing says so here, where the choice is being
            // made, rather than only after the sheet closes onto an empty list.
            if (resultCount <= 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.recessed)
                        .padding(vertical = 18.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (arabic) "مفيش منتجات بالفلاتر دي" else "No products match these filters",
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textSecondary),
                        maxLines = 2,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.brand)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (arabic) {
                        isolateNumbers("اعرض $resultCount نتيجة")
                    } else {
                        "Show $resultCount results"
                    },
                    style = ddSt(14f, FontWeight.ExtraBold, Color.White),
                )
            }
        }
}

@Composable
private fun SheetSectionTitle(text: String, tokens: DdTokens, note: String? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (note != null) {
            Text(
                text = note,
                style = ddSt(9.5f, FontWeight.SemiBold, tokens.textSecondary.copy(alpha = 0.8f)),
                maxLines = 1,
            )
        }
    }
}

/**
 * Lays the chips out by their own width, wrapping to the next line when they run out of room.
 *
 * It used to place a fixed number per row ([perRow]), which is what squeezed a long strength like
 * "875 mg + 125 mg" against its neighbours and clipped the ones that did not fit - the fault his
 * approved mockup fixes (owner, 1 Jan 2027: the chips wrap instead of being squeezed). [perRow] is
 * kept in the signature so the call sites do not move; it is no longer what decides the break.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ChunkedChips(
    values: List<String>,
    @Suppress("UNUSED_PARAMETER") perRow: Int,
    content: @Composable (String) -> Unit,
) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        values.forEach { v -> content(v) }
    }
}

@Composable
private fun SortOptionRow(
    label: String,
    hint: String,
    selected: Boolean,
    tokens: DdTokens,
    onClick: () -> Unit,
    tag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(shape)
            .background(if (selected) tokens.brand.copy(alpha = if (tokens.isDark) 0.18f else 0.08f) else tokens.card.flatColor(tokens.recessed))
            .border(1.dp, if (selected) tokens.brand.copy(alpha = 0.6f) else tokens.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(999.dp))
                .border(2.dp, if (selected) tokens.brand else tokens.cardBorder, RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(999.dp)).background(tokens.brand))
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                maxLines = 1,
            )
            Text(
                text = hint,
                style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PriceRangeRow(
    tokens: DdTokens,
    arabic: Boolean,
    facets: CatalogFacets,
    state: CatalogFilterState,
    onChange: (CatalogFilterState) -> Unit,
) {
    val lo = state.priceLo ?: facets.priceMin
    val hi = state.priceHi ?: facets.priceMax
    fun money(v: Double): String {
        val s = String.format(java.util.Locale.US, "%,.0f", v)
        return if (arabic) isolateNumbers(s) else s
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(money(lo), style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary))
        Spacer(Modifier.weight(1f))
        Text(money(hi), style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary))
    }
    PriceRangeSlider(
        tokens = tokens,
        minValue = facets.priceMin.toFloat(),
        maxValue = facets.priceMax.toFloat(),
        lo = lo.toFloat(),
        hi = hi.toFloat(),
        onDrag = { newLo, newHi ->
            onChange(
                state.copy(
                    priceLo = if (newLo <= facets.priceMin + 0.5f) null else newLo.toDouble(),
                    priceHi = if (newHi >= facets.priceMax - 0.5f) null else newHi.toDouble(),
                )
            )
        },
    )
}

/** A two-handle range bar, drawn and dragged here so no slider API can move under the build. */
@Composable
internal fun PriceRangeSlider(
    tokens: DdTokens,
    minValue: Float,
    maxValue: Float,
    lo: Float,
    hi: Float,
    onDrag: (Float, Float) -> Unit,
) {
    val span = (maxValue - minValue).coerceAtLeast(1f)
    val current = rememberUpdatedState(lo to hi)
    var draggingLow by remember { mutableStateOf(true) }
    val trackColor = if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF0F172A).copy(alpha = 0.12f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(minValue, maxValue) {
                detectDragGestures(
                    onDragStart = { off ->
                        val w = size.width.coerceAtLeast(1)
                        val (l, h) = current.value
                        val lx = ((l - minValue) / span) * w
                        val hx = ((h - minValue) / span) * w
                        draggingLow = abs(off.x - lx) <= abs(off.x - hx)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val v = minValue + (change.position.x / w).coerceIn(0f, 1f) * span
                        val (l, h) = current.value
                        if (draggingLow) onDrag(v.coerceAtMost(h - 1f), h)
                        else onDrag(l, v.coerceAtLeast(l + 1f))
                    },
                )
            },
    ) {
        Canvas(Modifier.fillMaxWidth().height(40.dp)) {
            val y = size.height / 2f
            val trackH = 5.dp.toPx()
            val thumbR = 9.dp.toPx()
            val w = size.width
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, y - trackH / 2f),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            val x1 = ((lo - minValue) / span).coerceIn(0f, 1f) * w
            val x2 = ((hi - minValue) / span).coerceIn(0f, 1f) * w
            drawRoundRect(
                color = tokens.brand,
                topLeft = Offset(x1, y - trackH / 2f),
                size = Size((x2 - x1).coerceAtLeast(0f), trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            drawCircle(Color.White, radius = thumbR, center = Offset(x1, y))
            drawCircle(tokens.brand, radius = thumbR * 0.62f, center = Offset(x1, y))
            drawCircle(Color.White, radius = thumbR, center = Offset(x2, y))
            drawCircle(tokens.brand, radius = thumbR * 0.62f, center = Offset(x2, y))
        }
    }
}
