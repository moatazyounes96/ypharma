package com.younes.ypharma

/**
 * The Arabic label for a catalog category key, in one place.
 *
 * The recent-search rows used to print the raw key whenever the item had no Arabic name, so an
 * Arabic screen showed the English word "cosmetics". Every screen that prints a category in Arabic
 * goes through here, and an unknown key prints nothing rather than an English word.
 */
fun categoryLabelAr(key: String?): String = when (key?.trim()?.lowercase()) {
    "drugs", "drug" -> "الأدوية البشرية"
    "cosmetics", "cosmetic" -> "مستحضرات التجميل والعناية"
    "biocides", "pesticides" -> "المبيدات والمطهرات الحيوية"
    "biological" -> "المستحضرات الحيوية واللقاحات"
    "supplement", "supplements" -> "المكملات الغذائية"
    "herbal" -> "الأعشاب"
    "device", "devices" -> "الأجهزة الطبية"
    else -> ""
}
