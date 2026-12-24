package com.younes.pharmadex

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.PackMigrations
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The migrations that ride inside the search pack and are written into the medicines pack once.
 *
 * What matters here is not "a good migration applies". It is the three promises made to the owner on
 * 25 Dec 2026: a migration runs once and only once, a second open changes nothing, and a migration
 * that fails leaves the phone on the data it had - never half of a fix.
 */
@RunWith(AndroidJUnit4::class)
class PackMigrationsTest {

    private lateinit var db: SQLiteDatabase

    /** The production adapter's rules, on a plain database. */
    private inner class Plain : PackMigrations.Db {
        override fun exec(sql: String) = db.execSQL(sql)

        override fun firstColumn(sql: String): List<String> = db.rawQuery(sql, null).use { c ->
            val out = ArrayList<String>()
            while (c.moveToNext()) out.add(if (c.isNull(0)) "" else c.getString(0))
            out
        }

        override fun transaction(block: () -> Unit) {
            db.beginTransaction()
            try {
                block()
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    @Before
    fun setUp() {
        db = SQLiteDatabase.create(null)
        db.execSQL("CREATE TABLE company (company_id INTEGER PRIMARY KEY, name_en TEXT)")
        db.execSQL("INSERT INTO company (company_id, name_en) VALUES (1, 'Old Name')")
        db.execSQL("INSERT INTO company (company_id, name_en) VALUES (2, 'Second')")
    }

    @After
    fun tearDown() {
        db.close()
    }

    private val plan = PackMigrations.Plan(
        "2026-12-25-company",
        listOf(
            "ALTER TABLE company ADD COLUMN hidden_from_list INTEGER DEFAULT 0",
            "UPDATE company SET name_en='New Name' WHERE company_id=1",
            "UPDATE company SET hidden_from_list=1 WHERE company_id=2",
        ),
    )

    private fun names(): List<String> = db.rawQuery("SELECT name_en FROM company ORDER BY company_id", null)
        .use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    @Test
    fun appliesOnceAndRecordsTheId() {
        val applied = PackMigrations.apply(Plain(), listOf(plan))

        assertEquals(listOf("2026-12-25-company"), applied)
        assertEquals(listOf("New Name", "Second"), names())
        assertEquals(listOf("2026-12-25-company"), PackMigrations.applied(Plain()).toList())
    }

    @Test
    fun aSecondRunChangesNothing() {
        PackMigrations.apply(Plain(), listOf(plan))
        val again = PackMigrations.apply(Plain(), listOf(plan))

        assertTrue(again.isEmpty())
        assertEquals(listOf("New Name", "Second"), names())
    }

    @Test
    fun aFailedStatementRollsBackTheWholeMigration() {
        val broken = PackMigrations.Plan(
            "2026-12-25-broken",
            listOf(
                "UPDATE company SET name_en='Half Applied' WHERE company_id=1",
                "INSERT INTO table_that_is_not_there (x) VALUES (1)",
            ),
        )

        try {
            PackMigrations.apply(Plain(), listOf(broken))
            fail("a broken migration must not be reported as applied")
        } catch (_: Throwable) {
            // expected: the transaction is rolled back by the adapter
        }

        assertEquals(listOf("Old Name", "Second"), names())
        assertFalse("2026-12-25-broken" in PackMigrations.applied(Plain()))
    }

    @Test
    fun aColumnThePackAlreadyCarriesIsNotAFailure() {
        db.execSQL("ALTER TABLE company ADD COLUMN hidden_from_list INTEGER DEFAULT 0")
        val applied = PackMigrations.apply(Plain(), listOf(plan))

        assertEquals(listOf("2026-12-25-company"), applied)
        assertEquals(listOf("New Name", "Second"), names())
    }
}
