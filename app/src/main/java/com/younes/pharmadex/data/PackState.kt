package com.younes.pharmadex.data

import android.content.Context
import java.io.File

/**
 * One pack, as the files and the database itself say it is.
 *
 * Why this exists (23 Dec 2026): every screen used to keep its own copy of a pack's state, written by
 * whichever job last touched it. The counters read 0 because they ran once, at a moment when the
 * pack had not opened yet, and nothing ever recomputed them; the card said "Verify: checking" for a
 * pack that was installed; the settings screen said "Unencrypted, encryption will be retried" while
 * the securing step found nothing to do. Three screens, three answers, none of them derived from the
 * file on disk.
 *
 * This type is derived, never remembered: [of] opens the pack, lists its tables and counts the rows
 * that matter, every time it is asked. A value that cannot be derived is reported as a [problem],
 * not as a zero.
 */
data class PackState(
    val part: DeviceDb.Part,
    /** The file is on disk with bytes in it. */
    val installed: Boolean,
    /** The version marker beside the file, or 0 when there is none. */
    val version: Long,
    val bytes: Long,
    /** The file does not begin with the plaintext SQLite header. Read from the bytes, not a note. */
    val encrypted: Boolean,
    /** The app could open it with the key it has. */
    val opened: Boolean,
    val tables: List<String>,
    /** Row counts for the tables this pack is judged by. Empty when the pack did not open. */
    val rows: Map<String, Long>,
    /** Why the pack is not usable, when it is not. Null when everything above is true. */
    val problem: String?,
) {
    /** Installed, opens, and answers at least one row: the pack can be read right now. */
    val usable: Boolean get() = installed && opened && rows.values.any { it > 0L }

    /** The row count for a table, or -1 when it could not be read - never a silent zero. */
    fun rowCount(table: String): Long = rows[table] ?: -1L
}

object PackStates {

    /**
     * The tables each live pack is judged by, in the order the screens show them. The first one is
     * the pack's reason to exist.
     */
    private val COUNTED: Map<DeviceDb.Part, List<String>> = mapOf(
        DeviceDb.Part.Medicines to listOf("product", "search_row", "product_pack_price", "logo", "dosage_form"),
        DeviceDb.Part.Search to listOf("search_row"),
        DeviceDb.Part.Interactions to listOf("interaction_pair", "interaction_text"),
        DeviceDb.Part.Doses to listOf("dose_rule_engine"),
        DeviceDb.Part.Leaflets to listOf("leaflet"),
        // The images pack has a table of its own and it was missing here, so the self-check judged the
        // pack by no tables at all and always reported that none were present - while product_image sat
        // in it with 46,165 rows (device trace, 2 Jan 2027). The pack's reason to exist is its rows.
        DeviceDb.Part.Images to listOf("product_image"),
    )

    /** Every live pack, in the order the app lists them. */
    fun all(ctx: Context): List<PackState> = DeviceDb.LIVE_PARTS.map { of(ctx, it) }

    fun of(ctx: Context, part: DeviceDb.Part): PackState {
        val file = File(ctx.filesDir, part.dbName)
        val backup = File(ctx.filesDir, part.dbName + DeviceDb.PLAIN_BACKUP_SUFFIX)
        val live = if (file.isFile && file.length() > 0L) file
        else if (backup.isFile && backup.length() > 0L) backup
        else null
        val version = DeviceDb.storedVersion(ctx, part)
        if (live == null) {
            return PackState(part, false, version, 0L, false, false, emptyList(), emptyMap(), "not installed")
        }
        val encrypted = !isPlainSqlite(live)
        val handle = DeviceDb.open(ctx, part)
        if (handle == null) {
            return PackState(
                part, true, version, live.length(), encrypted, false, emptyList(), emptyMap(),
                if (encrypted) "will not open with this phone's key" else "will not open",
            )
        }
        val tables = try {
            val out = ArrayList<String>()
            handle.rawQuery("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name", null).use { c ->
                while (c.moveToNext()) out.add(c.getString(0))
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
        if (tables.isEmpty()) {
            return PackState(part, true, version, live.length(), encrypted, true, emptyList(), emptyMap(), "no tables")
        }
        val counted = LinkedHashMap<String, Long>()
        for (table in COUNTED[part].orEmpty()) {
            if (tables.none { it == table }) continue
            val n = try {
                handle.rawQuery("SELECT count(*) FROM $table", null).use { c ->
                    if (c.moveToFirst()) c.getLong(0) else -1L
                }
            } catch (_: Exception) {
                -1L
            }
            counted[table] = n
        }
        val problem = when {
            counted.isEmpty() -> "none of its tables are there"
            counted.values.all { it == 0L } -> "its tables are empty"
            else -> null
        }
        return PackState(part, true, version, live.length(), encrypted, true, tables, counted, problem)
    }

    /** The first table a pack is judged by, or null for a part this layer does not cover. */
    fun primaryTable(part: DeviceDb.Part): String? = COUNTED[part]?.firstOrNull()

    /**
     * One trace line per pack: the state above, plus the table names, so a screenshot of the trace
     * answers what a screenshot of a screen cannot.
     */
    fun trace(ctx: Context, tag: String = "selfcheck.pack"): List<PackState> {
        val states = all(ctx)
        for (s in states) {
            PdTrace.note(
                tag,
                "${s.part.key} v${s.version} installed=${s.installed} bytes=${s.bytes} " +
                    "encrypted=${s.encrypted} opened=${s.opened} " +
                    "rows=${s.rows.entries.joinToString(",") { "${it.key}=${it.value}" }} " +
                    "tables=${s.tables.size}${s.problem?.let { " problem=$it" } ?: ""}",
            )
        }
        return states
    }

    private fun isPlainSqlite(file: File): Boolean = try {
        if (!file.isFile || file.length() < 16L) {
            false
        } else {
            val head = ByteArray(16)
            file.inputStream().use { it.read(head) }
            String(head, Charsets.US_ASCII) == "SQLite format 3\u0000"
        }
    } catch (_: Exception) {
        false
    }
}
