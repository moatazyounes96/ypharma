package com.younes.pharmadex.data

/**
 * One product's interaction profile, as the two files on the phone can answer it.
 *
 * The pair tables are keyed by active ingredient, not by product, so a product's profile is every
 * recorded pair that touches any of its ingredients. [ingredients] keeps the difference the screen
 * is not allowed to blur: an ingredient the file covers, one it records as checked with no entry,
 * and one it says nothing about are three different facts.
 */
data class InteractionSubstance(
    val ingredientId: String,
    val nameEn: String,
    val nameAr: String?,
    /** The file's own code (PD-ING-…). Null on rows the build has not coded yet. */
    val code: String?,
    /** The ingredient appears in interaction_pair at all. */
    val covered: Boolean,
    /** The file records that this substance was checked and carries no interaction entry. */
    val checkedNone: Boolean,
)

/** One recorded interaction with a partner substance. */
data class InteractionPartner(
    val ingredientId: String,
    val nameEn: String,
    val nameAr: String?,
    val code: String?,
    /** The product's own substance on this pair; set on every row, and the other half of a within-product pair. */
    val ownIngredientName: String? = null,
    /** The file's code for the product's own substance (PD-ING-…), when it carries one. */
    val ownCode: String? = null,
    /** The file's own word for the grade, in whichever language that row was written in. */
    val severity: String,
    val mechanism: String?,
    val management: String?,
    val citation: String?,
    val sourceName: String,
    /** Present on a small minority of rows; null is the normal case and the screen says nothing then. */
    val sourceUrl: String?,
    val evidenceLevel: String?,
    val lowEvidence: Boolean,
    /** True when the partner is another ingredient of the same product (a fixed combination). */
    val withinProduct: Boolean,
    /**
     * The language the pack wrote this row's mechanism and management in, when it says. The screen
     * marks the text with it instead of hiding a row the reader cannot otherwise have: hiding a
     * clinical interaction is worse than showing it in the language the source wrote it in
     * (main, 19 Dec 2026).
     */
    val textLang: String? = null,
)

/**
 * True when a pair's partner is one of the product's own ingredients.
 *
 * The pair file is keyed by ingredient, so a fixed combination's two substances are recorded as a
 * pair with each other, and a product that carries both would be warned against itself. The screen
 * must never show that (owner, 18 Dec 2026: 72 such pairs among the newly reachable products, and
 * 399 in a 5,000-product sample of the older catalogue). Matched by the file's substance code first,
 * then by name, because rows the build has not coded yet carry no code.
 */
internal fun isOwnIngredientPair(
    partnerCode: String?,
    partnerNameEn: String?,
    own: List<InteractionSubstance>,
): Boolean {
    val code = partnerCode?.trim().orEmpty()
    if (code.isNotEmpty() && own.any { it.code?.trim() == code }) return true
    val name = partnerNameEn?.trim()?.lowercase().orEmpty()
    return name.isNotEmpty() && own.any { it.nameEn.trim().lowercase() == name }
}

data class InteractionProfile(
    val productId: Long,
    val productName: String,
    /** The catalogue's own code (PD-MED-…). Null on products the build has not coded yet. */
    val productCode: String?,
    val ingredients: List<InteractionSubstance>,
    /** One row per recorded pair; a partner with several pairs appears once per pair. */
    val partners: List<InteractionPartner>,
    /** Why the build left this product unlinked, when it recorded a reason. */
    val gapReason: String?,
    val dataset: String,
    val licence: String,
    val attribution: String,
    /** The file's own reason for a substance it checked and found nothing for, when it recorded one. */
    val checkedNoneReason: String?,
) {
    val ingredientCount: Int get() = ingredients.size
    val coveredCount: Int get() = ingredients.count { it.covered }
    val hasCoverage: Boolean get() = coveredCount > 0
    /** The product's own ingredients that the file records as checked with no entry. */
    val checkedNone: List<InteractionSubstance> get() = ingredients.filter { it.checkedNone }
}

/**
 * What one search row can say about a product without reading any of its pair texts: whether it is
 * linked to an active ingredient at all, whether any of those ingredients is covered, how many
 * partner substances are recorded, and the grades in the file's own words.
 */
data class RowInteractionSummary(
    val linked: Boolean,
    val covered: Boolean,
    val partners: Int,
    val severityCounts: Map<String, Int>,
    val checkedNone: Boolean,
)

sealed class ProfileLookup {
    data class Loaded(val profile: InteractionProfile) : ProfileLookup()
    data class Failed(val message: String) : ProfileLookup()
    /** The catalogue packs this read needs are not on this phone yet. */
    data object NotInstalled : ProfileLookup()

    /**
     * The product is not in the medicines catalogue this file is keyed against: a cosmetic, a device,
     * or a row the pack no longer carries. There is nothing to read and nothing to blame - it is an
     * answer, not an error (his report of 23 Dec 2026: a cosmetic showed "the interaction file could
     * not be read on this phone" and the tool stopped).
     */
    data class NoData(val rowNo: Long, val productId: String?) : ProfileLookup()
}

/**
 * What a standalone check between two products can answer, and nothing it cannot.
 *
 * The pair file is keyed by active ingredient, so two products meet only where one of A's
 * ingredients is recorded against one of B's. Three answers are kept apart on purpose: a recorded
 * pair, "the file covers both and records no pair between them", and "one of the two has no
 * ingredient linked at all, so there was nothing to compare". The last two are not the same fact,
 * and neither of them is a claim that the two are safe together.
 */
sealed class PairCheck {
    data class Found(
        val partner: InteractionPartner,
        /** The substance on the other product that this pair is recorded against. */
        val otherIngredientName: String,
        /** True when the pair was found from the second product's side and reversed to read A -> B. */
        val reversed: Boolean = false,
    ) : PairCheck()

    /** Both products are linked to covered substances, and the file records no pair between them. */
    data object NoEntry : PairCheck()

    /** One of the two products has no active ingredient linked in the file. */
    data object NoIngredient : PairCheck()

    /**
     * The second pick is the first one (owner, 24 Dec 2026): a medicine is not an interaction with
     * itself, and reading a pair here would invent one.
     */
    data object SameProduct : PairCheck()

    data object NotInstalled : PairCheck()

    data class Failed(val message: String) : PairCheck()
}

/**
 * The pair between two products, if the file records one.
 *
 * Both directions are read: a pair is normally written once, and which of the two products the
 * writer happened to key it on is not something the reader should have to know.
 */
internal fun pairBetween(a: InteractionProfile, b: InteractionProfile): PairCheck {
    if (a.ingredients.isEmpty() || b.ingredients.isEmpty()) return PairCheck.NoIngredient
    val bIds = b.ingredients.map { it.ingredientId }.toSet()
    a.partners.firstOrNull { it.ingredientId in bIds && !it.withinProduct }?.let { partner ->
        val other = b.ingredients.firstOrNull { it.ingredientId == partner.ingredientId }
        return PairCheck.Found(partner, other?.nameEn ?: partner.nameEn)
    }
    val aIds = a.ingredients.map { it.ingredientId }.toSet()
    b.partners.firstOrNull { it.ingredientId in aIds && !it.withinProduct }?.let { partner ->
        val other = a.ingredients.firstOrNull { it.ingredientId == partner.ingredientId }
        return PairCheck.Found(partner, other?.nameEn ?: partner.nameEn, reversed = true)
    }
    return PairCheck.NoEntry
}
