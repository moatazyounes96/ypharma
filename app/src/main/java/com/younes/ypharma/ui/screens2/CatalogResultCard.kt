package com.younes.ypharma.ui.screens2

import androidx.compose.ui.platform.testTag

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.ypharma.Recents
import com.younes.ypharma.SearchHit
import com.younes.ypharma.EntityType
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.data.Resource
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
    local.search(query, dept)?.let { return Resource.Success(it) }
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

@Composable
internal fun CatalogResultCard(
    item: SearchIdxRow,
    isArabicView: Boolean,
    showCategory: Boolean,
    first: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    // Parse fields cleanly for the reference card layout
    val hasArLetters = { l: String -> l.any { it in '\u0600'..'\u06FF' } }
    // Substance names come from packages.active_ingredient_* (enriched).
    // Nothing else may stand in for them: a leaflet fragment and the
    // trade name both used to reach this pill, so the card could label a
    // product with a sentence from its leaflet or with its own name
    // (review H-06). With no substance, the line is hidden instead.
    val activeIng = if (isArabicView) {
        item.ingredientAr?.takeIf { it.isNotBlank() && hasArLetters(it) }
    } else {
        item.ingredientEn?.takeIf { it.isNotBlank() }
    }
    // Total strength only (Moa, msg 44615936); the full breakdown stays on
    // the detail page. totalStrength lives in DetailScreen.kt (same package).
    val strengthStr = totalStrength(if (isArabicView) item.sAr else item.sEn)

    val arName = item.tradeNameAr?.trim()?.takeIf { l -> l.isNotEmpty() && hasArLetters(l) } ?: item.sAr?.lineSequence()?.firstOrNull()?.let { cleanLeafletLine(it) }
        ?.takeIf { l -> l.length in 2..30 && l.none { it.isDigit() } && hasArLetters(l) }

    val subtitleParts = item.subtitle?.split("|")?.map { it.trim() } ?: emptyList()
    val shortForm = com.younes.ypharma.ui.components.DosageForms.display(item.shortFormEn, item.shortFormAr, isArabicView)
    val form = if (isArabicView) {
        shortForm ?: subtitleParts.getOrNull(0)?.let { com.younes.ypharma.ui.components.DosageForms.kindOf(it)?.ar }
    } else {
        shortForm ?: subtitleParts.getOrNull(0)?.let { cleanLeafletLine(it) }
    }
    val route = if (isArabicView) {
        com.younes.ypharma.ui.components.DosageForms.routeAr(subtitleParts.getOrNull(1))
    } else {
        subtitleParts.getOrNull(1)?.let { cleanLeafletLine(it) }
    }

    val catStyle = com.younes.ypharma.ui.components.CategoryStyles.of(item.category)
    Column {
        if (showCategory) {
            Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp, top = if (first) 0.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(catStyle.strong))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isArabicView) catStyle.labelAr else catStyle.labelEn,
                    style = if (isArabicView) YpType.Caption.ar().copy(color = catStyle.strong, fontWeight = FontWeight.Bold)
                    else YpType.Caption.copy(color = catStyle.strong, fontWeight = FontWeight.Bold)
                )
            }
        }
        if (item.nearMatch) {
            Text(
                text = if (isArabicView) "قريب إملائياً" else "Near match",
                style = (if (isArabicView) YpType.Caption.ar() else YpType.Caption).copy(color = theme.accent, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
            )
        }
        Box(
            modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(if (theme.isDark) catStyle.strong.copy(alpha = 0.20f) else catStyle.tint)
                .padding(6.dp)
                // A search result is a card, and the search field carries the same words: without a
                // stable identity the device sweep can only guess which node it tapped, and it guessed
                // the field four times (13 Dec). Debug builds expose this as a resource-id.
                .testTag("yp-result-card")
        ) {
            YpMedicineCard(
                tradeNameEn = item.tradeNameEn,
                tradeNameAr = if (isArabicView) arName else null,
                category = item.category,
                // The company, beside the form: the owner asked for it on the search card on 16 Dec,
                // and it is the field that tells two products with one trade name apart.
                manufacturer = if (isArabicView) (item.companyAr ?: item.companyEn) else item.companyEn,
                activeIngredient = activeIng,
                strength = strengthStr,
                // The size of the pack the price comes from, so the two describe one box. Null when
                // the file records no size for that pack, and the card then says so rather than
                // showing a zero (owner, 16 Dec 2026: «عاوزه كمان يظهر حجم العبوه»).
                packSize = if (isArabicView) (item.packSizeAr ?: item.packSizeEn) else item.packSizeEn,
                form = form,
                // The route stays off the search card (owner, 16 Dec: «فكك من طريقة التناول حط الشكل
                // الدوائى بايقونته»). The form and its icon are what the card carries.
                route = null,
                price = item.price?.lineSequence()?.firstOrNull()?.let { cleanLeafletLine(it) }?.let { Regex("[0-9]+(?:\\.[0-9]+)?").find(it)?.value }?.takeIf { it.isNotEmpty() }?.let { raw -> raw.toDoubleOrNull()?.let { v -> if (v % 1.0 == 0.0) java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(v.toLong()) else java.text.NumberFormat.getNumberInstance(java.util.Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }.format(v) } ?: raw },
                arabicView = isArabicView,
                onClick = onClick,
            )
        }
    }
}
