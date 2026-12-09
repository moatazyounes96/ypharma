package com.younes.ypharma.ui.screens2

import android.os.Build

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.HomeSlideDebug
import com.younes.ypharma.L10n
import com.younes.ypharma.SearchHit
import com.younes.ypharma.data.CategoryInfo
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Redesigned Home Screen
 * - Search entry with clear placeholder and scan shortcut
 * - Category browsing reflecting the cloud database (EDA categories + live row counts)
 * - Recent / Saved search items
 * - Quick tools with honest source states
 */
@Composable
fun HomeScreen(
    arabic: Boolean = false,
    recents: List<SearchHit>? = null,
    queries: List<String> = emptyList(),
    onOpenQuery: (String) -> Unit = {},
    onClearRecents: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onSelectCategory: (String) -> Unit = {},
    onTool: (String) -> Unit = {},
    /** A slider card's target: feature:<name> or category:<slug>. The route lives in the host. */
    onOpenTarget: (String) -> Unit = {},
    onOpenHit: (SearchHit) -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onCycleLanguage: () -> Unit = {},
    onOpenSaved: () -> Unit = {}
) {
    var categories by remember { mutableStateOf(CloudCatalogRepository.knownCategories) }

    // Fetch live counts in parallel on load
    LaunchedEffect(Unit) {
        categories = coroutineScope {
            categories.map { cat ->
                async {
                    val count = CloudCatalogRepository.fetchCategoryCount(cat.id)
                    cat.copy(count = count)
                }
            }.awaitAll()
        }
    }

    val theme = LocalAppTheme.current

    Column(Modifier.fillMaxSize().background(theme.bgPage)) {
        YpHeader(home = true) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: saved drugs. The bookmark on a drug page writes into Recents.saved; this is
                // the way back into that list, so a saved drug is no longer a dead end.
                Box(Modifier.width(64.dp), contentAlignment = Alignment.CenterStart) {
                    YpHeaderIconButton(
                        icon = YpIcons.Bookmark,
                        contentDescription = if (arabic) "الأدوية المحفوظة" else "Saved drugs",
                        onClick = onOpenSaved
                    )
                }

                // Center: Wordmark ypharma horizontally centered
                Box(
                    Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    YpWordmark(sizeSp = 24f, onNavy = true)
                }

                // Right: Single language option toggle pill (not both side-by-side)
                Box(
                    Modifier.width(64.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    YpLanguagePill(enActive = !arabic, onClick = onCycleLanguage)
                }
            }
            Spacer(Modifier.height(YpSpace.S18))
            Text(
                text = if (arabic) "عن ماذا تبحث؟" else "What are you looking for?",
                style = if (arabic) YpType.ScreenTitle.ar().copy(fontWeight = FontWeight.W700, color = Color.White)
                else YpType.ScreenTitle.copy(fontWeight = FontWeight.W700, color = Color.White)
            )
            Spacer(Modifier.height(YpSpace.S16))
            YpSearchFieldHome(
                value = "",
                placeholder = if (arabic) "اسم الدواء، المادة الفعالة، أو الاسم التجاري..."
                else "Trade name, active substance or Arabic name...",
                onValueChange = {},
                onActivate = onOpenSearch
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            Spacer(Modifier.height(YpSpace.S16))

            HomeSlideSection(arabic = arabic, onOpenTarget = onOpenTarget)

            Spacer(Modifier.height(YpSpace.S10))

            // RECENT / SAVED ITEMS SECTION
            if (arabic && !recents.isNullOrEmpty()) {
                // Recents saved before Arabic names were stored: look the Arabic name up once and keep it.
                LaunchedEffect(recents.map { it.id }) {
                    recents.filter { it.nameAr.isNullOrBlank() && it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }.forEach { h ->
                        // A recent pushed since the cutover carries its product_id, so the name comes
                        // from the new api; an older entry only has the numeric id and keeps the old read.
                        val n = if (h.productId != null) {
                            try { com.younes.ypharma.data.v3.YpCatalog.nameOf(h.productId)?.second } catch (_: Exception) { null }
                        } else {
                            val res = try { com.younes.ypharma.data.CloudCatalogRepository.fetchPackageDetail(h.subtitle.ifBlank { "drugs" }, h.entityId, null) } catch (_: Exception) { null }
                            (res as? com.younes.ypharma.data.Resource.Success)?.data?.tradeNameAr
                        }
                        if (!n.isNullOrBlank()) com.younes.ypharma.Recents.setArabicName(h.id, n)
                    }
                }
            }
            if (!recents.isNullOrEmpty() || queries.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        text = if (arabic) "عمليات البحث الأخيرة" else "RECENT SEARCHES",
                        style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (arabic) "مسح" else "Clear",
                        style = (if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel).copy(color = theme.accent),
                        modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).clickable(onClick = onClearRecents).padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(YpSpace.S8))
                if (queries.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                        queries.forEach { q ->
                            Text(
                                text = q,
                                style = (if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel).copy(color = theme.textMain),
                                modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(theme.bgCard)
                                    .border(1.dp, theme.borderCard, androidx.compose.foundation.shape.RoundedCornerShape(50))
                                    .clickable { onOpenQuery(q) }.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                }
                recents.orEmpty().forEach { hit ->
                    // The category label is UI text, so it is Arabic in Arabic mode even when the item has
                    // no Arabic name yet: a Latin drug name is data, an English category label is not.
                    val catLabel = com.younes.ypharma.categoryLabelAr(hit.subtitle)
                    val arabicHit = arabic && !hit.nameAr.isNullOrBlank()
                    // English mode printed the raw code ("drugs") where the Arabic mode printed a label.
                    // Both languages come from the one table now, and a subtitle that is not a department
                    // is left exactly as it is.
                    val enLabel = com.younes.ypharma.CategoryLabels.categoryLabelEn(hit.subtitle)
                    YpListRow(
                        if (arabicHit) hit.nameAr!! else hit.name,
                        if (arabic) catLabel else enLabel.ifBlank { hit.subtitle },
                        null, null, { onOpenHit(hit) }
                    )
                    Spacer(Modifier.height(YpSpace.S8))
                }
                Spacer(Modifier.height(YpSpace.S10))
            }

            // CLINICAL QUICK TOOLS
            Text(
                text = if (arabic) "الأدوات السريعة" else "QUICK TOOLS",
                style = if (arabic) YpType.SectionLabel.ar() else YpType.SectionLabel
            )
            Spacer(Modifier.height(YpSpace.S8))
            val toolLang = AppSettings.language
            val tools = listOf(
                "tool_dose" to Triple(YpIcons.Calculator, ToolTint.Green, "dose"),
                "tool_interactions" to Triple(YpIcons.Interactions, ToolTint.Green, "interact"),
                // LASA alerts, Controlled schedules and Storage have no screen of their own yet, so they are not listed.
                "tool_alternatives" to Triple(YpIcons.SwapArrows, ToolTint.Green, "alternatives"),
                "tool_lookalike" to Triple(YpIcons.WarningTriangle, ToolTint.Green, "lasa"),
                "tool_storage" to Triple(YpIcons.Thermometer, ToolTint.Green, "storage"),
            )
            tools.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                    rowItems.forEach { (key, meta) ->
                        val (title, sub) = L10n.pair(key, toolLang)
                        YpToolCard(meta.first, meta.second, title, sub.orEmpty(), { onTool(meta.third) }, Modifier.weight(1f).fillMaxHeight(), arabic = arabic)
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(YpSpace.S10))
            }

            // trailing room so the last card clears the bottom bar when scrolled to the end
            Spacer(Modifier.height(YpSpace.S24))
        }

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}

// ---------------------------------------------------------------------------------------------
// HOME SLIDER
// The four fixed category cards are now an admin-managed slider: the admin platform owns the
// home_slides table (see docs/home-slides/ADMIN-CONTRACT.md), the app only reads it. Two cards are
// visible at a time and the rail snaps one card per gesture, so the gesture is a slide.
// ---------------------------------------------------------------------------------------------

/**
 * True under Robolectric, which is where the visual-review screenshots run. The slider is a network
 * read plus image requests, and neither has anywhere to go there: the request hangs on a placeholder
 * host, keeps the app from going idle, and leaks into the next test in the same JVM, which showed up as
 * AppNotIdleException on every screen after the home shot. The slider is proved on the emulator
 * instead, against real data, so the screenshots here render the page without it.
 */
private val robolectricRuntime: Boolean =
    Build.FINGERPRINT?.equals("robolectric", ignoreCase = true) == true

@Composable
private fun HomeSlideSection(arabic: Boolean, onOpenTarget: (String) -> Unit) {
    var slides by remember { mutableStateOf<List<CloudCatalogRepository.HomeSlide>?>(null) }
    LaunchedEffect(Unit) {
        slides = if (HomeSlideDebug.variant == "empty" || robolectricRuntime) emptyList()
        else try { CloudCatalogRepository.fetchHomeSlides() } catch (_: Exception) { emptyList() }
    }
    val list = slides ?: return
    if (list.isEmpty()) return   // an empty (or fully hidden) table hides the section instead of leaving a gap
    // No header and no badge (main, 20:31): the four cards say what they are, and the categories
    // header that used to sit here named the wrong thing. A wrong header costs more than none.
    Spacer(Modifier.height(YpSpace.S10))
    HomeSlideRail(list, arabic, onOpenTarget)
}

/** Lets a child paint across the screen's horizontal padding, for the full-bleed slide option. */
private fun Modifier.fullBleed(): Modifier = layout { measurable, constraints ->
    val pad = YpSpace.ScreenPadding.roundToPx()
    val wide = constraints.copy(
        minWidth = constraints.maxWidth + 2 * pad,
        maxWidth = constraints.maxWidth + 2 * pad
    )
    val placeable = measurable.measure(wide)
    layout(placeable.width - 2 * pad, placeable.height) { placeable.place(-pad, 0) }
}

@Composable
private fun HomeSlideRail(
    slides: List<CloudCatalogRepository.HomeSlide>,
    arabic: Boolean,
    onOpenTarget: (String) -> Unit
) {
    val state = rememberLazyListState()
    // Moa, 23:36: one slide across the full width, flipping by itself every four seconds and wrapping
    // from the last card back to the first. It stops while a finger is down and starts again four
    // seconds after the finger lifts, and a hand swipe and a tap work as they always did. No page dots:
    // the card says what it is and the row below it is untouched.
    var touching by remember { mutableStateOf(false) }
    LaunchedEffect(slides.size, touching) {
        // Never under Robolectric: an auto-advancing loop keeps a screenshot test from ever going
        // idle. The rail is not even drawn there (the slide list is emptied for that runtime).
        if (touching || slides.size < 2 || robolectricRuntime) return@LaunchedEffect
        while (true) {
            delay(4000)
            state.animateScrollToItem((state.firstVisibleItemIndex + 1) % slides.size)
        }
    }
    // The full-bleed option (Moa asked for "full width"): the card starts at the screen edge instead
    // of inside the page padding. It is a frames-only variant until he answers, so the shipped
    // default stays exactly as the approved sample.
    val bleed = HomeSlideDebug.variant == "bleed"
    BoxWithConstraints(if (bleed) Modifier.fillMaxWidth().fullBleed() else Modifier.fillMaxWidth()) {
        val gap = YpSpace.S10
        // One card fills the rail, so there is no second card to peek at and the "wide" frames-only
        // variant is the same width as the default now.
        val cardWidth: Dp = maxWidth
        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(gap),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
            modifier = Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    touching = true
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.changes.none { it.pressed }) break
                    }
                    touching = false
                }
            }
        ) {
            items(slides, key = { it.id }) { slide ->
                HomeSlideCard(slide, arabic, cardWidth) {
                    // An unknown or empty target does nothing at all: no dead navigation, no crash.
                    slide.target?.takeIf { it.isNotBlank() }?.let(onOpenTarget)
                }
            }
        }
    }
}

@Composable
private fun HomeSlideCard(
    slide: CloudCatalogRepository.HomeSlide,
    arabic: Boolean,
    width: Dp,
    onClick: () -> Unit
) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    val shape = RoundedCornerShape(YpRadius.Card)
    val title = if (arabic) slide.titleAr.ifBlank { slide.titleEn } else slide.titleEn.ifBlank { slide.titleAr }
    // The body never crosses languages: an English card with no body_en shows no body line rather than
    // the Arabic one. The title may fall back, because a blank title is worse than a translated one.
    val body = if (arabic) slide.bodyAr else slide.bodyEn
    val imageUrl = slide.imageUrl
    // Coil owns the pipeline (memory + disk cache, cancellation when the card scrolls away). While
    // the image is loading, or if it fails, the card renders the plain layout rather than white
    // text on nothing.
    val painter = rememberAsyncImagePainter(model = imageUrl)
    val onImage = imageUrl != null && painter.state is AsyncImagePainter.State.Success

    Box(
        Modifier
            .width(width)
            .height(152.dp)
            .clip(shape)
            .background(if (onImage) YpColor.SurfaceSubtle else YpColor.Surface)
            .then(
                if (theme.isGlass || theme.isDark) Modifier.border(1.dp, theme.borderCard, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        // The image is drawn whatever its state. Coil starts the request when the painter is drawn,
        // so gating the Image on State.Success meant the request never started and every card stayed
        // a white box (run 48143169860, four cards with the photo area blank). An empty or failed
        // painter draws nothing, and the card keeps its plain layout underneath.
        if (imageUrl != null) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        if (onImage) {
            // The text sits on the photo, so it carries its own scrim to stay readable on a bright image.
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)))
                )
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(YpSpace.CardPadding)
        ) {
            Text(
                text = title,
                style = (if (arabic) YpType.BodyStrong16.ar() else YpType.BodyStrong16)
                    .copy(color = if (onImage) Color.White else YpColor.Text),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!body.isNullOrBlank()) {
                Spacer(Modifier.height(YpSpace.S2))
                Text(
                    text = body,
                    style = (if (arabic) YpType.Caption.ar() else YpType.Caption)
                        .copy(color = if (onImage) Color.White.copy(alpha = 0.88f) else YpColor.Mint),
                    // Three lines, not two: the body is the owner's own sentence and it was being cut
                    // mid-word ("...by weight and concentration, in..."). The words are never
                    // shortened; the card gives them the room to finish.
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
