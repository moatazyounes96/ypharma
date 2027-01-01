package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import com.younes.pharmadex.DoseConversion
import com.younes.pharmadex.data.*
import com.younes.pharmadex.reminders.data.DosageForm
import com.younes.pharmadex.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private class SimplePicked(
    val pdMed: String?,
    val row: Long,
    val name: String,
    /** The pack's own line for the picked row, when the picker read it: form, strength, company. */
    val form: String = "",
    val strength: String = "",
    val company: String = "",
)

private class SimpleDraft(
    val name: String, val amount: String, val unit: String, val form: DosageForm, val times: Int,
    /** The dose was computed on a weight estimated from the age, not one the user measured. */
    val weightEstimated: Boolean = false,
)

/** One search result as the concept's list draws it. */
private class SimpleRow(
    val pdMed: String?,
    /** The catalogue row itself, so the card is handed the object the results page draws, not a copy. */
    val idx: SearchIdxRow,
    val row: Long,
    val name: String,
    val form: String,
    val strength: String,
    val company: String,
    val source: String?,
    val renal: Boolean,
)

/**
 * The owner's concept sheet, drawn as he drew it (26 Dec 2026: «لا عيد التصميم خالص زى ماهو عمله»).
 * The palette, the obsidian header gradient, the field cards, the segmented pills, the dose card with
 * its coloured edge and its three-up grid, the tinted blocks and the dock come from that sheet. Every
 * figure and every rule is still ours: nothing on these screens is calculated or invented here.
 */
private class ConceptPalette {
    /**
     * Read from the app's one token table on every access, so this screen sits on the same identity as
     * the rest (30 Dec 2026): a change to the palette reaches it without touching this file, and the
     * dark and glass themes it used to ignore now apply. The names are the ones the sheet used.
     */
    private val t: DdTokens get() = ddTokensNow()
    val HeaderTop: Color get() = t.headerTop
    val Obsidian: Color get() = t.headerTop
    val HeaderBottom: Color get() = t.headerTop
    val Blue: Color get() = t.brand
    val BlueDeep: Color get() = t.brand
    val Cyan: Color get() = t.accentAlternatives
    val Danger: Color get() = t.accentDanger
    val Amber: Color get() = t.accentLookalike
    val Surface: Color get() = t.panel
    val SurfaceAlt: Color get() = t.recessed
    val Border: Color get() = t.divider
    val BorderStrong: Color get() = t.recessedBorder
    val TextPrimary: Color get() = t.textPrimary
    val TextSecondary: Color get() = t.textSecondary
    val TextMuted: Color get() = t.textSecondary
    val AccentSoft: Color get() = t.brand.copy(alpha = 0.10f)
    val AccentBorder: Color get() = t.brand.copy(alpha = 0.30f)
    val AccentText: Color get() = t.brand
    val DangerBg: Color get() = t.accentDanger.copy(alpha = 0.10f)
    val DangerBorder: Color get() = t.accentDanger.copy(alpha = 0.28f)
    val DangerText: Color get() = t.accentDanger
    val WarnBg: Color get() = t.accentLookalike.copy(alpha = 0.12f)
    val WarnBorder: Color get() = t.accentLookalike.copy(alpha = 0.32f)
    val WarnText: Color get() = t.accentLookalike
    val InfoBg: Color get() = t.brand.copy(alpha = 0.08f)
    val InfoBorder: Color get() = t.brand.copy(alpha = 0.22f)
    val InfoText: Color get() = t.brand
    /**
     * The note title's ink. #1D4ED8 measures 6.70:1 on white, where the brand's #0284C7 stopped at
     * 4.10 and left the third row's title short of the body under it (main, 31 Dec 2026). On the dark
     * cards that same blue cannot be read, so it lifts to the sky the theme already carries.
     */
    val InfoStrong: Color get() = if (t.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    val SuccessBg: Color get() = t.emerald.copy(alpha = 0.10f)
    val SuccessBorder: Color get() = t.emeraldBorder
    val SuccessText: Color get() = t.emerald
    val headerBrush: Brush get() = t.header
    val ctaBrush: Brush get() = Brush.linearGradient(listOf(t.brand, t.brand))
}

private val Concept: ConceptPalette get() = ConceptPalette()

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

    // Unknown reads as closed until the check has answered. Two different closed states, told apart:
    // the service switched the calculator off, or this phone has no dose rules. They shared one dead
    // end with only Open Updates, so a fresh install that had not downloaded the pack landed on
    // "not available" with nothing to do (frames run 53069381486, logcat: "doses is not on the phone").
    var packMissing by remember { mutableStateOf(false) }
    var packBytes by remember { mutableStateOf(0L) }
    var fetching by remember { mutableStateOf(false) }
    var fetchFraction by remember { mutableStateOf(0f) }
    var fetchNote by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) {
        closed = null
        val state = withContext(Dispatchers.IO) {
            val status = LocalDose.status(ctx)
            val has = DeviceDb.hasDatabase(ctx, DeviceDb.Part.Doses)
            val bytes = if (has) 0L else (DeviceDb.check(ctx, DeviceDb.Part.Doses) as? DeviceDb.Check.Newer)?.meta?.bytes ?: 0L
            Triple((status != null && status != "open") || !has, !has, bytes)
        }
        closed = state.first; packMissing = state.second; packBytes = state.third
    }
    val scope = rememberCoroutineScope()
    // Nothing is fetched without this tap: the owner's rule is that a pack downloads when he agrees.
    fun fetchDosePack() {
        if (fetching) return
        fetching = true; fetchNote = null; fetchFraction = 0f
        scope.launch {
            withContext(Dispatchers.IO) {
                DeviceDb.syncAll(
                    ctx = ctx,
                    parts = listOf(DeviceDb.Part.Doses),
                    onProgress = { _, done, total -> if (total > 0) fetchFraction = (done.toFloat() / total).coerceIn(0f, 1f) },
                    onPhase = { _, phase, done, total ->
                        if (phase == "unpack" && total > 0) fetchFraction = (done.toFloat() / total).coerceIn(0f, 1f)
                    },
                )
            }
            fetching = false
            if (DeviceDb.hasDatabase(ctx, DeviceDb.Part.Doses)) reload += 1
            else fetchNote = t(
                "ملف الجرعات مانزلش. جرّب تاني، أو نزّله من صفحة التحديثات.",
                "The dose rules did not arrive. Try again, or download them from the updates page.",
            )
        }
    }

    // Whether the form's inputs are satisfied. The header used to say "Enter the age and weight to
    // see the doses" for the whole visit, with 60 and 80 filled in and the answer already on screen
    // (his frame, 1 Jan 2027). The form owns that state, so it publishes it here and the header reads
    // it - the line changes the moment the inputs are satisfied instead of contradicting them.
    var inputsReady by remember { mutableStateOf(false) }
    val four = com.younes.pharmadex.ui.theme.rememberFourThemeTokens()
    val tokens = ddTokens()
    fun back() { if (picked != null && productId == null) picked = null else onBack() }

    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        // The calculator keeps the app's own chrome: the curved four-theme header with the wordmark
        // and a back arrow, and the floating bottom bar (owner, 26 Dec 2026). The body is
        // DdScreenFrame's own scrolling column, and its end padding clears the dock.
        DdScreenFrame(
            tokens = tokens.copy(header = Concept.headerBrush, headerTop = Concept.HeaderTop),
            background = four.canvas,
            header = {
                DoseHeaderFour(
                    tokens = four,
                    ar = arabic,
                    title = picked?.name?.takeIf { it.isNotBlank() }
                        ?: t("حاسبة الجرعة", "Dose calculator"),
                    subtitle = if (picked == null) t("اختر الدواء بالاسم أو المادة الفعالة", "Pick the medicine by name or ingredient")
                    else if (inputsReady) t("الجرعة بتتحسب على الأرقام المكتوبة", "Calculated from the values entered")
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
                    if (packMissing) {
                        // Says what is missing, how big it is, and takes one tap to fix.
                        Text(t("ملف الجرعات مش على الموبايل.", "The dose rules are not on this phone."))
                        Text(
                            if (packBytes > 0) t(
                                "حاسبة الجرعة بتقرا قواعدها من ملف بيانات (${mb(packBytes, true)}). نزّله مرة واحدة وبتشتغل أوفلاين.",
                                "The calculator reads its rules from a data file (${mb(packBytes, false)}). Download it once and it works offline.",
                            ) else t(
                                "حاسبة الجرعة بتقرا قواعدها من ملف بيانات. نزّله مرة واحدة وبتشتغل أوفلاين.",
                                "The calculator reads its rules from a data file. Download it once and it works offline.",
                            ),
                        )
                        if (fetching) {
                            Text(progressLine(fetchFraction, packBytes, arabic))
                        } else {
                            DdQuietButton(
                                if (packBytes > 0) t(
                                    "نزّل ملف الجرعات (${mb(packBytes, true)})",
                                    "Download the dose rules (${mb(packBytes, false)})",
                                ) else t("نزّل ملف الجرعات", "Download the dose rules"),
                                tokens,
                                onClick = { fetchDosePack() },
                                ink = tokens.brand,
                                minHeight = 34.dp,
                                radius = 14.dp,
                            )
                        }
                        fetchNote?.let { Text(it) }
                    } else {
                        Text(t("الحاسبة غير متاحة حالياً.", "The calculator is not available."))
                    }
                    // The same action as the interactions screen draws, in the same shape: the
                    // outline at 34 with a 14 radius. It was a filled Material button here and an
                    // outline there (main, 29 Dec 2026). Kept as the second way in.
                    DdQuietButton(
                        t("فتح صفحة التحديثات", "Open Updates"),
                        tokens,
                        onClick = onOpenUpdates,
                        ink = tokens.brand,
                        minHeight = 34.dp,
                        radius = 14.dp,
                    )
                }
                p == null -> SimpleSearch(arabic) { picked = it }
                else -> key(p.row, p.pdMed) {
                    SimpleCalculator(
                        arabic, p,
                        onChangeDrug = { picked = null },
                        onReady = { inputsReady = it },
                    ) { reminder = it }
                }
            }
        }
    }

    reminder?.let { d ->
        DoseReminderSheet(
            arabic = arabic, initialName = d.name, initialAmount = d.amount, initialUnit = d.unit,
            form = d.form, dosesPerDay = d.times, rangeNote = null,
            weightEstimated = d.weightEstimated,
            onDismiss = { reminder = null },
            onSaved = { reminder = null; onOpenReminders() },
        )
    }
}

// ---------------------------------------------------------------- state 1 and 2: the picker

@Composable
private fun SimpleSearch(arabic: Boolean, onPick: (SimplePicked) -> Unit) {
    val ctx = LocalContext.current
    fun t(ar: String, en: String) = if (arabic) ar else en
    var query by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<SimpleRow>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var searched by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    // Retry asks the same question again: the effect is keyed on this counter, so the search re-runs
    // without the user touching the text (owner's wording, 30 Dec 2026).
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(query, attempt) {
        rows = emptyList()
        message = null
        searched = false
        busy = false
        if (query.trim().length < 2) return@LaunchedEffect
        delay(300)
        busy = true
        val found = try {
            loadCatalogResults(query.trim(), null, localContext = ctx)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Resource.Error(e.message ?: "", isOffline = true)
        }
        if (found is Resource.Success) {
            val picked = found.data
                .filter { com.younes.pharmadex.CategoryLabels.isDrugDepartment(it.category) }
                .take(30)
            rows = withContext(Dispatchers.IO) { picked.map { rowOf(ctx, it, arabic) } }
            searched = true
        } else {
            message = t("تعذّر البحث", "Search failed")
        }
        busy = false
    }

    // The concept's search field: one card, the glyph, the text, and a clear button once there is text.
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Concept.Surface)
            .border(1.5.dp, Concept.Blue, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchGlyph(Concept.AccentText)
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold, color = Concept.TextPrimary,
            ),
            cursorBrush = SolidColor(Concept.Blue),
            modifier = Modifier.weight(1f).testTag("dose-search"),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            t("اسم الدواء...", "Medicine name..."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Concept.TextMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(12.dp))
                    .background(Concept.SurfaceAlt).clickable { query = "" }.testTag("dose-clear"),
                contentAlignment = Alignment.Center,
            ) { Text("×", color = Concept.TextMuted, fontWeight = FontWeight.Bold) }
        }
    }

    // Counts on the leading edge, the promise of the row on the trailing edge, exactly as the sheet
    // has it. Hidden while the answer is not in: "Results (0)" beside a skeleton or a failed read
    // says "nothing matched" when nothing has been answered yet. Flush with the cards, not inset.
    if (!busy && message == null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                t("النتائج (${rows.size})", "Results (${rows.size})"),
                style = MaterialTheme.typography.labelMedium, color = Concept.TextMuted, fontWeight = FontWeight.Bold,
            )
            Text(
                t("تمييز الشكل والإصدار", "Form and source on every row"),
                style = MaterialTheme.typography.labelSmall, color = Concept.TextMuted, fontWeight = FontWeight.SemiBold,
            )
        }
    }

    when {
        busy && rows.isEmpty() -> Column(
            Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { repeat(3) { SearchSkeletonRow() } }
        message != null -> SearchFailCard(arabic) { attempt++ }
        searched && rows.isEmpty() -> EmptySearch(arabic) { query = "" }
        else -> if (rows.isNotEmpty()) {
            // The rows ARE the app's search result card, the same component the results page draws
            // (his note, 31 Dec 2026: «خلي النتايج هنا تبقي نفس شكل نتايج السيرش العادى»). The
            // calculator's own two facts ride the card as its chips - the rule's source and the renal
            // flag - so there is no second row design here, and nothing is drawn past the card's edge.
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEachIndexed { i, r ->
                    CatalogResultCard(
                        item = r.idx,
                        isArabicView = arabic,
                        showCategory = false,
                        first = i == 0,
                        extraChips = listOfNotNull(
                            r.source,
                            if (r.renal) (if (arabic) "تعديل كلوي" else "Renal") else null,
                        ),
                    ) {
                        onPick(SimplePicked(r.pdMed, r.row, r.name, r.form, r.strength, r.company))
                    }
                }
            }
        }
    }
}

/** State 2: the sheet's own empty state, its own words, on the state card's own shape. */
@Composable
private fun EmptySearch(arabic: Boolean, onClear: () -> Unit) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(Concept.Surface).border(1.dp, Concept.Border, RoundedCornerShape(17.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Concept.SurfaceAlt)
                    .border(1.dp, Concept.Border, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { SearchGlyph(Concept.TextMuted, size = 20.dp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t("لا توجد نتائج مطابقة", "No matching results"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                    fontWeight = FontWeight.ExtraBold, color = Concept.TextPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    t(
                        "جرّب البحث بالاسم العلمي بالإنجليزية أو اكتب أول 3 حروف من اسم الدواء.",
                        "Try the ingredient name in English, or the first 3 letters of the brand.",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.5.sp),
                    color = Concept.TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.height(34.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF8FAFD)).border(1.dp, Concept.Border, RoundedCornerShape(14.dp))
                .clickable { onClear() }.padding(horizontal = 14.dp).testTag("dose-clear-search"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                t("مسح البحث", "Clear search"),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                fontWeight = FontWeight.ExtraBold, color = Concept.TextSecondary,
            )
        }
    }
}

/**
 * The searching state: the result card's own shape, drawn empty, so nothing jumps when the answer
 * lands. Three of them, the number the picker can fill before it stops showing the rest.
 */
@Composable
private fun SearchSkeletonRow() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Concept.Surface)
            .border(1.dp, Concept.Border, RoundedCornerShape(17.dp)).padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Concept.SurfaceAlt))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Box(
                Modifier.fillMaxWidth(0.46f).height(11.dp).clip(RoundedCornerShape(6.dp))
                    .background(Concept.SurfaceAlt),
            )
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier.fillMaxWidth(0.62f).height(9.dp).clip(RoundedCornerShape(6.dp))
                    .background(Concept.SurfaceAlt),
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.width(34.dp).height(16.dp).clip(RoundedCornerShape(999.dp))
                .background(Concept.SurfaceAlt),
        )
    }
}

/**
 * The read failed, which is not the same as no results: the search never got an answer, so the card
 * says so and offers the same question again. A bare red line said neither (before 30 Dec 2026).
 */
@Composable
private fun SearchFailCard(arabic: Boolean, onRetry: () -> Unit) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Concept.Surface)
            .border(1.dp, Concept.DangerBorder, RoundedCornerShape(17.dp)).padding(12.dp)
            .testTag("dose-search-failed"),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Concept.DangerBg)
                    .border(1.dp, Concept.DangerBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { PdIcon(PdIcons.WarningTriangle, null, Concept.DangerText, size = 18.dp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t("تعذّر البحث في الكتالوج", "The catalog search failed"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                    fontWeight = FontWeight.ExtraBold, color = Concept.TextPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    t(
                        "الكتالوج ملف على هذا الهاتف، والقراءة نفسها فشلت. مش معنى كده إن مفيش نتيجة.",
                        "The catalog is a file on this phone, and the read itself failed. That is not the same as no results.",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.5.sp),
                    color = Concept.TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.height(34.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF7FBFF)).border(1.dp, Color(0xFFBFE3FF), RoundedCornerShape(14.dp))
                .clickable { onRetry() }.padding(horizontal = 14.dp).testTag("dose-search-retry"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                t("إعادة المحاولة", "Retry"),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                fontWeight = FontWeight.ExtraBold, color = Concept.AccentText,
            )
        }
    }
}

/** The row's own facts, read from the packs: form, strength, company, the rule's source and a renal flag. */
private fun rowOf(ctx: android.content.Context, row: SearchIdxRow, arabic: Boolean): SimpleRow {
    val pd = row.productId?.takeIf { it.startsWith("PD-") }
    var form = if (arabic) row.shortFormAr ?: row.shortFormEn else row.shortFormEn ?: row.shortFormAr
    var strength = if (arabic) row.sAr ?: row.sEn else row.sEn ?: row.sAr
    var company = companyInitialsOf(row.companyEn)
        ?: (if (arabic) row.companyAr ?: row.companyEn else row.companyEn ?: row.companyAr)
    if (form.isNullOrBlank() || strength.isNullOrBlank() || company.isNullOrBlank()) {
        try {
            DeviceDb.open(ctx, DeviceDb.Part.Medicines)?.rawQuery(
                "SELECT p.dosage_form_std_ar, p.dosage_form_std_en, p.strength_display, c.name_ar, c.name_en " +
                    "FROM product p LEFT JOIN company c ON c.company_id = p.company_id WHERE p.pd_med = ? LIMIT 1",
                arrayOf(pd ?: ""),
            )?.use { c ->
                if (c.moveToFirst()) {
                    if (form.isNullOrBlank()) form = if (arabic) c.getString(0) ?: c.getString(1) else c.getString(1) ?: c.getString(0)
                    if (strength.isNullOrBlank()) strength = c.getString(2)
                    if (company.isNullOrBlank()) company = if (arabic) c.getString(3) ?: c.getString(4) else c.getString(4) ?: c.getString(3)
                }
            }
        } catch (_: Exception) {
        }
    }
    val facts = doseFacts(ctx, pd)
    val name = (if (arabic) row.tradeNameAr ?: row.tradeNameEn else row.tradeNameEn).orEmpty()
    return SimpleRow(
        pdMed = pd,
        idx = row,
        row = row.rowNo,
        name = name,
        form = form.orEmpty(),
        strength = strength.orEmpty(),
        company = company.orEmpty(),
        source = facts.second,
        renal = facts.first,
    )
}

/**
 * What the product's own dose rules say about it: whether any teaches a renal adjustment, and the
 * source those rules name. The pack carries no source column, so the name is read from the rule's own
 * source text and only when that text names one; a product whose rules name none gets no badge at all.
 */
private fun doseFacts(ctx: android.content.Context, pdMed: String?): Pair<Boolean, String?> {
    if (pdMed.isNullOrBlank()) return false to null
    return try {
        val cov = DoseEngine.loadCoverage(ctx, pdMed) ?: return false to null
        val db = DeviceDb.dosesDb(ctx) ?: return false to null
        var renal = false
        val tokens = LinkedHashSet<String>()
        db.rawQuery(
            "SELECT renal_flag, source_dose_text, source_freq_text, source_note " +
                "FROM dose_rule_engine WHERE key_code = ?",
            arrayOf(cov.keyCode),
        ).use { c ->
            while (c.moveToNext()) {
                if (c.getInt(0) != 0) renal = true
                for (i in 1..3) {
                    val text = if (c.isNull(i)) "" else c.getString(i)
                    sourceToken(text)?.let { tokens += it }
                }
            }
        }
        val badge = when {
            tokens.isEmpty() -> null
            tokens.size == 1 -> tokens.first()
            else -> tokens.first() + " +" + (tokens.size - 1)
        }
        renal to badge
    } catch (_: Exception) {
        false to null
    }
}

private val SOURCE_TOKENS = listOf("MoH", "SmPC", "FDA", "WHO", "BNF", "Martindale")

private fun sourceToken(text: String): String? {
    if (text.isBlank()) return null
    return SOURCE_TOKENS.firstOrNull { token ->
        Regex("(?i)(?<![A-Za-z])" + Regex.escape(token) + "(?![A-Za-z])").containsMatchIn(text)
    }
}

@Composable
private fun SearchGlyph(color: Color, size: androidx.compose.ui.unit.Dp = 17.dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val r = this.size.minDimension * 0.30f
        val c = androidx.compose.ui.geometry.Offset(this.size.width * 0.42f, this.size.height * 0.42f)
        drawCircle(color = color, radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = this.size.minDimension * 0.10f))
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = androidx.compose.ui.geometry.Offset(this.size.width * 0.88f, this.size.height * 0.88f),
            strokeWidth = this.size.minDimension * 0.10f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

// ------------------------------------------------------- states 3 to 6: the calculator itself

@Composable
private fun SimpleCalculator(
    arabic: Boolean,
    picked: SimplePicked,
    onChangeDrug: () -> Unit,
    /** Tells the header whether the inputs are satisfied, so its line stops asking for them. */
    onReady: (Boolean) -> Unit = {},
    onRemind: (SimpleDraft) -> Unit,
) {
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
    // The weight is filled from the age standard until the user types their own; once edited by hand
    // the prefill stops for this entry and never overwrites what they wrote.
    var weightEdited by remember { mutableStateOf(false) }
    var estimate by remember { mutableStateOf<WhoWeightForAge.Point?>(null) }
    // Any edit removes the old answer, so a number never sits beside another patient.
    fun edited() { plan = null; confirmed = false }

    // A weight the user typed always wins; with no weight typed the standard fills the field.
    LaunchedEffect(age, inMonths, weightEdited, female) {
        if (weightEdited) return@LaunchedEffect
        val months = number(age)?.let { if (inMonths) it else it * 12.0 }
        val point = months?.let { WhoWeightForAge.standardWeight(ctx, it, female) }
        estimate = point
        weight = point?.let { fmt(it.medianKg) } ?: ""
    }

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
    val needs = ageMonths?.let {
        DosePlanner.plan(data.rules, PlanPatient(it, kg), data.product).needs
    }.orEmpty()

    // The sheet's two field cards, side by side: the age with its years/months pill inside the card,
    // and the weight with the unit on its own.
    // Equal heights at normal size. At a large font the age pill drops under the value and the
    // intrinsic measure under-reports the card (an empty value field measured short and clipped the
    // pill, 26 Dec 2026), so there each card takes its own content height and nothing is cut.
    val bigFont = LocalDensity.current.fontScale > 1.2f
    // The page reads in the sheet's four sections, top to bottom: the medicine, the patient, the
    // warnings, the dose. A label and the block it names are emitted as one child of the frame's
    // column, so the gap inside a section is this screen's own and not the page's 14dp.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(t("الدواء", "THE MEDICINE"))
        MedicineCard(arabic, picked, onChangeDrug)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(t("المريض", "THE PATIENT"))
        Row(
            Modifier.fillMaxWidth().then(if (bigFont) Modifier else Modifier.height(IntrinsicSize.Max)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f)) {
                FieldCard(
                    label = t("السن", "Age"), value = age, tag = "dose-age", warn = odd,
                    stretch = true,
                    onValue = { age = it; edited() },
                    trailing = {
                        Segmented(
                            listOf(t("سنين", "Years"), t("شهور", "Months")),
                            if (inMonths) 1 else 0, "dose-age-unit",
                        ) { i -> inMonths = i == 1; edited() }
                    },
                )
            }
            Box(Modifier.weight(1f)) {
                FieldCard(
                    label = t("الوزن", "Weight"), value = weight, tag = "dose-weight", warn = odd,
                    suffix = "kg", stretch = true,
                    onValue = { weight = it; weightEdited = true; estimate = null; edited() },
                )
            }
        }
        if (weightBad) Text(
            t("الوزن المقبول لحد 150 كجم.", "Weight must be up to 150 kg."),
            color = Concept.DangerText, style = MaterialTheme.typography.bodySmall,
        )
        // Where the number came from, whenever the app filled it rather than the user.
        estimate?.let { p ->
            Text(
                t(
                    "وزن تقديري حسب العمر — عدّله لو مختلف",
                    "Estimated from age — edit it if it differs",
                ),
                color = Concept.TextMuted, style = MaterialTheme.typography.bodySmall,
            )
        }

        // The height box appears only when a per-m² band can actually answer. It used to appear whenever
        // one was in the running, and then a per-kg sibling took the answer, so a parent typed a height
        // that changed nothing (owner, 27 Dec 2026). A probe plan at a mid height decides it.
        val heightMatters = PlanNeed.HEIGHT in needs && ageMonths != null && run {
            fun at(h: Double) = DosePlanner.plan(data.rules, PlanPatient(ageMonths, kg, heightCm = h), data.product)
                .groups.values.flatten().map { Triple(it.dose?.low, it.dose?.high, it.dose?.unit) }
            at(100.0) != at(140.0)
        }
        if (heightMatters) {
            FieldCard(
                label = t("الطول (سم)", "Height (cm)"), value = height, tag = "dose-height",
                suffix = "cm", onValue = { height = it; edited() },
            )
        }
        if (PlanNeed.CREATININE in needs) {
            RenalInputCard(
                arabic = arabic,
                creatinine = creatinine,
                female = female,
                onCreatinine = { creatinine = it; edited() },
                onSex = { female = it; edited() },
            )
        }

        // The sheet's safety gate: the mismatch is drawn where the numbers are, and the result stays shut
        // until the owner of the phone confirms the weight.
        if (odd) {
            GateBlock(
                arabic = arabic,
                ageText = t("$age", "$age"),
                unitText = if (inMonths) t("شهر", "months") else t("سنة", "years"),
                weightText = "$weight kg",
                checked = confirmed,
                onCheck = { confirmed = it },
            )
        }
    }

    val ready = ageMonths != null && !weightBad && (!child || kg != null) &&
        (creatinine.isBlank() || (number(creatinine)?.let { it in 0.1..20.0 } == true && female != null))
    val go = ready && (!odd || confirmed)
    LaunchedEffect(go) { onReady(go) }
    CtaButton(
        text = t("اعرض الجرعات", "Show doses"),
        enabled = go,
        tag = "dose-go",
    ) {
        plan = DosePlanner.plan(
            data.rules,
            PlanPatient(ageMonths!!, kg, number(height), number(creatinine), female == true),
            data.product,
        )
    }

    plan?.let { pl ->
        SimpleAnswers(arabic, child, picked.name, pl, data.product, estimate != null, picked.pdMed, onRemind)
        // Nothing was calculated: the leaflet's own directions are the only thing left to show, and
        // they are the product's own words, not a figure of ours.
        val answered = pl.groups.values.flatten().any { it.dose != null && it.timing != null }
        if (!answered) {
            // The calculator's own contract, in this file's header: it either shows a dose or refuses
            // with a stated reason. A plan that answers nothing used to fall straight through to the
            // leaflet card, and on a product with no leaflet directions that left a blank page under a
            // live button - no number, no refusal, nothing (his report on Primperan 10 mg, 1 Jan 2027).
            // So the refusal is drawn here, in his words and with the rule's own sentence where the
            // pack carries one. Nothing is invented: no dose is printed on this path at all.
            SimpleRefusal(pl, arabic)
            label?.let { SimpleLabelCard(it, arabic) }
        }
    }
}

/**
 * Why the calculator will not print a number for this patient.
 *
 * Drawn only when the plan answered nothing, so a live button can never leave the page silent. The
 * reasons are the planner's own states, in his words: a renal rule that applies but whose clearance
 * band does not cover this patient, a prohibition, or simply no rule written for the case.
 */
@Composable
private fun SimpleRefusal(pl: com.younes.pharmadex.data.DosePlan, arabic: Boolean) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val renal = pl.groups.values.flatten().any {
        it.block == com.younes.pharmadex.data.Block.RENAL_APPLIES && it.dose == null
    }
    val source = pl.alerts.firstOrNull()?.sourceText?.takeIf { it.isNotBlank() }
    val title = when {
        renal -> t("مفيش جرعة تنفع للحالة دي", "No dose fits this case")
        else -> t("مفيش قاعدة جرعة للحالة دي", "No dose rule for this case")
    }
    val body = when {
        renal -> t(
            "قاعدة الكلى بتنطبق على المريض ده، بس نطاق التصفية المكتوب مش مغطي الرقم اللي اتكتب. الجرعة مش هتتحسب بدل ما تتخمن.",
            "A kidney rule applies to this patient, but its written clearance band does not cover the value entered. The dose is not guessed in its place.",
        )
        else -> t(
            "الملف مفيهوش قاعدة مكتوبة للسن والوزن دول، والجرعة مش هتتحسب بدل ما تتخمن.",
            "The pack has no rule written for this age and weight, and the dose is not guessed in its place.",
        )
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Concept.Surface)
            .border(1.dp, Concept.Border, RoundedCornerShape(17.dp))
            .padding(14.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Concept.TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = Concept.TextMuted,
        )
        if (source != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                source,
                style = MaterialTheme.typography.labelSmall,
                color = Concept.TextMuted,
            )
        }
    }
}

@Composable
private fun CtaButton(text: String, enabled: Boolean, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().testTag(tag)
            .clip(RoundedCornerShape(15.dp))
            .background(if (enabled) Concept.ctaBrush else SolidColor(Concept.SurfaceAlt))
            .border(
                if (enabled) 0.dp else 1.dp,
                if (enabled) Color.Transparent else Concept.Border,
                RoundedCornerShape(15.dp),
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) Color.White else Concept.TextMuted,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** One field of the sheet: a white card, a small label, the value in the reader's own digits. */
@Composable
private fun FieldCard(
    label: String,
    value: String,
    tag: String,
    onValue: (String) -> Unit,
    warn: Boolean = false,
    suffix: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    stretch: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    // The box has to read as a box. At rest it used the sheet's divider colour, which on the light
    // grey page is the same tone as the card edge, so the age and weight fields looked like plain
    // text with a label over them (his note, 1 Jan 2027: «مش باين»). The resting edge is now the
    // stronger neutral - still neutral, still the same weight of line - and it takes the brand blue
    // when the field has focus, so the boundary is visible before anything is typed and changes when
    // it is being typed into. Nothing else on the card moves.
    val border = when {
        warn -> Concept.Amber
        focused -> Concept.Blue
        // The theme's own outline, not the screen's local recessed border: measured on the device the
        // local one drew at (236,236,237) against a page of (246,247,249) - one level apart, which is
        // why the box still read as plain text (1 Jan 2027 frames). BorderOutline is (203,209,220) in
        // the light theme and has its own dark counterpart, so the edge is a real edge in both themes.
        else -> com.younes.pharmadex.ui.theme.PdColor.BorderOutline
    }
    // At the largest font the years/months pill cannot sit beside the label: it squeezed the label
    // and the field and spilled its own letters down the card (26 Dec 2026 frame). Past 1.2x it
    // moves under the value, where it has the card's whole width.
    val pill = trailing
    val stackPill = pill != null && LocalDensity.current.fontScale > 1.2f
    Column(
        Modifier.fillMaxWidth().then(if (stretch) Modifier.fillMaxHeight() else Modifier)
            .clip(RoundedCornerShape(15.dp)).background(Concept.Surface)
            .border(2.dp, border, RoundedCornerShape(15.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelMedium,
                color = Concept.TextMuted,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            when {
                pill != null && !stackPill -> pill()
                suffix != null -> Box(
                    Modifier.clip(RoundedCornerShape(4.dp)).background(Concept.SurfaceAlt)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(suffix, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Concept.TextMuted)
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold, color = Concept.TextPrimary,
            ),
            cursorBrush = SolidColor(Concept.Blue),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp).testTag(tag)
                .onFocusChanged { focused = it.isFocused },
        )
        if (stackPill && pill != null) Box(Modifier.padding(top = 6.dp)) { pill() }
    }
}

/** The sheet's segmented pill: a recessed track with the chosen option raised on it. */
@Composable
private fun Segmented(options: List<String>, selected: Int, tag: String, onSelect: (Int) -> Unit) {
    // The pill shares the card's width and each option takes an equal slice, so at the largest font
    // the labels shrink to their slice instead of running past the card edge and being clipped
    // (26 Dec 2026: the max-font frame cut both words).
    Row(
        Modifier.testTag(tag).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Concept.SurfaceAlt)
            .border(1.dp, Concept.Border, RoundedCornerShape(10.dp)).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (active) Concept.Surface else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Concept.AccentText else Concept.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** State 6's input card: creatinine and sex on one row, the pair CrCl needs. */
@Composable
private fun RenalInputCard(
    arabic: Boolean,
    creatinine: String,
    female: Boolean?,
    onCreatinine: (String) -> Unit,
    onSex: (Boolean) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Concept.Surface)
            .border(1.5.dp, if (focused) Concept.Blue else Concept.AccentBorder, RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                t("الكرياتينين (mg/dL)", "Creatinine (mg/dL)"),
                style = MaterialTheme.typography.labelSmall, color = Concept.TextMuted, fontWeight = FontWeight.Bold,
            )
            BasicTextField(
                value = creatinine,
                onValueChange = onCreatinine,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold, color = Concept.TextPrimary,
                ),
                cursorBrush = SolidColor(Concept.Blue),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("dose-scr")
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                t("النوع", "Sex"),
                style = MaterialTheme.typography.labelSmall, color = Concept.TextMuted, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Segmented(
                listOf(t("ذكر", "Male"), t("أنثى", "Female")),
                if (female == true) 1 else 0,
                "dose-sex",
            ) { i -> onSex(i == 1) }
        }
    }
}

/** The sheet's warning block with the confirm that unlocks the result. */
@Composable
private fun GateBlock(
    arabic: Boolean,
    ageText: String,
    unitText: String,
    weightText: String,
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Concept.WarnBg)
            .border(1.5.dp, Concept.WarnBorder, RoundedCornerShape(16.dp)).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x2EF59E0B)),
                contentAlignment = Alignment.Center,
            ) { Text("!", color = Concept.WarnText, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.width(8.dp))
            Text(
                t("الوزن غير متناسب مع السن", "The weight does not match the age"),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold,
                color = Concept.WarnText,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            t(
                "أدخلت $weightText لعمر $ageText $unitText. راجع اختيار (شهور / سنين) أو أكد القيمة.",
                "You entered $weightText for an age of $ageText $unitText. Check the years/months choice or confirm the value.",
            ),
            style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Concept.Surface)
                .border(1.dp, Concept.WarnBorder, RoundedCornerShape(12.dp))
                .clickable { onCheck(!checked) }.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.testTag("dose-confirm"))
            Text(
                t("أؤكد إن الوزن صحيح", "I confirm the weight"),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold,
                color = Concept.TextPrimary,
            )
        }
    }
}

/** The sheet's small chips: a pill with a tinted background and its own ink. */
@Composable
private fun TinyChip(text: String, bg: Color, border: Color, ink: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp)).background(bg).border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ink)
    }
}

@Composable
private fun PillChip(text: String, bg: Color, border: Color, ink: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(bg).border(1.dp, border, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ink)
    }
}

// ------------------------------------------------------------- the answer: cards and their lines

/**
 * The answer, in the sheet's own order: the one warnings card, then a card per indication with its
 * dose, its grid and the three things that describe the dose rather than warn about it.
 *
 * Until 31 Dec 2026 the warnings were five separate panels - one coloured block per renal alert, one
 * for an unchecked renal rule, one for an estimated weight, one for the weight band, and a pair of
 * caution chips - so one dose could arrive under five coloured boxes, two of which said almost the
 * same thing about weight. They are one card now: a header that counts what is inside, then a row per
 * warning, danger first, then warning, then note. Every sentence in those rows was already on this
 * screen; nothing here calculates, and no rule moved.
 */
@Composable
private fun SimpleAnswers(
    arabic: Boolean,
    child: Boolean,
    name: String,
    plan: DosePlan,
    product: PlanProduct,
    weightEstimated: Boolean,
    pdMed: String?,
    onRemind: (SimpleDraft) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en

    val rows = mutableListOf<WarnRow>()

    // The source's own prohibitions and notes, in the order the planner ranked them.
    plan.alerts.forEach { a ->
        val tone = when (a.kind) {
            RenalAlert.CONTRAINDICATED -> ConceptBlockKind.DANGER
            RenalAlert.NOT_RECOMMENDED -> ConceptBlockKind.WARN
            RenalAlert.CHECK_TEXT -> ConceptBlockKind.INFO
        }
        val title = when (a.kind) {
            RenalAlert.CONTRAINDICATED -> t("ممنوع", "Contraindicated")
            RenalAlert.NOT_RECOMMENDED -> t("غير موصى به", "Not recommended")
            RenalAlert.CHECK_TEXT -> t("تنبيه كلوي", "Renal note")
        }
        rows += WarnRow(tone, title, a.sourceText)
    }

    // The pack flags care in kidney disease, but only a computed clearance makes that an adjustment.
    // With no creatinine entered - and no renal rule in this patient's band, which is why the form
    // never asked for one - a "Renal adjustment" chip claims a change nobody made (his frames,
    // 1 Jan 2027). So the claim is not drawn; the leaflet's own renal sentence carries the same fact
    // as guidance instead, in the row language the other guidance lines use.
    if (plan.renalCaution && plan.crcl == null) {
        val leafletRenal = loadLeafletRenal(
            androidx.compose.ui.platform.LocalContext.current, pdMed, arabic,
        )
        rows += WarnRow(
            ConceptBlockKind.WARN,
            t("قصور الكلى", "Kidney impairment"),
            leafletRenal?.takeIf { it.isNotBlank() } ?: t(
                "النشرة بتذكر تعديل في قصور الكلى، راجع المصدر.",
                "The leaflet mentions an adjustment in kidney impairment, see the source.",
            ),
        )
    }

    // A renal rule exists and could not be applied.
    if (plan.renalUnchecked) rows += WarnRow(
        ConceptBlockKind.DANGER,
        t("تعديل كلوي", "Renal adjustment"),
        t(
            "يوجد تعديل كلوي لهذا الدواء ولم يتم تطبيقه",
            "This medicine has a renal adjustment and it was not applied",
        ),
    )

    // A dose computed on a weight the app estimated must not read as if it were measured.
    if (weightEstimated) rows += WarnRow(
        ConceptBlockKind.WARN,
        t("وزن تقديري", "Estimated weight"),
        t(
            "الجرعة محسوبة على وزن تقديري حسب العمر — اكتب الوزن الفعلي لدقة أعلى",
            "This dose is based on a weight estimated from age — enter the measured weight for a better figure",
        ),
    )

    // The label divided by weight and the age sits outside that band. The sentence is the one this
    // screen already carried, with the band it named; the title only says which kind of note it is.
    if (plan.weightLed) {
        val lo = plan.weightLedMinKg
        val hi = plan.weightLedMaxKg
        val band = when {
            lo == null || hi == null -> ""
            lo <= 0.0 && hi >= 299.5 -> ""
            lo <= 0.0 -> t("أقل من ${fmt(hi)} كجم", "under ${fmt(hi)} kg")
            hi >= 299.5 -> t("${fmt(lo)} كجم فأكثر", "${fmt(lo)} kg and over")
            else -> t("${fmt(lo)} إلى ${fmt(hi)} كجم", "${fmt(lo)} to ${fmt(hi)} kg")
        }
        rows += WarnRow(
            ConceptBlockKind.INFO,
            t("فئة الوزن", "Weight band"),
            if (band.isEmpty()) t(
                "الجرعة من فئة الوزن: النشرة تقسم هذه الجرعة حسب الوزن، والسن خارج نطاق هذه الفئة.",
                "This dose is the label's weight band: it divides this dose by weight, and the age is outside that band.",
            ) else t(
                "الجرعة من فئة الوزن ($band): النشرة تقسم هذه الجرعة حسب الوزن، والسن خارج نطاق هذه الفئة.",
                "This dose is the label's weight band ($band): it divides this dose by weight, and the age is outside that band.",
            ),
        )
    }

    // The pack states these two as flags and gives no sentence to put under a title, so they stay the
    // chips they already were, in their own words, at the foot of the same card.
    val cautions = mutableListOf<Pair<String, ConceptBlockKind>>()
    if (plan.renalCaution && plan.crcl != null) {
        cautions += t("تعديل في قصور الكلى", "Renal adjustment") to ConceptBlockKind.DANGER
    }
    if (plan.hepaticCaution) {
        cautions += t("تعديل في قصور الكبد", "Hepatic adjustment") to ConceptBlockKind.WARN
    }

    if (rows.isNotEmpty() || cautions.isNotEmpty()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(t("التحذيرات", "WARNINGS"))
            WarningsCard(arabic, rows.sortedBy { it.tone.ordinal }, cautions)
        }
    }

    // Nothing was answered for this patient: the warnings still stand, and this says why no dose
    // follows them.
    if (plan.groups.isEmpty()) {
        Text(t("لا توجد قاعدة موثقة لهذا السن والوزن.", "No documented rule for this age and weight."))
        return
    }

    // What describes the dose instead of warning about it: the CrCl it was read against, the promise
    // that the lines are alternatives, and the ingredient a mass was converted onto. They belong to
    // the dose, so they sit in the first dose card and are not repeated on its siblings.
    val lines = plan.groups.values.sumOf { it.size }
    val conversion = product.component

    plan.groups.entries.forEachIndexed { i, (indication, groupLines) ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (i == 0) SectionLabel(t("الجرعة", "THE DOSE"))
            DoseCard(
                arabic = arabic,
                child = child,
                indication = indication,
                lines = groupLines,
                product = product,
                name = name,
                weightEstimated = weightEstimated,
                pdMed = pdMed,
                onRemind = onRemind,
                crcl = if (i == 0) plan.crcl else null,
                showAlternatives = i == 0 && lines > 1,
                conversion = if (i == 0) conversion else null,
            )
        }
    }
}

@Composable
private fun ChipBlock(text: String, bg: Color, border: Color, ink: Color) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp)).padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ink)
    }
}

@Composable
private fun CrClBadge(arabic: Boolean, crcl: Double) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val v = crcl.roundToInt()
    val label: String
    val bg: Color
    val border: Color
    val ink: Color
    if (v >= 90) {
        label = t("طبيعي", "Normal"); bg = Concept.SuccessBg; border = Concept.SuccessBorder; ink = Concept.SuccessText
    } else if (v >= 60) {
        label = t("انخفاض خفيف", "Mildly reduced"); bg = Concept.InfoBg; border = Concept.InfoBorder; ink = Concept.InfoText
    } else if (v >= 30) {
        label = t("قصور متوسط", "Moderate impairment"); bg = Concept.WarnBg; border = Concept.WarnBorder; ink = Concept.WarnText
    } else {
        label = t("قصور شديد", "Severe impairment"); bg = Concept.DangerBg; border = Concept.DangerBorder; ink = Concept.DangerText
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            t("وظائف الكلى: $label", "Kidney function: $label"),
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = ink,
        )
        Box(
            Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0x66FFFFFF))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                "CrCl ≈ $v mL/min",
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = ink,
            )
        }
    }
}

/** The sheet's dose card: a header bar with the indication and its chip, then the dose and its grid. */
@Composable
private fun DoseCard(
    arabic: Boolean,
    child: Boolean,
    indication: String,
    lines: List<PlanLine>,
    product: PlanProduct,
    name: String,
    weightEstimated: Boolean,
    pdMed: String?,
    onRemind: (SimpleDraft) -> Unit,
    /** The CrCl the plan was read against, when it had one: it is a property of this dose. */
    crcl: Double? = null,
    /** The card holds more than one line, so the alternatives promise is due once, under them. */
    showAlternatives: Boolean = false,
    /** The ingredient a mass dose was converted onto, when the product names one. */
    conversion: String? = null,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val first = lines.first()
    val edge = when {
        lines.any { it.block != null || it.contraindication != null } -> Concept.Danger
        first.population == "child" || first.population == "infant" || first.population == "neonate" -> Concept.Cyan
        else -> Concept.Blue
    }
    // Arabic first with the English in brackets, the same shape as the 1-year card (owner, 27 Dec 2026).
    val title = if (arabic) {
        val en = first.indicationEn.trim()
        if (en.isNotEmpty() && en != indication) "$indication ($en)" else indication
    } else first.indicationEn.ifBlank { indication }
    val chip = when {
        first.severity != "standard" -> Triple(
            severityLabel(first.severity, arabic),
            Concept.DangerBg, Concept.DangerBorder to Concept.DangerText,
        )
        else -> Triple(
            if (child) t("أطفال", "Children") else t("بالغين", "Adults"),
            Concept.AccentSoft, Concept.AccentBorder to Concept.AccentText,
        )
    }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(18.dp))
            .background(Concept.Surface)
            .border(1.dp, Concept.Border, RoundedCornerShape(18.dp)),
    ) {
        // The sheet's coloured edge sits on the leading side, so it flips with the language.
        Box(Modifier.width(4.dp).fillMaxHeight().background(edge))
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth().background(Concept.SurfaceAlt)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold,
                    color = Concept.TextPrimary, modifier = Modifier.weight(1f),
                )
                chip?.let { (text, bg, rest) ->
                    Spacer(Modifier.width(6.dp))
                    TinyChip(text, bg, rest.first, rest.second)
                }
            }
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                lines.forEachIndexed { i, l ->
                    if (i > 0) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = Concept.Border)
                        Spacer(Modifier.height(10.dp))
                    }
                    SimpleLine(arabic, name, l, product, weightEstimated, lines.size > 1, pdMed, onRemind)
                }
                if (crcl != null || showAlternatives || conversion != null) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Concept.Border)
                    Spacer(Modifier.height(10.dp))
                    crcl?.let {
                        CrClBadge(arabic, it)
                        Spacer(Modifier.height(6.dp))
                    }
                    if (showAlternatives) Row(Modifier.fillMaxWidth()) {
                        PillChip(
                            t("السطور بدائل، لا تُجمع", "The lines are alternatives; do not add them up"),
                            Concept.Surface, Concept.Border, Concept.TextSecondary,
                        )
                    }
                    conversion?.let {
                        if (showAlternatives) Spacer(Modifier.height(6.dp))
                        Text(
                            t("التحويل على: $it", "Converted on: $it"),
                            style = MaterialTheme.typography.bodySmall, color = Concept.InfoStrong,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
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
    weightEstimated: Boolean,
    /** The card holds more than one line, so each line's tier has to be named under the header. */
    showSeverityLabel: Boolean,
    pdMed: String?,
    onRemind: (SimpleDraft) -> Unit,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    var open by remember(l) { mutableStateOf(false) }
    val d = l.dose
    val timing = l.timing

    // Tiers that printed the same line are merged into this card; each keeps its own label, so a
    // severe tier still reads "severe: same dose" instead of disappearing (owner, 26 Dec 2026).
    // The header chip already names the tier on a single-line card; naming it again under the header
    // was the same word twice (owner, 27 Dec 2026).
    if (showSeverityLabel && l.severity != "standard") Text(
        severityLabel(l.severity, arabic), style = MaterialTheme.typography.labelMedium, color = Concept.TextMuted,
        fontWeight = FontWeight.Bold,
    )
    l.alsoAppliesTo.forEach { tier ->
        Text(
            t("${severityLabel(tier, arabic)}: نفس الجرعة", "${severityLabel(tier, arabic)}: same dose"),
            style = MaterialTheme.typography.labelMedium, color = Concept.TextMuted,
            fontWeight = FontWeight.Bold,
        )
    }

    if (d == null || timing == null) {
        Text(blockText(l.block ?: Block.TEXT_ONLY, arabic), color = MaterialTheme.colorScheme.error)
        // The row's own rewritten text, in the card's language. It used to print the single source
        // column, which is the pack's English sentence, so an Arabic card carried an English line
        // (his frame, 1 Jan 2027). The source sentence is printed only when neither language has one.
        val own = (if (arabic) l.rewrittenAr else l.rewrittenEn).trim()
            .ifEmpty { (if (arabic) l.rewrittenEn else l.rewrittenAr).trim() }
        Text(
            own.ifEmpty { l.sourceText },
            style = MaterialTheme.typography.bodySmall,
            color = Concept.TextSecondary,
        )
        return
    }

    // The sheet's headline: the dose for one unit, its number large and its unit on a chip.
    val (amount, unit) = doseParts(d, product, arabic)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Text(
            if (d.highProduct is DoseConversion.Result.StrengthDoesNotFit) {
                t("الجرعة المحسوبة", "Calculated dose")
            } else {
                t("الجرعة للواحدة", "Dose per unit")
            },
            style = MaterialTheme.typography.labelMedium, color = Concept.TextMuted, fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                amount,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                color = Concept.TextPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(Concept.AccentSoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(unit, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Concept.AccentText)
            }
        }
    }

    // The giveable amount never stands alone: it names the strength it was worked out from.
    if (d.highProduct is DoseConversion.Result.Amount) {
        val from = d.giveable?.label?.takeIf { it.isNotBlank() } ?: product.strengthLabel
        from?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                t("من: ", "From: ") + it,
                style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary,
            )
        }
        d.giveable?.let {
            Spacer(Modifier.height(2.dp))
            Text(
                t(
                    "من منتج تاني بنفس المادة، مش من المنتج اللي اخترته.",
                    "From another product of the same substance, not the one you picked.",
                ),
                style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary,
            )
        }
    }

    // The three-up grid: only the cells the rule actually answers, never an empty one.
    val cells = mutableListOf<Pair<String, String>>()
    timingText(timing, arabic).takeIf { it.isNotBlank() }?.let { cells += t("التكرار", "Frequency") to it }
    // A ceiling belongs on the card only when this band's own sentence states one; otherwise it is
    // another band's number, which is how an adult 3200 mg/day landed on a 14 kg child (owner, 27 Dec 2026).
    // The sentence says how long the course runs ("for 5 days"); the card showed the dose and the
    // frequency and dropped the part that tells a parent when to stop (owner, 27 Dec 2026).
    durationText(l.sourceText, arabic)?.let { cells += t("المدة", "Duration") to it }
    val sourceStatesMax = l.sourceText.contains("max", ignoreCase = true)
    if (sourceStatesMax) {
        l.maxDaily?.let { cells += t("أقصى يومي", "Daily maximum") to (fmt(it) + " " + d.unit) }
    }
    l.maxTimesByCap?.let { cells += t("الحد الأقصى", "Maximum") to t("$it مرات / يوم", "$it times / day") }
    if (cells.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.forEach { (label, value) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Concept.SurfaceAlt)
                        .border(1.dp, Concept.Border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        label, style = MaterialTheme.typography.labelSmall,
                        color = Concept.TextMuted, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                    Text(
                        value, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold, color = Concept.TextPrimary,
                        maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }

    // A liquid whose label states no concentration can only be given in milligrams, and the card says
    // so in one line rather than leaving a silent gap where the millilitres would be (owner, 27 Dec 2026).
    if (!product.isSolid && product.mgPerMl == null &&
        d.highProduct is DoseConversion.Result.MilligramsOnly && d.unit.lowercase().startsWith("mg")
    ) {
        Spacer(Modifier.height(4.dp))
        Text(
            t(
                "ملصق المنتج مش بيقول تركيز المحلول، فالجرعة بالملليجرام بس.",
                "The label states no concentration, so this dose is in milligrams only.",
            ),
            style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary,
        )
    }

    // The source's own prohibition, in the source's words, under a dose that stays visible.
    l.contraindication?.let {
        Spacer(Modifier.height(6.dp))
        Text(
            (if (arabic) "ممنوع: " else "Contraindicated: ") + it,
            color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (d.highProduct is DoseConversion.Result.StrengthDoesNotFit) Text(
        t(
            "مفيش شكل من المنتج ده يوصّل الجرعة دي. استخدم معلق بتركيز يسمح بالقياس.",
            "No form of this product delivers this dose. Use a suspension whose concentration can be measured.",
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold,
    )
    if (l.capped) Text(
        t("اتطبق الحد الأقصى.", "The maximum was applied."),
        style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary,
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { open = !open }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
            Text(t("نص المصدر", "Source"), style = MaterialTheme.typography.labelLarge, color = Concept.AccentText)
        }
        Spacer(Modifier.weight(1f))
        // A reminder only for one unambiguous amount at one unambiguous frequency.
        val times = timing.timesMin?.takeIf {
            it == timing.timesMax && it == it.toLong().toDouble() && it in 1.0..6.0 &&
                !timing.asNeeded && !timing.once && l.maxTimesByCap == null
        }
        val asAmount = d.highProduct as? DoseConversion.Result.Amount
        val sameAmount = d.low == d.high
        if (times != null && sameAmount) {
            OutlinedButton(onClick = {
                val (value, unitName, form) = when {
                    asAmount?.count != null -> Triple("${asAmount.count}", t("قرص", "tablet"), DosageForm.TABLET)
                    asAmount?.ml != null -> Triple(fmt(asAmount.ml), t("مل", "ml"), DosageForm.SYRUP)
                    else -> Triple(fmt(d.high), d.unit, DosageForm.OTHER)
                }
                onRemind(SimpleDraft(name, value, unitName, form, times.toInt(), weightEstimated))
            }) { Text(t("ذكّرني", "Remind me")) }
        }
    }
    if (open) {
        Text(l.sourceText, style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary)
        // The leaflet's own renal paragraph, one tap away under the source, so a caution that is not a
        // dose adjustment never sits on the card itself (owner, 27 Dec 2026).
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val leafletRenal = remember(l.ruleId, arabic) { loadLeafletRenal(ctx, pdMed, arabic) }
        leafletRenal?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary)
        }
    }
}

private fun fmt(v: Double): String {
    // One rule for every number on the card: a whole unit, or one decimal once it is a unit or more,
    // and two only below one, where a tenth would erase the dose (owner, 27 Dec 2026).
    val scale = if (v != 0.0 && abs(v) < 1.0) 100.0 else 10.0
    val r = (v * scale).roundToInt() / scale
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

private fun span(a: String, b: String) = if (a == b) a else "$a - $b"

/** One spelling per unit on the card: the pack writes both "ml" and "mL". */
private fun unitLabel(unit: String, arabic: Boolean): String = when (unit.trim().lowercase()) {
    "ml" -> if (arabic) "مل" else "ml"
    "mg" -> if (arabic) "مجم" else "mg"
    "mcg", "µg" -> if (arabic) "ميكروجرام" else "mcg"
    "g" -> if (arabic) "جم" else "g"
    else -> unit
}

/** The number on the card and its own unit, kept apart so the unit can sit on a chip. */
private fun doseParts(d: Dose, product: PlanProduct, arabic: Boolean): Pair<String, String> {
    val lo = d.lowProduct as? DoseConversion.Result.Amount
    val hi = d.highProduct as? DoseConversion.Result.Amount
    return when {
        lo?.count != null && hi?.count != null ->
            span("${lo.count}", "${hi.count}") to (if (arabic) "قرص/كبسولة" else "tablet/capsule")
        lo?.ml != null && hi?.ml != null -> span(fmt(lo.ml), fmt(hi.ml)) to (if (arabic) "مل" else "ml")
        else -> span(fmt(d.low), fmt(d.high)) to unitLabel(d.unit, arabic)
    }
}

private fun durationText(source: String, arabic: Boolean): String? {
    val m = Regex(
        "(?i)\\bfor\\s+(\\d+)(?:\\s*(?:to|-)\\s*(\\d+))?\\s*(day|days|week|weeks)\\b",
    ).find(source) ?: return null
    val a = m.groupValues[1]
    val b = m.groupValues[2]
    val unit = m.groupValues[3].lowercase()
    val span = if (b.isNotBlank()) "$a-$b" else a
    return if (arabic) {
        if (unit.startsWith("week")) "$span أسبوع" else "$span يوم"
    } else {
        "$span $unit"
    }
}

private fun severityLabel(severity: String, arabic: Boolean): String = when (severity) {
    "mild_moderate" -> if (arabic) "خفيف إلى متوسط" else "Mild to moderate"
    "mild" -> if (arabic) "خفيف" else "Mild"
    "moderate" -> if (arabic) "متوسط" else "Moderate"
    "severe" -> if (arabic) "شديد" else "Severe"
    else -> severity
}

private fun timingText(t: Timing, arabic: Boolean): String {
    val hoursText = t.hoursMin?.let { lo ->
        val hours = span(fmt(lo), fmt(t.hoursMax ?: lo))
        if (arabic) "كل $hours ساعة" else "every $hours h"
    }
    val timesText = t.timesMin?.let { lo ->
        val times = span(fmt(lo), fmt(t.timesMax ?: lo))
        if (arabic) "$times مرة يومياً" else "$times times a day"
    }
    // Both when the source states both: "every 4 h" alone reads as six doses a day, while the
    // label says five times daily at about four-hourly intervals, omitting the night dose
    // (Zovirax leaflet, acyclovir band, 27 Dec 2026).
    val every = if (hoursText != null && timesText != null) {
        timesText + " (" + hoursText + ")"
    } else hoursText ?: timesText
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

/**
 * A warning row's severity. The name is the sheet's three tints, kept from the blocks it replaces so
 * the card draws the same three inks the screen already used.
 */
private enum class ConceptBlockKind { DANGER, WARN, INFO }

/** One row inside the warnings card: its severity, its title, and the sheet's own sentence. */
private class WarnRow(val tone: ConceptBlockKind, val title: String, val body: String)

/** The section label the sheet puts above each of its four blocks. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = Concept.TextMuted,
        fontWeight = FontWeight.ExtraBold,
    )
}

/**
 * The medicine this page is about: its mark, its name, the pack's own line under it, and one way back
 * to the picker. The mark is the trade name's own first letter, the rule the company rows already
 * use; a name we do not hold draws no mark rather than a made-up one, and the line under the name
 * carries only the fields the pack actually returned.
 */
@Composable
private fun MedicineCard(arabic: Boolean, picked: SimplePicked, onChange: () -> Unit) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    val name = picked.name.ifBlank { t("دواء محدد", "Selected medicine") }
    val meta = listOf(picked.form, picked.strength, picked.company)
        .map { it.replace(Regex("\\s+"), " ").trim() }
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Concept.Surface)
            .border(1.dp, Concept.Border, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // His note, 1 Jan 2027: the product's own pack image takes this tile's place, in the same box
        // and the same radius, fitted inside it so nothing is stretched. A row the image pack has no
        // photo for keeps the letter tile exactly as it was - the fallback is the mark we already had,
        // not a placeholder and not an empty box.
        val imgCtx = LocalContext.current
        val shot by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, picked.pdMed) {
            value = picked.pdMed?.takeIf { it.isNotBlank() }?.let { id ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        com.younes.pharmadex.data.ProductImageStore.forProduct(imgCtx.applicationContext, id)
                    }.getOrNull()
                }
            }
        }
        // The mark is the trade name's own first letter. A name we do not hold draws no mark at all
        // rather than the first letter of a fallback label.
        val letter = picked.name.trim().take(1)
        val packShot = shot
        if (packShot != null) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Concept.SurfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    bitmap = packShot.asImageBitmap(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(3.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
        } else if (letter.isNotEmpty()) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Concept.AccentSoft)
                    .border(1.dp, Concept.AccentBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    letter,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Concept.AccentText,
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Concept.TextPrimary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = Concept.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(Concept.SurfaceAlt)
                .border(1.dp, Concept.Border, RoundedCornerShape(50))
                .clickable { onChange() }
                .padding(horizontal = 11.dp, vertical = 5.dp)
                .testTag("dose-change-drug"),
        ) {
            Text(
                t("تغيير", "Change"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Concept.AccentText,
            )
        }
    }
}

/**
 * The one warnings card. A header names it and counts what is inside; then a row per warning, the
 * heaviest first, each separated by a hairline. Severity lives in the row - its tile's tint and its
 * title's ink - so the card reads as one thing that happens to hold three warnings instead of five
 * coloured boxes stacked on each other.
 */
@Composable
private fun WarningsCard(
    arabic: Boolean,
    rows: List<WarnRow>,
    cautions: List<Pair<String, ConceptBlockKind>>,
) {
    fun t(ar: String, en: String) = if (arabic) ar else en
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Concept.Surface)
            .border(1.dp, Concept.Border, RoundedCornerShape(18.dp))
            .testTag("dose-warnings"),
    ) {
        Row(
            Modifier.fillMaxWidth().background(Concept.SurfaceAlt)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PdIcon(PdIcons.WarningTriangle, null, Concept.WarnText, size = 17.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                t("تنبيهات الجرعة", "Dose warnings"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Concept.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (rows.isNotEmpty()) Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(Concept.Surface)
                    .border(1.dp, Concept.Border, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${rows.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Concept.TextSecondary,
                )
            }
        }
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = Concept.Border, thickness = 1.dp)
            WarnRowView(row)
        }
        if (cautions.isNotEmpty()) {
            HorizontalDivider(color = Concept.Border, thickness = 1.dp)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                cautions.forEach { (text, tone) ->
                    val (bg, bd, ink) = when (tone) {
                        ConceptBlockKind.DANGER ->
                            Triple(Concept.DangerBg, Concept.DangerBorder, Concept.DangerText)
                        ConceptBlockKind.WARN ->
                            Triple(Concept.WarnBg, Concept.WarnBorder, Concept.WarnText)
                        ConceptBlockKind.INFO ->
                            Triple(Concept.InfoBg, Concept.InfoBorder, Concept.InfoStrong)
                    }
                    Box(Modifier.weight(1f)) { ChipBlock(text, bg, bd, ink) }
                }
            }
        }
    }
}

/** One warning: a tinted tile that carries the severity, the title in its ink, the sentence under it. */
@Composable
private fun WarnRowView(r: WarnRow) {
    val bg: Color
    val bd: Color
    val ink: Color
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    when (r.tone) {
        ConceptBlockKind.DANGER -> {
            bg = Concept.DangerBg; bd = Concept.DangerBorder; ink = Concept.DangerText
            icon = PdIcons.WarningTriangle
        }
        ConceptBlockKind.WARN -> {
            bg = Concept.WarnBg; bd = Concept.WarnBorder; ink = Concept.WarnText
            icon = PdIcons.AlertCircle
        }
        ConceptBlockKind.INFO -> {
            bg = Concept.InfoBg; bd = Concept.InfoBorder; ink = Concept.InfoStrong
            icon = PdIcons.Info
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(bg)
                .border(1.dp, bd, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { PdIcon(icon, null, ink, size = 16.dp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                r.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
            )
            if (r.body.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(r.body, style = MaterialTheme.typography.bodySmall, color = Concept.TextSecondary)
            }
        }
    }
}

private fun number(text: String): Double? =
    normalizeDigits(text.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()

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
/** The renal paragraph of this product's leaflet, if it has one, in the UI language. */
private fun loadLeafletRenal(ctx: android.content.Context, pdMed: String?, arabic: Boolean): String? {
    val id = pdMed?.trim().orEmpty()
    if (id.isEmpty()) return null
    val sections = LocalLeaflet.load(ctx, id, if (arabic) "ar" else "en").orEmpty()
    val text = sections.filter { sec ->
        sec.code.contains("renal", true) || sec.blocks.any { b ->
            val t = b.text.lowercase()
            t.contains("renal") || t.contains("kidney") || t.contains("creatinine") || b.text.contains("الكلى")
        }
    }.joinToString("\n\n") { sec -> sec.blocks.joinToString("\n") { it.text } }.trim()
    return text.takeIf { it.isNotBlank() }
}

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
    val sections = LocalLeaflet.load(ctx, id, if (arabic) "ar" else "en").orEmpty()
    val dosage = sections.firstOrNull { it.code == "dosage" }
        ?.blocks?.joinToString("\n") { it.text }?.trim()
    // The leaflet's renal paragraph belongs in the Source view even when no rule of this product
    // repeats it: the card stays clean and the information is one tap away (owner, 27 Dec 2026).
    val renal = sections.filter { it.code != "dosage" }.filter { sec ->
        sec.code.contains("renal", true) || sec.blocks.any { b ->
            val t = b.text.lowercase()
            t.contains("renal") || t.contains("kidney") || t.contains("creatinine") || b.text.contains("الكلى")
        }
    }.joinToString("\n\n") { sec -> sec.blocks.joinToString("\n") { it.text } }.trim()
    val body = listOfNotNull(dosage?.takeIf { it.isNotBlank() }, renal.takeIf { it.isNotBlank() })
        .joinToString("\n\n").trim()
    if (body.isBlank()) return null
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
