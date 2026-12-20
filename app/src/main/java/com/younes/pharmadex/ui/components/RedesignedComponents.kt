package com.younes.pharmadex.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.pdCardBackground
import com.younes.pharmadex.ui.theme.PdRadius
import com.younes.pharmadex.ui.theme.PdSpace
import com.younes.pharmadex.ui.theme.PdStroke
import com.younes.pharmadex.ui.theme.PdType
import com.younes.pharmadex.ui.theme.ar

/**
 * Shimmer effect for skeleton loading states
 */
@Composable
fun ShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_anim"
    )

    return Brush.linearGradient(
        colors = listOf(
            PdColor.Border.copy(alpha = 0.6f),
            PdColor.Surface.copy(alpha = 0.9f),
            PdColor.Border.copy(alpha = 0.6f)
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )
}

/**
 * Skeleton placeholder item for search results and drug cards
 */
@Composable
fun PdSearchItemSkeleton() {
    val brush = ShimmerBrush()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PdRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .padding(PdSpace.CardPadding)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .width(180.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Box(
                    Modifier
                        .width(60.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(PdRadius.Pill))
                        .background(brush)
                )
            }
            Spacer(Modifier.height(PdSpace.S8))
            Box(
                Modifier
                    .fillMaxWidth(0.85f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(Modifier.height(PdSpace.S6))
            Box(
                Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
        }
    }
}

/**
 * Honest State Card: used for empty search results, offline states, or features with no backend source
 */
@Composable
fun PdHonestStateCard(
    title: String,
    message: String,
    arabic: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector = PdIcons.WarningTriangle,
    isWarning: Boolean = false,
    /**
     * The circle above the title costs 60dp. A card that has to share the screen with the keyboard
     * can drop it so its action stays above the keyboard instead of under it (device frame
     * en-03-search-results, 14 Dec).
     */
    showIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
    val cardShape = RoundedCornerShape(PdRadius.Card)
    Box(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pdCardBackground(theme)
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, cardShape)
                else Modifier
            )
            .padding(PdSpace.CardPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = PdSpace.S12)
        ) {
            if (showIcon) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isWarning) PdColor.WarningTint else if (theme.isDark) theme.accent.copy(alpha = 0.15f) else theme.bgPage),
                    contentAlignment = Alignment.Center
                ) {
                    PdIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = if (isWarning) PdColor.Warning else if (theme.isDark) theme.accent else theme.textMuted,
                        size = 24.dp
                    )
                }
                Spacer(Modifier.height(PdSpace.S12))
            } else {
                Spacer(Modifier.height(PdSpace.S2))
            }
            Text(
                text = title,
                style = if (arabic) PdType.BodyStrong16.ar().copy(fontWeight = FontWeight.Bold)
                else PdType.BodyStrong16.copy(fontWeight = FontWeight.Bold),
                color = theme.textMain,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(PdSpace.S6))
            Text(
                text = message,
                style = if (arabic) PdType.Body.ar().copy(color = theme.textMuted)
                else PdType.Body.copy(color = theme.textMuted),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(PdSpace.S16))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(PdRadius.Pill))
                        .background(PdColor.MintSurface)
                        .clickable(onClick = onAction)
                        .padding(horizontal = PdSpace.S20, vertical = PdSpace.S8)
                ) {
                    Text(
                        text = actionLabel,
                        style = if (arabic) PdType.BodyStrong.ar().copy(color = Color.White)
                        else PdType.BodyStrong.copy(color = Color.White)
                    )
                }
            }
        }
    }
}
