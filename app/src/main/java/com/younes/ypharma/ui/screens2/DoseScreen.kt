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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.data.ClinicalReference
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.DoseLookup
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.DoseRule
import com.younes.ypharma.data.Resource
import com.younes.ypharma.data.SearchIdxRow
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sqrt

/**
 * Dose calculator.
 *
 * It shows the reviewed rules for one product's active ingredient, with the indication chosen by
 * the user, the label's own frequency, its ceilings, and the exact sentence each number came from.
 * It refuses instead of guessing: an ingredient with no rule, a product whose form the rule was not
 * written for, a combination product, or an age or weight outside the label's bands all produce a
 * stated refusal with no number.
 */
internal var DosePreviewOverride: DoseLookup? = null

/**
 * Test scaffolding for the source-excerpt frames, and nothing else: when false the card shows the
 * label's text as an excerpt without quotation marks. The app always runs with this true; the only
 * place it is set false is SourceExcerptShotTest, so a reviewer can see the two renders side by side
 * before any visible change ships.
 */
internal var DoseExcerptQuoted: Boolean = true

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
    var selectedId by remember { mutableStateOf(productId) }
    var selectedName by remember { mutableStateOf(productName) }
    var weightText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var ageMonthsText by remember { mutableStateOf("") }
    var lookup by remember { mutableStateOf<DoseLookup?>(null) }
    var reviewPending by remember { mutableStateOf(true) }
    var indication by remember { mutableStateOf<String?>(null) }
    var dosesPerDay by remember { mutableStateOf(1) }
    var weightConfirmed by remember { mutableStateOf(false) }
    // The package's own record, used only for the leaflet-directions block: the dosage section text
    // and the source it came from. It is not used for any calculation.
    var leaflet by remember { mutableStateOf<PackageDetail?>(null) }

    LaunchedEffect(Unit) {
        // A capture supplies its own lookup, so it also stands in for the review-status read: with
        // no network there is no status, and the screen would otherwise show the pending card.
        DosePreviewOverride?.let { reviewPending = false; return@LaunchedEffect }
        val status = ClinicalReference.reviewStatus()
        reviewPending = status?.equals("approved", ignoreCase = true) != true
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(300)
        results = when (val r = CloudCatalogRepository.search(q, limit = 8)) {
            is Resource.Success -> r.data
            else -> emptyList()
        }
    }

    LaunchedEffect(selectedId) {
        val id = selectedId ?: return@LaunchedEffect
        lookup = null
        indication = null
        weightConfirmed = false
        heightText = ""
        leaflet = null
        // The same shape as SearchPreviewOverride and DetailPreviewOverride: a capture renders a
        // dose state the network cannot produce in the harness. Null in the app.
        DosePreviewOverride?.let { lookup = it; return@LaunchedEffect }
        lookup = ClinicalReference.doseRulesForProduct(id)
        val detail = CloudCatalogRepository.fetchPackageDetail("drugs", id)
        leaflet = if (detail is Resource.Success) detail.data else null
    }

    val weight = weightText.replace(',', '.').toDoubleOrNull()
    val ageMonths = ageMonthsText.replace(',', '.').toDoubleOrNull()
    val needsConfirm = weight != null && ClinicalReference.weightNeedsConfirmation(ageMonths, weight)
    // Mosteller, the surface-area formula the labels themselves use: sqrt(height in cm x weight in
    // kg / 3600). Shown as information beside the inputs, never used to derive a dose until a rule
    // states its dose per square metre, and never estimated from age or weight alone: without a
    // height there is no number on the screen, only the line saying the height is what it needs.
    val heightCm = heightText.replace(',', '.').toDoubleOrNull()
    val bsaM2 = if (weight != null && heightCm != null && heightCm > 0)
        sqrt(weight * heightCm / 3600.0) else null
    // Moa, 09:08:35: show the field the rules actually use. A rule dosed per kg needs a weight, and a
    // rule with an age band needs an age; when no applicable rule needs one of them, that box is not
    // shown, and the value it last held is cleared so a hidden field can never reach the calculation.
    val rulePool = (lookup as? DoseLookup.Rules)?.rules.orEmpty()
    val anyPerM2 = rulePool.any { it.isPerM2 }
    val showWeight = rulePool.isEmpty() || rulePool.any { it.needsWeight || it.isPerM2 }
    val showAge = rulePool.isEmpty() || rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null }
    LaunchedEffect(showWeight, showAge) {
        if (!showWeight) { weightText = ""; weightConfirmed = false; heightText = "" }
        if (!showAge) ageMonthsText = ""
    }

    // The leaflet-directions block (Moa, 2026-12-08): it appears only under the "no reviewed rule
    // applies" cards, never beside a calculated dose, and only when the dosage section's own source
    // text names this product. The scope marker on the same row is deliberately not used: a shared
    // "substance" scope says nothing about whose leaflet the words came from, and a name that does
    // not match this product must keep another brand's dosing off this medicine.
    val labelBlock = leaflet?.let { d ->
        val text = (if (arabic) (d.dosageAr ?: d.dosageEn) else d.dosageEn)?.trim()
        val source = d.sectionSources[if (arabic) "dosage_ar" else "dosage_en"]
            ?: d.sectionSources[if (arabic) "dosage_en" else "dosage_ar"]
        val brand = (if (arabic) (d.tradeNameAr ?: d.tradeNameEn) else d.tradeNameEn).trim()
        if (text.isNullOrBlank() || source == null) null
        else if (!sourceNamesProduct(source.second, d.tradeNameEn, d.tradeNameAr)) null
        else LabelBlock(text = text, brand = brand, source = source.second)
    }
    // Moa, 2026-12-08: a product with no leaflet at all gets its own state. The "no reviewed rule"
    // card tells the reader the product's label dosing is on its medicine page, which is true only
    // when a leaflet exists. Where the record is null or carries no section, that sentence sends
    // him to a page with no leaflet block on it, so this state says plainly that there is no leaflet
    // yet and promises nothing.
    val leafletMissing = leaflet?.let { d -> d.buildClinicalSections().none { it.hasContent } } ?: true
    val refused = when (val st = lookup) {
        null -> false
        is DoseLookup.NotCovered, is DoseLookup.NotApplicable -> true
        // Per form, not per ingredient: a rule that is not approved never reaches st.rules, so a
        // form that has rules at all is a form whose rules are all approved.
        is DoseLookup.Rules -> !(!reviewPending && st.rules.isNotEmpty() && st.rules.all { it.isApproved })
        is DoseLookup.Failed -> false
    }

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
            if (reviewPending) {
                Card {
                    Text(
                        if (arabic) "قواعد الجرعات تحت المراجعة" else "Dosing rules pending clinical review",
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "الحاسبة غير مفعّلة. لا تُحسب أي جرعة حتى تُعتمد القواعد المراجعة ويُفتح مفتاح الإصدار."
                        else "The calculator is not released. No dose is calculated until the reviewed rules are approved and the release switch is on.",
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
                            if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn,
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.SemiBold)
                            else YpType.Body.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedId = row.rowNo
                                selectedName = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                                query = ""; results = emptyList()
                            }.padding(vertical = 4.dp)
                        )
                    }
                }
            } else {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(selectedName ?: "",
                                style = if (arabic) YpType.DrugName.ar().copy(fontSize = 16.sp)
                                else YpType.DrugName.copy(fontSize = 16.sp))
                            Spacer(Modifier.height(2.dp))
                            Text(if (arabic) "الدواء المختار" else "Selected medicine",
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
                        }
                        Text(
                            if (arabic) "تغيير" else "Change",
                            style = YpType.Body.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = YpColor.MintDark),
                            modifier = Modifier.clickable {
                                selectedId = null; selectedName = null; lookup = null
                                indication = null; weightConfirmed = false
                            }
                        )
                    }
                }

                Card {
                    Text(
                        when {
                            !showWeight && showAge -> if (arabic) "العمر" else "Age"
                            showWeight && !showAge -> if (arabic) "الوزن" else "Weight"
                            else -> if (arabic) "الوزن والعمر" else "Weight and age"
                        },
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                    )
                    if (!showWeight || !showAge) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when {
                                !showWeight && showAge -> if (arabic) "جرعة هذا المستحضر تُحسب بالعمر وحده، فلا حاجة لكتابة الوزن."
                                else "This product is dosed by age alone, so there is no weight to enter."
                                showWeight && !showAge -> if (arabic) "جرعة هذا المستحضر تُحسب بالوزن وحده، فلا حاجة لكتابة العمر."
                                else "This product is dosed by weight alone, so there is no age to enter."
                                else -> ""
                            },
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                    Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S12)) {
                        if (showWeight) {
                            NumberField(
                                label = if (arabic) "الوزن (كجم)" else "Weight (kg)",
                                value = weightText, onValue = { weightText = it; weightConfirmed = false }, arabic = arabic,
                                modifier = Modifier.weight(1f)
                            )
                            NumberField(
                                label = if (arabic) "الطول (سم)" else "Height (cm)",
                                value = heightText, onValue = { heightText = it; weightConfirmed = false }, arabic = arabic,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (showAge) {
                            NumberField(
                                label = if (arabic) "العمر (شهور)" else "Age (months)",
                                value = ageMonthsText, onValue = { ageMonthsText = it; weightConfirmed = false }, arabic = arabic,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // Information when the height is there, a warning only when a rule on this card is
                    // actually dosed per square metre. On a card dosed by weight alone it is neither,
                    // so it does not render at all: a standing warning teaches people to ignore it.
                    if (showWeight && (bsaM2 != null || anyPerM2)) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (bsaM2 != null)
                                (if (arabic) "مساحة سطح الجسم: " else "Body surface area: ") +
                                    String.format(Locale.US, "%.2f", bsaM2) +
                                    (if (arabic) " م² (مستلر)" else " m² (Mosteller)")
                            else if (arabic) "مساحة سطح الجسم تحتاج الطول بالسنتيمتر، والجرعة المكتوبة لكل متر مربع لا يمكن عرضها بدونه. لا تُقدَّر من الوزن وحده."
                            else "Body surface area needs the height in cm, and a dose written per square metre cannot be shown without it. It is not estimated from weight alone.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = if (bsaM2 != null) YpColor.TextMuted else YpColor.Warning)
                            else YpType.Body.copy(fontSize = 12.sp, color = if (bsaM2 != null) YpColor.TextMuted else YpColor.Warning)
                        )
                    }
                    if (needsConfirm && !weightConfirmed) {
                        Spacer(Modifier.height(YpSpace.S8))
                        Text(
                            if (arabic) "هذا الوزن غير معتاد لهذا العمر. تأكد أنه مكتوب صحيحًا قبل الحساب."
                            else "This weight is unusual for this age. Check that it is typed correctly before calculating.",
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (arabic) "الوزن صحيح، احسب" else "The weight is right, calculate",
                            style = YpType.Body.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = YpColor.MintDark),
                            modifier = Modifier.clickable { weightConfirmed = true }
                        )
                    }
                }

                val state = lookup
                when (state) {
                    null -> Card {
                        Text(if (arabic) "جاري تحميل القواعد…" else "Loading rules…",
                            style = if (arabic) YpType.Body.ar() else YpType.Body)
                    }

                    is DoseLookup.NotCovered -> Card {
                        // Two states, never one: with a leaflet the label-dosing sentence is true and
                        // useful; without one there is no label text to point at, so the card says so.
                        Text(
                            if (leafletMissing) (if (arabic) "لا تتوفر نشرة دوائية لهذا المستحضر بعد." else "No leaflet is available for this medicine yet.")
                            else (if (arabic) "لا توجد قاعدة جرعة مراجعة لهذا الدواء" else "No reviewed dosing rule for this medicine"),
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (leafletMissing) (if (arabic) "لا توجد نشرة لهذا المستحضر، فلا يوجد نص نشرة ولا قاعدة جرعة. لا يُحسب أي شيء هنا." else "We have no leaflet for this product, so there is no label text and no dosing rule for it. Nothing is calculated here.")
                            else (if (arabic) "لم تُحسب أي جرعة. جرعة هذا المستحضر كما وردت في نشرته معروضة في صفحة الدواء، وليست بديلًا عن قرار الطبيب." else "Nothing is calculated here. This product's own label dosing is shown on its medicine page, and it is not a substitute for a prescriber's decision."),
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                    }

                    is DoseLookup.NotApplicable -> Card {
                        val multi = state.reason == "multi_ingredient"
                        val conflict = state.reason == "form_conflict"
                        val strengthMiss = state.reason == "strength_not_matched"
                        val suspended = state.reason == "rule_suspended"
                        val title = when {
                            multi -> if (arabic) "هذا المستحضر يحتوي على أكثر من مادة فعالة" else "This medicine has more than one active ingredient"
                            conflict -> if (arabic) "بيانات شكل المستحضر في الكتالوج تتعارض مع نص تركيزه" else "The catalog's form and strength disagree for this product"
                            strengthMiss -> if (arabic) "القاعدة المراجعة مكتوبة لقوة مختلفة" else "The reviewed rule is written for a different strength"
                            suspended -> if (arabic) "قاعدة هذا الشكل مكتوبة لكنها لم تُعتمد بعد" else "A rule for this form is written but not approved yet"
                            else -> if (arabic) "شكل هذا المستحضر غير مشمول في القاعدة" else "This product's form is not covered by the rule"
                        }
                        val body = when {
                            multi -> if (arabic) "قاعدة الجرعة المراجعة مكتوبة لمستحضر يحتوي هذه المادة وحدها، ولا تنطبق على الخليط. لم تُحسب جرعة." else "The reviewed rule is written for a product carrying this ingredient alone, so it does not apply to the combination. No dose was calculated."
                            conflict -> if (arabic) "الكتالوج يسجل شكل هذا المستحضر كأقراص أو كبسولات، ومكتوب تركيزه لكل مليلتر. لا يمكن الحكم بأي الحقلين صحيح، فلم تُطبق قاعدة ولم تُحسب جرعة حتى يُصحح الكتالوج." else "The catalog records this product as a tablet or capsule, while its strength is written per millilitre. Neither reading can be trusted as it stands, so no rule was applied and no dose was calculated until the catalog is corrected."
                            strengthMiss -> if (arabic) "قاعدة هذه المادة مكتوبة لقوة معينة، وقوة هذا المستحضر ليست هي، فلم تُحسب جرعة من قاعدة لا تنطبق عليه." else "The rule for this ingredient assumes a specific tablet strength, and this product's strength is not that one, so no dose was calculated from a rule that does not fit it."
                            suspended -> if (arabic) "القاعدة المكتوبة لهذا الشكل لم تُعتمد بعد، فلم تُحسب جرعة منها." else "The rule written for this form is not approved yet, so no dose was calculated from it."
                            else -> if (arabic) "القاعدة المراجعة مكتوبة لطريق إعطاء أو شكل آخر (أقراص أو حقن مثلًا)، ولا تنطبق على هذا المستحضر. لم تُحسب جرعة." else "The reviewed rule was written for a different route or form (tablets or injection, for example) and does not apply to this product. No dose was calculated."
                        }
                        Text(
                            title,
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            body,
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                        if ((conflict || strengthMiss || suspended) && !state.detail.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (if (suspended) (if (arabic) "ملاحظة القاعدة: " else "The rule's note: ")
                                 else if (strengthMiss) (if (arabic) "القاعدة مكتوبة لقوة: " else "Rule written for: ")
                                 else (if (arabic) "سجل الكتالوج: " else "Catalog record: ")) + state.detail,
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted)
                            )
                        }
                    }

                    is DoseLookup.Failed -> Card {
                        Text(
                            if (arabic) "تعذر تحميل قواعد الجرعات" else "Dosing rules could not be loaded",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(state.message, style = YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
                    }

                    is DoseLookup.Rules -> {
                        val approval = state.approval
                        // The ingredient record counts every form's rules, so one pending injection
                        // rule used to dark the approved tablets. The gate is this form's own rules:
                        // the resolver drops unapproved ones, so rules in hand are rules approved.
                        val formRules = state.rules
                        val formApproved = formRules.isNotEmpty() && formRules.all { it.isApproved }
                        val approved = !reviewPending && formApproved
                        if (!approved) {
                            Card {
                                Text(
                                    if (arabic) "لا توجد قاعدة جرعة مراجعة لهذا الدواء"
                                    else "No reviewed dosing rule for this medicine",
                                    style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                    else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (arabic) "قواعد هذه المادة مكتوبة من نص النشرة، لكنها لم تُعتمد بعد (${approval?.approvedCount ?: 0} من ${approval?.ruleCount ?: state.rules.size} قاعدة). لم تُحسب جرعة."
                                    else "The label rules for this ingredient are written but not approved yet (${approval?.approvedCount ?: 0} of ${approval?.ruleCount ?: state.rules.size} rules). No dose was calculated.",
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                )
                            }
                        } else {
                            Card {
                                Text(
                                    if (arabic) "اعتماد هذا الشكل" else "Approval for this form",
                                    style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    else YpType.Body.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    // No approver's name on the screen (owner, 8 Dec 2026). The date and
                                    // the rule version stay: they are what make a rule auditable later.
                                    if (approval?.isApproved == true)
                                        (if (arabic) "معتمدة" else "Approved") +
                                            " · " + (approval.approvedAt?.take(10) ?: "") + " · v" + approval.rulesVersion
                                    else if (arabic) "قواعد هذا الشكل معتمدة (${formRules.count { it.isApproved }} من ${formRules.size} قاعدة). أشكال أخرى من هذه المادة لم تُعتمد بعد."
                                    else "This form's rules are approved (${formRules.count { it.isApproved }} of ${formRules.size}). Other forms of this ingredient are not approved yet.",
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = if (formApproved) YpColor.MintDark else YpColor.Warning)
                                    else YpType.Body.copy(fontSize = 12.sp, color = if (formApproved) YpColor.MintDark else YpColor.Warning)
                                )
                            }

                            val indications = state.rules.map { it.indicationKey }.distinct()
                            if (indications.size > 1) {
                                Card {
                                    Text(
                                        if (arabic) "اختر الداعي" else "Choose the indication",
                                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (arabic) "جرعات هذا الدواء تختلف بحسب الداعي، ولا تُحسب جرعة قبل اختياره."
                                        else "This medicine's doses differ by indication, so no dose is calculated until one is chosen.",
                                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                        else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                    )
                                    Spacer(Modifier.height(YpSpace.S8))
                                    state.rules.map { it.indicationKey to it.indication(if (arabic) "ar" else "en") }
                                        .distinctBy { it.first }
                                        .forEach { (key, label) ->
                                            Chip(label = label, selected = indication == key, arabic = arabic) {
                                                indication = key
                                            }
                                            Spacer(Modifier.height(6.dp))
                                        }
                                }
                            }

                            val chosen = when {
                                indications.size == 1 -> indications.first()
                                else -> indication
                            }
                            val pool = state.rules.filter { chosen == null || it.indicationKey == chosen }
                            val maxDoses = pool.mapNotNull { it.dosesPerDayMax }.maxOrNull() ?: 1
                            // The count comes from the rule, never from a constant. A hardcoded 2 divided
                            // every once-daily amount by two, and with the selector hidden (maxDoses 1)
                            // there was no control on screen to undo it: Aziwok at 20 kg printed 100 mg
                            // and 2.5 mL where the label's 10 mg/kg once daily is 200 mg and 5 mL.
                            LaunchedEffect(chosen, maxDoses) { dosesPerDay = maxDoses }
                            if (maxDoses > 1 && pool.any { (it.dosesPerDayMin ?: it.dosesPerDayMax ?: 1) != maxDoses }) {
                                Card {
                                    Text(
                                        if (arabic) "عدد الجرعات في اليوم" else "Doses per day",
                                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (arabic) "النشرة تذكر مجموعًا يوميًا؛ اختيار عدد الجرعات يقسمه، ويُعرض الرقمان."
                                        else "The label states a daily total; choosing the number of doses divides it, and both numbers are shown.",
                                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                        else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted)
                                    )
                                    Spacer(Modifier.height(YpSpace.S8))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        (1..maxDoses).forEach { n ->
                                            Chip(label = "$n", selected = dosesPerDay == n, arabic = arabic) { dosesPerDay = n }
                                        }
                                    }
                                }
                            }

                            if (chosen == null) {
                                Card {
                                    Text(
                                        if (arabic) "لم يُحسب شيء بعد" else "Nothing calculated yet",
                                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else {
                                val applicable = pool.filter { it.matches(ageMonths, weight) }
                                val blockedByWeight = weight == null && pool.any { it.needsWeight }
                                when {
                                    applicable.isEmpty() -> Card {
                                        Text(
                                            if (arabic) "لا توجد قاعدة تنطبق على هذا العمر أو الوزن"
                                            else "No rule applies to this age or weight",
                                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "القواعد المتاحة لهذا الداعي لا تغطي هذه الفئة. لم تُحسب جرعة."
                                            else "The rules for this indication do not cover this group. No dose was calculated.",
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                        )
                                    }

                                    weight == null && blockedByWeight -> Card {
                                        Text(
                                            if (arabic) "أدخل الوزن" else "Enter the weight",
                                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "هذه القواعد محسوبة بالوزن، فلا تُحسب جرعة بدونه."
                                            else "These rules are dosed by body weight, so no dose is calculated without it.",
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                        )
                                    }

                                    needsConfirm && !weightConfirmed -> Card {
                                        Text(
                                            if (arabic) "بانتظار تأكيد الوزن" else "Waiting for weight confirmation",
                                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                                            else YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                                        )
                                    }

                                    else -> applicable.forEach { rule ->
                                        RuleCard(rule, weight, dosesPerDay, state.concentrationMgPerMl, bsaM2, arabic)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (refused && labelBlock != null) LabelDirectionsCard(labelBlock, arabic)

            Spacer(Modifier.height(YpSpace.S8))
        }

        YpBottomNav(activeId = "dose", arabic = arabic, onSelect = onSelectTab)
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
private fun Chip(label: String, selected: Boolean, arabic: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) YpColor.MintDark else YpColor.Bg)
            .border(1.dp, if (selected) YpColor.MintDark else YpColor.Border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            style = (if (arabic) YpType.Body.ar() else YpType.Body).copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) Color.White else YpColor.Text
            )
        )
    }
}

@Composable
private fun NumberField(label: String, value: String, onValue: (String) -> Unit, arabic: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
        else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(YpColor.Bg)
                .border(1.dp, YpColor.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { s -> onValue(s.filter { it.isDigit() || it == '.' || it == ',' }) },
                textStyle = YpType.Body.copy(color = YpColor.Text),
                cursorBrush = SolidColor(YpColor.MintDark),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                // The visible label is a sibling Text, so the field itself carried no name: a screen
                // reader read a bare text box, and a test could only find it by position.
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }
            )
        }
    }
}

private fun fmt(v: Double?): String = if (v == null) "-" else {
    val r = Math.round(v * 10.0) / 10.0
    if (r == Math.floor(r)) r.toInt().toString() else String.format(Locale.US, "%.1f", r)
}

/**
 * The unit a rule doses in, worded for the screen. A puff is never shown as a milligram and a
 * cream is never converted: the label states the unit, so the screen states the same one.
 */
private fun unitLabel(unit: String, count: Double, arabic: Boolean): String {
    val n = Math.round(count).toInt()
    return if (arabic) when (unit) {
        "puff" -> if (n == 2) "بختان" else if (n in 3..10) "بخات" else "بخة"
        "application" -> if (n == 2) "استخدامان" else if (n in 3..10) "استخدامات" else "استخدام"
        "drop" -> if (n == 2) "قطرتان" else if (n in 3..10) "قطرات" else "قطرة"
        "injection" -> if (n == 2) "حقنتان" else if (n in 3..10) "حقن" else "حقنة"
        "ml" -> "مل"
        else -> "مجم"
    } else when (unit) {
        "puff" -> if (n == 1) "puff" else "puffs"
        "application" -> if (n == 1) "application" else "applications"
        "drop" -> if (n == 1) "drop" else "drops"
        "injection" -> if (n == 1) "injection" else "injections"
        "ml" -> "mL"
        else -> "mg"
    }
}

@Composable
private fun RuleCard(rule: DoseRule, weightKg: Double?, dosesPerDay: Int, concentrationMgPerMl: Double?, bsaM2: Double?, arabic: Boolean) {
    val perDose = rule.amountPerDose(weightKg, dosesPerDay, bsaM2)
    val daily = rule.dailyAmount(weightKg, dosesPerDay, bsaM2)
    val unit = unitLabel(rule.doseUnit, perDose?.second ?: 1.0, arabic)
    val unitDaily = unitLabel(rule.doseUnit, daily?.second ?: 1.0, arabic)
    Card {
        Text(
            rule.indication(if (arabic) "ar" else "en"),
            style = if (arabic) YpType.DrugName.ar().copy(fontSize = 14.sp)
            else YpType.DrugName.copy(fontSize = 14.sp)
        )
        rule.conditionEn?.let { c ->
            Spacer(Modifier.height(2.dp))
            Text(
                if (arabic) (rule.conditionAr ?: c) else c,
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
            )
        }
        Spacer(Modifier.height(YpSpace.S8))
        if (rule.isPerM2 && bsaM2 == null) {
            // The rule is written per square metre and there is no height. Say that on the dose
            // line itself, so nobody reads a missing number as a rule that does not apply.
            Text(
                if (arabic) "لا يمكن عرض الجرعة بدون الطول: هذه القاعدة مكتوبة لكل متر مربع من مساحة سطح الجسم."
                else "The dose cannot be shown without the height: this rule is written per square metre of body surface area.",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
            )
        } else if (perDose == null && rule.isPerM2) {
            // A different sentence for a different fact: the height is there, the rule simply has no
            // per-square-metre amount to multiply. Conflating the two would tell a user to measure a
            // child again when measuring would not help.
            Text(
                if (arabic) "هذه القاعدة مكتوبة لكل متر مربع لكنها لا تحمل مبلغًا لكل متر مربع، فلا يمكن حساب جرعة منها."
                else "This rule is written per square metre but carries no per-square-metre amount, so no dose can be worked out from it.",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.Warning)
                else YpType.Body.copy(fontSize = 12.sp, color = YpColor.Warning)
            )
        }
        if (perDose != null) {
            val single = Math.abs(perDose.first - perDose.second) < 0.001
            Text(
                (if (arabic) "الجرعة الواحدة: " else "Per dose: ") +
                    (if (single) fmt(perDose.first) else fmt(perDose.first) + " – " + fmt(perDose.second)) +
                    " $unit",
                style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                else YpType.Body.copy(fontWeight = FontWeight.Bold)
            )
            if (rule.perDoseCapped(weightKg, dosesPerDay, bsaM2)) {
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) "المبلغ المحسوب أعلى من الحد الأقصى في النشرة، والرقم المعروض هو الحد الأقصى وليس ناتج الحساب."
                    else "The calculated amount is above the label's maximum, so the figure shown is the maximum, not the calculation.",
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.Warning)
                    else YpType.Body.copy(fontSize = 11.sp, color = YpColor.Warning)
                )
            }
            daily?.let { d ->
                Spacer(Modifier.height(2.dp))
                val dailySingle = Math.abs(d.first - d.second) < 0.001
                Text(
                    (if (arabic) "المجموع اليومي: " else "Daily total: ") +
                        (if (dailySingle) fmt(d.first) else fmt(d.first) + " – " + fmt(d.second)) + " $unitDaily" +
                        (if (rule.isPerDay) (if (arabic) "  (من النشرة كمبلغ يومي)" else "  (the label states a daily amount)") else ""),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
                if (rule.dailyCapped(weightKg, dosesPerDay, bsaM2)) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) "المجموع المحسوب أعلى من الحد الأقصى اليومي في النشرة، والرقم المعروض هو الحد الأقصى."
                        else "The calculated daily total is above the label's daily maximum, so the figure shown is the maximum.",
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.Warning)
                        else YpType.Body.copy(fontSize = 11.sp, color = YpColor.Warning)
                    )
                }
            }
            if (rule.doseUnit == "mg" && concentrationMgPerMl != null && concentrationMgPerMl > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    (if (arabic) "الحجم: " else "Volume: ") +
                        fmt(perDose.first / concentrationMgPerMl) + " - " +
                        fmt(perDose.second / concentrationMgPerMl) + " mL" +
                        (if (arabic) "  (من تركيز المستحضر في الكتالوج)" else "  (from the product's concentration in the catalog)"),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.MintDark)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.MintDark)
                )
            } else if (rule.doseUnit == "mg") {
                Spacer(Modifier.height(2.dp))
                Text(
                    if (arabic) "الحجم غير متاح لهذا المستحضر: التركيز غير مذكور في بيانات الكتالوج."
                    else "Volume is not available for this product: its concentration is not in the catalog data.",
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted)
                )
            }
            rule.maxSingleMg?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    (if (arabic) "سقف الجرعة الواحدة: " else "Per-dose ceiling: ") + fmt(it) + " " +
                        unitLabel(rule.doseUnit, it, arabic),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
            }
            rule.maxDailyMg?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    (if (arabic) "سقف اليوم: " else "Daily ceiling: ") + fmt(it) + " " +
                        unitLabel(rule.doseUnit, it, arabic),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            (if (arabic) (rule.freqAr ?: rule.freqEn ?: "") else (rule.freqEn ?: rule.freqAr ?: "")),
            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp)
            else YpType.Body.copy(fontSize = 12.sp)
        )
        if (rule.ageFloorAssumed) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "الحد الأدنى للعمر غير مذكور في النشرة، ويحتاج تأكيد المراجع."
                else "The label states no lower age bound for this regimen; the floor shown needs reviewer confirmation.",
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.Warning)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.Warning)
            )
        }
        rule.weightFloorNote?.let { n ->
            Spacer(Modifier.height(4.dp))
            Text(n, style = YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
        }
        val note = if (arabic) (rule.noteAr ?: rule.noteEn) else (rule.noteEn ?: rule.noteAr)
        note?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
            else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
        }
        Spacer(Modifier.height(YpSpace.S8))
        val publisher = rule.sourcePublisher?.trim().orEmpty()
        if (publisher.isNotEmpty()) {
            val egyptian = publisher.startsWith("Egyptian leaflet", ignoreCase = true)
            Text(
                if (arabic) (if (egyptian) "نشرة مصرية" else "مصدر غير مصري")
                else (if (egyptian) "Egyptian leaflet" else "Non-Egyptian source"),
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                publisher,
                style = YpType.Body.copy(fontSize = 10.sp, color = YpColor.TextMuted)
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            (if (arabic) "المصدر: " else "Source: ") + (rule.sourceTitle ?: "") + " · " + (rule.sourceSection ?: ""),
            style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
            else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
        )
        rule.sourceQuote?.let {
            Spacer(Modifier.height(2.dp))
            Text(if (DoseExcerptQuoted) "\"" + it + "\"" else it,
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.TextMuted)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
        }
        rule.sourceUrl?.let {
            Spacer(Modifier.height(2.dp))
            Text(it, style = YpType.Body.copy(fontSize = 10.sp, color = YpColor.MintDark))
        }
    }
}

/** The leaflet's own directions, with the source they came from. Shown only where nothing was
 *  calculated, so every number on this card is the leaflet's, never ours. */
private data class LabelBlock(val text: String, val brand: String, val source: String)

@Composable
private fun LabelDirectionsCard(block: LabelBlock, arabic: Boolean) {
    Card {
        Text(
            if (arabic) "إرشادات النشرة نفسها، وليست حسابًا من عندنا"
            else "The leaflet's own directions, not a calculation of ours",
            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = YpColor.MintDark)
            else YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.MintDark)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            block.brand,
            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            else YpType.Body.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        )
        Spacer(Modifier.height(6.dp))
        block.text.lines().filter { it.isNotBlank() }.forEach { line ->
            Text(
                line.trim(),
                style = if (arabic) YpType.Body.ar().copy(fontSize = 13.sp)
                else YpType.Body.copy(fontSize = 13.sp)
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            (if (arabic) "المصدر: " else "Source: ") + block.source,
            style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
            else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
        )
    }
}

/**
 * True only when the dosage section's own source text names this product.
 *
 * The source strings are written by hand ("DailyMed Benadryl Extra Strength Itch Stopping Cream
 * label", "Merck Neurobion SmPC 2017"), so the comparison ignores case, punctuation and spacing, and
 * accepts a truncated tail such as "Plu" for "Plus". A source that names no brand, or a different
 * brand, returns false: the block then stays hidden rather than putting another product's leaflet
 * dosing under this medicine. The scope marker on the same row is not consulted on purpose.
 */
internal fun sourceNamesProduct(source: String, tradeNameEn: String?, tradeNameAr: String?): Boolean {
    val hay = matchWords(source)
    if (hay.isEmpty()) return false
    return listOfNotNull(tradeNameEn, tradeNameAr).any { name ->
        val needle = matchWords(name)
        // A one-word name shorter than four letters is too generic to prove anything.
        if (needle.isEmpty()) false
        else if (needle.size == 1 && needle[0].length < 4) false
        else wordsNameProduct(hay, needle)
    }
}

/** Letters and digits only, lowercased, split into words. */
private fun matchWords(value: String): List<String> {
    val sb = StringBuilder()
    value.lowercase(Locale.ROOT).forEach { c -> sb.append(if (c.isLetterOrDigit()) c else ' ') }
    return sb.toString().split(' ').filter { it.isNotBlank() }
}

/** Whether the source's words contain the product name's words in order, tolerating a source word
 *  that is a truncation of the name's last word. */
private fun wordsNameProduct(hay: List<String>, needle: List<String>): Boolean {
    if (needle.isEmpty() || needle.size > hay.size) return false
    for (start in 0..hay.size - needle.size) {
        var hit = true
        for (j in needle.indices) {
            val h = hay[start + j]
            val n = needle[j]
            val last = j == needle.size - 1
            val wordHit = h == n || (last && h.length >= 3 && n.startsWith(h))
            if (!wordHit) { hit = false; break }
        }
        if (hit) return true
    }
    return false
}
