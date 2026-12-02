package com.younes.ypharma.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** One dosage form: full names (never abbreviated on screen) and its icon. */
enum class FormKind(val en: String, val ar: String, val icon: ImageVector) {
    CHEWABLE("Chewable tablets", "أقراص للمضغ", YpIcons.FormChewable),
    ODT("Orally disintegrating tablets", "أقراص تذوب في الفم", YpIcons.FormOdt),
    EXTENDED("Extended-release tablets", "أقراص ممتدة المفعول", YpIcons.FormExtended),
    FC_TABLET("Film-coated tablets", "أقراص مغلفة", YpIcons.FormFcTablet),
    TABLET("Tablets", "أقراص", YpIcons.Tablet),
    CAPSULE("Capsules", "كبسولات", YpIcons.Pill),
    SUSPENSION("Suspension", "معلق", YpIcons.FormSuspension),
    SYRUP("Syrup", "شراب", YpIcons.SyrupBottle),
    SOLUTION("Solution", "محلول", YpIcons.FormSolution),
    DROPS("Drops", "نقط", YpIcons.Drops),
    AMPOULE("Ampoule / Vial", "أمبولة / فيال", YpIcons.Ampoule),
    INJECTION("Injection", "حقن", YpIcons.Syringe),
    OINTMENT("Ointment", "مرهم", YpIcons.FormOintment),
    CREAM("Cream", "كريم", YpIcons.Tube),
    GEL("Gel", "جل", YpIcons.FormGel),
    LOTION("Lotion", "لوشن", YpIcons.FormLotion),
    SUPPOSITORY("Suppository", "لبوس", YpIcons.FormSuppository),
    INHALER("Inhaler", "بخاخ", YpIcons.Inhaler),
    POWDER("Powder", "بودرة", YpIcons.FormPowder),
    PATCH("Patch", "لصقة", YpIcons.FormPatch)
}

object DosageForms {
    private val rules: List<Pair<Regex, FormKind>> = listOf(
        Regex("chew|للمضغ|مضغ", RegexOption.IGNORE_CASE) to FormKind.CHEWABLE,
        Regex("\\bodt\\b|disintegrat|dispers|تذوب|منتشر", RegexOption.IGNORE_CASE) to FormKind.ODT,
        Regex("\\b(er|sr|xr|mr|cr|xl)\\b|extended|sustained|modified|prolonged|ممتد|متأخر|بطيء", RegexOption.IGNORE_CASE) to FormKind.EXTENDED,
        Regex("f\\.?c\\.?\\s*tab|film|مغلف", RegexOption.IGNORE_CASE) to FormKind.FC_TABLET,
        Regex("tab|قرص|أقراص|اقراص", RegexOption.IGNORE_CASE) to FormKind.TABLET,
        Regex("cap|كبسول", RegexOption.IGNORE_CASE) to FormKind.CAPSULE,
        Regex("susp|معلق", RegexOption.IGNORE_CASE) to FormKind.SUSPENSION,
        Regex("syr|syrup|شراب", RegexOption.IGNORE_CASE) to FormKind.SYRUP,
        Regex("drop|نقط|قطر", RegexOption.IGNORE_CASE) to FormKind.DROPS,
        Regex("amp|vial|أمبول|امبول|فيال", RegexOption.IGNORE_CASE) to FormKind.AMPOULE,
        Regex("inj|infus|حقن|تسريب", RegexOption.IGNORE_CASE) to FormKind.INJECTION,
        Regex("sol|محلول", RegexOption.IGNORE_CASE) to FormKind.SOLUTION,
        Regex("oint|مرهم", RegexOption.IGNORE_CASE) to FormKind.OINTMENT,
        Regex("cream|كريم", RegexOption.IGNORE_CASE) to FormKind.CREAM,
        Regex("gel|جل", RegexOption.IGNORE_CASE) to FormKind.GEL,
        Regex("lotion|لوشن", RegexOption.IGNORE_CASE) to FormKind.LOTION,
        Regex("supp|لبوس|تحاميل|تحميلة", RegexOption.IGNORE_CASE) to FormKind.SUPPOSITORY,
        Regex("inh|spray|aerosol|بخاخ|استنشاق", RegexOption.IGNORE_CASE) to FormKind.INHALER,
        Regex("pwd|powder|بودرة|مسحوق", RegexOption.IGNORE_CASE) to FormKind.POWDER,
        Regex("patch|لصق", RegexOption.IGNORE_CASE) to FormKind.PATCH
    )

    fun kindOf(text: String?): FormKind? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        return rules.firstOrNull { it.first.containsMatchIn(t) }?.second
    }

    private val tokens: List<Pair<Regex, String>> = listOf(
        Regex("F\\.\\s?C\\.?", RegexOption.IGNORE_CASE) to "Film-coated",
        Regex("\\bChew\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Chewable",
        Regex("\\bODT\\b") to "Orally disintegrating tablets",
        Regex("\\b(?:ER/SR|SR/ER|ER|SR|XR)\\b\\.?") to "Extended-release",
        Regex("\\bDR\\b\\.?") to "Delayed-release",
        Regex("\\bTabs?\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "tablets",
        Regex("\\bCaps?\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "capsules",
        Regex("\\bSyr\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Syrup",
        Regex("\\bSusp\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Suspension",
        Regex("\\bSol\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Solution",
        Regex("\\bInj\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Injection",
        Regex("\\bAmp\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Ampoule",
        Regex("\\bOint\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Ointment",
        Regex("\\bSupp\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Suppository",
        Regex("\\bInh\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Inhaler",
        Regex("\\bPwd\\.?(?![\\w.])", RegexOption.IGNORE_CASE) to "Powder"
    )

    /** Arabic label for an English administration-route string ("ORALLY", "IV INFUSION"). null when unknown. */
    fun routeAr(route: String?): String? {
        val t = route?.trim()?.lowercase().orEmpty()
        if (t.isEmpty()) return null
        return when {
            "infusion" in t || "تسريب" in t -> "تسريب وريدي"
            "sublingual" in t -> "تحت اللسان"
            t == "iv" || "i.v" in t || "intraven" in t -> "وريدي"
            t == "im" || "i.m" in t || "intramusc" in t -> "عضلي"
            "subcut" in t || "s.c" in t || t == "sc" -> "تحت الجلد"
            "oral" in t || "فموي" in t -> "بالفم"
            "ophthalm" in t || "eye" in t || "عين" in t -> "عيني"
            "otic" in t || "ear" in t || "أذن" in t -> "أذني"
            "nasal" in t || "أنف" in t -> "أنفي"
            "rectal" in t -> "شرجي"
            "vaginal" in t -> "مهبلي"
            "inhal" in t -> "استنشاق"
            "topical" in t || "dermal" in t || "skin" in t || "cutaneous" in t -> "موضعي"
            else -> null
        }
    }

    /** Expands DB abbreviations ("F.C. Tab.") into the full English name ("Film-coated tablets"). */
    fun expandEn(s: String): String {
        var r = s.trim()
        for ((re, full) in tokens) r = re.replace(r, full)
        r = r.replace(Regex("\\s+"), " ").replace(" ,", ",").trim()
        return r.replaceFirstChar { it.uppercase() }
    }

    /**
     * Name to show, in the app language, never abbreviated. Arabic uses the Arabic column; if it is empty the
     * English abbreviation is mapped through its form kind. null when the row has no short form at all.
     */
    fun display(shortEn: String?, shortAr: String?, arabic: Boolean): String? {
        val en = shortEn?.takeIf { it.isNotBlank() }
        val ar = shortAr?.takeIf { it.isNotBlank() }
        if (en == null && ar == null) return null
        return if (arabic) ar ?: kindOf(en)?.ar
        else en?.let { expandEn(it) } ?: kindOf(ar)?.en
    }
}


/** Icon colour per dosage-form family (Moa approved the 10-family palette). Tint = same hue at 14% on white. */
data class FormStyle(val icon: ImageVector, val color: Color, val tint: Color, val border: Color)

object FormStyles {
    private fun hue(rgb: Long) = Color(0xFF000000 or rgb)
    private fun mix(c: Color, a: Float) = Color(
        red = c.red * a + (1f - a), green = c.green * a + (1f - a), blue = c.blue * a + (1f - a), alpha = 1f)
    private fun style(icon: ImageVector, rgb: Long): FormStyle {
        val c = hue(rgb); return FormStyle(icon, c, mix(c, 0.14f), mix(c, 0.35f))
    }
    fun of(kind: FormKind?): FormStyle { val k = kind ?: FormKind.TABLET; return when (k) {
        FormKind.TABLET, FormKind.FC_TABLET, FormKind.CHEWABLE, FormKind.ODT, FormKind.EXTENDED -> style(k.icon, 0x0C915B)
        FormKind.CAPSULE -> style(k.icon, 0x0E8E9B)
        FormKind.SYRUP, FormKind.SUSPENSION, FormKind.SOLUTION -> style(k.icon, 0xB87400)
        FormKind.DROPS -> style(k.icon, 0x2F6FEB)
        FormKind.AMPOULE, FormKind.INJECTION -> style(k.icon, 0x6D4AE8)
        FormKind.OINTMENT, FormKind.CREAM, FormKind.GEL, FormKind.LOTION -> style(k.icon, 0xE5532D)
        FormKind.INHALER -> style(k.icon, 0xA21CAF)
        FormKind.SUPPOSITORY -> style(k.icon, 0xDB2777)
        FormKind.POWDER -> style(k.icon, 0x5F8A00)
        FormKind.PATCH -> style(k.icon, 0x475569)
    } }
    /** Style for any free text (form name, subtitle, trade name); unknown text falls back to the tablet style. */
    fun forText(text: String?): FormStyle = of(DosageForms.kindOf(text))
    /** Style for a reminder plan's form (the reminders module has its own small enum). */
    fun forPlanForm(raw: String?): FormStyle = of(when (raw?.uppercase()) {
        "TABLET" -> FormKind.TABLET
        "SYRUP" -> FormKind.SYRUP
        "INJECTION" -> FormKind.INJECTION
        "DROPS" -> FormKind.DROPS
        "CREAM" -> FormKind.CREAM
        "INHALER" -> FormKind.INHALER
        "SACHET" -> FormKind.POWDER
        else -> null
    })
}


/** Search result section colours: one distinct hue per catalog category (Moa approved the v2 palette). */
data class CategoryStyle(val labelAr: String, val labelEn: String, val strong: Color, val tint: Color)

object CategoryStyles {
    private fun c(rgb: Long) = Color(0xFF000000 or rgb)
    fun of(category: String?): CategoryStyle = when (category?.lowercase()) {
        "drugs" -> CategoryStyle("أدوية بشرية", "Human medicines", c(0x0C915B), c(0xE3F6EC))
        "supplement" -> CategoryStyle("مكملات", "Supplements", c(0xA16207), c(0xFFF1BF))
        "herbal" -> CategoryStyle("أعشاب", "Herbal", c(0x5F7A00), c(0xEAF3CC))
        "cosmetics" -> CategoryStyle("مستحضرات تجميل", "Cosmetics", c(0xC71F78), c(0xFCE4F0))
        "biocides" -> CategoryStyle("مبيدات ومطهرات", "Pesticides and disinfectants", c(0xD2480F), c(0xFFE5D9))
        "biological" -> CategoryStyle("مستحضرات حيوية", "Biologicals", c(0x6D4AE8), c(0xEDE7FE))
        "device" -> CategoryStyle("أجهزة", "Devices", c(0x2F6FEB), c(0xDFEBFD))
        else -> CategoryStyle(category ?: "", category ?: "", c(0x475569), c(0xEDEFF3))
    }
}
