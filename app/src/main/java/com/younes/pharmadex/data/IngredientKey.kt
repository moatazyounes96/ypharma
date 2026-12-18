package com.younes.pharmadex.data

/**
 * The key two products have to share to count as the same active ingredient.
 *
 * The catalogue keeps the salt and the hydrate inside the ingredient name ("Amoxicillin trihydrate",
 * "Ciprofloxacin hydrochloride monohydrate", "Sodium valproate" on one row and "valproate Sodium" on
 * another). The same-ingredient list matched that string exactly, so one substance was split into
 * several groups: of the 1300 drugs in the catalogue, 161 sat in a group smaller than their substance
 * (2026-12-11 QA, e.g. Azithromycin 53 products vs Azithromycin dihydrate 70, Amoxicillin 46 vs
 * Amoxicillin trihydrate 17). The key drops the salt, the hydrate and the grade words and keeps the
 * substance, one part at a time, so a combination still only matches the same combination.
 *
 * Cations stay in the key on purpose: "Sodium chloride" and "Potassium chloride" are different
 * products and must not be listed as each other's alternative. Their order does not matter, so
 * "Sodium valproate" and "valproate Sodium" meet.
 */
object IngredientKey {

    /** Salt, ester-salt, hydrate and grade words that never identify the substance on their own. */
    private val DROP = setOf(
        "hydrochloride", "hcl", "hydrobromide", "hbr", "sulfate", "sulphate", "nitrate", "phosphate",
        "acetate", "citrate", "tartrate", "maleate", "fumarate", "succinate", "besilate", "besylate",
        "mesylate", "mesilate", "tosylate", "dihydrate", "monohydrate", "trihydrate", "sesquihydrate",
        "anhydrous", "anhydrate", "hydrate", "microfined", "nlt", "bp", "usp", "ep", "base"
    )

    /** Hydrate and pharmacopoeia-grade words that can always be stripped even on inorganic salts. */
    private val HYDRATE_OR_GRADE = setOf(
        "dihydrate", "monohydrate", "trihydrate", "sesquihydrate",
        "anhydrous", "anhydrate", "hydrate", "microfined", "nlt", "bp", "usp", "ep", "base"
    )

    /** Bare inorganic cations/elements whose anion defines a clinically distinct drug (e.g., Mg sulfate vs Mg citrate). */
    private val BARE_ELEMENTS = setOf(
        "sodium", "potassium", "calcium", "magnesium", "ferrous", "ferric", "iron", "zinc", "lithium", "barium", "aluminum", "aluminium"
    )

    /** The key for one ingredient string, or "" when nothing is left to match on. */
    fun of(ingredient: String?): String = (ingredient ?: "")
        .lowercase()
        .split('+')
        .map { part ->
            val raw = part.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
            val stripped = raw.filter { it !in DROP }
            val kept = if (stripped.size == 1 && stripped[0] in BARE_ELEMENTS) {
                raw.filter { it !in HYDRATE_OR_GRADE }
            } else {
                stripped
            }
            kept.sorted().joinToString(" ")
        }
        .filter { it.isNotBlank() }
        .sorted()
        .joinToString("+")

    /** The cation a salt name may start with. It never names the substance, so it is not the search term. */
    private val CATIONS = setOf("sodium", "potassium", "calcium", "magnesium")

    /**
     * A substring to send the server so it returns every candidate row for [ingredient], wide enough
     * to include the salt and hydrate spellings and narrow enough to stay one substance. The caller
     * still compares [of] on each row: the substring only decides what is fetched.
     *
     * A salt name can put the cation first ("Sodium valproate"), and searching for "sodium" would
     * fetch every sodium salt in the catalogue instead of this substance (main, 2026-12-11: five
     * valproate rows saw 5 candidates instead of 23, one saw none). So a leading cation is skipped
     * and the substance after it is the term.
     */
    fun lookupTerm(ingredient: String?): String {
        val tokens = (ingredient ?: "")
            .lowercase()
            .split('+')
            .firstOrNull()
            ?.split(Regex("[^a-z0-9]+"))
            ?.filter { it.isNotBlank() && it !in DROP && it.length >= 4 }
            .orEmpty()
        return tokens.firstOrNull { it !in CATIONS } ?: tokens.firstOrNull().orEmpty()
    }
}
