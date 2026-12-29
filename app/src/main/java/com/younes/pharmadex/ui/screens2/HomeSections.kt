package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.SearchHit
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

// =================================================================================================
// 1. Upgraded Quick Tools Grid (tinted duotone-style icon badges + clean non-overlapping watermark)
// =================================================================================================

@Composable
internal fun HomeQuickToolsGrid(
    tools: List<DdTool>,
    tokens: DdTokens,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tools.chunked(2).forEach { pair ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { tool ->
                    HomeUpgradedToolCard(
                        tool = tool,
                        tokens = tokens,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HomeUpgradedToolCard(
    tool: DdTool,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .heightIn(min = 82.dp)
            .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .clipToBounds()
            .then(if (tool.tag.isNotEmpty()) Modifier.testTag(tool.tag) else Modifier)
            .clickable(onClick = tool.onClick),
    ) {
        // Soft corner watermark positioned away from text. A tool with the owner's artwork uses that
        // same artwork faint and turned, not the old glyph beside it (his note, 24 Dec 2026), so a
        // card shows one icon twice: the sharp one in the badge and the same shape as its watermark.
        val art = tool.artRes
        if (art != null) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(art),
                contentDescription = null,
                alpha = if (tokens.isDark) 0.16f else 0.12f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(58.dp)
                    .offset(x = 8.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = -10f },
            )
        } else {
            PdIcon(
                tool.icon,
                contentDescription = null,
                tint = tool.accent.copy(alpha = if (tokens.isDark) 0.14f else 0.11f),
                size = 48.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 8.dp)
                    .graphicsLayer { rotationZ = -10f },
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // His call, 24 Dec 2026: no badge, no circle, no border around the artwork - and
                // then, an hour later, the icon itself back to the size it had inside that badge.
                // The artwork is 26dp again and the drawn glyph 16dp, exactly what the badge held;
                // only the frame around them is gone.
                if (tool.artRes != null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(tool.artRes),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                        PdIcon(tool.icon, null, tool.accent, size = 16.dp)
                    }
                }
                Text(
                    text = tool.title,
                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = tool.sub,
                style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 22.dp),
            )
        }
    }
}

// =================================================================================================
// 2. Therapeutic Categories Preview Section (6 top cards + "عرض الكل" -> Standalone Directory)
// =================================================================================================

private data class HomeCatPreview(
    val groupId: String,
    val ar: String,
    val en: String,
    val count: String,
    val icon: ImageVector,
    val accent: Color,
)

private val HOME_TOP_CATEGORIES = listOf(
    HomeCatPreview("infect", "مضادات حيوية", "Antibiotics", "1,240", PdIcons.Pill, Color(0xFF0EA5E9)),
    HomeCatPreview("pain", "مسكنات", "Analgesics", "890", PdIcons.Thermometer, Color(0xFFF59E0B)),
    HomeCatPreview("cardio", "قلب وضغط", "Cardiology", "1,120", PdIcons.HeartPulse, Color(0xFFE11D48)),
    HomeCatPreview("gi", "جهاز هضمي", "Gastrointestinal", "760", PdIcons.Stethoscope, Color(0xFF10B981)),
    HomeCatPreview("resp", "تنفسي", "Respiratory", "580", PdIcons.Inhaler, Color(0xFF06B6D4)),
    HomeCatPreview("vit", "أطفال وفيتامينات", "Pediatrics", "640", PdIcons.Baby, Color(0xFF8B5CF6)),
)

@Composable
internal fun HomeTherapeuticSection(
    arabic: Boolean,
    tokens: DdTokens,
    onOpenDirectory: (String?) -> Unit,
) {
    val totalClasses = remember { PHARMADEX_CLINICAL_GROUPS.sumOf { it.items.size } }
    Column(Modifier.fillMaxWidth()) {
        HomeSectionHeaderRow(
            title = if (arabic) "التصنيفات العلاجية" else "Therapeutic Classes",
            actionLabel = if (arabic) "عرض الكل ($totalClasses)" else "View All ($totalClasses)",
            arabic = arabic,
            tokens = tokens,
            onAction = { onOpenDirectory(null) },
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HOME_TOP_CATEGORIES.chunked(2).forEach { pair ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { cat ->
                        val shape = RoundedCornerShape(18.dp)
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 82.dp)
                                .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
                                .clip(shape)
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, shape)
                                .clipToBounds()
                                .clickable { onOpenDirectory(cat.groupId) },
                        ) {
                            // Leading accent bar
                            Box(
                                Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(vertical = 13.dp)
                                    .width(3.5.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cat.accent)
                            )
                            // Watermark icon
                            PdIcon(
                                cat.icon,
                                null,
                                cat.accent.copy(alpha = if (tokens.isDark) 0.14f else 0.11f),
                                size = 50.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 6.dp, y = 8.dp)
                                    .graphicsLayer { rotationZ = -12f },
                            )
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 13.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(cat.accent.copy(alpha = 0.14f))
                                            .border(1.dp, cat.accent.copy(alpha = 0.25f), RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PdIcon(cat.icon, null, cat.accent, size = 17.dp)
                                    }
                                    Text(
                                        text = if (arabic) cat.ar else cat.en,
                                        style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (arabic) "${cat.count} صنف" else "${cat.count} items",
                                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =================================================================================================
// 3. Pharmaceutical Companies Horizontal Rail
// =================================================================================================

/**
 * One company tile. There is no count here on purpose: the number under the name is measured from
 * the catalogue ([com.younes.pharmadex.data.TherapeuticCounts.companyCounts]) and is the same number
 * the company's own page opens with. The typed figures this used to carry ("340", "410") came from
 * nowhere, which is the one thing the owner does not allow on a screen (23 Dec 2026).
 */
internal data class HomeCompanyItem(
    val code: String,
    val ar: String,
    val en: String,
    val accent: Color,
    val searchQuery: String,
    /** Every spelling this company is written under, for the count and the page it opens. */
    val aliases: List<String> = listOf(searchQuery),
)

// The last field is the company's canonical key (data/CompanyKey): the tile's number and the page
// behind it both read it, so they cannot disagree. "glaxo" became "gsk": the catalogue spells the
// company GSK, and a key the catalogue never uses would have counted nothing.
private val HOME_COMPANIES = listOf(
    HomeCompanyItem("EVA", "إيفا فارما", "EVA Pharma", Color(0xFF0EA5E9), "eva", listOf("eva")),
    HomeCompanyItem("AMN", "آمون", "Amoun", Color(0xFF10B981), "amoun", listOf("amoun")),
    HomeCompanyItem("PHC", "فاركو", "Pharco", Color(0xFF6366F1), "pharco", listOf("pharco")),
    HomeCompanyItem("MUP", "المهن الطبية", "MUP", Color(0xFFF59E0B), "mup", listOf("mup", "medical union pharmaceuticals")),
    HomeCompanyItem("SNF", "سانوفي", "Sanofi", Color(0xFF8B5CF6), "sanofi", listOf("sanofi")),
    // The catalogue writes this company both ways: GSK on most rows, GlaxoSmithKline on the rest.
    HomeCompanyItem("GSK", "جلاكسو", "GSK", Color(0xFFE11D48), "gsk", listOf("gsk", "glaxo")),
)

@Composable
internal fun HomeCompaniesSection(
    arabic: Boolean,
    tokens: DdTokens,
    onSelectCompany: (HomeCompanyItem) -> Unit,
    /** "View all" opens the companies list. It used to open the first company on the rail, so the
     *  one control that says "all" opened a single page (reported by the owner, 29 Dec 2026). */
    onSeeAllCompanies: () -> Unit = {},
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Every number on this rail is measured, once, off the main thread (his rule of 23 Dec 2026: no
    // screen shows a figure it did not read). -1 draws "no data", not a zero.
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var countsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        counts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.pharmadex.data.TherapeuticCounts.companyCounts(
                ctx, HOME_COMPANIES.map { it.aliases },
            )
        }
        countsLoaded = true
    }
    Column(Modifier.fillMaxWidth()) {
        HomeSectionHeaderRow(
            title = if (arabic) "شركات الأدوية" else "Pharma Companies",
            actionLabel = if (arabic) "عرض الكل" else "View All",
            arabic = arabic,
            tokens = tokens,
            onAction = onSeeAllCompanies,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HOME_COMPANIES.forEach { co ->
                val shape = RoundedCornerShape(18.dp)
                Column(
                    Modifier
                        .width(110.dp)
                        .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
                        .clip(shape)
                        .background(tokens.card)
                        .border(1.dp, tokens.cardBorder, shape)
                        .clickable { onSelectCompany(co) }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The company's own mark, monochrome, from the logos table in the medicine pack
                    // and from nowhere else. A company the pack has no logo for keeps the code chip,
                    // which is what this tile drew before (his instruction, 24 Dec 2026).
                    val logo by produceState<android.graphics.Bitmap?>(initialValue = null, co.searchQuery) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                com.younes.pharmadex.data.CompanyLogoStore.forManufacturer(
                                    ctx.applicationContext, co.en, monochrome = true,
                                )
                            }.getOrNull()
                        }
                    }
                    // His call, 24 Dec 2026: no frame or background behind the company mark, and
                    // the mark itself bigger so it reads on the tile.
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        val bmp = logo
                        if (bmp != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                    if (tokens.isDark) Color.White else Color(0xFF0F172A),
                                    androidx.compose.ui.graphics.BlendMode.SrcIn,
                                ),
                                modifier = Modifier.size(52.dp),
                            )
                        } else {
                            Text(
                                text = co.code,
                                style = ddSt(16f, FontWeight.Black, co.accent),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (arabic) co.ar else co.en,
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            !countsLoaded -> "…"
                            (counts[com.younes.pharmadex.data.CompanyKey.routeKey(co.aliases)] ?: -1) < 0 ->
                                if (arabic) "لا بيانات" else "No data"
                            else -> {
                                val n = counts[com.younes.pharmadex.data.CompanyKey.routeKey(co.aliases)] ?: 0
                                if (arabic) com.younes.pharmadex.isolateNumbers("$n صنف") else "$n products"
                            }
                        },
                        style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// 4. Egypt Drug Market Pulse (4 tabs + Unified Sheet rows)
// =================================================================================================

@Composable
internal fun HomeMarketPulseSection(
    arabic: Boolean,
    tokens: DdTokens,
    onSelectDrug: (String) -> Unit,
) {
    // Nothing is drawn until a real signal feeds it. What stood here was four lists typed into the
    // source - names, badges and prices that no record in the app supports - and the owner's rule
    // (through main, 24 Dec 2026) is that a market item exists only with its own source and date.
    // The full screen will read the price log on R2 and the pack's own additions; until then the
    // home section stays empty rather than plausible.
}

// =================================================================================================
// 5. Recently Viewed Horizontal Rail ("شوهد مؤخرًا")
// =================================================================================================

private data class RecentSampleCard(
    val ar: String,
    val en: String,
    val metaAr: String,
    val metaEn: String,
    val priceAr: String,
    val priceEn: String,
    val query: String,
)

@Composable
internal fun HomeRecentlyViewedRail(
    arabic: Boolean,
    tokens: DdTokens,
    recents: List<SearchHit>?,
    onOpenHit: (SearchHit) -> Unit,
    onPickQuery: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (arabic) "شوهد مؤخرًا" else "Recently Viewed",
                style = ddSt(15f, FontWeight.Black, tokens.textPrimary),
            )
            Text(
                text = if (arabic) "آخر الأصناف" else "Latest items",
                style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val realRecents = recents.orEmpty().take(8)
            if (realRecents.isNotEmpty()) {
                realRecents.forEach { hit ->
                    RecentDrugTile(
                        name = if (arabic) (hit.nameAr?.takeIf { it.isNotBlank() } ?: hit.name) else hit.name,
                        meta = hit.subtitle.ifBlank { if (arabic) "أقراص" else "Product" },
                        price = hit.status.takeIf { it.isNotBlank() } ?: (if (arabic) "عرض" else "Open"),
                        arabic = arabic,
                        tokens = tokens,
                        onClick = { onOpenHit(hit) },
                    )
                }
            }
            // No samples when the log is empty: the three cards that used to stand in for a real
            // history ("أوجمنتين 1 جم، بانادول إكسترا، كونجستال") were typed into the source and read
            // as the person's own history (owner through main, 24 Dec 2026). An empty log draws an
            // empty rail; the section hides when there is nothing to show.
        }
    }
}

@Composable
private fun RecentDrugTile(
    name: String,
    meta: String,
    price: String,
    arabic: Boolean,
    tokens: DdTokens,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .width(156.dp)
            .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .clipToBounds()
            .clickable(onClick = onClick),
    ) {
        PdIcon(
            PdIcons.Pill,
            null,
            Color(0xFF0EA5E9).copy(alpha = 0.09f),
            size = 44.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 6.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column {
                Text(
                    text = name,
                    style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.cardBorder))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = price,
                    style = ddSt(12.5f, FontWeight.Black, Color(0xFF0EA5E9)),
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(tokens.recessed),
                    contentAlignment = Alignment.Center,
                ) {
                    PdIcon(
                        if (arabic) PdIcons.ChevronLeft else PdIcons.ChevronRight,
                        null,
                        tokens.textSecondary,
                        size = 13.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeaderRow(
    title: String,
    actionLabel: String,
    arabic: Boolean,
    tokens: DdTokens,
    onAction: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = ddSt(15f, FontWeight.Black, tokens.textPrimary))
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(actionLabel, style = ddSt(12f, FontWeight.ExtraBold, Color(0xFF0EA5E9)))
            PdIcon(
                if (arabic) PdIcons.ChevronLeft else PdIcons.ChevronRight,
                null,
                Color(0xFF0EA5E9),
                size = 14.dp,
            )
        }
    }
}
