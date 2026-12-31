package com.younes.pharmadex.data

import android.content.Context
import java.io.File

/**
 * The migrations that travel inside the search pack, applied once to the medicines pack.
 *
 * Why this exists (main, 25 Dec 2026): the catalogue fixes of 25 Dec - 72 company names, 19 merges
 * and the ATC classification of 2,671 products - could only be written into the medicines pack,
 * which is signed with a key this build does not hold. The search pack is signed with the key it
 * does hold, so the statements ride in that pack instead and the app applies them to the medicines
 * database on the phone the first time it sees them.
 *
 * The rules, all of them the owner's:
 *  - one transaction per migration: a failure rolls back every statement of it, and the phone keeps
 *    the data it had (no half-applied catalogue),
 *  - the id is recorded in [APPLIED] inside that same transaction, so a second open is a no-op and
 *    a crash between statements cannot leave a migration that looks done,
 *  - nothing here invents data: every statement comes from the pack that was signed.
 */
internal object PackMigrations {

    /** Where an applied migration is recorded. Lives in the medicines pack, beside the data. */
    const val APPLIED = "applied_migrations"

    /** The table the search pack carries. */
    const val SOURCE = "migrations"

    /**
     * Where the pack version that has already been applied is written, beside the medicines pack.
     *
     * The row in [APPLIED] is the record that matters, and it is inside the pack. It did not survive on
     * his phone: the process ended inside the transaction, the journal stayed hot, the next open rolled
     * the row back, and the same statements ran again on every launch, growing the pack by 626 KB and
     * then 360 KB (31 Dec 2026). This file is the second record, so a launch that sees its own version
     * here never opens the medicines pack for writing at all.
     */
    const val STAMP = "medicines.v1.db.migrations"

    /** One migration: an id and the statements to run for it, in pack order. */
    data class Plan(val id: String, val statements: List<String>)

    /**
     * The smallest surface a migration needs, so the rules above can be tested on a plain database
     * without a phone, a pack or SQLCipher.
     */
    interface Db {
        fun exec(sql: String)
        fun firstColumn(sql: String): List<String>
        fun transaction(block: () -> Unit)
    }

    /** The plans the search pack carries, in the order the pack lists them. */
    fun plans(search: DeviceDb.DbHandle?): List<Plan> {
        if (search == null) return emptyList()
        val rows: List<Pair<String, String>> = try {
            search.rawQuery("SELECT id, sql FROM $SOURCE ORDER BY id, ord", null).use { c ->
                val out = ArrayList<Pair<String, String>>()
                while (c.moveToNext()) {
                    val id = c.getString(0).orEmpty()
                    val sql = c.getString(1).orEmpty()
                    out.add(Pair(id, sql))
                }
                out
            }
        } catch (_: Exception) {
            // A pack built before migrations existed has no such table: nothing to do, not an error.
            return emptyList()
        }
        return rows.groupBy { it.first }
            .map { entry -> Plan(entry.key, entry.value.map { it.second }) }
    }

    /** The ids already applied on this phone. */
    fun applied(db: Db): Set<String> = try {
        db.firstColumn("SELECT id FROM $APPLIED").toSet()
    } catch (_: Exception) {
        emptySet()
    }

    /**
     * Applies every plan the phone has not applied yet, each in its own transaction.
     * Returns the ids that were applied by this call.
     */
    fun apply(db: Db, plans: List<Plan>): List<String> {
        val done = applied(db)
        val appliedNow = ArrayList<String>(plans.size)
        for (plan in plans) {
            if (plan.id in done) continue
            db.transaction {
                db.exec(
                    "CREATE TABLE IF NOT EXISTS $APPLIED " +
                        "(id TEXT PRIMARY KEY, applied_at TEXT NOT NULL)"
                )
                for (statement in plan.statements) {
                    val sql = statement.trim()
                    if (sql.isEmpty()) continue
                    try {
                        db.exec(sql)
                    } catch (t: Throwable) {
                        // A pack that already carries the column is the only acceptable miss: the
                        // migration is then a no-op for that statement, not a failed catalogue.
                        if (isDuplicateColumn(sql, t)) continue
                        throw t
                    }
                }
                val id = plan.id.replace("'", "''")
                db.exec("INSERT OR REPLACE INTO $APPLIED (id, applied_at) VALUES ('$id', datetime('now'))")
            }
            appliedNow.add(plan.id)
        }
        return appliedNow
    }

    /** A column that is already there: the pack was rebuilt with it, and the statement is spent. */
    private fun isDuplicateColumn(sql: String, t: Throwable): Boolean {
        if (!sql.startsWith("ALTER TABLE", ignoreCase = true)) return false
        if (!sql.contains("ADD COLUMN", ignoreCase = true)) return false
        val message = t.message.orEmpty()
        return message.contains("duplicate column", ignoreCase = true) ||
            message.contains("already exists", ignoreCase = true)
    }

    /**
     * The whole job on a real phone: read the search pack, write the medicines pack.
     * Returns the ids applied now, empty when there is nothing to do or no pack to read.
     */
    fun run(ctx: Context): List<String> {
        val app = ctx.applicationContext
        if (!DeviceDb.hasDatabase(app, DeviceDb.Part.Medicines) ||
            !DeviceDb.hasDatabase(app, DeviceDb.Part.Search)
        ) {
            return emptyList()
        }
        val plans = plans(DeviceDb.open(app, DeviceDb.Part.Search))
        if (plans.isEmpty()) return emptyList()
        if (plans.all { it.id in appliedCached(app) }) return emptyList()
        val writable = DeviceDb.openWritable(app, DeviceDb.Part.Medicines) ?: return emptyList()
        return try {
            val appliedNow = apply(HandleDb(writable), plans)
            if (appliedNow.isNotEmpty()) {
                PdTrace.note("pack.migrate", "applied " + appliedNow.joinToString(","))
            }
            appliedNow
        } catch (t: Throwable) {
            // The transaction rolled back inside apply(); the phone keeps the data it had.
            PdTrace.note("pack.migrate", "failed: " + (t.message?.take(120) ?: t.javaClass.simpleName))
            emptyList()
        } finally {
            try { writable.close() } catch (_: Throwable) { }
        }
    }

    /**
     * [run], once per medicines pack version.
     *
     * Called on every launch and on every update check, so it has to answer "nothing to do" from one
     * small file rather than from the 233 MB pack. The stamp is written only when the pack itself now
     * holds every id, so a run that failed - or one whose transaction never reached the disk - is
     * tried again on the next launch instead of being remembered as done.
     */
    fun runOnce(ctx: Context): List<String> {
        val app = ctx.applicationContext
        val version = runCatching { DeviceDb.storedVersion(app, DeviceDb.Part.Medicines) }.getOrDefault(0L)
        if (version <= 0L) return emptyList()
        if (stampedVersion(app) == version) {
            // The version is applied, so nothing will write to this pack again - and a journal left by a
            // process that died inside a write transaction is never rolled back by a read-only open.
            // Leaving it there is leaving the next writer a half-finished transaction.
            clearHotJournal(app)
            return emptyList()
        }
        val appliedNow = run(app)
        if (allRecorded(app)) {
            runCatching { File(app.filesDir, STAMP).writeText("v" + version) }
            PdTrace.note("pack.migrate", "v" + version + " recorded as applied")
        }
        return appliedNow
    }

    /** True when this phone still has a migration to apply to the pack it holds. */
    fun pending(ctx: Context): Boolean {
        val app = ctx.applicationContext
        if (!DeviceDb.hasDatabase(app, DeviceDb.Part.Medicines) ||
            !DeviceDb.hasDatabase(app, DeviceDb.Part.Search)
        ) {
            return false
        }
        val version = runCatching { DeviceDb.storedVersion(app, DeviceDb.Part.Medicines) }.getOrDefault(0L)
        if (version <= 0L || stampedVersion(app) == version) return false
        val plans = plans(DeviceDb.open(app, DeviceDb.Part.Search))
        if (plans.isEmpty()) return false
        val done = appliedCached(app)
        return plans.any { it.id !in done }
    }

    private fun stampedVersion(ctx: Context): Long {
        val f = File(ctx.filesDir, STAMP)
        if (!f.isFile) return 0L
        return runCatching { f.readText().trim().removePrefix("v").toLongOrNull() ?: 0L }.getOrDefault(0L)
    }

    /**
     * Finishes a transaction a killed process left behind.
     *
     * SQLite rolls a hot journal back on the next write and refuses to on a read-only connection, so a
     * phone whose process was killed mid-transaction keeps the journal beside the pack until something
     * writes - and once the migrations are stamped, nothing does. Opening the pack writable and reading
     * one row is what makes SQLite play the rollback and delete the journal (main, 31 Dec 2026: a
     * leftover that a green proof ignores is the same false pass that cost us the night).
     */
    private fun clearHotJournal(ctx: Context) {
        val journal = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName + "-journal")
        if (!journal.isFile) return
        val before = journal.length()
        runCatching {
            val handle = DeviceDb.openWritable(ctx, DeviceDb.Part.Medicines) ?: return
            try {
                handle.rawQuery("SELECT count(*) FROM sqlite_master", null).use { it.moveToFirst() }
            } finally {
                runCatching { handle.close() }
            }
        }.onSuccess {
            PdTrace.note(
                "pack.migrate",
                "rolled back a " + before + " byte journal left by an interrupted write, gone=" + !journal.isFile,
            )
        }.onFailure {
            PdTrace.note("pack.migrate", "could not clear the journal: " + (it.message ?: it.javaClass.simpleName))
        }
    }

    /** Every id the search pack carries is in the medicines pack now: the stamp would be true. */
    private fun allRecorded(ctx: Context): Boolean {
        val plans = plans(DeviceDb.open(ctx, DeviceDb.Part.Search))
        if (plans.isEmpty()) return true
        val done = appliedCached(ctx)
        return plans.all { it.id in done }
    }

    /** Cheap guard so a normal start does not open the medicines pack writable for nothing. */
    private fun appliedCached(ctx: Context): Set<String> = try {
        DeviceDb.open(ctx, DeviceDb.Part.Medicines)?.let { applied(HandleDb(it)) }.orEmpty()
    } catch (_: Throwable) {
        emptySet()
    }

    /** The production adapter: one pack handle as a [Db]. */
    class HandleDb(private val handle: DeviceDb.DbHandle) : Db {
        override fun exec(sql: String) = handle.execSql(sql)

        override fun firstColumn(sql: String): List<String> =
            handle.rawQuery(sql, null).use { c ->
                val out = ArrayList<String>(c.count)
                while (c.moveToNext()) out.add(if (c.isNull(0)) "" else c.getString(0))
                out
            }

        override fun transaction(block: () -> Unit) {
            handle.execSql("BEGIN IMMEDIATE")
            try {
                block()
                handle.execSql("COMMIT")
            } catch (t: Throwable) {
                try { handle.execSql("ROLLBACK") } catch (_: Throwable) { }
                throw t
            }
        }
    }
}
