package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.FusionObsidianCard
import com.younes.pharmadex.ui.components.FusionPriceSpreadBars
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.components.FusionTrailingPill
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Alternatives, read from the catalog instead of drawn from fixtures.
 *
 * The old version of this screen rendered approved reference artwork with invented brand names and
 * printed "Sample content for design only" under it, which is a dead end dressed as a feature. It now
 * does the real thing: pick a drug, and it lists the products the catalog holds on the same active
 * ingredient, each with its own strength and form. Strength is never hidden, because a different
 * strength is not a substitute, and the screen says so in words rather than implying equivalence.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec and mockup: the unified curved header, the same four-theme
 * tokens as the drug details, home and settings redesigns, the -12 degree watermark behind the search
 * card, the reference strip for the picked medicine, and a price-ordered list of peers. The search,
 * the lookups and the equivalence sentence are exactly the ones this screen already made.
 */
/** Test-only: the frames render real rows without a network. Null in the app. */
internal var AlternativesHitsOverride: List<SearchIdxRow>? = null
internal var AlternativesPeersOverride: List<CloudCatalogRepository.AltRow>? = null
internal var AlternativesPickedOverride: SearchIdxRow? = null
/** Test-only: the ATC list to show instead of calling the function. Null means call it. */
internal var AlternativesAtcOverride: CloudCatalogRepository.AtcAlternatives? = null

@Composable
fun AlternativesScreen(
    arabic: Boolean = false,
    // Opened from a medicine's own page: the product arrives with the route, so the page starts on
    // it instead of asking for a name the person just tapped (owner, 24 Dec 2026).
    initialRowNo: Long = 0L,
    initialCategory: String = "drugs",
    initialProductId: String? = null,
    initialName: String? = null,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenDetail: (Long, String) -> Unit = { _, _ -> },
    onOpenDetailWithId: ((Long, String, String?) -> Unit)? = null
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var query by remember { mutableStateOf(initialName.orEmpty()) }
    var hits by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var hitsFailed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(AlternativesPickedOverride) }
    var peers by remember { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
    var peersFailed by remember { mutableStateOf(false) }
    // The product itself is not a row of the medicines pack on this phone. Not a failed read and not
    // an answer of none: the screen says so in those words (QA round on 1.0.177, 26 Dec 2026).
    var peersReferenceMissing by remember { mutableStateOf(false) }
    // True when this product carries neither an ATC code nor an ingredient: there is nothing to
    // compare it on, which is neither a failed read nor an answer of none.
    var peersNoBasis by remember { mutableStateOf(false) }
    // What the pack can compare on, so the screen can name the missing piece instead of denying both.
    var peerBasis by remember { mutableStateOf<com.younes.pharmadex.data.LocalDetail.AltBasis?>(null) }
    // The two fields the owner approved (24 Dec 2026): what the list is grouped by, and how it is
    // ordered. Both start on the answer that needs no choice: the same combination, closest first.
    var altClass by remember { mutableStateOf(com.younes.pharmadex.data.LocalDetail.AltClass.COMBINATION) }
    var altSort by remember { mutableStateOf(com.younes.pharmadex.data.LocalDetail.AltSort.CLOSEST) }
    var altCounts by remember { mutableStateOf<Map<com.younes.pharmadex.data.LocalDetail.AltClass, Int>>(emptyMap()) }
    var refStrength by remember { mutableStateOf<String?>(null) }
    var atcNames by remember { mutableStateOf<Map<com.younes.pharmadex.data.LocalDetail.AltClass, Pair<String?, String?>>>(emptyMap()) }
    var peersLoading by remember { mutableStateOf(false) }
    var peersLoaded by remember { mutableStateOf(false) }
    var atc by remember { mutableStateOf<CloudCatalogRepository.AtcAlternatives?>(null) }
    var atcLoading by remember { mutableStateOf(false) }
    var atcLoaded by remember { mutableStateOf(false) }
    var atcFailed by remember { mutableStateOf(false) }

    LaunchedEffect(query, picked) {
        if (picked != null) return@LaunchedEffect
        val ov = AlternativesHitsOverride
        if (ov != null) { hits = ov; loading = false; return@LaunchedEffect }
        if (query.trim().length < 2) { hits = emptyList(); loading = false; return@LaunchedEffect }
        loading = true
        delay(300)
        // Any department: a biological product's alternatives are biological products, and the
        // picker used to ask for "drugs" only, so it could never find them (M-14).
        val r = loadCatalogResults(query.trim(), null, localContext = ctx)
        hitsFailed = r !is Resource.Success
        hits = if (r is Resource.Success) r.data.take(20) else emptyList()
        // The tapped product is the answer, not the first row that happens to share its name.
        if (picked == null && !initialName.isNullOrBlank() && hits.isNotEmpty()) {
            picked = hits.firstOrNull { !initialProductId.isNullOrBlank() && it.productId == initialProductId }
                ?: hits.firstOrNull { initialRowNo != 0L && it.rowNo == initialRowNo }
                ?: hits.firstOrNull()
        }
        loading = false
    }
    LaunchedEffect(picked, altClass, altSort) {
        val p = picked ?: return@LaunchedEffect
        val detail = PackageDetail(
            category = p.category,
            rowNo = p.rowNo,
            productId = p.productId,
            tradeNameEn = p.tradeNameEn,
            tradeNameAr = p.tradeNameAr,
            activeIngredientEn = p.ingredientEn,
            activeIngredientAr = p.ingredientAr,
            dosageFormShortEn = p.shortFormEn,
            dosageFormShortAr = p.shortFormAr
        )
        atcLoading = true; atcLoaded = false; atcFailed = false
        val pid = detail.productId?.takeIf { it.isNotBlank() }
            ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.younes.pharmadex.data.LocalDetail.productIdForLegacyRow(ctx, detail.rowNo)
            }
        val pov = AlternativesPeersOverride
        if (pov != null) {
            peers = pov; peersLoading = false; peersLoaded = true
        } else {
            peersLoading = true; peersLoaded = false
            // One read of the page, off the main thread. It used to be read a second time below, on
            // the main thread, for the counts and the group names (owner's review, 27 Dec 2026).
            val outcome = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (pid == null) {
                    com.younes.pharmadex.data.LocalDetail.AltOutcome(null, false, false)
                } else {
                    com.younes.pharmadex.data.LocalDetail.altOutcome(
                        ctx, pid, detail.category, altClass, altSort,
                    )
                }
            }
            altCounts = outcome.page?.counts ?: emptyMap()
            refStrength = outcome.page?.referenceStrength
            atcNames = outcome.page?.atcNames ?: emptyMap()
            peersFailed = outcome.failed
            peersReferenceMissing = outcome.page?.referenceMissing == true
            peersNoBasis = outcome.noBasis
            peerBasis = pid?.let { com.younes.pharmadex.data.LocalDetail.alternativeBasis(ctx, it) }
            peers = outcome.page?.rows ?: emptyList()
            peersLoading = false; peersLoaded = true
        }
        val aov = AlternativesAtcOverride
        if (aov != null) {
            atc = aov
        } else {
            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                pid?.let { com.younes.pharmadex.data.LocalDetail.atcAlternatives(ctx, it) }
            }
            atcFailed = r == null
            atc = r
        }
        atcLoading = false; atcLoaded = true
    }

    val tokens = ddTokens()
    val accent = tokens.accentAvailability
    val pickedName = picked?.let { if (arabic) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }

    DdScreenFrame(
        tokens = tokens,
        header = {
            FusionTopBar(
                title = pickedName?.takeIf { it.isNotBlank() }?.let { n ->
                    val st = localizedStrength(refStrength, arabic)?.takeIf { it.isNotBlank() }
                    if (st == null) n else if (arabic) "$n $st" else "$n \u2066$st\u2069"
                } ?: (if (arabic) "المثائل والبدائل" else "Alternatives"),
                onBack = {
                    // Back steps out of the picked medicine first, then out of the screen.
                    if (picked != null) { picked = null; peers = emptyList(); peersLoaded = false } else onBack()
                },
                trailing = if (picked != null && peers.isNotEmpty()) {
                    {
                        FusionTrailingPill(
                            text = if (arabic) "${peers.size} مثيل" else "${peers.size} peers",
                        )
                    }
                } else null,
            )
        },
        bottomBar = { PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        DdCard(
            tokens = tokens,
            // The container at 18, as he approved on 29 Dec 2026: the cards inside it are 17, so the
            // surface stays one step outside the cards it holds.
            radius = 18.dp,
            watermark = if (picked == null) ({ DdWatermark(PdIcons.SwapArrows, accent.copy(alpha = 0.12f)) }) else null,
        ) {
            DdSearchField(
                value = query,
                onValueChange = { query = it; if (picked != null) { picked = null; peers = emptyList(); peersLoaded = false } },
                placeholder = if (arabic) "ابحث باسم الدواء" else "Search by drug name",
                tokens = tokens,
                accent = accent,
            )
            if (picked == null) {
                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accent, strokeWidth = 2.5.dp)
                    }
                }
                // The resting screen used to be the header, the field and then nothing: a blank page
                // that told a user who had just arrived nothing at all (device sweep, 13 Dec). The
                // other two tools explain what to do when empty, and this one now does the same.
                if (!loading && query.isBlank()) {
                    Spacer(Modifier.height(12.dp))
                    com.younes.pharmadex.ui.components.FusionToolIntroBanner(
                        title = if (arabic) "المثائل والبدائل العلاجية" else "Equivalents & Therapeutic Alternatives",
                        subtitle = if (arabic) "اعرض المثائل بنفس المادة الفعالة والتركيز، أو البدائل العلاجية مع مقارنة الأسعار والتوافر."
                        else "Compare exact active-ingredient equivalents or therapeutic-class alternatives by price and availability.",
                        accent = Color(0xFF0EA5E9),
                        pills = listOf(
                            (if (arabic) "نفس المادة" else "Same molecule") to Color(0xFF0EA5E9),
                            (if (arabic) "بديل علاجي" else "Therapeutic") to Color(0xFF34D399),
                        ),
                        examples = listOf("Augmentin", "Panadol", "Concor"),
                        examplesLabel = if (arabic) "أمثلة شائعة:" else "Common examples:",
                        onPickExample = { query = it },
                    )
                }
                if (!loading && hitsFailed && query.trim().length >= 2) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (arabic) "تعذر البحث الآن. هذا ليس \"لا توجد نتائج\"، بل إن الرد لم يصل."
                        else "Couldn't search just now. That is not \"no results\": the reply never arrived.",
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                if (!loading && query.trim().length >= 2 && hits.isEmpty() && !hitsFailed) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (arabic) "لا توجد نتائج" else "No results",
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                hits.forEach { h ->
                    Spacer(Modifier.height(8.dp))
                    DdDivider(tokens)
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().clickable { picked = h }.padding(vertical = 2.dp),
                    ) {
                        Text(
                            cleanTradeName(if (arabic) (h.tradeNameAr ?: h.tradeNameEn) else h.tradeNameEn),
                            style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(h.shortFormEn ?: h.subtitle, h.ingredientEn).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                sub,
                                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                val p = picked!!
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (arabic) "الدواء المرجعي" else "Reference medicine",
                                style = ddSt(10f, FontWeight.ExtraBold, accent),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                pickedName ?: "",
                                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val ing = (p.ingredientEn ?: p.ingredientAr)?.takeIf { it.isNotBlank() }
                            if (ing != null) {
                                Spacer(Modifier.height(2.dp))
                                DdLatin(ing, tokens, size = 10f, weight = FontWeight.Medium, color = tokens.textSecondary)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        p.price?.toDoubleOrNull()?.let { price ->
                            DdPrice(priceLabel(price, arabic), tokens, size = 12f)
                        }
                    }
                }
            }
        }

        if (picked != null) {
            if (peersLoading) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accent, strokeWidth = 2.5.dp)
                    }
                }
            }
            if (peersLoaded && peersFailed) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(
                        if (arabic) "لم نتمكن من التحقق الآن" else "Couldn't check now",
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (peersLoaded && !peersFailed && peersReferenceMissing) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(
                        if (arabic) {
                            "المستحضر ده مش موجود في حزمة الأدوية على الموبايل، فمفيش حاجة نقارن بيها هنا. افتح صفحة المستحضر نفسه للي موجود في الكتالوج."
                        } else {
                            "This product is not in the medicines pack on this phone, so there is nothing to compare it with here. Open the product itself for what the catalogue holds."
                        },
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // Never a denial next to a result (owner, 24 Dec 2026): the card exists only when the list
            // is empty, and then it names the piece that is actually missing.
            if (peersLoaded && !peersFailed && peersNoBasis && peers.isEmpty()) {
                val b = peerBasis
                val message = when {
                    b == null || !b.readable ->
                        if (arabic) "مش قادر أقرا بيانات هذا المنتج الآن، فمفيش أساس للمقارنة."
                        else "This product's data could not be read just now, so there is nothing to compare it on."
                    !b.hasAtc && b.hasIngredient ->
                        if (arabic) "مفيش كود تصنيف علاجي مسجّل لهذا المنتج، ومفيش بدائل بالمادة الفعالة نفسها في الكتالوج."
                        else "No classification code is recorded for this product, and the catalog holds no alternatives on the same active ingredient."
                    else ->
                        if (arabic) "مفيش مادة فعالة ولا كود تصنيف مسجّل لهذا المنتج، فمفيش أساس للمقارنة."
                        else "This product has neither an active ingredient nor a classification code recorded, so there is nothing to compare it on."
                }
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(message, style = ddSt(13f, FontWeight.Bold, tokens.textPrimary))
                }
            }
            if (peersLoaded && peers.isEmpty() && !peersFailed && !peersNoBasis) {
                DdCard(tokens = tokens, radius = 24.dp) {
                    Text(
                        if (arabic) "لا توجد منتجات أخرى بالمادة الفعالة نفسها من شركة أخرى في الكتالوج."
                        else "No other products on the same active ingredient from another company in the catalog.",
                        style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                    )
                }
            }
            if (peersLoaded && !peersFailed) {
                // The reference card already names the medicine; the strength it is compared on is
                // said here, because the order below is built from it (owner, 24 Dec 2026).
                localizedStrength(refStrength, arabic)?.takeIf { it.isNotBlank() }?.let { st ->
                    Text(
                        (if (arabic) "مقارنة بتركيز " + st else "Compared on strength " + "\u2066" + st + "\u2069"),
                        style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                        modifier = Modifier.testTag("alt-ref-strength"),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                // The pack's own name for this level, with the code level in brackets, exactly as the
                // approved mockup read. A level the pack does not name is "level N" alone: three
                // identical "therapeutic group" lines told the reader nothing (owner, 24 Dec 2026).
                fun atcLabel(level: Int): String {
                    val clsKey = when (level) {
                        5 -> com.younes.pharmadex.data.LocalDetail.AltClass.ATC5
                        4 -> com.younes.pharmadex.data.LocalDetail.AltClass.ATC4
                        else -> com.younes.pharmadex.data.LocalDetail.AltClass.ATC3
                    }
                    val pair = atcNames[clsKey]
                    val name = (if (arabic) pair?.second ?: pair?.first else pair?.first)?.trim()?.takeIf { it.isNotBlank() }
                    return if (name == null) (if (arabic) "مستوى $level" else "Level $level") else "$name (ATC $level)"
                }
                val classOptions = listOf(
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.COMBINATION, if (arabic) "نفس التركيبة" else "Same combination", altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.COMBINATION]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.SUBSTANCE, if (arabic) "نفس المادة الفعالة" else "Same active substance", altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.SUBSTANCE]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.ATC5, atcLabel(5), altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.ATC5]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.ATC4, atcLabel(4), altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.ATC4]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.ATC3, atcLabel(3), altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.ATC3]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.FORM, if (arabic) "نفس الشكل الدوائي" else "Same dosage form", altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.FORM]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.ROUTE, if (arabic) "نفس طريق الإعطاء" else "Same route", altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.ROUTE]),
                    Triple(com.younes.pharmadex.data.LocalDetail.AltClass.STRENGTH, if (arabic) "نفس التركيز" else "Same strength", altCounts[com.younes.pharmadex.data.LocalDetail.AltClass.STRENGTH]),
                ).filter { (it.third ?: 0) > 0 }
                val sortOptions = listOf(
                    com.younes.pharmadex.data.LocalDetail.AltSort.CLOSEST to (if (arabic) "الأقرب أولًا" else "Closest first"),
                    com.younes.pharmadex.data.LocalDetail.AltSort.PRICE_ASC to (if (arabic) "السعر الأقل" else "Lowest price"),
                    com.younes.pharmadex.data.LocalDetail.AltSort.PRICE_DESC to (if (arabic) "السعر الأعلى" else "Highest price"),
                    com.younes.pharmadex.data.LocalDetail.AltSort.AVAILABILITY to (if (arabic) "الأكثر توافرًا" else "Most available"),
                    com.younes.pharmadex.data.LocalDetail.AltSort.ALPHA to (if (arabic) "أبجديًا" else "Alphabetical"),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AltDropdownField(
                        label = if (arabic) "التصنيف" else "Classification",
                        value = classOptions.firstOrNull { it.first == altClass }?.second
                            ?: classOptions.firstOrNull()?.second ?: "",
                        valueCount = classOptions.firstOrNull { it.first == altClass }?.third
                            ?: classOptions.firstOrNull()?.third,
                        options = classOptions.map { (k, name, n) -> name to n },
                        onPick = { idx -> classOptions.getOrNull(idx)?.let { altClass = it.first } },
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "alt-class-field",
                    )
                    AltDropdownField(
                        label = if (arabic) "ترتيب" else "Sort",
                        value = sortOptions.firstOrNull { it.first == altSort }?.second ?: "",
                        options = sortOptions.map { it.second to null },
                        onPick = { idx -> sortOptions.getOrNull(idx)?.let { altSort = it.first } },
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "alt-sort-field",
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            if (peers.isNotEmpty()) {
                val refPrice = picked?.price?.toDoubleOrNull()
                val peerPrices = peers.mapNotNull { it.price?.takeIf { v -> v > 0.0 } }.sorted()
                if (peerPrices.isNotEmpty()) {
                    val minP = peerPrices.first()
                    val maxP = peerPrices.last()
                    val midP = peerPrices[peerPrices.size / 2]

                    FusionObsidianCard(
                        radius = 22.dp,
                        padding = 16.dp,
                        glowColor = Color(0xFF0EA5E9),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (arabic) "نطاق الأسعار · EGP" else "PRICE SPREAD · EGP",
                                    style = ddSt(10f, FontWeight.ExtraBold, Color(0xFF38BDF8)),
                                )
                                Spacer(Modifier.height(4.dp))
                                DdLtr {
                                    Text(
                                        if (minP == maxP) priceLabel(minP, arabic)
                                        else "${ArNum.digits(String.format(Locale.US, "%.0f", minP), arabic)} – ${ArNum.digits(String.format(Locale.US, "%.0f", maxP), arabic)} ${if (arabic) "ج.م" else "EGP"}",
                                        style = ddSt(22f, FontWeight.Black, Color.White),
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (arabic) "أقل: ${priceLabel(minP, true)} · متوسط: ${priceLabel(midP, true)}"
                                    else "Min: ${priceLabel(minP, false)} · Mid: ${priceLabel(midP, false)}",
                                    style = ddSt(10.5f, FontWeight.SemiBold, Color.White.copy(alpha = 0.70f)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            FusionPriceSpreadBars(
                                prices = peerPrices,
                                modifier = Modifier.width(96.dp),
                                height = 52.dp,
                            )
                        }
                    }
                }
                val cat = picked?.category?.ifBlank { "drugs" } ?: "drugs"
                peers.forEach { a -> AltPeerCard(a, refPrice, tokens, arabic, onClick = if (a.rowNo > 0L || !a.productId.isNullOrBlank()) ({ onOpenDetailWithId?.invoke(a.rowNo, cat, a.productId) ?: onOpenDetail(a.rowNo, cat) }) else null) }
            }
        }
    }
}

/** A strength in the screen's own language: the pack writes "457 mg/5 ml" whatever the screen says,
 *  and the owner's rule is Western numerals with the unit in the screen's language, so the Arabic
 *  screen says "457 مجم/5 مل" (owner, 24 Dec 2026). */
private fun localizedStrength(raw: String?, arabic: Boolean): String? {
    if (raw.isNullOrBlank()) return null
    if (!arabic) return raw
    // Unit by unit, here rather than through StrengthStandard: that table's replacement strings are
    // Java-style "\1 \2", which Java reads as a literal "1 2", so it printed "451 2/1 2" where the
    // strength was "457 مجم/5 مل" (device QA on 1.0.151, 24 Dec 2026). Longest unit first so "mcg"
    // is not read as "g" and "ml" is not read as "l".
    var t = raw.trim()
    t = Regex("(?i)(?<![a-z])mcg(?![a-z])").replace(t, "ميكروجرام")
    t = Regex("(?i)(?<![a-z])mg(?![a-z])").replace(t, "مجم")
    t = Regex("(?i)(?<![a-z])gm(?![a-z])").replace(t, "جم")
    t = Regex("(?i)(?<![a-z])ml(?![a-z])").replace(t, "مل")
    t = Regex("(?i)(?<![a-z])kg(?![a-z])").replace(t, "كجم")
    t = Regex("(?i)(?<![a-z])l(?![a-z])").replace(t, "لتر")
    t = Regex("(?i)(?<![a-z])g(?![a-z])").replace(t, "جم")
    t = Regex("\\s*/\\s*").replace(t, "/")
    t = Regex("\\s+").replace(t, " ")
    return t.trim()
}

/** One row of either list: name, strength and form, price, and how much cheaper than the reference. */
@Composable
private fun AltPeerCard(a: CloudCatalogRepository.AltRow, refPrice: Double?, tokens: DdTokens, arabic: Boolean, onClick: (() -> Unit)? = null) {
    // The result card at his approved numbers (29 Dec 2026): shell 17, padding 9/10, the name at
    // 15.5 with the strength as a badge beside it instead of folded into the description line.
    DdCard(
        tokens = tokens,
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(17.dp)).clickable(onClick = onClick) else Modifier,
        radius = 17.dp,
        padding = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (arabic) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—",
                        style = ddSt(15.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    localizedStrength(totalStrength(if (arabic) a.strengthAr ?: a.strengthEn else a.strengthEn ?: a.strengthAr), arabic)
                        ?.takeIf { it.isNotBlank() }?.let { st ->
                            Spacer(Modifier.width(6.dp))
                            Text(
                                st,
                                style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(tokens.recessed)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                }
                // The strength moved into the badge beside the name, so this line carries the form.
                // The peer row does not carry the active ingredient: every row here shares it with
                // the reference medicine by definition, so printing it on each one would repeat the
                // same sentence down the list.
                val line = listOfNotNull(
                    if (arabic) a.formAr ?: a.formEn else a.formEn ?: a.formAr,
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (line.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        line,
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                a.price?.let { price ->
                    DdPrice(priceLabel(price, arabic), tokens, size = 13f)
                    // The badge is a price claim about THIS medicine, so it needs the peer to be the
                    // same strength, form and route from a different maker (main, 2026-12-11). A
                    // cheaper different strength is not a discount on this one.
                    val ref = refPrice
                    if (a.badge && ref != null && ref > 0 && price < ref) {
                        val pct = Math.round((1.0 - price / ref) * 100.0).toInt()
                        if (pct > 0) {
                            Spacer(Modifier.width(6.dp))
                            DdPill(
                                text = if (arabic) ArNum.digits("$pct%", true) else "-$pct%",
                                background = tokens.emeraldSurface,
                                foreground = tokens.emerald,
                                modifier = Modifier.testTag("alt-badge"),
                                border = tokens.emeraldBorder,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A price as the app writes it: the number in the screen's own digits with the currency beside it. */
internal fun priceLabel(value: Double, arabic: Boolean): String {
    val number = ArNum.digits(String.format(Locale.US, "%.2f", value), arabic)
    return number + (if (arabic) " ج.م" else " EGP")

}

/**
 * One field with a menu behind it: the classification and the order the owner asked for
 * (24 Dec 2026). The count beside a choice is the number of rows it would show, and a choice with no
 * rows is not offered at all.
 */
@Composable
private fun AltDropdownField(
    label: String,
    value: String,
    valueCount: Int? = null,
    options: List<Pair<String, Int?>>,
    onPick: (Int) -> Unit,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    tag: String = "",
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.card)
                .border(1.dp, if (open) tokens.brand else tokens.cardBorder, RoundedCornerShape(12.dp))
                .clickable { open = true }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag(tag),
        ) {
            Text(label, style = ddSt(8.5f, FontWeight.ExtraBold, tokens.textSecondary))
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    value,
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                valueCount?.let { n ->
                    Text(
                        ArNum.digits("$n", LocalLayoutDirection.current == LayoutDirection.Rtl),
                        style = ddSt(9.5f, FontWeight.ExtraBold, tokens.emerald),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(if (open) "▴" else "▾", style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { idx, (name, count) ->
                DropdownMenuItem(
                    text = {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                name,
                                style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            count?.let {
                                // The menu is as wide as its widest row, so the widest label had no
                                // slack left and its count sat against the last word ("level 5197",
                                // device QA on 1.0.148, 24 Dec 2026). A fixed gap and a reserved width
                                // keep the counts in a column whatever the label length.
                                Text(
                                    ArNum.digits("$it", LocalLayoutDirection.current == LayoutDirection.Rtl),
                                    style = ddSt(10f, FontWeight.ExtraBold, tokens.textSecondary),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    modifier = Modifier
                                        .padding(start = 14.dp)
                                        .widthIn(min = 34.dp),
                                )
                            }
                        }
                    },
                    onClick = { open = false; onPick(idx) },
                )
            }
        }
    }
}

