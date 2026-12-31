package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.FusionColors
import com.younes.pharmadex.ui.theme.fusionColors
import androidx.compose.ui.graphics.drawscope.scale

// =================================================================================================
// Home, composed to his Fusion mock (the 13-image set, 30 Dec 2026)
//
// Everything here is presentation: the screen passes in what it already holds, these draw it. Sizes
// and colours are the mock's own, measured off the image at 2x (792px wide = 396dp) and quoted in
// the comment above each value so a frame can be checked against it.
// =================================================================================================

// His mesh (31 Dec 2026), the colours and positions exactly as he gave them: a deep midnight navy
// with four soft radial glows layered over it, each fading to nothing at 70% of its radius so no
// edge shows between them. The whole mesh mirrors with the layout direction, so the unlit navy
// corner sits behind the wordmark in both languages - with the glow fixed at the top-left it lands
// under the English wordmark and drops its middle letters to 1.6:1.
private val HeroMeshBase = Color(0xFF0B152A)
private val HeroGlowTeal = Color(0xFF153D56)      // ~15% 15%
private val HeroGlowIndigo = Color(0xFF362482)    // ~38% 58%
private val HeroGlowSapphire = Color(0xFF193A6E)  // ~62% 45%, the bridge
private val HeroGlowCyan = Color(0xFF126E76)      // ~88% 85%
private val HeroMeshBorder = Color(0x26FFFFFF)    // 1dp, white at 15%

/**
 * The hero's mesh over [HeroMeshBase], drawn in his order. Each glow is an ellipse covering 75% of
 * the card's width and height, which is what the spec's `75% 75%` means: a circular brush would
 * reach further down a wide card than it does across it and flatten the centre.
 */
private fun DrawScope.meshGlow(color: Color, x: Float, y: Float, r: Float, rtl: Boolean) {
    run {
        val cx = if (rtl) size.width * (1f - x) else size.width * x
        val cy = size.height * y
        val rx = size.width * r
        val ry = size.height * r
        if (rx <= 0f || ry <= 0f) return
        // One vertical scale turns the circular brush into the ellipse, around the glow's own centre
        // so the centre stays where the spec puts it.
        val scaleY = ry / rx
        withTransform({ scale(1f, scaleY, pivot = Offset(cx, cy)) }) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx,
                ),
                topLeft = Offset(0f, cy - cy / scaleY),
                size = Size(size.width, size.height / scaleY),
            )
        }
    }
}

/** Which slice of the logo's ramp a quick-tool card takes. */
private enum class ToolMesh { DOSE, INTERACTIONS, RX }

/** The same construction as [drawHeroMesh], over the lighter base and the logo's own glows. */
private fun DrawScope.drawToolMesh(rtl: Boolean, kind: ToolMesh) {
    drawRect(ToolMeshBase)
    when (kind) {
        ToolMesh.DOSE -> {
            meshGlow(ToolGlowDose1, 0.12f, 0.18f, 0.70f, rtl)
            meshGlow(ToolGlowDose2, 0.42f, 0.58f, 0.72f, rtl)
            meshGlow(ToolGlowDose3, 0.74f, 0.34f, 0.68f, rtl)
            meshGlow(ToolGlowDose4, 0.90f, 0.86f, 0.80f, rtl)
        }
        ToolMesh.INTERACTIONS -> {
            meshGlow(ToolGlowInter1, 0.14f, 0.16f, 0.72f, rtl)
            meshGlow(ToolGlowInter2, 0.40f, 0.60f, 0.74f, rtl)
            meshGlow(ToolGlowInter3, 0.68f, 0.40f, 0.68f, rtl)
            meshGlow(ToolGlowInter4, 0.90f, 0.84f, 0.80f, rtl)
        }
        ToolMesh.RX -> {
            meshGlow(ToolGlowRx1, 0.12f, 0.18f, 0.70f, rtl)
            meshGlow(ToolGlowRx2, 0.42f, 0.56f, 0.74f, rtl)
            meshGlow(ToolGlowRx3, 0.72f, 0.34f, 0.68f, rtl)
            meshGlow(ToolGlowRx4, 0.90f, 0.86f, 0.80f, rtl)
        }
    }
}

private fun DrawScope.drawHeroMesh(rtl: Boolean) {
    meshGlow(HeroGlowTeal, 0.15f, 0.15f, 0.75f, rtl)
    meshGlow(HeroGlowIndigo, 0.38f, 0.58f, 0.75f, rtl)
    meshGlow(HeroGlowSapphire, 0.62f, 0.45f, 0.68f, rtl)
    meshGlow(HeroGlowCyan, 0.88f, 0.85f, 0.72f, rtl)
}

/** The greeting line: "أهلاً، د. معتز!" — the name comes from the account, never typed in here. */
internal fun homeGreeting(rawName: String?, ar: Boolean): String {
    val first = rawName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
    return when {
        first == null -> if (ar) "أهلاً بك!" else "Welcome!"
        ar -> "أهلاً، د. $first!"
        else -> "Hello, Dr $first!"
    }
}

/** "105,086" -> "105K": the watermark the mock draws behind the hero. */
internal fun homeWatermark(count: Long): String? {
    if (count <= 0) return null
    return if (count >= 1000) "${count / 1000}K" else count.toString()
}

/**
 * The hero: one dark card inset 18dp from the page edges, radius 20dp, 232dp tall in the mock, with
 * the wordmark at the start, three round controls at the end, the offline badge, the greeting, the
 * count, the ECG and the two pills. The search field is drawn by the screen directly under it.
 */
@Composable
internal fun HomeHeroCard(
    tokens: DdTokens,
    ar: Boolean,
    greeting: String,
    /** Null until the disk has been read: the badge says nothing rather than guessing. */
    packState: com.younes.pharmadex.data.PackState?,
    onOpenNotifications: () -> Unit,
    onOpenSaved: () -> Unit,
    onCycleLanguage: () -> Unit,
    selectedCategory: String?,
    availableOnly: Boolean,
    onSelectCategory: (String?) -> Unit,
    onToggleAvailability: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 2.dp)
            .clip(shape)
            .background(HeroMeshBase)
            .drawBehind { drawHeroMesh(rtl) }
            .border(1.dp, HeroMeshBorder, shape)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp)
            .testTag("home-hero"),
    ) {
        // No watermark and no count anywhere on the hero (his correction, 31 Dec 2026): the number
        // is gone from the home screen entirely. The capsule art and the greeting carry this space
        // now, which is why the card closes up rather than leaving an empty corner.
        // The capsule art the mock floats on the end side, half out of the card's padding.
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.img_hero_capsule),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(104.dp)
                .offset(x = 14.dp, y = 4.dp),
        )

        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HomeWordmark(tokens, ar)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // The mock's three controls, left to right: bell with its dot, the moon, EN. In a
                    // right-to-left row the first child sits rightmost, so this order is the mirror
                    // of the drawing. The bookmark is not one of Home's header controls.
                    HeroCircle(
                        icon = null,
                        label = if (ar) "EN" else "ع",
                        contentDescription = if (ar) "English" else "العربية",
                        onClick = onCycleLanguage,
                    )
                    HeroCircle(
                        icon = null,
                        label = null,
                        contentDescription = if (ar) "الوضع الليلي" else "Dark mode",
                        onClick = {
                            com.younes.pharmadex.ui.theme.AppThemeState.mode =
                                if (com.younes.pharmadex.ui.theme.AppThemeState.mode ==
                                    com.younes.pharmadex.ui.theme.ThemeMode.DARK
                                ) com.younes.pharmadex.ui.theme.ThemeMode.LIGHT
                                else com.younes.pharmadex.ui.theme.ThemeMode.DARK
                        },
                        moon = true,
                    )
                    HeroCircle(PdIcons.Bell, if (ar) "الإشعارات" else "Notifications", onOpenNotifications)
                }
            }
            Spacer(Modifier.height(12.dp))
            // The offline badge states what the phone actually holds, in three states: ready, never
            // downloaded, and present but will not open. The third is not the second - one of them a
            // download fixes and the other it does not (owner, 30 Dec 2026).
            // PackStates.of is the one place that reads the pack off the disk, so the badge and the
            // count cannot disagree with the settings screen or with each other.
            val state = packState
            val ready = state?.usable == true
            val wontOpen = state != null && state.installed && !state.usable
            val ink = when {
                ready -> Color(0xFF34D399)
                wontOpen -> Color(0xFFF87171)
                else -> Color(0xFFF59E0B)
            }
            if (state != null) Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(ink.copy(alpha = 0.14f))
                    .border(1.dp, ink.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(ink))
                Text(
                    text = when {
                        ready -> if (ar) "أوفلاين · قاعدة الأدوية جاهزة" else "Offline · Catalog ready"
                        wontOpen ->
                            if (ar) "أوفلاين · قاعدة الأدوية موجودة ومش بتفتح" else "Offline · Catalog present, will not open"
                        else ->
                            if (ar) "أوفلاين · قاعدة الأدوية لسه ما نزلتش" else "Offline · Catalog not downloaded yet"
                    },
                    style = ddSt(
                        10f,
                        FontWeight.ExtraBold,
                        when {
                            ready -> Color(0xFF6EE7B7)
                            wontOpen -> Color(0xFFFCA5A5)
                            else -> Color(0xFFFCD34D)
                        },
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = greeting,
                style = ddSt(21f, FontWeight.Black, Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // The count line is gone (owner, 30 Dec 2026): he does not want the number on the home
            // screen at all. The faint "105K" behind the hero stays - it is a texture, not a figure
            // anyone reads. The 12dp below is the gap the greeting already had to the pills, so the
            // card closes up instead of leaving a hole where the line was.
            Spacer(Modifier.height(12.dp))
            // Last row: the ECG at the start and the two pills at the end, as the mock sets them.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                com.younes.pharmadex.ui.components.FusionHeroEcgWave(modifier = Modifier.width(96.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SearchSectionDropdown(
                        selectedCategory = selectedCategory,
                        arabic = ar,
                        tokens = tokens,
                        onSelect = onSelectCategory,
                    )
                    com.younes.pharmadex.ui.components.FusionAvailableOnlyPill(
                        selected = availableOnly,
                        arabic = ar,
                        onClick = onToggleAvailability,
                        label = if (ar) "المنتج فقط" else "Product only",
                    )
                }
            }
        }
    }
}

/** The real number of tools and sections the hub lists, so the header cannot overstate it. */
internal fun homeToolCount(ar: Boolean): Int = toolCards(ar, null, null, null).size

/** "105,086" -> 105086L, so the watermark is derived from the number the screen actually shows. */
private fun countNumber(text: String): Long =
    text.filter { it.isDigit() }.toLongOrNull() ?: 0L

@Composable
private fun HeroCircle(
    icon: ImageVector?,
    contentDescription: String?,
    onClick: () -> Unit,
    label: String? = null,
    /** Draws the crescent the mock puts in the middle control instead of a glyph. */
    moon: Boolean = false,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            // A real crescent glyph, not two discs: one filled path at the bell's optical size and
            // in the same ink, so the two icons read as one family.
            // A real icon that follows the mode, as every app does: a crescent while the app is
            // light, a sun while it is dark, both at the bell's optical size and in its ink.
            moon -> androidx.compose.foundation.Canvas(Modifier.size(17.dp)) {
                if (com.younes.pharmadex.ui.theme.AppThemeState.isDark) {
                    val c = center
                    val core = size.minDimension * 0.20f
                    drawCircle(Color.White, radius = core, center = c)
                    val inner = core * 1.70f
                    val outer = size.minDimension * 0.48f
                    for (i in 0 until 8) {
                        val a = Math.toRadians((i * 45).toDouble())
                        val dx = kotlin.math.cos(a).toFloat()
                        val dy = kotlin.math.sin(a).toFloat()
                        drawLine(
                            color = Color.White,
                            start = androidx.compose.ui.geometry.Offset(c.x + dx * inner, c.y + dy * inner),
                            end = androidx.compose.ui.geometry.Offset(c.x + dx * outer, c.y + dy * outer),
                            strokeWidth = size.minDimension * 0.11f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                } else {
                    // A crescent centred by construction: one disc with a second taken out of it,
                    // both placed from the canvas centre, so the glyph sits on the same optical
                    // centre as the bell's 17dp icon at any density. The hand-written path it
                    // replaces had its ink off that centre, which is what he saw as the control
                    // sitting up and to the left of the row (his report, 30 Dec 2026).
                    val r = size.minDimension * 0.44f
                    val disc = Path().apply {
                        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
                    }
                    val biteR = r * 0.86f
                    val bx = center.x + r * 0.52f
                    val by = center.y - r * 0.30f
                    val bite = Path().apply {
                        addOval(Rect(bx - biteR, by - biteR, bx + biteR, by + biteR))
                    }
                    val crescent = Path().apply { op(disc, bite, PathOperation.Difference) }
                    drawPath(crescent, Color.White)
                }
            }
            icon != null -> PdIcon(icon, contentDescription, Color.White, size = 17.dp)
            else -> Text(label.orEmpty(), style = ddSt(11f, FontWeight.Black, Color.White))
        }
    }
}

/**
 * "نتائج البحث" with the count pill beside it, as the mock draws it: the title at the start and the
 * pill at the end, 4dp above the first card.
 */
@Composable
internal fun HomeResultsHeader(
    count: Int,
    ar: Boolean,
    modifier: Modifier = Modifier,
) {
    val fc = fusionColors()
    Row(
        modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (ar) "نتائج البحث" else "Search results",
            style = ddSt(15f, FontWeight.ExtraBold, fc.ink),
            maxLines = 1,
        )
        if (count > 0) {
            Text(
                text = if (ar) "$count صنف" else "$count items",
                style = ddSt(11f, FontWeight.Bold, fc.sky),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(fc.skySoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                maxLines = 1,
            )
        }
    }
}

/**
 * The "الأكثر استخداماً" card the mock puts under the results: a dark photo card, 20dp radius,
 * 96dp tall, that opens the dose calculator. It carries no figures - the mock's own card shows none.
 */
@Composable
internal fun HomeCalcBanner(
    ar: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF1C2029), Color(0xFF111318))))
            .clickable(onClick = onOpen)
            .testTag("home-calc-banner"),
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.avatar_pharmacist_03),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE6111318), Color(0x99111318))
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = if (ar) "الأكثر استخداماً" else "Most used",
                style = ddSt(9.5f, FontWeight.ExtraBold, Color(0xFF6EE7B7)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (ar) "حاسبة الجرعات السريعة" else "Quick dose calculator",
                style = ddSt(15f, FontWeight.Black, Color.White),
                maxLines = 1,
            )
            Text(
                text = if (ar) "حساب دقيق للجرعة حسب الوزن والعمر وتعديل الكلى"
                else "Dose by weight and age, with the renal adjustment",
                style = ddSt(10.5f, FontWeight.SemiBold, Color(0xFFCBD5E1)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The three quick-tool cards' colours, taken from the logo itself (his note, 31 Dec 2026): the
 * wordmark PNGs in the repo carry one ramp - teal, sky, blue, violet, magenta - and each card is a
 * slice of it, on the hero's own construction: one base, four soft glows, a 1dp white border at 15%.
 *
 * The base is lighter than the hero's #0B152A and the glows sit at 72%: that is the level he picked
 * when he asked for the cards to read lighter («خلي الالوان اخف شويه»). White text measures 15.86:1
 * on this base and the muted #CBD5E1 measures 10.68:1, so every line on all three cards clears 4.5.
 */
private val ToolMeshBase = Color(0xFF16223A)
private val ToolMeshBorder = Color(0x26FFFFFF)

/** The dose card: the ramp's first leg, teal to sky. */
private val ToolGlowDose1 = Color(0xB803DAD2)
private val ToolGlowDose2 = Color(0xB80F93D6)
private val ToolGlowDose3 = Color(0xB808B8D2)
private val ToolGlowDose4 = Color(0xB8126E76)

/** The interactions card: the middle leg, blue to violet. */
private val ToolGlowInter1 = Color(0xB83551E2)
private val ToolGlowInter2 = Color(0xB88D1BD5)
private val ToolGlowInter3 = Color(0xB8542ED4)
private val ToolGlowInter4 = Color(0xB8362482)

/** The prescription card: the last leg, violet to magenta. */
private val ToolGlowRx1 = Color(0xB88D1BD5)
private val ToolGlowRx2 = Color(0xB8E2108B)
private val ToolGlowRx3 = Color(0xB8F70C7E)
private val ToolGlowRx4 = Color(0xB8C517BD)

/** The ink on the three cards. One ink for one surface, so the set cannot drift apart. */
private val ToolInk = Color.White
private val ToolInkSoft = Color(0xFFCBD5E1)

/**
 * One type scale for the three cards (his note, 31 Dec 2026: the set did not share a scale).
 *
 * The sizes are the app's own, and where two cards disagreed the one used more wins: the title was
 * 13.5 on two cards and 12 on the interactions card, so 13.5 is the title. The subtitle was already
 * 9.5 SemiBold on all three. The figure and the tag keep their own steps, because the other two
 * cards have no figure and the tags sit inside the interactions card only.
 */
private const val ToolTitleSize = 13.5f
private const val ToolTitleLh = 18f
private const val ToolSubSize = 9.5f
private const val ToolSubLh = 13f
private const val ToolFigureSize = 24f
private const val ToolFigureLh = 27f
private const val ToolTagSize = 8.5f
private const val ToolChipSize = 9f

/**
 * The quick tools as the mock sets them: two large cards on the first row, three small tiles on the
 * second. The first card takes the dark treatment and the second the brand gradient; the rest keep
 * the sheet's white tile. No figure is drawn that the app does not hold.
 */
@Composable
internal fun HomeToolsMixed(
    tools: List<DdTool>,
    tokens: DdTokens,
    ar: Boolean,
) {
    if (tools.isEmpty()) return
    val fc = fusionColors()
    // Match 01_home.png asymmetric Bento:
    // Start column: stacked cyan-gradient (Dose) + dark obsidian (Rx);
    // End column: tall white Interactions card with obsidian header, 510K stat, severity bar & pills;
    // Bottom row: 3 small white tiles (LASA, Alternatives, Storage) with colored dot & 3D icon.
    val interactionsTool = tools.firstOrNull { it.tag.contains("inter") || it.title.contains("تداخل") || it.title.contains("Inter", true) } ?: tools.first()
    // Picked by identity, never by position: taking the list's second element put البدائل in the
    // dark prescription card, which is what his frame showed.
    val doseTool = tools.firstOrNull { it.tag == "pd-tool-dose" }
    val rxTool = tools.firstOrNull { it.tag == "pd-tool-rx" }
    // The mock's tile order, left to right: التخزين، البدائل، تنبيه التشابه.
    val small = listOf("pd-tool-storage", "pd-tool-alternatives", "pd-tool-lasa")
        .mapNotNull { tag -> tools.firstOrNull { it.tag == tag } }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Start column (right in RTL): stacked Dose (cyan gradient) + Rx (obsidian dark)
            if (doseTool != null || rxTool != null) {
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (doseTool != null) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                // The logo's first leg - teal to sky - on the hero's construction
                                // (his note, 31 Dec 2026). Dark now, so the ink is white: 15.86:1
                                // on the base and 10.68:1 for the muted line under it.
                                .drawBehind { drawToolMesh(ar, ToolMesh.DOSE) }
                                .border(1.dp, ToolMeshBorder, RoundedCornerShape(20.dp))
                                .clickable(onClick = doseTool.onClick)
                                .then(if (doseTool.tag.isNotEmpty()) Modifier.testTag(doseTool.tag) else Modifier),
                        ) {
                            doseTool.artRes?.let { art ->
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(art),
                                    contentDescription = null,
                                    alpha = 0.20f,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(64.dp)
                                        .offset(x = 6.dp, y = 6.dp),
                                )
                            }
                            Column(
                                Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(ToolInk.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                                ) {
                                    Text(
                                        text = if (ar) "قاعدة الجرعات" else "Dose rules",
                                        style = ddSt(ToolChipSize, FontWeight.ExtraBold, ToolInk),
                                        maxLines = 1,
                                    )
                                }
                                Column {
                                    Text(
                                        text = doseTool.title,
                                        style = ddSt(ToolTitleSize, FontWeight.Black, ToolInk, lh = ToolTitleLh),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = doseTool.sub,
                                        style = ddSt(ToolSubSize, FontWeight.SemiBold, ToolInkSoft, lh = ToolSubLh),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    if (rxTool != null) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .drawBehind { drawToolMesh(ar, ToolMesh.RX) }
                                .border(1.dp, ToolMeshBorder, RoundedCornerShape(20.dp))
                                .clickable(onClick = rxTool.onClick)
                                .then(if (rxTool.tag.isNotEmpty()) Modifier.testTag(rxTool.tag) else Modifier),
                        ) {
                            rxTool.artRes?.let { art ->
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(art),
                                    contentDescription = null,
                                    alpha = 0.22f,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(62.dp)
                                        .offset(x = 6.dp, y = 6.dp),
                                )
                            }
                            Column(
                                Modifier.fillMaxSize().padding(12.dp),
                                // The EGP badge is gone (his note, 31 Dec 2026): the card has one
                                // line of type at its foot and nothing above it, so the block sits at
                                // the bottom instead of being pushed to the top by the gap the badge
                                // used to hold open.
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                Text(
                                    text = rxTool.title,
                                    style = ddSt(ToolTitleSize, FontWeight.Black, ToolInk, lh = ToolTitleLh),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = rxTool.sub,
                                    style = ddSt(ToolSubSize, FontWeight.SemiBold, ToolInkSoft, lh = ToolSubLh),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // End column (left in RTL): Tall Interactions card with dark header + severity bar + 3 pills
            val tallShape = RoundedCornerShape(20.dp)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(tallShape)
                    // A light indigo wash instead of white (his ask, 31 Dec 2026): light, so it is
                    // still the quiet card beside the dose gradient, and far enough from white to
                    // read as its own surface. #E4E7FB is the interactions accent #6366F1 laid over
                    // white at about 9%; ink #111318 measures 15.15 to 1 on it and the secondary grey
                    // #525866 measures 5.81 to 1, both well past 4.5. Against white it is 1.23 to 1,
                    // which is what makes the two tiles read as a pair without matching.
                    .drawBehind { drawToolMesh(ar, ToolMesh.INTERACTIONS) }
                    .border(1.dp, ToolMeshBorder, tallShape)
                    .clickable(onClick = interactionsTool.onClick)
                    .then(if (interactionsTool.tag.isNotEmpty()) Modifier.testTag(interactionsTool.tag) else Modifier),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        // No strip of its own any more: the card is one surface, and a darker band
                        // across the top would cut the mesh in half.
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    interactionsTool.artRes?.let { art ->
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(art),
                            contentDescription = null,
                            alpha = 0.35f,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(32.dp),
                        )
                    }
                    Text(
                        text = interactionsTool.title,
                        style = ddSt(ToolTitleSize, FontWeight.Black, ToolInk, lh = ToolTitleLh),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "510K",
                            style = ddSt(ToolFigureSize, FontWeight.Black, ToolInk, lh = ToolFigureLh),
                            maxLines = 1,
                        )
                        Text(
                            text = if (ar) "تفاعل دوائي مصنّف سريرياً" else "Clinically graded pairs",
                            style = ddSt(ToolSubSize, FontWeight.SemiBold, ToolInkSoft, lh = ToolSubLh),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // 3-segment severity bar (rose / amber / mint)
                    Row(
                        Modifier.fillMaxWidth().height(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(fc.rose))
                        Box(Modifier.weight(1.2f).fillMaxHeight().clip(CircleShape).background(Color(0xFFF59E0B)))
                        Box(Modifier.weight(0.8f).fillMaxHeight().clip(CircleShape).background(fc.mint))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (ar) "فحص فوري لزوج أدوية" else "Instant drug-pair check",
                        style = ddSt(ToolSubSize, FontWeight.SemiBold, ToolInkSoft, lh = ToolSubLh),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            (if (ar) "عالي" else "High") to fc.rose,
                            (if (ar) "متوسط" else "Mod") to Color(0xFF0EA5E9),
                            (if (ar) "خفيف" else "Mild") to ToolInkSoft,
                        ).forEach { (lbl, col) ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(col.copy(alpha = 0.18f))
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, style = ddSt(ToolTagSize, FontWeight.ExtraBold, col), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (small.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                small.take(3).forEach { tool ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 96.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(fc.glassSolid)
                            .border(1.dp, fc.glassBorder, RoundedCornerShape(18.dp))
                            .clickable(onClick = tool.onClick)
                            .then(if (tool.tag.isNotEmpty()) Modifier.testTag(tool.tag) else Modifier),
                    ) {
                        tool.artRes?.let { art ->
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(art),
                                contentDescription = null,
                                alpha = 0.30f,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(46.dp)
                                    .offset(x = 6.dp, y = 6.dp),
                            )
                        }
                        Column(
                            Modifier.fillMaxSize().padding(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tool.accent)
                                    .align(Alignment.End)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = tool.title,
                                style = ddSt(12f, FontWeight.Black, fc.ink),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tool.sub,
                                style = ddSt(9.5f, FontWeight.SemiBold, fc.ink3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (small.size < 3) repeat(3 - small.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * The mock's refine control: a 40dp obsidian circle at the end of the search field with two white
 * slider lines, and a sky count when filters are on.
 */
@Composable
internal fun HomeFilterCircle(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = activeCount > 0
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF0284C7) else Color(0xFF111318))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("home-search-filter"),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.8.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.32f), androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.32f), strokeWidth = stroke.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(Color.White, radius = 2.4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.32f))
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.70f), androidx.compose.ui.geometry.Offset(w * 0.88f, h * 0.70f), strokeWidth = stroke.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(Color.White, radius = 2.4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.70f))
        }
        if (active) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0EA5E9)),
                contentAlignment = Alignment.Center,
            ) {
                Text(activeCount.toString(), style = ddSt(8f, FontWeight.Black, Color.White), maxLines = 1)
            }
        }
    }
}
