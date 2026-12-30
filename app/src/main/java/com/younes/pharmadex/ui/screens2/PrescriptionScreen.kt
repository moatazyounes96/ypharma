package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.LocalDetail
import com.younes.pharmadex.data.OfflineBundle
import com.younes.pharmadex.data.Prescription
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.PdBottomNav
import com.younes.pharmadex.ui.components.PdHonestStateCard
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdWordmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * حساب روشتة: put a prescription together on the phone and total it at the price list's own prices.
 *
 * The rules the owner set (through main, 24 Dec 2026), all of them visible in this screen:
 *  - the pack is picked per line from that product's own packs, and the price is the picked pack's;
 *  - the quantity is packs of that size, so a line's money is price x quantity;
 *  - a pack with no price reads "بدون سعر", counts in the item counter and never enters the total;
 *  - the default is the smallest pack that has a price ([LocalDetail.packs] returns priced packs
 *    cheapest first);
 *  - doses per day and the number of days are carried on the line and shown, but take no part in
 *    the money;
 *  - the draft is kept on the phone, so it comes back with no network.
 *
 * No figure on this screen is typed into the source: every price comes from a pack row, and a
 * product with no priced pack is counted, not priced.
 */
@Composable
internal fun PrescriptionScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var lines by remember { mutableStateOf<List<Prescription.Line>>(emptyList()) }
    var packsByProduct by remember { mutableStateOf<Map<String, List<LocalDetail.Pack>>>(emptyMap()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val draft = withContext(Dispatchers.IO) { Prescription.load(ctx) }
        lines = draft
        draft.map { it.productId }.distinct().forEach { pid ->
            val packs = withContext(Dispatchers.IO) { LocalDetail.packs(ctx, pid) }
            packsByProduct = packsByProduct + (pid to packs)
        }
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList(); searching = false; return@LaunchedEffect
        }
        searching = true
        delay(200)
        val hits = withContext(Dispatchers.IO) { OfflineBundle.searchFromDb(ctx, q, null, 12) }
        results = hits ?: emptyList()
        searching = false
    }

    fun add(row: SearchIdxRow) {
        val pid = row.productId
        if (pid.isNullOrBlank()) return
        scope.launch {
            val packs = packsByProduct[pid] ?: withContext(Dispatchers.IO) { LocalDetail.packs(ctx, pid) }
            packsByProduct = packsByProduct + (pid to packs)
            val pack = packs.firstOrNull()
            lines = lines + Prescription.Line(
                productId = pid,
                nameEn = row.tradeNameEn,
                nameAr = row.tradeNameAr,
                strength = row.sEn,
                companyEn = row.companyEn,
                formEn = row.shortFormEn,
                packId = pack?.packId ?: -1L,
                packLabel = (if (arabic) pack?.descriptionAr else pack?.descriptionEn) ?: pack?.descriptionEn,
                price = pack?.priceEgp,
                qty = 1,
            )
            query = ""
            results = emptyList()
            saved = false
        }
    }

    fun update(index: Int, f: (Prescription.Line) -> Prescription.Line) {
        lines = lines.toMutableList().also { it[index] = f(it[index]) }
        saved = false
    }

    val total = Prescription.total(lines)
    val unpriced = Prescription.unpriced(lines)
    val packCount = Prescription.packs(lines)
    val money = { v: Double -> String.format(Locale.US, "%.2f", v) }

    val fc = com.younes.pharmadex.ui.theme.fusionColors()
    val dockInset = com.younes.pharmadex.ui.components.rememberDockInset()
    Box(Modifier.fillMaxSize().background(fc.canvas)) {
        Column(Modifier.fillMaxSize()) {
            // Fusion Flat Top Bar (08_prescription.png)
            com.younes.pharmadex.ui.components.FusionTopBar(
                title = if (arabic) "حساب روشتة" else "Prescription",
                onBack = onBack,
                trailing = {
                    if (lines.isNotEmpty()) {
                        Text(
                            text = if (confirmClear) (if (arabic) "تأكيد" else "Confirm") else (if (arabic) "تفريغ" else "Clear"),
                            style = ddSt(12.5f, FontWeight.ExtraBold, if (confirmClear) fc.rose else fc.sky),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    if (confirmClear) {
                                        lines = emptyList(); confirmClear = false; saved = false
                                        scope.launch { withContext(Dispatchers.IO) { Prescription.clear(ctx) } }
                                    } else confirmClear = true
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                },
            )

            // Stacked Gradient + Obsidian RX TOTAL Hero (08_prescription.png)
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                com.younes.pharmadex.ui.components.FusionStackedHero(
                    stripStart = if (arabic) "حساب الروشتة الفوري" else "Instant Prescription Total",
                    stripEnd = "EGP",
                ) {
                    Text(
                        text = "RX TOTAL",
                        style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFF94A3B8)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DdLtr {
                            Text(
                                text = money(total),
                                style = ddSt(34f, FontWeight.Black, Color.White),
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = if (arabic) "ج.م" else "EGP",
                            style = ddSt(14f, FontWeight.Bold, Color(0xFF94A3B8)),
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            lines.isEmpty() -> if (arabic) "0 صنف مضاف · حساب فوري" else "0 items added · instant total"
                            else -> if (arabic) {
                                isolateNumbers("${lines.size} صنف مضاف · $packCount علبة") +
                                    if (unpriced > 0) isolateNumbers(" · $unpriced بدون سعر") else " · حساب فوري"
                            } else {
                                val itemsWord = if (lines.size == 1) "item" else "items"
                                val packsWord = if (packCount == 1) "pack" else "packs"
                                "${lines.size} $itemsWord · $packCount $packsWord" +
                                    if (unpriced > 0) " · $unpriced unpriced" else " · instant total"
                            }
                        },
                        style = ddSt(11.5f, FontWeight.SemiBold, Color(0xFF94A3B8)),
                        maxLines = 1,
                    )
                }
            }

            // Full-pill sky-bordered search bar
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "ابحث بالاسم أو المادة الفعالة لإضافة صنف…" else "Search by name or ingredient to add…",
                    tokens = tokens,
                    accent = fc.sky,
                    onClear = { query = "" },
                )
            }

            // ---- body ----
            if (query.trim().length >= 2) {
                if (searching && results.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(if (arabic) "بيدوّر…" else "Searching…", style = ddSt(12.5f, FontWeight.Bold, fc.ink3))
                    }
                } else if (results.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        PdHonestStateCard(
                            title = if (arabic) "لا نتائج" else "No results",
                            message = if (arabic) "جرّب اسم تاني أو المادة الفعالة." else "Try another name or the active ingredient.",
                            arabic = arabic,
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp + dockInset),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(results, key = { i, r -> "hit-${r.productId ?: r.rowNo}-$i" }) { _, row ->
                            val name = (if (arabic) row.tradeNameAr ?: row.tradeNameEn else row.tradeNameEn).trim()
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(fc.glassSolid)
                                    .border(1.dp, fc.glassBorder, RoundedCornerShape(18.dp))
                                    .clickable { add(row) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = ddSt(13f, FontWeight.ExtraBold, fc.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOfNotNull(row.sEn, row.shortFormEn, row.companyEn).joinToString(" · "),
                                        style = ddSt(10.5f, FontWeight.SemiBold, fc.ink3),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                com.younes.pharmadex.ui.components.FusionTrailingPill(
                                    text = if (arabic) "إضافة" else "Add",
                                )
                            }
                        }
                    }
                }
            } else if (lines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = dockInset), contentAlignment = Alignment.Center) {
                    PdHonestStateCard(
                        title = if (arabic) "الروشتة فاضية" else "The prescription is empty",
                        message = if (arabic) "ابحث عن الصنف وضيفه، وهنا هتلاقي العبوة والكمية والإجمالي بسعر الشيت."
                        else "Search for a product and add it. Its pack, quantity and price appear here.",
                        arabic = arabic,
                        icon = PdIcons.Pill,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp + dockInset),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "rx-sheet") {
                        com.younes.pharmadex.ui.components.FusionCard(
                            colors = fc,
                            radius = 22.dp,
                            padding = 0.dp,
                        ) {
                            lines.forEachIndexed { i, line ->
                                if (i > 0) com.younes.pharmadex.ui.components.FusionHairline(colors = fc)
                                val packs = packsByProduct[line.productId].orEmpty()
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = ((if (arabic) line.nameAr ?: line.nameEn else line.nameEn).trim()),
                                                style = ddSt(14f, FontWeight.Black, fc.ink),
                                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                listOfNotNull(
                                                    line.companyEn,
                                                    line.price?.let { money(it) + (if (arabic) " ج.م" else " EGP") }
                                                        ?: (if (arabic) "بدون سعر" else "No price"),
                                                ).joinToString(" · "),
                                                style = ddSt(11f, FontWeight.SemiBold, fc.ink3),
                                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        // Obsidian circular stepper pill (08_prescription.png)
                                        Row(
                                            Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(fc.canvas2)
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(if (fc.isDark) fc.sky else fc.midnight)
                                                    .clickable {
                                                        if (line.qty <= 1) {
                                                            lines = lines.filterIndexed { idx, _ -> idx != i }; saved = false
                                                        } else {
                                                            update(i) { it.copy(qty = (it.qty - 1).coerceAtLeast(1)) }
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) { Text("−", style = ddSt(15f, FontWeight.Black, Color.White)) }
                                            Text(
                                                isolateNumbers(line.qty.toString()),
                                                style = ddSt(13f, FontWeight.Black, fc.ink),
                                            )
                                            Box(
                                                Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(if (fc.isDark) fc.sky else fc.midnight)
                                                    .clickable { update(i) { it.copy(qty = (it.qty + 1).coerceAtMost(99)) } },
                                                contentAlignment = Alignment.Center,
                                            ) { Text("+", style = ddSt(15f, FontWeight.Black, Color.White)) }
                                        }
                                    }
                                    if (packs.size > 1) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(if (arabic) "العبوة" else "Pack", style = ddSt(10f, FontWeight.Bold, fc.ink3))
                                            packs.forEach { p ->
                                                val label = ((if (arabic) p.descriptionAr else p.descriptionEn) ?: p.descriptionEn ?: "").trim()
                                                if (label.isEmpty()) return@forEach
                                                val on = p.packId == line.packId
                                                Box(
                                                    Modifier.clip(RoundedCornerShape(999.dp))
                                                        .background(if (on) (if (fc.isDark) fc.sky else fc.midnight) else fc.canvas2)
                                                        .clickable {
                                                            update(i) {
                                                                it.copy(
                                                                    packId = p.packId,
                                                                    packLabel = label,
                                                                    price = p.priceEgp,
                                                                )
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                                ) {
                                                    Text(
                                                        label,
                                                        style = ddSt(10f, FontWeight.ExtraBold, if (on) Color.White else fc.ink2),
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Dual Full-Pill Action Row (08_prescription.png): Save Draft (Obsidian) + Share (Outlined White)
                    item(key = "rx-actions") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (fc.isDark) fc.sky else fc.midnight)
                                    .clickable(enabled = lines.isNotEmpty()) {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { Prescription.save(ctx, lines) }
                                            saved = true
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (saved) (if (arabic) "محفوظة" else "Saved") else (if (arabic) "احفظ كمسودة" else "Save draft"),
                                    style = ddSt(13f, FontWeight.Black, Color.White),
                                )
                            }
                            Row(
                                Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(fc.glassSolid)
                                    .border(1.5.dp, if (fc.isDark) fc.glassBorder else fc.midnight, RoundedCornerShape(999.dp))
                                    .clickable(enabled = lines.isNotEmpty()) {
                                        val body = buildString {
                                            appendLine(if (arabic) "روشتة من pharmadex" else "Prescription from pharmadex")
                                            lines.forEach { l ->
                                                val nm = (if (arabic) l.nameAr ?: l.nameEn else l.nameEn).trim()
                                                val pk = l.packLabel?.trim()
                                                    ?.takeIf { it.isNotEmpty() && !it.lowercase().startsWith(nm.lowercase()) }
                                                val head = listOfNotNull(
                                                    nm,
                                                    l.strength?.trim()?.takeIf { it.isNotEmpty() },
                                                    l.formEn?.trim()?.takeIf { it.isNotEmpty() },
                                                    pk,
                                                ).joinToString(" · ")
                                                val pr = l.price?.let { " · ${money(it * l.qty)}" } ?: (if (arabic) " · بدون سعر" else " · no price")
                                                appendLine("• $head × ${l.qty}$pr")
                                            }
                                            appendLine((if (arabic) "الإجمالي: " else "Total: ") + money(total) + (if (arabic) " ج.م" else " EGP"))
                                        }
                                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, body)
                                        }
                                        ctx.startActivity(android.content.Intent.createChooser(send, if (arabic) "مشاركة الروشتة" else "Share the prescription"))
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                PdIcon(PdIcons.Share, null, fc.ink, size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(if (arabic) "مشاركة" else "Share", style = ddSt(13f, FontWeight.Black, fc.ink))
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            com.younes.pharmadex.ui.components.PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        }
    }
}
