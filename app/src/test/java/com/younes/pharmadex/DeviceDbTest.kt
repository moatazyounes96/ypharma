package com.younes.pharmadex

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream

/**
 * The database download, including every way it is allowed to fail.
 *
 * The property under test is not "a good download works". It is that **nothing a bad download does
 * can take away the database the phone already has**, because that file is what answers search when
 * the network is gone, and a user who opens search to an empty screen has lost the feature this
 * whole path exists for. So each failure below starts with a working copy in place and then proves
 * the copy is still there, byte for byte.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DeviceDbTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        DeviceDb.close()
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.partName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.metaName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.partName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.metaName).delete()
    }

    // ---------------------------------------------------------------- helpers

    /** A database that is ours: build_info says pd-db, and there is one product. */
    private fun ourDatabase(products: Int = 1, withVersionRow: Boolean = true): ByteArray {
        val f = File(ctx.filesDir, "fixture.db")
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            // withVersionRow=false is the copy nothing can date: the sidecars are gone and the file
            // itself carries no version, which is the one state the check must not call current.
            if (withVersionRow) db.execSQL("INSERT INTO build_info VALUES ('version','2026121401')")
            db.execSQL("CREATE TABLE product (product_id TEXT PRIMARY KEY, name_key TEXT)")
            for (i in 0 until products) {
                db.execSQL("INSERT INTO product VALUES ('p$i','name $i')")
            }
        }
        return f.readBytes()
    }

    /**
     * A pack of the shape the app proves for [part], plus build_info.
     *
     * Each file proves itself by the table it exists for (product / search_row / interaction_pair),
     * so a fixture that serves the medicines database as the search pack is "not our file" - which
     * is exactly what the app answered on 25 Dec 2026. The bytes here are the right shape for the
     * part being downloaded; the assertions did not change.
     */
    private fun partDatabase(part: DeviceDb.Part, rows: Int = 2): ByteArray {
        val table = when (part) {
            DeviceDb.Part.Search -> "search_row"
            DeviceDb.Part.Interactions -> "interaction_pair"
            DeviceDb.Part.Logos -> "logo"
            DeviceDb.Part.Leaflet, DeviceDb.Part.Leaflets -> "leaflet"
            DeviceDb.Part.Doses -> "dose_rule_engine"
            DeviceDb.Part.Prices -> "product_pack_price"
            DeviceDb.Part.Classification -> "classification"
            DeviceDb.Part.Images -> "product_image"
            else -> "product"
        }
        val f = File(ctx.filesDir, "fixture-" + part.key + ".db")
        f.delete()
        SQLiteDatabase.openOrCreateDatabase(f, null).use { db ->
            db.execSQL("CREATE TABLE build_info (key TEXT PRIMARY KEY, value TEXT)")
            db.execSQL("INSERT INTO build_info VALUES ('format','pd-db')")
            db.execSQL("INSERT INTO build_info VALUES ('version','2026121401')")
            db.execSQL("CREATE TABLE " + table + " (id TEXT PRIMARY KEY)")
            for (i in 0 until rows) db.execSQL("INSERT INTO " + table + " VALUES ('r" + i + "')")
        }
        return f.readBytes()
    }

    /** The core parts the app now requires on disk before it calls itself ready. */
    private fun seedCoreParts() {
        seedExistingDatabase(ourDatabase(), version = 1)
        File(ctx.filesDir, DeviceDb.Part.Search.dbName).writeBytes(partDatabase(DeviceDb.Part.Search))
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun versionText(version: Long, gz: ByteArray, dbBytes: Long = 200_000_000L): String =
        """{"version":$version,"bytes":${gz.size},"db_bytes":$dbBytes,"sha256":"${sha256(gz)}","built":"2026-12-14","products":1,"pairs":0,"dose_rules":0,"leaflet":false}"""

    private class Fake(
        private val versionText: String? = null,
        private val body: ByteArray? = null,
        private val onOpen: () -> Unit = {},
    ) : DeviceDb.Transport {
        override fun text(url: String): String? = versionText
        override fun open(url: String): DeviceDb.Stream? {
            onOpen()
            val b = body ?: return null
            return DeviceDb.Stream(ByteArrayInputStream(b), b.size.toLong())
        }
    }

    private fun seedExistingDatabase(bytes: ByteArray, version: Long = 1) {
        File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).writeBytes(bytes)
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).writeText(version.toString())
    }

    private fun existing(): ByteArray = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName).readBytes()

    /**
     * The file the app actually reads: the medicines pack, with its own version and meta files.
     * The unqualified DeviceDb helpers answer for this part, so a test of "what does the phone hold"
     * has to seed this one - seeding the retired static file tests a part nothing reads.
     */
    private fun medicinesFile(): File = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName)

    // ---------------------------------------------------------------- three at once

    /**
     * Three packs downloaded together, the way "Update all now" does it.
     *
     * This is the shape that put the phone on the red "securing the data" screen with
     * "file is not a database ... PRAGMA journal_mode" (his report, 23 Dec 2026): one pack's copy was
     * reading a file another had just renamed into place. Each part must end up installed, whole, at
     * its own name, with nothing left half-written.
     */
    @Test
    fun `three packs download together and each one lands whole`() = runBlocking {
        val parts = listOf(DeviceDb.Part.Medicines, DeviceDb.Part.Search, DeviceDb.Part.Interactions)
        val bodies = parts.associateWith { part ->
            val db = partDatabase(part)
            gzip(db) to db.size.toLong()
        }
        val results = kotlinx.coroutines.coroutineScope {
            parts.map { part ->
                async(kotlinx.coroutines.Dispatchers.IO) {
                    val (gz, dbBytes) = bodies.getValue(part)
                    part to DeviceDb.download(
                        ctx = ctx,
                        part = part,
                        meta = DeviceDb.Meta(
                            version = 2026122308,
                            bytes = gz.size.toLong(),
                            dbBytes = dbBytes,
                            sha256 = sha256(gz),
                            built = "2026-12-23",
                            file = part.dbName + ".gz",
                            codec = "gz",
                        ),
                        transport = Fake(versionText = null, body = gz),
                        freeBytes = { Long.MAX_VALUE },
                    )
                }
            }.awaitAll()
        }
        for ((part, result) in results) {
            assertTrue("$part should have installed, got $result", result is DeviceDb.Download.Ready)
            val installed = File(ctx.filesDir, part.dbName)
            assertTrue("$part installed file missing", installed.isFile)
            assertTrue("$part installed file is empty", installed.length() > 0L)
            assertFalse("$part left its .part behind", File(ctx.filesDir, part.partName).isFile)
        }
    }

    // ---------------------------------------------------------------- the version file

    @Test
    fun `parses the published version file, with spaces and extra keys`() {
        val published = """{"version": 2026121001, "rows": 83323, "bytes": 3283229, "sha256": "09a1fc34", "built": "2026-12-10T20:48:59Z", "note": "names"}"""
        val meta = DeviceDb.parseMeta(published)
        assertEquals(2026121001L, meta?.version)
        assertEquals(3283229L, meta?.bytes)
        assertEquals("09a1fc34", meta?.sha256)
        assertEquals("2026-12-10T20:48:59Z", meta?.built)
    }

    @Test
    fun `a version file without a version is not a version file`() {
        assertNull(DeviceDb.parseMeta(null))
        assertNull(DeviceDb.parseMeta(""))
        assertNull(DeviceDb.parseMeta("not json"))
        assertNull(DeviceDb.parseMeta("""{"bytes":10}"""))
        assertNull(DeviceDb.parseMeta("""{"version":0}"""))
        assertNull(DeviceDb.parseMeta("""{"version":-3}"""))
    }

    @Test
    fun `the database build's own version file parses`() {
        val meta = DeviceDb.parseMeta(
            """{"version":2026121401,"bytes":62350602,"db_bytes":216694784,"sha256":"d1e9a3fa","built":"2026-12-14","products":81191,"pairs":116244,"dose_rules":281,"leaflet":false}"""
        )
        assertEquals(2026121401L, meta?.version)
        assertEquals(216694784L, meta?.dbBytes)
        assertEquals(81191L, meta?.products)
        assertEquals(116244L, meta?.pairs)
        assertEquals(281L, meta?.doseRules)
    }

    // ---------------------------------------------------------------- the check

    @Test
    fun `a newer version on the server is offered, an equal or older one is not`() = runBlocking {
        seedExistingDatabase(ourDatabase(), version = 5)
        assertEquals(DeviceDb.Check.UpToDate, DeviceDb.check(ctx, Fake(versionText(5, gzip(ourDatabase())))))
        assertEquals(DeviceDb.Check.UpToDate, DeviceDb.check(ctx, Fake(versionText(4, gzip(ourDatabase())))))
        val newer = DeviceDb.check(ctx, Fake(versionText(6, gzip(ourDatabase()))))
        assertTrue(newer is DeviceDb.Check.Newer)
        assertEquals(6L, (newer as DeviceDb.Check.Newer).meta.version)
    }

    @Test
    fun `offline, a 404 and a broken version file all read as failed and change nothing`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        assertEquals(DeviceDb.Check.Failed, DeviceDb.check(ctx, Fake(versionText = null)))
        assertEquals(DeviceDb.Check.Failed, DeviceDb.check(ctx, Fake(versionText = "garbage")))
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue(existing().contentEquals(before))
    }

    // ---------------------------------------------------------------- the download
    @Test
    fun `a pack whose version cannot be read needs a download, not up to date`() = runBlocking {
        // His word through main, 23 Dec 2026, replacing the 15 Dec rule this test used to encode:
        // a copy the app cannot put a version on is not current, it is a pack that needs a download
        // or an update. A cleared cache, a killed install or a restore leaves exactly this: the
        // database on the phone with its sidecars gone and no build_info to read the version from.
        seedExistingDatabase(ourDatabase(withVersionRow = false), version = 1)
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.metaName).delete()
        assertEquals(
            "storedVersion with no sidecar and no build_info version",
            0L, DeviceDb.storedVersion(ctx),
        )
        val answer = DeviceDb.check(ctx, Fake(versionText(2026121401, gzip(ourDatabase()))))
        assertTrue("expected Newer, got $answer", answer is DeviceDb.Check.Newer)
    }

    @Test
    fun `a copy whose version is recoverable from build_info is not fetched again`() = runBlocking {
        // The other half of the same rule: the sidecars are gone but the file itself still says which
        // build it is, so the phone holds a copy it can describe and the check leaves it alone.
        seedCoreParts()
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.metaName).delete()
        assertEquals(2026121401L, DeviceDb.storedVersion(ctx))
        assertEquals(
            DeviceDb.Check.UpToDate,
            DeviceDb.check(ctx, Fake(versionText(2026121401, gzip(ourDatabase())))),
        )
    }

    @Test
    fun `stopping a download deletes the part and leaves the installed copy`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val gz = gzip(ourDatabase(products = 3))
        val meta = DeviceDb.parseMeta(versionText(7, gz))!!
        val result = DeviceDb.download(
            ctx, DeviceDb.Part.Medicines, meta,
            transport = Fake(body = gz),
            freeBytes = { Long.MAX_VALUE },
            shouldStop = { true },
        )
        assertEquals(
            "cancelled download: result=$result partExists=" +
                File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists() +
                " installedKept=" + existing().contentEquals(before),
            DeviceDb.Download.Cancelled, result,
        )
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue("the copy search reads is untouched", existing().contentEquals(before))
        // An explicit stop deletes the part: the user chose to stop, so the space comes back with it.
        // Only a failure - a dropped connection or a body short of the stated length - keeps the bytes
        // to resume from, which is what the test below pins. This test had it right; the code did not.
        assertFalse(
            "a stop is the user's choice, so nothing stays behind",
            File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists(),
        )
    }

    @Test
    fun `a stopped run does not start the files behind the one it stopped`() = runBlocking {
        val gz = gzip(ourDatabase(products = 2))
        val results = DeviceDb.syncAll(
            ctx = ctx,
            parts = listOf(DeviceDb.Part.Medicines, DeviceDb.Part.Changing),
            transport = Fake(body = gz),
            freeBytes = { Long.MAX_VALUE },
            shouldStop = { true },
        )
        assertTrue("nothing is fetched once the run is stopped", results.isEmpty())
        assertEquals(0L, DeviceDb.storedVersion(ctx))
    }


    @Test
    fun `a good download lands, and the version and meta are written after it`() = runBlocking {
        val gz = gzip(ourDatabase(products = 3))
        val result = DeviceDb.download(ctx, DeviceDb.parseMeta(versionText(7, gz))!!, transport = Fake(body = gz), freeBytes = { Long.MAX_VALUE })
        assertEquals(DeviceDb.Download.Ready(7), result)
        assertEquals(7L, DeviceDb.storedVersion(ctx))
        assertEquals(3L, DeviceDb.productCount(ctx))
        assertEquals(7L, DeviceDb.storedMeta(ctx)?.version)
        assertFalse(File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists())
    }

    @Test
    fun `a sha256 mismatch keeps the database the phone already had`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val gz = gzip(ourDatabase(products = 3))
        // A version file that names a different file than the one served: exactly a swapped or
        // rebuilt-in-place download.
        val meta = DeviceDb.parseMeta(versionText(7, gzip(ourDatabase(products = 2))))!!
        assertEquals(DeviceDb.Download.HashMismatch, DeviceDb.download(ctx, meta, transport = Fake(body = gz), freeBytes = { Long.MAX_VALUE }))
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue(existing().contentEquals(before))
        assertFalse(File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists())
    }

    @Test
    fun `a body that stops halfway keeps the database the phone already had`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val gz = gzip(ourDatabase(products = 3))
        val truncated = gz.copyOf(gz.size / 2)
        val meta = DeviceDb.parseMeta(versionText(7, gz))!!
        val truncatedResult = DeviceDb.download(ctx, meta, transport = Fake(body = truncated), freeBytes = { Long.MAX_VALUE })
        assertEquals(
            "truncated body: result=$truncatedResult storedVersion=" + DeviceDb.storedVersion(ctx) +
                " installedKept=" + existing().contentEquals(before) +
                " partExists=" + File(ctx.filesDir, DeviceDb.Part.Medicines.partName).exists(),
            DeviceDb.Download.Failed, truncatedResult,
        )
        assertEquals("storedVersion after a truncated body", 5L, DeviceDb.storedVersion(ctx))
        assertTrue(existing().contentEquals(before))
        // Same as a stop: a body short of the stated length keeps what arrived so the next attempt
        // resumes. Only a sha256 mismatch throws the part away, because those bytes are not ours.
        assertTrue(
            "a short body keeps its bytes to resume from",
            File(ctx.filesDir, DeviceDb.Part.Medicines.partName).length() > 0L,
        )
    }

    /**
     * Two refusals that must not read the same to him (main's decision, 25 Dec 2026):
     * a body that is not a container at all is a server/CDN fault and is retryable (Failed);
     * a body that is a database but not ours is NotOurFile, and retrying would fetch the same
     * wrong file. This test covers the first; the "a gzip that is not our database" case below
     * covers the second.
     */
    @Test
    fun `a body that is not gzip at all keeps the database the phone already had`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val body = "this is an apache error page, not a database".toByteArray()
        val meta = DeviceDb.parseMeta(versionText(7, body))!!
        assertEquals(DeviceDb.Download.Failed, DeviceDb.download(ctx, meta, transport = Fake(body = body), freeBytes = { Long.MAX_VALUE }))
        assertTrue(existing().contentEquals(before))
    }

    @Test
    fun `a gzip that is not our database is refused after it is whole`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        // Valid gzip, valid sqlite, but no build_info: someone else's file, or a build from a
        // different product.
        val stranger = File(ctx.filesDir, "stranger.db")
        stranger.delete()
        SQLiteDatabase.openOrCreateDatabase(stranger, null).use { db ->
            db.execSQL("CREATE TABLE product (product_id TEXT)")
        }
        val gz = gzip(stranger.readBytes())
        val meta = DeviceDb.parseMeta(versionText(7, gz))!!
        assertEquals(DeviceDb.Download.NotOurFile, DeviceDb.download(ctx, meta, transport = Fake(body = gz), freeBytes = { Long.MAX_VALUE }))
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue(existing().contentEquals(before))
    }

    @Test
    fun `without room for the new file beside the old one nothing is downloaded`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val gz = gzip(ourDatabase(products = 3))
        val meta = DeviceDb.parseMeta(versionText(7, gz))!!
        var opened = false
        val result = DeviceDb.download(
            ctx, meta,
            transport = Fake(body = gz, onOpen = { opened = true }),
            freeBytes = { DeviceDb.neededBytes(meta, before.size.toLong()) - 1 },
        )
        assertEquals(DeviceDb.Download.NoSpace, result)
        assertFalse("the network must not be touched when there is no room", opened)
        assertEquals(5L, DeviceDb.storedVersion(ctx))
        assertTrue(existing().contentEquals(before))
    }

    @Test
    fun `a server that refuses the file keeps the database the phone already had`() = runBlocking {
        val before = ourDatabase()
        seedExistingDatabase(before, version = 5)
        val meta = DeviceDb.parseMeta(versionText(7, gzip(ourDatabase())))!!
        assertEquals(DeviceDb.Download.Failed, DeviceDb.download(ctx, meta, transport = Fake(body = null), freeBytes = { Long.MAX_VALUE }))
        assertTrue(existing().contentEquals(before))
    }

    @Test
    fun `no database on the phone reads as not ready rather than as an error`() {
        assertEquals(0L, DeviceDb.storedVersion(ctx))
        assertFalse(DeviceDb.hasDatabase(ctx))
        assertFalse(DeviceDb.isCoreDatabaseReady(ctx))
        assertFalse(DeviceDb.ready)
        assertNull(DeviceDb.open(ctx))
        assertEquals(0L, DeviceDb.productCount(ctx))
    }

    @Test
    fun `empty or corrupt database file is rejected by isCoreDatabaseReady`() {
        medicinesFile().writeBytes(ByteArray(0))
        assertFalse(DeviceDb.hasDatabase(ctx))
        assertFalse(DeviceDb.isCoreDatabaseReady(ctx))

        medicinesFile().writeText("not a sqlite file")
        assertTrue(DeviceDb.hasDatabase(ctx))
        assertFalse(DeviceDb.isCoreDatabaseReady(ctx))
    }

    @Test
    fun `valid database is ready and recovers version from build_info when sidecar files are missing`() {
        // Readiness needs both core parts since the search index became required: the medicines pack
        // and the search pack. This test is about recovering the version without sidecars, so both
        // are seeded and the medicines sidecars are deleted.
        seedCoreParts()
        File(ctx.filesDir, DeviceDb.Part.Medicines.versionName).delete()
        File(ctx.filesDir, DeviceDb.Part.Medicines.metaName).delete()

        assertTrue(
            "isCoreDatabaseReady=false missingCoreParts=" + DeviceDb.missingCoreParts(ctx) +
                " hasDatabase=" + DeviceDb.hasDatabase(ctx, DeviceDb.Part.Medicines),
            DeviceDb.isCoreDatabaseReady(ctx),
        )
        assertEquals(
            "storedVersion with sidecars missing: buildInfo=" + DeviceDb.readBuildInfo(ctx, DeviceDb.Part.Medicines)?.version,
            2026121401L, DeviceDb.storedVersion(ctx),
        )
        assertEquals(
            "storedMeta.version with sidecars missing",
            2026121401L, DeviceDb.storedMeta(ctx)?.version,
        )
    }

    /**
     * A migration that could not finish leaves the plaintext database under the backup name.
     *
     * The app has to read it there. The pack is downloadable again, but only with a network and at
     * the user's expense, and what he sees in the meantime is an empty search screen. A phone that
     * keeps an unencrypted copy is a problem worth fixing; a phone that loses the database it already
     * has is the failure this whole path exists to prevent.
     */
    @Test
    fun `an interrupted migration leaves the plaintext copy readable`() {
        medicinesFile().delete()
        File(ctx.filesDir, DeviceDb.Part.Search.dbName).writeBytes(partDatabase(DeviceDb.Part.Search))
        val backup = File(ctx.filesDir, DeviceDb.Part.Medicines.dbName + DeviceDb.PLAIN_BACKUP_SUFFIX)
        backup.delete()
        backup.writeBytes(ourDatabase())

        assertTrue(
            "hasDatabase has to see the copy that open() reads",
            DeviceDb.hasDatabase(ctx, DeviceDb.Part.Medicines),
        )
        val handle = DeviceDb.open(ctx, DeviceDb.Part.Medicines)
        assertTrue("open() returned null for a readable plaintext copy", handle != null)
        assertTrue(
            "missingCoreParts should not ask for a download: " + DeviceDb.missingCoreParts(ctx),
            DeviceDb.missingCoreParts(ctx).isEmpty(),
        )
        handle?.close()
    }

    /**
     * A migration that cannot run must not be started.
     *
     * Two ways it cannot: it copies 96 MB synchronously, so on the main thread it is a frozen screen,
     * and with no room for the copy it leaves a half-written file. Both are refused before any work
     * starts, and the reason is recorded so the card can say why the database is still plaintext.
     */
    @Test
    fun `the migration is refused on the main thread and without room`() {
        val file = File(ctx.filesDir, "probe.db")
        file.writeBytes(ByteArray(1024))
        try {
            assertEquals(
                "a migration on the main thread would freeze the screen",
                "main_thread",
                DeviceDb.migrationRefusalReason(file, onMainThread = true, freeBytes = 1L shl 40),
            )
            assertEquals(
                "a migration without room for the copy must not start",
                "no_space",
                DeviceDb.migrationRefusalReason(file, onMainThread = false, freeBytes = 2048L),
            )
            assertNull(
                "with room and off the main thread the migration runs",
                DeviceDb.migrationRefusalReason(file, onMainThread = false, freeBytes = 1L shl 40),
            )
        } finally {
            file.delete()
        }
    }
}
