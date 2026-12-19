package com.younes.pharmadex.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** One dosage form: full names (never abbreviated on screen) and its icon. */
enum class FormKind(val en: String, val ar: String, val icon: ImageVector) {
    CHEWABLE("Chewable tablets", "أقراص للمضغ", PdFormIcons.FormChewableTablet),
    ODT("Orally disintegrating tablets", "أقراص تذوب في الفم", PdFormIcons.FormOrodispersibleDispersibleTablet),
    EXTENDED("Extended-release tablets", "أقراص ممتدة المفعول", PdFormIcons.FormExtendedReleaseTablet),
    FC_TABLET("Film-coated tablets", "أقراص مغلفة", PdFormIcons.FormFilmCoatedTablet),
    TABLET("Tablets", "أقراص", PdFormIcons.FormTablet),
    CAPSULE("Capsules", "كبسولات", PdFormIcons.FormCapsule),
    SUSPENSION("Suspension", "معلق", PdFormIcons.FormSuspension),
    SYRUP("Syrup", "شراب", PdFormIcons.FormSyrup),
    SOLUTION("Solution", "محلول", PdFormIcons.FormSolution),
    DROPS("Drops", "نقط", PdFormIcons.FormDrops),
    AMPOULE("Ampoule / Vial", "أمبولة / فيال", PdFormIcons.FormPowderForInjectionInfusion),
    INJECTION("Injection", "حقن", PdFormIcons.FormInjectionInfusionSolution),
    OINTMENT("Ointment", "مرهم", PdFormIcons.FormOintment),
    CREAM("Cream", "كريم", PdFormIcons.FormCream),
    GEL("Gel", "جل", PdFormIcons.FormGel),
    LOTION("Lotion", "لوشن", PdFormIcons.FormLotion),
    SUPPOSITORY("Suppository", "لبوس", PdFormIcons.FormSuppository),
    INHALER("Inhaler", "بخاخ", PdFormIcons.FormInhalation),
    POWDER("Powder", "بودرة", PdFormIcons.FormPowder),
    PATCH("Patch", "لصقة", PdFormIcons.FormPatch),
    SPRAY("Spray", "بخاخ رذاذ", PdFormIcons.FormSpray),
    AEROSOL("Aerosol", "بخاخ ضاغط", PdFormIcons.FormAerosol),
    LIQUID("Liquid", "سائل", PdFormIcons.FormLiquid),
    OIL("Oil", "زيت", PdFormIcons.FormOil),
    SERUM("Serum", "سيروم", PdFormIcons.FormViscousLiquid),
    EMULSION("Emulsion", "مستحلب", PdFormIcons.FormEmulsion),
    WASH("Wash / soap / shampoo", "غسول / صابون / شامبو", PdFormIcons.FormWashSoap),
    FOAM("Foam", "رغوة", PdFormIcons.FormFoam),
    PASTE("Paste", "معجون", PdFormIcons.FormPaste),
    BALM("Balm / stick / bar", "بلسم / ستيك / قطعة", PdFormIcons.FormStickBalm),
    WIPES("Wipes / pads / plaster", "مناديل / وسادات / لاصق", PdFormIcons.FormWipes),
    SACHET("Sachets / granules", "أكياس / حبيبات", PdFormIcons.FormSachet),
    LOZENGE("Lozenges / gummies", "أقراص للمص / حلوى", PdFormIcons.FormLozenge),
    TEA("Tea bags", "أكياس شاي", PdIcons.Sachet),
    PEST("Bait / coil / concentrate", "طعوم / ملفات / مركزات", PdIcons.Pesticides),
    DEVICE("Device / kit", "جهاز / عدة", PdIcons.Package),
    BIOLOGICAL("Biological", "مستحضر حيوي", PdIcons.Biological),
    PIECE("Pieces / balls", "كرة / قطعة", PdFormIcons.FormBall),
    CANDY("Gummies / candies", "جيلي / حلوى", PdFormIcons.FormGummy),
    FILM("Oral films", "فيلم فموي", PdFormIcons.FormOralFilm),
    RING("Vaginal rings", "حلقة مهبلية", PdFormIcons.FormVaginalRing),
    IUD("Intrauterine devices", "جهاز داخل الرحم", PdFormIcons.FormIntrauterineDevice),
    LACQUER("Medicated nail lacquer", "طلاء أظافر طبي", PdFormIcons.FormNailLacquer),
    IMPLANT("Implants", "غرسة", PdFormIcons.FormImplant),
    ENEMA("Enemas", "حقنة شرجية", PdFormIcons.FormEnema),
    PAINT("Paints", "دهان", PdFormIcons.FormPaint),
    DOUCHE("Vaginal douches", "غسول مهبلي", PdFormIcons.FormDouche),
    MASK("Peel-off masks", "ماسك", PdFormIcons.FormMask),
    DRINK("Nutritional drinks", "مشروب / تغذية أنبوبية", PdFormIcons.FormNutritionalDrink),
    LINIMENT("Liniments", "مرهم سائل", PdFormIcons.FormLiniment),
    PESTICIDE("Pesticide", "مبيد", PdFormIcons.FormPesticide),
    KIT("Kit/set", "طقم / مجموعة", PdFormIcons.FormKit),
    ACCESSORY("Device accessory", "جهاز / مستلزم", PdFormIcons.FormDeviceAccessory),
    DRESSING("Dressing", "ضمادة / شاش طبي", PdFormIcons.FormDressing),
    WAX("Wax", "شمع", PdFormIcons.FormWax),
    MILK_POWDER("Milk powder", "مسحوق لبن", PdFormIcons.FormMilkPowder),
    SCRUB("Surgical scrub", "غسول جراحي", PdFormIcons.FormSurgicalScrub),
    BATH_FIZZY("Bath fizzy", "فوّارة حمام", PdFormIcons.FormBathFizzy),
    FILTER_BAG("Filter bag", "كيس شاي / فلتر", PdFormIcons.FormFilterBag),
    PERSONAL_CARE("Personal care", "مستحضر عناية", PdFormIcons.FormPersonalCare),
}

object DosageForms {
    // Order matters: the first match wins. Word boundaries stop "Shampoo" matching "amp", "Solid" matching "sol",
    // "Wettable" matching "tab" and "syringe" matching "syr".
    private val rules: List<Pair<Regex, FormKind>> = listOf(
        Regex("patch|transdermal|لصق", RegexOption.IGNORE_CASE) to FormKind.PATCH,
        Regex("chew|للمضغ|مضغ", RegexOption.IGNORE_CASE) to FormKind.CHEWABLE,
        Regex("lozenge|gumm(y|ies)|pastille|للمص|مص", RegexOption.IGNORE_CASE) to FormKind.LOZENGE,
        Regex("\\bodt\\b|disintegrat|dispers|تذوب|منتشر", RegexOption.IGNORE_CASE) to FormKind.ODT,
        Regex("\\b(er|sr|xr|mr|cr|xl)\\b|extended|sustained|modified|prolonged|ممتد|متأخر|بطيء", RegexOption.IGNORE_CASE) to FormKind.EXTENDED,
        Regex("f\\.?c\\.?\\s*tab|film|مغلف", RegexOption.IGNORE_CASE) to FormKind.FC_TABLET,
        // Before TABLET: «لبوس / أقراص مهبلية» names a suppository and also contains «أقراص».
        Regex("supp|pessar|ovule|enema|لبوس|تحاميل|تحميلة", RegexOption.IGNORE_CASE) to FormKind.SUPPOSITORY,
        Regex("\\btabs?\\b|tablet|قرص|أقراص|اقراص", RegexOption.IGNORE_CASE) to FormKind.TABLET,
        Regex("\\bcaps?\\b|capsule|كبسول", RegexOption.IGNORE_CASE) to FormKind.CAPSULE,
        Regex("susp|معلق", RegexOption.IGNORE_CASE) to FormKind.SUSPENSION,
        Regex("syrup|elixir|شراب", RegexOption.IGNORE_CASE) to FormKind.SYRUP,
        Regex("drop|نقط|قطر", RegexOption.IGNORE_CASE) to FormKind.DROPS,
        Regex("inject|\\binj\\b|infus|syringe|\\bi\\.?v\\b|\\bi\\.?m\\b|حقن|تسريب|محقن", RegexOption.IGNORE_CASE) to FormKind.INJECTION,
        Regex("solution|\\bsol\\b|محلول", RegexOption.IGNORE_CASE) to FormKind.SOLUTION,
        Regex("aerosol|areosol|إيروسول|ايروسول|ضاغط", RegexOption.IGNORE_CASE) to FormKind.AEROSOL,
        Regex("spray|mist|رذاذ", RegexOption.IGNORE_CASE) to FormKind.SPRAY,
        Regex("oint|مرهم", RegexOption.IGNORE_CASE) to FormKind.OINTMENT,
        Regex("cream|كريم", RegexOption.IGNORE_CASE) to FormKind.CREAM,
        Regex("\\bgel\\b|emulgel|jelly|جل", RegexOption.IGNORE_CASE) to FormKind.GEL,
        Regex("lotion|لوشن", RegexOption.IGNORE_CASE) to FormKind.LOTION,
        Regex("emulsion|milk(?! formula)|مستحلب|استحلاب", RegexOption.IGNORE_CASE) to FormKind.EMULSION,
        // Before SERUM: «سائل كثيف / سيروم» is a viscous liquid, and «سائل» must win over «سيروم».
        Regex("liquid|fluid|tincture|extract|سائل", RegexOption.IGNORE_CASE) to FormKind.LIQUID,
        Regex("serum|سيروم|مصل", RegexOption.IGNORE_CASE) to FormKind.SERUM,
        Regex("\\boil|oily|زيت", RegexOption.IGNORE_CASE) to FormKind.OIL,
        Regex("wipe|\\bstrips?\\b|\\bpads?\\b|\\bmask\\b|\\bsheet|cloth|tissue|plaster|dressing|gauze|مناديل|قناع|ماسك", RegexOption.IGNORE_CASE) to FormKind.WIPES,
        Regex("bait|coil|\\bmats?\\b|pellet|vaporiz|emulsifiable|\\bec\\b|concentrate|\\bbeads?\\b|tracking", RegexOption.IGNORE_CASE) to FormKind.PEST,
        Regex("shampoo|wash|douche|gargle|scrub|soap|شامبو|غسول|صابون|غرغرة", RegexOption.IGNORE_CASE) to FormKind.WASH,
        Regex("balm|stick|roll-?on|\\bbar\\b|wax|butter|semi-?so\\w*|solid|بلسم", RegexOption.IGNORE_CASE) to FormKind.BALM,
        Regex("paste|toothpaste|paint|clay|\\bmud\\b|معجون", RegexOption.IGNORE_CASE) to FormKind.PASTE,
        Regex("foam|فوم|رغوة", RegexOption.IGNORE_CASE) to FormKind.FOAM,
        Regex("pwd|powder|formula|salts?\\b|بودرة|مسحوق", RegexOption.IGNORE_CASE) to FormKind.POWDER,
        Regex("\\btea\\b|filter bag|شاي", RegexOption.IGNORE_CASE) to FormKind.TEA,
        Regex("sachet|granule|effervescent|كيس|أكياس|حبيبات|فوار", RegexOption.IGNORE_CASE) to FormKind.SACHET,
        Regex("biolog|vaccine|لقاح", RegexOption.IGNORE_CASE) to FormKind.BIOLOGICAL,
        Regex("device|\\bkit\\b|insulin pen|irrigation|intrauterine|\\biud\\b|جهاز", RegexOption.IGNORE_CASE) to FormKind.DEVICE
    )

    /**
     * The canonical dosage-form code, as the medicines file stores it, mapped to its glyph.
     *
     * This is the authority: the code is one value per form and it does not drift with spelling, while a
     * name match has to be re-tuned every time the owner renames a form («فوم» for foam, «لبوس مهبلي» for a
     * vaginal tablet, «سائل لزج» for a viscous liquid all broke the name rules in December 2026). Names are
     * kept only as the fallback for rows whose form carries no code.
     */
    private val byCode: Map<String, FormKind> = mapOf(
        "aerosol" to FormKind.AEROSOL,
        "capsule" to FormKind.CAPSULE,
        "soft capsule" to FormKind.CAPSULE,
        "chewable tablet" to FormKind.CHEWABLE,
        "chewing gum" to FormKind.LOZENGE,
        "cream" to FormKind.CREAM,
        "drops" to FormKind.DROPS,
        "ear drops" to FormKind.DROPS,
        "eye drops ophthalmic" to FormKind.DROPS,
        "ophthalmic" to FormKind.DROPS,
        "effervescent tablet" to FormKind.SACHET,
        "emulsion" to FormKind.EMULSION,
        "extended release capsule" to FormKind.EXTENDED,
        "extended release tablet" to FormKind.EXTENDED,
        "film coated tablet" to FormKind.FC_TABLET,
        "foam" to FormKind.FOAM,
        "gel" to FormKind.GEL,
        "granules" to FormKind.SACHET,
        "inhalation" to FormKind.INHALER,
        "metered dose inhaler" to FormKind.INHALER,
        "nebuliser solution" to FormKind.INHALER,
        "nasal preparation" to FormKind.INHALER,
        "injection infusion solution" to FormKind.INJECTION,
        "powder for injection infusion" to FormKind.INJECTION,
        "liquid" to FormKind.LIQUID,
        "viscous liquid" to FormKind.LIQUID,
        "lotion" to FormKind.LOTION,
        "lozenge" to FormKind.LOZENGE,
        "mouthwash" to FormKind.WASH,
        "oil" to FormKind.OIL,
        "ointment" to FormKind.OINTMENT,
        "oral solution" to FormKind.SOLUTION,
        "solution" to FormKind.SOLUTION,
        "oral suspension" to FormKind.SUSPENSION,
        "suspension" to FormKind.SUSPENSION,
        "powder for oral suspension" to FormKind.SUSPENSION,
        "orodispersible dispersible tablet" to FormKind.ODT,
        "paste" to FormKind.PASTE,
        "patch" to FormKind.PATCH,
        "powder" to FormKind.POWDER,
        "sachet" to FormKind.SACHET,
        "semisolid" to FormKind.BALM,
        "solid" to FormKind.BALM,
        "stick balm" to FormKind.BALM,
        "shampoo" to FormKind.WASH,
        "wash soap" to FormKind.WASH,
        "spray" to FormKind.SPRAY,
        "sublingual tablet" to FormKind.TABLET,
        "tablet" to FormKind.TABLET,
        "suppository" to FormKind.SUPPOSITORY,
        "vaginal tablet pessary" to FormKind.SUPPOSITORY,
        "syrup" to FormKind.SYRUP,
        "wipes" to FormKind.WIPES,
        "ball" to FormKind.PIECE,
        "gummy" to FormKind.CANDY,
        "oral film" to FormKind.FILM,
        "elixir" to FormKind.SYRUP,
        "vaginal ring" to FormKind.RING,
        "intrauterine device" to FormKind.IUD,
        "nail lacquer" to FormKind.LACQUER,
        "implant" to FormKind.IMPLANT,
        "enema" to FormKind.ENEMA,
        "paint" to FormKind.PAINT,
        "douche" to FormKind.DOUCHE,
        "mask" to FormKind.MASK,
        "nutritional drink" to FormKind.DRINK,
        "liniment" to FormKind.LINIMENT,
        "pesticide" to FormKind.PESTICIDE,
        "kit" to FormKind.KIT,
        "device accessory" to FormKind.ACCESSORY,
        "dressing" to FormKind.DRESSING,
        "wax" to FormKind.WAX,
        "milk powder" to FormKind.MILK_POWDER,
        "surgical scrub" to FormKind.SCRUB,
        "bath fizzy" to FormKind.BATH_FIZZY,
        "filter bag" to FormKind.FILTER_BAG,
        "personal care" to FormKind.PERSONAL_CARE,
    )

    /** The glyph for a canonical code, or null when the row carries no code or an unknown one. */
    fun kindOfCode(code: String?): FormKind? {
        val c = code?.trim()?.lowercase()?.replace('_', ' ')?.replace(Regex("\\s+"), " ") ?: return null
        if (c.isEmpty()) return null
        return byCode[c]
    }

    /**
     * The sheet's own glyph for a canonical form code. All 53 codes the medicines pack stores have one, so
     * a soft capsule, a mouthwash, an ear drop or a nasal spray now draws its own artwork instead of the
     * capsule, the bottle or the generic drop its form kind used to give it.
     */
    fun iconOfCode(code: String?): ImageVector? {
        val c = code?.trim()?.lowercase()?.replace('_', ' ')?.replace(Regex("\\s+"), " ") ?: return null
        if (c.isEmpty()) return null
        return PdFormIcons.byCode[c]
    }

    /**
     * The glyph for one product: its code's own artwork when the sheet has it, its kind's otherwise, and the
     * neutral box when neither is known. When something overrides the code - a pesticide that sprays draws
     * the spray can whatever its form says (Moa, 2026-12-05) - the kind wins over the code.
     */
    fun iconFor(code: String?, form: String?, category: String?): ImageVector {
        val kind = kindFor(code, form, category) ?: return PdIcons.Package
        val byCode = kindOfCode(code)
        if (byCode != null && byCode != kind) return kind.icon
        return iconOfCode(code) ?: kind.icon
    }

    fun kindOf(text: String?): FormKind? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        return rules.firstOrNull { it.first.containsMatchIn(t) }?.second
    }

    /**
     * The form kind for a product, not just for its form text. A biocide or pesticide that goes out as a
     * spray draws the trigger-spray bottle (علبة رش) - the glyph Moa circled on the biocide card - whatever
     * its form text says; "Inhalation" on an insecticide used to route to the asthma inhaler. The list row
     * and the detail resolve through this one function, so the card and the Drug details screen cannot
     * draw different glyphs. Medicines keep their own glyph: Moa's direction, 2026-12-05.
     */
    /** Callers that have only the form text (a search row, a suggestion) go through here. */
    fun kindFor(form: String?, category: String?): FormKind? = kindFor(null, form, category)

    fun kindFor(code: String?, form: String?, category: String?): FormKind? {
        val k = kindOfCode(code) ?: kindOf(form)
        val cat = category.orEmpty().lowercase()
        val biocide = cat.contains("biocide") || cat.contains("pesticide") || cat.contains("insecticide") || cat.contains("مبيد")
        val sprayish = k == FormKind.INHALER || k == FormKind.SPRAY || k == FormKind.AEROSOL ||
            Regex("inhal|aerosol|areosol|spray|mist|nebuli|بخاخ|استنشاق|رذاذ|ضاغط", RegexOption.IGNORE_CASE)
                .containsMatchIn(form.orEmpty())
        return if (biocide && sprayish) FormKind.SPRAY else k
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
        val arRaw = shortAr?.takeIf { it.isNotBlank() }
        if (en == null && arRaw == null) return null
        // A Latin string in the Arabic column is not an Arabic name: five forms carry their English
        // name in both columns (127 products), and that is how "Oral suspension" reached the Arabic
        // screen (owner, 16 Dec 2026). Map the form through its kind instead; when the kind is
        // unknown the Arabic screen draws no form rather than an English one.
        val ar = arRaw?.takeIf { com.younes.pharmadex.hasArabicLetters(it) } ?: kindOf(en ?: arRaw)?.ar
        return if (arabic) ar
        else en?.let { expandEn(it) } ?: kindOf(arRaw)?.en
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
    /** Unknown form: a neutral grey box, never a tablet. */
    fun of(kind: FormKind?): FormStyle { val k = kind ?: return style(PdIcons.Package, 0x475569); return when (k) {
        FormKind.TABLET, FormKind.FC_TABLET, FormKind.CHEWABLE, FormKind.ODT, FormKind.EXTENDED, FormKind.LOZENGE -> style(k.icon, 0x0C915B)
        FormKind.CAPSULE -> style(k.icon, 0x0E8E9B)
        FormKind.SYRUP, FormKind.SUSPENSION, FormKind.SOLUTION, FormKind.LIQUID, FormKind.OIL -> style(k.icon, 0xB87400)
        FormKind.DROPS, FormKind.SERUM, FormKind.DEVICE -> style(k.icon, 0x2F6FEB)
        FormKind.AMPOULE, FormKind.INJECTION, FormKind.BIOLOGICAL -> style(k.icon, 0x6D4AE8)
        FormKind.OINTMENT, FormKind.CREAM, FormKind.GEL, FormKind.LOTION, FormKind.EMULSION, FormKind.WASH, FormKind.FOAM, FormKind.PASTE, FormKind.BALM -> style(k.icon, 0xE5532D)
        FormKind.INHALER, FormKind.SPRAY, FormKind.AEROSOL -> style(k.icon, 0xA21CAF)
        FormKind.SUPPOSITORY -> style(k.icon, 0xDB2777)
        FormKind.POWDER, FormKind.SACHET, FormKind.TEA -> style(k.icon, 0x5F8A00)
        FormKind.PATCH, FormKind.WIPES, FormKind.PEST -> style(k.icon, 0x475569)
        FormKind.PIECE, FormKind.CANDY, FormKind.FILM -> style(k.icon, 0x0C915B)
        FormKind.RING, FormKind.ENEMA -> style(k.icon, 0xDB2777)
        FormKind.IUD, FormKind.IMPLANT -> style(k.icon, 0x475569)
        FormKind.LACQUER, FormKind.PAINT, FormKind.DOUCHE, FormKind.MASK, FormKind.LINIMENT ->
            style(k.icon, 0xE5532D)
        FormKind.DRINK -> style(k.icon, 0xB87400)
        FormKind.PESTICIDE -> style(k.icon, 0x7C6A1E)
        FormKind.KIT, FormKind.DRESSING -> style(k.icon, 0x475569)
        FormKind.ACCESSORY -> style(k.icon, 0x2F6FEB)
        FormKind.WAX -> style(k.icon, 0xB45309)
        FormKind.MILK_POWDER -> style(k.icon, 0xA16207)
        FormKind.SCRUB -> style(k.icon, 0x00796B)
        FormKind.BATH_FIZZY -> style(k.icon, 0xBE185D)
        FormKind.FILTER_BAG -> style(k.icon, 0x5F8A00)
        FormKind.PERSONAL_CARE -> style(k.icon, 0xC71F78)
    } }
    /** Style for any free text (form name, subtitle, trade name); unknown text falls back to the neutral style. */
    fun forText(text: String?): FormStyle = of(DosageForms.kindOf(text))
    /** Style for a reminder plan's form (the reminders module has its own small enum). */
    fun forPlanForm(raw: String?): FormStyle = of(when (raw?.uppercase()) {
        "TABLET" -> FormKind.TABLET
        "CAPSULE" -> FormKind.CAPSULE
        "SYRUP" -> FormKind.SYRUP
        "INJECTION" -> FormKind.INJECTION
        "DROPS" -> FormKind.DROPS
        "CREAM" -> FormKind.CREAM
        "INHALER" -> FormKind.INHALER
        "SACHET" -> FormKind.SACHET
        else -> null
    })
}


/** Search result section colours: one distinct hue per catalog category (Moa approved the v2 palette). */
data class CategoryStyle(val labelAr: String, val labelEn: String, val strong: Color, val tint: Color)

object CategoryStyles {
    private fun c(rgb: Long) = Color(0xFF000000 or rgb)
    /**
     * The catalogue's department codes are plural ("supplements", "devices") and this table was written
     * with the old singular keys, so a plural code fell through to the else branch and the row printed
     * the raw key. Both spellings now land on the same style.
     */
    private fun key(category: String?): String? = when (category?.trim()?.lowercase()) {
        "supplements" -> "supplement"
        "devices" -> "device"
        else -> category?.trim()?.lowercase()
    }

    /**
     * The colour is this table's own; the words are not. Labels come from
     * [com.younes.pharmadex.CategoryLabels] so a card badge and a chip cannot name one department two ways.
     */
    fun of(category: String?): CategoryStyle {
        val k = key(category)
        val (strong, tint) = when (k) {
            "drugs" -> c(0x0C915B) to c(0xE3F6EC)
            "supplement" -> c(0xA16207) to c(0xFFF1BF)
            "herbal" -> c(0x5F7A00) to c(0xEAF3CC)
            "cosmetics" -> c(0xC71F78) to c(0xFCE4F0)
            "biocides" -> c(0xD2480F) to c(0xFFE5D9)
            "biological" -> c(0x6D4AE8) to c(0xEDE7FE)
            "device" -> c(0x2F6FEB) to c(0xDFEBFD)
            else -> c(0x475569) to c(0xEDEFF3)
        }
        val ar = com.younes.pharmadex.CategoryLabels.categoryShortAr(category)
        val en = com.younes.pharmadex.CategoryLabels.categoryShortEn(category)
        return if (ar.isEmpty() && en.isEmpty()) {
            CategoryStyle(category ?: "", category ?: "", strong, tint)
        } else {
            CategoryStyle(ar, en, strong, tint)
        }
    }
}
