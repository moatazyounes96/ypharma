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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dose calculator.
 *
 * It computes nothing it cannot cite. Every amount on this screen comes from a dose_rule row that
 * carries the exact sentence of the label it was taken from; a product whose active ingredient has
 * no reviewed rule gets a plain "not covered" state and no number at all.
 *
 * While any rule is still pending clinical review the whole screen carries a review banner: the
 * rules are visible for review, not for use.
 */
@Composable
fun DoseScreen(
    arabic: Boolean = false,
    productId: Long? = null,
    productName: String? = null,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf(productId) }
    var selectedName by remember { mutableStateOf(productName) }
    var weightText by remember { mutableStateOf("") }
    var ageMonthsText by remember { mutableStateOf("") }
    var lookup by remember { mutableStateOf<DoseLookup?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedId) {
        val id = selectedId ?: return@LaunchedEffect
        lookup = null
        lookup = ClinicalReference.doseRulesForProduct(id)
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(300)
        searching = true
        when (val r = CloudCatalogRepository.search(q, limit = 8)) {
            is Resource.Success -> results = r.data
            else -> results = emptyList()
        }
        searching = false
    }

    val weight = weightText.trim().toDoubleOrNull()
    val ageMonths = ageMonthsText.trim().toIntOrNull()

    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Column {
                    Text(
                        text = if (arabic) "حاسبة الجرعات" else "Dose calculator",
                        style = if (arabic) YpType.DrugName.ar().copy(color = Color.White)
                        else YpType.DrugName.copy(color = Color.White)
                    )
                    Spacer(Modifier.height(YpSpace.S2))
                    Text(
                        text = if (arabic) "جرعات موثقة من نشرة كل دواء، بالمصدر"
                        else "Label-sourced dosing, with the source on every rule",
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
            val state = lookup
            // The banner follows the one approval switch, so approving is a single row flip.
            var pending by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                val status = ClinicalReference.reviewStatus()
                pending = status?.equals("approved", ignoreCase = true) != true
            }
            if (pending) {
                Card {
                    Text(
                        if (arabic) "قواعد الجرعات تحت المراجعة"
                        else "Dosing rules pending clinical review",
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "الأرقام المعروضة من نص النشرة الرسمي، لكنها لم تُعتمد بعد من الصيدلي المسؤول. للمراجعة فقط."
                        else "The numbers below come from the official label text, but a pharmacist has not approved these rules yet. For review only.",
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    )
                }
            }

            if (selectedId == null) {
                Card {
                    Text(
                        if (arabic) "ابحث عن الدواء" else "Search for a medicine",
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(YpSpace.S8))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(YpColor.Bg).border(1.dp, YpColor.Border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                if (arabic) "اسم الدواء بالإنجليزية أو العربية" else "Medicine name in English or Arabic",
                                style = if (arabic) YpType.Body.ar().copy(color = YpColor.TextMuted, fontSize = 13.sp)
                                else YpType.Body.copy(color = YpColor.TextMuted, fontSize = 13.sp)
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            textStyle = (if (arabic) YpType.Body.ar() else YpType.Body).copy(color = YpColor.Text),
                            cursorBrush = SolidColor(YpColor.MintDark),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searching) {
                        Spacer(Modifier.height(YpSpace.S8))
                        Text(if (arabic) "جاري البحث…" else "Searching…",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted))
                    }
                    results.forEach { row ->
                        Spacer(Modifier.height(YpSpace.S8))
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selectedId = row.rowNo
                                selectedName = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                                results = emptyList(); query = ""
                            }.padding(vertical = 6.dp)
                        ) {
                            Text(
                                if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn,
                                style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.SemiBold)
                                else YpType.Body.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f)
                            )
                            Text(row.sEn ?: "", style = YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted))
                        }
                    }
                }
            } else {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(selectedName ?: "", style = if (arabic) YpType.DrugName.ar().copy(fontSize = 16.sp)
                            else YpType.DrugName.copy(fontSize = 16.sp))
                            Text(
                                if (arabic) "لتغيير الدواء اضغط هنا" else "Tap to change the medicine",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.MintDark)
                                else YpType.Body.copy(fontSize = 12.sp, color = YpColor.MintDark)
                            )
                        }
                        Text(
                            if (arabic) "تغيير" else "Change",
                            style = YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.MintDark),
                            modifier = Modifier.clickable { selectedId = null; selectedName = null; lookup = null }
                        )
                    }
                    Spacer(Modifier.height(YpSpace.S12))
                    Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                        NumberField(
                            label = if (arabic) "الوزن (كجم)" else "Weight (kg)",
                            value = weightText, onValue = { weightText = it }, arabic = arabic,
                            modifier = Modifier.weight(1f)
                        )
                        NumberField(
                            label = if (arabic) "العمر (شهور)" else "Age (months)",
                            value = ageMonthsText, onValue = { ageMonthsText = it }, arabic = arabic,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (val s = state) {
                    null -> Card { Text(if (arabic) "جاري تحميل القواعد…" else "Loading rules…",
                        style = if (arabic) YpType.Body.ar() else YpType.Body) }

                    is DoseLookup.NotCovered -> Card {
                        Text(
                            if (arabic) "لا توجد قاعدة جرعة مراجعة لهذا الدواء"
                            else "No reviewed dosing rule for this medicine",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (arabic) "لم تُحسب أي جرعة. جرعة هذا المستحضر كما وردت في نشرته معروضة في صفحة الدواء، وليست بديلًا عن قرار الطبيب."
                            else "Nothing is calculated here. This product's own label dosing is shown on its medicine page, and it is not a substitute for a prescriber's decision.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                    }

                    is DoseLookup.MultiIngredient -> Card {
                        Text(
                            if (arabic) "هذا المستحضر يحتوي على أكثر من مادة فعالة"
                            else "This medicine has more than one active ingredient",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (arabic) "قاعدة الجرعة المراجعة مكتوبة للمستحضر الذي يحتوي على هذه المادة وحدها، ولا تنطبق على هذا الخليط. لم تُحسب جرعة. جرعة الخليط كما وردت في نشرته معروضة في صفحة الدواء."
                            else "The reviewed rule is written for the single-ingredient product and does not apply to this combination. No dose was calculated. The combination's own label dosing is shown on its medicine page.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                    }

                    is DoseLookup.Failed -> Card {
                        Text(
                            if (arabic) "تعذر تحميل قواعد الجرعات" else "Dosing rules could not be loaded",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(s.message, style = YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
                    }

                    is DoseLookup.Rules -> {
                        val applicable = s.rules.filter { it.matches(ageMonths, weight) }
                        if (applicable.isEmpty()) {
                            Card {
                                Text(
                                    if (arabic) "لا توجد قاعدة تنطبق على هذا العمر أو الوزن"
                                    else "No rule applies to this age or weight",
                                    style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                    else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (arabic) "القواعد المتاحة لهذا الدواء لا تغطي هذه الفئة. لم تُحسب جرعة."
                                    else "The rules for this medicine do not cover this group. No dose was calculated.",
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                )
                            }
                        }
                        applicable.forEach { rule ->
                            RuleCard(rule, weight, arabic)
                        }
                    }
                }
            }

            Spacer(Modifier.height(YpSpace.S8))
        }

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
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

@Composable
private fun NumberField(label: String, value: String, onValue: (String) -> Unit, arabic: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
        else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted))
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(YpColor.Bg)
                .border(1.dp, YpColor.Border, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onValue(it.filter { ch -> ch.isDigit() || ch == '.' }) },
                textStyle = YpType.Body.copy(color = YpColor.Text),
                cursorBrush = SolidColor(YpColor.MintDark),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun fmt(v: Double?): String {
    if (v == null) return "-"
    val r = Math.round(v * 10.0) / 10.0
    return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
}

@Composable
private fun RuleCard(rule: DoseRule, weightKg: Double?, arabic: Boolean) {
    val perDose = rule.amountPerDose(weightKg)
    val daily = rule.dailyTotal(weightKg)
    Card {
        Text(rule.ingredientLabel, style = if (arabic) YpType.DrugName.ar().copy(fontSize = 15.sp)
        else YpType.DrugName.copy(fontSize = 15.sp))
        val route = if (arabic) (if (rule.route == "oral") "فموي" else rule.route.uppercase()) else rule.route.uppercase()
        val pop = when (rule.population) {
            "child" -> if (arabic) "أطفال" else "Children"
            "adult" -> if (arabic) "بالغون" else "Adults"
            else -> if (arabic) "الجميع" else "All ages"
        }
        Spacer(Modifier.height(2.dp))
        Text("$route · $pop" + (rule.indication?.let { " · $it" } ?: ""),
            style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
            else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))

        Spacer(Modifier.height(YpSpace.S8))
        if (perDose == null) {
            Text(
                if (arabic) "هذه القاعدة تحتاج الوزن لحساب الجرعة" else "This rule needs a weight to compute the dose",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
            )
        } else {
            Text(
                (if (arabic) "الجرعة: " else "Dose: ") + fmt(perDose) + (if (arabic) " مجم للجرعة" else " mg per dose"),
                style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
                else YpType.Body.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )
            daily?.let {
                Text(
                    (if (arabic) "في اليوم: " else "Per day: ") + fmt(it) + (if (arabic) " مجم" else " mg"),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
            }
        }
        val freq = if (arabic) rule.freqAr ?: rule.freqEn else rule.freqEn
        freq?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp) else YpType.Body.copy(fontSize = 12.sp))
        }
        val note = if (arabic) rule.noteAr ?: rule.noteEn else rule.noteEn
        note?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
            else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
        }
        Spacer(Modifier.height(YpSpace.S8))
        Text(
            (if (arabic) "المصدر: " else "Source: ") + (rule.sourceTitle ?: rule.sourceUrl ?: ""),
            style = if (arabic) YpType.Body.ar().copy(fontSize = 10.sp, color = YpColor.MintDark)
            else YpType.Body.copy(fontSize = 10.sp, color = YpColor.MintDark)
        )
        rule.sourceQuote?.let {
            Spacer(Modifier.height(2.dp))
            Text("\u201C" + it + "\u201D",
                style = YpType.Body.copy(fontSize = 10.sp, color = YpColor.TextMuted))
        }
    }
}
