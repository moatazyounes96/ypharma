package com.younes.pharmadex.data

/**
 * Catalog values that arrive as fixed English words and would otherwise print English inside the
 * Arabic page (Moa's rule: the UI never mixes languages). These come straight out of
 * packages.registration_type and packages.license_status, so they are data, not strings in the UI:
 * the only place to translate them is at render time.
 *
 * Only values with a settled Arabic term are mapped. Anything else is returned unchanged rather
 * than guessed, so an unexpected value stays visible instead of becoming an invented label.
 */
object CatalogLocalize {

    private val registrationTypeAr = mapOf(
        "imported" to "مستورد",
        "local" to "محلي",
        "under license" to "تحت الترخيص",
        "toll" to "تصنيع لحساب الغير",
        "f-toll" to "تصنيع لحساب الغير (أجنبي)",
        "bulk" to "سائب",
        "undefined" to "غير محدد"
    )

    private val licenseStatusAr = mapOf(
        "valid" to "ساري",
        "expired" to "منتهي",
        "cancelled" to "ملغي",
        "canceled" to "ملغي",
        "revoked" to "ملغي",
        "suspended" to "موقوف"
    )

    private fun map(table: Map<String, String>, value: String?): String? =
        value?.let { raw -> table[raw.trim().lowercase()] ?: raw }

    /** packages.registration_type: Imported, Local, Toll, F-Toll, Under License, Bulk, Undefined. */
    fun registrationType(value: String?, arabic: Boolean): String? =
        if (arabic) map(registrationTypeAr, value) else value

    /** packages.license_status: Valid, Expired, Cancelled, Revoked, Suspended. */
    fun licenseStatus(value: String?, arabic: Boolean): String? =
        if (arabic) map(licenseStatusAr, value) else value
}
