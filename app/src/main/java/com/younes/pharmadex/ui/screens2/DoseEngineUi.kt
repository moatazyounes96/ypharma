package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.data.DoseCoverageProfile
import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.data.SingleDoseResult
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import kotlin.math.abs
import kotlin.math.roundToInt

private fun engFmt(v: Double?): String {
    if (v == null) return "—"
    val r = (v * 100.0).roundToInt() / 100.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

private fun engNum(raw: String): Double? =
    normalizeDigits(raw.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()

private fun engAgeGroupLabel(ageMonths: Double?, arabic: Boolean): Pair<String, Color> {
    val y = (ageMonths ?: return (if (arabic) "أدخل العمر" else "Enter age") to Color(0xFF8492A6)) / 12.0
    return when {
        y < 2.0 -> (if (arabic) "رضيع (أقل من سنتين)" else "Infant (< 2 yrs)") to Color(0xFF7C3AED)
        y < 12.0 -> (if (arabic) "طفل (٢ – ١٢ سنة)" else "Child (2 – 12 yrs)") to Color(0xFF0E8A5F)
        y < 18.0 -> (if (arabic) "مراهق (١٢ – ١٧ سنة)" else "Adolescent (12 – 17 yrs)") to Color(0xFF2563EB)
        else -> (if (arabic) "بالغ (١٨ سنة فأكثر)" else "Adult (18+ yrs)") to Color(0xFF141926)
    }
}

/**
 * One input as a slider, with the pack's own minimum and maximum and the value written beside it
 * (main, 19 Dec 2026). The typed field stays under it, so a reader who knows the number can still
 * write it; the slider is the primary way in.
 */
@Composable
private fun EngSliderRow(
    label: String,
    valueText: String,
    value: Float?,
    lo: Float,
    hi: Float,
    step: Float,
    tokens: DdTokens,
    accent: Color,
    tag: String,
    onChange: (Float) -> Unit,
    boundText: ((Double) -> String)? = null,
) {
    if (hi <= lo) return
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
            Spacer(Modifier.weight(1f))
            Text(valueText, style = ddSt(14f, FontWeight.ExtraBold, accent), maxLines = 1)
        }
        Slider(
            value = engSliderValue(value, lo, hi),
            onValueChange = { v ->
                val snapped = if (step > 0f) (Math.round(v / step) * step) else v
                onChange(engSliderValue(snapped, lo, hi))
            },
            valueRange = lo..hi,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.fillMaxWidth().testTag("slider-$tag"),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                boundText?.invoke(lo.toDouble()) ?: engFmt(lo.toDouble()),
                style = ddSt(9f, FontWeight.Bold, tokens.textSecondary),
            )
            Spacer(Modifier.weight(1f))
            Text(
                boundText?.invoke(hi.toDouble()) ?: engFmt(hi.toDouble()),
                style = ddSt(9f, FontWeight.Bold, tokens.textSecondary),
            )
        }
    }
}

@Composable
private fun EngInputField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    unitSuffix: String,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    tag: String = "",
    /** False greys the field and refuses input: the value it needs has not been given yet. */
    enabled: Boolean = true,
) {
    Column(modifier) {
        Text(label, style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { if (enabled) onValue(it) },
                enabled = enabled,
                singleLine = true,
                textStyle = ddSt(14f, FontWeight.ExtraBold, if (enabled) tokens.textPrimary else tokens.textSecondary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                cursorBrush = SolidColor(tokens.brand),
                modifier = Modifier
                    .weight(1f)
                    .then(if (tag.isNotBlank()) Modifier.testTag("engine-input-$tag") else Modifier),
            )
            if (unitSuffix.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text(unitSuffix, style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
            }
        }
    }
}

@Composable
internal fun EnginePatientSection(
    coverage: DoseCoverageProfile,
    method: String,
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    weightText: String,
    onWeightChange: (String) -> Unit,
    ageYearsText: String,
    ageMonthsText: String,
    onAgeYearsChange: (String) -> Unit,
    onAgeMonthsChange: (String) -> Unit,
    heightCmText: String,
    onHeightChange: (String) -> Unit,
    scrText: String,
    onScrChange: (String) -> Unit,
    isFemale: Boolean,
    onSexChange: (Boolean) -> Unit,
    indications: List<String>,
    selectedIndication: String?,
    onIndicationChange: (String) -> Unit,
    severity: String,
    onSeverityChange: (String) -> Unit,
    renalStatus: Boolean?,
    onRenalStatusChange: (Boolean?) -> Unit,
    hepaticStatus: Boolean?,
    onHepaticStatusChange: (Boolean?) -> Unit,
    /** The pack's own bounds for this method, drawn beside its fields (main, 19 Dec 2026). */
    range: EngineRange? = null,
    /** The groups the rules for this method name, youngest first (owner, 24 Dec 2026). */
    populations: List<EnginePopulation> = emptyList(),
    /** The group picked on screen, or null while the rules name only one. */
    chosenPopulation: String? = null,
    onChoosePopulation: (String) -> Unit = {},
) {
    val ageM = engNum(ageMonthsText) ?: engNum(ageYearsText)?.times(12.0)
    val wKg = engNum(weightText)
    val hCm = engNum(heightCmText)
    val scr = engNum(scrText)

    DdCard(tokens = tokens, radius = 24.dp) {
        val sectionTitle = when (method) {
            "weight" -> if (arabic) "بيانات المريض (الحساب بالوزن)" else "Patient details (by weight)"
            "age" -> if (arabic) "بيانات المريض (الحساب بالسن)" else "Patient details (by age)"
            "bsa" -> if (arabic) "حساب مسطح الجسم (BSA — Mosteller)" else "Body Surface Area (BSA — Mosteller)"
            "renal" -> if (arabic) "بيانات الوزن وتصفية الكرياتينين (CrCl)" else "Weight & Creatinine Clearance (CrCl)"
            "fixed" -> if (arabic) "بيانات المريض (جرعة ثابتة)" else "Patient details (fixed dose)"
            // Any other method: this card holds the patient's inputs. It is not titled after the
            // indication, which only some medicines have (QA round 2, 26 Dec 2026: the fixed-dose
            // page carried a "Select indication" heading over a card with no indication in it).
            else -> if (arabic) "بيانات المريض" else "Patient details"
        }
        DdCardTitle(sectionTitle, tokens)
        EnginePopulationBlock(
            populations = populations,
            chosen = chosenPopulation,
            onChoose = onChoosePopulation,
            range = range,
            arabic = arabic,
            tokens = tokens,
            method = method,
        )
        EngineRangeHint(
            range = range,
            ageMonths = if (method == "age") ageM else null,
            weightKg = if (method == "age") null else wKg,
            arabic = arabic,
            tokens = tokens,
            showAge = method == "age",
            showWeight = method != "age",
        )
        Spacer(Modifier.height(10.dp))

        // The indication is an input of the calculation, not a property of one method. A medicine
        // whose dose differs by indication cannot answer until it is chosen, whatever method is in
        // use (QA round on 1.0.177, 26 Dec 2026: the by-weight page demanded an indication it never
        // offered anywhere).
        if (indications.isNotEmpty()) {
            EngineIndicationCards(
                indications = indications,
                selected = selectedIndication,
                onSelect = onIndicationChange,
                arabic = arabic,
                tokens = tokens,
                accent = accent,
            )
            Spacer(Modifier.height(10.dp))
        }

        when (method) {
            "weight" -> {
                // The age comes first, and the weight opens on the band that age slice states
                // (owner, 24 Dec 2026: "الوزن مقفول لحد ما نختار العمر"). The order on screen is the
                // order of the dependency, not a layout preference.
                val ageMissing = ageM == null
                val weightLocked = ageMissing && range?.weightStated == true
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngInputField(
                        label = if (arabic) "العمر (سنوات) *" else "Age (yrs) *",
                        value = ageYearsText,
                        onValue = onAgeYearsChange,
                        unitSuffix = if (arabic) "سنة" else "yr",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "age-years",
                    )
                    EngInputField(
                        label = if (arabic) "أو بالشهور (للرضع)" else "Or months (infants)",
                        value = ageMonthsText,
                        onValue = onAgeMonthsChange,
                        unitSuffix = if (arabic) "شهر" else "mo",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "age-months",
                    )
                }
                Spacer(Modifier.height(8.dp))
                EngInputField(
                    label = if (arabic) "الوزن *" else "Weight *",
                    value = weightText,
                    onValue = onWeightChange,
                    unitSuffix = if (arabic) "كجم" else "kg",
                    tokens = tokens,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "weight",
                    enabled = !weightLocked,
                )
                if (weightLocked) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (arabic) "الوزن بيفتح بعد العمر: مداه من شريحة العمر اللي في البيانات"
                        else "Weight opens after the age: its band comes from the age slice in the data",
                        style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                        modifier = Modifier.testTag("weight-locked"),
                    )
                }
                // The number is the primary way in, and the slider is the shortcut: a parent who
                // knows the age types it, and the thumb is there for the one who would rather
                // drag. The bounds come from the pack's own rule for this product (his round of
                // 20 Dec 2026). A locked weight has no slider either: a thumb that could set the
                // value would be the lock with a hole in it.
                if (!weightLocked) {
                    Text(
                        if (arabic) "أو استخدم المؤشر" else "Or use the slider",
                        style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                    )
                    Spacer(Modifier.height(6.dp))
                    val wLo = (range?.weightMinKg ?: 0.0).toFloat()
                    val wHi = (range?.weightMaxKg ?: 150.0).toFloat()
                    EngSliderRow(
                        label = if (arabic) "الوزن (كجم)" else "Weight (kg)",
                        valueText = if (arabic) (weightText.ifBlank { "—" } + " كجم") else (weightText.ifBlank { "—" } + " kg"),
                        value = wKg?.toFloat(),
                        lo = wLo,
                        hi = wHi,
                        step = 0.5f,
                        tokens = tokens,
                        accent = accent,
                        tag = "weight",
                        onChange = { onWeightChange(engFmt(it.toDouble())) },
                    )
                }
                val aLo = (range?.ageMinMonths ?: 1.0).toFloat()
                val aHi = (range?.ageMaxMonths ?: 216.0).toFloat()
                Spacer(Modifier.height(6.dp))
                EngSliderRow(
                    label = if (arabic) "العمر" else "Age",
                    valueText = ageM?.let { m ->
                        if (m < 24.0) (if (arabic) engFmt(m) + " شهر" else engFmt(m) + " mo")
                        else (if (arabic) engFmt(m / 12.0) + " سنة" else engFmt(m / 12.0) + " yr")
                    } ?: "—",
                    value = ageM?.toFloat(),
                    lo = aLo,
                    hi = aHi,
                    step = 1f,
                    tokens = tokens,
                    accent = accent,
                    tag = "age-months-slider",
                    onChange = { onAgeMonthsChange(engFmt(it.toDouble())) },
                    boundText = { m -> engAgeBoundText(m, arabic) },
                )
                Spacer(Modifier.height(10.dp))
                val (groupLbl, groupClr) = engAgeGroupLabel(ageM, arabic)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(groupClr.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (arabic) "تصنيف الفئة العمرية:" else "Age group:",
                        style = ddSt(10.5f, FontWeight.Bold, groupClr),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(groupLbl, style = ddSt(11f, FontWeight.ExtraBold, groupClr))
                }
                if (coverage.needsSeverityPick) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (arabic) "شدة العدوى / الحالة" else "Severity",
                        style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "mild_moderate" to (if (arabic) "خفيفة / متوسطة" else "Mild / Moderate"),
                            "severe" to (if (arabic) "شديدة" else "Severe"),
                        ).forEach { (key, lbl) ->
                            val sel = severity == key
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) accent.copy(alpha = 0.14f) else tokens.recessed)
                                    .border(
                                        if (sel) 1.5.dp else 1.dp,
                                        if (sel) accent else tokens.recessedBorder,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onSeverityChange(key) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, style = ddSt(11.5f, FontWeight.ExtraBold, if (sel) accent else tokens.textSecondary))
                            }
                        }
                    }
                }
            }

            "age" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngInputField(
                        label = if (arabic) "بالسنين" else "Years",
                        value = ageYearsText,
                        onValue = onAgeYearsChange,
                        unitSuffix = if (arabic) "سنة" else "yr",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "age-years",
                    )
                    EngInputField(
                        label = if (arabic) "بالشهور" else "Months",
                        value = ageMonthsText,
                        onValue = onAgeMonthsChange,
                        unitSuffix = if (arabic) "شهر" else "mo",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "age-months",
                    )
                }
                Spacer(Modifier.height(10.dp))
                // The number is the primary way in, and the slider is the shortcut: a parent who
                // knows the weight types it, and the thumb is there for the one who would rather
                // drag. The bounds come from the pack's own rule for this product (his round of
                // 20 Dec 2026).
                Text(
                    if (arabic) "أو اسحب المؤشر" else "Or drag the sliders",
                    style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                )
                Spacer(Modifier.height(6.dp))
                val aLo2 = (range?.ageMinMonths ?: 1.0).toFloat()
                val aHi2 = (range?.ageMaxMonths ?: 216.0).toFloat()
                EngSliderRow(
                    label = if (arabic) "العمر" else "Age",
                    valueText = ageM?.let { m ->
                        if (m < 24.0) (if (arabic) engFmt(m) + " شهر" else engFmt(m) + " mo")
                        else (if (arabic) engFmt(m / 12.0) + " سنة" else engFmt(m / 12.0) + " yr")
                    } ?: "—",
                    value = ageM?.toFloat(),
                    lo = aLo2,
                    hi = aHi2,
                    step = 1f,
                    tokens = tokens,
                    accent = accent,
                    tag = "age-months-slider",
                    onChange = { onAgeMonthsChange(engFmt(it.toDouble())) },
                    boundText = { m -> engAgeBoundText(m, arabic) },
                )
                Spacer(Modifier.height(10.dp))
                val presets = listOf(
                    (if (arabic) "٦ – ١٢ شهر" else "6 – 12 mo") to 9.0,
                    (if (arabic) "٢ – ٥ سنوات" else "2 – 5 yrs") to 48.0,
                    (if (arabic) "٦ – ١١ سنة" else "6 – 11 yrs") to 96.0,
                    (if (arabic) "١٢+ سنة / بالغ" else "12+ / Adult") to 300.0,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (lbl, monthsVal) ->
                                val active = ageM != null && abs(ageM - monthsVal) < 2.0
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(0xFF2563EB).copy(alpha = 0.14f) else tokens.recessed)
                                        .border(
                                            1.dp,
                                            if (active) Color(0xFF2563EB) else tokens.recessedBorder,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onAgeMonthsChange(engFmt(monthsVal)) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        lbl,
                                        style = ddSt(11f, FontWeight.Bold, if (active) Color(0xFF2563EB) else tokens.textSecondary),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "bsa" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngInputField(
                        label = if (arabic) "الطول *" else "Height *",
                        value = heightCmText,
                        onValue = onHeightChange,
                        unitSuffix = if (arabic) "سم" else "cm",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "height",
                    )
                    EngInputField(
                        label = if (arabic) "الوزن *" else "Weight *",
                        value = weightText,
                        onValue = onWeightChange,
                        unitSuffix = if (arabic) "كجم" else "kg",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "weight",
                    )
                }
                Spacer(Modifier.height(8.dp))
                EngInputField(
                    label = if (arabic) "العمر (سنوات)" else "Age (yrs)",
                    value = ageYearsText,
                    onValue = onAgeYearsChange,
                    unitSuffix = if (arabic) "سنة" else "yr",
                    tokens = tokens,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "age-years",
                )
                val bsa = if (hCm != null && wKg != null) DoseEngine.mostellerBsa(hCm, wKg) else null
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF7C3AED).copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFF7C3AED).copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (arabic) "مسطح الجسم المحسوب لحظياً" else "Live Body Surface Area",
                            style = ddSt(10.5f, FontWeight.Bold, Color(0xFF7C3AED)),
                        )
                        Text(
                            if (bsa != null) "${"%.2f".format(bsa)} m²" else "— m²",
                            style = ddSt(18f, FontWeight.Black, tokens.textPrimary),
                        )
                    }
                    Text("√(H×W / 3600)", style = ddSt(10f, FontWeight.ExtraBold, Color(0xFF7C3AED)))
                }
            }

            "renal" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EngInputField(
                        label = if (arabic) "الوزن *" else "Weight *",
                        value = weightText,
                        onValue = onWeightChange,
                        unitSuffix = if (arabic) "كجم" else "kg",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "weight",
                    )
                    EngInputField(
                        label = if (arabic) "العمر *" else "Age *",
                        value = ageYearsText,
                        onValue = onAgeYearsChange,
                        unitSuffix = if (arabic) "سنة" else "yr",
                        tokens = tokens,
                        modifier = Modifier.weight(1f),
                        tag = "age-years",
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    EngInputField(
                        label = if (arabic) "كرياتينين الدم (SCr) *" else "Serum Creatinine *",
                        value = scrText,
                        onValue = onScrChange,
                        unitSuffix = "mg/dL",
                        tokens = tokens,
                        modifier = Modifier.weight(1.2f),
                        tag = "scr",
                    )
                    Column(Modifier.weight(0.8f)) {
                        Text(if (arabic) "النوع" else "Sex", style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
                        Spacer(Modifier.height(4.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.recessed)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(false to (if (arabic) "ذكر" else "M"), true to (if (arabic) "أنثى" else "F")).forEach { (fem, lbl) ->
                                val act = isFemale == fem
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (act) accent else Color.Transparent)
                                        .clickable { onSexChange(fem) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(lbl, style = ddSt(11f, FontWeight.ExtraBold, if (act) Color.White else tokens.textSecondary))
                                }
                            }
                        }
                    }
                }
                val crcl = if (ageM != null && wKg != null && scr != null) {
                    DoseEngine.cockcroftGaultCrCl(ageM / 12.0, wKg, scr, isFemale)
                } else null
                val crclColor = when {
                    crcl == null -> tokens.textSecondary
                    crcl >= 50.0 -> tokens.emerald
                    crcl >= 30.0 -> tokens.accentLookalike
                    else -> tokens.accentDanger
                }
                val crclLabel = when {
                    crcl == null -> if (arabic) "أدخل القيم لحساب التصفية" else "Enter values to compute CrCl"
                    crcl >= 50.0 -> if (arabic) "تصفية كلوية جيدة (≥ 50)" else "Good clearance (≥ 50)"
                    crcl >= 30.0 -> if (arabic) "قصور كلوي متوسط (30 – 49)" else "Moderate impairment (30–49)"
                    else -> if (arabic) "قصور كلوي شديد (< 30)" else "Severe impairment (< 30)"
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(crclColor.copy(alpha = 0.12f))
                        .border(1.dp, crclColor.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(crclLabel, style = ddSt(11f, FontWeight.ExtraBold, crclColor))
                        Text(
                            if (arabic) "معادلة Cockcroft-Gault التلقائية" else "Cockcroft-Gault equation",
                            style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                        )
                    }
                    Text(
                        if (crcl != null) "${crcl.roundToInt()} mL/min" else "—",
                        style = ddSt(15f, FontWeight.Black, crclColor),
                    )
                }
            }

            else -> {
                // The indication cards are drawn above, for every method; here only the age that
                // confirms coverage of the fixed dose remains.
                EngInputField(
                    label = if (arabic) "تأكيد عمر المريض (للتحقق من التغطية)" else "Confirm patient age (coverage check)",
                    value = ageYearsText,
                    onValue = onAgeYearsChange,
                    unitSuffix = if (arabic) "سنة" else "yr",
                    tokens = tokens,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "age-years",
                )
            }
        }
    }

    // Clinical modifiers card (renal / hepatic tri-state) matching the mockup
    if ((coverage.hasRenalRule || coverage.hasHepaticRule) && method != "renal") {
        Spacer(Modifier.height(10.dp))
        DdCard(tokens = tokens, radius = 24.dp) {
            Text(
                if (arabic) "حالات سريرية بتغيّر الجرعة" else "Clinical conditions that affect dosing",
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
            )
            if (coverage.hasRenalRule) {
                Spacer(Modifier.height(8.dp))
                TriStateRow(
                    label = if (arabic) "قصور كلوي" else "Renal impairment",
                    value = renalStatus,
                    onChange = onRenalStatusChange,
                    arabic = arabic,
                    tokens = tokens,
                    accent = accent,
                )
            }
            if (coverage.hasHepaticRule) {
                Spacer(Modifier.height(8.dp))
                TriStateRow(
                    label = if (arabic) "قصور كبدي" else "Hepatic impairment",
                    value = hepaticStatus,
                    onChange = onHepaticStatusChange,
                    arabic = arabic,
                    tokens = tokens,
                    accent = accent,
                )
            }
        }
    }
}

@Composable
private fun TriStateRow(
    label: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit,
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = ddSt(11f, FontWeight.Bold, tokens.textSecondary), modifier = Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.recessed)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            listOf(
                false to (if (arabic) "لا" else "No"),
                true to (if (arabic) "نعم" else "Yes"),
                null to (if (arabic) "غير معروف" else "Unknown"),
            ).forEach { (v, lbl) ->
                val act = value == v
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (act) accent else Color.Transparent)
                        .clickable { onChange(v) }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(lbl, style = ddSt(10.5f, FontWeight.Bold, if (act) Color.White else tokens.textSecondary))
                }
            }
        }
    }
}

/**
 * One card for "the engine cannot start yet, and this is what it needs".
 *
 * With no age entered there is nothing to match: every rule in the engine carries an age band, and
 * the old code answered for an invented 25-year-old, which read on screen as "no verified dose for
 * this age group" beside a list saying every age group is covered (main, 19 Dec 2026). With an age
 * but no weight, the weight-driven methods are the ones that cannot run, so the card asks for the
 * weight instead.
 */
@Composable
internal fun EngineNeedInputCard(
    ageMissing: Boolean,
    weightMissing: Boolean,
    medicineName: String?,
    arabic: Boolean,
    tokens: DdTokens,
    /**
     * The age is asked for on this card, not only described by it: the card used to replace the
     * patient form, so the message "Enter the age" sat on a screen with no age field and the only
     * way out was back (QA round on 1.0.119, 24 Dec 2026). Typing here fills the age and the full
     * form comes back with it.
     */
    ageYearsText: String = "",
    ageMonthsText: String = "",
    onAgeYearsChange: ((String) -> Unit)? = null,
    onAgeMonthsChange: ((String) -> Unit)? = null,
) {
    val title = when {
        ageMissing -> if (arabic) "أدخل العمر" else "Enter the age"
        weightMissing -> if (arabic) "أدخل الوزن" else "Enter the weight"
        else -> if (arabic) "لا توجد طريقة حساب متاحة" else "No calculation method is available"
    }
    val body = when {
        ageMissing -> if (arabic) {
            "كل قاعدة جرعة في هذا المستحضر مرتبطة بفئة عمرية، فبدون العمر لا تتطابق أي طريقة. اكتب العمر بالسنين أو الشهور لتظهر الطرق المتاحة."
        } else {
            "Every dosing rule for this medicine is written for an age band, so nothing can be matched without the age. Enter the age in years or months and the available methods appear."
        }
        weightMissing -> if (arabic) {
            "الطرق المتاحة لهذا المستحضر محتاجة الوزن (مجم/كجم). اكتب الوزن بالكيلوجرام."
        } else {
            "This medicine's methods are dosed per kilogram, so they need the weight. Enter the weight in kg."
        }
        else -> if (arabic) {
            "ملف الجرعات يسجّل طرقًا لهذا المستحضر، لكن لا توجد طريقة منها تعمل بالمدخلات الحالية."
        } else {
            "The dosing file records methods for this medicine, but none of them can run on the values entered."
        }
    }
    DdCard(tokens = tokens, radius = 24.dp) {
        Text(title, style = ddSt(14f, FontWeight.Black, tokens.textPrimary))
        Spacer(Modifier.height(6.dp))
        Text(body, style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary, lh = 17f))
        if (!medicineName.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(medicineName, style = ddSt(11f, FontWeight.Bold, tokens.textSecondary))
        }
        if (ageMissing && onAgeYearsChange != null && onAgeMonthsChange != null) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EngInputField(
                    label = if (arabic) "العمر (سنوات)" else "Age (yrs)",
                    value = ageYearsText,
                    onValue = onAgeYearsChange,
                    unitSuffix = if (arabic) "سنة" else "yr",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "need-age-years",
                )
                EngInputField(
                    label = if (arabic) "أو العمر بالشهور" else "Or age in months",
                    value = ageMonthsText,
                    onValue = onAgeMonthsChange,
                    unitSuffix = if (arabic) "شهر" else "mo",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "need-age-months",
                )
            }
        }
    }
}

@Composable
internal fun EngineNoRuleCard(
    coverage: DoseCoverageProfile,
    medicineName: String?,
    ageYearsText: String,
    arabic: Boolean,
    tokens: DdTokens,
    onEditAge: () -> Unit,
    onChangeMedicine: () -> Unit,
    reason: String? = null,
    crclMlMin: Double? = null,
    methodLabel: String? = null,
    methodBandMinMonths: Double? = null,
    methodBandMaxMonths: Double? = null,
    alternatives: List<Pair<String, String>> = emptyList(),
    onPickMethod: ((String) -> Unit)? = null,
) {
    // A method that has no rule in the entered age band is not the same as an age the sources do
    // not cover: the medicine's other methods may answer for it. When one does, this card names the
    // chosen method's own band and offers the methods that cover the age, and nothing switches by
    // itself (main, 21 Dec 2026). The sentence about an uncovered age is used only when no method
    // covers it, so the card never says "not covered" beside a green Adult chip.
    val renalBand = reason == "renal_band"
    val renalAdultOnly = reason == "renal_adult_only"
    val frequencyMissing = reason == "frequency_missing"
    val indicationRequired = reason == "indication_required"
    val severityRequired = reason == "severity_required"
    val hasAlternative = !renalBand && !renalAdultOnly && !frequencyMissing && !indicationRequired &&
        !severityRequired && alternatives.isNotEmpty() && onPickMethod != null
    val bandText = if (!renalAdultOnly && !frequencyMissing && !indicationRequired && !severityRequired &&
        (methodBandMinMonths != null || methodBandMaxMonths != null)
    ) {
        (methodBandMinMonths?.let { engAgeBoundText(it, arabic) } ?: "—") +
            " – " + (methodBandMaxMonths?.let { engAgeBoundText(it, arabic) } ?: "—")
    } else null
    val title = if (renalBand) {
        if (arabic) "مفيش مدى كلوي موثّق للتصفية دي" else "No documented renal band for this clearance"
    } else if (renalAdultOnly) {
        if (arabic) "الحساب الكلوي للبالغين فقط" else "Renal calculation is for adults only"
    } else if (frequencyMissing) {
        if (arabic) "عدد مرات الجرعة غير محدد في المصدر" else "The dose frequency is not stated in the source"
    } else if (indicationRequired) {
        if (arabic) "اختار الاستطباب الأول" else "Choose the indication first"
    } else if (severityRequired) {
        if (arabic) "اختار درجة الشدة الأول" else "Choose the severity first"
    } else if (hasAlternative) {
        if (arabic) "الطريقة المختارة لا تغطي هذا العمر" else "The chosen method does not cover this age"
    } else {
        if (arabic) "لا توجد جرعة موثّقة لهذه الفئة العمرية" else "No verified dose for this age group"
    }
    val body = if (indicationRequired) {
        if (arabic) {
            "المستحضر ده جرعته بتختلف حسب الاستطباب، وفيه أكتر من استطباب موثّق. اختار الاستطباب من قائمة المدخلات فوق، والحساب هيشتغل بعدها. مفيش استطباب بيتختار بدالك."
        } else {
            "This medicine's dose differs by indication and more than one is documented. Choose the indication in the inputs above and the calculation runs; nothing is chosen on your behalf."
        }
    } else if (severityRequired) {
        if (arabic) {
            "المستحضر ده جرعته بتختلف حسب شدة الحالة. اختار الشدة من قائمة المدخلات فوق، والحساب هيشتغل بعدها. مفيش شدة بتتختار بدالك."
        } else {
            "This medicine's dose differs by severity. Choose the severity in the inputs above and the calculation runs; nothing is chosen on your behalf."
        }
    } else if (renalAdultOnly) {
        if (arabic) {
            "الحساب الكلوي مبني على معادلة كوكروفت-جولت، وهي معادلة للبالغين ومش بتنطبق تحت ١٨ سنة. الباكدج ما فيهاش معادلة تصفية للأطفال، فالحاسبة مش بتحسب جرعة كلوية لطفل ومش بتقدّر وظايفة كليته. اختار طريقة تانية (وزني أو بالسن) لو موجودة، أو ارجع للطبيب."
        } else {
            "Renal dosing uses Cockcroft-Gault, an adult equation that does not apply under 18 years. The pack carries no paediatric clearance equation, so PharmaDex does not calculate a renal dose for a child and does not estimate a child's kidney function. Choose another method (weight or age) when the medicine has one, or refer to the prescriber."
        }
    } else if (frequencyMissing) {
        if (arabic) {
            "القاعدة المطابقة مش بتحدد عدد المرات في اليوم ولا الفاصل بين الجرعات، فمش بنحسب جرعة واحدة ولا إجمالي يومي. ده نقص في المصدر مش في الحساب، والجرعة مش هتتخمن."
        } else {
            "The matched rule states neither how many doses a day nor the interval between them, so no single dose and no daily total are calculated. That is a gap in the source, not in the arithmetic, and the frequency is never assumed."
        }
    } else if (renalBand) {
        val c = crclMlMin?.let { engFmt(it) + " " + (if (arabic) "مل/دقيقة" else "mL/min") }
            ?: (if (arabic) "غير محسوبة" else "not calculated")
        if (arabic) {
            "قواعد الجرعة الكلوية لهذا المستحضر مكتوبة لمدى تصفية كرياتينين موثّق، والتصفية المحسوبة ($c) خارج المدى ده. PharmaDex مش بيحسب جرعة كلوية بره المدى الموثّق."
        } else {
            "The renal rules for this medicine are written for a documented creatinine clearance range, and the calculated clearance ($c) is outside it. PharmaDex does not calculate a renal dose outside the documented range."
        }
    } else if (hasAlternative) {
        val m = methodLabel ?: (if (arabic) "الطريقة" else "this method")
        if (arabic) {
            "قواعد $m لهذا المستحضر مكتوبة لعمر ${bandText ?: "—"} فقط، والعمر المدخل (${ageYearsText.ifBlank { "—" }}) خارج هذا النطاق. طرق تانية قواعدها بتغطي العمر ده، وكل طريقة بتطلب المدخلات اللي محتاجاها قبل ما تحسب:"
        } else {
            "The $m rules for this medicine are written for ages ${bandText ?: "—"} only, and the entered age (${ageYearsText.ifBlank { "—" }}) is outside that band. Other methods whose rules cover this age, each asking for the values it needs before it answers:"
        }
    } else if (arabic) {
        "المصادر الموثّقة لمستحضر ${medicineName ?: ""} لا تغطي العمر المدخل (${ageYearsText.ifBlank { "—" }}). PharmaDex لا يخمّن الجرعة بدون قاعدة مرجعية."
    } else {
        "Verified sources for ${medicineName ?: "this medicine"} do not cover the entered age. PharmaDex never guesses an unverified dose."
    }
    DdCard(tokens = tokens, radius = 24.dp) {
        Text(title, style = ddSt(14f, FontWeight.Black, tokens.textPrimary))
        Spacer(Modifier.height(6.dp))
        Text(body, style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary, lh = 17f))
        if (hasAlternative) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                alternatives.forEach { (key, label) ->
                    Text(
                        label,
                        style = ddSt(11.5f, FontWeight.ExtraBold, tokens.brand),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.brand.copy(alpha = 0.12f))
                            .border(1.dp, tokens.brand.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable { onPickMethod?.invoke(key) }
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                    )
                }
            }
        }
        // The coverage block answers "which age groups do this medicine's sources cover". Under a
        // refusal about the chosen *method's* band it read as a contradiction: "does not cover this
        // age" directly above three green Covered chips (user crawl, 21 Dec 2026). So it stays only
        // where the refusal really is about coverage, and the method case says the true thing in one
        // line instead of drawing a table that argues with the card.
        if (hasAlternative) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (arabic) "المستحضر نفسه مغطّى لهذا العمر، والنقص في نطاق هذه الطريقة وحدها."
                else "The medicine itself covers this age; it is this method's band that stops short.",
                style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary, lh = 15f),
            )
        } else {
        Spacer(Modifier.height(10.dp))
        Text(
            if (arabic) "الفئات العمرية المغطاة لهذا المستحضر" else "Covered age groups",
            style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textSecondary),
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(if (arabic) "رضيع" else "Infant", coverage.coversInfant, tokens.emerald),
                Triple(if (arabic) "طفل" else "Child", coverage.coversChild, tokens.emerald),
                Triple(if (arabic) "بالغ" else "Adult", coverage.coversAdult, tokens.emerald),
            ).forEach { (lbl, ok, green) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (ok) green.copy(alpha = 0.12f) else tokens.recessed)
                        .border(1.dp, if (ok) green.copy(alpha = 0.35f) else tokens.recessedBorder, RoundedCornerShape(14.dp))
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(lbl, style = ddSt(11.5f, FontWeight.ExtraBold, if (ok) green else tokens.textSecondary))
                    Text(
                        if (ok) (if (arabic) "قاعدة موثّقة" else "Covered") else (if (arabic) "لا بيانات" else "No data"),
                        style = ddSt(9.5f, FontWeight.Bold, if (ok) green else tokens.textSecondary),
                    )
                }
            }
        }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DdQuietButton(
                label = if (arabic) "تعديل العمر" else "Edit age",
                tokens = tokens,
                onClick = onEditAge,
                modifier = Modifier.weight(1f),
            )
            DdPrimaryButton(
                label = if (arabic) "اختيار بديل مناسب" else "Choose alternative",
                tokens = tokens,
                onClick = onChangeMedicine,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun EngineMissingWeightCard(
    coverage: DoseCoverageProfile,
    medicineName: String?,
    arabic: Boolean,
    tokens: DdTokens,
    onSaveWeight: (String) -> Unit,
    onSwitchToAge: () -> Unit,
) {
    var quickW by remember { mutableStateOf("") }
    DdCard(tokens = tokens, radius = 24.dp) {
        Text(
            if (arabic) "محتاجين وزن المريض للمتابعة" else "Patient weight is required",
            style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (arabic) {
                "جرعة ${medicineName ?: "هذا المستحضر"} بالطريقة المختارة تُحسب بالكيلوجرام، ولا نُقدّر الوزن من العمر حرصاً على الأمان."
            } else {
                "This method calculates per kilogram. Weight is never estimated from age for safety."
            },
            style = ddSt(11.5f, FontWeight.Normal, tokens.textSecondary, lh = 17f),
        )
        Spacer(Modifier.height(10.dp))
        EngInputField(
            label = if (arabic) "الوزن — مطلوب *" else "Weight — required *",
            value = quickW,
            onValue = { quickW = it },
            unitSuffix = if (arabic) "كجم" else "kg",
            tokens = tokens,
            tag = "quick-weight",
        )
        Spacer(Modifier.height(10.dp))
        DdPrimaryButton(
            label = if (arabic) "حفظ الوزن والمتابعة للمراجعة" else "Save weight & review",
            tokens = tokens,
            onClick = { if ((engNum(quickW) ?: 0.0) > 0.0) onSaveWeight(quickW) },
            modifier = Modifier.fillMaxWidth(),
        )
        if ("age" in coverage.availableMethods) {
            Spacer(Modifier.height(8.dp))
            DdQuietButton(
                label = if (arabic) "أو بدّل للحساب بالسن (متاح لهذا المستحضر)" else "Or switch to age-based dosing",
                tokens = tokens,
                onClick = onSwitchToAge,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun EngineDoseResultSection(
    result: SingleDoseResult,
    medicineName: String?,
    arabic: Boolean,
    tokens: DdTokens,
    onNewCalc: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var reminderDraft by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
    var reminderSaved by remember { mutableStateOf(false) }

    when (result) {
        is SingleDoseResult.TextOnly -> {
            val r = result.rule
            DoseHeroCard(
                arabic = arabic,
                label = if (arabic) "الجرعة الموثّقة (عرض نصي فقط)" else "Verified dose (text reference)",
                figure = null,
                figureText = (if (arabic) r.rewrittenAr else r.rewrittenEn)
                    ?.takeIf { com.younes.pharmadex.data.DoseEngine.rewrittenIsTrustworthy(it, r.doseMin) }
                    ?: r.sourceDoseText,
                chip = if (arabic) "نص مرجعي" else "Reference text",
                chipInk = Color(0xFFFCD34D),
                cells = emptyList(),
            )
        }

        is SingleDoseResult.Computed -> {
            val r = result.rule
            val range = abs(result.singleDoseHigh - result.singleDoseLow) >= 0.01
            val figureStr = if (range) {
                "${engFmt(result.singleDoseLow)} - ${engFmt(result.singleDoseHigh)} ${result.unit}"
            } else {
                "${engFmt(result.singleDoseLow)} ${result.unit}"
            }
            val freqCell = when {
                r.dosePeriod == "per_week" -> if (arabic) "مرة أسبوعياً" else "Once weekly"
                result.intervalHours != null -> if (arabic) "كل ${engFmt(result.intervalHours)} ساعات" else "Every ${engFmt(result.intervalHours)}h"
                else -> if (arabic) "${engFmt(result.dosesPerDay)}× يومياً" else "${engFmt(result.dosesPerDay)}x/day"
            }
            val maxCell = result.maxDailyCap?.let { "${engFmt(it)} ${result.unit}" }
            val dailyCell = if (range) {
                "${engFmt(result.dailyTotalLow)} - ${engFmt(result.dailyTotalHigh)} ${result.unit}"
            } else {
                "${engFmt(result.dailyTotalLow)} ${result.unit}"
            }

            DoseHeroCard(
                arabic = arabic,
                label = if (arabic) "الجرعة الواحدة الموصى بها" else "Recommended single dose",
                figure = figureStr,
                unitLine = if (arabic) r.indicationGroup.takeIf { it.isNotBlank() } else r.ruleId,
                alert = if (arabic) result.clinicalWarningAr else result.clinicalWarningEn,
                chip = if (result.capped) (if (arabic) "مقيّدة بالسقف الآمن" else "Capped")
                    else (if (arabic) "قاعدة مطابقة" else "Matched rule"),
                chipInk = if (result.capped) Color(0xFFFCD34D) else Color(0xFF6EE7B7),
                // A cell with no value is not drawn at all: an empty "Max daily" tile beside a
                // filled "Daily total" read as a broken result (QA round on 1.0.119, 24 Dec 2026).
                cells = listOfNotNull(
                    (if (arabic) "التكرار" else "Frequency") to freqCell,
                    maxCell?.takeIf { it.isNotBlank() }?.let { (if (arabic) "الأقصى يومياً" else "Max daily") to it },
                    (if (arabic) "الإجمالي" else "Daily total") to dailyCell,
                ),
                modifier = Modifier.testTag("engine-dose-hero"),
            )

            // Add to Reminders card
            Spacer(Modifier.height(10.dp))
            DdCard(tokens = tokens, radius = 20.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (reminderSaved) {
                                if (arabic) "تمت جدولة الجرعة في التنبيهات ✓" else "Scheduled in Reminders ✓"
                            } else {
                                if (arabic) "إضافة الجرعة إلى التنبيهات" else "Add dose to Reminders"
                            },
                            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        )
                        Text(
                            if (arabic) "ضبط منبّه تلقائي بمواعيد الجرعة المحسوبة" else "Set automatic dose schedule reminders",
                            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (reminderSaved) tokens.emerald else tokens.brand)
                            .clickable {
                                if (reminderSaved) {
                                    onOpenReminders()
                                } else {
                                    reminderDraft = Triple(
                                        engFmt(result.singleDoseLow),
                                        result.unit,
                                        result.dosesPerDay.roundToInt().coerceIn(1, 6),
                                    )
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            if (reminderSaved) (if (arabic) "عرض التنبيهات" else "View")
                            else (if (arabic) "ضبط المنبّه" else "Set alarm"),
                            style = ddSt(11f, FontWeight.ExtraBold, Color.White),
                        )
                    }
                }
            }

            // Daily Safety Gauge card
            result.safetyPct?.let { pct ->
                Spacer(Modifier.height(10.dp))
                val barColor = when {
                    pct >= 90 -> tokens.accentDanger
                    pct >= 72 -> tokens.accentLookalike
                    else -> tokens.emerald
                }
                val statusLbl = when {
                    pct >= 90 -> if (arabic) "قريب جداً من الحد الأقصى الآمن" else "Near daily safety cap"
                    pct >= 72 -> if (arabic) "مرتفع — التزم بالفاصل الزمني" else "High — respect dosing interval"
                    else -> if (arabic) "ضمن النطاق اليومي الآمن" else "Within safe daily range"
                }
                DdCard(tokens = tokens, radius = 20.dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "مؤشر الأمان اليومي" else "Daily safety gauge",
                            style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                        )
                        Text("$pct%", style = ddSt(14f, FontWeight.Black, barColor))
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(tokens.recessed),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(99.dp))
                                .background(barColor),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(statusLbl, style = ddSt(10.5f, FontWeight.Bold, barColor))
                }
            }

            // Transparent breakdown ("كيف تم الحساب؟")
            Spacer(Modifier.height(10.dp))
            DdCard(tokens = tokens, radius = 20.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (arabic) "كيف تم الحساب؟" else "How it was calculated",
                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    Text(r.ruleId, style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
                }
                Spacer(Modifier.height(8.dp))
                val steps = if (arabic) result.formulaStepsAr else result.formulaStepsEn
                steps.forEach { line ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.recessed)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(line, style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary))
                    }
                    Spacer(Modifier.height(5.dp))
                }
                val rewritten = (if (arabic) r.rewrittenAr else r.rewrittenEn)
                    ?.takeIf { com.younes.pharmadex.data.DoseEngine.rewrittenIsTrustworthy(it, r.doseMin) }
                if (!rewritten.isNullOrBlank()) {
                    Text(rewritten, style = ddSt(11f, FontWeight.Bold, tokens.textPrimary))
                    Spacer(Modifier.height(4.dp))
                }
                if (!r.sourceDoseText.isNullOrBlank()) {
                    Text(
                        (if (arabic) "نص المصدر: " else "Source: ") + r.sourceDoseText,
                        style = ddSt(10f, FontWeight.Normal, tokens.textSecondary),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bottom Copy & New Calculation buttons
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DdQuietButton(
                    label = if (arabic) "نسخ ملخص الجرعة" else "Copy summary",
                    tokens = tokens,
                    onClick = {
                        val txt = listOfNotNull(
                            medicineName?.takeIf { it.isNotBlank() },
                            figureStr,
                            freqCell,
                            maxCell?.let { (if (arabic) "الأقصى يومياً: " else "Max daily: ") + it },
                        ).joinToString(" · ")
                        clipboard.setText(AnnotatedString(txt))
                    },
                    modifier = Modifier.weight(1f),
                )
                DdPrimaryButton(
                    label = if (arabic) "حساب جديد" else "New calculation",
                    tokens = tokens,
                    onClick = onNewCalc,
                    modifier = Modifier.weight(1f),
                )
            }

            reminderDraft?.let { (amt, u, dpd) ->
                val form = when (r.formNorm) {
                    "syrup" -> DosageForm.SYRUP
                    "drops" -> DosageForm.DROPS
                    "capsule" -> DosageForm.CAPSULE
                    "vial" -> DosageForm.INJECTION
                    else -> DosageForm.TABLET
                }
                DoseReminderSheet(
                    arabic = arabic,
                    initialName = medicineName.orEmpty(),
                    initialAmount = amt,
                    initialUnit = u,
                    form = form,
                    dosesPerDay = dpd,
                    rangeNote = if (!range) null else if (arabic) {
                        "المصدر يعطي مدى للجرعة، والتذكير يبدأ بالحد الأدنى — يمكنك تعديله."
                    } else {
                        "Range dose; reminder starts at the low end — editable."
                    },
                    onDismiss = { reminderDraft = null },
                    onSaved = {
                        reminderSaved = true
                        reminderDraft = null
                    },
                )
            }
        }

        else -> Unit
    }
}

/**
 * Main's decision (ب), 19 Dec 2026: the input comes before the methods.
 *
 * The reader says what they have - a weight, or an age - and types it here, in the first thing the
 * screen shows. The method list under this card is then filtered to the methods that input can
 * serve, so a by-age method is never offered to someone who typed a weight, and nothing that does
 * not belong to the chosen input is drawn at all.
 *
 * The fields are the same state the patient section writes, so choosing a method afterwards never
 * loses what was typed here. They are hidden once a method is chosen (that section draws them),
 * but the two segments stay, so the input can always be changed.
 */
@Composable
internal fun EngineInputPicker(
    mode: String,
    onModeChange: (String) -> Unit,
    showFields: Boolean,
    weightOffered: Boolean,
    ageOffered: Boolean,
    /** The pack's own bounds for the method this input leads to, drawn beside the fields. */
    range: EngineRange?,
    weightText: String,
    onWeightChange: (String) -> Unit,
    ageYearsText: String,
    onAgeYearsChange: (String) -> Unit,
    ageMonthsText: String,
    onAgeMonthsChange: (String) -> Unit,
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
) {
    DdCard(tokens = tokens, radius = 24.dp) {
        if (showFields) {
            DdCardTitle(if (arabic) "ابدأ بالمدخل" else "Start with the input", tokens)
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "اختر المتاح لديك: وزن المريض أو عمره. تُصفَّى الطرق أدناه حسب اختيارك."
                else "Pick what you have: the patient's weight, or their age. The methods below follow your choice.",
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "weight" to (if (arabic) "بالوزن" else "By weight"),
                "age" to (if (arabic) "بالسن" else "By age"),
            ).forEach { (key, label) ->
                val offered = if (key == "weight") weightOffered else ageOffered
                if (offered) {
                    val sel = mode == key
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) accent.copy(alpha = 0.14f) else tokens.recessed)
                            .border(
                                if (sel) 1.5.dp else 1.dp,
                                if (sel) accent else tokens.recessedBorder,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { onModeChange(key) }
                            .testTag("engine-mode-$key")
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = ddSt(12f, FontWeight.ExtraBold, if (sel) accent else tokens.textSecondary),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (!showFields) return@DdCard
        Spacer(Modifier.height(10.dp))
        if (mode == "age") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EngInputField(
                    label = if (arabic) "بالسنين *" else "Years *",
                    value = ageYearsText,
                    onValue = onAgeYearsChange,
                    unitSuffix = if (arabic) "سنة" else "yr",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "age-years",
                )
                EngInputField(
                    label = if (arabic) "بالشهور" else "Months",
                    value = ageMonthsText,
                    onValue = onAgeMonthsChange,
                    unitSuffix = if (arabic) "شهر" else "mo",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "age-months",
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EngInputField(
                    label = if (arabic) "الوزن *" else "Weight *",
                    value = weightText,
                    onValue = onWeightChange,
                    unitSuffix = if (arabic) "كجم" else "kg",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "weight",
                )
                EngInputField(
                    label = if (arabic) "العمر (سنوات) *" else "Age (yrs) *",
                    value = ageYearsText,
                    onValue = onAgeYearsChange,
                    unitSuffix = if (arabic) "سنة" else "yr",
                    tokens = tokens,
                    modifier = Modifier.weight(1f),
                    tag = "age-years",
                )
            }
            Spacer(Modifier.height(8.dp))
            EngInputField(
                label = if (arabic) "أو العمر بالشهور (للرضع)" else "Or age in months (infants)",
                value = ageMonthsText,
                onValue = onAgeMonthsChange,
                unitSuffix = if (arabic) "شهر" else "mo",
                tokens = tokens,
                modifier = Modifier.fillMaxWidth(),
                tag = "age-months",
            )
        }
        EngineRangeHint(
            range = range,
            ageMonths = engNum(ageMonthsText) ?: engNum(ageYearsText)?.times(12.0),
            weightKg = if (mode == "age") null else engNum(weightText),
            arabic = arabic,
            tokens = tokens,
            showAge = mode == "age",
            showWeight = mode != "age",
        )
    }
}

/**
 * One short line when the chosen input has no method for this medicine, with the one way out: switch
 * to the other input. Not an empty list and not a disabled chip (main, 19 Dec 2026).
 */
@Composable
internal fun EngineNoMethodForInputCard(
    mode: String,
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
    onSwitch: () -> Unit,
) {
    DdCard(tokens = tokens, radius = 24.dp) {
        Text(
            if (mode == "age") {
                if (arabic) "لا توجد طريقة حساب بالسن لهذا الدواء." else "This medicine has no by-age method."
            } else {
                if (arabic) "لا توجد طريقة حساب بالوزن لهذا الدواء." else "This medicine has no by-weight method."
            },
            style = ddSt(12f, FontWeight.Bold, tokens.textPrimary, lh = 17f),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.12f))
                .clickable(onClick = onSwitch)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                if (mode == "age") {
                    if (arabic) "حوّل إلى الوزن" else "Switch to weight"
                } else {
                    if (arabic) "حوّل إلى السن" else "Switch to age"
                },
                style = ddSt(11f, FontWeight.ExtraBold, accent),
                maxLines = 1,
            )
        }
    }
}


/**
 * The bounds the pack states for one method, as the screen shows them beside the input.
 *
 * The age band is the union of that method's own bands. The weight band is taken from the rules
 * whose age band contains the age that was typed: a per-kg rule written for a 5-year-old and one
 * written for an adult can carry different weight limits, and showing the wider one beside a
 * child's field would invite a number no rule can answer. With no age typed, every rule of the
 * method contributes.
 */
internal data class EngineRange(
    val ageMinMonths: Double?,
    val ageMaxMonths: Double?,
    val weightMinKg: Double?,
    val weightMaxKg: Double?,
    /**
     * Whether the rules behind this range state a weight band at all. When they do not, the screen
     * says so in neutral grey and validates nothing: it never invents a limit, and it never shows
     * the placeholder 0-300 as if it were one (owner, 24 Dec 2026).
     */
    val weightStated: Boolean = true,
)

internal fun engineRangeFor(
    bands: List<DoseEngine.MethodBand>,
    method: String,
    ageMonths: Double?,
    population: String? = null,
): EngineRange? {
    val byMethod = bands.filter { it.method == method }
    // A group narrows the band to its own rules: a child's weight limit is not the adult's.
    val mine = if (population == null) byMethod else {
        byMethod.filter { it.population.equals(population, ignoreCase = true) }.ifEmpty { byMethod }
    }
    if (mine.isEmpty()) return null
    val ages = mine.mapNotNull { b ->
        val lo = b.ageMinMonths
        val hi = b.ageMaxMonths
        if (lo != null && hi != null) lo to hi else null
    }
    val applicable = if (ageMonths == null) {
        mine
    } else {
        mine.filter { b ->
            val lo = b.ageMinMonths
            val hi = b.ageMaxMonths
            (lo == null || ageMonths >= lo - 0.01) && (hi == null || ageMonths <= hi + 0.01)
        }.ifEmpty { mine }
    }
    // Only a rule that states a weight band can set one. A row with no explicit weight carries the
    // pack's placeholder 0-300, and that number must never reach a field as a limit.
    val stated = applicable.filter { it.hasExplicitWeight }
    return EngineRange(
        ageMinMonths = ages.minOfOrNull { it.first },
        ageMaxMonths = ages.maxOfOrNull { it.second },
        weightMinKg = stated.mapNotNull { it.weightMinKg }.minOrNull(),
        weightMaxKg = stated.mapNotNull { it.weightMaxKg }.maxOrNull(),
        weightStated = stated.any { it.weightMinKg != null || it.weightMaxKg != null },
    )
}

/** A bound in the unit a person reads: months below two years, years above it (12 months = 1 year). */
private fun engAgeBoundText(months: Double, arabic: Boolean): String {
    return if (months < 24.0) {
        engFmt(months) + " " + (if (arabic) "شهر" else "mo")
    } else {
        engFmt(months / 12.0) + " " + (if (arabic) "سنة" else "yr")
    }
}

/**
 * A bound written as a left-to-right run inside an Arabic line.
 *
 * An en dash between two numbers is a neutral character, so in a right-to-left paragraph the pair
 * mirrored and the screen read "300–0" for a range of 0 to 300. The isolate pins the run; English is
 * left exactly as it was, with no invisible characters in it (owner, 24 Dec 2026).
 */
internal fun engRangeRun(text: String, arabic: Boolean): String = if (arabic) ltrRun(text) else text

internal fun engRangeText(range: EngineRange?, arabic: Boolean, showAge: Boolean = true, showWeight: Boolean = true): String? {
    if (range == null) return null
    val parts = ArrayList<String>()
    val wLo = range.weightMinKg
    val wHi = range.weightMaxKg
    if (showWeight && wLo != null && wHi != null && wHi > wLo) {
        // The numbers and their dash are one left-to-right run: an en dash between two numbers is
        // a neutral, so inside an Arabic line the pair mirrored to "300–0" (owner, 24 Dec 2026).
        parts += (if (arabic) "الوزن " else "weight ") + engRangeRun(engFmt(wLo) + "–" + engFmt(wHi), arabic) +
            (if (arabic) " كجم" else " kg")
    }
    val aLo = range.ageMinMonths
    val aHi = range.ageMaxMonths
    if (showAge && aLo != null && aHi != null && aHi > aLo) {
        parts += (if (arabic) "العمر من " else "age ") + engRangeRun(engAgeBoundText(aLo, arabic), arabic) +
            (if (arabic) " لـ " else " to ") + engRangeRun(engAgeBoundText(aHi, arabic), arabic)
    }
    if (parts.isEmpty()) return null
    return parts.joinToString(" · ")
}

/** One group the rules name, with the word the screen shows for it. */
internal data class EnginePopulation(val key: String, val arabicLabel: String, val englishLabel: String)

/**
 * The groups the rules for this method name, in the order a person should meet them: the youngest
 * first, and "unspecified" last. The pack's own `population` column is the source; nothing here
 * guesses a group from an age (owner, 24 Dec 2026).
 */
internal fun enginePopulations(bands: List<DoseEngine.MethodBand>, method: String): List<EnginePopulation> {
    val keys = bands.filter { it.method == method }
        .map { it.population?.trim()?.lowercase()?.takeIf { p -> p.isNotEmpty() } ?: "unspecified" }
        .distinct()
    return keys.sortedBy { enginePopulationRank(it) }.map { k ->
        val ar = bands.firstOrNull { it.population?.trim()?.lowercase() == k }?.populationAr
        EnginePopulation(k, enginePopulationLabel(k, true, ar), enginePopulationLabel(k, false, ar))
    }
}

private fun enginePopulationRank(key: String): Int = when (key) {
    "neonate", "neonatal" -> 0
    "infant" -> 1
    "child", "pediatric" -> 2
    "adolescent" -> 3
    "adult" -> 4
    "elderly", "geriatric" -> 5
    "mixed" -> 6
    "renal" -> 7
    else -> 8
}

/** The group's name on screen: the pack's Arabic when it has one, otherwise the app's own word. */
internal fun enginePopulationLabel(key: String?, arabic: Boolean, packArabic: String? = null): String {
    val k = key?.trim()?.lowercase() ?: "unspecified"
    if (arabic && !packArabic.isNullOrBlank() && k != "unspecified") return packArabic.trim()
    return when (k) {
        "neonate", "neonatal" -> if (arabic) "حديثي ولادة" else "Newborn"
        "infant" -> if (arabic) "رضع" else "Infants"
        "child", "pediatric" -> if (arabic) "أطفال" else "Children"
        "adolescent" -> if (arabic) "مراهقين" else "Adolescents"
        "adult" -> if (arabic) "بالغين" else "Adults"
        "elderly", "geriatric" -> if (arabic) "كبار سن" else "Older adults"
        "mixed" -> if (arabic) "بالغين وأطفال" else "Adults and children"
        "renal" -> if (arabic) "تعديل حسب الكلى" else "Renal adjustment"
        else -> if (arabic) "غير محددة في البيانات" else "Not stated in the data"
    }
}

/**
 * Whether a value the user is typing may go into the field at all.
 *
 * The band is the pack's own (`eff_age_min_m`/`eff_age_max_m`/`eff_weight_min_kg`/`eff_weight_max_kg`
 * read into [EngineRange]); a bound the pack does not state does not restrict. An empty field is not
 * a wrong value, and a value exactly on a bound is inside it (owner, 24 Dec 2026: an age or weight
 * outside the recorded range must not be enterable, rather than refused after the fact).
 */
/**
 * The slider never draws or sends a value outside the pack's band: the thumb stops at the maximum the
 * medicine is recorded for, so a drag cannot produce a number the screen would then refuse
 * (owner, 24 Dec 2026).
 */
internal fun engSliderValue(value: Float?, lo: Float, hi: Float): Float = (value ?: lo).coerceIn(lo, hi)

internal fun engWithinBand(value: Double?, min: Double?, max: Double?): Boolean {
    if (value == null) return true
    if (min != null && value < min - 0.01) return false
    if (max != null && value > max + 0.01) return false
    return true
}

internal fun engOutOfRange(range: EngineRange?, ageMonths: Double?, weightKg: Double?): Boolean {
    if (range == null) return false
    if (ageMonths != null) {
        val lo = range.ageMinMonths
        val hi = range.ageMaxMonths
        if (lo != null && ageMonths < lo - 0.01) return true
        if (hi != null && ageMonths > hi + 0.01) return true
    }
    if (weightKg != null) {
        val lo = range.weightMinKg
        val hi = range.weightMaxKg
        if (lo != null && weightKg < lo - 0.01) return true
        if (hi != null && weightKg > hi + 0.01) return true
    }
    return false
}


/**
 * The refusal line, in the owner's words (24 Dec 2026): the field that is wrong is named, and the
 * band it must fall inside is printed beside it. Null when the value is inside the band, so the
 * screen draws nothing rather than an empty red line.
 */
internal fun engRefusalText(
    range: EngineRange?,
    ageMonths: Double?,
    weightKg: Double?,
    arabic: Boolean,
    showAge: Boolean = true,
    showWeight: Boolean = true,
): String? {
    if (range == null) return null
    // Isolated, so the band keeps "0–300" and never mirrors to "300–0" in an Arabic line.
    val band = { lo: Double?, hi: Double? ->
        engRangeRun(engFmt(lo ?: 0.0) + "–" + engFmt(hi ?: 0.0), arabic)
    }
    val wLo = range.weightMinKg
    val wHi = range.weightMaxKg
    if (showWeight && weightKg != null &&
        ((wLo != null && weightKg < wLo - 0.01) || (wHi != null && weightKg > wHi + 0.01))
    ) {
        return (if (arabic) "الوزن بره المدى المسجّل " else "Weight is outside the recorded range ") +
            band(wLo, wHi) + (if (arabic) " كجم" else " kg")
    }
    val aLo = range.ageMinMonths
    val aHi = range.ageMaxMonths
    if (showAge && ageMonths != null &&
        ((aLo != null && ageMonths < aLo - 0.01) || (aHi != null && ageMonths > aHi + 0.01))
    ) {
        return (if (arabic) "السن بره المدى المسجّل " else "Age is outside the recorded range ") +
            band(aLo, aHi) + (if (arabic) " شهر" else " months")
    }
    return null
}

/**
 * Who the rules for this method are written for, said out loud before any number is typed.
 *
 * The pack's own `population` column answers it; a drug whose rules cover two groups gets a picker
 * and the band follows the pick, and a rule that names no group says so instead of being guessed
 * from the age (owner, 24 Dec 2026). A group with no stated weight band gets a neutral line, never
 * the placeholder 0-300.
 */
/**
 * The indication cards: one tappable row per indication the pack documents for this medicine.
 *
 * A medicine whose dose differs by indication has no single dose, so the screen asks which
 * indication the calculation is for and never picks one itself (owner, 24 Dec 2026). It is drawn
 * for every method, because the indication is an input of the calculation rather than a property
 * of one method (QA round on 1.0.177, 26 Dec 2026: the by-weight page demanded an indication that
 * was offered nowhere on the page).
 */
@Composable
internal fun EngineIndicationCards(
    indications: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    arabic: Boolean,
    tokens: DdTokens,
    accent: Color,
) {
    if (indications.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        // The pack writes the indication in its own words, and those words are Arabic. Saying so
        // beats an English heading over Arabic rows, which read as a screen that forgot to
        // translate itself (QA round 2, 26 Dec 2026). The label goes when the pack gains English.
        Text(
            if (arabic) "الاستطباب (زي ما هو مكتوب في الباكدج)"
            else "Indication (as printed in the pack)",
            style = ddSt(9.5f, FontWeight.ExtraBold, tokens.textSecondary),
        )
        Spacer(Modifier.height(5.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            indications.forEach { ind ->
                val act = selected == ind
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (act) accent.copy(alpha = 0.12f) else tokens.recessed)
                        .border(
                            if (act) 1.5.dp else 1.dp,
                            if (act) accent else tokens.recessedBorder,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelect(ind) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("indication:" + ind),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        ind,
                        style = ddSt(12f, FontWeight.ExtraBold, if (act) accent else tokens.textPrimary),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun EnginePopulationBlock(
    populations: List<EnginePopulation>,
    chosen: String?,
    onChoose: (String) -> Unit,
    range: EngineRange?,
    arabic: Boolean,
    tokens: DdTokens,
    method: String,
) {
    if (populations.isEmpty()) return
    val active = chosen ?: populations.first().key
    val activeLabel = populations.firstOrNull { it.key == active }
        ?.let { if (arabic) it.arabicLabel else it.englishLabel }
        ?: enginePopulationLabel(active, arabic)
    Column(Modifier.fillMaxWidth()) {
        Text(
            if (arabic) "الفئة المستهدفة" else "Target population",
            style = ddSt(9.5f, FontWeight.ExtraBold, tokens.textSecondary),
        )
        if (populations.size > 1) {
            Spacer(Modifier.height(5.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                populations.forEach { p ->
                    val on = p.key == active
                    Text(
                        if (arabic) p.arabicLabel else p.englishLabel,
                        style = ddSt(11f, FontWeight.ExtraBold, if (on) Color.White else tokens.textPrimary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) tokens.brand else tokens.recessed)
                            .clickable { onChoose(p.key) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                            .testTag("population:" + p.key),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            activeLabel + enginePopulationAgeSuffix(range, arabic),
            style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        if (method != "age" && range != null && !range.weightStated) {
            Spacer(Modifier.height(4.dp))
            Text(
                // The line names the weight band, because that is the band it is about. Under an
                // age range that the line above states, a bare "no stated range" read as a
                // contradiction of the population it sat under (QA round 2, 26 Dec 2026).
                if (arabic) "نطاق الوزن مش محدد في البيانات — راجع النشرة"
                else "Weight band: no stated range in the data - check the leaflet",
                style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                modifier = Modifier.testTag("weight-band-unstated"),
            )
        }
    }
}

/** " — 3 months to 12 years", from the pack's own age band, or nothing when it states none. */
private fun enginePopulationAgeSuffix(range: EngineRange?, arabic: Boolean): String {
    val lo = range?.ageMinMonths
    val hi = range?.ageMaxMonths
    if (lo == null || hi == null) return ""
    return (if (arabic) " — من " else " - ") + engAgeBoundText(lo, arabic) +
        (if (arabic) " لـ " else " to ") + engAgeBoundText(hi, arabic)
}

/**
 * The one short line that says the range, drawn beside the field it governs: never a number the
 * screen refuses to explain (main, 19 Dec 2026).
 */
@Composable
internal fun EngineRangeHint(
    range: EngineRange?,
    ageMonths: Double?,
    weightKg: Double?,
    arabic: Boolean,
    tokens: DdTokens,
    showAge: Boolean = true,
    showWeight: Boolean = true,
) {
    val text = engRangeText(range, arabic, showAge = showAge, showWeight = showWeight)
    if (text == null) {
        // No band at all is said out loud, never left as a blank slot the screen can calculate from
        // (owner, 24 Dec 2026).
        Spacer(Modifier.height(8.dp))
        // The line names the input it is about instead of saying "not enough data" and leaving the
        // reader to guess which box is the problem (QA round 2, 26 Dec 2026: the same sentence sat
        // unchanged above a filled age and weight, so it read as a status that never clears).
        val what = when {
            showAge && showWeight -> if (arabic) "العمر أو الوزن" else "age or weight"
            showAge -> if (arabic) "العمر" else "age"
            else -> if (arabic) "الوزن" else "weight"
        }
        Text(
            if (arabic) "مفيش مدى مسموح للـ$what في البيانات — راجع النشرة"
            else "No allowed $what range in the data - check the leaflet",
            style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary, lh = 13f),
        )
        return
    }
    val out = engOutOfRange(
        range,
        ageMonths = if (showAge) ageMonths else null,
        weightKg = if (showWeight) weightKg else null,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        (if (arabic) "المدى المسموح · " else "Allowed range · ") + text,
        // The range is information, not the error: it stays neutral even while the value is
        // refused, so the red line under it is the only red on the field (owner, 24 Dec 2026).
        style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary, lh = 13f),
    )
    if (out) {
        Text(
            engRefusalText(range, ageMonths, weightKg, arabic, showAge, showWeight) ?: "",
            style = ddSt(10f, FontWeight.Bold, tokens.accentDanger, lh = 14f),
            modifier = Modifier.testTag("range-refusal"),
        )
    }
}

/** The range, alone on its card, for the one case where the review button refuses to compute. */
@Composable
internal fun EngineRangeCard(
    range: EngineRange?,
    arabic: Boolean,
    tokens: DdTokens,
    showAge: Boolean = true,
    showWeight: Boolean = true,
) {
    val text = engRangeText(range, arabic, showAge = showAge, showWeight = showWeight) ?: return
    DdCard(tokens = tokens, radius = 24.dp) {
        Text(
            if (arabic) "المدخل خارج المدى المسجَّل لهذا الدواء."
            else "The input is outside the range this medicine is recorded for.",
            style = ddSt(12f, FontWeight.Bold, tokens.textPrimary, lh = 17f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            (if (arabic) "المدى المسموح · " else "Allowed range · ") + text,
            style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary, lh = 16f),
        )
    }
}
