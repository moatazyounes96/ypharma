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
    val cardBg = if (dk) Color(0xFF111111) else YpColor.Surface
    val cardBorder = if (dk) Color(0xFF2E2E2E) else Color(0xFFD5E2DC)
    val textDark = if (dk) Color(0xFFF5F5F5) else Color(0xFF0F2A24)
    val textMutedGreen = if (dk) Color(0xFFB4BDB9) else Color(0xFF5A6F68)
    val priceGreen = if (dk) Color(0xFF6EE7B7) else Color(0xFF0B6F4C)
    val priceBadgeBg = if (dk) Color(0xFF16261F) else Color(0xFFE3F4EB)
    val avatarBg = if (dk) Color(0xFF2A2214) else Color(0xFFFFF0D2)
    val avatarTint = if (dk) Color(0xFFFFB454) else Color(0xFFB45F00)
    val ingBoxBg = if (dk) Color(0xFF181818) else Color(0xFFF2F8F5)
    val ingBoxBorder = if (dk) Color(0xFF2A2A2A) else Color(0xFFDDEBE4)
    val ingIconBg = Color(0xFF0E8F63)
    val ingIconAltBg = if (dk) Color(0xFF1F4034) else Color(0xFFBFE6D2)
    val dividerColor = if (dk) Color(0xFF2E2E2E) else Color(0xFFCBDAD3)
    val boxIconColor = if (dk) Color(0xFF7FB2FF) else Color(0xFF2457A6)
    val oralIconColor = if (dk) Color(0xFFFF8FB1) else Color(0xFFA52A55)
    fun noNum(x: String?) = x?.let { com.younes.ypharma.ui.screens2.cleanLeafletLine(it) }?.takeIf { it.isNotBlank() }
    val formC = noNum(form); val routeC = noNum(route); val packC = noNum(packSize)

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ═══ 1. Header Row: Avatar + Titles + Price Tag Badge ═══
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // Avatar Box (44x44dp, #FFF0D2, icon #B45F00)
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(avatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        YpIcon(visual.icon, contentDescription = null, tint = avatarTint, size = 24.dp)
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(Modifier.weight(1f)) {
                        // Primary Arabic name (20sp Bold, #0F2A24) with the total strength in a chip
                        // beside it (Moa, msg 44607449); the name keeps all width left by the capped chip.
                        val primaryName = if (arabicView && !tradeNameAr.isNullOrBlank()) tradeNameAr else (tradeNameAr ?: tradeNameEn)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = primaryName,
                                style = (if (arabicView) YpType.DrugName.ar() else YpType.DrugName).copy(
                                    color = textDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    lineHeight = 30.sp
                                ),
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            if (!strength.isNullOrBlank()) {
                                Box(
                                    Modifier
                                        .widthIn(max = 120.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(priceBadgeBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = strength,
                                        style = YpType.Caption.copy(
                                            color = priceGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // English name below it (11sp SemiBold, #5A6F68) - English view only; Arabic cards stay fully Arabic
                        val englishSub = tradeNameEn.uppercase()
                        if (!arabicView) Text(
                            text = englishSub,
                            style = YpType.Caption.copy(
                                color = textMutedGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Price Tag Badge (#E3F4EB, text #0B6F4C)
                if (!price.isNullOrBlank()) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(priceBadgeBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(YpIcons.PriceTag, contentDescription = null, tint = priceGreen, size = 16.dp)
                            Spacer(Modifier.width(6.dp))
                            val cleanPrice = price.lineSequence().firstOrNull()?.trim() ?: price
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = cleanPrice.take(8),
                                    modifier = Modifier.alignByBaseline(),
                                    style = YpType.Price.copy(color = priceGreen, fontSize = 19.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, textDirection = TextDirection.Ltr)
                                )
                                Text(
                                    text = if (arabicView) "جنيه" else "EGP",
                                    modifier = Modifier.alignByBaseline(),
                                    style = YpType.Caption.copy(fontFamily = YpFont.Tajawal, color = priceGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 12.sp)
                                )
                            }
                        }
                    }
                }
            }

            // ═══ 2. Active Ingredients Row (Arabic only + Lab Flask Icon) ═══
            if (ingredientsList.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ingredientsList.forEachIndexed { index, ing ->
                        val isAlt = (index % 2 == 1)
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(ingBoxBg)
                                .border(1.dp, ingBoxBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isAlt) ingIconAltBg else ingIconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    YpIcon(
                                        YpIcons.Molecule,
                                        contentDescription = null,
                                        tint = if (isAlt) priceGreen else Color.White,
                                        size = 17.dp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = noNum(ing) ?: ing,
                                        style = YpType.Caption.copy(
                                            color = textDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        maxLines = 1
                                    )

                                }
                            }
                        }
                    }
                }
            }

            // ═══ 3. Specs Details Row (Dashed top divider + 3 Items) ═══
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(dividerColor)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Pack Size (Blue 3D Box Icon)
                        if (packC != null) Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(DosageFormVisualizer.packIcon(packSize), contentDescription = null, tint = boxIconColor, size = 17.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = packC ?: "",
                                style = YpType.Caption.copy(color = textDark, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }

                        // 2. Dosage Form (Amber Scored Tablet Icon)
                        if (formC != null) Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(DosageFormVisualizer.resolve(form, category).icon, contentDescription = null, tint = avatarTint, size = 17.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = formC ?: "",
                                style = YpType.Caption.copy(color = textDark, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }

                        // 3. Administration Route (Ruby Oral Lips Icon)
                        if (routeC != null) Row(verticalAlignment = Alignment.CenterVertically) {
                            YpIcon(DosageFormVisualizer.routeIcon(route), contentDescription = null, tint = oralIconColor, size = 17.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = routeC ?: "",
                                style = YpType.Caption.copy(color = textDark, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // ═══ 4. Manufacturer Row (Factory Icon + Arabic Name Only) ═══
            if (!manufacturer.isNullOrBlank() && !manufacturer.contains("EDA", ignoreCase = true)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    YpIcon(YpIcons.Company, contentDescription = null, tint = textMutedGreen, size = 15.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = manufacturer,
                        style = YpType.Caption.copy(color = textMutedGreen, fontWeight = FontWeight.Medium, fontSize = 12.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

