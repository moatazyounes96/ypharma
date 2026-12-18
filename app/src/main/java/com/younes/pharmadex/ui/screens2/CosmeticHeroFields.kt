package com.younes.pharmadex.ui.screens2

import com.younes.pharmadex.data.PackageDetail
import java.math.BigDecimal

internal data class CosmeticHeroFields(
    val priceNumber: String?,
    val packDescription: String?,
    val ingredients: List<String>,
)

/** Read only the cosmetic fields we actually render. The pack is never inferred from the name. */
internal fun cosmeticHeroFields(p: PackageDetail, arabic: Boolean): CosmeticHeroFields {
    val price = p.priceEgp?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }
    val pack = if (arabic) p.displayPackDescriptionAr else p.displayPackDescriptionEn
    fun names(s: String?) = s.orEmpty().split('|', '+').map(String::trim).filter(String::isNotEmpty)
    val ingredients = if (arabic) names(p.activeIngredientAr).ifEmpty { names(p.activeIngredientEn) }
        else names(p.activeIngredientEn).ifEmpty { names(p.activeIngredientAr) }
    return CosmeticHeroFields(price, pack?.trim()?.takeIf(String::isNotEmpty), ingredients)
}
