package com.younes.pharmadex.ui.screens2

import com.younes.pharmadex.Perf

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
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.ErrorReporter
import com.younes.pharmadex.ReportErrorDialog
import com.younes.pharmadex.dbFailureMessage
import com.younes.pharmadex.ui.theme.AppThemeState
import androidx.compose.runtime.saveable.rememberSaveable
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.DetailSectionItem
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.ui.components.*
import com.younes.pharmadex.ui.theme.*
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

/**
 * The family every text style on this screen uses. The screen has its own AR/EN toggle that is
 * independent of the app language, so the family is provided per-view: Cairo for the Arabic view,
 * Quicksand for the English view. Both are the only two families the app ships.
 */
internal val LocalDetailFont = compositionLocalOf { PdFont.Quicksand }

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
    val Btn get() = if (dark) Color(0xFF15A1F8) else PdColor.NavyFill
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
    val Green = Color(0xFF0B79C4)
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
    // The placeholder is a strength field, never a trade name.
    if (isPlaceholderStrength(nameStrengthAr)) return null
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
 * The manufacturer's logo, from the logos pack and nothing else.
 *
 * His rule, 19 Dec 2026: every logo in the app is a row in the logo table of the logos pack. The
 * stored URL, the hosted name lookup and the bundled artwork that used to sit in this chain are
 * gone, so there is one source and one failure: no row means no logo, and the card draws its text.
 */
internal fun resolveMakerLogo(
    names: List<String>,
    byName: (String) -> android.graphics.Bitmap?,
): android.graphics.Bitmap? = names.firstNotNullOfOrNull(byName)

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
    // Same order as the result card: the pack's price is the product's, the community figure is the
    // fallback. This is what makes the row he tapped and the page he landed on agree.
    val num = (p.priceEgp ?: p.finalPrice)?.let { java.math.BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() } ?: priceLine?.let { Regex("([0-9]+(?:[.,][0-9]+)?)").find(it)?.groupValues?.get(1) }
    val cur = if (num != null) (if (ar) "ج.م" else "EGP") else null
    val shortForm = com.younes.pharmadex.ui.components.DosageForms.display(p.dosageFormShortEn, p.dosageFormShortAr, ar)
    val hasArLetters = { x: String -> x.any { it in '\u0600'..'\u06FF' } }
    // Arabic view never mixes languages: fields with no Arabic source are hidden, not shown in English
    val formOut = (if (ar) p.dosageFormStdAr?.takeIf { it.isNotBlank() } else p.dosageFormStd?.takeIf { it.isNotBlank() }) ?: (shortForm ?: form)?.takeIf { !ar || hasArLetters(it) }
    val routeOut = (if (ar) p.routeStdAr?.takeIf { it.isNotBlank() } ?: p.routeStd else p.routeStd)?.takeIf { it.isNotBlank() } ?: route?.takeIf { !ar || hasArLetters(it) }
    return DrugFacts(formOut, routeOut, manu, origin, license, regNo, num, cur, manuIsCompany, manuLogoAllowed)
}

/**
 * The strength a chip shows, exactly as the pack states it.
 *
 * The pack's `strength_display` is the source of truth, corrected from Moa's own source on 20 Dec
 * 2026 (pack 2026122008): Augmentin 1 g reads "1 g" there, not 875 and not 1000. So nothing here
 * adds parts up, drops a part, or derives a value: the only work left is the canonical written form
 * he asked for on 16 Dec 2026, so the same field never reads two ways on two screens.
 *
 * The summing rule that produced "1000 mg" for Augmentin 1 g is gone on purpose - a trade strength
 * is not the arithmetic total of the ingredients, and the app is not the place to decide it.
 */
internal fun totalStrength(raw: String?): String? {
    val firstLine = raw.orEmpty().lineSequence().firstOrNull()?.trim()?.trimStart('\u2022', '-', '\u2013', ' ').orEmpty()
    val toks = firstLine.split('+').map { it.trim() }.filter { it.isNotEmpty() }
    if (toks.isEmpty()) return null
    // Every part the pack names is shown: a combination is not its first ingredient.
    val total = toks.joinToString(" + ")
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
                .filter { it.isNotBlank() && !isPlaceholderStrength(it) && it.any { c -> c.isDigit() || c == '%' } },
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
        "kg" to "كجم", "iu" to "وحدة دولية", "g" to "جم", "l" to "لتر"
    )
    for ((en, arU) in units) {
        r = Regex("(?<=[0-9.,\\s/])" + Regex.escape(en) + "(?![A-Za-z])", RegexOption.IGNORE_CASE).replace(r, arU)
    }
    // Arabic unit words next to Latin digits are exactly the line that reorders in an RTL paragraph,
    // so each number-and-unit run leaves here as its own left-to-right run (owner, 16 Dec 2026).
    return com.younes.pharmadex.isolateNumbers(r)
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
    return if (ar) com.younes.pharmadex.isolateNumbers(joined) else joined
}

private fun Modifier.pullUp(amount: Dp) = layout { m, c ->
    val p = m.measure(c); val a = amount.roundToPx()
    layout(p.width, (p.height - a).coerceAtLeast(0)) { p.place(0, -a) }
}

@Composable
private fun IconTile(icon: ImageVector, size: Dp, radius: Dp, bg: Color, tint: Color, iconSize: Dp = 20.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), contentAlignment = Alignment.Center) {
        PdIcon(icon, null, tint, size = iconSize)
    }
}

/** Marks text that is shown in English on the Arabic page rather than hidden. */
@Composable
private fun EnTag() {
    // One definition, in ui/components/LanguageTag.kt: the storage screen needs the same chip, and two
    // copies would drift. The detail page keeps its own font so the chip matches the text beside it.
    com.younes.pharmadex.ui.components.EnTag(LocalDetailFont.current)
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
    Box(modifier.padding(horizontal = PdSpace.ScreenPadding).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(DC.Card)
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
    onOpenSettings: () -> Unit = {},
    // The database page, not the Settings root: the leaflet card sends the reader to the pack that
    // carries leaflets, and Settings has no data section to land on (his QA, 21 Dec 2026).
    onOpenUpdates: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var isArabicView by remember { mutableStateOf(arabic) }
    // The header button now changes the app language, so this screen follows it instead of holding a private copy
    // that left the rest of the app in the other language.
    LaunchedEffect(arabic) { isArabicView = arabic }
    var detailState by remember { mutableStateOf<Resource<PackageDetail>>(Resource.Loading) }

    var chargedKey by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var quotaBlocked by remember { mutableStateOf(false) }
    val quotaMsg = if (isArabicView) "خلص حد البحث اليومي المجاني (${com.younes.pharmadex.data.UserTierManager.currentTier.dailyLimit}). جرّب بكرة أو رقّي خطتك."
        else "Daily free search limit (${com.younes.pharmadex.data.UserTierManager.currentTier.dailyLimit}) reached. Try again tomorrow or upgrade."

    val localCtx = androidx.compose.ui.platform.LocalContext.current
    // The product this page is about, resolved off the main thread when only a legacy rowNo was passed.
    var resolvedLocalId by remember(productId, rowNo) {
        mutableStateOf(
            productId?.takeIf { it.isNotBlank() }
                ?: com.younes.pharmadex.data.OfflineBundle.rowForRowNo(rowNo)?.productId
        )
    }
    LaunchedEffect(productId, rowNo) {
        if (resolvedLocalId == null && rowNo > 0L) {
            resolvedLocalId = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.younes.pharmadex.data.LocalDetail.productIdForLegacyRow(localCtx, rowNo)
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
            ?.let { com.younes.pharmadex.data.OfflineBundle.rowFor(it) }
            ?: com.younes.pharmadex.data.OfflineBundle.rowForRowNo(rowNo)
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
                    ?: com.younes.pharmadex.data.LocalDetail.productIdForLegacyRow(localCtx, rowNo)
                if (pid != null && resolvedLocalId == null) resolvedLocalId = pid
                pid?.let {
                    com.younes.pharmadex.data.LocalDetail.detail(
                        localCtx, it, category, rowNo, if (isArabicView) "ar" else "en",
                    )
                }
            }
            val fresh: Resource<PackageDetail> = if (local != null) Resource.Success(local)
                else Resource.Error(
                    if (isArabicView) "المنتج غير موجود في الملفات الموجودة على الهاتف."
                    else "This product is not in the files on this phone."
                )
            if (fresh is Resource.Success || offlineRow == null) detailState = fresh
            if (detailState is Resource.Success) { Perf.mark("detail-first-content"); Perf.end("result-to-detail") }
        }
    }

    val activeTier = com.younes.pharmadex.data.UserTierManager.currentTier
    LaunchedEffect(category, rowNo, sourceDb, productId, activeTier, if (productId != null) isArabicView else null) {
        val key = if (productId != null) "$sourceDb/p/$productId" else "$sourceDb/$category/$rowNo"
        if (chargedKey != key) {
            // Every search charge in this app happens here, on a detail open. The log line names the
            // key and the route the open came from, so a device pass can say whether an open was the
            // person's tap or something the app did on its own (main, 21 Dec 2026: a brand-new
            // account must read a full allowance).
            android.util.Log.i(
                "PdTier",
                "charge key=$key sourceDb=$sourceDb rowNo=$rowNo productId=${productId ?: "-"} category=$category",
            )
            if (!com.younes.pharmadex.data.UserTierManager.consumeSearch()) {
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
        LocalDetailFont provides if (ar) PdFont.Cairo else PdFont.Quicksand
    ) {
        Column(Modifier.fillMaxSize().background(ddTokens().canvas).ddGlassLights(ddTokens()).verticalScroll(rememberScrollState())) {
            val dd = ddTokens()
            val pkg = (detailState as? Resource.Success)?.data
            val detailPkgName = pkg?.tradeNameEn
            // 1051: a product opened from anywhere (search, alternatives, interactions, saved) goes into Home's recent list.
            // The recent list is still keyed by the old numeric id, so a product that has none is not pushed there yet.
            LaunchedEffect(detailPkgName, pkg?.tradeNameAr) {
                if (!detailPkgName.isNullOrBlank() && (rowNo > 0 || pkg?.productId != null)) com.younes.pharmadex.Recents.push(com.younes.pharmadex.SearchHit(com.younes.pharmadex.EntityType.MARKET_ITEM, rowNo, detailPkgName, category, "", pkg?.tradeNameAr, pkg?.productId ?: productId))
            }
            val facts = pkg?.let { extractFacts(it, ar) }

            val isDrugSuccess = (detailState as? Resource.Success)?.data?.let { !isCosCategory(it.category) } == true
            val isSavedNow = saved || run {
                val sid = pkg?.productId ?: productId
                if (sid != null) com.younes.pharmadex.Recents.saved.any { it.productId == sid }
                else com.younes.pharmadex.Recents.saved.any { it.entityId == rowNo && it.entityType == com.younes.pharmadex.EntityType.MARKET_ITEM }
            }
            val headerTitle = if (ar) com.younes.pharmadex.CategoryLabels.categoryLabelAr(category).ifBlank { "الأدوية البشرية" }
                              else com.younes.pharmadex.CategoryLabels.categoryLabelEn(category).ifBlank { "Human Medicines" }
            val toggleLangAction = {
                com.younes.pharmadex.AppSettings.updateLanguage(
                    if (ar) com.younes.pharmadex.AppLanguage.ENGLISH else com.younes.pharmadex.AppLanguage.ARABIC
                )
            }
            val toggleSaveAction = {
                val sid = pkg?.productId ?: productId
                val nm = pkg?.tradeNameEn
                if (!nm.isNullOrBlank() && (rowNo > 0 || sid != null)) {
                    val h = com.younes.pharmadex.SearchHit(com.younes.pharmadex.EntityType.MARKET_ITEM, rowNo, nm, category, "", pkg?.tradeNameAr, sid)
                    com.younes.pharmadex.Recents.toggleSaved(h); onToggleSaved()
                }
            }

            if (!isDrugSuccess) {
                com.younes.pharmadex.ui.theme.HeaderStatusBarColor(dd.header, dd.headerTop)
                Column(Modifier.fillMaxWidth().background(dd.header).statusBarsPadding()) {
                    DdTopBar(
                        ar = ar,
                        title = headerTitle,
                        saved = isSavedNow,
                        tokens = dd,
                        onBack = onBack,
                        onLanguage = toggleLangAction,
                        onSaved = toggleSaveAction,
                    )
                }
                DdArch(dd)
            }

            when (val state = detailState) {
                is Resource.Loading -> Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { PdSearchItemSkeleton() }
                }
                is Resource.Error -> {
                    if (quotaBlocked) {
                        val used = com.younes.pharmadex.data.UserTierManager.searchesUsedToday
                        val limit = com.younes.pharmadex.data.UserTierManager.currentTier.dailyLimit
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(dd.card)
                                .border(1.dp, dd.brand.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(dd.brand.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PdIcon(PdIcons.Shield, contentDescription = null, tint = dd.brand, size = 24.dp)
                            }
                            Text(
                                text = if (ar) "وصلت إلى الحد اليومي للبحث" else "Daily Search Limit Reached",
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
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    // Both departments use the same hero, with different facts.
                    var sheet by remember(stateKey) { mutableStateOf(0) }
                    var ddConcSel by remember(stateKey) { mutableStateOf(0) }
                    var pharm by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.PharmacyPrice>?>(null) }
                    // Market status is recorded offline, independently of pharmacy counts (hoisted for header).
                    val availabilityId = localId ?: p.productId?.takeIf { it.isNotBlank() }
                    var availabilityStatus by remember(availabilityId) { mutableStateOf<String?>(null) }
                    LaunchedEffect(availabilityId) {
                        availabilityStatus = availabilityId?.let { id ->
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.pharmadex.data.StaticCatalog.availabilityFor(localCtx, id)
                            }
                        }
                    }

                    val nameAr = p.tradeNameAr?.trim()?.takeIf { it.isNotEmpty() }
                        ?: if (isCos) null else arabicTradeName(p.nameStrengthAr)
                    val nameEn = p.tradeNameEn.trim().takeIf { it.isNotBlank() }
                    val ddName = cleanTradeName((if (ar) nameAr ?: nameEn else nameEn ?: nameAr) ?: "—")
                    if (isCos) {
                        Column(Modifier.pullUp(56.dp).padding(horizontal = PdSpace.ScreenPadding)) {
                            CosmeticSummaryCard(p, ddName, ar, dd)
                        }
                    } else {
                        val ddRows = ingredientRows(p, ar)
                        val ddConc = strengthParts(p).mapIndexed { i, t ->
                            if (ar) localizeDose(arabicStrengthToken(t, ddRows.getOrNull(i)?.first)) else t
                        }
                        val heroPack = (
                            (if (ar) p.packSizeAr?.takeIf { it.isNotBlank() }
                                ?: com.younes.pharmadex.data.PackSize.arabic(p.packSizeEn)
                                ?: p.packSizeEn
                             else p.packSizeEn)
                                ?.trim()?.takeIf { it.isNotEmpty() && it.any(Char::isDigit) }
                                ?: com.younes.pharmadex.data.PackSize.of(
                                    if (ar) p.displayPackDescriptionAr else p.displayPackDescriptionEn,
                                    if (ar) p.dosageFormShortAr ?: p.dosageFormShortEn else p.dosageFormShortEn,
                                )
                            )
                        val heroMaker = f.manufacturer?.takeIf { !ar || it.any { c -> c in '\u0600'..'\u06FF' && c.isLetter() } }
                        // His rule, 22 Dec 2026: when there is no price, leave the slot empty - no
                        // "no data" chip, no placeholder, no stray currency. Only a real status shows.
                        val heroAvail = availabilityStatus
                            ?.takeIf { it.isNotBlank() }
                            ?.let { availabilityLabel(it, ar) }
                            ?.takeIf { it.isNotBlank() }
                        val heroAvailPositive = availabilityStatus?.lowercase()?.contains("avail") == true &&
                            availabilityStatus?.lowercase()?.contains("unavail") != true

                        DdObsidianDrugHero(
                            ar = ar,
                            categoryTitle = headerTitle,
                            availabilityText = heroAvail,
                            availabilityPositive = heroAvailPositive,
                            saved = isSavedNow,
                            name = ddName,
                            priceNumber = ArNum.digitsOrNull((p.priceEgp ?: p.finalPrice)?.let { priceDisplay(it.toString()) ?: it.toString() } ?: f.priceNum?.let { priceDisplay(it) ?: it }, ar),
                            priceCurrency = if (ar) "ج.م" else "EGP",
                            concentrations = ddConc,
                            selectedConcentration = ddConcSel.coerceIn(0, maxOf(0, ddConc.size - 1)),
                            manufacturerShort = heroMaker,
                            routeLabel = if (ar) "طريقة التناول" else "Route",
                            route = f.route,
                            formLabel = if (ar) "الشكل الدوائي" else "Dosage form",
                            form = f.form,
                            packLabel = heroPack,
                            formIcon = formStyleFor(p, f.form).icon,
                            // The 3D dosage-form image the search cards already draw, resolved the
                            // same way they resolve it, so the tile and the list never disagree
                            // (his ask, 22 Dec 2026).
                            formDrawable = com.younes.pharmadex.ui.components.DosageForm3dIcons.drawableFor(
                                null,
                                p.dosageFormShortEn,
                                p.dosageFormShortAr,
                                f.route,
                                p.category,
                            ),
                            tokens = dd,
                            onBack = onBack,
                            onLanguage = toggleLangAction,
                            onSaved = toggleSaveAction,
                            onSelectConcentration = { ddConcSel = it },
                        )

                        DdActiveIngredientCard(
                            label = if (ddRows.size > 1) (if (ar) "المواد الفعالة" else "Active ingredients") else (if (ar) "المادة الفعالة" else "Active ingredient"),
                            ingredients = ddRows,
                            unpairedStrength = unpairedStrengthLine(p, ar),
                            tokens = dd,
                            modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp),
                        )
                    }

                    // The sheet's own legal classification, in his own card, directly under the hero
                    // card and above the four quick tools. Nothing is drawn when the pack is absent or
                    // the sheet does not classify this product - never a "not classified" line.
                    val legalEntry = remember(localId, p.productId) {
                        com.younes.pharmadex.data.LegalClassStore.of(localCtx, localId ?: p.productId)
                    }
                    LegalClass.of(legalEntry?.cls)?.let { cls ->
                        DdLegalClassificationCard(
                            model = DdLegalModel(
                                code = localId ?: p.productId,
                                scheduleBadge = LegalClassText.pill(cls, ar),
                                subtitle = LegalClassText.body(cls, ar),
                                legalReference = LegalClassText.referenceLabel(ar) + ": " +
                                    // The sheet's own cell is Arabic, so it belongs on the Arabic card only: inline in an
                                    // English sentence it broke the line, and the pill above already says the same
                                    // thing in English ("Table 3 (some restrictions)").
                                    LegalClassText.referenceWithRow(cls, if (ar) legalEntry?.refRow else null, ar),
                                footnoteAr = LegalClassText.footnote(true),
                                footnoteEn = LegalClassText.footnote(false),
                                style = legalClassStyle(cls, dd.isDark),
                            ),
                            ar = ar,
                            tokens = dd,
                            modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 12.dp),
                        )
                    }

                    // ===== ACTION TILES (1044: Alternatives / Availability / Price; Dosage + Safety live under "More") =====
                    var claimsOpen by remember(stateKey) { mutableStateOf(false) }
                    var alts by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.AltRow>?>(null) }
                    var altsFailed by remember(stateKey) { mutableStateOf(false) }
                    // Same ingredient at another strength: only filled when the exact-strength query has nothing.
                    var altsSame by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
                    LaunchedEffect(stateKey, p.category, localId) {
                        val (rows, prices) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                            val r = pid?.let { com.younes.pharmadex.data.LocalDetail.altRows(localCtx, it, p.category) }
                            val ph = pid?.let { com.younes.pharmadex.data.LocalDetail.pharmacyPrices(localCtx, it) } ?: emptyList()
                            r to ph
                        }
                        // altRows answers null when the medicines pack is not open: that is a read
                        // that could not be made, not an answer of "no alternatives", and the sheet
                        // now says which of the two it is.
                        altsFailed = rows == null
                        alts = rows ?: emptyList()
                        altsSame = emptyList()
                        pharm = prices
                    }

                    val availLabel = availabilityLabel(availabilityStatus, ar)
                    val priceShown = ArNum.digitsOrNull((p.priceEgp ?: p.finalPrice)?.let { priceDisplay(it.toString()) ?: it.toString() } ?: f.priceNum?.let { priceDisplay(it) ?: it }, ar)
                    // A price without its sale unit is the number that read as two different answers
                    // on two screens (his QA, 21 Dec 2026). The product's own pack size is printed
                    // beside the figure whenever the catalogue records it, and nothing is invented
                    // when it does not: the price then stands alone, as it did before.
                    val priceUnit = (if (ar) p.packSizeAr ?: p.packSizeEn else p.packSizeEn ?: p.packSizeAr)
                        ?.trim()?.takeIf { it.isNotEmpty() && it.any(Char::isDigit) }
                    val priceSub = when {
                        (p.priceEgp != null || p.finalPrice != null) && priceUnit != null ->
                            (if (ar) "ج.م · " else "EGP · ") + priceUnit
                        p.priceEgp != null || p.finalPrice != null -> if (ar) "ج.م" else "EGP"
                        priceShown != null && priceUnit != null -> (if (ar) "من الكتالوج · " else "catalog · ") + priceUnit
                        priceShown != null -> if (ar) "من الكتالوج" else "catalog"
                        else -> ""
                    }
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
                    val isDrugDept = com.younes.pharmadex.CategoryLabels.isDrugDepartment(p.category)
                    LaunchedEffect(stateKey, p.category, localId) {
                        val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                        val lookupHere = DetailPreviewOverride == null && isDrugDept && pid != null
                        interactionsMissing = lookupHere &&
                            com.younes.pharmadex.data.DeviceDb.interactionsDb(localCtx) == null
                        interactionPairs = if (!lookupHere || interactionsMissing) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.pharmadex.data.LocalDetail.interactionPairCount(localCtx, pid!!)
                                    ?.takeIf { it > 0 }
                            }
                    }
                    // A pack the person switched off is not "not downloaded": the tile says it is off
                    // by their choice, so it never reads as a defect or as a clean bill of health.
                    val interactionsOffByChoice = interactionsMissing &&
                        !com.younes.pharmadex.data.PackPrefs.isChosen(localCtx, com.younes.pharmadex.data.DeviceDb.Part.Interactions)
                    val ddTools = buildList {
                        add(DdTool(
                            title = if (isCos) (if (ar) "من نفس الماركة" else "Same brand") else (if (ar) "البدائل" else "Alternatives"),
                            sub = alts?.let { a ->
                                when {
                                    a.isNotEmpty() -> similarCount(a.size, sameStrength = true, ar = ar)
                                    altsSame.isNotEmpty() -> similarCount(altsSame.size, sameStrength = false, ar = ar)
                                    altsFailed -> if (ar) "لم نتمكن من التحقق الآن" else "Couldn't check now"
                                    isCos -> if (ar) "لا توجد نتائج من العلامة نفسها" else "No same-brand results"
                                    p.category.equals("drugs", true) || p.category.equals("drug", true) -> if (ar) "لا توجد مشابهات" else "No similar medicines"
                                    else -> if (ar) "غير مدرج" else "Not listed"
                                }
                            } ?: (if (ar) "من نفس المادة الفعالة" else "Same active ingredient"),
                            accent = dd.accentAlternatives,
                            icon = DdArrowLeftRightIcon,
                        ) { sheet = 1 })
                        add(DdTool(
                            title = if (ar) "التوفر" else "Availability",
                            sub = availLabel,
                            accent = dd.accentAvailability,
                            icon = DdPackageCheckIcon,
                        ) { })
                        add(DdTool(
                            title = if (ar) "ذكّرني" else "Remind me",
                            sub = if (ar) "ضبط تنبيه يومي" else "Daily reminder",
                            accent = dd.accentRemind,
                            icon = DdBellRingIcon,
                        ) { onRemindMe(p.ingredientIds, p.tradeNameEn) })
                        if (isDrugDept) add(DdTool(
                            title = if (ar) "التداخلات" else "Interactions",
                            sub = when {
                                interactionsOffByChoice -> if (ar) "مقفول باختيارك" else "Off by your choice"
                                interactionsMissing -> if (ar) "التداخلات غير منزَّلة" else "Interactions not downloaded"
                                interactionPairs != null -> if (ar) "${interactionPairs} مسجّل" else "${interactionPairs} recorded"
                                else -> if (ar) "فحص الأمان" else "Safety check"
                            },
                            accent = dd.accentInteractions,
                            icon = DdShieldAlertIcon,
                        ) { onInteractions(rowNo, p.tradeNameEn) })
                    }
                    Box(Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 16.dp)) {
                        DdToolsGrid(ddTools, dd)
                    }
                    if (sheet == 1) AlternativesSheet(alts ?: emptyList(), ar, { sheet = 0 }, { rn, cat, pid -> onOpenItemWithId?.invoke(rn, cat, pid) ?: onOpenItem(rn, cat) }, p.category, unlisted = !(isCos || p.category.equals("drugs", true) || p.category.equals("drug", true)), same = altsSame, failed = altsFailed,
                        pricesOnPhone = com.younes.pharmadex.data.DeviceDb.hasDatabase(localCtx, com.younes.pharmadex.data.DeviceDb.Part.Prices),
                        pricesChosen = com.younes.pharmadex.data.PackPrefs.isChosen(localCtx, com.younes.pharmadex.data.DeviceDb.Part.Prices))

                    // ===== 2-TAB SEGMENTED SWITCHER: Leaflet (N) | Manufacturer & Info (no quick-jump chips) =====
                    val sections = remember(p, ar) {
                        p.buildClinicalSections().filter {
                            it.key != "product_id" && it.key != "eda_registration" && it.hasContent &&
                                (!isCos || (it.key != "composition" && it.key != "active_ingredients")) &&
                                sectionBeyondHeader(it, ar, f, p)
                        }
                    }
                    var detailTab by remember(stateKey) { mutableStateOf(0) }
                    Box(Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp)) {
                        DdDetailTabSwitcher(
                            tokens = dd,
                            selectedTab = detailTab,
                            firstLabel = if (ar) "النشرة الدوائية (${sections.size})" else "Leaflet (${sections.size})",
                            secondLabel = if (ar) "المصنع والبيانات" else "Manufacturer & Info",
                            onSelect = { detailTab = it },
                        )
                    }

                    if (detailTab == 0) {
                        if (sections.isNotEmpty()) {
                            Column(
                                Modifier.padding(horizontal = PdSpace.ScreenPadding, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                sections.forEachIndexed { idx, sec ->
                                    DdCard(dd, radius = 18.dp, padding = 0.dp) {
                                        LeafletAccordion(sec, ar, p, dd, defaultOpen = false)
                                    }
                                }
                            }
                        }
                    } else {
                        val visibleMaker = f.manufacturer?.takeIf { !ar || it.any { c -> c in '\u0600'..'\u06FF' && c.isLetter() } }
                        val originLabel = f.origin?.takeIf { it.isNotBlank() }
                            ?.let { com.younes.pharmadex.data.CatalogLocalize.registrationType(it, ar) ?: it }
                        if (visibleMaker != null || !f.regNo.isNullOrBlank() || originLabel != null ||
                            (ar && !(p.manufacturerEn ?: p.companyEn).isNullOrBlank())) {
                            val logoCtx = androidx.compose.ui.platform.LocalContext.current
                            val logoNames = listOfNotNull(f.manufacturer,
                                if (f.manuIsCompany) p.companyEn else p.manufacturerEn ?: p.companyEn?.takeIf { p.companyLogoOk })
                                .distinct()
                            val makerLogo by produceState<android.graphics.Bitmap?>(null, logoNames, f.manuLogoAllowed) {
                                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    resolveMakerLogo(
                                        names = logoNames,
                                        byName = { n -> com.younes.pharmadex.data.CompanyLogoStore.forManufacturer(logoCtx, n) },
                                    )
                                }
                            }
                            Box(Modifier.padding(horizontal = PdSpace.ScreenPadding, vertical = 12.dp)) {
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
                                        ?.let { com.younes.pharmadex.data.CatalogLocalize.licenseStatus(it, ar) ?: it },
                                    registrationExtra = listOfNotNull(
                                        p.marketingType?.takeIf { it.isNotBlank() }?.let { (if (ar) "التسويق: " else "Marketing: ") + it },
                                        p.pricingStatus?.takeIf { it.isNotBlank() }?.let { (if (ar) "التسعير: " else "Pricing: ") + it },
                                    ).joinToString(" · ").ifBlank { null },
                                    tokens = dd,
                                    onCopyRegistration = {},
                                )
                            }
                        }

                        val claims = remember(p, ar) { p.claimsList(ar) }
                        if (claims != null && claims.second.isNotEmpty()) {
                            val allClaims = claims.second
                            SectionTitle(if (ar) "الفوائد المعلنة" else "CLAIMS", 16.dp)
                            CardBox(modifier = Modifier.padding(horizontal = PdSpace.ScreenPadding), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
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
                                            modifier = Modifier.padding(top = 9.dp).clickable { claimsOpen = !claimsOpen }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val leafletsOnPhone = com.younes.pharmadex.data.DeviceDb.leafletsDb(localCtx) != null
                    val leafletsChosen = com.younes.pharmadex.data.PackPrefs.isChosen(
                        localCtx, com.younes.pharmadex.data.DeviceDb.Part.Leaflets
                    )
                    val leafletMsg = when {
                        !leafletsOnPhone && !leafletsChosen ->
                            if (ar) "حزمة النشرات مقفولة باختيارك" else "The leaflet pack is off by your choice"
                        !leafletsOnPhone ->
                            if (ar) "حزمة النشرات غير محمّلة. نزّلها من صفحة قواعد البيانات لعرض النشرة."
                            else "The leaflet pack is not downloaded. Download it from the database page to read the leaflet."
                        p.leafletState == "not_usable" ->
                            if (ar) "النشرة غير متاحة لهذا المنتج" else "The leaflet is not available for this product"
                        p.leafletState == "none" ->
                            if (ar) "لا توجد نشرة لهذا المنتج" else "No leaflet for this product"
                        else -> null
                    }
                    if (leafletMsg != null) {
                        if (sections.isEmpty()) SectionTitle(if (ar) "النشرة الدوائية" else "LEAFLET", 24.dp)
                        PdCard(Modifier.padding(horizontal = PdSpace.ScreenPadding)) {
                            // One compact row: the sentence and its button on the same line. As a
                            // stacked card it was taller than the content and read as the header of
                            // whatever followed it, which is how the prices block below came to look
                            // like part of a leaflet that was off (main, 21 Dec 2026). The download is
                            // offered where the gap is: this opens the database page that carries it.
                            //
                            // Above 1.3x the row cannot hold both: the sentence was squeezed to one
                            // word per line and the button rode over it (200% frame, 22 Dec 2026).
                            // There they stack - sentence first, then the button - in the same order.
                            val bigLeafletRow = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
                            val rowPadding = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                            if (bigLeafletRow) {
                                Column(rowPadding) {
                                    Text(
                                        leafletMsg,
                                        style = (if (ar) PdType.Body.ar() else PdType.Body).copy(color = PdColor.TextMuted),
                                    )
                                    if (!leafletsOnPhone) {
                                        Spacer(Modifier.height(10.dp))
                                        DdPrimaryButton(
                                            label = if (ar) "تنزيل حزمة النشرات" else "Download the leaflet pack",
                                            tokens = ddTokens(),
                                            onClick = onOpenUpdates,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = rowPadding,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        leafletMsg,
                                        style = (if (ar) PdType.Body.ar() else PdType.Body).copy(color = PdColor.TextMuted),
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!leafletsOnPhone) {
                                        Spacer(Modifier.width(10.dp))
                                        DdPrimaryButton(
                                            label = if (ar) "تنزيل حزمة النشرات" else "Download the leaflet pack",
                                            tokens = ddTokens(),
                                            onClick = onOpenUpdates,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    PackPricesCard(p.productId, ar)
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
private fun formStyleFor(p: PackageDetail, formText: String?): com.younes.pharmadex.ui.components.FormStyle {
    // The family colour comes from the form kind; the glyph comes from the form code, so a row draws the
    // sheet's own artwork for its exact form (a soft capsule, a mouthwash) and not its family's sample.
    val style = com.younes.pharmadex.ui.components.FormStyles.of(
        com.younes.pharmadex.ui.components.DosageForms.kindFor(p.formCode, formText, p.category))
    val icon = com.younes.pharmadex.ui.components.DosageForms.iconFor(p.formCode, formText, p.category)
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
        java.security.MessageDigest.getInstance("SHA-256").digest("pharmadex-app-drug:$rowNo".toByteArray()).joinToString("") { "%02x".format(it) }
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
    val signedIn = preview != null || !com.younes.pharmadex.data.AuthStore.accessToken.isNullOrBlank()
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
        val r = com.younes.pharmadex.data.CommunityApi.ratingSummary(drugId, revision)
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
        Modifier.fillMaxWidth().padding(horizontal = PdSpace.ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DdReviewsHeader(
            ar = ar,
            countLabel = if (ratingsFailed) (if (ar) "لم نتمكن من تحميل التقييمات" else "Couldn't load ratings")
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
                            val r = com.younes.pharmadex.data.CommunityApi.rate(drugId, revision, pick, text.trim().ifEmpty { null })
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
private fun sectionBeyondHeader(sec: DetailSectionItem, ar: Boolean, f: DrugFacts, p: com.younes.pharmadex.data.PackageDetail): Boolean {
    if (sec.key != "std_form" && sec.key != "route" && sec.key != "form_mfg" &&
        sec.key != "active_ingredients" && sec.key != "composition" && sec.key != "packs_price") return true
    val content = (if (ar) (sec.contentAr ?: sec.contentEn) else (sec.contentEn ?: sec.contentAr)) ?: return false
    fun norm(s: String?) = s.orEmpty().lowercase().replace(Regex("[^a-z0-9\u0600-\u06FF]+"), " ").trim()
    // Word-level compare, tolerant of an English plural s ("Tablets" vs "Tablet").
    fun stem(s: String?) = norm(s).split(' ').filter { it.isNotBlank() }
        .joinToString(" ") { if (it.length > 3 && it.endsWith("s") && it[0] in 'a'..'z') it.dropLast(1) else it }
    val cardRows = if (isCosCategory(p.category)) cosmeticHeroFields(p, ar).ingredients.map { it to null }
        else ingredientRows(p, ar)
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
        "composition", "active_ingredients" -> tone(PdIcons.FlaskConical, 0xFF4F46E5, 0xFF8B85F0)
        // stethoscope
        "indications" -> tone(PdIcons.Stethoscope, 0xFF1F9A66, 0xFF45C08D)
        // pill
        "dosage" -> tone(PdIcons.PillDose, 0xFF2563EB, 0xFF6BA6F8)
        // ban
        "contraindications" -> tone(PdIcons.Ban, 0xFFDC2626, 0xFFF0736F)
        // triangle-alert
        "warnings" -> tone(PdIcons.TriangleAlert, 0xFFF59E0B, 0xFFF7B84E)
        // heart-pulse
        "adverse_effects" -> tone(PdIcons.HeartPulse, 0xFFEA580C, 0xFFF58B4E)
        // git-compare
        "interactions" -> tone(PdIcons.GitCompare, 0xFF0D9488, 0xFF45C7BC)
        // baby
        "pregnancy_lactation" -> tone(PdIcons.Baby, 0xFFDB2777, 0xFFEE6FA6)
        // siren
        "overdose" -> tone(PdIcons.Siren, 0xFF9F1239, 0xFFD8506F)
        // thermometer-snowflake
        "storage" -> tone(PdIcons.ThermometerSnowflake, 0xFF65A30D, 0xFFA3CE4B)
        // car
        "driving" -> tone(PdIcons.Car, 0xFF475569, 0xFF93A2B5)
        // microscope
        "pharmacology" -> tone(PdIcons.Microscope, 0xFFC026D3, 0xFFDC74E6)
        // layers
        "atc" -> tone(PdIcons.Layers, 0xFFA16207, 0xFFCFA03A)
        // The four rows his list does not name: own glyph, muted hue, drawn a step lighter.
        // factory
        "form_mfg" -> tone(PdIcons.Factory, 0xFF8A6E5A, 0xFFB79A83, quiet = true)
        // package
        "std_form" -> tone(PdIcons.Package, 0xFF7C8464, 0xFFA9B18F, quiet = true)
        // route
        "route" -> tone(PdIcons.Route, 0xFF7A6E93, 0xFFA79DBF, quiet = true)
        // tag
        "packs_price" -> tone(PdIcons.PriceTag, 0xFF6F6B66, 0xFFA5A09A, quiet = true)
        else -> LeafletTone(PdIcons.Info, dd.brand)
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
            PdIcon(tone.icon, null, tone.color, size = if (tone.quiet) 14.dp else 16.dp)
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
            PdIcon(PdIcons.ChevronDown, null, dd.textSecondary, size = 16.dp, modifier = Modifier.rotate(if (open) 180f else 0f))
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
                                if (strength.isNullOrBlank()) "$name." else if (com.younes.pharmadex.hasArabicLetters(strength)) "$name — \u2067$strength\u2069." else "$name — \u2066$strength\u2069."
                            }
                            .ifEmpty { body }
                        rows.forEach { line -> DdBulletRow(line, dd, dot = tone.color, color = dd.textSecondary) }
                    } else {
                        // A numbered item keeps the record's own number and gets no bullet beside it;
                        // text the record did not number keeps the bullet.
                        // His note of 22 Dec 2026: the leaflet's own sub-headings inside a section
                        // ("الرضاعة الطبيعية", "الخصوبة") were drawn as body lines while "الحمل" was a
                        // heading. Any line inside the body that the heading rule recognises now takes
                        // the same bold head style as the section head, with no bullet and no number;
                        // every ordinary line keeps its bullet or its own number.
                        var prevLine: String? = null
                        bodyRaw.forEach { raw ->
                            val marker = leafletMarker(raw)
                            val heading = leafletHeading(raw)
                            val text = cleanLeafletLine(raw)
                            when {
                                heading != null -> {
                                    // "[H]" in the record marks the line as a header: the marker is markup
                                    // and never printed, and the line takes the section's bold head style.
                                    Text(heading, style = ddSt(14f, FontWeight.Bold, dd.textPrimary, 19f), softWrap = true)
                                }
                                text.isBlank() -> Unit
                                looksLikeHeading(text, prevLine) -> {
                                    Text(text, style = ddSt(14f, FontWeight.Bold, dd.textPrimary, 19f), softWrap = true)
                                }
                                marker != null -> DdNumberedRow(marker, text, dd, color = dd.textSecondary)
                                else -> DdBulletRow(text, dd, dot = tone.color, color = dd.textSecondary)
                            }
                            if (text.isNotBlank()) prevLine = text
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
                .padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 12.dp, bottom = 20.dp)) {
                // The mockup's grabber: the sheet reads as a sheet, not a dialog.
                Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFF3A3A3A) else Color(0xFFD5DBE6))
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

/**
 * Every current pack of this product with its own price, cheapest per unit first.
 *
 * One product can carry several sale units at once - Panadol 500 is 31.00 for 24 tablets and 92.00
 * for 48 in the same pack - and a single figure on the page read as a contradiction of the search
 * row (his QA, 21 Dec 2026). The unit is printed with each price, and the order compares price per
 * tablet (or per ml, per sachet) so a box is never called cheaper than a strip because its number is
 * smaller. A pack whose size the description does not state keeps its price and sorts after the ones
 * that can be compared, because an unknown unit cannot be ranked against a known one.
 */
@Composable
private fun PackPricesCard(productId: String?, ar: Boolean) {
    if (productId.isNullOrBlank()) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var rows by remember(productId) { mutableStateOf<List<com.younes.pharmadex.data.LocalDetail.Pack>>(emptyList()) }
    LaunchedEffect(productId) {
        rows = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.younes.pharmadex.data.LocalDetail.packs(ctx, productId)
        }
    }
    // One priced pack is worth showing: a pharmacist checking a price wants the pack and its
    // price, not only the summary range, and the block used to vanish below two rows exactly when
    // it was most useful (main, 21 Dec 2026). Only priced rows reach here.
    if (rows.isEmpty()) return
    val ordered = rows.map { pk ->
        val size = com.younes.pharmadex.data.PackSize.of(pk.descriptionEn ?: pk.descriptionAr, null)
        val n = size?.substringBefore(' ')?.replace(',', '.')?.toDoubleOrNull()
        val price = pk.priceEgp
        Triple(pk, size, if (n != null && n > 0.0 && price != null) price / n else null)
    }.sortedWith(
        compareBy({ it.third == null }, { it.third ?: Double.MAX_VALUE }, { it.first.priceEgp ?: Double.MAX_VALUE })
    )
    // The block already carried its own heading; it sat flush under the leaflet card, so a rule
    // above it is what separates the two (main, 21 Dec 2026). Nothing moves and nothing hides.
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PdSpace.ScreenPadding, vertical = 6.dp)
            .height(1.dp)
            .background(ddTokens().divider)
    )
    SectionTitle(if (ar) "أسعار العبوات" else "PACK PRICES", 24.dp)
    PdCard(Modifier.padding(horizontal = PdSpace.ScreenPadding)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ordered.forEach { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = (if (ar) row.first.descriptionAr ?: row.first.descriptionEn else row.first.descriptionEn ?: row.first.descriptionAr)
                            ?.trim()?.takeIf { it.isNotEmpty() } ?: (if (ar) "عبوة" else "Pack"),
                        style = (if (ar) PdType.Secondary.ar() else PdType.Secondary).copy(color = PdColor.TextMuted),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = (row.first.priceEgp?.let { egp(it, ar) } ?: "—") +
                            (row.second?.let { s -> " · " + (if (ar) com.younes.pharmadex.data.PackSize.arabic(s) ?: s else s) } ?: ""),
                        style = (if (ar) PdType.BodyStrong.ar() else PdType.BodyStrong).copy(color = PdColor.Navy),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlternativesSheet(items: List<CloudCatalogRepository.AltRow>, ar: Boolean, onClose: () -> Unit, onOpen: (Long, String, String?) -> Unit, category: String, unlisted: Boolean = false,
                              same: List<CloudCatalogRepository.AltRow> = emptyList(), failed: Boolean = false,
                              pricesOnPhone: Boolean = true, pricesChosen: Boolean = true) {
    SheetFrame(if (ar) "البدائل" else "Alternatives", ar, onClose) {
        // A price the phone does not hold is not "no price": the prices pack carries a row for every
        // Panadol product and for its peers (checked in the served pack, 21 Dec 2026), so a dash
        // here used to accuse the catalogue of a hole that is not there.
        if (!pricesOnPhone) {
            Text(
                if (!pricesChosen) (if (ar) "حزمة الأسعار مقفولة باختيارك" else "The prices pack is off by your choice")
                else (if (ar) "حزمة الأسعار غير محمّلة، فالأسماء بدون أسعار." else "The prices pack is not downloaded, so these rows carry no prices."),
                style = st(11f, FontWeight.Normal, DC.Muted), modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(if (unlisted) (if (ar) "الكتالوج لا يحتفظ ببيانات مشابهات لهذا القسم بعد" else "The catalog does not hold same-ingredient data for this category yet")
            else (if (ar) "نفس المادة الفعالة ونفس التركيز، نفس الشكل أولاً ثم الأرخص" else "Same active ingredient and strength, same form first, then cheapest"),
            style = st(12f, FontWeight.Normal, DC.Muted))
        if (items.isEmpty() && same.isEmpty() && failed) {
            // The request never answered. Saying "no other products" here would be a clinical claim
            // about the catalogue that nothing established.
            Text(if (ar) "لم نتمكن من التحقق من البدائل الآن. هذا لا يعني \"لا توجد بدائل\"، بل إن الرد لم يصل."
                 else "Couldn't check alternatives just now. That is not \"no alternatives\": the reply never arrived.",
                style = st(12f, FontWeight.Normal, DC.Muted))
        } else if (items.isEmpty() && same.isEmpty()) {
            Text(if (unlisted) (if (ar) "لم نبحث عن مشابهات لهذا القسم بعد، فلا نعرض نتيجة فارغة كأنها جواب." else "Alternatives have not been looked up for this category yet, so this is not an answer of \"none\".")
                else (if (ar) "لا توجد منتجات أخرى بنفس المادة الفعالة والتركيز." else "No other products with the same active ingredient and strength."),
                style = st(14f, FontWeight.SemiBold, DC.Ink), modifier = Modifier.padding(vertical = 24.dp))
        }
        // The sheet's own sentence says "same form first, then cheapest", and nothing sorted the
        // rows: they arrived in the repository's order and read 42, 24, 60, 60 (his QA, 21 Dec 2026).
        // A row with no price is not a cheap row, so it goes last instead of leading the list.
        val ordered = items.sortedWith(
            compareByDescending<CloudCatalogRepository.AltRow> { it.sameForm }
                .thenBy { it.price ?: Double.MAX_VALUE }
                .thenBy { it.nameEn ?: it.nameAr ?: "" }
        )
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
        ordered.forEach { a ->
            if (!a.sameForm && !shownOther) {
                shownOther = true
                Text(if (ar) "أشكال أخرى" else "Other forms", style = st(12f, FontWeight.Bold, DC.GoldText), modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
            }
            Row(Modifier.fillMaxWidth().clickable { onClose(); onOpen(a.rowNo, category, a.productId) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((if (ar) a.nameAr ?: a.nameEn else a.nameEn ?: a.nameAr) ?: "—", style = st(14f, FontWeight.Bold, DC.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text((if (ar) a.formAr ?: a.formEn else a.formEn ?: a.formAr) ?: "", style = st(12f, FontWeight.Normal, DC.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (pricesOnPhone) Column(horizontalAlignment = Alignment.End) {
                    Text(egp(a.price, ar), style = st(15f, FontWeight.ExtraBold, DC.MintDark))
                    val (t, c) = when (a.availability) {
                        "available" -> (if (ar) "متوفر" else "Available") to DC.Green
                        null -> (if (ar) "التوفر غير معروف" else "Availability unknown") to DC.Muted
                        else -> (if (ar) "غير متوفر" else "Not available") to (if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFB91C1C))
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
    val dk = com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark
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

/** Cosmetic data shares the medicine hero layout without treating a pack as a strength. */
@Composable
private fun CosmeticSummaryCard(p: PackageDetail, name: String, ar: Boolean, dd: DdTokens) {
    val fields = cosmeticHeroFields(p, ar)
    val form = DosageForms.display(p.dosageFormShortEn, p.dosageFormShortAr, ar)
    DdHeroCard(
        model = DdHeroModel(
            name = name,
            priceNumber = ArNum.digitsOrNull(fields.priceNumber, ar),
            priceCurrency = if (ar) "ج.م" else "EGP",
            currencyLeads = ar,
            concentrations = emptyList(),
            selectedConcentration = 0,
            classes = emptyList(),
            ingredientLabel = if (ar) "المكونات" else "Ingredients",
            ingredients = fields.ingredients.map { it to null },
            unpairedStrength = null,
            routeLabel = "",
            route = null,
            formLabel = if (ar) "الشكل الدوائي" else "Dosage form",
            form = form,
            packLabel = fields.packDescription?.let { (if (ar) "العبوة: " else "Pack: ") + it },
            missingIngredients = if (fields.ingredients.isEmpty()) {
                if (ar) "الملف لا يذكر مكونات لهذا المستحضر." else "The file lists no ingredients for this product."
            } else null,
        ),
        formIcon = formStyleFor(p, form).icon,
        tokens = dd,
        onSelectConcentration = {},
        leadingVisual = {
            // No local product photo source. Keep the department glyph in the real no-photo state.
            ProductImageTile(bitmap = null, size = 40.dp, corner = 16.dp, tileColor = dd.brandInk.copy(alpha = 0.13f)) {
                PdIcon(PdIcons.Cosmetics, null, dd.brandInk, size = 22.dp)
            }
        },
    )
    Spacer(Modifier.height(14.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(DC.PanelMint).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(if (ar) "نبذة" else "About", style = st(13f, FontWeight.Bold, DC.Green))
        Text(
            if (ar) "لا يوجد وصف لهذا المستحضر في الكتالوج بعد. نعرض ما تجده الصيدليات ومنتجات نفس الماركة."
            else "The catalog has no description for this cosmetic yet. We show what the pharmacies carry and other products from the same brand.",
            style = st(13f, FontWeight.Normal, DC.Ink), maxLines = 10, overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun normPackSize(s: String?): String = s.orEmpty().lowercase().replace(" ", "")
