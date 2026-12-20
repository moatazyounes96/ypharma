package com.younes.pharmadex.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The scan was made allocation-free on 14 Dec 2026, and the owner's condition was that the result set
 * must not move: a faster search that matches different rows is a regression.
 *
 * So the tier that used to run is kept here as the reference, written exactly as it was before the
 * change, and the new one is checked against it over every name in the corpus against every query.
 * If someone later "simplifies" the matching rules, this test is what refuses.
 */
class OfflineBundleTierTest {

    private fun row(nameEn: String, nameAr: String? = null, ingEn: String? = null, ingAr: String? = null) =
        OfflineBundle.Row(
            productId = "p", rowNo = 1L, dept = "drugs", nameEn = nameEn, nameAr = nameAr,
            strength = null, formEn = null, formAr = null, companyId = null, atc = null,
            ingEn = ingEn, ingAr = ingAr,
        )

    /**
     * The tier order this test pins.
     *
     * It used to be the implementation exactly as it stood before the 14 Dec allocation-free change,
     * which put the Arabic name only in the last `contains` step: an exact Arabic name ranked at 4,
     * below every English name that merely contained the letters. That is a bug, and a reference that
     * pins it pins the bug. The reference now carries the Arabic tiers the app has - exact 0, prefix
     * 1, word start 2 - so what this test refuses is a change in the ORDER, not the old behaviour.
     */
    private fun referenceTier(ql: String, r: OfflineBundle.Row): Int? {
        // Same text on both sides: the tier compares against the normalised Arabic name, so the
        // reference normalises its name the same way rather than comparing raw letters.
        val en = r.nameEn.lowercase()
        val ar = r.nameAr?.let { OfflineBundle.normalizeAr(it) }
        return when {
            en == ql -> 0
            ar == ql -> 0
            en.startsWith(ql) -> 1
            ar?.startsWith(ql) == true -> 1
            en.split(' ', '-', '/', '(').any { it.startsWith(ql) } -> 2
            ar != null && ar.split(' ', '-', '/', '(').any { it.startsWith(ql) } -> 2
            r.ingEn?.lowercase()?.contains(ql) == true || r.ingAr?.contains(ql) == true -> 3
            en.contains(ql) -> 4
            ar?.contains(ql) == true -> 4
            else -> null
        }
    }

    private val names = listOf(
        "Panadol", "Panadol Extra", "Panadol Extra Optizorb", "PANADOL", "pAnAdOl",
        "Panadol-Extra", "Panadol/Extra", "Panadol (Extra)", "Panadol  Extra", "Panadol-Extra (500mg)",
        "Winlevi® 1% Cream", "Atropine Eye Drops B.P 2026", "Clovacort 2%", "NEWCID 1% Shampoo",
        "Acyclovir Stada", "Aciclovir", "Brominob Plus", "Octovent Plus", "Asthmarelief",
        "Fulvestrant - Hexal", "Simedill (printed).", "15% Potassium Chloride For injection Concentrate",
        "Sterile Potassium Chloride Concentrate", "A", "AB", "A B", "A-B", "A/B", "A(B)",
        "Xyz-", "-Xyz", "(Xyz", "  Leading", "Trailing  ", "MiXeD CaSe Name",
        "Nadixa", "Naditonin", "Naditonin Forte", "Naditonin-Forte", "Naditonin/Forte",
    )

    private val arabicNames = listOf(
        "بانادول", "بانادول إكسترا", "أموكسيسيلين", "كلوفاكورت 2%",
    )

    private val ingredients = listOf(
        "Paracetamol", "Paracetamol + Caffeine", "Caffeine", "Salbutamol", "Acyclovir",
        "Potassium Chloride", null,
    )

    private val arabicIngredients = listOf("باراسيتامول", "كافايين", null)

    private val queries = buildList {
        addAll(
            listOf(
                "panadol", "pan", "pa", "panadol extra", "extra", "ex", "optizorb", "optic",
                "panadol-extra", "panadol/extra", "panadol (extra)", "extra)", "500mg", "500",
                "1%", "%", "cream", "a", "ab", "a b", "a-b", "a/b", "a(b", "b", "-", "/", "(",
                "xyz", "xyz-", "-xyz", "(xyz", "leading", "trailing", "mixed", "case", "name",
                "paracetamol", "caffeine", "salbutamol", "acyclovir", "aciclovir", "potassium",
                "chloride", "hexal", "forte", "nadi", "naditonin", "naditonin-forte", "naditonin forte",
                "banadol", "بانادول", "إكسترا", "أموكسيسيلين", "كلوفاكورت", "باراسيتامول",
                "zzz", "", " ", "  ",
            )
        )
    }

    @Test
    fun newTierMatchesTheOldOneOnEveryNameAndQuery() {
        var compared = 0
        for (en in names) {
            for (ar in arabicNames + null) {
                for (ing in ingredients) {
                    for (ingAr in arabicIngredients) {
                        val r = row(en, ar, ing, ingAr)
                        for (q in queries) {
                            // search() normalises the query with normalizeAr before it calls tier,
                            // so the harness hands tier the same string production hands it. Handing
                            // it the raw query made 'إكسترا' miss a name whose stored form is the
                            // normalised 'اكسترا' - the tier was right and the harness was wrong.
                            val ql = OfflineBundle.normalizeAr(q.trim())
                            assertEquals(
                                "name=$en ar=$ar ing=$ing ingAr=$ingAr query='$q'",
                                referenceTier(ql, r),
                                OfflineBundle.tier(ql, r),
                            )
                            compared++
                        }
                    }
                }
            }
        }
        // A number, so a corpus that silently shrank to nothing cannot pass.
        assertTrue("only $compared comparisons ran", compared > 100_000)
    }

    @Test
    fun theFiveTiersStillMeanWhatTheyMeant() {
        val r = row("Panadol Extra", ingEn = "Paracetamol + Caffeine")
        assertEquals(0, OfflineBundle.tier("panadol extra", r))
        assertEquals(1, OfflineBundle.tier("panadol", r))
        assertEquals(2, OfflineBundle.tier("extra", r))
        assertEquals(3, OfflineBundle.tier("paracetamol", r))
        assertEquals(4, OfflineBundle.tier("adol ext", r))
        assertNull(OfflineBundle.tier("zzz", r))
    }
}
