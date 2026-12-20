package com.younes.pharmadex

/**
 * The one place a department is named, in both languages.
 *
 * Before this, the app carried the same department under different words on different screens: herbal
 * read الأعشاب on a recent row, عشبي on a card badge and أعشاب on a form chip, and biocides read
 * المبيدات والمطهرات الحيوية and مبيد حيوي. Wording approved by the user on 2026-12-09 18:25, and these
 * strings are his, not translations: do not reword them without asking.
 *
 * [categoryLabelAr] and [categoryLabelEn] are the full names, for a chip, a suggestion row and any line
 * that has room. [categoryShortAr] and [categoryShortEn] are the badge forms, for a card where the full
 * name would not fit. Both forms live here so a screen picks a form, never a second table.
 *
 * The catalogue's department codes are plural ("supplements", "devices") and the old app used singular
 * keys, so both spellings resolve here. [isDepartmentCode] answers "is this string a department rather
 * than a product's own text", which is what a screen showing a subtitle actually needs to know; nothing
 * should compare a department code against a literal list of its own.
 */
object CategoryLabels {

    /** Department codes as the catalogue's api reports them, in the order the chips show them. */
    val DEPARTMENTS = listOf("drugs", "cosmetics", "supplements", "herbal", "biological", "biocides", "devices")

    /** Normalize singular or synonym department codes to the canonical seven catalog department IDs. */
    fun normalizeDepartment(key: String?): String = when (val k = key?.trim()?.lowercase().orEmpty()) {
        "drug" -> "drugs"
        "cosmetic" -> "cosmetics"
        "supplement" -> "supplements"
        "biocide", "pesticides", "disinfectants" -> "biocides"
        "device" -> "devices"
        else -> k
    }

    private fun key(key: String?): String = normalizeDepartment(key)

    /** The full Arabic name of a department, or "" for a string that is not a department. */
    fun categoryLabelAr(key: String?): String = when (key(key)) {
        "drugs" -> "الأدوية البشرية"
        "cosmetics" -> "مستحضرات التجميل والعناية"
        "supplements" -> "المكملات الغذائية"
        "herbal" -> "الأعشاب"
        "biological" -> "المستحضرات الحيوية واللقاحات"
        "biocides" -> "المبيدات والمطهرات الحيوية"
        "devices" -> "الأجهزة الطبية"
        else -> ""
    }

    /** The full English name of a department, or "" for a string that is not a department. */
    fun categoryLabelEn(key: String?): String = when (key(key)) {
        "drugs" -> "Human Medicines"
        "cosmetics" -> "Cosmetics"
        "supplements" -> "Supplements"
        "herbal" -> "Herbal"
        "biological" -> "Biologicals"
        "biocides" -> "Biocides"
        "devices" -> "Medical Devices"
        else -> ""
    }

    /** The badge form, Arabic. Shorter than the chip on purpose; still the same department. */
    fun categoryShortAr(key: String?): String = when (key(key)) {
        "drugs" -> "أدوية بشرية"
        "cosmetics" -> "مستحضرات تجميل"
        "supplements" -> "مكملات غذائية"
        "herbal" -> "أعشاب"
        "biological" -> "مستحضرات حيوية"
        "biocides" -> "مبيدات ومطهرات"
        "devices" -> "أجهزة طبية"
        else -> ""
    }

    /** The badge form, English. */
    fun categoryShortEn(key: String?): String = when (key(key)) {
        "drugs" -> "Medicines"
        "cosmetics" -> "Cosmetics"
        "supplements" -> "Supplements"
        "herbal" -> "Herbal"
        "biological" -> "Biologicals"
        "biocides" -> "Biocides"
        "devices" -> "Devices"
        else -> ""
    }

    /**
     * True for the departments that carry a dose rule and interaction pairs: drugs and biological only
     * (catalog.department.is_drug). The other five have neither by design, so a screen must hide those
     * sections entirely rather than render an empty one that explains itself.
     */
    fun isDrugDepartment(key: String?): Boolean = key(key) == "drugs" || key(key) == "biological"

    /** True when the string names a department, so a screen showing it as a subtitle would repeat itself. */
    fun isDepartmentCode(key: String?): Boolean = key(key).isNotEmpty() && categoryLabelEn(key).isNotEmpty()
}

/**
 * The Arabic name of a department, for the screens that already called this by its old top-level name.
 * Kept as a thin alias so there is still exactly one table: it delegates and holds no strings.
 */
fun categoryLabelAr(key: String?): String = CategoryLabels.categoryLabelAr(key)
