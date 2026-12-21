package com.younes.pharmadex.ui.screens2

/** Status from the prices pack, not a live pharmacy check. Unknown codes are not negatives. */
internal fun availabilityLabel(status: String?, arabic: Boolean): String = when (status?.trim()?.lowercase()) {
    "available" -> if (arabic) "متوفر" else "Available"
    "scarce" -> if (arabic) "شحيح" else "Scarce"
    "unavailable" -> if (arabic) "غير موجود" else "Not found"
    else -> if (arabic) "لا توجد بيانات" else "No data recorded"
}
