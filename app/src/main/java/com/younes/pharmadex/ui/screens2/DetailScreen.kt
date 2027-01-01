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

/**
 * The drug page's colours, read from the one app token table (30 Dec 2026) instead of a private navy
 * and mint copy. The names are the ones this screen's blocks were written with, so nothing else in the
 * file moved; what changed is that the page now draws the identity's obsidian, sky and emerald, and
 * follows the dark and glass themes with it.
 */
private class DcPalette {
    private val t: DdTokens get() = ddTokensNow()
    private val dark: Boolean get() = t.isDark
    val Page: Color get() = if (dark) Color(0xFF0B0D11) else Color(0xFFF6F7F9)
    val Card: Color get() = t.panel
    val Navy: Color get() = t.headerTop
    val Ink: Color get() = t.textPrimary
    val Muted: Color get() = t.textSecondary
    val Border: Color get() = t.divider
    val Soft: Color get() = t.recessed
    val Mint: Color get() = t.emerald
    val MintTint: Color get() = t.emeraldSurface
    val MintDark: Color get() = t.emerald
    val GoldBg: Color get() = t.accentLookalike.copy(alpha = 0.14f)
    val GoldText: Color get() = t.accentLookalike
    val Btn: Color get() = t.brand
    val OnBtn: Color get() = Color.White
    val Link: Color get() = t.brand
    val Cream: Color get() = t.accentLookalike.copy(alpha = 0.12f)
    val GoldIcon: Color get() = t.accentLookalike
    val Peri: Color get() = t.recessed
    val PeriTint: Color get() = t.textSecondary
    val PanelMint: Color get() = t.emeraldSurface
    val ChipMint: Color get() = t.emeraldSurface
    val Green: Color get() = t.brand
    val PriceMint: Color get() = t.priceText
}

private val DC: DcPalette get() = DcPalette()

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
        val company = companyInitialsOf(p.companyEn)
            ?: (if (ar) p.companyAr else p.companyEn)?.trim()?.takeIf { it.isNotBlank() }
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
    // At most three significant figures on a percentage, and never a figure rounded away (owner,
    // 24 Dec 2026): "0.004%" · "0.03%" · "0.5%" · "5%" · "12.5%" read exactly as the pack holds
    // them, and a long tail like "3.3333333%" prints "3.33%". A number small enough that three
    // figures would be zero keeps its own digits, so a real value is never shown as nothing. Only
    // percentages are touched: a dose in mg or ml is printed exactly as the pack wrote it, because
    // rounding an amount would misstate the product.
    tidy = Regex("""(\d+(?:\.\d+)?)(\s?%)""").replace(tidy) { m -> sigThree(m.groupValues[1]) + m.groupValues[2] }
    return tidy.takeIf { it.isNotBlank() && it.any { c -> c.isDigit() || c == '%' } }
}

/**
 * The same percentage at three significant figures at most, and never rounded to zero.
 *
 * "0.004%" is already one figure and is returned untouched; "3.3333333%" becomes "3.33%"; a figure
 * that would vanish keeps the digits the pack wrote. Only the written form changes, never the value.
 */
internal fun sigThree(token: String): String {
    val num = token.toBigDecimalOrNull() ?: return token
    if (num.signum() == 0 || num.precision() <= 3) return token
    val rounded = num.round(java.math.MathContext(3, java.math.RoundingMode.HALF_UP)).stripTrailingZeros()
    if (rounded.signum() == 0) return token
    return rounded.toPlainString()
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
    // A combination whose strength is one slash string with the unit printed once - "500/25 mg"
    // for paracetamol and diphenhydramine, "500/25/5 mg" for three ingredients - is split here so
    // each ingredient keeps its own number. A ratio such as "457 mg / 5 ml" is not that shape and
    // is left whole (QA round on 1.0.177, 26 Dec 2026: the card printed one chip for a combination
    // the 1.0.177 note said now shows every ingredient with its own strength).
    if (doses.size == 1 && enNames.size >= 2) {
        expandSlashStrength(doses[0], enNames.size)?.let { doses = it }
    }
    // A leading volume token ("1 ml + 30 mg + 60 mg + 100 mg") is the pack/ampoule volume, not a strength:
    // when it makes the counts off by exactly one, drop it and show the doses per that volume.
    var perVol: String? = null
    val volRe = Regex("(?i)^(\\d+(?:\\.\\d+)?)\\s*(ml|l)$")
    if (enNames.size >= 2 && doses.size == enNames.size + 1 && volRe.matches(doses[0].trim())) {
        perVol = doses[0].trim(); doses = doses.drop(1)
    }
    val loc = { d: String ->
        // The name is drawn on its own line above this chip, so the chip carries the amount only.
        val amount = strengthAmount(d) ?: d
        (if (perVol != null) "$amount / $perVol" else amount).let { x -> if (ar && arabicDigits) localizeDose(x) else x }
    }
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

/**
 * One slash string with the unit printed once ("500/25 mg") as one value per ingredient, in the
 * pack's own order. Null when the shape is a ratio ("457 mg / 5 ml", each part carrying its own
 * unit) or when the counts do not line up: nothing is paired that the pack did not pair.
 */
internal fun expandSlashStrength(dose: String, count: Int): List<String>? {
    val parts = dose.split("/").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size < 2 || parts.size != count) return null
    val bareNumber = Regex("^[0-9]+(?:[.,][0-9]+)?$")
    val head = parts.dropLast(1)
    if (!head.all { bareNumber.matches(it) }) return null
    val tail = Regex("^([0-9]+(?:[.,][0-9]+)?)\\s*(\\S.*)$").find(parts.last()) ?: return null
    val unit = tail.groupValues[2].trim()
    if (unit.isEmpty()) return null
    return (head + tail.groupValues[1]).map { (it + " " + unit).trim() }
}

/**
 * The active ingredients, one entry each.
 *
 * The pack writes them in several shapes: "A + B", "A, B", "A / B", and sometimes with a comma
 * inside a bracket ("Amoxicillin (as trihydrate), Clavulanic acid"). Only "+" used to split, so a
 * comma-written pair (Panadol Night's "Paracetamol, Diphenhydramine") counted as one ingredient and
 * its strength could not be paired at all (QA round 2 on 1.0.178, 26 Dec 2026). A separator inside
 * brackets does not split, and a slash only splits when it stands alone between spaces, so a ratio
 * such as "100 IU/ml" stays in one piece.
 */
private fun splitIngredients(blob: String?): List<String> {
    val raw = blob?.trim().orEmpty()
    if (raw.isEmpty()) return emptyList()
    val out = mutableListOf<String>()
    val cur = StringBuilder()
    var depth = 0
    for (i in raw.indices) {
        val c = raw[i]
        when {
            c == '(' || c == '[' -> { depth++; cur.append(c) }
            c == ')' || c == ']' -> { if (depth > 0) depth--; cur.append(c) }
            depth == 0 && (c == '+' || c == ',' || c == '\u060C') -> { out.add(cur.toString()); cur.clear() }
            depth == 0 && c == '/' && i > 0 && i + 1 < raw.length &&
                raw[i - 1].isWhitespace() && raw[i + 1].isWhitespace() -> { out.add(cur.toString()); cur.clear() }
            else -> cur.append(c)
        }
    }
    out.add(cur.toString())
    return out.map { it.trim() }.filter { it.isNotBlank() }
}

private fun strengthParts(p: PackageDetail): List<String> =
    dropBareVolumes(
        dropSaltEquivalents(
            cleanStrengthLine(p.nameStrengthEn).orEmpty().lines().flatMap { it.split('+') }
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
    // The unit spelled out in words is a unit too. A combination strength in the pack often reads
    // "1100 microgram + 99 mg": the abbreviation was worded for the screen and the spelled-out one
    // was left in English, so half the badge stayed English on an Arabic card (his note,
    // 31 Dec 2026: the strength's unit is written wrong). Longest forms first, so "microgram" is
    // worded before "gram" can look at it - the lookbehind already stops "gram" matching inside it,
    // but the order keeps that true if the patterns ever change.
    val units = listOf(
        "international\\s+units?" to "وحدة دولية",
        "micrograms?" to "ميكروجرام", "milligrams?" to "مجم", "millilitres?" to "مل",
        "milliliters?" to "مل", "kilograms?" to "كجم", "grams?" to "جم",
        "litres?" to "لتر", "liters?" to "لتر", "units?" to "وحدة دولية",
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
    // The Alternatives tile opens the one alternatives page, with this product already picked, so
    // the detail page and the page itself no longer show two different lists (owner, 24 Dec 2026).
    onAlternatives: (Long, String, String?, String?) -> Unit = { _, _, _, _ -> },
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
                try {
                    pid?.let {
                        com.younes.pharmadex.data.LocalDetail.detail(
                            localCtx, it, category, rowNo, if (isArabicView) "ar" else "en",
                        )
                    }
                } catch (e: Throwable) {
                    // A page that cannot be built is a fact about this product, not about the
                    // phone's connection: name the product and keep the exception, so the next
                    // device pass can say which one broke instead of reading a generic failure
                    // (round 3, 26 Dec 2026: Augmentin 156.25 showed "Database connection failed"
                    // while every other page on the same session opened).
                    android.util.Log.w("PdDetail", "detail failed for ${pid ?: rowNo}", e)
                    null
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
    // The dock floats over this page, so the page has to end above it: the leaflet pack row is the
    // last thing on the screen and it sat inside the dock's band, where a tap opened the Tools tab
    // instead of the download (QA round on 1.0.177, 26 Dec 2026).
    val dockInset = com.younes.pharmadex.ui.components.rememberDockInset()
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

            // One header, not two: the hero prints the category title itself, so the bar above it is
            // only drawn while there is no hero to draw (loading, error, a failed detail).
            if ((detailState as? Resource.Success) == null) {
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
                            // The reason the screen already holds, not a generic "database" line: a
                            // product that is not in the files on this phone is not a connection
                            // problem, and saying so sent the reader looking in the wrong place
                            // (round 3, 26 Dec 2026). No exception text ever reaches this line.
                            Text(
                                state.message?.takeIf { it.isNotBlank() } ?: dbFailureMessage(ar),
                                style = st(13f, FontWeight.Normal, DC.Muted),
                            )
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
                    // His ask, 23 Dec 2026: on the drug page the product's own pack shot takes the
                    // place the drawn dosage form holds, and tapping it opens the photo full screen.
                    // A product with no photo keeps the drawing exactly as it was.
                    val ddPhotoId = p.productId?.takeIf { it.isNotBlank() } ?: productId
                    val ddPhoto by produceState<android.graphics.Bitmap?>(null, ddPhotoId) {
                        value = if (ddPhotoId.isNullOrBlank()) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching {
                                    com.younes.pharmadex.data.ProductImageStore.forProduct(
                                        localCtx.applicationContext, ddPhotoId,
                                    )
                                }.getOrNull()
                            }
                    }
                    // B-04: every piece of state below belongs to ONE product, so it is keyed on that
                    // product's own identity. rowNo is 0 for a product that has no legacy id, and keying
                    // on it made two different products share one slot (one medicine's prices under
                    // another) while firing the legacy RPCs with rowNo 0.
                    val stateKey: Any = productId ?: "$category:$rowNo"
                    // What this product's price did since the previous pack version, from the history
                    // the phone keeps (his note, 31 Dec 2026). The id is the pack's own pd_med, which
                    // is what localId holds; a product with no recorded move draws nothing, so the
                    // first release after this one stays quiet instead of badging every card.
                    var priceMove by remember(stateKey) {
                        mutableStateOf<com.younes.pharmadex.data.PriceHistory.Change?>(null)
                    }
                    LaunchedEffect(stateKey, localId) {
                        val id = localId?.toLongOrNull()
                        priceMove = if (id == null) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { com.younes.pharmadex.data.PriceHistory.lastChange(localCtx, id) }
                                    .getOrNull()
                            }
                    }
                    val priceMoveText = priceMove?.let { c ->
                        val amount = egp(kotlin.math.abs(c.deltaEgp), ar)
                        when {
                            c.direction > 0 -> (if (ar) "ارتفع " else "up ") + amount
                            c.direction < 0 -> (if (ar) "نزل " else "down ") + amount
                            else -> null
                        }
                    }
                    // Both departments use the same hero, with different facts.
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
                    // The product's active substances, read once here: the drug page's ingredient card
                    // uses them and that card now sits outside the branch below, after the move (his
                    // note, 31 Dec 2026: the maker card goes above it). One read, not one per branch.
                    // A cosmetic reads its own field: the sheet lists its components the same way but
                    // carries no strength for any of them, so every row's dose stays null.
                    val ddRows = if (isCos) cosmeticHeroFields(p, ar).ingredients.map { it to null }
                        else ingredientRows(p, ar)
                    if (isCos) {
                        // A cosmetic opens exactly like a human medicine (his note, 31 Dec 2026, repeated
                        // on 1 Jan 2027: «خلي الكوزمو كله نفس تصميم الادويه الهيومان في تفاصيل الدوا»).
                        // The page used to start on the older obsidian hero, which is a different card
                        // with its own controls; it now takes the same three pieces the drug page takes
                        // - the white top bar, the sky band and the dark hero under it - and every slot
                        // a cosmetic does not have (strength, route, ATC group) stays empty exactly as
                        // the drug page leaves a missing fact empty.
                        DdDrugTopBar(
                            ar = ar,
                            title = headerTitle,
                            saved = isSavedNow,
                            onBack = onBack,
                            onSaved = toggleSaveAction,
                        )
                        val cosFields = cosmeticHeroFields(p, ar)
                        val cosForm = DosageForms.display(p.dosageFormShortEn, p.dosageFormShortAr, ar)
                        // The same "form · pack" line the drug hero carries, from the cosmetic's own
                        // two fields; whichever one the sheet does not carry is simply absent.
                        val cosFormLine = listOfNotNull(
                            cosForm?.takeIf { it.isNotBlank() },
                            cosFields.packDescription?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ").takeIf { it.isNotBlank() }
                        var cosPhotoOpen by remember(stateKey) { mutableStateOf(false) }
                        // One card: the band's bottom edge meets the hero's top instead of a seam, the
                        // same 24dp radius and the same shadow the drug page uses.
                        val cosCardShape = RoundedCornerShape(24.dp)
                        val cosAvail = availabilityStatus
                            ?.takeIf { it.isNotBlank() }
                            ?.let { availabilityLabel(it, ar) }
                            ?.takeIf { it.isNotBlank() }
                        Box(
                            Modifier
                                .padding(horizontal = 18.dp)
                                .fillMaxWidth()
                                .ddCardShadow(cosCardShape)
                                .clip(cosCardShape),
                        ) {
                            // No ATC group on a cosmetic, so the band carries the status alone - which
                            // is the same band the drug page draws for a medicine with no group.
                            DdDrugClassStrip(
                                atcDescription = null,
                                availabilityText = if (availabilityKnown(availabilityStatus)) cosAvail else null,
                                availabilityStatus = availabilityStatus,
                                underlap = 24.dp,
                            )
                            Column(Modifier.padding(top = 34.dp)) {
                                DdDrugHeroBlock(
                                    ar = ar,
                                    name = ddName,
                                    strengthLine = null,
                                    formLine = cosFormLine,
                                    priceNumber = ArNum.digitsOrNull(cosFields.priceNumber, ar),
                                    priceCurrency = if (ar) "ج.م" else "EGP",
                                    priceMoveText = priceMoveText,
                                    priceMoveUp = (priceMove?.direction ?: 0) > 0,
                                    packDrawable = com.younes.pharmadex.ui.components.DosageForm3dIcons.drawableFor(
                                        null,
                                        p.dosageFormShortEn,
                                        p.dosageFormShortAr,
                                        null,
                                        p.category,
                                    ),
                                    photo = ddPhoto,
                                    formIcon = formStyleFor(p, cosForm).icon,
                                    onOpenPhoto = { cosPhotoOpen = true },
                                )
                            }
                        }
                        if (cosPhotoOpen && ddPhoto != null) {
                            ProductPhotoPreview(ddPhoto!!, ddPhotoId, ar) { cosPhotoOpen = false }
                        }
                    } else {
                        // The hero badge sits right beside the trade name, so it carries the amount
                        // and unit only: "500 mg" / "500 مجم", never the substance name again.
                        val ddConc = strengthParts(p).map { t ->
                            val amount = strengthAmount(t) ?: t
                            if (ar) localizeDose(amount) else amount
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

                        // His white chrome: the top bar, then the class strip on the hero's shoulders. The hero
                        // gives up its own back row and status-bar padding to them.
                        DdDrugTopBar(
                            ar = ar,
                            title = headerTitle,
                            saved = isSavedNow,
                            onBack = onBack,
                            onSaved = toggleSaveAction,
                        )
                        // His mock, block 1: the class strip, then the dark hero card starting where the
                        // strip ends (the strip's bottom edge sits behind the card's top corners), then
                        // the ingredient card. The strip is the chrome file's; the two blocks below it
                        // are DdDrugBlocks.kt.
                        val heroPrice = ArNum.digitsOrNull((p.priceEgp ?: p.finalPrice)?.let { priceDisplay(it.toString()) ?: it.toString() } ?: f.priceNum?.let { priceDisplay(it) ?: it }, ar)
                        // The hero no longer names the company at all (his note, 31 Dec 2026: "take
                        // the company's name off the card that carries the drug's name"): it sits on
                        // the line above the trade name and the company card right below the hero
                        // already says it, so the hero keeps the name, the strength, the pack line
                        // and the price, and nothing else.
                        val heroFormLine = listOfNotNull(
                            f.form?.takeIf { it.isNotBlank() },
                            heroPack?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ").takeIf { it.isNotBlank() }
                        var heroPhotoOpen by remember(stateKey) { mutableStateOf(false) }
                        // The strip and the hero body are one card: one 20dp radius all round, one
                        // shadow, and the strip's bottom edge meeting the body instead of a seam
                        // (his defect, 30 Dec 2026: the top card read as cut off).
                        val heroCardShape = RoundedCornerShape(24.dp)
                        // The ATC line the pack carries: the code and its group joined by LocalDetail.
                        // It is split here because the band draws them as two cells of one row, and
                        // the band is what replaced the company name at the top (his note, 31 Dec
                        // 2026). A product with no ATC line keeps the band off entirely.
                        val heroAtc = (if (ar) p.atcAr else p.atcEn)?.trim()?.takeIf { it.isNotBlank() }
                            ?: (if (ar) p.atcEn else p.atcAr)?.trim()?.takeIf { it.isNotBlank() }
                        // Only the group goes in the band now: he took the ATC code out of that row
                        // on 31 Dec 2026 and left the description, which is what let the description
                        // step back up to 11sp. The code still appears further down the page, in the
                        // ATC line of the sections block, and that is deliberately untouched.
                        val heroAtcGroup = heroAtc?.substringAfter(" - ", "")?.trim()?.takeIf { it.isNotBlank() }
                        // The band and the dark card are one card: one clip, one shadow, and the
                        // band's cyan covers the card's own top instead of sitting behind rounded
                        // corners as a second shape (his correction, 31 Dec 2026: the band keeps no
                        // rounded edge of its own and covers the coloured card's background). The
                        // card's one clip is what rounds the top, and the row inside the band is
                        // measured for exactly this width - see the note in DdDrugClassStrip.
                        Box(
                            Modifier
                                .padding(horizontal = 18.dp)
                                .fillMaxWidth()
                                .ddCardShadow(heroCardShape)
                                .clip(heroCardShape),
                        ) {
                            // The band draws on every product, group or no group (his note, 31 Dec
                            // 2026: «خليه سواء فيه او مفيش»). Without a group the row carries the
                            // status alone; with neither it is still the card's sky head, which is
                            // what the page is designed around.
                            DdDrugClassStrip(
                                atcDescription = heroAtcGroup,
                                // Only a recorded status: "لا توجد بيانات" in the band would be a
                                // panel whose whole content is the absence of data, which he does
                                // not want drawn.
                                availabilityText = if (availabilityKnown(availabilityStatus)) heroAvail else null,
                                availabilityStatus = availabilityStatus,
                                // The band runs 24dp down behind the card's rounded shoulders, so
                                // the sky shows there instead of the page.
                                underlap = 24.dp,
                            )
                            // Pushed down by the band's own 34dp, which is the band's whole height
                            // and is always there now: the card's body starts where the band's
                            // straight bottom edge ends.
                            Column(Modifier.padding(top = 34.dp)) {
                            DdDrugHeroBlock(
                                ar = ar,
                                name = ddName,
                                strengthLine = ddConc.firstOrNull(),
                                formLine = heroFormLine,
                                priceNumber = heroPrice,
                                priceCurrency = if (ar) "ج.م" else "EGP",
                                priceMoveText = priceMoveText,
                                priceMoveUp = (priceMove?.direction ?: 0) > 0,
                                packDrawable = com.younes.pharmadex.ui.components.DosageForm3dIcons.drawableFor(
                                    null,
                                    p.dosageFormShortEn,
                                    p.dosageFormShortAr,
                                    f.route,
                                    p.category,
                                ),
                                photo = ddPhoto,
                                formIcon = formStyleFor(p, f.form).icon,
                                onOpenPhoto = { heroPhotoOpen = true },
                            )
                            }
                        }
                        if (heroPhotoOpen && ddPhoto != null) {
                            ProductPhotoPreview(ddPhoto!!, ddPhotoId, ar) { heroPhotoOpen = false }
                        }
                    }

                    // The company card, directly under the hero and above the active-substance card
                    // (his note, 31 Dec 2026: the maker goes above what the product is made of, not
                    // under it). It used to be drawn far down the page with the claims.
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
                        // 14dp, the gap the active-substance card took from the hero, so the card
                        // rhythm under the hero is unchanged by the move.
                        Box(Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp)) {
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

                    // Block 2: the active ingredient card, now under the company card (his note,
                    // 31 Dec 2026: the maker sits above what the product is made of). Every department
                    // draws it: a cosmetic's components are the same card under their own label, which
                    // is what «نفس تصميم الأدوية البشرية» means for this block, and it replaces the
                    // separate card the cosmetic branch used to draw for itself.
                    DdDrugIngredientBlock(
                        ar = ar,
                        label = when {
                            isCos -> if (ar) "المكونات" else "Ingredients"
                            ddRows.size > 1 -> if (ar) "المواد الفعالة" else "Active ingredients"
                            else -> if (ar) "المادة الفعالة" else "Active ingredient"
                        },
                        ingredients = ddRows,
                        // A cosmetic's sheet carries no strength for its components, so there is
                        // nothing to un-pair; the drug page's line stays exactly as it was.
                        unpairedStrength = if (isCos) null else unpairedStrengthLine(p, ar),
                        modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp),
                    )

                    // The sheet's own legal classification, in his own card, under the company card
                    // and above the four quick tools. Nothing is drawn when the pack is absent or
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
                    // The same counts map the alternatives page computes, so the tile and the list
                    // behind it can never print two different numbers for the same question.
                    var altCounts by remember(stateKey) { mutableStateOf<Map<com.younes.pharmadex.data.LocalDetail.AltClass, Int>?>(null) }
                    // Same ingredient at another strength: only filled when the exact-strength query has nothing.
                    var altsSame by remember(stateKey) { mutableStateOf<List<CloudCatalogRepository.AltRow>>(emptyList()) }
                    LaunchedEffect(stateKey, p.category, localId) {
                        val (rows, prices) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                            val r = pid?.let { com.younes.pharmadex.data.LocalDetail.altRows(localCtx, it, p.category) }
                            val ph = pid?.let { com.younes.pharmadex.data.LocalDetail.pharmacyPrices(localCtx, it, arabic) } ?: emptyList()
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
                    LaunchedEffect(stateKey, p.category, localId) {
                        val pid = localId ?: p.productId?.takeIf { it.isNotBlank() }
                        altCounts = if (pid == null) null else
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.pharmadex.data.LocalDetail.altCounts(localCtx, pid, p.category)
                            }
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
                        // A cosmetics product with no same-brand rows has nothing to open behind the
                        // tile: it read "No same-brand results" and led to an empty sheet, which is
                        // the panel of "no data" he does not want drawn (QA round on 1.0.119,
                        // 24 Dec 2026).
                        // Medicines only: a cosmetic or a device has no alternatives, and the tile
                        // used to fall back to "Same brand" for them, which is a different question
                        // wearing the same label (owner's decision through main, 26 Dec 2026).
                        if (isDrugDept) add(DdTool(
                            title = if (isCos) (if (ar) "من نفس الماركة" else "Same brand") else (if (ar) "البدائل" else "Alternatives"),
                            // The number is the one the alternatives page opens on: the same counts
                            // map, lifted into LocalDetail.altCounts, so the tile cannot disagree with
                            // the list behind it.
                            sub = run {
                                val same = altCounts?.get(com.younes.pharmadex.data.LocalDetail.AltClass.COMBINATION)
                                when {
                                    altsFailed -> if (ar) "لم نتمكن من التحقق الآن" else "Couldn't check now"
                                    same != null && same > 0 -> similarCompositionCount(same, ar)
                                    same != null && isCos -> if (ar) "لا توجد نتائج من العلامة نفسها" else "No same-brand results"
                                    same != null -> if (ar) "لا توجد مشابهات" else "No similar medicines"
                                    altsSame.isNotEmpty() -> similarCount(altsSame.size, sameStrength = false, ar = ar)
                                    else -> if (ar) "من نفس المادة الفعالة" else "Same active ingredient"
                                }
                            },
                            accent = dd.accentAlternatives,
                            icon = DdArrowLeftRightIcon,
                        ) { onAlternatives(rowNo, p.category, productId, p.tradeNameEn) })
                        // Availability is drawn only when the prices pack records a status for this
                        // product: "No data recorded" was a tile with nothing behind it (QA round
                        // on 1.0.119, 24 Dec 2026).
                        if (availabilityKnown(availabilityStatus)) add(DdTool(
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
                                // The screen behind this tile counts partner substances, so this tile
                                // names its own measure instead of a bare number that disagreed with
                                // the other one (main, 26 Dec 2026: two different measures, each must
                                // say which it is).
                                interactionPairs != null -> if (ar) "${interactionPairs} زوج مسجّل" else "${interactionPairs} pairs recorded"
                                else -> if (ar) "فحص الأمان" else "Safety check"
                            },
                            accent = dd.accentInteractions,
                            icon = DdShieldAlertIcon,
                        ) { onInteractions(rowNo, p.tradeNameEn) })
                    }
                    // Block 3: the price comparison. Every figure is read - the product's own price and
                    // the alternatives' prices the page already loaded, each with the name the pack
                    // gives it - and the block is not drawn when there are fewer than two of them.
                    val altPriceRows = alts.orEmpty().mapNotNull { row ->
                        val price = row.price ?: return@mapNotNull null
                        if (price <= 0.0) null
                        else ((if (ar) row.nameAr ?: row.nameEn else row.nameEn ?: row.nameAr) to price)
                    }
                    val ownPriceValue = (p.priceEgp ?: p.finalPrice)
                        ?: f.priceNum?.let { priceDisplay(it) }?.toDoubleOrNull()
                    val dearestAlt = altPriceRows.maxOfOrNull { it.second }
                    DdDrugPriceCompareBlock(
                        ar = ar,
                        rows = altPriceRows + listOfNotNull(
                            ownPriceValue?.takeIf { it > 0.0 }?.let { ddName to it }
                        ),
                        modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp),
                        // The card opens the similar-products comparison the app already has: the
                        // alternatives list, where every similar carries its own recorded price and
                        // can be ordered cheapest first (his ask, 30 Dec 2026).
                        onClick = { onAlternatives(rowNo, p.category, productId, p.tradeNameEn) },
                    )
                    Box(Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 16.dp)) {
                        DdToolsGrid(ddTools, dd, neutralFrame = true)
                    }

                    // ===== 2-TAB SEGMENTED SWITCHER: Leaflet (N) | Manufacturer & Info (no quick-jump chips) =====
                    val sections = remember(p, ar) {
                        p.buildClinicalSections().filter {
                            it.key != "product_id" && it.key != "eda_registration" && it.hasContent &&
                                (!isCos || (it.key != "composition" && it.key != "active_ingredients")) &&
                                sectionBeyondHeader(it, ar, f, p)
                        }
                    }
                    // Block 5: one card for the whole leaflet - three tabs, the A+ / A- controls and the
                    // paragraphs open. It replaces the three accordions and the Leaflet / Manufacturer
                    // switcher; the manufacturer card keeps its own block below.
                    DdDrugLeafletCard(
                        ar = ar,
                        productKey = localId ?: p.productId ?: "$category:$rowNo",
                        atcLine = sections.firstOrNull { it.key == "atc" }
                            ?.let { sec -> (if (ar) sec.contentAr else sec.contentEn)?.takeIf { it.isNotBlank() } }
                            ?.let { line -> "ATC · " + line },
                        doseBody = sections.firstOrNull { it.key == "dosage" }
                            ?.let { sec -> (if (ar) sec.contentAr else sec.contentEn)?.takeIf { it.isNotBlank() } },
                        leaflet = sections.filter { it.key != "dosage" && it.key != "atc" }.mapNotNull { sec ->
                            val body = (if (ar) sec.contentAr else sec.contentEn)?.takeIf { it.isNotBlank() }
                                ?: return@mapNotNull null
                            DdLeafletSection(
                                key = sec.key,
                                heading = if (ar) sec.labelAr else sec.labelEn,
                                body = body,
                            )
                        },
                        modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 14.dp),
                    )
                    // Block 6: the savings banner, from the two figures the page already read.
                    DdDrugSavingsBanner(
                        ar = ar,
                        saving = dearestAlt?.let { top -> ownPriceValue?.let { own -> top - own } },
                        dearest = dearestAlt,
                        modifier = Modifier.padding(start = PdSpace.ScreenPadding, end = PdSpace.ScreenPadding, top = 12.dp),
                    )
                    // The claims: kept as they were, under the leaflet card.
                    run {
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
                        // A product with no leaflet draws nothing at all. A panel that only says
                        // "there is nothing here" is not content (his rule, 23 Dec 2026); the two
                        // states above stay because each carries the button that fixes it.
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
                    PackPricesCard(p.productId, ar, if (ar) p.tradeNameAr else p.tradeNameEn)
                    // TEMPORARY: the community host is keyed by "DR" + (1000000 + the old row number), so a
                    // product with no old id has no key there and the card is hidden rather than shown
                    // under a guessed one. The community is being rebuilt fresh on Vercel with accounts,
                    // and when that lands posts and ratings key on product_id and this DR scheme dies with
                    // the old host. Do not build anything new on it.
                    if (category == "drugs" && rowNo > 0) DrugCommunitySection(rowNo, ar, onSignIn)
                    Spacer(Modifier.height(40.dp + dockInset))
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
/** The rating card, on the same token table as the rest of the page (30 Dec 2026). */
private class RcPalette {
    private val t: DdTokens get() = ddTokensNow()
    private val dark: Boolean get() = t.isDark
    val Ink: Color get() = t.textPrimary
    val Muted: Color get() = t.textSecondary
    val Body: Color get() = t.textSecondary
    val Rule: Color get() = t.divider
    val Fill: Color get() = t.brand
    val StarOn: Color get() = t.accentLookalike
    val StarOff: Color get() = t.recessedBorder
    val Avatar: Color get() = t.recessed
    val Dash: Color get() = t.textSecondary
    val BtnOffBg: Color get() = t.recessed
    val BtnOffText: Color get() = t.textSecondary
    val BtnOnBg: Color get() = t.brand
    val BtnOnText: Color get() = Color.White
    val Field: Color get() = t.panel
    val FieldBorder: Color get() = t.recessedBorder
    val Placeholder: Color get() = t.textSecondary
}

private val RC: RcPalette get() = RcPalette()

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
        // "No ratings yet" is the header's whole content when nothing is rated, so the header is
        // not drawn in that case; the card under it (rate this, or the guest prompt) still is
        // (QA round on 1.0.119, 24 Dec 2026).
        if (count > 0 || ratingsFailed) {
            DdReviewsHeader(
                ar = ar,
                countLabel = if (ratingsFailed) (if (ar) "لم نتمكن من تحميل التقييمات" else "Couldn't load ratings")
                             else (if (ar) "$count تقييم" else "$count ratings"),
                tokens = dd,
            )
        }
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
    // The other direction, and it had no marker at all: in the English screen a section with no
    // English text shows the Arabic body, and the reader had no way to tell that what he is reading
    // is the pack's original wording rather than a translation (QA round 3, 26 Dec 2026). The
    // marker is a line above the body, the same shape the interaction list uses, not a chip on the
    // header - the owner asked for the header chip to go on 16 Dec 2026.
    val fellBackToArabic = !ar && sec.contentEn.isNullOrBlank() && !sec.contentAr.isNullOrBlank()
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
                if (fellBackToArabic) {
                    Text(
                        if (ar) "النص الأصلي (عربي)" else "Original text (Arabic)",
                        style = ddSt(10.5f, FontWeight.Bold, dd.textSecondary),
                    )
                    Spacer(Modifier.height(6.dp))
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

/**
 * The heading rule itself lives in the data layer (data/LeafletHeadings.kt), because the leaflet's
 * line-merge step needs the same answer: a heading must not be glued to the paragraph under it.
 */
internal fun looksLikeHeading(t: String, prev: String? = null): Boolean =
    com.younes.pharmadex.data.looksLikeHeading(t, prev)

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
/**
 * The alternatives count in the wording of the classification the alternatives page opens on (same
 * composition), so the tile and the page's own list say the same thing about the same number.
 */
private fun similarCompositionCount(n: Int, ar: Boolean): String = if (ar) {
    when (n) {
        1 -> "منتج واحد بنفس التركيب"
        2 -> "منتجان بنفس التركيب"
        else -> "$n منتجات بنفس التركيب"
    }
} else when (n) {
    1 -> "1 with the same composition"
    else -> "$n with the same composition"
}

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
/**
 * True when a price-sheet pack description names a *different* product than the one on the page.
 *
 * The sheet attaches pack 19999 to Panadol and describes it "Panadol Advance 500 Mg 24 Tab", so the
 * page printed another product's pack as its own (QA round on 1.0.119, 24 Dec 2026). The test is
 * the name as a word prefix: when the description continues past the product's own name with
 * another word that is neither a size nor a dosage form, it is naming a different product.
 */
internal fun namesAnotherProduct(productName: String?, description: String?): Boolean {
    val nt = packTokens(productName)
    val dt = packTokens(description)
    if (nt.isEmpty() || dt.size < nt.size) return false
    for (i in nt.indices) if (dt[i] != nt[i]) return false
    val next = dt.getOrNull(nt.size) ?: return false
    return next.first().isLetter() && next !in packFormWords
}

private fun packTokens(s: String?): List<String> =
    (s ?: "").lowercase(java.util.Locale.US)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotBlank() }

/** Sizes and dosage forms: a word after the name that is one of these is still this product. */
private val packFormWords = setOf(
    "tab", "tabs", "tablet", "tablets", "fctab", "fctabs", "fc", "cap", "caps", "capsule",
    "capsules", "syrup", "susp", "suspension", "sachet", "sachets", "supp", "suppository",
    "suppositories", "cream", "gel", "drops", "drop", "ml", "mg", "g", "gm", "iu", "vial",
    "amp", "ampoule", "pen", "inhaler", "spray", "solution", "emulsion", "emul", "powder",
    "granules", "eff", "effervescent", "x",
)

@Composable
private fun PackPricesCard(productId: String?, ar: Boolean, productName: String? = null) {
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
    // The owner's price sheet carries at least one row whose description names a different product
    // of the same family (pack 19999 is attached to Panadol but describes "Panadol Advance 24 Tab"),
    // and the block printed it as this product's own pack (QA round on 1.0.119, 24 Dec 2026). A
    // description that continues past this product's name with another word - not a size or a form -
    // names another product, so it is not shown here.
    val named = rows.filterNot { pk -> namesAnotherProduct(productName, pk.descriptionEn ?: pk.descriptionAr) }
    if (named.isEmpty()) return
    val ordered = named.map { pk ->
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

private fun normPackSize(s: String?): String = s.orEmpty().lowercase().replace(" ", "")
