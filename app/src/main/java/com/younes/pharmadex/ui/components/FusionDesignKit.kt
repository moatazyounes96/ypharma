package com.younes.pharmadex.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.R

/**
 * Shared visual tokens and reusable Compose components for the pharmadex Fusion Redesign:
 * - Obsidian Charcoal + Electric Sky -> Cyan -> Emerald Mint -> Lime brand palette
 * - 3D translucent crystal-glass anatomical organ icon mapping across all WHO ATC / clinical groups
 * - Zero-overlap semantic category cards and Home Hero ECG wave
 */
internal data class OrganVisual(
    @DrawableRes val drawableRes: Int,
    val accent: Color,
    val lightTintEnd: Color,
    val pillInkLight: Color,
)

internal fun organVisualForKey(
    key: String,
    labelAr: String = "",
    labelEn: String = "",
): OrganVisual {
    val hay = "${key.trim().lowercase()} ${labelEn.lowercase()} $labelAr"
    val code = key.trim().uppercase()

    return when {
        // Blood pressure / hypertension / vascular
        code.startsWith("C02") || code.startsWith("C03") || code.startsWith("C09") ||
            "ضغط" in hay || "hypertens" in hay || "vascular" in hay || "antihypertens" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_bp,
                accent = Color(0xFFF43F5E),
                lightTintEnd = Color(0xFFFFF1F2),
                pillInkLight = Color(0xFFBE123C),
            )

        // Heart & cardiovascular
        code.startsWith("C") || "قلب" in hay || "cardio" in hay || "heart" in hay || "lipid" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_cardio,
                accent = Color(0xFF6366F1),
                lightTintEnd = Color(0xFFEEF2FF),
                pillInkLight = Color(0xFF4338CA),
            )

        // Cold, flu, cough, upper respiratory
        code.startsWith("R01") || code.startsWith("R02") || code.startsWith("R05") ||
            "برد" in hay || "إنفلونزا" in hay || "انفلونزا" in hay || "كحة" in hay || "سعال" in hay || "cold" in hay || "cough" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_cold_flu,
                accent = Color(0xFF06B6D4),
                lightTintEnd = Color(0xFFECFEFF),
                pillInkLight = Color(0xFF0E7490),
            )

        // Lower respiratory / lungs / asthma
        code.startsWith("R") || "تنفس" in hay || "رئة" in hay || "ربو" in hay || "resp" in hay || "asthma" in hay || "lung" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_resp,
                accent = Color(0xFF0EA5E9),
                lightTintEnd = Color(0xFFEFF9FF),
                pillInkLight = Color(0xFF0369A1),
            )

        // Stomach, acidity, GI, digestive
        code.startsWith("A01") || code.startsWith("A02") || code.startsWith("A03") ||
            code.startsWith("A04") || code.startsWith("A05") || code.startsWith("A06") ||
            code.startsWith("A07") || code.startsWith("A09") ||
            "معدة" in hay || "حموضة" in hay || "هضم" in hay || "قولون" in hay || "gastro" in hay || "stomach" in hay || "acid" in hay || "digest" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_gastro,
                accent = Color(0xFFF59E0B),
                lightTintEnd = Color(0xFFFFFBEB),
                pillInkLight = Color(0xFFB45309),
            )

        // Brain, analgesics, nervous system, neuro, pain
        code.startsWith("N") || "مسكن" in hay || "أعصاب" in hay || "اعصاب" in hay || "دماغ" in hay || "مخ" in hay ||
            "صداع" in hay || "analges" in hay || "neuro" in hay || "nervous" in hay || "pain" in hay || "psych" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_brain,
                accent = Color(0xFF10B981),
                lightTintEnd = Color(0xFFECFDF5),
                pillInkLight = Color(0xFF047857),
            )

        // Antibiotics / anti-infectives / bacteria / antiparasitic
        code.startsWith("J") || code.startsWith("P") ||
            "مضاد" in hay || "بكتير" in hay || "عدوى" in hay || "حيوي" in hay || "antibiot" in hay || "antibact" in hay || "infect" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_bacteria,
                accent = Color(0xFF0EA5E9),
                lightTintEnd = Color(0xFFEFF9FF),
                pillInkLight = Color(0xFF0369A1),
            )

        // Immunity / immunomodulators / oncology
        code.startsWith("L") || "مناع" in hay || "immun" in hay || "oncol" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_immune,
                accent = Color(0xFF10B981),
                lightTintEnd = Color(0xFFECFDF5),
                pillInkLight = Color(0xFF047857),
            )

        // Dermatology / skin / topical
        code.startsWith("D") || "جلد" in hay || "بشرة" in hay || "شعر" in hay || "dermat" in hay || "skin" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_skin,
                accent = Color(0xFFF97316),
                lightTintEnd = Color(0xFFFFF7ED),
                pillInkLight = Color(0xFFC2410C),
            )

        // Musculoskeletal / bones / joints / orthopedics
        code.startsWith("M") || "عظام" in hay || "مفاصل" in hay || "عضلات" in hay || "musculo" in hay || "bone" in hay || "joint" in hay || "rheum" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_bone,
                accent = Color(0xFF14B8C4),
                lightTintEnd = Color(0xFFF0FDFA),
                pillInkLight = Color(0xFF0F766E),
            )

        // Eye / ear / sensory organs / ophthalmology
        code.startsWith("S") || "عين" in hay || "عيون" in hay || "رمد" in hay || "أذن" in hay || "ophthalm" in hay || "sensory" in hay || "eye" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_eye,
                accent = Color(0xFF0284C7),
                lightTintEnd = Color(0xFFF0F9FF),
                pillInkLight = Color(0xFF0369A1),
            )

        // Kidneys / urinary / renal / genito-urinary / blood
        code.startsWith("G") || code.startsWith("B") || "كلى" in hay || "مسالك" in hay || "بول" in hay || "دم" in hay ||
            "renal" in hay || "kidney" in hay || "urolog" in hay || "genito" in hay || "blood" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_kidney,
                accent = Color(0xFFEC4899),
                lightTintEnd = Color(0xFFFDF2F8),
                pillInkLight = Color(0xFFBE185D),
            )

        // Vitamins, hormones, pediatric, metabolism, care
        code.startsWith("A11") || code.startsWith("A12") || code.startsWith("H") || code.startsWith("A") ||
            "فيتامين" in hay || "عناية" in hay || "أطفال" in hay || "اطفال" in hay || "سكر" in hay || "هرمون" in hay ||
            "vitamin" in hay || "hormon" in hay || "pediat" in hay || "diabet" in hay || "care" in hay ->
            OrganVisual(
                drawableRes = R.drawable.ic_atc_vitamins,
                accent = Color(0xFF8B5CF6),
                lightTintEnd = Color(0xFFF5F3FF),
                pillInkLight = Color(0xFF6D28D9),
            )

        // Default fallback: cellular vitality
        else -> OrganVisual(
            drawableRes = R.drawable.ic_atc_vitamins,
            accent = Color(0xFF0EA5E9),
            lightTintEnd = Color(0xFFEFF9FF),
            pillInkLight = Color(0xFF0369A1),
        )
    }
}

/** Crisp emerald-mint ECG waveform drawn on the Home Hero beside the compact filter pills. */
@Composable
internal fun FusionHeroEcgWave(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF34D399),
) {
    Canvas(modifier = modifier.height(22.dp)) {
        val w = size.width
        val h = size.height
        val mid = h * 0.56f
        val path = Path().apply {
            moveTo(0f, mid)
            lineTo(w * 0.22f, mid)
            lineTo(w * 0.29f, h * 0.36f)
            lineTo(w * 0.35f, h * 0.72f)
            lineTo(w * 0.43f, h * 0.14f)
            lineTo(w * 0.51f, h * 0.88f)
            lineTo(w * 0.58f, mid)
            lineTo(w * 0.72f, mid)
            lineTo(w * 0.78f, h * 0.30f)
            lineTo(w * 0.84f, mid)
            lineTo(w, mid)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.24f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Redesigned zero-overlap therapeutic category card with:
 * - Uniform 102dp height
 * - Subtle semantic gradient surface + top-start 3.5dp accent indicator
 * - Bold Arabic/English title at top and semantic count pill at bottom-start
 * - Tilted 3D crystal-glass anatomical organ icon anchored cleanly in the bottom-end corner
 */
@Composable
internal fun FusionOrganCategoryCard(
    title: String,
    countText: String,
    organ: OrganVisual,
    isDark: Boolean,
    textPrimary: Color,
    cardShadow: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            listOf(Color(0xFF1C212C), Color(0xFF13171F))
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White, organ.lightTintEnd)
        )
    }
    val borderColor = organ.accent.copy(alpha = if (isDark) 0.28f else 0.24f)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.08f) else organ.accent.copy(alpha = 0.12f)
    val pillInk = if (isDark) Color(0xFFE2E8F0) else organ.pillInkLight

    Box(
        modifier = modifier
            .heightIn(min = 102.dp)
            .then(if (cardShadow > 0.dp && !isDark) Modifier.shadow(cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(bgBrush)
            .border(1.25.dp, borderColor, shape)
            .clipToBounds()
            .clickable(onClick = onClick),
    ) {
        // Subtle vertical accent bar at top-start
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(top = 12.dp)
                .width(3.5.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(topEnd = 99.dp, bottomEnd = 99.dp))
                .background(organ.accent)
        )
        // Floating 3D crystal-glass anatomical organ icon at bottom-end (never overlaps title or count pill)
        Image(
            painter = painterResource(organ.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp)
                .size(58.dp)
                .graphicsLayer {
                    rotationZ = -8f
                    alpha = if (isDark) 0.78f else 0.88f
                },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 12.dp, top = 12.dp, bottom = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = countText,
                    color = pillInk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


/**
 * Icon-only Obsidian filter button (replaces the text label "فلتر" / "Filters").
 * Shows a crisp sliders icon and a compact electric-sky numeric badge only when activeCount > 0.
 */
@Composable
fun FusionFilterIconButton(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = activeCount > 0
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                if (active) Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF0EA5E9)))
                else Brush.horizontalGradient(listOf(Color(0xFF111318), Color(0xFF1C2029)))
            )
            .border(
                1.dp,
                if (active) Color(0xFF38BDF8).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            val ink = Color.White
            // Top slider line + knob
            drawLine(ink, Offset(w * 0.12f, h * 0.30f), Offset(w * 0.88f, h * 0.30f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawCircle(Color(0xFF111318), radius = 2.6.dp.toPx(), center = Offset(w * 0.36f, h * 0.30f))
            drawCircle(ink, radius = 2.2.dp.toPx(), center = Offset(w * 0.36f, h * 0.30f), style = stroke)
            // Bottom slider line + knob
            drawLine(ink, Offset(w * 0.12f, h * 0.70f), Offset(w * 0.88f, h * 0.70f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawCircle(Color(0xFF111318), radius = 2.6.dp.toPx(), center = Offset(w * 0.66f, h * 0.70f))
            drawCircle(ink, radius = 2.2.dp.toPx(), center = Offset(w * 0.66f, h * 0.70f), style = stroke)
        }
        if (active) {
            Box(
                modifier = Modifier
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Compact "المتاح فقط" / "Available" pill placed on the exact same row as the ECG wave and "كل الأقسام ▾".
 */
@Composable
fun FusionAvailableOnlyPill(
    selected: Boolean,
    arabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The hero's own wording ("المنتج فقط" / "Product only"). Null keeps "المتاح فقط". */
    label: String? = null,) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
                else Brush.horizontalGradient(listOf(Color(0xFF1E232D), Color(0xFF262C38)))
            )
            .border(
                1.dp,
                if (selected) Color(0xFF6EE7B7).copy(alpha = 0.60f) else Color.White.copy(alpha = 0.16f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (selected) Color.White else Color(0xFF34D399)),
        )
        Text(
            text = label ?: if (arabic) "المتاح فقط" else "Available",
            color = if (selected) Color.White else Color(0xFFE2E8F0),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * Reusable Obsidian Charcoal initial-search hero banner for Clinical Tool screens
 * (Interactions, Alternatives, Dose Calculator, Look-Alike LASA).
 * Zero emojis — uses crisp accent stripes, optional tier pills, and quick-tap example chips.
 */
@Composable
fun FusionToolIntroBanner(
    title: String,
    subtitle: String,
    accent: Color,
    pills: List<Pair<String, Color>> = emptyList(),
    examples: List<String> = emptyList(),
    examplesLabel: String = "",
    onPickExample: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF111318), Color(0xFF181D27), Color(0xFF111318))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent),
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                color = Color(0xFFCBD5E1),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
            if (pills.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pills.forEach { (label, pillColor) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(pillColor.copy(alpha = 0.14f))
                                .border(1.dp, pillColor.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(pillColor),
                            )
                            Text(
                                text = label,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            if (examples.isNotEmpty() && onPickExample != null) {
                if (examplesLabel.isNotBlank()) {
                    Text(
                        text = examplesLabel,
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    examples.forEach { ex ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                                .clickable { onPickExample(ex) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = ex,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
