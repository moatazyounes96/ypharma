package com.younes.ypharma.ui.screens2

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
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcons
import kotlinx.coroutines.delay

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

/** How close two spellings are, as the percentage the spec puts on the pair card. */
private fun similarityPercent(a: String, b: String): Int {
    val longest = maxOf(a.length, b.length)
    if (longest == 0) return 0
    val pct = Math.round((1.0 - lev(a, b).toDouble() / longest) * 100.0).toInt()
    return pct.coerceIn(0, 100)
}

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
    var reloadTick by remember { mutableStateOf(0) }
    LaunchedEffect(query, reloadTick) {
        val qb = baseName(query)
        // The early return has to clear the flag: it used to leave the spinner up forever when the
        // query fell back below three characters while a search was in flight.
        val ov = LasaFrameOverride
        if (ov != null) { base = ov.first; results = ov.second; loading = false; failed = false; return@LaunchedEffect }
        if (qb.length < 3) { results = emptyList(); base = null; loading = false; failed = false; return@LaunchedEffect }
        loading = true
        failed = false
        delay(350)
        val fetched = CloudCatalogRepository.lasaCandidatesOrNull(query.trim().take(2))
        if (fetched == null) { results = emptyList(); base = null; loading = false; failed = true; return@LaunchedEffect }
        val cands = fetched.distinctBy { it.key }
        val me = cands.firstOrNull { baseName(it.name) == qb } ?: cands.firstOrNull { baseName(it.name).startsWith(qb) }
        base = me
        val myBase = me?.let { baseName(it.name) } ?: qb
        val myIng = ing(me?.ingredient)
        val seen = HashSet<String>()
        results = cands.filter { c ->
            val cb = baseName(c.name)
            cb.length >= 4 && cb != myBase && !cb.startsWith(myBase) && !myBase.startsWith(cb) && lev(myBase, cb) <= maxOf(1, minOf(myBase.length, cb.length) / 4) &&
                myIng.isNotEmpty() && ing(c.ingredient).isNotEmpty() && ing(c.ingredient).take(5) != myIng.take(5) && seen.add(cb)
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
                title = if (arabic) "تنبيه التشابه" else "Look-alike names",
                subtitle = if (arabic) "فحص تشابه الأسماء لتجنب أخطاء الصرف"
                else "A name-similarity check against dispensing mistakes",
                onBack = onBack,
            )
        },
        bottomBar = { YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        DdCard(
            tokens = tokens,
            radius = 24.dp,
            watermark = { DdWatermark(YpIcons.WarningTriangle, amber.copy(alpha = 0.13f)) },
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
            DdNoticeCard(
                icon = YpIcons.Check,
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
                    icon = YpIcons.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (query.trim().length >= 3 && !loading && !failed && results.isEmpty()) {
            DdCard(tokens = tokens, radius = 24.dp) {
                Text(
                    if (arabic) "لا توجد أسماء مشابهة بمواد فعالة مختلفة"
                    else "No similar names with a different active ingredient",
                    style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }

        results.forEach { c ->
            val cb = baseName(c.name)
            val pct = similarityPercent(myBase ?: cb, cb)
            DdCard(tokens = tokens, radius = 20.dp, padding = 18.dp) {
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
                            Text(
                                text = "  ⇄  ",
                                style = ddSt(13f, FontWeight.Bold, tokens.textSecondary),
                            )
                            Text(
                                text = c.name,
                                style = ddSt(15f, FontWeight.ExtraBold, tokens.brandInk),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    DdPill(
                        text = "$pct%",
                        background = amber.copy(alpha = 0.10f),
                        foreground = amber,
                        border = amber.copy(alpha = 0.38f),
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
    }
}
