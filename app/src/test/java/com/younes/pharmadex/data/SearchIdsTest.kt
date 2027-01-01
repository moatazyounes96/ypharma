package com.younes.pharmadex.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.sql.DriverManager

/** Runs the statements of [SearchIds] on an in-memory SQLite with a trigram index. */
class SearchIdsTest {

    private val db = DriverManager.getConnection("jdbc:sqlite::memory:").also { c ->
        c.createStatement().use {
            it.execute("CREATE TABLE search_row(pd_med TEXT, dept TEXT, name_key TEXT, name_key_ar TEXT)")
            it.execute("CREATE VIRTUAL TABLE product_fts USING fts5(name, ing, tokenize='trigram')")
        }
    }

    @After
    fun close() = db.close()

    private fun product(id: String, name: String, ing: String = "", dept: String = "drugs") {
        val rowId = id.hashCode().toLong()
        db.prepareStatement("INSERT INTO search_row(rowid, pd_med, dept, name_key) VALUES(?,?,?,?)").use {
            it.setLong(1, rowId); it.setString(2, id); it.setString(3, dept); it.setString(4, name)
            it.executeUpdate()
        }
        db.prepareStatement("INSERT INTO product_fts(rowid, name, ing) VALUES(?,?,?)").use {
            it.setLong(1, rowId); it.setString(2, name); it.setString(3, ing)
            it.executeUpdate()
        }
    }

    private fun hits(query: String, dept: String? = null, limit: Int = 80): List<SearchIds.Hit> =
        SearchIds.collect(query, dept, limit, SearchIds.Exec { _, sql, args, onRow ->
            db.prepareStatement(sql).use { st ->
                args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                st.executeQuery().use { rs ->
                    val n = rs.metaData.columnCount
                    while (rs.next()) onRow(List(n) { rs.getString(it + 1) })
                }
            }
        })

    private fun search(query: String, dept: String? = null): List<String> = hits(query, dept).map { it.productId }

    // ---- fix 1: the trigram index always runs ----

    @Test
    fun ingredientMatchIsNotHiddenByThreeNameMatches() {
        product("a", "paracetamol 500")
        product("b", "paracetamol extra")
        product("c", "paracetamol syrup")
        product("d", "panadol", ing = "paracetamol")
        val ids = search("paracetamol")
        assertTrue("panadol missing from $ids", "d" in ids)
        assertEquals("name matches stay ahead", setOf("a", "b", "c"), ids.take(3).toSet())
    }

    // ---- fix 4: the department filter holds on every stage ----

    @Test
    fun trigramStageKeepsTheDepartment() {
        product("drug", "amoxicillin")
        product("cream", "xcillin gel", dept = "cosmetics")
        assertEquals(listOf("drug"), search("cillin", dept = "drugs"))
    }

    @Test
    fun nearStageKeepsTheDepartment() {
        product("drug", "panadol")
        product("cream", "panadol", dept = "cosmetics")
        assertEquals(listOf("drug"), search("panadpl", dept = "drugs"))
    }

    @Test
    fun singleLetterKeepsTheDepartment() {
        product("drug", "zyrtec")
        product("cream", "aloe cream", dept = "cosmetics")
        assertEquals(listOf("drug"), search("z", dept = "drugs"))
    }

    // ---- guard: passes before and after ----

    @Test
    fun guardNoDepartmentStillSearchesEverything() {
        product("drug", "amoxicillin")
        product("cream", "xcillin gel", dept = "cosmetics")
        assertEquals(setOf("drug", "cream"), search("cillin").toSet())
    }

    // ---- item 1: a second and a third ingredient of one product are searchable ----

    @Test
    fun aSecondAndThirdIngredientOfACombinationAreSearchable() {
        // The card lists every ingredient, so the search has to reach every ingredient. The words are
        // ANDed rather than phrased: a phrase only matches when they sit next to each other, and an
        // ingredient list is written with commas, plus signs and the two names in either order.
        product("aug", "augmentin 1 g", ing = "amoxicillin, clavulanic acid")
        product("tri", "triple combo", ing = "amoxicillin, clavulanic acid, tazobactam")
        assertEquals("the second ingredient", setOf("aug", "tri"), search("clavulanic").toSet())
        assertEquals("two words of one ingredient", setOf("aug", "tri"), search("clavulanic acid").toSet())
        assertEquals("the third ingredient", setOf("tri"), search("tazobactam").toSet())
        assertEquals("the words in the other order", setOf("aug", "tri"), search("acid clavulanic").toSet())
    }

    // ---- item 2: one edit behaves the same whatever kind of edit it is ----

    private fun typo(query: String): List<String> {
        product("pan", "panadol 500")
        return search(query)
    }

    @Test
    fun aDeletionInTheNameFindsIt() {
        assertEquals("one missing letter", listOf("pan"), typo("panadl"))
    }

    @Test
    fun anInsertionInTheNameFindsIt() {
        assertEquals("one extra letter", listOf("pan"), typo("pannadol"))
    }

    @Test
    fun aSubstitutionInTheNameFindsIt() {
        assertEquals("one wrong letter", listOf("pan"), typo("panadxl"))
    }

    @Test
    fun aTranspositionInTheNameFindsIt() {
        assertEquals("two letters swapped", listOf("pan"), typo("pandaol"))
    }

    @Test
    fun aNameBehindFourThousandOtherNamesIsStillFound() {
        // His device, 27 Dec 2026: "augmentn" returned nothing while "paracetmol" returned 38 results.
        // The candidates were the first 4,000 names sharing the query's first letter, so a name that
        // sat past that window could never match however close the spelling was. The candidates now
        // come from the trigram index, so where the row sits in the table does not matter.
        for (i in 1..5000) product("filler-$i", "aaa filler $i")
        product("aug", "augmentin 1 g")
        assertEquals(listOf("aug"), search("augmentn"))
    }

    @Test
    fun aMistakeInTheFirstLetterFindsIt() {
        // The candidates used to be the names sharing the first letter, so this one could never match.
        assertEquals("the first letter wrong", listOf("pan"), typo("xanadol"))
    }

    // ---- a name with one extra letter inside it is still the name he typed ----

    @Test
    fun aPrefixWithOneExtraLetterIsAPrefixNotATypo() {
        // The index carries "اوجمينتين" with a ي after the م. Six correct letters typed by a
        // pharmacist must still find it, and it must not be offered as "did you mean".
        assertTrue(SearchIds.prefixWithOneGap("اوجمنت", "اوجمينتين"))
        assertTrue(SearchIds.prefixWithOneGap("اوجمنتين", "اوجمينتين"))
        assertTrue("an exact prefix is a prefix", SearchIds.prefixWithOneGap("اوجمنت", "اوجمنتين"))
        assertTrue("a Latin example", SearchIds.prefixWithOneGap("acc", "accc long"))
        assertFalse("a different name is not", SearchIds.prefixWithOneGap("اوجمنت", "ارجنت"))
        assertFalse("two extra letters are two", SearchIds.prefixWithOneGap("اوجمنت", "اوجميينتين"))
    }

    @Test
    fun aNameWithOneExtraLetterIsFoundInThePrefixBand() {
        packWithoutTrigram(
            listOf(Triple("aug", "augmentin", "اوجمينتين")),
        ).use { c ->
            val hits = SearchIds.collect("اوجمنت", null, 80, SearchIds.Exec { _, sql, args, onRow ->
                c.prepareStatement(sql).use { st ->
                    args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                    st.executeQuery().use { rs ->
                        val n = rs.metaData.columnCount
                        while (rs.next()) onRow(List(n) { rs.getString(it + 1) })
                    }
                }
            })
            assertEquals(1, hits.size)
            assertEquals(
                "not a near match: the name is the query with one letter more",
                SearchIds.Stage.PREFIX, hits[0].stage,
            )
        }
    }

    // ---- a name match outranks an ingredient match ----

    @Test
    fun aTrigramHitIsPutInItsBandByReadingTheName() {
        // "acc long": a name that carries both words is a name match; a product that only carries
        // "longum" in its composition is an ingredient match and belongs below it.
        assertEquals(
            SearchIds.Stage.NAME_SUBSTRING,
            SearchIds.refine(SearchIds.Stage.INGREDIENT, "Acc Long 600", null, "acc long"),
        )
        assertEquals(
            SearchIds.Stage.INGREDIENT,
            SearchIds.refine(SearchIds.Stage.INGREDIENT, "Kids Probiotic", "Lactobacillus longum", "acc long"),
        )
        assertEquals(
            "a name band is not touched",
            SearchIds.Stage.PREFIX,
            SearchIds.refine(SearchIds.Stage.PREFIX, "Acc Long 600", null, "acc long"),
        )
    }

    @Test
    fun aNameSubstringRowOutranksAnIngredientRowWhateverItsAvailability() {
        val rows = listOf(
            row("ingredient", band = SearchIds.Stage.INGREDIENT.rank, status = "available", pct = 90.0),
            row("name", band = SearchIds.Stage.NAME_SUBSTRING.rank, status = "unavailable"),
        )
        assertEquals(listOf("name", "ingredient"), SearchIds.sortForDisplay(rows).map { it.productId })
    }

    // ---- the near set cannot contain an unrelated product, and cannot throw ----

    /** A pack with no trigram index, which is the shape his phone had when Argent creams came back. */
    private fun packWithoutTrigram(rows: List<Triple<String, String, String>>): java.sql.Connection {
        val c = DriverManager.getConnection("jdbc:sqlite::memory:")
        c.createStatement().use {
            it.execute("CREATE TABLE search_row(pd_med TEXT, dept TEXT, name_key TEXT, name_key_ar TEXT)")
        }
        for ((id, en, ar) in rows) {
            c.prepareStatement("INSERT INTO search_row(rowid, pd_med, dept, name_key, name_key_ar) VALUES(?,?,?,?,?)").use {
                it.setLong(1, id.hashCode().toLong()); it.setString(2, id); it.setString(3, "drugs")
                it.setString(4, en); it.setString(5, ar)
                it.executeUpdate()
            }
        }
        return c
    }

    private fun searchOn(c: java.sql.Connection, query: String): List<String> =
        SearchIds.collect(query, null, 80, SearchIds.Exec { _, sql, args, onRow ->
            c.prepareStatement(sql).use { st ->
                args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                st.executeQuery().use { rs ->
                    val n = rs.metaData.columnCount
                    while (rs.next()) onRow(List(n) { rs.getString(it + 1) })
                }
            }
        }).map { it.productId }

    @Test
    fun anUnrelatedShortNameIsNotANearMatch() {
        // His phone, 27 Dec 2026: "اوجمنت" returned Argent creams under "أسماء قريبة". Two edits on a
        // six-letter word is a different word; the budget is one edit below eight characters.
        packWithoutTrigram(
            listOf(
                Triple("aug", "augmentin", "اوجمنتين"),
                Triple("argent", "argent cream", "ارجنت كريم"),
                Triple("argentplus", "argent plus cream", "ارجنت بلس كريم"),
            ),
        ).use { c ->
            val ids = searchOn(c, "اوجمنت")
            assertTrue("Augmentin itself must still be found: $ids", "aug" in ids)
            assertTrue("Argent is not a misspelling of Augmentin: $ids", "argent" !in ids)
            assertTrue("and neither is its sibling: $ids", "argentplus" !in ids)
        }
    }

    @Test
    fun aOneEditMistakeOnAShortNameStillMatches() {
        packWithoutTrigram(
            listOf(
                Triple("pan", "panadol", "بنادول"),
                Triple("far", "farcol", "فاركول"),
            ),
        ).use { c ->
            // One edit in the middle of a six-letter Arabic word is a misspelling, not a new word.
            assertEquals(listOf("pan"), searchOn(c, "بنادو"))
        }
    }

    @Test
    fun theNearStageNeverThrowsOnAnyInput() {
        // Every one of these used to be a chance to build a malformed MATCH and throw out of the
        // search. A near set that finds nothing is an answer; an exception is not.
        val hostile = listOf(
            "", "a", "ab", "abc", "\"", "\"\"", "\"a", "a\"", "*", "%", "_", "'", "(", ")",
            "a*", "a b", "  ", "أ", "اوجمنت", "اوجمنتين", "اموكسيسلين", "a".repeat(200),
            "ا".repeat(200), "panadol\"", "\"panadol", "AND", "OR", "NOT", "NEAR(a b)",
        )
        packWithoutTrigram(listOf(Triple("pan", "panadol", "بنادول"))).use { plain ->
            for (q in hostile) searchOn(plain, q)
        }
        // The same inputs against a pack that has the trigram index.
        for (q in hostile) search(q)
    }

    // ---- one implementation: the stage travels with the id ----

    @Test
    fun theStageThatFoundEachIdTravelsWithIt() {
        product("exact", "panadol")
        product("prefix", "panadol extra")
        product("ingredient", "febral", ing = "panadol")
        product("typo", "panadl")
        val byId = hits("panadol").associate { it.productId to it.stage }
        assertEquals("the name is the query", SearchIds.Stage.EXACT, byId["exact"])
        assertEquals("the name starts with it", SearchIds.Stage.PREFIX, byId["prefix"])
        assertEquals("the query reaches the ingredient", SearchIds.Stage.INGREDIENT, byId["ingredient"])
    }

    @Test
    fun aOneLetterQueryIsASuggestionAndSaysSo() {
        product("a", "amlodipine")
        val only = hits("a")
        assertEquals(1, only.size)
        assertEquals(SearchIds.Stage.SUGGEST, only[0].stage)
    }

    // ---- his ordering: band first, availability inside a band, and no later sort may cross a band ----

    private fun row(
        id: String,
        band: Int,
        status: String? = null,
        pct: Double? = null,
        name: String = id,
        price: String? = null,
    ) = SearchIdxRow(
        category = "drugs",
        rowNo = 1,
        productId = id,
        tradeNameEn = name,
        availStatus = status,
        availPct = pct,
        finalPrice = price,
    ).also { it.matchBand = band }

    @Test
    fun aBandBeatsAvailability() {
        // The exact match is out of stock and the prefix match is on the shelf. The owner's order
        // puts the exact name first all the same: the band is the order, availability is inside it.
        val rows = listOf(
            row("prefix", band = 1, status = "available", pct = 90.0),
            row("exact", band = 0, status = "unavailable"),
        )
        assertEquals(listOf("exact", "prefix"), SearchIds.sortForDisplay(rows).map { it.productId })
    }

    @Test
    fun availabilityOrdersInsideABandAndTheCutComesAfter() {
        // Four exact matches, and the two that are on the shelf are last alphabetically. A list cut
        // to two before the ordering would keep the two that are out of stock, which is the defect
        // the owner found: the cut ran before the order.
        val rows = listOf(
            row("a", band = 0, status = "unavailable"),
            row("b", band = 0, status = "unavailable"),
            row("c", band = 0, status = "available", pct = 40.0),
            row("d", band = 0, status = "available", pct = 40.0),
        )
        assertEquals(
            listOf("c", "d"),
            SearchIds.sortForDisplay(rows).take(2).map { it.productId },
        )
    }

    @Test
    fun theHigherRecordedPercentageComesFirstInsideAStatus() {
        val rows = listOf(
            row("low", band = 0, status = "available", pct = 10.0),
            row("high", band = 0, status = "available", pct = 90.0),
        )
        assertEquals(listOf("high", "low"), SearchIds.sortForDisplay(rows).map { it.productId })
    }

    @Test
    fun aProductWithNoRecordSortsAfterOneRecordedAsUnavailable() {
        val rows = listOf(
            row("norecord", band = 0),
            row("unavailable", band = 0, status = "unavailable"),
        )
        assertEquals(listOf("unavailable", "norecord"), SearchIds.sortForDisplay(rows).map { it.productId })
    }

    // ---- the list the screen draws: nothing lost, nothing drawn twice ----

    @Test
    fun theSplitKeepsEveryRowAndPutsItInExactlyOnePart() {
        val rows = listOf(
            row("a", band = 0), row("b", band = 1), row("c", band = 3),
        ).onEach { if (it.matchBand == 3) it.nearMatch = true }
        val (literal, near) = SearchIds.splitForDisplay(rows)
        assertEquals(listOf("a", "b"), literal.map { it.productId })
        assertEquals(listOf("c"), near.map { it.productId })
        assertEquals("nothing lost", rows.size, literal.size + near.size)
    }

    @Test
    fun aMedicineAlreadyDrawnAboveIsNotDrawnAgainAsASimilarName() {
        // Two pack rows for one medicine: the first is a literal match, the second reached the near
        // band. The card the person sees is the same medicine, so it is drawn once.
        val literalRow = SearchIdxRow(
            category = "drugs", rowNo = 1, productId = "aug-1",
            tradeNameEn = "Augmentin suspension", sEn = "228.5 mg/5 ml", companyEn = "GSK",
        )
        val sameMedicine = SearchIdxRow(
            category = "drugs", rowNo = 2, productId = "aug-2",
            tradeNameEn = "Augmentin suspension", sEn = "228.5 mg/5 ml", companyEn = "GSK",
        ).also { it.nearMatch = true }
        val otherStrength = SearchIdxRow(
            category = "drugs", rowNo = 3, productId = "aug-3",
            tradeNameEn = "Augmentin suspension", sEn = "457 mg/5 ml", companyEn = "GSK",
        ).also { it.nearMatch = true }
        val (literal, near) = SearchIds.splitForDisplay(listOf(literalRow, sameMedicine, otherStrength))
        assertEquals(listOf("aug-1"), literal.map { it.productId })
        assertEquals("the second row of the same medicine is not drawn again", listOf("aug-3"), near.map { it.productId })
    }

    // ---- one typed character filters like a search (owner's device, 1 Jan 2027) ----

    @Test
    fun aSingleLetterReturnsOnlyTheNamesThatStartWithIt() {
        // His phone on 1 Jan 2027: typing "k" listed One-Alpha, Recocibright and Abimol. One
        // character used to run no filter at all - the first rows of the pack in name_key order -
        // so every letter answered with the same list, whatever was typed.
        product("one", "1 alpha")
        product("rec", "recocibright 60")
        product("abi", "abimol")
        product("kef", "keflex")
        assertEquals("a k finds the k", listOf("kef"), search("k"))
        assertEquals("an a finds the a", listOf("abi"), search("a"))
        assertEquals("an r finds the r", listOf("rec"), search("r"))
    }

    @Test
    fun aSingleLetterWithNoNameStartingWithItFindsNothing() {
        product("one", "1 alpha")
        product("rec", "recocibright 60")
        assertEquals(emptyList<String>(), search("k"))
    }

    @Test
    fun theScreensOwnAvailabilitySortCannotLiftALowerBandAboveAHigherOne() {
        // This is the phone result of 27 Dec 2026: an exact "Augmentin" first, and the second exact
        // match at position five, under three prefix matches. The search ordered by band; the screen
        // then sorted the whole list by availability and lifted the prefix matches up. The band now
        // rides on the row, so the same sort keeps them apart.
        val rows = listOf(
            row("exact-2", band = 0, status = "scarce"),
            row("prefix-1", band = 1, status = "available", pct = 80.0),
            row("prefix-2", band = 1, status = "available", pct = 70.0),
            row("prefix-3", band = 1, status = "available", pct = 60.0),
        )
        assertEquals(
            listOf("exact-2", "prefix-1", "prefix-2", "prefix-3"),
            SearchIds.sortForDisplay(rows).map { it.productId },
        )
    }
}
