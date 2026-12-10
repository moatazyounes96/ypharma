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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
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

/**
 * Dose calculator.
 *
 * It shows the reviewed rules for one product's active ingredient, with the indication chosen by
 * the user, the label's own frequency, its ceilings, and the exact sentence each number came from.
 * It refuses instead of guessing: an ingredient with no rule, a product whose form the rule was not
 * written for, a combination product, or an age or weight outside the label's bands all produce a
 * stated refusal with no number.
 */
/**
 * True when a rule's publisher names an Egyptian source. Two shapes count, because the catalogue now
 * carries its own dosage text: the leaflet publisher line ("Egyptian leaflet - Ketofan") and the
 * catalogue line ("Package leaflet dosage text carried in the Egyptian catalogue, row 1594"). Both
 * are Egyptian, so neither may be badged as a non-Egyptian source (main, 18:57).
 */
internal fun isEgyptianSource(publisher: String?): Boolean {
    val p = publisher?.trim().orEmpty()
    if (p.isEmpty()) return false
    return p.startsWith("Egyptian leaflet", ignoreCase = true) ||
        p.contains("Egyptian catalogue", ignoreCase = true)
}

/**
 * The rule's own excerpt in the card's language: Arabic prefers source_quote_ar and falls back to the
 * English quote, English prefers the English quote. Null (or blank) means no excerpt line at all.
 */
internal fun sourceQuoteFor(rule: com.younes.ypharma.data.DoseRule, arabic: Boolean): String? {
    val q = if (arabic) (rule.sourceQuoteAr ?: rule.sourceQuote) else (rule.sourceQuote ?: rule.sourceQuoteAr)
    return q?.takeIf { it.isNotBlank() }
}

/** The source badge for a publisher line, in the app's language. */
internal fun sourceBadge(publisher: String?, arabic: Boolean): String = when {
    isEgyptianSource(publisher) -> if (arabic) "نشرة مصرية" else "Egyptian leaflet"
    else -> if (arabic) "مصدر غير مصري" else "Non-Egyptian source"
}

/**
 * The medicine last opened in the calculator, kept on the phone.
 *
 * The empty state used to be a search box over white space, which reads as a broken screen (main,
 * 23:35). A repeat user usually wants the same medicine again, so the card offers it back instead.
 * Nothing clinical is stored: only the row number and the name that was already on screen.
 */
private object DoseLastUsed {
    data class Entry(val id: Long, val category: String, val name: String)
    private const val PREFS = "yp_dose"
    fun read(ctx: android.content.Context): Entry? {
        val p = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val id = p.getLong("last_id", -1L)
        val cat = p.getString("last_category", "drugs")?.ifBlank { "drugs" } ?: "drugs"
        val name = p.getString("last_name", null)?.takeIf { it.isNotBlank() }
        return if (id > 0 && name != null) Entry(id, cat, name) else null
    }
    fun save(ctx: android.content.Context, id: Long, category: String, name: String) {
        if (id <= 0L) return
        ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit()
            .putLong("last_id", id)
            .putString("last_category", category.ifBlank { "drugs" })
            .putString("last_name", name)
            .apply()
    }
}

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
    var selectedCategory by remember { mutableStateOf("drugs") }
    var selectedProductId by remember { mutableStateOf<String?>(null) }
    var selectedName by remember { mutableStateOf(productName) }
    var weightText by remember { mutableStateOf("") }
    var ageMonthsText by remember { mutableStateOf("") }
    var lookup by remember { mutableStateOf<DoseLookup?>(null) }
    var reviewPending by remember { mutableStateOf(true) }
    // Whether the release switch could not be read at all (no connection, server down). The gate fails
    // closed either way, but the reason has to be told apart: telling a patient with no connection
    // that the calculator "is not released" is the app lying to him (main, 00:24).
    var releaseUnknown by remember { mutableStateOf(false) }
    var indication by remember { mutableStateOf<String?>(null) }
    var dosesPerDay by remember { mutableStateOf(1) }
    var weightConfirmed by remember { mutableStateOf(false) }
    // The liver-risk variant is opt-in: off means the plain rule set, which is the safe default.
    var liverRisk by remember { mutableStateOf(false) }
    // The package's own record, used only for the leaflet-directions block: the dosage section text
    // and the source it came from. It is not used for any calculation.
    var leaflet by remember { mutableStateOf<PackageDetail?>(null) }
    val ctx = LocalContext.current
    var lastUsed by remember { mutableStateOf(DoseLastUsed.read(ctx)) }

    LaunchedEffect(Unit) {
        val status = ClinicalReference.reviewStatus()
        releaseUnknown = status == null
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

    val selectedKey = selectedId?.takeIf { it > 0L }?.let { "$selectedCategory:$it" } ?: selectedProductId
    LaunchedEffect(selectedKey) {
        if (selectedKey == null) return@LaunchedEffect
        val id = selectedId?.takeIf { it > 0L }
        val pid = selectedProductId
        val cat = selectedCategory.ifBlank { "drugs" }
        lookup = null
        indication = null
        dosesPerDay = 1
        weightConfirmed = false
        liverRisk = false
        leaflet = null
        if (id != null) {
            selectedName?.takeIf { it.isNotBlank() }?.let { n ->
                DoseLastUsed.save(ctx, id, cat, n)
                lastUsed = DoseLastUsed.Entry(id, cat, n)
            }
            lookup = ClinicalReference.doseRulesForProduct(id)
            val detail = CloudCatalogRepository.fetchPackageDetail(cat, id)
            leaflet = if (detail is Resource.Success) detail.data else null
        } else if (pid != null) {
            val detail = com.younes.ypharma.data.v3.YpCatalog.detail(
                productId = pid,
                lang = if (arabic) "ar" else "en",
                category = cat,
                rowNo = 0L
            )
            when (detail) {
                is Resource.Success -> {
                    val pkg = detail.data
                    leaflet = pkg
                    if (pkg.rowNo > 0L) {
                        selectedName?.takeIf { it.isNotBlank() }?.let { n ->
                            DoseLastUsed.save(ctx, pkg.rowNo, cat, n)
                            lastUsed = DoseLastUsed.Entry(pkg.rowNo, cat, n)
                        }
                        lookup = ClinicalReference.doseRulesForProduct(pkg.rowNo)
                    } else {
                        lookup = com.younes.ypharma.data.DoseLookup.NotCovered
                    }
                }
                is Resource.Error -> lookup = com.younes.ypharma.data.DoseLookup.Failed(detail.message)
                Resource.Loading -> Unit
            }
        }
    }

    // B-02: an Arabic keyboard types Arabic-Indic digits, and "\u0667\u0660".toDoubleOrNull() is null
    // with no error, so the dose silently never calculated. Normalise the digits, keep the comma rule.
    val weight = normalizeDigits(weightText).replace(',', '.').toDoubleOrNull()
    val ageMonths = normalizeDigits(ageMonthsText).replace(',', '.').toDoubleOrNull()
    val needsConfirm = weight != null && ClinicalReference.weightNeedsConfirmation(ageMonths, weight)
    // Moa, 09:08:35: show the field the rules actually use. A rule dosed per kg needs a weight, and a
    // rule with an age band needs an age; when no applicable rule needs one of them, that box is not
    // shown, and the value it last held is cleared so a hidden field can never reach the calculation.
    val rulePool = (lookup as? DoseLookup.Rules)?.rules.orEmpty()
    // A weight band needs the weight box as much as a per-kg dose does (rule 350 is a fixed 1 g for
    // over 50 kg), and a child-only rule needs the age box even when it carries no age band.
    val showWeight = rulePool.isEmpty() || rulePool.any { it.needsWeight || it.hasWeightBand }
    val showAge = rulePool.isEmpty() ||
        rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null || it.isChildPopulation }
    val hasLiverRiskVariant = rulePool.any { it.indicationKey.endsWith("_liver_risk") }
    LaunchedEffect(showWeight, showAge) {
        if (!showWeight) { weightText = ""; weightConfirmed = false }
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

    Column(Modifier.fillMaxSize()) {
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
                        if (releaseUnknown) (if (arabic) "تعذّر التحقق من حالة الإصدار" else "Release state unavailable")
                        else (if (arabic) "قواعد الجرعات تحت المراجعة" else "Dosing rules pending clinical review"),
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold, color = YpColor.Warning)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (releaseUnknown)
                            (if (arabic) "لم يستطع التطبيق التحقق من حالة الإصدار الآن، فلا تُحسب أي جرعة. تحقّق من الاتصال ثم افتح هذه الشاشة مرة أخرى."
                             else "The app could not check the release state just now, so no dose is calculated. Check your connection and open this screen again.")
                        else
                            (if (arabic) "الحاسبة غير مفعّلة. لا تُحسب أي جرعة حتى تُعتمد القواعد المراجعة ويُفتح مفتاح الإصدار."
                             else "The calculator is not released. No dose is calculated until the reviewed rules are approved and the release switch is on."),
                        style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    )
                }
            }

            if (selectedKey == null) {
                Card {
                    Text(
                        if (arabic) "ابحث عن الدواء" else "Search for a medicine",
                        style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                        else YpType.Body.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(YpSpace.S8))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.background)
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
                    if (query.trim().isEmpty()) {
                        // Not a blank page: the medicine opened last time comes back as one row, and a
                        // line says what the calculator will and will not answer.
                        Spacer(Modifier.height(YpSpace.S10))
                        lastUsed?.let { last ->
                            Text(
                                if (arabic) "آخر دواء استخدمته" else "Last used",
                                style = (if (arabic) YpType.Body.ar() else YpType.Body)
                                    .copy(fontSize = 11.sp, color = YpColor.TextMuted)
                            )
                            Spacer(Modifier.height(YpSpace.S2))
                            Text(
                                last.name,
                                style = (if (arabic) YpType.Body.ar() else YpType.Body)
                                    .copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedCategory = last.category
                                    selectedProductId = null
                                    selectedId = last.id
                                    selectedName = last.name
                                }.padding(vertical = 4.dp)
                            )
                            Spacer(Modifier.height(YpSpace.S8))
                        }
                        Text(
                            if (arabic) "اكتب حرفين على الأقل. تُحسب الجرعة للدواء الذي له قاعدة مراجعة، ولغيره تقول البطاقة ذلك صريحًا."
                            else "Type at least two letters. A dose is calculated only for a medicine with a reviewed rule; for anything else the card says so plainly.",
                            style = (if (arabic) YpType.Body.ar() else YpType.Body)
                                .copy(fontSize = 12.sp, color = YpColor.TextMuted)
                        )
                    }
                    results.forEach { row ->
                        Spacer(Modifier.height(YpSpace.S8))
                        Text(
                            if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn,
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.SemiBold)
                            else YpType.Body.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (row.rowNo > 0L || !row.productId.isNullOrBlank()) {
                                    selectedCategory = row.category.ifBlank { "drugs" }
                                    selectedProductId = row.productId
                                    selectedId = row.rowNo.takeIf { it > 0L }
                                    selectedName = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                                    query = ""; results = emptyList()
                                }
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
                                selectedId = null; selectedProductId = null; selectedCategory = "drugs"
                                selectedName = null; lookup = null
                                indication = null; dosesPerDay = 1; weightConfirmed = false
                                liverRisk = false; leaflet = null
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
                        }
                        if (showAge) {
                            NumberField(
                                label = if (arabic) "العمر (شهور)" else "Age (months)",
                                value = ageMonthsText, onValue = { ageMonthsText = it; weightConfirmed = false }, arabic = arabic,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (hasLiverRiskVariant) {
                        Spacer(Modifier.height(YpSpace.S8))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (arabic) "عوامل خطر على الكبد" else "Liver risk factors",
                                style = if (arabic) YpType.Body.ar() else YpType.Body
                            )
                            Switch(checked = liverRisk, onCheckedChange = { on ->
                                liverRisk = on
                                // The chips and the toggle are two ways of saying the same thing, so the
                                // toggle picks the matching indication too. Without this the card said
                                // "Nothing calculated yet" with the toggle already on, because the dose
                                // waits for an indication and the toggle never set one: the 4 g / 3 g
                                // pair could not be reached at all (run 48167068608).
                                val keys = rulePool.map { it.indicationKey }.distinct()
                                keys.firstOrNull { it.endsWith("_liver_risk") == on }?.let { indication = it }
                            })
                        }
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
                        // The lookup's own message comes from the data layer in English; it belongs
                        // in the English UI only, not under an Arabic heading.
                        if (!arabic) Text(state.message, style = YpType.Body.copy(fontSize = 11.sp, color = YpColor.TextMuted))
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
                                                // Choosing the risk-factor indication by hand leaves the
                                                // toggle on, and choosing the plain one leaves it off, so
                                                // the two controls never disagree.
                                                liverRisk = key.endsWith("_liver_risk")
                                            }
                                            Spacer(Modifier.height(6.dp))
                                        }
                                }
                            }

                            val chosen = when {
                                indications.size == 1 -> indications.first()
                                else -> indication
                            }
                            // The toggle prefers the risk-factor variant and falls back to the plain
                            // rule set when the pool has no variant, so it is never a dead control.
                            val riskRules = if (liverRisk && hasLiverRiskVariant)
                                state.rules.filter { it.indicationKey.endsWith("_liver_risk") }
                            else
                                state.rules.filter { !it.indicationKey.endsWith("_liver_risk") }
                            val pool = riskRules.filter { chosen == null || it.indicationKey == chosen }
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
                                val applicable = pool.filter { it.matchesKnownPatient(ageMonths, weight) }
                                val blockedByWeight = weight == null && pool.any { it.needsWeight || it.hasWeightBand }
                                // An age floor is tested against a typed age, so a pool whose rules
                                // carry one and a patient with no age typed is a question, not an
                                // answer: ask for the age instead of saying no rule applies.
                                // Ask for the age only when typing one can change the answer: a pool
                                // holding more than one population, where the age chooses between
                                // them, or a pool holding a rule with an age band of its own. An
                                // adult-only pool with no bands renders without asking.
                                val populations = pool.map { it.population.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
                                val blockedByAge = ageMonths == null &&
                                    (populations.size > 1 || pool.any { it.hasAgeBand })
                                when {
                                    // A weight the rule needs and does not have is a question, not an
                                    // answer: the weight prompt below comes before "nothing applies".
                                    applicable.isEmpty() && !blockedByWeight && !blockedByAge -> Card {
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
                                            if (arabic) "أدخل وزن الجسم لحساب الجرعة لهذه القواعد."
                                            else "Enter a body weight to calculate the dose for these rules.",
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                            else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                                        )
                                    }

                                    applicable.isEmpty() && blockedByAge -> Card {
                                        Text(
                                            if (arabic) "أدخل العمر" else "Enter the age",
                                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "أدخل عمر المريض لحساب الجرعة لهذه القواعد."
                                            else "Enter the patient's age to calculate the dose for these rules.",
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
                                        RuleCard(rule, weight, dosesPerDay, state.concentrationMgPerMl, arabic)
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

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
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
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(androidx.compose.material3.MaterialTheme.colorScheme.background)
                .border(1.dp, YpColor.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = { s -> onValue(s.filter { it.isDigit() || it == '.' || it == ',' }) },
                textStyle = YpType.Body.copy(color = YpColor.Text),
                cursorBrush = SolidColor(YpColor.MintDark),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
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
    // A unit the app does not know used to be labelled "mg"/"مجم", which invents a milligram figure
    // for a rule that never said milligrams: an IU, mcg or gram rule would read as mg on a clinical
    // dose line (review H-07). Every unit the app can name is listed; anything else is shown exactly
    // as the dataset writes it, so the screen can be wrong only in the way the source is wrong.
    val u = unit.trim().lowercase()
    return if (arabic) when (u) {
        "puff" -> if (n == 2) "بختان" else if (n in 3..10) "بخات" else "بخة"
        "application" -> if (n == 2) "استخدامان" else if (n in 3..10) "استخدامات" else "استخدام"
        "drop" -> if (n == 2) "قطرتان" else if (n in 3..10) "قطرات" else "قطرة"
        "injection" -> if (n == 2) "حقنتان" else if (n in 3..10) "حقن" else "حقنة"
        "ml" -> "مل"
        "mg" -> "مجم"
        "mcg" -> "ميكروجرام"
        "g" -> "جم"
        "iu" -> "وحدة دولية"
        else -> unit.trim()
    } else when (u) {
        "puff" -> if (n == 1) "puff" else "puffs"
        "application" -> if (n == 1) "application" else "applications"
        "drop" -> if (n == 1) "drop" else "drops"
        "injection" -> if (n == 1) "injection" else "injections"
        "ml" -> "mL"
        "mg" -> "mg"
        "mcg" -> "mcg"
        "g" -> "g"
        "iu" -> "IU"
        else -> unit.trim()
    }
}

@Composable
private fun RuleCard(rule: DoseRule, weightKg: Double?, dosesPerDay: Int, concentrationMgPerMl: Double?, arabic: Boolean) {
    val perDose = rule.amountPerDose(weightKg, dosesPerDay)
    val daily = rule.dailyAmount(weightKg, dosesPerDay)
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
        if (perDose != null) {
            val single = Math.abs(perDose.first - perDose.second) < 0.001
            Text(
                (if (arabic) "الجرعة الواحدة: " else "Per dose: ") +
                    (if (single) fmt(perDose.first) else fmt(perDose.first) + " – " + fmt(perDose.second)) +
                    " $unit",
                style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                else YpType.Body.copy(fontWeight = FontWeight.Bold)
            )
            daily?.let { d ->
                Spacer(Modifier.height(2.dp))
                Text(
                    (if (arabic) "المجموع اليومي: " else "Daily total: ") + fmt(d.first) + " – " + fmt(d.second) + " $unitDaily" +
                        (if (rule.isPerDay) (if (arabic) "  (من النشرة كمبلغ يومي)" else "  (the label states a daily amount)") else ""),
                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = YpColor.TextMuted)
                    else YpType.Body.copy(fontSize = 12.sp, color = YpColor.TextMuted)
                )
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
            Text(
                sourceBadge(publisher, arabic),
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
        // M-07: the source line is two optional parts joined by a separator, so a missing section
        // must not leave a trailing " · " and a missing title must not open with an empty name.
        // A rule that names neither has no source line to show at all, so it gets no "Source:"
        // label: a label with nothing after it claims a source the card cannot name.
        val sourceLine = listOfNotNull(
            rule.sourceTitle?.trim()?.takeIf { it.isNotEmpty() },
            rule.sourceSection?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" · ")
        if (sourceLine.isNotEmpty()) {
            Text(
                (if (arabic) "المصدر: " else "Source: ") + sourceLine,
                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = YpColor.MintDark)
                else YpType.Body.copy(fontSize = 11.sp, color = YpColor.MintDark)
            )
        }
        // The excerpt in the card's language, with the same fallback the frequency and note lines use:
        // an Arabic card shows source_quote_ar when the rule has one and the English quote otherwise.
        // A rule with no excerpt at all shows no excerpt line, never an empty one.
        sourceQuoteFor(rule, arabic)?.let {
            Spacer(Modifier.height(2.dp))
            // The label's own text, shown as an excerpt. No quotation marks: the card cannot
            // guarantee that a future rule's text is contiguous verbatim, so it does not make a
            // typographic claim a later writer could break.
            Text(it,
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

/** Arabic-Indic and Persian digits as ASCII, so a number typed on an Arabic keyboard parses
 *  the same as one typed on a Latin keyboard. */
private fun normalizeDigits(s: String): String {
    if (s.none { it in '\u0660'..'\u0669' || it in '\u06F0'..'\u06F9' }) return s
    val out = StringBuilder(s.length)
    for (ch in s) out.append(
        when (ch) {
            in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
            in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
            else -> ch
        }
    )
    return out.toString()
}
