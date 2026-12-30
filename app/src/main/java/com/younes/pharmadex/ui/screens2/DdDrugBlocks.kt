package com.younes.pharmadex.ui.screens2

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

// =================================================================================================
// The drug page's six content blocks, measured off his mock (2x frames on a 10dp grid; every number
// below is the frame at half). The white top bar and the class strip above them are DdDrugChrome.kt
// and are not drawn here.
//
// Two rules run through the whole file:
//   * every figure comes from the arguments, which the page fills from the pack - nothing is typed;
//   * a block or a label whose data is missing is not drawn at all, never drawn empty.
// =================================================================================================

/**
 * The hero's two stops (his ask, 30 Dec 2026: a professional gradient instead of the flat fill).
 * A deep teal-ink that lightens towards the top edge and falls to near-black at the bottom, so the
 * card reads as a lit surface rather than a painted rectangle. Both stops stay dark enough for the
 * white name, the 86% concentration line, the 70% form line and the price: contrast against white
 * is 13.8:1 at the top stop and 19.1:1 at the bottom.
 */
private val HeroGradientTop = Color(0xFF16303C)
private val HeroGradientBottom = Color(0xFF0A1017)
private val BlockInk = Color(0xFF111318)
private val BlockMuted = Color(0xFF6B7280)
private val BlockHairline = Color(0xFFEBF0F4)
private val BlockBrand = Color(0xFF0284C7)
private val BlockBrandSoft = Color(0xFFE0F2FE)
private val MintText = Color(0xFF2FD0A7)
private val SavingsTeal = Color(0xFF0F9E8E)

/** A price as Latin digits with no trailing ".0", the way every other price on the page reads. */
private fun ddMoney(v: Double): String =
    if (kotlin.math.abs(v - kotlin.math.round(v)) < 0.005) v.toLong().toString()
    else String.format(Locale.US, "%.2f", v)

// -------------------------------------------------------------------------------------------------
// 1) The hero card: the pack art at the card's start, the facts column at its end.
// -------------------------------------------------------------------------------------------------

/**
 * The dark hero under the class strip: 202dp tall, 20dp corners, #111F29 into #101A20, the pack art
 * 80x135dp at 37dp from the card's start, and the facts column at 23dp from its end - the ATC pill,
 * the trade name, the form and pack line, the price, and the availability pill.
 *
 * It starts where the strip ends, not under it: the strip's own bottom edge sits behind the card's
 * top corner radius (main's measurement of the mock, 30 Dec 2026: both edges at ~105dp).
 *
 * The mock is the Arabic page, so "start" is the physical left there and the art sits left; the
 * English page mirrors it, which is why the placement is chosen from [ar] instead of from the
 * ambient layout direction.
 */
@Composable
internal fun DdDrugHeroBlock(
    ar: Boolean,
    name: String,
    atc: String?,
    /**
     * The concentration, on its own line directly under the trade name (his correction, 30 Dec 2026:
     * "put the concentration under the drug name"). It used to ride the class strip and the
     * ingredient chip instead; the strip no longer carries it.
     */
    strengthLine: String?,
    formLine: String?,
    priceNumber: String?,
    priceCurrency: String,
    availabilityText: String?,
    availabilityPositive: Boolean,
    packDrawable: Int?,
    photo: android.graphics.Bitmap?,
    formIcon: ImageVector,
    onOpenPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Square where the class strip sits on top of it, round at the bottom: the strip and this body
    // are one card, and the card's own shadow and its rounded top come from the caller that wraps
    // both (his defect, 30 Dec 2026: the hero read as a cut-off band at the strip's seam).
    val shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    val ambientDirection = LocalLayoutDirection.current
    Box(
        modifier
            .fillMaxWidth()
            .height(202.dp)
            .clip(shape)
            // One diagonal sweep from the top-start corner to the bottom-end, so the light falls
            // across the card instead of banding it horizontally.
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroGradientTop, HeroGradientBottom),
                )
            ),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            // The pack art. His own pack shot when the images pack holds one (a tap opens the
            // preview window), the 3D dosage-form drawing when it does not, the line-art glyph last.
            val art: @Composable () -> Unit = {
                when {
                    // The pack shot sits on a white chip: 8,814 of the pack's 46,614 photos carry
                    // no alpha at all, so an opaque shot would otherwise read as a pasted rectangle
                    // on the dark card, while a transparent cut-out is drawn for exactly this white
                    // ground (main's call, 30 Dec 2026). The 6dp inside the chip keeps the photo off
                    // the rounded edge so the white reads as a frame, not a seam.
                    photo != null -> Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                    )
                    packDrawable != null -> Image(
                        painter = painterResource(packDrawable),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> PdIcon(formIcon, null, Color.White.copy(alpha = 0.88f), size = 64.dp)
                }
            }
            Box(
                Modifier
                    .align(if (ar) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(start = if (ar) 37.dp else 0.dp, end = if (ar) 0.dp else 37.dp)
                    .size(width = 80.dp, height = 135.dp)
                    // The same 80x135dp slot as before, in the same place: only the pack shot gets
                    // the white ground, and it is the chip itself that opens the preview window.
                    .then(
                        if (photo != null) Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                        else Modifier
                    )
                    .then(if (photo != null) Modifier.clickable(onClick = onOpenPhoto) else Modifier),
                contentAlignment = Alignment.Center,
            ) { art() }

            // The facts column, pinned to the opposite edge and laid out in the app's own direction
            // so the Arabic pills and the price block keep their usual order inside it.
            CompositionLocalProvider(LocalLayoutDirection provides ambientDirection) {
                Column(
                    Modifier
                        .align(if (ar) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(
                            start = if (ar) 0.dp else 23.dp,
                            end = if (ar) 23.dp else 0.dp,
                        )
                        .fillMaxWidth(0.60f),
                    horizontalAlignment = if (ar) Alignment.End else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    atc?.takeIf { it.isNotBlank() }?.let { code ->
                        Box(
                            Modifier
                                .heightIn(min = 22.dp)
                                .widthIn(min = 105.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val atcText: @Composable () -> Unit = {
                                Text(
                                    code,
                                    style = ddSt(
                                        9f,
                                        FontWeight.ExtraBold,
                                        Color.White.copy(alpha = 0.92f),
                                    ).copy(letterSpacing = 0.9.sp),
                                    maxLines = 1,
                                )
                            }
                            if (com.younes.pharmadex.hasArabicLetters(code)) atcText() else DdLtr { atcText() }
                        }
                    }

                    Text(
                        name,
                        style = ddSt(30f, FontWeight.Black, Color.White, lh = 34f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    strengthLine?.takeIf { it.isNotBlank() }?.let { line ->
                        Text(
                            line,
                            style = ddSt(12.5f, FontWeight.Bold, Color.White.copy(alpha = 0.86f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (ar) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    formLine?.takeIf { it.isNotBlank() }?.let { line ->
                        Text(
                            line,
                            style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.70f)),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (ar) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (!priceNumber.isNullOrBlank()) {
                        DdPriceLockup(
                            number = priceNumber,
                            currency = priceCurrency,
                            priceColor = Color.White,
                            currencyColor = Color.White.copy(alpha = 0.85f),
                            intSize = 36f,
                        )
                    }

                    availabilityText?.takeIf { it.isNotBlank() }?.let { label ->
                        Row(
                            Modifier
                                .heightIn(min = 24.dp)
                                .widthIn(min = 70.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MintText.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(MintText))
                            Text(
                                label,
                                style = ddSt(10.5f, FontWeight.ExtraBold, MintText),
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

// -------------------------------------------------------------------------------------------------
// 2) The active ingredient card: the title, the ingredient, and its strength in a blue chip.
// -------------------------------------------------------------------------------------------------

/**
 * 62dp at the least, white, 20dp corners: the title at 12sp, one 14sp semibold line per ingredient,
 * and the strength in a pale blue 24dp chip at the card's start (his mock: "5 مل / 457 مجم").
 */
@Composable
internal fun DdDrugIngredientBlock(
    ar: Boolean,
    label: String,
    ingredients: List<Pair<String, String?>>,
    unpairedStrength: String?,
    modifier: Modifier = Modifier,
) {
    if (ingredients.isEmpty() && unpairedStrength.isNullOrBlank()) return
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .ddCardShadow(shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, BlockHairline, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label,
            style = ddSt(12f, FontWeight.SemiBold, BlockMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (ar) TextAlign.End else TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        // One ingredient means the concentration line under the trade name already says the strength,
        // so the chip beside it would repeat it. The chip stays where it is information: a combination
        // product, where each ingredient carries its own dose and the line above cannot list them.
        val chipsCarryInformation = ingredients.size > 1
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            ingredients.forEach { (ingName, dose) ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (chipsCarryInformation && !dose.isNullOrBlank()) {
                        Box(
                            Modifier
                                .heightIn(min = 24.dp)
                                .widthIn(min = 90.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BlockBrandSoft)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val doseText: @Composable () -> Unit = {
                                Text(
                                    dose,
                                    style = ddSt(10f, FontWeight.ExtraBold, BlockBrand),
                                    maxLines = 1,
                                )
                            }
                            if (com.younes.pharmadex.hasArabicLetters(dose)) doseText() else DdLtr { doseText() }
                        }
                    }
                    Text(
                        ingName,
                        style = ddSt(14f, FontWeight.SemiBold, BlockInk),
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        unpairedStrength?.takeIf { it.isNotBlank() }?.let { line ->
            Text(
                line,
                style = ddSt(11.5f, FontWeight.Medium, BlockMuted),
                textAlign = if (ar) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3) The price comparison card: the recorded prices as bars, on one baseline.
// -------------------------------------------------------------------------------------------------

/**
 * 20dp corners, white, the title at 12sp semibold right-aligned, the range at 22sp bold under it at
 * the card's start, and one 6dp bar per recorded price on a 20.5dp pitch, bottom-aligned, 28.5dp to
 * 42.5dp tall, rounded, brand blue. Under them, the three 9sp grey labels main measured off the mock:
 * the cheapest, the middle and the dearest of the prices drawn, each one a product name and its own
 * price ("اورجام 81"), the price alone when the pack holds no name.
 *
 * The rows are the product's own price and the alternatives' prices the page already read, cheapest
 * first in the screen's own direction, so the cheapest bar and its label sit at the same edge. Nothing
 * is drawn when fewer than two real prices exist, because a range of one is not a comparison.
 */
@Composable
internal fun DdDrugPriceCompareBlock(
    ar: Boolean,
    rows: List<Pair<String?, Double>>,
    modifier: Modifier = Modifier,
) {
    val drawn = rows.filter { it.second > 0.0 }.sortedBy { it.second }.let { if (it.size > 11) it.take(11) else it }
    if (drawn.size < 2) return
    val lowest = drawn.first().second
    val dearest = drawn.last().second
    if (dearest <= lowest) return
    val currency = if (ar) "ج.م" else "EGP"
    val shape = RoundedCornerShape(20.dp)
    val barFloor = 28.5f
    val barSpan = 14f // 28.5dp at the cheapest, 42.5dp at the dearest
    fun label(row: Pair<String?, Double>): String {
        val name = row.first?.trim()?.takeIf { it.isNotEmpty() }
        return if (name == null) ddMoney(row.second) else "$name ${ddMoney(row.second)}"
    }
    Column(
        modifier
            .fillMaxWidth()
            .ddCardShadow(shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, BlockHairline, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (ar) "مقارنة السعر مع المثائل" else "Price against its similars",
            style = ddSt(12f, FontWeight.SemiBold, BlockMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "${ddMoney(lowest)} – ${ddMoney(dearest)}",
                style = ddSt(22f, FontWeight.ExtraBold, BlockInk),
                maxLines = 1,
            )
            Text(
                " $currency",
                style = ddSt(11f, FontWeight.Bold, BlockMuted),
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        // The bars: one per price on the mock's 20.5dp pitch, all standing on one baseline, cheapest
        // first in the screen's direction so they line up with the labels below.
        Row(
            Modifier.fillMaxWidth().height(42.5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // His correction, 30 Dec 2026: the bars span the whole card. Each price takes an equal
            // share of the width and the 6dp bar sits centred in its share, so the row runs edge to
            // edge whatever the number of prices and never leaves side margins.
            drawn.forEach { (_, price) ->
                val fraction = ((price - lowest) / (dearest - lowest)).toFloat()
                val h = (barFloor + barSpan * fraction).dp
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier
                            .width(6.dp)
                            .height(h)
                            .clip(RoundedCornerShape(3.dp))
                            .background(BlockBrand),
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(drawn.first(), drawn[drawn.size / 2], drawn.last()).forEachIndexed { idx, row ->
                Text(
                    label(row),
                    style = ddSt(9f, FontWeight.Medium, BlockMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = when (idx) {
                        0 -> TextAlign.Start
                        2 -> TextAlign.End
                        else -> TextAlign.Center
                    },
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 5) The leaflet as one card: three tabs, the A+ / A- controls, the ATC line and the paragraphs.
// -------------------------------------------------------------------------------------------------

private const val DD_NOTES_PREFS = "pd_drug_notes"

/**
 * One card for the whole leaflet, replacing the three accordions: a three-tab segmented control with
 * the active tab in a dark pill, the A+ and A- round controls at the card's start, and the text of
 * the chosen tab expanded under it.
 *
 * Tab 1 is the reader's own note for this product, kept on the phone and keyed by the product's own
 * id; tab 2 is the leaflet's dosage section; tab 3 is the ATC line and every other section.
 */
@Composable
internal fun DdDrugLeafletCard(
    ar: Boolean,
    productKey: String,
    atcLine: String?,
    doseBody: String?,
    leaflet: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    if (doseBody.isNullOrBlank() && leaflet.isEmpty()) return
    val context = LocalContext.current
    var tab by remember(productKey) { mutableStateOf(2) }
    var scale by remember(productKey) { mutableStateOf(1f) }
    var note by remember(productKey) { mutableStateOf("") }
    LaunchedEffect(productKey) {
        note = withContext(Dispatchers.IO) {
            context.getSharedPreferences(DD_NOTES_PREFS, Context.MODE_PRIVATE)
                .getString(productKey, "").orEmpty()
        }
    }
    val shape = RoundedCornerShape(20.dp)
    val tabs = listOf(
        if (ar) "ملاحظاتي الخاصة" else "My notes",
        if (ar) "الجرعة" else "Dose",
        if (ar) "النشرة الدوائية" else "Leaflet",
    )
    Column(
        modifier
            .fillMaxWidth()
            .ddCardShadow(shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, BlockHairline, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // A+ and A- at the card's start: they size the text of the tab under them.
            LeafletSizeControl("A+") { scale = (scale + 0.1f).coerceAtMost(1.4f) }
            LeafletSizeControl("A-") { scale = (scale - 0.1f).coerceAtLeast(0.85f) }
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = tab == idx
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .then(if (active) Modifier.background(BlockInk) else Modifier)
                            .clickable { tab = idx }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = ddSt(
                                10.5f,
                                if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                if (active) Color.White else BlockMuted,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (tab) {
            0 -> {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (note.isBlank()) {
                        Text(
                            if (ar) "اكتب ملاحظتك عن الدواء هنا" else "Write your note about this drug here",
                            style = ddSt(12.5f, FontWeight.Medium, BlockMuted),
                            textAlign = if (ar) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = { v ->
                            note = v
                            context.getSharedPreferences(DD_NOTES_PREFS, Context.MODE_PRIVATE)
                                .edit().putString(productKey, v).apply()
                        },
                        textStyle = ddSt((13f * scale), FontWeight.Medium, BlockInk, lh = 21f * scale),
                        modifier = Modifier.fillMaxWidth(),
                        cursorBrush = Brush.verticalGradient(listOf(BlockBrand, BlockBrand)),
                    )
                }
            }
            1 -> {
                val body = doseBody?.takeIf { it.isNotBlank() }
                if (body == null) {
                    Text(
                        if (ar) "لا توجد جرعة منشورة لهذا المنتج في النشرة." else "The leaflet records no dose for this product.",
                        style = ddSt(12.5f, FontWeight.Medium, BlockMuted),
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        body,
                        style = ddSt(13f * scale, FontWeight.Normal, BlockInk, lh = 22f * scale),
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            else -> {
                atcLine?.takeIf { it.isNotBlank() }?.let { line ->
                    Text(
                        line,
                        style = ddSt(10.5f, FontWeight.Bold, BlockMuted),
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (leaflet.isEmpty()) {
                    Text(
                        if (ar) "لا توجد نشرة منشورة لهذا المنتج." else "No leaflet is published for this product.",
                        style = ddSt(12.5f, FontWeight.Medium, BlockMuted),
                        textAlign = if (ar) TextAlign.End else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                leaflet.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            heading,
                            style = ddSt(12.5f, FontWeight.ExtraBold, BlockInk),
                            textAlign = if (ar) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            body,
                            style = ddSt(13f * scale, FontWeight.Normal, BlockInk, lh = 22f * scale),
                            textAlign = if (ar) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeafletSizeControl(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, BlockHairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ddSt(11f, FontWeight.ExtraBold, BlockInk), maxLines = 1)
    }
}

// -------------------------------------------------------------------------------------------------
// 6) The savings banner.
// -------------------------------------------------------------------------------------------------

/**
 * The teal banner: two lines at 11-12sp in white with the info glyph at the end, 18dp corners.
 *
 * The figure is the dearest recorded alternative minus this product's own price, both read from the
 * pack; when either is missing, or the difference is not positive, the banner is not drawn.
 */
@Composable
internal fun DdDrugSavingsBanner(
    ar: Boolean,
    saving: Double?,
    dearest: Double?,
    modifier: Modifier = Modifier,
) {
    if (saving == null || dearest == null) return
    if (saving <= 0.0) return
    val shape = RoundedCornerShape(18.dp)
    val currency = if (ar) "ج.م" else "EGP"
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .ddCardShadow(shape)
            .clip(shape)
            .background(SavingsTeal)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = if (ar) Alignment.End else Alignment.Start,
        ) {
            Text(
                if (ar) "وفر ${ddMoney(saving)} $currency على العبوة"
                else "Save ${ddMoney(saving)} $currency on this pack",
                style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (ar) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (ar) "مقارنة بأغلى بديل مسجّل (${ddMoney(dearest)} $currency)"
                else "Against the dearest recorded similar (${ddMoney(dearest)} $currency)",
                style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.92f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (ar) TextAlign.End else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PdIcon(PdIcons.Info, null, Color.White.copy(alpha = 0.92f), size = 18.dp)
    }
}
