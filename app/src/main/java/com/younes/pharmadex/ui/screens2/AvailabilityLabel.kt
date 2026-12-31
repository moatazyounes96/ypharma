package com.younes.pharmadex.ui.screens2

import androidx.compose.ui.graphics.Color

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

/**
 * The ink a status takes when it is drawn straight on the sky band, where no chip sits behind it.
 *
 * Each is the app's own status hue from the result card's pill - #047857 green, #B45309 amber,
 * #B91C1C red - taken to the depth that hue needs on this cyan. The pill's inks themselves measure
 * 1.94, 1.77 and 2.28 to 1 on the band's left stop, which is not readable; these measure 4.43, 4.47
 * and 4.21 there, and 5.19, 5.24 and 4.93 on the right stop. The hue still carries the state, and
 * the word stays readable, which is the trade the band forces.
 */
internal fun availabilityBandInk(status: String?): Color = when (status?.trim()?.lowercase()) {
    "available" -> Color(0xFF033B30)
    "scarce" -> Color(0xFF5C1F0B)
    "unavailable" -> Color(0xFF6B1717)
    else -> Color(0xFF062B3A)
}
