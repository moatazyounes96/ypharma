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
    val fc = com.younes.pharmadex.ui.theme.fusionColors()
    val tokens = ddTokens()
    val dockInset = com.younes.pharmadex.ui.components.rememberDockInset()
    Box(Modifier.fillMaxSize().background(fc.canvas)) {
        Column(Modifier.fillMaxSize()) {
            // Fusion Flat Top Bar (09_storage.png)
            com.younes.pharmadex.ui.components.FusionTopBar(
                title = if (arabic) "شروط التخزين" else "Storage Conditions",
                onBack = onBack,
                trailing = {
                    com.younes.pharmadex.ui.components.FusionTrailingPill(text = "2–8°C")
                },
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp + dockInset),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Obsidian Cold-Chain Summary Hero with Ring Gauge (09_storage.png)
                com.younes.pharmadex.ui.components.FusionObsidianCard(radius = 24.dp, padding = 16.dp) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(androidx.compose.ui.graphics.Color(0xFF0EA5E9).copy(alpha = 0.16f))
                                    .border(1.dp, androidx.compose.ui.graphics.Color(0xFF0EA5E9).copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "COLD CHAIN SUMMARY",
                                    style = ddSt(9f, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color(0xFF38BDF8)),
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = if (arabic) "ملخص سلسلة التبريد والثبات" else "Cold-Chain & Stability Summary",
                                style = ddSt(16f, FontWeight.Black, androidx.compose.ui.graphics.Color.White),
                            )
                            Text(
                                text = if (arabic) "متابعة درجات الحفظ المعتمدة للصيدلية" else "Verified pharmacy storage temperatures",
                                style = ddSt(11f, FontWeight.SemiBold, androidx.compose.ui.graphics.Color(0xFF94A3B8)),
                            )
                        }
                        com.younes.pharmadex.ui.components.FusionRingGauge(
                            progress = 0.72f,
                            centerValue = "2–8°C",
                            centerLabel = if (arabic) "تبريد" else "Cold",
                            size = 76.dp,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val quickTiers = listOf(
                            Triple("fridge", "2–8°C", if (arabic) "ثلاجة 2–8°م" else "Fridge 2–8°C"),
                            Triple("b25", "< 25°C", if (arabic) "غرفة <25°م" else "Room <25°C"),
                            Triple("freeze", if (arabic) "لا يُجمّد" else "No freeze", if (arabic) "تحذير تجميد" else "Freeze guard"),
                        )
                        quickTiers.forEach { (fid, valTxt, lblTxt) ->
                            val activeTier = filter == fid
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (activeTier) androidx.compose.ui.graphics.Color(0xFF0EA5E9).copy(alpha = 0.24f)
                                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)
                                    )
                                    .border(
                                        1.dp,
                                        if (activeTier) androidx.compose.ui.graphics.Color(0xFF38BDF8)
                                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(16.dp),
                                    )
                                    .clickable { filter = if (activeTier) "all" else fid }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(valTxt, style = ddSt(13f, FontWeight.Black, androidx.compose.ui.graphics.Color.White), maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text(lblTxt, style = ddSt(9.5f, FontWeight.SemiBold, androidx.compose.ui.graphics.Color(0xFF94A3B8)), maxLines = 1)
                            }
                        }
                    }
                }

                // Full-pill sky-bordered search bar
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "ابحث عن دواء لمعرفة شروط تخزينه…" else "Search for a drug's storage conditions…",
                    tokens = tokens,
                    accent = fc.sky,
                    onClear = { query = "" },
                )

                // Obsidian-active filter pills
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    storageFilters.forEach { f ->
                        DdChip(
                            label = if (arabic) f.ar else f.en,
                            selected = f.id == filter,
                            tokens = tokens,
                            accent = fc.sky,
                            onClick = { filter = f.id },
                        )
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = fc.sky, strokeWidth = 2.5.dp)
                    }
                }
                if (failed) {
                    com.younes.pharmadex.ui.components.FusionCard(colors = fc, radius = 22.dp, padding = 16.dp) {
                        Text(
                            if (arabic) "حزمة الأدوية غير محمّلة على هذا الهاتف، ومنها تأتي بيانات التخزين. نزّلها من صفحة قواعد البيانات."
                            else "The medicines pack is not on this phone, and the storage text comes from it. Download it from the database page.",
                            style = ddSt(12f, FontWeight.Medium, fc.ink2),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        DdPrimaryButton(
                            label = if (arabic) "إعادة المحاولة" else "Try again",
                            tokens = tokens,
                            onClick = { reloadTick++ },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (!loading && !failed && shown.isEmpty()) {
                    Text(if (arabic) "لا توجد نتائج" else "No results", style = ddSt(12.5f, FontWeight.SemiBold, fc.ink3), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }

                // Unified Grouped Sheet of Storage Rows (09_storage.png)
                if (shown.isNotEmpty()) {
                    com.younes.pharmadex.ui.components.FusionCard(colors = fc, radius = 22.dp, padding = 0.dp) {
                        shown.forEachIndexed { idx, h ->
                            if (idx > 0) com.younes.pharmadex.ui.components.FusionHairline(colors = fc)
                            val txt = storageText(h)?.take(400).orEmpty()
                            val isCold = txt.contains("2-8") || txt.contains("2 - 8") || txt.contains("refrigerat", true) || txt.contains("ثلاجة")
                            val badgeText = when {
                                isCold -> if (arabic) "2–8°م" else "2–8°C"
                                txt.contains("25") -> if (arabic) "<25°م" else "<25°C"
                                txt.contains("30") -> if (arabic) "<30°م" else "<30°C"
                                else -> null
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_tool_storage),
                                    contentDescription = null,
                                    modifier = Modifier.size(34.dp),
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        decodeEntities(if (arabic) (h.nameAr ?: h.name) else h.name),
                                        style = ddSt(13.5f, FontWeight.Black, fc.ink),
                                        maxLines = 2,
                                    )
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (arabic && h.storageAr.isNullOrBlank()) Box(Modifier.padding(top = 2.dp)) { EnTag() }
                                        Text(txt, style = ddSt(11.5f, FontWeight.Medium, fc.ink2), modifier = Modifier.weight(1f))
                                    }
                                }
                                if (badgeText != null) {
                                    val pillTint = if (isCold) fc.sky else fc.mint
                                    com.younes.pharmadex.ui.components.FusionTrailingPill(
                                        text = badgeText,
                                        colors = fc,
                                        tint = pillTint,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Brand-Gradient Advisory Banner (09_storage.png)
                com.younes.pharmadex.ui.components.FusionBrandBanner(
                    text = if (arabic) "لا تُجمّد مستحضرات الإنسولين أو اللقاحات أبداً — التجميد يُتلف الفعالية الدوائية فوراً."
                    else "Never freeze insulin or vaccines — freezing destroys potency immediately.",
                )
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        }
    }
}
