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

    private fun search(query: String, dept: String? = null): List<String> =
        SearchIds.collect(query, dept, 80, SearchIds.Exec { _, sql, args, onRow ->
            db.prepareStatement(sql).use { st ->
                args.forEachIndexed { i, a -> st.setString(i + 1, a) }
                st.executeQuery().use { rs ->
                    val n = rs.metaData.columnCount
                    while (rs.next()) onRow(List(n) { rs.getString(it + 1) })
                }
            }
        })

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
}
