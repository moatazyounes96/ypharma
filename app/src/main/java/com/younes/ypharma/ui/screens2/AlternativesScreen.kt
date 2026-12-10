package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcons
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Alternatives, read from the catalog instead of drawn from fixtures.
 *
 * The old version of this screen rendered approved reference artwork with invented brand names and
 * printed "Sample content for design only" under it, which is a dead end dressed as a feature. It now
 * does the real thing: pick a drug, and it lists the products the catalog holds on the same active
 * ingredient, each with its own strength and form. Strength is never hidden, because a different
 * strength is not a substitute, and the screen says so in words rather than implying equivalence.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec and mockup: the unified curved header, the same four-theme
 * tokens as the drug details, home and settings redesigns, the -12 degree watermark behind the search
 * card, the reference strip for the picked medicine, and a price-ordered list of peers. The search,
 * the lookups and the equivalence sentence are exactly the ones this screen already made.
 */
/** Test-only: the frames render real rows without a network. Null in the app. */
internal var AlternativesHitsOverride: List<SearchIdxRow>? = null
internal var AlternativesPeersOverride: List<CloudCatalogRepository.AltRow>? = null
internal var AlternativesPickedOverride: SearchIdxRow? = null

@Composable
fun AlternativesScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(AlternativesPickedOverride) }
    var peers by remember { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
    var peersLoading by remember { mutableStateOf(false) }
    var peersLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(query, picked) {
        if (picked != null) return@LaunchedEffect
        val ov = AlternativesHitsOverride
        if (ov != null) { hits = ov; loading = false; return@LaunchedEffect }
        if (query.trim().length < 2) { hits = emptyList(); loading = false; return@LaunchedEffect }
        loading = true
        delay(300)
        // Any department: a biological product's alternatives are biological products, and the
        // picker used to ask for "drugs" only, so it could never find them (M-14).
        val r = CloudCatalogRepository.searchLocal(query.trim(), null, 20)
        hits = if (r is Resource.Success) r.data else emptyList()
        loading = false
    }
    LaunchedEffect(picked) {
        val p = picked ?: return@LaunchedEffect
        val pov = AlternativesPeersOverride
        if (pov != null) { peers = pov; peersLoading = false; peersLoaded = true; return@LaunchedEffect }
        peersLoading = true; peersLoaded = false
        peers = CloudCatalogRepository.fetchSameIngredient(
            PackageDetail(
                category = p.category,
                rowNo = p.rowNo,
                tradeNameEn = p.tradeNameEn,
                tradeNameAr = p.tradeNameAr,
                activeIngredientEn = p.ingredientEn,
                activeIngredientAr = p.ingredientAr,
                dosageFormShortEn = p.shortFormEn,
                dosageFormShortAr = p.shortFormAr
            )
        )
        peersLoading = false; peersLoaded = true
    }

    val tokens = ddTokens()
    val accent = tokens.accentAvailability
    val pickedName = picked?.let { if (arabic) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }

    DdScreenFrame(
        tokens = tokens,
        header = {
            DdCurvedHeader(
                tokens = tokens,
                ar = arabic,
                title = if (arabic) "البدائل" else "Alternatives",
                subtitle = pickedName ?: (if (arabic) "نفس المادة الفعالة" else "Same active ingredient"),
                onBack = {
                    // Back steps out of the picked medicine first, then out of the screen.
                    if (picked != null) { picked = null; peers = emptyList(); peersLoaded = false } else onBack()
                },
            )
        },
        bottomBar = { YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        DdCard(
            tokens = tokens,
            radius = 24.dp,
            watermark = if (picked == null) ({ DdWatermark(YpIcons.SwapArrows, accent.copy(alpha = 0.12f)) }) else null,
        ) {
            DdCardTitle(
                if (picked == null) (if (arabic) "ابحث باسم الدواء" else "Search by drug name")
                else (if (arabic) "الدواء المرجعي" else "Reference medicine"),
                tokens,
            )
            Spacer(Modifier.height(10.dp))
            if (picked == null) {
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "ابحث باسم الدواء" else "Search by drug name",
                    tokens = tokens,
                    accent = accent,
                )
                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accent, strokeWidth = 2.5.dp)
                    }
                }
                if (!loading && query.trim().length >= 2 && hits.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (arabic) "لا توجد نتائج" else "No results",
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                hits.forEach { h ->
                    Spacer(Modifier.height(8.dp))
                    DdDivider(tokens)
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().clickable { picked = h }.padding(vertical = 2.dp),
                    ) {
                        Text(
                            if (arabic) (h.tradeNameAr ?: h.tradeNameEn) else h.tradeNameEn,
                            style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(h.shortFormEn ?: h.subtitle, h.ingredientEn).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                sub,
                                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                val p = picked!!
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                pickedName ?: "",
                                style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val line = listOfNotNull(
                                if (arabic) (p.shortFormAr ?: p.shortFormEn) else (p.shortFormEn ?: p.shortFormAr),
                                if (arabic) (p.ingredientAr ?: p.ingredientEn) else (p.ingredientEn ?: p.ingredientAr),
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                            if (line.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    line,
                                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            p.price?.toDoubleOrNull()?.let { price ->
                                DdPrice(priceLabel(price, arabic), tokens, size = 14f)
                            }
                            Spacer(Modifier.height(6.dp))
                            DdQuietButton(if (arabic) "تغيير" else "Change", tokens, onClick = {
                                picked = null; peers = emptyList(); peersLoaded = false; query = ""
                            })
                        }
                    }
                }
            }
        }

        if (picked != null) {
            if (peersLoading) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accent, strokeWidth = 2.5.dp)
                    }
                }
            }
            if (peersLoaded && peers.isEmpty()) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(
                        if (arabic) "لا توجد منتجات أخرى بنفس المادة الفعالة في الكتالوج."
                        else "No other products on the same active ingredient in the catalog.",
                        style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                    )
                }
            }
            if (peers.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (arabic) "المثائل المتطابقة" else "Matching alternatives") + " (" + peers.size + ")",
                        style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    DdPill(
                        text = if (arabic) "مرتبة بالسعر" else "Price-ordered",
                        background = tokens.emeraldSurface,
                        foreground = tokens.emerald,
                        border = tokens.emeraldBorder,
                    )
                }
                val refPrice = picked?.price?.toDoubleOrNull()
                peers.forEach { a ->
                    DdCard(tokens = tokens, radius = 16.dp, padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (arabic) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—",
                                    style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val line = listOfNotNull(
                                    if (arabic) a.strengthAr ?: a.strengthEn else a.strengthEn ?: a.strengthAr,
                                    if (arabic) a.formAr ?: a.formEn else a.formEn ?: a.formAr,
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                if (line.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        line,
                                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                a.price?.let { price ->
                                    DdPrice(priceLabel(price, arabic), tokens, size = 13f)
                                    val ref = refPrice
                                    if (ref != null && ref > 0 && price < ref) {
                                        val pct = Math.round((1.0 - price / ref) * 100.0).toInt()
                                        if (pct > 0) {
                                            Spacer(Modifier.width(6.dp))
                                            DdPill(
                                                text = "-" + pct + "%",
                                                background = tokens.emeraldSurface,
                                                foreground = tokens.emerald,
                                                border = tokens.emeraldBorder,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    if (arabic) "نفس المادة فقط، والتكافؤ يرجع للصيدلي."
                    else "Same ingredient only; equivalence is the pharmacist's call.",
                    style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** A price as the app writes it: the number in Latin digits with the currency beside it. */
private fun priceLabel(value: Double, arabic: Boolean): String {
    val number = if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    return number + (if (arabic) " ج.م" else " EGP")
}
