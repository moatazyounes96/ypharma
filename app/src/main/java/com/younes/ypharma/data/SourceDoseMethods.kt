package com.younes.ypharma.data

/** Group source records for navigation only. Classification never parses dose prose or calculates a dose. */
internal val sourceDoseMethodOrder = listOf("weight", "age", "fixed")

internal fun sourceDoseMethod(rule: GenericDoseRule): String? {
    if (!rule.usable || rule.doseText.isNullOrBlank()) return null
    return when (rule.calcMethod?.trim()?.lowercase()) {
        "weight", "per_kg", "per kg", "mg/kg" -> "weight"
        "age", "age_based", "by age" -> "age"
        "fixed", "fixed_dose", "fixed dose" -> "fixed"
        // An explicit unsupported method (e.g. renal, BSA) must not be relabelled as fixed.
        null, "", "unspecified", "—" -> when {
            rule.doseValue is DoseValue.Weight || rule.weightMinKg != null || rule.weightMaxKg != null ||
                rule.dosePerKg?.any(Char::isDigit) == true -> "weight"
            rule.ageMin != null || rule.ageMax != null -> "age"
            rule.doseValue is DoseValue.Single -> "fixed"
            else -> null
        }
        else -> null
    }
}

internal fun sourceDosesByMethod(product: ProductDose): Map<String, List<GenericDoseRule>> {
    val grouped = product.shownRules.mapNotNull { rule -> sourceDoseMethod(rule)?.let { it to rule } }
        .groupBy({ it.first }, { it.second })
    return sourceDoseMethodOrder.mapNotNull { key -> grouped[key]?.let { key to it } }.toMap()
}

/** Use a typed number as a standalone figure only when it is the entire quoted dose. */
internal fun sourceDoseFigure(rule: GenericDoseRule): String? {
    if (!rule.usable || rule.doseValue is DoseValue.Weight) return null
    val figure = rule.heroFigure ?: return null
    val quote = rule.doseText?.trim()?.let(::latinDigits)
    return figure.takeIf { quote.equals(it, ignoreCase = true) }
}
