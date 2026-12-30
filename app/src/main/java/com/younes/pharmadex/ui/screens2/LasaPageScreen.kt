package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext

private fun baseName(n: String): String = n.lowercase().trim().takeWhile { it in 'a'..'z' }

private fun lev(a: String, b: String): Int {
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1); cur[0] = i
        for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        prev = cur
    }
    return prev[b.length]
}

private fun ing(s: String?): String = (s ?: "").lowercase().replace(Regex("[^a-z]"), "")

/**
 * Computed look-alike names. NOT an official list: names are compared by spelling only.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec: the unified curved header, the four-theme tokens, the amber
 * watermark behind the search card, the green advisory box, and one card per confusable pair with the
 * two brand names in Latin order and the spelling-similarity percentage. The candidate fetch, the
 * scoring and the filter that keeps only different active ingredients are exactly as they were.
 */
/** Test-only: the frames render a computed pair list without a network. Null in the app. */
internal var LasaFrameOverride: Pair<CloudCatalogRepository.LasaCand, List<CloudCatalogRepository.LasaCand>>? = null

/** Test-only: forces the field's starting text so a frame can show the placeholder. Null in the app. */
internal var LasaInitialQuery: String? = null

@Composable
fun LasaPageScreen(arabic: Boolean, onBack: () -> Unit, onSelectTab: (String) -> Unit) {
    var query by remember { mutableStateOf(LasaInitialQuery ?: LasaFrameOverride?.first?.name ?: "") }
    var results by remember { mutableStateOf<List<CloudCatalogRepository.LasaCand>>(emptyList()) }
    var base by remember { mutableStateOf<CloudCatalogRepository.LasaCand?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // What this check actually compared, so an empty answer can say what it looked at instead of a
    // bare "no similar names" (user crawl addendum, 21 Dec 2026: three silent negatives in a row).
    var compared by remember { mutableStateOf(0) }
    // Same-substance name confusion, kept apart from the different-ingredient list (main, 21 Dec 2026):
    // Celoxib read as Celecoxib is exactly the mistake this screen exists for, but the two lists must
    // never read as one answer, because one says "not the same medicine" and the other says "the same
    // medicine under another name".
    var sameIngredient by remember { mutableStateOf<List<CloudCatalogRepository.LasaCand>>(emptyList()) }
    var reloadTick by remember { mutableStateOf(0) }
    val ctx = LocalContext.current
    LaunchedEffect(query, reloadTick) {
        val qb = baseName(query)
        // The early return has to clear the flag: it used to leave the spinner up forever when the
        // query fell back below three characters while a search was in flight.
        val ov = LasaFrameOverride
        if (ov != null) { base = ov.first; results = ov.second; sameIngredient = emptyList(); loading = false; failed = false; return@LaunchedEffect }
        if (qb.length < 3) { results = emptyList(); sameIngredient = emptyList(); base = null; loading = false; failed = false; return@LaunchedEffect }
        loading = true
        failed = false
        delay(350)
        // Offline-first: search local OfflineBundle by first character (not first 2 chars) so
        // classic LASA pairs like Losec <-> Lasix are matched even when the second letter differs.
        val firstChar = qb.firstOrNull()?.toString() ?: ""
        val localBundle = com.younes.pharmadex.data.OfflineBundle.all()
        val fetched = if (localBundle.isNotEmpty() && firstChar.isNotEmpty()) {
            localBundle.asSequence()
                .filter { r ->
                    val b = baseName(r.nameEn)
                    b.length >= 4 && b.startsWith(firstChar) && kotlin.math.abs(b.length - qb.length) <= 3
                }
                .map { r ->
                    CloudCatalogRepository.LasaCand(
                        key = r.productId ?: r.rowNo.toString(),
                        name = r.nameEn,
                        nameAr = r.nameAr,
                        ingredient = r.ingEn,
                    )
                }
                .toList()
        } else {
            // The names and their ingredients are in the medicines pack on this phone. The host this
            // used to ask was retired on 2026-12-15, which is why the screen was empty even for its
            // own example - Losec against Lasix is in the pack (his QA, 21 Dec 2026).
            withContext(Dispatchers.IO) {
                com.younes.pharmadex.data.LocalDetail.lasaCandidates(ctx, firstChar)
            }
        }
        if (fetched == null) { results = emptyList(); sameIngredient = emptyList(); base = null; loading = false; failed = true; return@LaunchedEffect }
        val cands = fetched.distinctBy { it.key }
        compared = cands.size
        // The row the query names, not merely the first row whose base name matches: every Panadol
        // variant shares the base "panadol", and taking the first one made "Panadol Migraine" (whose
        // first ingredient is aspirin) stand for Panadol itself, which then reported Paramol as a
        // different-ingredient pair when both are paracetamol. Exact name first, then base, then prefix.
        val me = cands.firstOrNull { it.name.trim().equals(query.trim(), ignoreCase = true) }
            ?: cands.firstOrNull { baseName(it.name) == qb }
            ?: cands.firstOrNull { baseName(it.name).startsWith(qb) }
        base = me
        val myBase = me?.let { baseName(it.name) } ?: qb
        // A substance typed as the query ("celecoxib") is not a trade name in most rows, so the base
        // product is often unknown while the substance is not. Resolving the substance from any row
        // that carries it is what lets the same-ingredient case below answer at all (main, 21 Dec 2026).
        val myIng = ing(me?.ingredient).ifEmpty {
            cands.firstOrNull { ing(it.ingredient) == ing(qb) }?.let { ing(it.ingredient) }.orEmpty()
        }
        val seen = HashSet<String>()
        // The same spelling rule, but the pair shares its active ingredient: shown as its own case.
        val sameIng = if (myIng.isEmpty()) emptyList() else cands.filter { c ->
            val cb = baseName(c.name)
            val cIng = ing(c.ingredient)
            cb.length >= 4 && cb != myBase && !cb.startsWith(myBase) && !myBase.startsWith(cb) &&
                lev(myBase, cb) <= maxOf(2, minOf(myBase.length, cb.length) / 4) &&
                cIng.isNotEmpty() && cIng == myIng && seen.add(cb)
        }.sortedBy { lev(myBase, baseName(it.name)) }.take(20)
        sameIngredient = sameIng
        results = cands.filter { c ->
            val cb = baseName(c.name)
            val cIng = ing(c.ingredient)
            val differentIng = if (myIng.isNotEmpty()) cIng.isNotEmpty() && cIng != myIng else cIng.isNotEmpty()
            // Two edits minimum. At one edit a seven-letter name only matched a one-letter change, and
            // real pairs in this catalogue sat just outside it: panadol against Patanol (olopatadine),
            // Pantazol (pantoprazole) and Pansol (sodium chloride) are all distance 2 and were dropped,
            // which is why the check answered "no similar names" for panadol (addendum, 21 Dec 2026,
            // checked against the medicines pack itself).
            cb.length >= 4 && cb != myBase && !cb.startsWith(myBase) && !myBase.startsWith(cb) && lev(myBase, cb) <= maxOf(2, minOf(myBase.length, cb.length) / 4) &&
                differentIng && seen.add(cb)
        }.sortedBy { lev(myBase, baseName(it.name)) }.take(20)
        loading = false
    }

    val tokens = ddTokens()
    val amber = tokens.accentLookalike
    val myBase = base?.let { baseName(it.name) }

    DdScreenFrame(
        tokens = tokens,
        header = {
            DdCurvedHeader(
                tokens = tokens,
                ar = arabic,
                title = if (arabic) "تنبيه التشابه LASA" else "Look-Alike Alert (LASA)",
                artRes = com.younes.pharmadex.R.drawable.ic_lasa_3d,
                onBack = onBack,
                topEndAction = {
                    com.younes.pharmadex.ui.components.FusionTrailingPill(
                        text = if (arabic) "سلامة الصرف" else "Dispensing Safety",
                    )
                },
            )
        },
        bottomBar = { PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        DdCard(
            tokens = tokens,
            radius = 24.dp,
            watermark = { DdWatermark(PdIcons.WarningTriangle, amber.copy(alpha = 0.13f)) },
        ) {
            DdSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = if (arabic) "مثال Losec" else "e.g. Losec",
                tokens = tokens,
                accent = amber,
                ltr = true,
            )
            Spacer(Modifier.height(12.dp))
            if (query.isBlank() && !loading) {
                com.younes.pharmadex.ui.components.FusionToolIntroBanner(
                    title = if (arabic) "فحص التشابه الإملائي (LASA)" else "Look-Alike Name Check (LASA)",
                    subtitle = if (arabic) "اكتشف الأدوية المتشابهة في الاسم والمختلفة في المادة الفعالة لتجنّب أخطاء الصرف."
                    else "Spot look-alike trade names with different active ingredients to prevent dispensing errors.",
                    accent = Color(0xFFF59E0B),
                    examples = listOf("Losec", "Celebrex", "Zantac"),
                    examplesLabel = if (arabic) "أمثلة متشابهة:" else "Common LASA examples:",
                    onPickExample = { query = it },
                )
                Spacer(Modifier.height(10.dp))
            }
            DdNoticeCard(
                icon = PdIcons.Check,
                tint = tokens.emerald,
                title = null,
                body = if (arabic) "قائمة محسوبة من تشابه الإملاء بين أسماء الأدوية، وليست قائمة رسمية. راجع المادة الفعالة دائمًا قبل الصرف."
                else "Computed from spelling similarity between drug names. Not an official list. Always check the active ingredient before dispensing.",
                tokens = tokens,
                radius = 14.dp,
                quiet = true,
            )
        }

        if (loading) {
            DdCard(tokens = tokens, radius = 24.dp) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = amber, strokeWidth = 2.5.dp)
                }
            }
        }

        if (failed) {
            DdCard(tokens = tokens, radius = 24.dp) {
                Text(
                    if (arabic) "تعذّر البحث. تحقّق من الاتصال وحاول مرة أخرى."
                    else "Could not search. Check the connection and try again.",
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                DdPrimaryButton(
                    label = if (arabic) "إعادة المحاولة" else "Try again",
                    tokens = tokens,
                    onClick = { reloadTick++ },
                    icon = PdIcons.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (baseName(query).length >= 3 && !loading && !failed && results.isEmpty() && sameIngredient.isEmpty()) {
            DdCard(tokens = tokens, radius = 24.dp) {
                // An empty answer is a fact about this catalogue, not a clean bill of health, so it
                // says which names it looked at and how many. The old line, "No similar names", read
                // as "this name is safe from confusion" (addendum, 21 Dec 2026).
                val first = baseName(query).firstOrNull()?.toString() ?: ""
                Text(
                    if (arabic) {
                        "لا يوجد في هذا الملف اسم قريب من «" + query.trim() + "» بمادة فعالة مختلفة. " +
                            "تمت المقارنة مع " + compared + " اسمًا يبدأ بحرف «" + first + "». " +
                            "هذا ليس شهادة بأن الاسم غير قابل للالتباس."
                    } else {
                        "No name in this catalogue is close to \"" + query.trim() + "\" with a different " +
                            "active ingredient. Compared " + compared + " names starting with \"" + first + "\". " +
                            "That is not a statement that the name cannot be confused."
                    },
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }

        results.forEachIndexed { idx, c ->
            val cb = baseName(c.name)
            if (idx == 0) {
                com.younes.pharmadex.ui.components.FusionObsidianCard(radius = 22.dp, padding = 18.dp, glowColor = Color(0xFFDC2626)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        DdLtr {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${base?.name ?: query.trim()}  ↔  ${c.name}",
                                    style = ddSt(16f, FontWeight.Black, Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFDC2626).copy(alpha = 0.25f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (arabic) "خطورة عالية" else "High Risk",
                                style = ddSt(10.5f, FontWeight.ExtraBold, Color(0xFFFCA5A5)),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val mine = base?.ingredient?.takeIf { it.isNotBlank() }
                    DdLatin(
                        text = listOfNotNull(mine, c.ingredient?.takeIf { it.isNotBlank() }).joinToString("  vs  "),
                        tokens = tokens,
                        size = 12f,
                        weight = FontWeight.Medium,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    com.younes.pharmadex.ui.components.FusionHeroEcgWave(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        color = Color(0xFF34D399),
                    )
                }
            } else DdCard(tokens = tokens, radius = 22.dp, padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DdLtr {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = base?.name ?: query.trim(),
                                style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = c.name,
                                style = ddSt(15f, FontWeight.ExtraBold, tokens.brandInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    // The pair mark lives on the leading edge now that the percentage is gone: a
                    // spelling-similarity number reads as a risk level on this screen, and it is not one.
                    Text(
                        text = "⇄",
                        style = ddSt(17f, FontWeight.ExtraBold, amber.copy(alpha = 0.75f)),
                    )
                }
                Spacer(Modifier.height(10.dp))
                val mine = base?.ingredient?.takeIf { it.isNotBlank() }
                DdLatin(
                    text = listOfNotNull(mine, c.ingredient?.takeIf { it.isNotBlank() }).joinToString("  ·  "),
                    tokens = tokens,
                    size = 12.5f,
                    weight = FontWeight.Medium,
                    color = tokens.textSecondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (arabic) "المادتان الفعالتان مختلفتان: تشابه الاسم لا يعني تشابه الأثر."
                    else "The two active ingredients differ: a similar name is not a similar effect.",
                    style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary, lh = 19f),
                )
            }
        }

        // The other case, under its own heading and never merged with the list above: two names close
        // enough to be picked by mistake, carrying the same active ingredient. Same substance, so this
        // is not a substitution warning - it is a picking warning.
        if (sameIngredient.isNotEmpty()) {
            Text(
                if (arabic) "أسماء متشابهة بنفس المادة الفعالة"
                else "Similar names, same active ingredient",
                style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
            )
            Text(
                if (arabic) "المادة الفعالة واحدة في الاثنين، فالتشابه هنا خطر التقاط دواء مكان آخر، وليس بديلًا يُصرف."
                else "Both carry the same active ingredient: the risk here is picking one instead of the other, not a substitution.",
                style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                modifier = Modifier.padding(bottom = 8.dp),
            )
            sameIngredient.forEach { c ->
                DdCard(tokens = tokens, radius = 20.dp, padding = 18.dp) {
                    DdLtr {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = base?.name ?: query.trim(),
                                style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = c.name,
                                style = ddSt(15f, FontWeight.ExtraBold, tokens.brandInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // The substance named on both sides, so nobody reads the pair as interchangeable.
                    DdLatin(
                        text = listOfNotNull(
                            base?.ingredient?.takeIf { it.isNotBlank() },
                            c.ingredient?.takeIf { it.isNotBlank() },
                        ).joinToString("  =  "),
                        tokens = tokens,
                        size = 12.5f,
                        weight = FontWeight.Medium,
                        color = tokens.textSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (arabic) "نفس المادة الفعالة، اسمان مختلفان: نفس الأثر، لكن الخطأ في الاسم يقع بينهما."
                        else "Same active ingredient, two names: the same effect, and the naming mistake happens between them.",
                        style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary, lh = 19f),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        com.younes.pharmadex.ui.components.FusionBrandBanner(
            text = if (arabic) "تحقق دائماً من المادة الفعالة والتركيز عند تشابه الاسم التجاري قبل تسليم الدواء للمريض."
            else "Always verify active ingredient and strength when trade names look alike before dispensing.",
        )
    }
}
