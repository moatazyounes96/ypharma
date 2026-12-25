package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.LocalLeaflet
import com.younes.pharmadex.data.v3.LeafletSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Patient safety: what the leaflet itself says, for one medicine at a time.
 *
 * The owner asked for the pregnancy, breast-feeding, children, kidney, liver and elderly material
 * gathered in one place (24 Dec 2026), with one rule above all: nothing is written here. A leaflet
 * does not carry six separate sections - it carries "Pregnancy & Lactation" as its own section and
 * puts the renal, hepatic, paediatric and elderly advice inside its dosage and warnings text - so the
 * screen shows the sections the leaflet really has, word for word, under the leaflet's own headings,
 * and says plainly which of the six topics has no section of its own in that leaflet. A medicine with
 * no leaflet text says so instead of showing an empty card that reads like "safe".
 */
@Composable
internal fun PatientSafetyScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    /** The page that downloads the leaflet pack, offered as an action instead of a sentence. */
    onOpenUpdates: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<com.younes.pharmadex.data.SearchIdxRow>>(emptyList()) }
    var picked by remember { mutableStateOf<com.younes.pharmadex.data.SearchIdxRow?>(null) }
    var sections by remember { mutableStateOf<List<LeafletSection>?>(null) }
    var installed by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        installed = withContext(Dispatchers.IO) { LocalLeaflet.isInstalled(ctx.applicationContext) }
    }
    LaunchedEffect(query) {
        if (query.trim().length < 2) { hits = emptyList(); return@LaunchedEffect }
        hits = withContext(Dispatchers.IO) {
            runCatching {
                com.younes.pharmadex.data.OfflineBundle.searchFromDb(ctx.applicationContext, query.trim(), null, 20)
            }.getOrNull().orEmpty()
        }
    }
    LaunchedEffect(picked) {
        val p = picked ?: return@LaunchedEffect
        sections = null
        val pid = p.productId
        sections = if (pid.isNullOrBlank()) emptyList() else withContext(Dispatchers.IO) {
            LocalLeaflet.load(ctx.applicationContext, pid, if (arabic) "ar" else "en").orEmpty()
        }
    }

    ToolPageFrame(
        arabic = arabic,
        tokens = tokens,
        title = if (arabic) "أمان المريض" else "Patient safety",
        subtitle = if (arabic) "من نصوص النشرات زي ما هي" else "Verbatim from the leaflet",
        onBack = { if (picked != null) { picked = null; sections = null } else onBack() },
        onSelectTab = onSelectTab,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.card)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                if (query.isEmpty()) {
                    Text(
                        if (arabic) "ابحث باسم الدواء" else "Search a medicine",
                        style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it; picked = null },
                    singleLine = true,
                    textStyle = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                    cursorBrush = SolidColor(Color(0xFF0EA5E9)),
                    modifier = Modifier.fillMaxWidth().testTag("safety-search"),
                )
            }

            if (!installed) {
                // The sentence used to point at the updates page with nothing to tap: it said where
                // to go and gave no way there (QA round on 1.0.177, 26 Dec 2026).
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        if (arabic) "نصوص النشرات مش منزّلة على الجهاز. نزّلها عشان تشوف الحمل والرضاعة والكلى والكبد زي ما هي مكتوبة."
                        else "The leaflet text is not on this phone. Download it to read pregnancy, breast-feeding, kidney and liver advice exactly as written.",
                        style = ddSt(12.5f, FontWeight.Medium, tokens.textSecondary),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    DdPrimaryButton(
                        label = if (arabic) "نزّل حزمة النشرات" else "Download the leaflet pack",
                        tokens = tokens,
                        onClick = onOpenUpdates,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                return@Column
            }

            val p = picked
            if (p == null) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(hits, key = { "${it.productId ?: it.rowNo}" }) { hit ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                                .clickable { picked = hit }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Column {
                                Text(
                                    if (arabic) (hit.tradeNameAr?.takeIf { it.isNotBlank() } ?: hit.tradeNameEn) else hit.tradeNameEn,
                                    style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    hit.sEn.orEmpty(),
                                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                val list = sections
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            if (arabic) (p.tradeNameAr?.takeIf { it.isNotBlank() } ?: p.tradeNameEn) else p.tradeNameEn,
                            style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
                        )
                    }
                    if (list == null) {
                        item {
                            Text(
                                if (arabic) "جارٍ قراءة النشرة…" else "Reading the leaflet…",
                                style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                            )
                        }
                    } else if (list.isEmpty()) {
                        item {
                            Text(
                                if (arabic) "مفيش نص نشرة لهذا الدواء على الجهاز — يعني الحمل والرضاعة والكلى والكبد مش موجودين في بيانات النشرات، مش إنهم آمنين."
                                else "This medicine has no leaflet text on the phone — pregnancy, breast-feeding, kidney and liver are not in the leaflet data, which is not the same as being safe.",
                                style = ddSt(12f, FontWeight.Medium, tokens.textSecondary),
                            )
                        }
                    } else {
                        item {
                            Text(
                                if (arabic) "الحمل والرضاعة ليهم قسم لوحده في النشرة. الأطفال والكلى والكبد وكبار السن مكتوبين جوه «الجرعة» و«التحذيرات» — بنعرضهم زي ما هم، من غير أي صياغة مننا."
                                else "Pregnancy and breast-feeding have their own leaflet section. Children, kidney, liver and the elderly are written inside Dosage and Warnings, so they are shown exactly as the leaflet words them.",
                                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                            )
                        }
                        items(list) { sec ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.card)
                                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                            ) {
                                Text(
                                    (if (arabic) sec.nameAr else sec.nameEn).ifBlank { sec.code },
                                    style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                                )
                                Spacer(Modifier.height(4.dp))
                                // The leaflet's own words, block by block: a heading block keeps its
                                // weight, the prose stays prose, and nothing is re-typed or summarised.
                                sec.blocks.forEach { block ->
                                    Text(
                                        block.text,
                                        style = if (block.type.equals("heading", true))
                                            ddSt(11.5f, FontWeight.ExtraBold, tokens.textPrimary)
                                        else ddSt(11.5f, FontWeight.Normal, tokens.textSecondary),
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
