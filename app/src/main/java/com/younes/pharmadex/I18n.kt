package com.younes.pharmadex

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * A date with the month name in the app's language and the numbers Western.
 *
 * Formatting a pattern through Locale("ar") prints the day and the year in Arabic-Indic digits, which
 * is where a whole second set of numerals came from: the screens were already passing their figures
 * through ArNum, and the dates quietly printed ١٢ anyway. Numerals are Western in both languages (Moa,
 * 10 Dec). Each token is formatted through the locale that owns it - month and weekday names through
 * the app's language, everything numeric through Locale.US - so ديسمبر stays Arabic while 12 does not
 * become ١٢.
 */
object DateText {
    fun format(epochMillis: Long, pattern: String, arabic: Boolean, zone: java.util.TimeZone? = null): String {
        if (!arabic) return formatWith(epochMillis, pattern, Locale.US, zone)
        val arabicLocale = Locale("ar")
        val sb = StringBuilder(pattern.length + 8)
        var i = 0
        var quoted = false
        while (i < pattern.length) {
            val c = pattern[i]
            if (c == '\'') {
                if (i + 1 < pattern.length && pattern[i + 1] == '\'') {
                    sb.append('\'')
                    i += 2
                } else {
                    quoted = !quoted
                    i++
                }
                continue
            }
            if (!quoted && (c in 'A'..'Z' || c in 'a'..'z')) {
                var j = i
                while (j < pattern.length && pattern[j] == c) j++
                val token = pattern.substring(i, j)
                val isWord = ((c == 'M' || c == 'L') && token.length >= 3) || c == 'E' || c == 'a'
                sb.append(formatWith(epochMillis, token, if (isWord) arabicLocale else Locale.US, zone))
                i = j
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun formatWith(epochMillis: Long, pattern: String, locale: Locale, zone: java.util.TimeZone?): String =
        SimpleDateFormat(pattern, locale).apply { if (zone != null) timeZone = zone }.format(Date(epochMillis))
}

enum class AppLanguage(val raw: String) {
    ENGLISH("english"), ARABIC("arabic"), BOTH("both");
    val isRTL: Boolean get() = this == ARABIC
    companion object {
        // A device that still has the old mixed state saved lands on English, never on a mixed screen.
        fun from(raw: String?): AppLanguage = entries.firstOrNull { it.raw == raw && it != BOTH } ?: ENGLISH
    }
}

private val Context.dataStore by preferencesDataStore(name = "pd_settings")

object AppSettings {
    var language by mutableStateOf(AppLanguage.ENGLISH)
    var showUnverified by mutableStateOf(false)
    /** Presence: the Settings switch. On by default, so nobody's behaviour changes until they choose. */
    var onlineStatus by mutableStateOf(true)
    /** "Remember me": when false the session is cleared at the next cold start. Default true. */
    var rememberMe by mutableStateOf(true)

    private var store: android.content.SharedPreferences? = null

    fun init(context: Context) {
        val d = context.getSharedPreferences("pd_settings", Context.MODE_PRIVATE)
        store = d
        // A phone with no saved choice follows its own language, so an Arabic phone opens in
        // Arabic instead of English; a saved choice always wins after that (Moa, 20 Dec 2026).
        language = if (d.contains("pd_language")) AppLanguage.from(d.getString("pd_language", null))
        else if (java.util.Locale.getDefault().language.equals("ar", true)) AppLanguage.ARABIC
        else AppLanguage.ENGLISH
        // Frozen spec 4.11: "Show unverified content" default OFF.
        showUnverified = if (d.contains("pd_show_unverified")) d.getBoolean("pd_show_unverified", false) else false
        onlineStatus = if (d.contains("pd_online_status")) d.getBoolean("pd_online_status", true) else true
        rememberMe = if (d.contains("pd_remember_me")) d.getBoolean("pd_remember_me", true) else true
    }

    fun updateLanguage(l: AppLanguage) { language = l; store?.edit()?.putString("pd_language", l.raw)?.apply() }
    fun updateShowUnverified(v: Boolean) { showUnverified = v; store?.edit()?.putBoolean("pd_show_unverified", v)?.apply() }
    fun updateOnlineStatus(v: Boolean) { onlineStatus = v; store?.edit()?.putBoolean("pd_online_status", v)?.apply() }
    /** Written at a successful sign-in, from the checkbox at that moment: a toggle alone changes nothing. */
    fun updateRememberMe(v: Boolean) { rememberMe = v; store?.edit()?.putBoolean("pd_remember_me", v)?.apply() }

    /**
     * A context whose resources resolve in the app's own language.
     *
     * The in-app language is a setting, not the device's locale, and until now only the Compose tree
     * honoured it: AppRoot wraps LocalContext for stringResource. Everything outside Compose - the
     * notification builder reached from an alarm receiver, the PDF generator, any worker - held a
     * context that still carried the phone's locale, so a phone set to English drew English
     * notifications and an English report for a user who had chosen Arabic. This reads the stored
     * setting directly rather than through [language], so it is correct before init() has run, which
     * is what attachBaseContext needs.
     */
    fun localized(context: android.content.Context): android.content.Context {
        val stored = context.getSharedPreferences("pd_settings", android.content.Context.MODE_PRIVATE)
            .getString("pd_language", null)
        return localizedFor(context, AppLanguage.from(stored) == AppLanguage.ARABIC)
    }

    /**
     * The same, when the caller already knows the language it is drawing in.
     *
     * The report carries one `arabic` flag and every word on it has to follow that flag. Resolving
     * its labels through [localized] instead let the document disagree with itself: a device run drew
     * an Arabic page whose status column said "Taken" and whose instruction said "After meals",
     * because the copy came from the flag while the labels came from the stored setting. One flag,
     * one decision.
     */
    fun localizedFor(context: android.content.Context, arabic: Boolean): android.content.Context {
        val cfg = android.content.res.Configuration(context.resources.configuration)
        cfg.setLocale(if (arabic) java.util.Locale("ar") else java.util.Locale.ENGLISH)
        return context.createConfigurationContext(cfg)
    }

    fun num(value: Double, maxFraction: Int = 1): String {
        // Numerals are Western in every language: Moa, 10 Dec 2026, "خلي كله 1235". This function and
        // time() below are the only two places allowed to decide a numeral; a screen that builds its
        // own digit string is how the convention drifts.
        val f = NumberFormat.getNumberInstance(Locale.US)
        f.maximumFractionDigits = maxFraction
        f.minimumFractionDigits = 0
        return f.format(value)
    }
    fun num(value: Int): String = num(value.toDouble(), 0)

    /**
     * A clock time in the app's own conventions, which for Arabic is what the reminder screens have
     * always shown: Locale("ar") digits and the Arabic marker from the same locale, marker after the
     * time in reading order. The English label is isolated as one unit, because a right-to-left line
     * carrying Latin digits otherwise lays out "08:00 AM" as "AM 08:00", with the marker in front of
     * the time it belongs to. The Arabic label needs no isolate: the right-to-left line already puts
     * the marker after the time.
     */
    fun time(epochMillis: Long, arabic: Boolean, pattern: String = "hh:mm"): String {
        // Western digits in both languages (Moa, 10 Dec 2026); only the marker is localised, so the
        // two pieces are formatted from two locales rather than one.
        val digits = SimpleDateFormat(pattern, Locale.US).format(Date(epochMillis))
        val marker = SimpleDateFormat("a", if (arabic) Locale("ar", "EG") else Locale.ENGLISH)
            .format(Date(epochMillis))
        // A no-break space: the label is two pieces joined here, and on a narrow row a plain space
        // would let the marker wrap away from the time it belongs to. It cannot cause a wrap.
        val label = digits + "\u00A0" + marker
        return if (arabic) rtlRun(label) else ltrRun(label)
    }
}

/**
 * A run that must keep its own left-to-right order inside an Arabic line.
 *
 * A measure like "457 mg / 5 ml" is Latin and digits, so a right-to-left paragraph reorders it:
 * the number jumps to the end ("mg / 5 ml 457"). The isolate is what holds the run together; it is
 * the same guard the details page applies to a strength, and the reason the time already carries one.
 */
fun ltrRun(s: String): String = "\u2066" + s + "\u2069"

/** A run that must keep its own right-to-left order (e.g. Arabic number + Arabic unit "500 مجم" or "457 مجم/5 مل"). */
fun rtlRun(s: String): String = "\u2067" + s + "\u2069"

/**
 * Does this text carry Arabic letters at all? A catalogue column can hold English in both of its
 * columns ("Oral suspension" as the Arabic form, 127 products), and English is not an Arabic name:
 * screens use this to tell a real Arabic value from a copied Latin one (owner, 16 Dec 2026).
 */
fun hasArabicLetters(s: String?): Boolean = s != null && s.any { it in '\u0600'..'\u06FF' }

// A unit word a number can be followed by, in either script. Longest first: "gm" before "g".
private const val NUM_UNIT = "mcg|µg|mg|gm|kg|ml|iu|meq|mmol|unit|g|l|%|ميكروجرام|وحدة دولية|مجم|كجم|مل|جم|لتر"
private val NUM_RUN = Regex(
    "\\d+(?:[.,]\\d+)?(?:\\s*(?:$NUM_UNIT)(?![A-Za-z]))?" +
        "(?:\\s*(?:/|\\+|×)\\s*\\d+(?:[.,]\\d+)?(?:\\s*(?:$NUM_UNIT)(?![A-Za-z]))?)*",
    RegexOption.IGNORE_CASE
)

/**
 * Every number-and-unit run in a mixed line, isolated as its own left-to-right run.
 *
 * In an Arabic paragraph a bare number is a weak run and the unit is an Arabic word, so "457 مجم/5 مل"
 * reorders around the slash and the digits land on the wrong side of the unit - a pharmacist reads the
 * dose backwards, or reads "5 مل" where "457 مجم" belongs (owner, 16 Dec 2026, Augmentin). Wrapping
 * each run in LRI...PDI fixes the order without changing the data or the wording. This is the one
 * place a screen may pass a mixed line through; do not rewrite the string into a different shape.
 */
fun isolateNumbers(s: String): String = NUM_RUN.replace(s) { m ->
    // Arabic-unit runs like "500 مجم" or "457 مجم/5 مل" must use Right-to-Left Isolate (RLI)
    // so Arabic readers read number -> unit -> slash -> number -> unit in natural RTL order.
    // Latin-unit or pure-numeric runs use Left-to-Right Isolate (LRI) so decimals/units stay intact.
    if (hasArabicLetters(m.value)) rtlRun(m.value) else ltrRun(m.value)
}

/** A number and a unit that keep their order, whichever script the unit is written in. */
fun ltrAmount(amount: String, unit: String): String =
    when {
        unit.any { it.code in 65..90 || it.code in 97..122 } -> ltrRun("$amount\u00A0$unit")
        hasArabicLetters(unit) -> rtlRun("$amount\u00A0$unit")
        else -> ltrRun(amount) + " " + unit
    }

object L10n {
    fun t(key: String, lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> en[key] ?: key
        AppLanguage.ARABIC -> ar[key] ?: en[key] ?: key
        AppLanguage.BOTH -> {
            val e = en[key] ?: key
            val a = ar[key]
            if (a != null && a != e) "$e · $a" else e
        }
    }

    fun pair(key: String, lang: AppLanguage): Pair<String, String?> = when (lang) {
        AppLanguage.ENGLISH -> (en[key] ?: key) to null
        AppLanguage.ARABIC -> (ar[key] ?: en[key] ?: key) to null
        AppLanguage.BOTH -> (en[key] ?: key) to ar[key]
    }

    val en: Map<String, String> = mapOf(
        "tab_search" to "Search", "tab_dose" to "Dose", "tab_interact" to "Interact", "tab_offers" to "Offers", "tab_more" to "More",
        "home_title" to "What are you dispensing?",
        "search_placeholder" to "Brand, generic or Arabic name",
        "quick_tools" to "QUICK TOOLS", "recent" to "RECENT",
        "tool_dose" to "Dose calc", "tool_interactions" to "Interactions", "tool_lasa" to "LASA alerts",
        "tool_alternatives" to "Alternatives", "tool_controlled" to "Controlled", "tool_storage" to "Storage",
        "tool_lookalike" to "Look-alike names",
        "chip_all" to "All", "chip_brand" to "Brand", "chip_ingredient" to "Active ingredient", "chip_company" to "Company",
        "section_ingredient" to "ACTIVE INGREDIENT", "section_products" to "PRODUCTS",
        "search_footer" to "Search matches brand, generic and Arabic names in one index, including machine transliterations. Provisional and machine-generated entries are tagged.",
        "tab_overview" to "Overview", "tab_dosing" to "Dosing", "tab_safety" to "Safety", "tab_interactions" to "Interactions", "tab_storage" to "Storage",
        "view_offers" to "View offers for this item",
        "no_equivalents" to "No verified equivalents. Same-ingredient / same-strength / same-form matching is not validated yet, so nothing is listed as interchangeable.",
        "dose_title" to "Dose calculator",
        "dose_off_title" to "Calculator is off",
        "dose_off_body" to "There are no reviewed dosing rules in the catalog. This calculator runs only on reviewed rules, shows the calculation steps and enforces the daily maximum. Until a reviewed rule exists, it stays off.",
        "interact_title" to "Interaction checker",
        "add" to "Add", "pairs_checked" to "PAIRS CHECKED",
        "none_listed" to "NONE LISTED",
        "none_listed_body" to "No interaction found in our sources. This does not prove the pair is safe.",
        "ddinter_notice" to "DDInter severity category only. Machine-extracted, NOT reviewed by a pharmacist. No mechanism or recommendation text. Absence of a row does not mean no interaction.",
        "lasa_title" to "Look-alike, sound-alike",
        "lasa_sub" to "Two items with similar names",
        "you_searched" to "YOU SEARCHED", "easily_confused" to "EASILY CONFUSED WITH",
        "lasa_candidate_notice" to "Candidate pair from name similarity only. Not confirmed against any safe-practice list. Not a clinical judgement.",
        "checked_right" to "I checked, this is the right item",
        "compare_both" to "Compare both drugs",
        "offers_title" to "Discount offers",
        "offers_notice" to "Partial snapshot, 30-31 Oct 2026. Prices are shown as displayed by the source: no currency, and dates carry no year.",
        "offers_footer" to "Store names appear as shortened by the source.",
        "offers_zero_note" to "offers with price 0 are excluded from this list.",
        "all_governorates" to "All governorates", "highest_discount" to "Highest discount",
        "more_title" to "Language and data",
        "language" to "LANGUAGE", "arabic_indic" to "Arabic-Indic numerals (١٢٣)",
        "verification_status" to "VERIFICATION STATUS",
        "vs_no_source" to "No source", "vs_machine" to "Machine-extracted", "vs_reviewed" to "Reviewed", "vs_verified" to "Verified by pharmacist",
        "vs_hidden" to "hidden", "vs_warning" to "shown with warning", "vs_shown" to "shown",
        "show_unverified" to "Show unverified content",
        "sources" to "SOURCES", "update" to "Update",
        "update_alert_title" to "Online catalog",
        "update_alert_body" to "The catalog is served from the server. The only data kept on this device is the names list, which refreshes weekly so search suggestions and product picking work offline.",
        "licensing_title" to "DATA LICENCE",
        "controlled_title" to "Controlled / legal schedules",
        "storage_title" to "Storage conditions",
        "no_source_body" to "No official source is loaded for this, so nothing is shown instead of guessing.",
        "barcode_unavailable" to "Barcode scanning is not available yet: the catalog has no barcode source.",
        "alternatives_title" to "Alternatives",
        "same_class_note" to "Other items in the same class can replace a missing item only with prescriber approval. Doses are not equal.",
        "check_interactions" to "Check in the interaction checker",
        "candidate_ingredients" to "CANDIDATE INGREDIENTS (unconfirmed match)",
        "ingredient_binding_note" to "No confirmed ingredient binding for this item. Interactions are checked by ingredient, so no result is shown here instead of guessing.",
        "provisional" to "Provisional", "unverified_external" to "Unverified external",
        "machine_extracted" to "Machine-extracted", "machine_transliteration" to "Machine transliteration",
        "reviewed" to "Reviewed", "candidate" to "Candidate",
        "displayed" to "Displayed",
        "bookmark_saved" to "Saved", "no_results" to "No matches in the catalog.",
        "ingredient_ar_missing" to "Arabic name: missing (no official source)",
        "status_legend_note" to "Content with no source is hidden. Machine-extracted content shows a warning unless you turn off unverified content."
    )

    val ar: Map<String, String> = mapOf(
        "tab_search" to "بحث", "tab_dose" to "الجرعة", "tab_interact" to "التداخل", "tab_offers" to "العروض", "tab_more" to "المزيد",
        "home_title" to "ماذا تصرف اليوم؟",
        "search_placeholder" to "اسم براند أو مادة أو بالعربي",
        "quick_tools" to "أدوات سريعة", "recent" to "الأخيرة",
        "tool_dose" to "حاسبة الجرعات", "tool_interactions" to "التداخلات", "tool_lasa" to "تنبيه التشابه",
        "tool_alternatives" to "البدائل", "tool_controlled" to "الجداول القانونية", "tool_storage" to "التخزين",
        "tool_lookalike" to "تنبيه التشابه",
        "chip_all" to "الكل", "chip_brand" to "براند", "chip_ingredient" to "المادة الفعالة", "chip_company" to "الشركة",
        "section_ingredient" to "المادة الفعالة", "section_products" to "المنتجات",
        "search_footer" to "البحث يطابق البراند والمادة والأسماء العربية في فهرس واحد، ويشمل التحويل الصوتي الآلي. الإدخالات المؤقتة والمولّدة آليًا موسومة.",
        "tab_overview" to "نظرة عامة", "tab_dosing" to "الجرعات", "tab_safety" to "السلامة", "tab_interactions" to "التداخلات", "tab_storage" to "التخزين",
        "view_offers" to "عرض عروض هذا الصنف",
        "no_equivalents" to "لا توجد بدائل موثّقة. مطابقة نفس المادة والتركيز والشكل لم تُراجع بعد، لذلك لا يُعرض أي شيء كقابل للتبديل.",
        "dose_title" to "حاسبة جرعات الأطفال",
        "dose_off_title" to "الحاسبة متوقفة",
        "dose_off_body" to "لا توجد قواعد جرعات مراجعة في الفهرس. تعمل هذه الحاسبة فقط بقواعد مراجعة، وتعرض خطوات الحساب وتفرض الحد الأقصى اليومي. وإلى أن توجد قاعدة مراجعة تظل متوقفة.",
        "interact_title" to "فحص التداخلات الدوائية",
        "add" to "أضف", "pairs_checked" to "زوج تم فحصه",
        "none_listed" to "لا يوجد مسجل",
        "none_listed_body" to "لم يُعثر على تداخل في مصادرنا. هذا لا يثبت أن الزوج آمن.",
        "ddinter_notice" to "تصنيف شدة DDInter فقط. مستخرج آليًا ولم يراجعه صيدلي. لا يوجد نص آلية أو توصية. غياب الصف لا يعني عدم وجود تداخل.",
        "lasa_title" to "تنبيه: دواءان متشابهان في الاسم",
        "lasa_sub" to "صنفان متشابهان في الاسم",
        "you_searched" to "بحثت عن", "easily_confused" to "يُخلط بسهولة مع",
        "lasa_candidate_notice" to "زوج مرشّح من تشابه الأسماء فقط. غير مؤكد على أي قائمة ممارسات آمنة. ليس حكمًا إكلينيكيًا.",
        "checked_right" to "راجعت، هذا هو الصنف الصحيح",
        "compare_both" to "قارن الدواءين",
        "offers_title" to "عروض الخصم",
        "offers_notice" to "لقطة جزئية، 30-31 أكتوبر 2026. الأسعار كما عرضها المصدر: بلا عملة، والتواريخ بلا سنة.",
        "offers_footer" to "أسماء الصيدليات تظهر كما اختصرها المصدر.",
        "offers_zero_note" to "عروض بسعر 0 مستبعدة من هذه القائمة.",
        "all_governorates" to "كل المحافظات", "highest_discount" to "أعلى خصم",
        "more_title" to "اللغة والبيانات",
        "language" to "اللغة", "arabic_indic" to "الأرقام العربية المشرقية (١٢٣)",
        "verification_status" to "حالة التحقق",
        "vs_no_source" to "لا مصدر", "vs_machine" to "مستخرج آليًا", "vs_reviewed" to "مراجَع", "vs_verified" to "موثّق بصيدلي",
        "vs_hidden" to "مخفي", "vs_warning" to "يظهر بتحذير", "vs_shown" to "يظهر",
        "show_unverified" to "إظهار المحتوى غير المراجَع",
        "sources" to "المصادر", "update" to "تحديث",
        "update_alert_title" to "الفهرس أونلاين",
        "update_alert_body" to "الفهرس يُقدَّم من السيرفر. البيانات الوحيدة المحفوظة على هذا الجهاز هي قائمة الأسماء، وتتحدث أسبوعيًا حتى يعمل الاقتراح واختيار الصنف بدون إنترنت.",
        "licensing_title" to "ترخيص البيانات",
        "controlled_title" to "الجداول القانونية",
        "storage_title" to "شروط التخزين",
        "no_source_body" to "لا يوجد مصدر رسمي محمّل لهذا، فلا يُعرض شيء بدل التخمين.",
        "barcode_unavailable" to "مسح الباركود غير متاح بعد: لا يوجد مصدر باركود في الفهرس.",
        "alternatives_title" to "البدائل",
        "same_class_note" to "أصناف أخرى من نفس العائلة لا تحل محل صنف ناقص إلا بموافقة الطبيب. الجرعات ليست متساوية.",
        "check_interactions" to "افحص في مدقق التداخلات",
        "candidate_ingredients" to "مواد فعالة مرشّحة (مطابقة غير مؤكدة)",
        "ingredient_binding_note" to "لا يوجد ربط مؤكد بمادة فعالة لهذا الصنف. التداخلات تُفحص بالمادة الفعالة، لذلك لا يُعرض شيء هنا بدل التخمين.",
        "provisional" to "مؤقت", "unverified_external" to "خارجي غير موثّق",
        "machine_extracted" to "مستخرج آليًا", "machine_transliteration" to "تحويل صوتي آلي",
        "reviewed" to "مراجَع", "candidate" to "مرشّح",
        "displayed" to "تاريخ العرض",
        "bookmark_saved" to "محفوظ", "no_results" to "لا نتائج في الفهرس.",
        "ingredient_ar_missing" to "الاسم العربي: غير متوفر (لا مصدر رسمي)",
        "status_legend_note" to "المحتوى بلا مصدر مخفي. المحتوى المستخرج آليًا يظهر بتحذير ما لم توقف المحتوى غير المراجَع."
    )
}

object I18n {
}
