package com.younes.ypharma.ui.components

import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ui.theme.*

/**
 * Top App Bar matching reference screenshots (Medicine Catalog, count badge, language switcher)
 */
@Composable
fun CatalogTopBar(
    title: String,
    arabic: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    count: Long? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    Column(
        modifier
            .fillMaxWidth()
            .background(if (theme.isDark) theme.bgSurface else YpColor.NavyFill)
            .statusBarsPadding()
            .padding(horizontal = YpSpace.ScreenPadding, vertical = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Back button with fixed width for perfect symmetry
            Box(
                Modifier.width(64.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
                    YpIcon(if (rtl) YpIcons.ChevronRight else YpIcons.ChevronLeft, "Back", Color.White, size = 20.dp)
                }
            }

            // Center: Wordmark ypharma perfectly horizontally centered
            Box(
                Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                YpWordmark(sizeSp = 24f, onDark = true, arabic = arabic)
            }

            // Right: Single language button (displays only ONE language option, not both side-by-side)
            Box(
                Modifier.width(64.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(YpRadius.Pill))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(YpRadius.Pill))
                        .clickable(onClick = onToggleLanguage)
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "EN" else "ع",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (arabic) YpFont.Quicksand else YpFont.Cairo
                    )
                }
            }
        }
    }
}

/**
 * Filter Chip (All, Tablet, Syrup, Injection, etc.)
 */
@Composable
fun CatalogFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(YpRadius.Pill))
            .background(if (selected) YpColor.NavyFill else YpColor.Surface)
            .border(1.dp, if (selected) YpColor.Navy else YpColor.Border, RoundedCornerShape(YpRadius.Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = YpType.BodyStrong.copy(fontSize = 13.sp),
            color = if (selected) Color.White else YpColor.Text
        )
    }
}

/**
 * Modern Medicine Card with DYNAMIC DOSAGE FORM & CATEGORY ICONS:
 * - Dynamically renders:
 *   • Syringe icon for Injections / Infusions
 *   • Ampoule icon for Vials / Ampoules
 *   • Tube icon for Creams / Ointments / Gels
 *   • Syrup Bottle icon for Liquids / Syrups
 *   • Drops icon for Eye / Ear Drops
 *   • Inhaler icon for Sprays
 *   • Sachet icon for Powders / Effervescents
 *   • Pill icon for Tablets / Capsules
 *   • Category icons for Cosmetics, Biocides, and Biologicals
 */
@Composable
fun YpMedicineCard(
    tradeNameEn: String,
    tradeNameAr: String?,
    category: String?,
    manufacturer: String?,
    activeIngredient: String?,
    strength: String?,
    packSize: String?,
    form: String?,
    route: String?,
    price: String?,
    arabicView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dynamic icon resolution based on pharmaceutical form & category
    val visual = DosageFormVisualizer.resolve(
        text = listOfNotNull(form, tradeNameEn, activeIngredient).joinToString(" "),
        category = category
    )

    // Split active ingredients so each one is shown individually in its own pill side-by-side
    val ingredientsList = remember(activeIngredient) {
        if (activeIngredient.isNullOrBlank()) emptyList()
        else activeIngredient.split(Regex("[+,/&]")).map { it.trim() }.filter { it.isNotEmpty() }
    }

    val th = com.younes.ypharma.ui.theme.LocalAppTheme.current
    val dk = th.isDark
    // Palette from Moa's card design "A - المقترح" (light + dark).
    val cardBg = if (dk) Color(0xFF172038) else Color(0xFFFFFFFF)
    val cardBorder = if (dk) Color(0xFF2A3657) else Color(0xFFDFEAE6)
    val textMain = if (dk) Color(0xFFF2F6FC) else Color(0xFF1D2A4E)
    val textMuted = if (dk) Color(0xFFA9B6CF) else Color(0xFF5A667D)
    val avatarBg = if (dk) Color(0xFF352D1B) else Color(0xFFFBF2D9)
    val avatarRing = if (dk) Color(0xFF564722) else Color(0xFFF0E0B0)
    val avatarTint = if (dk) Color(0xFFF2CF73) else Color(0xFF8A5A12)
    val chipBg = if (dk) Color(0xFF163D33) else Color(0xFFE4F4EC)
    val chipText = if (dk) Color(0xFF7FE0B2) else Color(0xFF12613F)
    val priceColor = if (dk) Color(0xFF5FD6A0) else Color(0xFF137A4F)
    val dashColor = if (dk) Color(0xFF3A486B) else Color(0xFFCFDDD8)
    val footBg = if (dk) Color(0xFF131B30) else Color(0xFFF5FAF8)
    val footLine = if (dk) Color(0xFF27324F) else Color(0xFFE6F0EC)
    val pillBg = if (dk) Color(0xFF1E2945) else Color(0xFFFFFFFF)
    val pillBorder = if (dk) Color(0xFF324066) else Color(0xFFD7E8E1)
    val footIcon = if (dk) Color(0xFF5FD6A0) else Color(0xFF137A4F)
    fun noNum(x: String?) = x?.let { com.younes.ypharma.ui.screens2.cleanLeafletLine(it) }?.takeIf { it.isNotBlank() }
    val formC = noNum(form); val routeC = noNum(route)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (dk) Modifier else Modifier.shadow(6.dp, cardShape, clip = false, ambientColor = Color(0x151D2A4E), spotColor = Color(0x2B1D2A4E))
            )
            .clip(cardShape)
            .background(cardBg)
            .border(1.dp, cardBorder, cardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon and colour follow the dosage form (Moa-approved palette). No form match on a non-drug
            // product keeps the category icon in the old gold tile.
            val formKind = DosageForms.kindFor(form, category)
            val fStyle = if (formKind != null || category.isNullOrBlank() || category.equals("drugs", true)) FormStyles.of(formKind) else null
            val tileBg = if (fStyle == null) avatarBg else if (dk) fStyle.color.copy(alpha = 0.22f) else fStyle.tint
            val tileRing = if (fStyle == null) avatarRing else if (dk) fStyle.color.copy(alpha = 0.45f) else fStyle.border
            val tileTint = if (fStyle == null) avatarTint else if (dk) androidx.compose.ui.graphics.lerp(fStyle.color, Color.White, 0.45f) else fStyle.color
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(tileBg).border(1.dp, tileRing, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) { YpIcon(fStyle?.icon ?: visual.icon, contentDescription = null, tint = tileTint, size = 28.dp) }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val primaryName = if (arabicView && !tradeNameAr.isNullOrBlank()) tradeNameAr else tradeNameEn.ifBlank { tradeNameAr.orEmpty() }
                Text(
                    text = primaryName,
                    style = (if (arabicView) YpType.DrugName.ar() else YpType.DrugName).copy(
                        color = textMain, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                        lineHeight = if (arabicView) 28.sp else 22.sp
                    ),
                    // Two lines: "Raid Flying Insect Killer - Eucalyptus Scent" and "Film Coated Tablets, oral"
                    // must not end in an ellipsis on the card.
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                val sub = listOfNotNull(formC, routeC).joinToString(" · ")
                if (!strength.isNullOrBlank() || sub.isNotEmpty()) Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (!strength.isNullOrBlank()) Box(
                        Modifier.widthIn(max = 120.dp).clip(RoundedCornerShape(20.dp)).background(chipBg).padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = strength,
                            style = YpType.Caption.copy(color = chipText, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 18.sp, textDirection = TextDirection.Ltr),
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    if (sub.isNotEmpty()) Text(
                        text = sub,
                        modifier = Modifier.weight(1f, fill = false),
                        style = (if (arabicView) YpType.Caption.ar() else YpType.Caption).copy(color = textMuted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 18.sp),
                        maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }

            if (!price.isNullOrBlank()) {
                val cleanPrice = (price.lineSequence().firstOrNull()?.trim() ?: price).take(8)
                Column(
                    Modifier
                        .fillMaxHeight()
                        .drawBehind {
                            val x = if (rtl) size.width else 0f
                            drawLine(dashColor, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), strokeWidth = 1.dp.toPx(),
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                        }
                        .padding(start = 12.dp)
                        .defaultMinSize(minWidth = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = cleanPrice,
                        style = YpType.Price.copy(color = priceColor, fontSize = 26.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textDirection = TextDirection.Ltr),
                        maxLines = 1
                    )
                    Text(
                        text = if (arabicView) "جنيه" else "EGP",
                        style = YpType.Caption.copy(fontFamily = YpFont.Tajawal, color = textMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 1.sp)
                    )
                }
            }
        }

        if (ingredientsList.isNotEmpty()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(footLine))
            Row(
                Modifier.fillMaxWidth().background(footBg).padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                YpIcon(YpIcons.Molecule, contentDescription = null, tint = footIcon, size = 16.dp)
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ingredientsList.forEach { ing ->
                        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pillBg).border(1.dp, pillBorder, RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 1.dp)) {
                            Text(
                                text = noNum(ing) ?: ing,
                                style = YpType.Caption.copy(color = textMain, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 18.sp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

