package com.younes.pharmadex

import com.younes.pharmadex.data.NameIndex
import com.younes.pharmadex.ui.screens2.shapeSuggestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The suggestion list moved out of composition on 14 Dec 2026, from a `remember(query)` during the
 * frame to the debounced search block on a background dispatcher. The owner's condition: the list
 * must not change. So the behaviour the inline expression had is written out here as a plain loop,
 * independently of the code under test, and the two are compared over a corpus built to hit every
 * edge it had.
 */
class HomeSuggestionsShapeTest {

    private fun hit(en: String, ar: String? = null, tier: Int = 0) =
        NameIndex.Hit(NameIndex.Entry(en = en, ar = ar, category = "drugs", rowNo = 1L, sourceDb = "v3"), tier)

    /** The inline expression's behaviour, written as a loop rather than as the same chain. */
    private fun reference(ranked: List<NameIndex.Hit>, ar: Boolean, limit: Int = 6): List<String> {
        val seen = HashSet<String>()
        val out = ArrayList<String>(limit)
        for (h in ranked) {
            val raw = if (ar) (h.entry.ar ?: h.entry.en) else h.entry.en
            val name = raw.trim()
            if (name.isEmpty()) continue
            if (!seen.add(name.lowercase())) continue
            out.add(name)
            if (out.size == limit) break
        }
        return out
    }

    private val corpus = listOf(
        listOf(hit("Panadol"), hit("Panadol Extra"), hit("Panadol Migraine")),
        listOf(hit("  Panadol  "), hit("Panadol"), hit("PANADOL"), hit("panadol")),
        listOf(hit(""), hit("   "), hit("Panadol"), hit("")),
        listOf(hit("A"), hit("B"), hit("C"), hit("D"), hit("E"), hit("F"), hit("G"), hit("H")),
        listOf(hit("X", tier = 5), hit("X"), hit("Y", tier = 5)),
        listOf(hit("بانادول", "بانادول إكسترا"), hit("Panadol", null)),
        listOf(hit("Arabic only", "بانادول"), hit("Null arabic", null)),
        emptyList(),
        (1..30).map { hit("Name $it") },
        (1..30).map { hit("Name ${it % 3}") },
    )

    @Test
    fun shapingMatchesTheInlineExpressionInBothLanguages() {
        for (ar in listOf(false, true)) {
            for (hits in corpus) {
                assertEquals(
                    "ar=$ar hits=${hits.map { it.entry.en }}",
                    reference(hits, ar),
                    shapeSuggestions(hits, ar),
                )
            }
        }
    }

    @Test
    fun arabicFallsBackToTheEnglishNameAndBlankEntriesAreDropped() {
        val hits = listOf(hit("", null), hit("Panadol", null), hit("  ", "  "), hit("Aspirin", "أسبرين"))
        assertEquals(listOf("Panadol", "أسبرين"), shapeSuggestions(hits, ar = true))
        assertEquals(listOf("Panadol", "Aspirin"), shapeSuggestions(hits, ar = false))
    }

    @Test
    fun theListIsCappedAtSixDistinctNames() {
        val many = (1..40).map { hit("Panadol $it") }
        assertEquals(6, shapeSuggestions(many, ar = false).size)
        // The cap is applied after de-duplication, which is what makes 24 ranked candidates enough.
        val dupes = (1..40).map { hit("Panadol") }
        assertEquals(listOf("Panadol"), shapeSuggestions(dupes, ar = false))
        assertTrue(shapeSuggestions(emptyList(), ar = false).isEmpty())
    }
}
