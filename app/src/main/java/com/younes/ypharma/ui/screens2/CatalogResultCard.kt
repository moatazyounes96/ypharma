package com.younes.ypharma.ui.screens2

import androidx.compose.ui.platform.testTag

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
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
    val dark = AppThemeState.isDark
    val hasAr = { s: String? -> s != null && s.any { it in '\u0600'..'\u06FF' } }
    val name = if (isArabicView) (item.tradeNameAr?.takeIf { hasAr(it) } ?: item.tradeNameEn) else item.tradeNameEn
    // The strength chip only shows a real strength: a number with a unit, or a percentage.
    // Many rows carry ingredient words in the strength field ("Multivitamins + Minerals",
    // "Cod Liver Oil", "unspecified"); those already sit in the ingredient strip, so the
    // chip stays hidden instead of repeating them. A percentage counts, and no word-boundary
    // test is applied to it, so "3%" and "0.025%" pass.
    val strength = (if (isArabicView) item.sAr?.takeIf { hasAr(it) } ?: item.sEn else item.sEn)
        ?.trim()?.takeIf { it.isNotEmpty() }?.takeIf { isRealStrength(it) }
    val form = (if (isArabicView) item.shortFormAr?.takeIf { hasAr(it) } ?: item.shortFormEn else item.shortFormEn)?.trim()?.takeIf { it.isNotEmpty() }
    val pack = (if (isArabicView) item.packSizeAr ?: item.packSizeEn else item.packSizeEn)?.trim()?.takeIf { it.isNotEmpty() }
    val company = (if (isArabicView) item.companyAr?.takeIf { hasAr(it) } ?: item.companyEn else item.companyEn)?.trim()?.takeIf { it.isNotEmpty() }
    val metaLine = listOfNotNull(form, pack, company).joinToString(" · ")
    // Substance line comes only from packages.active_ingredient_* (review H-06): no leaflet
    // fragment and no trade name may stand in for it.
    val ing = (if (isArabicView) item.ingredientAr?.takeIf { hasAr(it) } ?: item.ingredientEn else item.ingredientEn)?.trim()?.takeIf { it.isNotEmpty() }
    // Price comes from the price script (finalPrice); the file's list price is only a fallback.
    val priceText = (item.finalPrice?.takeIf { it.isNotBlank() } ?: item.price?.takeIf { it.isNotBlank() })?.trim()
    val cs = CategoryStyles.of(item.category)

    Column(modifier.fillMaxWidth()) {
        if (showCategory) {
            Text(
                text = if (isArabicView) cs.labelAr else cs.labelEn,
                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.TextMuted),
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = if (first) 2.dp else 14.dp, bottom = 6.dp),
            )
        } else if (first) {
            Spacer(Modifier.height(2.dp))
        }
        // 3dp category halo around the surface, as in the approved mockup.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.tint).padding(3.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .background(if (dark) YpColor.Surface else Color.White)
                    .clickable(onClick = onClick)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(YpColor.SurfaceSubtle),
                        contentAlignment = Alignment.Center,
                    ) { YpIcon(formIcon(form), null, tint = YpColor.Text, size = 18.dp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                name,
                                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.Text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (strength != null) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    Modifier.clip(RoundedCornerShape(6.dp)).background(YpColor.SurfaceSubtle)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        strength,
                                        style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = YpColor.Text),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (metaLine.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                metaLine,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = YpColor.TextMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (priceText != null) {
                        Column(
                            Modifier.width(58.dp).clip(RoundedCornerShape(12.dp)).background(YpColor.SurfaceSubtle)
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                priceText,
                                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.Text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (isArabicView) "ج.م" else "EGP",
                                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = YpColor.Mint),
                                maxLines = 1,
                            )
                        }
                    } else {
                        Box(
                            Modifier.width(58.dp).clip(RoundedCornerShape(12.dp))
                                .border(1.dp, YpColor.BorderOutline, RoundedCornerShape(12.dp))
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (isArabicView) "غير مسعّر" else "No price",
                                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = YpColor.TextMuted),
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                if (ing != null) {
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (dark) YpColor.SurfaceSubtle else Color(0xFFF8FAFC))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YpIcon(YpIcons.Molecule, null, tint = YpColor.Mint, size = 12.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            ing,
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = YpColor.TextMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
        f.contains("suppos") || f.contains("لبوس") -> YpIcons.FormSuppository
        f.contains("syrup") || f.contains("susp") || f.contains("شراب") || f.contains("معلق") -> YpIcons.SyrupBottle
        f.contains("drop") || f.contains("قطر") -> YpIcons.Drops
        f.contains("inhal") || f.contains("spray") || f.contains("بخاخ") || f.contains("استنشاق") -> YpIcons.Inhaler
        f.contains("sachet") || f.contains("powder") || f.contains("كيس") || f.contains("أكياس") || f.contains("اكياس") || f.contains("مسحوق") -> YpIcons.Sachet
        f.contains("ampoul") || f.contains("vial") || f.contains("أمبول") || f.contains("امبول") -> YpIcons.Ampoule
        f.contains("cream") || f.contains("ointment") || f.contains("gel") || f.contains("مرهم") || f.contains("كريم") || f.contains("جل") -> YpIcons.Tube
        f.contains("inject") || f.contains("حقن") -> YpIcons.Syringe
        f.contains("tab") || f.contains("قرص") || f.contains("أقراص") -> YpIcons.Tablet
        else -> YpIcons.Pill
    }
}
