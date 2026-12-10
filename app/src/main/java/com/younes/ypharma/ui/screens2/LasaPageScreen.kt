package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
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

/** Computed look-alike names. NOT an official list: names are compared by spelling only. */
@Composable
fun LasaPageScreen(arabic: Boolean, onBack: () -> Unit, onSelectTab: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<CloudCatalogRepository.LasaCand>>(emptyList()) }
    var base by remember { mutableStateOf<CloudCatalogRepository.LasaCand?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var reloadTick by remember { mutableStateOf(0) }
    LaunchedEffect(query, reloadTick) {
        val qb = baseName(query)
        // The early return has to clear the flag: it used to leave the spinner up forever when the
        // query fell back below three characters while a search was in flight.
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
    Column(Modifier.fillMaxSize()) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Text(if (arabic) "تنبيه التشابه" else "Look-alike names", style = (if (arabic) YpType.DrugName.ar() else YpType.DrugName).copy(color = androidx.compose.ui.graphics.Color.White))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = YpSpace.ScreenPadding)) {
            Spacer(Modifier.height(YpSpace.S14))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (query.isEmpty()) Text(if (arabic) "اكتب اسم الدواء بالإنجليزية" else "Type a drug name", style = YpType.Body.copy(color = YpColor.TextMuted))
                BasicTextField(query, { query = it }, singleLine = true, textStyle = YpType.Body.copy(color = YpColor.Text), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpBanner(bg = YpColor.MintTint, borderColor = null, textColor = YpColor.MintDark) {
                Text(
                    if (arabic) "قائمة محسوبة من تشابه الإملاء بين أسماء الأدوية، وليست قائمة رسمية. راجع المادة الفعالة دائما قبل الصرف."
                    else "Computed from spelling similarity between drug names. Not an official list. Always check the active ingredient before dispensing.",
                    style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(fontWeight = FontWeight.W600, color = YpColor.MintDark))
            }
            Spacer(Modifier.height(YpSpace.S12))
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp), color = YpColor.Mint, strokeWidth = 2.5.dp)
                }
            }
            if (failed) {
                Column(Modifier.fillMaxWidth().padding(vertical = YpSpace.S16), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (arabic) "تعذّر البحث. تحقّق من الاتصال وحاول مرة أخرى." else "Could not search. Check the connection and try again.",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(YpSpace.S12))
                    YpMintButton(
                        text = if (arabic) "إعادة المحاولة" else "Try again",
                        onClick = { reloadTick++ },
                        arabic = arabic
                    )
                }
            }
            if (query.trim().length >= 3 && !loading && !failed && results.isEmpty()) {
                Text(if (arabic) "لا توجد أسماء مشابهة بمواد فعالة مختلفة" else "No similar names with a different active ingredient", style = YpType.Secondary.copy(color = YpColor.TextMuted), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            results.forEach { c ->
                YpCard {
                    Text(if (arabic) (c.nameAr ?: c.name) else c.name, style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    Spacer(Modifier.height(YpSpace.S4))
                    Text((if (arabic) "المادة الفعالة: " else "Active ingredient: ") + (c.ingredient ?: ""), style = YpType.Secondary.copy(color = YpColor.TextMuted), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                }
                Spacer(Modifier.height(YpSpace.S8))
            }
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
