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
 * Structured, professional search result card
 */
@Composable
fun YpSearchResultCard(
    tradeNameEn: String,
    category: String,
    subtitle: String?,
    sEn: String?,
    sAr: String?,
    price: String?,
    arabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current

    // All seven departments take their badge tint from the palette the search cards already use, so a
    // supplement or a device is not the only card with a grey badge. Colours only: the words come from
    // CategoryLabels.
    val catBadgeColor = when (category.lowercase().removeSuffix("s")) {
        "drug" -> (if (theme.isDark) Color(0xFF1E3A2F) else YpColor.MintTint) to theme.accent
        "cosmetic" -> (if (theme.isDark) Color(0xFF3B1D28) else Color(0xFFFCE4EC)) to Color(0xFFF06292)
        "biocide" -> (if (theme.isDark) Color(0xFF1B3820) else Color(0xFFE8F5E9)) to Color(0xFF4CAF50)
        "biological" -> (if (theme.isDark) Color(0xFF261D3B) else Color(0xFFEDE7F6)) to
            (if (theme.isDark) Color(0xFFB39DDB) else Color(0xFF9575CD))
        "supplement" -> (if (theme.isDark) Color(0xFF3A2A10) else Color(0xFFFFF1BF)) to
            (if (theme.isDark) Color(0xFFD9A521) else Color(0xFFA16207))
        "herbal" -> (if (theme.isDark) Color(0xFF26300F) else Color(0xFFEAF3CC)) to
            (if (theme.isDark) Color(0xFFA8C93A) else Color(0xFF5F7A00))
        "device" -> (if (theme.isDark) Color(0xFF16243D) else Color(0xFFDFEBFD)) to
            (if (theme.isDark) Color(0xFF7EA6F5) else Color(0xFF2F6FEB))
        else -> theme.bgPage to theme.textMuted
    }

    // The card's own name for the department, from the one table (short form, it is a badge).
    val catNameAr = com.younes.ypharma.CategoryLabels.categoryShortAr(category)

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
            .clickable(onClick = onClick)
            .padding(horizontal = YpSpace.S16, vertical = YpSpace.S14)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tradeNameEn,
                    style = YpType.DrugName.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    color = theme.textMain,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(YpSpace.S8))
                // Category badge
                Box(
                    Modifier
                        .clip(RoundedCornerShape(YpRadius.Pill))
                        .background(catBadgeColor.first)
                        .padding(horizontal = YpSpace.S8, vertical = 2.dp)
                ) {
                    Text(
                        text = if (arabic) catNameAr
                        else com.younes.ypharma.CategoryLabels.categoryShortEn(category).ifEmpty { category }.uppercase(),
                        style = if (arabic) YpType.Caption.ar().copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        else YpType.Caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = catBadgeColor.second
                    )
                }
            }

            // Subtitle or dosage form info
            val formInfo = subtitle?.replace("\n", " ")?.trim()
            if (!formInfo.isNullOrBlank()) {
                Spacer(Modifier.height(YpSpace.S4))
                Text(
                    text = formInfo,
                    style = YpType.Body.copy(color = theme.textMuted, fontSize = 13.sp),
                    maxLines = 2
                )
            }

            // Arabic snippet if present
            val arSummary = sAr?.lineSequence()?.filter { it.isNotBlank() }?.take(2)?.joinToString(" • ")
            if (!arSummary.isNullOrBlank()) {
                Spacer(Modifier.height(YpSpace.S4))
                Text(
                    text = arSummary,
                    style = YpType.Body.ar().copy(color = theme.textMain, fontSize = 13.sp),
                    maxLines = 2
                )
            }

            // Official registered pack / price notice if populated
            if (!price.isNullOrBlank()) {
                Spacer(Modifier.height(YpSpace.S8))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(theme.bgPage)
                        .padding(horizontal = YpSpace.S8, vertical = 4.dp)
                ) {
                    Text(
                        text = if (arabic) "العبوة والسعر الرسمي:" else "Pack / Price:",
                        style = if (arabic) YpType.Caption.ar().copy(fontWeight = FontWeight.Bold)
                        else YpType.Caption.copy(fontWeight = FontWeight.Bold),
                        color = theme.textMain
                    )
                    Spacer(Modifier.width(YpSpace.S6))
                    Text(
                        text = price.lineSequence().firstOrNull()?.trim() ?: price,
                        style = YpType.Caption.copy(color = theme.textMuted),
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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

/**
 * Category Card for the Home Screen
 */
@Composable
fun YpCategoryGridCard(
    category: com.younes.ypharma.data.CategoryInfo,
    arabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    val icon = when (category.id) {
        "drugs" -> YpIcons.HumanMedicines
        "cosmetics" -> YpIcons.Cosmetics
        "biocides", "pesticides" -> YpIcons.Pesticides
        "disinfectants" -> YpIcons.Disinfectant
        "biological" -> YpIcons.Biological
        "supplements", "supplement" -> YpIcons.Sachet
        "herbal" -> YpIcons.Drops
        "devices", "device" -> YpIcons.Thermometer
        else -> YpIcons.HumanMedicines
    }
    val cardShape = RoundedCornerShape(YpRadius.Card)

    Box(
        modifier
            .clip(cardShape)
            .ypCardBackground(theme)
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, cardShape)
                else Modifier
            )
            .clickable(onClick = onClick)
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
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (theme.isDark) Color(0xFF1E3A2F) else YpColor.MintTint),
                    contentAlignment = Alignment.Center
                ) {
                    YpIcon(icon, contentDescription = null, tint = theme.accent, size = 20.dp)
                }
                if (category.count > 0) Box(
                    Modifier
                        .clip(RoundedCornerShape(YpRadius.Pill))
                        .background(theme.bgPage)
                        .padding(horizontal = YpSpace.S8, vertical = 2.dp)
                ) {
                    val grouped = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(category.count)
                    val countStr = if (arabic && com.younes.ypharma.AppSettings.arabicIndicNumerals) {
                        com.younes.ypharma.I18n.formatNumerals(grouped, true).replace(',', '\u066C')
                    } else {
                        grouped
                    }
                    Text(
                        text = countStr,
                        style = YpType.Caption.copy(fontWeight = FontWeight.Bold, color = theme.textMain),
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(YpSpace.S12))
            Text(
                text = if (arabic) category.nameAr else category.nameEn,
                style = if (arabic) YpType.BodyStrong.ar().copy(fontWeight = FontWeight.Bold)
                else YpType.BodyStrong.copy(fontWeight = FontWeight.Bold),
                color = theme.textMain,
                minLines = 2, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (!arabic) {
                Spacer(Modifier.height(YpSpace.S2))
                Text(
                    text = category.nameAr,
                    style = YpType.Caption.ar().copy(color = theme.textMuted),
                    maxLines = 1
                )
            }
        }
    }
}
