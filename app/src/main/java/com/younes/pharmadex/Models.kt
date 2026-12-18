package com.younes.pharmadex

enum class EntityType(val raw: String) {
    MARKET_ITEM("market_item"),
    MARKET_ITEM_ALIAS("market_item_alias"),
    INGREDIENT("ingredient"),
    EXTERNAL_CANDIDATE("external_candidate");
    companion object {
        fun from(raw: String?): EntityType? = entries.firstOrNull { it.raw == raw }
    }
}

data class SearchHit(
    val entityType: EntityType,
    val entityId: Long,
    val name: String,
    val subtitle: String,
    val status: String,
    val nameAr: String? = null,
    /**
     * The catalogue product's product_id on the new api. This is the identity now: a recent or a saved
     * row opens by it. [entityId] stays as the old numeric key, which is what a row saved before the
     * cutover still carries; such a row goes through resolve_legacy once when it is opened, and a row
     * that does not resolve is dropped from the list rather than shown blank.
     */
    val productId: String? = null
) {
    val id: String get() = "${entityType.raw}-${productId ?: entityId}"
}

data class MarketItem(
    val id: Long, val canonicalName: String,
    val brand: String?, val strength: String?, val form: String?, val pack: String?,
    val parseConfidence: String, val kind: String,
    var arabicAliases: List<String> = emptyList()
)

data class ExternalCandidate(
    val id: Long, val nameEn: String, val nameAr: String?, val arabicKind: String?,
    val scientific: String?, val manufacturer: String?, val drugClass: String?,
    val route: String?, val priceRaw: String?, val status: String
)

data class Ingredient(
    val id: Long, val nameEn: String, val nameAr: String?, val nameArStatus: String?,
    val status: String, val rxcui: String?, val arabicAliasesMechanical: String?
)

data class CandidateIngredientLink(
    val id: Long, val ingredientId: Long, val ingredientName: String,
    val matchedName: String, val status: String, val variantStatus: String
)

data class InteractionRow(
    val id: Long, val ingredientAId: Long, val ingredientBId: Long,
    val ingredientA: String, val ingredientB: String,
    val severity: String, val status: String,
    val sourceRef: String, val sourceVersion: String, val notice: String
)

data class LasaHit(
    val id: Long, val aType: String, val aId: Long, val nameA: String,
    val bType: String, val bId: Long, val nameB: String,
    val similarity: Double, val reason: String, val status: String, val notice: String
)

data class OfferRow(
    val id: Long, val item: String, val price: Double,
    val priceText: String, val discountText: String, val dateDisplayed: String,
    val day: Int, val month: Int, val store: String, val governorate: String
)

data class Governorate(val id: Long, val name: String)

data class SourceRow(val name: String, val licenseText: String, val licenseStatus: String, val versionDate: String)

data class DomainStatus(val domain: String, val rows: Int, val status: String, val note: String)
