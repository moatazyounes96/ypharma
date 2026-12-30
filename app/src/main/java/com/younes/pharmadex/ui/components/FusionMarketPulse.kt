package com.younes.pharmadex.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.data.OfflineBundle
import com.younes.pharmadex.ui.theme.FusionColors
import com.younes.pharmadex.ui.theme.fusionColors
import kotlinx.coroutines.delay

/**
 * The market pulse card, in the form he asked for (30 Dec 2026): a LIVE card that shows the most
 * recent price updates and flips through them.
 *
 * The sheet draws a second line on this card - "most searched" - and we collect no search analytics,
 * so it is not drawn. Everything here comes from the pack's own dated prices
 * (product_pack_price.price_date), which is the half of the card the data can carry.
 *
 * Nothing is drawn when the pack is not open or carries no dated price: a card that says "no data"
 * where the sheet shows a product would be a worse lie than the card simply not being there.
 */
@Composable
internal fun FusionMarketPulseCard(
    updates: List<OfflineBundle.PriceUpdate>?,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (OfflineBundle.PriceUpdate) -> Unit = {},
    colors: FusionColors = fusionColors(),
) {
    if (updates.isNullOrEmpty()) return
    var index by remember(updates.size) { mutableIntStateOf(0) }
    // It flips on its own, so the card reads as live without anyone touching it.
    LaunchedEffect(updates.size) {
        while (updates.size > 1) {
            delay(4000)
            index = (index + 1) % updates.size
        }
    }
    val item = updates[index.coerceIn(0, updates.size - 1)]

    FusionCard(modifier, colors = colors, padding = 14.dp) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = if (arabic) "نبض السوق الدوائي" else "Market pulse",
                    color = colors.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
                Text(
                    text = if (arabic) "تحديثات الأسعار · مصر" else "Price updates · Egypt",
                    color = colors.ink3,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            FusionLiveBadge()
        }
        Spacer(Modifier.height(10.dp))
        AnimatedContent(
            targetState = item,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pulse-flip",
        ) { shown ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpen(shown) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (arabic) (shown.nameAr ?: shown.nameEn) else shown.nameEn,
                        color = colors.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (shown.date.isNotBlank()) {
                            (if (arabic) "سعر مُحدَّث · " else "Updated · ") + shown.date
                        } else {
                            if (arabic) "سعر مسجّل" else "Recorded price"
                        },
                        color = colors.ink3,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                FusionPrice(shown.priceEgp, colors = colors)
            }
        }
        if (updates.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                updates.indices.forEach { i ->
                    Box(
                        Modifier
                            .size(if (i == index) 14.dp else 5.dp, 5.dp)
                            .clip(CircleShape)
                            .background(if (i == index) colors.sky else colors.hairline)
                    )
                }
            }
        }
    }
}
