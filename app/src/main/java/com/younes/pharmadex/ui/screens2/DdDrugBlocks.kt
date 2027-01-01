package com.younes.pharmadex.ui.screens2

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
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
private val PriceGoldTop = Color(0xFFFBF1D6)
private val PriceGoldBottom = Color(0xFFEED9A0)
private val PriceGoldEdge = Color(0xFFE6CE93)
private val PriceGoldInk = Color(0xFF2F2405)
private val PriceGoldMuted = Color(0xFF6B5717)
private val PriceGoldBar = Color(0xFF7A4E00)
/** The hero's price ink: the gold card's family, light enough to read on the dark sweep. */
private val HeroPriceGold = Color(0xFFF2D07A)

/** A price as Latin digits with no trailing ".0", the way every other price on the page reads. */
private fun ddMoney(v: Double): String =
    if (kotlin.math.abs(v - kotlin.math.round(v)) < 0.005) v.toLong().toString()
    else String.format(Locale.US, "%.2f", v)

// -------------------------------------------------------------------------------------------------
// 1) The hero card: the pack art at the card's start, the facts column at its end.
// -------------------------------------------------------------------------------------------------

/**
 * The drug page's one card rhythm, named so the next card is built to it instead of guessed: every
 * card insets its content 16dp on all four sides, and every pair of blocks inside a card sits 8dp
 * apart. The single exception is a title and its own subtitle - the trade name and the concentration
 * under it - which pair at 2dp by his own correction of 30 Dec 2026, because they read as one unit
 * rather than as two blocks.
 */
internal val DdCardInset = 16.dp
internal val DdCardGap = 8.dp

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
    /**
     * The company, drawn at the top of the card directly under the band (his note, 31 Dec 2026: the
     * ATC line takes the band, so the maker sits under it). Null draws nothing.
     */
    companyLine: String? = null,
    /**
     * The concentration, on its own line directly under the trade name (his correction, 30 Dec 2026:
     * "put the concentration under the drug name"). It used to ride the class strip and the
     * ingredient chip instead; the strip no longer carries it.
     */
    strengthLine: String?,
    formLine: String?,
    priceNumber: String?,
    priceCurrency: String,
    /**
     * What the price did since the previous pack version, worded for the screen («ارتفع ٥ ج.م» /
     * «نزل ٣ ج.م»), read from the price history this phone keeps (his note, 31 Dec 2026: the app
     * could not say ارتفع because it never kept the old price). Null draws nothing at all - on the
     * first release after this one no product has a recorded move yet, and a badge on every card
     * would say nothing.
     */
    priceMoveText: String? = null,
    /** True when the move is a rise, so the pill reads warm; a drop reads green. */
    priceMoveUp: Boolean = false,
    packDrawable: Int?,
    photo: android.graphics.Bitmap?,
    formIcon: ImageVector,
    onOpenPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // All four corners: the card's own rounded shoulders are back (his note, 31 Dec 2026: bring the
    // drug card's rounded edge back), and the band's fill runs 24dp down behind them so the sky shows
    // there instead of the page. The band itself still carries no rounded edge of its own; the
    // caller's one clip is what rounds the top. The 24dp is the radius he asked for on 30 Dec 2026.
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            // The card grows with what it holds. A fixed 202dp cut the availability pill in half at
            // the lower edge and squeezed a long class label into an ellipsis (his screenshot,
            // 30 Dec 2026), so 202dp is now the floor and the content decides the rest.
            .heightIn(min = 202.dp)
            .clip(shape)
            // One diagonal sweep from the top-start corner to the bottom-end, so the light falls
            // across the card instead of banding it horizontally.
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroGradientTop, HeroGradientBottom),
                )
            ),
    ) {
        // One inset for every element in the card, so the ATC line, the name, the concentration, the
        // form line and the price all start on the same edge (his word, 30 Dec 2026: "symmetric").
        Column(Modifier.fillMaxWidth().padding(DdCardInset)) {
            // The company, under the band. The ATC line and the availability status moved up into
            // the band itself (his note, 31 Dec 2026), so this card opens with the maker's name and
            // the trade name follows it.
            companyLine?.takeIf { it.isNotBlank() }?.let { company ->
                Text(
                    company,
                    style = ddSt(11f, FontWeight.ExtraBold, Color.White.copy(alpha = 0.66f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
                // 12dp, not the card's 8dp: the trade name's own line box carries the hamza above
                // its cap and spills a few dp upward, so an 8dp spacer measured about 4dp tighter on
                // the frame than the gaps below it. 12dp puts every gap in the block at the same
                // optical 11.3dp (his note, 31 Dec 2026: the spaces between the lines are equal).
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = ddSt(30f, FontWeight.Black, Color.White, lh = 34f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    // Stable hooks for the frame tests: the hero is the same block on every
                    // department's page since 1 Jan 2027, so one tag set proves them all.
                    modifier = Modifier.fillMaxWidth().testTag("detail-hero-name"),
                )
                // The concentration sat 2dp under the name (his correction, 30 Dec 2026) until he
                // called the block's gaps uneven (31 Dec 2026). It now takes the card's own 8dp, so
                // every pair of lines in the block is spaced the same.
                strengthLine?.takeIf { it.isNotBlank() }?.let { line ->
                    Spacer(Modifier.height(DdCardGap))
                    Text(
                        line,
                        style = ddSt(12.5f, FontWeight.Bold, Color.White.copy(alpha = 0.86f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth().testTag("detail-hero-strength"),
                    )
                }
                formLine?.takeIf { it.isNotBlank() }?.let { line ->
                    Spacer(Modifier.height(DdCardGap))
                    Text(
                        line,
                        style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.70f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth().testTag("detail-hero-form-line"),
                    )
                }
                if (!priceNumber.isNullOrBlank()) {
                    Spacer(Modifier.height(DdCardGap))
                    DdPriceLockup(
                        number = priceNumber,
                        currency = priceCurrency,
                        // The figure takes the gold of the price card it belongs to, not white (his
                        // ask, 30 Dec 2026); the currency keeps the same ink at 75% so the number leads.
                        priceColor = HeroPriceGold,
                        currencyColor = HeroPriceGold.copy(alpha = 0.75f),
                        intSize = 36f,
                        modifier = Modifier.testTag("detail-price-number"),
                    )
                }
                if (!priceMoveText.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (priceMoveUp) Color(0x33FF6B6B) else Color(0x336EE7B7))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            priceMoveText,
                            style = ddSt(
                                10.5f,
                                FontWeight.ExtraBold,
                                if (priceMoveUp) Color(0xFFFFB4B4) else Color(0xFF6EE7B7),
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.width(DdCardGap))

            // The pack art, a little larger and straight on the gradient: the white chip and its
            // frame are gone (his correction, 30 Dec 2026). His own pack shot when the images pack
            // holds one (a tap opens the preview window), the 3D dosage-form drawing when it does
            // not, the line-art glyph last.
            Box(
                Modifier
                    // His note, 31 Dec 2026: the pack is the thing a pharmacist recognises at a
                    // glance, so it is a real object on the card now - 116dp wide against the 92 it
                    // was. The card grows to hold it; nothing on the text column is squeezed.
                    .size(width = 116.dp, height = 170.dp)
                    .then(if (photo != null) Modifier.clickable(onClick = onOpenPhoto) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    photo != null -> Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    packDrawable != null -> Image(
                        painter = painterResource(packDrawable),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> PdIcon(formIcon, null, Color.White.copy(alpha = 0.88f), size = 72.dp)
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
            .heightIn(min = 54.dp)
            .ddCardShadow(shape)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, BlockHairline, shape)
            // Tighter than the card rhythm's 16dp on purpose: he called this card and the company
            // card out as carrying a lot of empty height for one line each (31 Dec 2026), and asked
            // for both to be compact. The type is untouched.
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = ddSt(12f, FontWeight.SemiBold, BlockMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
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
                        // Kept as End: this row is forced to LTR so the dose chip holds its side,
                        // and inside an LTR row End is the right.
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        unpairedStrength?.takeIf { it.isNotBlank() }?.let { line ->
            Text(
                line,
                style = ddSt(11.5f, FontWeight.Medium, BlockMuted),
                textAlign = TextAlign.Start,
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
    /** Opens the similar-products comparison. Null keeps the card a plain panel. */
    onClick: (() -> Unit)? = null,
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
        // The name alone under the bar (his note, 31 Dec 2026: "شيل الرقم من جنب اسم الدوا", and
        // «في شريط المثائل قصدى» - it is the alternatives chart he means). The figure already stands
        // above that bar, and repeating it beside the name read as a second, competing number. A row
        // the pack gives no name for keeps its price, because then the price is all the label has.
        return name ?: ddMoney(row.second)
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .ddCardShadow(shape)
            .clip(shape)
            // A gold sweep across the card (his ask, 30 Dec 2026). Both stops stay light, so the
            // dark-brown ink keeps its contrast: 11.0:1 for the range on the darker stop, 6.2:1 to
            // 5.0:1 for the labels across the sweep, and the bars are a deep bronze at 5.2:1 to 6.4:1 so they
            // still read as data marks on gold rather than as decoration.
            .background(Brush.linearGradient(listOf(PriceGoldTop, PriceGoldBottom)))
            .border(1.dp, PriceGoldEdge, shape)
            .padding(DdCardInset),
        verticalArrangement = Arrangement.spacedBy(DdCardGap),
    ) {
        Text(
            if (ar) "مقارنة السعر مع المثائل" else "Price against its similars",
            style = ddSt(12f, FontWeight.SemiBold, PriceGoldMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "${ddMoney(lowest)} – ${ddMoney(dearest)}",
                style = ddSt(22f, FontWeight.ExtraBold, PriceGoldInk),
                maxLines = 1,
            )
            Text(
                " $currency",
                style = ddSt(11f, FontWeight.Bold, PriceGoldMuted),
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        // The bars: one per price, all standing on one baseline, cheapest first in the screen's
        // direction so they line up with the labels below, and each carrying its own price above it
        // (his correction, 31 Dec 2026). The figure is that row's own price formatted exactly as the
        // card formats money everywhere else - never computed, averaged or rounded.
        Row(
            Modifier.fillMaxWidth().height(58.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // His correction, 30 Dec 2026: the bars span the whole card. Each price takes an equal
            // share of the width and the 6dp bar sits centred in its share, so the row runs edge to
            // edge whatever the number of prices and never leaves side margins.
            drawn.forEach { (_, price) ->
                val fraction = ((price - lowest) / (dearest - lowest)).toFloat()
                val h = (barFloor + barSpan * fraction).dp
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        ddMoney(price),
                        style = ddSt(8f, FontWeight.ExtraBold, PriceGoldMuted),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        Modifier
                            .width(6.dp)
                            .height(h)
                            .clip(RoundedCornerShape(3.dp))
                            .background(PriceGoldBar),
                    )
                }
            }
        }
        // The baseline the bars stand on: what makes the marks a chart rather than a row of dots.
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(PriceGoldBar.copy(alpha = 0.35f)))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(drawn.first(), drawn[drawn.size / 2], drawn.last()).forEachIndexed { idx, row ->
                Text(
                    label(row),
                    style = ddSt(9f, FontWeight.Medium, PriceGoldMuted),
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

/** One leaflet section: its own key (which picks its icon), its heading and its text. */
internal data class DdLeafletSection(val key: String, val heading: String, val body: String)

/**
 * The icon each leaflet section carries in its header. One per section, chosen from the app's own
 * icon set - no new artwork - and a key the set does not name still gets a header, with Info.
 */
private fun ddLeafletIcon(key: String): ImageVector = when (key) {
    "indications" -> PdIcons.HeartPulse
    "dosage" -> PdIcons.DoseClock
    "contraindications" -> PdIcons.Ban
    "warnings" -> PdIcons.WarningTriangle
    "adverse_effects" -> PdIcons.TriangleAlert
    "interactions" -> PdIcons.ShieldAlert
    "pregnancy_lactation" -> PdIcons.Baby
    "overdose" -> PdIcons.Siren
    "storage" -> PdIcons.ThermometerSnowflake
    "driving" -> PdIcons.Car
    "pharmacology" -> PdIcons.FlaskConical
    "composition", "active_ingredients" -> PdIcons.Molecule
    "route" -> PdIcons.Route
    "std_form", "form_mfg" -> PdIcons.Package
    "packs_price" -> PdIcons.PriceTag
    "atc" -> PdIcons.Layers
    else -> PdIcons.Info
}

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
    leaflet: List<DdLeafletSection>,
    modifier: Modifier = Modifier,
) {
    if (doseBody.isNullOrBlank() && leaflet.isEmpty()) return
    val context = LocalContext.current
    var tab by remember(productKey) { mutableStateOf(2) }
    var scale by remember(productKey) { mutableStateOf(1f) }
    var note by remember(productKey) { mutableStateOf("") }
    // Sections are closed until tapped, as they were before the block rewrite (his word, 30 Dec
    // 2026: "open and close like they were before"), and each one opens on its own.
    var openKeys by remember(productKey) { mutableStateOf<Set<String>>(emptySet()) }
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
                            textAlign = TextAlign.Start,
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
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        body,
                        style = ddSt(13f * scale, FontWeight.Normal, BlockInk, lh = 22f * scale),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            else -> {
                atcLine?.takeIf { it.isNotBlank() }?.let { line ->
                    Text(
                        line,
                        style = ddSt(10.5f, FontWeight.Bold, BlockMuted),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (leaflet.isEmpty()) {
                    Text(
                        if (ar) "لا توجد نشرة منشورة لهذا المنتج." else "No leaflet is published for this product.",
                        style = ddSt(12.5f, FontWeight.Medium, BlockMuted),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                leaflet.forEach { section ->
                    val open = openKeys.contains(section.key)
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (open) Color(0xFFF1F5F9) else Color(0xFFF8FAFC))
                                .clickable {
                                    openKeys = if (open) openKeys - section.key else openKeys + section.key
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // The section's own mark, in its own small round tile.
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(BlockBrand.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PdIcon(ddLeafletIcon(section.key), null, BlockBrand, size = 15.dp)
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                section.heading,
                                style = ddSt(12.5f, FontWeight.ExtraBold, BlockInk),
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f),
                            )
                            PdIcon(
                                PdIcons.ChevronDown, null, BlockMuted, size = 16.dp,
                                modifier = Modifier.rotate(if (open) 180f else 0f),
                            )
                        }
                        AnimatedVisibility(visible = open) {
                            Text(
                                section.body,
                                style = ddSt(13f * scale, FontWeight.Normal, BlockInk, lh = 22f * scale),
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                            )
                        }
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
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (ar) "مقارنة بأغلى بديل مسجّل (${ddMoney(dearest)} $currency)"
                else "Against the dearest recorded similar (${ddMoney(dearest)} $currency)",
                style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.92f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PdIcon(PdIcons.Info, null, Color.White.copy(alpha = 0.92f), size = 18.dp)
    }
}
