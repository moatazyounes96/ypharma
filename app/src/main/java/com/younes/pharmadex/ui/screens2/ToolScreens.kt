package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.Recents
import com.younes.pharmadex.SearchHit
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

/**
 * What this phone actually opened, newest first.
 *
 * The rail on the home page reads the same log; there used to be three sample cards standing in for an
 * empty history ("أوجمنتين 1 جم، بانادول إكسترا، كونجستال"), which read as the person's own history and
 * were typed into the source. Here an empty log says it is empty (owner through main, 24 Dec 2026).
 */
@Composable
internal fun RecentlyViewedScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit = {},
    onOpenHit: (SearchHit) -> Unit = {},
    onSelectTab: (String) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val hits = Recents.recents
    ToolPageFrame(
        arabic = arabic,
        tokens = tokens,
        title = if (arabic) "شوهد مؤخرًا" else "Recently viewed",
        subtitle = if (hits.isEmpty()) (if (arabic) "مفيش أصناف مفتوحة" else "Nothing opened yet")
        else if (arabic) "${hits.size} صنف" else "${hits.size} items",
        onBack = onBack,
        onSelectTab = onSelectTab,
    ) {
        if (hits.isEmpty()) {
            EmptyToolState(
                arabic = arabic,
                tokens = tokens,
                text = if (arabic) "لسه مفتحتش أي صنف على الجهاز. اللي تفتحه هيظهر هنا."
                else "You have not opened anything on this phone yet. What you open appears here.",
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(hits, key = { "${it.entityType}-${it.entityId}" }) { hit ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.card)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                            .clickable { onOpenHit(hit) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (arabic) (hit.nameAr?.takeIf { it.isNotBlank() } ?: hit.name) else hit.name,
                                style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (hit.subtitle.isNotBlank()) {
                                Text(
                                    hit.subtitle,
                                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The market screen: real signals only.
 *
 * Nothing is drawn from a list typed into the source. The two things that can honestly appear here are
 * a price change recorded in the price log and an item the pack has only just gained; until that feed
 * is wired the screen says exactly that, in the owner's words, instead of a plausible market (his
 * decision through main, 24 Dec 2026).
 */
@Composable
internal fun MarketPulseScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    ToolPageFrame(
        arabic = arabic,
        tokens = tokens,
        title = if (arabic) "نبض السوق الدوائي" else "Market pulse",
        subtitle = if (arabic) "مصر" else "Egypt",
        onBack = onBack,
        onSelectTab = onSelectTab,
    ) {
        EmptyToolState(
            arabic = arabic,
            tokens = tokens,
            text = if (arabic) "لا توجد بيانات سوق مسجلة.\nهنا هيظهر تغيّر السعر المسجّل في سجل الأسعار، والأصناف اللي دخلت الباكدج حديثًا — كل عنصر بمصدره وتاريخه."
            else "No recorded market data.\nPrice changes from the price log and newly added items will appear here, each with its source and date.",
        )
    }
}

/** The page chrome both of these screens share: the dark curved header and the dock. */
@Composable
internal fun ToolPageFrame(
    arabic: Boolean,
    tokens: DdTokens,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(tokens.canvas)) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF12151D), Color(0xFF111318))))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (arabic) "→" else "←", style = ddSt(16f, FontWeight.Bold, Color.White))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = ddSt(16f, FontWeight.ExtraBold, Color.White))
                        Text(subtitle, style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.66f)))
                    }
                }
            }
            Box(Modifier.weight(1f), content = content)
            PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        }
    }
}

/** One honest empty state: what is missing, never a zero drawn as a fact. */
@Composable
internal fun EmptyToolState(arabic: Boolean, tokens: DdTokens, text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary),
            modifier = Modifier.padding(28.dp),
        )
    }
}
