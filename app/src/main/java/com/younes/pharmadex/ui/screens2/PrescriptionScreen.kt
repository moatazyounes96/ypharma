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

    Box(Modifier.fillMaxSize().background(tokens.canvas)) {
        Column(Modifier.fillMaxSize()) {
            // ---- header ----
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF12151D), Color(0xFF111318))))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(if (arabic) PdIcons.ChevronRight else PdIcons.ChevronLeft, null, Color.White, size = 20.dp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PdWordmark(sizeSp = 22f, onDark = true)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (arabic) "حساب روشتة" else "Prescription",
                            style = ddSt(13f, FontWeight.ExtraBold, Color.White.copy(alpha = 0.9f)),
                        )
                    }
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_rx_3d),
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(999.dp))
                        .background(if (tokens.isDark) Color(0xFF1C202B) else Color.White)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PdIcon(PdIcons.Search, null, Color(0xFF0EA5E9), size = 18.dp)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = if (arabic) "ابحث بالاسم أو المادة الفعالة…" else "Search by name or ingredient…",
                                style = ddSt(12.5f, FontWeight.SemiBold, tokens.textSecondary),
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                            cursorBrush = SolidColor(Color(0xFF0EA5E9)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(tokens.recessed)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) { PdIcon(PdIcons.Close, null, tokens.textSecondary, size = 13.dp) }
                    }
                }
            }

            // ---- body ----
            if (query.trim().length >= 2) {
                if (searching && results.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(if (arabic) "بيدوّر…" else "Searching…", style = ddSt(12.5f, FontWeight.Bold, tokens.textSecondary))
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
                        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(results, key = { i, r -> "hit-${r.productId ?: r.rowNo}-$i" }) { _, row ->
                            val name = (if (arabic) row.tradeNameAr ?: row.tradeNameEn else row.tradeNameEn).trim()
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(tokens.card).border(1.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
                                    .clickable { add(row) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOfNotNull(row.sEn, row.shortFormEn, row.companyEn).joinToString(" · "),
                                        style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (arabic) "أضف" else "Add",
                                    style = ddSt(11.5f, FontWeight.ExtraBold, Color(0xFF0EA5E9)),
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            } else if (lines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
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
                    contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    itemsIndexed(lines, key = { i, l -> "line-${l.productId}-$i" }) { i, line ->
                        val packs = packsByProduct[line.productId].orEmpty()
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(tokens.card).border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ((if (arabic) line.nameAr ?: line.nameEn else line.nameEn).trim()),
                                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape).background(tokens.recessed)
                                        .clickable { lines = lines.filterIndexed { idx, _ -> idx != i }; saved = false },
                                    contentAlignment = Alignment.Center,
                                ) { PdIcon(PdIcons.Close, null, tokens.textSecondary, size = 12.dp) }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                listOfNotNull(
                                    line.strength,
                                    line.formEn,
                                    line.companyEn,
                                ).joinToString(" · "),
                                style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            // pack row: every priced pack of this product, the chosen one filled
                            if (packs.size > 1) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(if (arabic) "العبوة" else "Pack", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                                    packs.forEach { p ->
                                        val label = ((if (arabic) p.descriptionAr else p.descriptionEn) ?: p.descriptionEn ?: "").trim()
                                        if (label.isEmpty()) return@forEach
                                        val on = p.packId == line.packId
                                        Box(
                                            Modifier.clip(RoundedCornerShape(9.dp))
                                                .background(if (on) Color(0xFF111318) else tokens.recessed)
                                                .clickable {
                                                    update(i) {
                                                        it.copy(
                                                            packId = p.packId,
                                                            packLabel = label,
                                                            price = p.priceEgp,
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                label,
                                                style = ddSt(10f, FontWeight.ExtraBold, if (on) Color.White else tokens.textPrimary),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                // price of the chosen pack
                                Text(
                                    text = line.price?.let { money(it) } ?: (if (arabic) "بدون سعر" else "No price"),
                                    style = ddSt(14f, FontWeight.ExtraBold, if (line.price == null) tokens.textSecondary else Color(0xFF0E9F66)),
                                )
                                Spacer(Modifier.weight(1f))
                                Text(if (arabic) "الكمية" else "Qty", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                                Spacer(Modifier.width(6.dp))
                                Row(
                                    Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, tokens.cardBorder, RoundedCornerShape(10.dp)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(28.dp).clickable { update(i) { it.copy(qty = (it.qty + 1).coerceAtMost(99)) } },
                                        contentAlignment = Alignment.Center,
                                    ) { Text("+", style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary)) }
                                    Text(
                                        isolateNumbers(line.qty.toString()),
                                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                    Box(
                                        Modifier.size(28.dp).clickable { update(i) { it.copy(qty = (it.qty - 1).coerceAtLeast(1)) } },
                                        contentAlignment = Alignment.Center,
                                    ) { Text("−", style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary)) }
                                }
                            }
                            // line money, only when there is a price to multiply
                            line.price?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = (if (arabic) "المساهمة " else "Line total ") + money(it * line.qty),
                                    style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                                )
                            }
                        }
                    }
                }
            }

            // ---- summary ----
            Column(
                Modifier.fillMaxWidth().background(tokens.card)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (arabic) "إجمالي الروشتة" else "Prescription total", style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary))
                        Text(
                            text = when {
                                lines.isEmpty() -> if (arabic) "٠ صنف" else "0 items"
                                else -> if (arabic) {
                                    isolateNumbers("${lines.size} صنف · $packCount علبة") +
                                        if (unpriced > 0) isolateNumbers(" · $unpriced بدون سعر") else ""
                                } else {
                                    // "1 items" read on the device (QA round on 1.0.177, 26 Dec 2026).
                                    val itemsWord = if (lines.size == 1) "item" else "items"
                                    val packsWord = if (packCount == 1) "pack" else "packs"
                                    "${lines.size} $itemsWord · $packCount $packsWord" +
                                        if (unpriced > 0) " · $unpriced without a price" else ""
                                }
                            },
                            style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = money(total) + (if (arabic) " ج.م" else " EGP"),
                        style = ddSt(19f, FontWeight.ExtraBold, tokens.textPrimary),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (lines.isEmpty()) tokens.recessed else Color(0xFF0EA5E9))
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
                            style = ddSt(12.5f, FontWeight.ExtraBold, if (lines.isEmpty()) tokens.textSecondary else Color.White),
                        )
                    }
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp))
                            .background(tokens.recessed)
                            .clickable(enabled = lines.isNotEmpty()) {
                                val body = buildString {
                                    appendLine(if (arabic) "روشتة من pharmadex" else "Prescription from pharmadex")
                                    lines.forEach { l ->
                                        val nm = (if (arabic) l.nameAr ?: l.nameEn else l.nameEn).trim()
                                        // The catalogue's pack description for some rows is the trade name
                                        // again in lower case ("panadol night 20 f.c. tabs"), so the shared
                                        // text printed the name twice around a raw catalogue string. A label
                                        // that repeats the name is left out and the line carries the
                                        // strength and the form instead, both already clean on the card
                                        // (QA round on 1.0.177, 26 Dec 2026).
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
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (arabic) "شارك" else "Share", style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary))
                    }
                }
                if (lines.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (confirmClear) (if (arabic) "اضغط تاني للتأكيد" else "Tap again to confirm")
                        else (if (arabic) "إلغاء الروشتة كلها" else "Clear the whole prescription"),
                        style = ddSt(10.5f, FontWeight.Bold, Color(0xFFB91C1C)),
                        modifier = Modifier.clickable {
                            if (confirmClear) {
                                lines = emptyList(); confirmClear = false; saved = false
                                scope.launch { withContext(Dispatchers.IO) { Prescription.clear(ctx) } }
                            } else confirmClear = true
                        }.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}
