
package com.younes.pharmadex.ui.screens2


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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.data.ClinicalReference
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.DoseLookup
import com.younes.pharmadex.data.DoseCoverageProfile
import com.younes.pharmadex.data.DoseEngine
import com.younes.pharmadex.data.PatientCalcInput
import com.younes.pharmadex.data.SingleDoseResult
import com.younes.pharmadex.data.LocalDoseGeneric
import com.younes.pharmadex.data.GenericDoseRule
import com.younes.pharmadex.data.isAnsweredWithoutDose
import com.younes.pharmadex.data.reviewedSentence
import com.younes.pharmadex.data.sourceDosesByMethod
import com.younes.pharmadex.data.sourceDoseMethod
import com.younes.pharmadex.data.sourceDoseFigure
import com.younes.pharmadex.data.sourceDoseIndication
import com.younes.pharmadex.data.sourceDoseFrequency
import com.younes.pharmadex.data.sourceDoseRoute
import com.younes.pharmadex.data.sourceDoseDailyTotal
import com.younes.pharmadex.data.sourceDoseElementalLine
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.DoseRule
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.data.SearchIdxRow
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

/**
 * The one line a pharmacist checks: the inputs, the divisor and the result, on one line.
 *
 * It exists as a function so it can be audited: DoseArithAuditTest parses every number back out of
 * this string and re-multiplies it, so a line that does not add up fails the build instead of
 * reaching a doctor who can do the sum in his head and get a different answer.
 */
internal fun doseArithLine(
    kg: Double,
    low: Double,
    high: Double?,
    perDay: Int?,
    perKgUnit: String,
    result: String,
    unit: String,
    arabic: Boolean,
): String {
    fun n(v: Double): String = ArNum.digits(fmt(v), arabic)
    val perKg = if (high != null && Math.abs(high - low) > 0.001) n(low) + " – " + n(high) else n(low)
    val divisor = if (perDay != null) " ÷ " + ArNum.digits(perDay.toString(), arabic) else ""
    return n(kg) + " " + ArNum.unit("kg", arabic) + " × " + perKg + " " + ArNum.unit(perKgUnit, arabic) +
        divisor + " = " + result + " " + unit
}

/**
 * The same formula as [doseArithLine], cut into the tokens the card lays out from the start edge.
 *
 * The card cannot ask a paragraph for left-to-right order: inside the Arabic card neither an
 * explicit text direction nor a provided layout direction changed the reading order of the line
 * (checked in pixels at 3x, 18 Dec 2026). So the order is made by the layout instead of asked for,
 * and each token keeps its unit word attached to its own number so a bidi run can never reorder a
 * figure against the unit that belongs to it (main, 18 Dec 2026).
 */
internal fun doseArithTokens(
    kg: Double,
    low: Double,
    high: Double?,
    perDay: Int?,
    perKgUnit: String,
    result: String,
    unit: String,
    arabic: Boolean,
): List<String> {
    fun n(v: Double): String = ArNum.digits(fmt(v), arabic)
    val perKg = if (high != null && Math.abs(high - low) > 0.001) n(low) + " – " + n(high) else n(low)
    val out = mutableListOf<String>()
    // Pure tokens: a number never shares a token with an Arabic word, because the pair mirrors
    // (the unit renders first) and a range mirrors the same way. A number on its own cannot
    // reorder, and a word on its own has nothing to reorder (main, 18 Dec 2026).
    out += n(kg)
    out += ArNum.unit("kg", arabic)
    out += "×"
    if (high != null && Math.abs(high - low) > 0.001) {
        out += n(low)
        out += "–"
        out += n(high)
    } else {
        out += n(low)
    }
    out += ArNum.unit(perKgUnit, arabic)
    if (perDay != null) {
        out += "÷"
        out += ArNum.digits(perDay.toString(), arabic)
    }
    out += "="
    out += result
    out += unit
    return out
}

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
internal fun sourceQuoteFor(rule: com.younes.pharmadex.data.DoseRule, arabic: Boolean): String? {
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

    private const val PREFS = "pd_dose"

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
    /** The mockup stage the frame should open on: 1 choose, 2 method and patient, 3 review, 4 result. */
    val stage: Int? = null,
    /** Stage 1's list, seeded so a frame can show the medicine cards without a catalogue search. */
    val searchResults: List<SearchIdxRow> = emptyList(),
    /** Stage 1's method chips per row, seeded from the pack's own counts in a frame. */
    val methodKeys: Map<Long, List<String>> = emptyMap(),
    /** The calculation method a frame should open on, once one is chosen. */
    val method: String? = null,
    val sourceDoseId: String? = null,
    /**
     * The engine coverage a frame should open with. The engine path reads its methods, counts and
     * bands from the pack on disk, and a frame has no phone: without this the preview returned
     * before the coverage load and every engine frame rendered the legacy path instead (19 Dec 2026).
     * Null in the app; only a frame sets it.
     */
    val coverage: com.younes.pharmadex.data.DoseCoverageProfile? = null,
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
    var results by remember { mutableStateOf(DosePreviewOverride?.searchResults ?: emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    // The mockup's four stages, in its own order: 1 choose the medicine, 2 the method and the
    // patient, 3 the review, 4 the result. The screen used to jump straight to the result as soon
    // as a rule existed, which is not what the mockup draws (owner, 18 Dec 2026).
    var stage by remember(productId) { mutableStateOf(DosePreviewOverride?.stage ?: if ((productId ?: 0L) > 0L) 2 else 1) }
    // Which calculation methods each listed medicine actually has, read from the pack's own link
    // table (weight/age/fixed counts) rather than guessed from the name.
    // The method the person picked at stage 2. Null means nothing is chosen yet, and then no
    // patient fields are drawn: the methods are a choice first and inputs second (owner, 18 Dec 2026).
    var chosenMethod by remember { mutableStateOf(DosePreviewOverride?.method) }
    // The group the rules name, once it is picked: the band and the wording follow it (owner,
    // 24 Dec 2026). Null while the rules name only one, and cleared with the medicine.
    var chosenPopulation by remember { mutableStateOf<String?>(null) }
    // The inputs live on their own page, opened from the method step (owner, 24 Dec 2026: "نفتح
    // صفحة جديدة مستقلة ونشوف إيه بيعتمد على إيه"). Stage 2 stays the method and the group.
    var inputsPage by remember { mutableStateOf(false) }
    var chosenSourceDose by remember { mutableStateOf<GenericDoseRule?>(null) }
    var methodKeys by remember {
        mutableStateOf<Map<Long, List<String>>>(DosePreviewOverride?.methodKeys ?: emptyMap())
    }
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
    // Deterministic single-rule DoseEngine v3 state (weight / age / bsa / renal / fixed)
    var engineCoverage by remember { mutableStateOf<DoseCoverageProfile?>(null) }
    // Which input the reader said they have, and therefore which methods are listed under it:
    // "weight" (weight, weight+renal, fixed, bsa) or "age" (the age methods only). Main's
    // decision (ب), 19 Dec 2026: the input comes before the methods, and a method outside the
    // chosen input is not drawn at all.
    var engineInputMode by remember { mutableStateOf("weight") }
    var engineMethodCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    // Every rule's own age and weight band for this medicine, straight from the pack: the
    // screen's allowed range is computed from these, never typed in (main, 19 Dec 2026).
    var engineMethodBands by remember { mutableStateOf<List<DoseEngine.MethodBand>>(emptyList()) }
    var engineIndications by remember { mutableStateOf<List<String>>(emptyList()) }
    var heightCmText by remember { mutableStateOf("") }
    var scrText by remember { mutableStateOf("") }
    var patientFemale by remember { mutableStateOf(false) }
    var engineIndication by remember { mutableStateOf<String?>(null) }
    var engineSeverity by remember { mutableStateOf("") }
    var renalStatus by remember { mutableStateOf<Boolean?>(null) }
    var hepaticStatus by remember { mutableStateOf<Boolean?>(null) }
    var engineResult by remember { mutableStateOf<SingleDoseResult?>(null) }
    var engineEdge by remember { mutableStateOf<String?>(null) }
    // Why the engine refused, when it refused for a reason other than the age band.
    var engineNoRuleReason by remember { mutableStateOf<String?>(null) }
    var engineNoRuleCrcl by remember { mutableStateOf<Double?>(null) }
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
            com.younes.pharmadex.data.LocalDose.status(ctx)
        }
        // A pack on the device that passed its own SHA-256 at download is a release the calculator
        // can run on. The row in the pack can still close it ("pending review"), but its absence is
        // not a failed check: the doses pack has never carried a dose_calc_status row, so reading a
        // missing row as "could not check the release state" locked the whole calculator on a phone
        // holding a good pack (his screenshot, 1292). Fail closed only when there is no doses pack
        // at all, which is the only case where there is nothing to calculate from.
        val dosesOnDevice = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.pharmadex.data.DeviceDb.hasDatabase(ctx, com.younes.pharmadex.data.DeviceDb.Part.Doses)
        }
        releaseUnknown = status == null && !dosesOnDevice
        reviewPending = status != null && status != "open"
    }

    LaunchedEffect(query) {
        // A frame seeds its own list; nothing here should overwrite it.
        if (DosePreviewOverride?.searchResults?.isNotEmpty() == true) return@LaunchedEffect
        val q = query.trim()
        if (q.length < 2) { results = emptyList(); searching = false; return@LaunchedEffect }
        // The card below says "nothing found", so it must not appear while the search is still
        // running: an empty list and an unfinished search are different facts.
        searching = true
        delay(300)
        // The same search the catalogue screens use. CloudCatalogRepository.search selects
        // s_en, s_ar, subtitle and price from packages, and the catalogue view no longer has those
        // columns: the request came back 400, the repository turned it into Resource.Error, and the
        // screen drew "no results" for every query, Augmentin included (reported 11 Dec 2026 from
        // the shipped 1.0.256). PdCatalog.search is the path the search screen and home already use.
        // Three outcomes, not two: the catalogue answered with rows, the catalogue answered with
        // nothing, or the catalogue could not be read at all. Telling a person "no medicine with
        // that name" when the file is missing would be a false statement about their search.
        // A search that never returns is a blank page with no reason on it, which is exactly what he
        // saw on 1.0.21 (20 Dec 2026) for panadol and augmentin: the doses file was "ready" and the
        // screen answered with nothing. The catalogue's first open after a download can take a while,
        // so the wait is bounded and its end is a state the screen can say out loud.
        // The pack on the phone answers this search; nothing here calls the host. The 20-second cap
        // that used to wrap it turned a slow first read into "the catalogue could not be searched"
        // on a phone holding a complete pack (his verdicts on 1.0.61, 22 Dec 2026), so the search is
        // awaited and only an actual throw is reported as a failure - with the reason logged, so the
        // next report says which step failed instead of guessing.
        val found = try {
            loadCatalogResults(q, null, localContext = ctx)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            android.util.Log.w("PdDoseSearch", "dose medicine search failed: ${e::class.java.simpleName}: ${e.message}")
            Resource.Error(e.message ?: e::class.java.simpleName, isOffline = true)
        }
        // The dose calculator is a pharmacist's tool for medicines: cosmetics, supplements, herbal,
        // devices, biocides and "other" carry no dose rules and are not offered here (owner's
        // decision through main, 26 Dec 2026). They stay in search and the catalogue untouched.
        results = if (found is Resource.Success) {
            found.data.filter { com.younes.pharmadex.CategoryLabels.isDrugDepartment(it.category) }
        } else {
            emptyList()
        }
        searchFailed = found !is Resource.Success
        searching = false
    }

    val selectedKey = selectedId?.takeIf { it > 0L }?.let { "$selectedCategory:$it" } ?: selectedProductId
    LaunchedEffect(results) {
        if (DosePreviewOverride?.methodKeys?.isNotEmpty() == true) return@LaunchedEffect
        val rows = results.mapNotNull { it.rowNo.takeIf { r -> r > 0L } }
        methodKeys = if (rows.isEmpty()) {
            emptyMap()
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                LocalDoseGeneric.methodKeysByRow(ctx, rows)
            }
        }
    }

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
        if (frame != null) {
            lookup = frame.lookup
            val cov = frame.coverage
            if (cov != null) {
                engineCoverage = cov
                engineMethodCounts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.ruleCountsByMethod(ctx, cov)
                }
                engineMethodBands = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.methodBands(ctx, cov)
                }
                engineInputMode = if (cov.availableMethods.any { it != "age" }) "weight" else "age"
            }
            return@LaunchedEffect
        }
        chosenMethod = null
        chosenPopulation = null
        inputsPage = false
        chosenSourceDose = null
        engineCoverage = null
        engineMethodCounts = emptyMap()
        engineIndications = emptyList()
        engineIndication = null
        engineSeverity = ""
        renalStatus = null
        hepaticStatus = null
        engineResult = null
        engineEdge = null
        if (id != null) {
            lookup = ClinicalReference.doseRulesForProduct(id, ctx)
            val cov = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                DoseEngine.loadCoverageByLegacyRow(ctx, id)
            }
            engineCoverage = cov
            if (cov != null) {
                engineMethodCounts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.ruleCountsByMethod(ctx, cov)
                }
                engineMethodBands = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.methodBands(ctx, cov)
                }
                // The input the reader is offered first is the one this medicine can actually
                // serve: a product with only age methods opens on "بالسن" rather than on a weight
                // mode that has nothing under it.
                engineInputMode = if (cov.availableMethods.any { it != "age" }) "weight" else "age"
                if (chosenMethod == null && cov.availableMethods.size == 1) {
                    chosenMethod = cov.availableMethods.first()
                }
            }
            val detail = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val localPid = com.younes.pharmadex.data.LocalDetail.productIdForLegacyRow(ctx, id)
                localPid?.let {
                    com.younes.pharmadex.data.LocalDetail.detail(ctx, it, cat, id, if (arabic) "ar" else "en")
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
                val rn = com.younes.pharmadex.data.LocalDetail.legacyRowFor(ctx, pid)
                val d = com.younes.pharmadex.data.LocalDetail.detail(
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
            val cov = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                DoseEngine.loadCoverage(ctx, pid)
            }
            engineCoverage = cov
            if (cov != null) {
                engineMethodCounts = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.ruleCountsByMethod(ctx, cov)
                }
                engineMethodBands = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    DoseEngine.methodBands(ctx, cov)
                }
                // The input the reader is offered first is the one this medicine can actually
                // serve: a product with only age methods opens on "بالسن" rather than on a weight
                // mode that has nothing under it.
                engineInputMode = if (cov.availableMethods.any { it != "age" }) "weight" else "age"
                if (chosenMethod == null && cov.availableMethods.size == 1) {
                    chosenMethod = cov.availableMethods.first()
                }
            }
        }
    }

    // B-02: an Arabic keyboard types Arabic-Indic digits, and "\u0667\u0660".toDoubleOrNull() is null
    // with no error, so the dose silently never calculated. Normalise the digits, keep the comma rule.
    // Typed weight goes through the same 5..45 gate the slider has by construction; the slider's own
    // value is used when nothing is typed, so the two inputs can never mean different things.
    val rulePool = (lookup as? DoseLookup.Rules)?.rules.orEmpty()
    // One supported range, not two. This used to narrow the maximum to 45 kg whenever every rule in
    // the pool was written for children, while the line under the field promised 150: on Augmentin
    // a typed 50 was therefore rejected and the value read back as "—", which is what he reported
    // as the field clearing itself (18 Dec 2026). A weight the rule's own band excludes is the
    // rule's business and is answered by the applicability check, not by the parser.
    val weight = if (weightText.isBlank()) null else parseWeightKg(weightText, maxKg = WEIGHT_MAX_KG)
    val weightOutOfRange = weightText.isNotBlank() && weight == null &&
        normalizeDigits(weightText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull() != null
    // The age is whichever box the person filled: months when they typed months, years otherwise. The
    // years box used to mirror into the months box (25 years showed 300 months), which read as a
    // second, wrong age rather than the same age in another unit (his verdicts on 1.0.61, 22 Dec 2026).
    fun _num(t: String): Double? = normalizeDigits(t.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
    val ageMonths = _num(ageMonthsText) ?: _num(ageYearsText)?.times(12.0)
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
        // The generic rows are the file's own dose text and its own computed figures; nothing is
        // refused here, and nothing is calculated either.
        is DoseLookup.Generic -> false
        is DoseLookup.Failed -> false
        is DoseLookup.NotInstalled -> false
        // The reviewed sentence and the reviewed "no dose" are answers, not refusals: nothing is
        // being declined, so the label-directions fallback below does not fire for them.
        is DoseLookup.TextOnly -> false
        is DoseLookup.NoDose -> false
    }

    val tokens = ddTokens()
    // The four-theme layer: the header and the page background follow the appearance the person
    // picked (LIGHT / DARK / GLASS_DARK / GLASS_LIGHT), from FourTheme's own tokens.
    val four = com.younes.pharmadex.ui.theme.rememberFourThemeTokens()
    val doseStep = stage
    // Stage 2: the methods this product's own rules actually offer, derived from the rules rather
    // than a fixed list. A product with no per-kg rule never shows a weight chip. This is the
    // legacy rule pool's list; the engine's own list is built below from the card's method keys.
    val legacyMethodLabels = buildList {
        if (rulePool.any { it.mgPerKgLow != null || it.mgPerKgHigh != null }) add(if (arabic) "بالوزن" else "By weight")
        if (rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null }) add(if (arabic) "بالسن" else "By age")
        if (rulePool.any { it.fixedMgLow != null || it.fixedMgHigh != null }) add(if (arabic) "جرعة ثابتة" else "Fixed dose")
        if (rulePool.any { it.indicationKey.contains("renal") }) add(if (arabic) "كلوي" else "Renal")
        if (rulePool.any { it.indicationKey.contains("liver") || it.indicationKey.contains("hepatic") }) add(if (arabic) "كبدي" else "Hepatic")
    }
    // The product's own form, as the leaflet carries it. The default calculation method follows it,
    // and it is read from the standardised English form so the same tablet decides the same way in
    // the Arabic screen as in the English one.
    val doseForm = leaflet?.let { d ->
        if (arabic) d.dosageFormShortAr ?: d.dosageFormShortEn
        else d.dosageFormShortEn ?: d.dosageFormShortAr
    } ?: DosePreviewOverride?.form
    val formForDefault = leaflet?.let { d ->
        d.dosageFormStd ?: d.dosageFormStdAr ?: d.dosageFormShortEn ?: d.dosageFormShortAr
    } ?: DosePreviewOverride?.form
    val engineActive = engineCoverage != null && engineCoverage!!.availableMethods.isNotEmpty() && lookup !is DoseLookup.Rules
    val sourceProduct = (lookup as? DoseLookup.Generic)?.product
    val sourceMethods = remember(sourceProduct) { sourceProduct?.let(::sourceDosesByMethod).orEmpty() }
    val sourceOnly = !engineActive && sourceProduct != null
    // A product with nothing to calculate opens no calculator at all: no method step, no patient
    // fields, no result. One message says there is no dose data for it (owner, 25 Dec 2026:
    // "مش أي حاجة تفضل مفتوحة على الفاضي والمليان").
    val noDoseData = !engineActive && !sourceOnly && lookup is DoseLookup.NotCovered && stage >= 2
    val sourceTextAnswers = remember(sourceProduct) {
        sourceProduct?.shownRules.orEmpty().filter { it.isAnsweredWithoutDose }
    }
    val sourceUnclassified = remember(sourceProduct) {
        sourceProduct?.shownRules.orEmpty().filter { !it.isAnsweredWithoutDose && sourceDoseMethod(it) == null }
    }
    // The methods the pack states for this product, from its own coverage row. The list is not
    // narrowed by the values entered: the patient fields appear under the method the reader picks,
    // so hiding a method before the fields exist would leave nothing to pick and no way to type the
    // age. What the entered values decide is the answer: a missing age or weight is reported by the
    // engine cards, not by an empty list (main, 19 Dec 2026).
    val engineAgeReady = ageMonths != null
    val engineWeightReady = weight != null
    // Every method the pack lists for this medicine. Main's order is method, then inputs, then the
    // answer (12:05), which reverses the earlier inputs-first decision: the reader picks a method and
    // only then does the screen ask for the numbers that method needs.
    val methodCounts = if (engineActive) {
        // Only a method this medicine's own rules can answer with is offered: the counts come from
        // dose_rule_engine for the key, route and release, and a method with nothing behind it is
        // not drawn at all (owner, 25 Dec 2026). When the counts cannot be read at all, the coverage
        // row's own list stands rather than the section going blank.
        val counts = engineMethodCounts
        engineCoverage!!.availableMethods.mapNotNull { m ->
            val n = counts[m]
            when {
                n != null && n > 0 -> m to n
                n == null && counts.isEmpty() -> m to 1
                else -> null
            }
        }.toMap()
    } else if (sourceOnly) {
        sourceMethods.mapValues { (_, rows) -> rows.size }
    } else buildMap {
        rulePool.count { it.mgPerKgLow != null || it.mgPerKgHigh != null }.takeIf { it > 0 }?.let { put("weight", it) }
        rulePool.count { it.ageMinMonths != null || it.ageMaxMonths != null }.takeIf { it > 0 }?.let { put("age", it) }
        rulePool.count { it.fixedMgLow != null || it.fixedMgHigh != null }.takeIf { it > 0 }?.let { put("fixed", it) }
    }
    val methodChoices = methodCounts.keys.toList()
    // One list for the header and the card. The header used to count the legacy rule pool while the
    // card counted the engine's coverage, so a product the engine covers read "0 calculation
    // methods" above a card that listed three (reported from the phone, 19 Dec 2026).
    val methodLabels = if (engineActive) methodChoices.mapNotNull { methodLabel(it, arabic) } else legacyMethodLabels
    // The keys behind those labels, in the same order, so a header chip can switch the method.
    val methodLabelKeys = if (engineActive) methodChoices.filter { methodLabel(it, arabic) != null } else emptyList()
    // The method the screen opens on follows the product's form: a tablet or capsule starts on the
    // pack's fixed doses, a syrup, drops or suspension on its per-kilogram ones. The reader's own
    // pick always wins over it (owner, 25 Dec 2026).
    val defaultEngineMethod = if (engineActive && methodCounts.isNotEmpty()) {
        DoseEngine.defaultMethodForForm(formForDefault, methodChoices)
    } else null
    val selectedMethod = chosenMethod?.takeIf { it in methodCounts } ?: defaultEngineMethod
    // A method change starts a new patient. The age and weight typed for one method are not the
    // other method's inputs, and carrying them across printed a 20-year-old under a children's
    // population and a child's age under an adult-only one (QA round 2, 26 Dec 2026). The first
    // method the screen settles on is not a change, so opening the page keeps nothing it never had.
    var lastEngineMethodForInputs by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedMethod) {
        val m = selectedMethod
        if (lastEngineMethodForInputs != null && m != lastEngineMethodForInputs) {
            // A method change starts a new patient for the AGE: a child's age must not stand under
            // an adult-only method (QA round 2, 26 Dec 2026). The weight is not the old method's
            // input - every per-kilogram rule needs it, and wiping it made a rule that needs both
            // weight and age unreachable, which is the loop this screen was rebuilt to close
            // (29 Dec 2026: typing a weight then tapping "by age" left the card with no dose).
            ageYearsText = ""
            ageMonthsText = ""
        }
        lastEngineMethodForInputs = m
    }
    // The bounds the pack states for what is on screen: the chosen method's own bands, or, before a
    // method is chosen, the bands of the method the chosen input leads to.
    val enginePrimaryMethod = selectedMethod ?: "weight"
    // The methods whose own band contains the entered age, and the band of the method on screen.
    // Used only once the age exists: the method list stays unnarrowed before entry (his 19 Dec
    // decision), and a method that cannot answer for this age names its own band instead of the
    // screen blaming the age (main, 21 Dec 2026).
    val methodsCoveringAge = if (ageMonths == null) emptyList() else engineMethodBands
        .filter { b ->
            (b.ageMinMonths == null || ageMonths >= b.ageMinMonths - 0.01) &&
                (b.ageMaxMonths == null || ageMonths <= b.ageMaxMonths + 0.01)
        }
        .map { it.method }
        .distinct()
        .filter { it in methodCounts }
    // A method is offered as an alternative only when it can answer with what is on screen. An age
    // band is coverage, not patient eligibility: renal dosing needs a creatinine clearance and its
    // own applicability checks, so at 30 years "Weight + Renal (CrCl)" must never read as a
    // recommended substitute for the method he picked (main, 21 Dec 2026). The chosen method's own
    // refusal stays exactly as it was.
    val scrReady = (normalizeDigits(scrText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.')
        .toDoubleOrNull() ?: 0.0) > 0.0
    val alternativeMethods = methodsCoveringAge.filter { it != selectedMethod }.filter { m ->
        when (m) {
            "renal" -> scrReady
            "bsa" -> false
            "weight" -> weight != null
            else -> true
        }
    }
    val selectedBands = engineMethodBands.filter { it.method == selectedMethod }
    val selectedBandMin = selectedBands.mapNotNull { it.ageMinMonths }.minOrNull()
    val selectedBandMax = selectedBands.mapNotNull { it.ageMaxMonths }.maxOrNull()
    val enginePopulationsForMethod = enginePopulations(engineMethodBands, enginePrimaryMethod)
    val activePopulation = chosenPopulation?.takeIf { p -> enginePopulationsForMethod.any { it.key == p } }
    val engineRange = engineRangeFor(engineMethodBands, enginePrimaryMethod, ageMonths, activePopulation)
    LaunchedEffect(engineCoverage, selectedMethod, ageMonths) {
        val cov = engineCoverage ?: return@LaunchedEffect
        val m = selectedMethod ?: return@LaunchedEffect
        if (m == "fixed" || cov.needsIndicationPick) {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                DoseEngine.availableIndications(ctx, cov, m, ageMonths)
            }
            engineIndications = list
            // One indication is not a choice; several are. Nothing is picked on the reader's behalf:
            // a rule chosen for them is a dose they did not ask for (safety review, 25 Dec 2026).
            if (engineIndication != null && engineIndication !in list) engineIndication = null
            if (engineIndication == null && list.size == 1) engineIndication = list.first()
        } else {
            engineIndications = emptyList()
            engineIndication = null
        }
    }
    val selectedSourceRows = sourceMethods[selectedMethod].orEmpty()
    val selectedSourceRule = chosenSourceDose?.takeIf { it in selectedSourceRows }
        ?: DosePreviewOverride?.sourceDoseId?.let { id -> selectedSourceRows.firstOrNull { it.doseId == id } }
    val sourceSteps = sourceOnly && stage >= 2
    val brand = tokens.brand
    val emerald = tokens.emerald
    val amber = tokens.accentLookalike

    DdScreenFrame(
        tokens = tokens,
        background = four.canvas,
        header = {
            // The mockup's own header per stage: the medicine's name at 2 and 4, the review at 3.
            val formLine = leaflet?.let { d ->
                if (arabic) d.dosageFormShortAr ?: d.dosageFormShortEn else d.dosageFormShortEn ?: d.dosageFormShortAr
            }?.takeIf { it.isNotBlank() }
            // No count when there is nothing to count: with no age entered the engine offers no
            // method yet, and "0 calculation methods" above a card that says "enter the age" is the
            // same contradiction in another place (main, 19 Dec 2026).
            val methodCountLine: String? = if (methodLabels.isEmpty()) null else if (arabic) {
                when (methodLabels.size) {
                    1 -> "طريقة حساب واحدة موثّقة"
                    else -> methodLabels.size.toString() + " طرق حساب متاحة"
                }
            } else {
                when (methodLabels.size) {
                    1 -> "1 reviewed calculation method"
                    else -> methodLabels.size.toString() + " calculation methods"
                }
            }
            DoseHeaderFour(
                tokens = four,
                ar = arabic,
                title = when (stage) {
                    1 -> if (arabic) "اختيار الدواء" else "Choose a medicine"
                    2 -> selectedName ?: (if (arabic) "اختيار الدواء" else "Choose a medicine")
                    3 -> if (sourceOnly) (if (arabic) "اختيار الجرعة والغرض" else "Choose a dose and indication")
                        else if (arabic) "مراجعة قبل الحساب" else "Review before calculating"
                    // A generic answer is not a calculated dose: nothing was worked out, the file's
                    // own rows are shown, so the header must not claim a calculation.
                    else -> when {
                        !engineActive && lookup is DoseLookup.Generic && arabic -> "الجرعة كما وردت في المصدر"
                        !engineActive && lookup is DoseLookup.Generic -> "The dose as the source states it"
                        arabic -> "نتيجة الجرعة المحسوبة"
                        else -> "The calculated dose"
                    }
                },
                subtitle = when (stage) {
                    1 -> if (arabic) "اختار الدواء بالتركيز والشكل لعرض طرق الحساب المتاحة فقط"
                    else "Pick the medicine by strength and form to see the methods it has"
                    2 -> if (!engineActive && lookup is DoseLookup.Generic) {
                        formLine ?: if (arabic) "الجرعة كما وردت في المصدر" else "The dose as the source states it"
                    } else {
                        listOfNotNull(formLine, methodCountLine).joinToString(" · ")
                    }
                    3 -> if (sourceOnly) {
                        if (arabic) "اختار القاعدة من بين الأغراض المسجلة · بلا حساب" else "Choose a rule by its recorded indication · no calculation"
                    } else if (arabic) "تحقق من البيانات وطريقة الحساب والتنبيهات السريرية"
                    else "Check the data, the method and the clinical cautions"
                    // The generic answer counts no methods: nothing is chosen and nothing is
                    // calculated, so the line says what the card holds instead.
                    else -> if (!engineActive && lookup is DoseLookup.Generic) {
                        if (arabic) "بلا حساب · نصوص المصدر كما هي" else "No calculation · the source's own wording"
                    } else {
                        listOfNotNull(formLine, methodCountLine).joinToString(" · ")
                    }
                },
                step = if (sourceSteps) stage - 1 else stage,
                steps = if (sourceSteps) 3 else 4,
                methods = methodLabels,
                methodKeys = methodLabelKeys,
                selectedMethodKey = selectedMethod,
                onMethodClick = { k ->
                    // The header chips switch the method, like the cards below them do.
                    chosenMethod = k
                    chosenSourceDose = null
                    engineEdge = null
                    engineInputMode = if (k == "age") "age" else "weight"
                    if (stage < 2) stage = 2
                },
                onBack = if (stage > 1) ({ stage -= 1 }) else onBack,
                onStepClick = { target ->
                    val destination = if (sourceSteps) target + 1 else target
                    if (destination in 1 until stage) stage = destination
                },
            )
        },
        bottomBar = { PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab) },
    ) {
        if (!noDoseData) DoseStepper(
            step = if (sourceSteps) stage - 1 else stage,
            steps = if (sourceSteps) 3 else 4,
            tokens = four,
            ar = arabic,
            stageLabel = when (stage) {
                1 -> if (arabic) "الدواء" else "Medicine"
                2 -> if (arabic) "بيانات المريض" else "Patient"
                3 -> if (arabic) "المراجعة" else "Review"
                else -> if (arabic) "النتيجة" else "Result"
            },
            onStepClick = { target ->
                val destination = if (sourceSteps) target + 1 else target
                if (destination in 1 until stage) stage = destination
            },
        )
        if (reviewPending) {
            val missingChanging = releaseUnknown && com.younes.pharmadex.data.DeviceDb.dosesDb(ctx) == null
            // Off by the person's own choice is not a missing download: the card says so and the
            // button beside it turns the pack back on instead of accusing the phone of a fault.
            val dosesOffByChoice = missingChanging &&
                !com.younes.pharmadex.data.PackPrefs.isChosen(ctx, com.younes.pharmadex.data.DeviceDb.Part.Doses)
            DdNoticeCard(
                icon = PdIcons.Info,
                tint = amber,
                title = when {
                    dosesOffByChoice -> if (arabic) "قاعدة الجرعات مقفولة باختيارك" else "Dose rules are off by your choice"
                    missingChanging -> if (arabic) "قاعدة الجرعات غير محمّلة" else "Dosing database not downloaded"
                    releaseUnknown -> if (arabic) "تعذّر التحقق من حالة الإصدار" else "Release state unavailable"
                    else -> if (arabic) "قواعد الجرعات تحت المراجعة" else "Dosing rules pending clinical review"
                },
                body = when {
                    dosesOffByChoice -> if (arabic) "شغّل حزمة الجرعات من صفحة قواعد البيانات لتشغيل الحاسبة بدون إنترنت."
                        else "Turn the dose rules pack back on in the database page to use the calculator offline."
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

        if (stage == 1) {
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
                    onClear = {
                        query = ""
                        results = emptyList()
                        searchFailed = false
                    },
                )
                if (query.trim().isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    com.younes.pharmadex.ui.components.FusionToolIntroBanner(
                        title = if (arabic) "حاسبة الجرعات السريرية" else "Clinical Dose Calculator",
                        subtitle = if (arabic) "احسب الجرعة الدقيقة بالوزن والعمر مع حدود الأمان اليومية والتركيزات المتاحة."
                        else "Calculate exact weight- and age-based doses with daily safety limits and available strengths.",
                        accent = Color(0xFF10B981),
                        pills = listOf(
                            (if (arabic) "بالوزن (كجم)" else "By weight (kg)") to Color(0xFF10B981),
                            (if (arabic) "بالعمر" else "By age") to Color(0xFF0EA5E9),
                        ),
                        examples = listOf("Paracetamol", "Amoxicillin", "Ibuprofen"),
                        examplesLabel = if (arabic) "أمثلة سريعة:" else "Quick examples:",
                        onPickExample = { query = it },
                    )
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
                                            // Tapping a recent medicine runs its search. It used to
                                            // only set the selection, which left the screen looking
                                            // untouched: no query, no results, nothing (owner, 18 Dec
                                            // 2026: "لما بضغط عليها ما بتظهرش أي نتيجة").
                                            query = chip.label(arabic)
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
            }
            Spacer(Modifier.height(12.dp))
            val shownRows = shownSuggestions(ctx, results, arabic)
                val perDisplay = displayCounts(shownRows)
                if (shownRows.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (arabic) "المستحضرات المتاحة (" + shownRows.size.toString() + ")"
                            else shownRows.size.toString() + " medicines",
                            style = ddSt(11f, FontWeight.ExtraBold, tokens.textSecondary),
                        )
                        Text(
                            if (arabic) "يعرض الطرق الموثّقة فقط" else "Reviewed methods only",
                            style = ddSt(11f, FontWeight.SemiBold, brand),
                        )
                    }
                }
                if (searching && query.trim().length >= 2) {
                    Spacer(Modifier.height(4.dp))
                    DdCard(tokens = tokens, radius = 20.dp) {
                        Text(
                            if (arabic) "جارٍ البحث في الكتالوج..." else "Searching the catalogue...",
                            style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                        )
                        Spacer(Modifier.height(8.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = brand,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                // A search that finished with nothing is a state of its own: before this the card
                // simply showed the hint text and no list, so a typo looked like a screen that had
                // not answered (main, 18 Dec 2026).
                if (!searching && shownRows.isEmpty() && query.trim().length >= 2) {
                    Spacer(Modifier.height(4.dp))
                    DdCard(tokens = tokens, radius = 20.dp) {
                        Text(
                            if (searchFailed) {
                                if (arabic) "تعذّر البحث في الكتالوج" else "The catalogue could not be searched"
                            } else {
                                if (arabic) "لا يوجد دواء بهذا الاسم" else "No medicine with that name"
                            },
                            style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (searchFailed) {
                                if (arabic) {
                                    "تعذّر فتح بيانات الأدوية على هذا الهاتف، فلم يُبحث في أي شيء. لو الملف ناقص، نزّله من صفحة التحديثات."
                                } else {
                                    "The phone's medicine data could not be opened, so nothing was searched. If the file is missing, download it from the updates page."
                                }
                            } else if (arabic) {
                                "حاسبة الجرعة للأدوية فقط، والمستحضرات التجميلية والمكملات والأجهزة ليست هنا. لو الاسم دواء، جرّب اسمًا أقصر أو تحقّق من الإملاء."
                            } else {
                                "The dose calculator covers medicines only - cosmetics, supplements and devices are not listed here. If the name is a medicine, try a shorter one or check the spelling."
                            },
                            style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                        if (searchFailed) {
                            Spacer(Modifier.height(10.dp))
                            DdPrimaryButton(
                                label = if (arabic) "فتح صفحة تحميل قواعد البيانات"
                                else "Open database downloads",
                                tokens = tokens,
                                onClick = onOpenUpdates,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                shownRows.forEach { shown ->
                    val row = shown.row
                    Spacer(Modifier.height(8.dp))
                    DoseMedicineCard(
                        tokens = tokens,
                        name = (if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn).orEmpty(),
                        strength = shown.strength,
                        form = shown.form,
                        ingredient = if (arabic) (row.ingredientAr ?: row.ingredientEn) else row.ingredientEn,
                        company = shown.company,
                        methods = methodKeys[row.rowNo] ?: emptyList(),
                        arabic = arabic,
                        accent = brand,
                        onClick = {
                            val pid = row.productId?.takeIf { it.isNotBlank() }
                            val rn = row.rowNo.takeIf { it > 0L }
                                ?: pid?.let { com.younes.pharmadex.data.LocalDetail.legacyRowFor(ctx, it) }
                            if (pid != null || rn != null) {
                                selectedCategory = row.category.ifBlank { "drugs" }
                                // Product id first, so the row that was tapped is the row that opens.
                                selectedProductId = pid
                                selectedId = if (pid == null) rn else null
                                selectedName = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                                query = ""; results = emptyList()
                                stage = 2
                            }
                        },
                    )
                }
        }

        if (stage >= 2 && selectedKey != null) {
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
                        PdIcon(PdIcons.Pill, null, Color.White, size = 22.dp)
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
                            // The mockup draws the way back to the picker in the accent colour, not
                            // in body ink: it is the one control on the card that leaves the screen.
                            if (arabic) "تغيير" else "Change",
                            style = ddSt(10.5f, FontWeight.ExtraBold, brand),
                            maxLines = 1,
                        )
                    }
                }
                if (!refused && lookup is DoseLookup.Rules && stage < 4) {
                    Spacer(Modifier.height(10.dp))
                    DdPill(
                        text = if (arabic) "قاعدة موثقة" else "Reviewed rule",
                        background = tokens.emeraldSurface,
                        foreground = tokens.emerald,
                        border = tokens.emeraldBorder,
                    )
                }
            }

            if (stage == 2 && !inputsPage) {
                // The mockup's stage 2 opens with the methods this medicine has, then the patient.
                DoseMethodSection(
                    tokens = tokens,
                    arabic = arabic,
                    accent = brand,
                    methods = methodChoices,
                    chosen = selectedMethod,
                    ruleCounts = methodCounts,
                    sourceOnly = sourceOnly,
                    unusable = emptySet(),
                    onChoose = { method ->
                        chosenMethod = method
                        chosenSourceDose = null
                        // The input segment above follows the method that was picked, so a tap that
                        // chooses "by age" cannot leave the card still asking for a weight - the
                        // chips looked tappable and the screen did not move (his QA, 21 Dec 2026).
                        engineInputMode = if (method == "age") "age" else "weight"
                        if (sourceOnly) stage = 3
                    },
                )
                Spacer(Modifier.height(12.dp))
            }
            if (stage == 2 && engineActive && selectedMethod != null && engineEdge == "out_of_range") {
                // One short line with the allowed range, and the fields stay on screen so the value
                // can be corrected in place (main, 19 Dec 2026).
                EngineRangeCard(
                    range = engineRange,
                    arabic = arabic,
                    tokens = tokens,
                    showAge = selectedMethod == "age",
                    showWeight = selectedMethod != "age",
                )
                Spacer(Modifier.height(12.dp))
            }
            if (stage == 2 && engineActive && selectedMethod != null) {
                val cov = engineCoverage!!
                when (engineEdge) {
                    "no_rule" -> EngineNoRuleCard(
                        coverage = cov,
                        medicineName = selectedName,
                        ageYearsText = ageYearsText.ifBlank { ageMonthsText },
                        arabic = arabic,
                        tokens = tokens,
                        onEditAge = { engineEdge = null },
                        reason = engineNoRuleReason,
                        crclMlMin = engineNoRuleCrcl,
                        methodLabel = methodLabel(selectedMethod, arabic),
                        methodBandMinMonths = selectedBandMin,
                        methodBandMaxMonths = selectedBandMax,
                        alternatives = alternativeMethods
                            .mapNotNull { k -> methodLabel(k, arabic)?.let { label -> k to label } },
                        onPickMethod = { k ->
                            chosenMethod = k
                            chosenSourceDose = null
                            engineEdge = null
                            engineInputMode = if (k == "age") "age" else "weight"
                        },
                        onChangeMedicine = { engineEdge = null; stage = 1 },
                    )
                    "missing_age" -> EngineNeedInputCard(
                        ageMissing = true,
                        weightMissing = false,
                        medicineName = selectedName,
                        arabic = arabic,
                        tokens = tokens,
                        ageYearsText = ageYearsText,
                        ageMonthsText = ageMonthsText,
                        onAgeYearsChange = { t ->
                            ageYearsText = t
                            ageMonthsText = ""
                            engineEdge = null
                        },
                        onAgeMonthsChange = { t ->
                            ageMonthsText = t
                            ageYearsText = ""
                            engineEdge = null
                        },
                    )
                    "missing_weight" -> EngineMissingWeightCard(
                        coverage = cov,
                        medicineName = selectedName,
                        arabic = arabic,
                        tokens = tokens,
                        onSaveWeight = { newW ->
                            weightText = newW
                            engineEdge = null
                            val parsedW = normalizeDigits(newW.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                            val res = DoseEngine.matchAndCalculate(
                                ctx, cov,
                                PatientCalcInput(
                                    method = selectedMethod,
                                    ageMonths = ageMonths,
                                    weightKg = parsedW,
                                    heightCm = normalizeDigits(heightCmText.trim()).replace('٫', '.').replace(',', '.').toDoubleOrNull(),
                                    serumCreatinine = normalizeDigits(scrText.trim()).replace('٫', '.').replace(',', '.').toDoubleOrNull(),
                                    isFemale = patientFemale,
                                    indicationGroup = engineIndication,
                                    severityTier = engineSeverity,
                                    hasRenalImpairment = renalStatus,
                                    hasHepaticImpairment = hepaticStatus,
                                ),
                            )
                            if (res is SingleDoseResult.OutOfCoverage) {
                                engineEdge = "no_rule"
                                engineNoRuleReason = res.reason
                                engineNoRuleCrcl = res.crclMlMin
                            } else if (res is SingleDoseResult.MissingAge) {
                                engineEdge = "missing_age"
                            } else {
                                engineResult = res
                                stage = 3
                            }
                        },
                        onSwitchToAge = {
                            chosenMethod = "age"
                            engineEdge = null
                        },
                    )
                    else -> {
                    if (!inputsPage) {
                        DdCard(tokens = tokens, radius = 24.dp) {
                            EnginePopulationBlock(
                                populations = enginePopulationsForMethod,
                                chosen = activePopulation,
                                onChoose = { p -> chosenPopulation = p; engineEdge = null },
                                range = engineRange,
                                arabic = arabic,
                                tokens = tokens,
                                method = selectedMethod,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (arabic) "العمر الأول، وبعده الوزن يتفتح على مدى الفئة."
                                else "Age first; the weight then opens on the group's own range.",
                                style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        DdPrimaryButton(
                            label = if (arabic) "كمّل المدخلات" else "Continue to inputs",
                            tokens = tokens,
                            onClick = { inputsPage = true },
                            modifier = Modifier.fillMaxWidth().testTag("open-inputs"),
                        )
                    } else {
                        Row(
                            Modifier.fillMaxWidth().clickable { inputsPage = false },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (arabic) "← المدخلات" else "← Inputs",
                                style = ddSt(12f, FontWeight.ExtraBold, brand),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        EnginePatientSection(
                            coverage = cov,
                            method = selectedMethod,
                            arabic = arabic,
                            tokens = tokens,
                            accent = brand,
                            weightText = weightText,
                            // The pack's own band is the gate, not a message after the fact (owner,
                            // 24 Dec 2026): a weight outside what this medicine is recorded for is
                            // refused as it is typed, so a dose is never calculated from a number the
                            // file does not cover.
                            // The box keeps exactly what was typed, even outside the pack's band: a
                            // field that silently emptied itself read as a broken input, and the
                            // person never learned why (owner, 24 Dec 2026). The value stays, the red
                            // line under the field names the allowed range, and the review step
                            // refuses to calculate from it (engineEdge = "out_of_range").
                            onWeightChange = { t ->
                                weightText = t
                                engineEdge = null
                            },
                            ageYearsText = ageYearsText,
                            ageMonthsText = ageMonthsText,
                            // Same rule for the age: keep the number, say why it cannot be used.
                            onAgeYearsChange = { t ->
                                ageYearsText = t
                                // One age, one box: the other one empties instead of showing the same
                                // age converted, which is what put 300 months beside 25 years.
                                ageMonthsText = ""
                                engineEdge = null
                            },
                            onAgeMonthsChange = { t ->
                                ageMonthsText = t
                                ageYearsText = ""
                                engineEdge = null
                            },
                            heightCmText = heightCmText,
                            onHeightChange = { heightCmText = it; engineEdge = null },
                            scrText = scrText,
                            onScrChange = { scrText = it; engineEdge = null },
                            isFemale = patientFemale,
                            onSexChange = { patientFemale = it },
                            indications = engineIndications,
                            selectedIndication = engineIndication,
                            onIndicationChange = { engineIndication = it },
                            severity = engineSeverity,
                            onSeverityChange = { engineSeverity = it },
                            renalStatus = renalStatus,
                            onRenalStatusChange = { renalStatus = it },
                            hepaticStatus = hepaticStatus,
                            onHepaticStatusChange = { hepaticStatus = it },
                            range = engineRange,
                            populations = enginePopulationsForMethod,
                            chosenPopulation = activePopulation,
                            onChoosePopulation = { p ->
                                chosenPopulation = p
                                // A group change is a new band: the refusal that belonged to the old
                                // one must not stay on screen (owner, 24 Dec 2026).
                                engineEdge = null
                            },
                        )
                        if (engineEdge == "missing_height" || engineEdge == "missing_scr") {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (engineEdge == "missing_height") {
                                    if (arabic) "يرجى إدخال الطول بالسنتيمتر لحساب مسطح الجسم (BSA)."
                                    else "Please enter height in cm to calculate BSA."
                                } else {
                                    if (arabic) "يرجى إدخال قيمة كرياتينين الدم (SCr) لحساب تصفية الكرياتينين."
                                    else "Please enter serum creatinine (SCr) to compute CrCl."
                                },
                                style = ddSt(11f, FontWeight.Bold, tokens.accentDanger),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        DdPrimaryButton(
                            label = if (arabic) "مراجعة قبل الحساب" else "Review before calculating",
                            tokens = tokens,
                            onClick = {
                                val parsedW = normalizeDigits(weightText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                                val parsedH = normalizeDigits(heightCmText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                                val parsedScr = normalizeDigits(scrText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull()
                                if (engOutOfRange(
                                        engineRange,
                                        ageMonths = if (selectedMethod == "age") ageMonths else null,
                                        // The weight travels with every method: a per-kilogram
                                        // rule cannot be read without it, and the reader typed it
                                        // on this screen (29 Dec 2026).
                                        weightKg = parsedW,
                                    )
                                ) {
                                    // Outside the pack's own bounds: the screen refuses to compute and
                                    // says the range, instead of drawing an empty result (main, 19 Dec 2026).
                                    engineEdge = "out_of_range"
                                } else {
                                val res = DoseEngine.matchAndCalculate(
                                    ctx, cov,
                                    PatientCalcInput(
                                        method = selectedMethod,
                                        ageMonths = ageMonths,
                                        weightKg = parsedW,
                                        heightCm = parsedH,
                                        serumCreatinine = parsedScr,
                                        isFemale = patientFemale,
                                        indicationGroup = engineIndication,
                                        severityTier = engineSeverity,
                                        hasRenalImpairment = renalStatus,
                                        hasHepaticImpairment = hepaticStatus,
                                    ),
                                )
                                when (res) {
                                    is SingleDoseResult.MissingWeight -> engineEdge = "missing_weight"
                                    is SingleDoseResult.MissingAge -> engineEdge = "missing_age"
                                    is SingleDoseResult.MissingHeight -> engineEdge = "missing_height"
                                    is SingleDoseResult.MissingCreatinine -> engineEdge = "missing_scr"
                                    is SingleDoseResult.OutOfCoverage -> {
                                        engineEdge = "no_rule"
                                        engineNoRuleReason = res.reason
                                        engineNoRuleCrcl = res.crclMlMin
                                    }
                                    else -> {
                                        engineEdge = null
                                        engineResult = res
                                        stage = 3
                                    }
                                }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    }
                }
            }
            if (stage == 2 && !engineActive && !sourceOnly && selectedMethod != null) DdCard(tokens = tokens, radius = 24.dp) {
                DdCardTitle(if (arabic) "بيانات المريض" else "Patient details", tokens)
                Spacer(Modifier.height(10.dp))
                // No either-or switch (his words, 20:18): weight in kg and age are on screen at the
                // same time, one under the other, both editable. The switch was the bug: choosing a
                // side wiped the other value, so a rule that needs both could never be satisfied.
                if (showWeight && chosenMethod == "weight") {
                    // The mockup's stage 2 takes the patient as typed fields, not sliders (owner,
                    // 18 Dec 2026: every stage matches the mockup). The value stays on the card as a
                    // read-out, so the typed number is never the only trace of what was entered.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "الوزن" else "Weight",
                            style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (arabic) (weight?.let { fmt(it) + " كجم" } ?: "—")
                            else ArNum.measure(weight?.let { fmt(it) } ?: "—", "kg", false),
                            style = ddSt(14f, FontWeight.ExtraBold, brand),
                            modifier = Modifier.testTag("weight-value"),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    NumberField(
                        label = if (arabic) "الوزن (كجم)" else "Weight (kg)",
                        value = weightText,
                        onValue = { weightText = it; weightConfirmed = false },
                        arabic = arabic,
                        modifier = Modifier.fillMaxWidth(),
                        tag = "weight",
                    )
                    if (weightOutOfRange) {
                        Spacer(Modifier.height(4.dp))
                        // Built from the parser's own bounds, so the promise and the check cannot
                        // drift apart again.
                        Text(
                            if (arabic) "الوزن المدعوم في الحاسبة بين " + ltrRun(fmt(WEIGHT_MIN_KG)) + " و " + ltrRun(fmt(WEIGHT_MAX_KG)) + " كجم"
                            else "Supported weight range in calculator is " + fmt(WEIGHT_MIN_KG) + "–" + fmt(WEIGHT_MAX_KG) + " kg",
                            // Neutral: this states the range, the red line above says what is wrong
                            // (owner, 24 Dec 2026 - one red line per field, and it is the error).
                            style = ddSt(10.5f, FontWeight.SemiBold, tokens.textSecondary),
                        )
                    }
                    // Two groups: the weight group ends here and the age group starts at group spacing.
                    Spacer(Modifier.height(GapGroup))
                }
                // Both blocks, always: the age block used to be the else of the weight block, so it
                // disappeared the moment the weight was shown.
                if (showAge && chosenMethod == "age") {
                    // One slider for the whole age (Moa, 2026-12-11: "شريط واحد للسنين والشهور"),
                    // moved in months, with the value above it written as years and months the way
                    // the weight block writes كجم above its own slider. The two typed fields stay
                    // underneath as the optional exact entry, and every path writes both of them,
                    // so the three controls can never disagree.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (arabic) "العمر" else "Age",
                            style = ddSt(11f, FontWeight.Bold, tokens.textSecondary),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            ageHuman(ageMonths, arabic),
                            style = ddSt(14f, FontWeight.ExtraBold, brand),
                            modifier = Modifier.testTag("age-value"),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (ageMonths != null && ageMonths!! > AGE_MAX_MONTHS) {
                        Text(
                            if (arabic) "العمر فوق 18 سنة، اكتبه في حقل السنين بالأسفل."
                            else "Above 18 years, enter it in the years field below.",
                            style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NumberField(
                            label = if (arabic) "بالسنين" else "Years",
                            value = ageYearsText,
                            onValue = { t ->
                                ageYearsText = t
                                ageMonthsText = ""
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
                                ageYearsText = ""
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

            // Nothing to review until a method is chosen: the fields belong to the method, and a
            // review of a patient nobody described is a screen that guesses.
            if (stage == 2 && !engineActive && !sourceOnly && selectedMethod != null) {
                Spacer(Modifier.height(12.dp))
                DdPrimaryButton(
                    label = if (arabic) "مراجعة الجرعة" else "Review the dose",
                    tokens = tokens,
                    onClick = { stage = 3 },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (stage == 3 && engineActive) {
                val resComp = engineResult as? SingleDoseResult.Computed
                val srcLabel = resComp?.rule?.ruleId ?: engineCoverage?.keyCode
                DoseReviewSection(
                    tokens = tokens,
                    arabic = arabic,
                    accent = brand,
                    medicine = selectedName,
                    form = leaflet?.let { d ->
                        if (arabic) d.dosageFormShortAr ?: d.dosageFormShortEn
                        else d.dosageFormShortEn ?: d.dosageFormShortAr
                    },
                    ingredient = resComp?.rule?.let { if (arabic) it.nameAr ?: it.nameEn else it.nameEn ?: it.nameAr },
                    weight = normalizeDigits(weightText.trim()).replace('٫', '.').replace('،', '.').replace(',', '.').toDoubleOrNull(),
                    ageMonths = ageMonths,
                    methods = listOfNotNull(methodLabel(selectedMethod, arabic)),
                    sourceTitle = srcLabel,
                    onCalculate = { stage = 4 },
                    onChangeMedicine = { stage = 1 },
                )
                val caution = if (arabic) resComp?.clinicalWarningAr else resComp?.clinicalWarningEn
                if (!caution.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    DdNoticeCard(
                        icon = PdIcons.Info,
                        tint = amber,
                        title = if (arabic) "تنبيه سريري" else "Clinical caution",
                        body = caution,
                        tokens = tokens,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            if (stage == 4 && engineActive && engineResult != null) {
                EngineDoseResultSection(
                    result = engineResult!!,
                    medicineName = selectedName,
                    arabic = arabic,
                    tokens = tokens,
                    onNewCalc = {
                        stage = 1
                        engineResult = null
                        engineEdge = null
                        chosenMethod = null
                    },
                    onOpenReminders = onOpenReminders,
                )
            }
            if (stage == 3 && !engineActive && !sourceOnly) {
                // The mockup's review stage: the medicine, the patient as entered, the method the
                // values are driving, and the one button that moves to the answer. It states the
                // rule's own source, so the review is against the label and not against us.
                DoseReviewSection(
                    tokens = tokens,
                    arabic = arabic,
                    accent = brand,
                    medicine = selectedName,
                    form = leaflet?.let { d ->
                        if (arabic) d.dosageFormShortAr ?: d.dosageFormShortEn
                        else d.dosageFormShortEn ?: d.dosageFormShortAr
                    },
                    ingredient = (lookup as? DoseLookup.Rules)?.ingredientLabel,
                    weight = weight,
                    ageMonths = ageMonths,
                    // The method that produced the number, not every method the medicine offers: a
                    // review screen listing both tells a clinician both drove the calculation
                    // (main, 18 Dec 2026).
                    methods = listOfNotNull(
                        methodLabel(
                            chosenMethod ?: when {
                                // The method the rule itself is written on, when the screen has not
                                // recorded a choice: the review must never answer "—" to "which
                                // method produced this number".
                                rulePool.any { it.mgPerKgLow != null || it.mgPerKgHigh != null } -> "weight"
                                rulePool.any { it.ageMinMonths != null || it.ageMaxMonths != null } -> "age"
                                rulePool.any { it.fixedMgLow != null || it.fixedMgHigh != null } -> "fixed"
                                else -> null
                            },
                            arabic,
                        ),
                    ),
                    sourceTitle = (lookup as? DoseLookup.Rules)?.rules?.firstOrNull()?.sourceTitle,
                    onCalculate = { stage = 4 },
                    onChangeMedicine = { stage = 1 },
                )
                Spacer(Modifier.height(12.dp))
            }

                // The legacy cards describe the retired reader's answer. With the engine driving the
                // screen they contradicted it: "no dosing rule recorded for this product" sat above
                // three methods and ten rules, because LocalDose now answers "not this pack" instead
                // of a defect (main, 19 Dec 2026). Engine state is drawn by the engine cards only.
                val state = lookup
                if (!engineActive) when (state) {
                    null -> Card {
                        Text(if (arabic) "جاري تحميل القواعد…" else "Loading rules…",
                            style = if (arabic) PdType.Body.ar() else PdType.Body)
                    }

                    is DoseLookup.NotCovered -> if (stage >= 2) Card {
                        // One message and one action. A product with no rule has no calculator, so the
                        // card does not pretend a step is missing and does not point at a flow that
                        // will never open (owner, 25 Dec 2026).
                        Text(
                            if (arabic) "لا توجد بيانات جرعة لهذا الصنف" else "No dose data for this product",
                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (leafletMissing) {
                                if (arabic) "لا توجد قاعدة جرعة مسجلة لهذا المستحضر، ولا نشرة دوائية له بعد، فالحاسبة لا تفتح له ولا تحسب أي رقم."
                                else "No dosing rule is recorded for this product, and it has no leaflet yet, so the calculator does not open for it and no figure is calculated."
                            } else {
                                if (arabic) "لا توجد قاعدة جرعة مسجلة لهذا المستحضر، فالحاسبة لا تفتح له ولا تحسب أي رقم. جرعة المستحضر كما وردت في نشرته معروضة في صفحة الدواء، وليست بديلًا عن قرار الطبيب."
                                else "No dosing rule is recorded for this product, so the calculator does not open for it and no figure is calculated. Its own label dosing is on the medicine page, and it is not a substitute for a prescriber's decision."
                            },
                            style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                            else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                        )
                        Spacer(Modifier.height(8.dp))
                        DdQuietButton(
                            if (arabic) "اختيار دواء آخر" else "Choose another medicine",
                            tokens,
                            onClick = {
                                selectedId = null
                                selectedProductId = null
                                selectedName = null
                                lookup = null
                                query = ""
                                results = emptyList()
                                stage = 1
                            },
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
                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            body,
                            style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                            else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                        )
                        if ((conflict || strengthMiss || suspended) && !state.detail.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (if (suspended) (if (arabic) "ملاحظة القاعدة: " else "The rule's note: ")
                                 else if (strengthMiss) (if (arabic) "القاعدة مكتوبة لقوة: " else "Rule written for: ")
                                 else (if (arabic) "سجل الكتالوج: " else "Catalog record: ")) + state.detail,
                                style = if (arabic) PdType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                else PdType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                            )
                        }
                    }

                    is DoseLookup.NotInstalled -> Card {
                        Text(
                            if (arabic) "ملف التفاعلات والجرعات غير محمّل على هذا الهاتف بعد، فلا توجد قاعدة جرعات لعرضها."
                            else "The interactions and doses file is not on this phone yet, so there is no dosing rule to read.",
                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(8.dp))
                        DdQuietButton(if (arabic) "نزّل الملف" else "Download the file", tokens, onClick = { onSelectTab("updates") })
                    }

                    is DoseLookup.Failed -> Card {
                        Text(
                            if (arabic) "تعذر تحميل قواعد الجرعات" else "Dosing rules could not be loaded",
                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        // The lookup's own message comes from the data layer in English; it belongs
                        // in the English UI only, not under an Arabic heading.
                        if (!arabic) Text(state.message, style = PdType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary))
                    }

                    // Tier 3: the review's answer is a sentence, so the card is the sentence and there
                    // is no figure. It is drawn the way the source-dose path already draws a text
                    // answer, so a quoted dose and a reviewed sentence look like the same kind of thing.
                    is DoseLookup.TextOnly -> {
                        val reviewed = state.sentence(arabic)
                        val sentence = reviewed?.first
                            ?: if (arabic) "لا يوجد نص مراجع لهذه القاعدة." else "This rule has no reviewed text."
                        DoseHeroCard(
                            arabic = arabic,
                            label = if (arabic) "الجرعة كما وردت في المراجعة" else "The dose as the review states it",
                            figure = null,
                            figureText = (if (reviewed?.second == true) (if (arabic) "النص الإنجليزي: " else "English text: ") else "") + sentence,
                            chip = if (arabic) "من المراجعة" else "From the review",
                            chipInk = Color(0xFFFCD34D),
                            cells = emptyList(),
                            modifier = Modifier.testTag("dose-tier-text"),
                        )
                        state.splitNote?.takeIf { it.isNotBlank() }?.let { note ->
                            Spacer(Modifier.height(8.dp))
                            Card {
                                Text(
                                    note,
                                    style = (if (arabic) PdType.Body.ar() else PdType.Body)
                                        .copy(fontSize = 11.sp, color = ddTokens().textSecondary),
                                )
                            }
                        }
                    }

                    // Tier 4: the review's answer is that there is no dose. It is an answer, not a
                    // refusal, so it does not borrow the not-applicable card's wording.
                    is DoseLookup.NoDose -> Card {
                        Text(
                            if (arabic) "لا تُوجد جرعة لهذا المستحضر" else "No dose applies to this product",
                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (arabic) "المراجعة تسجل أن هذا المستحضر لا تُحسب له جرعة. هذه إجابة، وليست رسالة خطأ: لا يوجد رقم يُعرض."
                            else "The review records that no dose is calculated for this product. This is an answer, not an error: there is no number to show.",
                            style = if (arabic) PdType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                            else PdType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                        )
                    }

                    is DoseLookup.Generic -> if (engineActive) Unit else when {
                        stage == 2 && state.product.shownRules.isEmpty() -> DdCard(tokens) {
                            Text(
                                if (arabic) "لا توجد قاعدة جرعة مسجلة لهذا المستحضر" else "No dosing rule recorded for this product",
                                style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                            )
                            Text(
                                if (arabic) "ملف الجرعات لا يحتوي على جرعة قابلة للعرض لهذا المستحضر. لم تُحسب أي جرعة."
                                else "The dosing file has no usable dose for this product. No dose was calculated.",
                                style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                            )
                        }
                        stage == 2 -> {
                            if (sourceMethods.isEmpty() && sourceUnclassified.isNotEmpty()) {
                                Text(
                                    if (arabic) "لا توجد طريقة جرعة مدعومة للصفوف المسجلة" else "No supported method for the recorded source doses",
                                    style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                                )
                                GenericDoseAnswer(state.product, sourceUnclassified, arabic, tokens)
                            } else if (sourceUnclassified.isNotEmpty()) {
                                Text(
                                    if (arabic) "بعض صفوف المصدر ليست مرتبطة بطريقة مدعومة."
                                    else "Some source rows are not linked to a supported method.",
                                    style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
                                )
                            }
                            // A contraindication or no-adjustment statement is already the answer.
                            sourceTextAnswers.forEach { answer ->
                                SourceDoseResult(answer, arabic, tokens)
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                        stage == 3 && selectedSourceRows.isNotEmpty() -> {
                            selectedSourceRows.forEach { row ->
                                DdCard(
                                    tokens = tokens,
                                    modifier = Modifier.clickable {
                                        chosenSourceDose = row
                                        stage = 4
                                    }.testTag("source-dose-option:${row.doseId}"),
                                ) {
                                    Text(
                                        if (arabic) "الغرض" else "Indication",
                                        style = ddSt(10.5f, FontWeight.Bold, tokens.brandInk),
                                    )
                                    Text(
                                        sourceDoseRtlLabel(sourceDoseIndication(row, arabic)
                                            ?: (if (arabic) "الغرض غير مسجل" else "No indication recorded"), arabic),
                                        style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                                    )
                                    sourceDoseMetadata(listOfNotNull(
                                        if (arabic) row.populationAr ?: row.population else row.population,
                                        sourceRuleBounds(row, arabic),
                                        sourceDoseRoute(row, arabic),
                                        row.sourceName,
                                    ), arabic).takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = ddSt(11f, FontWeight.Medium, tokens.textSecondary))
                                    }
                                    // A short preview distinguishes two regimens for the same indication.
                                    row.doseText?.let {
                                        Text(it, style = ddSt(11f, FontWeight.Normal, tokens.textSecondary)
                                            .copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                                            maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                        stage >= 4 && selectedSourceRule != null -> SourceDoseResult(selectedSourceRule, arabic, tokens)
                        else -> Unit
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
                                    style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                    else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (arabic) "قواعد هذه المادة مكتوبة من نص النشرة، لكنها لم تُعتمد بعد (${approval?.approvedCount ?: 0} من ${approval?.ruleCount ?: state.rules.size} قاعدة). لم تُحسب جرعة."
                                    else "The label rules for this ingredient are written but not approved yet (${approval?.approvedCount ?: 0} of ${approval?.ruleCount ?: state.rules.size} rules). No dose was calculated.",
                                    style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                    else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                )
                            }
                        } else {
                            if (false) Card {
                                Text(
                                    if (arabic) "اعتماد هذا الشكل" else "Approval for this form",
                                    style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    else PdType.Body.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                                    style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = if (formApproved) ddTokens().emerald else ddTokens().accentLookalike)
                                    else PdType.Body.copy(fontSize = 12.sp, color = if (formApproved) ddTokens().emerald else ddTokens().accentLookalike)
                                )
                            }

                            val indications = state.rules.map { it.indicationKey }.distinct()
                            if (indications.size > 1) {
                                Card {
                                    Text(
                                        if (arabic) "اختر الداعي" else "Choose the indication",
                                        style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (arabic) "جرعات هذا الدواء تختلف بحسب الداعي، ولا تُحسب جرعة قبل اختياره."
                                        else "This medicine's doses differ by indication, so no dose is calculated until one is chosen.",
                                        style = if (arabic) PdType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                        else PdType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                    )
                                    Spacer(Modifier.height(PdSpace.S8))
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
                            // The chosen method is the calculation: a weight method never uses an
                            // age-banded rule and an age method never uses a per-kg one.
                            val pool = riskRules
                                .filter { chosen == null || it.indicationKey == chosen }
                                .filter {
                                    when (chosenMethod) {
                                        "weight" -> it.mgPerKgLow != null || it.mgPerKgHigh != null
                                        "age" -> it.ageMinMonths != null || it.ageMaxMonths != null
                                        "fixed" -> it.fixedMgLow != null || it.fixedMgHigh != null
                                        else -> true
                                    }
                                }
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
                                        style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (arabic) "النشرة تذكر مجموعًا يوميًا؛ اختيار عدد الجرعات يقسمه، ويُعرض الرقمان."
                                        else "The label states a daily total; choosing the number of doses divides it, and both numbers are shown.",
                                        style = if (arabic) PdType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                        else PdType.Body.copy(fontSize = 11.sp, color = ddTokens().textSecondary)
                                    )
                                    Spacer(Modifier.height(PdSpace.S8))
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
                                        style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                        else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else {
                                // A method stands on its own input: the weight method tests the rules
                                // against the weight, the age method against the age. Before this, a
                                // child-only rule was dropped whenever the age was blank, so a weight
                                // that had already been given led to a screen asking for the age - the
                                // same input asked for twice, on a page he had just been sent to
                                // (owner, 18 Dec 2026: "المفروض كل طريقة مستقلة بذاتها").
                                val applicable = pool.filter { rule ->
                                    when (chosenMethod) {
                                        "weight" -> rule.matches(null, weight)
                                        "age" -> rule.matches(ageMonths, weight)
                                        else -> rule.matchesKnownPatient(ageMonths, weight)
                                    }
                                }
                                val blockedByWeight = weight == null && chosenMethod == "weight" &&
                                    pool.any { it.needsWeight || it.hasWeightBand }
                                // An age floor is tested against a typed age, so a pool whose rules
                                // carry one and a patient with no age typed is a question, not an
                                // answer: ask for the age instead of saying no rule applies.
                                // Ask for the age only when typing one can change the answer: a pool
                                // holding more than one population, where the age chooses between
                                // them, or a pool holding a rule with an age band of its own. An
                                // adult-only pool with no bands renders without asking.
                                val populations = pool.map { it.population.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
                                val blockedByAge = ageMonths == null && chosenMethod == "age" &&
                                    (populations.size > 1 || pool.any { it.hasAgeBand })
                                when {
                                    // A weight the rule needs and does not have is a question, not an
                                    // answer: the weight prompt below comes before "nothing applies".
                                    applicable.isEmpty() && !blockedByWeight && !blockedByAge && stage >= 4 -> Card {
                                        Text(
                                            if (arabic) "لا توجد قاعدة تنطبق على هذا العمر أو الوزن"
                                            else "No rule applies to this age or weight",
                                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "القواعد المتاحة لهذا الداعي لا تغطي هذه الفئة. لم تُحسب جرعة."
                                            else "The rules for this indication do not cover this group. No dose was calculated.",
                                            style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                        )
                                    }

                                    weight == null && blockedByWeight && stage >= 4 -> Card {
                                        Text(
                                            if (arabic) "أدخل الوزن" else "Enter the weight",
                                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "أدخل وزن الجسم لحساب الجرعة لهذه القواعد."
                                            else "Enter a body weight to calculate the dose for these rules.",
                                            style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                        )
                                    }

                                    applicable.isEmpty() && blockedByAge && stage >= 4 -> Card {
                                        Text(
                                            if (arabic) "أدخل العمر" else "Enter the age",
                                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold)
                                            else PdType.Body.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (arabic) "أدخل عمر المريض لحساب الجرعة لهذه القواعد."
                                            else "Enter the patient's age to calculate the dose for these rules.",
                                            style = if (arabic) PdType.Body.ar().copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                            else PdType.Body.copy(fontSize = 12.sp, color = ddTokens().textSecondary)
                                        )
                                    }

                                    needsConfirm && !weightConfirmed && stage >= 4 -> Card {
                                        Text(
                                            if (arabic) "بانتظار تأكيد الوزن" else "Waiting for weight confirmation",
                                            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold, color = ddTokens().accentLookalike)
                                            else PdType.Body.copy(fontWeight = FontWeight.Bold, color = ddTokens().accentLookalike)
                                        )
                                    }

                                    // The answer belongs to the mockup's last stage; stages 2 and 3
                                    // collect the patient and review them, and must not show it early.
                                    else -> if (stage >= 4) applicable.forEach { rule ->
                                        // The mockup's answer card leads; the card below carries the
                                        // rule's own frequency, its note, its arithmetic, its ceiling
                                        // and its source.
                                        val heroDose = rule.amountPerDose(weight, dosesPerDay)
                                        val heroUnit = unitLabel(rule.doseUnit, heroDose?.second ?: 1.0, arabic)
                                        val heroFigure = heroDose?.let { pd ->
                                            val one = Math.abs(pd.second - pd.first) < 0.001
                                            ArNum.digits(
                                                (if (one) fmt(pd.first) else doseRangeText(fmt(pd.first), fmt(pd.second), arabic)) +
                                                    " " + heroUnit,
                                                arabic,
                                            )
                                        }
                                        val heroEvery = when (dosesPerDay) {
                                            1 -> if (arabic) "كل 24 ساعة" else "every 24 hours"
                                            2 -> if (arabic) "كل 12 ساعة" else "every 12 hours"
                                            3 -> if (arabic) "كل 8 ساعات" else "every 8 hours"
                                            4 -> if (arabic) "كل 6 ساعات" else "every 6 hours"
                                            else -> null
                                        }
                                        // The answer in the product's own unit, when the pack carries
                                        // the number that makes it possible: a solid's strength_value is
                                        // its mg per tablet or capsule, so the count is the dose divided
                                        // by that, rounded to a whole unit because the pack states no
                                        // scoring. Where it does not, the figure stays in mg.
                                        val heroPerUnit = rule.unitStrengthMg?.takeIf { it > 0 }
                                        val heroIsSolid = rule.formFilter.contains("solid", true)
                                        val heroCount = if (heroIsSolid && heroPerUnit != null && heroDose != null) {
                                            (heroDose.first / heroPerUnit) to (heroDose.second / heroPerUnit)
                                        } else {
                                            null
                                        }
                                        val unitWord = when {
                                            heroIsSolid && rule.formFilter.contains("capsule", true) ->
                                                if (arabic) "كبسولة" else "capsule"
                                            heroIsSolid -> if (arabic) "قرص" else "tablet"
                                            else -> null
                                        }
                                        // The figure is the amount alone. The mockup draws it that way: the
                                        // amount in a forced-LTR run, the milligram figure in a pill
                                        // beside it, and the unit on its own line underneath. Carrying
                                        // the unit inside the figure made the unit change side with the
                                        // font scale (main, 18 Dec 2026).
                                        val heroFigureShown = if (heroCount != null) {
                                            // Whole units: the pack states no scoring, so a fraction of a
                                            // tablet would be a claim it does not make.
                                            val whole = Math.round(heroCount.second).toInt().coerceAtLeast(1)
                                            ArNum.digits(whole.toString(), arabic)
                                        } else {
                                            heroFigure?.substringBeforeLast(' ')
                                        }
                                        val heroArith = if (heroCount != null && heroPerUnit != null && heroDose != null && unitWord != null) {
                                            val mg = fmt(heroDose.second)
                                            val exact = fmt(heroCount.second)
                                            if (arabic) {
                                                mg + " مجم ÷ " + fmt(heroPerUnit) + " مجم/" + unitWord + " = " + exact + " " + unitWord
                                            } else {
                                                mg + " mg ÷ " + fmt(heroPerUnit) + " mg/" + unitWord + " = " + exact + " " + unitWord
                                            }
                                        } else {
                                            heroEvery
                                        }
                                        // The unit line: the arithmetic when there is one, otherwise the
                                        // unit word. The figure itself is the amount alone, the way
                                        // the mockup draws it.
                                        val heroUnitLine = heroArith ?: heroUnit
                                        // What the number was computed on, when the product is a combination
                                        // whose own per-component concentration the pack carries: the
                                        // milligram dose is written on the active ingredient, and the label
                                        // states the combined figure (his round of 20 Dec 2026).
                                        val basisLine = state.concentrationComponent
                                            ?.takeIf { state.ingredientCount != 1 }
                                            ?.let { component ->
                                                val perMl = state.concentrationMgPerMl
                                                when {
                                                    perMl != null && arabic ->
                                                        "الحساب على " + component + " (" + ArNum.digits(fmt(perMl * 5.0), true) + " مجم/٥ مل)، وليس على التركيز المركب"
                                                    perMl != null ->
                                                        "Calculated on " + component + " (" + fmt(perMl * 5.0) + " mg / 5 ml), not on the combined strength"
                                                    arabic -> "الحساب على " + component + "، وليس على التركيز المركب"
                                                    else -> "Calculated on " + component + ", not on the combined strength"
                                                }
                                            }
                                        // What the result does not know: the calculator takes no renal or hepatic
                                        // status and no severity unless the reader set them, and a dose that
                                        // silently assumes normal function is the kind of quiet gap he asked
                                        // to have stated out loud (his round of 20 Dec 2026).
                                        val unknowns = ArrayList<String>(2)
                                        if (renalStatus != true && hepaticStatus != true) {
                                            unknowns += if (arabic) "بدون حالة كلى أو كبد" else "without kidney or liver status"
                                        }
                                        if (engineSeverity == "standard") {
                                            unknowns += if (arabic) "وبدون شدة العدوى" else "and without infection severity"
                                        }
                                        val disclosureLine = if (unknowns.isEmpty()) null else unknowns.joinToString(" ")
                                        val heroUnitLineWithBasis = listOfNotNull(heroUnitLine, basisLine, disclosureLine).joinToString(" · ")
                                        // A rule documented by a titled leaflet with a quoted
                                        // section is documented, whether or not the pack carries a
                                        // URL for it: the card used to call that rule "not
                                        // documented" while the row above it said "reviewed rule".
                                        val heroSourced = !rule.sourceUrl.isNullOrBlank() ||
                                            (!rule.sourceTitle.isNullOrBlank() && !rule.sourceQuote.isNullOrBlank())
                                        Column {
                                            DoseHeroCard(
                                                arabic = arabic,
                                                label = if (arabic) "الجرعة الواحدة الموصى بها" else "Recommended single dose",
                                                figure = heroFigureShown,
                                                mgPill = if (heroCount != null) heroFigure else null,
                                                unitLine = heroUnitLineWithBasis,
                                                // Tier 2's warning belongs to the answer, so it sits in
                                                // the answer card and is never collapsed: a renal or
                                                // hepatic caution hidden behind a tap is one a reader
                                                // can miss while reading the number above it.
                                                alert = rule.alert?.let { a ->
                                                    when {
                                                        a.renal && a.hepatic ->
                                                            if (arabic) "تحذير: تُراجع هذه الجرعة عند ضعف وظائف الكلى أو الكبد"
                                                            else "Warning: review this dose in impaired kidney or liver function"
                                                        a.renal ->
                                                            if (arabic) "تحذير: تُراجع هذه الجرعة عند ضعف وظائف الكلى"
                                                            else "Warning: review this dose in impaired kidney function"
                                                        else ->
                                                            if (arabic) "تحذير: تُراجع هذه الجرعة عند ضعف وظائف الكبد"
                                                            else "Warning: review this dose in impaired liver function"
                                                    }
                                                },
                                                chip = if (heroSourced) {
                                                    if (arabic) "قاعدة موثّقة" else "Reviewed rule"
                                                } else {
                                                    if (arabic) "غير موثّق" else "Not documented"
                                                },
                                                chipInk = if (heroSourced) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
                                                cells = listOf(
                                                    (if (arabic) "التكرار" else "Frequency") to (heroEvery ?: ""),
                                                    (if (arabic) "الأقصى يومياً" else "Maximum daily") to
                                                        rule.maxDailyMg?.let { ArNum.measure(fmt(it), "mg", arabic) },
                                                    (if (arabic) "الإجمالي" else "Daily total") to
                                                        heroDose?.let { ArNum.measure(fmt(it.second * dosesPerDay), "mg", arabic) },
                                                ),
                                            )
                                            // The reviewed sentence is the source of the figure above it.
                                            // One quiet line, three at most: on the rules that state a
                                            // daily total it is the only thing that says the figure was
                                            // divided rather than multiplied, so a pharmacist can see
                                            // the arithmetic and the sentence disagree (main, 18 Dec 2026).
                                            reviewedSentence(
                                                rule.normPrimary?.rewrittenEn,
                                                rule.normPrimary?.rewrittenAr,
                                                arabic,
                                            )?.let { (text, fallback) ->
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    (if (fallback && arabic) "النص الإنجليزي: " else "") + text,
                                                    style = ddSt(11f, FontWeight.Normal, ddTokens().textSecondary),
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            RuleCard(
                                                rule, weight, dosesPerDay, state.concentrationMgPerMl, arabic,
                                                showIndication = applicable.size > 1,
                                                singleIngredient = state.ingredientCount == 1,
                                                concentrationComponent = state.concentrationComponent,
                                                medicineName = selectedName,
                                                onOpenReminders = onOpenReminders,
                                                hideOwnHero = true,
                                            )
                                        }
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
internal fun tabletsText(low: Double, high: Double, arabic: Boolean, capTablets: Double? = null): String {
    // Whole units only (owner, 18 Dec 2026): the pack states no scoring for a tablet, so a half or a
    // quarter would be a claim about the product that nothing in the data supports. The exact figure
    // stays on the arithmetic line beside it, so nothing is hidden by the rounding.
    fun one(v: Double): String {
        val nearest = Math.round(v).toInt()
        // Rounding up must not pass the single-dose cap: when it would, the count goes down instead.
        val whole = (if (capTablets != null && nearest > capTablets) Math.floor(v).toInt() else nearest)
            .coerceAtLeast(1)
        return if (arabic) {
            when (whole) {
                1 -> "قرص واحد"
                2 -> "قرصان"
                in 3..10 -> ArNum.digits(whole.toString(), arabic) + " أقراص"
                else -> ArNum.digits(whole.toString(), arabic) + " قرص"
            }
        } else {
            ArNum.digits(whole.toString(), arabic) + if (whole == 1) " tablet" else " tablets"
        }
    }
    // Rounded to whole units the two ends often agree ("قرص واحد - قرص واحد"), and a range that
    // says the same thing twice reads like a mistake: it is said once.
    val a = one(low)
    val b = one(high)
    return if (a == b) a else a + " - " + b
}

/**
 * A dose range, written so it cannot be read backwards.
 *
 * Arabic says "من ٢٥٠ إلى ٤٥٠": two numbers joined by words, with no neutral hyphen for the bidi
 * algorithm to flip. A hyphenated range inside an RTL paragraph renders high-first on the left and
 * low-first for an Arabic reader, while the arithmetic line beside it (which must be read
 * left-to-right) renders low-first - the same range, two readings, on one card. The reader who
 * noticed it is the one who has to dispense it (main, 29 Dec 2026).
 */
private fun doseRangeText(low: String, high: String, arabic: Boolean): String =
    if (arabic) "من " + low + " إلى " + high else low + " - " + high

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
/**
 * One medicine in the mockup's stage 1 list: the form's icon tile, the name with its strength pill,
 * the form line, the company, and the calculation methods the pack says this medicine has.
 *
 * The methods are the pack's own counts (product_dose_link's weight/age/fixed rule counts), not a
 * guess from the name: a medicine with no per-kg rule never shows a weight chip.
 */
@Composable
private fun DoseMedicineCard(
    tokens: DdTokens,
    name: String,
    strength: String?,
    form: String?,
    ingredient: String?,
    company: String?,
    methods: List<String>,
    arabic: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Pill, null, accent, size = 22.dp)
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = ddSt(13.5f, FontWeight.ExtraBold, tokens.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!strength.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                strength,
                                style = ddSt(11f, FontWeight.ExtraBold, accent),
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (!form.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        form,
                        style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!ingredient.isNullOrBlank()) {
                    Text(
                        ingredient,
                        style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (methods.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        methods.forEach { key ->
                            val label = when (key) {
                                "weight" -> if (arabic) "بالوزن" else "By weight"
                                "age" -> if (arabic) "بالسن" else "By age"
                                "fixed" -> if (arabic) "جرعة ثابتة" else "Fixed dose"
                                else -> key
                            }
                            // Each method keeps its own colour, as the mockup draws it: weight is the
                            // emerald of the reviewed state, age the brand accent, a fixed dose the
                            // amber of a stated ceiling.
                            val chipInk = when (key) {
                                "weight" -> tokens.emerald
                                "age" -> accent
                                else -> tokens.accentLookalike
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(chipInk.copy(alpha = 0.10f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(label, style = ddSt(10f, FontWeight.ExtraBold, chipInk), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}


/**
 * The mockup's "طريقة حساب الجرعة" card: one card per calculation method the medicine's own rules
 * offer, with the method's badge and its one-line description, the chosen one drawn with a crimson
 * border.
 *
 * It chooses nothing: the app has one rule set per medicine and the fields decide which rules
 * apply, so the card states which methods exist and which one the entered values are driving. A
 * control that changed the arithmetic would be a behaviour change, and this is the mockup's shape,
 * not a new calculator.
 */

/**
 * The mockup's review stage: the medicine, the patient as entered, the calculation method the values
 * are driving, the rule's own source, and the button that moves to the answer.
 *
 * Nothing is computed here. A value that was never entered is drawn as a dash, so the review cannot
 * claim a patient figure that is not there.
 */
@Composable
private fun DoseReviewSection(
    tokens: DdTokens,
    arabic: Boolean,
    accent: Color,
    medicine: String?,
    form: String?,
    ingredient: String?,
    weight: Double?,
    ageMonths: Double?,
    methods: List<String>,
    sourceTitle: String?,
    onCalculate: () -> Unit,
    onChangeMedicine: (() -> Unit)? = null,
) {
    DdCard(tokens = tokens, radius = 24.dp) {
        // The mockup's review opens with the chosen medicine under a muted label, with the way back
        // to the picker beside it in the accent colour. Without it the review card started at the
        // patient and never said what was being reviewed (main, 18 Dec 2026).
        if (!medicine.isNullOrBlank()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (arabic) "المستحضر المختار" else "The chosen medicine",
                        style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                    )
                    Text(medicine, style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary), maxLines = 1)
                    form?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary), maxLines = 1)
                    }
                }
                if (onChangeMedicine != null) {
                    Text(
                        if (arabic) "تغيير" else "Change",
                        style = ddSt(11.5f, FontWeight.ExtraBold, accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onChangeMedicine)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        // The medicine is already named by the product card above this one, so the review does not
        // say it twice: it states the patient, the method and the source.
        val patient = buildList {
            add(ageHuman(ageMonths, arabic))
            if (weight != null) add(if (arabic) fmt(weight) + " كجم" else ArNum.measure(fmt(weight), "kg", false))
        }.joinToString(" · ")
        Text(
            if (arabic) "ملف المريض" else "The patient",
            style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
        )
        Text(patient, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary))
        Spacer(Modifier.height(8.dp))
        Text(
            if (arabic) "طريقة الحساب المختارة" else "Calculation method",
            style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
        )
        Text(
            methods.joinToString(" · ").ifBlank { "—" },
            style = ddSt(12.5f, FontWeight.ExtraBold, accent),
        )
        if (!sourceTitle.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                if (arabic) "المصدر" else "Source",
                style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
            )
            Text(
                sourceTitle,
                style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary, lh = 14f),
                maxLines = 3,
            )
        }
        Spacer(Modifier.height(12.dp))
        DdPrimaryButton(
            label = if (arabic) "احسب الجرعة الآن" else "Calculate the dose now",
            tokens = tokens,
            onClick = onCalculate,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DoseMethodSection(
    tokens: DdTokens,
    arabic: Boolean,
    accent: Color,
    /** The method keys this medicine's rules can serve, in the pack's own order. */
    methods: List<String>,
    chosen: String?,
    ruleCounts: Map<String, Int>,
    sourceOnly: Boolean,
    /** Methods the pack records but the app cannot collect inputs for: listed, never hidden. */
    unusable: Set<String>,
    onChoose: (String) -> Unit,
) {
    if (methods.isEmpty()) return
    DdCard(tokens = tokens, radius = 24.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("\u26A1", style = ddSt(12f, FontWeight.Black, Color.White))
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (sourceOnly) (if (arabic) "اختيار طريقة الجرعة" else "Choose a dosing method")
                    else if (arabic) "طريقة حساب الجرعة" else "Calculation method",
                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                )
                Text(
                    if (sourceOnly) {
                        if (arabic) "اختر طريقة لمراجعة القواعد كما وردت في المصدر، بلا حساب."
                        else "Choose a method to review its source rules. Nothing is calculated."
                    } else if (arabic) "اختر طريقة واحدة، ثم تُفتح بياناتها وحدها"
                    else "Choose one method; only its own inputs open",
                    style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    if (methods.size == 1) {
                        if (arabic) "طريقة واحدة فقط" else "One method"
                    } else {
                        methods.size.toString() + (if (arabic) " طرق متاحة" else " methods")
                    },
                    style = ddSt(10f, FontWeight.ExtraBold, accent),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            methods.chunked(2).forEach { rowMethods ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowMethods.forEach { key ->
                val ink = when (key) {
                    "weight" -> tokens.emerald
                    "age" -> Color(0xFF2563EB)
                    "bsa" -> Color(0xFF7C3AED)
                    "renal" -> accent
                    "fixed" -> tokens.accentLookalike
                    else -> tokens.textSecondary
                }
                val label = when (key) {
                    "weight" -> if (arabic) (if (sourceOnly) "حسب الوزن" else "بالوزن") else "By weight"
                    "age" -> if (arabic) (if (sourceOnly) "حسب العمر" else "بالسن") else "By age"
                    "fixed" -> if (arabic) "جرعة ثابتة" else "Fixed dose"
                    "bsa" -> if (arabic) "مسطح الجسم" else "Body surface"
                    "renal" -> if (arabic) "الوزن + الكلى" else "Weight + Renal"
                    // A key the pack uses that this list has no label for: read it as words, never
                    // as the raw lowercase key ("renal" on screen, his QA, 21 Dec 2026).
                    else -> key.replace('_', ' ').replaceFirstChar { it.uppercase() }
                }
                val badge = when (key) {
                    "weight" -> if (arabic) "الأدق (mg/kg)" else "Most exact (mg/kg)"
                    "age" -> if (arabic) "فئات عمرية" else "Age bands"
                    "fixed" -> if (arabic) "جرعة ثابتة" else "Fixed dose"
                    "bsa" -> "BSA (mg/m²)"
                    "renal" -> "CrCl (Cockcroft)"
                    else -> ""
                }
                val desc = when (key) {
                    "weight" ->
                        if (arabic) "حساب بالكيلوجرام لتفادي الجرعة الزائدة أو الناقصة"
                        else "Worked from the weight, so the dose is neither high nor short"
                    "age" ->
                        if (arabic) "فئات عمرية معتمدة عند تعذّر قياس الوزن"
                        else "Approved age bands, when the weight cannot be taken"
                    "fixed" ->
                        if (arabic) "جرعة محددة لا تتغير بالوزن"
                        else "A stated amount that does not change with weight"
                    "bsa" ->
                        if (arabic) "حساب بمعادلة Mosteller باستخدام الطول والوزن بدقة"
                        else "Calculated via Mosteller formula using height and weight"
                    "renal" ->
                        if (arabic) "ضبط الفاصل الزمني تلقائياً حسب تصفية الكرياتينين"
                        else "Adjusts interval automatically by creatinine clearance"
                    else -> ""
                }
                val isChosen = chosen == key
                val usable = !unusable.contains(key)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.recessed)
                        .border(
                            if (isChosen) 1.5.dp else 1.dp,
                            if (isChosen) accent else tokens.recessedBorder,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable(enabled = usable) { onChoose(key) }
                        .testTag("method:" + key)
                        .padding(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ink.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            PdIcon(PdIcons.Calculator, null, ink, size = 15.dp)
                        }
                        Spacer(Modifier.weight(1f))
                        if (!sourceOnly && badge.isNotBlank()) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ink.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(badge, style = ddSt(9f, FontWeight.ExtraBold, ink), maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        label,
                        style = ddSt(11.5f, FontWeight.ExtraBold, if (usable) tokens.textPrimary else tokens.textSecondary),
                        maxLines = 1,
                    )
                    ruleCounts[key]?.let { count ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (arabic) "القواعد: $count" else if (count == 1) "1 rule" else "$count rules",
                            style = ddSt(10f, FontWeight.Bold, ink),
                        )
                    }
                    if (!sourceOnly && desc.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            desc,
                            style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary, lh = 13f),
                            maxLines = 3,
                        )
                    }
                }
            }
                    if (rowMethods.size == 1 && methods.size > 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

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
    /** True when the caller draws the mockup's hero card above this one: the figure is then a
     *  secondary line here, so the answer is not stated twice at the same weight. */
    hideOwnHero: Boolean = false,
) {
    val tokens = ddTokens()
    val emerald = tokens.emerald
    // The reminder sheet is drafted from what this card already drew, so opening it can never
    // state a dose the card does not state.
    var reminderDraft by remember { mutableStateOf<DoseReminderDraft?>(null) }
    var reminderSaved by remember { mutableStateOf(false) }
    val perDose = rule.amountPerDose(weightKg, dosesPerDay)
    val unit = unitLabel(rule.doseUnit, perDose?.second ?: 1.0, arabic)

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp)),
    ) {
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
                val mgText = ArNum.digits((if (single) fmt(perDose.first) else doseRangeText(fmt(perDose.first), fmt(perDose.second), arabic)) + " " + unit, arabic)
                // A solid never draws a volume, whatever concentration the row hands it. The card
                // computed its own millilitres from that concentration alone, so a tablet product with a
                // non-null concentration drew "2.8 - 5.1 مل" - the shape the database guard cannot see,
                // because the arithmetic happens here. DoseVolumeTest catches it.
                val administeredNow = administeredOf(
                    rule = rule,
                    perDose = perDose,
                    singleIngredient = singleIngredient,
                    concentrationComponent = concentrationComponent,
                    concentrationMgPerMl = concentrationMgPerMl,
                    arabic = arabic,
                )
                val volume = administeredNow.volume
                // The administered amount, from this product's own strength: millilitres for a
                // liquid, tablets for a solid. Nothing is assumed about the strength; when the
                // catalogue states none, the card stays in milligrams and says why.
                val tablets = administeredNow.tablets
                // The cap is applied after the rounding, not before it: a rounded-up figure must never
                // carry the dose past the pack's own single-dose ceiling. When rounding up would cross
                // it, the figure is rounded down instead, for millilitres and for tablets alike
                // (safety review, 25 Dec 2026).
                val capMg = rule.maxSingleMg?.takeIf { it > 0.0 }
                fun tenth(v: Double): String {
                    val rounded = Math.round(v * 10.0) / 10.0
                    val overCap = capMg != null && volume != null && concentrationMgPerMl != null &&
                        rounded * concentrationMgPerMl > capMg + 1e-9
                    return fmt(if (overCap) Math.floor(v * 10.0) / 10.0 else rounded)
                }
                // With the hero above, the figure here is the same number stated once more, so it
                // steps down to a supporting line instead of competing with the answer.
                val figureStyle = if (hideOwnHero) {
                    ddSt(13f, FontWeight.Bold, tokens.textSecondary)
                } else {
                    ddSt(19f, FontWeight.ExtraBold, tokens.textPrimary)
                }
                val administered = when {
                    volume != null -> ArNum.digits(
                        if (Math.abs(volume.second - volume.first) < 0.05) ArNum.measure(tenth(volume.first), "mL", arabic)
                        // A two-number range is written with words in Arabic ("من ٣٫١ إلى ٥٫٦ مل"),
                        // so the order survives the bidi algorithm instead of depending on which
                        // way the paragraph runs (main, 29 Dec 2026).
                        else doseRangeText(tenth(volume.first), tenth(volume.second), arabic) + " " + ArNum.unit("mL", arabic),
                        arabic)
                    tablets != null -> {
                        // Same rule for a whole tablet: a tablet rounded up past the ceiling is floored.
                        val perTablet = rule.unitStrengthMg?.takeIf { it > 0.0 }
                        val capTablets = if (capMg != null && perTablet != null) capMg / perTablet else null
                        tabletsText(tablets.first, tablets.second, arabic, capTablets)
                    }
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
                                style = figureStyle,
                                modifier = Modifier.testTag("dose-amount"),
                            )
                        } else {
                            DdLtr {
                                Text(
                                    primaryDoseText,
                                    style = figureStyle,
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
                        val line = doseArithLine(
                            kg = kg,
                            low = low,
                            high = high,
                            perDay = if (rule.isPerDay) dosesPerDay else null,
                            perKgUnit = perKgUnit,
                            result = result,
                            unit = unit,
                            arabic = arabic,
                        )
                        // Whole or not at all: a formula clipped at 360dp reads as a wrong formula,
                        // so if it does not fit on one line it is not shown.
                        var arithFits by remember(line) { mutableStateOf(true) }
                        if (arithFits) {
                            // One left-to-right run, isolated: a formula read in paragraph order in an
                            // RTL line puts the divisor and the equals sign where a reader scanning it
                            // does not expect them, and a doctor glancing at it gets a different answer
                            // from the one printed. The maths was right and the reading was not
                            // (main, 18 Dec 2026), so the whole line is one LTR isolate.
                            // Token by token in a left-to-right Row, not one string in a paragraph.
                            // Neither an explicit TextDirection.Ltr nor a provided Ltr layout
                            // direction changed the reading order of this line inside the RTL card
                            // (checked in pixels at 3x, 18 Dec 2026), so the order is now made by the
                            // layout instead of asked for: each token is its own Text, laid out from
                            // the start edge in the order the arithmetic happens.
                            val tokensList = doseArithTokens(
                                kg = kg,
                                low = low,
                                high = high,
                                perDay = if (rule.isPerDay) dosesPerDay else null,
                                perKgUnit = perKgUnit,
                                result = result,
                                unit = unit,
                                arabic = arabic,
                            )
                            val arithStyle = ddSt(10f, FontWeight.Medium, tokens.textSecondary)
                            BoxWithConstraints {
                                // Whole or not at all: the joined line is measured first, and a
                                // formula that would not fit is not drawn at all.
                                val tm = androidx.compose.ui.text.rememberTextMeasurer()
                                val density = androidx.compose.ui.platform.LocalDensity.current
                                val need = with(density) {
                                    tm.measure(
                                        androidx.compose.ui.text.AnnotatedString(line),
                                        arithStyle,
                                        maxLines = 1,
                                        softWrap = false,
                                    ).size.width.toDp()
                                }
                                // One line when it fits, two when it does not. A formula that
                                // disappears at large font is worse than one that takes a second
                                // line, and the people who set 200% are the least able to do the
                                // arithmetic in their head (main, 18 Dec 2026). The break lands
                                // after the multiply or the divide, so each line ends where a reader
                                // can pause.
                                val lines = if (need <= maxWidth) {
                                    listOf(tokensList)
                                } else {
                                    val breaks = tokensList.indices.filter {
                                        tokensList[it] == "×" || tokensList[it] == "÷"
                                    }
                                    val at = breaks.minByOrNull { Math.abs(it - tokensList.size / 2) }
                                    if (at == null || at >= tokensList.lastIndex) {
                                        listOf(tokensList)
                                    } else {
                                        listOf(
                                            tokensList.subList(0, at + 1),
                                            tokensList.subList(at + 1, tokensList.size),
                                        )
                                    }
                                }
                                // The provider is the Row's parent, not a wrapper inside its
                                // content lambda: a provider inside the lambda does nothing for
                                // the Row's own layout (main, 18 Dec 2026).
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(
                                        modifier = Modifier
                                            .testTag("dose-arith")
                                            .clearAndSetSemantics { contentDescription = line },
                                    ) {
                                        lines.forEach { rowTokens ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                rowTokens.forEach { tok ->
                                                    val numeric = tok.none { it in '\u0600'..'\u06FF' }
                                                    Text(
                                                        tok,
                                                        style = if (numeric) {
                                                            arithStyle.copy(
                                                                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                                                            )
                                                        } else {
                                                            arithStyle
                                                        },
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
                        val prefill = administeredOf(
                            rule = rule,
                            perDose = perDose,
                            singleIngredient = singleIngredient,
                            concentrationComponent = concentrationComponent,
                            concentrationMgPerMl = concentrationMgPerMl,
                            arabic = arabic,
                        )
                        val range = Math.abs(perDose.second - perDose.first) >= 0.001
                        reminderDraft = DoseReminderDraft(
                            name = med,
                            amount = prefill.amountText,
                            unit = prefill.unitText,
                            form = prefill.form,
                            dosesPerDay = dosesPerDay,
                            // The source states a range; a plan holds one number. Say which end.
                            rangeNote = if (!range) null else if (arabic)
                                "المصدر يعطي مدى للجرعة، والتذكير يبدأ بالحد الأدنى - يمكنك تعديله."
                            else
                                "The source gives a range and a reminder holds one number, so it starts at the low end - you can change it.",
                        )
                    }
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PdIcon(PdIcons.DoseClock, null, Color.White, size = 16.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        reminderSaved -> if (arabic) "أُضيفت إلى التذكيرات" else "Added to Reminders"
                        arabic -> "إضافة الجرعة إلى التذكيرات"
                        else -> "Add dose to Reminders"
                    },
                    style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                    maxLines = 1,
                )
            }
        }
        }
        reminderDraft?.let { draft ->
            DoseReminderSheet(
                arabic = arabic,
                initialName = draft.name,
                initialAmount = draft.amount,
                initialUnit = draft.unit,
                form = draft.form,
                dosesPerDay = draft.dosesPerDay,
                rangeNote = draft.rangeNote,
                onDismiss = { reminderDraft = null },
                onSaved = {
                    reminderSaved = true
                    reminderDraft = null
                },
            )
        }
    }
}

/**
 * The amount a person actually takes, from this product's own strength, and the same numbers the
 * reminder sheet opens with: millilitres for a liquid, tablets for a solid, and the card's own
 * milligram figure when the catalogue states no strength. One place decides it, so the card and the
 * reminder cannot disagree.
 */
private data class Administered(
    val volume: Pair<Double, Double>?,
    val tablets: Pair<Double, Double>?,
    val amountText: String,
    val unitText: String,
    val form: com.younes.pharmadex.reminders.data.DosageForm,
)

private fun administeredOf(
    rule: DoseRule,
    perDose: Pair<Double, Double>,
    singleIngredient: Boolean,
    concentrationComponent: String?,
    concentrationMgPerMl: Double?,
    arabic: Boolean,
): Administered {
    val volume = if ((singleIngredient || concentrationComponent != null) && rule.doseUnit == "mg" &&
        !rule.formFilter.contains("solid", true) &&
        concentrationMgPerMl != null && concentrationMgPerMl > 0)
        (perDose.first / concentrationMgPerMl) to (perDose.second / concentrationMgPerMl) else null
    val isSolid = rule.formFilter.contains("solid", true)
    val perTablet = rule.unitStrengthMg?.takeIf { it > 0 }
    val tablets = if (isSolid && perTablet != null && volume == null)
        (perDose.first / perTablet) to (perDose.second / perTablet) else null
    fun tenth(v: Double): String = fmt(Math.round(v * 10.0) / 10.0)
    val amountText = when {
        volume != null -> tenth(volume.first)
        tablets != null -> tenth(tablets.first)
        else -> fmt(perDose.first)
    }
    val unitText = when {
        volume != null -> if (arabic) "مل" else "ml"
        tablets != null -> if (arabic) "قرص" else "tablet"
        else -> unitLabel(rule.doseUnit, perDose.second, arabic)
    }
    val form = when {
        volume != null -> com.younes.pharmadex.reminders.data.DosageForm.SYRUP
        tablets != null -> com.younes.pharmadex.reminders.data.DosageForm.TABLET
        else -> com.younes.pharmadex.reminders.data.DosageForm.OTHER
    }
    return Administered(volume, tablets, amountText, unitText, form)
}

/** What the reminder sheet opens with: the card's own numbers, never a re-reading of the rule. */
private data class DoseReminderDraft(
    val name: String,
    val amount: String,
    val unit: String,
    val form: com.younes.pharmadex.reminders.data.DosageForm,
    val dosesPerDay: Int,
    val rangeNote: String?,
)

internal data class LabelBlock(val text: String, val brand: String, val source: String)

@Composable
internal fun LabelDirectionsCard(block: LabelBlock, arabic: Boolean, tokens: DdTokens) {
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
            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.Bold, color = ddTokens().emerald)
            else PdType.Body.copy(fontWeight = FontWeight.Bold, color = ddTokens().emerald)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            block.brand,
            style = if (arabic) PdType.Body.ar().copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            else PdType.Body.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        )
        Spacer(Modifier.height(6.dp))
        block.text.lines().filter { it.isNotBlank() }.forEach { line ->
            Text(
                line.trim(),
                style = if (arabic) PdType.Body.ar().copy(fontSize = 13.sp)
                else PdType.Body.copy(fontSize = 13.sp)
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            (if (arabic) "المصدر: " else "Source: ") + block.source,
            style = if (arabic) PdType.Body.ar().copy(fontSize = 11.sp, color = ddTokens().emerald)
            else PdType.Body.copy(fontSize = 11.sp, color = ddTokens().emerald)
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
/** The range the calculator supports, and the only range the screen offers or promises. */
internal const val WEIGHT_MIN_KG = 5.0
internal const val WEIGHT_MAX_KG = 150.0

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
    return if (v in WEIGHT_MIN_KG..maxKg) v else null
}


/** Sleek custom slider matching the HTML mockup: thin 6dp rounded track + 22dp circular thumb. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PdDoseSlider(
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

/**
 * The dose as the shipped pack states it, for the products whose answer comes from
 * `dose_rule_generic` rather than from a reviewed profile.
 *
 * Nothing here is worked out: the figure is the pack's own computed column where it has one, and
 * where it does not the card shows the source's sentence and no figure at all. A row the build
 * marked unusable is counted and never shown as a dose (main, 18 Dec 2026).
 */
@Composable
private fun GenericDoseAnswer(
    product: com.younes.pharmadex.data.ProductDose,
    rows: List<GenericDoseRule>,
    arabic: Boolean,
    tokens: DdTokens,
) {
    Card {
        Text(
            if (arabic) "الجرعة كما وردت في المصدر" else "The dose as the source states it",
            style = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            if (arabic) {
                "نصوص الجرعات من المصدر حسب الطريقة المختارة، وليست جرعة محسوبة لمريض أو لتركيز معين."
            } else {
                "Source doses grouped by method. No dose was calculated for a patient or a specific strength."
            },
            style = ddSt(10.5f, FontWeight.Normal, tokens.textSecondary),
        )
        Spacer(Modifier.height(10.dp))
        rows.take(6).forEachIndexed { i, r ->
            if (i > 0) {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.textSecondary.copy(alpha = 0.15f)),
                )
                Spacer(Modifier.height(8.dp))
            }
            // Source text is authoritative. A partial typed value can hold only one end of
            // a range, so never promote it to a separate dose figure or calculate from it.
            val who = sourceDoseMetadata(listOfNotNull(
                if (arabic) r.populationAr ?: r.population else r.population,
                sourceDoseIndication(r, arabic),
            ), arabic)
            if (who.isNotBlank()) {
                Text(who, style = ddSt(10.5f, FontWeight.Bold, tokens.emerald), maxLines = 2)
                Spacer(Modifier.height(2.dp))
            }
            val sentence = r.doseText
            if (!sentence.isNullOrBlank()) {
                // Quoted, not ours: the label and the muted ink say so, and the words are shown
                // exactly as the file stores them - reordering a dose sentence would be inventing
                // one (main, 18 Dec 2026).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (arabic) "نص المصدر" else "Source text",
                        style = ddSt(9f, FontWeight.Bold, tokens.emerald),
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "\u00ab" + sentence + "\u00bb",
                        style = if (arabic) {
                            ddSt(11.5f, FontWeight.Normal, tokens.textSecondary).copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content)
                        } else {
                            ddSt(11.5f, FontWeight.Normal, tokens.textSecondary)
                        },
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            listOfNotNull(
                sourceDoseFrequency(r, arabic),
                r.maxSingleText?.takeIf { it.isNotBlank() },
                r.maxDailyText?.takeIf { it.isNotBlank() },
            ).forEach { line ->
                Text(sourceDoseRtlLabel(line, arabic), style = ddSt(10f, FontWeight.Medium, tokens.textSecondary), maxLines = 2)
            }
            r.sourceName?.takeIf { it.isNotBlank() }?.let { src ->
                Spacer(Modifier.height(2.dp))
                Text(sourceDoseRtlLabel(src, arabic), style = ddSt(9.5f, FontWeight.Medium, tokens.textSecondary.copy(alpha = 0.8f)), maxLines = 1)
            }
        }
        if (rows.size > 6) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (arabic) "و${rows.size - 6} صفًا آخر في الملف." else "${rows.size - 6} more rows in the file.",
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
            )
        }
        if (product.withheldCount > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                if (arabic) {
                    if (product.withheldCount == 1) {
                        "صف واحد محفوظ في الملف لا يصلح كجرعة، فلا يُعرض."
                    } else {
                        "${product.withheldCount} صفوف محفوظة في الملف لا تصلح كجرعة، فلا تُعرض."
                    }
                } else {
                    if (product.withheldCount == 1) {
                        "1 row is kept in the file but cannot be shown as a dose, so it is not shown."
                    } else {
                        "${product.withheldCount} rows are kept in the file but cannot be shown as a dose, so they are not shown."
                    }
                },
                style = ddSt(10f, FontWeight.Medium, tokens.textSecondary),
            )
        }
    }
}

@Composable
private fun SourceDoseResult(rule: GenericDoseRule, arabic: Boolean, tokens: DdTokens) {
    val textOnly = rule.isAnsweredWithoutDose
    val figure = if (textOnly) null else sourceDoseFigure(rule)
    DoseHeroCard(
        arabic = arabic,
        label = sourceDoseRtlLabel(sourceDoseIndication(rule, arabic)
            ?: (if (arabic) "الجرعة كما وردت في المصدر" else "Dose from the source"), arabic),
        figure = figure,
        figureText = if (figure == null) rule.doseText else null,
        sourceCells = true,
        chip = if (arabic) "من المصدر" else "From the source",
        chipInk = Color(0xFFFCD34D),
        cells = if (textOnly) emptyList() else listOf(
            (if (arabic) "التكرار" else "Frequency") to sourceDoseFrequency(rule, arabic)?.let { sourceDoseRtlLabel(it, arabic) },
            (if (arabic) "الأقصى يوميًا" else "Maximum daily") to rule.maxDailyText?.let { sourceDoseRtlLabel(it, arabic) },
            (if (arabic) "الإجمالي" else "Daily total") to sourceDoseDailyTotal(rule) { ArNum.unit(it, arabic) }
                ?.let { sourceDoseRtlLabel(it, arabic) },
        ),
        modifier = Modifier.testTag("source-dose-hero"),
    )
    Spacer(Modifier.height(8.dp))
    DdCard(tokens) {
        if (!textOnly) sourceDoseElementalLine(rule, arabic) { ArNum.unit(it, arabic) }?.let { elemental ->
            Text(sourceDoseRtlLabel(elemental, arabic), style = ddSt(13f, FontWeight.ExtraBold, tokens.textPrimary),
                modifier = Modifier.testTag("source-dose-elemental"))
            Spacer(Modifier.height(5.dp))
        }
        Text(
            if (arabic) "هذه الجرعة كما وردت في المصدر، وليست جرعة محسوبة لمريض أو لتركيز معين."
            else "This dose is quoted from the source. It is not calculated for a patient or a specific strength.",
            style = ddSt(11f, FontWeight.Normal, tokens.textSecondary),
        )
        if (textOnly) rule.note?.takeIf { it.isNotBlank() }?.let { note ->
            Spacer(Modifier.height(5.dp))
            Text(note, style = ddSt(11f, FontWeight.Medium, tokens.textPrimary)
                .copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                modifier = Modifier.testTag("source-dose-note"))
        }
        sourceDoseMetadata(listOfNotNull(if (arabic) rule.populationAr ?: rule.population else rule.population,
            sourceRuleBounds(rule, arabic), sourceDoseRoute(rule, arabic), rule.sourceName), arabic)
            .takeIf { it.isNotBlank() }?.let {
                Text(it, style = ddSt(11f, FontWeight.Bold, tokens.textPrimary))
            }
    }
}

private fun sourceRuleBounds(rule: GenericDoseRule, arabic: Boolean): String? {
    fun limits(low: Double?, high: Double?): String? = when {
        low != null && high != null -> "${fmt(low)}–${fmt(high)}"
        low != null -> "≥ ${fmt(low)}"
        high != null -> "≤ ${fmt(high)}"
        else -> null
    }
    val unit = rule.ageUnit?.let { raw ->
        if (!arabic) raw else when (raw.lowercase()) {
            "year", "years" -> "سنة"
            "month", "months" -> "شهر"
            "day", "days" -> "يوم"
            else -> raw
        }
    }
    return listOfNotNull(
        limits(rule.ageMin, rule.ageMax)?.let { bound ->
            listOfNotNull(if (arabic) "العمر:" else "Age:", bound, unit).joinToString(" ")
        },
        limits(rule.weightMinKg, rule.weightMaxKg)?.let { bound ->
            if (arabic) "الوزن: $bound كجم" else "Weight: $bound kg"
        },
    ).joinToString(" · ").ifBlank { null }
}

/** The screen's own name for one calculation method key, or null when none is chosen. */
private fun methodLabel(key: String?, arabic: Boolean): String? = when (key) {
    "weight" -> if (arabic) "بالوزن" else "By weight"
    "age" -> if (arabic) "بالسن" else "By age"
    "fixed" -> if (arabic) "جرعة ثابتة" else "Fixed dose"
    "bsa" -> if (arabic) "مسطح الجسم" else "Body surface"
    "renal" -> if (arabic) "الوزن + وظائف الكلى" else "Weight + Renal (CrCl)"
    null, "" -> null
    else -> key
}
