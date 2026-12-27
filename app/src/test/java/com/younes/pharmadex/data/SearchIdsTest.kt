package com.younes.pharmadex.data

import org.junit.After
import org.junit.Assert.assertEquals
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

    // ---- his ordering: stage first, availability inside a stage, the cut after ----

    @Test
    fun aBandBeatsAvailability() {
        // The exact match is out of stock and the prefix match is on the shelf. The owner's order
        // puts the exact name first all the same: the band is the order, availability is inside it.
        val hits = listOf(
            SearchIds.Hit("prefix", SearchIds.Stage.PREFIX),
            SearchIds.Hit("exact", SearchIds.Stage.EXACT),
        )
        val ordered = SearchIds.order(
            hits = hits, limit = 2,
            availability = { id -> if (id == "exact") 2 to null else 0 to 90.0 },
            nameLength = { 10 }, name = { it },
        )
        assertEquals(listOf("exact", "prefix"), ordered.map { it.productId })
    }

    @Test
    fun availabilityOrdersInsideABandAndTheCutComesAfter() {
        // Four exact matches, and the two that are on the shelf are last alphabetically. A list cut
        // to two before the ordering would keep the two that are out of stock, which is the defect
        // the owner found: the cut ran before the order.
        val hits = listOf("a", "b", "c", "d").map { SearchIds.Hit(it, SearchIds.Stage.EXACT) }
        val ordered = SearchIds.order(
            hits = hits, limit = 2,
            availability = { id -> if (id == "c" || id == "d") 0 to 40.0 else 2 to null },
            nameLength = { 1 }, name = { it },
        )
        assertEquals(listOf("c", "d"), ordered.map { it.productId })
    }

    @Test
    fun theHigherRecordedPercentageComesFirstInsideAStatus() {
        val hits = listOf("low", "high").map { SearchIds.Hit(it, SearchIds.Stage.EXACT) }
        val ordered = SearchIds.order(
            hits = hits, limit = 2,
            availability = { id -> 0 to if (id == "high") 90.0 else 10.0 },
            nameLength = { 4 }, name = { it },
        )
        assertEquals(listOf("high", "low"), ordered.map { it.productId })
    }

    @Test
    fun aProductWithNoRecordSortsAfterOneRecordedAsUnavailable() {
        val hits = listOf("norecord", "unavailable").map { SearchIds.Hit(it, SearchIds.Stage.EXACT) }
        val ordered = SearchIds.order(
            hits = hits, limit = 2,
            availability = { id -> if (id == "unavailable") 2 to null else null },
            nameLength = { 9 }, name = { it },
        )
        assertEquals(listOf("unavailable", "norecord"), ordered.map { it.productId })
    }
}
