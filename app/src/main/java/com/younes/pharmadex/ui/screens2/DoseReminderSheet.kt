package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.Digits
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.reminders.data.MealInstruction
import com.younes.pharmadex.reminders.data.MedicationPlan
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.reminders.data.ScheduleType
import kotlinx.coroutines.launch

/**
 * The dose screen's reminder sheet: it fills the reminders screen's own plan form (name, amount,
 * unit, meal instruction, fixed times) from the answer on the card, and saves through the same
 * repository the reminders screen writes to. Nothing clinical is invented here - the amount and
 * unit arrive from the rule the card already drew, and when the rule gives a range the sheet says
 * which end it took.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DoseReminderSheet(
    arabic: Boolean,
    initialName: String,
    initialAmount: String,
    initialUnit: String,
    form: DosageForm,
    dosesPerDay: Int,
    rangeNote: String?,
    weightEstimated: Boolean = false,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    /** The write seam: the real repository unless a test hands in a temporary database. */
    save: (suspend (MedicationPlan, List<String>) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        DoseReminderSheetBody(
            arabic = arabic,
            initialName = initialName,
            initialAmount = initialAmount,
            initialUnit = initialUnit,
            form = form,
            dosesPerDay = dosesPerDay,
            rangeNote = rangeNote,
            weightEstimated = weightEstimated,
            onSaved = onSaved,
            save = save,
        )
    }
}

/** The sheet's content, without the sheet: this is what the screenshot test draws. */
@Composable
internal fun DoseReminderSheetBody(
    arabic: Boolean,
    initialName: String,
    initialAmount: String,
    initialUnit: String,
    form: DosageForm,
    dosesPerDay: Int,
    rangeNote: String?,
    weightEstimated: Boolean = false,
    onSaved: () -> Unit = {},
    /**
     * Where the row goes. Null means the app's own reminders database; a test passes a temporary one
     * so the save path can be read back instead of trusted.
     */
    save: (suspend (MedicationPlan, List<String>) -> Unit)? = null,
) {
    val tokens = ddTokens()
    val emerald = tokens.emerald
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialName) }
    var amount by remember { mutableStateOf(initialAmount) }
    var unit by remember { mutableStateOf(initialUnit) }
    var meal by remember { mutableStateOf(MealInstruction.IRRELEVANT) }
    val times = remember { mutableStateListOf(*defaultTimes(dosesPerDay).toTypedArray()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 22.dp)) {
        Text(
            if (arabic) "إضافة الجرعة إلى التذكيرات" else "Add this dose to Reminders",
            style = ddSt(15f, FontWeight.ExtraBold, tokens.textPrimary),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            if (arabic) "الاسم والجرعة من نتيجة الكارت. التوقيتات تقدر تعدّلها."
            else "Name and dose come from this card. The times are yours to change.",
            style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
        )
        if (rangeNote != null) {
            Spacer(Modifier.height(6.dp))
            Text(rangeNote, style = ddSt(11f, FontWeight.Medium, tokens.textSecondary))
        }
        Spacer(Modifier.height(12.dp))

        SheetField(
            label = if (arabic) "اسم الدواء" else "Medicine",
            value = name,
            tokens = tokens,
            accent = emerald,
            onValueChange = { name = it },
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SheetField(
                    label = if (arabic) "الجرعة" else "Amount",
                    value = amount,
                    tokens = tokens,
                    accent = emerald,
                    numeric = true,
                    onValueChange = { amount = it },
                )
            }
            Box(Modifier.weight(1f)) {
                SheetField(
                    label = if (arabic) "الوحدة" else "Unit",
                    value = unit,
                    tokens = tokens,
                    accent = emerald,
                    onValueChange = { unit = it },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            if (arabic) "مع الأكل" else "With food",
            style = ddSt(11f, FontWeight.Bold, emerald),
        )
        Spacer(Modifier.height(5.dp))
        // Each pill keeps its size; the row is 48dp tall so the target meets the platform minimum,
        // and the pill is centred inside it.
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MealInstruction.entries.forEach { m ->
                val on = meal == m
                Box(
                    // Height is the target, width stays the pill's own so a long label is never
                    // squeezed: four equal columns truncated "في أي وقت / لا يهم" to "في أي وقت /".
                    Modifier
                        .height(48.dp)
                        .testTag("meal-chip-${m.raw}")
                        .clickable { meal = m },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        m.label(ctx),
                        style = ddSt(10.5f, FontWeight.Bold, if (on) androidx.compose.ui.graphics.Color.White else tokens.textSecondary),
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (on) tokens.brand else tokens.recessed)
                            .border(1.dp, if (on) tokens.brand else tokens.recessedBorder, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            if (arabic) "التوقيتات" else "Times",
            style = ddSt(11f, FontWeight.Bold, emerald),
        )
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            times.forEachIndexed { i, t ->
                Box(Modifier.weight(1f)) {
                    SheetField(
                        label = "",
                        value = t,
                        tokens = tokens,
                        accent = emerald,
                        onValueChange = { times[i] = it },
                    )
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, style = ddSt(11f, FontWeight.Bold, tokens.brand))
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (saving) tokens.recessed else tokens.brand)
                .clickable(enabled = !saving) {
                    error = null
                    val parsedAmount = Digits.ascii(amount).trim().toDoubleOrNull()
                    val cleanTimes = times.map { Digits.ascii(it).trim() }
                        .filter { TIME_RE.matches(it) }
                        .distinct()
                        .sorted()
                    when {
                        name.isBlank() -> error = if (arabic) "اكتب اسم الدواء" else "Write the medicine name"
                        parsedAmount == null || parsedAmount <= 0.0 ->
                            error = if (arabic) "الجرعة لازم تكون رقم أكبر من صفر" else "The amount has to be a number above zero"
                        unit.isBlank() -> error = if (arabic) "اكتب الوحدة" else "Write the unit"
                        cleanTimes.isEmpty() ->
                            error = if (arabic) "التوقيت بالشكل 08:00" else "Times read like 08:00"
                        else -> {
                            saving = true
                            scope.launch {
                                try {
                                    val plan = MedicationPlan(
                                        customName = name.trim(),
                                        form = form,
                                        doseAmount = parsedAmount,
                                        doseUnit = unit.trim(),
                                        instructions = meal,
                                        startDate = System.currentTimeMillis(),
                                        scheduleType = ScheduleType.FIXED_TIMES,
                                        profileId = 1L,
                                        isActive = true,
                                        weightEstimated = weightEstimated,
                                    )
                                    if (save != null) {
                                        save(plan, cleanTimes)
                                    } else {
                                        RemindersRepository.getInstance(ctx).savePlan(plan, cleanTimes)
                                    }
                                    onSaved()
                                } catch (t: Throwable) {
                                    error = if (arabic) "لم يُحفظ التذكير" else "The reminder was not saved"
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                }
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when {
                    saving -> if (arabic) "بيتحفظ..." else "Saving..."
                    arabic -> "احفظ التذكير"
                    else -> "Save the reminder"
                },
                style = ddSt(12.5f, FontWeight.ExtraBold, if (saving) tokens.textSecondary else androidx.compose.ui.graphics.Color.White),
            )
        }
    }
}

private val TIME_RE = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

/**
 * The times a fresh reminder starts with: the first at 08:00 and the rest spaced by the day divided
 * by the doses the rule states. A rule that states one dose a day gets one time.
 */
internal fun defaultTimes(dosesPerDay: Int): List<String> {
    val perDay = dosesPerDay.coerceIn(1, 6)
    val stepMinutes = 24 * 60 / perDay
    return (0 until perDay).map { i ->
        val minutes = (8 * 60 + i * stepMinutes) % (24 * 60)
        val hh = (minutes / 60).toString().padStart(2, '0')
        val mm = (minutes % 60).toString().padStart(2, '0')
        "$hh:$mm"
    }
}

@Composable
private fun SheetField(
    label: String,
    value: String,
    tokens: DdTokens,
    accent: androidx.compose.ui.graphics.Color,
    numeric: Boolean = false,
    onValueChange: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(label, style = ddSt(10f, FontWeight.Bold, tokens.textSecondary))
            Spacer(Modifier.height(3.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = ddSt(13f, FontWeight.Medium, tokens.textPrimary),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
