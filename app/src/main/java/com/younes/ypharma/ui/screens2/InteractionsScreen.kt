package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.LabelInteraction
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Interactions screen.
 *
 * It does not invent pair results. For each medicine the user adds, it shows what that product's
 * own official leaflet says about interactions, and it keeps three outcomes visibly different:
 * the label has text, the label has no interactions section, and the product is not in the leaflet
 * dataset at all. A missing record is never shown as reassurance.
 */
@Composable
fun InteractionsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var selected by remember { mutableStateOf<List<Pair<Long, String>>>(emptyList()) }
    var states by remember { mutableStateOf<Map<Long, LabelInteraction>>(emptyMap()) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(300)
        results = when (val r = CloudCatalogRepository.search(q, limit = 6)) {
            is Resource.Success -> r.data
            else -> emptyList()
        }
    }

    LaunchedEffect(selected) {
        selected.forEach { (id, _) ->
            if (!states.containsKey(id)) {
                val s = ClinicalReference.labelInteractions(id, arabic)
                states = states + (id to s)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Column {
                    Text(
                        text = if (arabic) "التداخلات الدوائية" else "Drug interactions",
                        style = if (arabic) YpType.DrugName.ar().copy(color = Color.White)
                        else YpType.DrugName.copy(color = Color.White)
                    )
                    Spacer(Modifier.height(YpSpace.S2))
                    Text(
                        text = if (arabic) "نص التداخلات من نشرة كل مستحضر"
                        else "Interactions text from each product's own leaflet",
                        style = if (arabic) YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                        else YpType.Body.copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                    )
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding, vertical = YpSpace.S16),
            verticalArrangement = Arrangement.spacedBy(YpSpace.S12)
        ) {
            Card {
                Text(
                    if (arabic) "هذه الشاشة لا تحسب تداخلًا بين دوائين آليًا. تعرض ما تقوله النشرة الرسمية لكل مستحضر عن التداخلات، ولا تعني عدم وجود نص أن الدواء آمن مع غيره."
                    else "This screen does not compute pair interactions. It shows what each product's official leaflet says about interactions; an absent section does not mean the medicine is safe to combine.",
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
            }

            Card {
                Text(if (arabic) "أضف دواءً" else "Add a medicine",
                    style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                    else YpType.Body.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(YpSpace.S8))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(YpColor.Bg)
                        .border(1.dp, YpColor.Border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (query.isEmpty()) {
                        Text(if (arabic) "اسم الدواء" else "Medicine name",
                            style = if (arabic) YpType.Body.ar().copy(color = YpColor.TextMuted, fontSize = 13.sp)
                            else YpType.Body.copy(color = YpColor.TextMuted, fontSize = 13.sp))
                    }
                    BasicTextField(
                        value = query, onValueChange = { query = it },
                        textStyle = (if (arabic) YpType.Body.ar() else YpType.Body).copy(color = YpColor.Text),
                        cursorBrush = SolidColor(YpColor.MintDark),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                results.forEach { row ->
                    Spacer(Modifier.height(YpSpace.S8))
                    Text(
                        (if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn),
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.SemiBold)
                        else YpType.Body.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.fillMaxWidth().clickable {
                            val name = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                            if (selected.none { it.first == row.rowNo }) selected = selected + (row.rowNo to name)
                            query = ""; results = emptyList()
                        }.padding(vertical = 4.dp)
                    )
                }
            }

            if (selected.isEmpty()) {
                Card {
                    Text(
                        if (arabic) "لم تُضف أدوية بعد" else "No medicines added yet",
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            selected.forEach { (id, name) ->
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = if (arabic) YpType.DrugName.ar().copy(fontSize = 15.sp)
                        else YpType.DrugName.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
                        Text(if (arabic) "حذف" else "Remove",
                            style = YpType.Body.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = YpColor.Danger),
                            modifier = Modifier.clickable {
                                selected = selected.filterNot { it.first == id }
                                states = states - id
                            })
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                    when (val s = states[id]) {
                        null -> Text(if (arabic) "جاري التحميل…" else "Loading…",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted))

                        is LabelInteraction.Text -> {
                            Text(
                                if (arabic) "نص النشرة الرسمية" else "Official leaflet text",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
                                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(s.text,
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 13.sp)
                                else YpType.Body.copy(fontSize = 13.sp))
                        }

                        is LabelInteraction.NoSection -> Text(
                            if (arabic) "نشرة هذا المستحضر في قاعدة البيانات لا تحتوي على قسم للتداخلات. هذا نقص في البيانات، وليس تأكيدًا لعدم وجود تداخل."
                            else "This product's leaflet in the dataset has no interactions section. That is a gap in the data, not a confirmation that no interaction exists.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
                        )

                        is LabelInteraction.NotCovered -> Text(
                            if (arabic) "هذا المستحضر غير مشمول في بيانات النشرات، فلا توجد معلومات تداخلات له."
                            else "This product is not in the leaflet dataset, so no interaction information exists for it.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
                        )

                        is LabelInteraction.Failed -> Text(
                            if (arabic) "تعذر تحميل نص النشرة" else "The leaflet text could not be loaded",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Danger)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Danger)
                        )
                    }
                }
            }

            Spacer(Modifier.height(YpSpace.S8))
        }

        YpBottomNav(activeId = "interact", arabic = arabic, onSelect = onSelectTab)
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(YpColor.Surface)
            .border(1.dp, YpColor.Border, RoundedCornerShape(16.dp))
            .padding(YpSpace.S14),
        content = content
    )
}
