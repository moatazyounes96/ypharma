package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.Recents
import kotlinx.coroutines.flow.first
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/**
 * Tools hub, redrawn to Moa's Tools Hub mockup (10 Dec 2026). The routes are unchanged: every card
 * opens the same screen the old list opened, and the bottom bar keeps its five tabs with Tools active.
 *
 * The mockup shows a count inside two of the chips ("2 اليوم" on reminders, "4 محفوظة" on saved).
 * This screen has no live reminder or saved counts in scope, so those two chips are left off rather
 * than filled with a number the app cannot back; the unread chip on notifications uses the same
 * NotifBadge count the tab badge uses. The header pill counts the six destinations this hub holds.
 */
private data class ToolCard(
    val key: String,
    val icon: ImageVector,
    val titleAr: String,
    val titleEn: String,
    val subAr: String,
    val subEn: String,
    val chipAr: String?,
    val chipEn: String?,
    val accent: Color,
    val tall: Boolean = true,
)

private fun toolCards(arabic: Boolean, unread: Int, savedCount: Int, dosesToday: Int): List<ToolCard> = listOf(
    ToolCard(
        "interactions", YpIcons.Interactions,
        "التداخلات الدوائية", "Drug interactions",
        "ما تسجله النشرات الرسمية", "What the official labels record",
        "أمان دوائي", "Safety check", Color(0xFFC81E42),
    ),
    ToolCard(
        "dose_calc", YpIcons.Calculator,
        "حساب الجرعة", "Dose calculator",
        "احسب الجرعة بدقة", "Work the dose out precisely",
        "بالوزن أو السن", "By weight or age", Color(0xFF1F9A66),
    ),
    ToolCard(
        "alternatives", YpIcons.SwapArrows,
        "المشابهات", "Similar medicines",
        "نفس المادة الفعالة من شركات أخرى", "Same active ingredient, other companies",
        "نفس المادة الفعالة", "Same active ingredient", Color(0xFF0284C7),
    ),
    ToolCard(
        "reminders", YpIcons.DoseClock,
        "التذكيرات", "Reminders",
        "جرعاتك اليومية", "Your daily doses",
        if (dosesToday > 0) (if (arabic) ArNum.digits("$dosesToday", true) + " اليوم" else "$dosesToday today") else null,
        if (dosesToday > 0) (if (arabic) ArNum.digits("$dosesToday", true) + " اليوم" else "$dosesToday today") else null,
        Color(0xFF4F46E5),
    ),
    ToolCard(
        "saved", YpIcons.Bookmark,
        "المحفوظات", "Saved",
        "الأدوية التي حفظتها", "Medicines you saved",
        if (savedCount > 0) (if (arabic) ArNum.digits("$savedCount", true) + " محفوظة" else "$savedCount saved") else null,
        if (savedCount > 0) (if (arabic) ArNum.digits("$savedCount", true) + " محفوظة" else "$savedCount saved") else null,
        Color(0xFFE11D48), tall = false,
    ),
    ToolCard(
        "notifications", YpIcons.Bell,
        "الإشعارات", "Notifications",
        "تحديثات وإشعارات", "Alerts and updates",
        if (unread > 0) (if (arabic) ArNum.digits("$unread", arabic) + " جديدة" else "$unread new") else null,
        if (unread > 0) (if (arabic) ArNum.digits("$unread", arabic) + " جديدة" else "$unread new") else null,
        Color(0xFFD97706), tall = false,
    ),
)

@Composable
fun ToolsHubScreen(
    arabic: Boolean,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {}
) {
    // The two count chips read the app's own stores, never a number made up here: the saved list the
    // saved screen draws, and today's doses from the reminders database the reminders screen reads.
    // A store that answers nothing leaves its chip off.
    val savedCount = Recents.saved.size
    val dosesToday = rememberDosesToday()
    val cards = toolCards(arabic, NotifBadge.count, savedCount, dosesToday)
    Scaffold(containerColor = YpColor.Bg,
        bottomBar = {
            YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            // Curved top header: the mockup's own dark surface, rounded under the title block.
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Color(0xFF141926))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    if (arabic) "أدوات" else "Tools",
                    style = if (arabic) YpType.BodyStrong.ar().copy(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    else YpType.BodyStrong.copy(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (arabic) "كل ما تحتاجه في الاستخدام اليومي، في مكان واحد"
                        else "Everything you use day to day, in one place",
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = Color(0xFFC9D2DE))
                        else YpType.Body.copy(fontSize = 12.sp, color = Color(0xFFC9D2DE),
                            letterSpacing = 0.3.sp),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (arabic) ArNum.digits("${cards.size}", true) + " أدوات" else "${cards.size} tools",
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE7ECF3))
                        else YpType.Body.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE7ECF3)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x1AFFFFFF))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            SectionLabel(if (arabic) "الأدوات السريرية" else "Clinical tools", arabic)
            Spacer(Modifier.height(8.dp))
            Grid(cards.take(4), arabic, onOpen)
            Spacer(Modifier.height(18.dp))
            SectionLabel(if (arabic) "أدواتك والمتابعة" else "Yours and following up", arabic)
            Spacer(Modifier.height(8.dp))
            Grid(cards.drop(4), arabic, onOpen)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Today's scheduled doses, from the same reminders database the reminders screen reads. 0 when unknown. */
@Composable
private fun rememberDosesToday(): Int {
    val context = androidx.compose.ui.platform.LocalContext.current
    val count by androidx.compose.runtime.produceState(0) {
        val n = runCatching {
            val repo = com.younes.ypharma.reminders.data.RemindersRepository.getInstance(context)
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L
            repo.getEventsBetween(start, end).first().size
        }.getOrDefault(0)
        value = n
    }
    return count
}

@Composable
private fun SectionLabel(text: String, arabic: Boolean) {
    Text(
        text,
        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.TextMuted)
        else YpType.Body.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.TextMuted),
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

/** Two per row, the mockup's 2x2 grid, with the last row holding the two shorter cards. */
@Composable
private fun Grid(cards: List<ToolCard>, arabic: Boolean, onOpen: (String) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { card ->
                    ToolTile(card, arabic, Modifier.weight(1f)) { onOpen(card.key) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolTile(card: ToolCard, arabic: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = if (card.tall) 116.dp else 112.dp)
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(YpColor.Surface)
            .border(1.dp, YpColor.Border, RoundedCornerShape(YpRadius.Card))
            .clickable(onClick = onClick)
    ) {
        // Watermark: the card's own glyph, large, tilted and faint behind the text, as the mockup draws it.
        YpIcon(
            card.icon, contentDescription = null, tint = card.accent.copy(alpha = 0.10f), size = 74.dp,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 14.dp, y = 16.dp).rotate(-12f)
        )
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            card.chipAr?.let { chip ->
                Text(
                    if (arabic) chip else card.chipEn.orEmpty(),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = card.accent)
                    else YpType.Body.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = card.accent),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(card.accent.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            } ?: Spacer(Modifier.height(18.dp))
            Column {
                Text(
                    if (arabic) card.titleAr else card.titleEn,
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.Text)
                    else YpType.Body.copy(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = YpColor.Text),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) card.subAr else card.subEn,
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
