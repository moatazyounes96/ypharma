package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.DoseConversion
import com.younes.pharmadex.data.*
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private class SimplePicked(val pdMed: String?, val row: Long, val name: String)

private class SimpleDraft(
    val name: String, val amount: String, val unit: String, val form: DosageForm, val times: Int,
)

/**
 * The owner's concept sheet, as colour and shape only (26 Dec 2026: «خد منه الكونسبت بس وخلينا بنظامنا
 * عادى»). The palette, the obsidian header gradient, the card edge and the rounded fields come from
 * it; the screens, their order and their behaviour stay ours.
 */
private object Concept {
    val HeaderTop = Color(0xFF1B202A)
    val Obsidian = Color(0xFF111318)
    val HeaderBottom = Color(0xFF0B0D11)
    val Blue = Color(0xFF0EA5E9)
    val BlueDeep = Color(0xFF0284C7)
    val Cyan = Color(0xFF14B8C4)
    val Danger = Color(0xFFEF4444)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF1F4F8)
    val Border = Color(0xFFE2E8F0)
    val TextMuted = Color(0xFF64748B)
    val headerBrush = Brush.linearGradient(listOf(HeaderTop, Obsidian, HeaderBottom))
    val ctaBrush = Brush.linearGradient(listOf(Blue, BlueDeep))
}

/**
 * One page: the medicine, then age and weight, then every regimen that applies. Same parameters as
 * DoseScreen so the navigation swaps by name only.
 */
@Composable
fun DoseSimpleScreen(
    arabic: Boolean = false,
    productId: Long? = null,
    productName: String? = null,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
) {
    val ctx = LocalContext.current
    fun t(ar: String, en: String) = if (arabic) ar else en
    var picked by remember(productId) {
        mutableStateOf(productId?.takeIf { it > 0 }?.let { SimplePicked(null, it, productName.orEmpty()) })
    }
    var closed by remember { mutableStateOf<Boolean?>(null) }
    var reminder by remember { mutableStateOf<SimpleDraft?>(null) }

    // Unknown reads as closed until the check has answered.
    LaunchedEffect(Unit) {
        closed = withContext(Dispatchers.IO) {
            val status = LocalDose.status(ctx)
            (status != null && status != "open") || !DeviceDb.hasDatabase(ctx, DeviceDb.Part.Doses)
        }
    }

    val four = com.younes.pharmadex.ui.theme.rememberFourThemeTokens()
    val tokens = ddTokens()
    fun back() { if (picked != null && productId == null) picked = null else onBack() }

    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        // The calculator keeps the app's own chrome: the curved four-theme header with the wordmark
        // and a back arrow, and the floating bottom bar (owner, 26 Dec 2026: the plain Column read as
        // a page outside the app). The body is DdScreenFrame's own scrolling column.
        DdScreenFrame(
            tokens = tokens.copy(header = Concept.headerBrush, headerTop = Concept.HeaderTop),
            background = four.canvas,
            header = {
                DoseHeaderFour(
                    tokens = four,
                    ar = arabic,
                    title = picked?.name?.takeIf { it.isNotBlank() }
                        ?: t("حاسبة الجرعة", "Dose calculator"),
                    subtitle = if (picked == null) t("اختار الدواء بالاسم", "Pick the medicine by name")
                    else t("أدخل السن والوزن لعرض الجرعات", "Enter the age and weight to see the doses"),
                    onBack = { back() },
                )
            },
            bottomBar = { PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
        ) {
            val p = picked
            when {
                closed == null -> CircularProgressIndicator()
                closed == true -> {
                    Text(t("الحاسبة غير متاحة حالياً.", "The calculator is not available."))
                    Button(onClick = onOpenUpdates) { Text(t("التحديثات", "Updates")) }
                }
                p == null -> SimpleSearch(arabic) { picked = it }
                else -> key(p.row, p.pdMed) { SimpleCalculator(arabic, p) { reminder = it } }
            }
        }
    }

    reminder?.let { d ->
        DoseReminderSheet(
            arabic = arabic, initialName = d.name, initialAmount = d.amount, initialUnit = d.unit,
            form = d.form, dosesPerDay = d.times, rangeNote = null,
            onDismiss = { reminder = null },
            onSaved = { reminder = null; onOpenReminders() },
        )
    }
}

@Composable
private fun SimpleSearch(arabic: Boolean, onPick: (SimplePicked) -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    OutlinedTextField(
        value = query, onValueChange = { query = it }, singleLine = true,
        label = { Text(if (arabic) "اسم الدواء" else "Medicine name") },
        modifier = Modifier.fillMaxWidth().testTag("dose-search"),
    )
    LaunchedEffect(query) {
        results = emptyList()
        message = null
        if (query.trim().length < 2) return@LaunchedEffect
        delay(300)
        message = if (arabic) "جاري البحث…" else "Searching…"
        val found = try {
            loadCatalogResults(query.trim(), null, localContext = ctx)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Resource.Error(e.message ?: "", isOffline = true)
        }
        if (found is Resource.Success) {
            results = found.data.filter { com.younes.pharmadex.CategoryLabels.isDrugDepartment(it.category) }
            message = if (results.isEmpty()) (if (arabic) "مفيش نتائج" else "No results") else null
        } else {
            message = if (arabic) "تعذّر البحث" else "Search failed"
        }
    }
    message?.let { Text(it) }
    results.take(30).forEach { row ->
        val name = (if (arabic) row.tradeNameAr ?: row.tradeNameEn else row.tradeNameEn).orEmpty()
        Card(
            Modifier.fillMaxWidth().clickable {
                onPick(SimplePicked(row.productId?.takeIf { it.startsWith("PD-") }, row.rowNo, name))
            },
        ) { Text(name, Modifier.padding(14.dp)) }
    }
}

private fun number(text: String): Double? =
    normalizeDigits(text.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()

@Composable
private fun SimpleField(label: String, value: String, tag: String, onValue: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onValue, singleLine = true, label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(tag).onFocusChanged { focused = it.isFocused },
        shape = RoundedCornerShape(15.dp),
        textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Concept.Surface,
            unfocusedContainerColor = Concept.Surface,
            focusedBorderColor = Concept.Blue,
            unfocusedBorderColor = Concept.Border,
            focusedLabelColor = Concept.BlueDeep,
            unfocusedLabelColor = Concept.TextMuted,
        ),
    )
}

/** The concept's segmented toggle: a recessed track with the chosen option as a raised pill. */
@Composable
private fun Segmented(options: List<String>, selected: Int, tag: String, onSelect: (Int) -> Unit) {
    Row(
        Modifier.testTag(tag).clip(RoundedCornerShape(10.dp)).background(Concept.SurfaceAlt)
            .border(1.dp, Concept.Border, RoundedCornerShape(10.dp)).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier.clip(RoundedCornerShape(8.dp))
                    .background(if (active) Concept.Surface else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Concept.BlueDeep else Concept.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun SimpleCalculator(arabic: Boolean, picked: SimplePicked, onRemind: (SimpleDraft) -> Unit) {
    val ctx = LocalContext.current
    fun t(ar: String, en: String) = if (arabic) ar else en
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf<DosePlanRepository.Loaded?>(null) }

    var age by remember { mutableStateOf("") }
    var inMonths by remember { mutableStateOf(false) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var creatinine by remember { mutableStateOf("") }
    var female by remember { mutableStateOf<Boolean?>(null) }
    var confirmed by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf<DosePlan?>(null) }
    // Any edit removes the old answer, so a number never sits beside another patient.
    fun edited() { plan = null; confirmed = false }

    // The product's own leaflet directions, shown only where no reviewed rule answers (owner, 26 Dec
    // 2026). Read before the first return so the no-rule card can show it too.
    var label by remember(picked.pdMed) { mutableStateOf<SimpleLabel?>(null) }
    LaunchedEffect(picked.pdMed, arabic) {
        label = withContext(Dispatchers.IO) { loadSimpleLabel(ctx, picked.pdMed, arabic) }
    }

    LaunchedEffect(Unit) {
        try {
            loaded = withContext(Dispatchers.IO) {
                val pd = picked.pdMed ?: DeviceDb.open(ctx, DeviceDb.Part.Medicines)
                    ?.let { LocalDoseGeneric.pdMedForRow(it, picked.row) }
                pd?.let { DosePlanRepository.load(ctx, it) }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PdDose", "dose load failed", e)
            failed = true
        }
        loading = false
    }

    if (picked.name.isNotBlank()) Text(picked.name, style = MaterialTheme.typography.titleMedium)
    val data = loaded
    if (loading) { CircularProgressIndicator(); return }
    if (failed) { Text(t("تعذّر قراءة بيانات الجرعات.", "The dose data could not be read.")); return }
    if (data == null || data.rules.isEmpty()) {
        Text(t("لا توجد جرعة موثقة لهذا المنتج.", "No documented dose for this product."))
        label?.let { SimpleLabelCard(it, arabic) }
        return
    }

    val ageMonths = number(age)?.let { if (inMonths) it else it * 12.0 }?.takeIf { it in 0.0..1440.0 }
    val kg = number(weight)?.takeIf { it > 0.0 && it <= 150.0 }
    val weightBad = weight.isNotBlank() && kg == null
    val child = ageMonths != null && ageMonths < 216.0
    val odd = kg != null && ClinicalReference.weightNeedsConfirmation(ageMonths, kg)

    SimpleField(t("السن", "Age"), age, "dose-age") { age = it; edited() }
    Segmented(
        listOf(t("سنين", "Years"), t("شهور", "Months")),
        if (inMonths) 1 else 0,
        "dose-age-unit",
    ) { i -> inMonths = i == 1; edited() }
    SimpleField(t("الوزن (كجم)", "Weight (kg)"), weight, "dose-weight") { weight = it; edited() }
    if (weightBad) Text(t("الوزن المقبول لحد 150 كجم.", "Weight must be up to 150 kg."))

    // Extra inputs appear only when a rule for this age asks for them.
    val needs = ageMonths?.let {
        DosePlanner.plan(data.rules, PlanPatient(it, kg), data.product).needs
    }.orEmpty()
    if (PlanNeed.HEIGHT in needs) SimpleField(t("الطول (سم)", "Height (cm)"), height, "dose-height") { height = it; edited() }
    if (PlanNeed.CREATININE in needs) {
        SimpleField(t("الكرياتينين mg/dL (اختياري)", "Creatinine mg/dL (optional)"), creatinine, "dose-scr") {
            creatinine = it; edited()
        }
        if (creatinine.isNotBlank()) Segmented(
            listOf(t("ذكر", "Male"), t("أنثى", "Female")),
            if (female == true) 1 else 0,
            "dose-sex",
        ) { i -> female = i == 1; edited() }
    }

    val ready = ageMonths != null && !weightBad && (!child || kg != null) &&
        (creatinine.isBlank() || (number(creatinine)?.let { it in 0.1..20.0 } == true && female != null))
    if (odd && ready) Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(confirmed, { confirmed = it })
        Text(t("أؤكد إن الوزن صحيح", "I confirm the weight"))
    }
    val go = ready && (!odd || confirmed)
    val show = {
        plan = DosePlanner.plan(
            data.rules,
            PlanPatient(ageMonths!!, kg, number(height), number(creatinine), female == true),
            data.product,
        )
    }
    if (go) {
        // The concept's call to action: a blue gradient pill with its own lift.
        Box(
            Modifier.fillMaxWidth().testTag("dose-go").clip(RoundedCornerShape(15.dp))
                .background(Concept.ctaBrush).clickable { show() }.padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                t("اعرض الجرعات", "Show doses"),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    } else {
        Button(
            enabled = false,
            onClick = {},
            modifier = Modifier.fillMaxWidth().testTag("dose-go"),
            shape = RoundedCornerShape(15.dp),
        ) { Text(t("اعرض الجرعات", "Show doses")) }
    }

    plan?.let { pl ->
        SimpleAnswers(arabic, picked.name, pl, data.product, onRemind)
        // Nothing was calculated: the leaflet's own directions are the only thing left to show, and
        // they are the product's own words, not a figure of ours.
        val answered = pl.groups.values.flatten().any { it.dose != null && it.timing != null }
        if (!answered) label?.let { SimpleLabelCard(it, arabic) }
    }
}

private fun fmt(v: Double): String {
    val r = (v * 100.0).roundToInt() / 100.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

private fun span(a: String, b: String) = if (a == b) a else "$a - $b"

/** The big line: tablets or ml when the product allows it, otherwise the rule's own unit. */
private fun headline(d: Dose, product: PlanProduct, arabic: Boolean): String {
    val lo = d.lowProduct as? DoseConversion.Result.Amount
    val hi = d.highProduct as? DoseConversion.Result.Amount
    return when {
        lo?.count != null && hi?.count != null ->
            span("${lo.count}", "${hi.count}") + if (arabic) " قرص/كبسولة" else " tablet/capsule"
        lo?.ml != null && hi?.ml != null -> span(fmt(lo.ml), fmt(hi.ml)) + if (arabic) " مل" else " ml"
        else -> span(fmt(d.low), fmt(d.high)) + " " + d.unit
    }
}

private fun timingText(t: Timing, arabic: Boolean): String {
    val every = t.hoursMin?.let { lo ->
        val hours = span(fmt(lo), fmt(t.hoursMax ?: lo))
        if (arabic) "كل $hours ساعة" else "every $hours h"
    } ?: t.timesMin?.let { lo ->
        val times = span(fmt(lo), fmt(t.timesMax ?: lo))
        if (arabic) "$times مرة يومياً" else "$times times a day"
    }
    return when {
        t.once -> if (arabic) "جرعة واحدة" else "single dose"
        t.asNeeded -> listOfNotNull(if (arabic) "عند اللزوم" else "as needed", every).joinToString("، ")
        else -> every.orEmpty()
    }
}

private fun blockText(b: Block, arabic: Boolean): String {
    fun t(ar: String, en: String) = if (arabic) ar else en
    return when (b) {
        Block.TEXT_ONLY -> t("الجرعة نصية، راجع المصدر", "Text only, see the source")
        Block.NO_FREQUENCY -> t("التكرار غير محدد", "Frequency not stated")
        Block.DAILY_AS_SINGLE -> t("المصدر يذكر إجمالي يومي غير مقسّم", "Source states a daily total")
        Block.CONCENTRATION -> t("الرقم تركيز وليس جرعة", "The figure is a concentration")
        Block.CRCL_AS_DOSE -> t("تنبيه كلوي، راجع المصدر", "Renal note, see the source")
        Block.SUSPECT_CAP -> t("الحد الأقصى المسجل غير موثوق", "Recorded maximum is unreliable")
        Block.CAP_UNIT -> t("الحد الأقصى بوحدة مختلفة", "Maximum is in another unit")
        Block.UNSUPPORTED_PERIOD -> t("نظام لا يُحسب آلياً", "Schedule cannot be calculated")
        Block.NEEDS_WEIGHT -> t("أدخل الوزن", "Enter the weight")
        Block.NEEDS_HEIGHT -> t("أدخل الطول", "Enter the height")
        Block.RENAL_APPLIES -> t("الجرعة العادية لا تنطبق على حالة الكلى", "Usual dose does not apply to this kidney function")
        Block.RENAL_HEPATIC_GATED -> t("الجرعة تعتمد على وظائف الكلى أو الكبد، راجع المصدر", "The dose depends on kidney or liver function, see the source")
    }
}

/** The concept's tinted message blocks: danger, warning, information. */
private enum class ConceptBlockKind { DANGER, WARN, INFO }

@Composable
private fun ConceptBlock(kind: ConceptBlockKind, text: String) {
    val (bg, border, ink) = when (kind) {
        ConceptBlockKind.DANGER -> Triple(Color(0xFFFEF2F2), Color(0xFFFECACA), Color(0xFFB91C1C))
        ConceptBlockKind.WARN -> Triple(Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFFB45309))
        ConceptBlockKind.INFO -> Triple(Color(0xFFF0F9FF), Color(0xFFBAE6FD), Color(0xFF0369A1))
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
    ) { Text(text, color = ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
}

@Composable
private fun SimpleAnswers(
    arabic: Boolean,
    name: String,
    plan: DosePlan,
    product: PlanProduct,
    onRemind: (SimpleDraft) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val error = MaterialTheme.colorScheme.error

    plan.alerts.forEach { a ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    when (a.kind) {
                        RenalAlert.CONTRAINDICATED -> t("ممنوع", "Contraindicated")
                        RenalAlert.NOT_RECOMMENDED -> t("غير موصى به", "Not recommended")
                        RenalAlert.CHECK_TEXT -> t("تنبيه كلوي", "Renal note")
                    },
                    color = error, fontWeight = FontWeight.Bold,
                )
                Text(a.sourceText)
            }
        }
    }
    if (plan.renalCaution) {
        ConceptBlock(
            ConceptBlockKind.DANGER,
            t("تنبيه: الدواء له تعديل في قصور الكلى.", "Caution: dose may need adjustment in kidney impairment."),
        )
    }
    if (plan.hepaticCaution) {
        ConceptBlock(
            ConceptBlockKind.DANGER,
            t("تنبيه: الدواء له تعديل في قصور الكبد.", "Caution: dose may need adjustment in liver impairment."),
        )
    }
    plan.crcl?.let { ConceptBlock(ConceptBlockKind.INFO, "CrCl ≈ ${it.roundToInt()} mL/min") }
    if (plan.renalUnchecked) {
        ConceptBlock(
            ConceptBlockKind.DANGER,
            t("يوجد تعديل كلوي لهذا الدواء ولم يتم تطبيقه.", "A renal adjustment exists and was not applied."),
        )
    }
    if (plan.groups.isEmpty() && plan.alerts.isEmpty()) {
        Text(t("لا توجد قاعدة موثقة لهذا السن والوزن.", "No documented rule for this age and weight."))
        return
    }
    if (plan.groups.values.sumOf { it.size } > 1) {
        ConceptBlock(
            ConceptBlockKind.INFO,
            t("السطور بدائل، لا تُجمع.", "The lines are alternatives; do not add them up."),
        )
    }
    product.component?.let { Text(t("التحويل على: ", "Converted on: ") + it) }

    plan.groups.forEach { (indication, lines) ->
        // The concept's dose card: rounded, soft shadow, and a coloured edge that turns red when the
        // card carries a block or the source's prohibition.
        val accent = if (lines.any { it.block != null || it.contraindication != null }) Concept.Danger
        else Concept.Blue
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(accent))
                Column(
                    Modifier.weight(1f).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (indication.isNotBlank()) Text(indication, fontWeight = FontWeight.Bold)
                    lines.forEach { l -> SimpleLine(arabic, name, l, product, onRemind) }
                }
            }
        }
    }
}

@Composable
private fun SimpleLine(
    arabic: Boolean,
    name: String,
    l: PlanLine,
    product: PlanProduct,
    onRemind: (SimpleDraft) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    var open by remember(l) { mutableStateOf(false) }
    HorizontalDivider()
    if (l.severity != "standard") Text(l.severity, style = MaterialTheme.typography.labelMedium)
    // Cards that printed the same line were merged into this one; each tier that differed keeps its
    // own labelled sub-line, so nothing is lost and the repeat is gone (owner, 26 Dec 2026).
    l.alsoAppliesTo.forEach { tier ->
        Text(
            t("$tier: نفس الجرعة", "$tier: same dose"),
            style = MaterialTheme.typography.labelMedium,
        )
    }
    val d = l.dose
    val timing = l.timing
    if (d == null || timing == null) {
        Text(blockText(l.block ?: Block.TEXT_ONLY, arabic), color = MaterialTheme.colorScheme.error)
        Text(l.sourceText, style = MaterialTheme.typography.bodySmall)
        return
    }
    val head = headline(d, product, arabic)
    Text(head, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Text(timingText(timing, arabic), style = MaterialTheme.typography.titleMedium)
    // The source's own prohibition, in the source's words, under a dose that stays visible: the
    // number is right for an ordinary patient (owner, 26 Dec 2026).
    l.contraindication?.let {
        Text(
            (if (arabic) "ممنوع: " else "Contraindicated: ") + it,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Text(span(fmt(d.low), fmt(d.high)) + " " + d.unit)
    if (d.highProduct is DoseConversion.Result.StrengthDoesNotFit) {
        Text(t("قوة المنتج دي مش مناسبة للجرعة.", "This strength does not fit the dose."))
    }
    l.maxDaily?.let { Text(t("أقصى جرعة في اليوم: ", "Daily maximum: ") + fmt(it) + " " + d.unit) }
    l.maxTimesByCap?.let { Text(t("بحد أقصى $it مرة في اليوم", "No more than $it times a day")) }
    if (l.capped) Text(t("اتطبق الحد الأقصى.", "The maximum was applied."))
    TextButton(onClick = { open = !open }) { Text(t("نص المصدر", "Source")) }
    if (open) Text(l.sourceText, style = MaterialTheme.typography.bodySmall)

    // A reminder only for one unambiguous amount at one unambiguous frequency.
    val times = timing.timesMin?.takeIf {
        it == timing.timesMax && it == it.toLong().toDouble() && it in 1.0..6.0 &&
            !timing.asNeeded && !timing.once && l.maxTimesByCap == null
    }
    val amount = d.highProduct as? DoseConversion.Result.Amount
    val sameAmount = d.low == d.high
    if (times != null && sameAmount) {
        OutlinedButton(onClick = {
            val (value, unit, form) = when {
                amount?.count != null -> Triple("${amount.count}", t("قرص", "tablet"), DosageForm.TABLET)
                amount?.ml != null -> Triple(fmt(amount.ml), t("مل", "ml"), DosageForm.SYRUP)
                else -> Triple(fmt(d.high), d.unit, DosageForm.OTHER)
            }
            onRemind(SimpleDraft(name, value, unit, form, times.toInt()))
        }) { Text(t("ذكّرني", "Remind me")) }
    }
}

/** The product's own leaflet directions for one product, or null when there is nothing to show. */
private class SimpleLabel(val text: String, val brand: String, val source: String)

/**
 * The dosage section of this product's own leaflet, read from the leaflets pack.
 *
 * The old screen shows the same block only when the dosage section's source names the product. That
 * source string comes from the details project and is not in the offline pack, so the pack's own
 * link level stands in for it: a row linked as "exact" is this product's leaflet by construction, and
 * any other row is shown only when its own text names this product. Nothing here calculates a dose.
 */
private fun loadSimpleLabel(ctx: android.content.Context, pd: String?, arabic: Boolean): SimpleLabel? {
    val id = pd?.trim().orEmpty()
    if (id.isEmpty()) return null
    val leaf = DeviceDb.leafletsDb(ctx) ?: return null
    var nameEn: String? = null
    var nameAr: String? = null
    try {
        DeviceDb.open(ctx, DeviceDb.Part.Medicines)?.rawQuery(
            "SELECT trade_name_en, trade_name_ar FROM product WHERE pd_med = ? LIMIT 1",
            arrayOf(id),
        )?.use { c ->
            if (c.moveToFirst()) {
                nameEn = if (c.isNull(0)) null else c.getString(0)
                nameAr = if (c.isNull(1)) null else c.getString(1)
            }
        }
    } catch (_: Exception) {
    }
    var level: String? = null
    try {
        leaf.rawQuery("SELECT link_level FROM leaflet WHERE pd_med = ? LIMIT 1", arrayOf(id)).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) level = c.getString(0)
        }
    } catch (_: Exception) {
        level = null
    }
    val body = LocalLeaflet.load(ctx, id, if (arabic) "ar" else "en")
        ?.firstOrNull { it.code == "dosage" }
        ?.blocks?.joinToString("\n") { it.text }?.trim()
    if (body.isNullOrBlank()) return null
    if (level != "exact") {
        val named = listOfNotNull(nameEn, nameAr).any { n ->
            n.isNotBlank() && body.contains(n.trim(), ignoreCase = true)
        }
        if (!named) return null
    }
    val brand = (if (arabic) nameAr ?: nameEn else nameEn ?: nameAr).orEmpty().trim()
    if (brand.isBlank()) return null
    return SimpleLabel(body, brand, if (arabic) "نشرة المستحضر" else "the product's leaflet")
}

@Composable
private fun SimpleLabelCard(label: SimpleLabel, arabic: Boolean) {
    LabelDirectionsCard(
        LabelBlock(text = label.text, brand = label.brand, source = label.source),
        arabic,
        ddTokens(),
    )
}
