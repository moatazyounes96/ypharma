package com.younes.pharmadex.ui.screens2

/** Status from the prices pack, not a live pharmacy check. Unknown codes are not negatives. */
internal fun availabilityLabel(status: String?, arabic: Boolean): String = when (status?.trim()?.lowercase()) {
    "available" -> if (arabic) "متوفر" else "Available"
    "scarce" -> if (arabic) "شحيح" else "Scarce"
    "unavailable" -> if (arabic) "غير موجود" else "Not found"
    else -> if (arabic) "لا توجد بيانات" else "No data recorded"
}

/**
 * True when the pack records an actual availability status for this product.
 *
 * A tile that says "No data recorded" is a panel whose whole content is the absence of data, and
 * those are not drawn (QA round on 1.0.119, 24 Dec 2026). The status itself stays internal: this
 * answers "is there anything to say", not "how available is it".
 */
internal fun availabilityKnown(status: String?): Boolean =
    status?.trim()?.lowercase() in setOf("available", "scarce", "unavailable")
