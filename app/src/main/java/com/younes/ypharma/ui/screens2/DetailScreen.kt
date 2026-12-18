package com.younes.ypharma.ui.screens2

import com.younes.ypharma.Perf

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ErrorReporter
import com.younes.ypharma.ReportErrorDialog
import com.younes.ypharma.dbFailureMessage
import com.younes.ypharma.ui.theme.AppThemeState
import androidx.compose.runtime.saveable.rememberSaveable
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.DetailSectionItem
import com.younes.ypharma.data.PackageDetail
import com.younes.ypharma.data.Resource
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*
import kotlinx.coroutines.launch

/** Palette taken from the approved HTML mockup (light), with dark counterparts. */
/** Test hook: when set, the screen shows this record instead of loading from the network. */
internal var DetailPreviewOverride: PackageDetail? = null


/**
 * Test hook: when set, the reviews card renders this data in the signed-in state without a network
 * read, so the signed-in and guest states can both be photographed. Same shape as
 * [DetailPreviewOverride]: nothing in a normal run sets it.
 */
internal class DetailReviewsPreview(val count: Int, val average: Double?, val comments: List<RatingComment>)
internal var DetailReviewsPreviewOverride: DetailReviewsPreview? = null
/** Test hook for the availability tile: when set, the screen reads this instead of calling the price
 *  script, so the four states (in stock / not found / checking / could not check) can be rendered.
 *  Nothing in a normal run sets it. */
/**
 * The share of the searched pharmacies a product has to be found in for the tile to say "متوفر".
 *
 * This number is main's call, not the owner's (18 Dec 2026): he asked for the tile to stop claiming
 * a check it never does, and the boundary between "available" and "scarce" is one line to change
 * when he gives a different one. The data behind it is the pack's own availability_pct.
 */
internal const val AVAILABILITY_IN_STOCK_PCT = 20.0

/**
 * What the availability tile says, from the prices pack alone.
 *
 * Four states, and the fourth is not a failure: nothing recorded is "no data", which is a different
 * statement from "not available". A status the pack sets explicitly ("available", on 135 rows of
 * 37,035) is an override and wins over the percentage. Every state that has a count puts it in the
 * line, so the number behind the word is visible.
 */
internal fun availabilityLabel(
    avail: com.younes.ypharma.data.StaticCatalog.Availability?,
    arabic: Boolean,
): String {
    if (avail == null || avail.unrecorded) return if (arabic) "مفيش بيانات" else "No data recorded"
    if (avail.status.equals("available", true)) return if (arabic) "متوفر" else "Available"
    val found = avail.found ?: 0
    val searched = avail.searched ?: 0
    val pct = avail.pct ?: 0.0
    fun countLine(word: String): String = if (arabic) {
        word + " · في " + ArNum.digits("$found", true) + " من " + ArNum.digits("$searched", true) + " صيدلية"
    } else {
        "$word at $found of $searched pharmacies"
    }
    return when {
        found == 0 && searched > 0 -> if (arabic) "غير موجود · في 0 من " + ArNum.digits("$searched", true) + " صيدلية"
            else "Not found in 0 of $searched pharmacies"
        pct >= AVAILABILITY_IN_STOCK_PCT -> countLine(if (arabic) "متوفر" else "Available")
        pct > 0.0 -> countLine(if (arabic) "شحيح" else "Scarce")
        else -> if (arabic) "مفيش بيانات" else "No data recorded"
    }
}

internal var LivePricesPreviewOverride: CloudCatalogRepository.LivePrices? = null
/** Test hook: hold the tile in its "checking" state without a network round trip. */
internal var AvailabilityCheckingPreviewOverride: Boolean = false
/** Test hook: make the check fail at once, so the "couldn't check now" state can be rendered without
 *  waiting on a real network timeout. */
internal var AvailabilityFailedPreviewOverride: Boolean = false

/**
 * The family every text style on this screen uses. The screen has its own AR/EN toggle that is
 * independent of the app language, so the family is provided per-view: Cairo for the Arabic view,
 * Quicksand for the English view. Both are the only two families the app ships.
 */
internal val LocalDetailFont = compositionLocalOf { YpFont.Quicksand }

private object DC {
    val dark get() = AppThemeState.isDark
    val Page get() = if (dark) Color(0xFF000000) else Color(0xFFF4F7FA)
    val Card get() = if (dark) Color(0xFF0E0F12) else Color.White
    val Navy = Color(0xFF0B2545)
    val Ink get() = if (dark) Color(0xFFF5F6F8) else Color(0xFF0B2545)
    val Muted get() = if (dark) Color(0xFF9AA3B5) else Color(0xFF51627A)
    val Border get() = if (dark) Color(0xFF4A4A4A) else Color(0xFFE1E8F0)
    val Soft get() = if (dark) Color(0xFF1B1D23) else Color(0xFFEEF2F7)
    val Mint = Color(0xFF2FD0A7)
    val MintTint get() = if (dark) Color(0xFF0F2E27) else Color(0xFFE3F7F1)
    val MintDark get() = if (dark) Color(0xFF2FD0A7) else Color(0xFF0B7A62)
    val GoldBg get() = if (dark) Color(0xFF2C2610) else Color(0xFFFBF3D6)
    val GoldText get() = if (dark) Color(0xFFE6C65A) else Color(0xFF8A6D00)
    // VARIANT B, for his choice (see the commit message): the app's navy token in light, the dark
    // accent in dark. Mint needs a dark ink on it - white on #4FD39C is 1.89:1 and unreadable; this
    // navy ink is 7.58:1.
    val Btn get() = if (dark) Color(0xFF4FD39C) else YpColor.NavyFill
    val OnBtn get() = if (dark) Color(0xFF132A4E) else Color.White
    // Navy is the light-mode accent; on a dark card it needs to lift to stay readable as text.
    val Link get() = if (dark) Color(0xFF8FB4FF) else Color(0xFF0B2545)
    // Moa's medicine-card design (screenshots 43949030 / 43951293)
    val Cream get() = if (dark) Color(0xFF2C2610) else Color(0xFFF7ECD4)
    val GoldIcon get() = if (dark) Color(0xFFE6C65A) else Color(0xFFC28E2B)
    val Peri get() = if (dark) Color(0xFF23263B) else Color(0xFFEAEBF6)
    val PeriTint get() = if (dark) Color(0xFFAEB6E4) else Color(0xFF1D2A4E)
    val PanelMint get() = if (dark) Color(0xFF10281F) else Color(0xFFEAF6F0)
    val ChipMint get() = if (dark) Color(0xFF14352B) else Color(0xFFDFF2EA)
    val Green = Color(0xFF0E9F66)
    val PriceMint = Color(0xFF2FD0A7)
}

@Composable
private fun st(size: Float, w: FontWeight = FontWeight.Normal, color: Color, spacing: Float = 0f, lh: Float? = null) =
    TextStyle(fontFamily = LocalDetailFont.current, fontSize = size.sp, fontWeight = w, color = color,
        letterSpacing = spacing.sp, lineHeight = (lh ?: (size * 1.3f)).sp,
        textDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr)

/** Facts pulled from the leaflet text blobs. Nothing here is invented: a null means the data has no such value. */
internal class DrugFacts(
    val form: String?, val route: String?, val manufacturer: String?, val origin: String?,
    val license: String?, val regNo: String?, val priceNum: String?, val priceCur: String?,
    /** True when the name shown is the applicant / license holder, not the manufacturer. */
    val manuIsCompany: Boolean = false,
    /** False when the name shown is an applicant with no matching logo key yet. */
    val manuLogoAllowed: Boolean = true
)

private fun bulletLines(s: String?): List<String> =
    s.orEmpty().lines().map { it.trim().trimStart('•', '-', '–', ' ').trim() }.filter { it.isNotBlank() }

private fun kvMap(lines: List<String>): Map<String, String> {
    val m = LinkedHashMap<String, String>()
    for (l in lines) {
        val i = l.indexOf(':')
        if (i in 1..40) { val k = l.substring(0, i).trim().lowercase(); val v = l.substring(i + 1).trim(); if (v.isNotBlank()) m.putIfAbsent(k, v) }
    }
    return m
}

/** Dosage-form words (EN+AR): a blob tail containing these is form text, never a company name. */
private val FORM_WORDS = Regex("(?i)\\b(form|tablet|capsule|caplet|syrup|suspension|powder|cream|ointment|solution|drops?|injection|ampoule|vial|suppositor|gel|lotion|spray|inhaler|patch|emulsion|granule|sachet|effervescent|foam|shampoo|soap|mouthwash|lozenge|implant|infusion|serum)\\b|أقراص|اقراص|كبسول|شراب|مسحوق|بودرة|كريم|مرهم|محلول|نقط|حقن|لبوس|تحاميل|جل|بخاخ|رذاذ|شامبو|معلق")
private fun looksLikeFormText(t: String): Boolean = FORM_WORDS.containsMatchIn(t)

/** A scraped label with no company after it ("License Holder &", "Applicant:"): never a manufacturer (Tribatens, Moa msg 44843088). */
private val LABEL_ONLY = Regex("(?i)^\\s*(license ?holder|licen[cs]e owner|marketing authori[sz]ation holder|manufacturer|applicant|مقدم الطلب|صاحب الترخيص|الشركة المصنعة)?\\s*[&:,;\\-/.]*\\s*$")
private fun isLabelOnly(t: String): Boolean = LABEL_ONLY.matches(t)

/** A real manufacturer line is short, has no page/date/address text. Anything else is leaflet noise and is hidden. */
private fun looksLikeCompany(t: String): Boolean {
    val x = t.trim()
    if (x.length !in 2..60) return false
    // A scraped fragment is not a name: Butacid's English line arrives as "slow IV), ampoules / CID",
    // the tail of a sentence cut mid-bracket (Moa's screenshot, 6 Dec 2026). A manufacturer never
    // starts mid-sentence in lower case, never opens with a closing bracket, and never carries an
    // unbalanced bracket or a trailing comma.
    if (x[0] in 'a'..'z') return false
    if (x[0] == ')' || x[0] == ']' || x[0] == ',') return false
    if (x.count { it == ')' } != x.count { it == '(' }) return false
    if (x.count { it == ']' } != x.count { it == '[' }) return false
    if (x.endsWith(",")) return false
    if (x.count { it.isDigit() } > 3) return false
    if (Regex("(?i)(page|صفحة|boulevard|road|street|تاريخ|date of|revision|مراجعة|\\b(19|20)\\d\\d\\b|سبتمبر|يناير|فبراير|مارس|أبريل|مايو|يونيو|يوليو|أغسطس|أكتوبر|نوفمبر|ديسمبر|january|february|march|april|june|july|august|september|october|november|december)").containsMatchIn(x)) return false
    if (x.endsWith(".") && x.split(" ").size > 6) return false
    return true
}

/** Arabic trade name from the leaflet name blob (first Arabic line that is short, or the Arabic words leading the last line). Null when none. */
internal fun arabicTradeName(nameStrengthAr: String?): String? {
    val lines = nameStrengthAr.orEmpty().lines().map { it.trim().trimStart('•', '-', '–', ' ').trim() }.filter { it.isNotBlank() }
    val ar = Regex("[\\u0600-\\u06FF]")
    val bad = Regex("^(يحتوي|كل|سواغ|تحتوي|يتم|المحلول|حجم|احسب|الجرعة)")
    lines.firstOrNull { ar.containsMatchIn(it) && it.length <= 30 && it.none { c -> c.isDigit() } && it.split(" ").size <= 3 && !bad.containsMatchIn(it) }?.let { return it }
    val last = lines.lastOrNull() ?: return null
    if (!ar.containsMatchIn(last) || bad.containsMatchIn(last)) return null
    val words = last.split(" ").takeWhile { w -> w.none { it.isDigit() } && w != "مجم" && w != "ملجم" && w != "جم" && w != "مسحوق" && w != "أقراص" && w != "قرص" && w != "كبسولات" && w != "شراب" && w != "حقن" && w != "كريم" && w != "محلول" }
    val name = words.take(3).joinToString(" ").trim()
    return name.takeIf { it.length in 2..30 && ar.containsMatchIn(it) }
}

/**
 * Which logo the manufacturer card draws, in order: the company's own hosted URL, the hosted name
 * lookup, then the bundled set. A stored URL always belongs to the company on the card, so it is
 * drawn even when the name lookup is blocked for an applicant name; the name lookups are skipped
 * then, because those names are not trusted to identify a logo.
 */
internal fun resolveMakerLogo(
    hostedUrl: String?,
    names: List<String>,
    allowNameLookup: Boolean,
    hosted: (String) -> android.graphics.Bitmap?,
    byName: (String) -> android.graphics.Bitmap?,
    bundled: (String) -> android.graphics.Bitmap?,
): android.graphics.Bitmap? {
    if (!hostedUrl.isNullOrBlank()) hosted(hostedUrl)?.let { return it }
    // A bundled mark is the app's own asset and the one he approved for those companies (Kahira), so
    // it is drawn before the hosted name lookup: nothing that draws today may start drawing a
    // different logo because a hosted file appeared. It is also the fallback when the lookup is off.
    names.firstNotNullOfOrNull(bundled)?.let { return it }
    if (!allowNameLookup) return null
    return names.firstNotNullOfOrNull(byName)
}

internal fun extractFacts(p: PackageDetail, ar: Boolean): DrugFacts {
    val fm = bulletLines(if (ar) (p.formManufacturerAr ?: p.formManufacturerEn) else p.formManufacturerEn)
    val kv = kvMap(fm)
    fun key(vararg names: String) = names.firstNotNullOfOrNull { n -> kv[n.lowercase()] }
    val hasKv = kv.isNotEmpty() && key("dosage form", "الشكل الصيدلاني") != null
    var form = key("dosage form", "الشكل الصيدلاني")
    var route = key("route", "طريقة الاستخدام", "طريقة الإعطاء")
    // The clean manufacturer column wins over the scraped form_manufacturer blob
    // (Butacid: the blob's tail is "slow IV), ampoules / CID", Moa 6 Dec 2026).
    var manu = (if (ar) p.manufacturerAr else p.manufacturerEn)
        ?.trim()?.takeIf { it.isNotBlank() && !isLabelOnly(it) && looksLikeCompany(it) }
    if (manu == null) manu = key("applicant", "مقدم الطلب", "manufacturer", "الشركة المصنعة")
        ?.takeIf { !isLabelOnly(it) && looksLikeCompany(it) }
    if (!hasKv && fm.isNotEmpty()) {
        val plain = fm.filter { !it.contains(':') }
        // A plain line is only a form when it does not read as a company name: the manufacturer
        // used to reach this slot and print as the dosage form (Moa, 10 Dec 2026).
        if (form == null && plain.isNotEmpty() && plain[0].length <= 40 &&
            !looksLikeCompany(plain[0]) && !isLabelOnly(plain[0])) form = plain[0]
        if (route == null && plain.size >= 3 && plain[1].length <= 32) route = plain[1]
        if (manu == null && plain.size >= 3 && looksLikeCompany(plain.last()) && !looksLikeFormText(plain.last()) && !isLabelOnly(plain.last())) manu = plain.last()
    }
    // Current catalog exposes form / manufacturer on one line, not three leaflet bullets. The " / "
    // tail is only a company when it is not form text: 421 catalog rows carry a form phrase there
    // (e.g. "Film-coated tablet / Pharmaceutical FORM Powder For Oral Suspension"), which showed up
    // as the manufacturer (Moa's screenshot, msg 44582838).
    val slashParts = fm.firstOrNull()?.split(" / ")
    if (manu == null && slashParts != null && slashParts.size >= 2) {
        val tail = slashParts.drop(1).joinToString(" / ").trim()
        if (tail.isNotBlank() && !looksLikeFormText(tail) && !isLabelOnly(tail) &&
            looksLikeCompany(tail)) manu = tail
    }
    // The applicant / license holder is not the factory, so it only fills the card when there is no
    // manufacturer at all, and the card labels it "Company" instead of "Manufacturer".
    var manuIsCompany = false
    var manuLogoAllowed = true
    if (manu == null) {
        val company = (if (ar) p.companyAr else p.companyEn)?.trim()?.takeIf { it.isNotBlank() }
        if (company != null) { manu = company; manuIsCompany = true; manuLogoAllowed = p.companyLogoOk }
    }
    val origin = p.registrationType?.trim()?.takeIf { it.isNotBlank() } // as the catalog writes it (Moa, msg 49324726)
    val license = p.licenseStatus ?: key("license status", "حالة الترخيص")
    val regNo = p.registrationDisplay(ar)
    val priceLine = bulletLines(if (ar) (p.packsPriceAr ?: p.packsPriceEn) else p.packsPriceEn)
        .firstOrNull { Regex("^(price|السعر)\\s*[:：]", RegexOption.IGNORE_CASE).containsMatchIn(it) }
    val num = (p.finalPrice ?: p.priceEgp)?.let { java.math.BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() } ?: priceLine?.let { Regex("([0-9]+(?:[.,][0-9]+)?)").find(it)?.groupValues?.get(1) }
    val cur = if (num != null) (if (ar) "ج.م" else "EGP") else null
    val shortForm = com.younes.ypharma.ui.components.DosageForms.display(p.dosageFormShortEn, p.dosageFormShortAr, ar)
    val hasArLetters = { x: String -> x.any { it in '\u0600'..'\u06FF' } }
    // Arabic view never mixes languages: fields with no Arabic source are hidden, not shown in English
    val formOut = (if (ar) p.dosageFormStdAr?.takeIf { it.isNotBlank() } else p.dosageFormStd?.takeIf { it.isNotBlank() }) ?: (shortForm ?: form)?.takeIf { !ar || hasArLetters(it) }
    val routeOut = (if (ar) p.routeStdAr?.takeIf { it.isNotBlank() } ?: p.routeStd else p.routeStd)?.takeIf { it.isNotBlank() } ?: route?.takeIf { !ar || hasArLetters(it) }
    return DrugFacts(formOut, routeOut, manu, origin, license, regNo, num, cur, manuIsCompany, manuLogoAllowed)
}

/**
 * Total strength for the name chips (Moa, msg 44615936). The strength blob is " + "-joined and
 * heterogeneous: a single token is already the total ("1 gm"); a per-dose token is the total
 * ("312.5 mg/5 ml"); the common 4-token salt chain (base + heavier salt + base + heavier salt,
 * same unit, salt 3-50% heavier, e.g. "875 mg + 1004.43 mg + 125 mg + 148.91 mg") totals to
 * tokens 1+3 ("875 mg + 125 mg"). Everything else falls back to the first token.
 */
internal fun totalStrength(raw: String?): String? {
    val firstLine = raw.orEmpty().lineSequence().firstOrNull()?.trim()?.trimStart('\u2022', '-', '\u2013', ' ').orEmpty()
    val toks = firstLine.split('+').map { it.trim() }.filter { it.isNotEmpty() }
    if (toks.isEmpty()) return null
    val numRe = Regex("(\\d+(?:\\.\\d+)?)")
    val unitRe = Regex("(?i)(mg|mcg|gm|g|ml|%|iu|meq|mmol|unit)\\b")
    fun numOf(t: String) = numRe.find(t)?.groupValues?.get(1)?.toDoubleOrNull()
    fun unitOf(t: String) = unitRe.find(t)?.groupValues?.get(1)?.lowercase()
    var total = toks[0]
    if (toks.size == 4) {
        val u = toks.map(::unitOf); val n = toks.map(::numOf)
        if (u.all { it != null && it == u[0] } && n.all { it != null } && n[0]!! > 0 && n[2]!! > 0) {
            val r1 = n[1]!! / n[0]!!; val r2 = n[3]!! / n[2]!!
            if (r1 in 1.03..1.5 && r2 in 1.03..1.5) total = toks[0] + " + " + toks[2]
        }
    }
    // One canonical written form for every strength, on every screen (owner, 16 Dec 2026):
    //   amount:        "<number> <unit>"            -> "1000 mg", "125 mg"
    //   concentration: "<amount> <unit> / <volume> <unit>" -> "120 mg / 5 ml", "3 g / 125 ml"
    // A single space between number and unit, one space either side of the slash, lower-case
    // units, no doubled spaces. "120mg/5ml" and "120 mg / 5 ml" are the same field and must read
    // the same way wherever they appear.
    var tidy = total
        .replace(Regex("(?i)\\s*/\\s*"), " / ")
        .replace(Regex("(?i)(\\d)\\s*(mg|mcg|gm|g|ml|iu|meq|mmol|unit|%)\\b"), "$1 $2")
        .replace(Regex("\\s+"), " ")
        .trim()
    // A unit that follows a slash reads the same as one that follows a number.
    tidy = tidy.replace(Regex("(?i)/\\s*(\\d)\\s*(mg|mcg|gm|g|ml|iu|meq|mmol|unit|%)"), "/ $1 $2")
    return tidy.takeIf { it.isNotBlank() && it.any { c -> c.isDigit() || c == '%' } }
}

/** Price with two decimals, the way Moa's card shows it ("8.00"). */
internal fun priceDisplay(num: String?): String? =
    num?.toBigDecimalOrNull()?.setScale(2)?.toPlainString() ?: num

/**
 * One row per active ingredient with its dose chip. Ingredients come from active_ingredient_*,
 * doses from name_strength_* split on " + " (catalog shape: "A + B" names, "x + y" strengths).
 * When the counts do not line up (a volume token like "5 ml", a messy blob), the card falls back
 * to a single row carrying the full ingredient text and the full strength text, so nothing is
 * mis-paired. The unit is worded for the screen: "500 mg" in English, "500 مجم" in Arabic, the same
 * as the header chips. This used to keep the English unit on the Arabic card, from a mockup that
 * showed "50 mg"; Moa changed the rule on 14 Dec 2026, and the header chips follow it too, so one
 * screen never shows the same strength two ways. Do not put the English unit back.
 */
internal fun ingredientRows(p: PackageDetail, ar: Boolean, arabicDigits: Boolean = true): List<Pair<String, String?>> {
    val enNames = splitIngredients(p.activeIngredientEn)
    val arNames = splitIngredients(p.activeIngredientAr)
    val names = (if (ar) arNames.ifEmpty { enNames } else enNames.ifEmpty { arNames })
    if (names.isEmpty()) return emptyList()
    var doses = strengthParts(p)
    // A leading volume token ("1 ml + 30 mg + 60 mg + 100 mg") is the pack/ampoule volume, not a strength:
    // when it makes the counts off by exactly one, drop it and show the doses per that volume.
    var perVol: String? = null
    val volRe = Regex("(?i)^(\\d+(?:\\.\\d+)?)\\s*(ml|l)$")
    if (enNames.size >= 2 && doses.size == enNames.size + 1 && volRe.matches(doses[0].trim())) {
        perVol = doses[0].trim(); doses = doses.drop(1)
    }
    val loc = { d: String -> (if (perVol != null) "$d / $perVol" else d).let { x -> if (ar && arabicDigits) localizeDose(x) else x } }
    return when {
        // One ingredient: the whole strength belongs to it.
        names.size == 1 -> listOf(names[0] to doses.takeIf { it.isNotEmpty() }?.joinToString(" + ") { loc(it) })
        // Pair only when unambiguous. The pairing is decided on the English lists (names and strengths
        // come from the same source). The Arabic list is paired only when it has the same count.
        enNames.size == doses.size && doses.isNotEmpty() && names.size == enNames.size ->
            names.mapIndexed { i, n -> n to loc(doses[i]) }
        else -> names.map { it to null }
    }
}

/** Strengths that could not be paired with an ingredient (shown as their own line), else null. */
internal fun unpairedStrengthLine(p: PackageDetail, ar: Boolean): String? {
    val rows = ingredientRows(p, ar)
    if (rows.size < 2 || rows.any { it.second != null }) return null
    val doses = strengthParts(p)
    if (doses.isEmpty()) return null
    // Joined in logical order, then isolated as one run: isolating each segment and joining the
    // isolates put them in visual reverse on an RTL line (owner, 16 Dec 2026).
    val joined = doses.joinToString(" · ")
    return if (ar) localizeDose(joined) else joined
}

private fun splitIngredients(blob: String?): List<String> =
    blob?.trim().orEmpty().split(Regex("\\s*\\+\\s*")).map { it.trim() }.filter { it.isNotBlank() }

private fun strengthParts(p: PackageDetail): List<String> =
    dropBareVolumes(
        dropSaltEquivalents(
            p.nameStrengthEn.orEmpty().lines().flatMap { it.split('+') }
                .map { it.trim().trimStart('•', '-', '–', ' ').trim() }
                .filter { it.isNotBlank() && it.any { c -> c.isDigit() || c == '%' } },
            evidence = p.compositionTextEn.orEmpty() + " " + p.compositionTextAr.orEmpty(),
        )
    )

/**
 * The strength token with its substance name in Arabic, taken from the product's own ingredient row.
 *
 * Ringer's strength is "Sodium Chloride 8.6 g per litre + Potassium Chloride 0.3 g per litre + ...",
 * and the Arabic screen printed those names in Latin while the ingredient card right below showed
 * «كلوريد الصوديوم» from the same product's ingredient rows (owner, 16 Dec 2026). The token order and
 * the ingredient order come from the same composition sentence, so the name is swapped by position
 * and only when the token actually starts with a Latin name. A token with no matching Arabic name
 * keeps its number and unit and loses the Latin name: a bare figure is better than English in an
 * Arabic line.
 */
internal fun arabicStrengthToken(token: String, arabicName: String?): String {
    val latin = Regex("^([A-Za-z][A-Za-z0-9 (),.'\\-]*?)\\s+(?=\\d)")
    val m = latin.find(token) ?: return token
    val name = arabicName?.trim().orEmpty()
    return if (name.isNotEmpty()) token.replaceRange(m.range, name + " ")
    else token.removeRange(m.range)
}

/**
 * Drops a token that is only a volume: "5 ml" with no mass in it is the pack size, not a strength.
 *
 * The Augmentin 156 mg/5 ml row stores its strength as "156 mg/5 ml + 5 ml + 125 mg + ...", and the
 * bare "5 ml" was drawn as a concentration chip beside the real ones (owner's screenshot, 16 Dec
 * 2026). The pack size already carries the volume, so it leaves here and nowhere else changes.
 */
internal fun dropBareVolumes(doses: List<String>): List<String> {
    val bare = Regex("^\\s*\\d+(?:[.,]\\d+)?\\s*(?:ml|l|مل|لتر)\\s*$", RegexOption.IGNORE_CASE)
    return doses.filterNot { bare.matches(it) }
}

/**
 * Drops a token that is the salt form of the token before it - but only where the product's own
 * wording says so.
 *
 * The catalogue sometimes stores a base amount and its salt equivalent as two strength tokens:
 * Augmentin 156 mg/5 ml is "156 mg/5 ml + 5 ml + 125 mg + 143.49 mg", and the leaflet's own sentence
 * is "amoxicillin 125 mg (as amoxicillin trihydrate 143.49 mg)". Shown as a bare strength the salt
 * token reads as a mystery number, so it is dropped from the chips (owner, 16 Dec 2026).
 *
 * A ratio cannot tell a salt pair from two genuinely different amounts that happen to sit next to
 * each other - 245 mg beside 200 mg is tenofovir disoproxil fumarate and its base, while 12.5 mg
 * beside 10 mg is two different ingredients - so the rule no longer fires on the number alone. It
 * fires only when the composition or leaflet text links the two amounts with "as", "equivalent to",
 * "في صورة", "يعادل" or "على هيئة". Where that sentence is absent, both tokens stay on screen: an
 * extra number the reader can see is better than a deleted one nobody can check.
 *
 * This is a display rule. No stored strength or dose value is changed by it.
 */
internal fun dropSaltEquivalents(doses: List<String>, evidence: String?): List<String> {
    if (doses.size < 2) return doses
    val txt = evidence.orEmpty()
    if (txt.isBlank()) return doses
    val numRe = Regex("(\\d+(?:[.,]\\d+)?)")
    val unitRe = Regex("(?i)(mg|mcg|gm|g|ml|l|iu|%)")
    fun num(t: String) = numRe.find(t)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
    fun unit(t: String) = unitRe.findAll(t).lastOrNull()?.groupValues?.get(1)?.lowercase()
    fun numText(v: Double): String =
        java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString()
    val stated = Regex("(?i)\\bas\\b|equivalent to|في صورة|يعادل|على هيئة|مكافئ")
    // The sentence that names both amounts and says one is the other's salt form.
    fun wordingStates(base: Double, salt: Double): Boolean {
        val b = numText(base); val s = numText(salt)
        var i = txt.indexOf(s)
        while (i >= 0) {
            val w = txt.substring(maxOf(0, i - 140), minOf(txt.length, i + s.length + 140))
            if (w.contains(b) && stated.containsMatchIn(w)) return true
            i = txt.indexOf(s, i + 1)
        }
        return false
    }
    val out = ArrayList<String>(doses.size)
    for (d in doses) {
        val n = num(d); val u = unit(d)
        val salt = out.asReversed().any { prev ->
            val pn = num(prev); val pu = unit(prev)
            pn != null && pn > 0 && n != null && u != null && u == pu &&
                n / pn in 1.03..1.25 && wordingStates(pn, n)
        }
        if (!salt) out.add(d)
    }
    return out
}

/**
 * English strength text shown with Arabic unit words and Western digits.
 *
 * The digits used to be converted here as well, which made this the second converter beside
 * `ArNum.digits`. Numerals are Western in both languages (Moa, 10 Dec), so only the units are
 * worded for the screen now.
 */
internal fun localizeDose(d: String): String {
    var r = d
    // "per litre" is a unit written as words, not a substance: it becomes «/لتر» (owner, 16 Dec 2026).
    r = Regex("(?i)\\s*per\\s+lit(?:re|er)\\b").replace(r, "/لتر")
    val units = listOf(
        "mcg" to "ميكروجرام", "µg" to "ميكروجرام", "mg" to "مجم", "ml" to "مل",
        "iu" to "وحدة دولية", "g" to "جم", "l" to "لتر"
    )
    for ((en, arU) in units) {
        r = Regex("(?<=[0-9.,\\s/])" + Regex.escape(en) + "(?![A-Za-z])", RegexOption.IGNORE_CASE).replace(r, arU)
    }
    // Arabic unit words next to Latin digits are exactly the line that reorders in an RTL paragraph,
    // so each number-and-unit run leaves here as its own left-to-right run (owner, 16 Dec 2026).
    return com.younes.ypharma.isolateNumbers(r)
}

/**
 * Pack description from the packs/price blob, for the card footer. Most rows store a plain
 * price number there, which is not a pack description and returns null; blob rows keep only
 * the lines that are not price lines and not bare numbers.
 */
internal fun packLineText(p: PackageDetail, ar: Boolean): String? {
    val lines = bulletLines(if (ar) (p.packsPriceAr ?: p.packsPriceEn) else p.packsPriceEn)
    val packLines = lines.filter {
        !Regex("^(price|السعر)\\s*[:：]", RegexOption.IGNORE_CASE).containsMatchIn(it) &&
            !it.matches(Regex("^[0-9]+(?:[.,][0-9]+)?\\s*(جنيه|ج\\.م|egp|EGP)?$"))
    }
    val joined = packLines.joinToString(" · ").takeIf { it.isNotBlank() } ?: return null
    return if (ar) com.younes.ypharma.isolateNumbers(joined) else joined
}

private fun Modifier.pullUp(amount: Dp) = layout { m, c ->
    val p = m.measure(c); val a = amount.roundToPx()
    layout(p.width, (p.height - a).coerceAtLeast(0)) { p.place(0, -a) }
}

@Composable
private fun IconTile(icon: ImageVector, size: Dp, radius: Dp, bg: Color, tint: Color, iconSize: Dp = 20.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), contentAlignment = Alignment.Center) {
        YpIcon(icon, null, tint, size = iconSize)
    }
}

/** Marks text that is shown in English on the Arabic page rather than hidden. */
@Composable
private fun EnTag() {
    // One definition, in ui/components/LanguageTag.kt: the storage screen needs the same chip, and two
    // copies would drift. The detail page keeps its own font so the chip matches the text beside it.
    com.younes.ypharma.ui.components.EnTag(LocalDetailFont.current)
}

/**
 * The catalog's description is the product's physical appearance ("أقراص مغلفة بيضاء على شكل كبسولة..."),
 * not marketing copy. A leading repeat of the dosage form is stripped, because the summary card already
 * shows that form as a tile, and the block is hidden when nothing distinctive is left.
 */
private fun shapeMarkings(description: String?, form: String?): String? {
    val d = description?.trim()?.takeIf { it.length > 8 } ?: return null
    val f = form?.trim()?.takeIf { it.length > 2 }
    var t = d
    if (f != null && t.startsWith(f)) t = t.removePrefix(f).trim().trimStart('.', '،', ',', ':', '-').trim()
    return t.takeIf { it.length >= 12 }
}

@Composable
private fun SectionTitle(text: String, top: Dp) {
    Text(text, style = st(12f, FontWeight.SemiBold, DC.Muted, 0.9f),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = top, bottom = 10.dp))
}

@Composable
private fun CardBox(modifier: Modifier = Modifier, padding: PaddingValues, content: @Composable () -> Unit) {
    Box(modifier.padding(horizontal = YpSpace.ScreenPadding).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(DC.Card)
        .border(1.dp, DC.Border, RoundedCornerShape(24.dp)).padding(padding)) { content() }
}

@Composable
fun DetailScreen(
    sourceDb: String? = null,
    category: String,
    rowNo: Long,
    // Set when the product came from the new api (a search row carries it). The record is then
    // fetched and identified by product_id; category/rowNo stay as the old key for the few things
    // still keyed by it. rowNo 0 means the product has no old id at all.
    productId: String? = null,
    arabic: Boolean = false,
    saved: Boolean = false,
    onBack: () -> Unit = {},
    onToggleSaved: () -> Unit = {},
    onRemindMe: (List<Long>?, String) -> Unit = { _, _ -> },
    onAlternatives: () -> Unit = {},
    // The interactions tile opens the existing interactions screen with this product already added,
    // through the same productInteractions(productId) lookup the manual checker uses.
    onInteractions: (Long, String) -> Unit = { _, _ -> },
    onDose: () -> Unit = {},
    // The alternative's own department travels with the row (H-01): this used to be the old row number
    // alone, and MainActivity opened every one of them as "drugs", so an alternative from cosmetics,
    // supplements or devices landed on a drug page.
    onOpenItem: (Long, String) -> Unit = { _, _ -> },
    onOpenItemWithId: ((Long, String, String?) -> Unit)? = null,
    // The reviews card asks a guest to sign in; the host passes the app's own login route.
    onSignIn: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var isArabicView by remember { mutableStateOf(arabic) }
    // The header button now changes the app language, so this screen follows it instead of holding a private copy
    // that left the rest of the app in the other language.
    LaunchedEffect(arabic) { isArabicView = arabic }
    var detailState by remember { mutableStateOf<Resource<PackageDetail>>(Resource.Loading) }

    var chargedKey by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var quotaBlocked by remember { mutableStateOf(false) }
    val quotaMsg = if (isArabicView) "خلص حد البحث اليومي المجاني (${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit}). جرّب بكرة أو رقّي خطتك."
        else "Daily free search limit (${com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit}) reached. Try again tomorrow or upgrade."

    val localCtx = androidx.compose.ui.platform.LocalContext.current
    // The product this page is about, resolved off the main thread when only a legacy rowNo was passed.
    var resolvedLocalId by remember(productId, rowNo) {
        mutableStateOf(
            productId?.takeIf { it.isNotBlank() }
                ?: com.younes.ypharma.data.OfflineBundle.rowForRowNo(rowNo)?.productId
        )
    }
    LaunchedEffect(productId, rowNo) {
        if (resolvedLocalId == null && rowNo > 0L) {
            resolvedLocalId = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.younes.ypharma.data.LocalDetail.productIdForLegacyRow(localCtx, rowNo)
            }
        }
    }
    val localId: String? = productId?.takeIf { it.isNotBlank() } ?: resolvedLocalId
    var loadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun loadData() {
        loadJob?.cancel()
        DetailPreviewOverride?.let { detailState = Resource.Success(it); return }
        if (quotaBlocked) { detailState = Resource.Error(quotaMsg); return }
        val offlineRow = (productId?.takeIf { it.isNotBlank() } ?: resolvedLocalId)
            ?.let { com.younes.ypharma.data.OfflineBundle.rowFor(it) }
            ?: com.younes.ypharma.data.OfflineBundle.rowForRowNo(rowNo)
        if (offlineRow != null) {
            detailState = Resource.Success(
                PackageDetail(
                    category = category,
                    rowNo = if (offlineRow.rowNo > 0) offlineRow.rowNo else rowNo,
                    productId = offlineRow.productId,
                    tradeNameEn = offlineRow.nameEn,
                    tradeNameAr = offlineRow.nameAr,
                    nameStrengthEn = offlineRow.strength,
                    nameStrengthAr = offlineRow.strength,
                    activeIngredientEn = offlineRow.ingEn,
                    activeIngredientAr = offlineRow.ingAr,
                    dosageFormShortEn = offlineRow.formEn,
                    dosageFormShortAr = offlineRow.formAr,
                )
            )
            Perf.mark("detail-first-content"); Perf.end("result-to-detail")
        }
        loadJob = scope.launch {
            if (offlineRow == null) detailState = Resource.Loading
            val local = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val pid = productId?.takeIf { it.isNotBlank() }
                    ?: resolvedLocalId
                    ?: com.younes.ypharma.data.LocalDetail.productIdForLegacyRow(localCtx, rowNo)
                if (pid != null && resolvedLocalId == null) resolvedLocalId = pid
                pid?.let {
                    com.younes.ypharma.data.LocalDetail.detail(
                        localCtx, it, category, rowNo, if (isArabicView) "ar" else "en",
                    )
                }
            }
            val fresh: Resource<PackageDetail> = if (local != null) Resource.Success(local)
                else Resource.Error(
                    if (isArabicView) "المنتج مش موجود في الملفات اللي على الهاتف."
                    else "This product is not in the files on this phone."
                )
            if (fresh is Resource.Success || offlineRow == null) detailState = fresh
            if (detailState is Resource.Success) { Perf.mark("detail-first-content"); Perf.end("result-to-detail") }
        }
    }

    val activeTier = com.younes.ypharma.data.UserTierManager.currentTier
    LaunchedEffect(category, rowNo, sourceDb, productId, activeTier, if (productId != null) isArabicView else null) {
        val key = if (productId != null) "$sourceDb/p/$productId" else "$sourceDb/$category/$rowNo"
        if (chargedKey != key) {
            if (!com.younes.ypharma.data.UserTierManager.consumeSearch()) {
                quotaBlocked = true
            } else {
                chargedKey = key
                quotaBlocked = false
            }
        }
        loadData()
    }

    val ar = isArabicView
    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDetailFont provides if (ar) YpFont.Cairo else YpFont.Quicksand
    ) {
        Column(Modifier.fillMaxSize().background(ddTokens().canvas).ddGlassLights(ddTokens()).verticalScroll(rememberScrollState())) {
            val dd = ddTokens()
            val pkg = (detailState as? Resource.Success)?.data
            val detailPkgName = pkg?.tradeNameEn
            // 1051: a product opened from anywhere (search, alternatives, interactions, saved) goes into Home's recent list.
            // The recent list is still keyed by the old numeric id, so a product that has none is not pushed there yet.
            LaunchedEffect(detailPkgName, pkg?.tradeNameAr) {
                if (!detailPkgName.isNullOrBlank() && (rowNo > 0 || pkg?.productId != null)) com.younes.ypharma.Recents.push(com.younes.ypharma.SearchHit(com.younes.ypharma.EntityType.MARKET_ITEM, rowNo, detailPkgName, category, "", pkg?.tradeNameAr, pkg?.productId ?: productId))
            }
            val facts = pkg?.let { extractFacts(it, ar) }

            // ===== HEADER: top app bar + the curved arch (Moa's redesign, 10 Dec 2026) =====
            com.younes.ypharma.ui.theme.HeaderStatusBarColor(dd.header, dd.headerTop)
            Column(Modifier.fillMaxWidth().background(dd.header).statusBarsPadding()) {
                DdTopBar(
                    ar = ar,
                    title = if (ar) com.younes.ypharma.CategoryLabels.categoryLabelAr(category).ifBlank { "الأدوية البشرية" }
                            else com.younes.ypharma.CategoryLabels.categoryLabelEn(category).ifBlank { "Human Medicines" },
                    saved = saved || run {
                        val sid = pkg?.productId ?: productId
                        if (sid != null) com.younes.ypharma.Recents.saved.any { it.productId == sid }
                        else com.younes.ypharma.Recents.saved.any { it.entityId == rowNo && it.entityType == com.younes.ypharma.EntityType.MARKET_ITEM }
                    },
                    tokens = dd,
                    onBack = onBack,
                    onLanguage = {
                        com.younes.ypharma.AppSettings.updateLanguage(
                            if (ar) com.younes.ypharma.AppLanguage.ENGLISH else com.younes.ypharma.AppLanguage.ARABIC)
                    },
                    onSaved = {
                        val sid = pkg?.productId ?: productId
                        val nm = pkg?.tradeNameEn
                        if (!nm.isNullOrBlank() && (rowNo > 0 || sid != null)) {
                            val h = com.younes.ypharma.SearchHit(com.younes.ypharma.EntityType.MARKET_ITEM, rowNo, nm, category, "", pkg?.tradeNameAr, sid)
                            com.younes.ypharma.Recents.toggleSaved(h); onToggleSaved()
                        }
                    }
                )
            }
            DdArch(dd)

            when (val state = detailState) {
                is Resource.Loading -> Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { YpSearchItemSkeleton() }
                }
                is Resource.Error -> {
                    if (quotaBlocked) {
                        val used = com.younes.ypharma.data.UserTierManager.searchesUsedToday
                        val limit = com.younes.ypharma.data.UserTierManager.currentTier.dailyLimit
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(dd.card)
                                .border(1.dp, dd.brand.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(dd.brand.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                YpIcon(YpIcons.Shield, contentDescription = null, tint = dd.brand, size = 24.dp)
                            }
                            Text(
                                text = if (ar) "وصلت للحد اليومي للبحث" else "Daily Search Limit Reached",
                                style = ddSt(16f, FontWeight.ExtraBold, dd.textPrimary),
                            )
                            Text(
                                text = if (ar) "استخدمت $used من $limit عملية عرض لتفاصيل الأدوية اليوم. يتجدد الرصيد تلقائياً غداً أو يمكنك ترقية الباقة من الإعدادات."
                                else "You have used $used of $limit drug detail views today. Your quota resets tomorrow, or you can upgrade your plan in Settings.",
                                style = ddSt(12.5f, FontWeight.Medium, dd.textSecondary, lh = 19f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            DdPrimaryButton(
                                label = if (ar) "ترقية الباقة / الإعدادات" else "Upgrade Plan / Settings",
                                tokens = dd,
                                onClick = onOpenSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onBack)
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (ar) "رجوع" else "Back",
                                    style = ddSt(13f, FontWeight.Bold, dd.textSecondary),
                                )
                            }
                        }
                    } else {
                        var showReport by remember { mutableStateOf(false) }
                        val reportContext = androidx.compose.ui.platform.LocalContext.current
                        LaunchedEffect(state.message) {
                            ErrorReporter.currentScreen = "detail"
                            ErrorReporter.enqueue(reportContext, "detail", "", "", "auto-error")
                        }
                        Column(Modifier.fillMaxWidth().padding(20.dp).clip(RoundedCornerShape(24.dp)).background(DC.Card)
                            .border(1.dp, DC.Border, RoundedCornerShape(24.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(if (ar) "تعذر تحميل التفاصيل" else "Unable to load details", style = st(16f, FontWeight.Bold, DC.Ink))
                            Text(dbFailureMessage(ar), style = st(13f, FontWeight.Normal, DC.Muted))
                            Box(Modifier.clip(RoundedCornerShape(22.dp)).background(DC.Btn).clickable { loadData() }.padding(horizontal = 24.dp, vertical = 10.dp)) {
                                Text(if (ar) "إعادة المحاولة" else "Retry", style = st(14f, FontWeight.SemiBold, DC.OnBtn))
                            }
                            Box(Modifier.clip(RoundedCornerShape(22.dp)).clickable { showReport = true }.padding(horizontal = 24.dp, vertical = 10.dp)) {
                                Text(if (ar) "الإبلاغ عن الخطأ" else "Report error", style = st(14f, FontWeight.SemiBold, DC.Link))
                            }
                        }
                        if (showReport) {
                            ReportErrorDialog(arabic = ar, screen = "detail", error = state.message, onDismiss = { showReport = false })
                        }
                    }
                }
                is Resource.Success -> {
                    val p = state.data
                    val f = facts!!
                    val isCos = isCosCategory(p.category)
                    // B-04: every piece of state below belongs to ONE product, so it is keyed on that
                    // product's own identity. rowNo is 0 for a product that has no legacy id, and keying
                    // on it made two different products share one slot (one medicine's prices under
                    // another) while firing the legacy RPCs with rowNo 0.
                    val stateKey: Any = productId ?: "$category:$rowNo"
                    // Cosmetics: one worker call gives the product image, its description and the per-shop prices,
                    // so the card and the price sheet both fill from it. It is cached 24h server-side.
                    var cos by remember(stateKey) { mutableStateOf<CloudCatalogRepository.CosPrices?>(null) }
                    var cosLoading by remember(stateKey) { mutableStateOf(false) }
                    var cosFailed by remember(stateKey) { mutableStateOf(false) }
                    var cosTick by remember(stateKey) { mutableStateOf(0) }
                    // Cosmetics prices came from a server that priced a name against shop pages. The
                    // catalogue file carries no cosmetics prices, and the rule is that nothing is asked
                    // of a server for a screen, so the cosmetics card draws without a price block
                    // rather than failing quietly. Named to main as a behaviour change.
                    LaunchedEffect(stateKey, cosTick) {
                        if (isCos) { cosLoading = false; cosFailed = false }
                    }

                    // ===== SUMMARY CARD (Moa's medicine-card design, screenshots 43949030 / 43951293) =====
                    // The shop rows load for every product; the card shows the shop's own photo when one exists,
                    // so an antiseptic reads as the product it is and the form icon stays only where no shop has one.
                    var sheet by remember(stateKey) { mutableStateOf(0) } // 1 alternatives, 2 price sheet
                    var ddConcSel by remember(stateKey) { mutableStateOf(0) }
                    var pharm by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.PharmacyPrice>?>(null) }
                    val shopPhoto = pharm?.sortedBy { if (it.inStock == false) 1 else 0 }?.firstOrNull { !it.imageUrl.isNullOrBlank() }?.imageUrl
                    if (isCos) CosmeticSummaryCard(p, cos, ar) else Column(Modifier.pullUp(56.dp).padding(horizontal = YpSpace.ScreenPadding)) {
                        val nameAr = p.tradeNameAr?.trim()?.takeIf { it.isNotEmpty() } ?: arabicTradeName(p.nameStrengthAr)
                        val nameEn = p.tradeNameEn.trim().takeIf { it.isNotBlank() }
                        val ddName = cleanTradeName((if (ar) nameAr ?: nameEn else nameEn ?: nameAr) ?: "—")
                        val okClass = { v: String? -> v?.trim()?.takeIf { it.isNotBlank() && !com.younes.ypharma.data.LeafletText.isStubClass(it) } }
                        val classText = if (ar) (okClass(p.atcGroupAr) ?: okClass(p.atcGroupEn)) else (okClass(p.atcGroupEn) ?: okClass(p.atcGroupAr))
                        val classTags = classText?.split('،', ';', ',', '؛')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                        // Moa, 2026-12-11: one number system on the Arabic screen. The strength rows now
                        // take the same Arabic-Indic digits the rest of the card uses.
                        val ddRows = ingredientRows(p, ar)
                        // Same rule as the ingredient rows: the unit is worded for the screen.
                        val ddConc = strengthParts(p).mapIndexed { i, t ->
                            if (ar) localizeDose(arabicStrengthToken(t, ddRows.getOrNull(i)?.first)) else t
                        }
                        DdHeroCard(
                            model = DdHeroModel(
                                name = ddName,
                                priceNumber = ArNum.digitsOrNull(p.finalPrice?.let { priceDisplay(it.toString()) ?: it.toString() } ?: f.priceNum?.let { priceDisplay(it) ?: it }, ar),
                                priceCurrency = if (ar) "ج.م" else "EGP",
                                currencyLeads = ar,
                                concentrations = ddConc,
                                selectedConcentration = ddConcSel.coerceIn(0, maxOf(0, ddConc.size - 1)),
                                classes = classTags,
                                ingredientLabel = if (ddRows.size > 1) (if (ar) "المواد الفعالة" else "Active ingredients") else (if (ar) "المادة الفعالة" else "Active ingredient"),
                                ingredients = ddRows,
                                unpairedStrength = unpairedStrengthLine(p, ar),
                                routeLabel = if (ar) "طريقة التناول" else "Route",
                                route = f.route,
                                formLabel = if (ar) "الشكل الدوائي" else "Dosage form",
                                form = f.form,
                                priceButtonLabel = if (ar) "الأسعار في الصيدليات" else "Pharmacy prices",
                                // The cell is drawn only when the local price file has a price for
                                // this product; until then it is simply absent, not empty and not
                                // "checking". Removing the pack therefore removes the cell by itself.
                                priceAvailable = !pharm.isNullOrEmpty(),
                                priceBusy = rowNo > 0L && (pharm == null || cosLoading),
                            ),
                            formIcon = formStyleFor(p, f.form).icon,
                            tokens = dd,
                            onSelectConcentration = { ddConcSel = it },
                            onPrices = { sheet = 2 },
                        )
                    }

                    // ===== ACTION TILES (1044: Alternatives / Availability / Price; Dosage + Safety live under "More") =====
                    var claimsOpen by remember(stateKey) { mutableStateOf(false) }
                    var alts by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.AltRow>?>(null) }
                    var altsFailed by remember(stateKey) { mutableStateOf(false) }
                    // Same ingredient at another strength: only filled when the exact-strength query has nothing.
                    var altsSame by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
                    var live by remember(stateKey) { mutableStateOf<CloudCatalogRepository.LivePrices?>(null) }
                    var liveLoading by remember(stateKey) { mutableStateOf(false) }
                    var liveFailed by remember(stateKey) { mutableStateOf(false) }
                    var liveTick by remember(stateKey) { mutableStateOf(0) }
                    var availChecking by remember(stateKey) { mutableStateOf(false) }
                    LaunchedEffect(stateKey, sheet == 2, liveTick) {
                        // Biocides are antiseptics and disinfectants, and the price worker answers for them
                        // too (Betadine 10 g/100 ml comes back with live Drug Eye offers), so the sheet opens
                        // here as it does for drugs. The Egypt-only rule and the 25-second throttle stay in
                        // the worker, not here.
                        val priceCat = p.category
                        // The script is keyed by the catalogue's legacy row number, and a page opened by
                        // product id carries none: rowNo was 0, canCheck was false, and the tile never
                        // asked the script at all. Resolve it from the phone's own identifier table.
                        val priceSeq = if (rowNo > 0L) rowNo
                            else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                localId?.let { com.younes.ypharma.data.LocalDetail.legacyRowFor(localCtx, it) } ?: 0L
                            }
                        // Prices come from the local database only (owner, 17 Dec 2026). The live
                        // Worker path is removed rather than disabled at the UI: nothing in this
                        // screen asks ypharma-prices for a price any more, so the app cannot show a
                        // price the shipped files do not contain.
                        val canCheck = false
                        if (canCheck) {
                            if (AvailabilityCheckingPreviewOverride) { availChecking = true; return@LaunchedEffect }
                            if (AvailabilityFailedPreviewOverride) { availChecking = false; liveFailed = true; return@LaunchedEffect }
                            val previewLive = LivePricesPreviewOverride
                            if (previewLive != null) { live = previewLive; availChecking = false; return@LaunchedEffect }
                            // The availability tile needs the script's own answer as soon as the page opens,
                            // not only when the price sheet is tapped: "Not checked yet" on a product the
                            // script can answer is a state this screen never shows (Moa, 11 Dec 2026).
                            // liveLoading stays the sheet's spinner, so the price tile is not held hostage by
                            // a check it does not need; the tile has its own short "checking" state.
                            val forSheet = sheet == 2
                            if (forSheet) liveLoading = true else availChecking = true
                            liveFailed = false
                            var res = CloudCatalogRepository.fetchLivePrices(priceSeq, liveTick > 0)
                            if (res != null && res.state == "busy") {
                                kotlinx.coroutines.delay(if (forSheet) 60_000L else 20_000L)
                                res = CloudCatalogRepository.fetchLivePrices(priceSeq, false)
                            }
                            if (res == null || res.state == "busy" || res.state == "error") liveFailed = true else live = res
                            liveLoading = false; availChecking = false
                        }
                    }
                    LaunchedEffect(stateKey, p.category, localId) {
                        val (rows, prices) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                            val r = pid?.let { com.younes.ypharma.data.LocalDetail.altRows(localCtx, it, p.category) } ?: emptyList()
                            val ph = pid?.let { com.younes.ypharma.data.LocalDetail.pharmacyPrices(localCtx, it) } ?: emptyList()
                            r to ph
                        }
                        altsFailed = false
                        alts = rows
                        altsSame = emptyList()
                        pharm = prices
                    }
                    // The availability tile reads the prices pack itself. availability_ok and
                    // availability_checked were columns of the retired server path and exist in none
                    // of the shipped packs (checked by the DB agent, 18 Dec 2026), so the tile was
                    // answering from a number that was always absent and fell through to a
                    // "Checking pharmacies..." that could never finish. The pack's own columns are
                    // availability_status, availability_pct, places_found and places_searched.
                    var availLocal by remember(stateKey) {
                        mutableStateOf<com.younes.ypharma.data.StaticCatalog.Availability?>(null)
                    }
                    LaunchedEffect(stateKey, localId, p.productId) {
                        val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                        availLocal = if (pid == null) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.ypharma.data.StaticCatalog.availabilityFor(localCtx, pid)
                            }
                    }
                    val availState = when {
                        p.availChecked == null || p.availChecked <= 0 -> 0
                        (p.availOk ?: 0) > 0 -> 1
                        else -> 2
                    }
                    // Never the word "Unknown", and never a state that never moves: the tile says what the
                    // check actually found. The live read from the price script is the answer of record for
                    // this product right now (five pharmacy shops plus the Drug Eye wholesale feed), so it
                    // says in stock or not found for real. The stored price_final row is only the fallback,
                    // for when the script cannot answer at all.
                    val availOkN = p.availOk ?: 0
                    // Read the state into a local: `live` is a delegated property, so Kotlin will not
                    // smart-cast it and the null check below would not compile against it directly.
                    val liveNow = live
                    val liveShopsInStock = liveNow?.shops?.count { it.inStock } ?: 0
                    val liveWarehouses = liveNow?.warehouse?.size ?: 0
                    val liveAnswered = liveNow != null &&
                        (liveNow.shopsSearched.isNotEmpty() || liveNow.warehouseState == "ok" || liveNow.chefaaState == "ok")
                    val availLabel = when {
                        liveAnswered && liveShopsInStock + liveWarehouses > 0 -> when {
                            // Singular when the count is one: "1 warehouses" was in the first frame of
                            // this tile (11 Dec 2026) and a count line is read as data, so it must be right.
                            liveShopsInStock > 0 && liveWarehouses > 0 ->
                                if (ar) ArNum.digits("$liveShopsInStock", true) + " صيدلية و" + ArNum.digits("$liveWarehouses", true) + " مخزن"
                                // Two short lines, not one long one: "2 pharmacies, 1 warehouse" measured
                                // 136dp against 142dp of card content, 6dp of margin where main's rule is 8
                                // (AvailabilityFitTest, 11 Dec 2026). Same words, split where they already
                                // break, so the count stays exact and each line has room at 1.3x too.
                                else "$liveShopsInStock " + (if (liveShopsInStock == 1) "pharmacy" else "pharmacies") + ",\n" +
                                     "$liveWarehouses " + (if (liveWarehouses == 1) "warehouse" else "warehouses")
                            liveShopsInStock > 0 ->
                                if (ar) "متوفر في " + ArNum.digits("$liveShopsInStock", true) + " صيدلية"
                                else "In stock at $liveShopsInStock " + (if (liveShopsInStock == 1) "pharmacy" else "pharmacies")
                            else -> if (ar) "متوفر في " + ArNum.digits("$liveWarehouses", true) + " مخزن"
                                    else "In stock at $liveWarehouses " + (if (liveWarehouses == 1) "warehouse" else "warehouses")
                        }
                        liveAnswered -> if (ar) "ملقاهوش في الصيدليات المفحوصة" else "Not at these pharmacies"
                        availState == 1 -> if (ar) "متوفر في " + ArNum.digits("$availOkN", true) + " صيدلية" else "In stock at $availOkN pharmacies"
                        availState == 2 -> if (ar) "غير متوفر في الصيدليات المفحوصة" else "Not in stock at checked pharmacies"
                        // The pack's own answer, in four states. A rare availability_status
                        // override wins when it is set; otherwise the percentage decides, and all
                        // four columns null is "no data recorded", never "not available".
                        else -> availabilityLabel(availLocal, ar)
                    }
                    val priceShown = ArNum.digitsOrNull(p.finalPrice?.let { priceDisplay(it.toString()) ?: it.toString() } ?: f.priceNum?.let { priceDisplay(it) ?: it }, ar)
                    val priceSub = if (p.finalPrice != null) (if (ar) "ج.م" else "EGP") else if (priceShown != null) (if (ar) "من الكتالوج" else "catalog") else ""
                    // Something price-shaped is still on its way (the shop rows, the cosmetics worker, a live read):
                    // the button says so instead of looking ready. A product with no package row cannot have a
                    // price lookup at all, and that used to leave this button spinning for ever because the
                    // fetch returns early and pharm stayed null (review H-05). No lookup means no button: a
                    // control that can never finish is worse than one that is not there.
                    val pricesUnavailable = rowNo <= 0L
                    val priceBusy = !pricesUnavailable && (pharm == null || cosLoading || liveLoading)
                    // How many pairs the dataset records for this product, for the fourth tile.
                    // null until the lookup answers, and null again when the answer is "no record" or
                    // the lookup failed: a 0 on the tile would read as reassurance, and this screen
                    // never lets a missing record look like safety. The tile opens either way and the
                    // interactions screen states which of the three cases applies.
                    var interactionPairs by remember(stateKey) { mutableStateOf<Int?>(null) }
                    // Absence of the interactions pack is a different fact from "no pair recorded",
                    // and since 17 Dec 2026 the pack is optional so a phone can legitimately be
                    // without it. The tile says which of the two it is instead of leaving the user to
                    // read a missing download as a clean bill of health.
                    var interactionsMissing by remember(stateKey) { mutableStateOf(false) }
                    // One rule for the whole screen: drugs and biological carry interactions, the other
                    // five departments do not (catalog.department.is_drug), so the tile is not drawn at
                    // all rather than drawn empty with a sentence explaining why.
                    val isDrugDept = com.younes.ypharma.CategoryLabels.isDrugDepartment(p.category)
                    LaunchedEffect(stateKey, p.category, localId) {
                        val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                        val lookupHere = DetailPreviewOverride == null && isDrugDept && pid != null
                        interactionsMissing = lookupHere &&
                            com.younes.ypharma.data.DeviceDb.interactionsDb(localCtx) == null
                        interactionPairs = if (!lookupHere || interactionsMissing) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.ypharma.data.LocalDetail.interactionPairCount(localCtx, pid!!)
                                    ?.takeIf { it > 0 }
                            }
                    }
                    val ddTools = buildList {
                        add(DdTool(
                            title = if (isCos) (if (ar) "من نفس الماركة" else "Same brand") else (if (ar) "البدائل" else "Alternatives"),
                            sub = alts?.let { a ->
                                when {
                                    a.isNotEmpty() -> similarCount(a.size, sameStrength = true, ar = ar)
                                    altsSame.isNotEmpty() -> similarCount(altsSame.size, sameStrength = false, ar = ar)
                                    altsFailed -> if (ar) "مقدرناش نتحقق دلوقتي" else "Couldn't check now"
                                    isCos || p.category.equals("drugs", true) || p.category.equals("drug", true) -> if (ar) "لا توجد مشابهات" else "No similar medicines"
                                    else -> if (ar) "غير مدرج" else "Not listed"
                                }
                            } ?: (if (ar) "من نفس المادة الفعالة" else "Same active ingredient"),
                            accent = dd.accentAlternatives,
                            icon = DdArrowLeftRightIcon,
                        ) { sheet = 1 })
                        add(DdTool(
                            title = if (ar) "التوفر" else "Availability",
                            sub = if (isCos) (if (ar) "في صفحة الأسعار" else "In prices") else availLabel,
                            accent = dd.accentAvailability,
                            icon = DdPackageCheckIcon,
                        ) { sheet = 2 })
                        add(DdTool(
                            title = if (ar) "ذكّرني" else "Remind me",
                            sub = if (ar) "ضبط تنبيه يومي" else "Daily reminder",
                            accent = dd.accentRemind,
                            icon = DdBellRingIcon,
                        ) { onRemindMe(p.ingredientIds, p.tradeNameEn) })
                        if (isDrugDept) add(DdTool(
                            title = if (ar) "التداخلات" else "Interactions",
                            sub = when {
                                interactionsMissing -> if (ar) "التداخلات مش منزّلة" else "Interactions not downloaded"
                                interactionPairs != null -> if (ar) "${interactionPairs} مسجّل" else "${interactionPairs} recorded"
                                else -> if (ar) "فحص الأمان" else "Safety check"
                            },
                            accent = dd.accentInteractions,
                            icon = DdShieldAlertIcon,
                        ) { onInteractions(rowNo, p.tradeNameEn) })
                    }
                    Box(Modifier.padding(start = YpSpace.ScreenPadding, end = YpSpace.ScreenPadding, top = 16.dp)) {
                        DdToolsGrid(ddTools, dd)
                    }
                    if (sheet == 1) AlternativesSheet(alts ?: emptyList(), ar, { sheet = 0 }, { rn, cat, pid -> onOpenItemWithId?.invoke(rn, cat, pid) ?: onOpenItem(rn, cat) }, p.category, unlisted = !(isCos || p.category.equals("drugs", true) || p.category.equals("drug", true)), same = altsSame, failed = altsFailed)
                    if (sheet == 2 && isCos) CosPriceSheet(cos, cosLoading, cosFailed, { cosTick++ }, ar) { sheet = 0 }
                    if (sheet == 2 && !isCos) PriceSheet(priceShown, p.finalPrice != null, availLabel, pharm ?: emptyList(), live, liveLoading, liveFailed, { liveTick++ }, ar, bio = !(p.category.equals("drugs", true) || p.category.equals("drug", true))) { sheet = 0 }

                    // ===== MANUFACTURER + REGISTRATION: one card (Moa's redesign, 10 Dec 2026) =====
                    val visibleMaker = f.manufacturer?.takeIf { !ar || it.any { c -> c in '\u0600'..'\u06FF' && c.isLetter() } }
                    val originLabel = f.origin?.takeIf { it.isNotBlank() }
                        ?.let { com.younes.ypharma.data.CatalogLocalize.registrationType(it, ar) ?: it }
                    if (visibleMaker != null || !f.regNo.isNullOrBlank() || originLabel != null ||
                        (ar && !(p.manufacturerEn ?: p.companyEn).isNullOrBlank())) {
                        val logoCtx = androidx.compose.ui.platform.LocalContext.current
                        // Logo lookup may use either recorded name of the same manufacturer; display stays localized.
                        val logoNames = listOfNotNull(f.manufacturer,
                            if (f.manuIsCompany) p.companyEn else p.manufacturerEn ?: p.companyEn?.takeIf { p.companyLogoOk })
                            .distinct()
                        val makerLogo by produceState<android.graphics.Bitmap?>(null, p.manufacturerLogoUrl, logoNames, f.manuLogoAllowed) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                resolveMakerLogo(
                                    // The bundled mark still wins where the app has one: he asked for
                                    // the Kahira mark back exactly as it was, and no company may start
                                    // drawing a different logo because a hosted file exists. What
                                    // changed on 10 Dec is that every company WITHOUT a bundled mark
                                    // stopped drawing at all: the hosted table holds 1,174 companies
                                    // and the card never looked at it. It looks again, second.
                                    hostedUrl = null,
                                    names = logoNames,
                                    // Stayed on. Turning it off on 10 Dec took the logo off every company the app does not
                                    // bundle, Amoun among them, and ApprovedBehaviourGuardTest holds it on.
                                    allowNameLookup = true,
                                    hosted = { u -> com.younes.ypharma.data.CompanyLogoStore.forUrl(logoCtx, u) },
                                    byName = { n -> com.younes.ypharma.data.CompanyLogoStore.forManufacturer(logoCtx, n) },
                                    // Nothing is bundled any more (owner, 16 Dec: no images in the APK).
                                    // A company's mark comes from the logo pack, or from our hosting
                                    // through the name lookup, or the card draws none.
                                    bundled = { null },
                                )
                            }
                        }
                        Box(Modifier.padding(horizontal = YpSpace.ScreenPadding, vertical = 16.dp)) {
                            DdMakerCard(
                                makerLabel = when {
                                    f.manuIsCompany && ar -> "الشركة"
                                    f.manuIsCompany -> "Company"
                                    ar -> "المصنع"
                                    else -> "Manufacturer"
                                },
                                makerName = visibleMaker,
                                originLabel = originLabel,
                                logo = makerLogo?.asImageBitmap(),
                                registrationLabel = if (ar) "رقم التسجيل بهيئة الدواء" else "EDA registration no.",
                                registrationNumber = f.regNo?.takeIf { it.isNotBlank() },
                                statusLabel = f.license?.takeIf { it.isNotBlank() }
                                    ?.let { com.younes.ypharma.data.CatalogLocalize.licenseStatus(it, ar) ?: it },
                                registrationExtra = listOfNotNull(
                                    p.marketingType?.takeIf { it.isNotBlank() }?.let { (if (ar) "التسويق: " else "Marketing: ") + it },
                                    p.pricingStatus?.takeIf { it.isNotBlank() }?.let { (if (ar) "التسعير: " else "Pricing: ") + it },
                                ).joinToString(" · ").ifBlank { null },
                                tokens = dd,
                                onCopyRegistration = {},
                            )
                        }
                    }

                    // ===== MANUFACTURER'S CLAIMS (products.claims_ar / claims_en, exposed since 1.0.154) =====
                    // Rendered only when the catalog holds claims for this product; English claims on the
                    // Arabic page are marked "EN" instead of appearing as unannounced English.
                    val claims = remember(p, ar) { p.claimsList(ar) }
                    if (claims != null && claims.second.isNotEmpty()) {
                        val allClaims = claims.second
                        SectionTitle(if (ar) "الفوائد المعلنة" else "CLAIMS", 24.dp)
                        // CardBox puts its content in a Box, so header, list and the "more" link have to sit in
                        // one Column; as siblings they were drawn on top of each other.
                        CardBox(modifier = Modifier.padding(horizontal = YpSpace.ScreenPadding), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                          Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (ar) "ما يقوله المصنع عن المنتج" else "What the manufacturer says", style = st(11.5f, FontWeight.Normal, DC.Muted))
                                if (claims.first) EnTag()
                            }
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                (if (claimsOpen) allClaims else allClaims.take(3)).forEach { line ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.padding(top = 6.dp).size(5.dp).clip(CircleShape).background(DC.Mint))
                                        Text(line, style = st(13f, FontWeight.Normal, DC.Ink), modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (allClaims.size > 3) {
                                Text(
                                    if (claimsOpen) (if (ar) "أقل" else "Less") else (if (ar) "المزيد (${allClaims.size - 3})" else "More (${allClaims.size - 3})"),
                                    style = st(12.5f, FontWeight.Bold, DC.MintDark),
                                    modifier = Modifier.padding(top = 9.dp).clickable { claimsOpen = !claimsOpen })
                            }
                          }
                        }
                    }

                    // ===== LEAFLET ACCORDIONS (all collapsed until tapped) =====
                    // Sections that only repeat the card facts (form, route, manufacturer, ingredients, strength, price) are hidden (Moa, msg 43861003).
                    val sections = remember(p, ar) { p.buildClinicalSections().filter { it.key != "product_id" && it.key != "eda_registration" && it.hasContent && sectionBeyondHeader(it, ar, f, p) } }
                    if (sections.isNotEmpty()) {
                        Column(Modifier.padding(horizontal = YpSpace.ScreenPadding, vertical = 16.dp)) {
                            DdSectionTitle(if (ar) "النشرة الدوائية" else "Drug Leaflet", dd)
                            DdCard(dd, padding = 0.dp) {
                                sections.forEachIndexed { idx, sec ->
                                    if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(dd.divider))
                                    LeafletAccordion(sec, ar, p, dd)
                                }
                            }
                        }
                    }
                    // Three empty states, three sentences (main, 2026-12-09 18:17). "not_usable" is a
                    // leaflet we hold that is the wrong leaflet for this medicine, so it reads differently
                    // from a medicine that has no leaflet at all, and it never falls back to the bundle
                    // file. The reason the catalogue records is for us, not for this screen. A state we
                    // could not read shows nothing extra rather than a claim.
                    //
                    // This sentence used to sit in the else branch, so it appeared only when the page had
                    // NO sections at all. Betaxolol carries composition and ATC from the product record,
                    // not from the leaflet, so the section list was never empty and the sentence could
                    // never render (run 48367393214, frame 14). The state decides, not the section count.
                    val leafletMsg = when (p.leafletState) {
                        "not_usable" -> if (ar) "النشرة غير متاحة لهذا المنتج" else "The leaflet is not available for this product"
                        "none" -> if (ar) "لا توجد نشرة لهذا المنتج" else "No leaflet for this product"
                        else -> null
                    }
                    if (leafletMsg != null) {
                        if (sections.isEmpty()) SectionTitle(if (ar) "النشرة الدوائية" else "LEAFLET", 24.dp)
                        YpCard(Modifier.padding(horizontal = YpSpace.ScreenPadding)) {
                            Text(
                                leafletMsg,
                                style = (if (ar) YpType.Body.ar() else YpType.Body).copy(color = YpColor.TextMuted),
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    // TEMPORARY: the community host is keyed by "DR" + (1000000 + the old row number), so a
                    // product with no old id has no key there and the card is hidden rather than shown
                    // under a guessed one. The community is being rebuilt fresh on Vercel with accounts,
                    // and when that lands posts and ratings key on product_id and this DR scheme dies with
                    // the old host. Do not build anything new on it.
                    if (category == "drugs" && rowNo > 0) DrugCommunitySection(rowNo, ar, onSignIn)
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}

/**
 * Moa's medicine summary card (his design, screenshots 43949030 EN and 43951293 AR): cream
 * capsule tile + trade name + form subtitle, a navy price block with a green accent bar and a
 * green currency label, a mint panel with one row per active ingredient and its dose chip,
 * route and dosage-form tiles with his route icons, and a pack footer only when the data
 * carries a pack description. There is no last-updated source in the data, so the card
 * shows none. Rows that have no data are omitted.
 */
/**
 * The dosage-form glyph for a product. A biocide or pesticide that sprays draws the spray can, whatever
 * its form text says (its text reads "Inhalation", which otherwise routes to the asthma inhaler); a
 * medicine keeps its own glyph. Moa's direction, 2026-12-05.
 */
@Composable
private fun formStyleFor(p: PackageDetail, formText: String?): com.younes.ypharma.ui.components.FormStyle {
    // The family colour comes from the form kind; the glyph comes from the form code, so a row draws the
    // sheet's own artwork for its exact form (a soft capsule, a mouthwash) and not its family's sample.
    val style = com.younes.ypharma.ui.components.FormStyles.of(
        com.younes.ypharma.ui.components.DosageForms.kindFor(p.formCode, formText, p.category))
    val icon = com.younes.ypharma.ui.components.DosageForms.iconFor(p.formCode, formText, p.category)
    return if (icon === style.icon) style else style.copy(icon = icon)
}

internal data class RatingComment(val rating: Int, val body: String, val status: String, val mine: Boolean, val name: String, val whenMs: Long?)

/** Colours of the rating card, from Moa's "Ratings Card" design (light), with dark-theme equivalents. */
private object RC {
    val dark get() = AppThemeState.isDark
    val Ink get() = if (dark) Color(0xFFF5F6F8) else Color(0xFF14284B)
    val Muted get() = if (dark) Color(0xFF9AA3B5) else Color(0xFF4F5F7A)
    val Body get() = if (dark) Color(0xFFD5DAE4) else Color(0xFF2A3B5C)
    val Rule get() = if (dark) Color(0xFF4A4A4A) else Color(0xFFE3E9F2)
    val Fill get() = if (dark) Color(0xFF9FB4E0) else Color(0xFF14284B)
    val StarOn = Color(0xFFF2A21B)
    val StarOff get() = if (dark) Color(0xFF3A4150) else Color(0xFFC9D2E0)
    val Avatar get() = if (dark) Color(0xFF1B2A44) else Color(0xFFDCE7F5)
    val Dash get() = if (dark) Color(0xFF6B7488) else Color(0xFF94A0B8)
    val BtnOffBg get() = if (dark) Color(0xFF1B1D23) else Color(0xFFE3E9F2)
    val BtnOffText get() = if (dark) Color(0xFF5A6270) else Color(0xFF5B6B85)
    val BtnOnBg get() = if (dark) Color(0xFFE8EEFB) else Color(0xFF14284B)
    val BtnOnText get() = if (dark) Color(0xFF14284B) else Color.White
    val Field get() = if (dark) Color(0xFF14161B) else Color.White
    val FieldBorder get() = if (dark) Color(0xFF2B2F38) else Color(0xFFC5D0E0)
    val Placeholder get() = if (dark) Color(0xFF7C879A) else Color(0xFF8A96AB)
}

private val StarPathData = "M12 2.5l2.9 6.1 6.6.8-4.9 4.6 1.3 6.6L12 17.2 6.1 20.6l1.3-6.6L2.5 9.4l6.6-.8z"

private fun relTime(ms: Long?, ar: Boolean): String {
    if (ms == null) return ""
    val m = (System.currentTimeMillis() - ms).coerceAtLeast(0) / 60000
    val h = m / 60; val d = h / 24; val w = d / 7; val mo = d / 30; val y = d / 365
    return if (ar) when {
        m < 1 -> "الآن"
        m < 60 -> "منذ $m دقيقة"
        h < 24 -> "منذ $h ساعة"
        d < 7 -> if (d == 1L) "منذ يوم" else if (d == 2L) "منذ يومين" else "منذ $d أيام"
        d < 30 -> if (w == 1L) "منذ أسبوع" else if (w == 2L) "منذ أسبوعين" else "منذ $w أسابيع"
        d < 365 -> if (mo == 1L) "منذ شهر" else if (mo == 2L) "منذ شهرين" else "منذ $mo أشهر"
        else -> if (y == 1L) "منذ سنة" else if (y == 2L) "منذ سنتين" else "منذ $y سنوات"
    } else when {
        m < 1 -> "just now"
        m < 60 -> "$m min ago"
        h < 24 -> "$h h ago"
        d < 7 -> "$d day${if (d == 1L) "" else "s"} ago"
        d < 30 -> "$w week${if (w == 1L) "" else "s"} ago"
        d < 365 -> "$mo month${if (mo == 1L) "" else "s"} ago"
        else -> "$y year${if (y == 1L) "" else "s"} ago"
    }
}

@Composable
private fun DrugCommunitySection(rowNo: Long, ar: Boolean, onSignIn: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val drugId = "DR" + (1000000L + rowNo)
    val revision = remember(rowNo) {
        java.security.MessageDigest.getInstance("SHA-256").digest("ypharma-app-drug:$rowNo".toByteArray()).joinToString("") { "%02x".format(it) }
    }
    var count by remember(drugId) { mutableStateOf(0) }
    var ratingsFailed by remember(drugId) { mutableStateOf(false) }
    var avg by remember(drugId) { mutableStateOf<Double?>(null) }
    var myRating by remember(drugId) { mutableStateOf(0) }
    var comments by remember(drugId) { mutableStateOf<List<RatingComment>>(emptyList()) }
    var dist by remember(drugId) { mutableStateOf(listOf(0, 0, 0, 0, 0)) }
    var pick by remember(drugId) { mutableStateOf(0) }
    var busy by remember(drugId) { mutableStateOf(false) }
    var msg by remember(drugId) { mutableStateOf<String?>(null) }
    var text by remember(drugId) { mutableStateOf("") }
    var reload by remember(drugId) { mutableStateOf(0) }
    fun errText(code: String?) = when (code) {
        "AUTH_REQUIRED", "UNAUTHORIZED", "INVALID_TOKEN" -> if (ar) "سجّل الدخول لتقييم المعلومات وإضافة تعليق" else "Sign in to rate the information and add a comment"
        "AUTH_UNAVAILABLE", "SERVICE_UNAVAILABLE" -> if (ar) "خدمة التقييم والتعليقات غير متاحة مؤقتًا. حاول لاحقًا." else "Ratings and comments are temporarily unavailable. Try again later."
        "REVISION_CLOSED", "INVALID_DRUG_REF" -> if (ar) "غير متاح لهذا الدواء بعد" else "Not available for this drug yet"
        null -> null
        else -> (if (ar) "تعذر التنفيذ: " else "Failed: ") + code
    }
    val preview = DetailReviewsPreviewOverride
    val signedIn = preview != null || !com.younes.ypharma.data.AuthStore.accessToken.isNullOrBlank()
    LaunchedEffect(drugId, reload, signedIn) {
        if (preview != null) {
            count = preview.count
            avg = preview.average
            comments = preview.comments
            dist = (1..5).map { n -> preview.comments.count { it.rating == n } }
            msg = null
            return@LaunchedEffect
        }
        if (!signedIn) {
            msg = errText("AUTH_REQUIRED")
            return@LaunchedEffect
        }
        val r = com.younes.ypharma.data.CommunityApi.ratingSummary(drugId, revision)
        // A failed read is not a zero: with the request unanswered the header used to say "No ratings
        // yet", which reads as a fact about the product rather than about the connection.
        ratingsFailed = !r.ok
        if (r.ok) {
            count = r.data?.optInt("rating_count") ?: 0
            avg = if (r.data?.isNull("average_rating") == false) r.data?.optDouble("average_rating") else null
        }
        if (r.ok) {
            myRating = r.data?.optInt("my_rating", 0) ?: 0
            if (pick == 0) pick = myRating
            val dj = r.data?.optJSONObject("distribution")
            dist = (1..5).map { dj?.optInt(it.toString(), 0) ?: 0 }
            val arr = r.data?.optJSONArray("comments")
            comments = if (arr == null) emptyList() else (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RatingComment(o.optInt("rating"), o.optString("body"), o.optString("status"), o.optBoolean("mine", false),
                    o.optString("first_name"),
                    runCatching { java.time.OffsetDateTime.parse(o.optString("created_at")).toInstant().toEpochMilli() }.getOrNull())
            }
            msg = null
        } else msg = errText(r.error)
    }
    val dd = ddTokens()
    Column(
        Modifier.fillMaxWidth().padding(horizontal = YpSpace.ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DdReviewsHeader(
            ar = ar,
            countLabel = if (ratingsFailed) (if (ar) "مقدرناش نحمّل التقييمات" else "Couldn't load ratings")
                         else if (count == 0) (if (ar) "لا توجد تقييمات بعد" else "No ratings yet")
                         else (if (ar) "$count تقييم" else "$count ratings"),
            tokens = dd,
        )
        if (!signedIn) {
            DdReviewsGuest(ar, dd, onSignIn)
        } else {
            DdCard(dd, padding = 16.dp) {
                DdReviewsSignedIn(
                    ar = ar,
                    count = count,
                    average = avg,
                    pick = pick,
                    onPick = { pick = it },
                    text = text,
                    onText = { text = it },
                    onSend = {
                        scope.launch {
                            busy = true
                            val r = com.younes.ypharma.data.CommunityApi.rate(drugId, revision, pick, text.trim().ifEmpty { null })
                            busy = false
                            if (r.ok) { myRating = pick; text = ""; msg = null; reload++ } else msg = errText(r.error)
                        }
                    },
                    sendEnabled = pick > 0 && !busy,
                    comments = comments.map {
                        DdReviewItem(
                            name = it.name.ifBlank { if (ar) "مستخدم" else "User" },
                            rating = it.rating,
                            body = it.body,
                            whenText = relTime(it.whenMs, ar),
                            pending = it.status == "pending",
                        )
                    },
                    tokens = dd,
                )
            }
        }
    }
    // The guest card carries the sign-in prompt itself, so the red line would be the same
    // sentence twice. It stays for failures that happen while signed in.
    if (signedIn) msg?.let { Text(it, color = ddTokens().accentDanger, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
}

/**
 * True when the section carries something beyond the summary-card facts. Sections about the
 * form, route, manufacturer, ingredients, strength or price whose every line is already shown
 * on the card are dropped (Moa, msg 43861003); a line with any extra detail keeps the section visible.
 */
private fun sectionBeyondHeader(sec: DetailSectionItem, ar: Boolean, f: DrugFacts, p: com.younes.ypharma.data.PackageDetail): Boolean {
    if (sec.key != "std_form" && sec.key != "route" && sec.key != "form_mfg" &&
        sec.key != "active_ingredients" && sec.key != "composition" && sec.key != "packs_price") return true
    val content = (if (ar) (sec.contentAr ?: sec.contentEn) else (sec.contentEn ?: sec.contentAr)) ?: return false
    fun norm(s: String?) = s.orEmpty().lowercase().replace(Regex("[^a-z0-9\u0600-\u06FF]+"), " ").trim()
    // Word-level compare, tolerant of an English plural s ("Tablets" vs "Tablet").
    fun stem(s: String?) = norm(s).split(' ').filter { it.isNotBlank() }
        .joinToString(" ") { if (it.length > 3 && it.endsWith("s") && it[0] in 'a'..'z') it.dropLast(1) else it }
    val cardRows = ingredientRows(p, ar)
    val headerFacts = stem(listOfNotNull(
        f.form, f.route, f.manufacturer, f.origin, p.tradeNameEn, p.tradeNameAr,
        f.priceNum, priceDisplay(f.priceNum), packLineText(p, ar),
        cardRows.joinToString(" ") { it.first }, cardRows.mapNotNull { it.second }.joinToString(" ")
    ).joinToString(" "))
    if (headerFacts.isBlank()) return true
    val lines = content.lines().filterNot { isSubPartMarker(it) }.map { cleanLeafletLine(it) }.filter { it.isNotBlank() && !isPlaceholderLine(it) }
    if (lines.isEmpty()) return false
    return !lines.all { line ->
        val parts = line.split('/', ',').map { stem(it) }.filter { it.isNotBlank() }
        parts.isNotEmpty() && parts.all { it in headerFacts }
    }
}

/**
 * The mark and the colour a leaflet row carries. No two sections share a colour (Moa's mockup).
 * A supporting row is drawn lighter than the thirteen: smaller, and in a muted hue, so the reader
 * can tell the rows he named from the four that only fill out the sheet.
 */
private data class LeafletTone(val icon: ImageVector, val color: Color, val quiet: Boolean = false)

/**
 * The thirteen leaflet marks, from Moa's own list of 10 Dec 2026: one Lucide icon and one colour per
 * section. The hex is his; the dark value is the same hue lifted so it reads on the near-black canvas.
 * The Lucide name is kept beside each icon. Sections the list does not name keep the neutral mark in the
 * app's accent, so an unknown row still looks finished instead of borrowing a colour that means something.
 */
private fun leafletTone(key: String, dd: DdTokens): LeafletTone {
    fun tone(icon: ImageVector, light: Long, dark: Long, quiet: Boolean = false) =
        LeafletTone(icon, if (dd.isDark) Color(dark) else Color(light), quiet)
    return when (key) {
        // flask-conical
        "composition", "active_ingredients" -> tone(YpIcons.FlaskConical, 0xFF4F46E5, 0xFF8B85F0)
        // stethoscope
        "indications" -> tone(YpIcons.Stethoscope, 0xFF1F9A66, 0xFF45C08D)
        // pill
        "dosage" -> tone(YpIcons.PillDose, 0xFF2563EB, 0xFF6BA6F8)
        // ban
        "contraindications" -> tone(YpIcons.Ban, 0xFFDC2626, 0xFFF0736F)
        // triangle-alert
        "warnings" -> tone(YpIcons.TriangleAlert, 0xFFF59E0B, 0xFFF7B84E)
        // heart-pulse
        "adverse_effects" -> tone(YpIcons.HeartPulse, 0xFFEA580C, 0xFFF58B4E)
        // git-compare
        "interactions" -> tone(YpIcons.GitCompare, 0xFF0D9488, 0xFF45C7BC)
        // baby
        "pregnancy_lactation" -> tone(YpIcons.Baby, 0xFFDB2777, 0xFFEE6FA6)
        // siren
        "overdose" -> tone(YpIcons.Siren, 0xFF9F1239, 0xFFD8506F)
        // thermometer-snowflake
        "storage" -> tone(YpIcons.ThermometerSnowflake, 0xFF65A30D, 0xFFA3CE4B)
        // car
        "driving" -> tone(YpIcons.Car, 0xFF475569, 0xFF93A2B5)
        // microscope
        "pharmacology" -> tone(YpIcons.Microscope, 0xFFC026D3, 0xFFDC74E6)
        // layers
        "atc" -> tone(YpIcons.Layers, 0xFFA16207, 0xFFCFA03A)
        // The four rows his list does not name: own glyph, muted hue, drawn a step lighter.
        // factory
        "form_mfg" -> tone(YpIcons.Factory, 0xFF8A6E5A, 0xFFB79A83, quiet = true)
        // package
        "std_form" -> tone(YpIcons.Package, 0xFF7C8464, 0xFFA9B18F, quiet = true)
        // route
        "route" -> tone(YpIcons.Route, 0xFF7A6E93, 0xFFA79DBF, quiet = true)
        // tag
        "packs_price" -> tone(YpIcons.PriceTag, 0xFF6F6B66, 0xFFA5A09A, quiet = true)
        else -> LeafletTone(YpIcons.Info, dd.brand)
    }
}

/** The bold line the mockup opens each known section with. Null for sections the mockup does not have. */
private fun leafletHead(key: String, ar: Boolean): String? = when (key) {
    "composition" -> if (ar) "التركيب الدوائي للجرعة المختارة:" else "Active composition for selected strength:"
    "storage" -> if (ar) "شروط التخزين:" else "Storage conditions:"
    "warnings", "contraindications", "dosage", "driving" -> if (ar) "إرشادات هامة:" else "Key guidance:"
    else -> null
}

@Composable
private fun LeafletAccordion(
    sec: DetailSectionItem,
    ar: Boolean,
    p: PackageDetail,
    dd: DdTokens,
    defaultOpen: Boolean = false,
) {
    val content = if (ar) (sec.contentAr ?: sec.contentEn) else (sec.contentEn ?: sec.contentAr)
    if (content.isNullOrBlank()) return
    // Main's rule of 2026-12-09: foreign text may appear on the Arabic screen only when it says it is
    // foreign. Three leaflet sections (pharmacology, pregnancy/lactation, overdose) carry no Arabic in
    // the leaflet project at all, so in Arabic the body falls back to the English text; the row now
    // carries the "EN" chip instead of looking like unannounced English.
    val fellBackToEnglish = ar && sec.contentAr.isNullOrBlank() && !sec.contentEn.isNullOrBlank()
    // Collapsed on every open: the row is not remembered from a previous visit, so the leaflet always
    // starts closed and the reader taps the section they want.
    var open by remember(sec.key) { mutableStateOf(defaultOpen) }
    // Mockup: every leaflet row carries its own coloured icon, and no two sections share a colour.
    val tone = leafletTone(sec.key, dd)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Bare glyph on the page ground: no tile, no tint behind it.
            YpIcon(tone.icon, null, tone.color, size = if (tone.quiet) 14.dp else 16.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                if (ar) sec.labelAr else sec.labelEn,
                style = ddSt(14f, FontWeight.Bold, dd.textPrimary),
                modifier = Modifier.weight(1f),
                softWrap = true,
            )
            Spacer(Modifier.width(12.dp))
            // No "EN" chip on a leaflet header (owner, 16 Dec 2026: it must go). The body still
            // falls back to the English text when the leaflet has no Arabic for that section; the
            // header simply no longer carries a marker.
            YpIcon(YpIcons.ChevronDown, null, dd.textSecondary, size = 16.dp, modifier = Modifier.rotate(if (open) 180f else 0f))
        }
        androidx.compose.animation.AnimatedVisibility(visible = open) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                // A row is a line or a bullet, whichever the record actually used: the leaflet text
                // is line-wrapped and sometimes arrives as one line with its bullets still in it.
                // The record's own breaks, plus a break wherever its numbering starts a new item, so
                // "1. a - 2. b - 3. c" arrives as three rows instead of one wrapped paragraph.
                val lines = leafletSourceLines(content)
                    .filter { it.isNotBlank() && !isSubPartMarker(it) && !isPlaceholderLine(cleanLeafletLine(it)) }
                val cleaned = lines.map { cleanLeafletLine(it) }
                // Mockup: every open section starts with one bold head line. The three known sections
                // carry the mockup's own label; any other section keeps the record's own heading when
                // it has one, so the screen never invents a heading for a section it does not know.
                val fixedHead = leafletHead(sec.key, ar)
                val recordHead = if (fixedHead == null && cleaned.size > 1 && looksLikeHeading(cleaned.first(), null)) cleaned.first() else null
                val body = if (recordHead != null) cleaned.drop(1) else cleaned
                val bodyRaw = if (recordHead != null) lines.drop(1) else lines
                fixedHead?.let { head ->
                    Text(head, style = ddSt(14f, FontWeight.Bold, dd.textPrimary, 19f), softWrap = true)
                    Spacer(Modifier.height(8.dp))
                }
                recordHead?.let { head ->
                    Text(head, style = ddSt(14f, FontWeight.Bold, dd.textPrimary, 19f), softWrap = true)
                    Spacer(Modifier.height(8.dp))
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sec.key == "composition") {
                        // Composition reads as the mockup does: one bullet per ingredient, name then strength.
                        val rows = ingredientRows(p, ar)
                            // The strength and its full stop are one left-to-right isolate. Without it the
                            // stop is a neutral at the end of an Arabic paragraph, so it lands away from the
                            // digits and the bullet reads "1000 mg ." instead of "1000 mg.".
                            .map { (name, strength) ->
                                if (strength.isNullOrBlank()) "$name." else if (com.younes.ypharma.hasArabicLetters(strength)) "$name — \u2067$strength\u2069." else "$name — \u2066$strength\u2069."
                            }
                            .ifEmpty { body }
                        rows.forEach { line -> DdBulletRow(line, dd, dot = tone.color, color = dd.textSecondary) }
                    } else {
                        // A numbered item keeps the record's own number and gets no bullet beside it;
                        // text the record did not number keeps the bullet.
                        bodyRaw.forEach { raw ->
                            val marker = leafletMarker(raw)
                            val heading = leafletHeading(raw)
                            val text = cleanLeafletLine(raw)
                            if (heading != null) {
                                // "[H]" in the record marks the line as a header: the marker is markup
                                // and never printed, and the line takes the section's bold head style.
                                Text(heading, style = ddSt(14f, FontWeight.Bold, dd.textPrimary, 19f), softWrap = true)
                            } else if (text.isNotBlank()) {
                                if (marker != null) DdNumberedRow(marker, text, dd, color = dd.textSecondary)
                                else DdBulletRow(text, dd, dot = tone.color, color = dd.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Leaflet text arrives with its own "1-", "2." or bullet prefixes; the app draws its own numbered badge, so strip them. */
/** Numbered section markers inside a leaflet: "Week 1", "Step 2", "الأسبوع 1", "الخطوة 3". */
private val LEAFLET_SECTION_MARKER = Regex(
    "^\\s*(?:ال)?(?:أسبوع|اسبوع|شهر|يوم|خطوة|مرحلة|جرعة|week|step|day|month|phase|stage|dose)\\s*[0-9\\u0660-\\u0669]{1,2}\\s*$",
    RegexOption.IGNORE_CASE
)

/** Lines that name what follows them: "How to take X.", "كيفية تناول X.", "Dosage", "Administration". */
private val LEAFLET_HOW_HEADING = Regex(
    "^\\s*(?:كيفية|طريقة|how to|method of|directions)\\b",
    RegexOption.IGNORE_CASE
)

private val LEAFLET_TITLE_OPENER = Regex(
    "^\\s*(?:كيفية|طريقة|الاستعمال|الاستخدام|الجرعة|التحذيرات|ملاحظات|how to|method of|directions|administration|dosage|usage)\\b",
    RegexOption.IGNORE_CASE
)

private val LEAFLET_LEADING_NUM = Regex("^[0-9\u0660-\u0669]{1,2}[.)]?\\s+")

/** A number that stands on its own, not the digit inside a name like "V2-Receptor". */
private val LEAFLET_STANDALONE_NUM = Regex(
    "(?<![A-Za-z\\u0600-\\u06FF])[0-9\\u0660-\\u0669]+(?:[.,][0-9\\u0660-\\u0669]+)?(?![A-Za-z\\u0600-\\u06FF])"
)

/** Units and measures: a line that starts with one is a dosing-table cell, never a title. */
private val LEAFLET_UNIT_FIRST = Regex(
    "^(?:kg|kgs|ml|mgs?|g|gm|gms|mcg|\u00b5g|iu|units?|tabs?|tablets?|caps?|capsules?|drops?|puffs?|sprays?|sachets?|vials?|ampoules?|suppositories|times?|hours?|days?|weeks?|months?|years?|%|\u0643\u062c\u0645|\u0643\u062c|\u0645\u0644|\u0645\u062c\u0645|\u062c\u0645|\u0645\u064a\u0643\u0631\u0648\u062c\u0631\u0627\u0645|\u0648\u062d\u062f\u0629|\u0648\u062d\u062f\u0627\u062a|\u0623\u0642\u0631\u0627\u0635|\u0642\u0631\u0635|\u0643\u0628\u0633\u0648\u0644\u0627\u062a|\u0643\u0628\u0633\u0648\u0644\u0629|\u0646\u0642\u0627\u0637|\u0642\u0637\u0631\u0627\u062a|\u0628\u062e\u0627\u062a|\u0623\u0643\u064a\u0627\u0633|\u0643\u064a\u0633|\u0623\u0645\u0628\u0648\u0644\u0627\u062a|\u0641\u064a\u0627\u0644|\u0644\u0628\u0648\u0633|\u0645\u0631\u0627\u062a|\u0645\u0631\u0629|\u0633\u0627\u0639\u0627\u062a|\u0633\u0627\u0639\u0629|\u0623\u064a\u0627\u0645|\u064a\u0648\u0645|\u0623\u0633\u0627\u0628\u064a\u0639|\u0623\u0633\u0628\u0648\u0639|\u0623\u0634\u0647\u0631|\u0634\u0647\u0631|\u0633\u0646\u0648\u0627\u062a|\u0633\u0646\u0629)(?![A-Za-z\\u0600-\\u06FF])",
    RegexOption.IGNORE_CASE
)

/**
 * A numbered heading written into the source: "1 Pregnancy", "3 V2-Receptor Agonist", "2 الإرضاع".
 * Not a dosing-table cell: "10 kg", "5 ml", "10 كجم", "9 (83)", "7 to 10", "10 – 50 ml/min" all start
 * with a number and are not titles, so the number must be followed by a letter, not a unit or a measure,
 * with no standalone number and no parenthesis after it. (153 products, 49,086 lines: 174 -> 16.)
 */
private fun leafletNumberedTitle(s: String): Boolean {
    val m = LEAFLET_LEADING_NUM.find(s) ?: return false
    if (m.range.first != 0) return false
    val rest = s.substring(m.range.last + 1).trim()
    if (rest.isEmpty() || !rest[0].isLetter()) return false
    if (LEAFLET_UNIT_FIRST.containsMatchIn(rest)) return false
    if (LEAFLET_STANDALONE_NUM.containsMatchIn(rest)) return false
    if (rest.contains('(') || rest.contains(')')) return false
    return true
}

/** Standard leaflet section words that carry no punctuation and would otherwise read as a list item. */
private val LEAFLET_SECTION_WORDS = setOf(
    "risk summary", "animal data", "carcinogenesis", "mutagenesis", "impairment of fertility",
    "pregnancy", "lactation", "fertility", "breast-feeding", "breastfeeding",
    "angiotensin receptor blockers", "potassium sparing diuretics",
    "strong cyp3a blockers", "moderate cyp3a blockers", "strong cyp3a inducers", "do never use",
    "ملخص المخاطر", "البيانات", "بيانات الحيوان", "السرطنة", "الطفرات", "الحمل",
    "الرضاعة الطبيعية", "ضعف الخصوبة", "الخصوبة"
)

private fun leafletIsSectionWord(s: String): Boolean {
    val t = s.replace(Regex("^[0-9\\u0660-\\u0669]{1,2}\\s+"), "").trim().lowercase()
    return t in LEAFLET_SECTION_WORDS
}

private fun leafletAllCaps(s: String): Boolean {
    val letters = s.filter { it.isLetter() }
    if (letters.length < 4) return false
    if (s.any { it.isDigit() }) return false
    return letters.count { it.isUpperCase() } >= 0.8 * letters.length
}

/**
 * A line inside a leaflet body that is a heading, not an item: it renders bold and with no bullet dot,
 * while every ordinary bullet keeps its dot and its inset. Text is never rewritten - the line keeps its
 * words and its trailing colon. (Moa, msg 63547547 and 63549855.)
 *
 * Validated against 153 products (119 medicines, 34 cosmetics), 2038 leaflet sections, 49,086 body lines,
 * Arabic and English: 5,424 lines become headings - 5,211 by the colon alone, 120 by a standard section
 * word, 42 by a title opener, 28 short category titles, 16 numbered titles, 7 ALL-CAPS titles. About 6 of
 * the 5,424 are judged wrong (0.1%), all of them table labels rather than prose. The rule still misses
 * roughly 730 genuine headings that carry no colon and no section word - indication names, drug names as
 * interaction headings, organ-class labels - because in plain text those have the shape of list items.
 * The rule, in order:
 *  1. it ends with a colon - a lead-in to the list under it;
 *  2. it is a numbered section marker on its own - "Week 1", "الأسبوع 2";
 *  3. it is an ALL-CAPS title, up to 60 characters;
 *  4. it is a standard leaflet section word on its own - "Risk Summary", "ملخص المخاطر";
 *  5. it opens with a title word and stays short - "How to take Yasmin.", "كيفية بدء Yasmin.";
 *  6. it is a numbered title written into the source - "1 Pregnancy", "3 V2-Receptor Agonist";
 *  7. it is a short category title joined by & / "and" "و" - "Warnings & Precautions".
 * A line with a colon and more text after it, or one that ends a sentence or trails off with a comma, is
 * prose and stays a bullet. The previous 48-character cap ran before the colon test, which is why the
 * 57-character Arabic lead-in was still bulleted on 1.0.142.
 */
internal fun looksLikeHeading(t: String, prev: String? = null): Boolean {
    val s = t.trim().trimEnd('*').trim()
    if (s.isEmpty()) return false
    // A whole paragraph cannot be a heading: merged leaflet lines arrive from the database ending
    // in ":" (Moa's 500-drug sweep, 6 Dec 2026). The rules below already use 60 as the ceiling.
    if (s.endsWith(":") || s.endsWith("：") || s.endsWith("\u061B")) {
        if (s.length <= 60) return true
        // Length alone must not disqualify a heading: a genuine long sub-heading ends in the colon
        // with no sentence terminator and no second colon before it, while a merged paragraph that
        // runs into its list lead-in carries one or the other (Moa's 500-drug sweep, 6 Dec 2026).
        val body = s.dropLast(1)
        val secondColon = body.any { it == ':' || it == '：' || it == '\u061B' }
        val terminator = body.contains(". ") || body.contains("!") ||
            body.contains("\u061F") || body.contains("\u061B ")
        if (!secondColon && !terminator) return true
    }
    if (LEAFLET_SECTION_MARKER.matches(s)) return true
    if (s.length <= 60 && leafletAllCaps(s)) return true
    // A standard section word on its own line: "Risk Summary", "ملخص المخاطر". A full stop keeps it prose,
    // which is what separates a heading from the same word used as a contraindication item ("Pregnancy.").
    if (s.length <= 48 && leafletIsSectionWord(s) &&
        !(s.endsWith(".") || s.endsWith("!") || s.endsWith("?") || s.endsWith("\u061F"))) return true
    if (s.length > 48) return false
    val words = s.split(Regex("\\s+")).count { it.isNotBlank() }
    val prose = s.dropLast(1).any { it == ':' || it == '\u061B' } || s.endsWith(",") || s.endsWith("\u060C")
    val endsSentence = s.endsWith(".") || s.endsWith("!") || s.endsWith("?") || s.endsWith("\u061F")
    // "How to take Priligy." is a title even with its full stop; "الاستخدام المتزامن للفيبرات." is a
    // wrap fragment, so every other opener line has to be free of sentence punctuation to count.
    if (words <= 6 && LEAFLET_TITLE_OPENER.containsMatchIn(s) &&
        (!endsSentence || LEAFLET_HOW_HEADING.containsMatchIn(s))) return true
    if (endsSentence) return false
    if (words <= 6 && leafletNumberedTitle(s)) return true
    val prevOk = prev == null || prev.trim().let {
        it.endsWith(".") || it.endsWith(":") || it.endsWith("!") || it.endsWith("?") || leafletAllCaps(it)
    }
    val category = s.contains("&") || s.contains("/") || s.contains(" and ") || s.contains(" أو ") || s.contains(" و ")
    if (!category || words > 6 || s.first().isLowerCase()) return false
    if (s.any { it.isDigit() } || s.contains('(') || LEAFLET_UNIT_FIRST.containsMatchIn(s)) return false
    return prevOk
}

internal fun cleanLeafletLine(raw: String): String {
    var t = stripLeafletTags(raw).trim()
    t = t.replace(Regex("^[•\\u2022\\-–]+\\s*"), "")
    t = t.replace(Regex("^[0-9\\u0660-\\u0669]{1,3}\\s*[-.)\\u060C](?![0-9\\u0660-\\u0669])\\s*"), "")
    // A leaflet sub-part marker in front of its own text ("b. If any of…") is a divider, not content:
    // drop the letter, keep the sentence. Only a-h and only when a sentence follows, so "E. coli" and
    // "B. subtilis" keep their letter.
    t = t.replace(Regex("^[a-hA-H][.)]\\s+(?=[A-Z\\u0600-\\u06FF])"), "")
    return t.trim()
}

/** True for a line that is nothing but a sub-part marker ("a.", "B)"): the row it used to become is
 *  the letter on its own, which is the divider of the text under it, not a statement of its own. */
internal fun isSubPartMarker(raw: String): Boolean =
    raw.trim().trimStart('•', '\u2022', '-', '–', ' ').trim().matches(Regex("^[A-Za-z][.)]$"))

internal fun isPlaceholderLine(t: String): Boolean {
    val n = t.trim().trim('/', '.', '-', ' ')
    return n.matches(Regex("(?i)^(غير مذكور( في النشرة)?(\\s*/\\s*not stated)?|not stated|not mentioned)$"))
}

/**
 * A leading square-bracket tag the record uses as markup ("[H]" for a header line, and any other
 * one-to-three character tag of the same shape). Bracketed abbreviations inside the text, such as
 * (RA) or (OA), are real content: round brackets, never at the start of a line, so they are left be.
 */
private val LeafletTag = Regex("^\\s*\\[([^\\]\\n]{1,20})\\]\\s*[:.]?\\s*")

/** The header text this line carries once its markup tag is removed, or null when the line is not a header. */
internal fun leafletHeading(raw: String): String? {
    val m = LeafletTag.find(raw) ?: return null
    if (!m.groupValues[1].equals("H", ignoreCase = true)) return null
    return raw.substring(m.range.last + 1).trim().ifBlank { null }
}

/** The line with any leading markup tag removed; the text itself is untouched. */
internal fun stripLeafletTags(raw: String): String = raw.replace(LeafletTag, "")

/** One leaflet row as drawn: the marker the record gives it ("1." / "\u0661-"), or null when it gives none. */
internal data class LeafletItem(val marker: String?, val text: String)

/** A number and the delimiter the record puts after it, in either digit set. */
private val LeafletMarker = Regex("([0-9\u0660-\u0669]{1,3})\\s*([-.)\u060C])")

/** The record's own line breaks, plus a break wherever its numbering starts a new item. */
internal fun leafletSourceLines(content: String): List<String> =
    content.replace("\r", "").split('\n').flatMap { it.split('\u2022') }
        .flatMap { splitAtNumbering(it) }
        .map { it.trim() }
        .filter { it.isNotEmpty() }

/**
 * Splits one run of text at the record's own numbering. Only a number that continues the run it is in
 * starts a new item, so "2. 3 times a day" stays inside its sentence instead of becoming an item.
 */
private fun splitAtNumbering(piece: String): List<String> {
    val cuts = mutableListOf<Int>()
    var prev: Int? = null
    for (m in LeafletMarker.findAll(piece)) {
        // A new item only starts where the record ended the one before it: a separator dash, the end
        // of a sentence, or the start of the text. "take 2. 3 times a day" is one item, not two.
        val before = piece.substring(0, m.range.first).trimEnd()
        val boundary = before.isEmpty() || before.last().let {
            it == '-' || it == '\u2013' || it == '\u2014' || it == '.' || it == '!' || it == '?' || it == '\u06D4'
        }
        if (!boundary) continue
        val v = m.groupValues[1].map { if (it in '\u0660'..'\u0669') ('0' + (it - '\u0660')) else it }
            .joinToString("").toIntOrNull() ?: continue
        if (prev == null) { prev = v; continue }
        if (v == prev + 1) { cuts += m.range.first; prev = v }
    }
    if (cuts.isEmpty()) return listOf(piece)
    val out = mutableListOf<String>()
    var start = 0
    for (c in cuts) { out += piece.substring(start, c); start = c }
    out += piece.substring(start)
    return out.map { it.trim().trimEnd('-', '\u2013', '\u2014', ' ', ',').trim() }
}

/**
 * The marker the record itself puts in front of this line, exactly as it writes it, or null. A number
 * inside a measurement ("2.5 mg") is not a marker: the delimiter has to end the token.
 */
internal fun leafletMarker(raw: String): String? {
    val t = raw.trim().trimStart('\u2022', '-', '\u2013', '\u2014', ' ').trim()
    val m = LeafletMarker.find(t) ?: return null
    if (m.range.first != 0) return null
    val rest = t.substring(m.range.last + 1)
    if (rest.isEmpty() || !rest.first().isWhitespace()) return null
    if (rest.trimStart().firstOrNull()?.isDigit() == true) return null
    return m.groupValues[1] + m.groupValues[2]
}

/** The number the source data itself gives this line ("1-", "2."), as Western digits, or null when the line is not numbered in the data. */
internal fun leafletNumber(raw: String): String? {
    val t = raw.trim().replace(Regex("^[•\\u2022\\-–]+\\s*"), "")
    val m = Regex("^([0-9\\u0660-\\u0669]{1,3})\\s*[-.)\\u060C](?![0-9\\u0660-\\u0669])\\s*\\S").find(t) ?: return null
    return m.groupValues[1].map { if (it in '\u0660'..'\u0669') ('0' + (it - '\u0660')) else it }.joinToString("")
}


@Composable
private fun SheetFrame(title: String, ar: Boolean, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).clip(RoundedCornerShape(28.dp)).background(DC.Card)
                .padding(start = YpSpace.ScreenPadding, end = YpSpace.ScreenPadding, top = 12.dp, bottom = 20.dp)) {
                // The mockup's grabber: the sheet reads as a sheet, not a dialog.
                Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFF3A3A3A) else Color(0xFFD5DBE6))
                    .align(Alignment.CenterHorizontally))
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = st(20f, FontWeight.ExtraBold, DC.Ink), modifier = Modifier.weight(1f))
                    Text(if (ar) "إغلاق" else "Close", style = st(15f, FontWeight.Bold, DC.MintDark),
                        modifier = Modifier.clickable(onClick = onClose).heightIn(min = 44.dp).padding(horizontal = 6.dp, vertical = 12.dp))
                }
                Column(Modifier.padding(top = 4.dp).verticalScroll(rememberScrollState()), content = content)
            }
        }
    }
}

private fun egp(v: Double?, ar: Boolean): String = if (v == null) "—" else ArNum.digits(if (v % 1.0 == 0.0) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v), ar) + (if (ar) " ج.م" else " EGP")

/**
 * Moa, 2026-12-11: بديل is a different active ingredient with the same effect, and this catalog has no
 * data path for it. What this screen lists is مشابه: the same active ingredient, either at the same
 * strength or at another one. So the count names which of the two it is instead of saying "بدائل".
 */
private fun similarCount(n: Int, sameStrength: Boolean, ar: Boolean): String =
    if (ar) {
        val tail = if (sameStrength) "بنفس التركيز" else "بتركيز مختلف"
        when (n) {
            1 -> "مشابه واحد $tail"
            2 -> "مشابهان $tail"
            else -> "$n من البدائل $tail"
        }
    } else {
        val tail = if (sameStrength) "same strength" else "different strength"
        if (n == 1) "1 similar medicine, $tail" else "$n similar medicines, $tail"
    }

@Composable
private fun AlternativesSheet(items: List<CloudCatalogRepository.AltRow>, ar: Boolean, onClose: () -> Unit, onOpen: (Long, String, String?) -> Unit, category: String, unlisted: Boolean = false,
                              same: List<CloudCatalogRepository.AltRow> = emptyList(), failed: Boolean = false) {
    SheetFrame(if (ar) "البدائل" else "Alternatives", ar, onClose) {
        Text(if (unlisted) (if (ar) "الكتالوج لا يحتفظ ببيانات مشابهات لهذا القسم بعد" else "The catalog does not hold same-ingredient data for this category yet")
            else (if (ar) "نفس المادة الفعالة ونفس التركيز، نفس الشكل أولاً ثم الأرخص" else "Same active ingredient and strength, same form first, then cheapest"),
            style = st(12f, FontWeight.Normal, DC.Muted))
        if (items.isEmpty() && same.isEmpty() && failed) {
            // The request never answered. Saying "no other products" here would be a clinical claim
            // about the catalogue that nothing established.
            Text(if (ar) "مقدرناش نتحقق من البدائل دلوقتي. ده مش \"مفيش بدائل\"، ده رد مجاش."
                 else "Couldn't check alternatives just now. That is not \"no alternatives\": the reply never arrived.",
                style = st(12f, FontWeight.Normal, DC.Muted))
        } else if (items.isEmpty() && same.isEmpty()) {
            Text(if (unlisted) (if (ar) "لم نبحث عن مشابهات لهذا القسم بعد، فلا نعرض نتيجة فارغة كأنها جواب." else "Alternatives have not been looked up for this category yet, so this is not an answer of \"none\".")
                else (if (ar) "لا توجد منتجات أخرى بنفس المادة الفعالة والتركيز." else "No other products with the same active ingredient and strength."),
                style = st(14f, FontWeight.SemiBold, DC.Ink), modifier = Modifier.padding(vertical = 24.dp))
        }
        if (items.isEmpty() && same.isNotEmpty()) {
            // No exact strength match, but the ingredient is in the catalog. Show the products and their
            // own strength: what to substitute is the pharmacist's call, not a label this screen invents.
            Text(if (ar) "نفس المادة الفعالة بتركيز مختلف" else "Same active ingredient, different strength",
                style = st(12f, FontWeight.Bold, DC.GoldText), modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            same.forEach { a ->
                Row(Modifier.fillMaxWidth().clickable { onClose(); onOpen(a.rowNo, category, a.productId) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text((if (ar) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—", style = st(14f, FontWeight.Bold, DC.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(totalStrength(if (ar) a.strengthAr ?: a.strengthEn else a.strengthEn ?: a.strengthAr), if (ar) a.formAr ?: a.formEn else a.formEn ?: a.formAr).filter { it.isNotBlank() }.joinToString(" · "),
                            style = st(12f, FontWeight.Normal, DC.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(egp(a.price, ar), style = st(13f, FontWeight.SemiBold, DC.Ink))
                }
            }
            Text(if (ar) "نفس المادة فقط، والتكافؤ يرجع للصيدلي." else "Same ingredient only; equivalence is the pharmacist's call.",
                style = st(11f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 10.dp))
        }
        var shownOther = false
        items.forEach { a ->
            if (!a.sameForm && !shownOther) {
                shownOther = true
                Text(if (ar) "أشكال أخرى" else "Other forms", style = st(12f, FontWeight.Bold, DC.GoldText), modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            }
            Row(Modifier.fillMaxWidth().clickable { onClose(); onOpen(a.rowNo, category, a.productId) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((if (ar) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—", style = st(14f, FontWeight.Bold, DC.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text((if (ar) a.formAr ?: a.formEn else a.formEn ?: a.formAr) ?: "", style = st(12f, FontWeight.Normal, DC.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(egp(a.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                    val (t, c) = when (a.availability) {
                        "available" -> (if (ar) "متوفر" else "Available") to DC.Green
                        null -> (if (ar) "التوفر غير معروف" else "Availability unknown") to DC.Muted
                        else -> (if (ar) "غير متوفر" else "Not available") to (if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFB91C1C))
                    }
                    Text(t, style = st(11f, FontWeight.Bold, c))
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(DC.Border))
        }
    }
}

/**
 * The loading shape Moa approved in the prices mockup: a placeholder row where the shop's row will land,
 * two grey bars and the price slot, so the sheet keeps its height instead of jumping when the data arrives.
 */
@Composable
private fun PriceSkeletonRow() {
    val dk = com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark
    val f1 = if (dk) Color(0xFF262626) else Color(0xFFE4E8F0)
    val f2 = if (dk) Color(0xFF1C1C1C) else Color(0xFFEEF1F6)
    Row(Modifier.fillMaxWidth().border(1.dp, f1, RoundedCornerShape(14.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(0.60f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(f1))
            Box(Modifier.fillMaxWidth(0.38f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(f2))
        }
        Spacer(Modifier.width(24.dp))
        Box(Modifier.width(72.dp).height(16.dp).clip(RoundedCornerShape(8.dp)).background(f1))
    }
}

/** One source still on its way: the 13px line that says what is being fetched, then its placeholder row. */
@Composable
private fun PriceLoadingBlock(line: String) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(line, style = st(13f, FontWeight.Normal, DC.Muted))
        PriceSkeletonRow()
    }
}

/**
 * The one loading marker for every price fetch: a small spinner plus the line that says what is being
 * fetched. A price that is still on its way must never look like a price that was not found.
 */
@Composable
private fun PriceSpinner(text: String, color: Color = DC.MintDark, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CircularProgressIndicator(Modifier.size(14.dp), color = color, strokeWidth = 2.dp)
        Text(text, style = st(12f, FontWeight.Normal, DC.Muted))
    }
}

@Composable
private fun PriceSheet(price: String?, fromScript: Boolean, avail: String, rows: List<CloudCatalogRepository.PharmacyPrice>,
                       live: CloudCatalogRepository.LivePrices?, loading: Boolean, failed: Boolean, onRefresh: () -> Unit,
                       ar: Boolean, bio: Boolean = false, onClose: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var showAll by remember { mutableStateOf(false) }
    // Values from Moa's prices mockup (Main.dc.html): the mint panel, the price green, the bar and the button.
    val dk = com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark
    val specPrice = if (dk) Color(0xFF5FD6A0) else Color(0xFF0F6A44)
    val specBtn = if (dk) DC.MintDark else Color(0xFF14764D)
    val specPanel = if (dk) Color(0xFF10281E) else Color(0xFFE8F5EE)
    val specTrack = if (dk) Color(0xFF262626) else Color(0xFFDDE2EC)
    val specBar = Color(0xFF1F9A66)
    val specMuted = if (dk) DC.Muted else Color(0xFF53607A)
    val specBorder = if (dk) DC.Border else Color(0xFFE4E8F0)
    fun dateText(d: String): String {
        val m = Regex("^(\\d{1,2})-(\\d{1,2})$").find(d.trim()) ?: return d
        val months = if (ar) listOf("يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر")
                     else listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
        val mi = m.groupValues[2].toInt() - 1
        return if (mi in 0..11) m.groupValues[1].toInt().toString() + " " + months[mi] else d
    }
    fun ageText(iso: String?): String {
        if (iso == null) return ""
        return try {
            val t = java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli(); val mins = ((System.currentTimeMillis() - t) / 60000).coerceAtLeast(0)
            when {
                mins < 2 -> if (ar) "الآن" else "just now"
                mins < 60 -> if (ar) "قبل $mins دقيقة" else "$mins min ago"
                mins < 1440 -> { val h = mins / 60; if (ar) (if (h == 1L) "قبل ساعة" else if (h == 2L) "قبل ساعتين" else "قبل $h ساعات") else "$h h ago" }
                else -> { val d = mins / 1440; if (ar) "قبل $d يوم" else "$d d ago" }
            }
        } catch (_: Exception) { "" }
    }
    fun packOf(name: String): String? {
        val m = Regex("(\\d+(?:\\.\\d+)?)\\s*(sachets?|sachs?|tablets?|tabs?|capsules?|caps?|vials?|ampoules?|amps?|strips?|syringes?|suppositor(?:y|ies)|supp|ml|gm|g)\\b", RegexOption.IGNORE_CASE).findAll(name).lastOrNull() ?: return null
        val n = m.groupValues[1]; val u = m.groupValues[2].lowercase()
        val unit = when {
            u.startsWith("sach") -> if (ar) "كيس" else "sachets"
            u.startsWith("tab") -> if (ar) "قرص" else "tablets"
            u.startsWith("cap") -> if (ar) "كبسولة" else "capsules"
            u.startsWith("vial") -> if (ar) "فيال" else "vials"
            u.startsWith("amp") -> if (ar) "أمبول" else "ampoules"
            u.startsWith("strip") -> if (ar) "شريط" else "strips"
            u.startsWith("syr") -> if (ar) "محقنة" else "syringes"
            u.startsWith("supp") -> if (ar) "لبوس" else "suppositories"
            u == "ml" -> if (ar) "مل" else "ml"
            else -> if (ar) "جم" else "g"
        }
        return (if (ar) "العبوة: " else "Pack: ") + n + " " + unit
    }
    fun dataSt(txt: String, base: TextStyle): TextStyle = if (txt.any { it in '\u0600'..'\u06FF' }) base.copy(fontFamily = YpFont.Cairo) else base
    /** A shop row is a dated snapshot: the price carries the day it was read, so nobody reads it as today's. */
    fun readDate(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return try {
            val d = java.time.OffsetDateTime.parse(iso)
            val months = if (ar) listOf("يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر")
                         else listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
            val mi = d.monthValue - 1
            if (mi !in 0..11) iso.take(10) else "" + d.dayOfMonth + " " + months[mi] + " " + d.year
        } catch (_: Exception) { iso.take(10) }
    }
    fun shopName(src: String): String = when {
        src.equals("lotus", true) -> if (ar) "لوتس" else "Lotus Pharmacy"
        src.equals("Azzam", true) -> if (ar) "عزام" else "Azzam"
        src.equals("Dawax", true) -> if (ar) "دواكس" else "Dawax"
        src.equals("Gardenia", true) -> if (ar) "جاردينيا" else "Gardenia"
        src.equals("El Dawa El Masry", true) -> if (ar) "الدواء المصري" else "El Dawa El Masry"
        src.startsWith("Dr. Magdy", true) -> if (ar) "د. مجدي الحداد" else "Dr. Magdy El-Haddad"
        else -> src.replaceFirstChar { it.uppercase() }
    }
    fun dateKey(d: String): Int {
        val m = Regex("^(\\d{1,2})-(\\d{1,2})$").find(d.trim()) ?: return 0
        val cal = java.util.Calendar.getInstance(); val today = (cal.get(java.util.Calendar.MONTH) + 1) * 100 + cal.get(java.util.Calendar.DAY_OF_MONTH)
        val k = m.groupValues[2].toInt() * 100 + m.groupValues[1].toInt()
        return if (k > today) k - 10000 else k
    }
    SheetFrame(if (ar) "الأسعار في الصيدليات" else "Prices", ar, onClose) {
        if (price != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(specPanel).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (ar) "السعر المسعّر" else "Set price", style = st(14f, FontWeight.SemiBold, DC.Ink))
            Text(ArNum.digits(price, ar) + (if (ar) " ج.م" else " EGP"), style = st(22f, FontWeight.ExtraBold, specPrice))
        }
        val availLine = when {
            avail == "Unknown" || avail == "غير معروف" -> null
            // The card label comes from the daily availability row; a live read that just happened says otherwise.
            // Never print "not checked yet" over "checked: just now" on the same sheet.
            (avail == "Not checked yet" || avail == "لم يُفحص بعد") && live?.fetchedAt != null ->
                (if (ar) "التوفر: فُحص " else "Availability checked ") + ageText(live.fetchedAt)
            else -> (if (ar) "التوفر: " else "Availability: ") + avail
        }
        if (availLine != null) Text(availLine, style = st(12f, FontWeight.SemiBold, DC.Muted), modifier = Modifier.padding(top = 2.dp))
        // A fetch is running: the mockup's bar sits under the set price, so the state shows without scrolling.
        if (loading) Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(specTrack)) {
            Box(Modifier.fillMaxWidth(0.54f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(specBar))
        } else {
            Spacer(Modifier.height(12.dp)); Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
        }

        // ---- Chefaa (pharmacy): Moa's rule (Telegram 64563210) - a pharmacy with no price does not appear at all ----
        // Sanity rule against the set price (Moa, "exclude the odd results"): a pharmacy price must sit within 80%-125% of the set price;
        // a warehouse offer must sit at 60% up to just below the set price (an offer equal to or above the set price is no offer, one far below is a different pack or bad data).
        // Without a set price nothing is filtered. A sold-out row (no price) stays.
        val setP = price?.let { com.younes.ypharma.Digits.ascii(it) }?.replace(",", "")?.trim()?.toDoubleOrNull()?.takeIf { it > 0 }
        fun phOk(p: Double?): Boolean = p == null || setP == null || (p >= setP * 0.8 && p <= setP * 1.25)
        fun whOk(p: Double): Boolean = setP == null || (p >= setP * 0.6 && p < setP)
        val chefaaRows = rows.filter { it.source.equals("chefaa", true) && phOk(it.price) }
        val chl = live?.chefaa?.filter { phOk(it.price) }
        val hasChefaa = (chl != null && chl.isNotEmpty()) || chefaaRows.isNotEmpty()
        // Seif is out of the sheet (Moa, Telegram 64623273): it cannot be read live.
        val shopRows = rows.filter { !it.source.equals("chefaa", true) && !it.source.equals("seif", true) && phOk(it.price) }
        val liveShops = live?.shops.orEmpty().filter { phOk(it.price) }
        val hasPharm = hasChefaa || liveShops.isNotEmpty() || shopRows.isNotEmpty()
        val whList = live?.warehouse?.filter { whOk(it.price) }
        val hasWh = whList != null && whList.isNotEmpty()
        if (hasPharm) Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (ar) "الصيدليات" else "Pharmacies", style = st(16f, FontWeight.Bold, DC.Ink), modifier = Modifier.weight(1f))
            if (live?.fetchedAt != null) Text((if (ar) "آخر فحص: " else "Checked: ") + ageText(live.fetchedAt), style = st(11f, FontWeight.Normal, DC.Muted))
        }
        if (chl != null && chl.isNotEmpty()) {
            chl.take(4).forEach { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        val ttl = if (ar || c.titleEn.isBlank()) c.title else c.titleEn
                        Text(if (ar) "شفا" else "Chefaa", style = st(14f, FontWeight.Bold, DC.Ink))
                        Text(ttl, style = dataSt(ttl, st(12f, FontWeight.Normal, DC.Muted)), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        packOf(c.titleEn.ifBlank { c.title })?.let { pk -> Text(pk, style = st(11f, FontWeight.SemiBold, DC.Muted)) }
                        c.url?.let { u -> Text(if (ar) "فتح صفحة المنتج" else "Open product page", style = st(12f, FontWeight.SemiBold, DC.Link),
                            modifier = Modifier.clickable { try { uri.openUri(u) } catch (_: Exception) {} }.padding(top = 2.dp)) }
                    }
                    Text(egp(c.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
            }
        } else if (chefaaRows.isNotEmpty()) {
            chefaaRows.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (ar) "شفا" else "Chefaa", style = st(14f, FontWeight.Bold, DC.Ink))
                        r.checkedAt?.let { Text((if (ar) "آخر فحص: " else "Checked: ") + it.take(16).replace('T', ' '), style = st(11f, FontWeight.Normal, DC.Muted)) }
                        r.url?.let { u -> Text(if (ar) "فتح صفحة المنتج" else "Open product page", style = st(12f, FontWeight.SemiBold, DC.Link),
                            modifier = Modifier.clickable { try { uri.openUri(u) } catch (_: Exception) {} }.padding(top = 2.dp)) }
                    }
                    Text(egp(r.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
            }
        } else if (loading) {
            PriceLoadingBlock(if (ar) "جاري جلب أسعار الصيدليات…" else "Fetching pharmacy prices…")
        }

        // ---- the rest of the Pharmacies group: shops read live (price, stock, product page), then Lotus from the daily read ----
        liveShops.forEach { sh ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(shopName(sh.src), style = dataSt(shopName(sh.src), st(14f, FontWeight.Bold, DC.Ink)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (sh.inStock) Color(0xFF2BB673) else Color(0xFFB0B7C3)))
                        Text((if (sh.inStock) (if (ar) "متوفر" else "In stock") else (if (ar) "غير متوفر" else "Out of stock")),
                            style = st(11f, FontWeight.SemiBold, DC.Muted), modifier = Modifier.padding(start = 6.dp))
                    }
                    sh.url?.let { u -> Text(if (ar) "فتح صفحة المنتج" else "Open product page", style = st(12f, FontWeight.SemiBold, DC.Link),
                        modifier = Modifier.clickable { try { uri.openUri(u) } catch (_: Exception) {} }.padding(top = 2.dp)) }
                }
                Text(egp(sh.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
        }
        shopRows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(shopName(r.source), style = st(14f, FontWeight.Bold, DC.Ink))
                    val rd = readDate(r.checkedAt)
                    if (rd.isNotBlank()) Text((if (ar) "قُرئ: " else "Read: ") + rd, style = st(11f, FontWeight.Normal, DC.Muted))
                    r.url?.let { u -> Text(if (ar) "فتح صفحة المنتج" else "Open product page", style = st(12f, FontWeight.SemiBold, DC.Link),
                        modifier = Modifier.clickable { try { uri.openUri(u) } catch (_: Exception) {} }.padding(top = 2.dp)) }
                }
                if (r.price != null) Text(egp(r.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                else Text(if (ar) "غير متاح" else "Sold out", style = st(12f, FontWeight.SemiBold, DC.Muted))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
        }

        // ---- warehouse offers (DrugEye guest search) ----
        // Heading without "Drug Eye" and only when there are offers (Telegram 64563210).
        if (hasWh) Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (ar) "عروض المخازن" else "Warehouse offers", style = st(16f, FontWeight.Bold, DC.Ink), modifier = Modifier.weight(1f))
            if (live?.fetchedAt != null) Text((if (ar) "آخر تحديث: " else "Updated: ") + ageText(live.fetchedAt), style = st(11f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(start = 10.dp))
        }
        val wh = live?.warehouse?.filter { whOk(it.price) }
        val noData = !loading && !hasPharm && !hasWh
        when {
            loading && live == null -> PriceLoadingBlock(if (ar) "جاري جلب الأسعار من الصيدليات… قد يستغرق بضع ثوانٍ" else "Fetching prices from the pharmacies… a few seconds")
            failed && live == null -> Text(if (ar) "تعذر جلب الأسعار الآن. حاول بعد قليل." else "Could not fetch prices now. Try again shortly.", style = st(12f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(vertical = 10.dp))
            wh == null || wh.isEmpty() -> if (noData) {
                // Nothing came back from anywhere: say so once instead of printing an empty heading per source.
                // A category with no public source keeps its own sentence.
                val ln1 = if (bio) (if (ar) "لا يوجد مصدر عام للأسعار لهذا القسم بعد." else "No public price source for this category yet.")
                    else (if (ar) "لا توجد أسعار متاحة لهذا المنتج الآن." else "No prices found for this product right now.")
                Text(ln1, style = st(12f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 14.dp))
                if (!bio) Text(if (ar) "اضغط تحديث السعر للتحقق مرة أخرى." else "Tap Update price to check again.", style = st(12f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            }
            else -> {
                val whSorted = wh.sortedWith(compareByDescending<CloudCatalogRepository.WarehouseOffer> { dateKey(it.date) }.thenBy { it.price })
                (if (showAll) whSorted else whSorted.take(3)).forEach { o ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(o.store.ifBlank { "—" }, style = dataSt(o.store, st(16f, FontWeight.Bold, DC.Ink)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // The worker answers in Arabic ("مصر"); the English sheet says Egypt, and drops any
                            // other Arabic-only text instead of mixing scripts inside an English row.
                            val govTxt = if (ar) o.gov else when {
                                o.gov.trim() == "مصر" -> "Egypt"
                                o.gov.any { it in '\u0600'..'\u06FF' } -> ""
                                else -> o.gov
                            }
                            // Option 1, Moa's pick (Telegram 64299866): the row states the final price and nothing
                            // about a discount. The percentage came from the warehouse and did not match the
                            // price next to it, so it is gone rather than explained.
                            val sub = govTxt
                            Text(sub, style = dataSt(sub, st(13f, FontWeight.Normal, specMuted)))
                            packOf(o.name)?.let { pk -> Text(pk, style = st(13f, FontWeight.SemiBold, specMuted)) }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(egp(o.price, ar), style = st(18f, FontWeight.ExtraBold, specPrice))
                            Text((if (ar) "السعر " else "Price ") + dateText(o.date), style = st(12f, FontWeight.Normal, specMuted))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(specBorder))
                }
                if (wh.size > 3) Text(if (showAll) (if (ar) "عرض أقل" else "Show less") else (if (ar) "عرض كل العروض، ${wh.size} عروض" else "Show all ${wh.size} offers"),
                    style = st(12f, FontWeight.Bold, DC.Link), modifier = Modifier.clickable { showAll = !showAll }.padding(vertical = 8.dp))
            }
        }

        // ---- other pharmacies ----
        Box(Modifier.fillMaxWidth().padding(top = 16.dp).height(1.dp).background(specBorder))
        Text(if (ar) "الأماكن التي بحثنا فيها" else "Places searched", style = st(15f, FontWeight.Bold, DC.Ink), modifier = Modifier.padding(top = 12.dp))
        val searchedNames = (listOf(if (ar) "شفا" else "Chefaa") + (live?.shopsSearched.orEmpty().map { shopName(it) }) + listOf("Drug Eye")).joinToString(if (ar) "، " else ", ")
        Text(searchedNames,
            style = st(12f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))

        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(specBtn).alpha(if (loading) 0.85f else 1f)
            .clickable(enabled = !loading, onClick = onRefresh).padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) CircularProgressIndicator(Modifier.size(16.dp), color = if (dk) Color(0xFF06281F) else Color.White, strokeWidth = 2.dp)
                Text(if (loading) (if (ar) "جاري التحديث…" else "Updating…") else (if (ar) "تحديث السعر" else "Update price"),
                    style = st(16f, FontWeight.Bold, if (dk) Color(0xFF06281F) else Color.White))
            }
        }
        Text(if (ar) "قد يختلف سعر الصيدلية عن السعر الرسمي المسعّر. عروض المخازن للصيادلة وتتغير باستمرار." else "A pharmacy price can differ from the official set price. Warehouse offers change often.", style = st(11f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 8.dp))
    }
}
/* ======================= cosmetics ======================= */

/** Cosmetics category, in the one place the screen asks. */
internal fun isCosCategory(c: String?): Boolean = c != null && c.equals("cosmetics", true)

/**
 * A manual refresh must never erase a price the sheet already showed. The worker answers "unchecked" for a shop it
 * could not ask again inside its own throttle (Drug Eye allows one search per 25 seconds) and "error" when a shop
 * failed; either way the row used to lose a real price and the average silently changed under it. Keep that price,
 * label it with the age of the check it came from, and recompute the average over the rows the sheet actually shows,
 * so the number, the count and the pack size always match the list below them.
 */
internal fun keepLastGoodCos(prev: CloudCatalogRepository.CosPrices?, next: CloudCatalogRepository.CosPrices): CloudCatalogRepository.CosPrices {
    if (prev == null) return next
    val old = prev.sources.associateBy { it.id }
    val rows = next.sources.map { s ->
        val was = old[s.id]
        if ((s.status == "unchecked" || s.status == "error") && was != null && was.price != null && was.status == "ok")
            was.copy(carriedFrom = was.carriedFrom ?: prev.checkedAt)
        else s
    }
    val size = next.size
    val same = if (size == null) emptyList() else rows.filter { it.status == "ok" && it.price != null && normPackSize(it.pack) == normPackSize(size) }
    val avg = if (same.isEmpty()) null else same.mapNotNull { it.price }.average()
    return next.copy(sources = rows, avgCount = same.size, avgPrice = avg, avgSize = if (same.isEmpty()) null else size)
}

private fun normPackSize(s: String?): String = s.orEmpty().lowercase().replace(" ", "")

/** Pack size out of a cosmetic name ("15ml" from "ACM Depiwhite Eye Contour Gel 15ml"). Null when the name states none. */
internal fun cosPackSize(name: String?): String? {
    val m = Regex("(\\d+(?:[.,]\\d+)?)\\s*(ml|gm|gr|g|kg|l|pcs|pc|pieces|piece|wipes|sachets|patches|tablets|capsules)\\b", RegexOption.IGNORE_CASE)
        .findAll(name.orEmpty()).lastOrNull() ?: return null
    var n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    var u = m.groupValues[2].lowercase()
    if (u == "l") { n *= 1000; u = "ml" } else if (u == "kg") { n *= 1000; u = "g" }
    else if (u == "gm" || u == "gr") u = "g" else if (u == "pc" || u == "piece" || u == "pieces") u = "pcs"
    val num = if (n == n.toLong().toDouble()) n.toLong().toString() else n.toString()
    return num + u
}

/**
 * Cosmetics summary card: the shop's own product image when there is one, the full catalog name (wrapped, never
 * cut mid-word), the pack size, the set price, and the source description. Where the data has nothing, the card
 * says so in words instead of showing a dash or a placeholder icon pretending to be data.
 */
@Composable
private fun CosmeticSummaryCard(p: PackageDetail, cos: CloudCatalogRepository.CosPrices?, ar: Boolean) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val imgUrl = cos?.image
    val bmp by produceState<android.graphics.Bitmap?>(null, imgUrl) {
        value = if (imgUrl == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.ypharma.data.CompanyLogoStore.forUrl(ctx, imgUrl)
        }
    }
    // The Arabic name, the same choice the medicine page makes. This card ignored `ar` entirely and
    // printed the English name on an Arabic screen, which for cosmetics meant two thirds of the
    // catalogue reading as a mixed-language page (frame screens-ar/17-state-long-name-detail, 14 Dec).
    val cosNameAr = p.tradeNameAr?.trim()?.takeIf { it.isNotEmpty() } ?: arabicTradeName(p.nameStrengthAr)
    val name = cleanTradeName(
        (if (ar) cosNameAr?.takeIf { it.isNotBlank() } else null) ?: p.tradeNameEn.trim().ifBlank { "—" }
    )
    val pack = cosPackSize(p.tradeNameEn)
    val setPrice = p.priceEgp?.let { java.math.BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
    val desc = cos?.desc?.trim()
    Box(Modifier.pullUp(52.dp).padding(horizontal = YpSpace.ScreenPadding).fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = DC.Navy.copy(alpha = 0.14f), spotColor = DC.Navy.copy(alpha = 0.14f))
                .clip(RoundedCornerShape(28.dp)).background(DC.Card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (setPrice != null) Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                com.younes.ypharma.ui.components.ProductImageTile(
                    bitmap = bmp, size = 84.dp, corner = 20.dp, tileColor = DC.PanelMint
                ) { YpIcon(YpIcons.Cosmetics, null, DC.MintDark, size = 38.dp) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(name, style = st(17f, FontWeight.ExtraBold, DC.Ink).copy(fontFamily = YpFont.Unbounded), maxLines = 4, overflow = TextOverflow.Ellipsis)
                    if (pack != null) {
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(DC.ChipMint).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text((if (ar) "العبوة: " else "Pack: ") + pack, style = st(12f, FontWeight.Bold, DC.Green))
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DC.PanelMint).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Same column, same heading as the description card on a medicine page: one column, one
                // word per language (main, 2026-12-09 19:49). The Arabic used to read عن المنتج here.
                Text(if (ar) "نبذة" else "About", style = st(13f, FontWeight.Bold, DC.Green))
                Text(
                    if (!desc.isNullOrBlank()) desc
                    else if (ar) "لا يوجد وصف لهذا المستحضر في الكتالوج بعد. نعرض ما تجده الصيدليات ومنتجات نفس الماركة."
                    else "The catalog has no description for this cosmetic yet. We show what the pharmacies carry and other products from the same brand.",
                    style = st(13f, FontWeight.Normal, DC.Ink), maxLines = 10, overflow = TextOverflow.Ellipsis)
            }
        }
        // The set price sits in the same gold block as the medicine card's, same size, same place
        // over the card's top edge (Moa, 2026-12-05: it used to print as green text inside the card).
        if (setPrice != null) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = (-17).dp)) {
                PriceBadge(ArNum.digits(setPrice, ar), if (ar) "ج.م" else "EGP")
            }
        }
    }
}

/**
 * The price block that straddles the card's top edge: light gold with the gold accent bar peeking
 * below, the number in the display face and the currency beside it. One definition, so the medicine
 * card and the cosmetics card cannot drift apart (Moa, 2026-12-05).
 */
@Composable
private fun PriceBadge(amount: String, currency: String) {
    Box {
        Box(Modifier.matchParentSize().offset(y = 5.dp).clip(RoundedCornerShape(18.dp)).background(DC.GoldIcon))
        Row(
            Modifier.clip(RoundedCornerShape(18.dp)).background(DC.Cream)
                .border(1.5.dp, DC.GoldIcon.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(amount,
                style = st(26f, FontWeight.ExtraBold, DC.Ink, 0f, 26f).copy(fontFamily = YpFont.Unbounded, textDirection = TextDirection.Ltr),
                modifier = Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
            Text(currency, style = st(13f, FontWeight.Bold, DC.GoldIcon).copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.alignByBaseline(), maxLines = 1)
        }
    }
}

/**
 * Cosmetics price sheet: one row per shop with its own price and pack size, the average only when the pack size is
 * known and the same, and an honest line for every shop that has no match, is out of stock or was not checked.
 */
@Composable
private fun CosPriceSheet(cos: CloudCatalogRepository.CosPrices?, loading: Boolean, failed: Boolean, onRefresh: () -> Unit,
                          ar: Boolean, onClose: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    fun ageText(iso: String?): String {
        if (iso == null) return ""
        return try {
            val t = java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli()
            val mins = ((System.currentTimeMillis() - t) / 60000).coerceAtLeast(0)
            when {
                mins < 2 -> if (ar) "الآن" else "just now"
                mins < 60 -> if (ar) "قبل $mins دقيقة" else "$mins min ago"
                mins < 1440 -> { val h = mins / 60; if (ar) (if (h == 1L) "قبل ساعة" else if (h == 2L) "قبل ساعتين" else "قبل $h ساعات") else "$h h ago" }
                else -> { val d = mins / 1440; if (ar) "قبل $d يوم" else "$d d ago" }
            }
        } catch (_: Exception) { "" }
    }
    SheetFrame(if (ar) "الأسعار في الصيدليات" else "Prices", ar, onClose) {
        val c = cos
        if (c == null) {
            if (loading) PriceSpinner(if (ar) "جاري جلب الأسعار من الصيدليات…" else "Fetching prices from the pharmacies…", modifier = Modifier.padding(vertical = 14.dp))
            else Text(if (failed) (if (ar) "تعذر جلب الأسعار الآن. حاول بعد قليل." else "Could not fetch prices now. Try again shortly.")
                 else (if (ar) "لم تُفحص الأسعار بعد." else "Prices not checked yet."),
                style = st(13f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(vertical = 14.dp))
        } else {
            if (c.avgPrice != null && c.avgCount > 0) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DC.PanelMint).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (ar) "متوسط السعر" else "Average price", style = st(13f, FontWeight.Bold, DC.Green))
                    Text(egp(c.avgPrice, ar), style = st(22f, FontWeight.ExtraBold, DC.MintDark))
                    Text((if (ar) "من " else "from ") + c.avgCount + (if (ar) " صيدلية، نفس العبوة " else " pharmacies, same pack ") + (c.avgSize ?: ""),
                        style = st(12f, FontWeight.Normal, DC.Muted))
                    if (c.checkedAt != null) Text((if (ar) "آخر فحص: " else "Checked: ") + ageText(c.checkedAt), style = st(11f, FontWeight.Normal, DC.Muted))
                }
            } else {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DC.PanelMint).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (ar) "لا يوجد متوسط" else "No average", style = st(13f, FontWeight.Bold, DC.Green))
                    Text(
                        if (c.size == null) (if (ar) "اسم المستحضر لا يحدد حجم العبوة، فلا نجمع أسعار مقاسات مختلفة. حجم كل صيدلية مذكور أدناه."
                                             else "The name does not state a pack size, so prices of different sizes are not averaged. Each pharmacy's own size is below.")
                        else (if (ar) "لا توجد صيدلية بنفس حجم العبوة حتى الآن." else "No pharmacy has this pack size yet."),
                        style = st(12f, FontWeight.Normal, DC.Muted))
                    if (c.checkedAt != null) Text((if (ar) "آخر فحص: " else "Checked: ") + ageText(c.checkedAt), style = st(11f, FontWeight.Normal, DC.Muted))
                }
            }
            Spacer(Modifier.height(10.dp))
            c.sources.forEach { so ->
                Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(if (ar) so.nameAr.ifBlank { so.nameEn } else so.nameEn, style = st(14f, FontWeight.Bold, DC.Ink))
                        when (so.status) {
                            "ok" -> {
                                so.title?.let { Text(it, style = st(12f, FontWeight.Normal, DC.Muted), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                so.pack?.let { Text((if (ar) "العبوة: " else "Pack: ") + it, style = st(11f, FontWeight.SemiBold, DC.Muted)) }
                                so.carriedFrom?.let { Text((if (ar) "من فحص " else "From the check ") + ageText(it), style = st(11f, FontWeight.Normal, DC.Muted)) }
                            }
                            "out_of_stock" -> Text(if (ar) "غير متوفر حالياً" else "Out of stock now", style = st(12f, FontWeight.Normal, DC.Muted))
                            "not_found" -> Text(if (ar) "لا يوجد مطابق في هذا المصدر" else "No match at this source", style = st(12f, FontWeight.Normal, DC.Muted))
                            "unchecked" -> Text(if (ar) "لم يُفحص بعد، اضغط تحديث السعر" else "Not checked yet, tap Update price", style = st(12f, FontWeight.Normal, DC.Muted))
                            else -> Text(if (ar) "تعذر الاتصال بالمصدر الآن" else "Could not reach this source now", style = st(12f, FontWeight.Normal, DC.Muted))
                        }
                        so.url?.let { u ->
                            Text(if (ar) "فتح صفحة المنتج" else "Open product page", style = st(12f, FontWeight.SemiBold, DC.Link),
                                modifier = Modifier.clickable { try { uri.openUri(u) } catch (_: Exception) {} }.padding(top = 2.dp))
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (so.price != null) Text(egp(so.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                        if (so.offers > 1) Text(so.offers.toString() + (if (ar) " صيدلية" else " pharmacies"), style = st(11f, FontWeight.SemiBold, DC.Muted))
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(DC.Border))
            }
        }
        if (failed) Text(if (ar) "تعذر التحديث الآن. الأسعار المعروضة من آخر فحص ناجح." else "Could not refresh now. The prices shown are from the last successful check.",
            style = st(12f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 6.dp))
        val onMint = if (DC.dark) Color(0xFF06281F) else Color.White
        Box(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(DC.MintDark).alpha(if (loading) 0.8f else 1f)
            .clickable(enabled = !loading, onClick = onRefresh).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) CircularProgressIndicator(Modifier.size(15.dp), color = onMint, strokeWidth = 2.dp)
                Text(if (loading) (if (ar) "جاري التحديث…" else "Updating…") else (if (ar) "تحديث السعر" else "Update price"),
                    style = st(14f, FontWeight.Bold, onMint))
            }
        }
        Text(if (ar) "الأسعار من شفا وبلوم وفيل 22 وDrug Eye، وتُفحص مرة كل 24 ساعة لكل منتج."
             else "Prices from Chefaa, Bloom, Feel22 and Drug Eye, checked once every 24 hours per product.",
            style = st(11f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(top = 8.dp))
    }
}
