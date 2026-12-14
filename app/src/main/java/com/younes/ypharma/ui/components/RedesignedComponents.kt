package com.younes.ypharma.ui.components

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
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.ypCardBackground
import com.younes.ypharma.ui.theme.YpRadius
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpStroke
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.ar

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
            YpColor.Border.copy(alpha = 0.6f),
            YpColor.Surface.copy(alpha = 0.9f),
            YpColor.Border.copy(alpha = 0.6f)
        ),
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )
}

/**
 * Skeleton placeholder item for search results and drug cards
 */
@Composable
fun YpSearchItemSkeleton() {
    val brush = ShimmerBrush()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .padding(YpSpace.CardPadding)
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
                        .clip(RoundedCornerShape(YpRadius.Pill))
                        .background(brush)
                )
            }
            Spacer(Modifier.height(YpSpace.S8))
            Box(
                Modifier
                    .fillMaxWidth(0.85f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(Modifier.height(YpSpace.S6))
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
fun YpHonestStateCard(
    title: String,
    message: String,
    arabic: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector = YpIcons.WarningTriangle,
    isWarning: Boolean = false,
    /**
     * The circle above the title costs 60dp. A card that has to share the screen with the keyboard
     * can drop it so its action stays above the keyboard instead of under it (device frame
     * en-03-search-results, 14 Dec).
     */
    showIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    val cardShape = RoundedCornerShape(YpRadius.Card)
    Box(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .ypCardBackground(theme)
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, cardShape)
                else Modifier
            )
            .padding(YpSpace.CardPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = YpSpace.S12)
        ) {
            if (showIcon) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isWarning) YpColor.WarningTint else if (theme.isDark) theme.accent.copy(alpha = 0.15f) else theme.bgPage),
                    contentAlignment = Alignment.Center
                ) {
                    YpIcon(
                        icon = icon,
                        contentDescription = null,
                        tint = if (isWarning) YpColor.Warning else if (theme.isDark) theme.accent else theme.textMuted,
                        size = 24.dp
                    )
                }
                Spacer(Modifier.height(YpSpace.S12))
            } else {
                Spacer(Modifier.height(YpSpace.S2))
            }
            Text(
                text = title,
                style = if (arabic) YpType.BodyStrong16.ar().copy(fontWeight = FontWeight.Bold)
                else YpType.BodyStrong16.copy(fontWeight = FontWeight.Bold),
                color = theme.textMain,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(YpSpace.S6))
            Text(
                text = message,
                style = if (arabic) YpType.Body.ar().copy(color = theme.textMuted)
                else YpType.Body.copy(color = theme.textMuted),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(YpSpace.S16))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(YpRadius.Pill))
                        .background(YpColor.MintSurface)
                        .clickable(onClick = onAction)
                        .padding(horizontal = YpSpace.S20, vertical = YpSpace.S8)
                ) {
                    Text(
                        text = actionLabel,
                        style = if (arabic) YpType.BodyStrong.ar().copy(color = Color.White)
                        else YpType.BodyStrong.copy(color = Color.White)
                    )
                }
            }
        }
    }
}
