package com.younes.ypharma.ui.screens2


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
internal object DoseLastUsed {
    /**
     * A chip carries the medicine's name in BOTH languages, because the chip outlives the language
     * the screen was opened in: a name saved while the app was in Arabic used to stay Arabic after a
     * switch to English, so an English screen showed an Arabic drug name in its own chip row.
     */
    data class Entry(
        val id: Long,
        val category: String,
        val nameEn: String? = null,
        val nameAr: String? = null,
    ) {
        /** The name in the language on screen, falling back to the other one rather than to blank. */
        fun label(arabic: Boolean): String {
            val first = (if (arabic) nameAr else nameEn)?.takeIf { it.isNotBlank() }
            return first ?: nameEn?.takeIf { it.isNotBlank() } ?: nameAr.orEmpty()
        }
    }

    private const val PREFS = "yp_dose"

    /** A stored name from before both names were kept: Arabic script means it is the Arabic one. */
    private fun legacyAs(entry: Entry, name: String): Entry {
        val arabicScript = name.any { it in '\u0600'..'\u06FF' }
        return if (arabicScript) entry.copy(nameAr = name) else entry.copy(nameEn = name)
    }

    fun read(ctx: android.content.Context): Entry? {
        val p = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val id = p.getLong("last_id", -1L)
        val cat = p.getString("last_category", "drugs")?.ifBlank { "drugs" } ?: "drugs"
        val en = p.getString("last_name_en", null)?.takeIf { it.isNotBlank() }
        val ar = p.getString("last_name_ar", null)?.takeIf { it.isNotBlank() }
        val legacy = p.getString("last_name", null)?.takeIf { it.isNotBlank() }
        if (id <= 0L) return null
        if (en == null && ar == null && legacy == null) return null
        val e = Entry(id, cat, en, ar)
        return if (en == null && ar == null) legacyAs(e, legacy!!) else e
    }

    fun save(ctx: android.content.Context, id: Long, category: String, nameEn: String?, nameAr: String?) {
        if (id <= 0L) return
        val en = nameEn?.takeIf { it.isNotBlank() }
        val ar = nameAr?.takeIf { it.isNotBlank() }
        if (en == null && ar == null) return
        val p = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        // The mockup offers the last medicines as chips, so the picks are kept as a short list,
        // newest first, deduplicated by row: same key the single last-used value already uses.
        val kept = recent(ctx).filterNot { it.id == id }
        val next = (listOf(Entry(id, category.ifBlank { "drugs" }, en, ar)) + kept).take(3)
        p.edit()
            .putLong("last_id", id)
            .putString("last_category", category.ifBlank { "drugs" })
            .putString("last_name_en", en)
            .putString("last_name_ar", ar)
            .remove("last_name")
            .putString(
                "recent",
                next.joinToString("\u0001") {
                    it.id.toString() + "\u0002" + it.category + "\u0002" + it.nameEn.orEmpty() + "\u0002" + it.nameAr.orEmpty()
                },
            )
            .apply()
    }

    fun recent(ctx: android.content.Context): List<Entry> {
        val raw = ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getString("recent", null)?.takeIf { it.isNotBlank() } ?: return emptyList()
        return raw.split("\u0001").mapNotNull { line ->
            val f = line.split("\u0002")
            val id = f.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val cat = f.getOrNull(1)?.ifBlank { "drugs" } ?: "drugs"
            val en = f.getOrNull(2)?.takeIf { it.isNotBlank() }
            val ar = f.getOrNull(3)?.takeIf { it.isNotBlank() }
            val entry = Entry(id, cat, en, ar)
            // Three fields is the old format: one name, in whichever language it was saved under.
            if (en == null && ar == null) legacyAs(entry, f.getOrNull(2).orEmpty()) else entry
        }.filter { it.nameEn != null || it.nameAr != null }
    }
}

/**
 * Test-only: a fixed answer for the screenshot frames, so a picture can show a real reviewed rule
 * instead of the "could not reach the server" state a harness with no network always lands in.
 * Null in the app; nothing reads it unless a test sets it.
 */
internal data class DoseFrameOverride(
    val pending: Boolean,
    val releaseUnknown: Boolean,
    val lookup: DoseLookup,
    val weightText: String? = null,
    val ageMonthsText: String? = null,
    val recent: List<Pair<Long, String>> = emptyList(),
    /** The catalog's own short dosage form for the frame product; the app reads it off the leaflet. */
    val form: String? = null,
)
internal var DosePreviewOverride: DoseFrameOverride? = null

@OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
@Composable
fun DoseScreen(
    arabic: Boolean = false,
    productId: Long? = null,
    productName: String? = null,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchIdxRow>>(emptyList()) }
    var selectedId by remember(productId) { mutableStateOf(productId) }
    var selectedCategory by remember(productId) { mutableStateOf("drugs") }
    var selectedProductId by remember(productId) { mutableStateOf<String?>(null) }
    var selectedName by remember(productId) { mutableStateOf(productName) }
    var weightText by remember { mutableStateOf(DosePreviewOverride?.weightText ?: "") }
    var ageMonthsText by remember { mutableStateOf(DosePreviewOverride?.ageMonthsText ?: "") }
    // The same age written in years; kept in step with the months field, never a second truth.
    var ageYearsText by remember {
        mutableStateOf(DosePreviewOverride?.ageMonthsText?.toDoubleOrNull()?.let { fmt(it / 12.0) } ?: "")
    }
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
        val frame = DosePreviewOverride
        if (frame != null) {
            releaseUnknown = frame.releaseUnknown
            reviewPending = frame.pending
            return@LaunchedEffect
        }
        // The gate is a latch, not a flag (owner, 13 Dec 2026): a server "locked" sticks on this phone
        // with no network, and an "approved" is a week's lease that has to be re-confirmed. So the
        // server's answer is recorded when it arrives, and the decision is then made by the latch —
        // which is also what answers when the read fails, instead of opening on a failed read.
        // The release switch travels in the signed catalogue file now, so the dose path makes no
        // host call at all. "open" is the state the calculator has always run in, recorded in the
        // data by the owner's decision on 15 Dec 2026 with that provenance in the row itself; any
        // other value closes the calculator, and a phone with no row says so instead of guessing.
                val status = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.ypharma.data.LocalDose.status(ctx)
        }
        // A pack on the device that passed its own SHA-256 at download is a release the calculator
        // can run on. The row in the pack can still close it ("pending review"), but its absence is
        // not a failed check: the doses pack has never carried a dose_calc_status row, so reading a
        // missing row as "could not check the release state" locked the whole calculator on a phone
        // holding a good pack (his screenshot, 1292). Fail closed only when there is no doses pack
        // at all, which is the only case where there is nothing to calculate from.
        val dosesOnDevice = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.ypharma.data.DeviceDb.hasDatabase(ctx, com.younes.ypharma.data.DeviceDb.Part.Doses)
        }
        releaseUnknown = status == null && !dosesOnDevice
        reviewPending = status != null && status != "open"
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); return@LaunchedEffect }
        delay(300)
        // The same search the catalogue screens use. CloudCatalogRepository.search selects
        // s_en, s_ar, subtitle and price from packages, and the catalogue view no longer has those
        // columns: the request came back 400, the repository turned it into Resource.Error, and the
        // screen drew "no results" for every query, Augmentin included (reported 11 Dec 2026 from
        // the shipped 1.0.256). YpCatalog.search is the path the search screen and home already use.
        results = when (val r = loadCatalogResults(q, null, localContext = ctx)) {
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
        val frame = DosePreviewOverride
        if (frame != null) { lookup = frame.lookup; return@LaunchedEffect }
        if (id != null) {
            lookup = ClinicalReference.doseRulesForProduct(id, ctx)
            val detail = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val localPid = com.younes.ypharma.data.LocalDetail.productIdForLegacyRow(ctx, id)
                localPid?.let {
                    com.younes.ypharma.data.LocalDetail.detail(ctx, it, cat, id, if (arabic) "ar" else "en")
                }
            }
            leaflet = detail
            val resolvedName = if (arabic) (detail?.tradeNameAr ?: detail?.tradeNameEn) else detail?.tradeNameEn
            if (!resolvedName.isNullOrBlank()) selectedName = resolvedName
            selectedName?.takeIf { it.isNotBlank() }?.let { n ->
                val pkg = detail
                DoseLastUsed.save(ctx, id, cat, pkg?.tradeNameEn ?: n, pkg?.tradeNameAr)
                lastUsed = DoseLastUsed.Entry(id, cat, pkg?.tradeNameEn ?: n, pkg?.tradeNameAr)
            }
        } else if (pid != null) {
            val (localRowNo, detail) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val rn = com.younes.ypharma.data.LocalDetail.legacyRowFor(ctx, pid)
                val d = com.younes.ypharma.data.LocalDetail.detail(
                    ctx = ctx,
                    productId = pid,
                    category = cat,
                    rowNo = rn ?: 0L,
                    lang = if (arabic) "ar" else "en",
                )
                rn to d
            }
            leaflet = detail
            val shown = if (arabic) (detail?.tradeNameAr ?: detail?.tradeNameEn) else (detail?.tradeNameEn ?: detail?.tradeNameAr)
            if (!shown.isNullOrBlank()) selectedName = shown
            val saveRowNo = localRowNo?.takeIf { it > 0L } ?: detail?.rowNo?.takeIf { it > 0L }
            if (saveRowNo != null) {
                val enName = detail?.tradeNameEn?.takeIf { it.isNotBlank() } ?: selectedName.orEmpty()
                if (enName.isNotBlank()) {
                    DoseLastUsed.save(ctx, saveRowNo, cat, enName, detail?.tradeNameAr)
                    lastUsed = DoseLastUsed.Entry(saveRowNo, cat, enName, detail?.tradeNameAr)
                }
            }
            lookup = ClinicalReference.doseRulesForProductId(pid, ctx)
        }
    }

    // B-02: an Arabic keyboard types Arabic-Indic digits, and "\u0667\u0660".toDoubleOrNull() is null
    // with no error, so the dose silently never calculated. Normalise the digits, keep the comma rule.
    // Typed weight goes through the same 5..45 gate the slider has by construction; the slider's own
    // value is used when nothing is typed, so the two inputs can never mean different things.
    val rulePool = (lookup as? DoseLookup.Rules)?.rules.orEmpty()
    val maxAllowedWeightKg = if (rulePool.any { (it.weightMinKg ?: 0.0) >= 45.0 || !it.isChildPopulation }) 150.0 else 45.0
    val weight = if (weightText.isBlank()) null else parseWeightKg(weightText, maxKg = maxAllowedWeightKg)
    val weightOutOfRange = weightText.isNotBlank() && weight == null &&
        normalizeDigits(weightText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull() != null
    val ageMonths = normalizeDigits(ageMonthsText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
    val needsConfirm = weight != null && ClinicalReference.weightNeedsConfirmation(ageMonths, weight)
    // A weight band needs the weight box as much as a per-kg dose does (rule 350 is a fixed 1 g for
    // over 50 kg), and a child-only rule needs the age box even when it carries no age band.
    val showWeight = rulePool.isEmpty() || rulePool.any { it.needsWeight || it.hasWeightBand }
    val showAge = rulePool.isEmpty() ||
        rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null || it.isChildPopulation }
    val hasLiverRiskVariant = rulePool.any { it.indicationKey.endsWith("_liver_risk") }
    LaunchedEffect(showWeight, showAge) {
        if (!showWeight) { weightText = ""; weightConfirmed = false }
        if (!showAge) { ageMonthsText = ""; ageYearsText = "" }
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
        is DoseLookup.NotInstalled -> false
    }

    val tokens = ddTokens()
    // The four-theme layer: the header and the page background follow the appearance the person
    // picked (LIGHT / DARK / GLASS_DARK / GLASS_LIGHT), from FourTheme's own tokens.
    val four = com.younes.ypharma.ui.theme.rememberFourThemeTokens()
    val doseStep = when {
        selectedName == null -> 1
        (showWeight && weight == null) || (showAge && ageMonths == null) -> 2
        lookup is DoseLookup.Rules && (lookup as DoseLookup.Rules).rules.isNotEmpty() -> 4
        else -> 3
    }
    // Stage 2: the methods this product's own rules actually offer, derived from the rules rather
    // than a fixed list. A product with no per-kg rule never shows a weight chip.
    val methodLabels = buildList {
        if (rulePool.any { it.mgPerKgLow != null || it.mgPerKgHigh != null }) add(if (arabic) "بالوزن" else "By weight")
        if (rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null }) add(if (arabic) "بالسن" else "By age")
        if (rulePool.any { it.fixedMgLow != null || it.fixedMgHigh != null }) add(if (arabic) "جرعة ثابتة" else "Fixed dose")
        if (rulePool.any { it.indicationKey.contains("renal") }) add(if (arabic) "كلوي" else "Renal")
        if (rulePool.any { it.indicationKey.contains("liver") || it.indicationKey.contains("hepatic") }) add(if (arabic) "كبدي" else "Hepatic")
    }
    val brand = tokens.brand
    val emerald = tokens.emerald
    val amber = tokens.accentLookalike

    DdScreenFrame(
        tokens = tokens,
        background = four.canvas,
        header = {
            DoseHeaderFour(
                tokens = four,
                ar = arabic,
                title = if (doseStep == 1) {
                    if (arabic) "اختيار الدواء" else "Choose a medicine"
                } else {
                    if (arabic) "حاسبة الجرعة" else "Dose calculator"
                },
                subtitle = if (arabic) "جرعات موثقة من نشرة كل دواء، بالمصدر"
                else "Label-sourced dosing, with the source on every rule",
                step = doseStep,
                methods = methodLabels,
                onBack = onBack,
            )
        },
        bottomBar = { YpBottomNav(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        if (reviewPending) {
            val missingChanging = releaseUnknown && com.younes.ypharma.data.DeviceDb.dosesDb(ctx) == null
            DdNoticeCard(
                icon = YpIcons.Info,
                tint = amber,
                title = when {
                    missingChanging -> if (arabic) "قاعدة الجرعات غير محمّلة" else "Dosing database not downloaded"
                    releaseUnknown -> if (arabic) "تعذّر التحقق من حالة الإصدار" else "Release state unavailable"
                    else -> if (arabic) "قواعد الجرعات تحت المراجعة" else "Dosing rules pending clinical review"
                },
                body = when {
                    missingChanging -> if (arabic) "قم بتحميل حزمة الجرعات الدوائية من صفحة التحديثات لتشغيل الحاسبة بدون إنترنت."
                        else "Download the dosing database from Updates to use the calculator offline."
                    releaseUnknown -> if (arabic) "لم يستطع التطبيق التحقق من حالة الإصدار الآن، فلا تُحسب أي جرعة. تحقّق من قاعدة البيانات ثم افتح هذه الشاشة مرة أخرى."
                        else "The app could not check the release state just now, so no dose is calculated. Check the database and open this screen again."
                    else -> if (arabic) "الحاسبة غير مفعّلة. لا تُحسب أي جرعة حتى تُعتمد القواعد المراجعة ويُفتح مفتاح الإصدار."
                        else "The calculator is not released. No dose is calculated until the reviewed rules are approved and the release switch is on."
                },
                tokens = tokens,
            )
            if (missingChanging) {
                DdPrimaryButton(
                    label = if (arabic) "فتح صفحة تحميل قواعد البيانات" else "Open database downloads",
                    tokens = tokens,
                    onClick = onOpenUpdates,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (selectedKey == null) {
            DdCard(
                tokens = tokens,
                radius = 24.dp,
            ) {
                DdCardTitle(if (arabic) "ابحث عن الدواء" else "Search for a medicine", tokens)
                Spacer(Modifier.height(10.dp))
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "اسم الدواء" else "Medicine name",
                    tokens = tokens,
                    accent = emerald,
                )
                if (query.trim().isEmpty()) {
                    // The mockup puts the recently used medicines in a chip row, the current one filled.
                    val chips = DosePreviewOverride?.recent?.map {
                        DoseLastUsed.Entry(it.first, "drugs", nameEn = it.second, nameAr = it.second)
                    } ?: DoseLastUsed.recent(ctx)
                    if (chips.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            chips.take(3).forEach { chip ->
                                val active = chip.id == selectedId
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) emerald else tokens.recessed)
                                        .border(1.dp, if (active) emerald else tokens.recessedBorder, RoundedCornerShape(50))
                                        .clickable {
                                            selectedCategory = chip.category
                                            selectedProductId = null
                                            selectedId = chip.id
                                            selectedName = chip.label(arabic)
                                        }
                                        .padding(horizontal = 13.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        chip.label(arabic),
                                        style = ddSt(
                                            11.5f,
                                            FontWeight.Bold,
                                            if (active) Color.White else tokens.textPrimary,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        if (arabic) "اكتب حرفين على الأقل. تُحسب الجرعة للدواء الذي له قاعدة مراجعة، ولغيره تقول البطاقة ذلك صريحًا."
                        else "Type at least two letters. A dose is calculated only for a medicine with a reviewed rule; for anything else the card says so plainly.",
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary, lh = 17f),
                    )
                }
                // One line per medicine, not one per catalogue row. The list can hold two products
                // that agree on name, strength and form and differ only in company or pack, and two
                // lines that look the same are a bug he hit on 16 Dec ("ليه نفس التركيز مكرر مرتين").
                // So the company and the pack join the line, and rows identical in all five collapse
                // into one. The first of them keeps its product id, so the tap still opens a real row.
                val shownRows = shownSuggestions(ctx, results, arabic)
                val perDisplay = displayCounts(shownRows)
                shownRows.forEach { shown ->
                    val row = shown.row
                    val sugStrength = shown.strength
                    val sugForm = shown.form
                    Spacer(Modifier.height(8.dp))
                    DdDivider(tokens)
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val pid = row.productId?.takeIf { it.isNotBlank() }
                                val rn = row.rowNo.takeIf { it > 0L }
                                    ?: pid?.let { com.younes.ypharma.data.LocalDetail.legacyRowFor(ctx, it) }
                                if (pid != null || rn != null) {
                                    selectedCategory = row.category.ifBlank { "drugs" }
                                    // Product id first, so the row that was tapped is the row that opens.
                                    selectedProductId = pid
                                    selectedId = if (pid == null) rn else null
                                    selectedName = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                                    query = ""; results = emptyList()
                                }
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn,
                            style = ddSt(12.5f, FontWeight.Bold, tokens.textPrimary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // Company and pack only when they exist: a line of separators says nothing.
                        val beside = listOfNotNull(
                            sugStrength,
                            sugForm?.takeIf { it.isNotBlank() },
                            shown.company,
                            if ((perDisplay[shown.displayKey] ?: 0) > 1) shown.pack else null,
                        ).joinToString(" · ")
                        if (beside.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                beside,
                                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary, lh = 15f),
                            )
                        }
                    }
                }
            }
        }

        if (selectedKey != null) {
            // The mockup keeps this line Latin: it is the generic name, and the Arabic is the title.
            val selectedIngredient = leaflet?.let { d ->
                (d.activeIngredientEn ?: d.activeIngredientAr)?.takeIf { it.isNotBlank() }
            } ?: (lookup as? DoseLookup.Rules)?.ingredientLabel?.takeIf { it.isNotBlank() }
            DdCard(tokens = tokens, radius = 24.dp, padding = 14.dp) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(emerald, emerald.copy(alpha = 0.78f)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        YpIcon(YpIcons.Pill, null, Color.White, size = 22.dp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            selectedName ?: "",
                            style = ddSt(14.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selectedIngredient != null) {
                            DdLatin(
                                selectedIngredient,
                                tokens,
                                size = 10.5f,
                                weight = FontWeight.Medium,
                                color = tokens.textSecondary,
                            )
                        }
                        val doseForm = leaflet?.let { d ->
                            if (arabic) d.dosageFormShortAr ?: d.dosageFormShortEn
                            else d.dosageFormShortEn ?: d.dosageFormShortAr
                        } ?: DosePreviewOverride?.form
                        val concMgPerMl = (lookup as? DoseLookup.Rules)?.concentrationMgPerMl
                            ?.takeIf { it > 0 }
                        if (!doseForm.isNullOrBlank() || concMgPerMl != null) {
                            Text(
                                listOfNotNull(
                                    doseForm?.takeIf { it.isNotBlank() },
                                    concMgPerMl?.let { ArNum.digits(fmt(it), arabic) + (if (arabic) " مجم/مل" else " mg/mL") },
                                ).joinToString(" · "),
                                style = ddSt(11f, FontWeight.SemiBold, tokens.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedId = null
                                selectedProductId = null
                                selectedName = null
                                lookup = null
                                query = ""
                                results = emptyList()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            if (arabic) "تغيير" else "Change",
                            style = ddSt(10.5f, FontWeight.ExtraBold, tokens.textPrimary),
                            maxLines = 1,
                        )
                    }
                }
                if (!refused && lookup is DoseLookup.Rules) {
                    Spacer(Modifier.height(10.dp))
                    DdPill(
                        text = if (arabic) "قاعدة موثقة" else "Reviewed rule",
                        background = tokens.emeraldSurface,
                        foreground = tokens.emerald,
                        border = tokens.emeraldBorder,
                    )
                }
            }

            DdCard(tokens = tokens, radius = 24.dp) {
                // No either-or switch (his words, 20:18): weight in kg and age are on screen at the
                // same time, one under the other, both editable. The switch was the bug: choosing a
                // side wiped the other value, so a rule that needs both could never be satisfied.
                if (showWeight) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (arabic) "الوزن (كجم)" else "Weight (kg)",
                                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (arabic) (weight?.let { "${fmt(it)} كجم" } ?: "—")
                                    else ArNum.measure(weight?.let { fmt(it) } ?: "—", "kg", false),
                                    style = ddSt(18f, FontWeight.ExtraBold, brand),
                                    modifier = Modifier.testTag("weight-value"),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            YpDoseSlider(
                                value = (weight ?: 10.0).toFloat().coerceIn(2f, 150f),
                                valueRange = 2f..150f,
                                onValueChange = { v ->
                                    weightText = if (v == Math.round(v).toFloat()) v.toInt().toString()
                                    else String.format(Locale.US, "%.1f", v)
                                    weightConfirmed = false
                                },
                                accent = brand,
                                trackColor = tokens.recessedBorder,
                                tag = "weight-slider",
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf("2", "50", "150").forEach { n ->
                                    Text(
                                        if (arabic) "$n كجم" else "$n kg",
                                        style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(GapInGroup))
                    NumberField(
                        label = if (arabic) "أو اكتب الوزن بالكجم" else "Or type the weight in kg",
                        value = weightText,
                        onValue = { weightText = it; weightConfirmed = false },
                        arabic = arabic,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "weight",
                    )
                    if (weightOutOfRange) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (arabic) "الوزن المدعوم في الحاسبة بين 2 و 150 كجم"
                            else "Supported weight range in calculator is 2–150 kg",
                            style = ddSt(10.5f, FontWeight.SemiBold, tokens.accentDanger),
                        )
                    }
                    // Two groups: the weight group ends here and the age group starts at group spacing.
                    Spacer(Modifier.height(GapGroup))
                }
                // Both blocks, always: the age block used to be the else of the weight block, so it
                // disappeared the moment the weight was shown.
                if (showAge) {
                    // One slider for the whole age (Moa, 2026-12-11: "شريط واحد للسنين والشهور"),
                    // moved in months, with the value above it written as years and months the way
                    // the weight block writes كجم above its own slider. The two typed fields stay
                    // underneath as the optional exact entry, and every path writes both of them,
                    // so the three controls can never disagree.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (arabic) "العمر" else "Age",
                                    style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    ageHuman(ageMonths, arabic),
                                    style = ddSt(18f, FontWeight.ExtraBold, brand),
                                    modifier = Modifier.testTag("age-value"),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            if (ageMonths != null && ageMonths!! > AGE_MAX_MONTHS) {
                                Text(
                                    if (arabic) "العمر فوق 18 سنة، اكتبه في حقل السنين بالأسفل."
                                    else "Above 18 years, enter it in the years field below.",
                                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                )
                            } else {
                                YpDoseSlider(
                                    value = (ageMonths ?: 0.0).toFloat().coerceIn(0f, AGE_MAX_MONTHS),
                                    valueRange = 0f..AGE_MAX_MONTHS,
                                    onValueChange = { v ->
                                        val m = Math.round(v).toInt()
                                        ageMonthsText = m.toString()
                                        ageYearsText = fmt(m / 12.0)
                                        weightConfirmed = false
                                    },
                                    accent = brand,
                                    trackColor = tokens.recessedBorder,
                                    tag = "age-slider",
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    listOf(0.0, 108.0, 216.0).forEach { m ->
                                        Text(
                                            ageHuman(m, arabic),
                                            style = ddSt(10f, FontWeight.SemiBold, tokens.textSecondary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(GapInGroup))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NumberField(
                            label = if (arabic) "بالسنين" else "Years",
                            value = ageYearsText,
                            onValue = { t ->
                                ageYearsText = t
                                val parsed = normalizeDigits(t.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                                ageMonthsText = parsed?.let { fmt(it * 12.0) } ?: ""
                                weightConfirmed = false
                            },
                            arabic = arabic,
                            modifier = Modifier.weight(1f),
                            tag = "age-years",
                        )
                        NumberField(
                            label = if (arabic) "بالشهور" else "Months",
                            value = ageMonthsText,
                            onValue = { t ->
                                ageMonthsText = t
                                val parsed = normalizeDigits(t.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                                ageYearsText = parsed?.let { fmt(it / 12.0) } ?: ""
                                weightConfirmed = false
                            },
                            arabic = arabic,
                            modifier = Modifier.weight(1f),
                            tag = "age-months",
                        )
                    }
                    val bands = rulePool.mapNotNull { r ->
                        val lo = r.ageMinMonths ?: return@mapNotNull null
                        Triple(lo, r.ageMaxMonths, ageBandLabel(lo, r.ageMaxMonths, arabic))
                    }.distinctBy { it.first to it.second }
                    if (bands.isNotEmpty()) {
                        // The chip row belongs to the age group, so it is spaced like another field
                        // in that group, not like a new group and not like a footer.
                        Spacer(Modifier.height(GapField))
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            bands.forEach { band ->
                                val chosen = ageMonths != null &&
                                    ageMonths!! >= band.first &&
                                    (band.second == null || ageMonths!! <= band.second!!)
                                DdChip(
                                    label = band.third,
                                    selected = chosen,
                                    tokens = tokens,
                                    accent = brand,
                                    onClick = {
                                        // The band writes months, and the years field is the same
                                        // number in another unit: write it too, or it goes stale.
                                        val m = band.first
                                        ageMonthsText = m.toString()
                                        ageYearsText = fmt(m / 12.0)
                                        weightConfirmed = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (hasLiverRiskVariant) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "عوامل خطر على الكبد" else "Liver risk factors",
                            style = ddSt(12f, FontWeight.Bold, tokens.textPrimary),
                            modifier = Modifier.weight(1f),
                        )
                        androidx.compose.material3.Switch(
                            checked = liverRisk,
                            onCheckedChange = { on ->
                                liverRisk = on
                                // The chips and the toggle are two ways of saying the same thing, so the
                                // toggle picks the matching indication too. Without this the card said
                                // "Nothing calculated yet" with the toggle already on, because the dose
                                // waits for an indication and the toggle never set one: the 4 g / 3 g
                                // pair could not be reached at all (run 48167068608).
                                val keys = rulePool.map { it.indicationKey }.distinct()
                                keys.firstOrNull { it.endsWith("_liver_risk") == on }?.let { indication = it }
                            },
                        )
                    }
                }
                if (needsConfirm && !weightConfirmed) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (arabic) "هذا الوزن غير معتاد لهذا العمر. تأكد أنه مكتوب صحيحًا قبل الحساب."
                        else "This weight is unusual for this age. Check that it is typed correctly before calculating.",
                        style = ddSt(11.5f, FontWeight.Bold, amber, lh = 17f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (arabic) "الوزن صحيح، احسب" else "The weight is right, calculate",
                        style = ddSt(11.5f, FontWeight.ExtraBold, brand),
                        modifier = Modifier.clickable { weightConfirmed = true },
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
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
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
                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                        )
                        if ((conflict || strengthMiss || suspended) && !state.detail.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (if (suspended) (if (arabic) "ملاحظة القاعدة: " else "The rule's note: ")
                                 else if (strengthMiss) (if (arabic) "القاعدة مكتوبة لقوة: " else "Rule written for: ")
                                 else (if (arabic) "سجل الكتالوج: " else "Catalog record: ")) + state.detail,
                                style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                            )
                        }
                    }

                    is DoseLookup.NotInstalled -> Card {
                        Text(
                            if (arabic) "ملف التفاعلات والجرعات مش منزّل على هذا الهاتف بعد، فمفيش قاعدة جرعات نقراها."
                            else "The interactions and doses file is not on this phone yet, so there is no dosing rule to read.",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(8.dp))
                        DdQuietButton(if (arabic) "نزّل الملف" else "Download the file", tokens, onClick = { onSelectTab("updates") })
                    }

                    is DoseLookup.Failed -> Card {
                        Text(
                            if (arabic) "تعذر تحميل قواعد الجرعات" else "Dosing rules could not be loaded",
                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else YpType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        // The lookup's own message comes from the data layer in English; it belongs
                        // in the English UI only, not under an Arabic heading.
                        if (!arabic) Text(state.message, style = YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary))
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
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                    else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                )
                            }
                        } else {
                            if (false) Card {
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
                                    style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = if (formApproved) ddTokens().emerald else ddTokens().accentLookalike)
                                    else YpType.Body.copy(fontSize = 12.sp, color = if (formApproved) ddTokens().emerald else ddTokens().accentLookalike)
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
                                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                        else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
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
                            val minDoses = pool.mapNotNull { it.dosesPerDayMin ?: it.dosesPerDayMax }.minOrNull()?.coerceIn(1, maxDoses) ?: 1
                            // The count comes from the rule, never from a constant. A hardcoded 2 divided
                            // every once-daily amount by two, and with the selector hidden (maxDoses 1)
                            // there was no control on screen to undo it: Aziwok at 20 kg printed 100 mg
                            // and 2.5 mL where the label's 10 mg/kg once daily is 200 mg and 5 mL.
                            LaunchedEffect(chosen, maxDoses) { dosesPerDay = maxDoses }
                            if (maxDoses > minDoses) {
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
                                        style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                        else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                    )
                                    Spacer(Modifier.height(YpSpace.S8))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        (minDoses..maxDoses).forEach { n ->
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
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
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
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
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
                                            style = if (arabic) YpType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else YpType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                        )
                                    }

                                    needsConfirm && !weightConfirmed -> Card {
                                        Text(
                                            if (arabic) "بانتظار تأكيد الوزن" else "Waiting for weight confirmation",
                                            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = ddTokens().accentLookalike)
                                            else YpType.Body.copy(fontWeight = FontWeight.Bold, color = ddTokens().accentLookalike)
                                        )
                                    }

                                    else -> applicable.forEach { rule ->
                                        RuleCard(
                                            rule, weight, dosesPerDay, state.concentrationMgPerMl, arabic,
                                            showIndication = applicable.size > 1,
                                            singleIngredient = state.ingredientCount == 1,
                                            concentrationComponent = state.concentrationComponent,
                                            medicineName = selectedName,
                                            onOpenReminders = onOpenReminders,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (refused && labelBlock != null) LabelDirectionsCard(labelBlock, arabic, tokens)
    }
}


/**
 * Tablets for an administered amount: whole, half or quarter only when the division is exact at
 * that fraction. Anything else is the nearest half with a tilde, so the card never implies a tablet
 * splits where it does not. The exact milligrams sit beside it either way.
 */
private fun tabletsText(low: Double, high: Double, arabic: Boolean): String {
    fun one(v: Double): String {
        val whole = Math.floor(v)
        val wInt = whole.toInt()
        val frac = v - whole
        val wholeTxt = ArNum.digits(if (wInt == 0) "" else "$wInt ", arabic)
        val exact = when {
            Math.abs(frac) < 0.02 -> ArNum.digits("$wInt", arabic) + (if (arabic) " قرص" else if (wInt == 1) " tablet" else " tablets")
            Math.abs(frac - 0.25) < 0.02 -> if (wInt == 0) (if (arabic) "ربع قرص" else "a quarter tablet") else wholeTxt + (if (arabic) "وربع قرص" else "and a quarter tablets")
            Math.abs(frac - 0.5) < 0.02 -> if (wInt == 0) (if (arabic) "نصف قرص" else "half a tablet") else wholeTxt + (if (arabic) "ونصف قرص" else "and a half tablets")
            Math.abs(frac - 0.75) < 0.02 -> if (wInt == 0) (if (arabic) "ثلاثة أرباع قرص" else "three quarters of a tablet") else wholeTxt + (if (arabic) "وثلاثة أرباع قرص" else "and three quarters of a tablet")
            else -> {
                val nearest = Math.round(v * 2.0) / 2.0
                (if (arabic) "نحو " else "about ") +
                    ArNum.digits(if (nearest == Math.floor(nearest)) "${nearest.toInt()}" else fmt(nearest), arabic) +
                    (if (arabic) " قرص" else " tablets")
            }
        }
        return exact
    }
    return if (Math.abs(high - low) < 0.001) one(low) else one(low) + " - " + one(high)
}

/**
 * The top of the age slider, in months: the widest age band any approved rule states is 216 months
 * (18 years), and 198 approved rules carry no upper band at all, so a slider that stopped at 24
 * months would be a dead end the parent could not drag past. One month per step.
 */
/**
 * One vertical rhythm for the dose card (Moa, 2026-12-11: "اظبط بس المسافات بين العناصر").
 * A control and its own label or typed field are one group and sit tighter than two groups do:
 * inside a group a control and its label use [GapLabel], two fields of the same group use
 * [GapField], and two groups use [GapGroup]. Nothing in the card invents its own number.
 */
private val GapLabel = 4.dp
private val GapInGroup = 6.dp
private val GapField = 8.dp
private val GapGroup = 16.dp

private const val AGE_MAX_MONTHS = 216f

/** An age in months written the way the card writes it above the slider: ٢ سنة و٤ شهور. */
private fun ageHuman(months: Double?, arabic: Boolean): String {
    if (months == null) return "—"
    val total = Math.round(months).toInt()
    val y = total / 12
    val m = total % 12
    if (!arabic) {
        return when {
            y == 0 -> "$m mo"
            m == 0 -> "$y yr"
            else -> "$y yr $m mo"
        }
    }
    val yWord = when (y) {
        1 -> "سنة"
        2 -> "سنتان"
        in 3..10 -> "$y سنوات"
        else -> "$y سنة"
    }
    val mWord = when (m) {
        0 -> "0 شهر"
        1 -> "شهر"
        2 -> "شهران"
        in 3..10 -> "$m شهور"
        else -> "$m شهراً"
    }
    return when {
        y == 0 -> mWord
        m == 0 -> yWord
        else -> "$yWord و$mWord"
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

/** One card in the theme's material: every branch below draws its content inside this. */
@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val tokens = ddTokens()
    DdCard(tokens = tokens, radius = 16.dp, padding = 14.dp) { content() }
}

/** A capsule choice, in the screen's own tokens. */
@Composable
private fun Chip(label: String, selected: Boolean, arabic: Boolean, onClick: () -> Unit) {
    val tokens = ddTokens()
    DdChip(label = label, selected = selected, tokens = tokens, accent = tokens.brand, onClick = onClick)
}

/** The exact-entry field beside the slider: a weight the slider's 1kg steps cannot land on is still typeable. */
@Composable
private fun NumberField(label: String, value: String, onValue: (String) -> Unit, arabic: Boolean, modifier: Modifier = Modifier, tag: String) {
    val tokens = ddTokens()
    Column(modifier) {
        Text(label, style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary))
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.recessed)
                .border(1.dp, tokens.recessedBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { s -> onValue(s.filter { it.isDigit() || it == '.' || it == ',' || it == '٫' || it == '،' }) },
                singleLine = true,
                textStyle = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                cursorBrush = SolidColor(tokens.brand),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                // The tag belongs on the field itself, not its container: a test types into it.
                modifier = Modifier.fillMaxWidth().testTag("dose-field:" + tag),
            )
        }
    }
}

/**
 * The frequency with its agreement, as the mockup writes it: "كل 12 ساعة (مرتان يومياً)".
 * Arabic counts in words for one and two, and the counted noun in its plural for three to ten.
 */
internal fun dosesWord(n: Int, arabic: Boolean): String = when {
    !arabic -> if (n == 1) " (once daily)" else " (" + n + " times daily)"
    n == 1 -> " (مرة يومياً)"
    n == 2 -> " (مرتان يومياً)"
    n in 3..10 -> " (" + n + " مرات يومياً)"
    else -> " (" + n + " مرة يومياً)"
}

/**
 * The source line the mockup draws: "نشرة GSK المعتمدة". The publisher the catalogue stores looks
 * like "Egyptian leaflet - Augmentin", so the brand after the dash is what the line names. A rule
 * with no publisher says so instead of showing an empty badge.
 */
internal fun leafletSourceLabel(publisher: String?, arabic: Boolean): String {
    val raw = publisher?.trim().orEmpty()
    val brand = if (raw.contains(" - ")) raw.substringAfter(" - ").trim() else raw
    if (brand.isEmpty()) return if (arabic) "المصدر غير مذكور" else "source not stated"
    return if (arabic) "نشرة " + brand + " المعتمدة" else brand + " leaflet"
}

/** An age band as the label writes it: months under two years, years above. */
private fun ageBandLabel(lo: Double, hi: Double?, arabic: Boolean): String {
    fun side(m: Double): String = if (m >= 24) ArNum.digits(fmt(m / 12.0), arabic) + (if (arabic) " سنة" else " yr")
    else ArNum.digits(fmt(m), arabic) + (if (arabic) " شهر" else " mo")
    return if (hi == null) (if (arabic) "من " else "from ") + side(lo)
    else if (side(lo) == side(hi)) side(lo)
    else side(lo) + " – " + side(hi)
}

/**
 * The computed dose, drawn the way the mockup draws it: the per-dose amount as the volume with the
 * milligrams beside it, the label's own frequency in a capsule, then the per-dose maximum and the
 * leaflet it comes from under a divider. The indication heads the card only when the pool holds more
 * than one, because then the reader cannot otherwise tell which rule the number belongs to.
 *
 * The caveats a rule carries (an assumed age floor, a weight floor, the label's own note) still print
 * under the divider when the data has them: those are the label speaking, not decoration.
 */
@Composable
private fun RuleCard(
    rule: DoseRule,
    weightKg: Double?,
    dosesPerDay: Int,
    concentrationMgPerMl: Double?,
    arabic: Boolean,
    showIndication: Boolean = false,
    // A combination's concentration column can be one component's, so dividing the total dose by it
    // gives a number that is arithmetically valid and clinically meaningless. A volume is drawn when
    // the product has exactly one ingredient row, or when the view named the component its
    // concentration belongs to - that name is the view's evidence that the rule and the number are
    // talking about the same ingredient. Anything else fails closed (main, 2026-12-13).
    singleIngredient: Boolean = false,
    concentrationComponent: String? = null,
    medicineName: String? = null,
    onOpenReminders: () -> Unit = {},
) {
    val tokens = ddTokens()
    val emerald = tokens.emerald
    val perDose = rule.amountPerDose(weightKg, dosesPerDay)
    val unit = unitLabel(rule.doseUnit, perDose?.second ?: 1.0, arabic)

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(emerald.copy(alpha = 0.10f))
            .border(1.dp, emerald.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
    ) {
        // The mockup's card carries a faint syringe in its lower corner.
        Icon(
            YpIcons.Syringe,
            contentDescription = null,
            tint = emerald.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(start = 6.dp, top = 2.dp)
                .size(50.dp),
        )
        Column(Modifier.padding(14.dp)) {
            if (showIndication) {
                Text(
                    rule.indication(if (arabic) "ar" else "en"),
                    style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                rule.conditionEn?.let { c ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (arabic) (rule.conditionAr ?: c) else c,
                        style = ddSt(10.5f, FontWeight.Medium, emerald),
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            if (perDose != null) {
                val single = Math.abs(perDose.first - perDose.second) < 0.001
                val mgText = ArNum.digits((if (single) fmt(perDose.first) else fmt(perDose.first) + " - " + fmt(perDose.second)) + " " + unit, arabic)
                // A solid never draws a volume, whatever concentration the row hands it. The card
                // computed its own millilitres from that concentration alone, so a tablet product with a
                // non-null concentration drew "2.8 - 5.1 مل" - the shape the database guard cannot see,
                // because the arithmetic happens here. DoseVolumeTest catches it.
                val volume = if ((singleIngredient || concentrationComponent != null) && rule.doseUnit == "mg" && !rule.formFilter.contains("solid", true) &&
                    concentrationMgPerMl != null && concentrationMgPerMl > 0)
                    (perDose.first / concentrationMgPerMl) to (perDose.second / concentrationMgPerMl) else null
                // The administered amount, from this product's own strength: millilitres for a
                // liquid, tablets for a solid. Nothing is assumed about the strength; when the
                // catalogue states none, the card stays in milligrams and says why.
                val isSolid = rule.formFilter.contains("solid", true)
                val perTablet = rule.unitStrengthMg?.takeIf { it > 0 }
                val tablets = if (isSolid && perTablet != null && volume == null)
                    (perDose.first / perTablet) to (perDose.second / perTablet) else null
                fun tenth(v: Double): String = fmt(Math.round(v * 10.0) / 10.0)
                val administered = when {
                    volume != null -> ArNum.digits(
                        if (Math.abs(volume.second - volume.first) < 0.05) ArNum.measure(tenth(volume.first), "mL", arabic)
                        // A two-number range must follow the paragraph, not an LTR isolate: in an RTL
                        // paragraph the neutral hyphen takes the paragraph direction, so the low end
                        // sits on the right and an Arabic reader reads 3.1 then 5.6. Isolating the
                        // range would put the low end on the left and make the reader read the high
                        // end first - a reversed dose where there is none. The isolate belongs on a
                        // single value with a unit, which ltrAmount and ArNum.measure already do.
                        else tenth(volume.first) + " - " + tenth(volume.second) + " " + ArNum.unit("mL", arabic),
                        arabic)
                    tablets != null -> tabletsText(tablets.first, tablets.second, arabic)
                    else -> null
                }
                Text(
                    if (arabic) "الجرعة لكل مرة" else "Dose per administration",
                    style = ddSt(11f, FontWeight.Bold, emerald),
                )
                Spacer(Modifier.height(4.dp))
                // Headline block first, arithmetic line on its own row beneath: side by side, the
                // arithmetic line's no-wrap width squeezed the headline into one character per line.
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        // Do not wrap Arabic dose ranges in DdLtr (it reverses min-max reading order in RTL).
                        val primaryDoseText = administered ?: mgText
                        if (arabic) {
                            Text(
                                primaryDoseText,
                                style = ddSt(19f, FontWeight.ExtraBold, tokens.textPrimary),
                                modifier = Modifier.testTag("dose-amount"),
                            )
                        } else {
                            DdLtr {
                                Text(
                                    primaryDoseText,
                                    style = ddSt(19f, FontWeight.ExtraBold, tokens.textPrimary),
                                    modifier = Modifier.testTag("dose-amount"),
                                )
                            }
                        }
                        if (administered != null) {
                            Spacer(Modifier.width(6.dp))
                            if (arabic) {
                                Text(
                                    mgText,
                                    style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            } else {
                                DdLtr {
                                    Text(
                                        mgText,
                                        style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    // How often, from the rule itself. A rule that gives only a daily total says so
                    // instead of inventing an interval.
                    val perDay = dosesPerDay
                    val every = when (perDay) {
                        1 -> if (arabic) "كل 24 ساعة" else "every 24 hours"
                        2 -> if (arabic) "كل 12 ساعة" else "every 12 hours"
                        3 -> if (arabic) "كل 8 ساعات" else "every 8 hours"
                        4 -> if (arabic) "كل 6 ساعات" else "every 6 hours"
                        else -> null
                    }
                    Text(
                        every ?: (if (arabic) "المجموع اليومي مقسوم على " + ArNum.digits("$perDay", arabic) + " جرعات؛ التكرار غير مذكور في القاعدة"
                                  else "the daily total divided into $perDay doses; the rule states no interval"),
                        style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                        maxLines = 2,
                    )
                    // Rounding is said out loud, and a missing strength is explained rather than
                    // turned into a made-up volume or a made-up tablet count.
                    val strengthNote = when {
                        // A point, not the Arabic decimal separator: the digits are Western now, and a Western
                        // number beside an Arabic separator is the same half-and-half the sweep exists to remove.
                        volume != null -> if (arabic) "الكمية بالمل مقرّبة لأقرب 0.1 مل" else "the volume is rounded to 0.1 ml"
                        tablets != null -> if (arabic) "عدد الأقراص من قوة القرص المذكورة لهذا المنتج" else "tablets from this product's stated tablet strength"
                        else -> if (arabic) "تركيز هذا المنتج غير مذكور في الكتالوج، فالمكتوب بـ $unit فقط" else "this product's strength is not on record, so the dose stays in $unit"
                    }
                    Text(
                        strengthNote,
                        style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary),
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(6.dp))
                    // The line a pharmacist can check: the inputs, the divisor and the result, on one
                    // line, from this rule alone. Nothing is merged from another rule here.
                    val kg = weightKg
                    val low = rule.mgPerKgLow
                    val high = rule.mgPerKgHigh
                    if (perDose != null && kg != null && low != null) {
                        // No mixed scripts: every number in Arabic-Indic digits and every unit in
                        // Arabic, so there is no Latin run for the bidi algorithm to reorder.
                        val rangeSep = if (arabic) " – " else "-"
                        val perKg = if (high != null && Math.abs(high - low) > 0.001) {
                            ArNum.digits(fmt(low), arabic) + rangeSep + ArNum.digits(fmt(high), arabic)
                        } else ArNum.digits(fmt(low), arabic)
                        val result = if (Math.abs(perDose.second - perDose.first) > 0.001) {
                            ArNum.digits(fmt(perDose.first), arabic) + rangeSep + ArNum.digits(fmt(perDose.second), arabic)
                        } else ArNum.digits(fmt(perDose.first), arabic)
                        // The line states the operation that was performed, not the one the rule's
                        // wording suggests. A per-dose rule is never divided, so printing "÷ 2" beside
                        // an undivided result told a reader the arithmetic did not add up - and that is
                        // how a fixture with the wrong basis came to look like a doubled dose.
                        val perKgUnit = if (rule.isPerDay) "mg/kg/day" else "mg/kg"
                        val divisor = if (rule.isPerDay) " ÷ " + ArNum.digits("$dosesPerDay", arabic) else ""
                        val line = ArNum.digits(fmt(kg), arabic) + " " + ArNum.unit("kg", arabic) + " × " +
                            perKg + " " + ArNum.unit(perKgUnit, arabic) + divisor + " = " + result + " " + unit
                        // Whole or not at all: a formula clipped at 360dp reads as a wrong formula,
                        // so if it does not fit on one line it is not shown.
                        var arithFits by remember(line) { mutableStateOf(true) }
                        if (arithFits) {
                            Text(
                                line,
                                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("dose-arith"),
                                onTextLayout = { if (it.hasVisualOverflow) arithFits = false },
                            )
                        }
                    }
                    // In Arabic the pill is dropped: the card already says كل ١٢ ساعة and the clinical
                    // rows carry no Arabic frequency text, so the pill would be an English sentence
                    // inside an Arabic card. English keeps it.
                    val freq = if (arabic) "" else (rule.freqEn ?: rule.freqAr ?: "")
                    if (freq.isNotBlank()) {
                        DdPill(
                            text = freq + dosesWord(dosesPerDay, arabic),
                            background = tokens.emeraldSurface,
                            foreground = tokens.emerald,
                            border = tokens.emeraldBorder,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DdDivider(tokens)
                Spacer(Modifier.height(8.dp))
                // Label above the value, full card width: side by side squeezed the Arabic label
                // into a vertical strip at 390dp.
                Text(
                    if (arabic) "الحد الأقصى" else "Maximum",
                    style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                )
                Text(
                    rule.maxSingleMg?.let { ArNum.digits(fmt(it), arabic) + (if (arabic) " مجم/جرعة" else " mg/dose") }
                        ?: (if (arabic) "لا يوجد حد أقصى منشور لهذه القاعدة" else "this rule states no maximum"),
                    style = ddSt(10.5f, FontWeight.Bold, tokens.textPrimary),
                    maxLines = 2,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "المصدر" else "Source",
                    style = ddSt(9.5f, FontWeight.Bold, tokens.textSecondary),
                )
                Text(
                    leafletSourceLabel(rule.sourcePublisher, arabic),
                    style = ddSt(10.5f, FontWeight.ExtraBold, emerald),
                    maxLines = 2,
                )
            }
        if (rule.ageFloorAssumed) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (arabic) "الحد الأدنى للعمر غير مذكور في النشرة، ويحتاج تأكيد المراجع."
                else "The label states no lower age bound for this regimen; the floor shown needs reviewer confirmation.",
                style = ddSt(10.5f, FontWeight.Medium, tokens.accentLookalike, lh = 16f),
            )
        }
        rule.weightFloorNote?.let { n ->
            Spacer(Modifier.height(4.dp))
            Text(n, style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 16f))
        }
        rule.sourceUrl?.let {
            Spacer(Modifier.height(2.dp))
            Text(it, style = ddSt(9.5f, FontWeight.Medium, emerald))
        }
        if (perDose != null) {
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.brand)
                    .clickable {
                        val med = medicineName?.takeIf { it.isNotBlank() } ?: ""
                        val amt = if (Math.abs(perDose.second - perDose.first) < 0.001) {
                            "${fmt(perDose.first)} $unit"
                        } else {
                            "${fmt(perDose.first)} - ${fmt(perDose.second)} $unit"
                        }
                        val freq = when (dosesPerDay) {
                            1 -> if (arabic) "كل 24 ساعة" else "every 24h"
                            2 -> if (arabic) "كل 12 ساعة" else "every 12h"
                            3 -> if (arabic) "كل 8 ساعات" else "every 8h"
                            4 -> if (arabic) "كل 6 ساعات" else "every 6h"
                            else -> if (arabic) "$dosesPerDay مرات يومياً" else "${dosesPerDay}x/day"
                        }
                        val summary = listOfNotNull(
                            med.takeIf { it.isNotBlank() },
                            amt,
                            freq,
                        ).joinToString(" · ")
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(summary))
                        onOpenReminders()
                    }
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YpIcon(YpIcons.DoseClock, null, Color.White, size = 16.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (arabic) "إضافة الجرعة إلى التنبيهات" else "Add dose to Reminders",
                    style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                    maxLines = 1,
                )
            }
        }
        }
    }
}

private data class LabelBlock(val text: String, val brand: String, val source: String)

@Composable
private fun LabelDirectionsCard(block: LabelBlock, arabic: Boolean, tokens: DdTokens) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            if (arabic) "إرشادات النشرة نفسها، وليست حسابًا من عندنا"
            else "The leaflet's own directions, not a calculation of ours",
            style = if (arabic) YpType.Body.ar().copy(fontWeight = FontWeight.Bold, color = ddTokens().emerald)
            else YpType.Body.copy(fontWeight = FontWeight.Bold, color = ddTokens().emerald)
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
            style = if (arabic) YpType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().emerald)
            else YpType.Body.copy(fontSize = 11.sp, color = ddTokens().emerald)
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
internal fun normalizeDigits(s: String): String {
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


/**
 * The weight a typed value means, or null when it means nothing usable.
 *
 * The slider is bounded at 5..45 kg by construction. A text field is not, and before this the typed
 * value went straight into the per-kg dose rules: 700 kg produced roughly fifteen times the largest
 * dose the same screen allows with the slider (main, 11 Dec 2026). So the range is enforced here, at
 * the one place a typed weight becomes a number, and an out-of-range value is REJECTED rather than
 * clamped: silently turning 700 into 45 would answer a question the parent did not ask.
 *
 * Accepted: ASCII or Arabic-Indic digits, a '.' or ',' decimal separator, surrounding spaces.
 * Rejected: blank, unparseable text, and anything outside 5.0..45.0 inclusive.
 */
internal fun parseWeightKg(raw: String, maxKg: Double = 45.0): Double? {
    // U+066B is the Arabic decimal separator and U+060C the Arabic comma: a parent typing on an
    // Arabic keyboard produces those, not '.' or ','. Normalising the digits alone left the number
    // unparseable, which is the same silent failure the digit normaliser was added to fix.
    val cleaned = normalizeDigits(raw.trim())
        .replace('٫', '.')
        .replace('،', ',')
        .replace(',', '.')
    if (cleaned.isEmpty()) return null
    val v = cleaned.toDoubleOrNull() ?: return null
    if (v.isNaN() || v.isInfinite()) return null
    return if (v in 5.0..maxKg) v else null
}


/** Sleek custom slider matching the HTML mockup: thin 6dp rounded track + 22dp circular thumb. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun YpDoseSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color,
    trackColor: Color,
    tag: String,
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)
    androidx.compose.material3.Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = Modifier.fillMaxWidth().height(32.dp).testTag(tag),
        thumb = {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(3.dp, accent, CircleShape),
            )
        },
        track = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        },
    )
}
