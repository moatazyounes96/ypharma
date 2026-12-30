package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.R
import com.younes.pharmadex.Recents
import com.younes.pharmadex.ui.components.NotifBadge
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdNavItems
import com.younes.pharmadex.ui.components.PdTestStatusBarInset
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.flow.first
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

/**
 * Tools hub, rebuilt to the mockup Moa sent on 11 Dec 2026.
 *
 * Six destinations in two balanced grids, 2x2 then 2x1, so no row is left with an orphan gap. Each
 * card carries a short two-word badge and the tool's own glyph as a large faint watermark tilted 12
 * degrees behind the text; the counts the app really holds (today's doses, saved medicines, unread
 * alerts) sit beside the badge as a small number, never as the badge itself (Moa, 11 Dec, 10:03).
 *
 * Routes are unchanged: every card opens exactly what the old list opened, and the bottom bar keeps
 * its five tabs with Tools active.
 */
internal data class ToolCard(
    val key: String,
    /** The owner's own artwork for this tool (24 Dec 2026), a PNG in drawable-nodpi. */
    val iconRes: Int,
    val titleAr: String,
    val titleEn: String,
    val subAr: String,
    val subEn: String,
    val badgeAr: String,
    val badgeEn: String,
    val accent: Color,
    /** The same accent lifted for the two dark themes, where the base tone is unreadable on the card. */
    val accentDark: Color,
    val badgeAlpha: Float = 0.12f,
    /**
     * The live count beside the badge, with the short unit that makes the number mean something.
     * Null means the store never answered: no chip, exactly as for a real zero, but a zero is a
     * claim this card is not entitled to make when the read failed.
     */
    val count: Int? = null,
    val countUnitAr: String = "",
    val countUnitEn: String = "",
    val countDot: Boolean = false,
)

internal fun toolCards(
    arabic: Boolean,
    dosesToday: Int?,
    savedCount: Int?,
    newAlerts: Int?,
    companiesCount: Int? = null,
    formsCount: Int? = null,
    groupsCount: Int? = null,
    recentsCount: Int? = null,
) = listOf(
    // Group 1: the clinical tools, exactly the owner's mockup (24 Dec 2026).
    ToolCard("interactions", R.drawable.ic_tool_interactions,
        "التداخلات الدوائية", "Drug interactions",
        "فحص تعارض الأدوية والنشرات", "Checks drug and label conflicts",
        "أمان دوائي", "Safety check", Color(0xFFE11D48), Color(0xFFFB7185)),
    ToolCard("dose_calc", R.drawable.ic_tool_dose_calc,
        "حاسبة الجرعات", "Dose calculator",
        "احسب الجرعة بدقة وسرعة", "Work the dose out precisely",
        "بالوزن والعمر", "By weight and age", Color(0xFF23B3BE), Color(0xFF15A1F8)),
    ToolCard("prescription", R.drawable.ic_tool_rx_calc,
        "حساب روشتة", "Prescription total",
        "تجميع السعر ومثيل أرخص", "Adds up the price and finds a cheaper match",
        "توفير وسعر", "Cost & saving", Color(0xFF0EA5E9), Color(0xFF38BDF8)),
    ToolCard("lasa", R.drawable.ic_tool_lasa_alert,
        "تنبيه التشابه", "Look-alike names",
        "أدوية متشابهة الأسماء والعبوات", "Medicines with similar names and packs",
        "أسماء متشابهة", "Similar names", Color(0xFFF97316), Color(0xFFFDBA74)),
    ToolCard("alternatives", R.drawable.ic_tool_alternatives,
        "المثائل والبدائل", "Equivalents & alternatives",
        "مقارنة المثائل بنفس المادة الفعالة أو البدائل العلاجية", "Same active substance, or the same therapeutic group",
        "نفس المادة / المجموعة", "Same substance / group", Color(0xFF6366F1), Color(0xFFA5B4FC)),
    // Group 2: the app's sections and guides.
    ToolCard("safety", R.drawable.ic_sec_patient_safety,
        "أمان المريض", "Patient safety",
        "الحمل، الرضاعة، الأطفال، الكلى والكبد، كبار السن", "Pregnancy, breast-feeding, children, kidney and liver, the elderly",
        "مرجع سريع", "Quick reference", Color(0xFFE11D48), Color(0xFFFB7185)),
    ToolCard("therapeutic", R.drawable.ic_sec_therapeutic,
        "التصنيفات العلاجية", "Therapeutic classes",
        "مضادات حيوية، مسكنات، قلب وضغط والمزيد", "Antibiotics, analgesics, heart and blood pressure, and more",
        "9 مجموعات", "9 groups", Color(0xFF0EA5E9), Color(0xFF38BDF8),
        count = groupsCount, countUnitAr = "مجموعة", countUnitEn = "groups"),
    ToolCard("companies", R.drawable.ic_sec_companies,
        "شركات الأدوية", "Pharma companies",
        "إيفا فارما، آمون، فاركو، المهن الطبية", "EVA Pharma, Amoun, Pharco, Medical Professions",
        "شركات", "Companies", Color(0xFF14B8A6), Color(0xFF5EEAD4),
        count = companiesCount, countUnitAr = "شركة", countUnitEn = "companies"),
    ToolCard("forms", R.drawable.ic_sec_dosage_forms,
        "الأشكال الصيدلانية", "Dosage forms",
        "أقراص، كبسولات، شراب، أمبولات، كريمات", "Tablets, capsules, syrup, ampoules, creams",
        "أشكال", "Forms", Color(0xFF8B5CF6), Color(0xFFC4B5FD),
        count = formsCount, countUnitAr = "شكل", countUnitEn = "forms"),
    ToolCard("market", R.drawable.ic_sec_market_pulse,
        "نبض السوق الدوائي", "Market pulse",
        "تغيّر الأسعار، النواقص، أصناف جديدة وسحب", "Price changes, shortages, new items and recalls",
        "مصر • مباشر", "Egypt • live", Color(0xFF10B981), Color(0xFF6EE7B7)),
    ToolCard("recent", R.drawable.ic_sec_recent,
        "شوهد مؤخرًا", "Recently viewed",
        "آخر الأصناف التي فتحتها", "The items you opened last",
        "آخر الأصناف", "Latest items", Color(0xFF64748B), Color(0xFF94A3B8),
        count = recentsCount, countUnitAr = "صنف", countUnitEn = "items"),
    // Group 3: the person's own tools.
    ToolCard("storage", R.drawable.ic_tool_storage,
        "التخزين", "Storage",
        "درجات الحرارة وسلسلة التبريد", "Temperature and the cold chain",
        "شروط الحفظ", "Storage conditions", Color(0xFF14B8A6), Color(0xFF5EEAD4)),
    ToolCard("notifications", R.drawable.ic_tool_notifications,
        "الإشعارات", "Notifications",
        "تحديثات الأسعار والتنبيهات", "Price updates and alerts",
        "تنبيهات", "Alerts", Color(0xFFF59E0B), Color(0xFFFBBF24), badgeAlpha = 0.15f,
        count = newAlerts, countUnitAr = "جديدة", countUnitEn = "new", countDot = true),
    ToolCard("reminders", R.drawable.ic_tool_reminders,
        "التذكيرات", "Reminders",
        "مواعيد وجرعاتك اليومية", "Your daily times and doses",
        "مواعيد", "Doses", Color(0xFF6366F1), Color(0xFFA5B4FC),
        count = dosesToday, countUnitAr = "اليوم", countUnitEn = "today"),
    ToolCard("saved", R.drawable.ic_tool_saved,
        "المحفوظات", "Saved",
        "الأدوية والمواد التي حفظتها", "Medicines and items you saved",
        "محفوظ", "Saved", Color(0xFFE11D48), Color(0xFFFB7185),
        count = savedCount, countUnitAr = "محفوظ", countUnitEn = "saved"),
)

/** The mockup's three groups, in its order and with its own names. */
private fun toolGroups(cards: List<ToolCard>, arabic: Boolean): List<Pair<String, List<ToolCard>>> = listOf(
    (if (arabic) "الأدوات السريرية والأساسية" else "Clinical and core tools") to cards.take(5),
    (if (arabic) "أقسام التطبيق والدليل" else "App sections and guides") to cards.drop(5).take(6),
    (if (arabic) "أدواتك والمتابعة" else "Your tools and follow-up") to cards.drop(11),
)

@Composable
fun ToolsHubScreen(
    arabic: Boolean,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {}
) {
    val tokens = rememberFourThemeTokens()
    // The counts are the app's own stores, never numbers made up here: the saved list the saved
    // screen draws, today's doses from the reminders database, and the unread count the tab badge
    // already uses. A store that answers nothing leaves its number off.
    // A saved list that failed to load is not "nothing saved": it is unknown, and the card draws no number.
    val savedCount = if (Recents.savedKnown) Recents.saved.size else null
    val dosesToday = rememberDosesToday()
    // The section numbers are measured, not typed: the companies the pack lists, the dosage-form
    // categories it groups into, the classes the directory holds and the items this phone opened.
    // A read that has not answered yet leaves its number off the card instead of drawing a zero.
    val ctx = LocalContext.current
    var counts by remember { mutableStateOf<List<Int?>?>(null) }
    LaunchedEffect(Unit) {
        counts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            listOf(
                com.younes.pharmadex.data.CompanyDirectory.rows(ctx.applicationContext).size.takeIf { it > 0 },
                com.younes.pharmadex.data.DosageFormDirectory.rows(ctx.applicationContext).size.takeIf { it > 0 },
                com.younes.pharmadex.ui.screens2.PHARMADEX_CLINICAL_GROUPS.sumOf { it.items.size }.takeIf { it > 0 },
                Recents.recents.size.takeIf { it > 0 },
            )
        }
    }
    ToolsHubContent(
        tokens = tokens,
        arabic = arabic,
        dosesToday = dosesToday,
        savedCount = savedCount,
        newAlerts = NotifBadge.count,
        companiesCount = counts?.getOrNull(0),
        formsCount = counts?.getOrNull(1),
        groupsCount = counts?.getOrNull(2),
        recentsCount = counts?.getOrNull(3),
        onSelectTab = onSelectTab,
        onOpen = onOpen,
    )
}

/** The screen itself, with every count handed in, so a frame can render it without the databases. */
@Composable
fun ToolsHubContent(
    tokens: FourTokens,
    arabic: Boolean,
    /** Today's scheduled doses, or null when the reminders database could not be read. */
    dosesToday: Int?,
    /** The saved list's size, or null when the stored list could not be read. */
    savedCount: Int?,
    /** Unread alerts, or null when the unread read never answered. */
    newAlerts: Int?,
    /** Companies the pack holds, or null when the pack is not on the phone. */
    companiesCount: Int? = null,
    /** Dosage forms the pack holds, or null. */
    formsCount: Int? = null,
    /** Therapeutic groups the directory lists, or null. */
    groupsCount: Int? = null,
    /** Items in the local recents log, or null when it could not be read. */
    recentsCount: Int? = null,
    modifier: Modifier = Modifier,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {},
) {
    val cards = toolCards(
        arabic, dosesToday, savedCount, newAlerts,
        companiesCount = companiesCount, formsCount = formsCount, groupsCount = groupsCount,
        recentsCount = recentsCount,
    )
    FourCanvas(tokens, modifier) {
        Column(Modifier.fillMaxSize()) {
            ToolsHeader(tokens, arabic, cards.size)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(16.dp))
                toolGroups(cards, arabic).forEachIndexed { i, (title, group) ->
                    if (i > 0) Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FourSectionLabel(title, tokens, arabic)
                        Text(
                            if (arabic) "${group.size} أدوات" else "${group.size} tools",
                            style = fourStyle(arabic, 10.5f, FontWeight.ExtraBold, tokens.textSecondary),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ToolGrid(group, tokens, arabic, onOpen)
                }
                Spacer(Modifier.height(16.dp))
            }
            FourBottomNav(tokens, arabic, "tools", onSelectTab, newAlerts)
        }
    }
}

/** The curved header: the page title and its line on one side, the tool count capsule on the other. */
@Composable
private fun ToolsHeader(tokens: FourTokens, arabic: Boolean, toolCount: Int) {
    FourHeader(tokens) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(PdTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                com.younes.pharmadex.ui.components.PdWordmark(
                    sizeSp = 24f,
                    onDark = true,
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (arabic) "أدوات" else "Tools",
                        style = fourStyle(arabic, 17f, FontWeight.ExtraBold, tokens.onHeader, lineHeight = 22f),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) "كل الأدوات والأقسام في مكان واحد"
                        else "Every tool and section in one place",
                        style = fourStyle(arabic, 11.5f, FontWeight.Medium, tokens.onHeaderMuted, lineHeight = 16f),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Color(0x1AFFFFFF))
                        .border(1.dp, Color(0x26FFFFFF), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (arabic) "$toolCount أداة وقسم" else "$toolCount tools & sections",
                        style = fourStyle(arabic, 11f, FontWeight.ExtraBold, Color.White, lineHeight = 14f),
                    )
                }
            }
        }
    }
}

/** Two cards per row, 12dp apart, the second grid shorter by 4dp as the spec draws it. */
@Composable
private fun ToolGrid(cards: List<ToolCard>, tokens: FourTokens, arabic: Boolean, onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        cards.chunked(2).forEach { pair ->
            // No IntrinsicSize.Min here: measuring the row that way let a tile resolve to a shorter
            // box than the card it drew, and the tap landed outside the clickable area - the second
            // grid's cards stopped answering while the first row worked (QA, 20 Dec 2026). Each tile
            // now carries its own minimum height, so the clickable always covers what is drawn.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { card ->
                    ToolTile(
                        card, tokens, arabic,
                        Modifier.weight(1f)
                    ) { onOpen(card.key) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolTile(
    card: ToolCard,
    tokens: FourTokens,
    arabic: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val accent = tokens.accent(card.accent, card.accentDark)
    SurfaceGlass(
        tokens,
        modifier = modifier
            .clickable(onClick = onClick)
            // One height for all six: Moa asked for equal cards on 11 Dec 10:13, after the
            // spec gave the second grid 112dp. The later instruction wins.
            .heightIn(min = 116.dp),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(card.accent.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .clickable(onClick = onClick)
        ) {
            // Semantic top-start accent bar matching Fusion Detail action cards
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 14.dp)
                    .width(3.5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(accent)
            )
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(card.iconRes),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(38.dp),
            )
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // One badge per card (his note, 25 Dec 2026): a card that carries a measured
                    // number shows the number and nothing else, so "9 groups" beside "48 groups"
                    // can never happen again. The fixed word badge is what a card with nothing to
                    // count falls back to.
                    val count = card.count
                    if (count != null && count > 0) {
                        CountChip(card, count, accent, tokens, arabic)
                    } else {
                        Box(
                            Modifier
                                .weight(1f, fill = false)
                                .clip(CircleShape)
                                .background(card.accent.copy(alpha = card.badgeAlpha))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (arabic) card.badgeAr else card.badgeEn,
                                style = fourStyle(arabic, 10f, FontWeight.ExtraBold, accent, lineHeight = 13f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Column {
                    Text(
                        if (arabic) card.titleAr else card.titleEn,
                        style = fourStyle(arabic, 14f, FontWeight.ExtraBold, tokens.textPrimary, lineHeight = 19f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) card.subAr else card.subEn,
                        style = fourStyle(arabic, 11f, FontWeight.Normal, tokens.textSecondary, lineHeight = 15f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The live count beside a badge: the number and its short unit in the card's own accent, at badge
 * size, so it reads as a quantity and never as the badge itself. The notifications count carries the
 * red dot the spec asks for.
 */
@Composable
private fun CountChip(card: ToolCard, count: Int, accent: Color, tokens: FourTokens, arabic: Boolean) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(card.accent.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (card.countDot) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFE11D48)))
        }
        Text(
            "$count ${if (arabic) card.countUnitAr else card.countUnitEn}",
            style = fourStyle(arabic, 10f, FontWeight.ExtraBold, accent, lineHeight = 13f),
            maxLines = 1,
        )
    }
}

/**
 * The five-tab bar, in the same four-theme language as the page above it: the active tab is marked
 * by a 3dp crimson indicator at the top of its cell, as the spec draws it. Same items, same order,
 * same ids as the rest of the app, so selecting a tab still goes through the same callback.
 */
@Composable
private fun FourBottomNav(
    tokens: FourTokens,
    arabic: Boolean,
    activeId: String,
    onSelect: (String) -> Unit,
    unread: Int?,
) {
    com.younes.pharmadex.ui.components.PdBottomNavOverlay(
        activeId = activeId,
        arabic = arabic,
        onSelect = onSelect,
        notifBadge = unread,
    )
}

/** Today's scheduled doses from the same reminders database the reminders screen reads; null when it cannot be read. */
@Composable
private fun rememberDosesToday(): Int? {
    val context = LocalContext.current
    val count by produceState<Int?>(null) {
        val n = runCatching {
            val repo = com.younes.pharmadex.reminders.data.RemindersRepository.getInstance(context)
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L
            repo.getEventsBetween(start, end).first().size
        }.getOrNull()
        value = n
    }
    return count
}
