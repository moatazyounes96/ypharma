package com.younes.pharmadex.data

/**
 * One company, spelled however the sheet or the catalogue spelled it.
 *
 * His defect of 24 Dec 2026: a company page did not list the company's products. The cause was the
 * predicate, not the page - the company list matched `co_key LIKE '%eva%'`, a free-text substring
 * over a squashed key, so a company whose key merely contained those letters came in, and the same
 * company written "EVA Pharma" in one place and "EVA Pharma Co." in another became two companies
 * with two different lists.
 *
 * A company is now its name with the legal and descriptive words removed: "EVA Pharma",
 * "EVA Pharma Co.", "EVA Pharmaceutical Industries" and "EVA" are one key, "eva". The comparison is
 * exact-or-prefix on that key, never a substring in the middle of a word, so "Geneva Pharma" is not
 * EVA. The card's number and the page's list call this same object, so they cannot disagree.
 */
internal object CompanyKey {

    /**
     * Words that describe the legal shape of a company rather than the company: dropped before the
     * comparison, in both languages' transliterations, and nothing else is.
     */
    private val STOP = setOf(
        "co", "company", "companies", "comp",
        "pharma", "pharm", "pharmaceutical", "pharmaceuticals", "pharmaceutics",
        "industries", "industry", "industrial", "factories", "factory",
        "ltd", "limited", "llc", "inc", "corp", "corporation", "sae", "sae", "jsc", "plc",
        "the", "for", "and", "of", "group", "holding", "holdings",
        "labs", "lab", "laboratories", "laboratory",
        "egypt", "misr", "international", "intl", "global", "trading", "import", "export",
        "medical", "medicale", "medicales", "pharmacie", "pharmacies",
    )

    /** The comparison key: lowercase letters and digits only, minus the words above. */
    fun canonical(raw: String?): String {
        val text = raw?.trim()?.lowercase() ?: return ""
        if (text.isEmpty()) return ""
        val cleaned = text
            .replace(Regex("[\\p{Punct}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        val kept = cleaned.split(' ')
            .filter { it.isNotEmpty() && it !in STOP }
            .joinToString("")
        return kept.ifEmpty { cleaned.replace(" ", "") }
    }

    /**
     * True when a product's company is the company being asked for.
     *
     * Exact, or the product's key extends the wanted one ("amoun" vs "amounpharma"). Never the other
     * way round: a wanted key that merely starts with a product's key would pull in every shorter
     * name that happens to share its first letters.
     */
    fun matches(productCompany: String?, wantedKey: String): Boolean {
        val wanted = canonical(wantedKey)
        if (wanted.isEmpty()) return false
        val product = canonical(productCompany)
        if (product.isEmpty()) return false
        return product == wanted || product.startsWith(wanted)
    }

    /** The same test when both sides are already canonical keys. */
    fun keyMatches(productKey: String, wanted: String): Boolean =
        wanted.isNotEmpty() && productKey.isNotEmpty() &&
            (productKey == wanted || productKey.startsWith(wanted))
}
