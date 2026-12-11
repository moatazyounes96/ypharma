package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay

private data class StorageFilter(val id: String, val en: String, val ar: String, val patterns: List<String>)

private val storageFilters = listOf(
    StorageFilter("all", "All", "الكل", emptyList()),
    StorageFilter("fridge", "Refrigerator 2-8°C", "ثلاجة 2-8°م", listOf("refrigerat", "2-8", "2 - 8", "2°C to 8", "2 °C to 8")),
    StorageFilter("b25", "Below 25°C", "أقل من 25°م", listOf("below 25", "exceeding 25", "25°C", "25 °C", "up to 25")),
    StorageFilter("b30", "Below 30°C", "أقل من 30°م", listOf("below 30", "exceeding 30", "30°C", "30 °C", "up to 30")),
    StorageFilter("light", "Protect from light", "بعيدا عن الضوء", listOf("protect from light", "protected from light", "away from light", "from light")),
    StorageFilter("freeze", "Do not freeze", "لا يجمد", listOf("not freeze", "do not freez", "not be frozen"))
)

/** Storage conditions straight from the catalog text. Rows with no usable text are hidden, never guessed. */
@Composable
fun StorageScreen(arabic: Boolean, onBack: () -> Unit, onSelectTab: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var hits by remember { mutableStateOf<List<CloudCatalogRepository.StorageHit>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableStateOf(0) }
    LaunchedEffect(query, filter, reloadTick) {
        loading = true
        failed = false
        delay(300)
        val f = storageFilters.first { it.id == filter }
        val r = CloudCatalogRepository.searchStorageOrNull(query, f.patterns)
        if (r == null) { hits = emptyList(); failed = true } else hits = r
        loading = false
    }
    // One rule for the filter and the row below it. Arabic mode reads storageAr and falls back to
    // storageEn when the catalogue has no Arabic text, instead of dropping the row: reading storageAr
    // alone hid a product from an Arabic search that an English search showed, and Arabic mode is where
    // the user will be looking (main, 2026-12-09 19:53). This is the one place the app shows English text
    // in Arabic mode; the detail page hides a field with no Arabic source instead.
    fun storageText(h: CloudCatalogRepository.StorageHit): String? =
        if (arabic) (h.storageAr?.takeIf { it.isNotBlank() } ?: h.storageEn) else h.storageEn
    val shown = hits.filter { h ->
        val t = storageText(h)
        t != null && t.length >= 15 && !t.equals(h.name, true)
    }
    Column(Modifier.fillMaxSize()) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Text(if (arabic) "التخزين" else "Storage", style = (if (arabic) YpType.DrugName.ar() else YpType.DrugName).copy(color = androidx.compose.ui.graphics.Color.White))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = YpSpace.ScreenPadding)) {
            Spacer(Modifier.height(YpSpace.S14))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(com.younes.ypharma.ui.theme.LocalAppTheme.current.bgCard)
                    .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (query.isEmpty()) Text(if (arabic) "ابحث باسم الدواء" else "Search by drug name", style = YpType.Body.copy(color = YpColor.TextMuted))
                BasicTextField(query, { query = it }, singleLine = true, textStyle = YpType.Body.copy(color = YpColor.Text), cursorBrush = androidx.compose.ui.graphics.SolidColor(YpColor.Text), modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.height(YpSpace.S10))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                storageFilters.forEach { f ->
                    val on = f.id == filter
                    Box(
                        Modifier.clip(RoundedCornerShape(YpRadius.Chip))
                            .background(if (on) YpColor.MintDark else YpColor.Surface)
                            .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(YpRadius.Chip))
                            .clickable { filter = f.id }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text(if (arabic) f.ar else f.en, style = YpType.Secondary.copy(fontWeight = FontWeight.W600, color = if (on) androidx.compose.ui.graphics.Color.White else YpColor.Text)) }
                }
            }
            Spacer(modifier = Modifier.height(YpSpace.S12))
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = YpColor.Mint, strokeWidth = 2.5.dp)
                }
            }
            if (failed) {
                Column(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (arabic) "تعذّر التحميل. تحقّق من الاتصال وحاول مرة أخرى." else "Could not load. Check the connection and try again.",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(YpSpace.S12))
                    YpMintButton(
                        text = if (arabic) "إعادة المحاولة" else "Try again",
                        onClick = { reloadTick++ },
                        arabic = arabic
                    )
                }
            }
            if (!loading && !failed && shown.isEmpty()) {
                Text(if (arabic) "لا توجد نتائج" else "No results", style = YpType.Secondary.copy(color = YpColor.TextMuted), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            shown.forEach { h ->
                YpCard {
                    Text(if (arabic) (h.nameAr ?: h.name) else h.name, style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    Spacer(modifier = Modifier.height(YpSpace.S6))
                    // An English line on an Arabic screen is labelled as English, with the same chip the
                    // detail page uses: foreign text may appear only when it says it is foreign.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (arabic && h.storageAr.isNullOrBlank()) Box(Modifier.padding(top = 2.dp)) { EnTag() }
                        Text(storageText(h)?.take(400).orEmpty(), style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted), modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                    }
                }
                Spacer(modifier = Modifier.height(YpSpace.S8))
            }
            Spacer(modifier = Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
