package com.younes.pharmadex.data

/** The pack explicitly marks these non-numeric answers; `dose_value_kind=none` is not enough. */
internal val GenericDoseRule.isAnsweredWithoutDose: Boolean
    get() = doseShape == "answered_no_dose" && !doseText.isNullOrBlank()

internal val GenericDoseRule.canShowSourceAnswer: Boolean
    get() = !doseText.isNullOrBlank() && (usable || isAnsweredWithoutDose)

/** Group source records for navigation only. Classification never parses dose prose or calculates a dose. */
internal val sourceDoseMethodOrder = listOf("weight", "age", "bsa", "renal", "fixed")

internal fun sourceDoseMethod(rule: GenericDoseRule): String? {
    if (!rule.canShowSourceAnswer || rule.isAnsweredWithoutDose) return null
    return when (rule.calcMethod?.trim()?.lowercase()) {
        "weight", "per_kg", "per kg", "mg/kg" -> "weight"
        "age", "age_based", "by age" -> "age"
        "bsa", "per_m2", "per m2", "mg/m2" -> "bsa"
        "renal", "crcl" -> "renal"
        "fixed", "fixed_dose", "fixed dose" -> "fixed"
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
    if (!rule.usable || rule.isAnsweredWithoutDose || rule.doseValue is DoseValue.Weight) return null
    val figure = rule.heroFigure ?: return null
    val quote = rule.doseText?.trim()?.let(::latinDigits)
    return figure.takeIf { quote.equals(it, ignoreCase = true) }
}

/** Use the curated Arabic labels when available. The English labels are the older-pack fallback. */
private fun sourceDoseLabel(english: String?, arabicText: String?, arabic: Boolean): String? =
    arabicText?.takeIf { arabic && it.isNotBlank() } ?: english?.takeIf { it.isNotBlank() }

internal fun sourceDoseIndication(rule: GenericDoseRule, arabic: Boolean): String? =
    sourceDoseLabel(rule.indication, rule.indicationAr, arabic)

internal fun sourceDoseFrequency(rule: GenericDoseRule, arabic: Boolean): String? =
    sourceDoseLabel(rule.frequencyText, rule.frequencyAr, arabic)

internal fun sourceDoseRoute(rule: GenericDoseRule, arabic: Boolean): String? =
    sourceDoseLabel(rule.routeForm, rule.routeAr, arabic)

private fun recordedAmount(raw: String?): String? = raw?.let(::latinDigits)?.trim()?.toBigDecimalOrNull()
    ?.takeIf { it.signum() > 0 }?.stripTrailingZeros()?.toPlainString()

/** These are recorded fields, not calculated or borrowed from a clinical maximum. */
internal fun sourceDoseDailyTotal(rule: GenericDoseRule, unitLabel: (String) -> String): String? {
    val unit = rule.totalDailyUnit?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val low = recordedAmount(rule.totalDailyLow)
    val high = recordedAmount(rule.totalDailyHigh)
    val amount = when {
        low != null && high != null -> when {
            low.toBigDecimal() > high.toBigDecimal() -> return null
            low == high -> low
            else -> "$low–$high"
        }
        low != null -> low
        high != null -> "≤ $high"
        else -> return null
    }
    return "$amount ${unitLabel(unit)}"
}

internal fun sourceDoseElementalLine(rule: GenericDoseRule, arabic: Boolean, unitLabel: (String) -> String): String? {
    val value = recordedAmount(rule.elementalAmount) ?: return null
    val unit = rule.elementalUnit?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val amount = "$value ${unitLabel(unit)}"
    val iron = rule.doseText?.contains(Regex("\\belemental iron\\b", RegexOption.IGNORE_CASE)) == true
    return if (iron) {
        if (arabic) "يعادل $amount حديد عنصري" else "Equals $amount elemental iron"
    } else if (arabic) "الكمية العنصرية: $amount" else "Elemental amount: $amount"
}
