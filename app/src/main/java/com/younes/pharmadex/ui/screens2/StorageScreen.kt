package com.younes.pharmadex.ui.screens2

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
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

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
    val ctx = LocalContext.current
    LaunchedEffect(query, filter, reloadTick) {
        loading = true
        failed = false
        delay(300)
        val f = storageFilters.first { it.id == filter }
        // The pack on the phone answers this, offline. The catalogue host this used to ask was
        // retired on 2026-12-15, so every open said "could not load" while 57,399 products carried
        // their storage text in the pack (his QA, 21 Dec 2026).
        val r = withContext(Dispatchers.IO) {
            com.younes.pharmadex.data.LocalDetail.storage(ctx, query, f.patterns)
        }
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
        DdCurvedHeader(
            tokens = ddTokens(),
            ar = arabic,
            title = if (arabic) "التخزين" else "Storage",
            artRes = com.younes.pharmadex.R.drawable.ic_store_3d,
            onBack = onBack,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = PdSpace.ScreenPadding)) {
            Spacer(Modifier.height(PdSpace.S12))
            // Obsidian Cold-Chain Quick Summary Hero
            val heroShape = RoundedCornerShape(20.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFF1C2029),
                                androidx.compose.ui.graphics.Color(0xFF111318),
                            )
                        )
                    )
                    .border(1.dp, androidx.compose.ui.graphics.Color(0xFF0EA5E9).copy(alpha = 0.28f), heroShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (arabic) "دليل سلسلة التبريد وشروط الحفظ" else "Cold-Chain & Storage Summary",
                    style = PdType.Body.copy(fontWeight = FontWeight.ExtraBold, color = androidx.compose.ui.graphics.Color.White),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quickTiers = listOf(
                        Triple("fridge", if (arabic) "2–8°م" else "2–8°C", if (arabic) "سلسلة التبريد" else "Cold chain"),
                        Triple("b25", if (arabic) "< 25°م" else "< 25°C", if (arabic) "حرارة الغرفة" else "Room temp"),
                        Triple("light", if (arabic) "ضوء" else "Light", if (arabic) "بعيداً عن الضوء" else "Protect light"),
                    )
                    quickTiers.forEach { (fid, valTxt, lblTxt) ->
                        val activeTier = filter == fid
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (activeTier) androidx.compose.ui.graphics.Color(0xFF0EA5E9).copy(alpha = 0.26f)
                                    else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f)
                                )
                                .border(
                                    1.dp,
                                    if (activeTier) androidx.compose.ui.graphics.Color(0xFF38BDF8)
                                    else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { filter = if (activeTier) "all" else fid }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(valTxt, style = PdType.Body.copy(fontWeight = FontWeight.Black, color = androidx.compose.ui.graphics.Color(0xFF38BDF8)))
                            Text(lblTxt, style = PdType.Secondary.copy(color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f)), maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(PdSpace.S12))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgCard)
                    .border(PdStroke.CardBorder, PdColor.Border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (query.isEmpty()) Text(if (arabic) "ابحث باسم الدواء" else "Search by drug name", style = PdType.Body.copy(color = PdColor.TextMuted))
                BasicTextField(query, { query = it }, singleLine = true, textStyle = PdType.Body.copy(color = PdColor.Text), cursorBrush = androidx.compose.ui.graphics.SolidColor(PdColor.Text), modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.height(PdSpace.S10))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                storageFilters.forEach { f ->
                    val on = f.id == filter
                    Box(
                        Modifier.clip(RoundedCornerShape(PdRadius.Chip))
                            .background(if (on) PdColor.MintDark else PdColor.Surface)
                            .border(PdStroke.CardBorder, PdColor.Border, RoundedCornerShape(PdRadius.Chip))
                            .clickable { filter = f.id }.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text(if (arabic) f.ar else f.en, style = PdType.Secondary.copy(fontWeight = FontWeight.W600, color = if (on) androidx.compose.ui.graphics.Color.White else PdColor.Text)) }
                }
            }
            Spacer(modifier = Modifier.height(PdSpace.S12))
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(vertical = PdSpace.S16), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = PdColor.Mint, strokeWidth = 2.5.dp)
                }
            }
            if (failed) {
                Column(Modifier.fillMaxWidth().padding(vertical = PdSpace.S16), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (arabic) "حزمة الأدوية غير محمّلة على هذا الهاتف، ومنها تأتي بيانات التخزين. نزّلها من صفحة قواعد البيانات."
                        else "The medicines pack is not on this phone, and the storage text comes from it. Download it from the database page.",
                        style = (if (arabic) PdType.Secondary.ar() else PdType.Secondary).copy(color = PdColor.TextMuted),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(PdSpace.S12))
                    PdMintButton(
                        text = if (arabic) "إعادة المحاولة" else "Try again",
                        onClick = { reloadTick++ },
                        arabic = arabic
                    )
                }
            }
            if (!loading && !failed && shown.isEmpty()) {
                Text(if (arabic) "لا توجد نتائج" else "No results", style = PdType.Secondary.copy(color = PdColor.TextMuted), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            shown.forEach { h ->
                PdCard {
                    // The catalogue stores a few names HTML-encoded (`&amp;Honey ...`), so the row
                    // decodes what it prints instead of showing the entity (user crawl, 21 Dec 2026).
                    Text(decodeEntities(if (arabic) (h.nameAr ?: h.name) else h.name), style = (if (arabic) PdType.BodyStrong.ar() else PdType.BodyStrong).copy(fontWeight = FontWeight.W700), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    Spacer(modifier = Modifier.height(PdSpace.S6))
                    // An English line on an Arabic screen is labelled as English, with the same chip the
                    // detail page uses: foreign text may appear only when it says it is foreign.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (arabic && h.storageAr.isNullOrBlank()) Box(Modifier.padding(top = 2.dp)) { EnTag() }
                        Text(storageText(h)?.take(400).orEmpty(), style = (if (arabic) PdType.Secondary.ar() else PdType.Secondary).copy(color = PdColor.TextMuted), modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                    }
                }
                Spacer(modifier = Modifier.height(PdSpace.S8))
            }
            Spacer(modifier = Modifier.height(PdSpace.S14))
        }
        PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
    }
}
