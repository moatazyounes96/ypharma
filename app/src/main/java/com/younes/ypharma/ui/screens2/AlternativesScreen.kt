package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Alternatives, read from the catalog instead of drawn from fixtures.
 *
 * The old version of this screen rendered approved reference artwork with invented brand names and
 * printed "Sample content for design only" under it, which is a dead end dressed as a feature. It now
 * does the real thing: pick a drug, and it lists the products the catalog holds on the same active
 * ingredient, each with its own strength and form. Strength is never hidden, because a different
 * strength is not a substitute, and the screen says so in words rather than implying equivalence.
 */
@Composable
fun AlternativesScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<SearchIdxRow?>(null) }
    var peers by remember { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
    var peersLoading by remember { mutableStateOf(false) }
    var peersLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(query, picked) {
        if (picked != null) return@LaunchedEffect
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

    Column(Modifier.fillMaxSize()) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = { if (picked != null) { picked = null; peers = emptyList(); peersLoaded = false } else onBack() })
                Spacer(Modifier.width(YpSpace.S10))
                Column {
                    Text(if (arabic) "البدائل" else "Alternatives",
                        style = (if (arabic) YpType.DrugName.ar() else YpType.DrugName).copy(color = androidx.compose.ui.graphics.Color.White))
                    Text(
                        picked?.let { if (arabic) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }
                            ?: (if (arabic) "نفس المادة الفعالة" else "Same active ingredient"),
                        style = (if (arabic) YpType.Body.ar() else YpType.Body).copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                    )
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = YpSpace.ScreenPadding)) {
            Spacer(Modifier.height(YpSpace.S14))
            if (picked == null) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                        .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (query.isEmpty()) Text(if (arabic) "ابحث باسم الدواء" else "Search by drug name", style = YpType.Body.copy(color = YpColor.TextMuted))
                    BasicTextField(query, { query = it }, singleLine = true, textStyle = YpType.Body.copy(color = YpColor.Text), modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(YpSpace.S12))
                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = YpColor.Mint, strokeWidth = 2.5.dp)
                    }
                }
                if (!loading && query.trim().length >= 2 && hits.isEmpty()) {
                    Text(if (arabic) "لا توجد نتائج" else "No results",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                hits.forEach { h ->
                    YpCard(Modifier.clickable { picked = h }) {
                        Text(if (arabic) (h.tradeNameAr ?: h.tradeNameEn) else h.tradeNameEn,
                            style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700),
                            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                        val sub = listOfNotNull(h.sEn ?: h.subtitle, h.ingredientEn).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) {
                            Spacer(Modifier.height(YpSpace.S4))
                            Text(sub, style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                }
            } else {
                if (peersLoading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = YpColor.Mint, strokeWidth = 2.5.dp)
                    }
                }
                if (peersLoaded && peers.isEmpty()) {
                    YpCard {
                        Text(if (arabic) "لا توجد منتجات أخرى بنفس المادة الفعالة في الكتالوج."
                            else "No other products on the same active ingredient in the catalog.",
                            style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700),
                            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                }
                if (peers.isNotEmpty()) {
                    Text(if (arabic) "نفس المادة الفعالة، وتركيز كل منتج ظاهر" else "Same active ingredient, each product's own strength shown",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    Spacer(Modifier.height(YpSpace.S10))
                    peers.forEach { a ->
                        YpCard {
                            Text((if (arabic) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—",
                                style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700),
                                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                            val line = listOfNotNull(
                                if (arabic) a.strengthAr ?: a.strengthEn else a.strengthEn ?: a.strengthAr,
                                if (arabic) a.formAr ?: a.formEn else a.formEn ?: a.formAr
                            ).filter { it.isNotBlank() }.joinToString(" · ")
                            if (line.isNotBlank()) {
                                Spacer(Modifier.height(YpSpace.S4))
                                Text(line, style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                            }
                            a.price?.let {
                                Spacer(Modifier.height(YpSpace.S4))
                                Text((if (it % 1.0 == 0.0) it.toLong().toString() else String.format(java.util.Locale.US, "%.2f", it)) + (if (arabic) " ج.م" else " EGP"),
                                    style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.Text, fontWeight = FontWeight.W600),
                                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                            }
                        }
                        Spacer(Modifier.height(YpSpace.S8))
                    }
                    Text(if (arabic) "نفس المادة فقط، والتكافؤ يرجع للصيدلي." else "Same ingredient only; equivalence is the pharmacist's call.",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    Spacer(Modifier.height(YpSpace.S8))
                }
            }
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
