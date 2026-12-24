package com.younes.pharmadex.data

/**
 * One company, spelled however the sheet or the catalogue spelled it.
 *
 * His defect of 24 Dec 2026: a company page did not list the company's products. The cause was the
 * predicate, not the page - the list matched `co_key LIKE '%eva%'`, a free-text substring over a
 * squashed key, so a company whose key merely contained those letters came in, the same company
 * written "EVA Pharma" in one place and "EVA Pharma Co." in another became two companies with two
 * lists, and the medicines-only department filter hid the rest of what the company makes.
 *
 * A company is now its meaningful words: the legal and descriptive ones are dropped, and the test is
 * "every wanted word appears in the company's own words", never a substring in the middle of a word.
 * So "EVA" covers "Eva", "EVA Cosmetics" and "EVA Pharma for Pharmaceuticals", and "Evatar" is not
 * EVA. A wanted word of five letters or more may also start a longer word, which is how "glaxo"
 * covers "GlaxoSmithKline"; short words must match whole, so "eva" never swallows "evatar".
 *
 * The card's number and the page's list call this same object, so they cannot disagree.
 */
internal object CompanyKey {

    /** Words that describe a company's legal shape or its address rather than the company itself. */
    private val STOP = setOf(
        "co", "company", "companies", "comp",
        "pharma", "pharm", "pharmaceutical", "pharmaceuticals", "pharmaceutics",
        "industries", "industry", "industrial", "factories", "factory",
        "ltd", "limited", "llc", "inc", "corp", "corporation", "sae", "jsc", "plc",
        "the", "for", "and", "of", "group", "holding", "holdings",
        "labs", "lab", "laboratories", "laboratory",
        "egypt", "misr", "international", "intl", "global", "trading", "import", "export",
    )

    private val PUNCT = Regex("[\\p{Punct}]")
    private val SPACES = Regex("\\s+")

    /** The meaningful words of a company name, in order. */
    fun tokens(raw: String?): List<String> {
        val text = raw?.trim()?.lowercase() ?: return emptyList()
        if (text.isEmpty()) return emptyList()
        val cleaned = text.replace(PUNCT, " ").replace(SPACES, " ").trim()
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split(' ').filter { it.isNotEmpty() && it !in STOP }
    }

    /** The comparison key: the meaningful words joined. Kept for keys built by hand. */
    fun canonical(raw: String?): String = tokens(raw).joinToString("")

    /**
     * True when this product's company is the company being asked for.
     *
     * [aliases] are the spellings a company is known by; a product matches when every word of any one
     * alias is present in its own words.
     */
    fun matches(productCompany: String?, aliases: List<String>): Boolean {
        val product = tokens(productCompany)
        if (product.isEmpty()) return false
        for (alias in aliases) {
            val wanted = tokens(alias)
            if (wanted.isEmpty()) continue
            val ok = wanted.all { w ->
                product.any { p -> p == w || (w.length >= 5 && p.startsWith(w)) }
            }
            if (ok) return true
        }
        return false
    }

    /** One spelling, for callers that hold only one. */
    fun matches(productCompany: String?, alias: String): Boolean =
        matches(productCompany, listOf(alias))

    /** The route key for a set of spellings: one company, however many names it is written under. */
    fun routeKey(aliases: List<String>): String =
        aliases.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|")

    fun splitRouteKey(key: String?): List<String> =
        key?.split('|')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
}
