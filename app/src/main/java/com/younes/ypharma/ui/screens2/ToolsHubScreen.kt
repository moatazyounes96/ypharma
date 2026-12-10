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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/**
 * Tools hub (Moa, 09:03:11 EET): the fourth bottom-bar tab becomes a hub so the screens that were
 * buried behind other entry points are one tap away. The notifications list, the interactions
 * screen, the dose calculator, alternatives, reminders and saved medicines are all still the same
 * screens they were; this only changes where they are reached from, and nothing that was reachable
 * becomes unreachable.
 *
 * The tab keeps its five-item bar and its position, the Arabic label is "أدوات" and the English one
 * "Tools" (never an English word inside the Arabic build), and the unread badge stays on this tab
 * with the same count it had on the notifications tab.
 *
 * Availability and "remind me" are tiles inside a medicine's own page, so they cannot stand alone
 * here; they stay where they are.
 */
private data class HubRow(
    val icon: ImageVector,
    val title: String,
    val sub: String,
    val dest: String,
    val showBadge: Boolean = false
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ToolsHubScreen(
    arabic: Boolean,
    onSelectTab: (String) -> Unit = {},
    onOpen: (String) -> Unit = {}
) {
    val rows = listOf(
        HubRow(YpIcons.Bell,
            if (arabic) "الإشعارات" else "Notifications",
            if (arabic) "تحديثات وإشعارات" else "Alerts and updates",
            "notifications", showBadge = true),
        HubRow(YpIcons.Interactions,
            if (arabic) "التداخلات الدوائية" else "Drug interactions",
            if (arabic) "ما تسجله النشرات الرسمية" else "What the official labels record",
            "interactions"),
        HubRow(YpIcons.Calculator,
            if (arabic) "حساب الجرعة" else "Dose calculator",
            if (arabic) "احسب الجرعة من الوزن" else "Work out a dose from the weight",
            "dose_calc"),
        HubRow(YpIcons.SwapArrows,
            if (arabic) "البدائل" else "Alternatives",
            if (arabic) "نفس المادة الفعالة من شركات أخرى" else "Same active ingredient, other brands",
            "alternatives"),
        HubRow(YpIcons.DoseClock,
            if (arabic) "التذكيرات" else "Reminders",
            if (arabic) "جرعاتك اليومية" else "Your daily doses",
            "reminders"),
        HubRow(YpIcons.Bookmark,
            if (arabic) "المحفوظات" else "Saved",
            if (arabic) "الأدوية التي حفظتها" else "Medicines you saved",
            "saved")
    )
    Scaffold(containerColor = Color.Transparent,
        bottomBar = {
            YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(if (arabic) "أدوات" else "Tools",
                        fontWeight = FontWeight.Bold, color = YpColor.Navy)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                if (arabic) "كل ما تحتاجه في الاستخدام اليومي، في مكان واحد"
                else "Everything you use day to day, in one place",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(YpRadius.Card))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, YpColor.Border, RoundedCornerShape(YpRadius.Card))
            ) {
                rows.forEachIndexed { i, row ->
                    if (i > 0) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(YpColor.Border))
                    }
                    HubRowItem(row, arabic) { onOpen(row.dest) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HubRowItem(row: HubRow, arabic: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            YpIcon(row.icon, contentDescription = null, tint = YpColor.MintDark, size = 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                row.title,
                style = if (arabic) YpType.Body.ar().copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = YpColor.Text)
                else YpType.Body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = YpColor.Text)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                row.sub,
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted)
            )
        }
        if (row.showBadge && NotifBadge.count > 0) {
            Box(
                Modifier.defaultMinSize(minWidth = 18.dp).height(18.dp)
                    .clip(RoundedCornerShape(9.dp)).background(Color(0xFFD81B60))
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (NotifBadge.count > 99) "99+" else NotifBadge.count.toString(),
                    style = YpType.NavLabel.copy(color = Color.White)
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        YpIcon(
            if (arabic) YpIcons.ChevronLeft else YpIcons.ChevronRight,
            contentDescription = null, tint = YpColor.TextMuted, size = 18.dp
        )
    }
}
