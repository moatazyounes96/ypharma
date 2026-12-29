package com.younes.pharmadex.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Projection model from public.search_idx (denormalized search & card display)
 * Primary Key: (category, row_no) + sourceDb identifier for sharded routing.
 */
@Serializable
data class SearchIdxRow(
    @SerialName("category") val category: String,
    @SerialName("row_no") val rowNo: Long,
    @SerialName("product_id") val productId: String? = null,
    @SerialName("trade_name_en") val tradeNameEn: String,
    // Filled in from packages.trade_name_ar after the search (not a search_idx column)
    @SerialName("trade_name_ar") val tradeNameAr: String? = null,
    @SerialName("s_en") val sEn: String? = null,
    @SerialName("s_ar") val sAr: String? = null,
    @SerialName("subtitle") val subtitle: String? = null,
    @SerialName("price") val price: String? = null,
    // Short dosage form, filled in from packages.dosage_form_short_* after the search (not a search_idx column yet)
    @SerialName("dosage_form_short_ar") val shortFormAr: String? = null,
    // Company name, filled from the catalogue for the search card (not a search_idx column)
    @SerialName("company_en") val companyEn: String? = null,
    @SerialName("company_ar") val companyAr: String? = null,
    // The size of the pack the price belongs to, so the two describe one box (not a search_idx column)
    val packSizeEn: String? = null,
    val packSizeAr: String? = null,
    @SerialName("dosage_form_short_en") val shortFormEn: String? = null,
    // Active substance names, filled in from packages.active_ingredient_* after the search (search_idx has only strengths)
    @SerialName("active_ingredient_en") val ingredientEn: String? = null,
    @SerialName("active_ingredient_ar") val ingredientAr: String? = null,
    // Daily market check (price_final), filled after the search; null = never checked.
    val availOk: Int? = null,
    val availChecked: Int? = null,
    /** The prices pack's own status for this product: available, scarce, unavailable, or null. */
    val availStatus: String? = null,
    /** The recorded percentage. A sorting input only - it is never printed on a card. */
    val availPct: Double? = null,
    val finalPrice: String? = null,
    /** Canonical form code from the medicines pack; null when only the static file is installed. */
    val formCode: String? = null,
    // Tracks which physical database cluster holds this particular item's full package record
    val sourceDb: String = "primary",
    // Standardised route of administration. The search payload does not carry it, so the card reads
    // it from the pack's product row by product id (StaticCatalog.cardExtras); these stay null there
    // and are used only when a payload does send them.
    @SerialName("route_std") val routeStd: String? = null,
    @SerialName("route_std_ar") val routeStdAr: String? = null,
    /**
     * The pack's cosmetic bucket for this row: "makeup", "care" or "unknown"; null for anything that
     * is not a cosmetic. The makeup filter reads this and nothing else.
     */
    @SerialName("bucket") val bucket: String? = null
) {
    val id: String get() = "$sourceDb-$category-${if (rowNo > 0L) rowNo.toString() else productId?.takeIf { it.isNotBlank() } ?: tradeNameEn}"

    /**
     * True when this row came from the spelling-tolerant tier of the local index rather than a
     * literal name or ingredient match. The search screen must show it as a near match.
     */
    var nearMatch: Boolean = false

    /**
     * The band the search put this row in: 0 the name is the query, 1 the name starts with it,
     * 2 the query reaches the name or an ingredient, 3 a misspelling, and 0 again for the one-letter
     * suggestion list. It rides on the row so that any later sort - the screen sorts the list by
     * availability when the filters are applied - cannot lift a lower band above a higher one
     * (owner's device, 27 Dec 2026: an exact name sat below three prefix matches).
     */
    var matchBand: Int = 0
}

/**
 * Category metadata and live count aggregated across shards
 */
data class CategoryInfo(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val count: Long,
    val iconName: String
)

/**
 * Section item representing a mapped field in packages
 */
data class DetailSectionItem(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val contentEn: String?,
    val contentAr: String?
) {
    val hasContent: Boolean get() = !contentEn.isNullOrBlank() || !contentAr.isNullOrBlank()
}

/**
 * Full registered package row from public.packages (41 columns introspected from schema)
 * Primary Key: (category, row_no)
 */
/**
 * Removes the catalogue's own notes about itself from a package section before it is shown.
 *
 * Three exact shapes only, because genuine leaflet sentences also start with "Notice:":
 *   1. "This strength was not mentioned in the main leaflet for this medicine in the EDA leaflets."
 *   2. "It is not this product's own leaflet."
 *   3. "Notice: this text comes from the leaflet of another product with the same active substance, X."
 *      The live rows also say "same active ingredient", and name the product and its company, so both
 *      words are accepted; the rest of the sentence must still be exact.
 * The third names a different product, so the product name is matched loosely but the sentence
 * itself must be exact. A section that is nothing but a note becomes null, and the section drops.
 */
internal fun stripCatalogueNotes(text: String?): String? {
    if (text.isNullOrBlank()) return text
    var t = text
    t = t.replace(
        Regex("""[ \t]*This strength was not mentioned in the main leaflet for this medicine in the EDA leaflets\.?""", RegexOption.IGNORE_CASE),
        ""
    )
    t = t.replace(
        Regex("""[ \t]*It is not this product['\u2019]s own leaflet\.?""", RegexOption.IGNORE_CASE),
        ""
    )
    t = t.replace(
        Regex("""[ \t]*Notice:\s*this text comes from the leaflet of another product with the same active (?:substance|ingredient),?[^.\n]{0,160}\.""", RegexOption.IGNORE_CASE),
        ""
    )
    return t.trim().ifBlank { null }
}

@Serializable
data class PackageDetail(
    @SerialName("category") val category: String,
    /** Canonical form code when the medicines pack is installed; null falls back to the name rules. */
    val formCode: String? = null,
    @SerialName("row_no") val rowNo: Long,
    @SerialName("product_id") val productId: String? = null,
    @SerialName("trade_name_en") val tradeNameEn: String,
    @SerialName("trade_name_ar") val tradeNameAr: String? = null,

    @SerialName("name_strength_en") val nameStrengthEn: String? = null,
    @SerialName("name_strength_ar") val nameStrengthAr: String? = null,

    @SerialName("active_ingredient_en") val activeIngredientEn: String? = null,
    @SerialName("active_ingredient_ar") val activeIngredientAr: String? = null,
    @SerialName("ingredients_summary_en") val ingredientsSummaryEn: String? = null,

    /** Per-section provenance from the details project's package_section_sources (round-2 fills):
     *  section key (e.g. "warnings_en") -> (scope "substance"|"product", source name). Filled by
     *  the repository's leaflet fetch; never serialized. */
    @Transient val sectionSources: Map<String, Pair<String, String>> = emptyMap(),
    /** From price_final (daily market check). Null when the product was never checked. Never serialized. */
    @Transient val finalPrice: Double? = null,
    /** The current pack shown on the detail card. When priced, it is the same row as priceEgp. */
    @Transient val displayPackDescriptionEn: String? = null,
    @Transient val displayPackDescriptionAr: String? = null,
    // The product row's own pack size (pack_size_en / pack_size_ar, filled on 14,500 of 96,929
    // products). Clean by construction, so it is shown as it is; the prices-pack description is only
    // a fallback and is shown only when PackSize can read a size out of it.
    @SerialName("pack_size_en") val packSizeEn: String? = null,
    @SerialName("pack_size_ar") val packSizeAr: String? = null,
    @Transient val availOk: Int? = null,
    @Transient val availChecked: Int? = null,
    @Transient val availAt: String? = null,
    @SerialName("ingredients_summary_ar") val ingredientsSummaryAr: String? = null,
    @SerialName("price_egp") val priceEgp: Double? = null,
    @SerialName("form_manufacturer_en") val formManufacturerEn: String? = null,
    @SerialName("form_manufacturer_ar") val formManufacturerAr: String? = null,
    // Clean manufacturer (products.manufacturer_en/ar), filled by withManufacturer from the same
    // shard. packages carries only the scraped form_manufacturer_* blob, whose tail is not always a
    // company (Butacid: "Solution for injection (IM / slow IV), ampoules / CID", Moa 6 Dec 2026).
    @SerialName("manufacturer_en") val manufacturerEn: String? = null,
    @SerialName("manufacturer_ar") val manufacturerAr: String? = null,
    /** The applicant / license-holder name from product_company_fallback. Filled by withManufacturer
     *  only when the clean manufacturer column is empty, and shown under a neutral "Company" label,
     *  never as the manufacturer: the applicant is not always the factory. Never serialized. */
    @Transient val companyEn: String? = null,
    @Transient val companyAr: String? = null,
    /** True only when the catalogue has a company row for the fallback name, so a pack logo may
     *  follow it. A pack key match alone is not trusted for an applicant name. */
    @Transient val companyLogoOk: Boolean = false,
    @SerialName("dosage_form_short_en") val dosageFormShortEn: String? = null,
    @SerialName("dosage_form_short_ar") val dosageFormShortAr: String? = null,

    @SerialName("indications_en") val indicationsEn: String? = null,
    @SerialName("indications_ar") val indicationsAr: String? = null,

    @SerialName("dosage_en") val dosageEn: String? = null,
    @SerialName("dosage_ar") val dosageAr: String? = null,

    @SerialName("contraindications_en") val contraindicationsEn: String? = null,
    @SerialName("contraindications_ar") val contraindicationsAr: String? = null,

    @SerialName("warnings_en") val warningsEn: String? = null,
    @SerialName("warnings_ar") val warningsAr: String? = null,

    @SerialName("adverse_effects_en") val adverseEffectsEn: String? = null,
    @SerialName("adverse_effects_ar") val adverseEffectsAr: String? = null,

    @SerialName("interactions_en") val interactionsEn: String? = null,
    @SerialName("interactions_ar") val interactionsAr: String? = null,

    @SerialName("pregnancy_lactation_en") val pregnancyLactationEn: String? = null,
    @SerialName("pregnancy_lactation_ar") val pregnancyLactationAr: String? = null,

    @SerialName("overdose_en") val overdoseEn: String? = null,
    @SerialName("overdose_ar") val overdoseAr: String? = null,

    @SerialName("storage_shelf_life_en") val storageShelfLifeEn: String? = null,
    @SerialName("storage_shelf_life_ar") val storageShelfLifeAr: String? = null,

    @SerialName("driving_machines_en") val drivingMachinesEn: String? = null,
    @SerialName("driving_machines_ar") val drivingMachinesAr: String? = null,

    @SerialName("pharmacology_en") val pharmacologyEn: String? = null,
    @SerialName("pharmacology_ar") val pharmacologyAr: String? = null,

    @SerialName("packs_price_en") val packsPriceEn: String? = null,
    @SerialName("packs_price_ar") val packsPriceAr: String? = null,

    @SerialName("atc_en") val atcEn: String? = null,
    @SerialName("atc_ar") val atcAr: String? = null,

    // 1.0.154: columns that already existed in pharmadex-drugs.products but were never exposed through
    // the packages view. atc_group is the plain-language therapeutic class, composition_text the full
    // composition sentence, product_description the tablet's physical appearance, claims the
    // manufacturer's bullet claims. Each is null on most rows, so every block that reads them hides.
    @SerialName("atc_group_en") val atcGroupEn: String? = null,
    @SerialName("atc_group_ar") val atcGroupAr: String? = null,
    @SerialName("composition_text_en") val compositionTextEn: String? = null,
    @SerialName("composition_text_ar") val compositionTextAr: String? = null,
    @SerialName("product_description_en") val productDescriptionEn: String? = null,
    @SerialName("product_description_ar") val productDescriptionAr: String? = null,
    @SerialName("claims_en") val claimsEn: String? = null,
    @SerialName("claims_ar") val claimsAr: String? = null,

    // Standardized form/route (product_form_route via packages) and EDA registration fields
    @SerialName("dosage_form_std") val dosageFormStd: String? = null,
    @SerialName("dosage_form_std_ar") val dosageFormStdAr: String? = null,
    @SerialName("route_std") val routeStd: String? = null,
    @SerialName("route_std_ar") val routeStdAr: String? = null,
    @SerialName("registration_no") val registrationNo: String? = null,
    @SerialName("registration_type") val registrationType: String? = null,
    @SerialName("marketing_type") val marketingType: String? = null,
    @SerialName("license_status") val licenseStatus: String? = null,
    @SerialName("pricing_status") val pricingStatus: String? = null,
    @SerialName("shelf_life_months") val shelfLifeMonths: Double? = null,
    @SerialName("legacy_storage_shelf_life_en") val legacyStorageShelfLifeEn: String? = null,

    @SerialName("uploaded_at") val uploadedAt: String? = null,
    @SerialName("text_approval") val textApproval: String? = null,
    @SerialName("text_approval_note") val textApprovalNote: String? = null,
    @SerialName("fill_sources") val fillSources: String? = null,
    @SerialName("generated_id") val generatedId: String? = null,
    @SerialName("basic_completeness") val basicCompleteness: String? = null,
    @SerialName("basic_completeness_note") val basicCompletenessNote: String? = null,

    // F1: real DDInter ingredient ids for this package (packages.ingredient_ids, bigint[]).
    // Resolved at the cloud boundary so nothing downstream ever uses row_no as an ingredient id.
    // Null/empty means the row carries no mapping yet - callers must treat that as "unknown",
    // never as a fallback to row_no.
    @SerialName("ingredient_ids") val ingredientIds: List<Long>? = null,

    val sourceDb: String? = null,

    /**
     * api.product_leaflet_state: "available", "not_usable" or "none". Kept so the screen can tell the
     * three empty states apart, because they are three different facts: a leaflet we have, a leaflet
     * that is the wrong leaflet for this medicine, and a medicine with no leaflet at all. Null when the
     * question could not be answered, which shows nothing extra rather than a claim.
     */
    @SerialName("leaflet_state") val leafletState: String? = null
) {
    fun registrationDisplay(ar: Boolean): String? {
        val n = registrationNo?.trim()?.takeIf { it.isNotEmpty() }
        return if (productId?.startsWith("NEDA", ignoreCase = true) == true || n?.startsWith("NEDA", ignoreCase = true) == true) {
            if (ar) "غير مسجل بهيئة الدواء" else "Not registered with EDA"
        } else n
    }

    /**
     * The manufacturer's claims as bullet lines, plus whether the list had to fall back to English.
     * Null when the row carries no claims at all, which is the usual case (claims_ar is filled on
     * about 5% of drugs), so the claims card simply does not render.
     */
    fun claimsList(ar: Boolean): Pair<Boolean, List<String>>? {
        fun split(v: String?): List<String> = v?.lines()
            ?.map { it.trim().removePrefix("•").trim() }
            // Some rows carry the whole list inside one line, separated by "•"; split those too so the
            // card renders real bullets instead of one long paragraph.
            ?.flatMap { it.split(" • ", "•").map { s -> s.trim() } }
            ?.filter { it.isNotBlank() } ?: emptyList()
        val a = split(claimsAr)
        val e = split(claimsEn)
        return when {
            ar && a.isNotEmpty() -> false to a
            ar && e.isNotEmpty() -> true to e
            !ar && e.isNotEmpty() -> false to e
            !ar && a.isNotEmpty() -> true to a
            else -> null
        }
    }

    fun buildClinicalSections(): List<DetailSectionItem> {
        val list = mutableListOf<DetailSectionItem>()

        // The leaflet sections come from a PDF line-wrap dump: every physical line carries a
        // bullet and sentences are cut mid-clause. LeafletText merges them back at render time,
        // and hand-translates the Latin medical terms in the Arabic ones (Moa, 2026-12-06).
        // Stored data is untouched.
        val leafletKeys = setOf(
            "indications", "dosage", "contraindications", "warnings", "adverse_effects",
            "interactions", "pregnancy_lactation", "overdose", "pharmacology", "driving"
        )
        fun addIfPresent(key: String, enLabel: String, arLabel: String, enVal: String?, arVal: String?) {
            // Only the leaflet sections carry the PDF line-wrap artifact; every other section keeps
            // its own line breaks exactly as before.
            val leaflet = key in leafletKeys
            val en = if (leaflet) LeafletText.normalize(enVal) else enVal?.trim()
            val ar = if (leaflet) LeafletText.localizeArabic(LeafletText.normalize(arVal)) else arVal?.trim()
            // The catalogue appends notes about itself to some rows' own text. They are not leaflet
            // prose and a patient must never read one, so they are dropped here, at display time,
            // for every screen that renders sections. The stored catalogue text is untouched.
            val enClean = stripCatalogueNotes(en)
            val arClean = stripCatalogueNotes(ar)
            if (!enClean.isNullOrBlank() || !arClean.isNullOrBlank()) {
                list.add(DetailSectionItem(key, enLabel, arLabel, enClean, arClean))
            }
        }

        addIfPresent("active_ingredients", "Active Ingredients", "المواد الفعالة", activeIngredientEn ?: ingredientsSummaryEn, activeIngredientAr ?: ingredientsSummaryAr)
        // Composition & Strength is the ingredient WITH its strength ("Ambroxol hydrochloride 15 mg"),
        // not the strength on its own: a bare strength says nothing about what it belongs to (Moa, 26263).
        // Nothing is translated: when the row has no ingredient in that language, the strength stands alone.
        fun withStrength(ingredient: String?, strength: String?): String? {
            val i = ingredient?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
            val st = strength?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
            return when {
                i != null && st != null -> if (st.lowercase().contains(i.lowercase())) st else "$i $st"
                i != null -> i
                else -> st
            }
        }
        // The catalog's composition sentence ("يحتوي كل قرص على 500 مجم باراسيتامول و65 مجم كافيين")
        // leads the section; the ingredient+strength line follows only when the sentence does not
        // already name the ingredient, so the same facts are not printed twice.
        fun compBlock(text: String?, ingredient: String?, strength: String?): String? {
            val t = text?.trim()?.takeIf { it.isNotBlank() }
            val s = withStrength(ingredient, strength)
            if (t == null) return s
            if (s == null) return t
            val ing = ingredient?.trim()?.takeIf { it.isNotBlank() }
            return if (ing != null && t.contains(ing, ignoreCase = true)) t else "$t\n$s"
        }
        // Arabic keeps the catalog's own composition sentence when it already names the
        // ingredients (Yasmin: "يحتوي كل قرص على إيثينيل إستراديول 0.030 مجم ودروسبيرينون 3 مجم").
        // Only when it does not does LeafletText build the per-ingredient strength sentence, and
        // it builds it only when the numbers pair with the ingredients; otherwise nothing is shown.
        fun compBlockAr(text: String?, ingredient: String?, strength: String?): String? {
            val t = text?.trim()?.takeIf { it.isNotBlank() && it != "null" }
            val sentence = LeafletText.strengthSentence(ingredient, strength, null)
            val firstIng = LeafletText.firstIngredient(ingredient)
            return when {
                t == null -> sentence
                firstIng != null && t.contains(firstIng, ignoreCase = true) -> t
                sentence != null -> "$t\n$sentence"
                else -> t
            }
        }
        addIfPresent("composition", "Composition & Strength", "التركيب والتركيز",
            compBlock(compositionTextEn, activeIngredientEn ?: ingredientsSummaryEn, nameStrengthEn),
            compBlockAr(compositionTextAr, activeIngredientAr ?: ingredientsSummaryAr, nameStrengthAr))
        addIfPresent("form_mfg", "Form & Manufacturer", "الشكل الصيدلاني والشركة المصنعة", formManufacturerEn, formManufacturerAr)
        addIfPresent("std_form", "Standardized Form", "الشكل الموحد", dosageFormStd, dosageFormStdAr)
        addIfPresent("route", "Route of Administration", "طريق الاستعمال", routeStd, routeStdAr)
        addIfPresent("indications", "Indications", "دواعي الاستعمال", indicationsEn, indicationsAr)
        addIfPresent("dosage", "Dosage & Administration", "الجرعة وطريقة الاستعمال", dosageEn, dosageAr)
        addIfPresent("contraindications", "Contraindications", "موانع الاستعمال", contraindicationsEn, contraindicationsAr)
        addIfPresent("warnings", "Warnings & Precautions", "التحذيرات والاحتياطات", warningsEn, warningsAr)
        addIfPresent("adverse_effects", "Adverse Effects", "الآثار الجانبية", adverseEffectsEn, adverseEffectsAr)
        addIfPresent("interactions", "Drug Interactions", "التداخلات الدوائية", interactionsEn, interactionsAr)
        addIfPresent("pregnancy_lactation", "Pregnancy & Lactation", "الحمل والرضاعة", pregnancyLactationEn, pregnancyLactationAr)
        addIfPresent("overdose", "Overdose Management", "الجرعة الزائدة وعلاجها", overdoseEn, overdoseAr)
        val storageEnFull = listOfNotNull(
            storageShelfLifeEn?.trim()?.takeIf { it.isNotBlank() },
            shelfLifeMonths?.let { "Shelf life: ${if (it % 1.0 == 0.0) it.toLong() else it} months" },
            legacyStorageShelfLifeEn?.trim()?.takeIf { it.isNotBlank() }?.let { "Leaflet shelf life: $it" }
        ).joinToString("\n").ifBlank { null }
        val storageArFull = listOfNotNull(
            storageShelfLifeAr?.trim()?.takeIf { it.isNotBlank() },
            shelfLifeMonths?.let { "مدة الصلاحية: ${if (it % 1.0 == 0.0) it.toLong() else it} شهر" }
        ).joinToString("\n").ifBlank { null }
        addIfPresent("storage", "Storage & Shelf Life", "الحفظ ومدة الصلاحية", storageEnFull, storageArFull)
        addIfPresent("driving", "Driving & Using Machines", "القيادة واستخدام الآلات", drivingMachinesEn, drivingMachinesAr)
        addIfPresent("pharmacology", "Pharmacological Properties", "الخواص الدوائية والفارماكولوجية", pharmacologyEn, pharmacologyAr)
        addIfPresent("packs_price", "Packaging & Price", "العبوة والسعر الرسمي", packsPriceEn, packsPriceAr)
        // The ATC line arrives with the same bullet noise, plus a stray "(" and a truncated code.
        addIfPresent("atc", "ATC Classification", "التصنيف التشريحي العلاجي الكيميائي (ATC)",
            LeafletText.cleanAtc(atcEn), LeafletText.cleanAtc(atcAr))

        val regLinesEn = listOfNotNull(
            registrationDisplay(false)?.let { "Registration No: $it" },
            registrationType?.let { "Type: $it" },
            marketingType?.let { "Marketing: $it" },
            licenseStatus?.let { "License: $it" },
            pricingStatus?.let { "Pricing: $it" }
        ).joinToString("\n").ifBlank { null }
        val regLinesAr = listOfNotNull(
            registrationDisplay(true)?.let { "رقم التسجيل: $it" },
            registrationType?.let { "نوع التسجيل: ${CatalogLocalize.registrationType(it, true)}" },
            marketingType?.let { "التسويق: $it" },
            licenseStatus?.let { "الترخيص: ${CatalogLocalize.licenseStatus(it, true)}" },
            pricingStatus?.let { "التسعير: $it" }
        ).joinToString("\n").ifBlank { null }
        addIfPresent("eda_registration", "EDA Registration", "التسجيل بهيئة الدواء", regLinesEn, regLinesAr)

        if (!productId.isNullOrBlank()) {
            addIfPresent("product_id", "Internal Catalog ID", "معرّف السجل الداخلي", productId, productId)
        }
        if (!textApproval.isNullOrBlank() || !textApprovalNote.isNullOrBlank()) {
            val noteEn = listOfNotNull(textApproval?.let { "Status: $it" }, textApprovalNote).joinToString("\n")
            val noteAr = listOfNotNull(textApproval?.let { "الحالة: $it" }, textApprovalNote).joinToString("\n")
            addIfPresent("eda_audit", "EDA Data Review & Audit", "اعتماد ومراجعة هيئة الدواء", noteEn, noteAr)
        }

        return list
    }
}
