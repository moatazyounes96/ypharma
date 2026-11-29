package com.younes.ypharma.ui.components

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
